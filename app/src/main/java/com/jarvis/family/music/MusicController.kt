package com.jarvis.family.music

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.jarvis.family.domain.model.MusicTrack
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

/** Connects to [MusicPlaybackService] through Media3 MediaController and exposes playback commands. */
class MusicController(private val context: Context) {
    private var cached: MediaController? = null
    private var pending: ListenableFuture<MediaController>? = null
    private var released = false
    private val mainHandler = Handler(Looper.getMainLooper())

    private suspend fun controller(): MediaController {
        if (released) released = false
        cached?.let { return it }
        pending?.let { awaited ->
            return suspendCancellableCoroutine { cont ->
                awaited.addListener({
                    if (cont.isActive) {
                        runCatching { cont.resume(awaited.get()) }
                            .onFailure { cont.resumeWithException(it) }
                    }
                }) { mainHandler.post(it) }
                cont.invokeOnCancellation { runCatching { awaited.cancel(true) } }
            }
        }
        val token = SessionToken(context, ComponentName(context, MusicPlaybackService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        pending = future
        return suspendCancellableCoroutine { cont ->
            future.addListener({
                pending = null
                if (cont.isActive) {
                    runCatching { future.get().also { cached = it } }
                        .onSuccess { cont.resume(it) }
                        .onFailure { cont.resumeWithException(it) }
                }
            }) { mainHandler.post(it) }
            cont.invokeOnCancellation { runCatching { future.cancel(true) } }
        }
    }

    suspend fun playTracks(tracks: List<MusicTrack>, startIndex: Int = 0, shuffle: Boolean = false, repeat: Boolean = false) {
        if (tracks.isEmpty()) return
        val ctrl = controller()
        ctrl.setMediaItems(tracks.map { it.toMediaItem() }, startIndex.coerceIn(0, tracks.lastIndex), 0L)
        ctrl.shuffleModeEnabled = shuffle
        ctrl.repeatMode = if (repeat) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
        ctrl.prepare()
        ctrl.play()
    }

    suspend fun play(track: MusicTrack) = playTracks(listOf(track))

    suspend fun pause() = controller().pause()
    suspend fun resume() = controller().play()
    suspend fun stop() {
        controller().apply {
            pause()
            seekTo(0)
            clearMediaItems()
        }
    }
    suspend fun next() = controller().seekToNextMediaItem()
    suspend fun previous() = controller().seekToPreviousMediaItem()
    suspend fun setShuffle(value: Boolean) { controller().shuffleModeEnabled = value }
    suspend fun setRepeat(value: Boolean) {
        controller().repeatMode = if (value) Player.REPEAT_MODE_ALL else Player.REPEAT_MODE_OFF
    }
    suspend fun isPlaying(): Boolean = controller().isPlaying

    fun release() {
        released = true
        cached?.release()
        cached = null
        pending?.cancel(true)
        pending = null
    }

    private fun MusicTrack.toMediaItem(): MediaItem = MediaItem.Builder()
        .setUri(Uri.parse(uri))
        .setMediaId(id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(title)
                .setArtist(artist)
                .setAlbumTitle(album)
                .setArtworkUri(albumArtUri?.let { Uri.parse(it) })
                .build()
        )
        .build()
}
