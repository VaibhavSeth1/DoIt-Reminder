package com.vaibhavseth.doit.ui.viewmodel

import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.vaibhavseth.doit.DoItApplication
import com.vaibhavseth.doit.backup.BackupResult
import com.vaibhavseth.doit.data.local.UserAppPreferences
import com.vaibhavseth.doit.data.local.WidgetConfig
import com.vaibhavseth.doit.widget.DoItWidgetUpdater
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.HistoryEntity
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity
import com.vaibhavseth.doit.domain.SmartSnoozeCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeOption
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.time.LocalDate
import java.time.ZoneId

@Immutable
data class PendingReminderDraft(
    val title: String = "",
    val description: String = "",
    val dueAtMillis: Long? = null,
    val priority: Priority = Priority.MEDIUM,
    val categoryId: String? = null,
    val attachments: List<AttachmentEntity> = emptyList()
)

@Immutable
data class DashboardStats(
    val todayItems: List<ReminderWithDetails> = emptyList(),
    val upcomingItems: List<ReminderWithDetails> = emptyList(),
    val overdueItems: List<ReminderWithDetails> = emptyList(),
    val inboxItems: List<ReminderWithDetails> = emptyList(),
    val recurringItems: List<ReminderWithDetails> = emptyList(),
    val completedItems: List<ReminderWithDetails> = emptyList(),
    val archivedItems: List<ReminderWithDetails> = emptyList()
)

class MainViewModel(private val app: DoItApplication) : ViewModel() {

    val allReminders: StateFlow<List<ReminderWithDetails>> =
        app.reminderRepository.observeAllReminders()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categories: StateFlow<List<CategoryEntity>> =
        app.reminderRepository.observeCategories()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val voiceNotes: StateFlow<List<VoiceNoteEntity>> =
        app.reminderRepository.observeVoiceNotes()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val timerSessions: StateFlow<List<TimerSessionEntity>> =
        app.timerRepository.observeSessions()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val notificationSettings: StateFlow<NotificationSettingsEntity> =
        app.reminderRepository.observeNotificationSettings()
            .combine(MutableStateFlow(Unit)) { s, _ -> s ?: NotificationSettingsEntity() }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), NotificationSettingsEntity())

    val appPreferences: StateFlow<UserAppPreferences> =
        app.preferencesDataStore.preferencesFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserAppPreferences())

    val widgetConfig: StateFlow<WidgetConfig> =
        app.preferencesDataStore.widgetConfigFlow
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), WidgetConfig())

    val history: StateFlow<List<HistoryEntity>> =
        app.reminderRepository.observeHistory()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _lastDeletedSnapshot = MutableStateFlow<ReminderWithDetails?>(null)
    val lastDeletedSnapshot: StateFlow<ReminderWithDetails?> = _lastDeletedSnapshot.asStateFlow()

    private val _backupStatus = MutableStateFlow<BackupResult?>(null)
    val backupStatus: StateFlow<BackupResult?> = _backupStatus.asStateFlow()

    private val _backupInProgress = MutableStateFlow(false)
    val backupInProgress: StateFlow<Boolean> = _backupInProgress.asStateFlow()

    private val _localBackups = MutableStateFlow<List<File>>(emptyList())
    val localBackups: StateFlow<List<File>> = _localBackups.asStateFlow()

    private val _pendingDraft = MutableStateFlow<PendingReminderDraft?>(null)
    val pendingDraft: StateFlow<PendingReminderDraft?> = _pendingDraft.asStateFlow()

    init {
        refreshLocalBackups()
    }

    fun setPendingDraft(draft: PendingReminderDraft?) {
        _pendingDraft.value = draft
    }

    val dashboardStats: StateFlow<DashboardStats> =
        allReminders.combine(MutableStateFlow(Unit)) { list, _ ->
            val now = System.currentTimeMillis()
            val zone = ZoneId.systemDefault()
            val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
            val endOfToday = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

            val scheduled = list.filter { it.reminder.status == ReminderStatus.SCHEDULED }
            val overdue = scheduled.filter { (it.reminder.dueAtMillis ?: Long.MAX_VALUE) < now }
            val today = scheduled.filter {
                val due = it.reminder.dueAtMillis ?: return@filter false
                due in now until endOfToday || (due in startOfToday until now)
            }
            val upcoming = scheduled.filter { (it.reminder.dueAtMillis ?: 0L) >= endOfToday }
            val inbox = list.filter { it.reminder.status == ReminderStatus.INBOX }
            val recurring = scheduled.filter { it.reminder.recurrenceType != RecurrenceType.NONE }
            val completed = list.filter { it.reminder.status == ReminderStatus.COMPLETED }
            val archived = list.filter { it.reminder.status == ReminderStatus.ARCHIVED }

            DashboardStats(
                todayItems = today,
                upcomingItems = upcoming,
                overdueItems = overdue,
                inboxItems = inbox,
                recurringItems = recurring,
                completedItems = completed,
                archivedItems = archived
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DashboardStats())

    fun completeOnboarding() {
        viewModelScope.launch { app.preferencesDataStore.setOnboardingCompleted(true) }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch { app.preferencesDataStore.setBiometricLockEnabled(enabled) }
    }

    fun setThemeMode(mode: String) {
        viewModelScope.launch { app.preferencesDataStore.setThemeMode(mode) }
    }

    fun saveWidgetConfig(config: WidgetConfig) {
        viewModelScope.launch {
            app.preferencesDataStore.saveWidgetConfig(config)
            DoItWidgetUpdater.requestUpdate(app)
        }
    }

    fun saveNotificationSettings(settings: NotificationSettingsEntity) {
        viewModelScope.launch {
            app.reminderRepository.saveNotificationSettings(settings)
            app.preferencesDataStore.setHideLockScreenContent(settings.hideLockScreenContent)
        }
    }

    fun saveQuickInbox(
        title: String,
        description: String,
        attachments: List<AttachmentEntity>,
        categoryId: String? = null,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = app.reminderRepository.quickCaptureToInbox(title, description, attachments, categoryId)
            onSaved(id)
        }
    }

    fun saveReminder(
        existingId: String?,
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
        repeatMaxDurationMinutes: Int,
        onSaved: (String) -> Unit = {}
    ) {
        viewModelScope.launch {
            val id = app.reminderRepository.saveReminder(
                existingId = existingId,
                title = title,
                description = description,
                dueAtMillis = dueAtMillis,
                isInbox = isInbox,
                priority = priority,
                categoryId = categoryId,
                isPinned = isPinned,
                tagNames = tagNames,
                checklistTexts = checklistTexts,
                attachments = attachments,
                recurrenceType = recurrenceType,
                recurrenceInterval = recurrenceInterval,
                recurrenceIntervalUnit = recurrenceIntervalUnit,
                recurrenceWeekdaysMask = recurrenceWeekdaysMask,
                recurrenceTimesCsv = recurrenceTimesCsv,
                recurrenceEndType = recurrenceEndType,
                recurrenceEndAtMillis = recurrenceEndAtMillis,
                repeatNotifyEnabled = repeatNotifyEnabled,
                repeatIntervalMinutes = repeatIntervalMinutes,
                repeatMaxDurationMinutes = repeatMaxDurationMinutes
            )
            onSaved(id)
        }
    }

    fun acknowledgeReminder(reminderId: String) {
        viewModelScope.launch { app.reminderRepository.acknowledgeReminder(reminderId, null) }
    }

    fun completeReminder(reminderId: String) {
        viewModelScope.launch { app.reminderRepository.completeReminder(reminderId) }
    }

    fun snoozeReminder(reminderId: String, option: SmartSnoozeOption, customMillis: Long? = null) {
        viewModelScope.launch {
            val target = SmartSnoozeCalculator.calculateTargetMillis(option, customMillis = customMillis)
            app.reminderRepository.snoozeReminder(reminderId, null, target)
        }
    }

    fun toggleChecklistItem(itemId: String, completed: Boolean) {
        viewModelScope.launch { app.reminderRepository.toggleChecklistItem(itemId, completed) }
    }

    fun togglePin(reminderId: String) {
        viewModelScope.launch { app.reminderRepository.togglePin(reminderId) }
    }

    fun archiveReminder(reminderId: String) {
        viewModelScope.launch { app.reminderRepository.archiveReminder(reminderId) }
    }

    fun restoreReminder(reminderId: String) {
        viewModelScope.launch { app.reminderRepository.unarchiveOrReopenReminder(reminderId) }
    }

    fun duplicateReminder(reminderId: String, onDuplicated: (String) -> Unit = {}) {
        viewModelScope.launch {
            val id = app.reminderRepository.duplicateReminder(reminderId)
            if (id != null) onDuplicated(id)
        }
    }

    fun deleteReminderWithUndo(reminderId: String) {
        viewModelScope.launch {
            val snap = app.reminderRepository.deleteReminderWithSnapshot(reminderId)
            _lastDeletedSnapshot.value = snap
        }
    }

    fun undoDelete() {
        val snap = _lastDeletedSnapshot.value ?: return
        _lastDeletedSnapshot.value = null
        viewModelScope.launch { app.reminderRepository.restoreSnapshot(snap) }
    }

    fun clearUndoSnapshot() {
        _lastDeletedSnapshot.value = null
    }

    fun bulkComplete(ids: List<String>) {
        viewModelScope.launch { app.reminderRepository.bulkComplete(ids) }
    }

    fun bulkArchive(ids: List<String>) {
        viewModelScope.launch { app.reminderRepository.bulkArchive(ids) }
    }

    fun bulkDelete(ids: List<String>) {
        viewModelScope.launch { app.reminderRepository.bulkDelete(ids) }
    }

    fun saveCustomCategory(name: String, colorHex: Long) {
        viewModelScope.launch { app.reminderRepository.saveCustomCategory(name, colorHex) }
    }

    fun deleteCustomCategory(categoryId: String) {
        viewModelScope.launch { app.reminderRepository.deleteCustomCategory(categoryId) }
    }

    // Voice Notes
    fun saveVoiceNote(title: String, filePath: String, durationMillis: Long, transcript: String) {
        viewModelScope.launch {
            app.reminderRepository.saveVoiceNote(title = title, filePath = filePath, durationMillis = durationMillis, transcript = transcript)
        }
    }

    fun renameVoiceNote(id: String, newTitle: String) {
        viewModelScope.launch { app.reminderRepository.renameVoiceNote(id, newTitle) }
    }

    fun deleteVoiceNote(note: VoiceNoteEntity) {
        viewModelScope.launch {
            app.reminderRepository.deleteVoiceNote(note.id)
            app.mediaRepository.deleteMediaFiles(listOf(note.filePath))
        }
    }

    fun convertVoiceNoteToReminder(id: String, onCreated: (String) -> Unit) {
        viewModelScope.launch {
            val reminderId = app.reminderRepository.convertVoiceNoteToReminder(id)
            if (reminderId != null) onCreated(reminderId)
        }
    }

    // Timers
    fun startTimer(label: String, durationMillis: Long, repeat: Boolean, repeatIntervalMinutes: Int) {
        viewModelScope.launch {
            app.timerRepository.startNewTimer(label, durationMillis, repeat, repeatIntervalMinutes)
        }
    }

    fun pauseTimer(id: String) {
        viewModelScope.launch { app.timerRepository.pauseTimer(id) }
    }

    fun resumeTimer(id: String) {
        viewModelScope.launch { app.timerRepository.resumeTimer(id) }
    }

    fun resetTimer(id: String) {
        viewModelScope.launch { app.timerRepository.resetTimer(id) }
    }

    fun dismissCompletedTimer(id: String) {
        viewModelScope.launch { app.timerRepository.dismissCompletedTimer(id) }
    }

    fun deleteTimer(id: String) {
        viewModelScope.launch { app.timerRepository.deleteTimer(id) }
    }

    // Backup & Restore
    fun refreshLocalBackups() {
        _localBackups.value = app.backupManager.listLocalBackups()
    }

    fun createLocalBackup() {
        viewModelScope.launch {
            _backupInProgress.value = true
            _backupStatus.value = app.backupManager.exportToLocalBackup()
            refreshLocalBackups()
            _backupInProgress.value = false
        }
    }

    fun restoreLocalBackup(file: File) {
        viewModelScope.launch {
            _backupInProgress.value = true
            _backupStatus.value = app.backupManager.restoreFromLocalBackup(file)
            _backupInProgress.value = false
        }
    }

    fun deleteLocalBackup(file: File) {
        app.backupManager.deleteLocalBackup(file)
        refreshLocalBackups()
    }

    fun exportBackup(uri: Uri) {
        viewModelScope.launch {
            _backupInProgress.value = true
            _backupStatus.value = app.backupManager.exportToUri(uri)
            _backupInProgress.value = false
        }
    }

    fun restoreBackup(uri: Uri) {
        viewModelScope.launch {
            _backupInProgress.value = true
            _backupStatus.value = app.backupManager.restoreFromUri(uri)
            _backupInProgress.value = false
        }
    }

    suspend fun importMedia(uri: Uri, type: AttachmentType): AttachmentEntity? {
        return app.mediaRepository.importUriToPrivateAttachment(uri, type)
    }

    class Factory(private val app: DoItApplication) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app) as T
        }
    }
}
