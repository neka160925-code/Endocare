package com.example.data

import android.content.Context
import android.util.Log
import com.example.R
import com.example.export.LoveCornerImageUtils
import com.example.model.CanvasBackgroundTheme
import com.example.model.LOVE_CORNER_COLLECTION
import com.example.model.LOVE_CORNER_ROOM_CODE
import com.example.model.LoveCard
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.MetadataChanges
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.firestoreSettings
import com.google.firebase.firestore.persistentCacheSettings
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean

data class LoveCornerWallSnapshot(
    val cards: List<LoveCard>,
    val isFromCache: Boolean,
    val hasPendingWrites: Boolean
)

class LoveCornerRepository(
    private val db: FirebaseFirestore
) {
    constructor(context: Context) : this(
        getFirestore(context.applicationContext)
    )

    fun ensureNetworkEnabled() {
        runCatching { db.enableNetwork() }
    }

    fun observeLatestCard(): Flow<LoveCard?> = callbackFlow {
        val registration = db.collection(LOVE_CORNER_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(1)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, LOVE_CORNER_COLLECTION)
                    Log.w(TAG, "Aviso en listener del último mensaje de $LOVE_CORNER_COLLECTION: ${error.message}")
                    return@addSnapshotListener
                }
                val latest = snapshot?.documents?.firstOrNull()?.toLoveCard()
                trySend(latest)
            }

        awaitClose { registration.remove() }
    }

    fun observeCards(): Flow<LoveCornerWallSnapshot> = callbackFlow {
        val registration = db.collection(LOVE_CORNER_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(LOVE_CORNER_QUERY_LIMIT)
            .addSnapshotListener(MetadataChanges.INCLUDE) { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, LOVE_CORNER_COLLECTION)
                    Log.w(TAG, "Aviso al escuchar tarjetas de $LOVE_CORNER_COLLECTION: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener
                val cards = snapshot.documents.map { it.toLoveCard() }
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
        val ts = getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            ?: getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
        return LoveCard(
            id = id,
            authorUid = getString("authorUid").orEmpty(),
            roomCode = getString("roomCode") ?: LOVE_CORNER_ROOM_CODE,
            senderLabel = getString("senderLabel")?.takeIf { it.isNotBlank() } ?: "N ❤️",
            canvasTheme = getString("canvasTheme") ?: CanvasBackgroundTheme.CREAM.wireValue,
            type = getString("type"),
            noteText = getString("noteText"),
            drawingBase64 = getString("drawingBase64"),
            photoBase64 = getString("photoBase64"),
            timestamp = ts,
            createdAt = ts
        )
    }

    suspend fun sendLoveCard(
        senderLabel: String,
        canvasTheme: CanvasBackgroundTheme,
        noteText: String,
        drawingBase64: String?,
        photoBase64: String?,
        cardType: String? = null,
        onSuccess: (String) -> Unit,
        onFailure: (String) -> Unit
    ) {
        val finished = AtomicBoolean(false)
        fun completeSuccess(docId: String) {
            if (finished.compareAndSet(false, true)) {
                onSuccess(docId)
            }
        }
        fun completeFailure(message: String) {
            if (finished.compareAndSet(false, true)) {
                onFailure(message)
            }
        }

        val datos = try {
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
                "El dibujo supera el límite permitido (< 120 KB)."
            }
            require((cleanPhoto?.length ?: 0) < 250_000) {
                "La foto comprimida supera el límite permitido (< 120 KB)."
            }

            LoveCard(
                roomCode = LOVE_CORNER_ROOM_CODE,
                senderLabel = cleanSender,
                canvasTheme = canvasTheme.wireValue,
                type = cardType?.trim()?.take(40)?.takeIf { it.isNotBlank() },
                noteText = cleanNote,
                drawingBase64 = cleanDrawing,
                photoBase64 = cleanPhoto
            ).toCreateMap()
        } catch (e: Exception) {
            Log.e(TAG, "Error validando tarjeta antes de enviar: ${e.message}", e)
            completeFailure(e.localizedMessage ?: e.message ?: "No se pudo preparar la tarjeta.")
            return
        }

        ensureNetworkEnabled()

        db.collection(LOVE_CORNER_COLLECTION)
            .add(datos)
            .addOnSuccessListener { docRef ->
                completeSuccess(docRef.id)
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error al guardar en $LOVE_CORNER_COLLECTION: ${e.message}", e)
                handleFirestoreError(e, OperationType.CREATE, LOVE_CORNER_COLLECTION)
                val detail = e.localizedMessage?.takeIf { it.isNotBlank() }
                    ?: e.message?.takeIf { it.isNotBlank() }
                    ?: "No se pudo enviar al buzón."
                completeFailure(detail)
            }
            .addOnCanceledListener {
                completeFailure("Envío cancelado. Intenta de nuevo.")
            }
    }

    fun deleteLoveCard(
        cardId: String,
        onSuccess: () -> Unit,
        onFailure: (String) -> Unit
    ) {
        if (cardId.isBlank()) {
            onFailure("Identificador de tarjeta inválido.")
            return
        }
        val docPath = "$LOVE_CORNER_COLLECTION/$cardId"
        db.collection(LOVE_CORNER_COLLECTION)
            .document(cardId)
            .delete()
            .addOnSuccessListener {
                onSuccess()
            }
            .addOnFailureListener { e ->
                Log.e(TAG, "Error al eliminar tarjeta $cardId: ${e.message}", e)
                handleFirestoreError(e, OperationType.DELETE, docPath)
                onFailure(e.localizedMessage ?: e.message ?: "No se pudo eliminar la tarjeta.")
            }
    }

    companion object {
        private const val TAG = "LoveCornerRepository"
        const val FIRESTORE_DATABASE_ID =
            "ai-studio-android-endocare-e07737e3-856a-4604-8d92-dcf37da99a02"
        const val LOVE_CORNER_QUERY_LIMIT = 25L

        fun getFirestore(context: Context): FirebaseFirestore {
            val appContext = context.applicationContext
            val dbId = runCatching {
                appContext.getString(R.string.firestore_database_id)
            }.getOrNull()?.takeIf { it.isNotBlank() } ?: FIRESTORE_DATABASE_ID
            val firestore = FirebaseFirestore.getInstance(dbId)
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
