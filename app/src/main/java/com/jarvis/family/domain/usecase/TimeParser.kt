package com.jarvis.family.domain.usecase

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.roundToLong

data class ParsedTime(
    val scheduledAtMillis: Long,
    val description: String,
    val isExplicitTime: Boolean
)

/**
 * Pure-Kotlin natural time parser for local reminders. No network or device APIs required.
 * Supported forms: "in 30 minutes", "in 2 hours", "tomorrow", "tomorrow at 6 PM",
 * "at 6:30 PM", "today at 18:00", "at noon", "next Monday at 9 AM".
 */
object TimeParser {
    private val numberWords = mapOf(
        "a" to 1, "an" to 1, "one" to 1, "two" to 2, "three" to 3, "four" to 4,
        "five" to 5, "six" to 6, "seven" to 7, "eight" to 8, "nine" to 9, "ten" to 10,
        "eleven" to 11, "twelve" to 12, "fifteen" to 15, "twenty" to 20, "thirty" to 30,
        "forty" to 40, "forty-five" to 45, "sixty" to 60, "half" to 30
    )

    private val weekdays = mapOf(
        "monday" to DayOfWeek.MONDAY, "tuesday" to DayOfWeek.TUESDAY,
        "wednesday" to DayOfWeek.WEDNESDAY, "thursday" to DayOfWeek.THURSDAY,
        "friday" to DayOfWeek.FRIDAY, "saturday" to DayOfWeek.SATURDAY,
        "sunday" to DayOfWeek.SUNDAY
    )

    fun parse(text: String, nowMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): ParsedTime? {
        val input = text.lowercase(Locale.ROOT).replace(",", " ").replace(Regex("\\s+"), " ").trim()
        val now = LocalDateTime.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zoneId)
        val today = now.toLocalDate()

        // Relative: "in 30 minutes", "in 2 hours", "in a minute"
        val relative = Regex("\\bin\\s+([a-z0-9-]+)\\s+(minute|minutes|min|mins|hour|hours|hr|hrs)\\b")
            .find(input)
        if (relative != null) {
            val amount = parseNumber(relative.groupValues[1]) ?: return null
            val unit = relative.groupValues[2]
            val minutes = if (unit.startsWith("h") || unit.startsWith("hr")) amount * 60 else amount
            if (minutes <= 0) return null
            val target = now.plusMinutes(minutes.toLong())
            return ParsedTime(
                target.atZone(zoneId).toInstant().toEpochMilli(),
                formatDateTime(target),
                isExplicitTime = true
            )
        }

        val timePart = parseClockTime(input) ?: LocalTime.of(9, 0)
        val hasExplicitClock = parseClockTime(input) != null

        // Weekday: "next Monday at 9 AM" / "Monday at 3 PM"
        val weekdayMatch = Regex("\\b(next\\s+)?(monday|tuesday|wednesday|thursday|friday|saturday|sunday)\\b")
            .find(input)
        if (weekdayMatch != null) {
            val targetDay = weekdays[weekdayMatch.groupValues[2]] ?: return null
            val nextWeek = weekdayMatch.groupValues[1].isNotBlank()
            var date = today.with(targetDay)
            if (!date.isAfter(today) || (nextWeek && date.isEqual(today))) date = date.plusWeeks(1)
            var dateTime = LocalDateTime.of(date, timePart)
            if (!dateTime.isAfter(now)) dateTime = dateTime.plusWeeks(1)
            return ParsedTime(dateTime.atZone(zoneId).toInstant().toEpochMilli(), formatDateTime(dateTime), true)
        }

        val isTomorrow = Regex("\\btomorrow\\b").containsMatchIn(input)
        val isToday = Regex("\\btoday\\b").containsMatchIn(input)
        val isMorning = Regex("\\bmorning\\b").containsMatchIn(input)
        val isEvening = Regex("\\b(evening|tonight|afternoon)\\b").containsMatchIn(input)
        val resolvedTime = when {
            hasExplicitClock -> timePart
            isMorning -> LocalTime.of(9, 0)
            isEvening -> LocalTime.of(18, 0)
            else -> LocalTime.of(9, 0)
        }

        var date = when {
            isTomorrow -> today.plusDays(1)
            isToday -> today
            hasExplicitClock || isEvening || isMorning -> today
            else -> today.plusDays(1)
        }
        var dateTime = LocalDateTime.of(date, resolvedTime)
        if (!dateTime.isAfter(now)) dateTime = dateTime.plusDays(1)
        return ParsedTime(dateTime.atZone(zoneId).toInstant().toEpochMilli(), formatDateTime(dateTime), hasExplicitClock)
    }

    private fun parseClockTime(input: String): LocalTime? {
        if (Regex("\\b(noon|midday)\\b").containsMatchIn(input)) return LocalTime.of(12, 0)
        if (Regex("\\b(midnight)\\b").containsMatchIn(input)) return LocalTime.of(0, 0)

        val match = Regex("\\b(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm|a\\.m\\.|p\\.m\\.)?\\b")
            .findAll(input)
            .firstOrNull { m ->
                val hour = m.groupValues[1].toIntOrNull() ?: return@firstOrNull false
                val minute = m.groupValues[2].ifBlank { "0" }.toIntOrNull() ?: return@firstOrNull false
                hour in 1..12 && minute in 0..59
            } ?: return null

        var hour = match.groupValues[1].toInt()
        val minute = match.groupValues[2].ifBlank { "0" }.toInt()
        val meridiem = match.groupValues[3].lowercase(Locale.ROOT)
        when {
            meridiem.startsWith("p") && hour != 12 -> hour += 12
            meridiem.startsWith("a") && hour == 12 -> hour = 0
            meridiem.isEmpty() && hour < 8 -> hour += 12 // "at 6" typically means 6 PM for reminders
        }
        return if (hour in 0..23) LocalTime.of(hour, minute) else null
    }

    private fun parseNumber(token: String): Int? {
        return token.toIntOrNull() ?: numberWords[token.lowercase(Locale.ROOT)]
    }

    fun formatDateTime(dateTime: LocalDateTime): String {
        val hour = dateTime.hour
        val displayHour = when {
            hour == 0 -> 12
            hour > 12 -> hour - 12
            else -> hour
        }
        val amPm = if (hour < 12) "AM" else "PM"
        val minute = dateTime.minute.toString().padStart(2, '0')
        return "${dateTime.dayOfWeek.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercaseChar() }}, " +
            "${dateTime.month.name.lowercase(Locale.ROOT).replaceFirstChar { it.uppercaseChar() }} ${dateTime.dayOfMonth} " +
            "at $displayHour:$minute $amPm"
    }

    fun formatRelative(nowMillis: Long, targetMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): String {
        val minutes = ((targetMillis - nowMillis) / 60_000.0).roundToLong()
        return when {
            minutes < 1 -> "in less than a minute"
            minutes < 60 -> "in $minutes minute${if (minutes == 1L) "" else "s"}"
            else -> {
                val hours = minutes / 60
                "in $hours hour${if (hours == 1L) "" else "s"}"
            }
        }
    }

    fun extractReminderTitle(raw: String): String {
        var title = raw.lowercase(Locale.ROOT)
            .replace(Regex("^(hey|hello|wake up)?\\s*(jarvis|friday)[,\\s]+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(please\\s+)?(set|create|add|make|schedule)\\s+(me\\s+)?(a\\s+)?reminder\\s*", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^remind\\s+me\\s+(to\\s+)?", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^to\\s+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("\\b(tomorrow|today|tonight|next\\s+(monday|tuesday|wednesday|thursday|friday|saturday|sunday))\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\b(at|in|on|for|the)\\s+\\d{1,2}(:\\d{2})?\\s*(am|pm|a\\.m\\.|p\\.m\\.|minutes?|mins?|hours?|hrs?)?\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\b(morning|evening|afternoon|noon|midnight|please)\\b", RegexOption.IGNORE_CASE), " ")
            .replace(Regex("\\s+"), " ")
            .trim(' ', ',', '.', '!', '?')
        if (title.length > 2) {
            title = title.replaceFirstChar { it.uppercase() }
        }
        return title.ifBlank { "JARVIS reminder" }
    }

    fun isPast(targetMillis: Long, nowMillis: Long = System.currentTimeMillis()): Boolean = targetMillis <= nowMillis

    fun daysUntil(nowMillis: Long, targetMillis: Long, zoneId: ZoneId = ZoneId.systemDefault()): Long {
        val a = LocalDate.ofInstant(java.time.Instant.ofEpochMilli(nowMillis), zoneId)
        val b = LocalDate.ofInstant(java.time.Instant.ofEpochMilli(targetMillis), zoneId)
        return ChronoUnit.DAYS.between(a, b)
    }
}
