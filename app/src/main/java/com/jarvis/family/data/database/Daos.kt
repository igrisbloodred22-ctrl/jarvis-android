package com.jarvis.family.data.database

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface FamilyProfileDao {
    @Query("SELECT * FROM family_profiles ORDER BY isOwner DESC, id ASC")
    fun observeAll(): Flow<List<FamilyProfileEntity>>

    @Query("SELECT * FROM family_profiles ORDER BY isOwner DESC, id ASC")
    suspend fun getAll(): List<FamilyProfileEntity>

    @Query("SELECT * FROM family_profiles WHERE id = :id")
    suspend fun getById(id: Long): FamilyProfileEntity?

    @Query("SELECT * FROM family_profiles WHERE isOwner = 1 LIMIT 1")
    suspend fun getOwner(): FamilyProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: FamilyProfileEntity): Long

    @Update
    suspend fun update(entity: FamilyProfileEntity)

    @Delete
    suspend fun delete(entity: FamilyProfileEntity)

    @Query("DELETE FROM family_profiles WHERE isOwner = 0")
    suspend fun deleteNonOwners()
}

@Dao
interface ContactAliasDao {
    @Query("SELECT * FROM contact_aliases ORDER BY displayName ASC")
    fun observeAll(): Flow<List<ContactAliasEntity>>

    @Query("SELECT * FROM contact_aliases ORDER BY displayName ASC")
    suspend fun getAll(): List<ContactAliasEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ContactAliasEntity): Long

    @Update
    suspend fun update(entity: ContactAliasEntity)

    @Delete
    suspend fun delete(entity: ContactAliasEntity)

    @Query("DELETE FROM contact_aliases")
    suspend fun deleteAll()
}

@Dao
interface CommandRuleDao {
    @Query("SELECT * FROM command_rules ORDER BY displayName ASC")
    fun observeAll(): Flow<List<CommandRuleEntity>>

    @Query("SELECT * FROM command_rules ORDER BY displayName ASC")
    suspend fun getAll(): List<CommandRuleEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: CommandRuleEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(entities: List<CommandRuleEntity>)

    @Delete
    suspend fun delete(entity: CommandRuleEntity)
}

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders ORDER BY scheduledAtMillis ASC")
    fun observeAll(): Flow<List<ReminderEntity>>

    @Query("SELECT * FROM reminders WHERE status = 'SCHEDULED' ORDER BY scheduledAtMillis ASC")
    suspend fun getScheduled(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): ReminderEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ReminderEntity): Long

    @Update
    suspend fun update(entity: ReminderEntity)

    @Delete
    suspend fun delete(entity: ReminderEntity)

    @Query("DELETE FROM reminders")
    suspend fun deleteAll()
}

@Dao
interface VoiceEnrollmentDao {
    @Query("SELECT * FROM voice_enrollment")
    fun observeAll(): Flow<List<VoiceEnrollmentEntity>>

    @Query("SELECT * FROM voice_enrollment WHERE profileId = :profileId")
    suspend fun get(profileId: Long): VoiceEnrollmentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: VoiceEnrollmentEntity)

    @Query("DELETE FROM voice_enrollment WHERE profileId = :profileId")
    suspend fun delete(profileId: Long)

    @Query("DELETE FROM voice_enrollment")
    suspend fun deleteAll()
}
