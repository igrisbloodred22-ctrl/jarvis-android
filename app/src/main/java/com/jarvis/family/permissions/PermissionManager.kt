package com.jarvis.family.permissions

import android.Manifest
import android.app.AlarmManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.content.ContextCompat

object AppPermissions {
    val MICROPHONE = arrayOf(Manifest.permission.RECORD_AUDIO)

    fun contacts(): Array<String> = arrayOf(Manifest.permission.READ_CONTACTS)

    fun mediaAudio(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) arrayOf(Manifest.permission.READ_MEDIA_AUDIO)
        else arrayOf(Manifest.permission.READ_EXTERNAL_STORAGE)

    fun notifications(): Array<String> =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) arrayOf(Manifest.permission.POST_NOTIFICATIONS)
        else emptyArray()

    fun explanation(permission: String): String = when (permission) {
        Manifest.permission.RECORD_AUDIO ->
            "Microphone access is used only when you tap Listen or explicitly enable background wake-word listening. JARVIS never stores or uploads your conversations; speech recognition is handled by Android's on-device or system speech service."
        Manifest.permission.READ_CONTACTS ->
            "Contacts access lets you link family members and resolve phrases such as \"Call Dad\". Contacts stay on your phone and are never transmitted by this app."
        Manifest.permission.POST_NOTIFICATIONS ->
            "Notification permission is needed to show your scheduled reminders and the persistent notice while background listening is active."
        Manifest.permission.READ_MEDIA_AUDIO, Manifest.permission.READ_EXTERNAL_STORAGE ->
            "Audio access lets JARVIS browse and play music already stored on this device. No music is downloaded."
        Manifest.permission.SCHEDULE_EXACT_ALARM ->
            "Exact alarm permission allows reminders to fire at the precise minute you requested. Without it, Android may delay alarms."
        else -> "This permission is required for the requested feature."
    }
}

class PermissionManager(private val context: Context) {
    fun isGranted(permission: String): Boolean =
        ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED

    fun allGranted(permissions: Array<String>): Boolean = permissions.all { isGranted(it) }

    fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        val alarm = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        return alarm.canScheduleExactAlarms()
    }

    fun missingPermissions(permissions: Array<String>): List<String> = permissions.filterNot { isGranted(it) }
}
