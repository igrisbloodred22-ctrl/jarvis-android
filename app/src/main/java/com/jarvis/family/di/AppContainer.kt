package com.jarvis.family.di

import android.content.Context
import com.jarvis.family.contacts.ContactsRepository
import com.jarvis.family.data.database.JarvisDatabase
import com.jarvis.family.data.datastore.PreferencesManager
import com.jarvis.family.data.repository.JarvisRepository
import com.jarvis.family.domain.usecase.AdvancedAssistantEngine
import com.jarvis.family.music.MusicController
import com.jarvis.family.music.MusicRepository
import com.jarvis.family.permissions.PermissionManager
import com.jarvis.family.security.SecureStore
import com.jarvis.family.security.SecurityManager
import com.jarvis.family.service.VoiceCommandProcessor
import com.jarvis.family.voice.recognition.SpeechRecognitionManager
import com.jarvis.family.voice.speaker.SpeakerVerificationManager
import com.jarvis.family.voice.synthesis.VoiceEngine

/** Manual dependency injection container shared across Activities, Compose ViewModels and Services. */
class AppContainer(context: Context) {
    val appContext: Context = context.applicationContext
    private val app = appContext

    val db: JarvisDatabase = JarvisDatabase.create(app)
    val repository: JarvisRepository = JarvisRepository(db)
    val prefs: PreferencesManager = PreferencesManager(app)
    val secureStore: SecureStore = SecureStore(app)
    val security: SecurityManager = SecurityManager(app, secureStore)
    val permissions: PermissionManager = PermissionManager(app)

    val voiceEngine: VoiceEngine = VoiceEngine(app)
    val recognition: SpeechRecognitionManager = SpeechRecognitionManager(app)
    val speaker: SpeakerVerificationManager = SpeakerVerificationManager(app)
    val wakeWordDetector = com.jarvis.family.voice.wakeword.WakeWordDetector

    val contacts: ContactsRepository = ContactsRepository(app)
    val musicRepository: MusicRepository = MusicRepository(app)
    val musicController: MusicController = MusicController(app)
    val advancedEngine: AdvancedAssistantEngine = AdvancedAssistantEngine(app)

    val commandProcessor: VoiceCommandProcessor by lazy { VoiceCommandProcessor(this) }

    suspend fun initialize() = repository.initialize()

    companion object {
        @Volatile
        private var instance: AppContainer? = null

        fun get(context: Context): AppContainer {
            return instance ?: synchronized(this) {
                instance ?: AppContainer(context).also { instance = it }
            }
        }
    }
}
