package com.vaibhavseth.doit.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Repeat
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import com.vaibhavseth.doit.ui.components.EmptyStateView
import com.vaibhavseth.doit.ui.components.ReminderCard
import com.vaibhavseth.doit.ui.viewmodel.DashboardStats

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    stats: DashboardStats,
    onQuickAdd: () -> Unit,
    onCreateReminder: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onCompleteReminder: (String) -> Unit,
    onNavigate: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("DoIt", fontWeight = FontWeight.ExtraBold)
                        Text(
                            "Time is now.",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigate("search") }) {
                        Icon(Icons.Default.Search, contentDescription = "Search")
                    }
                    IconButton(onClick = { onNavigate("calendar") }) {
                        Icon(Icons.Default.CalendarMonth, contentDescription = "Calendar")
                    }
                    IconButton(onClick = { onNavigate("settings") }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                }
            )
        },
        floatingActionButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                ExtendedFloatingActionButton(
                    onClick = onQuickAdd,
                    icon = { Icon(Icons.Default.Bolt, contentDescription = null) },
                    text = { Text("Quick Add") },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                )
                ExtendedFloatingActionButton(
                    onClick = onCreateReminder,
                    icon = { Icon(Icons.Default.Add, contentDescription = null) },
                    text = { Text("Reminder") }
                )
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                // Quick Feature Strip
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        QuickNavChip(Icons.Default.Timer, "Timer") { onNavigate("timer") }
                    }
                    item {
                        QuickNavChip(Icons.Default.Mic, "Voice Notes") { onNavigate("voice_notes") }
                    }
                    item {
                        QuickNavChip(Icons.Default.Category, "Categories") { onNavigate("categories") }
                    }
                    item {
                        QuickNavChip(Icons.Default.Widgets, "Widgets") { onNavigate("widget_studio") }
                    }
                    item {
                        QuickNavChip(Icons.Default.CalendarMonth, "Calendar") { onNavigate("calendar") }
                    }
                }
            }

            item {
                // Dashboard Section Cards Grid (2 columns)
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = "Today",
                            count = stats.todayItems.size,
                            icon = Icons.Default.Today,
                            accent = Color(0xFF2563EB),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("search?filter=TODAY") }
                        )
                        DashboardTile(
                            title = "Upcoming",
                            count = stats.upcomingItems.size,
                            icon = Icons.Default.Schedule,
                            accent = Color(0xFF0891B2),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("calendar") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = "Overdue",
                            count = stats.overdueItems.size,
                            icon = Icons.Default.Warning,
                            accent = Color(0xFFDC2626),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("overdue") }
                        )
                        DashboardTile(
                            title = "Inbox",
                            count = stats.inboxItems.size,
                            icon = Icons.Default.Inbox,
                            accent = Color(0xFF7C3AED),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("inbox") }
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        DashboardTile(
                            title = "Recurring",
                            count = stats.recurringItems.size,
                            icon = Icons.Default.Repeat,
                            accent = Color(0xFF059669),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("recurring") }
                        )
                        DashboardTile(
                            title = "Completed",
                            count = stats.completedItems.size,
                            icon = Icons.Default.CheckCircle,
                            accent = Color(0xFF16A34A),
                            modifier = Modifier.weight(1f),
                            onClick = { onNavigate("completed") }
                        )
                    }
                    DashboardTile(
                        title = "Archived",
                        count = stats.archivedItems.size,
                        icon = Icons.Default.Archive,
                        accent = Color(0xFF475569),
                        modifier = Modifier.fillMaxWidth(),
                        onClick = { onNavigate("archived") }
                    )
                }
            }

            if (stats.overdueItems.isNotEmpty()) {
                item {
                    SectionHeader(
                        title = "Overdue (${stats.overdueItems.size})",
                        actionLabel = "See all",
                        onAction = { onNavigate("overdue") }
                    )
                }
                items(stats.overdueItems.take(3), key = { "ov_${it.reminder.id}" }) { item ->
                    ReminderCard(
                        item = item,
                        onClick = { onOpenReminder(item.reminder.id) },
                        onCompleteToggle = { onCompleteReminder(item.reminder.id) }
                    )
                }
            }

            item {
                SectionHeader(
                    title = "Today & Next Up",
                    actionLabel = "Create",
                    onAction = onCreateReminder
                )
            }

            val focusList = (stats.todayItems + stats.upcomingItems).distinctBy { it.reminder.id }.take(10)
            if (focusList.isEmpty()) {
                item {
                    EmptyStateView(
                        title = "Nothing scheduled right now",
                        subtitle = "Tap Quick Add for instant offline capture or create a scheduled reminder."
                    )
                }
            } else {
                items(focusList, key = { it.reminder.id }) { item ->
                    ReminderCard(
                        item = item,
                        onClick = { onOpenReminder(item.reminder.id) },
                        onCompleteToggle = { onCompleteReminder(item.reminder.id) }
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickNavChip(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = Modifier.clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text(label, style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
private fun DashboardTile(
    title: String,
    count: Int,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Card(
        modifier = modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = accent.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.padding(8.dp)
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String,
    onAction: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold
        )
        TextButton(onClick = onAction) {
            Text(actionLabel)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReminderBucketListScreen(
    title: String,
    itemsList: List<ReminderWithDetails>,
    emptyTitle: String,
    emptySubtitle: String,
    primaryActionLabel: String? = null,
    onBack: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onCompleteOrToggle: (String) -> Unit,
    onPrimaryAction: ((String) -> Unit)? = null,
    onDelete: (String) -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("$title (${itemsList.size})", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        if (itemsList.isEmpty()) {
            EmptyStateView(
                title = emptyTitle,
                subtitle = emptySubtitle,
                modifier = Modifier.padding(padding)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(itemsList, key = { it.reminder.id }) { item ->
                    Column {
                        ReminderCard(
                            item = item,
                            onClick = { onOpenReminder(item.reminder.id) },
                            onCompleteToggle = { onCompleteOrToggle(item.reminder.id) }
                        )
                        if (primaryActionLabel != null && onPrimaryAction != null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 4.dp),
                                horizontalArrangement = Arrangement.End
                            ) {
                                TextButton(onClick = { onDelete(item.reminder.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(4.dp))
                                    Text("Delete")
                                }
                                FilledTonalButton(onClick = { onPrimaryAction(item.reminder.id) }) {
                                    Icon(Icons.Default.Restore, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(primaryActionLabel)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
