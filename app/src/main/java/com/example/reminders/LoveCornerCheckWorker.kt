package com.example.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.data.EndoCareRepository
import com.example.data.LoveCornerRepository
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.model.CanvasBackgroundTheme
import com.example.model.LOVE_CORNER_COLLECTION
import com.example.model.LOVE_CORNER_ROOM_CODE
import com.example.model.LoveCard
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class LoveCornerCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        LoveCornerNotificationHelper.ensureNotificationChannel(applicationContext)

        return try {
            val db = LoveCornerRepository.getFirestore(applicationContext)
            val snapshot = db.collection(LOVE_CORNER_COLLECTION)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(1)
                .get()
                .await()

            val doc = snapshot.documents.firstOrNull()
            val latestCard = doc?.let {
                val ts = it.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                    ?: it.getTimestamp("timestamp", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                LoveCard(
                    id = it.id,
                    authorUid = it.getString("authorUid").orEmpty(),
                    roomCode = it.getString("roomCode") ?: LOVE_CORNER_ROOM_CODE,
                    senderLabel = it.getString("senderLabel")?.takeIf { s -> s.isNotBlank() } ?: "N ❤️",
                    canvasTheme = it.getString("canvasTheme") ?: CanvasBackgroundTheme.CREAM.wireValue,
                    type = it.getString("type"),
                    noteText = it.getString("noteText"),
                    drawingBase64 = it.getString("drawingBase64"),
                    photoBase64 = it.getString("photoBase64"),
                    timestamp = ts,
                    createdAt = ts
                )
            }

            if (latestCard != null) {
                com.example.widget.LoveCornerWidgetStorage.saveLatestCardSnapshot(applicationContext, latestCard)
                com.example.widget.LoveCornerGlanceWidget.refreshAll(applicationContext)
            }

            val endoRepo = EndoCareRepository(applicationContext)
            val newestIncoming = endoRepo.findLatestUnseenCardByMessageId(latestCard)
            if (newestIncoming != null && newestIncoming.id.isNotBlank()) {
                val cardMillis = newestIncoming.effectiveTimestamp?.toDate()?.time ?: System.currentTimeMillis()
                if (endoRepo.shouldNotifyForLoveCard(newestIncoming.id, cardMillis)) {
                    LoveCornerNotificationHelper.showIncomingLoveCardNotification(
                        applicationContext,
                        newestIncoming
                    )
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, LOVE_CORNER_COLLECTION)
            Log.w(TAG, "Background Love Corner check skipped/failed gracefully: ${e.message}")
            Result.success()
        } finally {
            if (!isStopped) {
                LoveCornerNotificationHelper.scheduleOneMinuteCheck(applicationContext, immediate = false)
            }
        }
    }

    private companion object {
        const val TAG = "LoveCornerWorker"
    }
}
