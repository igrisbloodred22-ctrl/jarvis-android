package com.jarvis.family.ui.reminders

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.domain.model.Reminder
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.settings.SettingsTopBar
import com.jarvis.family.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.launch
import java.util.Calendar

@Composable
fun RemindersScreen(
    viewModel: RemindersViewModel,
    onBack: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val prefs = viewModel.container.prefs
    val all by viewModel.reminders.collectAsState(emptyList())
    val status by viewModel.status.collectAsState("")
    val sound by prefs.reminderSound.collectAsState(true)
    val vibrate by prefs.reminderVibrate.collectAsState(true)
    val lifecycleOwner = LocalLifecycleOwner.current
    var resumeTick by remember { mutableStateOf(0) }
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) resumeTick++
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }
    // Re-read live OS permission state each time the user returns from Android settings.
    val exact = remember(resumeTick) { viewModel.container.permissions.canScheduleExactAlarms() }
    val notificationsGranted = remember(resumeTick) {
        viewModel.container.permissions.allGranted(AppPermissions.notifications())
    }
    var title by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf<Reminder?>(null) }

    val calendar = remember { Calendar.getInstance() }
    fun pickDateTime(onPicked: (Long) -> Unit) {
        DatePickerDialog(context, { _, year, month, day ->
            TimePickerDialog(context, { _, hour, minute ->
                calendar.set(year, month, day, hour, minute, 0)
                onPicked(calendar.timeInMillis)
            }, calendar.get(Calendar.HOUR_OF_DAY), calendar.get(Calendar.MINUTE), false).show()
        }, calendar.get(Calendar.YEAR), calendar.get(Calendar.MONTH), calendar.get(Calendar.DAY_OF_MONTH)).show()
    }

    val upcoming = all.filter { it.status == "SCHEDULED" }
    val history = all.filterNot { it.status == "SCHEDULED" }

    Column(Modifier.fillMaxWidth()) {
        SettingsTopBar("F. Reminders", onBack)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item {
                HolographicCard {
                    SectionTitle("Schedule a reminder", accent = palette.accent)
                    if (!notificationsGranted) {
                        Text("Notifications are off. Enable them to see reminder alerts.", color = palette.warning, fontSize = 11.sp)
                        TextButton(onClick = {
                            onRequestPermissions(AppPermissions.notifications())
                            runCatching { context.startActivity(viewModel.notificationSettingsIntent()) }
                        }) { Text("Enable notifications") }
                    }
                    if (!exact) {
                        Text("Exact alarm permission is not granted; Android may delay alarms. Grant it for precise timing.",
                            color = palette.warning, fontSize = 11.sp)
                        TextButton(onClick = {
                            viewModel.exactAlarmSettingsIntent()?.let { runCatching { context.startActivity(it) } }
                        }) { Text("Grant exact alarm permission") }
                    }
                    OutlinedTextField(value = title, onValueChange = { title = it },
                        label = { Text("Reminder title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    Row {
                        Button(onClick = {
                            pickDateTime { millis ->
                                viewModel.createReminder(title.ifBlank { "JARVIS reminder" }, millis, editing)
                                title = ""; editing = null
                            }
                        }) { Text(if (editing == null) "Pick date & time" else "Update time") }
                        if (editing != null) {
                            TextButton(onClick = { editing = null; title = "" }) { Text("Cancel edit") }
                        }
                    }
                    if (status.isNotBlank()) Text(status, color = palette.success, fontSize = 12.sp)
                    Text("Voice: \"Remind me to study at 6 PM\", \"Reminder in 30 minutes\".",
                        color = palette.textSecondary, fontSize = 11.sp)
                }
            }
            item {
                HolographicCard {
                    SectionTitle("Notification preferences", accent = palette.accent)
                    val scope = androidx.compose.runtime.rememberCoroutineScope()
                    SettingToggle("Reminder sound", "Play a tone when a reminder fires", sound,
                        onCheckedChange = { scope.launch { prefs.setReminderSound(it) } })
                    SettingToggle("Vibrate", "Vibrate when a reminder fires", vibrate,
                        onCheckedChange = { scope.launch { prefs.setReminderVibrate(it) } })
                }
            }
            item { Text("UPCOMING (${upcoming.size})", color = palette.accent, fontSize = 12.sp) }
            items(upcoming) { r -> ReminderRow(r, exact, onEdit = { editing = r; title = r.title }, onCancel = { viewModel.cancelReminder(r) }, onDelete = { viewModel.deleteReminder(r) }) }
            item { Text("HISTORY (${history.size})", color = palette.textSecondary, fontSize = 12.sp) }
            items(history) { r -> ReminderRow(r, exact, onEdit = null, onCancel = null, onDelete = { viewModel.deleteReminder(r) }) }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }
}

@Composable
private fun ReminderRow(
    reminder: Reminder,
    exactPermission: Boolean,
    onEdit: (() -> Unit)?,
    onCancel: (() -> Unit)?,
    onDelete: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    HolographicCard {
        Text(reminder.title, color = palette.textPrimary, fontSize = 14.sp)
        Text(
            java.text.SimpleDateFormat("EEE, d MMM yyyy · h:mm a", java.util.Locale.getDefault()).format(java.util.Date(reminder.scheduledAtMillis))
                + " · ${reminder.status}${if (reminder.exactScheduled && exactPermission) " · exact" else " · standard alarm"}",
            color = palette.textSecondary, fontSize = 11.sp
        )
        Row {
            if (onEdit != null) TextButton(onClick = onEdit) { Text("Edit") }
            if (onCancel != null) TextButton(onClick = onCancel) { Text("Cancel") }
            TextButton(onClick = onDelete) { Text("Delete") }
        }
    }
}
