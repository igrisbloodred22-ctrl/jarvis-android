package com.jarvis.family.voice.wakeword

import com.jarvis.family.domain.model.AssistantId
import java.util.Locale

data class WakeWordMatch(
    val assistant: AssistantId,
    val consumedPrefix: String,
    val remainingCommand: String
)

/**
 * Deterministic on-device phrase detection. Runs entirely locally on recognized text;
 * no audio is recorded or transmitted by this component.
 */
object WakeWordDetector {
    val JARVIS_PHRASES = listOf(
        "hey jarvis", "hello jarvis", "wake up jarvis", "jarvis"
    )
    val FRIDAY_PHRASES = listOf(
        "hey friday", "hello friday", "wake up friday", "friday"
    )

    /**
     * Detects which assistant was addressed and strips the activation phrase (including a
     * trailing comma/colon) so the remaining text can be routed as a command.
     * Returns null when neither assistant is named.
     */
    fun detect(input: String, customJarvisWake: String? = null, customFridayWake: String? = null): WakeWordMatch? {
        val normalized = input.lowercase(Locale.ROOT).replace(Regex("\\s+"), " ").trim()
        val candidates = buildList {
            customJarvisWake?.takeIf { it.isNotBlank() }?.let { add(AssistantId.JARVIS to it.lowercase(Locale.ROOT).trim()) }
            customFridayWake?.takeIf { it.isNotBlank() }?.let { add(AssistantId.FRIDAY to it.lowercase(Locale.ROOT).trim()) }
            JARVIS_PHRASES.forEach { add(AssistantId.JARVIS to it) }
            FRIDAY_PHRASES.forEach { add(AssistantId.FRIDAY to it) }
        }.sortedByDescending { it.second.length }

        for ((assistant, phrase) in candidates) {
            // Only match at start or after "okay/ok/alright", and require a word boundary.
            val pattern = Regex("(?:^|(?:okay|ok|alright)\\s+)${Regex.escape(phrase)}(?=[\\s,:.!?]|$)")
            val match = pattern.find(normalized) ?: continue
            val remainder = normalized.substring(match.range.last + 1)
                .trimStart(' ', ',', ':', '.', '!', '?')
                .trim()
            return WakeWordMatch(assistant, match.value.trim(), remainder)
        }
        return null
    }

    /** Detects explicit voice switching such as "JARVIS, activate FRIDAY" or "switch to JARVIS". */
    fun detectExplicitSwitch(input: String): AssistantId? {
        val text = input.lowercase(Locale.ROOT)
        val switchToFriday = Regex("\\b(switch|change|transfer|hand over|return control|activate|enable|engage|summon)\\b.*\\bfriday\\b")
            .containsMatchIn(text)
        val switchToJarvis = Regex("\\b(switch|change|transfer|hand over|return control|activate|enable|engage|summon)\\b.*\\bjarvis\\b")
            .containsMatchIn(text)
        return when {
            switchToFriday && !switchToJarvis -> AssistantId.FRIDAY
            switchToJarvis && !switchToFriday -> AssistantId.JARVIS
            // "FRIDAY, return control to JARVIS" / "JARVIS, activate FRIDAY"
            Regex("\\bfriday\\b.*\\b(to|back to)\\s+jarvis\\b").containsMatchIn(text) -> AssistantId.JARVIS
            Regex("\\bjarvis\\b.*\\b(to|back to)\\s+friday\\b").containsMatchIn(text) -> AssistantId.FRIDAY
            else -> null
        }
    }

    fun containsAnyWakePhrase(
        input: String,
        customJarvisWake: String? = null,
        customFridayWake: String? = null
    ): Boolean = detect(input, customJarvisWake, customFridayWake) != null
}
