package com.vaibhavseth.doit.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.vaibhavseth.doit.data.local.entity.TimerSessionEntity
import com.vaibhavseth.doit.data.local.entity.TimerState
import com.vaibhavseth.doit.data.local.entity.VoiceNoteEntity
import com.vaibhavseth.doit.media.AudioPlayerManager
import com.vaibhavseth.doit.media.AudioRecorderManager
import com.vaibhavseth.doit.media.MediaRepository
import com.vaibhavseth.doit.media.OfflineSpeechHelper
import com.vaibhavseth.doit.security.PermissionHelper
import com.vaibhavseth.doit.ui.components.EmptyStateView
import com.vaibhavseth.doit.ui.components.formatDuration
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceNotesScreen(
    voiceNotes: List<VoiceNoteEntity>,
    mediaRepository: MediaRepository,
    onBack: () -> Unit,
    onSaveNote: (title: String, filePath: String, durationMillis: Long, transcript: String) -> Unit,
    onRenameNote: (id: String, newTitle: String) -> Unit,
    onDeleteNote: (VoiceNoteEntity) -> Unit,
    onConvertToReminder: (String) -> Unit
) {
    val context = LocalContext.current
    val recorder = remember { AudioRecorderManager(context) }
    val player = remember { AudioPlayerManager() }
    val speechHelper = remember { OfflineSpeechHelper(context) }

    var isRecording by remember { mutableStateOf(false) }
    var isPaused by remember { mutableStateOf(false) }
    var elapsedMs by remember { mutableLongStateOf(0L) }
    var transcript by remember { mutableStateOf("") }
    var playingId by remember { mutableStateOf<String?>(null) }
    var renamingNote by remember { mutableStateOf<VoiceNoteEntity?>(null) }
    var renameText by remember { mutableStateOf("") }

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
            elapsedMs += 250L
        }
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            val out = mediaRepository.createAudioOutputFile()
            if (recorder.startRecording(out)) {
                elapsedMs = 0L
                transcript = ""
                isRecording = true
                isPaused = false
            } else {
                Toast.makeText(context, "Unable to start microphone recorder.", Toast.LENGTH_SHORT).show()
            }
        } else {
            Toast.makeText(context, "Allow Microphone permission in Settings to record voice notes.", Toast.LENGTH_LONG).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Voice Notes Library", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Independent Offline Recorder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        text = if (isRecording) "Recording: ${formatDuration(elapsedMs)}" else "Record anytime, replay locally, and convert to reminders later.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (transcript.isNotBlank()) {
                        Text("Offline transcript: $transcript", style = MaterialTheme.typography.bodySmall)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!isRecording) {
                            Button(onClick = {
                                    val granted = PermissionHelper.hasMicrophonePermission(context)
                                    if (granted) {
                                        val out = mediaRepository.createAudioOutputFile()
                                        if (recorder.startRecording(out)) {
                                            elapsedMs = 0L; transcript = ""; isRecording = true; isPaused = false
                                        } else {
                                            Toast.makeText(context, "Unable to start microphone recorder.", Toast.LENGTH_SHORT).show()
                                        }
                                    } else {
                                        PermissionHelper.safeLaunch(context, "Unable to request Microphone permission.") {
                                            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                            }) {
                                Icon(Icons.Default.Mic, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Start Recording")
                            }
                            if (speechHelper.isOfflineRecognitionSupported()) {
                                OutlinedButton(onClick = {
                                    speechHelper.startOfflineListening(
                                        onPartialOrFinal = { transcript = it },
                                        onError = { Toast.makeText(context, it, Toast.LENGTH_SHORT).show() }
                                    )
                                }) { Text("Offline Speech-to-Text") }
                            }
                        } else {
                            FilledTonalButton(onClick = {
                                if (isPaused) { if (recorder.resumeRecording()) isPaused = false }
                                else { if (recorder.pauseRecording()) isPaused = true }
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
                                    val dur = mediaRepository.readMediaDuration(file).takeIf { it > 0 } ?: elapsedMs
                                    val stamp = SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date())
                                    onSaveNote("Voice Note • $stamp", file.absolutePath, dur, transcript)
                                }
                            }) {
                                Icon(Icons.Default.Stop, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Save")
                            }
                        }
                    }
                }
            }

            if (voiceNotes.isEmpty()) {
                EmptyStateView("No voice notes yet", "Tap Start Recording to save an offline audio memo.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(voiceNotes, key = { it.id }) { note ->
                        Card(shape = RoundedCornerShape(16.dp)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = {
                                        if (playingId == note.id) {
                                            player.pause(); playingId = null
                                        } else if (player.play(note.filePath) { playingId = null }) {
                                            playingId = note.id
                                        }
                                    }) {
                                        Icon(
                                            if (playingId == note.id) Icons.Default.Pause else Icons.Default.PlayArrow,
                                            contentDescription = "Play"
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(note.title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                        Text(
                                            formatDuration(note.durationMillis),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = {
                                        renamingNote = note
                                        renameText = note.title
                                    }) { Icon(Icons.Default.Edit, contentDescription = "Rename") }
                                    IconButton(onClick = {
                                        if (playingId == note.id) { player.stop(); playingId = null }
                                        onDeleteNote(note)
                                    }) { Icon(Icons.Default.Delete, contentDescription = "Delete") }
                                }
                                if (note.transcript.isNotBlank()) {
                                    Text(note.transcript, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(start = 12.dp, bottom = 6.dp))
                                }
                                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                    FilledTonalButton(onClick = { onConvertToReminder(note.id) }) {
                                        Icon(Icons.Default.AddTask, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Convert to Reminder")
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    renamingNote?.let { target ->
        AlertDialog(
            onDismissRequest = { renamingNote = null },
            title = { Text("Rename Voice Note") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true
                )
            },
            confirmButton = {
                Button(onClick = {
                    onRenameNote(target.id, renameText)
                    renamingNote = null
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { renamingNote = null }) { Text("Cancel") }
            }
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun TimerScreen(
    sessions: List<TimerSessionEntity>,
    onBack: () -> Unit,
    onStartTimer: (label: String, durationMillis: Long, repeat: Boolean, repeatIntervalMinutes: Int) -> Unit,
    onPauseTimer: (String) -> Unit,
    onResumeTimer: (String) -> Unit,
    onResetTimer: (String) -> Unit,
    onDismissCompleted: (String) -> Unit,
    onDeleteTimer: (String) -> Unit
) {
    val active = sessions.firstOrNull { it.state != TimerState.IDLE } ?: sessions.firstOrNull()
    var nowMillis by remember { mutableLongStateOf(System.currentTimeMillis()) }

    LaunchedEffect(active?.state, active?.endAtMillis) {
        while (active?.state == TimerState.RUNNING) {
            nowMillis = System.currentTimeMillis()
            delay(200L)
        }
    }

    var label by remember { mutableStateOf("Focus Timer") }
    var customMinutes by remember { mutableStateOf("10") }
    var customSeconds by remember { mutableStateOf("0") }
    var repeatOnComplete by remember { mutableStateOf(true) }
    var repeatIntervalMins by remember { mutableIntStateOf(1) }

    val presets = listOf(1, 3, 5, 10, 15, 25, 45, 60)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Countdown Timer", fontWeight = FontWeight.Bold) },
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
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            if (active != null) {
                val remaining = when (active.state) {
                    TimerState.RUNNING -> ((active.endAtMillis ?: nowMillis) - nowMillis).coerceAtLeast(0L)
                    TimerState.COMPLETED -> 0L
                    else -> active.remainingMillis
                }
                val progress = if (active.durationMillis > 0) {
                    (remaining.toFloat() / active.durationMillis.toFloat()).coerceIn(0f, 1f)
                } else 0f

                val ringColor = MaterialTheme.colorScheme.secondary
                val trackColor = MaterialTheme.colorScheme.surfaceVariant

                Box(
                    modifier = Modifier.size(210.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = ringColor,
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            style = Stroke(width = 16.dp.toPx(), cap = StrokeCap.Round)
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = formatDuration(remaining),
                            style = MaterialTheme.typography.headlineLarge,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = active.label,
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    when (active.state) {
                        TimerState.RUNNING -> {
                            Button(onClick = { onPauseTimer(active.id) }) {
                                Icon(Icons.Default.Pause, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Pause")
                            }
                        }
                        TimerState.PAUSED -> {
                            Button(onClick = { onResumeTimer(active.id) }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Resume")
                            }
                        }
                        TimerState.COMPLETED -> {
                            Button(onClick = { onDismissCompleted(active.id) }) {
                                Text("Dismiss Alert")
                            }
                        }
                        TimerState.IDLE -> {
                            Button(onClick = {
                                onStartTimer(active.label, active.durationMillis, active.repeatAlertOnComplete, active.repeatIntervalMinutes)
                            }) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Start")
                            }
                        }
                    }
                    OutlinedButton(onClick = { onResetTimer(active.id) }) {
                        Icon(Icons.Default.Refresh, contentDescription = null)
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Reset")
                    }
                }
            }

            Card(shape = RoundedCornerShape(18.dp), modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        presets.forEach { min ->
                            FilledTonalButton(onClick = {
                                onStartTimer(
                                    label.ifBlank { "${min}m Timer" },
                                    min * 60_000L,
                                    repeatOnComplete,
                                    repeatIntervalMins
                                )
                            }) {
                                Text("${min}m")
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Custom Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    OutlinedTextField(
                        value = label,
                        onValueChange = { label = it },
                        label = { Text("Label") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = customMinutes,
                            onValueChange = { customMinutes = it },
                            label = { Text("Minutes") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = customSeconds,
                            onValueChange = { customSeconds = it },
                            label = { Text("Seconds") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Repeat completion alert every 1m", style = MaterialTheme.typography.bodyMedium)
                        Switch(checked = repeatOnComplete, onCheckedChange = { repeatOnComplete = it })
                    }
                    Button(
                        onClick = {
                            val m = customMinutes.toLongOrNull() ?: 0L
                            val s = customSeconds.toLongOrNull() ?: 0L
                            val totalMs = (m * 60L + s) * 1000L
                            if (totalMs >= 1000L) {
                                onStartTimer(label, totalMs, repeatOnComplete, repeatIntervalMins)
                            }
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Start Custom Timer")
                    }
                }
            }

            if (sessions.isNotEmpty()) {
                Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Timers", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    sessions.take(5).forEach { s ->
                        Card(shape = RoundedCornerShape(12.dp), modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.label, fontWeight = FontWeight.SemiBold)
                                    Text("${formatDuration(s.durationMillis)} • ${s.state.name}", style = MaterialTheme.typography.bodySmall)
                                }
                                IconButton(onClick = { onDeleteTimer(s.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete timer")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
