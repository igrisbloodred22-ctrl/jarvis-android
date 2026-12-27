package com.jarvis.family.ui.dashboard

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MicOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantStatus
import com.jarvis.family.domain.model.CommandOutcome
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.StatusDot
import com.jarvis.family.ui.security.AdminAuthDialog
import com.jarvis.family.ui.theme.LocalJarvisPalette
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DashboardScreen(
    viewModel: DashboardViewModel,
    onRequestPermissions: (Array<String>) -> Unit,
    onOpenSettings: () -> Unit,
    onNavigate: (String) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val security = remember { AppContainer.get(context).security }
    val assistant by viewModel.activeAssistant.collectAsState()
    val status by viewModel.status.collectAsState()
    val profile by viewModel.activeProfile.collectAsState()
    val recognized by viewModel.lastRecognized.collectAsState()
    val response by viewModel.lastResponse.collectAsState()
    val partial by viewModel.partialText.collectAsState()
    val pending by viewModel.pendingOutcome.collectAsState()
    val voiceNotice by viewModel.voiceNotice.collectAsState()
    val perms by viewModel.permissionState.collectAsState()
    val soundFeedback by viewModel.soundFeedback.collectAsState()
    val backgroundListening by viewModel.backgroundListening.collectAsState()
    val wakePhrase by AppContainer.get(context).prefs.wakePhrase(assistant).collectAsState("Hey ${assistant.displayName}")
    val reducedMotion by AppContainer.get(context).prefs.reducedMotion.collectAsState(false)

    var textCommand by remember { mutableStateOf("") }
    var now by remember { mutableStateOf(Date()) }
    LaunchedEffect(Unit) {
        while (true) { now = Date(); delay(30_000L) }
    }
    LaunchedEffect(Unit) {
        viewModel.requestPermission.collect { onRequestPermissions(it) }
    }
    LaunchedEffect(Unit) {
        viewModel.navEvent.collect { onNavigate(it) }
    }

    val accent = palette.forAssistant(assistant)
    val statusColor = when (status) {
        AssistantStatus.ONLINE, AssistantStatus.SPEAKING -> palette.success
        AssistantStatus.LISTENING -> accent
        AssistantStatus.PROCESSING -> palette.warning
        AssistantStatus.OFFLINE -> palette.danger
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(palette.background, palette.surface.copy(alpha = if (palette.isDark) 0.55f else 0.25f), palette.background)
                )
            )
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            assistant.displayName,
                            fontSize = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = accent,
                            letterSpacing = 3.sp
                        )
                        Text(
                            "FAMILY VOICE EDITION  •  LOCAL FIRST",
                            fontSize = 10.sp,
                            color = palette.textSecondary,
                            letterSpacing = 1.4.sp
                        )
                    }
                    AssistantSwitchChip(assistant) { target ->
                        if (target != assistant) viewModel.submitCommand("switch to ${target.displayName}")
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(Icons.Default.Settings, "Settings", tint = palette.textPrimary)
                    }
                }
            }

            item {
                HolographicCard(accent = accent) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(
                                SimpleDateFormat("h:mm a", Locale.getDefault()).format(now),
                                fontSize = 32.sp, fontWeight = FontWeight.Light, color = palette.textPrimary
                            )
                            Text(
                                SimpleDateFormat("EEEE, d MMMM yyyy", Locale.getDefault()).format(now),
                                fontSize = 12.sp, color = palette.textSecondary
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            StatusDot(statusColor, status.label)
                            Spacer(Modifier.height(6.dp))
                            Text(
                                "Active: ${profile?.name ?: "Unknown speaker"}",
                                fontSize = 12.sp, color = accent, fontWeight = FontWeight.Medium
                            )
                            Text(
                                "Wake: \"$wakePhrase\"",
                                fontSize = 11.sp, color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    HolographicDivider(accent)
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        StatusDot(if (perms.recognizerAvailable) palette.success else palette.warning,
                            if (perms.recognizerAvailable) "STT ready" else "STT unavailable")
                        StatusDot(if (perms.ttsReady) palette.success else palette.warning,
                            if (perms.ttsReady) "TTS ready" else "TTS starting")
                        StatusDot(if (perms.microphone) palette.success else palette.danger,
                            if (perms.microphone) "Mic granted" else "Mic blocked")
                    }
                }
            }

            item {
                BoxWithConstraints(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    val visualizerSize = if (maxWidth < 340.dp) 190.dp else 235.dp
                    Box(contentAlignment = Alignment.Center) {
                        VoiceVisualizer(assistant, status, accent, reducedMotion, visualizerSize)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                assistant.displayName,
                                fontSize = 22.sp, fontWeight = FontWeight.Bold, color = accent, letterSpacing = 2.sp
                            )
                            Text(
                                status.label.uppercase(),
                                fontSize = 10.sp, color = palette.textSecondary, letterSpacing = 1.5.sp
                            )
                        }
                    }
                }
            }

            item {
                val listening = status == AssistantStatus.LISTENING
                Button(
                    onClick = { if (listening) viewModel.cancelListening() else viewModel.startListening() },
                    modifier = Modifier.size(78.dp),
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (listening) palette.danger.copy(alpha = 0.22f) else accent.copy(alpha = 0.2f),
                        contentColor = if (listening) palette.danger else accent
                    ),
                    border = BorderStroke(2.dp, if (listening) palette.danger else accent)
                ) {
                    Icon(
                        if (listening) Icons.Default.MicOff else Icons.Default.Mic,
                        contentDescription = if (listening) "Stop listening" else "Listen",
                        modifier = Modifier.size(34.dp)
                    )
                }
                Text(
                    if (listening) "Tap to stop listening" else "Tap to speak",
                    fontSize = 12.sp, color = palette.textSecondary
                )
                if (status == AssistantStatus.PROCESSING) {
                    LinearProgressIndicator(Modifier.fillMaxWidth(0.5f).padding(top = 8.dp), color = accent)
                }
                AnimatedVisibility(partial.isNotBlank()) {
                    Text("Heard: $partial…", color = accent, fontSize = 13.sp, modifier = Modifier.padding(top = 6.dp))
                }
            }

            item {
                HolographicCard(accent = accent) {
                    SectionTitle("Last exchange", accent = accent)
                    Spacer(Modifier.height(6.dp))
                    Text("You: $recognized", fontSize = 12.sp, color = palette.textSecondary)
                    Spacer(Modifier.height(4.dp))
                    Text("$assistant: $response", fontSize = 14.sp, color = palette.textPrimary)
                    Spacer(Modifier.height(10.dp))
                    HolographicDivider(accent)
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = textCommand,
                            onValueChange = { textCommand = it },
                            placeholder = { Text("Type a command (reliable offline fallback)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                            keyboardActions = KeyboardActions(onSend = {
                                viewModel.submitCommand(textCommand); textCommand = ""
                            })
                        )
                        Spacer(Modifier.width(8.dp))
                        Button(onClick = { viewModel.submitCommand(textCommand); textCommand = "" }) { Text("Send") }
                    }
                }
            }

            item {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    QuickChip("Reminders", accent, Modifier.weight(1f)) { onNavigate("reminders") }
                    QuickChip("Music", accent, Modifier.weight(1f)) { onNavigate("music") }
                    QuickChip("Family", accent, Modifier.weight(1f)) { onNavigate("family") }
                }
            }

            item {
                HolographicCard {
                    SectionTitle("System status", accent = accent)
                    Spacer(Modifier.height(8.dp))
                    StatusRow("Voice engine", voiceNotice, palette)
                    StatusRow("Background wake listening",
                        if (backgroundListening) "Active with persistent notification. Locked-screen listening is not guaranteed."
                        else "Off. Use the microphone button for reliable manual listening.", palette)
                    StatusRow("Sound feedback", if (soundFeedback) "Enabled" else "Disabled", palette)
                    StatusRow("Permissions",
                        "Mic ${if (perms.microphone) "✓" else "✗"} · Contacts ${if (perms.contacts) "✓" else "✗"} · " +
                            "Notifications ${if (perms.notifications) "✓" else "✗"} · Audio ${if (perms.audio) "✓" else "✗"} · " +
                            "Exact alarms ${if (perms.exactAlarms) "✓" else "✗"}", palette)
                    if (!perms.microphone || !perms.contacts || !perms.notifications || !perms.audio || !perms.exactAlarms) {
                        Spacer(Modifier.height(8.dp))
                        TextButton(onClick = onOpenSettings) { Text("Review permissions in Settings") }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    // Confirmation dialogs — calling ALWAYS requires explicit user confirmation.
    when (val awaiting = pending) {
        is CommandOutcome.ConfirmCall -> AlertDialog(
            onDismissRequest = { viewModel.cancelPending() },
            title = { Text("Confirm call") },
            text = { Text(awaiting.question + "\n\nJARVIS will open Android's dialler. You must tap call there.") },
            confirmButton = { Button(onClick = { viewModel.confirmPending("call:${awaiting.contact.contactId}") }) { Text("Open dialler") } },
            dismissButton = { TextButton(onClick = { viewModel.cancelPending() }) { Text("Cancel") } }
        )
        is CommandOutcome.AmbiguousCall -> AlertDialog(
            onDismissRequest = { viewModel.cancelPending() },
            title = { Text("Multiple contacts found") },
            text = {
                Column {
                    Text("Choose who you meant for \"${awaiting.query}\":")
                    Spacer(Modifier.height(8.dp))
                    awaiting.candidates.forEach { c ->
                        TextButton(onClick = { viewModel.confirmPending("call:${c.contactId}") }) {
                            Text("${c.displayName} — ${c.phoneNumber}")
                        }
                    }
                }
            },
            confirmButton = {}
        )
        is CommandOutcome.ConfirmSensitiveAction -> {
            if (awaiting.pendingCommand.startsWith("nav:") && security.hasAdminPin()) {
                AdminAuthDialog(
                    security = security,
                    title = awaiting.title,
                    description = awaiting.description,
                    onAuthenticated = { viewModel.confirmPending() },
                    onDismiss = { viewModel.cancelPending() }
                )
            } else {
                AlertDialog(
                    onDismissRequest = { viewModel.cancelPending() },
                    title = { Text(awaiting.title) },
                    text = { Text(awaiting.description) },
                    confirmButton = { Button(onClick = { viewModel.confirmPending() }) { Text("Confirm") } },
                    dismissButton = { TextButton(onClick = { viewModel.cancelPending() }) { Text("Cancel") } }
                )
            }
        }
        else -> Unit
    }
}

@Composable
private fun AssistantSwitchChip(assistant: AssistantId, onSwitch: (AssistantId) -> Unit) {
    val palette = LocalJarvisPalette.current
    val target = if (assistant == AssistantId.JARVIS) AssistantId.FRIDAY else AssistantId.JARVIS
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceElevated.copy(alpha = 0.8f)),
        border = BorderStroke(1.dp, palette.forAssistant(assistant).copy(alpha = 0.4f)),
        modifier = Modifier.clickable { onSwitch(target) }
    ) {
        Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.SwapHoriz, null, tint = palette.forAssistant(assistant), modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("→ ${target.displayName}", fontSize = 11.sp, color = palette.textPrimary)
        }
    }
}

@Composable
private fun QuickChip(label: String, accent: Color, modifier: Modifier, onClick: () -> Unit) {
    val palette = LocalJarvisPalette.current
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = palette.surfaceElevated.copy(alpha = 0.75f)),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f))
    ) {
        Text(label, Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = TextAlign.Center,
            color = palette.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Medium)
    }
}

@Composable
private fun StatusRow(label: String, value: String, palette: com.jarvis.family.ui.theme.JarvisPalette) {
    Row(Modifier.fillMaxWidth().padding(vertical = 3.dp)) {
        Text("$label: ", color = palette.accent, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        Text(value, color = palette.textSecondary, fontSize = 12.sp, modifier = Modifier.weight(1f))
    }
}
