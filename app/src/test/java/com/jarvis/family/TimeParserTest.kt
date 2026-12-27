package com.jarvis.family

import com.jarvis.family.domain.usecase.TimeParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.ZoneOffset

class TimeParserTest {
    private val zone = ZoneId.of("UTC")
    private val now = LocalDateTime.of(2026, 6, 15, 10, 0).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun parsesRelativeMinutesAndHours() {
        val in30 = TimeParser.parse("remind me in 30 minutes", now, zone)
        assertNotNull(in30)
        assertEquals(now + 30 * 60_000L, in30!!.scheduledAtMillis)
        assertTrue(in30.isExplicitTime)

        val in2h = TimeParser.parse("reminder in 2 hours", now, zone)
        assertNotNull(in2h)
        assertEquals(now + 120 * 60_000L, in2h!!.scheduledAtMillis)
    }

    @Test
    fun parsesNumberWords() {
        val parsed = TimeParser.parse("remind me in a minute", now, zone)
        assertNotNull(parsed)
        assertEquals(now + 60_000L, parsed!!.scheduledAtMillis)
    }

    @Test
    fun parsesExplicitClockTimeWithMeridiem() {
        val pm = TimeParser.parse("remind me to study at 6 PM", now, zone)
        assertNotNull(pm)
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(pm!!.scheduledAtMillis), zone)
        assertEquals(18, dt.hour)
        assertEquals(0, dt.minute)

        val am = TimeParser.parse("remind me at 6:30 AM tomorrow", now, zone)
        assertNotNull(am)
        val dtAm = LocalDateTime.ofInstant(Instant.ofEpochMilli(am!!.scheduledAtMillis), zone)
        assertEquals(6, dtAm.hour)
        assertEquals(30, dtAm.minute)
        assertEquals(16, dtAm.dayOfMonth)
    }

    @Test
    fun parsesNoonAndTomorrowMorning() {
        val noon = TimeParser.parse("reminder tomorrow at noon", now, zone)
        assertNotNull(noon)
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(noon!!.scheduledAtMillis), zone)
        assertEquals(12, dt.hour)
        assertEquals(16, dt.dayOfMonth)
    }

    @Test
    fun rollsPastTimeForwardToNextDay() {
        val past = TimeParser.parse("remind me at 9 AM", now, zone)
        assertNotNull(past)
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(past!!.scheduledAtMillis), zone)
        assertEquals(16, dt.dayOfMonth)
        assertEquals(9, dt.hour)
    }

    @Test
    fun parsesWeekday() {
        // 2026-06-15 is a Monday. "next Friday" should be 2026-06-19.
        val friday = TimeParser.parse("next Friday at 3 PM", now, zone)
        assertNotNull(friday)
        val dt = LocalDateTime.ofInstant(Instant.ofEpochMilli(friday!!.scheduledAtMillis), zone)
        assertEquals(19, dt.dayOfMonth)
        assertEquals(15, dt.hour)
    }

    @Test
    fun extractsReminderTitle() {
        assertEquals("Study", TimeParser.extractReminderTitle("Hey JARVIS, remind me to study at 6 PM"))
        assertEquals("Call dad", TimeParser.extractReminderTitle("FRIDAY, set a reminder to call dad in 20 minutes"))
        assertEquals("JARVIS reminder", TimeParser.extractReminderTitle("remind me at 6 PM"))
    }

    @Test
    fun formatsDateAndRelative() {
        assertEquals("Monday, June 15 at 6:00 PM",
            TimeParser.formatDateTime(LocalDateTime.of(2026, 6, 15, 18, 0)))
        assertEquals("in 30 minutes", TimeParser.formatRelative(now, now + 30 * 60_000L, zone))
        assertEquals("in 2 hours", TimeParser.formatRelative(now, now + 120 * 60_000L, zone))
        assertTrue(TimeParser.isPast(now - 1, now))
        assertFalse(TimeParser.isPast(now + 1, now))
        assertEquals(1L, TimeParser.daysUntil(now, now + 24 * 3600_000L, ZoneOffset.UTC))
    }
}
