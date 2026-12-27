package com.jarvis.family.voice.recognition

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import java.util.Locale

sealed interface RecognitionEvent {
    data class Partial(val text: String) : RecognitionEvent
    data class Final(val candidates: List<String>) : RecognitionEvent
    data class Failure(val code: Int, val message: String, val retryable: Boolean) : RecognitionEvent
}

/** Wraps Android [SpeechRecognizer] with timeout, cleanup and clear error reporting. */
class SpeechRecognitionManager(private val context: Context) {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var recognizer: SpeechRecognizer? = null
    private var timeoutRunnable: Runnable? = null
    private var settled = false

    fun isAvailable(): Boolean {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
        return intent.resolveActivity(context.packageManager) != null &&
            SpeechRecognizer.isRecognitionAvailable(context)
    }

    fun start(
        languageTag: String,
        timeoutMs: Long = 8_000L,
        onEvent: (RecognitionEvent) -> Unit
    ) {
        cancel()
        settled = false
        if (!isAvailable()) {
            onEvent(RecognitionEvent.Failure(-1, "Speech recognition is not available on this device. Use the text command box instead.", false))
            return
        }
        mainHandler.post {
            val rec = try {
                SpeechRecognizer.createSpeechRecognizer(context)
            } catch (_: Exception) {
                onEvent(RecognitionEvent.Failure(-1, "Could not start the device speech recognizer.", false))
                return@post
            }
            recognizer = rec
            rec.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit
                override fun onBeginningOfSpeech() = Unit
                override fun onRmsChanged(rmsdB: Float) = Unit
                override fun onBufferReceived(buffer: ByteArray?) = Unit
                override fun onEndOfSpeech() = Unit

                override fun onPartialResults(partialResults: Bundle?) {
                    if (settled) return
                    val list = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    list?.firstOrNull()?.let { onEvent(RecognitionEvent.Partial(it)) }
                }

                override fun onResults(results: Bundle?) {
                    if (settled) return
                    settled = true
                    clearTimeout()
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION).orEmpty().filter { it.isNotBlank() }
                    releaseRecognizer()
                    if (matches.isEmpty()) onEvent(RecognitionEvent.Failure(SpeechRecognizer.ERROR_NO_MATCH, "I did not catch that. Please try again.", true))
                    else onEvent(RecognitionEvent.Final(matches))
                }

                override fun onError(error: Int) {
                    if (settled) return
                    settled = true
                    clearTimeout()
                    releaseRecognizer()
                    onEvent(RecognitionEvent.Failure(error, friendlyError(error), retryableError(error)))
                }

                override fun onEvent(eventType: Int, params: Bundle?) = Unit
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, languageTag)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_PREFERENCE, languageTag)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                // Prefer an on-device recognizer when the platform provides one; many devices
                // still use a network service, which is disclosed in Settings/About.
                putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                putExtra(RecognizerIntent.EXTRA_PROMPT, "Say a command")
            }
            try {
                rec.startListening(intent)
                timeoutRunnable = Runnable {
                    if (settled) return@Runnable
                    settled = true
                    runCatching { rec.stopListening() }
                    mainHandler.postDelayed({
                        if (!settled) {
                            releaseRecognizer()
                            onEvent(RecognitionEvent.Failure(-2, "Listening timed out. Tap the microphone to try again.", true))
                        }
                    }, 450L)
                }.also { mainHandler.postDelayed(it, timeoutMs) }
            } catch (_: Exception) {
                settled = true
                clearTimeout()
                releaseRecognizer()
                onEvent(RecognitionEvent.Failure(-3, "The speech recognizer could not start. Check microphone permission and try again.", true))
            }
        }
    }

    fun cancel() {
        settled = true
        clearTimeout()
        mainHandler.post { releaseRecognizer() }
    }

    private fun clearTimeout() {
        timeoutRunnable?.let { mainHandler.removeCallbacks(it) }
        timeoutRunnable = null
    }

    private fun releaseRecognizer() {
        runCatching { recognizer?.stopListening() }
        runCatching { recognizer?.destroy() }
        recognizer = null
    }

    companion object {
        fun friendlyError(code: Int): String = when (code) {
            SpeechRecognizer.ERROR_AUDIO -> "Audio capture failed. Check your microphone."
            SpeechRecognizer.ERROR_CLIENT -> "Speech input could not be processed."
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> "Microphone permission is required for voice input."
            SpeechRecognizer.ERROR_NETWORK -> "The device speech service needs an internet connection. You can still type commands."
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> "The device speech service timed out. Please try again."
            SpeechRecognizer.ERROR_NO_MATCH -> "I did not catch that. Please try again."
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> "The speech recognizer is busy. Try again in a moment."
            SpeechRecognizer.ERROR_SERVER -> "The device speech service is unavailable right now."
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> "No speech detected. Tap the microphone when you are ready."
            -2 -> "Listening timed out. Tap the microphone to try again."
            else -> "Speech recognition failed. Please try again or type your command."
        }

        fun retryableError(code: Int): Boolean = code != SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS &&
            code != SpeechRecognizer.ERROR_CLIENT &&
            code != -1
    }
}

fun List<String>.bestCommand(locale: Locale = Locale.getDefault()): String =
    firstOrNull() ?: ""
