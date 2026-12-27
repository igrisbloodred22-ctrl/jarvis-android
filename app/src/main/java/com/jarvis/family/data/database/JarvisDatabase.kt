package com.jarvis.family.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.jarvis.family.domain.model.CommandPermission

@Database(
    entities = [
        FamilyProfileEntity::class,
        ContactAliasEntity::class,
        CommandRuleEntity::class,
        ReminderEntity::class,
        VoiceEnrollmentEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class JarvisDatabase : RoomDatabase() {
    abstract fun familyProfileDao(): FamilyProfileDao
    abstract fun contactAliasDao(): ContactAliasDao
    abstract fun commandRuleDao(): CommandRuleDao
    abstract fun reminderDao(): ReminderDao
    abstract fun voiceEnrollmentDao(): VoiceEnrollmentDao

    companion object {
        fun create(context: Context): JarvisDatabase =
            Room.databaseBuilder(context.applicationContext, JarvisDatabase::class.java, "jarvis_family.db")
                .fallbackToDestructiveMigration()
                .build()
    }
}

/** Seeds the owner profile and the default configurable command permission matrix once. */
object DefaultSeed {
    fun ownerProfile() = FamilyProfileEntity(
        id = 1,
        name = "Owner",
        relationship = "Administrator",
        linkedContactId = null,
        linkedContactName = null,
        nicknames = "admin,owner",
        enabled = true,
        isOwner = true,
        voiceEnrolled = false,
        createdAt = System.currentTimeMillis()
    )

    fun defaultCommands(ownerId: Long): List<CommandRuleEntity> {
        val all = listOf(ownerId)
        fun rule(
            id: String, displayName: String, phrases: List<String>, description: String,
            permission: CommandPermission, allowed: List<Long> = all,
            ownerOnly: Boolean = false, confirm: Boolean = false, enabled: Boolean = true
        ) = CommandRuleEntity(
            id = id, displayName = displayName, triggerPhrases = phrases.joinToString(SEP),
            description = description, permissionKey = permission.key,
            allowedProfileIds = allowed.joinToString(SEP) { it.toString() },
            ownerOnly = ownerOnly, requiresConfirmation = confirm, enabled = enabled
        )

        return listOf(
            rule(
                "tell_time", "Tell time and date",
                listOf("what time is it", "tell me the time", "current time", "what's the time", "what date is it", "today's date", "tell me the date"),
                "Reports the current local time and date.", CommandPermission.TIME
            ),
            rule(
                "call_contact", "Call a saved contact",
                listOf("call ", "dial ", "phone ", "ring "),
                "Resolves a saved contact or nickname, confirms verbally, then opens the dialler.",
                CommandPermission.CALL_CONTACTS, confirm = true
            ),
            rule(
                "play_music", "Play music",
                listOf("play music", "play song", "play ", "put on music", "start music", "resume music"),
                "Plays local audio or a matching song title from the device library.",
                CommandPermission.MUSIC
            ),
            rule(
                "pause_music", "Pause music",
                listOf("pause music", "pause playback", "pause the song", "pause"),
                "Pauses current playback.", CommandPermission.MUSIC
            ),
            rule(
                "stop_music", "Stop music",
                listOf("stop music", "stop playback", "stop the song"),
                "Stops playback and clears the queue.", CommandPermission.MUSIC
            ),
            rule(
                "next_song", "Next song",
                listOf("next song", "next track", "skip song", "skip track"),
                "Skips to the next local track.", CommandPermission.MUSIC
            ),
            rule(
                "previous_song", "Previous song",
                listOf("previous song", "previous track", "last song", "go back a track"),
                "Returns to the previous local track.", CommandPermission.MUSIC
            ),
            rule(
                "create_reminder", "Create a reminder",
                listOf("remind me", "set a reminder", "create a reminder", "add a reminder", "schedule a reminder"),
                "Schedules a local alarm notification with an exact time when permitted.",
                CommandPermission.REMINDER
            ),
            rule(
                "show_reminders", "Show reminders",
                listOf("show my reminders", "list reminders", "what are my reminders", "read reminders"),
                "Reads the next upcoming local reminders.", CommandPermission.REMINDER
            ),
            rule(
                "cancel_reminder", "Cancel a reminder",
                listOf("cancel my reminder", "cancel reminder", "delete reminder"),
                "Cancels the nearest upcoming reminder or the one matching its title.",
                CommandPermission.REMINDER, confirm = true
            ),
            rule(
                "calculate", "Calculate",
                listOf("calculate", "what is", "compute"),
                "Evaluates a safe arithmetic expression locally.", CommandPermission.CALCULATION
            ),
            rule(
                "diagnostics", "Device diagnostics",
                listOf("device diagnostics", "system status", "battery status", "diagnostics"),
                "Reports local battery, storage and assistant status. FRIDAY gives more detail.",
                CommandPermission.DIAGNOSTICS
            ),
            rule(
                "switch_assistant", "Switch assistant",
                listOf("switch to jarvis", "switch to friday", "activate friday", "activate jarvis", "return control to jarvis"),
                "Switches between JARVIS and FRIDAY. Both share the same permission engine.",
                CommandPermission.SWITCH_ASSISTANT
            ),
            rule(
                "advanced_ai", "Advanced technical request",
                listOf("analyze", "analyze this", "explain", "troubleshoot", "technical problem", "write code"),
                "FRIDAY routes advanced requests to the optional configured AI provider or local deterministic analysis.",
                CommandPermission.ADVANCED_AI
            ),
            rule(
                "change_settings", "Change settings",
                listOf("change settings", "open settings", "change voice", "change language"),
                "Administrative settings; requires owner and device authentication.",
                CommandPermission.SETTINGS, ownerOnly = true, confirm = true
            ),
            rule(
                "manage_family", "Manage family",
                listOf("manage family", "add family member", "remove family member", "delete profile"),
                "Administrative family management; requires owner and device authentication.",
                CommandPermission.MANAGE_FAMILY, ownerOnly = true, confirm = true
            )
        )
    }
}
