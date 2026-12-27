package com.jarvis.family.reminders

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.jarvis.family.di.AppContainer
import com.jarvis.family.util.firstOrNull

class ReminderRescheduleWorker(
    context: Context,
    params: WorkerParameters
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        return try {
            val container = AppContainer.get(applicationContext)
            val sound = container.prefs.reminderSound.valueOr(true)
            val vibrate = container.prefs.reminderVibrate.valueOr(true)
            val reminders = container.repository.getScheduledReminders()
            ReminderScheduler.rescheduleAll(applicationContext, reminders, sound, vibrate)
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }
}

private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.valueOr(default: T): T =
    firstOrNull() ?: default
