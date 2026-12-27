package com.jarvis.family

import com.jarvis.family.data.database.DefaultSeed
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.CommandPermission
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.domain.model.UnknownSpeakerPolicy
import com.jarvis.family.domain.usecase.CommandRouter
import com.jarvis.family.domain.usecase.ConfirmationKind
import com.jarvis.family.domain.usecase.GUEST_PROFILE_ID
import com.jarvis.family.domain.usecase.RouteDecision
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CommandRouterTest {
    private val rules = DefaultSeed.defaultCommands(1L).map { it.toDomain() }
    private val owner = FamilyProfile(id = 1L, name = "Owner", relationship = "Administrator", isOwner = true)
    private val child = FamilyProfile(id = 2L, name = "Child", relationship = "Child",
        nicknames = emptyList(), enabled = true)
    private val disabledChild = child.copy(enabled = false)

    private fun rule(id: String) = rules.first { it.id == id }

    @Test
    fun ownerIsAllowedAllEnabledCommands() {
        rules.forEach { assertNull("Owner should be allowed: ${it.id}", CommandRouter.authorizeRule(it, owner, UnknownSpeakerPolicy.STRICT_ONLY_TIME)) }
    }

    @Test
    fun nonOwnerDeniedByDefaultExceptAllowedProfileIds() {
        val time = rule("tell_time").copy(allowedProfileIds = listOf(2L))
        assertNull(CommandRouter.authorizeRule(time, child, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
        assertNotNull(CommandRouter.authorizeRule(rule("call_contact"), child, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
    }

    @Test
    fun ownerOnlyRulesAlwaysDeniedForNonOwner() {
        val denial = CommandRouter.authorizeRule(rule("change_settings").copy(allowedProfileIds = listOf(2L)), child, UnknownSpeakerPolicy.STRICT_ONLY_TIME)
        assertNotNull(denial)
        assertTrue(denial!!.contains("administrator"))
    }

    @Test
    fun disabledProfileIsBlocked() {
        assertNotNull(CommandRouter.authorizeRule(rule("tell_time").copy(allowedProfileIds = listOf(2L)), disabledChild, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
    }

    @Test
    fun disabledRuleIsBlockedEvenForOwner() {
        val denial = CommandRouter.authorizeRule(rule("tell_time").copy(enabled = false), owner, UnknownSpeakerPolicy.STRICT_ONLY_TIME)
        assertNotNull(denial)
        assertTrue(denial!!.contains("disabled"))
    }

    @Test
    fun unknownSpeakerPoliciesAreEnforced() {
        assertNull(CommandRouter.authorizeRule(rule("tell_time"), null, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
        assertNotNull(CommandRouter.authorizeRule(rule("play_music"), null, UnknownSpeakerPolicy.STRICT_ONLY_TIME))
        assertNotNull(CommandRouter.authorizeRule(rule("tell_time"), null, UnknownSpeakerPolicy.BLOCK_ALL))
        val guestMusic = rule("play_music").copy(allowedProfileIds = listOf(GUEST_PROFILE_ID))
        assertNull(CommandRouter.authorizeRule(guestMusic, null, UnknownSpeakerPolicy.ALLOW_GUEST_COMMANDS))
        assertNotNull(CommandRouter.authorizeRule(rule("call_contact"), null, UnknownSpeakerPolicy.ALLOW_GUEST_COMMANDS))
    }

    @Test
    fun confirmationKindsAreAssigned() {
        assertEquals(ConfirmationKind.CALL, CommandRouter.confirmationFor(rule("call_contact")))
        assertEquals(ConfirmationKind.DEVICE_AUTH, CommandRouter.confirmationFor(rule("change_settings")))
        assertEquals(ConfirmationKind.REMINDER_CANCEL, CommandRouter.confirmationFor(rule("cancel_reminder")))
        assertEquals(ConfirmationKind.NONE, CommandRouter.confirmationFor(rule("tell_time")))
    }

    @Test
    fun routesAddressedCommandToOtherAssistantWithSamePermissions() {
        val decision = CommandRouter.route(
            cleanedCommand = "what time is it",
            addressedAssistant = AssistantId.FRIDAY,
            activeAssistant = AssistantId.JARVIS,
            profile = owner,
            policy = UnknownSpeakerPolicy.STRICT_ONLY_TIME,
            rules = rules
        )
        assertTrue(decision is RouteDecision.SwitchAssistant)
        val switched = decision as RouteDecision.SwitchAssistant
        assertEquals(AssistantId.FRIDAY, switched.assistant)
        assertEquals("tell_time", switched.pendingCommand?.rule?.id)
    }

    @Test
    fun deniesAddressedCommandWhenProfileNotPermitted() {
        val decision = CommandRouter.route(
            cleanedCommand = "call dad",
            addressedAssistant = AssistantId.FRIDAY,
            activeAssistant = AssistantId.JARVIS,
            profile = child,
            policy = UnknownSpeakerPolicy.STRICT_ONLY_TIME,
            rules = rules
        )
        assertTrue(decision is RouteDecision.Denied)
    }

    @Test
    fun explicitSwitchCommandChangesAssistant() {
        val decision = CommandRouter.route(
            cleanedCommand = "switch to FRIDAY",
            addressedAssistant = null,
            activeAssistant = AssistantId.JARVIS,
            profile = owner,
            policy = UnknownSpeakerPolicy.STRICT_ONLY_TIME,
            rules = rules
        )
        assertTrue(decision is RouteDecision.SwitchAssistant)
        assertEquals(AssistantId.FRIDAY, (decision as RouteDecision.SwitchAssistant).assistant)
    }

    @Test
    fun allDefaultRulesHaveKnownPermissions() {
        assertTrue(rules.size >= 15)
        assertTrue(rules.all { it.requiredPermission in CommandPermission.entries })
    }
}
