package com.jarvis.family.ui.settings

import android.Manifest
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AccentStyle
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantVoiceConfig
import com.jarvis.family.domain.model.ThemeMode
import com.jarvis.family.domain.model.UnknownSpeakerPolicy
import com.jarvis.family.domain.model.VoiceDescriptor
import com.jarvis.family.domain.model.VoiceGenderPreference
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.service.VoiceForegroundService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SettingsViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer.get(application)
    val prefs = container.prefs
    val security = container.security
    val permissions = container.permissions
    val voices: StateFlow<List<VoiceDescriptor>> = MutableStateFlow(emptyList())

    private val _notice = MutableStateFlow("")
    val notice: StateFlow<String> = _notice.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    init { refreshVoices() }

    fun refreshVoices() {
        (voices as MutableStateFlow).value = container.voiceEngine.availableVoices()
    }

    fun setNotice(text: String) { _notice.value = text; _error.value = null }
    fun setError(text: String) { _error.value = text }

    fun setAssistant(assistant: AssistantId) = viewModelScope.launch {
        prefs.setActiveAssistant(assistant)
        setNotice("Active assistant: ${assistant.displayName}. Voice settings and visualizer updated.")
    }

    fun setVoiceName(assistant: AssistantId, name: String?) = viewModelScope.launch {
        prefs.setVoiceName(assistant, name)
        refreshVoices()
        setNotice("${assistant.displayName} voice saved.")
    }
    fun setVoiceGender(assistant: AssistantId, pref: VoiceGenderPreference) = viewModelScope.launch {
        prefs.setVoiceGender(assistant, pref)
        setNotice("${assistant.displayName} gender preference saved.")
    }
    fun setVoiceRate(assistant: AssistantId, value: Float) = viewModelScope.launch { prefs.setVoiceRate(assistant, value) }
    fun setVoicePitch(assistant: AssistantId, value: Float) = viewModelScope.launch { prefs.setVoicePitch(assistant, value) }
    fun setWakePhrase(assistant: AssistantId, value: String) = viewModelScope.launch {
        if (value.isNotBlank()) prefs.setWakePhrase(assistant, value)
    }
    fun setLanguage(tag: String) = viewModelScope.launch {
        prefs.setSpeechLanguage(tag)
        container.voiceEngine.setLanguage(tag)
        setNotice("Speech language set to $tag.")
    }
    fun previewVoice(assistant: AssistantId, config: AssistantVoiceConfig) {
        val selection = container.voiceEngine.speak(
            assistant,
            if (assistant == AssistantId.JARVIS)
                "JARVIS online. All systems nominal. I am at your service."
            else
                "FRIDAY online. Analytical systems ready. Provide your request.",
            config
        )
        setNotice(selection.note)
    }

    fun setBackgroundListening(enabled: Boolean) = viewModelScope.launch {
        if (enabled) {
            if (!permissions.isGranted(Manifest.permission.RECORD_AUDIO)) {
                setError("Microphone permission must be granted before background listening can start.")
                return@launch
            }
            if (!permissions.isGranted(Manifest.permission.POST_NOTIFICATIONS)) {
                setError("Notification permission is required for the persistent foreground-service notification.")
                return@launch
            }
            if (!container.recognition.isAvailable()) {
                setError("Android speech recognition is unavailable on this device.")
                return@launch
            }
            VoiceForegroundService.start(container.appContext)
            prefs.setBackgroundListening(true)
            setNotice("Background wake-word monitoring started. A persistent notification is shown. Locked-screen listening is not guaranteed.")
        } else {
            VoiceForegroundService.stop(container.appContext)
            prefs.setBackgroundListening(false)
            setNotice("Background listening stopped. Manual microphone button remains available.")
        }
    }

    fun setRecognitionTimeout(seconds: Int) = viewModelScope.launch { prefs.setRecognitionTimeout(seconds) }
    fun setSoundFeedback(value: Boolean) = viewModelScope.launch { prefs.setSoundFeedback(value) }
    fun setUnknownSpeakerPolicy(policy: UnknownSpeakerPolicy) = viewModelScope.launch {
        prefs.setUnknownSpeakerPolicy(policy)
        setNotice("Unknown speaker handling: ${policy.label}")
    }
    fun setRequireAuth(value: Boolean) = viewModelScope.launch { prefs.setRequireAuthForSensitive(value) }
    fun setUseBiometric(value: Boolean) = viewModelScope.launch { prefs.setUseBiometric(value) }
    fun setThemeMode(mode: ThemeMode) = viewModelScope.launch { prefs.setThemeMode(mode) }
    fun setAccent(style: AccentStyle) = viewModelScope.launch { prefs.setAccentStyle(style) }
    fun setReducedMotion(value: Boolean) = viewModelScope.launch { prefs.setReducedMotion(value) }
    fun setReminderSound(value: Boolean) = viewModelScope.launch { prefs.setReminderSound(value) }
    fun setReminderVibrate(value: Boolean) = viewModelScope.launch { prefs.setReminderVibrate(value) }
    fun setDefaultReminderMinutes(value: Int) = viewModelScope.launch { prefs.setDefaultReminderMinutes(value) }
    fun setMusicShuffle(value: Boolean) = viewModelScope.launch {
        prefs.setMusicShuffle(value)
        container.musicController.setShuffle(value)
    }
    fun setMusicRepeat(value: Boolean) = viewModelScope.launch {
        prefs.setMusicRepeat(value)
        container.musicController.setRepeat(value)
    }

    fun setAiEndpoint(url: String) = viewModelScope.launch {
        if (url.isNotBlank() && !url.startsWith("https://")) {
            setError("Only HTTPS endpoints are accepted for privacy. Leave blank for offline mode.")
            return@launch
        }
        prefs.setAiEndpoint(url)
        setNotice(if (url.isBlank()) "FRIDAY advanced AI disabled; offline local mode active."
        else "HTTPS AI endpoint saved. Add an API key to enable optional advanced responses.")
    }
    fun setAiModel(model: String) = viewModelScope.launch { prefs.setAiModel(model) }
    fun setAiKey(key: String) {
        security.storeAiKey(key)
        setNotice(if (key.isBlank()) "AI key removed." else "AI key stored encrypted in Android Keystore.")
    }

    fun changePin(current: String, next: String): Boolean {
        val ok = security.changeAdminPin(current, next)
        setNotice(if (ok) "Administrator PIN updated." else "Current PIN is incorrect or new PIN is invalid (6+ digits).")
        return ok
    }

    fun clearVoiceEnrollment() = viewModelScope.launch {
        val ids = security.clearAllVoiceVectorsSafe(container.repository.getProfiles().map { it.id })
        container.repository.clearAllUserDataVoiceOnly()
        setNotice("All local voice enrollment data deleted.")
    }

    fun clearAllLocalData() = viewModelScope.launch {
        VoiceForegroundService.stop(container.appContext)
        container.musicController.stop()
        security.clearSensitiveData()
        container.repository.clearAllUserData()
        prefs.clearAll()
        prefs.setAdminPinConfigured(false)
        setNotice("All local profiles, reminders, aliases, voice samples, PIN and settings have been erased.")
    }

    fun missingPermissions(): List<String> =
        (AppPermissions.MICROPHONE + AppPermissions.contacts() + AppPermissions.notifications() +
            AppPermissions.mediaAudio() + arrayOf(Manifest.permission.SCHEDULE_EXACT_ALARM)).toList()
            .distinct()
            .filterNot { permissions.isGranted(it) }

    private fun com.jarvis.family.security.SecurityManager.clearAllVoiceVectorsSafe(ids: List<Long>) {
        clearAllVoiceVectors(ids)
    }
}

private suspend fun com.jarvis.family.data.repository.JarvisRepository.clearAllUserDataVoiceOnly() {
    getProfiles().forEach { clearVoiceEnrollment(it.id) }
}
