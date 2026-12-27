package com.jarvis.family

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.usecase.CommandRouter
import com.jarvis.family.domain.usecase.TimeParser
import com.jarvis.family.domain.model.UnknownSpeakerPolicy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** On-device checks for local storage, encryption, PIN hashing and core command logic. */
@RunWith(AndroidJUnit4::class)
class AppIntegrationTest {

    @Test
    fun usesExpectedPackageName() {
        assertEquals("com.jarvis.family", InstrumentationRegistry.getInstrumentation().targetContext.packageName)
    }

    @Test
    fun initializesLocalDatabaseWithOwnerAndDefaultRules() = runBlocking {
        val container = AppContainer.get(ApplicationProvider.getApplicationContext())
        container.initialize()
        val profiles = container.repository.getProfiles()
        val rules = container.repository.getCommandRules()
        assertTrue("Owner profile should be seeded", profiles.any { it.isOwner })
        assertTrue("Default command rules should be seeded", rules.size >= 15)
        val timeRule = rules.first { it.id == "tell_time" }
        val owner = profiles.first { it.isOwner }
        assertEquals(null, CommandRouter.authorizeRule(timeRule, owner, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
    }

    @Test
    fun secureStoreRoundTripsEncryptedValues() {
        val container = AppContainer.get(ApplicationProvider.getApplicationContext())
        container.secureStore.putString("androidTest_probe", "sensitive-value-123")
        assertEquals("sensitive-value-123", container.secureStore.getString("androidTest_probe"))
        container.secureStore.remove("androidTest_probe")
        assertEquals(null, container.secureStore.getString("androidTest_probe"))
    }

    @Test
    fun adminPinHashingAndVerificationWorkLocally() {
        val container = AppContainer.get(ApplicationProvider.getApplicationContext())
        assertTrue(container.security.setAdminPin("246810"))
        assertTrue(container.security.hasAdminPin())
        assertTrue(container.security.verifyAdminPin("246810"))
        assertFalse(container.security.verifyAdminPin("000000"))
    }

    @Test
    fun timeParserProducesFutureTimestampOnDevice() {
        val now = System.currentTimeMillis()
        val parsed = TimeParser.parse("remind me in 15 minutes", now)
        assertNotNull(parsed)
        assertTrue(parsed!!.scheduledAtMillis > now)
    }
}
