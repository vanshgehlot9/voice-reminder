package com.voicereminder.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.LaptopMac
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.data.ReminderEntity
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.components.RhiviiCalendarPreview
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val CalPaperBg = Color(0xFFFFFFFF)
private val CalCardWhite = Color(0xFFFFFFFF)
private val CalOrange = Color(0xFFC96A2E)
private val CalOrangeSoft = Color(0xFFE9B17E)
private val CalTextPrimary = Color(0xFF302820)
private val CalTextSecondary = Color(0xFF786C63)
private val CalBorder = Color(0xFFEAE6E1)
private val CalCompletedGreen = Color(0xFF39A957)

private data class CategoryVisualStyle(
    val icon: ImageVector,
    val tintBg: Color,
    val iconTint: Color,
)

private fun reminderCategoryStyle(item: ReminderEntity): CategoryVisualStyle {
    val text = "${item.task} ${item.transcript}".lowercase()
    return when {
        text.contains("vitamin") || text.contains("medicine") || text.contains("pill") || text.contains("tablet") ->
            CategoryVisualStyle(Icons.Outlined.Medication, Color(0xFFFDF0E6), CalOrange)
        text.contains("project") || text.contains("work") || text.contains("report") || text.contains("meeting") ->
            CategoryVisualStyle(Icons.Outlined.LaptopMac, Color(0xFFFAF3EC), CalOrange)
        text.contains("workout") || text.contains("gym") || text.contains("run") || text.contains("exercise") ->
            CategoryVisualStyle(Icons.Outlined.FitnessCenter, Color(0xFFF5F1F8), Color(0xFF6B538C))
        text.contains("study") || text.contains("dbms") || text.contains("revision") || text.contains("exam") ->
            CategoryVisualStyle(Icons.AutoMirrored.Outlined.MenuBook, Color(0xFFFDF6E7), Color(0xFFC27C1A))
        text.contains("prayer") || text.contains("mantra") || text.contains("chant") || text.contains("meditat") ->
            CategoryVisualStyle(Icons.Outlined.SelfImprovement, Color(0xFFFCEEEB), Color(0xFFC45B43))
        else ->
            CategoryVisualStyle(Icons.Outlined.NotificationsActive, Color(0xFFFAF5F0), CalOrange)
    }
}

private fun reminderDayKey(millis: Long): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(millis))

private fun todayDayKey(): String =
    SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

private fun formatMonthYear(dayKey: String): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    return SimpleDateFormat("MMMM yyyy", Locale.getDefault()).format(d)
}

private fun shiftMonthDayKey(dayKey: String, deltaMonths: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    cal.add(Calendar.MONTH, deltaMonths)
    return sdf.format(cal.time)
}

private fun mondayOfWeek(dayKey: String): Calendar {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    cal.firstDayOfWeek = Calendar.MONDAY
    while (cal.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
        cal.add(Calendar.DAY_OF_YEAR, -1)
    }
    return cal
}

private data class CalendarVoiceReminderDraft(
    val title: String,
    val dayKey: String,
    val timeLabel: String,
    val scheduledMillis: Long,
    val repeat: String,
)

private fun parseSpokenReminder(rawSpeech: String, fallbackDayKey: String): CalendarVoiceReminderDraft {
    val lower = rawSpeech.lowercase(Locale.getDefault())
    val sdfDay = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdfDay.parse(fallbackDayKey) }.getOrNull() ?: Date()

    if (lower.contains("tomorrow")) {
        cal.time = Date()
        cal.add(Calendar.DAY_OF_YEAR, 1)
    } else if (lower.contains("today")) {
        cal.time = Date()
    }

    val timeRegex = Regex("""(\d{1,2})(?::(\d{2}))?\s*(am|pm)""", RegexOption.IGNORE_CASE)
    val match = timeRegex.find(rawSpeech)
    var hour24 = 9
    var minute = 0
    if (match != null) {
        val h = match.groupValues[1].toIntOrNull() ?: 9
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val amPm = match.groupValues[3].lowercase(Locale.US)
        hour24 = when {
            amPm == "pm" && h < 12 -> h + 12
            amPm == "am" && h == 12 -> 0
            else -> h
        }
        minute = m.coerceIn(0, 59)
    }
    cal.set(Calendar.HOUR_OF_DAY, hour24)
    cal.set(Calendar.MINUTE, minute)
    cal.set(Calendar.SECOND, 0)
    cal.set(Calendar.MILLISECOND, 0)

    val repeat = when {
        lower.contains("every day") || lower.contains("daily") -> "Daily"
        lower.contains("every week") || lower.contains("weekly") -> "Weekly"
        else -> "Doesn't repeat"
    }

    val cleanedTitle = rawSpeech
        .replace(Regex("(?i)remind me to "), "")
        .replace(Regex("(?i)\\b(today|tomorrow|every day|daily|weekly)\\b"), "")
        .replace(timeRegex, "")
        .replace(Regex("(?i)\\bat\\s*$"), "")
        .trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        .ifBlank { "Reminder" }

    return CalendarVoiceReminderDraft(
        title = cleanedTitle,
        dayKey = sdfDay.format(cal.time),
        timeLabel = SimpleDateFormat("h:mm a", Locale.getDefault()).format(cal.time),
        scheduledMillis = cal.timeInMillis,
        repeat = repeat,
    )
}

@Composable
fun RemindersScreen(
    reminders: List<ReminderEntity>,
    uiState: HomeUiState,
    onBack: () -> Unit,
    onOpenDetail: (ReminderEntity) -> Unit,
    onOpenNewReminder: (() -> Unit)? = null,
    onComplete: (ReminderEntity) -> Unit,
    onRestore: (ReminderEntity) -> Unit = {},
    onSnooze: (ReminderEntity) -> Unit,
    onReschedule: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    onCreateManualReminder: (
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
    onAttachFile: () -> Unit = {},
    onCaptureDocument: () -> Unit = {},
    onOpenCamera: () -> Unit = {},
    onSubmitText: (String) -> Unit,
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var selectedDayKey by rememberSaveable { mutableStateOf(todayDayKey()) }
    var showMonthCalendarDialog by remember { mutableStateOf(false) }
    var showVoicePanel by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.recordingState) {
        if (uiState.recordingState is RecordingState.Success) {
            snackbarHostState.showSnackbar("Reminder saved", duration = SnackbarDuration.Short)
            onDismissState()
        } else if (uiState.recordingState is RecordingState.Error) {
            snackbarHostState.showSnackbar((uiState.recordingState as RecordingState.Error).message, duration = SnackbarDuration.Short)
            onDismissState()
        }
    }

    val allScheduled = remember(reminders) {
        reminders.filter { it.scheduledAt > 0L }
    }
    val datesWithReminders = remember(allScheduled) {
        allScheduled.map { reminderDayKey(it.scheduledAt) }.toSet()
    }
    val dayReminders = remember(allScheduled, selectedDayKey) {
        allScheduled
            .filter { reminderDayKey(it.scheduledAt) == selectedDayKey }
            .sortedBy { it.scheduledAt }
    }

    Scaffold(
        containerColor = CalPaperBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingActionButton(
                    onClick = { showVoicePanel = true },
                    shape = CircleShape,
                    containerColor = CalCardWhite,
                    contentColor = CalOrange,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier.size(50.dp),
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Voice reminder", modifier = Modifier.size(24.dp))
                }
                FloatingActionButton(
                    onClick = { onOpenNewReminder?.invoke() },
                    shape = CircleShape,
                    containerColor = CalOrange,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.size(54.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add reminder", modifier = Modifier.size(24.dp))
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(CalPaperBg),
        ) {
            // Subtle paper texture
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 28.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    var x = ((y.toInt() % 2) * (step * 0.5f))
                    while (x < size.width) {
                        drawCircle(
                            color = CalTextPrimary.copy(alpha = 0.016f),
                            radius = 0.8.dp.toPx(),
                            center = Offset(x, y),
                        )
                        x += step
                    }
                    y += step
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize(),
            ) {
                // ── 2. Header & Month Selector ──────────────────────────────────
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CalTextPrimary)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { selectedDayKey = shiftMonthDayKey(selectedDayKey, -1) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month", tint = CalTextPrimary)
                        }
                        Surface(
                            onClick = { showMonthCalendarDialog = true },
                            shape = RoundedCornerShape(50),
                            color = CalCardWhite,
                            border = BorderStroke(1.dp, CalBorder),
                        ) {
                            Text(
                                text = formatMonthYear(selectedDayKey),
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 16.sp,
                                color = CalTextPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp),
                            )
                        }
                        IconButton(
                            onClick = { selectedDayKey = shiftMonthDayKey(selectedDayKey, 1) },
                            modifier = Modifier.size(32.dp),
                        ) {
                            Icon(Icons.Filled.ChevronRight, contentDescription = "Next month", tint = CalTextPrimary)
                        }
                    }

                    IconButton(onClick = { showMonthCalendarDialog = true }, modifier = Modifier.size(40.dp)) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Full monthly calendar", tint = CalTextPrimary)
                    }
                }

                // ── Shared User-Configurable Calendar Preview (Week / Month / Compact) ──
                Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                    RhiviiCalendarPreview(
                        selectedDayKey = selectedDayKey,
                        indicatorDayKeys = datesWithReminders,
                        disableFutureDates = false,
                        onSelectDay = { selectedDayKey = it },
                    )
                }

                Spacer(Modifier.height(10.dp))

                // ── 3. Daily Reminder Timeline ──────────────────────────────────
                val upcomingOtherDays = remember(allScheduled, selectedDayKey) {
                    allScheduled
                        .filter { !it.isCompleted && reminderDayKey(it.scheduledAt) != selectedDayKey }
                        .sortedBy { it.scheduledAt }
                }
                if (dayReminders.isEmpty()) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 104.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        item {
                            EmptyStateView(
                                icon = Icons.Outlined.NotificationsActive,
                                title = "No reminders for this day",
                                description = "Tap the microphone to add a reminder by voice, or + to schedule manually.",
                                primaryActionLabel = "Voice Reminder",
                                onPrimaryAction = { showVoicePanel = true },
                                secondaryActionLabel = "Add Manually",
                                onSecondaryAction = { onOpenNewReminder?.invoke() },
                                compact = true,
                            )
                        }
                        if (upcomingOtherDays.isNotEmpty()) {
                            item {
                                Text(
                                    text = "Upcoming Reminders (${upcomingOtherDays.size})",
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = CalTextPrimary,
                                    modifier = Modifier.padding(top = 8.dp),
                                )
                            }
                            itemsIndexed(upcomingOtherDays.take(10), key = { _, item -> "up_${item.id}" }) { _, item ->
                                val dateFmt = remember { SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault()) }
                                Surface(
                                    onClick = {
                                        selectedDayKey = reminderDayKey(item.scheduledAt)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    color = CalCardWhite,
                                    border = BorderStroke(1.dp, CalBorder),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = item.task,
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 14.sp,
                                                color = CalTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                            Text(
                                                text = dateFmt.format(Date(item.scheduledAt)),
                                                fontSize = 12.sp,
                                                color = CalOrange,
                                            )
                                        }
                                        Icon(
                                            Icons.Filled.ChevronRight,
                                            contentDescription = "Jump to date",
                                            tint = CalTextSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                    ) {
                        itemsIndexed(dayReminders, key = { _, item -> item.id }) { idx, item ->
                            TimelineReminderRow(
                                item = item,
                                isLast = idx == dayReminders.lastIndex,
                                onToggleComplete = {
                                    if (item.isCompleted) onRestore(item) else onComplete(item)
                                },
                                onClick = { onOpenDetail(item) },
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Full Monthly Calendar Dialog ────────────────────────────────────────────
    if (showMonthCalendarDialog) {
        MonthlyCalendarDialog(
            selectedDayKey = selectedDayKey,
            datesWithReminders = datesWithReminders,
            onDismiss = { showMonthCalendarDialog = false },
            onSelectDate = { day ->
                selectedDayKey = day
                showMonthCalendarDialog = false
            },
        )
    }

    // ── Voice Reminder Recording & Confirmation Panel ───────────────────────────
    if (showVoicePanel) {
        VoiceReminderCaptureDialog(
            selectedDayKey = selectedDayKey,
            onDismiss = { showVoicePanel = false },
            onConfirmSave = { parsed ->
                onCreateManualReminder(
                    parsed.title,
                    "Voice reminder",
                    parsed.scheduledMillis,
                    parsed.repeat,
                    true,
                    "Medium",
                )
                selectedDayKey = parsed.dayKey
                showVoicePanel = false
                coroutineScope.launch { snackbarHostState.showSnackbar("Reminder added to ${parsed.dayKey}") }
            },
        )
    }
}

@Composable
private fun WeeklyCalendarStrip(
    selectedDayKey: String,
    datesWithReminders: Set<String>,
    onSelectDay: (String) -> Unit,
) {
    val sdfKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfDayName = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val sdfDayNum = remember { SimpleDateFormat("d", Locale.getDefault()) }
    val today = remember { todayDayKey() }

    val weekDays = remember(selectedDayKey) {
        val cal = mondayOfWeek(selectedDayKey)
        (0 until 7).map {
            val key = sdfKey.format(cal.time)
            val name = sdfDayName.format(cal.time)
            val num = sdfDayNum.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(key, name, num)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        weekDays.forEach { (key, dayName, dayNum) ->
            val isSelected = key == selectedDayKey
            val isToday = key == today
            val hasReminders = datesWithReminders.contains(key)

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { onSelectDay(key) },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = dayName.take(3),
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.5.sp,
                    fontWeight = if (isSelected || isToday) FontWeight.SemiBold else FontWeight.Normal,
                    color = when {
                        isSelected -> CalOrange
                        isToday -> CalOrange
                        else -> CalTextSecondary
                    },
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = if (isSelected) CalOrange else Color.Transparent,
                    border = if (!isSelected && isToday) BorderStroke(1.2.dp, CalOrange) else null,
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = dayNum,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = when {
                                isSelected -> Color.White
                                isToday -> CalOrange
                                else -> CalTextPrimary
                            },
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(if (hasReminders) CalOrange else Color.Transparent),
                )
            }
        }
    }
}

@Composable
private fun TimelineReminderRow(
    item: ReminderEntity,
    isLast: Boolean,
    onToggleComplete: () -> Unit,
    onClick: () -> Unit,
) {
    val style = remember(item.id, item.task) { reminderCategoryStyle(item) }
    val timeText = remember(item.scheduledAt) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(item.scheduledAt))
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
    ) {
        // Left: Time label
        Box(
            modifier = Modifier
                .width(66.dp)
                .padding(top = 18.dp),
            contentAlignment = Alignment.TopEnd,
        ) {
            Text(
                text = timeText,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                color = CalTextSecondary,
            )
        }

        // Center: Vertical timeline spine + orange dot
        Box(
            modifier = Modifier
                .width(24.dp)
                .fillMaxHeight(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Box(
                modifier = Modifier
                    .width(1.dp)
                    .fillMaxHeight()
                    .padding(bottom = if (isLast) 28.dp else 0.dp)
                    .background(CalBorder),
            )
            Box(
                modifier = Modifier
                    .padding(top = 21.dp)
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(CalOrange),
            )
        }

        // Right: Category-tinted reminder card
        Surface(
            onClick = onClick,
            shape = RoundedCornerShape(16.dp),
            color = style.tintBg,
            border = BorderStroke(1.dp, CalBorder),
            modifier = Modifier
                .weight(1f)
                .padding(bottom = 14.dp),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = style.icon,
                    contentDescription = null,
                    tint = style.iconTint,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.task,
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 15.sp,
                        color = if (item.isCompleted) CalTextSecondary else CalTextPrimary,
                        textDecoration = if (item.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val subtitle = item.transcript.takeIf {
                        it.isNotBlank() && !it.equals(item.task, ignoreCase = true)
                    }
                    if (!subtitle.isNullOrBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = subtitle,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.5.sp,
                            color = CalTextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                IconButton(onClick = onToggleComplete, modifier = Modifier.size(32.dp)) {
                    Icon(
                        imageVector = if (item.isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                        contentDescription = if (item.isCompleted) "Completed" else "Mark completed",
                        tint = if (item.isCompleted) CalCompletedGreen else CalTextSecondary.copy(alpha = 0.55f),
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun MonthlyCalendarDialog(
    selectedDayKey: String,
    datesWithReminders: Set<String>,
    onDismiss: () -> Unit,
    onSelectDate: (String) -> Unit,
) {
    val sdfKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    var viewingMonthDay by remember { mutableStateOf(selectedDayKey) }
    val today = remember { todayDayKey() }

    val monthCells = remember(viewingMonthDay) {
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdfKey.parse(viewingMonthDay) }.getOrNull() ?: Date()
        cal.set(Calendar.DAY_OF_MONTH, 1)
        val month = cal.get(Calendar.MONTH)
        val dayOfWeek = cal.get(Calendar.DAY_OF_WEEK)
        val leadingEmpty = (dayOfWeek - Calendar.MONDAY + 7) % 7
        val daysInMonth = cal.getActualMaximum(Calendar.DAY_OF_MONTH)
        val list = MutableList<String?>(leadingEmpty) { null }
        for (d in 1..daysInMonth) {
            cal.set(Calendar.DAY_OF_MONTH, d)
            list.add(sdfKey.format(cal.time))
        }
        while (list.size % 7 != 0) list.add(null)
        list
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = CalCardWhite,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = { viewingMonthDay = shiftMonthDayKey(viewingMonthDay, -1) }) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous month")
                }
                Text(
                    text = formatMonthYear(viewingMonthDay),
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                )
                IconButton(onClick = { viewingMonthDay = shiftMonthDayKey(viewingMonthDay, 1) }) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next month")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(modifier = Modifier.fillMaxWidth()) {
                    listOf("M", "T", "W", "T", "F", "S", "S").forEach { lbl ->
                        Text(lbl, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = CalTextSecondary)
                    }
                }
                monthCells.chunked(7).forEach { week ->
                    Row(modifier = Modifier.fillMaxWidth()) {
                        week.forEach { dayKey ->
                            if (dayKey == null) {
                                Spacer(Modifier.weight(1f).height(38.dp))
                            } else {
                                val selected = dayKey == selectedDayKey
                                val isToday = dayKey == today
                                val hasDot = datesWithReminders.contains(dayKey)
                                val dayNum = dayKey.takeLast(2).trimStart('0')
                                Column(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (selected) CalOrange else Color.Transparent)
                                        .clickable { onSelectDate(dayKey) }
                                        .padding(vertical = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                ) {
                                    Text(
                                        text = dayNum,
                                        fontSize = 13.sp,
                                        fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                        color = when {
                                            selected -> Color.White
                                            isToday -> CalOrange
                                            else -> CalTextPrimary
                                        },
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(4.dp)
                                            .clip(CircleShape)
                                            .background(if (hasDot) (if (selected) Color.White else CalOrange) else Color.Transparent),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = CalOrange) }
        },
    )
}

@Composable
private fun VoiceReminderCaptureDialog(
    selectedDayKey: String,
    onDismiss: () -> Unit,
    onConfirmSave: (CalendarVoiceReminderDraft) -> Unit,
) {
    val context = LocalContext.current
    var recState by remember { mutableStateOf("Ready") } // Ready | Recording | Paused | Stopped
    var elapsedSec by remember { mutableIntStateOf(0) }
    var waveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var transcript by remember { mutableStateOf("") }
    var editableTitle by remember { mutableStateOf("") }
    var parsedPreview by remember { mutableStateOf<CalendarVoiceReminderDraft?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var tempFile by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) errorMsg = "Microphone permission is needed to record voice reminders."
    }

    fun cleanup() {
        runCatching { recorder?.stop() }
        recorder?.release()
        recorder = null
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        tempFile?.let { runCatching { File(it).delete() } }
    }

    DisposableEffect(Unit) { onDispose { cleanup() } }

    LaunchedEffect(recState) {
        while (recState == "Recording") {
            delay(180L)
            val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            waveform = (waveform + (amp / 18000f).coerceIn(0.08f, 1f)).takeLast(32)
        }
    }
    LaunchedEffect(recState) {
        while (recState == "Recording") {
            delay(1000L)
            elapsedSec++
        }
    }

    fun startRecording() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        errorMsg = null
        runCatching {
            val f = File(context.cacheDir, "voice_rem_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            tempFile = f.absolutePath
            elapsedSec = 0
            waveform = emptyList()
            recState = "Recording"

            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                val sr = SpeechRecognizer.createSpeechRecognizer(context)
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {}
                    override fun onError(error: Int) {}
                    override fun onResults(results: Bundle?) {
                        val txt = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (txt.isNotBlank()) {
                            transcript = txt
                            val parsed = parseSpokenReminder(txt, selectedDayKey)
                            parsedPreview = parsed
                            editableTitle = parsed.title
                        }
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val txt = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (txt.isNotBlank()) transcript = txt
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }
                sr.startListening(intent)
                speechRecognizer = sr
            }
        }.onFailure {
            errorMsg = "Could not start recording."
            recState = "Ready"
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        containerColor = CalCardWhite,
        title = { Text("Voice Reminder", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Try: \"Remind me to call my father tomorrow at 7 PM\"",
                    fontSize = 12.sp,
                    color = CalTextSecondary,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(recState, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CalOrange)
                    Text(String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                Canvas(modifier = Modifier.fillMaxWidth().height(42.dp)) {
                    val bars = if (waveform.isEmpty()) List(20) { 0.1f } else waveform
                    val slotW = size.width / bars.size
                    val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                    bars.forEachIndexed { i, amp ->
                        val h = (size.height * amp).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = if (recState == "Recording") CalOrange else CalBorder,
                            topLeft = Offset(i * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }
                if (errorMsg != null) Text(errorMsg!!, fontSize = 12.sp, color = Color(0xFFD93025))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recState == "Ready" || recState == "Stopped") {
                        Button(onClick = { startRecording() }, colors = ButtonDefaults.buttonColors(containerColor = CalOrange), modifier = Modifier.weight(1f)) {
                            Icon(Icons.Outlined.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Record", color = Color.White)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    if (recState == "Recording") {
                                        runCatching { recorder?.pause() }
                                        recState = "Paused"
                                    } else {
                                        runCatching { recorder?.resume() }
                                        recState = "Recording"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(if (recState == "Paused") Icons.Filled.PlayArrow else Icons.Filled.Pause, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (recState == "Paused") "Resume" else "Pause", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                runCatching { recorder?.stop() }
                                recorder?.release()
                                recorder = null
                                runCatching { speechRecognizer?.stopListening() }
                                recState = "Stopped"
                                if (transcript.isNotBlank() && parsedPreview == null) {
                                    val p = parseSpokenReminder(transcript, selectedDayKey)
                                    parsedPreview = p
                                    editableTitle = p.title
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CalOrange),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Stop, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = {
                        transcript = it
                        val p = parseSpokenReminder(it, selectedDayKey)
                        parsedPreview = p
                        editableTitle = p.title
                    },
                    label = { Text("Recognised speech") },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth(),
                )

                parsedPreview?.let { p ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFFAF5F0),
                        border = BorderStroke(1.dp, CalBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Confirmation Preview", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = CalOrange)
                            OutlinedTextField(
                                value = editableTitle,
                                onValueChange = { editableTitle = it },
                                label = { Text("Title") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text("Date: ${p.dayKey} · Time: ${p.timeLabel} · Repeat: ${p.repeat}", fontSize = 12.sp, color = CalTextSecondary)
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = editableTitle.isNotBlank() && parsedPreview != null,
                onClick = {
                    val finalParsed = parsedPreview!!.copy(title = editableTitle.trim())
                    cleanup()
                    onConfirmSave(finalParsed)
                },
                colors = ButtonDefaults.buttonColors(containerColor = CalOrange),
            ) { Text("Save Reminder", color = Color.White) }
        },
        dismissButton = {
            TextButton(onClick = { cleanup(); onDismiss() }) { Text("Cancel", color = CalTextSecondary) }
        },
    )
}

@Composable
fun ReminderDetailScreen(
    reminder: ReminderEntity,
    onBack: () -> Unit,
    onSave: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
) {
    val context = LocalContext.current
    var title by remember(reminder.id) { mutableStateOf(reminder.task) }
    var notes by remember(reminder.id) { mutableStateOf(reminder.transcript) }
    var scheduledMillis by remember(reminder.id) { mutableStateOf(reminder.scheduledAt) }
    var isCompleted by remember(reminder.id) { mutableStateOf(reminder.isCompleted) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(CalPaperBg)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onBack, modifier = Modifier.size(40.dp)) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = CalTextPrimary)
            }
            Text(
                text = "Reminder Details",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                fontSize = 20.sp,
                color = CalTextPrimary,
            )
            TextButton(onClick = { showDeleteConfirm = true }) {
                Text("Delete", color = Color(0xFFD93025), fontWeight = FontWeight.SemiBold)
            }
        }

        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Description / Notes") },
            maxLines = 4,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                    android.app.DatePickerDialog(
                        context,
                        { _, y, m, d ->
                            cal.set(y, m, d)
                            scheduledMillis = cal.timeInMillis
                        },
                        cal.get(Calendar.YEAR),
                        cal.get(Calendar.MONTH),
                        cal.get(Calendar.DAY_OF_MONTH),
                    ).show()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(Date(scheduledMillis)), color = CalTextPrimary)
            }
            OutlinedButton(
                onClick = {
                    val cal = Calendar.getInstance().apply { timeInMillis = scheduledMillis }
                    android.app.TimePickerDialog(
                        context,
                        { _, h, m ->
                            cal.set(Calendar.HOUR_OF_DAY, h)
                            cal.set(Calendar.MINUTE, m)
                            scheduledMillis = cal.timeInMillis
                        },
                        cal.get(Calendar.HOUR_OF_DAY),
                        cal.get(Calendar.MINUTE),
                        false,
                    ).show()
                },
                modifier = Modifier.weight(1f),
            ) {
                Text(SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(scheduledMillis)), color = CalTextPrimary)
            }
        }

        OutlinedButton(
            onClick = { isCompleted = !isCompleted },
            border = BorderStroke(1.dp, if (isCompleted) CalCompletedGreen else CalBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(
                if (isCompleted) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (isCompleted) CalCompletedGreen else CalTextSecondary,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(if (isCompleted) "Completed" else "Mark as Completed", color = CalTextPrimary)
        }

        Spacer(Modifier.weight(1f))

        Button(
            enabled = title.isNotBlank(),
            onClick = {
                onSave(
                    reminder.copy(
                        task = title.trim(),
                        transcript = notes.trim(),
                        scheduledAt = scheduledMillis,
                        isCompleted = isCompleted,
                    ),
                )
                onBack()
            },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = CalOrange),
            modifier = Modifier.fillMaxWidth().height(50.dp),
        ) {
            Text("Save Changes", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = CalCardWhite,
            title = { Text("Delete Reminder?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = { Text("Delete \"${reminder.task}\"? This cannot be undone.", color = CalTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete(reminder)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") } },
        )
    }
}
