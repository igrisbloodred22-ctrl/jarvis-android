package com.jarvis.family.voice.speaker

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import com.jarvis.family.domain.model.SpeakerSimilarity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * On-device acoustic sample enrollment and informational similarity scoring.
 *
 * IMPORTANT: Android does not offer a secure biometric speaker-verification API here.
 * The feature vector is a local, encrypted acoustic summary for informational comparison only.
 * It can be fooled by playback or imitation and is NEVER used to grant command permissions.
 */
class SpeakerVerificationManager(private val context: Context) {
    private val sampleRate = 16_000

    fun canRecord(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    /** Records a short phrase locally, keeping the audio in memory only; discards raw PCM afterwards. */
    suspend fun recordSample(durationMs: Long = 3_000L): FloatArray? = withContext(Dispatchers.IO) {
        if (!canRecord()) return@withContext null
        val minBuffer = AudioRecord.getMinBufferSize(
            sampleRate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
        )
        if (minBuffer <= 0) return@withContext null
        val bufferSize = maxOf(minBuffer, sampleRate / 2)
        val recorder = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC, sampleRate,
                AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT, bufferSize
            )
        } catch (_: Exception) {
            return@withContext null
        }
        try {
            if (recorder.state != AudioRecord.STATE_INITIALIZED) return@withContext null
            recorder.startRecording()
            val targetSamples = (sampleRate * durationMs / 1000).toInt()
            val samples = ShortArray(targetSamples)
            var read = 0
            val chunk = ShortArray(bufferSize / 2)
            while (read < targetSamples) {
                val count = recorder.read(chunk, 0, chunk.size)
                if (count <= 0) break
                val toCopy = minOf(count, targetSamples - read)
                System.arraycopy(chunk, 0, samples, read, toCopy)
                read += toCopy
            }
            if (read < sampleRate / 2) return@withContext null
            AcousticFeatures.extract(samples.copyOf(read), sampleRate)
        } finally {
            runCatching { recorder.stop() }
            recorder.release()
        }
    }

    /** Returns the best informational similarity across enrolled profiles, or null if none enrolled. */
    fun bestMatch(
        sample: FloatArray,
        enrolledVectors: Map<Long, FloatArray>
    ): SpeakerSimilarity? {
        if (enrolledVectors.isEmpty()) return null
        val (profileId, score) = enrolledVectors.map { (id, vector) ->
            id to AcousticFeatures.cosineSimilarity(sample, vector)
        }.maxByOrNull { it.second } ?: return null
        return SpeakerSimilarity(profileId, score, evaluated = true)
    }

    companion object {
        const val DISCLAIMER =
            "Voice sample enrollment is an informational on-device acoustic comparison only. " +
            "It is not secure biometric speaker verification and is never used to authorize " +
            "restricted commands. Unknown speakers and sensitive actions still require " +
            "manual profile authentication with your PIN or device unlock."
    }
}
