package com.jarvis.family

import com.jarvis.family.data.database.DefaultSeed
import com.jarvis.family.domain.model.CommandPermission
import com.jarvis.family.domain.usecase.CommandParser
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandParserTest {
    private val rules = DefaultSeed.defaultCommands(1L).map { it.toDomain() }

    @Test
    fun longestTriggerPhraseWins() {
        val parsed = CommandParser.parse("next song", rules)
        assertNotNull(parsed)
        assertEquals("next_song", parsed!!.rule.id)
    }

    @Test
    fun matchesNormalizedSpeech() {
        val parsed = CommandParser.parse("Hey JARVIS, what's the time?", rules)
        assertNotNull(parsed)
        assertEquals("tell_time", parsed!!.rule.id)
        assertEquals(CommandPermission.TIME, parsed.rule.requiredPermission)
    }

    @Test
    fun ignoresDisabledRules() {
        val disabled = rules.map { if (it.id == "tell_time") it.copy(enabled = false) else it }
        assertNull(CommandParser.parse("what time is it", disabled))
    }

    @Test
    fun returnsNullForUnknownCommand() {
        assertNull(CommandParser.parse("tell me a joke about toasters", rules))
        assertNull(CommandParser.parse("   ", rules))
    }

    @Test
    fun extractsCallTargetAndSongQuery() {
        assertEquals("dad", CommandParser.extractCallTarget("Hey JARVIS, call Dad please"))
        assertEquals("mom", CommandParser.extractCallTarget("FRIDAY, dial mom on the phone"))
        assertEquals("bohemian rhapsody", CommandParser.extractSongQuery("play Bohemian Rhapsody"))
        assertTrue(CommandParser.extractSongQuery("play music").isEmpty())
    }
}
