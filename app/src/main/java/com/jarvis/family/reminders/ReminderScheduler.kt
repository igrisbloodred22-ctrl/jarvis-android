package com.jarvis.family.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.jarvis.family.domain.model.Reminder
import com.jarvis.family.permissions.PermissionManager

sealed interface SchedulingResult {
    data class Scheduled(val exact: Boolean, val message: String) : SchedulingResult
    data class Failed(val reason: String) : SchedulingResult
}

/** Schedules real Android alarms; reports honestly whether exact timing was granted. */
object ReminderScheduler {
    fun alarmIntent(context: Context, reminder: Reminder, sound: Boolean, vibrate: Boolean): PendingIntent {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            putExtra(ReminderNotifier.EXTRA_REMINDER_ID, reminder.id)
            putExtra(ReminderNotifier.EXTRA_TITLE, reminder.title)
            putExtra("sound", sound)
            putExtra("vibrate", vibrate)
        }
        return PendingIntent.getBroadcast(
            context, reminder.id.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    fun schedule(
        context: Context,
        reminder: Reminder,
        sound: Boolean = true,
        vibrate: Boolean = true
    ): SchedulingResult {
        val permissions = PermissionManager(context)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !permissions.isGranted(android.Manifest.permission.POST_NOTIFICATIONS)
        ) {
            return SchedulingResult.Failed(
                "Notification permission is off. Enable notifications so the reminder can alert you."
            )
        }
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val pi = alarmIntent(context, reminder, sound, vibrate)
        val exactPermitted = permissions.canScheduleExactAlarms()
        return try {
            if (exactPermitted) {
                alarm.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.scheduledAtMillis, pi)
                SchedulingResult.Scheduled(true, "Reminder scheduled for the exact time.")
            } else {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.scheduledAtMillis, pi)
                SchedulingResult.Scheduled(
                    false,
                    "Reminder scheduled, but Android may delay it because exact-alarm permission is not granted."
                )
            }
        } catch (_: SecurityException) {
            runCatching {
                alarm.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, reminder.scheduledAtMillis, pi)
                SchedulingResult.Scheduled(false, "Exact alarms unavailable; alarm scheduled in standard mode.")
            }.getOrElse { SchedulingResult.Failed("Android refused to schedule the alarm: ${it.message}") }
        }
    }

    fun cancel(context: Context, reminderId: Long) {
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        val intent = Intent(context, ReminderReceiver::class.java)
        val pi = PendingIntent.getBroadcast(
            context, reminderId.toInt(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarm.cancel(pi)
    }

    fun rescheduleAll(context: Context, reminders: List<Reminder>, sound: Boolean, vibrate: Boolean) {
        ReminderNotifier.createChannel(context)
        reminders.filter { it.status == "SCHEDULED" }.forEach { schedule(context, it, sound, vibrate) }
    }
}
