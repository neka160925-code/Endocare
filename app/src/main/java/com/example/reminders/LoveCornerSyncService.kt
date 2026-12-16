package com.example.reminders

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import android.provider.Settings
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EndoCareRepository
import com.example.data.LoveCornerRepository
import com.example.data.OperationType
import com.example.data.handleFirestoreError
import com.example.model.CanvasBackgroundTheme
import com.example.model.LOVE_CORNER_COLLECTION
import com.example.model.LOVE_CORNER_ROOM_CODE
import com.example.model.LoveCard
import com.example.widget.LoveCornerGlanceWidget
import com.example.widget.LoveCornerWidgetStorage
import com.google.firebase.FirebaseApp
import com.google.firebase.firestore.DocumentChange
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.ListenerRegistration
import com.google.firebase.firestore.Query
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LoveCornerSyncService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var snapshotRegistration: ListenerRegistration? = null
    private var hasReceivedInitialSnapshot = false

    override fun onCreate() {
        super.onCreate()
        ensureSilentChannel(this)
        LoveCornerNotificationHelper.ensureNotificationChannel(this)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForegroundCompat()
        ensureSnapshotListenerActive()
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onTimeout(startId: Int, fgsType: Int) {
        Log.i(TAG, "Foreground dataSync timeout reached; handing off cleanly to WorkManager.")
        LoveCornerNotificationHelper.scheduleOneMinuteCheck(applicationContext, immediate = false)
        stopSelf(startId)
    }

    override fun onDestroy() {
        snapshotRegistration?.remove()
        snapshotRegistration = null
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundCompat() {
        val notification = buildSilentOngoingNotification(this)
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    FOREGROUND_NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
                )
            } else {
                startForeground(FOREGROUND_NOTIFICATION_ID, notification)
            }
        }.onFailure { err ->
            Log.w(TAG, "No se pudo elevar a primer plano: ${err.message}")
            stopSelf()
        }
    }

    private fun ensureSnapshotListenerActive() {
        if (snapshotRegistration != null) return

        val appContext = applicationContext
        val firebaseReady = runCatching {
            if (FirebaseApp.getApps(appContext).isEmpty()) {
                FirebaseApp.initializeApp(appContext)
            }
            true
        }.getOrDefault(false)
        if (!firebaseReady) return

        val repo = EndoCareRepository(appContext)
        val db = runCatching { LoveCornerRepository.getFirestore(appContext) }.getOrNull() ?: return

        snapshotRegistration = db.collection(LOVE_CORNER_COLLECTION)
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .limit(15L)
            .addSnapshotListener { snapshot, error ->
                if (error != null) {
                    handleFirestoreError(error, OperationType.LIST, LOVE_CORNER_COLLECTION)
                    Log.w(TAG, "Error en escucha en segundo plano de $LOVE_CORNER_COLLECTION: ${error.message}")
                    return@addSnapshotListener
                }
                if (snapshot == null) return@addSnapshotListener

                val allCards = snapshot.documents.map { it.toLoveCard() }
                val latestCard = allCards.firstOrNull { it.id.isNotBlank() }

                serviceScope.launch {
                    if (latestCard != null) {
                        LoveCornerWidgetStorage.saveLatestCardSnapshot(appContext, latestCard)
                        LoveCornerGlanceWidget.refreshAll(appContext)
                    }

                    if (!hasReceivedInitialSnapshot) {
                        hasReceivedInitialSnapshot = true
                        // Check if the newest card arrived while service was stopped
                        if (latestCard != null) {
                            val cardMillis = latestCard.effectiveTimestamp?.toDate()?.time
                                ?: System.currentTimeMillis()
                            if (repo.shouldNotifyForLoveCard(latestCard.id, cardMillis)) {
                                LoveCornerNotificationHelper.showIncomingLoveCardNotification(
                                    appContext,
                                    latestCard
                                )
                            }
                        }
                        // Seed older IDs so historical cards are never re-notified
                        repo.seedInitialNotifiedCardIds(allCards.map { it.id })
                        return@launch
                    }

                    val addedCards = snapshot.documentChanges
                        .filter { it.type == DocumentChange.Type.ADDED }
                        .map { it.document.toLoveCard() }

                    for (card in addedCards) {
                        if (card.id.isBlank()) continue
                        val cardMillis = card.effectiveTimestamp?.toDate()?.time
                            ?: System.currentTimeMillis()
                        if (repo.shouldNotifyForLoveCard(card.id, cardMillis)) {
                            LoveCornerNotificationHelper.showIncomingLoveCardNotification(
                                appContext,
                                card
                            )
                        }
                    }
                }
            }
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

    companion object {
        private const val TAG = "LoveCornerSyncService"
        const val SILENT_CHANNEL_ID = "endocare_love_corner_sync_silent"
        const val FOREGROUND_NOTIFICATION_ID = 50726
        const val SILENT_NOTIFICATION_TITLE = "Rincón N & K conectado"
        const val SILENT_NOTIFICATION_BODY = "Escuchando notas y avisos al instante"

        fun startSafely(context: Context): Boolean {
            val appContext = context.applicationContext
            ensureSilentChannel(appContext)
            return runCatching {
                val intent = Intent(appContext, LoveCornerSyncService::class.java)
                ContextCompat.startForegroundService(appContext, intent)
                true
            }.onFailure { err ->
                Log.w(TAG, "No se pudo iniciar servicio en primer plano ahora (${err.message}); se mantiene WorkManager.")
                LoveCornerNotificationHelper.scheduleOneMinuteCheck(appContext, immediate = true)
            }.getOrDefault(false)
        }

        fun ensureSilentChannel(context: Context) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val channel = NotificationChannel(
                    SILENT_CHANNEL_ID,
                    SILENT_NOTIFICATION_TITLE,
                    NotificationManager.IMPORTANCE_LOW
                ).apply {
                    description = "Mantiene activa la conexión silenciosa con Rincón N & K"
                    setShowBadge(false)
                    enableVibration(false)
                    setSound(null, null)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun buildSilentOngoingNotification(context: Context): Notification {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_LOVE_CORNER
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val pendingIntent = PendingIntent.getActivity(
                context,
                FOREGROUND_NOTIFICATION_ID,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            return NotificationCompat.Builder(context, SILENT_CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shortcut_hard_day)
                .setContentTitle(SILENT_NOTIFICATION_TITLE)
                .setContentText(SILENT_NOTIFICATION_BODY)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .setCategory(NotificationCompat.CATEGORY_SERVICE)
                .setOngoing(true)
                .setSilent(true)
                .setShowWhen(false)
                .setContentIntent(pendingIntent)
                .build()
        }

        fun isIgnoringBatteryOptimizations(context: Context): Boolean {
            val pm = context.getSystemService(Context.POWER_SERVICE) as? PowerManager ?: return true
            return pm.isIgnoringBatteryOptimizations(context.packageName)
        }

        @SuppressLint("BatteryLife")
        fun createRequestIgnoreBatteryOptimizationsIntent(context: Context): Intent {
            return Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                data = Uri.parse("package:${context.packageName}")
            }
        }
    }
}
