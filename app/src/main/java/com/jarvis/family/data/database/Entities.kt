package com.jarvis.family.data.database

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.jarvis.family.domain.model.CommandPermission
import com.jarvis.family.domain.model.CommandRule
import com.jarvis.family.domain.model.ContactAlias
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.domain.model.Reminder
import java.util.Locale

internal const val SEP = "\u001f"

internal fun List<String>.encode(): String = joinToString(SEP)
internal fun String.decodeList(): List<String> = if (isBlank()) emptyList() else split(SEP).filter { it.isNotBlank() }

@Entity(tableName = "family_profiles")
data class FamilyProfileEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val relationship: String,
    val linkedContactId: String?,
    val linkedContactName: String?,
    val nicknames: String,
    val enabled: Boolean,
    val isOwner: Boolean,
    val voiceEnrolled: Boolean,
    val createdAt: Long
) {
    fun toDomain() = FamilyProfile(
        id = id, name = name, relationship = relationship,
        linkedContactId = linkedContactId, linkedContactName = linkedContactName,
        nicknames = nicknames.decodeList(), enabled = enabled, isOwner = isOwner,
        voiceEnrolled = voiceEnrolled, createdAt = createdAt
    )

    companion object {
        fun fromDomain(p: FamilyProfile) = FamilyProfileEntity(
            id = p.id, name = p.name, relationship = p.relationship,
            linkedContactId = p.linkedContactId, linkedContactName = p.linkedContactName,
            nicknames = p.nicknames.map { it.lowercase(Locale.ROOT) }.encode(),
            enabled = p.enabled, isOwner = p.isOwner, voiceEnrolled = p.voiceEnrolled,
            createdAt = p.createdAt
        )
    }
}

@Entity(tableName = "contact_aliases")
data class ContactAliasEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val contactId: String,
    val displayName: String,
    val phoneNumber: String,
    val aliases: String,
    val relationship: String?
) {
    fun toDomain() = ContactAlias(
        id = id, contactId = contactId, displayName = displayName,
        phoneNumber = phoneNumber, aliases = aliases.decodeList(), relationship = relationship
    )

    companion object {
        fun fromDomain(c: ContactAlias) = ContactAliasEntity(
            id = c.id, contactId = c.contactId, displayName = c.displayName,
            phoneNumber = c.phoneNumber,
            aliases = c.aliases.map { it.lowercase(Locale.ROOT) }.encode(),
            relationship = c.relationship
        )
    }
}

@Entity(tableName = "command_rules")
data class CommandRuleEntity(
    @PrimaryKey val id: String,
    val displayName: String,
    val triggerPhrases: String,
    val description: String,
    val permissionKey: String,
    val allowedProfileIds: String,
    val ownerOnly: Boolean,
    val requiresConfirmation: Boolean,
    val enabled: Boolean
) {
    fun toDomain() = CommandRule(
        id = id, displayName = displayName, triggerPhrases = triggerPhrases.decodeList(),
        description = description,
        requiredPermission = CommandPermission.fromKey(permissionKey) ?: CommandPermission.SETTINGS,
        allowedProfileIds = allowedProfileIds.decodeList().mapNotNull { it.toLongOrNull() },
        ownerOnly = ownerOnly, requiresConfirmation = requiresConfirmation, enabled = enabled
    )

    companion object {
        fun fromDomain(r: CommandRule) = CommandRuleEntity(
            id = r.id, displayName = r.displayName,
            triggerPhrases = r.triggerPhrases.map { it.lowercase(Locale.ROOT) }.encode(),
            description = r.description, permissionKey = r.requiredPermission.key,
            allowedProfileIds = r.allowedProfileIds.map { it.toString() }.encode(),
            ownerOnly = r.ownerOnly, requiresConfirmation = r.requiresConfirmation, enabled = r.enabled
        )
    }
}

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val scheduledAtMillis: Long,
    val createdAtMillis: Long,
    val status: String,
    val profileId: Long?,
    val exactScheduled: Boolean
) {
    fun toDomain() = Reminder(
        id = id, title = title, scheduledAtMillis = scheduledAtMillis,
        createdAtMillis = createdAtMillis, status = status,
        profileId = profileId, exactScheduled = exactScheduled
    )

    companion object {
        fun fromDomain(r: Reminder) = ReminderEntity(
            id = r.id, title = r.title, scheduledAtMillis = r.scheduledAtMillis,
            createdAtMillis = r.createdAtMillis, status = r.status,
            profileId = r.profileId, exactScheduled = r.exactScheduled
        )
    }
}

@Entity(tableName = "voice_enrollment")
data class VoiceEnrollmentEntity(
    @PrimaryKey val profileId: Long,
    val enrolledAt: Long,
    val sampleCount: Int,
    val note: String
)
