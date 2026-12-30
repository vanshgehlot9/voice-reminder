package com.voicereminder.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material.icons.rounded.DragHandle
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.R
import com.voicereminder.ui.components.RhiviiCalendarPreview
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import java.util.UUID

private enum class TaskRepeatOption(val label: String) {
    NONE("Doesn't repeat"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKENDS("Weekends"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM("Custom"),
}

private enum class TaskPriorityOption(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
}

private enum class TaskReminderMode(val label: String, val icon: ImageVector) {
    NOTIFICATION("Notification", Icons.Outlined.NotificationsActive),
    VOICE("Voice", Icons.Outlined.RecordVoiceOver),
    VIBRATION("Vibration", Icons.Outlined.Vibration),
}

private data class SubtaskDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val completed: Boolean = false,
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewTaskScreen(
    onBack: () -> Unit,
    onCreateTask: (
        title: String,
        description: String,
        scheduledAtMillis: Long,
        repeatFrequency: String,
        notify: Boolean,
        priority: String,
    ) -> Unit,
) {
    val context = LocalContext.current
    val initialCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 2)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }

    // Deadline controls
    var deadlineEnabled by rememberSaveable { mutableStateOf(true) }
    var year by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var month by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var dayOfMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var hourOfDay by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }

    // Repeat controls
    var selectedRepeat by rememberSaveable { mutableStateOf(TaskRepeatOption.NONE) }
    var customIntervalDays by rememberSaveable { mutableIntStateOf(2) }
    var hasCustomEndDate by rememberSaveable { mutableStateOf(false) }
    var customEndYear by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var customEndMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var customEndDay by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }

    // Subtasks
    val subtasks = remember { mutableStateListOf<SubtaskDraft>() }
    var newSubtaskInput by remember { mutableStateOf("") }

    // Priority & Category
    var selectedPriority by rememberSaveable { mutableStateOf(TaskPriorityOption.MEDIUM) }
    var selectedCategory by rememberSaveable { mutableStateOf("Work") }
    var customCategories by rememberSaveable { mutableStateOf(listOf<String>()) }
    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    // Optional reminder
    var reminderEnabled by rememberSaveable { mutableStateOf(false) }
    var remYear by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var remMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var remDay by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var remHour by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var remMinute by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }
    var reminderMode by rememberSaveable { mutableStateOf(TaskReminderMode.NOTIFICATION) }

    var titleError by remember { mutableStateOf<String?>(null) }
    var deadlineError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    val deadlineMillis = remember(year, month, dayOfMonth, hourOfDay, minute) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, month)
            set(Calendar.DAY_OF_MONTH, dayOfMonth)
            set(Calendar.HOUR_OF_DAY, hourOfDay)
            set(Calendar.MINUTE, minute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val reminderMillis = remember(remYear, remMonth, remDay, remHour, remMinute) {
        Calendar.getInstance().apply {
            set(Calendar.YEAR, remYear)
            set(Calendar.MONTH, remMonth)
            set(Calendar.DAY_OF_MONTH, remDay)
            set(Calendar.HOUR_OF_DAY, remHour)
            set(Calendar.MINUTE, remMinute)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
    }

    val dateDisplay = remember(deadlineMillis) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(deadlineMillis))
    }
    val timeDisplay = remember(deadlineMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(deadlineMillis))
    }
    val remDateDisplay = remember(reminderMillis) {
        SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(reminderMillis))
    }
    val remTimeDisplay = remember(reminderMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(reminderMillis))
    }
    val tzLabel = remember { TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT) }

    val allCategories = remember(customCategories) {
        (listOf("Study", "Work", "Health", "Travel", "Personal") + customCategories).distinct()
    }

    val completedSubtasks = subtasks.count { it.completed }
    val subtaskProgress = if (subtasks.isEmpty()) 0f else completedSubtasks.toFloat() / subtasks.size.toFloat()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .imePadding(),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(Modifier.height(4.dp))

            // 1. Header
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RhiviiColors.DeepCharcoal,
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                        contentDescription = "RHIVII",
                        modifier = Modifier.size(24.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(6.dp))
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_wordmark_transparent_charcoal),
                        contentDescription = null,
                        modifier = Modifier
                            .height(18.dp)
                            .width(54.dp),
                        contentScale = ContentScale.Fit,
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "New Task",
                            style = TextStyle(
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 29.sp,
                                fontWeight = FontWeight.Bold,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                        )
                        Spacer(Modifier.height(4.dp))
                        Spacer(Modifier.height(4.dp))
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(RhiviiColors.SecondaryCream),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckBox,
                            contentDescription = null,
                            tint = RhiviiColors.PrimaryOrange,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // 2. Task Title
            TaskFormCard(label = "Task Title", trailing = "${title.length}/80") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, if (titleError != null) Color(0xFFD93025) else RhiviiColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(modifier = Modifier.weight(1f)) {
                            if (title.isEmpty()) {
                                Text(
                                    text = "e.g. Finish IR assignment, Book hotel, Gym workout",
                                    color = RhiviiColors.TextMuted,
                                    fontSize = 14.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = title,
                                onValueChange = {
                                    if (it.length <= 80) {
                                        title = it
                                        titleError = null
                                    }
                                },
                                singleLine = true,
                                textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 14.5.sp, fontWeight = FontWeight.Medium),
                                cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        if (title.isNotEmpty()) {
                            IconButton(onClick = { title = "" }, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear title", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
                titleError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }
            }

            // 3. Description
            TaskFormCard(label = "Description (Optional)") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(80.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (description.isEmpty()) {
                            Text("Add details, steps, links or notes...", color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
                        }
                        BasicTextField(
                            value = description,
                            onValueChange = { description = it },
                            textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp, lineHeight = 19.sp),
                            cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }

            // 4. Due Date & Time (Deadline Card)
            TaskFormCard(label = "Deadline", trailing = if (deadlineEnabled) tzLabel else "No due date") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Set due date & time",
                        fontSize = 13.5.sp,
                        color = RhiviiColors.DeepCharcoal,
                    )
                    Switch(
                        checked = deadlineEnabled,
                        onCheckedChange = {
                            deadlineEnabled = it
                            deadlineError = null
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                    )
                }

                AnimatedVisibility(visible = deadlineEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        val taskDayKey = remember(year, month, dayOfMonth) {
                            String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                        }
                        RhiviiCalendarPreview(
                            selectedDayKey = taskDayKey,
                            disableFutureDates = false,
                            onSelectDay = { newKey ->
                                val parts = newKey.split("-")
                                if (parts.size == 3) {
                                    year = parts[0].toIntOrNull() ?: year
                                    month = (parts[1].toIntOrNull() ?: (month + 1)) - 1
                                    dayOfMonth = parts[2].toIntOrNull() ?: dayOfMonth
                                    deadlineError = null
                                }
                            },
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = {
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d -> year = y; month = m; dayOfMonth = d; deadlineError = null },
                                        year, month, dayOfMonth,
                                    ).show()
                                },
                                modifier = Modifier.weight(1.25f),
                                shape = RoundedCornerShape(14.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, contentDescription = "Pick date", tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
                                    Text(dateDisplay, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DeepCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }

                            Surface(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, min -> hourOfDay = h; minute = min; deadlineError = null },
                                        hourOfDay, minute, false,
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(14.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(Icons.Outlined.Schedule, contentDescription = "Pick time", tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(19.dp))
                                    Text(timeDisplay, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DeepCharcoal)
                                }
                            }
                        }
                        deadlineError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }
                    }
                }
            }

            // 5. Repeat Scheduling
            TaskFormCard(label = "Repeat", leadingIcon = Icons.Outlined.Repeat) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    TaskRepeatOption.entries.forEach { option ->
                        val active = selectedRepeat == option
                        Surface(
                            onClick = { selectedRepeat = option },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = option.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = selectedRepeat == TaskRepeatOption.CUSTOM) {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Every", fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal)
                            listOf(2, 3, 5, 10).forEach { days ->
                                val active = customIntervalDays == days
                                Surface(
                                    onClick = { customIntervalDays = days },
                                    shape = RoundedCornerShape(50),
                                    color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                ) {
                                    Text(
                                        text = "$days days",
                                        fontSize = 11.5.sp,
                                        color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text("Optional end date", fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal)
                            Switch(
                                checked = hasCustomEndDate,
                                onCheckedChange = { hasCustomEndDate = it },
                                colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                            )
                        }
                        if (hasCustomEndDate) {
                            OutlinedButton(
                                onClick = {
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d -> customEndYear = y; customEndMonth = m; customEndDay = d },
                                        customEndYear, customEndMonth, customEndDay,
                                    ).show()
                                },
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Text("Ends: $customEndDay/${customEndMonth + 1}/$customEndYear", color = RhiviiColors.DeepCharcoal, fontSize = 12.5.sp)
                            }
                        }
                    }
                }
            }

            // 6. Subtasks Section
            TaskFormCard(
                label = "Subtasks",
                trailing = if (subtasks.isEmpty()) "Optional" else "$completedSubtasks/${subtasks.size}",
            ) {
                if (subtasks.isNotEmpty()) {
                    // Automatic progress bar
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .background(RhiviiColors.SecondaryCream),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(subtaskProgress.coerceIn(0f, 1f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(50))
                                .background(RhiviiColors.PrimaryOrange),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        subtasks.forEachIndexed { idx, item ->
                            var dragDelta by remember { mutableFloatStateOf(0f) }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 6.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DragHandle,
                                        contentDescription = "Reorder subtask",
                                        tint = RhiviiColors.TextMuted,
                                        modifier = Modifier
                                            .size(20.dp)
                                            .pointerInput(item.id, subtasks.size) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragEnd = { dragDelta = 0f },
                                                    onDragCancel = { dragDelta = 0f },
                                                    onDrag = { change, dragAmount ->
                                                        change.consume()
                                                        dragDelta += dragAmount.y
                                                        if (dragDelta > 44f && idx < subtasks.lastIndex) {
                                                            val moved = subtasks.removeAt(idx)
                                                            subtasks.add(idx + 1, moved)
                                                            dragDelta = 0f
                                                        } else if (dragDelta < -44f && idx > 0) {
                                                            val moved = subtasks.removeAt(idx)
                                                            subtasks.add(idx - 1, moved)
                                                            dragDelta = 0f
                                                        }
                                                    },
                                                )
                                            },
                                    )
                                    Checkbox(
                                        checked = item.completed,
                                        onCheckedChange = { checked ->
                                            subtasks[idx] = item.copy(completed = checked)
                                        },
                                        colors = CheckboxDefaults.colors(
                                            checkedColor = RhiviiColors.PrimaryOrange,
                                            uncheckedColor = RhiviiColors.TextMuted,
                                        ),
                                    )
                                    BasicTextField(
                                        value = item.title,
                                        onValueChange = { updated ->
                                            subtasks[idx] = item.copy(title = updated)
                                        },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            fontSize = 13.5.sp,
                                            color = if (item.completed) RhiviiColors.TextMuted else RhiviiColors.DeepCharcoal,
                                            textDecoration = if (item.completed) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                        modifier = Modifier.weight(1f),
                                    )
                                    IconButton(
                                        onClick = { subtasks.removeAt(idx) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Filled.Close, contentDescription = "Delete subtask", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }

                // Add Subtask row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        color = RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Box(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                            if (newSubtaskInput.isEmpty()) {
                                Text("Add a subtask step...", color = RhiviiColors.TextMuted, fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = newSubtaskInput,
                                onValueChange = { newSubtaskInput = it },
                                singleLine = true,
                                textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp),
                                cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            val clean = newSubtaskInput.trim()
                            if (clean.isNotEmpty()) {
                                subtasks.add(SubtaskDraft(title = clean))
                                newSubtaskInput = ""
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        color = RhiviiColors.SecondaryCream,
                        border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Add Subtask", tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(16.dp))
                            Text("Add Subtask", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                        }
                    }
                }
            }

            // 7. Priority
            TaskFormCard(label = "Priority") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    TaskPriorityOption.entries.forEach { p ->
                        val active = selectedPriority == p
                        Surface(
                            onClick = { selectedPriority = p },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = p.label,
                                fontSize = 13.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 9.dp),
                            )
                        }
                    }
                }
            }

            // 8. Category
            TaskFormCard(label = "Category") {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    allCategories.forEach { cat ->
                        val active = selectedCategory == cat
                        val icon = when (cat.lowercase()) {
                            "study" -> Icons.Outlined.School
                            "work" -> Icons.Outlined.WorkOutline
                            "health" -> Icons.Outlined.FitnessCenter
                            "travel" -> Icons.Outlined.Flight
                            else -> Icons.Outlined.Person
                        }
                        Surface(
                            onClick = { selectedCategory = cat },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(icon, contentDescription = null, tint = if (active) Color.White else RhiviiColors.PrimaryOrange, modifier = Modifier.size(15.dp))
                                Text(cat, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = if (active) Color.White else RhiviiColors.DeepCharcoal)
                            }
                        }
                    }

                    Surface(
                        onClick = { showNewCategoryDialog = true },
                        shape = RoundedCornerShape(50),
                        color = RhiviiColors.SecondaryCream,
                        border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = "Custom category", tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(15.dp))
                            Text("Custom", fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal)
                        }
                    }
                }
            }

            // 9. Optional Reminder
            TaskFormCard(label = "Task Reminder", leadingIcon = Icons.Outlined.NotificationsActive) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Get a reminder for this task",
                        fontSize = 13.5.sp,
                        color = RhiviiColors.DeepCharcoal,
                    )
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { enabled ->
                            reminderEnabled = enabled
                            if (enabled &&
                                Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                        },
                        colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                    )
                }

                AnimatedVisibility(visible = reminderEnabled) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Surface(
                                onClick = {
                                    DatePickerDialog(
                                        context,
                                        { _, y, m, d -> remYear = y; remMonth = m; remDay = d },
                                        remYear, remMonth, remDay,
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.CalendarMonth, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                                    Text(remDateDisplay, fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal)
                                }
                            }
                            Surface(
                                onClick = {
                                    TimePickerDialog(
                                        context,
                                        { _, h, min -> remHour = h; remMinute = min },
                                        remHour, remMinute, false,
                                    ).show()
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(Icons.Outlined.Schedule, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                                    Text(remTimeDisplay, fontSize = 12.5.sp, color = RhiviiColors.DeepCharcoal)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            TaskReminderMode.entries.forEach { mode ->
                                val active = reminderMode == mode
                                Surface(
                                    onClick = { reminderMode = mode },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) RhiviiColors.SecondaryCream else RhiviiColors.WarmIvory,
                                    border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center,
                                    ) {
                                        Icon(mode.icon, null, tint = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(mode.label, fontSize = 11.sp, color = RhiviiColors.DeepCharcoal, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // ── Bottom Create Task CTA ──────────────────────────────────────────
        Surface(
            color = RhiviiColors.WarmIvory,
            shadowElevation = 6.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Button(
                onClick = {
                    if (isSubmitting) return@Button
                    val cleanTitle = title.trim()
                    if (cleanTitle.isEmpty()) {
                        titleError = "Please enter a task title."
                        return@Button
                    }
                    if (deadlineEnabled && deadlineMillis <= System.currentTimeMillis() - 60_000L) {
                        deadlineError = "Please select a future due date and time."
                        return@Button
                    }
                    isSubmitting = true
                    val repeatLabel = when (selectedRepeat) {
                        TaskRepeatOption.NONE -> "Once"
                        TaskRepeatOption.CUSTOM -> "Every $customIntervalDays days" +
                            if (hasCustomEndDate) " until $customEndDay/${customEndMonth + 1}/$customEndYear" else ""
                        else -> selectedRepeat.label
                    }
                    val fullDesc = buildString {
                        if (description.isNotBlank()) append(description.trim())
                        if (subtasks.isNotEmpty()) {
                            if (isNotEmpty()) append(" · ")
                            append("Subtasks ($completedSubtasks/${subtasks.size}): ")
                            append(subtasks.joinToString(", ") { if (it.completed) "[x] ${it.title}" else "[ ] ${it.title}" })
                        }
                        if (isNotEmpty()) append(" · ")
                        append("Category: $selectedCategory")
                        if (!deadlineEnabled) append(" · No deadline")
                        if (reminderEnabled) append(" · Alert: ${reminderMode.label}")
                    }
                    val finalMillis = when {
                        reminderEnabled -> reminderMillis
                        deadlineEnabled -> deadlineMillis
                        else -> System.currentTimeMillis() + 86_400_000L
                    }
                    onCreateTask(
                        cleanTitle,
                        fullDesc,
                        finalMillis,
                        repeatLabel,
                        reminderEnabled,
                        selectedPriority.label,
                    )
                    showSuccessDialog = true
                },
                enabled = !isSubmitting,
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(52.dp),
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                } else {
                    Text(
                        text = "Create Task",
                        color = Color.White,
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.SemiBold,
                    )
                }
            }
        }
    }

    if (showNewCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showNewCategoryDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Custom Category", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newCategoryInput,
                    onValueChange = { newCategoryInput = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Reading, Chores") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val cleaned = newCategoryInput.trim()
                        if (cleaned.isNotEmpty()) {
                            customCategories = customCategories + cleaned
                            selectedCategory = cleaned
                        }
                        newCategoryInput = ""
                        showNewCategoryDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Add", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showNewCategoryDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showSuccessDialog) {
        AlertDialog(
            onDismissRequest = {
                showSuccessDialog = false
                onBack()
            },
            containerColor = RhiviiColors.SurfaceWhite,
            icon = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(RhiviiColors.SecondaryCream),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Check, contentDescription = null, tint = RhiviiColors.PrimaryOrange)
                }
            },
            title = {
                Text(
                    text = "Task Created",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                )
            },
            text = {
                Text(
                    text = "\"${title.trim()}\" has been added to your tasks.",
                    color = RhiviiColors.TextSecondary,
                    fontSize = 14.sp,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessDialog = false
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) {
                    Text("Done", color = Color.White)
                }
            },
        )
    }
}

@Composable
private fun TaskFormCard(
    label: String,
    trailing: String? = null,
    leadingIcon: ImageVector? = null,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (leadingIcon != null) {
                        Icon(leadingIcon, contentDescription = null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(16.dp))
                    }
                    Text(
                        text = label,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.DeepCharcoal,
                    )
                }
                if (trailing != null) {
                    Text(
                        text = trailing,
                        fontSize = 11.5.sp,
                        color = RhiviiColors.TextMuted,
                    )
                }
            }
            content()
        }
    }
}
