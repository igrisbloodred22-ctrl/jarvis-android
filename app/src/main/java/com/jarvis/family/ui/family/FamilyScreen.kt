package com.jarvis.family.ui.family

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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.ContactAlias
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.permissions.AppPermissions
import com.jarvis.family.ui.components.HolographicCard
import com.jarvis.family.ui.components.HolographicDivider
import com.jarvis.family.ui.components.SectionTitle
import com.jarvis.family.ui.components.SettingToggle
import com.jarvis.family.ui.settings.SettingsTopBar
import com.jarvis.family.ui.theme.LocalJarvisPalette
import com.jarvis.family.voice.speaker.SpeakerVerificationManager
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FamilyScreen(
    viewModel: FamilyViewModel,
    onBack: () -> Unit,
    onRequestPermissions: (Array<String>) -> Unit
) {
    val palette = LocalJarvisPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val profiles by viewModel.profiles.collectAsState(emptyList())
    val aliases by viewModel.aliases.collectAsState(emptyList())
    val enrollments by viewModel.enrollments.collectAsState(emptyList())
    val contacts by viewModel.phoneContacts.collectAsState(emptyList())
    val status by viewModel.status.collectAsState("")
    val activeProfileId by AppContainer.get(context).prefs.activeProfileId.collectAsState(1L)

    var tab by remember { mutableStateOf(0) }
    var editingProfile by remember { mutableStateOf<FamilyProfile?>(null) }
    var editingAlias by remember { mutableStateOf<ContactAlias?>(null) }
    var recordingFor by remember { mutableStateOf<Long?>(null) }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { SettingsTopBar("B. Family profiles", onBack) }
        item {
            Row {
                TextButton(onClick = { tab = 0 }) {
                    Text("${if (tab == 0) "● " else ""}Profiles (${profiles.size})")
                }
                TextButton(onClick = { tab = 1; viewModel.loadPhoneContacts() }) {
                    Text("${if (tab == 1) "● " else ""}Contacts & nicknames (${aliases.size})")
                }
            }
            if (status.isNotBlank()) Text(status, color = palette.success, fontSize = 12.sp)
            Text(SpeakerVerificationManager.DISCLAIMER, color = palette.warning, fontSize = 10.sp)
        }

        if (tab == 0) {
            item {
                HolographicCard {
                    SectionTitle("Quick family templates", accent = palette.accent)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(
                            "Father" to "Dad, Papa, Father",
                            "Mother" to "Mom, Mummy, Mother",
                            "Brother" to "Brother, Bro",
                            "Sister" to "Sister"
                        ).forEach { (relationship, nicknames) ->
                            TextButton(onClick = {
                                editingProfile = FamilyProfile(
                                    name = relationship, relationship = relationship,
                                    nicknames = nicknames.split(", ").map { it.lowercase() }
                                )
                            }) { Text("+$relationship") }
                        }
                    }
                    Button(onClick = { editingProfile = FamilyProfile(name = "", relationship = "Family") }) {
                        Text("Add custom profile")
                    }
                }
            }
            items(profiles) { profile ->
                HolographicCard(accent = if (profile.isOwner) palette.accent else palette.fridayAccent) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("${profile.name} ${if (profile.isOwner) "(Owner)" else ""}",
                                fontSize = 16.sp, color = palette.textPrimary)
                            Text("${profile.relationship} · ${profile.nicknames.joinToString(", ")}",
                                fontSize = 11.sp, color = palette.textSecondary)
                            Text(
                                if (activeProfileId == profile.id) "ACTIVE AUTHORIZATION CONTEXT" else "Not active",
                                fontSize = 10.sp, color = if (activeProfileId == profile.id) palette.success else palette.textSecondary
                            )
                            Text(
                                "Voice sample: ${if (enrollments.any { it.profileId == profile.id }) "Enrolled (informational only)" else "None"}",
                                fontSize = 11.sp, color = palette.textSecondary
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row {
                        if (activeProfileId != profile.id) {
                            TextButton(onClick = { viewModel.setActiveProfile(profile) }) { Text("Activate") }
                        }
                        TextButton(onClick = { editingProfile = profile }) { Text("Edit") }
                        if (viewModel.hasMicPermission()) {
                            TextButton(onClick = {
                                recordingFor = profile.id
                                scope.launch {
                                    viewModel.recordVoiceSample(profile.id)
                                    recordingFor = null
                                }
                            }) { Text(if (recordingFor == profile.id) "Recording…" else "Enroll sample") }
                        } else {
                            TextButton(onClick = { onRequestPermissions(AppPermissions.MICROPHONE) }) { Text("Mic perm") }
                        }
                        if (enrollments.any { it.profileId == profile.id }) {
                            TextButton(onClick = { viewModel.clearVoiceSample(profile.id) }) { Text("Clear sample") }
                        }
                        if (!profile.isOwner) {
                            TextButton(onClick = { viewModel.deleteProfile(profile) }) { Text("Remove") }
                        }
                    }
                }
            }
        } else {
            item {
                HolographicCard {
                    SectionTitle("Link Android contacts", accent = palette.accent)
                    if (!viewModel.hasContactsPermission()) {
                        Text("Contacts permission is off. Grant it to link family members and resolve \"Call Dad\".",
                            color = palette.textSecondary, fontSize = 12.sp)
                        Button(onClick = { onRequestPermissions(AppPermissions.contacts()); viewModel.loadPhoneContacts() }) {
                            Text("Grant contacts permission")
                        }
                    } else {
                        Button(onClick = { viewModel.loadPhoneContacts() }) { Text("Refresh phone contacts") }
                        contacts.take(12).forEach { c ->
                            Row(
                                Modifier.fillMaxWidth().clickable {
                                    editingAlias = ContactAlias(
                                        contactId = c.contactId, displayName = c.displayName, phoneNumber = c.phoneNumber
                                    )
                                }.padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(c.displayName, color = palette.textPrimary, fontSize = 13.sp)
                                    Text(c.phoneNumber, color = palette.textSecondary, fontSize = 11.sp)
                                }
                                Text("Link →", color = palette.accent, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
            items(aliases) { alias ->
                HolographicCard {
                    Text(alias.displayName, color = palette.textPrimary, fontSize = 15.sp)
                    Text(alias.phoneNumber, color = palette.textSecondary, fontSize = 12.sp)
                    Text("Nicknames: ${alias.aliases.joinToString(", ").ifBlank { "none" }} · ${alias.relationship ?: "No relationship"}",
                        color = palette.accent, fontSize = 11.sp)
                    Row {
                        TextButton(onClick = { editingAlias = alias }) { Text("Edit aliases") }
                        TextButton(onClick = { viewModel.deleteAlias(alias) }) { Text("Remove") }
                    }
                }
            }
        }
        item { Spacer(Modifier.height(24.dp)) }
    }

    editingProfile?.let { profile ->
        ProfileEditorDialog(profile, onSave = { viewModel.saveProfile(it); editingProfile = null }, onDismiss = { editingProfile = null })
    }
    editingAlias?.let { alias ->
        AliasEditorDialog(alias, onSave = { viewModel.saveAlias(it); editingAlias = null }, onDismiss = { editingAlias = null })
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProfileEditorDialog(profile: FamilyProfile, onSave: (FamilyProfile) -> Unit, onDismiss: () -> Unit) {
    val palette = LocalJarvisPalette.current
    var name by remember { mutableStateOf(profile.name) }
    var relationship by remember { mutableStateOf(profile.relationship) }
    var nicknames by remember { mutableStateOf(profile.nicknames.joinToString(", ")) }
    var enabled by remember { mutableStateOf(profile.enabled) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (profile.id == 0L) "Add family profile" else "Edit ${profile.name}") },
        text = {
            Column {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Profile name") }, singleLine = true)
                OutlinedTextField(value = relationship, onValueChange = { relationship = it }, label = { Text("Relationship") }, singleLine = true)
                OutlinedTextField(value = nicknames, onValueChange = { nicknames = it },
                    label = { Text("Nicknames (comma separated)") }, singleLine = true)
                SettingToggle("Profile enabled", null, enabled, onCheckedChange = { enabled = it })
            }
        },
        confirmButton = {
            TextButton(onClick = {
                if (name.isNotBlank()) onSave(
                    profile.copy(
                        name = name.trim(), relationship = relationship.trim(),
                        nicknames = nicknames.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() },
                        enabled = enabled
                    )
                )
            }) { Text("Save", color = palette.accent) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AliasEditorDialog(alias: ContactAlias, onSave: (ContactAlias) -> Unit, onDismiss: () -> Unit) {
    var aliases by remember { mutableStateOf(alias.aliases.joinToString(", ")) }
    var relationship by remember { mutableStateOf(alias.relationship ?: "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Nicknames for ${alias.displayName}") },
        text = {
            Column {
                Text(alias.phoneNumber)
                OutlinedTextField(value = aliases, onValueChange = { aliases = it },
                    label = { Text("Dad, Papa, Father") }, singleLine = true)
                OutlinedTextField(value = relationship, onValueChange = { relationship = it },
                    label = { Text("Relationship (optional)") }, singleLine = true)
            }
        },
        confirmButton = {
            TextButton(onClick = {
                onSave(alias.copy(
                    aliases = aliases.split(",").map { it.trim().lowercase() }.filter { it.isNotBlank() },
                    relationship = relationship.trim().ifBlank { null }
                ))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
