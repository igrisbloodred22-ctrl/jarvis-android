package com.jarvis.family.ui.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.domain.model.AssistantId
import com.jarvis.family.domain.model.AssistantVoiceConfig
import com.jarvis.family.domain.model.VoiceDescriptor
import com.jarvis.family.domain.model.VoiceGenderPreference
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.theme.LocalJarvisPalette

data class SettingsCategory(
    val letter: String,
    val title: String,
    val description: String,
    val route: String,
    val adminProtected: Boolean = false
)

val SETTINGS_CATEGORIES = listOf(
    SettingsCategory("A", "Assistant", "JARVIS & FRIDAY voices, wake phrases, language, listening", "assistant", true),
    SettingsCategory("B", "Family", "Profiles, voice enrollment, contacts & nicknames", "family", true),
    SettingsCategory("C", "Commands", "Enable commands, phrases, permissions, confirmation", "commands", true),
    SettingsCategory("D", "Security", "Admin PIN, biometrics, unknown speakers, local data", "security", true),
    SettingsCategory("E", "Music", "Local library, playback behavior, permissions", "music"),
    SettingsCategory("F", "Reminders", "Upcoming & history, notification preferences", "reminders"),
    SettingsCategory("G", "Appearance", "Dark/light theme, accent color, animations", "appearance"),
    SettingsCategory("H", "About", "Version, privacy, permissions, open-source licenses", "about")
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsTopBar(title: String, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    TopAppBar(
        title = { Text(title, color = palette.accent, fontWeight = FontWeight.Bold) },
        navigationIcon = {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = palette.textPrimary)
            }
        }
    )
}

@Composable
fun SettingsMenuScreen(viewModel: SettingsViewModel, onCategory: (SettingsCategory) -> Unit) {
    val palette = LocalJarvisPalette.current
    val notice by viewModel.notice.collectAsState()
    LazyColumn(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        item {
            Text("SETTINGS", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = palette.accent, letterSpacing = 2.sp)
            Text("All preferences are stored locally on this device.", color = palette.textSecondary, fontSize = 12.sp)
            if (notice.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(notice, color = palette.success, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
        }
        items(SETTINGS_CATEGORIES) { category ->
            Card(
                modifier = Modifier.fillMaxWidth().clickable { onCategory(category) },
                colors = CardDefaults.cardColors(containerColor = palette.surface),
                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border)
            ) {
                Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(category.letter, fontSize = 22.sp, fontWeight = FontWeight.Bold, color = palette.accent, modifier = Modifier.padding(end = 14.dp))
                    Column(Modifier.weight(1f)) {
                        Text(category.title, color = palette.textPrimary, fontWeight = FontWeight.SemiBold)
                        Text(category.description, color = palette.textSecondary, fontSize = 11.sp)
                    }
                    if (category.adminProtected) {
                        Text("ADMIN", fontSize = 9.sp, color = palette.warning, modifier = Modifier.padding(end = 8.dp))
                    }
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = palette.textSecondary)
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AssistantSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val voices by viewModel.voices.collectAsState()
    val activeAssistant by viewModel.prefs.activeAssistant.collectAsState(AssistantId.JARVIS)
    val notice by viewModel.notice.collectAsState()
    val error by viewModel.error.collectAsState()
    val language by viewModel.prefs.speechLanguage.collectAsState("en-US")
    val timeout by viewModel.prefs.recognitionTimeout.collectAsState(8)
    val sound by viewModel.prefs.soundFeedback.collectAsState(true)
    val background by viewModel.prefs.backgroundListening.collectAsState(false)
    val aiEndpoint by viewModel.prefs.aiEndpoint.collectAsState("")
    val aiModel by viewModel.prefs.aiModel.collectAsState("gpt-4o-mini")
    var aiKey by remember { mutableStateOf("") }
    var langInput by remember { mutableStateOf(language) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("A. Assistant", onBack) }
        item {
            if (notice.isNotBlank()) Text(notice, color = palette.success, fontSize = 12.sp)
            if (error != null) Text(error!!, color = palette.danger, fontSize = 12.sp)
        }
        item {
            HolographicCard {
                SectionTitle("Active assistant", accent = palette.accent)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AssistantId.entries.forEach { id ->
                        Button(
                            onClick = { viewModel.setAssistant(id) },
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = if (activeAssistant == id) palette.forAssistant(id) else palette.surfaceElevated,
                                contentColor = if (activeAssistant == id) palette.background else palette.textPrimary
                            )
                        ) { Text(id.displayName) }
                    }
                }
                Text("Both assistants share family profiles, contacts, music, reminders and the same permission engine.",
                    color = palette.textSecondary, fontSize = 11.sp, modifier = Modifier.padding(top = 8.dp))
            }
        }
        items(listOf(AssistantId.JARVIS, AssistantId.FRIDAY)) { assistant ->
            AssistantVoiceCard(viewModel, assistant, voices)
        }
        item {
            HolographicCard {
                SectionTitle("Listening & language", accent = palette.accent)
                Text("Speech recognition language (BCP-47, e.g. en-US, hi-IN)", color = palette.textSecondary, fontSize = 11.sp)
                OutlinedTextField(value = langInput, onValueChange = { langInput = it }, singleLine = true, modifier = Modifier.fillMaxWidth())
                TextButton(onClick = { viewModel.setLanguage(langInput.trim().ifBlank { "en-US" }) }) { Text("Apply language") }
                HolographicDivider()
                Text("Recognition timeout: ${timeout}s", color = palette.textPrimary)
                Slider(value = timeout.toFloat(), onValueChange = { viewModel.setRecognitionTimeout(it.toInt()) },
                    valueRange = 4f..20f, steps = 15)
                SettingToggle("Sound feedback", "Short confirmation tone on voice response", sound,
                    onCheckedChange = { viewModel.setSoundFeedback(it) })
                SettingToggle(
                    "Background wake-phrase listening",
                    "Foreground microphone service with a persistent notification. Not guaranteed on a locked screen; depends on device speech recognition (may need internet).",
                    background,
                    onCheckedChange = { viewModel.setBackgroundListening(it) }
                )
            }
        }
        item {
            HolographicCard {
                SectionTitle("FRIDAY optional advanced AI", accent = palette.fridayAccent)
                Text("Optional HTTPS OpenAI-compatible chat completions endpoint. No key is bundled; your key is encrypted with Android Keystore. Leave blank for fully offline local mode.",
                    color = palette.textSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = aiEndpoint, onValueChange = { viewModel.setAiEndpoint(it) },
                    label = { Text("HTTPS endpoint (e.g. https://api.example.com/v1)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = aiModel, onValueChange = { viewModel.setAiModel(it) },
                    label = { Text("Model name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = aiKey, onValueChange = { aiKey = it },
                    label = { Text("API key (stored encrypted, never committed)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row {
                    TextButton(onClick = { viewModel.setAiKey(aiKey); aiKey = "" }) { Text("Save key") }
                    TextButton(onClick = { aiKey = ""; viewModel.setAiKey("") }) { Text("Remove key") }
                }
                Text("Accuracy notice: FRIDAY's voice alone does not make answers more accurate. External AI responses may be wrong; local calculations and device diagnostics use verified on-device data.",
                    color = palette.warning, fontSize = 11.sp)
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AssistantVoiceCard(
    viewModel: SettingsViewModel,
    assistant: AssistantId,
    voices: List<VoiceDescriptor>
) {
    val palette = LocalJarvisPalette.current
    val selectedVoice by viewModel.prefs.voiceName(assistant).collectAsState(null)
    val gender by viewModel.prefs.voiceGender(assistant).collectAsState(
        if (assistant == AssistantId.JARVIS) VoiceGenderPreference.MALE else VoiceGenderPreference.FEMALE
    )
    val rate by viewModel.prefs.voiceRate(assistant).collectAsState(if (assistant == AssistantId.JARVIS) 0.94f else 1.0f)
    val pitch by viewModel.prefs.voicePitch(assistant).collectAsState(if (assistant == AssistantId.JARVIS) 0.92f else 1.08f)
    val wake by viewModel.prefs.wakePhrase(assistant).collectAsState("Hey ${assistant.displayName}")
    var wakeInput by remember(wake) { mutableStateOf(wake) }

    val config = AssistantVoiceConfig(selectedVoice, gender, rate, pitch)
    val matching = voices.filter { gender == VoiceGenderPreference.ANY || it.inferredGender == gender || it.name == selectedVoice }
    val voicePool = matching.ifEmpty { voices }

    HolographicCard(accent = palette.forAssistant(assistant)) {
        SectionTitle("${assistant.displayName} voice", accent = palette.forAssistant(assistant))
        Text(assistant.persona, color = palette.textSecondary, fontSize = 11.sp)
        Spacer(Modifier.height(8.dp))
        Text("Gender preference (heuristic — Android TTS does not expose a formal gender field)", color = palette.textSecondary, fontSize = 10.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            VoiceGenderPreference.entries.forEach { pref ->
                TextButton(onClick = { viewModel.setVoiceGender(assistant, pref) }) {
                    Text(if (gender == pref) "[${pref.label}]" else pref.label, fontSize = 12.sp)
                }
            }
        }
        Text("Installed voice (${voicePool.size} shown):", color = palette.textPrimary, fontSize = 12.sp)
        voicePool.take(12).forEach { v ->
            val isSelected = selectedVoice == v.name
            Row(
                Modifier.fillMaxWidth().clickable { viewModel.setVoiceName(assistant, if (isSelected) null else v.name) }
                    .padding(vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "${if (isSelected) "● " else "○ "}${v.name}  [${v.locale}]  " +
                        "${if (v.isHighQuality) "HQ" else "Std"}${if (v.requiresNetwork) " · network" else ""}",
                    color = if (isSelected) palette.forAssistant(assistant) else palette.textSecondary,
                    fontSize = 11.sp, modifier = Modifier.weight(1f)
                )
            }
        }
        if (voicePool.isEmpty()) {
            Text("No installed TTS voices detected. Install a voice in Android Settings → System → Languages & input → Text-to-speech.",
                color = palette.warning, fontSize = 11.sp)
        }
        Text("Speech speed: ${String.format("%.2f", rate)}x", fontSize = 12.sp, color = palette.textPrimary)
        Slider(value = rate, onValueChange = { viewModel.setVoiceRate(assistant, it) }, valueRange = 0.5f..1.6f)
        Text("Pitch: ${String.format("%.2f", pitch)}", fontSize = 12.sp, color = palette.textPrimary)
        Slider(value = pitch, onValueChange = { viewModel.setVoicePitch(assistant, it) }, valueRange = 0.5f..1.6f)
        OutlinedTextField(value = wakeInput, onValueChange = { wakeInput = it }, label = { Text("Wake phrase") },
            singleLine = true, modifier = Modifier.fillMaxWidth())
        TextButton(onClick = { viewModel.setWakePhrase(assistant, wakeInput) }) { Text("Save wake phrase") }
        Spacer(Modifier.height(4.dp))
        Button(onClick = { viewModel.previewVoice(assistant, config) }) { Text("Preview ${assistant.displayName} voice") }
    }
}
