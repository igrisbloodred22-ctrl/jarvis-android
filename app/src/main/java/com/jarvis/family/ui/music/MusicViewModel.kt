package com.jarvis.family.ui.music

import android.Manifest
import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.MusicTrack
import com.jarvis.family.permissions.AppPermissions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import com.jarvis.family.util.firstOrNull
import kotlinx.coroutines.launch

class MusicViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer.get(application)
    val library: StateFlow<List<MusicTrack>> = MutableStateFlow(emptyList())
    val currentTrack: StateFlow<MusicTrack?> = MutableStateFlow(null)
    val status = MutableStateFlow("")

    fun hasAudioPermission(): Boolean = container.permissions.allGranted(AppPermissions.mediaAudio())
    fun requestAudioPermission(): Array<String> = AppPermissions.mediaAudio()

    fun refresh() {
        if (!hasAudioPermission()) {
            status.value = "Audio permission is required to browse local music."
            return
        }
        (library as MutableStateFlow).value = container.musicRepository.queryLocalTracks()
        status.value = "Found ${library.value.size} local audio files."
    }

    fun addImported(uri: Uri) {
        runCatching {
            container.appContext.contentResolver.takePersistableUriPermission(
                uri, android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        val track = container.musicRepository.documentTrack(uri)
        viewModelScope.launch {
            container.prefs.addImportedAudioUri(uri.toString())
            status.value = "Imported ${track?.title ?: "audio file"}."
            refreshImported()
        }
    }

    fun removeImported(uri: String) = viewModelScope.launch {
        runCatching {
            container.appContext.contentResolver.releasePersistableUriPermission(
                Uri.parse(uri), android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
        container.prefs.removeImportedAudioUri(uri)
        refreshImported()
    }

    private suspend fun refreshImported() {
        val imported = container.prefs.importedAudioUris.valueOrEmpty().mapNotNull { uri ->
            runCatching { container.musicRepository.documentTrack(Uri.parse(uri)) }.getOrNull()
        }
        (library as MutableStateFlow).value = (if (hasAudioPermission()) container.musicRepository.queryLocalTracks() else emptyList()) + imported
    }

    fun play(tracks: List<MusicTrack>, index: Int) = viewModelScope.launch {
        runCatching {
            container.musicController.playTracks(
                tracks, index,
                shuffle = container.prefs.musicShuffle.valueOr(false),
                repeat = container.prefs.musicRepeat.valueOr(false)
            )
            (currentTrack as MutableStateFlow).value = tracks.getOrNull(index)
            status.value = "Playing ${tracks.getOrNull(index)?.title}"
        }.onFailure { status.value = "Playback failed: ${it.message}" }
    }

    fun pause() = viewModelScope.launch {
        runCatching { container.musicController.pause() }.onFailure { status.value = it.message ?: "Pause failed" }
    }
    fun resume() = viewModelScope.launch {
        runCatching { container.musicController.resume() }.onFailure { status.value = it.message ?: "Resume failed" }
    }
    fun stop() = viewModelScope.launch {
        runCatching {
            container.musicController.stop()
            (currentTrack as MutableStateFlow).value = null
            status.value = "Playback stopped."
        }.onFailure { status.value = it.message ?: "Stop failed" }
    }
    fun next() = viewModelScope.launch { runCatching { container.musicController.next() } }
    fun previous() = viewModelScope.launch { runCatching { container.musicController.previous() } }

    override fun onCleared() {
        // Keep MediaSession alive for background playback; controller is released with app process.
        super.onCleared()
    }
}

private suspend fun <T> kotlinx.coroutines.flow.Flow<T>.valueOr(default: T): T =
    firstOrNull() ?: default

private suspend fun kotlinx.coroutines.flow.Flow<Set<String>>.valueOrEmpty(): Set<String> =
    firstOrNull() ?: emptySet()
