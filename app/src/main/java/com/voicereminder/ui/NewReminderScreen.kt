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
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.Flight
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.R
import com.voicereminder.ui.components.RhiviiCalendarPreview
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

private enum class RepeatOption(val label: String) {
    NONE("Doesn't repeat"),
    DAILY("Daily"),
    WEEKDAYS("Weekdays"),
    WEEKENDS("Weekends"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM("Custom"),
}

private enum class ReminderModeOption(val label: String, val subtitle: String, val icon: ImageVector) {
    NOTIFICATION("Notification", "Standard alert", Icons.Outlined.NotificationsActive),
    VOICE("Voice", "Spoken via TTS", Icons.Outlined.RecordVoiceOver),
    VIBRATION("Vibration", "Haptic alert", Icons.Outlined.Vibration),
    SILENT("Silent", "Quiet banner", Icons.Outlined.NotificationsOff),
}

private enum class PriorityOption(val label: String) {
    HIGH("High"),
    MEDIUM("Medium"),
    LOW("Low"),
}

private data class ParsedVoiceReminder(
    val title: String,
    val hour24: Int?,
    val minute: Int?,
    val addDays: Int,
    val repeat: RepeatOption,
    val category: String,
)

private fun parseVoiceCommandToReminder(raw: String): ParsedVoiceReminder {
    val lower = raw.lowercase(Locale.getDefault()).trim()

    val addDays = if (lower.contains("tomorrow")) 1 else 0
    val repeat = when {
        lower.contains("every morning") || lower.contains("every day") || lower.contains("daily") -> RepeatOption.DAILY
        lower.contains("weekday") -> RepeatOption.WEEKDAYS
        lower.contains("weekend") -> RepeatOption.WEEKENDS
        lower.contains("every week") || lower.contains("weekly") -> RepeatOption.WEEKLY
        lower.contains("every month") || lower.contains("monthly") -> RepeatOption.MONTHLY
        else -> RepeatOption.NONE
    }

    val category = when {
        lower.contains("study") || lower.contains("exam") || lower.contains("note") || lower.contains("revision") -> "Study"
        lower.contains("meeting") || lower.contains("work") || lower.contains("report") || lower.contains("client") -> "Work"
        lower.contains("gym") || lower.contains("exercise") || lower.contains("workout") || lower.contains("water") -> "Health"
        lower.contains("hotel") || lower.contains("flight") || lower.contains("trip") || lower.contains("train") -> "Travel"
        else -> "Personal"
    }

    // Extract time like "7 pm", "10:30 am", "19:00"
    var hour24: Int? = null
    var minute: Int? = null
    val timeRegex = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)?\b""")
    val match = timeRegex.find(lower)
    if (match != null) {
        val h = match.groupValues[1].toIntOrNull()
        val m = match.groupValues[2].toIntOrNull() ?: 0
        val ampm = match.groupValues[3]
        if (h != null && h in 0..23 && m in 0..59) {
            hour24 = when {
                ampm == "pm" && h < 12 -> h + 12
                ampm == "am" && h == 12 -> 0
                else -> h
            }
            minute = m
        }
    } else if (lower.contains("morning")) {
        hour24 = 8; minute = 0
    } else if (lower.contains("evening")) {
        hour24 = 18; minute = 0
    }

    val cleanedTitle = raw
        .replace(Regex("(?i)^remind me to\\s+"), "")
        .replace(Regex("(?i)\\b(today|tomorrow|every morning|every day|daily|weekly|monthly)\\b"), "")
        .replace(Regex("(?i)\\bat\\s+\\d{1,2}(:\\d{2})?\\s*(am|pm)?\\b"), "")
        .replace(Regex("\\s+"), " ")
        .trim()
        .replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }
        .ifBlank { raw.trim() }

    return ParsedVoiceReminder(
        title = cleanedTitle.take(80),
        hour24 = hour24,
        minute = minute,
        addDays = addDays,
        repeat = repeat,
        category = category,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NewReminderScreen(
    uiState: HomeUiState,
    onBack: () -> Unit,
    onCreateReminder: (
        title: String,
        description: String,
        scheduledAtMillis: Long,
        repeatFrequency: String,
        notify: Boolean,
        priority: String,
    ) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onDismissVoiceState: () -> Unit,
) {
    val context = LocalContext.current
    val initialCal = remember {
        Calendar.getInstance().apply {
            add(Calendar.HOUR_OF_DAY, 1)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
    }

    var title by rememberSaveable { mutableStateOf("") }
    var description by rememberSaveable { mutableStateOf("") }
    var year by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var month by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var dayOfMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }
    var hourOfDay by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.HOUR_OF_DAY)) }
    var minute by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MINUTE)) }

    var selectedRepeat by rememberSaveable { mutableStateOf(RepeatOption.NONE) }
    var customDays by rememberSaveable { mutableStateOf(setOf("Mon", "Wed", "Fri")) }
    var hasCustomEndDate by rememberSaveable { mutableStateOf(false) }
    var customEndYear by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.YEAR)) }
    var customEndMonth by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.MONTH)) }
    var customEndDay by rememberSaveable { mutableIntStateOf(initialCal.get(Calendar.DAY_OF_MONTH)) }

    var selectedMode by rememberSaveable { mutableStateOf(ReminderModeOption.NOTIFICATION) }
    var selectedCategory by rememberSaveable { mutableStateOf("Personal") }
    var customCategories by rememberSaveable { mutableStateOf(listOf<String>()) }
    var selectedPriority by rememberSaveable { mutableStateOf(PriorityOption.MEDIUM) }

    var showNewCategoryDialog by remember { mutableStateOf(false) }
    var newCategoryInput by remember { mutableStateOf("") }

    var titleError by remember { mutableStateOf<String?>(null) }
    var timeError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var showSuccessDialog by remember { mutableStateOf(false) }
    var pendingVoiceParsed by remember { mutableStateOf<ParsedVoiceReminder?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { _ -> }

    // Capture recognized voice transcript into confirmation card
    LaunchedEffect(uiState.recordingState) {
        val st = uiState.recordingState
        if (st is RecordingState.Success) {
            val spoken = st.response.transcript?.takeIf { it.isNotBlank() } ?: st.response.task
            if (!spoken.isNullOrBlank()) {
                pendingVoiceParsed = parseVoiceCommandToReminder(spoken)
            }
            onDismissVoiceState()
        }
    }

    val selectedMillis = remember(year, month, dayOfMonth, hourOfDay, minute) {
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

    val dateDisplay = remember(selectedMillis) {
        SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(Date(selectedMillis))
    }
    val timeDisplay = remember(selectedMillis) {
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(selectedMillis))
    }
    val tzLabel = remember { TimeZone.getDefault().getDisplayName(false, TimeZone.SHORT) }

    val allCategories = remember(customCategories) {
        (listOf("Study", "Work", "Health", "Travel", "Personal") + customCategories).distinct()
    }

    val isRecording = uiState.recordingState is RecordingState.Recording ||
        uiState.recordingState is RecordingState.Activating

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .imePadding(),
    ) {
        // ── Scrollable Form Content ─────────────────────────────────────────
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
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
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

                    Surface(
                        onClick = {
                            if (isRecording) onStopRecording() else onStartRecording()
                        },
                        shape = RoundedCornerShape(50),
                        color = if (isRecording) RhiviiColors.PrimaryOrange else RhiviiColors.SecondaryCream,
                        border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.4f)),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Icon(
                                imageVector = if (isRecording) Icons.Filled.Stop else Icons.Outlined.Mic,
                                contentDescription = "Speak to fill",
                                tint = if (isRecording) Color.White else RhiviiColors.PrimaryOrange,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (isRecording) "Listening..." else "Speak",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = if (isRecording) Color.White else RhiviiColors.DeepCharcoal,
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "New Reminder",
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
                            imageVector = Icons.Outlined.NotificationsActive,
                            contentDescription = null,
                            tint = RhiviiColors.PrimaryOrange,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            // Voice live status / confirmation card
            AnimatedVisibility(visible = isRecording) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DeepCharcoal,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Listening for reminder...",
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                            )
                            Text(
                                text = uiState.liveTranscript.ifBlank { "Try: \"Remind me to study at 7 PM\"" },
                                color = RhiviiColors.SecondaryCream,
                                fontSize = 12.sp,
                                maxLines = 2,
                            )
                        }
                        IconButton(onClick = onCancelRecording) {
                            Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
                        }
                    }
                }
            }

            pendingVoiceParsed?.let { parsed ->
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = RhiviiColors.SecondaryCream,
                    border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = "Voice Command Recognised",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = RhiviiColors.DeepCharcoal,
                        )
                        Text(
                            text = "\"${parsed.title}\" • ${parsed.category} • ${parsed.repeat.label}",
                            fontSize = 12.5.sp,
                            color = RhiviiColors.TextSecondary,
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    title = parsed.title
                                    selectedRepeat = parsed.repeat
                                    selectedCategory = parsed.category
                                    if (parsed.addDays > 0) {
                                        val c = Calendar.getInstance().apply { add(Calendar.DAY_OF_MONTH, parsed.addDays) }
                                        year = c.get(Calendar.YEAR)
                                        month = c.get(Calendar.MONTH)
                                        dayOfMonth = c.get(Calendar.DAY_OF_MONTH)
                                    }
                                    if (parsed.hour24 != null) {
                                        hourOfDay = parsed.hour24
                                        minute = parsed.minute ?: 0
                                    }
                                    titleError = null
                                    timeError = null
                                    pendingVoiceParsed = null
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            ) {
                                Text("Apply to Form", color = Color.White, fontSize = 12.sp)
                            }
                            TextButton(onClick = { pendingVoiceParsed = null }) {
                                Text("Dismiss", color = RhiviiColors.TextSecondary, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }

            // 2. Reminder Title
            FormSectionCard(label = "Reminder Title", trailing = "${title.length}/80") {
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
                                    text = "e.g. Take my IR notes, Call the hotel, Gym workout",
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
                titleError?.let {
                    Text(it, color = Color(0xFFD93025), fontSize = 12.sp)
                }
            }

            // 3. Description
            FormSectionCard(label = "Description (Optional)") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(84.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                    ) {
                        if (description.isEmpty()) {
                            Text(
                                text = "Add a few details, notes or links...",
                                color = RhiviiColors.TextMuted,
                                fontSize = 13.5.sp,
                            )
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

            // 4. Date and Time Selection Card
            FormSectionCard(label = "Date & Time", trailing = tzLabel) {
                val reminderDayKey = remember(year, month, dayOfMonth) {
                    String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth)
                }
                RhiviiCalendarPreview(
                    selectedDayKey = reminderDayKey,
                    disableFutureDates = false,
                    onSelectDay = { newKey ->
                        val parts = newKey.split("-")
                        if (parts.size == 3) {
                            year = parts[0].toIntOrNull() ?: year
                            month = (parts[1].toIntOrNull() ?: (month + 1)) - 1
                            dayOfMonth = parts[2].toIntOrNull() ?: dayOfMonth
                            timeError = null
                        }
                    },
                )
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Surface(
                        onClick = {
                            DatePickerDialog(
                                context,
                                { _, y, m, d ->
                                    year = y; month = m; dayOfMonth = d
                                    timeError = null
                                },
                                year,
                                month,
                                dayOfMonth,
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
                                { _, h, min ->
                                    hourOfDay = h; minute = min
                                    timeError = null
                                },
                                hourOfDay,
                                minute,
                                false,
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
                timeError?.let {
                    Text(it, color = Color(0xFFD93025), fontSize = 12.sp)
                }
            }

            // 5. Repeat Scheduling
            FormSectionCard(label = "Repeat", leadingIcon = Icons.Outlined.Repeat) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    RepeatOption.entries.forEach { option ->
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

                AnimatedVisibility(visible = selectedRepeat == RepeatOption.CUSTOM) {
                    Column(
                        modifier = Modifier.padding(top = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text("Select days", fontSize = 12.sp, color = RhiviiColors.TextSecondary, fontWeight = FontWeight.Medium)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                                val active = customDays.contains(day)
                                Surface(
                                    onClick = {
                                        customDays = if (active && customDays.size > 1) customDays - day else customDays + day
                                    },
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                                    border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                                ) {
                                    Text(
                                        text = day,
                                        fontSize = 11.sp,
                                        textAlign = TextAlign.Center,
                                        color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                        modifier = Modifier.padding(vertical = 7.dp).fillMaxWidth(),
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
                                        customEndYear,
                                        customEndMonth,
                                        customEndDay,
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

            // 6. Reminder Mode
            FormSectionCard(label = "Reminder Mode") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReminderModeOption.entries.forEach { mode ->
                        val active = selectedMode == mode
                        Surface(
                            onClick = {
                                selectedMode = mode
                                if ((mode == ReminderModeOption.NOTIFICATION || mode == ReminderModeOption.VOICE) &&
                                    Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(14.dp),
                            color = if (active) RhiviiColors.SecondaryCream else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Icon(
                                    imageVector = mode.icon,
                                    contentDescription = mode.label,
                                    tint = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = mode.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = RhiviiColors.DeepCharcoal,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }

            // 7. Category
            FormSectionCard(label = "Category") {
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

            // 8. Priority
            FormSectionCard(label = "Priority") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    PriorityOption.entries.forEach { p ->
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
                                    .padding(vertical = 9.dp)
                                    .fillMaxWidth(),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(8.dp))
        }

        // ── Bottom Create Reminder CTA ──────────────────────────────────────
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
                        titleError = "Please enter a reminder title."
                        return@Button
                    }
                    if (selectedMillis <= System.currentTimeMillis() - 60_000L) {
                        timeError = "Please select a future date and time."
                        return@Button
                    }
                    isSubmitting = true
                    val repeatLabel = when (selectedRepeat) {
                        RepeatOption.NONE -> "Once"
                        RepeatOption.CUSTOM -> "Custom (${customDays.joinToString(",")})" +
                            if (hasCustomEndDate) " until $customEndDay/${customEndMonth + 1}/$customEndYear" else ""
                        else -> selectedRepeat.label
                    }
                    val fullDesc = buildString {
                        if (description.isNotBlank()) append(description.trim())
                        if (isNotEmpty()) append(" · ")
                        append("Category: $selectedCategory · Mode: ${selectedMode.label}")
                    }
                    val shouldNotify = selectedMode != ReminderModeOption.SILENT
                    onCreateReminder(
                        cleanTitle,
                        fullDesc,
                        selectedMillis,
                        repeatLabel,
                        shouldNotify,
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
                        text = "Create Reminder",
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
                    placeholder = { Text("e.g. Finance, Family") },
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
                    text = "Reminder Scheduled",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                )
            },
            text = {
                Text(
                    text = "\"${title.trim()}\" is set for $dateDisplay at $timeDisplay.",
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
private fun FormSectionCard(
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

private fun Modifier.wrapContentWidth(): Modifier = this.then(
    Modifier.fillMaxWidth(),
)
