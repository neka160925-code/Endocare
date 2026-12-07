package com.example.data

import android.content.Context
import com.example.R
import com.example.export.LoveCornerImageUtils
import com.example.model.CanvasBackgroundTheme
import com.example.model.LOVE_CORNER_COLLECTION
import com.example.model.LOVE_CORNER_ROOM_CODE
import com.example.model.LoveCard
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

class LoveCornerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(): String {
        return auth.currentUser?.uid
            ?: throw IllegalStateException("Inicia sesión con Google para sincronizar el Rincón N & K.")
    }

    fun observeLatestCard(): Flow<LoveCard?> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(LOVE_CORNER_COLLECTION)
                .whereEqualTo("roomCode", LOVE_CORNER_ROOM_CODE)
                .limit(1)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoveCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).firstOrNull()
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            LOVE_CORNER_COLLECTION
                        )
                    }
                    throw error
                }
        )
    }

    fun observeCards(): Flow<List<LoveCard>> = flow {
        val uid = requireUserId()
        emitAll(
            db.collection(LOVE_CORNER_COLLECTION)
                .whereEqualTo("roomCode", LOVE_CORNER_ROOM_CODE)
                .limit(LOVE_CORNER_QUERY_LIMIT)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LoveCard::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    val firestoreError = generateSequence(error) { it.cause }
                        .filterIsInstance<FirebaseFirestoreException>()
                        .firstOrNull()
                    if (firestoreError == null && error is CancellationException) throw error
                    val exceptionToLog = firestoreError ?: (error as? Exception)
                    if (exceptionToLog != null && auth.currentUser?.uid == uid) {
                        handleFirestoreError(
                            exceptionToLog,
                            OperationType.LIST,
                            LOVE_CORNER_COLLECTION
                        )
                    }
                    throw error
                }
        )
    }

    suspend fun sendLoveCard(
        senderLabel: String,
        canvasTheme: CanvasBackgroundTheme,
        noteText: String,
        drawingBase64: String?,
        photoBase64: String?
    ): Result<String> {
        var docPath = LOVE_CORNER_COLLECTION
        return try {
            val uid = requireUserId()
            val cleanSender = senderLabel.trim().take(40)
            require(cleanSender.isNotEmpty()) { "El nombre de quien envía no puede estar vacío." }

            val cleanNote = noteText.trim().take(1500).takeIf { it.isNotEmpty() }
            val (boundedDrawing, boundedPhoto) = LoveCornerImageUtils.ensureCombinedPayloadUnder300Kb(
                drawingBase64 = drawingBase64?.takeIf { it.isNotBlank() },
                photoBase64 = photoBase64?.takeIf { it.isNotBlank() },
                noteText = cleanNote
            )
            val cleanDrawing = boundedDrawing?.takeIf { it.isNotBlank() }
            val cleanPhoto = boundedPhoto?.takeIf { it.isNotBlank() }

            require(cleanNote != null || cleanDrawing != null || cleanPhoto != null) {
                "Agrega un dibujo, una foto o una nota antes de enviar."
            }
            require((cleanDrawing?.length ?: 0) <= LoveCornerImageUtils.MAX_SINGLE_MEDIA_BASE64_CHARS) {
                "El dibujo supera el tamaño permitido (<250 KB)."
            }
            require((cleanPhoto?.length ?: 0) <= LoveCornerImageUtils.MAX_SINGLE_MEDIA_BASE64_CHARS) {
                "La foto comprimida supera el límite permitido (<250 KB)."
            }
            val totalMediaChars = (cleanDrawing?.length ?: 0) + (cleanPhoto?.length ?: 0) + (cleanNote?.length ?: 0)
            require(totalMediaChars <= LoveCornerImageUtils.MAX_TOTAL_DOCUMENT_BYTES) {
                "La tarjeta completa supera los 300 KB permitidos."
            }

            val docRef = db.collection(LOVE_CORNER_COLLECTION)
                .document(generateChronologicalDescDocId())
            docPath = docRef.path
            val card = LoveCard(
                authorUid = uid,
                roomCode = LOVE_CORNER_ROOM_CODE,
                senderLabel = cleanSender,
                canvasTheme = canvasTheme.wireValue,
                noteText = cleanNote,
                drawingBase64 = cleanDrawing,
                photoBase64 = cleanPhoto
            )
            val payload = card.toCreateMap()
            withTimeout(UPLOAD_TIMEOUT_MS) {
                suspendCancellableCoroutine<Unit> { continuation ->
                    docRef.set(payload)
                        .addOnSuccessListener {
                            if (continuation.isActive) {
                                continuation.resume(Unit)
                            }
                        }
                        .addOnFailureListener { exception ->
                            if (continuation.isActive) {
                                continuation.resumeWithException(exception)
                            }
                        }
                        .addOnCanceledListener {
                            if (continuation.isActive) {
                                continuation.cancel()
                            }
                        }
                }
            }
            Result.success(docRef.id)
        } catch (e: TimeoutCancellationException) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(
                IllegalStateException(
                    "La subida tardó más de 12 segundos. Verifica tu conexión a internet e intenta de nuevo.",
                    e
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLoveCard(cardId: String): Result<Unit> {
        val docPath = "$LOVE_CORNER_COLLECTION/$cardId"
        return try {
            requireUserId()
            require(cardId.isNotBlank()) { "Identificador de tarjeta inválido." }
            db.collection(LOVE_CORNER_COLLECTION).document(cardId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        const val LOVE_CORNER_QUERY_LIMIT = 25L
        const val UPLOAD_TIMEOUT_MS = 12_000L

        fun generateChronologicalDescDocId(
            nowMillis: Long = System.currentTimeMillis()
        ): String {
            val inverted = (9_999_999_999_999L - nowMillis)
                .coerceAtLeast(0L)
                .toString()
                .padStart(13, '0')
            val suffix = UUID.randomUUID().toString().replace("-", "").take(8)
            return "${inverted}_$suffix"
        }
    }
}
