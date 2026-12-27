package com.jarvis.family.domain.usecase

import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.CommandPermission
import com.jarvis.family.domain.model.CommandRule
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.domain.model.UnknownSpeakerPolicy

const val GUEST_PROFILE_ID = 0L

enum class ConfirmationKind { NONE, CALL, REMINDER_CANCEL, DEVICE_AUTH }

sealed interface RouteDecision {
    data class Authorized(val parsed: ParsedCommand, val confirmation: ConfirmationKind) : RouteDecision
    data class Denied(val reason: String) : RouteDecision
    data class SwitchAssistant(
        val assistant: AssistantId,
        val reason: String,
        val pendingCommand: ParsedCommand? = null,
        val pendingConfirmation: ConfirmationKind = ConfirmationKind.NONE
    ) : RouteDecision
    data object NoMatch : RouteDecision
}

/**
 * Single authorization point for all voice commands. Both JARVIS and FRIDAY use this exact
 * engine; permissions are enforced here rather than by hiding UI controls.
 */
object CommandRouter {
    fun authorizeRule(
        rule: CommandRule,
        profile: FamilyProfile?,
        policy: UnknownSpeakerPolicy
    ): String? {
        if (!rule.enabled) return "${rule.displayName} is currently disabled in Command settings."

        if (profile == null) {
            return when (policy) {
                UnknownSpeakerPolicy.BLOCK_ALL ->
                    "I cannot confirm who is speaking. Switch to an authenticated family profile first."
                UnknownSpeakerPolicy.STRICT_ONLY_TIME ->
                    if (rule.requiredPermission == CommandPermission.TIME) null
                    else "I cannot run ${rule.displayName} for an unknown speaker. Select an authenticated profile first."
                UnknownSpeakerPolicy.ALLOW_GUEST_COMMANDS ->
                    if (rule.allowedProfileIds.contains(GUEST_PROFILE_ID)) null
                    else "Guest access is not enabled for ${rule.displayName}."
            }
        }

        if (!profile.enabled) return "This family profile is disabled."

        if (rule.ownerOnly || rule.requiredPermission in setOf(
                CommandPermission.SETTINGS, CommandPermission.MANAGE_FAMILY
            )
        ) {
            return if (profile.isOwner) null
            else "${rule.displayName} is restricted to the administrator."
        }

        if (profile.isOwner) return null
        return if (rule.allowedProfileIds.contains(profile.id)) null
        else "${profile.name} is not permitted to use ${rule.displayName}. Ask the administrator in Command settings."
    }

    fun confirmationFor(rule: CommandRule): ConfirmationKind = when {
        rule.requiredPermission == CommandPermission.SETTINGS ||
            rule.requiredPermission == CommandPermission.MANAGE_FAMILY -> ConfirmationKind.DEVICE_AUTH
        rule.requiredPermission == CommandPermission.CALL_CONTACTS -> ConfirmationKind.CALL
        rule.id == "cancel_reminder" || rule.requiresConfirmation -> ConfirmationKind.REMINDER_CANCEL
        else -> ConfirmationKind.NONE
    }

    /**
     * Resolves wake-word targeting, explicit assistant switching, command matching and authorization.
     * [cleanedCommand] must already have the wake phrase removed by [WakeWordDetector].
     */
    fun route(
        cleanedCommand: String,
        addressedAssistant: AssistantId?,
        activeAssistant: AssistantId,
        profile: FamilyProfile?,
        policy: UnknownSpeakerPolicy,
        rules: List<CommandRule>
    ): RouteDecision {
        val switchRule = rules.firstOrNull { it.id == "switch_assistant" }
        val switchRequested = com.jarvis.family.voice.wakeword.WakeWordDetector.detectExplicitSwitch(cleanedCommand)

        if (switchRule != null && switchRequested != null && addressedAssistant == null) {
            val denial = authorizeRule(switchRule, profile, policy)
            return if (denial != null) RouteDecision.Denied(denial)
            else RouteDecision.SwitchAssistant(switchRequested, "Control transferred to ${switchRequested.displayName}.")
        }

        if (addressedAssistant != null && addressedAssistant != activeAssistant && switchRule != null) {
            val denial = authorizeRule(switchRule, profile, policy)
            if (denial != null) return RouteDecision.Denied(denial)
        }

        val parsed = CommandParser.parse(cleanedCommand, rules) ?: return RouteDecision.NoMatch
        val denial = authorizeRule(parsed.rule, profile, policy)
        if (denial != null) return RouteDecision.Denied(denial)

        val confirmation = confirmationFor(parsed.rule)
        if (addressedAssistant != null && addressedAssistant != activeAssistant && switchRule != null) {
            // Addressed to the other assistant: switch identity, then execute the authorized command.
            return RouteDecision.SwitchAssistant(
                addressedAssistant,
                "${addressedAssistant.displayName} online.",
                pendingCommand = parsed,
                pendingConfirmation = confirmation
            )
        }
        return RouteDecision.Authorized(parsed, confirmation)
    }
}
