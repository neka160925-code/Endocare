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
import com.example.data.EndoCareRepository
import com.example.model.EndoDate
import com.example.model.MedicalAppointment
import com.example.model.MedicationReminder
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.Locale
import java.util.concurrent.TimeUnit

object ReminderScheduler {

    private const val DAILY_SYNC_WORK_NAME = "endocare_reminder_sync_work"

    fun syncAll(context: Context, reminders: List<MedicationReminder>) {
        reminders.forEach { reminder ->
            if (reminder.enabled) {
                scheduleSingle(context, reminder, forceNextDay = false)
            } else {
                cancelSingle(context, reminder.id)
            }
        }
        ensureWorkManagerFallback(context, reminders.any { it.enabled })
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
        val wm = WorkManager.getInstance(context)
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

class ReminderSyncWorker(
    appContext: Context,
    params: WorkerParameters
) : Worker(appContext, params) {
    override fun doWork(): Result {
        return try {
            val repo = EndoCareRepository(applicationContext)
            val reminders = runBlocking { repo.remindersFlow.first() }
            val appointments = runBlocking { repo.appointmentsFlow.first() }
            reminders.filter { it.enabled }.forEach {
                ReminderScheduler.scheduleSingle(applicationContext, it, forceNextDay = false)
            }
            appointments.filter { it.reminderEnabled }.forEach {
                ReminderScheduler.scheduleAppointment(applicationContext, it)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}
