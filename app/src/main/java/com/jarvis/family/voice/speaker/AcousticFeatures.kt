package com.jarvis.family.voice.speaker

import kotlin.math.cos
import kotlin.math.log10
import kotlin.math.max
import kotlin.math.sqrt

/**
 * Small, fully local acoustic feature extractor used ONLY for informational voice-sample
 * comparison. Cosine similarity of short-term spectral statistics is not a secure speaker
 * verifier and must never be used as authentication.
 */
object AcousticFeatures {
    private val bandFrequencies = floatArrayOf(
        180f, 260f, 360f, 500f, 680f, 900f, 1200f, 1550f, 2000f, 2500f, 3100f, 3800f
    )
    const val FEATURE_COUNT = 20

    fun extract(samples: ShortArray, sampleRate: Int): FloatArray? {
        if (samples.size < sampleRate / 2) return null
        val windowSize = minOf(1024, samples.size)
        val frameStep = windowSize / 2
        val frameCount = (samples.size - windowSize) / frameStep
        if (frameCount <= 0) return null

        val bandMeans = FloatArray(bandFrequencies.size)
        val bandVariances = FloatArray(bandFrequencies.size)
        var zcrSum = 0f
        var rmsSum = 0f
        var rmsSqSum = 0f
        var pitchSum = 0f
        var pitchCount = 0
        val bandPerFrame = Array(frameCount) { FloatArray(bandFrequencies.size) }
        val hamming = FloatArray(windowSize) { i ->
            (0.54 - 0.46 * cos(2.0 * Math.PI * i / (windowSize - 1))).toFloat()
        }

        for (f in 0 until frameCount) {
            val offset = f * frameStep
            val window = FloatArray(windowSize) { i -> samples[offset + i] / 32768f * hamming[i] }
            var energy = 0f
            var crossings = 0
            for (i in window.indices) {
                energy += window[i] * window[i]
                if (i > 0 && (window[i] >= 0f) != (window[i - 1] >= 0f)) crossings++
            }
            val rms = sqrt(energy / windowSize)
            rmsSum += rms
            rmsSqSum += rms * rms
            zcrSum += crossings.toFloat() / windowSize

            for (b in bandFrequencies.indices) {
                val power = goertzelPower(window, sampleRate, bandFrequencies[b])
                val db = 10f * log10(max(power, 1e-9f) + 1e-9f)
                bandPerFrame[f][b] = db
                bandMeans[b] += db
            }

            estimatePitch(window, sampleRate)?.let { pitchSum += it; pitchCount++ }
        }

        for (b in bandMeans.indices) {
            bandMeans[b] /= frameCount
            for (f in 0 until frameCount) {
                val d = bandPerFrame[f][b] - bandMeans[b]
                bandVariances[b] += d * d
            }
            bandVariances[b] = sqrt(bandVariances[b] / frameCount)
        }

        val vector = FloatArray(FEATURE_COUNT)
        // 12 mean band energies
        for (b in 0..11) vector[b] = bandMeans[b]
        // 4 band variability measures (averaged across 3 groups)
        vector[12] = (bandVariances[0] + bandVariances[1] + bandVariances[2] + bandVariances[3]) / 4f
        vector[13] = (bandVariances[4] + bandVariances[5] + bandVariances[6] + bandVariances[7]) / 4f
        vector[14] = (bandVariances[8] + bandVariances[9] + bandVariances[10] + bandVariances[11]) / 4f
        // RMS mean, RMS variation, zero crossing rate, average pitch
        vector[15] = rmsSum / frameCount
        vector[16] = sqrt(max(0f, rmsSqSum / frameCount - (rmsSum / frameCount) * (rmsSum / frameCount)))
        vector[17] = zcrSum / frameCount
        vector[18] = if (pitchCount > 0) pitchSum / pitchCount else 0f
        vector[19] = pitchCount.toFloat() / frameCount

        return normalize(vector)
    }

    fun cosineSimilarity(a: FloatArray, b: FloatArray): Float {
        if (a.size != b.size || a.isEmpty()) return 0f
        var dot = 0f
        var na = 0f
        var nb = 0f
        for (i in a.indices) {
            dot += a[i] * b[i]
            na += a[i] * a[i]
            nb += b[i] * b[i]
        }
        val denom = sqrt(na) * sqrt(nb)
        return if (denom <= 1e-9f) 0f else (dot / denom).coerceIn(0f, 1f)
    }

    private fun goertzelPower(signal: FloatArray, sampleRate: Int, freq: Float): Float {
        val k = (signal.size * freq / sampleRate).toDouble()
        val omega = 2.0 * Math.PI * k / signal.size
        val coeff = 2.0 * cos(omega)
        var s0 = 0.0
        var s1 = 0.0
        var s2 = 0.0
        for (x in signal) {
            s0 = x.toDouble() + coeff * s1 - s2
            s2 = s1
            s1 = s0
        }
        return max((s1 * s1 + s2 * s2 - coeff * s1 * s2) / (signal.size * signal.size), 1e-12).toFloat()
    }

    private fun estimatePitch(window: FloatArray, sampleRate: Int): Float? {
        val minLag = sampleRate / 400
        val maxLag = minOf(sampleRate / 80, window.size / 2)
        if (minLag >= maxLag) return null
        var bestLag = -1
        var bestCorr = 0f
        var energy = 0f
        for (x in window) energy += x * x
        if (energy < 1e-5f) return null
        for (lag in minLag until maxLag) {
            var corr = 0f
            for (i in 0 until window.size - lag) corr += window[i] * window[i + lag]
            if (corr > bestCorr) { bestCorr = corr; bestLag = lag }
        }
        return if (bestLag > 0 && bestCorr > energy * 0.25f) sampleRate.toFloat() / bestLag else null
    }

    private fun normalize(vector: FloatArray): FloatArray {
        // Center band means to emphasize timbral shape over absolute microphone gain.
        var mean = 0f
        for (i in 0..11) mean += vector[i]
        mean /= 12f
        for (i in 0..11) vector[i] -= mean
        var norm = 0f
        for (v in vector) norm += v * v
        norm = sqrt(norm)
        return if (norm > 1e-9f) vector.map { it / norm }.toFloatArray() else vector
    }
}
