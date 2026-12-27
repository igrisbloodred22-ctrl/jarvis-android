package com.jarvis.family.ui.dashboard

import android.Manifest
import android.app.Application
import android.os.Handler
import android.os.Looper
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantStatus
import com.jarvis.family.domain.model.AssistantVoiceConfig
import com.jarvis.family.domain.model.CommandOutcome
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.domain.model.VoiceGenderPreference
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.voice.recognition.RecognitionEvent
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionState(
    val microphone: Boolean = false,
    val contacts: Boolean = false,
    val notifications: Boolean = false,
    val audio: Boolean = false,
    val exactAlarms: Boolean = false,
    val recognizerAvailable: Boolean = false,
    val ttsReady: Boolean = false
)

private data class VoiceSettings(
    val jarvisName: String?,
    val fridayName: String?,
    val jarvisGender: VoiceGenderPreference,
    val fridayGender: VoiceGenderPreference
)

class DashboardViewModel(application: Application) : AndroidViewModel(application) {
    private val container = AppContainer.get(application)
    private val prefs = container.prefs
    private val handler = Handler(Looper.getMainLooper())

    val activeAssistant: StateFlow<AssistantId> = prefs.activeAssistant.stateIn(viewModelScope, SharingStarted.Eagerly, AssistantId.JARVIS)
    val profiles: StateFlow<List<FamilyProfile>> = container.repository.profiles.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val commands = container.repository.commandRules.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val aliases = container.repository.contactAliases.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val reminders = container.repository.reminders.stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val unknownSpeakerPolicy = prefs.unknownSpeakerPolicy.stateIn(viewModelScope, SharingStarted.Eagerly, com.jarvis.family.domain.model.UnknownSpeakerPolicy.STRICT_ONLY_TIME)
    val soundFeedback = prefs.soundFeedback.stateIn(viewModelScope, SharingStarted.Eagerly, true)
    val backgroundListening = prefs.backgroundListening.stateIn(viewModelScope, SharingStarted.Eagerly, false)

    val activeProfile: StateFlow<FamilyProfile?> = combine(prefs.activeProfileId, profiles) { id, list ->
        list.firstOrNull { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _status = MutableStateFlow(AssistantStatus.ONLINE)
    val status: StateFlow<AssistantStatus> = _status.asStateFlow()

    private val _lastRecognized = MutableStateFlow("No command yet")
    val lastRecognized: StateFlow<String> = _lastRecognized.asStateFlow()

    private val _lastResponse = MutableStateFlow("Systems online. Tap the microphone or type a command.")
    val lastResponse: StateFlow<String> = _lastResponse.asStateFlow()

    private val _partialText = MutableStateFlow("")
    val partialText: StateFlow<String> = _partialText.asStateFlow()

    private val _pendingOutcome = MutableStateFlow<CommandOutcome?>(null)
    val pendingOutcome: StateFlow<CommandOutcome?> = _pendingOutcome.asStateFlow()

    private val _voiceNotice = MutableStateFlow("Initializing voice engine…")
    val voiceNotice: StateFlow<String> = _voiceNotice.asStateFlow()

    private val _permissionState = MutableStateFlow(PermissionState())
    val permissionState: StateFlow<PermissionState> = _permissionState.asStateFlow()

    private val _requestPermission = MutableSharedFlow<Array<String>>()
    val requestPermission = _requestPermission.asSharedFlow()

    private val _dialEvent = MutableSharedFlow<String>()
    val dialEvent = _dialEvent.asSharedFlow()

    private val _navEvent = MutableSharedFlow<String>()
    val navEvent = _navEvent.asSharedFlow()

    private var retries = 0
    private var currentUtteranceId: String? = null

    init {
        viewModelScope.launch { container.initialize() }
        container.voiceEngine.setUtteranceFinishedListener { id ->
            if (id == currentUtteranceId && _status.value == AssistantStatus.SPEAKING) {
                _status.value = AssistantStatus.ONLINE
            }
        }
        viewModelScope.launch {
            val namesAndGenders = combine(
                prefs.voiceName(AssistantId.JARVIS),
                prefs.voiceName(AssistantId.FRIDAY),
                prefs.voiceGender(AssistantId.JARVIS),
                prefs.voiceGender(AssistantId.FRIDAY)
            ) { jName, fName, jGender, fGender -> VoiceSettings(jName, fName, jGender, fGender) }
            combine(prefs.activeAssistant, namesAndGenders, container.voiceEngine.ready) { assistant, settings, ready ->
                if (!ready) "Text-to-Speech is initializing. Check device TTS settings if it never becomes ready."
                else {
                    val name = if (assistant == AssistantId.JARVIS) settings.jarvisName else settings.fridayName
                    val gender = if (assistant == AssistantId.JARVIS) settings.jarvisGender else settings.fridayGender
                    val config = AssistantVoiceConfig(selectedVoiceName = name, genderPreference = gender)
                    container.voiceEngine.selectVoice(assistant, config).note
                }
            }.collect { _voiceNotice.value = it }
        }
        refreshPermissions()
    }

    fun refreshPermissions() {
        val p = container.permissions
        _permissionState.value = PermissionState(
            microphone = p.isGranted(Manifest.permission.RECORD_AUDIO),
            contacts = p.isGranted(Manifest.permission.READ_CONTACTS),
            notifications = p.isGranted(Manifest.permission.POST_NOTIFICATIONS),
            audio = p.allGranted(AppPermissions.mediaAudio()),
            exactAlarms = p.canScheduleExactAlarms(),
            recognizerAvailable = container.recognition.isAvailable(),
            ttsReady = container.voiceEngine.ready.value
        )
    }

    fun requestMicPermission() = viewModelScope.launch { _requestPermission.emit(AppPermissions.MICROPHONE) }

    fun startListening() {
        refreshPermissions()
        if (!_permissionState.value.microphone) {
            _lastResponse.value = "Microphone permission is needed for voice input."
            viewModelScope.launch { _requestPermission.emit(AppPermissions.MICROPHONE) }
            return
        }
        retries = 0
        _partialText.value = ""
        _status.value = AssistantStatus.LISTENING
        launchRecognition()
    }

    private fun launchRecognition() {
        viewModelScope.launch {
            val language = prefs.currentLanguage()
            val timeout = prefs.currentTimeout() * 1000L
            container.recognition.start(language, timeout) { event ->
                when (event) {
                    is RecognitionEvent.Partial -> _partialText.value = event.text
                    is RecognitionEvent.Final -> {
                        _partialText.value = ""
                        handleCommand(event.candidates.firstOrNull().orEmpty())
                    }
                    is RecognitionEvent.Failure -> {
                        _partialText.value = ""
                        if (event.retryable && retries < 1) {
                            retries++
                            handler.postDelayed({ launchRecognition() }, 350L)
                        } else {
                            _status.value = AssistantStatus.ONLINE
                            _lastResponse.value = event.message
                            viewModelScope.launch { speakText(prefs.currentAssistant(), event.message) }
                        }
                    }
                }
            }
        }
    }

    fun cancelListening() {
        container.recognition.cancel()
        _partialText.value = ""
        _status.value = AssistantStatus.ONLINE
    }

    fun submitCommand(text: String) {
        cancelListening()
        handleCommand(text)
    }

    private fun handleCommand(text: String) {
        if (text.isBlank()) return
        _lastRecognized.value = text
        _status.value = AssistantStatus.PROCESSING
        viewModelScope.launch {
            val outcome = container.commandProcessor.process(text)
            applyOutcome(outcome)
        }
    }

    private fun applyOutcome(outcome: CommandOutcome) {
        when (outcome) {
            is CommandOutcome.Response -> {
                _pendingOutcome.value = null
                _lastResponse.value = outcome.uiMessage
                speakText(outcome.assistant, outcome.text)
            }
            is CommandOutcome.Error -> {
                _lastResponse.value = outcome.message
                viewModelScope.launch { speakText(prefs.currentAssistant(), outcome.message) }
            }
            is CommandOutcome.NoMatch -> {
                _pendingOutcome.value = null
                _status.value = AssistantStatus.ONLINE
            }
            is CommandOutcome.ConfirmCall -> {
                _pendingOutcome.value = outcome
                _lastResponse.value = outcome.question
                speakText(activeAssistant.value, outcome.question)
            }
            is CommandOutcome.AmbiguousCall -> {
                _pendingOutcome.value = outcome
                val msg = "I found ${outcome.candidates.size} contacts matching ${outcome.query}. Choose the right one."
                _lastResponse.value = msg
                speakText(activeAssistant.value, msg)
            }
            is CommandOutcome.ConfirmSensitiveAction -> {
                _pendingOutcome.value = outcome
                _lastResponse.value = outcome.description
                speakText(activeAssistant.value, "${outcome.title}. ${outcome.description}")
            }
            is CommandOutcome.SwitchAssistant -> {
                _pendingOutcome.value = null
                _lastResponse.value = outcome.reason
                speakText(outcome.assistant, outcome.reason)
            }
            is CommandOutcome.OpenDialer -> {
                _pendingOutcome.value = null
                _lastResponse.value = "Opening the dialler for ${outcome.displayName}. Confirm the call there."
                viewModelScope.launch { _dialEvent.emit(outcome.phoneNumber) }
            }
            is CommandOutcome.Navigate -> {
                _pendingOutcome.value = null
                _status.value = AssistantStatus.ONLINE
                viewModelScope.launch { _navEvent.emit(outcome.route) }
            }
        }
    }

    fun confirmPending(pendingAction: String? = null) {
        val current = _pendingOutcome.value
        _pendingOutcome.value = null
        viewModelScope.launch {
            val action = pendingAction ?: when (current) {
                is CommandOutcome.ConfirmCall -> "call:${current.contact.contactId}"
                is CommandOutcome.ConfirmSensitiveAction -> current.pendingCommand
                else -> null
            }
            if (action == null) {
                _status.value = AssistantStatus.ONLINE
                return@launch
            }
            applyOutcome(container.commandProcessor.executeConfirmed(action))
        }
    }

    fun cancelPending() {
        _pendingOutcome.value = null
        _status.value = AssistantStatus.ONLINE
        _lastResponse.value = "Action cancelled."
        speakText(activeAssistant.value, "Cancelled.")
    }

    fun speakPreview(assistant: AssistantId, config: AssistantVoiceConfig): String {
        return container.voiceEngine.speak(
            assistant,
            if (assistant == AssistantId.JARVIS)
                "JARVIS online. All systems nominal. I am at your service."
            else
                "FRIDAY online. Analytical systems ready. Provide your request.",
            config
        ).note
    }

    suspend fun currentVoiceConfig(assistant: AssistantId): AssistantVoiceConfig = AssistantVoiceConfig(
        selectedVoiceName = runCatching { prefs.voiceName(assistant).first() }.getOrNull(),
        genderPreference = runCatching { prefs.voiceGender(assistant).first() }.getOrDefault(
            if (assistant == AssistantId.JARVIS) VoiceGenderPreference.MALE else VoiceGenderPreference.FEMALE
        ),
        rate = runCatching { prefs.voiceRate(assistant).first() }.getOrDefault(0.94f),
        pitch = runCatching { prefs.voicePitch(assistant).first() }.getOrDefault(0.92f)
    )

    private fun speakText(assistant: AssistantId, text: String) {
        viewModelScope.launch {
            val config = AssistantVoiceConfig(
                selectedVoiceName = prefs.voiceName(assistant).first(),
                genderPreference = prefs.voiceGender(assistant).first(),
                rate = prefs.voiceRate(assistant).first(),
                pitch = prefs.voicePitch(assistant).first()
            )
            val id = "utter_${System.nanoTime()}"
            currentUtteranceId = id
            if (prefs.currentSoundFeedback()) container.voiceEngine.playFeedbackTone()
            _status.value = AssistantStatus.SPEAKING
            container.voiceEngine.speak(assistant, text, config, utteranceId = id)
            handler.removeCallbacksAndMessages(null)
            handler.postDelayed({
                if (_status.value == AssistantStatus.SPEAKING) _status.value = AssistantStatus.ONLINE
            }, 9_000L)
        }
    }

    override fun onCleared() {
        container.recognition.cancel()
        container.voiceEngine.stop()
        super.onCleared()
    }
}
