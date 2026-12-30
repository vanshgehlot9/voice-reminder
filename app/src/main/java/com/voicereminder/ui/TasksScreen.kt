package com.voicereminder.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material.icons.outlined.TaskAlt
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.data.DevotionalRoutine
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.ProjectEntry
import com.voicereminder.data.ReminderEntity
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class PlanTab(val label: String) {
    TODAY("Today"),
    UPCOMING("Upcoming"),
    PROJECTS("Projects"),
}

private enum class ScheduleRangeView(val label: String) {
    DAY("Day"),
    WEEK("Week"),
    MONTH("Month"),
}

private enum class TaskSortMode(val label: String) {
    DUE_DATE("Due Date"),
    PRIORITY("Priority"),
}

private val PlanCategories = listOf("All", "Work", "Study", "Health", "Personal", "Other")
private val TaskPriorities = listOf("Low", "Medium", "High")
private val TaskRepeats = listOf("Doesn't repeat", "Daily", "Weekdays", "Weekly", "Monthly")

private fun inferPlanCategory(item: ReminderEntity): String {
    val text = "${item.task} ${item.transcript}".lowercase()
    return when {
        text.contains("category: work") || text.contains("meeting") || text.contains("report") || text.contains("project") -> "Work"
        text.contains("category: study") || text.contains("exam") || text.contains("assignment") || text.contains("revision") -> "Study"
        text.contains("category: health") || text.contains("gym") || text.contains("workout") || text.contains("water") || text.contains("medicine") -> "Health"
        text.contains("category: personal") || text.contains("call") || text.contains("trip") -> "Personal"
        else -> "Other"
    }
}

private fun inferPlanPriority(item: ReminderEntity): String {
    val text = item.transcript.lowercase()
    return when {
        text.contains("priority: high") -> "High"
        text.contains("priority: low") -> "Low"
        else -> "Medium"
    }
}

private fun priorityRank(p: String): Int = when (p) {
    "High" -> 0
    "Medium" -> 1
    else -> 2
}

private fun priorityColor(p: String): Color = when (p) {
    "High" -> Color(0xFFC24B3B)
    "Medium" -> RhiviiColors.DashboardPrimary
    else -> Color(0xFF4B8B6B)
}

private fun dayKeyFromMillis(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

private fun formatPlanDay(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(d)
}

private fun shiftPlanDay(dayKey: String, delta: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    cal.add(Calendar.DAY_OF_YEAR, delta)
    return sdf.format(cal.time)
}

private fun formatPlanTime(millis: Long): String =
    SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(millis))

@Composable
fun TasksScreen(
    tasks: List<ReminderEntity>,
    uiState: HomeUiState,
    onBack: () -> Unit,
    onOpenDetail: (ReminderEntity) -> Unit = {},
    onOpenNewTask: () -> Unit = {},
    onComplete: (ReminderEntity) -> Unit,
    onRestore: (ReminderEntity) -> Unit,
    onSnooze: (ReminderEntity) -> Unit,
    onReschedule: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    onCreateManualTask: (
        title: String,
        description: String,
        scheduledAtMillis: Long,
        repeatFrequency: String,
        notify: Boolean,
        priority: String,
    ) -> Unit = { _, _, _, _, _, _ -> },
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onDismissState: () -> Unit,
    onSubmitText: (String) -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedTab by rememberSaveable { mutableStateOf(PlanTab.TODAY) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }
    var scheduleView by rememberSaveable { mutableStateOf(ScheduleRangeView.DAY) }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var sortMode by rememberSaveable { mutableStateOf(TaskSortMode.DUE_DATE) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var projects by remember { mutableStateOf(LifeManagementStore.getProjects(context)) }
    val routines = remember { LifeManagementStore.getDevotionalRoutines(context).filter { it.enabled } }

    var showAddTaskDialog by remember { mutableStateOf(false) }
    var detailTarget by remember { mutableStateOf<ReminderEntity?>(null) }
    var deleteTaskConfirm by remember { mutableStateOf<ReminderEntity?>(null) }
    var showProjectDialog by remember { mutableStateOf(false) }
    var editingProject by remember { mutableStateOf<ProjectEntry?>(null) }
    var deleteProjectConfirm by remember { mutableStateOf<ProjectEntry?>(null) }
    var smartSuggestionApproved by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.recordingState) {
        if (uiState.recordingState is RecordingState.Success) {
            snackbarHostState.showSnackbar("Task saved", duration = SnackbarDuration.Short)
            onDismissState()
        } else if (uiState.recordingState is RecordingState.Error) {
            snackbarHostState.showSnackbar((uiState.recordingState as RecordingState.Error).message, duration = SnackbarDuration.Short)
            onDismissState()
        }
    }

    val allTasks = remember(tasks) { tasks.filter { it.scheduledAt > 0L } }

    val dayTasks = remember(allTasks, selectedDayKey, selectedCategory, searchQuery, sortMode) {
        val q = searchQuery.trim()
        allTasks
            .filter { dayKeyFromMillis(it.scheduledAt) == selectedDayKey }
            .filter { selectedCategory == "All" || inferPlanCategory(it).equals(selectedCategory, ignoreCase = true) }
            .filter { q.isEmpty() || it.task.contains(q, ignoreCase = true) || it.transcript.contains(q, ignoreCase = true) }
            .let { list ->
                when (sortMode) {
                    TaskSortMode.DUE_DATE -> list.sortedWith(compareBy<ReminderEntity> { it.isCompleted }.thenBy { it.scheduledAt })
                    TaskSortMode.PRIORITY -> list.sortedWith(compareBy<ReminderEntity> { it.isCompleted }.thenBy { priorityRank(inferPlanPriority(it)) }.thenBy { it.scheduledAt })
                }
            }
    }

    val upcomingTasks = remember(allTasks, selectedDayKey, selectedCategory, searchQuery, sortMode) {
        val q = searchQuery.trim()
        allTasks
            .filter { dayKeyFromMillis(it.scheduledAt) > selectedDayKey }
            .filter { selectedCategory == "All" || inferPlanCategory(it).equals(selectedCategory, ignoreCase = true) }
            .filter { q.isEmpty() || it.task.contains(q, ignoreCase = true) || it.transcript.contains(q, ignoreCase = true) }
            .let { list ->
                when (sortMode) {
                    TaskSortMode.DUE_DATE -> list.sortedBy { it.scheduledAt }
                    TaskSortMode.PRIORITY -> list.sortedWith(compareBy<ReminderEntity> { priorityRank(inferPlanPriority(it)) }.thenBy { it.scheduledAt })
                }
            }
    }

    fun openDatePicker() {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(selectedDayKey) }.getOrNull() ?: Date()
        DatePickerDialog(
            context,
            { _, y, m, d ->
                cal.set(y, m, d)
                selectedDayKey = sdf.format(cal.time)
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    Scaffold(
        containerColor = RhiviiColors.DashboardBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingActionButton(
                    onClick = onStartRecording,
                    shape = CircleShape,
                    containerColor = RhiviiColors.DashboardSurface,
                    contentColor = RhiviiColors.DashboardPrimary,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Voice task", modifier = Modifier.size(21.dp))
                }
                FloatingActionButton(
                    onClick = { showAddTaskDialog = true },
                    shape = CircleShape,
                    containerColor = RhiviiColors.DashboardPrimary,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.size(54.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add task", modifier = Modifier.size(24.dp))
                }
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Header ──────────────────────────────────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            text = "Plan",
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 25.sp,
                            color = RhiviiColors.DashboardTextPrimary,
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { searchExpanded = !searchExpanded },
                        shape = CircleShape,
                        color = if (searchExpanded) RhiviiColors.DashboardPrimary.copy(alpha = 0.12f) else RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.Search, contentDescription = "Search tasks", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                    Surface(
                        onClick = { openDatePicker() },
                        shape = CircleShape,
                        color = RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.CalendarMonth, contentDescription = "Calendar", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            AnimatedVisibility(visible = searchExpanded) {
                Column {
                    Spacer(Modifier.height(10.dp))
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Search tasks or notes...") },
                        singleLine = true,
                        trailingIcon = {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear")
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Date Bar ────────────────────────────────────────────────────────
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    IconButton(onClick = { selectedDayKey = shiftPlanDay(selectedDayKey, -1) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day")
                    }
                    Text(
                        text = formatPlanDay(selectedDayKey),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 13.5.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                        modifier = Modifier.clickable { openDatePicker() },
                    )
                    IconButton(onClick = { selectedDayKey = shiftPlanDay(selectedDayKey, 1) }, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.Filled.ChevronRight, contentDescription = "Next day")
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── Tabs: Today | Upcoming | Projects ───────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                PlanTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, if (selected) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                        modifier = Modifier.weight(1f),
                    ) {
                        Box(modifier = Modifier.padding(vertical = 9.dp), contentAlignment = Alignment.Center) {
                            Text(
                                text = tab.label,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else RhiviiColors.DashboardTextPrimary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (selectedTab) {
                PlanTab.TODAY -> PlanTodaySection(
                    dayKey = selectedDayKey,
                    dayTasks = dayTasks,
                    allTasks = allTasks,
                    routines = routines,
                    scheduleView = scheduleView,
                    selectedCategory = selectedCategory,
                    sortMode = sortMode,
                    smartApproved = smartSuggestionApproved,
                    onChangeScheduleView = { scheduleView = it },
                    onSelectCategory = { selectedCategory = it },
                    onChangeSortMode = { sortMode = it },
                    onAddTask = { showAddTaskDialog = true },
                    onToggleTask = { item ->
                        if (item.isCompleted) onRestore(item) else onComplete(item)
                    },
                    onOpenTaskDetails = { detailTarget = it },
                    onApproveSmartPlan = {
                        smartSuggestionApproved = true
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Suggested priority order applied.")
                        }
                        sortMode = TaskSortMode.PRIORITY
                    },
                )

                PlanTab.UPCOMING -> PlanUpcomingSection(
                    upcomingTasks = upcomingTasks,
                    selectedCategory = selectedCategory,
                    sortMode = sortMode,
                    onSelectCategory = { selectedCategory = it },
                    onChangeSortMode = { sortMode = it },
                    onToggleTask = { item ->
                        if (item.isCompleted) onRestore(item) else onComplete(item)
                    },
                    onOpenTaskDetails = { detailTarget = it },
                    onAddTask = { showAddTaskDialog = true },
                )

                PlanTab.PROJECTS -> PlanProjectsSection(
                    projects = projects,
                    allTasks = allTasks,
                    onCreateProject = {
                        editingProject = null
                        showProjectDialog = true
                    },
                    onEditProject = {
                        editingProject = it
                        showProjectDialog = true
                    },
                    onArchiveProject = { proj ->
                        val nextStatus = if (proj.status == "Archived") "Active" else "Archived"
                        projects = LifeManagementStore.saveProjects(
                            context,
                            projects.map { if (it.id == proj.id) it.copy(status = nextStatus) else it },
                        )
                    },
                    onDeleteProject = { deleteProjectConfirm = it },
                )
            }

            Spacer(Modifier.height(96.dp))
        }
    }

    // ── Add Task Dialog ─────────────────────────────────────────────────────────
    if (showAddTaskDialog) {
        AddPlanTaskDialog(
            defaultDayKey = selectedDayKey,
            projects = projects.filter { it.status == "Active" },
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, desc, millis, repeat, notify, priority, projectId ->
                onCreateManualTask(title, desc, millis, repeat, notify, priority)
                if (projectId != null) {
                    // Associate by title tag or latest task id on next refresh
                    projects = LifeManagementStore.saveProjects(
                        context,
                        projects.map { p ->
                            if (p.id == projectId) p.copy(taskIds = p.taskIds + title) else p
                        },
                    )
                }
                showAddTaskDialog = false
            },
        )
    }

    // ── Task Details Dialog ─────────────────────────────────────────────────────
    detailTarget?.let { item ->
        PlanTaskDetailsDialog(
            task = item,
            onDismiss = { detailTarget = null },
            onEdit = {
                detailTarget = null
                onOpenDetail(item)
            },
            onToggleComplete = {
                if (item.isCompleted) onRestore(item) else onComplete(item)
                detailTarget = null
            },
            onSnooze = {
                onSnooze(item)
                detailTarget = null
            },
            onRequestDelete = {
                detailTarget = null
                deleteTaskConfirm = item
            },
        )
    }

    // ── Delete Task Confirmation ────────────────────────────────────────────────
    deleteTaskConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteTaskConfirm = null },
            containerColor = RhiviiColors.DashboardSurface,
            title = { Text("Delete Task?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = { Text("Delete \"${target.task}\"? This cannot be undone.", color = RhiviiColors.DashboardTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        onDelete(target)
                        deleteTaskConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { deleteTaskConfirm = null }) { Text("Cancel") } },
        )
    }

    // ── Create / Edit Project Dialog ────────────────────────────────────────────
    if (showProjectDialog) {
        ProjectEditorDialog(
            initial = editingProject,
            defaultStartDate = selectedDayKey,
            allTasks = allTasks,
            onDismiss = {
                showProjectDialog = false
                editingProject = null
            },
            onSave = { saved ->
                val updated = if (editingProject != null) {
                    projects.map { if (it.id == saved.id) saved else it }
                } else {
                    projects + saved
                }
                projects = LifeManagementStore.saveProjects(context, updated)
                showProjectDialog = false
                editingProject = null
            },
        )
    }

    // ── Delete Project Confirmation ─────────────────────────────────────────────
    deleteProjectConfirm?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteProjectConfirm = null },
            containerColor = RhiviiColors.DashboardSurface,
            title = { Text("Delete Project?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = { Text("Delete project \"${target.name}\"? Your tasks will remain in your task list.", color = RhiviiColors.DashboardTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        projects = LifeManagementStore.saveProjects(context, projects.filterNot { it.id == target.id })
                        deleteProjectConfirm = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { deleteProjectConfirm = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun PlanTodaySection(
    dayKey: String,
    dayTasks: List<ReminderEntity>,
    allTasks: List<ReminderEntity>,
    routines: List<DevotionalRoutine>,
    scheduleView: ScheduleRangeView,
    selectedCategory: String,
    sortMode: TaskSortMode,
    smartApproved: Boolean,
    onChangeScheduleView: (ScheduleRangeView) -> Unit,
    onSelectCategory: (String) -> Unit,
    onChangeSortMode: (TaskSortMode) -> Unit,
    onAddTask: () -> Unit,
    onToggleTask: (ReminderEntity) -> Unit,
    onOpenTaskDetails: (ReminderEntity) -> Unit,
    onApproveSmartPlan: () -> Unit,
) {
    val total = dayTasks.size
    val completed = dayTasks.count { it.isCompleted }
    val pending = total - completed
    val pct = if (total == 0) 0 else ((completed.toFloat() / total) * 100f).toInt()

    // Detect scheduling conflicts (pending tasks within 30 minutes of each other)
    val pendingSorted = dayTasks.filter { !it.isCompleted }.sortedBy { it.scheduledAt }
    val conflicts = remember(pendingSorted) {
        val pairs = mutableListOf<Pair<ReminderEntity, ReminderEntity>>()
        for (i in 0 until pendingSorted.size - 1) {
            if (kotlin.math.abs(pendingSorted[i + 1].scheduledAt - pendingSorted[i].scheduledAt) < 30 * 60_000L) {
                pairs.add(pendingSorted[i] to pendingSorted[i + 1])
            }
        }
        pairs
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── Today's Plan Summary Card ───────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(84.dp)
                        .semantics { contentDescription = "Daily completion $pct percent" },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val strokeW = 9.dp.toPx()
                        drawArc(
                            color = RhiviiColors.DashboardBorder,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = RhiviiColors.DashboardPrimary,
                            startAngle = -90f,
                            sweepAngle = (pct / 100f) * 360f,
                            useCenter = false,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round),
                        )
                    }
                    Text("$pct%", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = RhiviiColors.DashboardTextPrimary)
                }
                Spacer(Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Today's Plan", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 18.sp)
                    Text("$total total · $completed completed · $pending pending", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    if (routines.isNotEmpty()) {
                        Text("${routines.size} active daily routine(s)", fontSize = 12.sp, color = RhiviiColors.DashboardPrimary)
                    }
                }
            }
        }

        // ── Prominent Add Task Button ───────────────────────────────────────────
        Button(
            onClick = onAddTask,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Task", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }

        // ── Daily Schedule (Day / Week / Month) ─────────────────────────────────
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Schedule", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        ScheduleRangeView.entries.forEach { v ->
                            val active = scheduleView == v
                            Surface(
                                onClick = { onChangeScheduleView(v) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(v.label, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp))
                            }
                        }
                    }
                }

                if (conflicts.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFFF3E6),
                        border = BorderStroke(1.dp, RhiviiColors.DashboardPrimary.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.WarningAmber, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "Possible overlap: \"${conflicts.first().first.task}\" and \"${conflicts.first().second.task}\" are scheduled close together.",
                                fontSize = 12.sp,
                                color = RhiviiColors.DashboardTextPrimary,
                            )
                        }
                    }
                }

                when (scheduleView) {
                    ScheduleRangeView.DAY -> {
                        if (dayTasks.isEmpty() && routines.isEmpty()) {
                            Text("Nothing scheduled for ${formatPlanDay(dayKey)}.", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                        } else {
                            routines.forEach { r ->
                                Text("• ${r.scheduledTime} — ${r.title} (Routine)", fontSize = 12.5.sp, color = RhiviiColors.DashboardPrimary)
                            }
                            dayTasks.forEach { t ->
                                Text("• ${formatPlanTime(t.scheduledAt)} — ${t.task}", fontSize = 13.sp, color = RhiviiColors.DashboardTextPrimary)
                            }
                        }
                    }
                    ScheduleRangeView.WEEK -> {
                        val weekDays = (0 until 7).map { shiftPlanDay(dayKey, it) }
                        weekDays.forEach { d ->
                            val count = allTasks.count { dayKeyFromMillis(it.scheduledAt) == d }
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text(formatPlanDay(d), fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                                Text("$count task(s)", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                        }
                    }
                    ScheduleRangeView.MONTH -> {
                        val monthPrefix = dayKey.take(7)
                        val monthTasks = allTasks.filter { dayKeyFromMillis(it.scheduledAt).startsWith(monthPrefix) }
                        Text("${monthTasks.size} task(s) scheduled this month (${monthTasks.count { it.isCompleted }} completed).", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    }
                }
            }
        }

        // ── Optional Smart Planning Suggestion ──────────────────────────────────
        if (pendingSorted.isNotEmpty() && !smartApproved) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.AutoAwesome, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Smart Planning Suggestion", fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
                    }
                    val topFocus = pendingSorted.minByOrNull { priorityRank(inferPlanPriority(it)) }
                    Text(
                        text = if (topFocus != null) {
                            "Suggested focus: \"${topFocus.task}\" (${inferPlanPriority(topFocus)} priority). Approve to sort your list by priority."
                        } else {
                            "No changes suggested."
                        },
                        fontSize = 12.5.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                    Row(horizontalArrangement = Arrangement.End, modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = onApproveSmartPlan, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                            Text("Apply Priority Order", fontSize = 12.sp, color = RhiviiColors.DashboardPrimary)
                        }
                    }
                }
            }
        }

        // ── Category Filter & Sort ──────────────────────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                PlanCategories.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    ) {
                        Text(cat, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            TextButton(
                onClick = {
                    onChangeSortMode(if (sortMode == TaskSortMode.DUE_DATE) TaskSortMode.PRIORITY else TaskSortMode.DUE_DATE)
                },
            ) {
                Text(sortMode.label, fontSize = 12.sp, color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        // ── Task List ───────────────────────────────────────────────────────────
        if (dayTasks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.TaskAlt,
                title = "No tasks for ${formatPlanDay(dayKey)}",
                description = "Tap Add Task or use the microphone button to plan your day.",
                primaryActionLabel = "Add Task",
                onPrimaryAction = onAddTask,
                compact = true,
            )
        } else {
            dayTasks.forEach { task ->
                PlanTaskCard(
                    task = task,
                    onToggle = { onToggleTask(task) },
                    onOpenDetails = { onOpenTaskDetails(task) },
                )
            }
        }
    }
}

@Composable
private fun PlanUpcomingSection(
    upcomingTasks: List<ReminderEntity>,
    selectedCategory: String,
    sortMode: TaskSortMode,
    onSelectCategory: (String) -> Unit,
    onChangeSortMode: (TaskSortMode) -> Unit,
    onToggleTask: (ReminderEntity) -> Unit,
    onOpenTaskDetails: (ReminderEntity) -> Unit,
    onAddTask: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PlanCategories.forEach { cat ->
                    val active = selectedCategory == cat
                    Surface(
                        onClick = { onSelectCategory(cat) },
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    ) {
                        Text(cat, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                }
            }
            TextButton(onClick = { onChangeSortMode(if (sortMode == TaskSortMode.DUE_DATE) TaskSortMode.PRIORITY else TaskSortMode.DUE_DATE) }) {
                Text(sortMode.label, fontSize = 12.sp, color = RhiviiColors.DashboardPrimary, fontWeight = FontWeight.SemiBold)
            }
        }

        if (upcomingTasks.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Schedule,
                title = "No upcoming tasks",
                description = "Schedule tasks for future dates to stay ahead.",
                primaryActionLabel = "Add Task",
                onPrimaryAction = onAddTask,
                compact = true,
            )
        } else {
            val grouped = upcomingTasks.groupBy { dayKeyFromMillis(it.scheduledAt) }
            grouped.forEach { (day, list) ->
                Text(formatPlanDay(day), fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                list.forEach { task ->
                    PlanTaskCard(task = task, onToggle = { onToggleTask(task) }, onOpenDetails = { onOpenTaskDetails(task) })
                }
            }
        }
    }
}

@Composable
private fun PlanTaskCard(
    task: ReminderEntity,
    onToggle: () -> Unit,
    onOpenDetails: () -> Unit,
) {
    val category = inferPlanCategory(task)
    val priority = inferPlanPriority(task)
    Surface(
        onClick = onOpenDetails,
        shape = RoundedCornerShape(16.dp),
        color = RhiviiColors.DashboardSurface,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Checkbox(
                checked = task.isCompleted,
                onCheckedChange = { onToggle() },
                colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary),
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = task.task,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    color = if (task.isCompleted) RhiviiColors.DashboardTextSecondary else RhiviiColors.DashboardTextPrimary,
                    textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "$category · ${formatPlanTime(task.scheduledAt)}",
                    fontSize = 12.sp,
                    color = RhiviiColors.DashboardTextSecondary,
                )
            }
            Surface(
                shape = RoundedCornerShape(999.dp),
                color = priorityColor(priority).copy(alpha = 0.12f),
            ) {
                Text(
                    text = priority,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = priorityColor(priority),
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
private fun PlanProjectsSection(
    projects: List<ProjectEntry>,
    allTasks: List<ReminderEntity>,
    onCreateProject: () -> Unit,
    onEditProject: (ProjectEntry) -> Unit,
    onArchiveProject: (ProjectEntry) -> Unit,
    onDeleteProject: (ProjectEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onCreateProject,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Create Project", color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        if (projects.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Folder,
                title = "No projects yet",
                description = "Group related tasks into projects with start and target dates.",
                compact = true,
            )
        } else {
            projects.forEach { proj ->
                val linkedTasks = allTasks.filter { t ->
                    proj.taskIds.contains(t.id.toString()) || proj.taskIds.contains(t.task)
                }
                val done = linkedTasks.count { it.isCompleted }
                val progress = if (linkedTasks.isEmpty()) 0f else done.toFloat() / linkedTasks.size
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(proj.name, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                            Text(proj.status, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardPrimary)
                        }
                        if (proj.description.isNotBlank()) {
                            Text(proj.description, fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                        }
                        Text("${linkedTasks.size} task(s) · $done completed", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                        LinearProgressIndicator(
                            progress = { progress },
                            color = RhiviiColors.DashboardPrimary,
                            trackColor = RhiviiColors.DashboardBorder,
                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                        )
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onEditProject(proj) }) { Text("Edit", fontSize = 12.sp) }
                            TextButton(onClick = { onArchiveProject(proj) }) { Text(if (proj.status == "Archived") "Unarchive" else "Archive", fontSize = 12.sp) }
                            TextButton(onClick = { onDeleteProject(proj) }) { Text("Delete", fontSize = 12.sp, color = Color(0xFFD93025)) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanTaskDetailsDialog(
    task: ReminderEntity,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onToggleComplete: () -> Unit,
    onSnooze: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text(task.task, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category: ${inferPlanCategory(task)}", fontSize = 13.sp)
                Text("Priority: ${inferPlanPriority(task)}", fontSize = 13.sp)
                Text("Due: ${formatPlanDay(dayKeyFromMillis(task.scheduledAt))} at ${formatPlanTime(task.scheduledAt)}", fontSize = 13.sp)
                Text("Status: ${if (task.isCompleted) "Completed" else "Pending"}", fontSize = 13.sp)
                if (task.transcript.isNotBlank()) {
                    Text("Details: ${task.transcript}", fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) { Text("Edit", fontSize = 12.sp) }
                    OutlinedButton(onClick = onSnooze, modifier = Modifier.weight(1f)) { Text("Snooze", fontSize = 12.sp) }
                }
                Button(
                    onClick = onToggleComplete,
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                    modifier = Modifier.fillMaxWidth(),
                ) { Text(if (task.isCompleted) "Mark Incomplete" else "Mark Complete", color = Color.White) }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text("Close") } },
        dismissButton = { TextButton(onClick = onRequestDelete) { Text("Delete", color = Color(0xFFD93025)) } },
    )
}

@Composable
private fun AddPlanTaskDialog(
    defaultDayKey: String,
    projects: List<ProjectEntry>,
    onDismiss: () -> Unit,
    onSave: (
        title: String,
        description: String,
        scheduledAtMillis: Long,
        repeatFrequency: String,
        notify: Boolean,
        priority: String,
        projectId: String?,
    ) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Work") }
    var priority by remember { mutableStateOf("Medium") }
    var repeat by remember { mutableStateOf("Doesn't repeat") }
    var notify by remember { mutableStateOf(true) }
    var selectedProjectId by remember { mutableStateOf<String?>(null) }

    val initialCal = remember(defaultDayKey) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        Calendar.getInstance().apply {
            time = runCatching { sdf.parse(defaultDayKey) }.getOrNull() ?: Date()
            set(Calendar.HOUR_OF_DAY, 10)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
        }
    }
    var scheduledMillis by remember { mutableLongStateOf(initialCal.timeInMillis) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text("Add Task", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Task title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (optional)") }, maxLines = 3, modifier = Modifier.fillMaxWidth())

                Text("Category", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PlanCategories.filterNot { it == "All" }.forEach { c ->
                        val active = category == c
                        Surface(
                            onClick = { category = c },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) { Text(c, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)) }
                    }
                }

                Text("Priority", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskPriorities.forEach { p ->
                        val active = priority == p
                        Surface(
                            onClick = { priority = p },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            modifier = Modifier.weight(1f),
                        ) { Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 7.dp)) { Text(p, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary) } }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            DatePickerDialog(context, { _, y, m, d ->
                                cal.set(y, m, d)
                                scheduledMillis = cal.timeInMillis
                            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(formatPlanDay(dayKeyFromMillis(scheduledMillis)), fontSize = 11.5.sp, maxLines = 1) }

                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                            TimePickerDialog(context, { _, h, m ->
                                cal.set(Calendar.HOUR_OF_DAY, h)
                                cal.set(Calendar.MINUTE, m)
                                scheduledMillis = cal.timeInMillis
                            }, cal.get(Calendar.HOUR_OF_DAY), cal.get(Calendar.MINUTE), false).show()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(formatPlanTime(scheduledMillis), fontSize = 11.5.sp, maxLines = 1) }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TaskRepeats.forEach { r ->
                        val active = repeat == r
                        Surface(
                            onClick = { repeat = r },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) { Text(r, fontSize = 11.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }

                if (projects.isNotEmpty()) {
                    Text("Project (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        projects.forEach { proj ->
                            val active = selectedProjectId == proj.id
                            Surface(
                                onClick = { selectedProjectId = if (active) null else proj.id },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) { Text(proj.name, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Reminder notification", fontSize = 12.5.sp)
                    Switch(checked = notify, onCheckedChange = { notify = it }, colors = SwitchDefaults.colors(checkedTrackColor = RhiviiColors.DashboardPrimary))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    val fullDesc = buildString {
                        append("Category: $category | Priority: $priority")
                        if (description.isNotBlank()) append(" | ${description.trim()}")
                    }
                    onSave(title.trim(), fullDesc, scheduledMillis, repeat, notify, priority, selectedProjectId)
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save Task", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun ProjectEditorDialog(
    initial: ProjectEntry?,
    defaultStartDate: String,
    allTasks: List<ReminderEntity>,
    onDismiss: () -> Unit,
    onSave: (ProjectEntry) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var description by remember { mutableStateOf(initial?.description ?: "") }
    var startDate by remember { mutableStateOf(initial?.startDate ?: defaultStartDate) }
    var targetDate by remember { mutableStateOf(initial?.targetDate ?: "") }
    var selectedTaskIds by remember { mutableStateOf(initial?.taskIds ?: emptySet()) }

    fun pickDate(current: String, onPicked: (String) -> Unit) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(current) }.getOrNull() ?: Date()
        DatePickerDialog(context, { _, y, m, d ->
            cal.set(y, m, d)
            onPicked(sdf.format(cal.time))
        }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH), cal.get(Calendar.DAY_OF_MONTH)).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text(if (initial == null) "Create Project" else "Edit Project", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Project name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, maxLines = 3, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickDate(startDate) { startDate = it } }, modifier = Modifier.weight(1f)) {
                        Text("Start: ${formatPlanDay(startDate)}", fontSize = 11.5.sp, maxLines = 1)
                    }
                    OutlinedButton(onClick = { pickDate(targetDate.ifBlank { startDate }) { targetDate = it } }, modifier = Modifier.weight(1f)) {
                        Text(if (targetDate.isBlank()) "Target Date" else "Target: ${formatPlanDay(targetDate)}", fontSize = 11.5.sp, maxLines = 1)
                    }
                }
                if (allTasks.isNotEmpty()) {
                    Text("Associate Tasks", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                    allTasks.take(8).forEach { t ->
                        val key = t.id.toString()
                        val checked = selectedTaskIds.contains(key) || selectedTaskIds.contains(t.task)
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = checked,
                                onCheckedChange = { c ->
                                    selectedTaskIds = if (c) selectedTaskIds + key else selectedTaskIds - key - t.task
                                },
                                colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary),
                            )
                            Text(t.task, fontSize = 13.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: ProjectEntry(name = name.trim())).copy(
                            name = name.trim(),
                            description = description.trim(),
                            startDate = startDate,
                            targetDate = targetDate,
                            taskIds = selectedTaskIds,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save Project", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
