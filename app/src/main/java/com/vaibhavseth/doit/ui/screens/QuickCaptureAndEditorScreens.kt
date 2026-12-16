package com.vaibhavseth.doit.ui.screens

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.MediaController
import android.widget.Toast
import android.widget.VideoView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.AudioFile
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.NotificationsOff
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VideoLibrary
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.core.content.ContextCompat
import com.vaibhavseth.doit.data.local.entity.AttachmentEntity
import com.vaibhavseth.doit.data.local.entity.AttachmentType
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceEndType
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import com.vaibhavseth.doit.domain.RecurrenceCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeCalculator
import com.vaibhavseth.doit.domain.SmartSnoozeOption
import com.vaibhavseth.doit.media.AudioPlayerManager
import com.vaibhavseth.doit.media.AudioRecorderManager
import com.vaibhavseth.doit.media.MediaRepository
import com.vaibhavseth.doit.media.OfflineSpeechHelper
import com.vaibhavseth.doit.security.PermissionHelper
import com.vaibhavseth.doit.ui.components.InAppCameraDialog
import com.vaibhavseth.doit.ui.components.InAppCameraMode
import com.vaibhavseth.doit.ui.components.InAppMediaPickerDialog
import com.vaibhavseth.doit.ui.components.LocalBitmapThumbnail
import com.vaibhavseth.doit.ui.components.formatDuration
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.Date
import java.util.Locale
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickCaptureScreen(
    categories: List<CategoryEntity>,
    mediaRepository: MediaRepository,
    initialMode: String = "text",
    onSaveCapture: (
        title: String,
        desc: String,
        dueAtMillis: Long?,
        priority: Priority,
        attachments: List<AttachmentEntity>,
        categoryId: String?
    ) -> Unit,
    onScheduleAsReminder: (
        title: String,
        desc: String,
        dueAtMillis: Long?,
        priority: Priority,
        attachments: List<AttachmentEntity>,
        categoryId: String?
    ) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var selectedCategoryId by remember { mutableStateOf<String?>(null) }
    var scheduledDueMillis by remember { mutableStateOf<Long?>(null) }
    var selectedPriority by remember { mutableStateOf(Priority.MEDIUM) }
    val attachments = remember { mutableStateListOf<AttachmentEntity>() }

    val recorder = remember { AudioRecorderManager(context) }
    val player = remember { AudioPlayerManager() }
    val speechHelper = remember { OfflineSpeechHelper(context) }
    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var recordDurationMs by remember { mutableLongStateOf(0L) }
    var playingPath by remember { mutableStateOf<String?>(null) }

    var activeCameraMode by remember { mutableStateOf<InAppCameraMode?>(null) }
    var activePickerType by remember { mutableStateOf<AttachmentType?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndRelease()
            player.stop()
            speechHelper.stop()
        }
    }

    LaunchedEffect(isRecording, isPaused) {
        while (isRecording && !isPaused) {
            delay(250L)
            recordDurationMs += 250L
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val outFile = mediaRepository.createAudioOutputFile()
            if (recorder.startRecording(outFile)) {
                recordDurationMs = 0L
                isRecording = true
                isPaused = false
            } else {
                Toast.makeText(context, "Unable to start microphone recorder.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Allow Microphone permission in Settings to record voice.", Toast.LENGTH_LONG).show()
        }
    }

    var pendingCameraAction by remember { mutableStateOf<InAppCameraMode?>(null) }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val mode = pendingCameraAction
        pendingCameraAction = null
        if (granted && mode != null) {
            activeCameraMode = mode
        } else {
            Toast.makeText(context, "Allow Camera permission in Settings to capture photos/videos.", Toast.LENGTH_LONG).show()
        }
    }

    var modeHandled by remember(initialMode) { mutableStateOf(false) }
    LaunchedEffect(initialMode) {
        if (modeHandled) return@LaunchedEffect
        modeHandled = true
        when (initialMode) {
            "voice" -> {
                if (PermissionHelper.hasMicrophonePermission(context)) {
                    val outFile = mediaRepository.createAudioOutputFile()
                    if (recorder.startRecording(outFile)) {
                        recordDurationMs = 0L
                        isRecording = true
                        isPaused = false
                    }
                } else {
                    PermissionHelper.safeLaunch(context, "Tap Record Audio to grant Microphone permission.") {
                        micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
            "media" -> {
                activePickerType = AttachmentType.PHOTO
            }
        }
    }

    val dateTimeFmt = remember { SimpleDateFormat("EEE, MMM d • h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Quick Capture", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                "Capture immediately into your local Inbox — no date or time required.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("What's on your mind?") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                maxLines = 3
            )

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Notes (optional)") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2,
                maxLines = 5
            )

            // Voice recording card
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Voice Capture", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (!isRecording) {
                            FilledTonalButton(onClick = {
                                val granted = ContextCompat.checkSelfPermission(
                                    context, Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (granted) {
                                    val outFile = mediaRepository.createAudioOutputFile()
                                    if (recorder.startRecording(outFile)) {
                                        recordDurationMs = 0L
                                        isRecording = true
                                        isPaused = false
                                    }
                                } else {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }) {
                                Icon(Icons.Default.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Record Audio")
                            }
                        } else {
                            FilledTonalButton(onClick = {
                                if (isPaused) {
                                    if (recorder.resumeRecording()) isPaused = false
                                } else {
                                    if (recorder.pauseRecording()) isPaused = true
                                }
                            }) {
                                Icon(if (isPaused) Icons.Default.PlayArrow else Icons.Default.Pause, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(if (isPaused) "Resume" else "Pause")
                            }
                            Button(onClick = {
                                val file = recorder.stopRecording()
                                isRecording = false
                                isPaused = false
                                if (file != null) {
                                    val dur = mediaRepository.readMediaDuration(file).takeIf { it > 0 } ?: recordDurationMs
                                    attachments.add(
                                        AttachmentEntity(
                                            id = UUID.randomUUID().toString(),
                                            reminderId = "",
                                            type = AttachmentType.AUDIO,
                                            filePath = file.absolutePath,
                                            displayName = "Voice ${attachments.count { it.type == AttachmentType.AUDIO } + 1}",
                                            mimeType = "audio/mp4",
                                            durationMillis = dur,
                                            sizeBytes = file.length()
                                        )
                                    )
                                }
                            }) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save (${formatDuration(recordDurationMs)})")
                            }
                        }

                        if (speechHelper.isOfflineRecognitionSupported()) {
                            OutlinedButton(onClick = {
                                speechHelper.startOfflineListening(
                                    onPartialOrFinal = { text ->
                                        title = if (title.isBlank()) text else "$title $text"
                                    },
                                    onError = { msg ->
                                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }) {
                                Text("Offline Dictate")
                            }
                        }
                    }
                }
            }

            // Photo & Video capture actions (In-App Camera2 & In-App MediaStore/Files Picker)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = {
                    if (PermissionHelper.hasCameraPermission(context)) {
                        activeCameraMode = InAppCameraMode.PHOTO
                    } else {
                        pendingCameraAction = InAppCameraMode.PHOTO
                        PermissionHelper.safeLaunch(context, "Allow Camera permission in Settings.") {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                }) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Take Photo")
                }
                OutlinedButton(onClick = { activePickerType = AttachmentType.PHOTO }) {
                    Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Photos")
                }
                OutlinedButton(onClick = {
                    if (PermissionHelper.hasCameraPermission(context)) {
                        activeCameraMode = InAppCameraMode.VIDEO
                    } else {
                        pendingCameraAction = InAppCameraMode.VIDEO
                        PermissionHelper.safeLaunch(context, "Allow Camera permission in Settings.") {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                }) {
                    Icon(Icons.Default.Videocam, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Record Video")
                }
                OutlinedButton(onClick = { activePickerType = AttachmentType.VIDEO }) {
                    Icon(Icons.Default.VideoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Pick Video")
                }
            }

            if (attachments.isNotEmpty()) {
                AttachmentPreviewRow(
                    attachments = attachments,
                    mediaRepository = mediaRepository,
                    playingPath = playingPath,
                    onPlayToggle = { path ->
                        if (playingPath == path) {
                            player.pause()
                            playingPath = null
                        } else {
                            if (player.play(path) { playingPath = null }) {
                                playingPath = path
                            }
                        }
                    },
                    onRemove = { att ->
                        attachments.remove(att)
                        mediaRepository.deleteMediaFiles(listOf(att.filePath, att.thumbnailPath))
                    }
                )
            }

            // Schedule Date & Time directly inside Quick Capture
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Date & Time (optional)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        text = scheduledDueMillis?.let { "Scheduled: ${dateTimeFmt.format(Date(it))}" } ?: "Inbox (unscheduled)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (scheduledDueMillis != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        FilterChip(
                            selected = scheduledDueMillis == null,
                            onClick = { scheduledDueMillis = null },
                            label = { Text("Inbox") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { scheduledDueMillis = System.currentTimeMillis() + 15 * 60_000L },
                            label = { Text("In 15m") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = { scheduledDueMillis = System.currentTimeMillis() + 60 * 60_000L },
                            label = { Text("In 1h") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                scheduledDueMillis = SmartSnoozeCalculator.calculateTargetMillis(SmartSnoozeOption.TONIGHT)
                            },
                            label = { Text("Tonight 8 PM") }
                        )
                        FilterChip(
                            selected = false,
                            onClick = {
                                scheduledDueMillis = SmartSnoozeCalculator.calculateTargetMillis(SmartSnoozeOption.TOMORROW_MORNING)
                            },
                            label = { Text("Tomorrow 8 AM") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = {
                            val base = scheduledDueMillis ?: (System.currentTimeMillis() + 30 * 60_000L)
                            val zdt = Instant.ofEpochMilli(base).atZone(ZoneId.systemDefault())
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    scheduledDueMillis = ZonedDateTime.of(
                                        LocalDate.of(y, m + 1, d),
                                        zdt.toLocalTime(),
                                        ZoneId.systemDefault()
                                    ).toInstant().toEpochMilli()
                                },
                                zdt.year, zdt.monthValue - 1, zdt.dayOfMonth
                            ).show()
                        }) { Text("Pick Date") }

                        OutlinedButton(onClick = {
                            val base = scheduledDueMillis ?: (System.currentTimeMillis() + 30 * 60_000L)
                            val zdt = Instant.ofEpochMilli(base).atZone(ZoneId.systemDefault())
                            TimePickerDialog(
                                context,
                                { _, h, min ->
                                    scheduledDueMillis = ZonedDateTime.of(
                                        zdt.toLocalDate(),
                                        LocalTime.of(h, min),
                                        ZoneId.systemDefault()
                                    ).toInstant().toEpochMilli()
                                },
                                zdt.hour, zdt.minute, false
                            ).show()
                        }) { Text("Pick Time") }
                    }
                }
            }

            // Priority Selector with clear tone behavior
            Text("Priority & Alert Sound", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { p ->
                    val toneHint = when (p) {
                        Priority.LOW -> "Low (Silent)"
                        Priority.MEDIUM -> "Medium (Tone)"
                        Priority.HIGH -> "High (Alarm)"
                    }
                    FilterChip(
                        selected = selectedPriority == p,
                        onClick = { selectedPriority = p },
                        label = { Text(toneHint) }
                    )
                }
            }

            if (categories.isNotEmpty()) {
                Text("Category (optional)", style = MaterialTheme.typography.labelLarge)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = selectedCategoryId == cat.id,
                            onClick = { selectedCategoryId = if (selectedCategoryId == cat.id) null else cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        val finalTitle = title.ifBlank {
                            when {
                                attachments.any { it.type == AttachmentType.AUDIO } -> "Voice Capture"
                                attachments.any { it.type == AttachmentType.PHOTO } -> "Photo Note"
                                attachments.any { it.type == AttachmentType.VIDEO } -> "Video Note"
                                else -> "Quick Note"
                            }
                        }
                        onScheduleAsReminder(finalTitle, description, scheduledDueMillis, selectedPriority, attachments.toList(), selectedCategoryId)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("More Options")
                }
                Button(
                    onClick = {
                        val finalTitle = title.ifBlank {
                            when {
                                attachments.any { it.type == AttachmentType.AUDIO } -> "Voice Capture"
                                attachments.any { it.type == AttachmentType.PHOTO } -> "Photo Note"
                                attachments.any { it.type == AttachmentType.VIDEO } -> "Video Note"
                                else -> "Quick Note"
                            }
                        }
                        onSaveCapture(finalTitle, description, scheduledDueMillis, selectedPriority, attachments.toList(), selectedCategoryId)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (scheduledDueMillis == null) "Save to Inbox" else "Save Reminder")
                }
            }
        }
    }

    activeCameraMode?.let { mode ->
        InAppCameraDialog(
            initialMode = mode,
            mediaRepository = mediaRepository,
            onCaptured = { att ->
                attachments.add(att)
                activeCameraMode = null
            },
            onDismiss = { activeCameraMode = null }
        )
    }

    activePickerType?.let { pType ->
        InAppMediaPickerDialog(
            mediaType = pType,
            mediaRepository = mediaRepository,
            onPicked = { picked ->
                attachments.addAll(picked)
                activePickerType = null
            },
            onDismiss = { activePickerType = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderEditorScreen(
    existing: ReminderWithDetails?,
    initialTitle: String = "",
    initialDescription: String = "",
    initialDueAtMillis: Long? = null,
    initialPriority: Priority = Priority.MEDIUM,
    initialCategoryId: String? = null,
    initialAttachments: List<AttachmentEntity> = emptyList(),
    categories: List<CategoryEntity>,
    defaultSettings: NotificationSettingsEntity,
    mediaRepository: MediaRepository,
    onSave: (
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
        repeatMaxDurationMinutes: Int
    ) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val r = existing?.reminder

    var title by remember(existing) { mutableStateOf(r?.title ?: initialTitle) }
    var description by remember(existing) { mutableStateOf(r?.description ?: initialDescription) }
    var saveToInbox by remember(existing) { mutableStateOf(r?.status == ReminderStatus.INBOX) }

    val defaultDue = remember { System.currentTimeMillis() + 30 * 60_000L }
    var dueAtMillis by remember(existing) { mutableStateOf(r?.dueAtMillis ?: initialDueAtMillis ?: defaultDue) }
    var priority by remember(existing) { mutableStateOf(r?.priority ?: initialPriority) }
    var categoryId by remember(existing) { mutableStateOf(r?.categoryId ?: initialCategoryId ?: categories.firstOrNull()?.id) }
    var isPinned by remember(existing) { mutableStateOf(r?.isPinned ?: false) }
    var tagsInput by remember(existing) { mutableStateOf(existing?.tags?.joinToString(", ") { it.name }.orEmpty()) }

    val checklist = remember(existing) {
        mutableStateListOf<Pair<String, Boolean>>().apply {
            existing?.checklistItems?.sortedBy { it.sortOrder }?.forEach { add(it.text to it.isCompleted) }
        }
    }
    var newChecklistText by remember { mutableStateOf("") }

    val attachments = remember(existing) {
        mutableStateListOf<AttachmentEntity>().apply {
            if (existing != null) addAll(existing.attachments)
            else if (initialAttachments.isNotEmpty()) addAll(initialAttachments)
        }
    }

    var recurrenceType by remember(existing) { mutableStateOf(r?.recurrenceType ?: RecurrenceType.NONE) }
    var recurrenceInterval by remember(existing) { mutableIntStateOf(r?.recurrenceInterval ?: 1) }
    var recurrenceIntervalUnit by remember(existing) { mutableStateOf(r?.recurrenceIntervalUnit ?: "DAYS") }
    var recurrenceWeekdaysMask by remember(existing) { mutableIntStateOf(r?.recurrenceWeekdaysMask ?: 0) }
    var recurrenceTimesCsv by remember(existing) { mutableStateOf(r?.recurrenceTimesCsv ?: "09:00,18:00") }
    var recurrenceEndType by remember(existing) { mutableStateOf(r?.recurrenceEndType ?: RecurrenceEndType.FOREVER) }
    var recurrenceEndAtMillis by remember(existing) { mutableStateOf(r?.recurrenceEndAtMillis) }

    var repeatNotifyEnabled by remember(existing) {
        mutableStateOf(r?.repeatNotifyEnabled ?: defaultSettings.defaultRepeatEnabled)
    }
    var repeatIntervalMinutes by remember(existing) {
        mutableIntStateOf(r?.repeatIntervalMinutes ?: defaultSettings.defaultRepeatIntervalMinutes)
    }
    var customRepeatText by remember(existing) {
        mutableStateOf((r?.repeatIntervalMinutes ?: defaultSettings.defaultRepeatIntervalMinutes).toString())
    }
    var repeatMaxDurationMinutes by remember(existing) {
        mutableIntStateOf(r?.repeatMaxDurationMinutes ?: defaultSettings.defaultMaxDurationMinutes)
    }

    val recorder = remember { AudioRecorderManager(context) }
    val player = remember { AudioPlayerManager() }
    var isRecording by remember { mutableStateOf(false) }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var activeCameraMode by remember { mutableStateOf<InAppCameraMode?>(null) }
    var activePickerType by remember { mutableStateOf<AttachmentType?>(null) }

    DisposableEffect(Unit) {
        onDispose {
            recorder.stopAndRelease()
            player.stop()
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val f = mediaRepository.createAudioOutputFile()
            if (recorder.startRecording(f)) isRecording = true
            else Toast.makeText(context, "Unable to start audio recording.", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(context, "Allow Microphone permission in Settings to record audio.", Toast.LENGTH_LONG).show()
        }
    }
    var pendingCameraAction by remember { mutableStateOf<InAppCameraMode?>(null) }
    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        val mode = pendingCameraAction
        pendingCameraAction = null
        if (granted && mode != null) {
            activeCameraMode = mode
        } else {
            Toast.makeText(context, "Allow Camera permission in Settings to take photos/videos.", Toast.LENGTH_LONG).show()
        }
    }

    val dateTimeFmt = remember { SimpleDateFormat("EEE, MMM d yyyy • h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(if (existing == null) "Create Reminder" else "Edit Reminder", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    IconButton(onClick = { isPinned = !isPinned }) {
                        Icon(
                            Icons.Default.PushPin,
                            contentDescription = "Pin",
                            tint = if (isPinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = {
                        onSave(
                            r?.id,
                            title,
                            description,
                            if (saveToInbox) null else dueAtMillis,
                            saveToInbox,
                            priority,
                            categoryId,
                            isPinned,
                            tagsInput.split(",").map { it.trim() }.filter { it.isNotBlank() },
                            checklist.toList(),
                            attachments.toList(),
                            recurrenceType,
                            recurrenceInterval,
                            recurrenceIntervalUnit,
                            recurrenceWeekdaysMask,
                            recurrenceTimesCsv,
                            recurrenceEndType,
                            recurrenceEndAtMillis,
                            repeatNotifyEnabled,
                            repeatIntervalMinutes,
                            repeatMaxDurationMinutes
                        )
                    }) {
                        Text("SAVE", fontWeight = FontWeight.Bold)
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                label = { Text("Reminder Title") },
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description / Notes") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 2
            )

            // Schedule vs Inbox
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Save in Inbox (no date/time)", style = MaterialTheme.typography.bodyLarge)
                Switch(checked = saveToInbox, onCheckedChange = { saveToInbox = it })
            }

            if (!saveToInbox) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Date & Time", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(dateTimeFmt.format(Date(dueAtMillis)), style = MaterialTheme.typography.bodyLarge)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                val zdt = Instant.ofEpochMilli(dueAtMillis).atZone(ZoneId.systemDefault())
                                DatePickerDialog(
                                    context,
                                    { _, y, m, d ->
                                        val updated = ZonedDateTime.of(
                                            LocalDate.of(y, m + 1, d),
                                            zdt.toLocalTime(),
                                            ZoneId.systemDefault()
                                        )
                                        dueAtMillis = updated.toInstant().toEpochMilli()
                                    },
                                    zdt.year, zdt.monthValue - 1, zdt.dayOfMonth
                                ).show()
                            }) { Text("Pick Date") }

                            OutlinedButton(onClick = {
                                val zdt = Instant.ofEpochMilli(dueAtMillis).atZone(ZoneId.systemDefault())
                                TimePickerDialog(
                                    context,
                                    { _, h, min ->
                                        val updated = ZonedDateTime.of(
                                            zdt.toLocalDate(),
                                            LocalTime.of(h, min),
                                            ZoneId.systemDefault()
                                        )
                                        dueAtMillis = updated.toInstant().toEpochMilli()
                                    },
                                    zdt.hour, zdt.minute, false
                                ).show()
                            }) { Text("Pick Time") }
                        }
                    }
                }
            }

            // Priority
            Text("Priority & Alert Sound", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Priority.entries.forEach { p ->
                    val label = when (p) {
                        Priority.LOW -> "Low (Silent)"
                        Priority.MEDIUM -> "Medium (Tone)"
                        Priority.HIGH -> "High (Alarm)"
                    }
                    FilterChip(
                        selected = priority == p,
                        onClick = { priority = p },
                        label = { Text(label) }
                    )
                }
            }

            // Category
            Text("Category", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(categories, key = { it.id }) { cat ->
                    FilterChip(
                        selected = categoryId == cat.id,
                        onClick = { categoryId = cat.id },
                        label = { Text(cat.name) }
                    )
                }
            }

            OutlinedTextField(
                value = tagsInput,
                onValueChange = { tagsInput = it },
                label = { Text("Tags (comma separated)") },
                modifier = Modifier.fillMaxWidth()
            )

            // Checklist
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Checklist Subtasks", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    checklist.forEachIndexed { idx, pair ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = pair.second,
                                onCheckedChange = { checklist[idx] = pair.first to it }
                            )
                            Text(pair.first, modifier = Modifier.weight(1f))
                            IconButton(onClick = { checklist.removeAt(idx) }) {
                                Icon(Icons.Default.Close, contentDescription = "Remove")
                            }
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        OutlinedTextField(
                            value = newChecklistText,
                            onValueChange = { newChecklistText = it },
                            label = { Text("Add subtask") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        FilledTonalButton(onClick = {
                            if (newChecklistText.isNotBlank()) {
                                checklist.add(newChecklistText.trim() to false)
                                newChecklistText = ""
                            }
                        }) { Text("Add") }
                    }
                }
            }

            // Repeated Notifications Configuration
            if (!saveToInbox) {
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Repeated Alerts", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Switch(checked = repeatNotifyEnabled, onCheckedChange = { repeatNotifyEnabled = it })
                        }
                        if (repeatNotifyEnabled) {
                            Text(
                                "Notify repeatedly until you tap I SAW IT, DONE, or SNOOZE.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            val presets = listOf(1, 2, 5, 10, 15, 30, 60)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                presets.forEach { mins ->
                                    FilterChip(
                                        selected = repeatIntervalMinutes == mins,
                                        onClick = {
                                            repeatIntervalMinutes = mins
                                            customRepeatText = mins.toString()
                                        },
                                        label = { Text(if (mins == 60) "1 hr" else "${mins}m") }
                                    )
                                }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = customRepeatText,
                                    onValueChange = {
                                        customRepeatText = it
                                        it.toIntOrNull()?.takeIf { v -> v > 0 }?.let { v -> repeatIntervalMinutes = v }
                                    },
                                    label = { Text("Custom interval (min)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                OutlinedTextField(
                                    value = repeatMaxDurationMinutes.toString(),
                                    onValueChange = {
                                        it.toIntOrNull()?.takeIf { v -> v > 0 }?.let { v -> repeatMaxDurationMinutes = v }
                                    },
                                    label = { Text("Max duration (min)") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                            }
                        }
                    }
                }

                // Recurrence
                Card(shape = RoundedCornerShape(16.dp)) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Recurrence", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            RecurrenceType.entries.forEach { type ->
                                FilterChip(
                                    selected = recurrenceType == type,
                                    onClick = { recurrenceType = type },
                                    label = { Text(type.label) }
                                )
                            }
                        }
                        if (recurrenceType == RecurrenceType.SELECTED_WEEKDAYS) {
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                DayOfWeek.entries.forEach { day ->
                                    val selected = RecurrenceCalculator.isDaySelected(recurrenceWeekdaysMask, day)
                                    FilterChip(
                                        selected = selected,
                                        onClick = {
                                            recurrenceWeekdaysMask = RecurrenceCalculator.toggleDay(recurrenceWeekdaysMask, day)
                                        },
                                        label = { Text(day.name.take(3)) }
                                    )
                                }
                            }
                        }
                        if (recurrenceType == RecurrenceType.CUSTOM_INTERVAL) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = recurrenceInterval.toString(),
                                    onValueChange = { it.toIntOrNull()?.takeIf { v -> v > 0 }?.let { v -> recurrenceInterval = v } },
                                    label = { Text("Every N") },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listOf("HOURS", "DAYS", "WEEKS", "MONTHS").forEach { unit ->
                                        FilterChip(
                                            selected = recurrenceIntervalUnit == unit,
                                            onClick = { recurrenceIntervalUnit = unit },
                                            label = { Text(unit.lowercase()) }
                                        )
                                    }
                                }
                            }
                        }
                        if (recurrenceType == RecurrenceType.MULTIPLE_TIMES_PER_DAY) {
                            OutlinedTextField(
                                value = recurrenceTimesCsv,
                                onValueChange = { recurrenceTimesCsv = it },
                                label = { Text("Times (HH:mm comma separated, e.g. 09:00,14:00,20:00)") },
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        if (recurrenceType != RecurrenceType.NONE) {
                            Text("End condition", style = MaterialTheme.typography.labelLarge)
                            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                RecurrenceEndType.entries.forEach { endType ->
                                    FilterChip(
                                        selected = recurrenceEndType == endType,
                                        onClick = {
                                            recurrenceEndType = endType
                                            if (endType == RecurrenceEndType.UNTIL_DATE && recurrenceEndAtMillis == null) {
                                                recurrenceEndAtMillis = System.currentTimeMillis() + 30L * 86_400_000L
                                            }
                                        },
                                        label = { Text(endType.label) }
                                    )
                                }
                            }
                            if (recurrenceEndType == RecurrenceEndType.UNTIL_DATE) {
                                OutlinedButton(onClick = {
                                    val base = recurrenceEndAtMillis ?: System.currentTimeMillis()
                                    val zdt = Instant.ofEpochMilli(base).atZone(ZoneId.systemDefault())
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d ->
                                            recurrenceEndAtMillis = ZonedDateTime.of(
                                                LocalDate.of(y, m + 1, d),
                                                LocalTime.of(23, 59),
                                                ZoneId.systemDefault()
                                            ).toInstant().toEpochMilli()
                                        },
                                        zdt.year, zdt.monthValue - 1, zdt.dayOfMonth
                                    ).show()
                                }) {
                                    val endStr = recurrenceEndAtMillis?.let {
                                        SimpleDateFormat("MMM d, yyyy", Locale.getDefault()).format(Date(it))
                                    } ?: "Pick end date"
                                    Text("Until: $endStr")
                                }
                            }
                        }
                    }
                }
            }

            // Attachments section
            Text("Attachments (Audio / Photos / Videos)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    if (!isRecording) {
                        val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            val f = mediaRepository.createAudioOutputFile()
                            if (recorder.startRecording(f)) isRecording = true
                        } else micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    } else {
                        val f = recorder.stopRecording()
                        isRecording = false
                        if (f != null) {
                            attachments.add(
                                AttachmentEntity(
                                    id = UUID.randomUUID().toString(),
                                    reminderId = r?.id.orEmpty(),
                                    type = AttachmentType.AUDIO,
                                    filePath = f.absolutePath,
                                    displayName = "Audio ${attachments.size + 1}",
                                    mimeType = "audio/mp4",
                                    durationMillis = mediaRepository.readMediaDuration(f),
                                    sizeBytes = f.length()
                                )
                            )
                        }
                    }
                }) {
                    Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRecording) "Stop Audio" else "Record Voice")
                }
                OutlinedButton(onClick = {
                    if (PermissionHelper.hasCameraPermission(context)) {
                        activeCameraMode = InAppCameraMode.PHOTO
                    } else {
                        pendingCameraAction = InAppCameraMode.PHOTO
                        PermissionHelper.safeLaunch(context, "Allow Camera permission in Settings.") {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                }) { Text("Camera Photo") }
                OutlinedButton(onClick = { activePickerType = AttachmentType.PHOTO }) { Text("Gallery Photos") }
                OutlinedButton(onClick = {
                    if (PermissionHelper.hasCameraPermission(context)) {
                        activeCameraMode = InAppCameraMode.VIDEO
                    } else {
                        pendingCameraAction = InAppCameraMode.VIDEO
                        PermissionHelper.safeLaunch(context, "Allow Camera permission in Settings.") {
                            cameraPermLauncher.launch(Manifest.permission.CAMERA)
                        }
                    }
                }) { Text("Record Video") }
                OutlinedButton(onClick = { activePickerType = AttachmentType.VIDEO }) { Text("Gallery Video") }
            }

            if (attachments.isNotEmpty()) {
                AttachmentPreviewRow(
                    attachments = attachments,
                    mediaRepository = mediaRepository,
                    playingPath = playingPath,
                    onPlayToggle = { path ->
                        if (playingPath == path) {
                            player.pause(); playingPath = null
                        } else if (player.play(path) { playingPath = null }) {
                            playingPath = path
                        }
                    },
                    onRemove = { attachments.remove(it) }
                )
            }
            Spacer(modifier = Modifier.height(32.dp))
        }
    }

    activeCameraMode?.let { mode ->
        InAppCameraDialog(
            initialMode = mode,
            mediaRepository = mediaRepository,
            onCaptured = { att ->
                attachments.add(att)
                activeCameraMode = null
            },
            onDismiss = { activeCameraMode = null }
        )
    }

    activePickerType?.let { pType ->
        InAppMediaPickerDialog(
            mediaType = pType,
            mediaRepository = mediaRepository,
            onPicked = { picked ->
                attachments.addAll(picked)
                activePickerType = null
            },
            onDismiss = { activePickerType = null }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ReminderDetailsScreen(
    details: ReminderWithDetails?,
    mediaRepository: MediaRepository,
    onBack: () -> Unit,
    onEdit: (String) -> Unit,
    onComplete: (String) -> Unit,
    onAcknowledge: (String) -> Unit,
    onSnooze: (String, SmartSnoozeOption, Long?) -> Unit,
    onToggleChecklist: (String, Boolean) -> Unit,
    onTogglePin: (String) -> Unit,
    onDuplicate: (String) -> Unit,
    onArchive: (String) -> Unit,
    onDelete: (String) -> Unit
) {
    val context = LocalContext.current
    val player = remember { AudioPlayerManager() }
    var playingPath by remember { mutableStateOf<String?>(null) }
    var showSnoozeSheet by remember { mutableStateOf(false) }
    var previewPhotoPath by remember { mutableStateOf<String?>(null) }
    var previewVideoPath by remember { mutableStateOf<String?>(null) }

    DisposableEffect(Unit) {
        onDispose { player.stop() }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reminder Details", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (details != null) {
                        IconButton(onClick = { onTogglePin(details.reminder.id) }) {
                            Icon(
                                Icons.Default.PushPin,
                                contentDescription = "Pin",
                                tint = if (details.reminder.isPinned) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(onClick = { onEdit(details.reminder.id) }) {
                            Icon(Icons.Default.Edit, contentDescription = "Edit")
                        }
                    }
                }
            )
        }
    ) { padding ->
        if (details == null) {
            Box(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentAlignment = Alignment.Center
            ) {
                Text("Reminder not found.")
            }
            return@Scaffold
        }

        val r = details.reminder
        val fmt = remember { SimpleDateFormat("EEE, MMM d yyyy • h:mm a", Locale.getDefault()) }

        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(r.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                if (r.description.isNotBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(r.description, style = MaterialTheme.typography.bodyLarge)
                }
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    AssistChip(onClick = {}, label = { Text("Priority: ${r.priority.label}") })
                    AssistChip(
                        onClick = {},
                        label = { Text(r.dueAtMillis?.let { fmt.format(Date(it)) } ?: "Inbox (Unscheduled)") }
                    )
                    details.category?.let {
                        AssistChip(onClick = {}, label = { Text(it.name) })
                    }
                    if (r.recurrenceType != RecurrenceType.NONE) {
                        AssistChip(onClick = {}, label = { Text(RecurrenceCalculator.describeRecurrence(r)) })
                    }
                    if (r.repeatNotifyEnabled) {
                        AssistChip(onClick = {}, label = { Text("Repeats every ${r.repeatIntervalMinutes}m") })
                    }
                }
                if (details.tags.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(8.dp))
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        details.tags.forEach { tag ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.secondaryContainer) {
                                Text(
                                    "#${tag.name}",
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (details.checklistItems.isNotEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(16.dp)) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Checklist", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            details.checklistItems.sortedBy { it.sortOrder }.forEach { ch ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth().clickable {
                                        onToggleChecklist(ch.id, !ch.isCompleted)
                                    }
                                ) {
                                    Checkbox(
                                        checked = ch.isCompleted,
                                        onCheckedChange = { onToggleChecklist(ch.id, it) }
                                    )
                                    Text(ch.text)
                                }
                            }
                        }
                    }
                }
            }

            if (details.attachments.isNotEmpty()) {
                item {
                    Text("Attachments", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    AttachmentPreviewRow(
                        attachments = details.attachments,
                        mediaRepository = mediaRepository,
                        playingPath = playingPath,
                        onPlayToggle = { path ->
                            if (playingPath == path) {
                                player.pause(); playingPath = null
                            } else if (player.play(path) { playingPath = null }) {
                                playingPath = path
                            }
                        },
                        onInspect = { att ->
                            when (att.type) {
                                AttachmentType.PHOTO -> previewPhotoPath = att.filePath
                                AttachmentType.VIDEO -> previewVideoPath = att.filePath
                                AttachmentType.AUDIO -> {
                                    if (playingPath == att.filePath) {
                                        player.pause(); playingPath = null
                                    } else if (player.play(att.filePath) { playingPath = null }) {
                                        playingPath = att.filePath
                                    }
                                }
                            }
                        },
                        onRemove = null
                    )
                }
            }

            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = { onComplete(r.id) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Check, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("DONE")
                        }
                        FilledTonalButton(onClick = { onAcknowledge(r.id) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.NotificationsOff, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("I SAW IT")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { showSnoozeSheet = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Snooze, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Snooze")
                        }
                        OutlinedButton(onClick = { onDuplicate(r.id) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.ContentCopy, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Duplicate")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { onArchive(r.id); onBack() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Archive")
                        }
                        OutlinedButton(onClick = { onDelete(r.id); onBack() }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Delete")
                        }
                    }
                }
            }
        }
    }

    if (showSnoozeSheet && details != null) {
        ModalBottomSheet(onDismissRequest = { showSnoozeSheet = false }) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Smart Snooze", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SmartSnoozeOption.entries.forEach { option ->
                        FilledTonalButton(onClick = {
                            if (option == SmartSnoozeOption.CUSTOM) {
                                val now = ZonedDateTime.now()
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        var target = ZonedDateTime.of(now.toLocalDate(), LocalTime.of(h, m), ZoneId.systemDefault())
                                        if (!target.isAfter(now)) target = target.plusDays(1)
                                        onSnooze(details.reminder.id, SmartSnoozeOption.CUSTOM, target.toInstant().toEpochMilli())
                                        showSnoozeSheet = false
                                    },
                                    now.hour, now.minute, false
                                ).show()
                            } else {
                                onSnooze(details.reminder.id, option, null)
                                showSnoozeSheet = false
                            }
                        }) {
                            Text(option.label)
                        }
                    }
                }
                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }

    previewPhotoPath?.let { path ->
        Dialog(onDismissRequest = { previewPhotoPath = null }) {
            Surface(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    LocalBitmapThumbnail(
                        path = path,
                        mediaRepository = mediaRepository,
                        contentDescription = "Photo preview",
                        maxSizePx = 1080,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(380.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                    TextButton(
                        onClick = { previewPhotoPath = null },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Close") }
                }
            }
        }
    }

    previewVideoPath?.let { path ->
        Dialog(onDismissRequest = { previewVideoPath = null }) {
            Surface(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(12.dp)) {
                    val fileExists = remember(path) { File(path).exists() }
                    if (!fileExists) {
                        Text(
                            "Video file is unavailable.",
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                VideoView(ctx).apply {
                                    setOnErrorListener { _, _, _ ->
                                        Toast.makeText(ctx, "Unable to play this video format.", Toast.LENGTH_SHORT).show()
                                        true
                                    }
                                    runCatching {
                                        setVideoPath(path)
                                        val mc = MediaController(ctx)
                                        mc.setAnchorView(this)
                                        setMediaController(mc)
                                        start()
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(340.dp)
                        )
                    }
                    TextButton(
                        onClick = { previewVideoPath = null },
                        modifier = Modifier.align(Alignment.End)
                    ) { Text("Close") }
                }
            }
        }
    }
}

@Composable
private fun AttachmentPreviewRow(
    attachments: List<AttachmentEntity>,
    mediaRepository: MediaRepository,
    playingPath: String?,
    onPlayToggle: (String) -> Unit,
    onInspect: ((AttachmentEntity) -> Unit)? = null,
    onRemove: ((AttachmentEntity) -> Unit)?
) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        items(attachments, key = { it.id }) { att ->
            Card(
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .width(136.dp)
                    .clickable {
                        if (onInspect != null) {
                            onInspect(att)
                        } else if (att.type == AttachmentType.AUDIO) {
                            onPlayToggle(att.filePath)
                        }
                    }
            ) {
                Box(modifier = Modifier.padding(8.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        when (att.type) {
                            AttachmentType.PHOTO -> {
                                LocalBitmapThumbnail(
                                    path = att.thumbnailPath ?: att.filePath,
                                    mediaRepository = mediaRepository,
                                    contentDescription = att.displayName,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                )
                            }
                            AttachmentType.VIDEO -> {
                                Box(contentAlignment = Alignment.Center) {
                                    LocalBitmapThumbnail(
                                        path = att.thumbnailPath ?: att.filePath,
                                        mediaRepository = mediaRepository,
                                        contentDescription = att.displayName,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(86.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                    Surface(shape = CircleShape, color = Color.Black.copy(alpha = 0.6f)) {
                                        Icon(
                                            Icons.Default.PlayArrow,
                                            contentDescription = "Play Video",
                                            tint = Color.White,
                                            modifier = Modifier.padding(6.dp)
                                        )
                                    }
                                }
                            }
                            AttachmentType.AUDIO -> {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(86.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(MaterialTheme.colorScheme.primaryContainer)
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center
                                ) {
                                    IconButton(onClick = { onPlayToggle(att.filePath) }) {
                                        Icon(
                                            if (playingPath == att.filePath) Icons.Default.Pause else Icons.Default.AudioFile,
                                            contentDescription = "Play audio"
                                        )
                                    }
                                    Text(formatDuration(att.durationMillis), style = MaterialTheme.typography.labelMedium)
                                }
                            }
                        }
                        Text(
                            att.displayName,
                            style = MaterialTheme.typography.labelSmall,
                            maxLines = 1
                        )
                    }
                    if (onRemove != null) {
                        IconButton(
                            onClick = { onRemove(att) },
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(24.dp)
                                .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Remove", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }
            }
        }
    }
}
