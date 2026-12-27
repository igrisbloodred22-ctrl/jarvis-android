package com.jarvis.family.voice.synthesis

import android.content.Context
import android.media.AudioManager
import android.media.ToneGenerator
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantVoiceConfig
import com.jarvis.family.domain.model.VoiceDescriptor
import com.jarvis.family.domain.model.VoiceGenderPreference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import java.util.Locale

data class VoiceSelection(val voice: Voice?, val note: String)

/**
 * Android TextToSpeech engine with separate voice, pitch and rate profiles for JARVIS and FRIDAY.
 * Android does not expose a formal gender field on [Voice], so gender matching uses a documented
 * name heuristic plus explicit manual selection in Settings.
 */
class VoiceEngine(private val context: Context) : TextToSpeech.OnInitListener {
    private var tts: TextToSpeech? = TextToSpeech(context, this)
    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready
    private var languageTag: String = Locale.getDefault().toLanguageTag()
    private var utteranceFinished: ((String) -> Unit)? = null

    override fun onInit(status: Int) {
        _ready.value = status == TextToSpeech.SUCCESS
        if (_ready.value) {
            setLanguage(languageTag)
            tts?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) = Unit
                override fun onDone(utteranceId: String?) { utteranceId?.let { utteranceFinished?.invoke(it) } }
                @Deprecated("Deprecated by Android", ReplaceWith("onError(utteranceId, ERROR)"))
                override fun onError(utteranceId: String?) { utteranceId?.let { utteranceFinished?.invoke(it) } }
                override fun onError(utteranceId: String?, errorCode: Int) { utteranceId?.let { utteranceFinished?.invoke(it) } }
                override fun onStop(utteranceId: String?, interrupted: Boolean) { utteranceId?.let { utteranceFinished?.invoke(it) } }
            })
        }
    }

    fun setUtteranceFinishedListener(listener: (String) -> Unit) {
        utteranceFinished = listener
    }

    fun setLanguage(tag: String) {
        languageTag = tag
        val loc = Locale.forLanguageTag(tag)
        val result = tts?.setLanguage(loc) ?: TextToSpeech.LANG_NOT_SUPPORTED
        if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
            tts?.language = Locale.getDefault()
        }
    }

    fun availableVoices(): List<VoiceDescriptor> {
        val voices = tts?.voices?.toList().orEmpty()
        return voices.map { voice ->
            VoiceDescriptor(
                name = voice.name,
                locale = voice.locale.toLanguageTag(),
                quality = voice.quality,
                requiresNetwork = voice.isNetworkConnectionRequired,
                inferredGender = inferGender(voice.name),
                isHighQuality = voice.quality >= Voice.QUALITY_HIGH
            )
        }.sortedWith(compareBy<VoiceDescriptor> { it.locale }.thenByDescending { it.quality }.thenBy { it.name })
    }

    fun selectVoice(assistant: AssistantId, config: AssistantVoiceConfig): VoiceSelection {
        val voices = tts?.voices?.toList().orEmpty()
        if (voices.isEmpty()) return VoiceSelection(null, "No Text-to-Speech voices are installed on this device.")

        config.selectedVoiceName?.let { chosen ->
            voices.firstOrNull { it.name == chosen }?.let {
                return VoiceSelection(it, "Using your selected voice: ${it.name}.")
            }
        }

        val localeVoices = voices.filter { it.locale.language == Locale.forLanguageTag(languageTag).language }
        val pool = (localeVoices.ifEmpty { voices })
        val matching = when (config.genderPreference) {
            VoiceGenderPreference.ANY -> pool
            else -> pool.filter { inferGender(it.name) == config.genderPreference }.ifEmpty { pool }
        }
        val best = matching.sortedWith(
            compareByDescending<Voice> { if (it.isNetworkConnectionRequired) 0 else 1 }
                .thenByDescending { it.quality }
                .thenBy { it.name }
        ).firstOrNull() ?: return VoiceSelection(null, "No suitable voice could be selected.")

        val note = buildString {
            if (config.genderPreference != VoiceGenderPreference.ANY &&
                inferGender(best.name) != config.genderPreference
            ) {
                append("${assistant.displayName} prefers a ${config.genderPreference.label.lowercase()} voice, but this device does not provide a matching installed voice; using ${best.name}. ")
            }
            append(
                if (best.quality >= Voice.QUALITY_HIGH)
                    "High-quality voice (${best.name})."
                else
                    "Standard device voice (${best.name}); cinematic-quality voices are not installed on this device."
            )
            if (best.isNetworkConnectionRequired) append(" This voice requires an internet connection.")
        }
        return VoiceSelection(best, note)
    }

    fun speak(
        assistant: AssistantId,
        text: String,
        config: AssistantVoiceConfig,
        utteranceId: String = "jarvis_${System.currentTimeMillis()}",
        onUtteranceId: (String) -> Unit = {}
    ): VoiceSelection {
        val selection = selectVoice(assistant, config)
        tts?.let { engine ->
            if (_ready.value) {
                selection.voice?.let { engine.voice = it }
                engine.setSpeechRate(config.rate.coerceIn(0.5f, 2.0f))
                engine.setPitch(config.pitch.coerceIn(0.5f, 2.0f))
                engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
                onUtteranceId(utteranceId)
            }
        }
        return selection
    }

    fun stop() = tts?.stop()

    fun shutdown() {
        tts?.stop()
        tts?.shutdown()
        tts = null
        _ready.value = false
    }

    fun playFeedbackTone() {
        runCatching {
            val tone = ToneGenerator(AudioManager.STREAM_MUSIC, 45)
            try {
                tone.startTone(ToneGenerator.TONE_PROP_BEEP, 60)
            } finally {
                tone.release()
            }
        }
    }

    companion object {
        private val FEMALE_TOKENS = listOf(
            "female", "samantha", "victoria", "karen", "moira", "tessa", "fiona", "zira",
            "serena", "allison", "ava", "susan", "jenny", "aria", "kate", "lili", "michelle",
            "nina", "sara", "sofia", "emma", "olivia", "chloe", "hazel", "amelie", "google us english"
        )
        private val MALE_TOKENS = listOf(
            "male", "daniel", "alex", "fred", "tom", "george", "david", "mark", "paul",
            "ryan", "michael", "gabriel", "tony", "guy", "oliver", "arthur", "freddie",
            "thomas", "harry", "lucas", "google uk english male"
        )

        /** Heuristic only: Android TTS does not publish a reliable gender attribute. */
        fun inferGender(voiceName: String): VoiceGenderPreference {
            val lower = voiceName.lowercase(Locale.ROOT)
            if (FEMALE_TOKENS.any { lower.contains(it) }) return VoiceGenderPreference.FEMALE
            if (MALE_TOKENS.any { lower.contains(it) }) return VoiceGenderPreference.MALE
            return VoiceGenderPreference.ANY
        }
    }
}
