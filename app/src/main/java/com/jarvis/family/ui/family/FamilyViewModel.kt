package com.jarvis.family.ui.family

import android.Manifest
import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.jarvis.family.contacts.PhoneContact
import com.jarvis.family.di.AppContainer
import com.jarvis.family.domain.model.ContactAlias
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.permissions.AppPermissions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class FamilyViewModel(application: Application) : AndroidViewModel(application) {
    val container = AppContainer.get(application)
    val repo = container.repository
    val profiles = repo.profiles
    val aliases = repo.contactAliases
    val enrollments = repo.voiceEnrollments

    private val _status = MutableStateFlow("")
    val status: StateFlow<String> = _status.asStateFlow()

    private val _phoneContacts = MutableStateFlow<List<PhoneContact>>(emptyList())
    val phoneContacts: StateFlow<List<PhoneContact>> = _phoneContacts.asStateFlow()

    fun requestContactsPermission(): Array<String> = AppPermissions.contacts()
    fun hasContactsPermission(): Boolean = container.permissions.isGranted(Manifest.permission.READ_CONTACTS)
    fun hasMicPermission(): Boolean = container.permissions.isGranted(Manifest.permission.RECORD_AUDIO)

    fun loadPhoneContacts() {
        if (!hasContactsPermission()) return
        _phoneContacts.value = container.contacts.listPhoneContacts()
    }

    fun saveProfile(profile: FamilyProfile) = viewModelScope.launch {
        val id = if (profile.id == 0L) repo.upsertProfile(profile) else { repo.updateProfile(profile); profile.id }
        // Grant this profile access to basic commands by default when first created.
        if (profile.id == 0L && !profile.isOwner) {
            val rules = repo.getCommandRules()
            rules.filter { it.requiredPermission in setOf(
                com.jarvis.family.domain.model.CommandPermission.TIME,
                com.jarvis.family.domain.model.CommandPermission.MUSIC
            ) }.forEach { rule ->
                repo.upsertCommandRule(rule.copy(allowedProfileIds = (rule.allowedProfileIds + id).distinct()))
            }
        }
        _status.value = "Saved ${profile.name}."
    }

    fun deleteProfile(profile: FamilyProfile) = viewModelScope.launch {
        if (profile.isOwner) { _status.value = "The owner profile cannot be deleted."; return@launch }
        repo.deleteProfile(profile)
        container.security.clearVoiceVector(profile.id)
        val rules = repo.getCommandRules()
        rules.forEach { rule ->
            if (rule.allowedProfileIds.contains(profile.id)) {
                repo.upsertCommandRule(rule.copy(allowedProfileIds = rule.allowedProfileIds.filterNot { it == profile.id }))
            }
        }
        _status.value = "Removed ${profile.name} and revoked their command permissions."
    }

    fun setActiveProfile(profile: FamilyProfile) = viewModelScope.launch {
        container.prefs.setActiveProfileId(profile.id)
        _status.value = "Active authorization profile: ${profile.name}."
    }

    fun saveAlias(alias: ContactAlias) = viewModelScope.launch {
        if (alias.id == 0L) repo.upsertContactAlias(alias) else repo.updateContactAlias(alias)
        _status.value = "Nicknames saved for ${alias.displayName}."
    }

    fun deleteAlias(alias: ContactAlias) = viewModelScope.launch {
        repo.deleteContactAlias(alias)
        _status.value = "Removed ${alias.displayName}."
    }

    suspend fun recordVoiceSample(profileId: Long): String? {
        val vector = container.speaker.recordSample() ?: return "Recording failed. Check microphone permission and try again."
        container.security.storeVoiceVector(profileId, vector)
        repo.setVoiceEnrolled(profileId, 1)
        _status.value = "Local acoustic sample saved. Informational only — never used to authorize commands."
        return null
    }

    fun clearVoiceSample(profileId: Long) = viewModelScope.launch {
        container.security.clearVoiceVector(profileId)
        repo.clearVoiceEnrollment(profileId)
        _status.value = "Voice enrollment data deleted for this profile."
    }

    fun clearStatus() { _status.value = "" }
}
