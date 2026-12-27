package com.jarvis.family

import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.VoiceGenderPreference
import com.jarvis.family.domain.usecase.AdvancedAssistantEngine
import com.jarvis.family.domain.usecase.AnswerSource
import com.jarvis.family.domain.usecase.SafeCalculator
import com.jarvis.family.voice.speaker.AcousticFeatures
import com.jarvis.family.voice.synthesis.VoiceEngine
import com.jarvis.family.voice.wakeword.WakeWordDetector
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sin
import kotlin.math.PI

class DomainLogicTest {

    @Test
    fun wakeWordDetectorRoutesBothAssistants() {
        val jarvis = WakeWordDetector.detect("Hey JARVIS, what time is it?")
        assertNotNull(jarvis)
        assertEquals(AssistantId.JARVIS, jarvis!!.assistant)
        assertEquals("what time is it?", jarvis.remainingCommand)

        val friday = WakeWordDetector.detect("Okay FRIDAY: run diagnostics")
        assertNotNull(friday)
        assertEquals(AssistantId.FRIDAY, friday!!.assistant)
        assertEquals("run diagnostics", friday.remainingCommand)

        assertNull(WakeWordDetector.detect("please set an alarm"))
    }

    @Test
    fun wakeWordDetectorSupportsCustomWakePhrases() {
        val match = WakeWordDetector.detect("Computer, play music", "Computer", "Friday AI")
        assertNotNull(match)
        assertEquals(AssistantId.JARVIS, match!!.assistant)
        assertEquals("play music", match.remainingCommand)
    }

    @Test
    fun wakeWordDetectorDetectsExplicitSwitch() {
        assertEquals(AssistantId.FRIDAY, WakeWordDetector.detectExplicitSwitch("JARVIS, activate FRIDAY"))
        assertEquals(AssistantId.JARVIS, WakeWordDetector.detectExplicitSwitch("FRIDAY, return control to JARVIS"))
        assertNull(WakeWordDetector.detectExplicitSwitch("play some music"))
    }

    @Test
    fun safeCalculatorEvaluatesArithmeticSafely() {
        assertEquals(11.0, SafeCalculator.evaluate("2 + 3 * (4 - 1)"))
        assertEquals(15.0, SafeCalculator.evaluate("(2 + 3) * (4 - 1)"))
        assertEquals(9.0, SafeCalculator.evaluate("3 ^ 2"))
        assertEquals(-4.0, SafeCalculator.evaluate("-(2 + 2)"))
        assertEquals(2.5, SafeCalculator.evaluate("5 / 2"))
        assertNull(SafeCalculator.evaluate("5 / 0"))
        assertNull(SafeCalculator.evaluate("2 +"))
        assertNull(SafeCalculator.evaluate("Runtime.getRuntime()"))
    }

    @Test
    fun voiceGenderHeuristicIsDocumentedAndDeterministic() {
        assertEquals(VoiceGenderPreference.FEMALE, VoiceEngine.inferGender("Google US English Female"))
        assertEquals(VoiceGenderPreference.MALE, VoiceEngine.inferGender("Google UK English Male"))
        assertEquals(VoiceGenderPreference.ANY, VoiceEngine.inferGender("System Default Voice"))
    }

    @Test
    fun advancedLocalAnalysisUsesVerifiedDeterministicData() {
        val engine = AdvancedAssistantEngine(null)
        val calc = engine.localAnalysis("calculate 12 * 12")
        assertNotNull(calc)
        assertEquals(AnswerSource.LOCAL_DETERMINISTIC, calc!!.source)
        assertTrue(calc.text.contains("144"))

        val conversion = engine.localAnalysis("convert 10 km to miles")
        assertNotNull(conversion)
        assertTrue(conversion!!.text.contains("6.21"))

        val fahrenheit = engine.localAnalysis("convert 100 c to f")
        assertNotNull(fahrenheit)
        assertTrue(fahrenheit!!.text.contains("212"))

        val troubleshooting = engine.localAnalysis("troubleshoot my device")
        assertNotNull(troubleshooting)
        assertEquals(AnswerSource.OFFLINE_FALLBACK, troubleshooting!!.source)

        assertNull(engine.localAnalysis("what is the meaning of life?"))
    }

    @Test
    fun acousticFeaturesAreInformationalOnly() {
        val sampleRate = 16_000
        val samples = ShortArray(sampleRate) { (sin(2.0 * PI * 220 * it / sampleRate) * 12_000).toInt().toShort() }
        val a = AcousticFeatures.extract(samples, sampleRate)
        assertNotNull(a)
        assertEquals(AcousticFeatures.FEATURE_COUNT, a!!.size)
        assertEquals(1f, AcousticFeatures.cosineSimilarity(a, a), 0.001f)
        val norm = a.sumOf { (it * it).toDouble() }
        assertEquals(1.0, norm, 0.001)
        assertNull(AcousticFeatures.extract(ShortArray(100), sampleRate))
        assertEquals(0f, AcousticFeatures.cosineSimilarity(a, FloatArray(AcousticFeatures.FEATURE_COUNT)), 0.001f)
        assertTrue(abs(AcousticFeatures.cosineSimilarity(a, a.copyOf())) - 1f < 1e-4f)
    }
}
