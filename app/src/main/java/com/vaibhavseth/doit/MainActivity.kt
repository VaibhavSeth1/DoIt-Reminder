package com.vaibhavseth.doit

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.security.BiometricLockHelper
import com.vaibhavseth.doit.security.PermissionHelper
import com.vaibhavseth.doit.ui.screens.AboutScreen
import com.vaibhavseth.doit.ui.screens.BackupRestoreScreen
import com.vaibhavseth.doit.ui.screens.CalendarScreen
import com.vaibhavseth.doit.ui.screens.CategoriesScreen
import com.vaibhavseth.doit.ui.screens.HomeScreen
import com.vaibhavseth.doit.ui.screens.OnboardingScreen
import com.vaibhavseth.doit.ui.screens.PrivacySecurityScreen
import com.vaibhavseth.doit.ui.screens.QuickCaptureScreen
import com.vaibhavseth.doit.ui.screens.ReminderBucketListScreen
import com.vaibhavseth.doit.ui.screens.ReminderDetailsScreen
import com.vaibhavseth.doit.ui.screens.ReminderEditorScreen
import com.vaibhavseth.doit.ui.screens.SearchScreen
import com.vaibhavseth.doit.ui.screens.SettingsScreen
import com.vaibhavseth.doit.ui.screens.SplashScreen
import com.vaibhavseth.doit.ui.screens.TimerScreen
import com.vaibhavseth.doit.ui.screens.VoiceNotesScreen
import com.vaibhavseth.doit.ui.screens.WidgetStudioScreen
import com.vaibhavseth.doit.ui.theme.DoItTheme
import com.vaibhavseth.doit.ui.viewmodel.MainViewModel
import com.vaibhavseth.doit.ui.viewmodel.PendingReminderDraft

class MainActivity : FragmentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application as DoItApplication)
    }

    private var pendingRouteState by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        pendingRouteState = extractStartRoute(intent)

        val app = application as DoItApplication

        setContent {
            val prefs by viewModel.appPreferences.collectAsStateWithLifecycle()
            val stats by viewModel.dashboardStats.collectAsStateWithLifecycle()
            val allReminders by viewModel.allReminders.collectAsStateWithLifecycle()
            val categories by viewModel.categories.collectAsStateWithLifecycle()
            val voiceNotes by viewModel.voiceNotes.collectAsStateWithLifecycle()
            val timerSessions by viewModel.timerSessions.collectAsStateWithLifecycle()
            val settings by viewModel.notificationSettings.collectAsStateWithLifecycle()
            val undoSnapshot by viewModel.lastDeletedSnapshot.collectAsStateWithLifecycle()
            val backupStatus by viewModel.backupStatus.collectAsStateWithLifecycle()
            val backupInProgress by viewModel.backupInProgress.collectAsStateWithLifecycle()
            val localBackups by viewModel.localBackups.collectAsStateWithLifecycle()
            val pendingDraft by viewModel.pendingDraft.collectAsStateWithLifecycle()
            val widgetConfig by viewModel.widgetConfig.collectAsStateWithLifecycle()

            var isUnlocked by remember { mutableStateOf(true) }
            LaunchedEffect(prefs.biometricLockEnabled) {
                if (prefs.biometricLockEnabled && BiometricLockHelper.canAuthenticate(this@MainActivity)) {
                    isUnlocked = false
                    BiometricLockHelper.authenticate(
                        activity = this@MainActivity,
                        onSuccess = { isUnlocked = true },
                        onError = { /* User can retry via button */ }
                    )
                } else {
                    isUnlocked = true
                }
            }

            DoItTheme(themeMode = prefs.themeMode) {
                if (!isUnlocked && prefs.biometricLockEnabled) {
                    LockedGate(
                        onUnlock = {
                            BiometricLockHelper.authenticate(
                                activity = this@MainActivity,
                                onSuccess = { isUnlocked = true },
                                onError = {}
                            )
                        }
                    )
                    return@DoItTheme
                }

                val navController = rememberNavController()
                val snackbarHostState = remember { SnackbarHostState() }
                val notifHelper = remember { NotificationHelper(this@MainActivity) }
                val notifPermLauncher = rememberLauncherForActivityResult(
                    ActivityResultContracts.RequestPermission()
                ) {}

                fun requestNotificationPermissionIfNeeded() {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !notifHelper.hasPostNotificationPermission()
                    ) {
                        PermissionHelper.safeLaunch(this@MainActivity, "Enable notifications in App Settings.") {
                            notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                }

                LaunchedEffect(undoSnapshot) {
                    val snap = undoSnapshot ?: return@LaunchedEffect
                    val result = snackbarHostState.showSnackbar(
                        message = "Deleted \"${snap.reminder.title}\"",
                        actionLabel = "UNDO",
                        duration = SnackbarDuration.Short
                    )
                    if (result == SnackbarResult.ActionPerformed) {
                        viewModel.undoDelete()
                    } else {
                        viewModel.clearUndoSnapshot()
                    }
                }

                Scaffold(
                    snackbarHost = { SnackbarHost(hostState = snackbarHostState) }
                ) { _ ->
                    NavHost(
                        navController = navController,
                        startDestination = "splash"
                    ) {
                        composable("splash") {
                            SplashScreen(
                                onboardingCompleted = prefs.onboardingCompleted,
                                onNavigateNext = { done ->
                                    val target = if (done) "home" else "onboarding"
                                    navController.navigate(target) {
                                        popUpTo("splash") { inclusive = true }
                                    }
                                    val deepLink = pendingRouteState
                                    if (done && deepLink != null) {
                                        pendingRouteState = null
                                        navController.navigate(deepLink) { launchSingleTop = true }
                                    }
                                }
                            )
                        }

                        composable("onboarding") {
                            OnboardingScreen(
                                onFinish = {
                                    viewModel.completeOnboarding()
                                    navController.navigate("home") {
                                        popUpTo("onboarding") { inclusive = true }
                                    }
                                    val deepLink = pendingRouteState
                                    if (deepLink != null) {
                                        pendingRouteState = null
                                        navController.navigate(deepLink) { launchSingleTop = true }
                                    }
                                }
                            )
                        }

                        composable("home") {
                            LaunchedEffect(pendingRouteState) {
                                val route = pendingRouteState ?: return@LaunchedEffect
                                pendingRouteState = null
                                navController.navigate(route) { launchSingleTop = true }
                            }
                            HomeScreen(
                                stats = stats,
                                onQuickAdd = { navController.navigate("quick_capture") },
                                onCreateReminder = {
                                    viewModel.setPendingDraft(null)
                                    navController.navigate("create_reminder")
                                },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteReminder = { id -> viewModel.completeReminder(id) },
                                onNavigate = { route -> navController.navigate(route) }
                            )
                        }

                        composable(
                            route = "quick_capture?mode={mode}",
                            arguments = listOf(navArgument("mode") { type = NavType.StringType; defaultValue = "text" })
                        ) { entry ->
                            val mode = entry.arguments?.getString("mode") ?: "text"
                            QuickCaptureScreen(
                                categories = categories,
                                mediaRepository = app.mediaRepository,
                                initialMode = mode,
                                onSaveCapture = { title, desc, dueAtMillis, priority, atts, catId ->
                                    if (dueAtMillis == null) {
                                        viewModel.saveQuickInbox(title, desc, atts, catId) {
                                            navController.popBackStack()
                                        }
                                    } else {
                                        requestNotificationPermissionIfNeeded()
                                        viewModel.saveReminder(
                                            existingId = null,
                                            title = title,
                                            description = desc,
                                            dueAtMillis = dueAtMillis,
                                            isInbox = false,
                                            priority = priority,
                                            categoryId = catId,
                                            isPinned = false,
                                            tagNames = emptyList(),
                                            checklistTexts = emptyList(),
                                            attachments = atts,
                                            recurrenceType = com.vaibhavseth.doit.data.local.entity.RecurrenceType.NONE,
                                            recurrenceInterval = 1,
                                            recurrenceIntervalUnit = "DAYS",
                                            recurrenceWeekdaysMask = 0,
                                            recurrenceTimesCsv = "",
                                            recurrenceEndType = com.vaibhavseth.doit.data.local.entity.RecurrenceEndType.FOREVER,
                                            recurrenceEndAtMillis = null,
                                            repeatNotifyEnabled = settings.defaultRepeatEnabled,
                                            repeatIntervalMinutes = settings.defaultRepeatIntervalMinutes,
                                            repeatMaxDurationMinutes = settings.defaultMaxDurationMinutes
                                        ) {
                                            navController.popBackStack()
                                        }
                                    }
                                },
                                onScheduleAsReminder = { title, desc, dueAtMillis, priority, atts, catId ->
                                    viewModel.setPendingDraft(PendingReminderDraft(title, desc, dueAtMillis, priority, catId, atts))
                                    navController.navigate("create_reminder")
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("create_reminder") {
                            val draft = pendingDraft
                            ReminderEditorScreen(
                                existing = null,
                                initialTitle = draft?.title.orEmpty(),
                                initialDescription = draft?.description.orEmpty(),
                                initialDueAtMillis = draft?.dueAtMillis,
                                initialPriority = draft?.priority ?: com.vaibhavseth.doit.data.local.entity.Priority.MEDIUM,
                                initialCategoryId = draft?.categoryId,
                                initialAttachments = draft?.attachments.orEmpty(),
                                categories = categories,
                                defaultSettings = settings,
                                mediaRepository = app.mediaRepository,
                                onSave = { existingId, title, desc, due, isInbox, priority, catId, pinned, tags, checklist, atts, rType, rInt, rUnit, rMask, rTimes, rEndType, rEndAt, repEn, repInt, repMax ->
                                    if (!isInbox) requestNotificationPermissionIfNeeded()
                                    viewModel.setPendingDraft(null)
                                    viewModel.saveReminder(
                                        existingId, title, desc, due, isInbox, priority, catId, pinned,
                                        tags, checklist, atts, rType, rInt, rUnit, rMask, rTimes,
                                        rEndType, rEndAt, repEn, repInt, repMax
                                    ) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = {
                                    viewModel.setPendingDraft(null)
                                    navController.popBackStack()
                                }
                            )
                        }

                        composable(
                            route = "edit_reminder/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val existing = allReminders.firstOrNull { it.reminder.id == id }
                            ReminderEditorScreen(
                                existing = existing,
                                categories = categories,
                                defaultSettings = settings,
                                mediaRepository = app.mediaRepository,
                                onSave = { existingId, title, desc, due, isInbox, priority, catId, pinned, tags, checklist, atts, rType, rInt, rUnit, rMask, rTimes, rEndType, rEndAt, repEn, repInt, repMax ->
                                    if (!isInbox) requestNotificationPermissionIfNeeded()
                                    viewModel.saveReminder(
                                        existingId, title, desc, due, isInbox, priority, catId, pinned,
                                        tags, checklist, atts, rType, rInt, rUnit, rMask, rTimes,
                                        rEndType, rEndAt, repEn, repInt, repMax
                                    ) {
                                        navController.popBackStack()
                                    }
                                },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(
                            route = "details/{id}",
                            arguments = listOf(navArgument("id") { type = NavType.StringType })
                        ) { entry ->
                            val id = entry.arguments?.getString("id").orEmpty()
                            val details = allReminders.firstOrNull { it.reminder.id == id }
                            ReminderDetailsScreen(
                                details = details,
                                mediaRepository = app.mediaRepository,
                                onBack = { navController.popBackStack() },
                                onEdit = { rId -> navController.navigate("edit_reminder/$rId") },
                                onComplete = { rId -> viewModel.completeReminder(rId) },
                                onAcknowledge = { rId -> viewModel.acknowledgeReminder(rId) },
                                onSnooze = { rId, opt, custom -> viewModel.snoozeReminder(rId, opt, custom) },
                                onToggleChecklist = { itemId, done -> viewModel.toggleChecklistItem(itemId, done) },
                                onTogglePin = { rId -> viewModel.togglePin(rId) },
                                onDuplicate = { rId ->
                                    viewModel.duplicateReminder(rId) { newId ->
                                        navController.navigate("edit_reminder/$newId")
                                    }
                                },
                                onArchive = { rId -> viewModel.archiveReminder(rId) },
                                onDelete = { rId -> viewModel.deleteReminderWithUndo(rId) }
                            )
                        }

                        composable("inbox") {
                            ReminderBucketListScreen(
                                title = "Inbox",
                                itemsList = stats.inboxItems,
                                emptyTitle = "Inbox is clear",
                                emptySubtitle = "Use Quick Add or Share Sheet to capture thoughts anytime.",
                                primaryActionLabel = "Schedule",
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteOrToggle = { id -> viewModel.completeReminder(id) },
                                onPrimaryAction = { id -> navController.navigate("edit_reminder/$id") },
                                onDelete = { id -> viewModel.deleteReminderWithUndo(id) }
                            )
                        }

                        composable("overdue") {
                            ReminderBucketListScreen(
                                title = "Overdue",
                                itemsList = stats.overdueItems,
                                emptyTitle = "No overdue reminders",
                                emptySubtitle = "You're right on schedule.",
                                primaryActionLabel = "Reschedule",
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteOrToggle = { id -> viewModel.completeReminder(id) },
                                onPrimaryAction = { id -> navController.navigate("edit_reminder/$id") },
                                onDelete = { id -> viewModel.deleteReminderWithUndo(id) }
                            )
                        }

                        composable("recurring") {
                            ReminderBucketListScreen(
                                title = "Recurring",
                                itemsList = stats.recurringItems,
                                emptyTitle = "No recurring reminders",
                                emptySubtitle = "Create daily, weekly, monthly, or custom repeating tasks.",
                                primaryActionLabel = "Edit",
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteOrToggle = { id -> viewModel.completeReminder(id) },
                                onPrimaryAction = { id -> navController.navigate("edit_reminder/$id") },
                                onDelete = { id -> viewModel.deleteReminderWithUndo(id) }
                            )
                        }

                        composable("completed") {
                            ReminderBucketListScreen(
                                title = "Completed",
                                itemsList = stats.completedItems,
                                emptyTitle = "No completed reminders yet",
                                emptySubtitle = "Completed items appear here for reference or reopening.",
                                primaryActionLabel = "Restore",
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteOrToggle = { id -> viewModel.restoreReminder(id) },
                                onPrimaryAction = { id -> viewModel.restoreReminder(id) },
                                onDelete = { id -> viewModel.deleteReminderWithUndo(id) }
                            )
                        }

                        composable("archived") {
                            ReminderBucketListScreen(
                                title = "Archived",
                                itemsList = stats.archivedItems,
                                emptyTitle = "Archive is empty",
                                emptySubtitle = "Archived reminders stay stored safely offline.",
                                primaryActionLabel = "Unarchive",
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteOrToggle = { id -> viewModel.restoreReminder(id) },
                                onPrimaryAction = { id -> viewModel.restoreReminder(id) },
                                onDelete = { id -> viewModel.deleteReminderWithUndo(id) }
                            )
                        }

                        composable("calendar") {
                            CalendarScreen(
                                allReminders = allReminders,
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteReminder = { id -> viewModel.completeReminder(id) }
                            )
                        }

                        composable("voice_notes") {
                            VoiceNotesScreen(
                                voiceNotes = voiceNotes,
                                mediaRepository = app.mediaRepository,
                                onBack = { navController.popBackStack() },
                                onSaveNote = { title, path, dur, trans -> viewModel.saveVoiceNote(title, path, dur, trans) },
                                onRenameNote = { id, newTitle -> viewModel.renameVoiceNote(id, newTitle) },
                                onDeleteNote = { note -> viewModel.deleteVoiceNote(note) },
                                onConvertToReminder = { noteId ->
                                    viewModel.convertVoiceNoteToReminder(noteId) { reminderId ->
                                        navController.navigate("edit_reminder/$reminderId")
                                    }
                                }
                            )
                        }

                        composable("timer") {
                            TimerScreen(
                                sessions = timerSessions,
                                onBack = { navController.popBackStack() },
                                onStartTimer = { label, dur, rep, repInt ->
                                    requestNotificationPermissionIfNeeded()
                                    viewModel.startTimer(label, dur, rep, repInt)
                                },
                                onPauseTimer = { viewModel.pauseTimer(it) },
                                onResumeTimer = { viewModel.resumeTimer(it) },
                                onResetTimer = { viewModel.resetTimer(it) },
                                onDismissCompleted = { viewModel.dismissCompletedTimer(it) },
                                onDeleteTimer = { viewModel.deleteTimer(it) }
                            )
                        }

                        composable("categories") {
                            CategoriesScreen(
                                categories = categories,
                                allReminders = allReminders,
                                onBack = { navController.popBackStack() },
                                onCreateCategory = { name, color -> viewModel.saveCustomCategory(name, color) },
                                onDeleteCustomCategory = { id -> viewModel.deleteCustomCategory(id) },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteReminder = { id -> viewModel.completeReminder(id) }
                            )
                        }

                        composable(
                            route = "search?filter={filter}",
                            arguments = listOf(navArgument("filter") { type = NavType.StringType; nullable = true; defaultValue = null })
                        ) { entry ->
                            val filter = entry.arguments?.getString("filter")
                            SearchScreen(
                                allReminders = allReminders,
                                categories = categories,
                                initialFilter = filter,
                                onBack = { navController.popBackStack() },
                                onOpenReminder = { id -> navController.navigate("details/$id") },
                                onCompleteReminder = { id -> viewModel.completeReminder(id) },
                                onBulkComplete = { viewModel.bulkComplete(it) },
                                onBulkArchive = { viewModel.bulkArchive(it) },
                                onBulkDelete = { viewModel.bulkDelete(it) }
                            )
                        }

                        composable("backup_restore") {
                            BackupRestoreScreen(
                                inProgress = backupInProgress,
                                lastResult = backupStatus,
                                remindersCount = allReminders.size,
                                localBackups = localBackups,
                                onCreateLocalBackup = { viewModel.createLocalBackup() },
                                onRestoreLocalBackup = { viewModel.restoreLocalBackup(it) },
                                onDeleteLocalBackup = { viewModel.deleteLocalBackup(it) },
                                onExportToUri = { viewModel.exportBackup(it) },
                                onRestoreFromUri = { viewModel.restoreBackup(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("privacy_security") {
                            PrivacySecurityScreen(
                                biometricEnabled = prefs.biometricLockEnabled,
                                settings = settings,
                                onToggleBiometric = { viewModel.setBiometricLockEnabled(it) },
                                onUpdateSettings = { viewModel.saveNotificationSettings(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("settings") {
                            SettingsScreen(
                                settings = settings,
                                appPreferences = prefs,
                                onUpdateSettings = { viewModel.saveNotificationSettings(it) },
                                onUpdateThemeMode = { viewModel.setThemeMode(it) },
                                onNavigate = { navController.navigate(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable("about") {
                            AboutScreen(onBack = { navController.popBackStack() })
                        }

                        composable("widget_studio") {
                            WidgetStudioScreen(
                                config = widgetConfig,
                                todayCount = stats.todayItems.size,
                                sampleTasks = stats.todayItems.map { it.reminder.title },
                                onUpdateConfig = { viewModel.saveWidgetConfig(it) },
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingRouteState = extractStartRoute(intent)
    }

    private fun extractStartRoute(intent: Intent?): String? {
        if (intent == null) return null
        val reminderId = intent.getStringExtra(EXTRA_REMINDER_ID)
        if (!reminderId.isNullOrBlank()) return "details/$reminderId"
        val startRoute = intent.getStringExtra(EXTRA_START_ROUTE)
        if (!startRoute.isNullOrBlank()) return startRoute
        val uri = intent.data
        if (uri != null && uri.scheme == "doit") {
            val host = uri.host ?: uri.path?.trimStart('/') ?: return null
            return if (host == "quick_capture") {
                val mode = uri.getQueryParameter("mode") ?: "text"
                "quick_capture?mode=$mode"
            } else {
                host
            }
        }
        return null
    }

    companion object {
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
        const val EXTRA_START_ROUTE = "extra_start_route"
    }
}

@Composable
private fun LockedGate(onUnlock: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxSize().padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(56.dp))
            Text("DoIt is Locked", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Text("Unlock with biometrics or device credentials.", color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(8.dp))
            Button(onClick = onUnlock) {
                Text("Unlock")
            }
        }
    }
}
