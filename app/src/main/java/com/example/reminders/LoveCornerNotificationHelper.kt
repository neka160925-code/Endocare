package com.example.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.example.MainActivity
import com.example.R
import java.util.concurrent.TimeUnit

object LoveCornerNotificationHelper {

    private const val TAG = "LoveCornerNotify"
    const val CHANNEL_ID = "endocare_love_corner_high_channel"
    const val NOTIFICATION_ID = 50725
    private const val WORK_NAME = "love_corner_periodic_check"
    private const val ONE_MINUTE_WORK_NAME = "love_corner_one_minute_check"
    const val ONE_MINUTE_INTERVAL_MINUTES = 1L
    const val NEW_NOTE_NOTIFICATION_TEXT = "💌 Nueva nota recibida en Rincón N & K"

    fun hasNotificationPermission(context: Context): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) return false
        }
        return NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    fun ensureNotificationChannel(context: Context) {
        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(manager)
        }.onFailure { err ->
            Log.w(TAG, "Unable to initialize notification channel: ${err.message}")
        }
    }

    fun showNewLoveCardNotification(context: Context) {
        showLoveCornerHighPriorityAlert(
            context = context,
            notificationId = NOTIFICATION_ID,
            title = "Rincón N & K",
            body = NEW_NOTE_NOTIFICATION_TEXT,
            publicText = "Tienes un mensaje privado nuevo"
        )
    }

    fun showIncomingLoveCardNotification(context: Context, card: com.example.model.LoveCard) {
        val cleanNote = card.noteText?.trim().orEmpty()
        val (title, body, publicText) = if (card.isMoodAlert) {
            val sender = card.senderLabel.ifBlank { "Karen 💜" }
            val alertBody = cleanNote.ifBlank { "Envió un aviso rápido de cómo se siente 💜" }
            Triple(
                "💌 Estado de $sender",
                alertBody,
                "Aviso rápido recibido en Rincón N & K"
            )
        } else {
            val bodyText = if (cleanNote.isNotBlank()) {
                "$NEW_NOTE_NOTIFICATION_TEXT\n${card.senderLabel}: ${cleanNote.take(120)}"
            } else {
                NEW_NOTE_NOTIFICATION_TEXT
            }
            Triple(
                "Rincón N & K",
                bodyText,
                "Tienes un mensaje privado nuevo"
            )
        }

        val uniqueId = if (card.id.isNotBlank()) {
            NOTIFICATION_ID + (card.id.hashCode() and 0x0FFF)
        } else {
            NOTIFICATION_ID
        }

        showLoveCornerHighPriorityAlert(
            context = context,
            notificationId = uniqueId,
            title = title,
            body = body,
            publicText = publicText
        )
    }

    private fun showLoveCornerHighPriorityAlert(
        context: Context,
        notificationId: Int,
        title: String,
        body: String,
        publicText: String
    ) {
        if (!hasNotificationPermission(context)) return

        runCatching {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(manager)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_LOVE_CORNER
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationId,
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_shortcut_hard_day)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(
                    NotificationCompat.BigTextStyle()
                        .bigText(body)
                )
                .setPublicVersion(
                    NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.drawable.ic_shortcut_hard_day)
                        .setContentTitle("EndoCare")
                        .setContentText(publicText)
                        .build()
                )
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setCategory(NotificationCompat.CATEGORY_MESSAGE)
                .setDefaults(NotificationCompat.DEFAULT_ALL)
                .setVibrate(longArrayOf(0L, 260L, 120L, 260L))
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            manager.notify(notificationId, notification)
        }.onFailure { err ->
            Log.w(TAG, "Unable to show Love Corner notification: ${err.message}")
        }
    }

    fun scheduleOneMinuteCheck(context: Context, immediate: Boolean = false) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val builder = OneTimeWorkRequestBuilder<LoveCornerCheckWorker>()
                .setConstraints(constraints)

            if (!immediate) {
                builder.setInitialDelay(ONE_MINUTE_INTERVAL_MINUTES, TimeUnit.MINUTES)
            }

            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                ONE_MINUTE_WORK_NAME,
                ExistingWorkPolicy.REPLACE,
                builder.build()
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to enqueue 1-minute Love Corner worker: ${err.message}")
        }
    }

    fun schedulePeriodicCheck(context: Context) {
        runCatching {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<LoveCornerCheckWorker>(
                15,
                TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()

            WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        }.onFailure { err ->
            Log.w(TAG, "Unable to enqueue periodic Love Corner worker: ${err.message}")
        }
    }

    private fun ensureChannel(manager: NotificationManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            val audioAttributes = AudioAttributes.Builder()
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .build()
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Rincón N & K",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Avisos cuando recibes un nuevo dibujo o nota especial"
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 220L, 120L, 220L)
                enableLights(true)
                setSound(soundUri, audioAttributes)
            }
            manager.createNotificationChannel(channel)
        }
    }
}
