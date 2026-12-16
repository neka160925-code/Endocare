package com.example.reminders

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import com.example.MainActivity
import com.example.R
import com.example.data.EndoCareRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val pendingResult = goAsync()
            CoroutineScope(Dispatchers.IO).launch {
                try {
                    val appContext = context.applicationContext
                    val repo = EndoCareRepository(appContext)
                    val reminders = repo.remindersFlow.first()
                    val appointments = repo.appointmentsFlow.first()
                    ReminderScheduler.syncAll(appContext, reminders)
                    ReminderScheduler.syncAllAppointments(appContext, appointments)
                    LoveCornerNotificationHelper.schedulePeriodicCheck(appContext)
                    LoveCornerNotificationHelper.scheduleOneMinuteCheck(appContext, immediate = true)
                    LoveCornerSyncService.startSafely(appContext)
                } finally {
                    pendingResult.finish()
                }
            }
            return
        }

        val kind = intent.getStringExtra(EXTRA_KIND) ?: KIND_MEDICATION
        if (kind == KIND_APPOINTMENT) {
            val apptId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
            val title = intent.getStringExtra(EXTRA_REMINDER_TITLE)
                ?.ifBlank { "Próxima cita médica" }
                ?: "Próxima cita médica"
            val subtitle = intent.getStringExtra(EXTRA_APPOINTMENT_SUBTITLE)
                ?: "Revisa tus preguntas y reporte clínico en EndoCare"
            showLocalNotification(
                context = context,
                notificationKey = "appt_$apptId",
                contentTitle = "EndoCare · Recordatorio de cita",
                contentText = "$title — $subtitle",
                publicText = "Tienes una cita médica programada"
            )
            return
        }

        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID) ?: return
        val title = intent.getStringExtra(EXTRA_REMINDER_TITLE)
            ?.ifBlank { "Recordatorio de cuidado" }
            ?: "Recordatorio de cuidado"
        val hour = intent.getIntExtra(EXTRA_HOUR, 9)
        val minute = intent.getIntExtra(EXTRA_MINUTE, 0)

        showLocalNotification(
            context = context,
            notificationKey = reminderId,
            contentTitle = "EndoCare · Cuidado diario",
            contentText = title,
            publicText = "Tienes un recordatorio personal pendiente"
        )

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val repo = EndoCareRepository(context.applicationContext)
                val active = repo.remindersFlow.first().firstOrNull { it.id == reminderId && it.enabled }
                if (active != null) {
                    ReminderScheduler.scheduleSingle(
                        context = context.applicationContext,
                        reminder = active.copy(hour = hour, minute = minute),
                        forceNextDay = true
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private fun showLocalNotification(
        context: Context,
        notificationKey: String,
        contentTitle: String,
        contentText: String,
        publicText: String
    ) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(context, manager)

        val openIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPendingIntent = PendingIntent.getActivity(
            context,
            notificationKey.hashCode(),
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(contentTitle)
            .setContentText(contentText)
            .setPublicVersion(
                NotificationCompat.Builder(context, CHANNEL_ID)
                    .setSmallIcon(R.mipmap.ic_launcher)
                    .setContentTitle("EndoCare")
                    .setContentText(publicText)
                    .build()
            )
            .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(contentPendingIntent)
            .build()

        manager.notify(notificationKey.hashCode(), notification)
    }

    companion object {
        const val CHANNEL_ID = "endocare_local_reminders"
        const val EXTRA_KIND = "extra_kind"
        const val KIND_MEDICATION = "med"
        const val KIND_APPOINTMENT = "appt"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_REMINDER_TITLE = "extra_reminder_title"
        const val EXTRA_APPOINTMENT_SUBTITLE = "extra_appt_subtitle"
        const val EXTRA_HOUR = "extra_hour"
        const val EXTRA_MINUTE = "extra_minute"

        fun ensureChannel(context: Context, manager: NotificationManager) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                val channel = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.notification_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply {
                    description = context.getString(R.string.notification_channel_desc)
                }
                manager.createNotificationChannel(channel)
            }
        }

        fun showLocalNotification(
            context: Context,
            notificationKey: String,
            contentTitle: String,
            contentText: String,
            publicText: String
        ) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            ensureChannel(context, manager)

            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                notificationKey.hashCode(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle(contentTitle)
                .setContentText(contentText)
                .setStyle(NotificationCompat.BigTextStyle().bigText(contentText))
                .setPublicVersion(
                    NotificationCompat.Builder(context, CHANNEL_ID)
                        .setSmallIcon(R.mipmap.ic_launcher)
                        .setContentTitle("EndoCare")
                        .setContentText(publicText)
                        .build()
                )
                .setVisibility(NotificationCompat.VISIBILITY_PRIVATE)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            manager.notify(notificationKey.hashCode(), notification)
        }
    }
}
