package com.jarvis.family.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderNotifier.EXTRA_REMINDER_ID, -1L)
        val title = intent.getStringExtra(ReminderNotifier.EXTRA_TITLE) ?: "JARVIS reminder"
        val sound = intent.getBooleanExtra("sound", true)
        val vibrate = intent.getBooleanExtra("vibrate", true)
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                ReminderNotifier.show(context, id, title, sound, vibrate)
                if (id > 0) {
                    val repo = com.jarvis.family.di.AppContainer.get(context).repository
                    repo.getReminder(id)?.let { repo.updateReminder(it.copy(status = "DONE")) }
                }
            } finally {
                pending.finish()
            }
        }
    }
}
