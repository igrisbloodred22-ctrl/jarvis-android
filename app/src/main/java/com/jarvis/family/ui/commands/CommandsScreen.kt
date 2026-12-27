package com.jarvis.family.ui.commands

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.domain.model.CommandRule
import com.jarvis.family.domain.usecase.GUEST_PROFILE_ID
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.settings.SettingsTopBar
import com.jarvis.family.ui.theme.LocalJarvisPalette

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CommandsScreen(viewModel: CommandsViewModel, onBack: () -> Unit) {
    val palette = LocalJarvisPalette.current
    val rules by viewModel.rules.collectAsState(emptyList())
    val profiles by viewModel.profiles.collectAsState(emptyList())
    val status by viewModel.status.collectAsState("")
    var editing by remember { mutableStateOf<CommandRule?>(null) }
    var permissionsFor by remember { mutableStateOf<CommandRule?>(null) }

    Column(Modifier.fillMaxWidth()) {
        SettingsTopBar("C. Command permissions", onBack)
        LazyCommands(
            rules = rules,
            profiles = profiles,
            status = status,
            onEditPhrases = { editing = it },
            onEditPermissions = { permissionsFor = it },
            onToggleEnabled = { viewModel.saveRule(it) },
            onReset = { viewModel.resetDefaults() }
        )
    }

    editing?.let { rule ->
        var phrases by remember { mutableStateOf(rule.triggerPhrases.joinToString("\n")) }
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text("Trigger phrases: ${rule.displayName}") },
            text = {
                Column {
                    Text("One phrase per line. Longer phrases take precedence.", fontSize = 11.sp, color = palette.textSecondary)
                    OutlinedTextField(value = phrases, onValueChange = { phrases = it }, minLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveRule(rule.copy(triggerPhrases = phrases.split("\n").map { it.trim().lowercase() }.filter { it.isNotBlank() }))
                    editing = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text("Cancel") } }
        )
    }

    permissionsFor?.let { rule ->
        var allowed by remember { mutableStateOf(rule.allowedProfileIds.toSet()) }
        var confirmation by remember { mutableStateOf(rule.requiresConfirmation) }
        AlertDialog(
            onDismissRequest = { permissionsFor = null },
            title = { Text("Access: ${rule.displayName}") },
            text = {
                Column {
                    Text("Permission: ${rule.requiredPermission.label} · Owner always allowed unless command disabled.",
                        fontSize = 11.sp, color = palette.textSecondary)
                    SettingToggle("Require confirmation", null, confirmation, onCheckedChange = { confirmation = it })
                    HolographicDivider()
                    if (!rule.ownerOnly) {
                        Text("Allowed family profiles and guests:", fontSize = 12.sp, color = palette.textPrimary)
                        val options = listOf(GUEST_PROFILE_ID to "Guests / unknown speakers") +
                            profiles.filterNot { it.isOwner }.map { it.id to it.name }
                        options.forEach { (id, label) ->
                            Row(Modifier.fillMaxWidth(), verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
                                Checkbox(checked = allowed.contains(id), onCheckedChange = { check ->
                                    allowed = if (check) allowed + id else allowed - id
                                })
                                Text(label, fontSize = 13.sp, color = palette.textPrimary)
                            }
                        }
                    } else {
                        Text("Administrator-only command. Permissions cannot be delegated for security.",
                            color = palette.warning, fontSize = 12.sp)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.saveRule(rule.copy(allowedProfileIds = allowed.toList(), requiresConfirmation = confirmation))
                    permissionsFor = null
                }) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { permissionsFor = null }) { Text("Cancel") } }
        )
    }
}

@Composable
private fun LazyCommands(
    rules: List<CommandRule>,
    profiles: List<com.jarvis.family.domain.model.FamilyProfile>,
    status: String,
    onEditPhrases: (CommandRule) -> Unit,
    onEditPermissions: (CommandRule) -> Unit,
    onToggleEnabled: (CommandRule) -> Unit,
    onReset: () -> Unit
) {
    val palette = LocalJarvisPalette.current
    androidx.compose.foundation.lazy.LazyColumn(
        Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item {
            if (status.isNotBlank()) Text(status, color = palette.success, fontSize = 12.sp)
            Text("Both JARVIS and FRIDAY enforce these rules inside the command authorization layer.",
                color = palette.textSecondary, fontSize = 11.sp)
            TextButton(onClick = onReset) { Text("Restore default permissions") }
        }
        items(rules.size) { index ->
            val rule = rules[index]
            HolographicCard {
                SectionTitle(rule.displayName, accent = palette.accent)
                Text(rule.description, color = palette.textSecondary, fontSize = 11.sp)
                Text("Permission: ${rule.requiredPermission.label}${if (rule.ownerOnly) " · OWNER ONLY" else ""}",
                    color = palette.fridayAccent, fontSize = 11.sp)
                Text("Allowed profiles: ${
                    rule.allowedProfileIds.map { id ->
                        if (id == GUEST_PROFILE_ID) "Guests" else profiles.firstOrNull { it.id == id }?.name ?: "id:$id"
                    }.ifEmpty { listOf("Owner only") }.joinToString(", ")
                } · Confirmation: ${if (rule.requiresConfirmation) "Yes" else "No"}",
                    color = palette.textSecondary, fontSize = 10.sp)
                SettingToggle("Enabled", null, rule.enabled, onCheckedChange = { onToggleEnabled(rule.copy(enabled = it)) })
                Row {
                    TextButton(onClick = { onEditPhrases(rule) }) { Text("Edit phrases") }
                    TextButton(onClick = { onEditPermissions(rule) }) { Text("Permissions") }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }
}
