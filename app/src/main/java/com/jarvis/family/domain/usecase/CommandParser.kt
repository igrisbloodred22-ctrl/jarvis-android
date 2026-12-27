package com.jarvis.family.domain.usecase

import com.jarvis.family.domain.model.CommandRule
import java.util.Locale

data class ParsedCommand(
    val rule: CommandRule,
    val arguments: String,
    val matchedPhrase: String
)

/** Matches user speech against configurable trigger phrases with word-boundary awareness. */
object CommandParser {
    fun parse(input: String, rules: List<CommandRule>): ParsedCommand? {
        val normalized = normalize(input)
        if (normalized.isBlank()) return null
        val enabled = rules.filter { it.enabled }
        // Longest trigger phrase wins so "next song" beats "song" or "play music".
        val candidates = enabled.flatMap { rule ->
            rule.triggerPhrases.filter { it.isNotBlank() }.map { phrase ->
                Triple(rule, normalize(phrase), phrase)
            }
        }.sortedByDescending { it.second.length }

        for ((rule, phrase, originalPhrase) in candidates) {
            val pattern = Regex("(?:^|\\b)${Regex.escape(phrase)}(?:\\b|$)")
            val match = pattern.find(normalized) ?: continue
            val before = normalized.substring(0, match.range.first).trim()
            val after = normalized.substring(match.range.last + 1).trim(' ', ',', '.', '!', '?')
            val arguments = listOf(before, after).filter { it.isNotBlank() }.joinToString(" ").trim()
            return ParsedCommand(rule, arguments, originalPhrase)
        }
        return null
    }

    fun extractCallTarget(commandText: String): String {
        var text = commandText.lowercase(Locale.ROOT)
        text = text.replace(Regex("^(hey|hello|wake up)?\\s*(jarvis|friday)[,\\s]+", RegexOption.IGNORE_CASE), "")
        text = text.replace(Regex("^(please\\s+)?(can you\\s+|could you\\s+)?(call|dial|phone|ring|get me|connect me to|place a call to)\\s+", RegexOption.IGNORE_CASE), "")
        text = text.replace(Regex("^(the\\s+)?(contact\\s+|number\\s+)?", RegexOption.IGNORE_CASE), "")
        text = text.replace(Regex("\\b(on (the )?phone|please|now|for me|him|her|them)\\b", RegexOption.IGNORE_CASE), " ")
        return text.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '!', '?')
    }

    fun extractSongQuery(commandText: String): String {
        var text = commandText.lowercase(Locale.ROOT)
        text = text.replace(Regex("^(hey|hello|wake up)?\\s*(jarvis|friday)[,\\s]+", RegexOption.IGNORE_CASE), "")
        text = text.replace(Regex("^(please\\s+)?(can you\\s+|could you\\s+)?(play|put on|start|resume)\\s+", RegexOption.IGNORE_CASE), "")
        text = text.replace(Regex("\\b(some|the|a|music|song|songs|track|audio|on my phone|please)\\b", RegexOption.IGNORE_CASE), " ")
        return text.replace(Regex("\\s+"), " ").trim(' ', ',', '.', '!', '?')
    }

    fun normalize(input: String): String =
        input.lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s-]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
}
