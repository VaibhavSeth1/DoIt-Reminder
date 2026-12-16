package com.vaibhavseth.doit.ui.screens

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddToHomeScreen
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.vaibhavseth.doit.data.local.WidgetConfig
import com.vaibhavseth.doit.data.local.WidgetThemePalette
import com.vaibhavseth.doit.widget.DoItCustomWidgetReceiver
import com.vaibhavseth.doit.widget.DoItMiniWidgetReceiver
import com.vaibhavseth.doit.widget.DoItWidgetReceiver

private enum class WidgetStyleOption(val label: String, val subtitle: String) {
    MINI("Mini", "Cute compact 3×1 pill"),
    MEDIUM("Medium", "Aesthetic 4×2 card"),
    CUSTOM("Custom", "Build your own layout")
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun WidgetStudioScreen(
    config: WidgetConfig,
    todayCount: Int,
    sampleTasks: List<String>,
    onUpdateConfig: (WidgetConfig) -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    var selectedStyle by remember { mutableStateOf(WidgetStyleOption.CUSTOM) }
    val palette = WidgetThemePalette.fromId(config.themeId)

    fun pinWidget(receiverClass: Class<*>, label: String) {
        val appWidgetManager = runCatching { AppWidgetManager.getInstance(context) }.getOrNull()
        if (appWidgetManager == null || !runCatching { appWidgetManager.isRequestPinAppWidgetSupported }.getOrDefault(false)) {
            Toast.makeText(
                context,
                "Long-press your phone's Home Screen -> Widgets -> DoIt Reminder -> choose $label.",
                Toast.LENGTH_LONG
            ).show()
            return
        }
        val provider = ComponentName(context, receiverClass)
        val ok = runCatching { appWidgetManager.requestPinAppWidget(provider, null, null) }.getOrDefault(false)
        if (!ok) {
            Toast.makeText(
                context,
                "Long-press Home Screen -> Widgets -> DoIt Reminder to add $label.",
                Toast.LENGTH_LONG
            ).show()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Widget Studio", fontWeight = FontWeight.Bold) },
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
                "Pick Mini, Medium, or Custom cute aesthetic widgets. Changes sync instantly and stay active after phone restarts.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // 3 Widget Style Selector
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                WidgetStyleOption.entries.forEach { opt ->
                    FilterChip(
                        selected = selectedStyle == opt,
                        onClick = { selectedStyle = opt },
                        label = { Text(opt.label) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Live Cute Aesthetic Preview
            Text("Live Preview (${selectedStyle.subtitle})", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            WidgetLivePreviewCard(
                style = selectedStyle,
                config = config,
                palette = palette,
                todayCount = todayCount,
                sampleTasks = sampleTasks
            )

            // Pin button for selected widget
            Button(
                onClick = {
                    val cls = when (selectedStyle) {
                        WidgetStyleOption.MINI -> DoItMiniWidgetReceiver::class.java
                        WidgetStyleOption.MEDIUM -> DoItWidgetReceiver::class.java
                        WidgetStyleOption.CUSTOM -> DoItCustomWidgetReceiver::class.java
                    }
                    pinWidget(cls, selectedStyle.label)
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.AddToHomeScreen, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add ${selectedStyle.label} Widget to Home Screen")
            }

            // Cute Color Palette Selector (applies to all 3 widgets)
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Aesthetic Color Theme", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        WidgetThemePalette.entries.forEach { pal ->
                            val selected = config.themeId == pal.id
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    onUpdateConfig(config.copy(themeId = pal.id))
                                }
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(pal.bgHex))
                                        .border(
                                            width = if (selected) 3.dp else 1.dp,
                                            color = if (selected) Color(pal.accentHex) else MaterialTheme.colorScheme.outlineVariant,
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(Color(pal.accentHex))
                                    )
                                }
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    pal.label.substringBefore(" "),
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }

            // Custom Widget Builder Controls
            Card(shape = RoundedCornerShape(18.dp)) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Custom Widget Features", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "Toggle exactly what appears on your Custom Widget — its UI updates automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    OutlinedTextField(
                        value = config.customTitle,
                        onValueChange = { onUpdateConfig(config.copy(customTitle = it)) },
                        label = { Text("Widget Header Title") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    WidgetToggleRow("Show Header & Today Count", config.showHeader) {
                        onUpdateConfig(config.copy(showHeader = it))
                    }
                    WidgetToggleRow("Quick Create Reminder Button (+ Reminder)", config.showQuickReminder) {
                        onUpdateConfig(config.copy(showQuickReminder = it))
                    }
                    WidgetToggleRow("Write Text Button", config.showWriteText) {
                        onUpdateConfig(config.copy(showWriteText = it))
                    }
                    WidgetToggleRow("Record Voice Button", config.showRecordVoice) {
                        onUpdateConfig(config.copy(showRecordVoice = it))
                    }
                    WidgetToggleRow("Add Photo / Video Media Button", config.showAddMedia) {
                        onUpdateConfig(config.copy(showAddMedia = it))
                    }
                    WidgetToggleRow("Countdown Timer Shortcut", config.showTimer) {
                        onUpdateConfig(config.copy(showTimer = it))
                    }
                    WidgetToggleRow("Show Today's Tasks List", config.showTodayTasks) {
                        onUpdateConfig(config.copy(showTodayTasks = it))
                    }
                    if (config.showTodayTasks) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Tasks shown", style = MaterialTheme.typography.bodyMedium)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(1, 2, 3, 4, 5).forEach { count ->
                                    FilterChip(
                                        selected = config.maxTasks == count,
                                        onClick = { onUpdateConfig(config.copy(maxTasks = count)) },
                                        label = { Text("$count") }
                                    )
                                }
                            }
                        }
                    }
                    WidgetToggleRow("Compact Cute Layout", config.compactMode) {
                        onUpdateConfig(config.copy(compactMode = it))
                    }
                }
            }
        }
    }
}

@Composable
private fun WidgetToggleRow(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun WidgetLivePreviewCard(
    style: WidgetStyleOption,
    config: WidgetConfig,
    palette: WidgetThemePalette,
    todayCount: Int,
    sampleTasks: List<String>
) {
    val tasks = if (sampleTasks.isNotEmpty()) sampleTasks else listOf("Morning run • 8:00 AM", "Call Mom • 5:30 PM")
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(palette.bgHex),
        tonalElevation = 4.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        when (style) {
            WidgetStyleOption.MINI -> {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("DoIt ✨", fontWeight = FontWeight.Bold, color = Color(palette.textHex), fontSize = 15.sp)
                        Text("$todayCount today", color = Color(palette.subTextHex), fontSize = 11.sp)
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewPill("✎ Text", palette)
                        PreviewPill("🎙 Voice", palette)
                        PreviewPill("🖼 Media", palette)
                    }
                }
            }
            WidgetStyleOption.MEDIUM -> {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("DoIt ✨", fontWeight = FontWeight.Bold, color = Color(palette.textHex), fontSize = 17.sp)
                            Text("Today: $todayCount tasks", color = Color(palette.subTextHex), fontSize = 12.sp)
                        }
                        PreviewPill("+ Reminder", palette)
                    }
                    Surface(shape = RoundedCornerShape(14.dp), color = Color(palette.cardHex), modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            tasks.take(2).forEach {
                                Text("• $it", color = Color(palette.textHex), fontSize = 12.sp)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        PreviewPill("✎ Write", palette)
                        PreviewPill("🎙 Voice", palette)
                        PreviewPill("🖼 Media", palette)
                    }
                }
            }
            WidgetStyleOption.CUSTOM -> {
                val pad = if (config.compactMode) 10.dp else 14.dp
                Column(modifier = Modifier.padding(pad), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (config.showHeader) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    config.customTitle.ifBlank { "DoIt ✨" },
                                    fontWeight = FontWeight.Bold,
                                    color = Color(palette.textHex),
                                    fontSize = if (config.compactMode) 15.sp else 17.sp
                                )
                                Text("$todayCount today", color = Color(palette.subTextHex), fontSize = 11.sp)
                            }
                            if (config.showQuickReminder) {
                                PreviewPill("+ Reminder", palette)
                            }
                        }
                    }
                    if (config.showTodayTasks) {
                        Surface(shape = RoundedCornerShape(14.dp), color = Color(palette.cardHex), modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                tasks.take(config.maxTasks).forEach {
                                    Text("• $it", color = Color(palette.textHex), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                    val chips = buildList {
                        if (!config.showHeader && config.showQuickReminder) add("+ Remind")
                        if (config.showWriteText) add("✎ Text")
                        if (config.showRecordVoice) add("🎙 Voice")
                        if (config.showAddMedia) add("🖼 Media")
                        if (config.showTimer) add("⏱ Timer")
                    }
                    if (chips.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            chips.take(4).forEach { PreviewPill(it, palette) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewPill(text: String, palette: WidgetThemePalette) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = Color(palette.chipBgHex)
    ) {
        Text(
            text = text,
            color = Color(palette.chipTextHex),
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}
