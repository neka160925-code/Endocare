package com.example.reminders

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.example.R
import com.example.data.EndoCareRepository
import com.example.data.LoveCornerRepository
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.model.LOVE_CORNER_COLLECTION
import com.example.model.LOVE_CORNER_ROOM_CODE
import com.example.model.LoveCard
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

class LoveCornerCheckWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val currentUser = Firebase.auth.currentUser
        if (currentUser == null || currentUser.uid.isBlank()) {
            return Result.success()
        }

        return try {
            val dbId = applicationContext.getString(R.string.firestore_database_id)
            val db = FirebaseFirestore.getInstance(dbId)
            val snapshot = db.collection(LOVE_CORNER_COLLECTION)
                .whereEqualTo("roomCode", LOVE_CORNER_ROOM_CODE)
                .limit(LoveCornerRepository.LOVE_CORNER_QUERY_LIMIT)
                .get()
                .await()

            val cards = snapshot.toObjects(
                LoveCard::class.java,
                DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
            ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }

            val latest = cards.firstOrNull()
            if (latest != null && latest.id.isNotBlank()) {
                val createdAtMillis = latest.createdAt?.toDate()?.time ?: 0L
                val endoRepo = EndoCareRepository(applicationContext)
                if (endoRepo.shouldNotifyForLoveCard(latest.id, createdAtMillis)) {
                    LoveCornerNotificationHelper.showNewLoveCardNotification(applicationContext)
                }
            }
            Result.success()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.LIST, LOVE_CORNER_COLLECTION)
            Log.w(TAG, "Background Love Corner check skipped/failed gracefully: ${e.message}")
            Result.success()
        }
    }

    private companion object {
        const val TAG = "LoveCornerWorker"
    }
}
