package com.vaibhavseth.doit.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckBox
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.vaibhavseth.doit.data.local.entity.CategoryEntity
import com.vaibhavseth.doit.data.local.entity.Priority
import com.vaibhavseth.doit.data.local.entity.RecurrenceType
import com.vaibhavseth.doit.data.local.entity.ReminderStatus
import com.vaibhavseth.doit.data.local.entity.ReminderWithDetails
import com.vaibhavseth.doit.ui.components.EmptyStateView
import com.vaibhavseth.doit.ui.components.ReminderCard
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CalendarScreen(
    allReminders: List<ReminderWithDetails>,
    onBack: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onCompleteReminder: (String) -> Unit
) {
    val zone = remember { ZoneId.systemDefault() }
    var currentMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(LocalDate.now()) }
    val now = System.currentTimeMillis()

    val remindersByDate = remember(allReminders) {
        allReminders
            .filter { it.reminder.dueAtMillis != null && it.reminder.status != ReminderStatus.ARCHIVED }
            .groupBy { item ->
                Instant.ofEpochMilli(item.reminder.dueAtMillis!!).atZone(zone).toLocalDate()
            }
    }

    val selectedDayReminders = remindersByDate[selectedDate].orEmpty()

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Calendar", fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { currentMonth = currentMonth.minusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Prev month")
                    }
                    Text(
                        text = "${currentMonth.month.getDisplayName(TextStyle.FULL, Locale.getDefault())} ${currentMonth.year}",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    IconButton(onClick = { currentMonth = currentMonth.plusMonths(1) }) {
                        Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next month")
                    }
                }
            }

            item {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { d ->
                        Text(
                            text = d,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item {
                val firstDay = currentMonth.atDay(1)
                val leadingEmpty = (firstDay.dayOfWeek.value - 1) // Mon=1 -> 0
                val daysInMonth = currentMonth.lengthOfMonth()
                val totalCells = ((leadingEmpty + daysInMonth + 6) / 7) * 7

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (row in 0 until (totalCells / 7)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            for (col in 0 until 7) {
                                val cellIndex = row * 7 + col
                                val dayNum = cellIndex - leadingEmpty + 1
                                if (dayNum in 1..daysInMonth) {
                                    val date = currentMonth.atDay(dayNum)
                                    val dayItems = remindersByDate[date].orEmpty()
                                    val hasOverdue = dayItems.any {
                                        it.reminder.status == ReminderStatus.SCHEDULED && (it.reminder.dueAtMillis ?: Long.MAX_VALUE) < now
                                    }
                                    val hasUpcoming = dayItems.any {
                                        it.reminder.status == ReminderStatus.SCHEDULED && (it.reminder.dueAtMillis ?: 0L) >= now
                                    }
                                    val hasCompleted = dayItems.any { it.reminder.status == ReminderStatus.COMPLETED }
                                    val hasRecurring = dayItems.any { it.reminder.recurrenceType != RecurrenceType.NONE }

                                    val isSelected = date == selectedDate
                                    val isToday = date == LocalDate.now()

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(1f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    isToday -> MaterialTheme.colorScheme.primaryContainer
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable { selectedDate = date },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Text(
                                                text = "$dayNum",
                                                style = MaterialTheme.typography.bodyMedium,
                                                color = if (isSelected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface
                                            )
                                            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                                if (hasOverdue) Dot(Color(0xFFDC2626))
                                                if (hasUpcoming) Dot(Color(0xFF2563EB))
                                                if (hasCompleted) Dot(Color(0xFF16A34A))
                                                if (hasRecurring) Dot(Color(0xFF0891B2))
                                            }
                                        }
                                    }
                                } else {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                }
                            }
                        }
                    }
                }
            }

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    LegendItem(Color(0xFF2563EB), "Upcoming")
                    LegendItem(Color(0xFFDC2626), "Overdue")
                    LegendItem(Color(0xFF16A34A), "Completed")
                    LegendItem(Color(0xFF0891B2), "Recurring")
                }
            }

            item {
                Text(
                    text = "Reminders on $selectedDate (${selectedDayReminders.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (selectedDayReminders.isEmpty()) {
                item {
                    EmptyStateView("No reminders on this day", "Select another day or create a new reminder.")
                }
            } else {
                items(selectedDayReminders, key = { it.reminder.id }) { item ->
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
private fun Dot(color: Color) {
    Box(modifier = Modifier.size(5.dp).clip(CircleShape).background(color))
}

@Composable
private fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Dot(color)
        Spacer(modifier = Modifier.width(4.dp))
        Text(label, style = MaterialTheme.typography.labelSmall)
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    allReminders: List<ReminderWithDetails>,
    categories: List<CategoryEntity>,
    initialFilter: String? = null,
    onBack: () -> Unit,
    onOpenReminder: (String) -> Unit,
    onCompleteReminder: (String) -> Unit,
    onBulkComplete: (List<String>) -> Unit,
    onBulkArchive: (List<String>) -> Unit,
    onBulkDelete: (List<String>) -> Unit
) {
    var query by remember { mutableStateOf("") }
    var statusFilter by remember { mutableStateOf(initialFilter ?: "ALL") }
    var priorityFilter by remember { mutableStateOf<Priority?>(null) }
    var categoryFilter by remember { mutableStateOf<String?>(null) }
    var sortBy by remember { mutableStateOf("DUE") } // DUE, PRIORITY, NEWEST
    var selectionMode by remember { mutableStateOf(false) }
    val selectedIds = remember { mutableStateListOf<String>() }

    val zone = remember { ZoneId.systemDefault() }
    val startOfToday = LocalDate.now(zone).atStartOfDay(zone).toInstant().toEpochMilli()
    val endOfToday = LocalDate.now(zone).plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

    val filtered = remember(allReminders, query, statusFilter, priorityFilter, categoryFilter, sortBy) {
        val q = query.trim().lowercase()
        allReminders.filter { item ->
            val r = item.reminder
            val matchesQuery = q.isEmpty() ||
                r.title.lowercase().contains(q) ||
                r.description.lowercase().contains(q) ||
                item.tags.any { it.name.lowercase().contains(q) } ||
                item.checklistItems.any { it.text.lowercase().contains(q) }

            val matchesStatus = when (statusFilter) {
                "TODAY" -> r.status == ReminderStatus.SCHEDULED && (r.dueAtMillis ?: 0L) in startOfToday until endOfToday
                "SCHEDULED" -> r.status == ReminderStatus.SCHEDULED
                "INBOX" -> r.status == ReminderStatus.INBOX
                "COMPLETED" -> r.status == ReminderStatus.COMPLETED
                "ARCHIVED" -> r.status == ReminderStatus.ARCHIVED
                else -> true
            }
            val matchesPriority = priorityFilter == null || r.priority == priorityFilter
            val matchesCat = categoryFilter == null || r.categoryId == categoryFilter
            matchesQuery && matchesStatus && matchesPriority && matchesCat
        }.let { list ->
            when (sortBy) {
                "PRIORITY" -> list.sortedByDescending { it.reminder.priority.level }
                "NEWEST" -> list.sortedByDescending { it.reminder.createdAtMillis }
                else -> list.sortedBy { it.reminder.dueAtMillis ?: Long.MAX_VALUE }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        if (selectionMode) "${selectedIds.size} selected" else "Search & Manage",
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectionMode) {
                            selectionMode = false
                            selectedIds.clear()
                        } else onBack()
                    }) {
                        Icon(if (selectionMode) Icons.Default.Close else Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (!selectionMode) {
                        IconButton(onClick = { selectionMode = true }) {
                            Icon(Icons.Default.CheckBox, contentDescription = "Bulk Select")
                        }
                    } else {
                        IconButton(onClick = {
                            onBulkComplete(selectedIds.toList())
                            selectionMode = false; selectedIds.clear()
                        }) { Icon(Icons.Default.Check, contentDescription = "Bulk Complete") }
                        IconButton(onClick = {
                            onBulkArchive(selectedIds.toList())
                            selectionMode = false; selectedIds.clear()
                        }) { Icon(Icons.Default.Archive, contentDescription = "Bulk Archive") }
                        IconButton(onClick = {
                            onBulkDelete(selectedIds.toList())
                            selectionMode = false; selectedIds.clear()
                        }) { Icon(Icons.Default.Delete, contentDescription = "Bulk Delete") }
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                placeholder = { Text("Search title, notes, tags, subtasks...") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(listOf("ALL", "TODAY", "SCHEDULED", "INBOX", "COMPLETED", "ARCHIVED")) { st ->
                    FilterChip(
                        selected = statusFilter == st,
                        onClick = { statusFilter = st },
                        label = { Text(st.lowercase().replaceFirstChar { it.uppercase() }) }
                    )
                }
            }

            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                items(Priority.entries) { p ->
                    FilterChip(
                        selected = priorityFilter == p,
                        onClick = { priorityFilter = if (priorityFilter == p) null else p },
                        label = { Text(p.label) }
                    )
                }
                items(listOf("DUE" to "Sort: Due", "PRIORITY" to "Sort: Priority", "NEWEST" to "Sort: Newest")) { (k, l) ->
                    FilterChip(
                        selected = sortBy == k,
                        onClick = { sortBy = k },
                        label = { Text(l) }
                    )
                }
            }

            if (categories.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(categories, key = { it.id }) { cat ->
                        FilterChip(
                            selected = categoryFilter == cat.id,
                            onClick = { categoryFilter = if (categoryFilter == cat.id) null else cat.id },
                            label = { Text(cat.name) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                EmptyStateView("No matching reminders", "Try adjusting your search query or filters.")
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(filtered, key = { it.reminder.id }) { item ->
                        val isSel = selectedIds.contains(item.reminder.id)
                        ReminderCard(
                            item = item,
                            isSelected = isSel,
                            selectionMode = selectionMode,
                            onLongClickOrSelect = {
                                if (isSel) selectedIds.remove(item.reminder.id)
                                else selectedIds.add(item.reminder.id)
                            },
                            onClick = { onOpenReminder(item.reminder.id) },
                            onCompleteToggle = { onCompleteReminder(item.reminder.id) }
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CategoriesScreen(
    categories: List<CategoryEntity>,
    allReminders: List<ReminderWithDetails>,
    onBack: () -> Unit,
    onCreateCategory: (String, Long) -> Unit,
    onDeleteCustomCategory: (String) -> Unit,
    onOpenReminder: (String) -> Unit,
    onCompleteReminder: (String) -> Unit
) {
    var selectedCategory by remember { mutableStateOf<CategoryEntity?>(null) }
    var showCreateDialog by remember { mutableStateOf(false) }
    var newName by remember { mutableStateOf("") }
    var newColor by remember { mutableLongStateOf(0xFF2563EB) }

    val palette = listOf(0xFF2563EB, 0xFF7C3AED, 0xFF059669, 0xFFDC2626, 0xFFD97706, 0xFFE11D48, 0xFF0891B2, 0xFF475569)

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(selectedCategory?.name ?: "Categories", fontWeight = FontWeight.Bold)
                },
                navigationIcon = {
                    IconButton(onClick = {
                        if (selectedCategory != null) selectedCategory = null else onBack()
                    }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        },
        floatingActionButton = {
            if (selectedCategory == null) {
                FloatingActionButton(onClick = { showCreateDialog = true }) {
                    Icon(Icons.Default.Add, contentDescription = "Add Category")
                }
            }
        }
    ) { padding ->
        if (selectedCategory != null) {
            val catItems = allReminders.filter { it.reminder.categoryId == selectedCategory!!.id }
            if (catItems.isEmpty()) {
                EmptyStateView("No reminders in ${selectedCategory!!.name}", "Assign this category when creating a reminder.", Modifier.padding(padding))
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize().padding(padding),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(catItems, key = { it.reminder.id }) { item ->
                        ReminderCard(
                            item = item,
                            onClick = { onOpenReminder(item.reminder.id) },
                            onCompleteToggle = { onCompleteReminder(item.reminder.id) }
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(categories, key = { it.id }) { cat ->
                    val count = allReminders.count { it.reminder.categoryId == cat.id && it.reminder.status != ReminderStatus.ARCHIVED }
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth().clickable { selectedCategory = cat }
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .background(Color(cat.colorHex))
                            )
                            Spacer(modifier = Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(cat.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("$count reminders", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!cat.isDefault) {
                                IconButton(onClick = { onDeleteCustomCategory(cat.id) }) {
                                    Icon(Icons.Default.Delete, contentDescription = "Delete custom category")
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text("New Category") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = newName,
                        onValueChange = { newName = it },
                        label = { Text("Category Name") },
                        singleLine = true
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEach { hex ->
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color(hex))
                                    .border(
                                        width = if (newColor == hex) 3.dp else 0.dp,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        shape = CircleShape
                                    )
                                    .clickable { newColor = hex }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(onClick = {
                    if (newName.isNotBlank()) {
                        onCreateCategory(newName, newColor)
                        newName = ""
                        showCreateDialog = false
                    }
                }) { Text("Create") }
            },
            dismissButton = {
                TextButton(onClick = { showCreateDialog = false }) { Text("Cancel") }
            }
        )
    }
}
