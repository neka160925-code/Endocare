package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.auth.GoogleAuthHelper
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
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout
import java.util.UUID

data class LoveCornerWallSnapshot(
    val cards: List<LoveCard>,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean
)

class LoveCornerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        createOfflineEnabledFirestore(context.applicationContext)
    )

    suspend fun ensureSignedInUserId(forceRetry: Boolean = false): String {
        val result = GoogleAuthHelper.resolveAnonymousUid(
            currentUidProvider = { auth.currentUser?.uid },
            signInAnonymouslyAction = { auth.signInAnonymously().await().user?.uid },
            forceRetry = forceRetry
        )
        return result.getOrElse { err ->
            throw IllegalStateException(
                err.localizedMessage ?: err.message ?: "No se pudo autenticar de forma anónima en Firebase.",
                err
            )
        }
    }

    fun ensureNetworkEnabled() {
        runCatching { db.enableNetwork() }
    }

    fun observeLatestCard(): Flow<LoveCard?> = callbackFlow {
        val uid = try {
            ensureSignedInUserId()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error en signInAnonymously al observar buzón: ${e.message}", e)
            close(e)
            return@callbackFlow
        }

        val registration = db.collection(LOVE_CORNER_COLLECTION)
            .whereEqualTo("roomCode", LOVE_CORNER_ROOM_CODE)
            .limit(LOVE_CORNER_QUERY_LIMIT)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.LIST, LOVE_CORNER_COLLECTION)
                    }
                    Log.e(TAG, "Error en listener de buzón: ${error.message}", error)
                    close(error)
                    return@addSnapshotListener
                }
                val latest = snapshot?.documents
                    ?.map { it.toLoveCard() }
                    ?.maxByOrNull { it.createdAt ?: Timestamp(0, 0) }
                trySend(latest)
            }

        awaitClose { registration.remove() }
    }

    fun observeCards(): Flow<LoveCornerWallSnapshot> = callbackFlow {
        val uid = try {
            ensureSignedInUserId()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error en signInAnonymously al abrir muro: ${e.message}", e)
            close(e)
            return@callbackFlow
        }

        val registration = db.collection(LOVE_CORNER_COLLECTION)
            .whereEqualTo("roomCode", LOVE_CORNER_ROOM_CODE)
            .limit(LOVE_CORNER_QUERY_LIMIT)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    if (auth.currentUser?.uid == uid) {
                        handleFirestoreError(error, OperationType.LIST, LOVE_CORNER_COLLECTION)
                    }
                    Log.e(TAG, "Error al escuchar tarjetas de Firestore: ${error.message}", error)
                    close(error)
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val cards = snapshot.documents
                    .map { it.toLoveCard() }
                    .sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                trySend(
                    LoveCornerWallSnapshot(
                        cards = cards,
                        isFromCache = snapshot.metadata.isFromCache,
                        hasPendingWrites = snapshot.metadata.hasPendingWrites()
                    )
                )
            }

        awaitClose { registration.remove() }
    }

    private fun DocumentSnapshot.toLoveCard(): LoveCard {
        return LoveCard(
            id = id,
            authorUid = getString("authorUid").orEmpty(),
            roomCode = getString("roomCode") ?: LOVE_CORNER_ROOM_CODE,
            senderLabel = getString("senderLabel")?.takeIf { it.isNotBlank() } ?: "N ❤️",
            canvasTheme = getString("canvasTheme") ?: CanvasBackgroundTheme.CREAM.wireValue,
            noteText = getString("noteText"),
            drawingBase64 = getString("drawingBase64"),
            photoBase64 = getString("photoBase64"),
            createdAt = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
            updatedAt = getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        )
    }

    suspend fun sendLoveCard(
        senderLabel: String,
        canvasTheme: CanvasBackgroundTheme,
        noteText: String,
        drawingBase64: String?,
        photoBase64: String?
    ): Result<String> {
        val docPath = LOVE_CORNER_COLLECTION
        return try {
            val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
                ?: return Result.failure(
                    IllegalStateException(
                        "Error al guardar: Sesión anónima aún conectándose. Espera un momento e intenta de nuevo."
                    )
                )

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
            require((cleanDrawing?.length ?: 0) < 250_000) {
                "El dibujo supera el límite permitido (< 150 KB / 250,000 caracteres)."
            }
            require((cleanPhoto?.length ?: 0) < 250_000) {
                "La foto comprimida supera el límite permitido (< 150 KB / 250,000 caracteres)."
            }
            val totalMediaChars = (cleanDrawing?.length ?: 0) + (cleanPhoto?.length ?: 0) + (cleanNote?.length ?: 0)
            require(totalMediaChars <= LoveCornerImageUtils.MAX_TOTAL_DOCUMENT_BYTES) {
                "La tarjeta completa supera los 250,000 caracteres permitidos."
            }

            ensureNetworkEnabled()

            val card = LoveCard(
                authorUid = uid,
                roomCode = LOVE_CORNER_ROOM_CODE,
                senderLabel = cleanSender,
                canvasTheme = canvasTheme.wireValue,
                noteText = cleanNote,
                drawingBase64 = cleanDrawing,
                photoBase64 = cleanPhoto
            )
            val datos = card.toCreateMap()

            val docRef = withTimeout(UPLOAD_TIMEOUT_MS) {
                db.collection(LOVE_CORNER_COLLECTION)
                    .add(datos)
                    .await()
            }
            Result.success(docRef.id)
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Timeout al guardar en Firestore (>25s)", e)
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(
                IllegalStateException(
                    "Error al guardar: Tiempo agotado (>25s). Verifica tu conexión e intenta de nuevo.",
                    e
                )
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al guardar en Firestore: ${e.message}", e)
            handleFirestoreError(e, OperationType.CREATE, docPath)
            val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                ?: e.message?.takeIf { it.isNotBlank() }
                ?: e::class.java.simpleName
            Result.failure(IllegalStateException("Error al guardar: $detail", e))
        }
    }

    suspend fun deleteLoveCard(cardId: String): Result<Unit> {
        val docPath = "$LOVE_CORNER_COLLECTION/$cardId"
        return try {
            require(cardId.isNotBlank()) { "Identificador de tarjeta inválido." }
            val uid = auth.currentUser?.uid?.takeIf { it.isNotBlank() }
                ?: ensureSignedInUserId(forceRetry = true)
            require(uid.isNotBlank()) { "Sesión anónima no disponible." }
            withTimeout(UPLOAD_TIMEOUT_MS) {
                db.collection(LOVE_CORNER_COLLECTION).document(cardId).delete().await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Error al eliminar tarjeta $cardId: ${e.message}", e)
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "LoveCornerRepository"
        const val LOVE_CORNER_QUERY_LIMIT = 25L
        const val UPLOAD_TIMEOUT_MS = 25_000L

        private fun createOfflineEnabledFirestore(appContext: Context): FirebaseFirestore {
            val firestore = FirebaseFirestore.getInstance(
                appContext.getString(R.string.firestore_database_id)
            )
            runCatching {
                firestore.firestoreSettings = firestoreSettings {
                    setLocalCacheSettings(persistentCacheSettings {})
                }
            }
            return firestore
        }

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
