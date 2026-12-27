package com.jarvis.family.domain.usecase

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.StatFs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

enum class AnswerSource(val label: String) {
    AI_PROVIDER("Configured AI provider"),
    LOCAL_DETERMINISTIC("Verified local calculation / device data"),
    OFFLINE_FALLBACK("Offline deterministic fallback")
}

data class AdvancedAnswer(
    val text: String,
    val source: AnswerSource,
    val disclosure: String
)

/**
 * FRIDAY's optional advanced reasoning engine. External AI is strictly opt-in: the owner
 * supplies an HTTPS OpenAI-compatible endpoint and API key at runtime (stored encrypted).
 * Without it, FRIDAY provides honest local deterministic analysis rather than inventing answers.
 */
class AdvancedAssistantEngine(private val context: Context?) {
    suspend fun respond(
        request: String,
        endpoint: String,
        model: String,
        apiKey: String?
    ): AdvancedAnswer {
        val local = localAnalysis(request)
        if (!apiKey.isNullOrBlank() && endpoint.startsWith("https://", ignoreCase = true)) {
            val remote = callProvider(request, endpoint, model, apiKey)
            if (remote != null) {
                val combined = if (local != null && local.source == AnswerSource.LOCAL_DETERMINISTIC)
                    "${local.text}\n\n$remote"
                else remote
                return AdvancedAnswer(
                    combined,
                    AnswerSource.AI_PROVIDER,
                    "Response from your configured AI provider. Verify important technical claims independently."
                )
            }
            return AdvancedAnswer(
                (local?.text ?: "My configured AI provider is unreachable, so I can only offer local analysis.") +
                    "\n\nNote: the optional AI provider could not be reached; this is not an AI-generated answer.",
                local?.source ?: AnswerSource.OFFLINE_FALLBACK,
                "External AI connectivity is optional and failed; no data was sent to any other service."
            )
        }
        return AdvancedAnswer(
            local?.text
                ?: "I am FRIDAY in local mode. An optional HTTPS AI provider is not configured in Settings, " +
                "so I cannot reliably analyze an open-ended technical question offline. " +
                "I can perform verified arithmetic, unit conversions, device diagnostics, " +
                "and structured troubleshooting checklists. Please provide a specific problem or configure your own AI endpoint.",
            local?.source ?: AnswerSource.OFFLINE_FALLBACK,
            "Local deterministic mode. I do not present uncertain answers as verified facts."
        )
    }

    /** Deterministic, verifiable local capabilities — never fabricates external facts. */
    fun localAnalysis(request: String): AdvancedAnswer? {
        val text = request.lowercase(Locale.ROOT).trim()

        val calc = Regex("(?:calculate|compute|what is|solve|evaluate)\\s+(.+)", RegexOption.IGNORE_CASE)
            .find(text)?.groupValues?.get(1)
            ?: text.takeIf { it.matches(Regex("[0-9.+\\-*/^()\\s]+")) && it.any { c -> c.isDigit() } }
        if (calc != null) {
            val result = SafeCalculator.evaluate(calc)
            if (result != null) {
                val formatted = if (result % 1.0 == 0.0) result.toLong().toString() else
                    String.format(Locale.ROOT, "%.6f", result).trimEnd('0').trimEnd('.')
                return AdvancedAnswer(
                    "Verified local calculation: $calc = $formatted.",
                    AnswerSource.LOCAL_DETERMINISTIC,
                    "Computed on-device with a deterministic arithmetic parser."
                )
            }
        }

        val conversion = parseConversion(text)
        if (conversion != null) return AdvancedAnswer(
            "Verified local conversion: $conversion",
            AnswerSource.LOCAL_DETERMINISTIC,
            "Computed on-device using exact conversion constants."
        )

        if (Regex("\\b(battery|diagnostic|system status|device status|storage)\\b").containsMatchIn(text)) {
            return AdvancedAnswer(deviceDiagnostics(), AnswerSource.LOCAL_DETERMINISTIC,
                "Read directly from Android system APIs on this device.")
        }

        if (Regex("\\b(troubleshoot|analyze|technical problem|debug|steps|plan)\\b").containsMatchIn(text)) {
            return AdvancedAnswer(
                "Local structured troubleshooting framework (no external AI connected):\n" +
                    "1. Define the exact symptom and when it started.\n" +
                    "2. Check permissions, connectivity, battery optimization and available storage.\n" +
                    "3. Isolate variables: reproduce with one change at a time.\n" +
                    "4. Review recent app/system changes and logcat errors if available.\n" +
                    "5. Apply the smallest reversible fix, then retest.\n" +
                    "Provide the specific error message or symptom for a targeted plan.",
                AnswerSource.OFFLINE_FALLBACK,
                "This is a generic checklist, not a diagnosis of your specific system."
            )
        }
        return null
    }

    private fun parseConversion(text: String): String? {
        val m = Regex("(?:convert\\s+)?(-?\\d+(?:\\.\\d+)?)\\s*(km|kilometers?|mi|miles?|c|elsius|celsius|f|fahrenheit|kg|kilograms?|lb|pounds?)\\s+(?:to|in)\\s+(km|kilometers?|mi|miles?|c|elsius|celsius|f|fahrenheit|kg|kilograms?|lb|pounds?)")
            .find(text) ?: return null
        val value = m.groupValues[1].toDoubleOrNull() ?: return null
        val from = normalizeUnit(m.groupValues[2])
        val to = normalizeUnit(m.groupValues[3])
        fun fmt(d: Double) = String.format(Locale.ROOT, "%.2f", d).trimEnd('0').trimEnd('.')
        return when (from to to) {
            "km" to "mi" -> "${fmt(value)} km = ${fmt(value * 0.621371)} miles"
            "mi" to "km" -> "${fmt(value)} miles = ${fmt(value * 1.609344)} km"
            "c" to "f" -> "${fmt(value)} °C = ${fmt(value * 9.0 / 5.0 + 32.0)} °F"
            "f" to "c" -> "${fmt(value)} °F = ${fmt((value - 32.0) * 5.0 / 9.0)} °C"
            "kg" to "lb" -> "${fmt(value)} kg = ${fmt(value * 2.20462262)} lb"
            "lb" to "kg" -> "${fmt(value)} lb = ${fmt(value / 2.20462262)} kg"
            else -> null
        }
    }

    private fun normalizeUnit(unit: String): String = when {
        unit.startsWith("km") || unit.startsWith("kilometer") -> "km"
        unit == "mi" || unit.startsWith("mile") -> "mi"
        unit == "c" || unit.startsWith("celsius") -> "c"
        unit == "f" || unit.startsWith("fahrenheit") -> "f"
        unit == "kg" || unit.startsWith("kilogram") -> "kg"
        unit == "lb" || unit.startsWith("pound") -> "lb"
        else -> unit
    }

    private fun deviceDiagnostics(): String {
        val ctx = context ?: return "Device diagnostics are unavailable outside an Android context."
        val battery = runCatching {
            val intent = ctx.registerReceiver(null, android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = intent?.getIntExtra("level", -1) ?: -1
            val scale = intent?.getIntExtra("scale", 100) ?: 100
            val charging = intent?.getIntExtra("status", -1) == 2
            val temp = (intent?.getIntExtra("temperature", -1) ?: -1) / 10f
            buildString {
                if (level >= 0) append("Battery ${(level * 100f / scale).roundToInt()}% (${if (charging) "charging" else "not charging"}). ")
                if (temp > 0) append("Battery temperature ${String.format(Locale.ROOT, "%.1f", temp)} °C. ")
            }
        }.getOrDefault("Battery information unavailable. ")
        val storage = runCatching {
            val stat = StatFs(ctx.filesDir.absolutePath)
            val availableMb = stat.availableBytes / (1024 * 1024)
            val totalMb = stat.totalBytes / (1024 * 1024)
            "Storage: $availableMb MB free of $totalMb MB total."
        }.getOrDefault("Storage information unavailable.")
        return "$battery$storage Android ${Build.VERSION.RELEASE} (API ${Build.VERSION.SDK_INT}), ${Build.MODEL}."
    }

    private suspend fun callProvider(request: String, endpoint: String, model: String, apiKey: String): String? =
        withContext(Dispatchers.IO) {
            val url = runCatching { URL(endpoint.trimEnd('/') + "/chat/completions") }.getOrNull() ?: return@withContext null
            val conn = runCatching { url.openConnection() as HttpURLConnection }.getOrNull() ?: return@withContext null
            try {
                conn.requestMethod = "POST"
                conn.connectTimeout = 8_000
                conn.readTimeout = 18_000
                conn.setRequestProperty("Content-Type", "application/json")
                conn.setRequestProperty("Authorization", "Bearer $apiKey")
                conn.doOutput = true
                val body = JSONObject().apply {
                    put("model", model.ifBlank { "gpt-4o-mini" })
                    put("temperature", 0.2)
                    put("messages", org.json.JSONArray().apply {
                        put(JSONObject().apply {
                            put("role", "system")
                            put("content", "You are FRIDAY, a precise and analytical on-phone assistant. " +
                                "Be concise, technically clear, and structured. Never fabricate measurements, " +
                                "results, or external facts. Explicitly distinguish verified information from " +
                                "uncertain inferences. You share the same local permissions and privacy rules as JARVIS.")
                        })
                        put(JSONObject().apply { put("role", "user"); put("content", request) })
                    })
                }.toString()
                conn.outputStream.use { out: OutputStream -> out.write(body.toByteArray(Charsets.UTF_8)) }
                if (conn.responseCode != 200) return@withContext null
                val response = conn.inputStream.use { stream ->
                    BufferedReader(InputStreamReader(stream, Charsets.UTF_8)).readText()
                }
                val choices = JSONObject(response).optJSONArray("choices")
                val message = choices?.optJSONObject(0)?.optJSONObject("message")?.optString("content").orEmpty()
                message.trim().takeIf { it.isNotBlank() }
            } catch (_: Exception) {
                null
            } finally {
                conn.disconnect()
            }
        }
}
