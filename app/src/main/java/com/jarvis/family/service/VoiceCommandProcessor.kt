package com.jarvis.family.service

import android.Manifest
import android.content.Intent
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.CommandOutcome
import com.jarvis.family.domain.model.Reminder
import com.jarvis.family.domain.usecase.AnswerSource
import com.jarvis.family.domain.usecase.CommandParser
import com.jarvis.family.domain.usecase.CommandRouter
import com.jarvis.family.domain.usecase.ConfirmationKind
import com.jarvis.family.domain.usecase.GUEST_PROFILE_ID
import com.jarvis.family.domain.usecase.ParsedCommand
import com.jarvis.family.domain.usecase.RouteDecision
import com.jarvis.family.domain.usecase.TimeParser
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.reminders.ReminderScheduler
import com.jarvis.family.reminders.SchedulingResult
import com.jarvis.family.voice.wakeword.WakeWordDetector
import kotlinx.coroutines.flow.first
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Executes authorized commands for both JARVIS and FRIDAY. All permission checks happen in
 * [CommandRouter] before any action is invoked here.
 */
class VoiceCommandProcessor(private val container: AppContainer) {
    private val repo = container.repository
    private val prefs = container.prefs

    suspend fun process(rawInput: String, requireWakeWord: Boolean = false): CommandOutcome {
        val input = rawInput.trim()
        if (input.isBlank()) return CommandOutcome.NoMatch
        val assistant = prefs.currentAssistant()
        val jarvisWake = prefs.wakePhrase(AssistantId.JARVIS).first()
        val fridayWake = prefs.wakePhrase(AssistantId.FRIDAY).first()
        val wake = WakeWordDetector.detect(input, jarvisWake, fridayWake)
        if (requireWakeWord && wake == null) return CommandOutcome.NoMatch

        val cleaned = wake?.remainingCommand ?: input
        if (cleaned.isBlank()) {
            val greeting = if (wake?.assistant == AssistantId.FRIDAY)
                "FRIDAY online. Systems ready."
            else "JARVIS at your service."
            return CommandOutcome.Response(wake?.assistant ?: assistant, greeting)
        }

        val profileId = prefs.currentProfileId()
        val profile = if (profileId == GUEST_PROFILE_ID) null else repo.getProfile(profileId)
        val policy = prefs.currentPolicy()
        val rules = repo.getCommandRules()
        val decision = CommandRouter.route(cleaned, wake?.assistant, assistant, profile, policy, rules)

        return when (decision) {
            RouteDecision.NoMatch -> CommandOutcome.Response(
                assistant,
                "I do not have a command for that. You can ask for the time, call a saved contact, " +
                    "play music, set a reminder, or switch between JARVIS and FRIDAY."
            )
            is RouteDecision.Denied -> CommandOutcome.Response(assistant, decision.reason)
            is RouteDecision.SwitchAssistant -> {
                prefs.setActiveAssistant(decision.assistant)
                if (prefs.currentSoundFeedback()) container.voiceEngine.playFeedbackTone()
                if (decision.pendingCommand != null) {
                    val result = execute(
                        decision.pendingCommand,
                        decision.pendingConfirmation,
                        decision.assistant,
                        cleaned
                    )
                    // Prepend the short identity announcement to the command result when appropriate.
                    when (result) {
                        is CommandOutcome.Response -> result.copy(
                            assistant = decision.assistant,
                            text = "${decision.reason} ${result.text}",
                            uiMessage = "${decision.reason}\n${result.uiMessage}"
                        )
                        else -> result
                    }
                } else {
                    CommandOutcome.Response(decision.assistant, decision.reason)
                }
            }
            is RouteDecision.Authorized -> execute(decision.parsed, decision.confirmation, assistant, cleaned)
        }
    }

    private suspend fun execute(
        parsed: ParsedCommand,
        confirmation: ConfirmationKind,
        assistant: AssistantId,
        cleanedCommand: String
    ): CommandOutcome {
        val args = parsed.arguments
        return try {
            when (parsed.rule.id) {
                "tell_time" -> tellTime(assistant)
                "call_contact" -> resolveCall(assistant, CommandParser.extractCallTarget(cleanedCommand))
                "play_music" -> playMusic(assistant, CommandParser.extractSongQuery(cleanedCommand))
                "pause_music" -> musicAction(assistant, "Music paused.") { container.musicController.pause() }
                "resume_music" -> musicAction(assistant, "Resuming music.") { container.musicController.resume() }
                "stop_music" -> musicAction(assistant, "Music stopped.") { container.musicController.stop() }
                "next_song" -> musicAction(assistant, "Skipping to the next song.") { container.musicController.next() }
                "previous_song" -> musicAction(assistant, "Returning to the previous song.") { container.musicController.previous() }
                "create_reminder" -> createReminder(assistant, cleanedCommand)
                "show_reminders" -> showReminders(assistant)
                "cancel_reminder" -> {
                    val next = repo.getScheduledReminders().firstOrNull()
                    if (next == null) CommandOutcome.Response(assistant, "You have no active reminders to cancel.")
                    else CommandOutcome.ConfirmSensitiveAction(
                        "Cancel reminder",
                        "Cancel \"${next.title}\"?",
                        "cancel_reminder:${next.id}"
                    )
                }
                "calculate", "diagnostics", "advanced_ai" -> advancedResponse(assistant, cleanedCommand, args)
                "switch_assistant" -> CommandOutcome.Response(
                    assistant,
                    "I am already ${assistant.displayName}. Say \"switch to FRIDAY\" or \"switch to JARVIS\" to change assistants."
                )
                "change_settings" -> CommandOutcome.ConfirmSensitiveAction(
                    "Administrator verification",
                    "Confirm your identity to open assistant settings.",
                    "nav:settings"
                )
                "manage_family" -> CommandOutcome.ConfirmSensitiveAction(
                    "Administrator verification",
                    "Confirm your identity to manage family profiles and permissions.",
                    "nav:family"
                )
                else -> CommandOutcome.Response(assistant, "That command is recognized but not implemented.")
            }
        } catch (e: Exception) {
            CommandOutcome.Error("Could not complete that command: ${e.message ?: "unexpected error"}")
        }
    }

    /** Called by the UI after the user confirms a call, cancellation or device authentication. */
    suspend fun executeConfirmed(pendingAction: String): CommandOutcome {
        val assistant = prefs.currentAssistant()
        return when {
            pendingAction.startsWith("call:") -> {
                val contactId = pendingAction.substringAfter("call:")
                val alias = repo.getContactAliases().firstOrNull { it.contactId == contactId }
                    ?: return CommandOutcome.Error("The selected contact is no longer available.")
                CommandOutcome.OpenDialer(alias.phoneNumber, alias.displayName)
            }
            pendingAction.startsWith("cancel_reminder:") -> {
                val id = pendingAction.substringAfter("cancel_reminder:").toLongOrNull()
                    ?: return CommandOutcome.Error("Invalid reminder.")
                val reminder = repo.getReminder(id) ?: return CommandOutcome.Error("Reminder not found.")
                ReminderScheduler.cancel(container.appContext, reminder.id)
                repo.updateReminder(reminder.copy(status = "CANCELLED"))
                CommandOutcome.Response(assistant, "Reminder \"${reminder.title}\" cancelled.")
            }
            pendingAction.startsWith("nav:") -> CommandOutcome.Navigate(pendingAction.substringAfter("nav:"))
            else -> CommandOutcome.Error("Unknown confirmation action.")
        }
    }

    private fun tellTime(assistant: AssistantId): CommandOutcome.Response {
        val now = Date()
        val time = SimpleDateFormat("h:mm a", Locale.getDefault()).format(now)
        val date = SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now)
        val text = if (assistant == AssistantId.FRIDAY)
            "Local time: $time. Date: $date. Time zone: ${java.util.TimeZone.getDefault().id}."
        else "It is $time, $date."
        return CommandOutcome.Response(assistant, text)
    }

    private suspend fun resolveCall(assistant: AssistantId, target: String): CommandOutcome {
        if (target.isBlank()) return CommandOutcome.Response(assistant, "Who would you like me to call?")
        if (!container.permissions.isGranted(Manifest.permission.READ_CONTACTS)) {
            return CommandOutcome.Response(
                assistant,
                "Contacts permission is off. Enable it in Settings so I can find $target."
            )
        }
        val matches = container.contacts.resolveContact(target, repo.getContactAliases())
        return when (matches.size) {
            0 -> CommandOutcome.Response(
                assistant,
                "I could not find a contact for \"$target\". Link a contact and nickname in Family settings."
            )
            1 -> {
                val contact = matches.first()
                val question = "I found ${contact.displayName} for \"$target\". Do you want me to call ${contact.displayName}?"
                CommandOutcome.ConfirmCall(contact, target, question)
            }
            else -> CommandOutcome.AmbiguousCall(matches, target)
        }
    }

    private suspend fun playMusic(assistant: AssistantId, songQuery: String): CommandOutcome {
        if (!container.permissions.allGranted(AppPermissions.mediaAudio()) && songQuery.isBlank()) {
            return CommandOutcome.Response(
                assistant,
                "Audio access is off. Grant music permission to browse your local songs, or import a file in Music settings."
            )
        }
        val hasMediaPermission = container.permissions.allGranted(AppPermissions.mediaAudio())
        val tracks = if (hasMediaPermission) container.musicRepository.queryLocalTracks() else emptyList()
        val imported = prefs.importedAudioUris.first().mapNotNull { uri ->
            runCatching { container.musicRepository.documentTrack(android.net.Uri.parse(uri)) }.getOrNull()
        }
        val all = tracks + imported
        if (all.isEmpty()) {
            return CommandOutcome.Response(
                assistant,
                if (hasMediaPermission)
                    "No local music was found. Import an audio file from Music settings to get started."
                else
                    "Audio access is off. Grant music permission to browse local songs, or import a file in Music settings."
            )
        }
        val selected = if (songQuery.isBlank()) all.first()
        else container.musicRepository.findByTitle(all, songQuery)
            ?: return CommandOutcome.Response(assistant, "I could not find a song matching \"$songQuery\" on this phone.")

        container.musicController.playTracks(
            all,
            startIndex = all.indexOfFirst { it.id == selected.id }.coerceAtLeast(0),
            shuffle = prefs.musicShuffle.first(),
            repeat = prefs.musicRepeat.first()
        )
        val label = if (songQuery.isBlank()) "Playing ${selected.title}" else "Playing ${selected.title} by ${selected.artist}"
        return CommandOutcome.Response(assistant, "$label.")
    }

    private suspend fun musicAction(
        assistant: AssistantId,
        message: String,
        action: suspend () -> Unit
    ): CommandOutcome {
        action()
        return CommandOutcome.Response(assistant, message)
    }

    private suspend fun createReminder(assistant: AssistantId, cleanedCommand: String): CommandOutcome {
        val now = System.currentTimeMillis()
        val parsedTime = TimeParser.parse(cleanedCommand, now)
            ?: TimeParser.parse(cleanedCommand.substringAfter("reminder"), now)
            ?: return CommandOutcome.Response(
                assistant,
                "I could not understand the time. Try \"remind me to study at 6 PM\" or \"reminder in 30 minutes\"."
            )
        val title = TimeParser.extractReminderTitle(cleanedCommand)
        val profileId = prefs.currentProfileId().takeIf { it != GUEST_PROFILE_ID }
        val reminder = Reminder(
            title = title,
            scheduledAtMillis = parsedTime.scheduledAtMillis,
            createdAtMillis = now,
            status = "SCHEDULED",
            profileId = profileId,
            exactScheduled = container.permissions.canScheduleExactAlarms()
        )
        val result = ReminderScheduler.schedule(
            context = container.appContext,
            reminder = reminder,
            sound = prefs.reminderSound.first(),
            vibrate = prefs.reminderVibrate.first()
        )
        return when (result) {
            is SchedulingResult.Failed -> CommandOutcome.Response(assistant, "Reminder not set. ${result.reason}")
            is SchedulingResult.Scheduled -> {
                repo.upsertReminder(reminder.copy(exactScheduled = result.exact))
                val whenText = TimeParser.formatRelative(now, parsedTime.scheduledAtMillis)
                val text = if (assistant == AssistantId.FRIDAY)
                    "Reminder registered: \"$title\", $whenText (${parsedTime.description}). ${result.message}"
                else "Reminder set: $title, $whenText. ${result.message}"
                CommandOutcome.Response(assistant, text)
            }
        }
    }

    private suspend fun showReminders(assistant: AssistantId): CommandOutcome {
        val upcoming = repo.getScheduledReminders().take(3)
        if (upcoming.isEmpty()) return CommandOutcome.Response(assistant, "You have no upcoming reminders.")
        val now = System.currentTimeMillis()
        val lines = upcoming.map { "\"${it.title}\" ${TimeParser.formatRelative(now, it.scheduledAtMillis)}" }
        return CommandOutcome.Response(
            assistant,
            "Upcoming reminders: ${lines.joinToString("; ")}."
        )
    }

    private suspend fun advancedResponse(
        assistant: AssistantId,
        cleanedCommand: String,
        args: String
    ): CommandOutcome {
        val request = cleanedCommand.ifBlank { args }
        // JARVIS stays local and concise; FRIDAY may use the optionally configured AI provider.
        val answer = if (assistant == AssistantId.FRIDAY) {
            container.advancedEngine.respond(
                request = request,
                endpoint = prefs.currentAiEndpoint(),
                model = prefs.currentAiModel(),
                apiKey = container.security.getAiKey()
            )
        } else {
            container.advancedEngine.localAnalysis(request)
                ?: return CommandOutcome.Response(
                    assistant,
                    "I can handle local commands, calculations and device status. For deeper optional AI analysis, " +
                        "say \"switch to FRIDAY\" — she shares my permission rules."
                )
        }
        val prefix = if (assistant == AssistantId.FRIDAY && answer.source == AnswerSource.LOCAL_DETERMINISTIC)
            "Local verified analysis: " else ""
        return CommandOutcome.Response(assistant, "$prefix${answer.text}")
    }
}
