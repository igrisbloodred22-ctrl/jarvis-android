package com.jarvis.family.data.datastore

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.jarvis.family.domain.model.AccentStyle
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.ThemeMode
import com.jarvis.family.domain.model.UnknownSpeakerPolicy
import com.jarvis.family.domain.model.VoiceGenderPreference
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import java.util.Locale

private val Context.jarvisDataStore: DataStore<Preferences> by preferencesDataStore(name = "jarvis_settings")

class PreferencesManager(private val context: Context) {
    private object Keys {
        val ACTIVE_ASSISTANT = stringPreferencesKey("active_assistant")
        val ACTIVE_PROFILE_ID = longPreferencesKey("active_profile_id")
        val ADMIN_PIN_CONFIGURED = booleanPreferencesKey("admin_pin_configured")
        val SPEECH_LANGUAGE = stringPreferencesKey("speech_language")

        val JARVIS_VOICE = stringPreferencesKey("jarvis_voice")
        val JARVIS_GENDER = stringPreferencesKey("jarvis_gender")
        val JARVIS_RATE = floatPreferencesKey("jarvis_rate")
        val JARVIS_PITCH = floatPreferencesKey("jarvis_pitch")
        val JARVIS_WAKE = stringPreferencesKey("jarvis_wake")

        val FRIDAY_VOICE = stringPreferencesKey("friday_voice")
        val FRIDAY_GENDER = stringPreferencesKey("friday_gender")
        val FRIDAY_RATE = floatPreferencesKey("friday_rate")
        val FRIDAY_PITCH = floatPreferencesKey("friday_pitch")
        val FRIDAY_WAKE = stringPreferencesKey("friday_wake")

        val BACKGROUND_LISTENING = booleanPreferencesKey("background_listening")
        val RECOGNITION_TIMEOUT = intPreferencesKey("recognition_timeout")
        val SOUND_FEEDBACK = booleanPreferencesKey("sound_feedback")

        val UNKNOWN_SPEAKER_POLICY = stringPreferencesKey("unknown_speaker_policy")
        val REQUIRE_AUTH_SENSITIVE = booleanPreferencesKey("require_auth_sensitive")
        val USE_BIOMETRIC = booleanPreferencesKey("use_biometric")

        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_STYLE = stringPreferencesKey("accent_style")
        val REDUCED_MOTION = booleanPreferencesKey("reduced_motion")

        val REMINDER_SOUND = booleanPreferencesKey("reminder_sound")
        val REMINDER_VIBRATE = booleanPreferencesKey("reminder_vibrate")
        val DEFAULT_REMINDER_MINUTES = intPreferencesKey("default_reminder_minutes")

        val MUSIC_SHUFFLE = booleanPreferencesKey("music_shuffle")
        val MUSIC_REPEAT = booleanPreferencesKey("music_repeat")
        val IMPORTED_AUDIO = stringSetPreferencesKey("imported_audio_uris")

        val AI_ENDPOINT = stringPreferencesKey("ai_endpoint")
        val AI_MODEL = stringPreferencesKey("ai_model")
    }

    val activeAssistant: Flow<AssistantId> = context.jarvisDataStore.data.map { p ->
        if (p[Keys.ACTIVE_ASSISTANT] == "FRIDAY") AssistantId.FRIDAY else AssistantId.JARVIS
    }
    val activeProfileId: Flow<Long> = context.jarvisDataStore.data.map { p -> p[Keys.ACTIVE_PROFILE_ID] ?: 1L }
    val adminPinConfigured: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.ADMIN_PIN_CONFIGURED] ?: false }
    val speechLanguage: Flow<String> = context.jarvisDataStore.data.map { p ->
        p[Keys.SPEECH_LANGUAGE] ?: Locale.getDefault().toLanguageTag()
    }

    fun voiceName(assistant: AssistantId): Flow<String?> = context.jarvisDataStore.data.map { p ->
        p[if (assistant == AssistantId.JARVIS) Keys.JARVIS_VOICE else Keys.FRIDAY_VOICE]
    }
    fun voiceGender(assistant: AssistantId): Flow<VoiceGenderPreference> = context.jarvisDataStore.data.map { p ->
        VoiceGenderPreference.fromKey(
            p[if (assistant == AssistantId.JARVIS) Keys.JARVIS_GENDER else Keys.FRIDAY_GENDER]
                ?: if (assistant == AssistantId.JARVIS) "male" else "female"
        )
    }
    fun voiceRate(assistant: AssistantId): Flow<Float> = context.jarvisDataStore.data.map { p ->
        p[if (assistant == AssistantId.JARVIS) Keys.JARVIS_RATE else Keys.FRIDAY_RATE]
            ?: if (assistant == AssistantId.JARVIS) 0.94f else 1.0f
    }
    fun voicePitch(assistant: AssistantId): Flow<Float> = context.jarvisDataStore.data.map { p ->
        p[if (assistant == AssistantId.JARVIS) Keys.JARVIS_PITCH else Keys.FRIDAY_PITCH]
            ?: if (assistant == AssistantId.JARVIS) 0.92f else 1.08f
    }
    fun wakePhrase(assistant: AssistantId): Flow<String> = context.jarvisDataStore.data.map { p ->
        p[if (assistant == AssistantId.JARVIS) Keys.JARVIS_WAKE else Keys.FRIDAY_WAKE]
            ?: if (assistant == AssistantId.JARVIS) "Hey JARVIS" else "Hey FRIDAY"
    }

    val backgroundListening: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.BACKGROUND_LISTENING] ?: false }
    val recognitionTimeout: Flow<Int> = context.jarvisDataStore.data.map { p -> p[Keys.RECOGNITION_TIMEOUT] ?: 8 }
    val soundFeedback: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.SOUND_FEEDBACK] ?: true }

    val unknownSpeakerPolicy: Flow<UnknownSpeakerPolicy> = context.jarvisDataStore.data.map { p ->
        UnknownSpeakerPolicy.fromKey(p[Keys.UNKNOWN_SPEAKER_POLICY] ?: "strict_time")
    }
    val requireAuthForSensitive: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.REQUIRE_AUTH_SENSITIVE] ?: true }
    val useBiometric: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.USE_BIOMETRIC] ?: true }

    val themeMode: Flow<ThemeMode> = context.jarvisDataStore.data.map { p -> ThemeMode.fromKey(p[Keys.THEME_MODE] ?: "system") }
    val accentStyle: Flow<AccentStyle> = context.jarvisDataStore.data.map { p -> AccentStyle.fromKey(p[Keys.ACCENT_STYLE] ?: "cyan") }
    val reducedMotion: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.REDUCED_MOTION] ?: false }

    val reminderSound: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.REMINDER_SOUND] ?: true }
    val reminderVibrate: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.REMINDER_VIBRATE] ?: true }
    val defaultReminderMinutes: Flow<Int> = context.jarvisDataStore.data.map { p -> p[Keys.DEFAULT_REMINDER_MINUTES] ?: 30 }

    val musicShuffle: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.MUSIC_SHUFFLE] ?: false }
    val musicRepeat: Flow<Boolean> = context.jarvisDataStore.data.map { p -> p[Keys.MUSIC_REPEAT] ?: false }
    val importedAudioUris: Flow<Set<String>> = context.jarvisDataStore.data.map { p -> p[Keys.IMPORTED_AUDIO] ?: emptySet() }

    val aiEndpoint: Flow<String> = context.jarvisDataStore.data.map { p -> p[Keys.AI_ENDPOINT] ?: "" }
    val aiModel: Flow<String> = context.jarvisDataStore.data.map { p -> p[Keys.AI_MODEL] ?: "gpt-4o-mini" }

    suspend fun setActiveAssistant(assistant: AssistantId) = edit(Keys.ACTIVE_ASSISTANT, assistant.name)
    suspend fun setActiveProfileId(id: Long) = edit(Keys.ACTIVE_PROFILE_ID, id)
    suspend fun setAdminPinConfigured(value: Boolean) = edit(Keys.ADMIN_PIN_CONFIGURED, value)
    suspend fun setSpeechLanguage(tag: String) = edit(Keys.SPEECH_LANGUAGE, tag)

    suspend fun setVoiceName(assistant: AssistantId, value: String?) {
        val key = if (assistant == AssistantId.JARVIS) Keys.JARVIS_VOICE else Keys.FRIDAY_VOICE
        context.jarvisDataStore.edit { p ->
            if (value == null) p.remove(key) else p[key] = value
        }
    }
    suspend fun setVoiceGender(assistant: AssistantId, value: VoiceGenderPreference) =
        edit(if (assistant == AssistantId.JARVIS) Keys.JARVIS_GENDER else Keys.FRIDAY_GENDER, value.key)
    suspend fun setVoiceRate(assistant: AssistantId, value: Float) =
        edit(if (assistant == AssistantId.JARVIS) Keys.JARVIS_RATE else Keys.FRIDAY_RATE, value)
    suspend fun setVoicePitch(assistant: AssistantId, value: Float) =
        edit(if (assistant == AssistantId.JARVIS) Keys.JARVIS_PITCH else Keys.FRIDAY_PITCH, value)
    suspend fun setWakePhrase(assistant: AssistantId, value: String) =
        edit(if (assistant == AssistantId.JARVIS) Keys.JARVIS_WAKE else Keys.FRIDAY_WAKE, value)

    suspend fun setBackgroundListening(value: Boolean) = edit(Keys.BACKGROUND_LISTENING, value)
    suspend fun setRecognitionTimeout(seconds: Int) = edit(Keys.RECOGNITION_TIMEOUT, seconds)
    suspend fun setSoundFeedback(value: Boolean) = edit(Keys.SOUND_FEEDBACK, value)

    suspend fun setUnknownSpeakerPolicy(value: UnknownSpeakerPolicy) = edit(Keys.UNKNOWN_SPEAKER_POLICY, value.key)
    suspend fun setRequireAuthForSensitive(value: Boolean) = edit(Keys.REQUIRE_AUTH_SENSITIVE, value)
    suspend fun setUseBiometric(value: Boolean) = edit(Keys.USE_BIOMETRIC, value)

    suspend fun setThemeMode(value: ThemeMode) = edit(Keys.THEME_MODE, value.key)
    suspend fun setAccentStyle(value: AccentStyle) = edit(Keys.ACCENT_STYLE, value.key)
    suspend fun setReducedMotion(value: Boolean) = edit(Keys.REDUCED_MOTION, value)

    suspend fun setReminderSound(value: Boolean) = edit(Keys.REMINDER_SOUND, value)
    suspend fun setReminderVibrate(value: Boolean) = edit(Keys.REMINDER_VIBRATE, value)
    suspend fun setDefaultReminderMinutes(value: Int) = edit(Keys.DEFAULT_REMINDER_MINUTES, value)

    suspend fun setMusicShuffle(value: Boolean) = edit(Keys.MUSIC_SHUFFLE, value)
    suspend fun setMusicRepeat(value: Boolean) = edit(Keys.MUSIC_REPEAT, value)
    suspend fun addImportedAudioUri(uri: String) {
        context.jarvisDataStore.edit { p ->
            val current = p[Keys.IMPORTED_AUDIO]?.toMutableSet() ?: mutableSetOf()
            current.add(uri)
            p[Keys.IMPORTED_AUDIO] = current
        }
    }
    suspend fun removeImportedAudioUri(uri: String) {
        context.jarvisDataStore.edit { p ->
            val current = p[Keys.IMPORTED_AUDIO]?.toMutableSet() ?: mutableSetOf()
            current.remove(uri)
            p[Keys.IMPORTED_AUDIO] = current
        }
    }

    suspend fun setAiEndpoint(value: String) = edit(Keys.AI_ENDPOINT, value)
    suspend fun setAiModel(value: String) = edit(Keys.AI_MODEL, value)

    suspend fun clearAll() {
        context.jarvisDataStore.edit { it.clear() }
    }

    private suspend fun <T> edit(key: Preferences.Key<T>, value: T) {
        context.jarvisDataStore.edit { it[key] = value }
    }

    suspend fun currentAssistant(): AssistantId = activeAssistant.first()
    suspend fun currentProfileId(): Long = activeProfileId.first()
    suspend fun currentLanguage(): String = speechLanguage.first()
    suspend fun currentTimeout(): Int = recognitionTimeout.first()
    suspend fun currentSoundFeedback(): Boolean = soundFeedback.first()
    suspend fun currentPolicy(): UnknownSpeakerPolicy = unknownSpeakerPolicy.first()
    suspend fun currentRequireAuth(): Boolean = requireAuthForSensitive.first()
    suspend fun currentUseBiometric(): Boolean = useBiometric.first()
    suspend fun currentAiEndpoint(): String = aiEndpoint.first()
    suspend fun currentAiModel(): String = aiModel.first()
}
