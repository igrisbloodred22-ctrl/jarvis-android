package com.jarvis.family.domain.model

enum class AssistantId(val displayName: String, val persona: String) {
    JARVIS("JARVIS", "Calm, respectful, concise technical assistant"),
    FRIDAY("FRIDAY", "Precise, analytical, advanced assistant")
}

enum class AssistantStatus(val label: String) {
    OFFLINE("Offline"),
    ONLINE("Online"),
    LISTENING("Listening"),
    PROCESSING("Processing"),
    SPEAKING("Speaking")
}

enum class CommandPermission(val key: String, val label: String, val ownerAllowedByDefault: Boolean) {
    TIME("time", "Time & date", true),
    MUSIC("music", "Music playback", true),
    REMINDER("reminder", "Reminders", true),
    CALL_CONTACTS("call", "Call contacts", true),
    DIAGNOSTICS("diagnostics", "Device diagnostics", true),
    CALCULATION("calculation", "Calculations", true),
    SWITCH_ASSISTANT("switch_assistant", "Switch assistant", true),
    ADVANCED_AI("advanced_ai", "FRIDAY advanced AI", true),
    SETTINGS("settings", "Change settings", true),
    MANAGE_FAMILY("manage_family", "Manage family & security", true);

    companion object {
        fun fromKey(key: String): CommandPermission? = entries.firstOrNull { it.key == key }
    }
}

enum class UnknownSpeakerPolicy(val key: String, val label: String) {
    STRICT_ONLY_TIME("strict_time", "Strict: time & date only"),
    ALLOW_GUEST_COMMANDS("guest_commands", "Limited: commands enabled for guests"),
    BLOCK_ALL("block_all", "Block all commands");

    companion object {
        fun fromKey(key: String): UnknownSpeakerPolicy = entries.firstOrNull { it.key == key } ?: STRICT_ONLY_TIME
    }
}

enum class VoiceGenderPreference(val key: String, val label: String) {
    MALE("male", "Male"),
    FEMALE("female", "Female"),
    ANY("any", "System default");

    companion object {
        fun fromKey(key: String): VoiceGenderPreference = entries.firstOrNull { it.key == key } ?: ANY
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("system", "Follow system"),
    DARK("dark", "Dark"),
    LIGHT("light", "Light");

    companion object {
        fun fromKey(key: String): ThemeMode = entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class AccentStyle(val key: String, val label: String) {
    CYAN("cyan", "Holographic Cyan"),
    ELECTRIC_BLUE("blue", "Electric Blue"),
    VIOLET("violet", "FRIDAY Violet"),
    AMBER("amber", "Reactor Amber");

    companion object {
        fun fromKey(key: String): AccentStyle = entries.firstOrNull { it.key == key } ?: CYAN
    }
}

data class FamilyProfile(
    val id: Long = 0,
    val name: String,
    val relationship: String,
    val linkedContactId: String? = null,
    val linkedContactName: String? = null,
    val nicknames: List<String> = emptyList(),
    val enabled: Boolean = true,
    val isOwner: Boolean = false,
    val voiceEnrolled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

data class ContactAlias(
    val id: Long = 0,
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val aliases: List<String> = emptyList(),
    val relationship: String? = null
)

data class CommandRule(
    val id: String,
    val displayName: String,
    val triggerPhrases: List<String>,
    val description: String,
    val requiredPermission: CommandPermission,
    val allowedProfileIds: List<Long>,
    val ownerOnly: Boolean,
    val requiresConfirmation: Boolean,
    val enabled: Boolean
)

data class Reminder(
    val id: Long = 0,
    val title: String,
    val scheduledAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val status: String = "SCHEDULED",
    val profileId: Long? = null,
    val exactScheduled: Boolean = false
)

data class MusicTrack(
    val id: String,
    val uri: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumArtUri: String? = null,
    val isLocalImport: Boolean = false
)

data class AssistantVoiceConfig(
    val selectedVoiceName: String? = null,
    val genderPreference: VoiceGenderPreference = VoiceGenderPreference.MALE,
    val rate: Float = 0.94f,
    val pitch: Float = 0.92f,
    val wakePhrase: String = "Hey JARVIS"
)

data class VoiceDescriptor(
    val name: String,
    val locale: String,
    val quality: Int,
    val requiresNetwork: Boolean,
    val inferredGender: VoiceGenderPreference,
    val isHighQuality: Boolean
)

/** Informational, non-biometric acoustic similarity result. Never used to authorize commands. */
data class SpeakerSimilarity(
    val profileId: Long,
    val score: Float,
    val evaluated: Boolean
)

sealed interface CommandOutcome {
    data class Response(val assistant: AssistantId, val text: String, val uiMessage: String = text) : CommandOutcome
    data class ConfirmCall(val contact: ContactAlias, val aliasUsed: String, val question: String) : CommandOutcome
    data class AmbiguousCall(val candidates: List<ContactAlias>, val query: String) : CommandOutcome
    data class ConfirmSensitiveAction(val title: String, val description: String, val pendingCommand: String) : CommandOutcome
    data class SwitchAssistant(val assistant: AssistantId, val reason: String) : CommandOutcome
    data class OpenDialer(val phoneNumber: String, val displayName: String) : CommandOutcome
    data class Navigate(val route: String) : CommandOutcome
    data class Error(val message: String) : CommandOutcome
    data object NoMatch : CommandOutcome
}
