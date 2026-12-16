package com.example.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import com.example.data.EndoCareRepository
import com.example.model.EndoDate
import com.example.model.MedicalAppointment
import com.example.model.MedicationReminder
import com.example.model.ReminderCategory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val DAILY_SYNC_WORK_NAME = "endocare_reminder_sync_work"
    private const val GENTLE_WORK_PREFIX = "endocare_gentle_reminder_"

    fun gentleWorkName(reminderId: String): String = "$GENTLE_WORK_PREFIX$reminderId"

    fun syncAll(context: Context, reminders: List<MedicationReminder>) {
        reminders.forEach { reminder ->
            if (!reminder.enabled) {
                cancelSingle(context, reminder.id)
            } else if (reminder.intervalHours > 0) {
                cancelAlarmOnly(context, reminder.id)
                scheduleGentleWork(context, reminder)
            } else {
                cancelWorkOnly(context, reminder.id)
                scheduleSingle(context, reminder, forceNextDay = false)
            }
        }
        ensureWorkManagerFallback(context, reminders.any { it.enabled && it.intervalHours <= 0 })
    }

    fun syncAllAppointments(context: Context, appointments: List<MedicalAppointment>) {
        appointments.forEach { appt ->
            if (appt.reminderEnabled) {
                scheduleAppointment(context, appt)
            } else {
                cancelAppointment(context, appt.id)
            }
        }
    }

    fun scheduleGentleWork(context: Context, reminder: MedicationReminder) {
        val hours = reminder.intervalHours.coerceIn(1, 24).toLong()
        val data = workDataOf(
            GentleReminderWorker.KEY_REMINDER_ID to reminder.id,
            GentleReminderWorker.KEY_TITLE to reminder.title,
            GentleReminderWorker.KEY_CATEGORY to reminder.category.name
        )
        val request = PeriodicWorkRequestBuilder<GentleReminderWorker>(hours, TimeUnit.HOURS)
            .setInitialDelay(hours, TimeUnit.HOURS)
            .setInputData(data)
            .build()
        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            gentleWorkName(reminder.id),
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    fun scheduleSingle(
        context: Context,
        reminder: MedicationReminder,
        forceNextDay: Boolean = false
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_KIND, ReminderReceiver.KIND_MEDICATION)
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderReceiver.EXTRA_REMINDER_TITLE, reminder.title)
            putExtra(ReminderReceiver.EXTRA_HOUR, reminder.hour)
            putExtra(ReminderReceiver.EXTRA_MINUTE, reminder.minute)
        }

        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminder.id.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val now = Calendar.getInstance()
        val trigger = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, reminder.hour)
            set(Calendar.MINUTE, reminder.minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            if (forceNextDay || timeInMillis <= now.timeInMillis) {
                add(Calendar.DAY_OF_MONTH, 1)
            }
        }

        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            trigger.timeInMillis,
            pendingIntent
        )
    }

    fun scheduleAppointment(context: Context, appt: MedicalAppointment) {
        val parsedDate = EndoDate.parse(appt.dateIso) ?: return
        val apptCal = Calendar.getInstance().apply {
            clear()
            set(parsedDate.year, parsedDate.month - 1, parsedDate.day, appt.hour, appt.minute, 0)
        }
        val triggerMillis = apptCal.timeInMillis - appt.leadMinutes * 60_000L
        val nowMillis = System.currentTimeMillis()
        if (apptCal.timeInMillis <= nowMillis) return
        val effectiveTrigger = if (triggerMillis <= nowMillis) nowMillis + 5_000L else triggerMillis

        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val timeFormatted = String.format(Locale.US, "%02d:%02d", appt.hour, appt.minute)
        val subtitle = "${parsedDate.formattedShortSpanish()} a las $timeFormatted"
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderReceiver.EXTRA_KIND, ReminderReceiver.KIND_APPOINTMENT)
            putExtra(ReminderReceiver.EXTRA_REMINDER_ID, appt.id)
            putExtra(ReminderReceiver.EXTRA_REMINDER_TITLE, appt.title)
            putExtra(ReminderReceiver.EXTRA_APPOINTMENT_SUBTITLE, subtitle)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            "appt_${appt.id}".hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.setAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            effectiveTrigger,
            pendingIntent
        )
    }

    fun cancelSingle(context: Context, reminderId: String) {
        cancelAlarmOnly(context, reminderId)
        cancelWorkOnly(context, reminderId)
    }

    private fun cancelAlarmOnly(context: Context, reminderId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            reminderId.hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun cancelWorkOnly(context: Context, reminderId: String) {
        runCatching {
            WorkManager.getInstance(context.applicationContext)
                .cancelUniqueWork(gentleWorkName(reminderId))
        }
    }

    fun cancelAppointment(context: Context, appointmentId: String) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            "appt_$appointmentId".hashCode(),
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    private fun ensureWorkManagerFallback(context: Context, hasEnabled: Boolean) {
        val wm = WorkManager.getInstance(context.applicationContext)
        if (hasEnabled) {
            val request = PeriodicWorkRequestBuilder<ReminderSyncWorker>(12, TimeUnit.HOURS).build()
            wm.enqueueUniquePeriodicWork(
                DAILY_SYNC_WORK_NAME,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } else {
            wm.cancelUniqueWork(DAILY_SYNC_WORK_NAME)
        }
    }
}

class GentleReminderWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        val reminderId = inputData.getString(KEY_REMINDER_ID).orEmpty()
        if (reminderId.isBlank()) return Result.success()
        val repo = EndoCareRepository(applicationContext)
        val active = runBlocking {
            repo.remindersFlow.first().firstOrNull { it.id == reminderId && it.enabled }
        } ?: return Result.success()

        val title = active.title.ifBlank {
            inputData.getString(KEY_TITLE) ?: active.category.defaultTitle
        }
        val categoryName = inputData.getString(KEY_CATEGORY).orEmpty()
        val category = ReminderCategory.entries.firstOrNull { it.name == categoryName }
            ?: active.category

        if (LoveCornerNotificationHelper.hasNotificationPermission(applicationContext)) {
            ReminderReceiver.showLocalNotification(
                context = applicationContext,
                notificationKey = "gentle_${active.id}",
                contentTitle = "EndoCare · ${category.label}",
                contentText = title,
                publicText = "Tienes un recordatorio amable de autocuidado"
            )
        }
        return Result.success()
    }

    companion object {
        const val KEY_REMINDER_ID = "reminder_id"
        const val KEY_TITLE = "reminder_title"
        const val KEY_CATEGORY = "reminder_category"
    }
}

class ReminderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            val repo = EndoCareRepository(applicationContext)
            val reminders = runBlocking { repo.remindersFlow.first() }
            val appointments = runBlocking { repo.appointmentsFlow.first() }
            ReminderScheduler.syncAll(applicationContext, reminders)
            appointments.filter { it.reminderEnabled }.forEach {
                ReminderScheduler.scheduleAppointment(applicationContext, it)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
