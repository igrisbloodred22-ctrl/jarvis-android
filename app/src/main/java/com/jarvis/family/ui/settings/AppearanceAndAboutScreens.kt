package com.jarvis.family.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.BuildConfig
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.AccentStyle
import com.jarvis.family.domain.model.ThemeMode
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.theme.LocalJarvisPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val theme by viewModel.prefs.themeMode.collectAsState(ThemeMode.DARK)
    val accent by viewModel.prefs.accentStyle.collectAsState(AccentStyle.CYAN)
    val reduced by viewModel.prefs.reducedMotion.collectAsState(false)

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("G. Appearance", onBack) }
        item {
            HolographicCard {
                SectionTitle("Theme", accent = palette.accent)
                Row {
                    ThemeMode.entries.forEach { mode ->
                        TextButton(onClick = { viewModel.setThemeMode(mode) }) {
                            Text("${if (theme == mode) "● " else "○ "}${mode.label}")
                        }
                    }
                }
                HolographicDividerCompat()
                SectionTitle("Accent color", accent = palette.accent)
                Row {
                    AccentStyle.entries.forEach { style ->
                        TextButton(onClick = { viewModel.setAccent(style) }) {
                            Text("${if (accent == style) "● " else "○ "}${style.label}")
                        }
                    }
                }
                SettingToggle("Reduce animations", "Minimize visualizer and transition motion", reduced,
                    onCheckedChange = { viewModel.setReducedMotion(it) })
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutSettingsScreen(viewModel: SettingsViewModel, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val container = remember { AppContainer.get(context) }
    val missing = viewModel.missingPermissions()

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("H. About & privacy", onBack) }
        item {
            HolographicCard {
                SectionTitle("JARVIS — Family Voice Edition", accent = palette.accent)
                Text("Version ${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE}) · Android 8.0+ · Kotlin / Jetpack Compose",
                    color = palette.textSecondary, fontSize = 12.sp)
                Spacer(Modifier.height(8.dp))
                Text("Two voices, one local assistant: JARVIS (calm, concise) and FRIDAY (analytical, optional HTTPS AI). Both share family profiles, contacts, music, reminders and the same command authorization engine.",
                    color = palette.textPrimary, fontSize = 12.sp)
            }
        }
        item {
            HolographicCard {
                SectionTitle("Privacy promise", accent = palette.success)
                Text(
                    "• No mandatory cloud backend or account.\n" +
                    "• No voice recordings are stored or uploaded by this app. Speech recognition is provided by Android's system recognizer, which may process audio on-device or via the device manufacturer's service depending on your phone (disclosed by your OS).\n" +
                    "• Contacts are used only for local nickname resolution and ACTION_DIAL. They are never transmitted by this app.\n" +
                    "• Family profiles, reminders, command rules, PIN hash and optional AI key are stored locally; sensitive values are encrypted with an Android Keystore AES-256-GCM key.\n" +
                    "• External AI connectivity for FRIDAY is strictly optional, HTTPS-only, and disabled until you enter your own endpoint and key.\n" +
                    "• Voice matching is informational only and is never treated as secure authentication.",
                    color = palette.textPrimary, fontSize = 12.sp, lineHeight = 19.sp
                )
            }
        }
        item {
            HolographicCard {
                SectionTitle("Permissions on this device", accent = palette.accent)
                val rows = listOf(
                    "Microphone" to container.permissions.isGranted(AppPermissions.MICROPHONE[0]),
                    "Contacts" to container.permissions.isGranted(AppPermissions.contacts()[0]),
                    "Notifications" to container.permissions.isGranted(AppPermissions.notifications().firstOrNull() ?: ""),
                    "Local audio" to container.permissions.allGranted(AppPermissions.mediaAudio()),
                    "Exact alarms" to container.permissions.canScheduleExactAlarms()
                )
                rows.forEach { (name, granted) ->
                    Text("${if (granted) "✓" else "✗"}  $name", color = if (granted) palette.success else palette.warning, fontSize = 12.sp)
                }
                if (missing.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text("Not granted: ${missing.joinToString(", ")}. Features requiring them remain available via manual alternatives where possible.",
                        color = palette.textSecondary, fontSize = 11.sp)
                }
            }
        }
        item {
            HolographicCard {
                SectionTitle("Open-source libraries (Apache 2.0)", accent = palette.accent)
                Text(
                    "AndroidX Core, Activity, Compose (Material 3), Navigation, Lifecycle, Room, DataStore, Biometric, WorkManager, Media3 ExoPlayer & Session, Kotlin Coroutines. " +
                    "Licenses: https://developer.android.com/studio/licenses · https://www.apache.org/licenses/LICENSE-2.0\n\n" +
                    "Original interface design; no copyrighted Iron Man artwork, logos or voice impersonation.",
                    color = palette.textSecondary, fontSize = 11.sp
                )
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}

@Composable
private fun HolographicDividerCompat() {
    com.jarvis.family.ui.components.HolographicDivider()
}
