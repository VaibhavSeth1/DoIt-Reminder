package com.vaibhavseth.doit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.PreferenceEntity
import com.vaibhavseth.doit.data.local.entity.TagEntity
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CategoryDao {
    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    fun observeAll(): Flow<List<CategoryEntity>>

    @Query("SELECT * FROM categories ORDER BY sortOrder ASC, name ASC")
    suspend fun getAllSync(): List<CategoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(category: CategoryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertDefaults(categories: List<CategoryEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(categories: List<CategoryEntity>)

    @Query("DELETE FROM categories WHERE id = :id AND isDefault = 0")
    suspend fun deleteCustom(id: String)

    @Query("DELETE FROM categories")
    suspend fun deleteAll()
}

@Dao
interface TagDao {
    @Query("SELECT * FROM tags ORDER BY name ASC")
    fun observeAll(): Flow<List<TagEntity>>

    @Query("SELECT * FROM tags")
    suspend fun getAllSync(): List<TagEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(tag: TagEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(tags: List<TagEntity>)

    @Query("SELECT * FROM tags WHERE LOWER(name) = LOWER(:name) LIMIT 1")
    suspend fun findByName(name: String): TagEntity?

    @Query("DELETE FROM tags")
    suspend fun deleteAll()
}

@Dao
interface VoiceNoteDao {
    @Query("SELECT * FROM voice_notes ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<VoiceNoteEntity>>

    @Query("SELECT * FROM voice_notes ORDER BY createdAtMillis DESC")
    suspend fun getAllSync(): List<VoiceNoteEntity>

    @Query("SELECT * FROM voice_notes WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): VoiceNoteEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: VoiceNoteEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(notes: List<VoiceNoteEntity>)

    @Update
    suspend fun update(note: VoiceNoteEntity)

    @Query("DELETE FROM voice_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM voice_notes")
    suspend fun deleteAll()
}

@Dao
interface TimerDao {
    @Query("SELECT * FROM timer_sessions WHERE isPreset = 0 ORDER BY createdAtMillis DESC")
    fun observeSessions(): Flow<List<TimerSessionEntity>>

    @Query("SELECT * FROM timer_sessions WHERE state = 'RUNNING' LIMIT 1")
    suspend fun getRunningSessionSync(): TimerSessionEntity?

    @Query("SELECT * FROM timer_sessions WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): TimerSessionEntity?

    @Query("SELECT * FROM timer_sessions")
    suspend fun getAllSync(): List<TimerSessionEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(session: TimerSessionEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(sessions: List<TimerSessionEntity>)

    @Query("DELETE FROM timer_sessions WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM timer_sessions")
    suspend fun deleteAll()
}

@Dao
interface NotificationSettingsDao {
    @Query("SELECT * FROM notification_settings WHERE id = 'default' LIMIT 1")
    fun observeSettings(): Flow<NotificationSettingsEntity?>

    @Query("SELECT * FROM notification_settings WHERE id = 'default' LIMIT 1")
    suspend fun getSettingsSync(): NotificationSettingsEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(settings: NotificationSettingsEntity)
}

@Dao
interface HistoryDao {
    @Query("SELECT * FROM history ORDER BY occurredAtMillis DESC LIMIT 200")
    fun observeRecent(): Flow<List<HistoryEntity>>

    @Query("SELECT * FROM history ORDER BY occurredAtMillis DESC")
    suspend fun getAllSync(): List<HistoryEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entry: HistoryEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(entries: List<HistoryEntity>)

    @Query("DELETE FROM history")
    suspend fun deleteAll()
}

@Dao
interface PreferenceDao {
    @Query("SELECT * FROM preferences")
    fun observeAll(): Flow<List<PreferenceEntity>>

    @Query("SELECT * FROM preferences")
    suspend fun getAllSync(): List<PreferenceEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pref: PreferenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(prefs: List<PreferenceEntity>)

    @Query("DELETE FROM preferences")
    suspend fun deleteAll()
}
