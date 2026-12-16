package com.vaibhavseth.doit.data.repository

import android.content.Context
import androidx.room.withTransaction
import com.vaibhavseth.doit.alarm.AlarmScheduler
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.data.local.DoItDatabase
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.ChecklistItemEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEventType
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.OccurrenceState
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import com.vaibhavseth.doit.data.local.entity.ReminderOccurrenceEntity
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderTagCrossRef
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import com.vaibhavseth.doit.data.local.entity.TagEntity
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity
import com.vaibhavseth.doit.domain.RecurrenceCalculator
import com.vaibhavseth.doit.widget.DoItWidgetUpdater
import kotlinx.coroutines.flow.Flow
import java.util.UUID

class ReminderRepository(
    private val context: Context,
    private val db: DoItDatabase,
    private val alarmScheduler: AlarmScheduler,
    private val notificationHelper: NotificationHelper
) {
    private val reminderDao = db.reminderDao()
    private val categoryDao = db.categoryDao()
    private val tagDao = db.tagDao()
    private val voiceNoteDao = db.voiceNoteDao()
    private val settingsDao = db.notificationSettingsDao()
    private val historyDao = db.historyDao()

    fun observeAllReminders(): Flow<List<ReminderWithDetails>> = reminderDao.observeAllWithDetails()
    fun observeReminderById(id: String): Flow<ReminderWithDetails?> = reminderDao.observeByIdWithDetails(id)
    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()
    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeAll()
    fun observeVoiceNotes(): Flow<List<VoiceNoteEntity>> = voiceNoteDao.observeAll()
    fun observeNotificationSettings(): Flow<NotificationSettingsEntity?> = settingsDao.observeSettings()
    fun observeHistory(): Flow<List<HistoryEntity>> = historyDao.observeRecent()

    suspend fun getNotificationSettingsSync(): NotificationSettingsEntity {
        return settingsDao.getSettingsSync() ?: NotificationSettingsEntity()
    }

    suspend fun saveNotificationSettings(settings: NotificationSettingsEntity) {
        settingsDao.upsert(settings)
    }

    suspend fun saveReminder(
        existingId: String? = null,
        title: String,
        description: String,
        dueAtMillis: Long?,
        isInbox: Boolean,
        priority: Priority,
        categoryId: String?,
        isPinned: Boolean,
        tagNames: List<String>,
        checklistTexts: List<Pair<String, Boolean>>,
        attachments: List<AttachmentEntity>,
        recurrenceType: RecurrenceType,
        recurrenceInterval: Int,
        recurrenceIntervalUnit: String,
        recurrenceWeekdaysMask: Int,
        recurrenceTimesCsv: String,
        recurrenceEndType: RecurrenceEndType,
        recurrenceEndAtMillis: Long?,
        repeatNotifyEnabled: Boolean,
        repeatIntervalMinutes: Int,
        repeatMaxDurationMinutes: Int
    ): String {
        val now = System.currentTimeMillis()
        val id = existingId ?: UUID.randomUUID().toString()
        val existing = existingId?.let { reminderDao.getReminderById(it) }
        val requestCode = existing?.alarmRequestCode?.takeIf { it > 0 }
            ?: AlarmScheduler.stableRequestCode(id)

        val resolvedStatus = when {
            isInbox || dueAtMillis == null -> ReminderStatus.INBOX
            existing?.status == ReminderStatus.COMPLETED -> ReminderStatus.SCHEDULED
            existing?.status == ReminderStatus.ARCHIVED -> ReminderStatus.SCHEDULED
            else -> ReminderStatus.SCHEDULED
        }

        val entity = ReminderEntity(
            id = id,
            title = title.trim().ifBlank { "Untitled Reminder" },
            description = description.trim(),
            dueAtMillis = if (resolvedStatus == ReminderStatus.INBOX) null else dueAtMillis,
            status = resolvedStatus,
            priority = priority,
            categoryId = categoryId,
            isPinned = isPinned,
            recurrenceType = recurrenceType,
            recurrenceInterval = recurrenceInterval.coerceAtLeast(1),
            recurrenceIntervalUnit = recurrenceIntervalUnit,
            recurrenceWeekdaysMask = recurrenceWeekdaysMask,
            recurrenceTimesCsv = recurrenceTimesCsv,
            recurrenceEndType = recurrenceEndType,
            recurrenceEndAtMillis = recurrenceEndAtMillis,
            repeatNotifyEnabled = repeatNotifyEnabled,
            repeatIntervalMinutes = repeatIntervalMinutes.coerceAtLeast(1),
            repeatMaxDurationMinutes = repeatMaxDurationMinutes.coerceAtLeast(1),
            alarmRequestCode = requestCode,
            createdAtMillis = existing?.createdAtMillis ?: now,
            updatedAtMillis = now,
            completedAtMillis = null,
            archivedAtMillis = null
        )

        var createdOccurrence: ReminderOccurrenceEntity? = null

        db.withTransaction {
            reminderDao.upsertReminder(entity)

            reminderDao.deleteChecklistForReminder(id)
            val checklistEntities = checklistTexts
                .filter { it.first.isNotBlank() }
                .mapIndexed { idx, (text, done) ->
                    ChecklistItemEntity(
                        id = UUID.randomUUID().toString(),
                        reminderId = id,
                        text = text.trim(),
                        isCompleted = done,
                        sortOrder = idx
                    )
                }
            if (checklistEntities.isNotEmpty()) {
                reminderDao.upsertChecklistItems(checklistEntities)
            }

            reminderDao.deleteTagCrossRefsForReminder(id)
            val cleanTags = tagNames.map { it.trim() }.filter { it.isNotBlank() }.distinctBy { it.lowercase() }
            val crossRefs = mutableListOf<ReminderTagCrossRef>()
            for (tagName in cleanTags) {
                val found = tagDao.findByName(tagName)
                val tag = found ?: TagEntity(
                    id = UUID.randomUUID().toString(),
                    name = tagName
                ).also { tagDao.upsert(it) }
                crossRefs.add(ReminderTagCrossRef(id, tag.id))
            }
            if (crossRefs.isNotEmpty()) {
                reminderDao.insertTagCrossRefs(crossRefs)
            }

            reminderDao.deleteAttachmentsForReminder(id)
            if (attachments.isNotEmpty()) {
                reminderDao.upsertAttachments(attachments.map { it.copy(reminderId = id) })
            }

            reminderDao.clearActiveOccurrences(id)
            if (resolvedStatus == ReminderStatus.SCHEDULED && entity.dueAtMillis != null) {
                val occ = ReminderOccurrenceEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = id,
                    scheduledAtMillis = entity.dueAtMillis,
                    nextAlertAtMillis = entity.dueAtMillis,
                    state = OccurrenceState.PENDING
                )
                reminderDao.upsertOccurrence(occ)
                createdOccurrence = occ
            }

            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = id,
                    eventType = HistoryEventType.CREATED,
                    summary = "${if (existing == null) "Created" else "Updated"} \"${entity.title}\"",
                    occurredAtMillis = now
                )
            )
        }

        alarmScheduler.cancelReminderAlarm(id, requestCode)
        notificationHelper.dismissReminderNotification(id)

        val occ = createdOccurrence
        if (occ != null) {
            alarmScheduler.scheduleReminderAlarm(
                reminderId = id,
                occurrenceId = occ.id,
                requestCode = requestCode,
                triggerAtMillis = occ.nextAlertAtMillis,
                isRepeatAlert = false,
                isHighPriority = entity.priority == Priority.HIGH
            )
        }

        DoItWidgetUpdater.requestUpdate(context)
        return id
    }

    suspend fun quickCaptureToInbox(
        title: String,
        description: String = "",
        attachments: List<AttachmentEntity> = emptyList(),
        categoryId: String? = null
    ): String {
        val defaults = getNotificationSettingsSync()
        return saveReminder(
            existingId = null,
            title = title,
            description = description,
            dueAtMillis = null,
            isInbox = true,
            priority = Priority.MEDIUM,
            categoryId = categoryId,
            isPinned = false,
            tagNames = emptyList(),
            checklistTexts = emptyList(),
            attachments = attachments,
            recurrenceType = RecurrenceType.NONE,
            recurrenceInterval = 1,
            recurrenceIntervalUnit = "DAYS",
            recurrenceWeekdaysMask = 0,
            recurrenceTimesCsv = "",
            recurrenceEndType = RecurrenceEndType.FOREVER,
            recurrenceEndAtMillis = null,
            repeatNotifyEnabled = defaults.defaultRepeatEnabled,
            repeatIntervalMinutes = defaults.defaultRepeatIntervalMinutes,
            repeatMaxDurationMinutes = defaults.defaultMaxDurationMinutes
        )
    }

    suspend fun acknowledgeReminder(reminderId: String, occurrenceId: String?) {
        val now = System.currentTimeMillis()
        val reminder = reminderDao.getReminderById(reminderId) ?: return
        val occ = occurrenceId?.takeIf { it.isNotBlank() }?.let { reminderDao.getOccurrenceById(it) }
            ?: reminderDao.getActiveOccurrenceForReminder(reminderId)

        db.withTransaction {
            if (occ != null) {
                reminderDao.upsertOccurrence(
                    occ.copy(
                        state = OccurrenceState.ACKNOWLEDGED,
                        acknowledgedAtMillis = now
                    )
                )
            }
            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    eventType = HistoryEventType.ACKNOWLEDGED,
                    summary = "Acknowledged (I SAW IT): \"${reminder.title}\"",
                    occurredAtMillis = now
                )
            )
        }

        alarmScheduler.cancelReminderAlarm(reminderId, reminder.alarmRequestCode)
        notificationHelper.dismissReminderNotification(reminderId)
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun completeReminder(reminderId: String, occurrenceId: String? = null) {
        val now = System.currentTimeMillis()
        val reminder = reminderDao.getReminderById(reminderId) ?: return
        val occ = occurrenceId?.takeIf { it.isNotBlank() }?.let { reminderDao.getOccurrenceById(it) }
            ?: reminderDao.getActiveOccurrenceForReminder(reminderId)

        var nextOccurrence: ReminderOccurrenceEntity? = null

        db.withTransaction {
            if (occ != null) {
                reminderDao.upsertOccurrence(
                    occ.copy(
                        state = OccurrenceState.COMPLETED,
                        completedAtMillis = now
                    )
                )
            }

            val shouldRepeat = reminder.recurrenceType != RecurrenceType.NONE &&
                reminder.recurrenceEndType != RecurrenceEndType.UNTIL_COMPLETED

            val nextDue = if (shouldRepeat && reminder.dueAtMillis != null) {
                RecurrenceCalculator.nextOccurrenceMillis(reminder, reminder.dueAtMillis, now)
            } else null

            if (nextDue != null) {
                reminderDao.upsertReminder(
                    reminder.copy(
                        dueAtMillis = nextDue,
                        status = ReminderStatus.SCHEDULED,
                        updatedAtMillis = now
                    )
                )
                val newOcc = ReminderOccurrenceEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    scheduledAtMillis = nextDue,
                    nextAlertAtMillis = nextDue,
                    state = OccurrenceState.PENDING
                )
                reminderDao.upsertOccurrence(newOcc)
                nextOccurrence = newOcc
            } else {
                reminderDao.upsertReminder(
                    reminder.copy(
                        status = ReminderStatus.COMPLETED,
                        completedAtMillis = now,
                        updatedAtMillis = now
                    )
                )
            }

            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    eventType = HistoryEventType.COMPLETED,
                    summary = "Completed \"${reminder.title}\"",
                    occurredAtMillis = now
                )
            )
        }

        alarmScheduler.cancelReminderAlarm(reminderId, reminder.alarmRequestCode)
        notificationHelper.dismissReminderNotification(reminderId)

        val next = nextOccurrence
        if (next != null) {
            alarmScheduler.scheduleReminderAlarm(
                reminderId = reminderId,
                occurrenceId = next.id,
                requestCode = reminder.alarmRequestCode,
                triggerAtMillis = next.nextAlertAtMillis,
                isRepeatAlert = false,
                isHighPriority = reminder.priority == Priority.HIGH
            )
        }
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun snoozeReminder(reminderId: String, occurrenceId: String?, snoozeUntilMillis: Long) {
        val now = System.currentTimeMillis()
        val reminder = reminderDao.getReminderById(reminderId) ?: return
        val existingOcc = occurrenceId?.takeIf { it.isNotBlank() }?.let { reminderDao.getOccurrenceById(it) }
            ?: reminderDao.getActiveOccurrenceForReminder(reminderId)

        val updatedOcc = (existingOcc ?: ReminderOccurrenceEntity(
            id = UUID.randomUUID().toString(),
            reminderId = reminderId,
            scheduledAtMillis = reminder.dueAtMillis ?: snoozeUntilMillis,
            nextAlertAtMillis = snoozeUntilMillis
        )).copy(
            state = OccurrenceState.SNOOZED,
            snoozedUntilMillis = snoozeUntilMillis,
            nextAlertAtMillis = snoozeUntilMillis,
            firstAlertAtMillis = null,
            repeatCount = 0
        )

        db.withTransaction {
            reminderDao.upsertOccurrence(updatedOcc)
            reminderDao.upsertReminder(
                reminder.copy(
                    status = ReminderStatus.SCHEDULED,
                    dueAtMillis = snoozeUntilMillis,
                    updatedAtMillis = now
                )
            )
            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    eventType = HistoryEventType.SNOOZED,
                    summary = "Snoozed \"${reminder.title}\"",
                    occurredAtMillis = now
                )
            )
        }

        alarmScheduler.cancelReminderAlarm(reminderId, reminder.alarmRequestCode)
        notificationHelper.dismissReminderNotification(reminderId)
        alarmScheduler.scheduleReminderAlarm(
            reminderId = reminderId,
            occurrenceId = updatedOcc.id,
            requestCode = reminder.alarmRequestCode,
            triggerAtMillis = snoozeUntilMillis,
            isRepeatAlert = false,
            isHighPriority = reminder.priority == Priority.HIGH
        )
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun toggleChecklistItem(itemId: String, completed: Boolean) {
        reminderDao.setChecklistItemCompleted(itemId, completed)
    }

    suspend fun togglePin(reminderId: String) {
        val r = reminderDao.getReminderById(reminderId) ?: return
        reminderDao.upsertReminder(r.copy(isPinned = !r.isPinned, updatedAtMillis = System.currentTimeMillis()))
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun archiveReminder(reminderId: String) {
        val now = System.currentTimeMillis()
        val r = reminderDao.getReminderById(reminderId) ?: return
        db.withTransaction {
            reminderDao.upsertReminder(
                r.copy(status = ReminderStatus.ARCHIVED, archivedAtMillis = now, updatedAtMillis = now)
            )
            reminderDao.clearActiveOccurrences(reminderId)
            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    eventType = HistoryEventType.ARCHIVED,
                    summary = "Archived \"${r.title}\"",
                    occurredAtMillis = now
                )
            )
        }
        alarmScheduler.cancelReminderAlarm(reminderId, r.alarmRequestCode)
        notificationHelper.dismissReminderNotification(reminderId)
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun unarchiveOrReopenReminder(reminderId: String) {
        val now = System.currentTimeMillis()
        val r = reminderDao.getReminderById(reminderId) ?: return
        val targetStatus = if (r.dueAtMillis != null) ReminderStatus.SCHEDULED else ReminderStatus.INBOX
        var occ: ReminderOccurrenceEntity? = null

        db.withTransaction {
            reminderDao.upsertReminder(
                r.copy(status = targetStatus, archivedAtMillis = null, completedAtMillis = null, updatedAtMillis = now)
            )
            if (targetStatus == ReminderStatus.SCHEDULED && r.dueAtMillis != null) {
                val newOcc = ReminderOccurrenceEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    scheduledAtMillis = r.dueAtMillis,
                    nextAlertAtMillis = r.dueAtMillis.coerceAtLeast(now + 2_000L),
                    state = OccurrenceState.PENDING
                )
                reminderDao.upsertOccurrence(newOcc)
                occ = newOcc
            }
            historyDao.insert(
                HistoryEntity(
                    id = UUID.randomUUID().toString(),
                    reminderId = reminderId,
                    eventType = HistoryEventType.RESTORED,
                    summary = "Restored \"${r.title}\"",
                    occurredAtMillis = now
                )
            )
        }
        occ?.let {
            alarmScheduler.scheduleReminderAlarm(
                reminderId = reminderId,
                occurrenceId = it.id,
                requestCode = r.alarmRequestCode,
                triggerAtMillis = it.nextAlertAtMillis,
                isRepeatAlert = false,
                isHighPriority = r.priority == Priority.HIGH
            )
        }
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun duplicateReminder(reminderId: String): String? {
        val details = reminderDao.getByIdWithDetails(reminderId) ?: return null
        val r = details.reminder
        return saveReminder(
            existingId = null,
            title = "${r.title} (Copy)",
            description = r.description,
            dueAtMillis = r.dueAtMillis,
            isInbox = r.status == ReminderStatus.INBOX,
            priority = r.priority,
            categoryId = r.categoryId,
            isPinned = false,
            tagNames = details.tags.map { it.name },
            checklistTexts = details.checklistItems.sortedBy { it.sortOrder }.map { it.text to false },
            attachments = emptyList(),
            recurrenceType = r.recurrenceType,
            recurrenceInterval = r.recurrenceInterval,
            recurrenceIntervalUnit = r.recurrenceIntervalUnit,
            recurrenceWeekdaysMask = r.recurrenceWeekdaysMask,
            recurrenceTimesCsv = r.recurrenceTimesCsv,
            recurrenceEndType = r.recurrenceEndType,
            recurrenceEndAtMillis = r.recurrenceEndAtMillis,
            repeatNotifyEnabled = r.repeatNotifyEnabled,
            repeatIntervalMinutes = r.repeatIntervalMinutes,
            repeatMaxDurationMinutes = r.repeatMaxDurationMinutes
        )
    }

    suspend fun deleteReminderWithSnapshot(reminderId: String): ReminderWithDetails? {
        val snapshot = reminderDao.getByIdWithDetails(reminderId) ?: return null
        alarmScheduler.cancelReminderAlarm(reminderId, snapshot.reminder.alarmRequestCode)
        notificationHelper.dismissReminderNotification(reminderId)
        reminderDao.deleteReminderById(reminderId)
        DoItWidgetUpdater.requestUpdate(context)
        return snapshot
    }

    suspend fun restoreSnapshot(snapshot: ReminderWithDetails) {
        val r = snapshot.reminder
        db.withTransaction {
            reminderDao.upsertReminder(r)
            if (snapshot.checklistItems.isNotEmpty()) {
                reminderDao.upsertChecklistItems(snapshot.checklistItems)
            }
            if (snapshot.attachments.isNotEmpty()) {
                reminderDao.upsertAttachments(snapshot.attachments)
            }
            if (snapshot.tags.isNotEmpty()) {
                tagDao.insertAll(snapshot.tags)
                reminderDao.insertTagCrossRefs(snapshot.tags.map { ReminderTagCrossRef(r.id, it.id) })
            }
            if (snapshot.occurrences.isNotEmpty()) {
                reminderDao.upsertOccurrences(snapshot.occurrences)
            }
        }
        val activeOcc = snapshot.occurrences.firstOrNull {
            it.state == OccurrenceState.PENDING || it.state == OccurrenceState.SNOOZED || it.state == OccurrenceState.ALERTING
        }
        if (r.status == ReminderStatus.SCHEDULED && activeOcc != null) {
            alarmScheduler.scheduleReminderAlarm(
                reminderId = r.id,
                occurrenceId = activeOcc.id,
                requestCode = r.alarmRequestCode,
                triggerAtMillis = activeOcc.nextAlertAtMillis,
                isRepeatAlert = activeOcc.state == OccurrenceState.ALERTING,
                isHighPriority = r.priority == Priority.HIGH
            )
        }
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun bulkComplete(ids: List<String>) {
        ids.forEach { completeReminder(it) }
    }

    suspend fun bulkArchive(ids: List<String>) {
        ids.forEach { archiveReminder(it) }
    }

    suspend fun bulkDelete(ids: List<String>) {
        ids.forEach { id ->
            val r = reminderDao.getReminderById(id)
            if (r != null) {
                alarmScheduler.cancelReminderAlarm(id, r.alarmRequestCode)
                notificationHelper.dismissReminderNotification(id)
            }
        }
        reminderDao.deleteRemindersByIds(ids)
        DoItWidgetUpdater.requestUpdate(context)
    }

    suspend fun rescheduleAllPendingAlarms() {
        val now = System.currentTimeMillis()
        val activeOccurrences = reminderDao.getActiveOccurrencesSync()
        for (occ in activeOccurrences) {
            val reminder = reminderDao.getReminderById(occ.reminderId) ?: continue
            if (reminder.status != ReminderStatus.SCHEDULED) continue
            val trigger = occ.nextAlertAtMillis.coerceAtLeast(now + 2_000L)
            alarmScheduler.scheduleReminderAlarm(
                reminderId = reminder.id,
                occurrenceId = occ.id,
                requestCode = reminder.alarmRequestCode,
                triggerAtMillis = trigger,
                isRepeatAlert = occ.state == OccurrenceState.ALERTING,
                isHighPriority = reminder.priority == Priority.HIGH
            )
        }
    }

    suspend fun saveCustomCategory(name: String, colorHex: Long, iconName: String = "label") {
        val clean = name.trim()
        if (clean.isBlank()) return
        categoryDao.upsert(
            CategoryEntity(
                id = "cat_${UUID.randomUUID().toString().take(8)}",
                name = clean,
                colorHex = colorHex,
                iconName = iconName,
                isDefault = false,
                sortOrder = 100
            )
        )
    }

    suspend fun deleteCustomCategory(categoryId: String) {
        categoryDao.deleteCustom(categoryId)
    }

    // Voice Notes
    suspend fun saveVoiceNote(
        id: String = UUID.randomUUID().toString(),
        title: String,
        filePath: String,
        durationMillis: Long,
        transcript: String = ""
    ): VoiceNoteEntity {
        val now = System.currentTimeMillis()
        val note = VoiceNoteEntity(
            id = id,
            title = title.trim().ifBlank { "Voice Note" },
            filePath = filePath,
            durationMillis = durationMillis,
            transcript = transcript.trim(),
            createdAtMillis = now,
            updatedAtMillis = now
        )
        voiceNoteDao.upsert(note)
        return note
    }

    suspend fun renameVoiceNote(id: String, newTitle: String) {
        val existing = voiceNoteDao.getById(id) ?: return
        voiceNoteDao.update(
            existing.copy(
                title = newTitle.trim().ifBlank { existing.title },
                updatedAtMillis = System.currentTimeMillis()
            )
        )
    }

    suspend fun deleteVoiceNote(id: String) {
        voiceNoteDao.deleteById(id)
    }

    suspend fun convertVoiceNoteToReminder(voiceNoteId: String): String? {
        val note = voiceNoteDao.getById(voiceNoteId) ?: return null
        val attachment = AttachmentEntity(
            id = UUID.randomUUID().toString(),
            reminderId = "",
            type = com.vaibhavseth.doit.data.local.entity.AttachmentType.AUDIO,
            filePath = note.filePath,
            displayName = note.title,
            mimeType = "audio/mp4",
            durationMillis = note.durationMillis,
            sizeBytes = java.io.File(note.filePath).let { if (it.exists()) it.length() else 0L }
        )
        val reminderId = quickCaptureToInbox(
            title = note.title,
            description = note.transcript,
            attachments = listOf(attachment)
        )
        voiceNoteDao.update(note.copy(linkedReminderId = reminderId, updatedAtMillis = System.currentTimeMillis()))
        return reminderId
    }
}
