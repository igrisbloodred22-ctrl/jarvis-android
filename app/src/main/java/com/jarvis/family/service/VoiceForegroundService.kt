package com.jarvis.family.service

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.jarvis.family.MainActivity
import com.jarvis.family.R
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantVoiceConfig
import com.jarvis.family.domain.model.VoiceGenderPreference
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.voice.recognition.RecognitionEvent
import com.jarvis.family.voice.wakeword.WakeWordDetector
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/**
 * Optional foreground microphone service for hands-free wake-phrase detection while the app is
 * in the background. Shows a persistent, removable notification whenever active.
 *
 * Platform honesty: Android background execution and microphone restrictions mean locked-screen
 * listening is NOT guaranteed. Speech recognition may require internet depending on the device's
 * recognizer, and this service never records or stores audio itself.
 */
class VoiceForegroundService : Service() {
    private val job = SupervisorJob()
    private val scope = CoroutineScope(Dispatchers.Main + job)
    private val handler = Handler(Looper.getMainLooper())
    private var active = false
    private var backoffMs = 1_000L
    private var listening = false

    private lateinit var container: AppContainer

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        container = AppContainer.get(this)
        createChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (!container.permissions.allGranted(AppPermissions.MICROPHONE) ||
            !container.permissions.isGranted(Manifest.permission.POST_NOTIFICATIONS) ||
            !container.recognition.isAvailable()
        ) {
            stopSelf()
            return START_NOT_STICKY
        }
        if (active) return START_STICKY
        active = true
        val notification = buildNotification()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
        startWakeCycle()
        return START_STICKY
    }

    private fun startWakeCycle() {
        if (!active) return
        scope.launch {
            val language = container.prefs.currentLanguage()
            val timeout = container.prefs.currentTimeout().coerceAtLeast(4) * 1000L + 2_000L
            val jarvisWake = container.prefs.wakePhrase(AssistantId.JARVIS).first()
            val fridayWake = container.prefs.wakePhrase(AssistantId.FRIDAY).first()
            fun hasWake(text: String) = WakeWordDetector.containsAnyWakePhrase(text, jarvisWake, fridayWake)
            listening = true
            container.recognition.start(language, timeout) { event ->
                when (event) {
                    is RecognitionEvent.Partial -> {
                        if (hasWake(event.text) && !speaking) {
                            handleWakeUtterance(event.text)
                        }
                    }
                    is RecognitionEvent.Final -> {
                        val best = event.candidates.firstOrNull().orEmpty()
                        if (hasWake(best) && !speaking) {
                            handleWakeUtterance(best)
                        }
                        scheduleRestart(700L)
                    }
                    is RecognitionEvent.Failure -> scheduleRestart(backoffMs.also { backoffMs = (backoffMs * 2).coerceAtMost(15_000L) })
                }
            }
        }
    }

    private var speaking = false

    private fun handleWakeUtterance(text: String) {
        speaking = true
        container.recognition.cancel()
        scope.launch {
            val outcome = container.commandProcessor.process(text, requireWakeWord = true)
            val assistant = container.prefs.currentAssistant()
            val spoken = when (outcome) {
                is com.jarvis.family.domain.model.CommandOutcome.Response -> outcome.text
                is com.jarvis.family.domain.model.CommandOutcome.ConfirmCall -> outcome.question
                is com.jarvis.family.domain.model.CommandOutcome.Error -> outcome.message
                else -> null
            }
            if (spoken != null) {
                speakWithActiveConfig(assistant, spoken)
            }
            handler.postDelayed({
                speaking = false
                backoffMs = 1_000L
                startWakeCycle()
            }, 1_500L)
        }
    }

    private suspend fun speakWithActiveConfig(assistant: AssistantId, text: String) {
        val config = AssistantVoiceConfig(
            selectedVoiceName = container.prefs.voiceName(assistant).first(),
            genderPreference = runCatching {
                VoiceGenderPreference.fromKey(
                    container.prefs.voiceGender(assistant).first().key
                )
            }.getOrDefault(VoiceGenderPreference.ANY),
            rate = container.prefs.voiceRate(assistant).first(),
            pitch = container.prefs.voicePitch(assistant).first()
        )
        container.voiceEngine.speak(assistant, text, config)
    }

    private fun scheduleRestart(delay: Long) {
        listening = false
        if (!active) return
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ if (active && !speaking) startWakeCycle() }, delay)
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(
                    CHANNEL_ID, getString(R.string.channel_voice), NotificationManager.IMPORTANCE_LOW
                ).apply { description = getString(R.string.channel_voice_desc) }
            )
        }
    }

    private fun buildNotification(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val stop = PendingIntent.getService(
            this, 1, Intent(this, VoiceForegroundService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle("JARVIS background listening active")
            .setContentText("Wake phrase monitoring on this phone. Tap to stop.")
            .setContentIntent(pi)
            .addAction(R.drawable.ic_notification, "Stop", stop)
            .setOngoing(true)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .build()
    }

    override fun onDestroy() {
        active = false
        handler.removeCallbacksAndMessages(null)
        container.recognition.cancel()
        container.voiceEngine.stop()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.jarvis.family.VOICE_START"
        const val ACTION_STOP = "com.jarvis.family.VOICE_STOP"
        private const val CHANNEL_ID = "jarvis_voice_service"
        private const val NOTIFICATION_ID = 4101

        fun start(context: Context) {
            val intent = Intent(context, VoiceForegroundService::class.java).setAction(ACTION_START)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) context.startForegroundService(intent)
            else context.startService(intent)
        }

        fun stop(context: Context) {
            context.startService(Intent(context, VoiceForegroundService::class.java).setAction(ACTION_STOP))
        }
    }
}
