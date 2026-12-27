package com.jarvis.family.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.domain.model.UnknownSpeakerPolicy
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.theme.LocalJarvisPalette
import com.jarvis.family.voice.speaker.SpeakerVerificationManager

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SecuritySettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val policy by viewModel.prefs.unknownSpeakerPolicy.collectAsState(UnknownSpeakerPolicy.STRICT_ONLY_TIME)
    val requireAuth by viewModel.prefs.requireAuthForSensitive.collectAsState(true)
    val useBiometric by viewModel.prefs.useBiometric.collectAsState(true)
    val notice by viewModel.notice.collectAsState()
    val error by viewModel.error.collectAsState()
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmDelete by remember { mutableStateOf(false) }
    var confirmVoiceDelete by remember { mutableStateOf(false) }
    val enrollments by viewModel.container.repository.voiceEnrollments.collectAsState(emptyList())

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("D. Security", onBack) }
        item {
            if (notice.isNotBlank()) Text(notice, color = palette.success, fontSize = 12.sp)
            if (error != null) Text(error!!, color = palette.danger, fontSize = 12.sp)
        }
        item {
            HolographicCard {
                SectionTitle("Administrator PIN", accent = palette.accent)
                Text("Stored as a salted PBKDF2-SHA256 hash inside Keystore-encrypted local storage.",
                    color = palette.textSecondary, fontSize = 11.sp)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = currentPin, onValueChange = { currentPin = it },
                    label = { Text("Current PIN") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = newPin, onValueChange = { newPin = it },
                    label = { Text("New 6+ digit PIN") }, singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth())
                TextButton(onClick = {
                    if (viewModel.changePin(currentPin, newPin)) { currentPin = ""; newPin = "" }
                }) { Text("Change PIN") }
                HolographicDivider()
                SettingToggle("Prefer device authentication", "Use fingerprint, face or device credential for admin gates", useBiometric,
                    onCheckedChange = { viewModel.setUseBiometric(it) })
                SettingToggle("Require authentication for sensitive commands",
                    "Voice commands that change settings or manage family require device authentication", requireAuth,
                    onCheckedChange = { viewModel.setRequireAuth(it) })
            }
        }
        item {
            HolographicCard {
                SectionTitle("Unknown speaker handling", accent = palette.accent)
                Text("JARVIS does not perform secure biometric speaker identification. Choose how unauthenticated speech is treated:",
                    color = palette.textSecondary, fontSize = 11.sp)
                Column {
                    UnknownSpeakerPolicy.entries.forEach { option ->
                        TextButton(onClick = { viewModel.setUnknownSpeakerPolicy(option) }) {
                            Text("${if (policy == option) "● " else "○ "}${option.label}")
                        }
                    }
                }
                Text(SpeakerVerificationManager.DISCLAIMER, color = palette.warning, fontSize = 11.sp)
            }
        }
        item {
            HolographicCard {
                SectionTitle("Local data management", accent = palette.danger)
                Text("Voice enrollment samples: ${enrollments.size}. Enrollment vectors are encrypted locally and deleted on request.",
                    color = palette.textSecondary, fontSize = 11.sp)
                if (!confirmVoiceDelete) {
                    TextButton(onClick = { confirmVoiceDelete = true }) { Text("Clear voice enrollment data") }
                } else {
                    Text("Delete all local voice samples?", color = palette.textPrimary)
                    Row {
                        Button(colors = ButtonDefaults.buttonColors(containerColor = palette.danger),
                            onClick = { viewModel.clearVoiceEnrollment(); confirmVoiceDelete = false }) { Text("Delete") }
                        TextButton(onClick = { confirmVoiceDelete = false }) { Text("Keep") }
                    }
                }
                HolographicDivider(palette.danger)
                Text("Full reset removes all profiles, reminders, contact aliases, voice samples, PIN and settings from this phone.",
                    color = palette.textSecondary, fontSize = 11.sp)
                if (!confirmDelete) {
                    TextButton(onClick = { confirmDelete = true }) { Text("Erase all local data") }
                } else {
                    Text("This cannot be undone. Continue?", fontWeight = FontWeight.Bold, color = palette.danger)
                    Row {
                        Button(colors = ButtonDefaults.buttonColors(containerColor = palette.danger),
                            onClick = { viewModel.clearAllLocalData(); confirmDelete = false }) { Text("Erase everything") }
                        TextButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
