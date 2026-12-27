package com.jarvis.family.data.repository

import com.jarvis.family.data.database.ContactAliasEntity
import com.jarvis.family.data.database.DefaultSeed
import com.jarvis.family.data.database.FamilyProfileEntity
import com.jarvis.family.data.database.JarvisDatabase
import com.jarvis.family.data.database.VoiceEnrollmentEntity
import com.jarvis.family.domain.model.CommandRule
import com.jarvis.family.domain.model.ContactAlias
import com.jarvis.family.domain.model.FamilyProfile
import com.jarvis.family.domain.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class JarvisRepository(private val db: JarvisDatabase) {
    val profiles: Flow<List<FamilyProfile>> = db.familyProfileDao().observeAll().map { list -> list.map { it.toDomain() } }
    val contactAliases: Flow<List<ContactAlias>> = db.contactAliasDao().observeAll().map { list -> list.map { it.toDomain() } }
    val commandRules: Flow<List<CommandRule>> = db.commandRuleDao().observeAll().map { list -> list.map { it.toDomain() } }
    val reminders: Flow<List<Reminder>> = db.reminderDao().observeAll().map { list -> list.map { it.toDomain() } }
    val voiceEnrollments = db.voiceEnrollmentDao().observeAll()

    suspend fun initialize() {
        if (db.familyProfileDao().getOwner() == null) {
            val ownerId = db.familyProfileDao().upsert(DefaultSeed.ownerProfile())
            db.commandRuleDao().upsertAll(DefaultSeed.defaultCommands(ownerId))
        } else if (db.commandRuleDao().getAll().isEmpty()) {
            db.commandRuleDao().upsertAll(DefaultSeed.defaultCommands(1L))
        }
    }

    suspend fun getProfiles(): List<FamilyProfile> = db.familyProfileDao().getAll().map { it.toDomain() }
    suspend fun getOwner(): FamilyProfile? = db.familyProfileDao().getOwner()?.toDomain()
    suspend fun getProfile(id: Long): FamilyProfile? = db.familyProfileDao().getById(id)?.toDomain()
    suspend fun getCommandRules(): List<CommandRule> = db.commandRuleDao().getAll().map { it.toDomain() }
    suspend fun getContactAliases(): List<ContactAlias> = db.contactAliasDao().getAll().map { it.toDomain() }
    suspend fun getScheduledReminders(): List<Reminder> = db.reminderDao().getScheduled().map { it.toDomain() }
    suspend fun getReminder(id: Long): Reminder? = db.reminderDao().getById(id)?.toDomain()

    suspend fun upsertProfile(profile: FamilyProfile): Long =
        db.familyProfileDao().upsert(FamilyProfileEntity.fromDomain(profile))

    suspend fun updateProfile(profile: FamilyProfile) =
        db.familyProfileDao().update(FamilyProfileEntity.fromDomain(profile))

    suspend fun deleteProfile(profile: FamilyProfile) {
        if (!profile.isOwner) db.familyProfileDao().delete(FamilyProfileEntity.fromDomain(profile))
    }

    suspend fun upsertContactAlias(alias: ContactAlias): Long =
        db.contactAliasDao().upsert(ContactAliasEntity.fromDomain(alias))

    suspend fun updateContactAlias(alias: ContactAlias) =
        db.contactAliasDao().update(ContactAliasEntity.fromDomain(alias))

    suspend fun deleteContactAlias(alias: ContactAlias) =
        db.contactAliasDao().delete(ContactAliasEntity.fromDomain(alias))

    suspend fun upsertCommandRule(rule: CommandRule) =
        db.commandRuleDao().upsert(com.jarvis.family.data.database.CommandRuleEntity.fromDomain(rule))

    suspend fun upsertReminder(reminder: Reminder): Long =
        db.reminderDao().upsert(com.jarvis.family.data.database.ReminderEntity.fromDomain(reminder))

    suspend fun updateReminder(reminder: Reminder) =
        db.reminderDao().update(com.jarvis.family.data.database.ReminderEntity.fromDomain(reminder))

    suspend fun deleteReminder(reminder: Reminder) =
        db.reminderDao().delete(com.jarvis.family.data.database.ReminderEntity.fromDomain(reminder))

    suspend fun setVoiceEnrolled(profileId: Long, sampleCount: Int) {
        db.voiceEnrollmentDao().upsert(
            VoiceEnrollmentEntity(profileId, System.currentTimeMillis(), sampleCount, "Informational local acoustic sample only; not secure authentication")
        )
    }

    suspend fun clearVoiceEnrollment(profileId: Long) {
        db.voiceEnrollmentDao().delete(profileId)
    }

    suspend fun clearAllUserData() {
        db.voiceEnrollmentDao().deleteAll()
        db.reminderDao().deleteAll()
        db.contactAliasDao().deleteAll()
        db.familyProfileDao().deleteNonOwners()
        val owner = db.familyProfileDao().getOwner()
        if (owner != null) {
            db.familyProfileDao().update(owner.copy(voiceEnrolled = false, linkedContactId = null, linkedContactName = null, nicknames = "admin,owner"))
        }
        db.commandRuleDao().upsertAll(DefaultSeed.defaultCommands(owner?.id ?: 1L))
    }
}
