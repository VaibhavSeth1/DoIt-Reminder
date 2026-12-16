package com.vaibhavseth.doit.ui.screens

import android.Manifest
import android.app.TimePickerDialog
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Backup
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.vaibhavseth.doit.BuildConfig
import com.vaibhavseth.doit.alarm.AlarmScheduler
import com.vaibhavseth.doit.alarm.NotificationHelper
import com.vaibhavseth.doit.backup.BackupResult
import com.vaibhavseth.doit.data.local.UserAppPreferences
import com.vaibhavseth.doit.data.local.entity.NotificationSettingsEntity
import com.vaibhavseth.doit.security.BiometricLockHelper
import com.vaibhavseth.doit.security.PermissionHelper
import com.vaibhavseth.doit.ui.AppIconManager
import com.vaibhavseth.doit.ui.AppIconOption
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    settings: NotificationSettingsEntity,
    appPreferences: UserAppPreferences,
    onUpdateSettings: (NotificationSettingsEntity) -> Unit,
    onUpdateThemeMode: (String) -> Unit,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    fun formatMinutes(totalMins: Int): String {
        val h24 = (totalMins / 60) % 24
        val m = totalMins % 60
        val amPm = if (h24 >= 12) "PM" else "AM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(h12, m, amPm)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Settings", fontWeight = FontWeight.Bold) },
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
            // Theme
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark").forEach { (k, label) ->
                            FilterChip(
                                selected = appPreferences.themeMode == k,
                                onClick = { onUpdateThemeMode(k) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }

            // Switchable App Launcher Icon (3 distinct DoIt styles)
            var activeIcon by remember { mutableStateOf(AppIconManager.getActiveIcon(context)) }
            LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
                activeIcon = AppIconManager.getActiveIcon(context)
            }
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("DoIt App Icon", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Pick how DoIt appears on your home screen. Switches directly without saving extra files.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        AppIconOption.entries.forEach { option ->
                            val isSelected = activeIcon == option
                            Card(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        if (activeIcon != option) {
                                            val ok = AppIconManager.applyIcon(context, option)
                                            if (ok) {
                                                activeIcon = option
                                                Toast.makeText(
                                                    context,
                                                    "DoIt icon changed to ${option.title}. Launcher may take a moment to update.",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                        }
                                    },
                                shape = RoundedCornerShape(14.dp),
                                border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null,
                                colors = CardDefaults.cardColors(
                                    containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                                )
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(48.dp)
                                            .clip(RoundedCornerShape(13.dp))
                                            .background(Color(option.bgHex)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        when (option) {
                                            AppIconOption.CLASSIC -> Icon(
                                                Icons.Default.Check,
                                                contentDescription = option.title,
                                                tint = Color(option.accentHex),
                                                modifier = Modifier.size(26.dp)
                                            )
                                            AppIconOption.BELL -> Icon(
                                                Icons.Default.Alarm,
                                                contentDescription = option.title,
                                                tint = Color(option.accentHex),
                                                modifier = Modifier.size(26.dp)
                                            )
                                            AppIconOption.MONO -> Text(
                                                "D",
                                                color = Color(option.accentHex),
                                                style = MaterialTheme.typography.titleLarge,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                    }
                                    Text(
                                        option.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                    Text(
                                        if (isSelected) "Active" else "Tap to use",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Repeated notification defaults
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Repeated Notification Defaults", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Enable repeated alerts by default")
                        Switch(
                            checked = settings.defaultRepeatEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(defaultRepeatEnabled = it)) }
                        )
                    }
                    Text("Default Repeat Interval", style = MaterialTheme.typography.labelLarge)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(1, 2, 5, 10, 15, 30, 60).forEach { mins ->
                            FilterChip(
                                selected = settings.defaultRepeatIntervalMinutes == mins,
                                onClick = { onUpdateSettings(settings.copy(defaultRepeatIntervalMinutes = mins)) },
                                label = { Text(if (mins == 60) "1h" else "${mins}m") }
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Full-screen alert when Android allows")
                        Switch(
                            checked = settings.useFullScreenWhenAllowed,
                            onCheckedChange = { onUpdateSettings(settings.copy(useFullScreenWhenAllowed = it)) }
                        )
                    }
                }
            }

            // Quiet Hours
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Quiet Hours", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Switch(
                            checked = settings.quietHoursEnabled,
                            onCheckedChange = { onUpdateSettings(settings.copy(quietHoursEnabled = it)) }
                        )
                    }
                    if (settings.quietHoursEnabled) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onUpdateSettings(settings.copy(quietStartMinutes = h * 60 + m)) },
                                    settings.quietStartMinutes / 60,
                                    settings.quietStartMinutes % 60,
                                    false
                                ).show()
                            }) { Text("Start: ${formatMinutes(settings.quietStartMinutes)}") }

                            OutlinedButton(onClick = {
                                TimePickerDialog(
                                    context,
                                    { _, h, m -> onUpdateSettings(settings.copy(quietEndMinutes = h * 60 + m)) },
                                    settings.quietEndMinutes / 60,
                                    settings.quietEndMinutes % 60,
                                    false
                                ).show()
                            }) { Text("End: ${formatMinutes(settings.quietEndMinutes)}") }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Allow High Priority during Quiet Hours")
                        Switch(
                            checked = settings.allowHighPriorityInQuietHours,
                            onCheckedChange = { onUpdateSettings(settings.copy(allowHighPriorityInQuietHours = it)) }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Respect Android Do Not Disturb")
                        Switch(
                            checked = settings.respectDnd,
                            onCheckedChange = { onUpdateSettings(settings.copy(respectDnd = it)) }
                        )
                    }
                }
            }

            // Navigation tiles
            SettingsNavRow(Icons.Default.Widgets, "Widget Studio", "Mini, Medium & Custom cute aesthetic widgets") {
                onNavigate("widget_studio")
            }
            SettingsNavRow(Icons.Default.Security, "Privacy & Security", "Biometric lock, lock-screen hiding, permissions") {
                onNavigate("privacy_security")
            }
            SettingsNavRow(Icons.Default.Backup, "Backup & Restore", "Local ZIP export/restore with SHA-256 verification") {
                onNavigate("backup_restore")
            }

            // Dedicated About Section Card inside Settings
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
                modifier = Modifier.fillMaxWidth().clickable { onNavigate("about") }
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.onPrimaryContainer)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            "About DoIt",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                    Text(
                        "DoIt Reminder — Time is now.\nCrafted by Vaibhav Seth",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "Instagram: @_zenron_ • GitHub • LinkedIn • Email",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        "v${BuildConfig.VERSION_NAME} (Build ${BuildConfig.VERSION_CODE}) — Tap to open About & social links",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }
    }
}

@Composable
private fun SettingsNavRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PrivacySecurityScreen(
    biometricEnabled: Boolean,
    settings: NotificationSettingsEntity,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateSettings: (NotificationSettingsEntity) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val notifHelper = remember { NotificationHelper(context) }
    val alarmScheduler = remember { AlarmScheduler(context) }
    val pm = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }

    var hasNotifPerm by remember { mutableStateOf(notifHelper.hasPostNotificationPermission()) }
    var hasExactAlarm by remember { mutableStateOf(alarmScheduler.canScheduleExactAlarms()) }
    var canFullScreenAlert by remember { mutableStateOf(notifHelper.canUseFullScreenIntent()) }
    var hasMicPerm by remember { mutableStateOf(PermissionHelper.hasMicrophonePermission(context)) }
    var hasCameraPerm by remember { mutableStateOf(PermissionHelper.hasCameraPermission(context)) }
    var hasMediaPerm by remember { mutableStateOf(PermissionHelper.hasPhotosAndVideosPermission(context)) }
    var hasAudioFilesPerm by remember { mutableStateOf(PermissionHelper.hasAudioFilesPermission(context)) }
    var isBatteryUnrestricted by remember { mutableStateOf(pm.isIgnoringBatteryOptimizations(context.packageName)) }

    fun refreshPermissionStates() {
        hasNotifPerm = notifHelper.hasPostNotificationPermission()
        hasExactAlarm = alarmScheduler.canScheduleExactAlarms()
        canFullScreenAlert = notifHelper.canUseFullScreenIntent()
        hasMicPerm = PermissionHelper.hasMicrophonePermission(context)
        hasCameraPerm = PermissionHelper.hasCameraPermission(context)
        hasMediaPerm = PermissionHelper.hasPhotosAndVideosPermission(context)
        hasAudioFilesPerm = PermissionHelper.hasAudioFilesPermission(context)
        isBatteryUnrestricted = runCatching { pm.isIgnoringBatteryOptimizations(context.packageName) }.getOrDefault(false)
    }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        refreshPermissionStates()
    }

    val notifPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionStates()
        if (!granted) PermissionHelper.openNotificationSettings(context)
    }

    val micPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionStates()
        if (!granted) PermissionHelper.openAppSettings(context)
    }

    val cameraPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshPermissionStates()
        if (!granted) PermissionHelper.openAppSettings(context)
    }

    val mediaPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshPermissionStates()
        if (!PermissionHelper.hasPhotosAndVideosPermission(context)) {
            PermissionHelper.openAppSettings(context)
        }
    }

    val audioPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        refreshPermissionStates()
        if (!PermissionHelper.hasAudioFilesPermission(context)) {
            PermissionHelper.openAppSettings(context)
        }
    }

    val biometricSupported = remember { BiometricLockHelper.canAuthenticate(context) }

    val hasInternetPermission = remember {
        context.packageManager.checkPermission(Manifest.permission.INTERNET, context.packageName) == PackageManager.PERMISSION_GRANTED
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Privacy & Security", fontWeight = FontWeight.Bold) },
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
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Row(modifier = Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.VerifiedUser, contentDescription = null)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column {
                        Text(
                            if (!hasInternetPermission) "100% Offline Verified" else "Network Permission Check",
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            if (!hasInternetPermission)
                                "INTERNET permission is NOT declared. Zero cloud sync, analytics, or remote servers."
                            else
                                "Unexpected network permission detected.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Biometric App Lock", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                if (biometricSupported) "Require fingerprint, face, or device PIN when opening DoIt."
                                else "Set up a screen lock on your device to enable biometric lock.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = biometricEnabled,
                            enabled = biometricSupported || biometricEnabled,
                            onCheckedChange = onToggleBiometric
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hide Lock-Screen Notification Content", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Text(
                                "Displays a generic \"You have an active reminder\" message while locked.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.hideLockScreenContent,
                            onCheckedChange = { onUpdateSettings(settings.copy(hideLockScreenContent = it)) }
                        )
                    }
                }
            }

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("App Permissions", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

                    PermissionRow(
                        title = "Notifications",
                        status = if (hasNotifPerm) "Granted" else "Needed for reminder & timer alerts",
                        granted = hasNotifPerm,
                        actionLabel = "Grant",
                        onAction = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                PermissionHelper.safeLaunch(context, "Opening Notification Settings") {
                                    notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                PermissionHelper.openNotificationSettings(context)
                            }
                        }
                    )

                    PermissionRow(
                        title = "Exact Alarms",
                        status = if (hasExactAlarm) "Granted" else "Inexact fallback active",
                        granted = hasExactAlarm,
                        actionLabel = "Allow",
                        onAction = { PermissionHelper.openExactAlarmSettings(context) }
                    )

                    PermissionRow(
                        title = "Lock-Screen Full-Screen Alerts",
                        status = if (canFullScreenAlert) "Allowed for High Priority lock-screen alarms" else "Allow so High Priority reminders ring & wake the lock screen",
                        granted = canFullScreenAlert,
                        actionLabel = "Allow",
                        onAction = { PermissionHelper.openFullScreenIntentSettings(context) }
                    )

                    PermissionRow(
                        title = "Camera",
                        status = if (hasCameraPerm) "Granted" else "For taking photo & video reminders",
                        granted = hasCameraPerm,
                        actionLabel = "Allow",
                        onAction = {
                            PermissionHelper.safeLaunch(context, "Opening App Settings") {
                                cameraPermLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )

                    PermissionRow(
                        title = "Microphone",
                        status = if (hasMicPerm) "Granted" else "For recording voice notes & audio reminders",
                        granted = hasMicPerm,
                        actionLabel = "Allow",
                        onAction = {
                            PermissionHelper.safeLaunch(context, "Opening App Settings") {
                                micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                            }
                        }
                    )

                    PermissionRow(
                        title = "Photos & Videos",
                        status = if (hasMediaPerm) "Granted" else "Optional: system Photo Picker also works without it",
                        granted = hasMediaPerm,
                        actionLabel = "Allow",
                        onAction = {
                            PermissionHelper.safeLaunch(context, "Opening App Settings") {
                                mediaPermLauncher.launch(PermissionHelper.visualMediaPermissions())
                            }
                        }
                    )

                    PermissionRow(
                        title = "Music & Audio Files",
                        status = if (hasAudioFilesPerm) "Granted" else "For importing audio files",
                        granted = hasAudioFilesPerm,
                        actionLabel = "Allow",
                        onAction = {
                            PermissionHelper.safeLaunch(context, "Opening App Settings") {
                                audioPermLauncher.launch(PermissionHelper.audioFilePermissions())
                            }
                        }
                    )

                    PermissionRow(
                        title = "Battery Optimization",
                        status = if (isBatteryUnrestricted) "Unrestricted" else "Restricted (may delay alarms on some phones)",
                        granted = isBatteryUnrestricted,
                        actionLabel = "Settings",
                        onAction = { PermissionHelper.openBatteryOptimizationSettings(context) }
                    )

                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedButton(
                        onClick = { PermissionHelper.openAppSettings(context) },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Open System App Permissions")
                    }
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    status: String,
    granted: Boolean,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontWeight = FontWeight.SemiBold)
            Text(status, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!granted) {
            FilledTonalButton(onClick = onAction) { Text(actionLabel) }
        } else {
            Text("OK", color = MaterialTheme.colorScheme.tertiary, fontWeight = FontWeight.Bold)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BackupRestoreScreen(
    inProgress: Boolean,
    lastResult: BackupResult?,
    remindersCount: Int,
    localBackups: List<File>,
    onCreateLocalBackup: () -> Unit,
    onRestoreLocalBackup: (File) -> Unit,
    onDeleteLocalBackup: (File) -> Unit,
    onExportToUri: (Uri) -> Unit,
    onRestoreFromUri: (Uri) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/zip")
    ) { uri ->
        if (uri != null) onExportToUri(uri)
    }

    val fallbackRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) onRestoreFromUri(uri)
    }

    val restoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onRestoreFromUri(uri)
    }

    val dateFmt = remember { SimpleDateFormat("MMM d, yyyy • h:mm a", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Backup & Restore", fontWeight = FontWeight.Bold) },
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
            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Local Offline ZIP Archive", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text(
                        "Exports all $remindersCount reminders, categories, checklists, voice notes, photos, videos, timers, and settings into a verified SHA-256 ZIP file. Never uploaded anywhere.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(modifier = Modifier.height(6.dp))

                    Button(
                        onClick = onCreateLocalBackup,
                        enabled = !inProgress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Save, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Create Instant In-App Backup (No File Picker Needed)")
                    }

                    FilledTonalButton(
                        onClick = {
                            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.getDefault()).format(Date())
                            PermissionHelper.safeLaunch(
                                context,
                                "Device file picker unavailable — use Instant In-App Backup above."
                            ) {
                                exportLauncher.launch("doit_backup_$stamp.zip")
                            }
                        },
                        enabled = !inProgress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Backup, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Export ZIP to Device Folder")
                    }

                    OutlinedButton(
                        onClick = {
                            try {
                                restoreLauncher.launch(arrayOf("application/zip", "application/x-zip-compressed", "application/octet-stream", "*/*"))
                            } catch (_: Throwable) {
                                PermissionHelper.safeLaunch(
                                    context,
                                    "Device file picker unavailable — restore from your saved backups below."
                                ) {
                                    fallbackRestoreLauncher.launch("*/*")
                                }
                            }
                        },
                        enabled = !inProgress,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Restore, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Restore ZIP from Device Folder")
                    }
                }
            }

            if (inProgress) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp))
                    Text("Processing local archive...")
                }
            }

            lastResult?.let { res ->
                Card(
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (res.success) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.errorContainer
                    )
                ) {
                    Text(
                        text = res.message,
                        modifier = Modifier.padding(14.dp),
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (localBackups.isNotEmpty()) {
                Text("Saved In-App Backups (${localBackups.size})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                localBackups.forEach { file ->
                    Card(shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(file.name, fontWeight = FontWeight.SemiBold, style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${dateFmt.format(Date(file.lastModified()))} • ${(file.length() / 1024).coerceAtLeast(1)} KB",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            FilledTonalButton(
                                onClick = { onRestoreLocalBackup(file) },
                                enabled = !inProgress
                            ) {
                                Text("Restore")
                            }
                            IconButton(
                                onClick = { onDeleteLocalBackup(file) },
                                enabled = !inProgress
                            ) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete backup")
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    onBack: () -> Unit
) {
    val context = LocalContext.current

    fun openUrlDirect(url: String, preferredPackage: String? = null) {
        if (preferredPackage != null) {
            val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                setPackage(preferredPackage)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            try {
                context.startActivity(appIntent)
                return
            } catch (_: ActivityNotFoundException) {
                // Fallback to default browser / system handler below
            }
        }
        val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(browserIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No app found to open link.", Toast.LENGTH_SHORT).show()
        }
    }

    fun openEmailDirect(email: String) {
        val mailIntent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:$email")
            putExtra(Intent.EXTRA_SUBJECT, "DoIt Reminder — Feedback")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        try {
            context.startActivity(mailIntent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, "No email app found.", Toast.LENGTH_SHORT).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("About", fontWeight = FontWeight.Bold) },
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
            Card(
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "DoIt Reminder — Time is now.",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Crafted by Vaibhav Seth",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "A personal project designed to make everyday life more organized. Built with simplicity, privacy, and productivity in mind.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }

            Text("Connect & Developer Links", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)

            SocialActionCard(
                icon = Icons.Default.CameraAlt,
                title = "Instagram",
                subtitle = "@_zenron_",
                onClick = {
                    openUrlDirect(
                        url = "https://www.instagram.com/_zenron_/",
                        preferredPackage = "com.instagram.android"
                    )
                }
            )

            SocialActionCard(
                icon = Icons.Default.Code,
                title = "GitHub",
                subtitle = "github.com/VaibhavSeth1",
                onClick = {
                    openUrlDirect(
                        url = "https://github.com/VaibhavSeth1",
                        preferredPackage = "com.github.android"
                    )
                }
            )

            SocialActionCard(
                icon = Icons.Default.Work,
                title = "LinkedIn",
                subtitle = "linkedin.com/in/vaibhav2001seth",
                onClick = {
                    openUrlDirect(
                        url = "https://www.linkedin.com/in/vaibhav2001seth?utm_source=share_via&utm_content=profile&utm_medium=member_android",
                        preferredPackage = "com.linkedin.android"
                    )
                }
            )

            SocialActionCard(
                icon = Icons.Default.Email,
                title = "Email",
                subtitle = "vaibhav2001seth@gmail.com",
                onClick = { openEmailDirect("vaibhav2001seth@gmail.com") }
            )

            Card(shape = RoundedCornerShape(16.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Application Details", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text("App Version: ${BuildConfig.VERSION_NAME}", style = MaterialTheme.typography.bodyMedium)
                    Text("Build Version: ${BuildConfig.VERSION_CODE}", style = MaterialTheme.typography.bodyMedium)
                    Text("Developer Credits: Vaibhav Seth", style = MaterialTheme.typography.bodyMedium)
                    Text(
                        "100% offline embedded information. No internet permission required.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
private fun SocialActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = title, tint = MaterialTheme.colorScheme.secondary)
            Spacer(modifier = Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Icon(
                Icons.AutoMirrored.Filled.OpenInNew,
                contentDescription = "Open $title",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}
