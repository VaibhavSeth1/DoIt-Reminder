package com.vaibhavseth.doit.widget

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.vaibhavseth.doit.MainActivity
import com.vaibhavseth.doit.data.local.DoItDatabase
import com.vaibhavseth.doit.data.local.PreferencesDataStore
import com.vaibhavseth.doit.data.local.WidgetConfig
import com.vaibhavseth.doit.data.local.WidgetThemePalette
import com.vaibhavseth.doit.data.local.entity.ReminderEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.time.ZoneId
import java.util.Date
import java.util.Locale

private data class WidgetSnapshot(
    val config: WidgetConfig,
    val palette: WidgetThemePalette,
    val todayItems: List<ReminderEntity>,
    val nextUp: ReminderEntity?
)

private suspend fun loadWidgetSnapshot(context: Context): WidgetSnapshot {
    val db = DoItDatabase.getInstance(context)
    val prefs = PreferencesDataStore(context)
    val config = runCatching { prefs.getWidgetConfigSync() }.getOrDefault(WidgetConfig())
    val palette = WidgetThemePalette.fromId(config.themeId)

    val scheduled = runCatching {
        db.reminderDao().getScheduledRemindersSync().sortedBy { it.dueAtMillis ?: Long.MAX_VALUE }
    }.getOrDefault(emptyList())

    val zone = ZoneId.systemDefault()
    val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    val endOfToday = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val todayItems = scheduled.filter {
        val due = it.dueAtMillis ?: return@filter false
        due in startOfToday until endOfToday
    }
    val nextUp = scheduled.firstOrNull { (it.dueAtMillis ?: 0L) >= System.currentTimeMillis() }
        ?: scheduled.firstOrNull()

    return WidgetSnapshot(config, palette, todayItems, nextUp)
}

private fun widgetRouteIntent(context: Context, uriString: String, startRoute: String): Intent {
    return Intent(context, MainActivity::class.java).apply {
        action = Intent.ACTION_VIEW
        data = Uri.parse(uriString)
        putExtra(MainActivity.EXTRA_START_ROUTE, startRoute)
        flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
}

@Composable
private fun CuteActionChip(
    label: String,
    palette: WidgetThemePalette,
    intent: Intent,
    compact: Boolean = false
) {
    Text(
        text = label,
        style = TextStyle(
            color = ColorProvider(Color(palette.chipTextHex)),
            fontSize = if (compact) 11.sp else 12.sp,
            fontWeight = FontWeight.Bold
        ),
        maxLines = 1,
        modifier = GlanceModifier
            .background(ColorProvider(Color(palette.chipBgHex)))
            .cornerRadius(14.dp)
            .padding(horizontal = if (compact) 8.dp else 10.dp, vertical = if (compact) 6.dp else 7.dp)
            .clickable(actionStartActivity(intent))
    )
}

/**
 * 1. MINI CUTE PILL WIDGET (3x1 / compact)
 */
class DoItMiniWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadWidgetSnapshot(context)
        provideContent {
            val p = snap.palette
            val homeIntent = widgetRouteIntent(context, "doit://home?w=mini", "home")
            val textIntent = widgetRouteIntent(context, "doit://quick_capture?mode=text&w=mini", "quick_capture?mode=text")
            val voiceIntent = widgetRouteIntent(context, "doit://quick_capture?mode=voice&w=mini", "quick_capture?mode=voice")
            val mediaIntent = widgetRouteIntent(context, "doit://quick_capture?mode=media&w=mini", "quick_capture?mode=media")

            Row(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(p.bgHex)))
                    .cornerRadius(22.dp)
                    .padding(horizontal = 12.dp, vertical = 10.dp)
                    .clickable(actionStartActivity(homeIntent)),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = GlanceModifier.defaultWeight()) {
                    Text(
                        text = "DoIt ✨",
                        style = TextStyle(
                            color = ColorProvider(Color(p.textHex)),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        maxLines = 1
                    )
                    Text(
                        text = "${snap.todayItems.size} today",
                        style = TextStyle(
                            color = ColorProvider(Color(p.subTextHex)),
                            fontSize = 11.sp
                        ),
                        maxLines = 1
                    )
                }
                CuteActionChip("✎ Text", p, textIntent, compact = true)
                Spacer(modifier = GlanceModifier.width(5.dp))
                CuteActionChip("🎙 Voice", p, voiceIntent, compact = true)
                Spacer(modifier = GlanceModifier.width(5.dp))
                CuteActionChip("🖼 Media", p, mediaIntent, compact = true)
            }
        }
    }
}

/**
 * 2. MEDIUM AESTHETIC CARD WIDGET (4x2)
 */
class DoItWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadWidgetSnapshot(context)
        provideContent {
            val p = snap.palette
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val homeIntent = widgetRouteIntent(context, "doit://home?w=med", "home")
            val remIntent = widgetRouteIntent(context, "doit://create_reminder?w=med", "create_reminder")
            val textIntent = widgetRouteIntent(context, "doit://quick_capture?mode=text&w=med", "quick_capture?mode=text")
            val voiceIntent = widgetRouteIntent(context, "doit://quick_capture?mode=voice&w=med", "quick_capture?mode=voice")
            val mediaIntent = widgetRouteIntent(context, "doit://quick_capture?mode=media&w=med", "quick_capture?mode=media")

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(p.bgHex)))
                    .cornerRadius(22.dp)
                    .padding(14.dp)
                    .clickable(actionStartActivity(homeIntent))
            ) {
                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = GlanceModifier.defaultWeight()) {
                        Text(
                            text = "DoIt ✨",
                            style = TextStyle(
                                color = ColorProvider(Color(p.textHex)),
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                        Text(
                            text = "Today: ${snap.todayItems.size} task${if (snap.todayItems.size == 1) "" else "s"}",
                            style = TextStyle(
                                color = ColorProvider(Color(p.subTextHex)),
                                fontSize = 12.sp
                            )
                        )
                    }
                    CuteActionChip("+ Reminder", p, remIntent)
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Column(
                    modifier = GlanceModifier
                        .fillMaxWidth()
                        .defaultWeight()
                        .background(ColorProvider(Color(p.cardHex)))
                        .cornerRadius(14.dp)
                        .padding(10.dp)
                ) {
                    if (snap.todayItems.isEmpty() && snap.nextUp == null) {
                        Text(
                            text = "Clear day ahead. Tap below to write, record, or attach media.",
                            style = TextStyle(
                                color = ColorProvider(Color(p.subTextHex)),
                                fontSize = 12.sp
                            ),
                            maxLines = 2
                        )
                    } else {
                        val list = if (snap.todayItems.isNotEmpty()) snap.todayItems.take(2) else listOfNotNull(snap.nextUp)
                        list.forEach { item ->
                            val t = item.dueAtMillis?.let { timeFormat.format(Date(it)) } ?: "Inbox"
                            Text(
                                text = "• ${item.title}  ($t)",
                                style = TextStyle(
                                    color = ColorProvider(Color(p.textHex)),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                maxLines = 1
                            )
                            Spacer(modifier = GlanceModifier.height(2.dp))
                        }
                    }
                }

                Spacer(modifier = GlanceModifier.height(8.dp))

                Row(
                    modifier = GlanceModifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    CuteActionChip("✎ Write", p, textIntent, compact = true)
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    CuteActionChip("🎙 Voice", p, voiceIntent, compact = true)
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    CuteActionChip("🖼 Media", p, mediaIntent, compact = true)
                }
            }
        }
    }
}

/**
 * 3. CUSTOM AESTHETIC WIDGET (adapts dynamically to WidgetConfig toggles & palette!)
 */
class DoItCustomWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = loadWidgetSnapshot(context)
        provideContent {
            val cfg = snap.config
            val p = snap.palette
            val timeFormat = SimpleDateFormat("h:mm a", Locale.getDefault())
            val pad = if (cfg.compactMode) 10.dp else 14.dp

            val homeIntent = widgetRouteIntent(context, "doit://home?w=custom", "home")
            val studioIntent = widgetRouteIntent(context, "doit://widget_studio?w=custom", "widget_studio")
            val remIntent = widgetRouteIntent(context, "doit://create_reminder?w=custom", "create_reminder")
            val textIntent = widgetRouteIntent(context, "doit://quick_capture?mode=text&w=custom", "quick_capture?mode=text")
            val voiceIntent = widgetRouteIntent(context, "doit://quick_capture?mode=voice&w=custom", "quick_capture?mode=voice")
            val mediaIntent = widgetRouteIntent(context, "doit://quick_capture?mode=media&w=custom", "quick_capture?mode=media")
            val timerIntent = widgetRouteIntent(context, "doit://timer?w=custom", "timer")

            Column(
                modifier = GlanceModifier
                    .fillMaxSize()
                    .background(ColorProvider(Color(p.bgHex)))
                    .cornerRadius(22.dp)
                    .padding(pad)
                    .clickable(actionStartActivity(homeIntent))
            ) {
                if (cfg.showHeader) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = GlanceModifier.defaultWeight()) {
                            Text(
                                text = cfg.customTitle.ifBlank { "DoIt ✨" },
                                style = TextStyle(
                                    color = ColorProvider(Color(p.textHex)),
                                    fontSize = if (cfg.compactMode) 15.sp else 17.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                maxLines = 1
                            )
                            Text(
                                text = "${snap.todayItems.size} today",
                                style = TextStyle(
                                    color = ColorProvider(Color(p.subTextHex)),
                                    fontSize = 11.sp
                                ),
                                maxLines = 1
                            )
                        }
                        if (cfg.showQuickReminder) {
                            CuteActionChip("+ Reminder", p, remIntent, compact = cfg.compactMode)
                        } else {
                            CuteActionChip("⚙ Style", p, studioIntent, compact = true)
                        }
                    }
                    Spacer(modifier = GlanceModifier.height(if (cfg.compactMode) 6.dp else 8.dp))
                }

                if (cfg.showTodayTasks) {
                    Column(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .defaultWeight()
                            .background(ColorProvider(Color(p.cardHex)))
                            .cornerRadius(14.dp)
                            .padding(if (cfg.compactMode) 8.dp else 10.dp)
                    ) {
                        val list = if (snap.todayItems.isNotEmpty()) {
                            snap.todayItems.take(cfg.maxTasks)
                        } else {
                            listOfNotNull(snap.nextUp)
                        }
                        if (list.isEmpty()) {
                            Text(
                                text = "All clear ✨",
                                style = TextStyle(
                                    color = ColorProvider(Color(p.subTextHex)),
                                    fontSize = 12.sp
                                )
                            )
                        } else {
                            list.forEach { item ->
                                val t = item.dueAtMillis?.let { timeFormat.format(Date(it)) } ?: "Inbox"
                                Text(
                                    text = "• ${item.title}  ($t)",
                                    style = TextStyle(
                                        color = ColorProvider(Color(p.textHex)),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Medium
                                    ),
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = GlanceModifier.height(if (cfg.compactMode) 6.dp else 8.dp))
                }

                // Dynamic action buttons based on user's Custom Widget switches
                val actions = buildList {
                    if (!cfg.showHeader && cfg.showQuickReminder) add("+ Remind" to remIntent)
                    if (cfg.showWriteText) add("✎ Text" to textIntent)
                    if (cfg.showRecordVoice) add("🎙 Voice" to voiceIntent)
                    if (cfg.showAddMedia) add("🖼 Media" to mediaIntent)
                    if (cfg.showTimer) add("⏱ Timer" to timerIntent)
                }

                if (actions.isNotEmpty()) {
                    Row(
                        modifier = GlanceModifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        actions.take(4).forEachIndexed { idx, (label, intent) ->
                            if (idx > 0) Spacer(modifier = GlanceModifier.width(5.dp))
                            CuteActionChip(label, p, intent, compact = true)
                        }
                    }
                }
            }
        }
    }
}

class DoItMiniWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DoItMiniWidget()
}

class DoItWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DoItWidget()
}

class DoItCustomWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = DoItCustomWidget()
}

object DoItWidgetUpdater {
    fun requestUpdate(context: Context) {
        CoroutineScope(Dispatchers.IO).launch {
            runCatching { DoItMiniWidget().updateAll(context) }
            runCatching { DoItWidget().updateAll(context) }
            runCatching { DoItCustomWidget().updateAll(context) }
        }
    }
}
