package com.vaibhavseth.doit.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.ChecklistItemEntity
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.data.local.entity.ReminderOccurrenceEntity
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderTagCrossRef
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Transaction
    @Query("SELECT * FROM reminders ORDER BY isPinned DESC, COALESCE(dueAtMillis, 9223372036854775807) ASC, createdAtMillis DESC")
    fun observeAllWithDetails(): Flow<List<ReminderWithDetails>>

    @Transaction
    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    fun observeByIdWithDetails(id: String): Flow<ReminderWithDetails?>

    @Transaction
    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getByIdWithDetails(id: String): ReminderWithDetails?

    @Query("SELECT * FROM reminders WHERE id = :id LIMIT 1")
    suspend fun getReminderById(id: String): ReminderEntity?

    @Query("SELECT * FROM reminders")
    suspend fun getAllRemindersSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE status = 'SCHEDULED'")
    suspend fun getScheduledRemindersSync(): List<ReminderEntity>

    @Query("SELECT * FROM reminders WHERE status = :status ORDER BY isPinned DESC, COALESCE(dueAtMillis, createdAtMillis) ASC")
    fun observeByStatus(status: ReminderStatus): Flow<List<ReminderEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertReminder(reminder: ReminderEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAllReminders(reminders: List<ReminderEntity>)

    @Update
    suspend fun updateReminder(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteReminderById(id: String)

    @Query("DELETE FROM reminders WHERE id IN (:ids)")
    suspend fun deleteRemindersByIds(ids: List<String>)

    @Query("DELETE FROM reminders")
    suspend fun deleteAllReminders()

    // Checklist items
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChecklistItems(items: List<ChecklistItemEntity>)

    @Query("DELETE FROM checklist_items WHERE reminderId = :reminderId")
    suspend fun deleteChecklistForReminder(reminderId: String)

    @Query("UPDATE checklist_items SET isCompleted = :completed WHERE id = :itemId")
    suspend fun setChecklistItemCompleted(itemId: String, completed: Boolean)

    @Query("SELECT * FROM checklist_items")
    suspend fun getAllChecklistItemsSync(): List<ChecklistItemEntity>

    // Attachments
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAttachments(attachments: List<AttachmentEntity>)

    @Query("DELETE FROM attachments WHERE reminderId = :reminderId")
    suspend fun deleteAttachmentsForReminder(reminderId: String)

    @Query("DELETE FROM attachments WHERE id = :attachmentId")
    suspend fun deleteAttachmentById(attachmentId: String)

    @Query("SELECT * FROM attachments")
    suspend fun getAllAttachmentsSync(): List<AttachmentEntity>

    // Tags cross-ref
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTagCrossRefs(refs: List<ReminderTagCrossRef>)

    @Query("DELETE FROM reminder_tag_cross_ref WHERE reminderId = :reminderId")
    suspend fun deleteTagCrossRefsForReminder(reminderId: String)

    @Query("SELECT * FROM reminder_tag_cross_ref")
    suspend fun getAllTagCrossRefsSync(): List<ReminderTagCrossRef>

    // Occurrences
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOccurrence(occurrence: ReminderOccurrenceEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertOccurrences(occurrences: List<ReminderOccurrenceEntity>)

    @Query("SELECT * FROM reminder_occurrences WHERE id = :occurrenceId LIMIT 1")
    suspend fun getOccurrenceById(occurrenceId: String): ReminderOccurrenceEntity?

    @Query("SELECT * FROM reminder_occurrences WHERE reminderId = :reminderId AND state IN ('PENDING', 'ALERTING', 'SNOOZED') ORDER BY scheduledAtMillis ASC LIMIT 1")
    suspend fun getActiveOccurrenceForReminder(reminderId: String): ReminderOccurrenceEntity?

    @Query("SELECT * FROM reminder_occurrences WHERE state IN ('PENDING', 'ALERTING', 'SNOOZED')")
    suspend fun getActiveOccurrencesSync(): List<ReminderOccurrenceEntity>

    @Query("SELECT * FROM reminder_occurrences")
    suspend fun getAllOccurrencesSync(): List<ReminderOccurrenceEntity>

    @Query("DELETE FROM reminder_occurrences WHERE reminderId = :reminderId AND state IN ('PENDING', 'ALERTING', 'SNOOZED')")
    suspend fun clearActiveOccurrences(reminderId: String)
}
