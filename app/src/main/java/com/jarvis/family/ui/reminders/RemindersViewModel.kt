package com.jarvis.family.ui.reminders

import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.Reminder
import com.jarvis.family.reminders.ReminderScheduler
import com.jarvis.family.reminders.SchedulingResult
import com.jarvis.family.util.firstOrNull
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class RemindersViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer.get(application)
    val reminders = container.repository.reminders
    val status = MutableStateFlow("")
    val exactPermissionLaunch = MutableStateFlow(false)

    fun createReminder(title: String, scheduledAtMillis: Long, existing: Reminder? = null) = viewModelScope.launch {
        val profileId = container.prefs.currentProfileId()
        val candidate = (existing ?: Reminder(title = title.trim(), scheduledAtMillis = scheduledAtMillis)).copy(
            title = title.trim(),
            scheduledAtMillis = scheduledAtMillis,
            status = "SCHEDULED",
            profileId = profileId.takeIf { it != 0L }
        )
        if (scheduledAtMillis <= System.currentTimeMillis()) {
            status.value = "Choose a time in the future."
            return@launch
        }
        val result = ReminderScheduler.schedule(
            container.appContext,
            candidate,
            sound = container.prefs.reminderSound.valueOr(true),
            vibrate = container.prefs.reminderVibrate.valueOr(true)
        )
        when (result) {
            is SchedulingResult.Failed -> status.value = "Not scheduled. ${result.reason}"
            is SchedulingResult.Scheduled -> {
                if (existing != null) ReminderScheduler.cancel(container.appContext, existing.id)
                container.repository.upsertReminder(candidate.copy(exactScheduled = result.exact))
                status.value = "Saved. ${result.message}"
            }
        }
    }

    fun cancelReminder(reminder: Reminder) = viewModelScope.launch {
        ReminderScheduler.cancel(container.appContext, reminder.id)
        container.repository.updateReminder(reminder.copy(status = "CANCELLED"))
        status.value = "Reminder cancelled: ${reminder.title}"
    }

    fun deleteReminder(reminder: Reminder) = viewModelScope.launch {
        ReminderScheduler.cancel(container.appContext, reminder.id)
        container.repository.deleteReminder(reminder)
        status.value = "Deleted: ${reminder.title}"
    }

    fun rescheduleAll() = viewModelScope.launch {
        val sound = container.prefs.reminderSound.valueOr(true)
        val vibrate = container.prefs.reminderVibrate.valueOr(true)
        ReminderScheduler.rescheduleAll(container.appContext, container.repository.getScheduledReminders(), sound, vibrate)
        status.value = "Re-registered scheduled alarms with Android."
    }

    fun requestExactAlarmPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            exactPermissionLaunch.value = true
        }
    }

    fun exactAlarmSettingsIntent(): Intent? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S)
            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM)
        else null

    fun notificationSettingsIntent(): Intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
        putExtra(Settings.EXTRA_APP_PACKAGE, container.appContext.packageName)
    }
}

private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.valueOr(default: T): T =
    firstOrNull() ?: default
