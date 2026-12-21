package com.airdropfarmer.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.RadioButtonUnchecked
import androidx.compose.material.icons.filled.TaskAlt
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.airdropfarmer.app.data.local.ScheduleFrequency
import com.airdropfarmer.app.data.local.TaskMethod
import com.airdropfarmer.app.data.local.TaskStatus
import com.airdropfarmer.app.data.local.entity.AirdropProject
import com.airdropfarmer.app.data.local.entity.CheckInSchedule
import com.airdropfarmer.app.data.local.entity.FarmingTask
import com.airdropfarmer.app.ui.components.EmptyStatePanel
import com.airdropfarmer.app.ui.components.Formatters
import com.airdropfarmer.app.ui.components.SectionHeader
import com.airdropfarmer.app.ui.components.SemanticColors
import com.airdropfarmer.app.ui.components.StatusPill
import com.airdropfarmer.app.ui.theme.AmberSignal
import com.airdropfarmer.app.ui.theme.CoralRisk
import com.airdropfarmer.app.ui.theme.IntelCyan
import com.airdropfarmer.app.ui.theme.SignalEmerald
import com.airdropfarmer.app.ui.viewmodel.TasksUiState

@Composable
fun TasksScreen(
    state: TasksUiState,
    onSelectMethod: (TaskMethod?) -> Unit,
    onToggleShowCompleted: () -> Unit,
    onSaveTask: (FarmingTask) -> Unit,
    onToggleTaskCompleted: (FarmingTask) -> Unit,
    onCycleTaskStatus: (FarmingTask) -> Unit,
    onDeleteTask: (FarmingTask) -> Unit,
    onSaveSchedule: (CheckInSchedule, String) -> Unit,
    onToggleScheduleEnabled: (CheckInSchedule, String) -> Unit,
    onCompleteCheckIn: (CheckInSchedule, String) -> Unit,
    onDeleteSchedule: (CheckInSchedule) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var tabIndex by remember { mutableIntStateOf(0) } // 0 = Tasks, 1 = Check-Ins
    var showTaskDialog by remember { mutableStateOf(false) }
    var showScheduleDialog by remember { mutableStateOf(false) }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        floatingActionButton = {
            if (state.projects.isNotEmpty()) {
                FloatingActionButton(
                    onClick = { if (tabIndex == 0) showTaskDialog = true else showScheduleDialog = true },
                    containerColor = SignalEmerald,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.testTag("add_task_or_checkin_fab")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = if (tabIndex == 0) "Add task" else "Add check-in schedule")
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                Text("Hybrid Tasks & Reminders", style = MaterialTheme.typography.headlineMedium)
                Text(
                    "AUTOMATIC, ASSISTED & MANUAL workflows with WorkManager alerts",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(12.dp))
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    SegmentedButton(
                        selected = tabIndex == 0,
                        onClick = { tabIndex = 0 },
                        shape = SegmentedButtonDefaults.itemShape(0, 2),
                        modifier = Modifier.testTag("tasks_subtab_btn")
                    ) { Text("Tasks (${state.tasks.size})") }
                    SegmentedButton(
                        selected = tabIndex == 1,
                        onClick = { tabIndex = 1 },
                        shape = SegmentedButtonDefaults.itemShape(1, 2),
                        modifier = Modifier.testTag("checkins_subtab_btn")
                    ) { Text("Check-Ins (${state.schedules.size})") }
                }

                if (tabIndex == 0) {
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TaskMethod.entries.forEach { method ->
                            FilterChip(
                                selected = state.selectedMethod == method,
                                onClick = { onSelectMethod(method) },
                                label = { Text(method.label) }
                            )
                        }
                        FilterChip(
                            selected = !state.showCompletedTasks,
                            onClick = onToggleShowCompleted,
                            label = { Text("Hide Done") }
                        )
                    }
                }
            }

            if (tabIndex == 0) {
                if (state.tasks.isEmpty()) {
                    EmptyStatePanel(
                        icon = Icons.Filled.TaskAlt,
                        title = "No farming tasks yet",
                        message = "Tap + to add an AUTOMATIC, ASSISTED, or MANUAL task.",
                        modifier = Modifier.padding(16.dp)
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(state.tasks, key = { it.id }) { task ->
                            TaskItemCard(
                                task = task,
                                projectName = state.projectNames[task.projectId] ?: "Project",
                                onToggleDone = { onToggleTaskCompleted(task) },
                                onCycleStatus = { onCycleTaskStatus(task) },
                                onOpenUrl = { Formatters.openExternalUrl(context, task.targetUrl) },
                                onDelete = { onDeleteTask(task) }
                            )
                        }
                    }
                }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = 88.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (state.schedules.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.Alarm,
                                title = "No check-in schedules",
                                message = "Create a Daily, Weekly, or Custom WorkManager reminder."
                            )
                        }
                    } else {
                        items(state.schedules, key = { "sched_${it.id}" }) { schedule ->
                            val pName = state.projectNames[schedule.projectId] ?: "Project"
                            ScheduleCard(
                                schedule = schedule,
                                projectName = pName,
                                onToggleEnabled = { onToggleScheduleEnabled(schedule, pName) },
                                onComplete = { onCompleteCheckIn(schedule, pName) },
                                onDelete = { onDeleteSchedule(schedule) }
                            )
                        }
                    }

                    item {
                        Spacer(modifier = Modifier.height(6.dp))
                        SectionHeader(title = "Completed History", badge = "${state.history.size}", badgeColor = IntelCyan)
                    }
                    if (state.history.isEmpty()) {
                        item {
                            EmptyStatePanel(
                                icon = Icons.Filled.History,
                                title = "No check-in history logged",
                                message = "Complete any scheduled check-in to record your streak."
                            )
                        }
                    } else {
                        items(state.history.take(20), key = { "hist_${it.id}" }) { entry ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = state.projectNames[entry.projectId] ?: "Project",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            text = entry.note.ifBlank { "Completed" },
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Text(
                                        text = Formatters.dateTime(entry.completedAtMillis),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = SignalEmerald
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTaskDialog) {
        AddTaskDialog(
            projects = state.projects,
            onDismiss = { showTaskDialog = false },
            onSave = { task -> onSaveTask(task); showTaskDialog = false }
        )
    }

    if (showScheduleDialog) {
        AddScheduleDialog(
            projects = state.projects,
            onDismiss = { showScheduleDialog = false },
            onSave = { sched, name -> onSaveSchedule(sched, name); showScheduleDialog = false }
        )
    }
}

@Composable
private fun TaskItemCard(
    task: FarmingTask,
    projectName: String,
    onToggleDone: () -> Unit,
    onCycleStatus: () -> Unit,
    onOpenUrl: () -> Unit,
    onDelete: () -> Unit
) {
    val methodColor = SemanticColors.method(task.method.name)
    val isDone = task.status == TaskStatus.COMPLETED

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.65f))
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.Top) {
                IconButton(onClick = onToggleDone) {
                    Icon(
                        imageVector = if (isDone) Icons.Filled.CheckCircle else Icons.Filled.RadioButtonUnchecked,
                        contentDescription = if (isDone) "Mark task pending" else "Mark task completed",
                        tint = if (isDone) SignalEmerald else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = task.method.label, color = methodColor)
                        StatusPill(text = projectName, color = IntelCyan, dot = false)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = task.title,
                        style = MaterialTheme.typography.titleMedium,
                        textDecoration = if (isDone) TextDecoration.LineThrough else null,
                        color = if (isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = task.instructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Due: ${Formatters.shortDate(task.deadlineMillis)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = AmberSignal
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            TextButton(onClick = onCycleStatus) {
                                Text(task.status.label, style = MaterialTheme.typography.labelSmall, color = SignalEmerald)
                            }
                            if (task.targetUrl.isNotBlank()) {
                                IconButton(onClick = onOpenUrl) {
                                    Icon(Icons.Filled.OpenInBrowser, contentDescription = "Open task URL", modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = onDelete) {
                                Icon(Icons.Filled.Delete, contentDescription = "Delete task", tint = CoralRisk, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScheduleCard(
    schedule: CheckInSchedule,
    projectName: String,
    onToggleEnabled: () -> Unit,
    onComplete: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            1.dp,
            if (schedule.isEnabled) SignalEmerald.copy(alpha = 0.4f) else MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)
        )
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StatusPill(text = schedule.frequency.label, color = IntelCyan, dot = false)
                        StatusPill(text = "Streak ${schedule.streakCount}", color = SignalEmerald)
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(schedule.title, style = MaterialTheme.typography.titleMedium)
                    Text(
                        "$projectName • Every ${schedule.customIntervalHours}h • Next: ${Formatters.dateTime(schedule.nextDueMillis)}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(checked = schedule.isEnabled, onCheckedChange = { onToggleEnabled() })
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    "Last: ${Formatters.dateTime(schedule.lastCompletedMillis)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Button(
                        onClick = onComplete,
                        colors = ButtonDefaults.buttonColors(containerColor = SignalEmerald, contentColor = MaterialTheme.colorScheme.onPrimary),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) { Text("Mark Done") }
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.Delete, contentDescription = "Delete check-in schedule", tint = CoralRisk)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddTaskDialog(
    projects: List<AirdropProject>,
    onDismiss: () -> Unit,
    onSave: (FarmingTask) -> Unit
) {
    var selectedProjectId by remember { mutableStateOf(projects.first().id) }
    var title by remember { mutableStateOf("") }
    var instructions by remember { mutableStateOf("") }
    var targetUrl by remember { mutableStateOf("") }
    var dueDays by remember { mutableStateOf("7") }
    var method by remember { mutableStateOf(TaskMethod.MANUAL) }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Farming Task") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Project", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    projects.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedProjectId == p.id,
                            onClick = { selectedProjectId = p.id },
                            label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = false },
                    label = { Text("Task Name *") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = instructions,
                    onValueChange = { instructions = it },
                    label = { Text("Instructions") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetUrl,
                    onValueChange = { targetUrl = it },
                    label = { Text("Target Link (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDays,
                    onValueChange = { dueDays = it },
                    label = { Text("Deadline in Days") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Execution Method", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskMethod.entries.forEach { m ->
                        FilterChip(selected = method == m, onClick = { method = m }, label = { Text(m.label) })
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) { error = true; return@Button }
                val days = dueDays.toLongOrNull() ?: 7L
                onSave(
                    FarmingTask(
                        projectId = selectedProjectId,
                        title = title.trim(),
                        instructions = instructions.trim().ifEmpty { "Complete task step and record status." },
                        targetUrl = targetUrl.trim(),
                        deadlineMillis = System.currentTimeMillis() + days * 86_400_000L,
                        status = TaskStatus.PENDING,
                        method = method
                    )
                )
            }) { Text("Add Task") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddScheduleDialog(
    projects: List<AirdropProject>,
    onDismiss: () -> Unit,
    onSave: (CheckInSchedule, String) -> Unit
) {
    var selectedProject by remember { mutableStateOf(projects.first()) }
    var title by remember { mutableStateOf("") }
    var frequency by remember { mutableStateOf(ScheduleFrequency.DAILY) }
    var customHours by remember { mutableStateOf("24") }
    var error by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Check-In Reminder") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text("Project", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    projects.take(6).forEach { p ->
                        FilterChip(
                            selected = selectedProject.id == p.id,
                            onClick = { selectedProject = p },
                            label = { Text(p.name, style = MaterialTheme.typography.labelSmall) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it; error = false },
                    label = { Text("Reminder Title *") },
                    isError = error,
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Cadence", style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ScheduleFrequency.entries.forEach { freq ->
                        FilterChip(
                            selected = frequency == freq,
                            onClick = {
                                frequency = freq
                                customHours = freq.intervalHours.toString()
                            },
                            label = { Text(freq.label) }
                        )
                    }
                }
                if (frequency == ScheduleFrequency.CUSTOM) {
                    OutlinedTextField(
                        value = customHours,
                        onValueChange = { customHours = it },
                        label = { Text("Interval (Hours)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                if (title.isBlank()) { error = true; return@Button }
                val hours = customHours.toLongOrNull()?.coerceAtLeast(1L) ?: frequency.intervalHours
                onSave(
                    CheckInSchedule(
                        projectId = selectedProject.id,
                        title = title.trim(),
                        frequency = frequency,
                        customIntervalHours = hours,
                        isEnabled = true,
                        nextDueMillis = System.currentTimeMillis() + hours * 3_600_000L
                    ),
                    selectedProject.name
                )
            }) { Text("Schedule") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
