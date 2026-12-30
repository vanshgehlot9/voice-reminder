package com.voicereminder.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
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
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.DirectionsWalk
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FitnessCenter
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.R
import com.voicereminder.alarm.AlarmScheduler
import com.voicereminder.data.DailyTrackData
import com.voicereminder.data.HabitEntry
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

// Universal RHIVII Design System tokens
private val TrackerBg = Color(0xFFFFFFFF)
private val TrackerCardSurface = Color(0xFFFFFFFF)
private val TrackerSurfaceSecondary = Color(0xFFFAFAFA)
private val TrackerPrimaryOrange = Color(0xFFC96A2E)
private val TrackerLightOrange = Color(0xFFFCEBDD)
private val TrackerTextPrimary = Color(0xFF252525)
private val TrackerTextSecondary = Color(0xFF6B6B6B)
private val TrackerIconDefault = Color(0xFF303030)
private val TrackerBorder = Color(0xFFEAEAEA)
private val TrackerError = Color(0xFFC84444)

private enum class TrackerSectionTab(val label: String, val icon: ImageVector) {
    HABITS("Habits", Icons.Outlined.CheckCircle),
    GOALS("Goals", Icons.Outlined.TrackChanges),
    INSIGHTS("Insights", Icons.AutoMirrored.Outlined.TrendingUp),
}

private enum class InsightsRange(val label: String, val days: Int) {
    WEEKLY("Weekly", 7),
    MONTHLY("Monthly", 30),
}

private val HabitCategories = listOf(
    "Water",
    "Workout",
    "Study",
    "Meditation",
    "Health",
    "Routine",
    "Personal",
    "Custom",
)

private val HabitUnits = listOf("glasses", "minutes", "hours", "pages", "L", "steps", "times")
private val HabitFrequencies = listOf("Daily", "Weekly", "Monthly", "Custom")

private val WeekdayItems = listOf(
    Calendar.MONDAY to "M",
    Calendar.TUESDAY to "T",
    Calendar.WEDNESDAY to "W",
    Calendar.THURSDAY to "T",
    Calendar.FRIDAY to "F",
    Calendar.SATURDAY to "S",
    Calendar.SUNDAY to "S",
)

private fun weekdayLabel(day: Int): String = when (day) {
    Calendar.MONDAY -> "Mon"
    Calendar.TUESDAY -> "Tue"
    Calendar.WEDNESDAY -> "Wed"
    Calendar.THURSDAY -> "Thu"
    Calendar.FRIDAY -> "Fri"
    Calendar.SATURDAY -> "Sat"
    Calendar.SUNDAY -> "Sun"
    else -> ""
}

private data class ParsedVoiceHabitDraft(
    val title: String,
    val category: String,
    val targetValue: Float,
    val unit: String,
    val frequency: String,
)

private fun parseWordNumber(token: String): Float? {
    val map = mapOf(
        "one" to 1f, "a" to 1f, "an" to 1f,
        "two" to 2f, "three" to 3f, "four" to 4f, "five" to 5f,
        "six" to 6f, "seven" to 7f, "eight" to 8f, "nine" to 9f,
        "ten" to 10f, "eleven" to 11f, "twelve" to 12f,
        "fifteen" to 15f, "twenty" to 20f, "thirty" to 30f,
        "forty" to 40f, "forty-five" to 45f, "fifty" to 50f,
        "sixty" to 60f, "hundred" to 100f,
    )
    return token.toFloatOrNull() ?: map[token.lowercase(Locale.US)]
}

private fun parseSpokenHabit(raw: String): ParsedVoiceHabitDraft {
    val clean = raw.trim()
    val lower = clean.lowercase(Locale.US)

    // Detect frequency
    val frequency = when {
        "every week" in lower || "weekly" in lower -> "Weekly"
        "every month" in lower || "monthly" in lower -> "Monthly"
        else -> "Daily"
    }

    // Detect numeric target + unit (supports digits and common number words)
    val unitPatterns = listOf(
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(glass(?:es)?)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(min(?:ute)?s?)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(hours?|hrs?)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(pages?)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(lit(?:er|re)s?|l\b)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(steps?)"""),
        Regex("""(\d+(?:\.\d+)?|one|two|three|four|five|six|seven|eight|nine|ten|eleven|twelve|fifteen|twenty|thirty|forty|forty-five|fifty|sixty|hundred)[\s-]*(times?)"""),
    )
    val normalizedUnits = listOf("glasses", "minutes", "hours", "pages", "L", "steps", "times")

    var target = 0f
    var unit = ""
    for (idx in unitPatterns.indices) {
        val m = unitPatterns[idx].find(lower)
        if (m != null) {
            target = parseWordNumber(m.groupValues[1]) ?: 0f
            unit = normalizedUnits[idx]
            break
        }
    }

    // Detect category
    val category = when {
        listOf("water", "hydrat", "drink").any { it in lower } -> "Water"
        listOf("workout", "exercise", "gym", "run", "walk", "yoga", "pushup", "fitness").any { it in lower } -> "Workout"
        listOf("study", "read", "book", "revise", "revision", "learn", "homework").any { it in lower } -> "Study"
        listOf("meditat", "breath", "mindful", "prayer", "chant", "calm").any { it in lower } -> "Meditation"
        listOf("medicine", "vitamin", "sleep", "health", "fruit", "veg").any { it in lower } -> "Health"
        listOf("routine", "morning", "evening", "journal", "plan", "clean").any { it in lower } -> "Routine"
        listOf("call", "family", "friend", "self", "hobby", "personal").any { it in lower } -> "Personal"
        else -> "Custom"
    }

    // Clean conversational prefix/suffix into a concise habit title
    var title = clean
        .replace(Regex("^(track|add a|add|create a|create|remind me to|start|new habit|habit to)\\s+", RegexOption.IGNORE_CASE), "")
        .replace(Regex("\\s+(habit|daily|every day|everyday|weekly|every week|monthly|every month)\\s*$", RegexOption.IGNORE_CASE), "")
        .replace(Regex("[.?!]+$"), "")
        .trim()

    if (title.isBlank()) title = clean
    if (title.startsWith("drinking ", ignoreCase = true)) {
        title = "Drink " + title.substring(9)
    }
    title = title.replaceFirstChar { if (it.isLowerCase()) it.titlecase(Locale.getDefault()) else it.toString() }

    return ParsedVoiceHabitDraft(
        title = title.take(60),
        category = category,
        targetValue = target,
        unit = unit.ifBlank { if (category == "Water") "glasses" else "minutes" },
        frequency = frequency,
    )
}

private fun materialHabitIcon(category: String): ImageVector {
    return when (category.lowercase(Locale.US)) {
        "water", "hydration" -> Icons.Outlined.WaterDrop
        "workout", "fitness", "walking", "activity" -> Icons.Outlined.FitnessCenter
        "study", "learning" -> Icons.AutoMirrored.Outlined.MenuBook
        "meditation", "mindfulness", "wellness" -> Icons.Outlined.SelfImprovement
        "health", "sleep" -> Icons.Outlined.FavoriteBorder
        "routine" -> Icons.Outlined.Repeat
        "personal" -> Icons.Outlined.PersonOutline
        else -> Icons.Outlined.CheckCircle
    }
}

private fun formatTrackerDayLabel(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(date)
}

private fun formatAmount(value: Float): String {
    return if (value % 1f == 0f) value.toInt().toString()
    else String.format(Locale.US, "%.1f", value)
}

private fun syncHabitAlarm(context: Context, habit: HabitEntry) {
    val alarmId = "habit_${habit.id}"
    AlarmScheduler.cancel(context, alarmId)
    if (habit.reminderTime.isBlank()) return
    val sdfTime = SimpleDateFormat("h:mm a", Locale.US)
    val parsed = runCatching { sdfTime.parse(habit.reminderTime.trim().uppercase(Locale.US)) }.getOrNull() ?: return
    val calNow = Calendar.getInstance()
    val calTime = Calendar.getInstance().apply { time = parsed }
    calNow.set(Calendar.HOUR_OF_DAY, calTime.get(Calendar.HOUR_OF_DAY))
    calNow.set(Calendar.MINUTE, calTime.get(Calendar.MINUTE))
    calNow.set(Calendar.SECOND, 0)
    calNow.set(Calendar.MILLISECOND, 0)
    if (calNow.timeInMillis <= System.currentTimeMillis()) {
        calNow.add(Calendar.DAY_OF_YEAR, 1)
    }
    AlarmScheduler.schedule(context, alarmId, "Habit: ${habit.title}", calNow.timeInMillis)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalTrackerScreen(
    onBack: () -> Unit,
    onOpenEmotionalSupport: () -> Unit = {},
    onOpenProfile: () -> Unit = {},
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val profilePrefs = remember { context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE) }
    val userFullName = remember { profilePrefs.getString("full_name", "")?.trim().orEmpty() }
    val userInitial = remember(userFullName) { userFullName.firstOrNull()?.uppercaseChar()?.toString() ?: "V" }
    val profilePhotoPath = remember { profilePrefs.getString("profile_photo_path", null) }
    val profileBitmap = remember(profilePhotoPath) {
        if (!profilePhotoPath.isNullOrBlank()) {
            runCatching { BitmapFactory.decodeFile(profilePhotoPath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    var selectedTab by rememberSaveable { mutableStateOf(TrackerSectionTab.HABITS) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }

    var track by remember(selectedDayKey) {
        mutableStateOf(LifeManagementStore.getDailyTrack(context, selectedDayKey))
    }
    var weeklyHistory by remember(selectedDayKey) {
        mutableStateOf(LifeManagementStore.getWeeklyTrackHistory(context, selectedDayKey))
    }

    var showHistorySheet by remember { mutableStateOf(false) }
    var showAddHabitSheet by remember { mutableStateOf(false) }
    var editingHabit by remember { mutableStateOf<HabitEntry?>(null) }
    var voicePrefillDraft by remember { mutableStateOf<ParsedVoiceHabitDraft?>(null) }
    var showVoiceHabitDialog by remember { mutableStateOf(false) }
    var voiceTargetIsSheet by remember { mutableStateOf(false) }
    var detailsTarget by remember { mutableStateOf<HabitEntry?>(null) }
    var deleteHabitTarget by remember { mutableStateOf<HabitEntry?>(null) }

    fun refreshTrack() {
        track = LifeManagementStore.getDailyTrack(context, selectedDayKey)
        weeklyHistory = LifeManagementStore.getWeeklyTrackHistory(context, selectedDayKey)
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
        containerColor = TrackerBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(TrackerBg)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
        ) {
            Spacer(Modifier.height(8.dp))

            // ── Top Bar: Back + RHIVII Logo + Profile Avatar ────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Surface(
                        onClick = onBack,
                        shape = CircleShape,
                        color = TrackerCardSurface,
                        border = BorderStroke(1.dp, TrackerBorder),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = TrackerIconDefault,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(10.dp))
                    Image(
                        painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                        contentDescription = "RHIVII",
                        modifier = Modifier.size(26.dp),
                        contentScale = ContentScale.Fit,
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "RHIVII",
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        letterSpacing = 1.2.sp,
                        color = TrackerTextPrimary,
                    )
                }

                Surface(
                    onClick = onOpenProfile,
                    shape = CircleShape,
                    color = TrackerLightOrange,
                    border = BorderStroke(1.dp, TrackerPrimaryOrange.copy(alpha = 0.25f)),
                    modifier = Modifier.size(40.dp),
                ) {
                    if (profileBitmap != null) {
                        Image(
                            bitmap = profileBitmap,
                            contentDescription = "Profile",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = userInitial,
                                fontFamily = RhiviiTypography.UiSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = TrackerPrimaryOrange,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── Heading + Subtitle + Calendar/History buttons ───────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Personal Tracker",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = TrackerTextPrimary,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = { openDatePicker() },
                        shape = CircleShape,
                        color = TrackerCardSurface,
                        border = BorderStroke(1.dp, TrackerBorder),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.CalendarMonth,
                                contentDescription = "Open Calendar",
                                tint = TrackerIconDefault,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Surface(
                        onClick = { showHistorySheet = true },
                        shape = CircleShape,
                        color = TrackerCardSurface,
                        border = BorderStroke(1.dp, TrackerBorder),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.History,
                                contentDescription = "Activity History",
                                tint = TrackerIconDefault,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Horizontally Scrollable 7-Day Weekly Calendar ───────────────
            WeeklyDateStrip(
                selectedDayKey = selectedDayKey,
                weeklyHistory = weeklyHistory,
                onSelectDay = { selectedDayKey = it },
            )

            Spacer(Modifier.height(16.dp))

            // ── Today's Progress Card (tap → Insights tab) ──────────────────
            TodayHabitsProgressCard(
                dayKey = selectedDayKey,
                habits = track.habits,
                onClick = { selectedTab = TrackerSectionTab.INSIGHTS },
            )

            Spacer(Modifier.height(16.dp))

            // ── Navigation Tabs (Habits | Goals | Insights) ─────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                TrackerSectionTab.entries.forEach { tab ->
                    val selected = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) TrackerPrimaryOrange else TrackerCardSurface,
                        border = BorderStroke(1.dp, if (selected) TrackerPrimaryOrange else TrackerBorder),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = null,
                                tint = if (selected) Color.White else TrackerIconDefault,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = tab.label,
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (selected) Color.White else TrackerTextPrimary,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            when (selectedTab) {
                TrackerSectionTab.HABITS -> TrackerHabitsListSection(
                    dayKey = selectedDayKey,
                    habits = track.habits,
                    onAddHabit = {
                        editingHabit = null
                        voicePrefillDraft = null
                        showAddHabitSheet = true
                    },
                    onVoiceAddHabit = {
                        voiceTargetIsSheet = false
                        showVoiceHabitDialog = true
                    },
                    onToggleHabit = { habit, checked ->
                        val prevHabits = track.habits
                        val updated = prevHabits.map { if (it.id == habit.id) it.copy(completedToday = checked) else it }
                        LifeManagementStore.saveHabits(context, updated, selectedDayKey)
                        refreshTrack()
                        coroutineScope.launch {
                            val res = snackbarHostState.showSnackbar(
                                message = if (checked) "${habit.title} completed" else "${habit.title} marked incomplete",
                                actionLabel = "Undo",
                                duration = SnackbarDuration.Short,
                            )
                            if (res == SnackbarResult.ActionPerformed) {
                                LifeManagementStore.saveHabits(context, prevHabits, selectedDayKey)
                                refreshTrack()
                            }
                        }
                    },
                    onStepProgress = { habit, delta ->
                        val currentVal = habit.dailyProgress[selectedDayKey] ?: 0f
                        val nextVal = (currentVal + delta).coerceAtLeast(0f)
                        val updatedProgress = habit.dailyProgress.toMutableMap().apply { put(selectedDayKey, nextVal) }
                        val isDone = habit.targetValue > 0f && nextVal >= habit.targetValue
                        val updated = track.habits.map {
                            if (it.id == habit.id) it.copy(dailyProgress = updatedProgress, completedToday = isDone || it.completedToday)
                            else it
                        }
                        LifeManagementStore.saveHabits(context, updated, selectedDayKey)
                        refreshTrack()
                    },
                    onOpenDetails = { detailsTarget = it },
                )

                TrackerSectionTab.GOALS -> TrackerGoalsSection(
                    dayKey = selectedDayKey,
                    track = track,
                    onAdjustMetrics = { water, sleepMins, steps ->
                        LifeManagementStore.saveDailyMetrics(context, water, sleepMins, steps, selectedDayKey)
                        refreshTrack()
                    },
                    onSaveTargets = { wTarget, sTarget ->
                        LifeManagementStore.saveDailyTargets(context, wTarget, sTarget, selectedDayKey)
                        refreshTrack()
                    },
                    onOpenEmotionalSupport = onOpenEmotionalSupport,
                )

                TrackerSectionTab.INSIGHTS -> TrackerInsightsSection(
                    dayKey = selectedDayKey,
                    habits = track.habits,
                )
            }

            Spacer(Modifier.height(92.dp))
        }
    }

    // ── Screen Two: Add / Edit Habit Modal Bottom Sheet ─────────────────────
    if (showAddHabitSheet || editingHabit != null) {
        AddHabitBottomSheet(
            initial = editingHabit,
            voicePrefill = voicePrefillDraft,
            defaultStartDate = selectedDayKey,
            onDismiss = {
                showAddHabitSheet = false
                editingHabit = null
                voicePrefillDraft = null
            },
            onOpenVoiceInput = {
                voiceTargetIsSheet = true
                showVoiceHabitDialog = true
            },
            onSave = { saved ->
                val updated = if (editingHabit != null) {
                    track.habits.map { if (it.id == saved.id) saved else it }
                } else {
                    track.habits + saved
                }
                LifeManagementStore.saveHabits(context, updated, selectedDayKey)
                syncHabitAlarm(context, saved)
                refreshTrack()
                showAddHabitSheet = false
                editingHabit = null
                voicePrefillDraft = null
            },
        )
    }

    // ── Voice-Based Habit Creation Dialog ───────────────────────────────────
    if (showVoiceHabitDialog) {
        VoiceHabitCaptureDialog(
            onDismiss = { showVoiceHabitDialog = false },
            onApplyDraft = { draft ->
                showVoiceHabitDialog = false
                if (voiceTargetIsSheet) {
                    voicePrefillDraft = draft
                } else {
                    editingHabit = null
                    voicePrefillDraft = draft
                    showAddHabitSheet = true
                }
            },
            onConfirmSave = { draft ->
                val newHabit = HabitEntry(
                    title = draft.title,
                    category = draft.category,
                    frequency = draft.frequency,
                    startDate = selectedDayKey,
                    targetValue = draft.targetValue,
                    unit = if (draft.targetValue > 0f) draft.unit else "",
                )
                LifeManagementStore.saveHabits(context, track.habits + newHabit, selectedDayKey)
                refreshTrack()
                showVoiceHabitDialog = false
                coroutineScope.launch {
                    snackbarHostState.showSnackbar("Habit \"${newHabit.title}\" added")
                }
            },
        )
    }

    // ── Habit Details Dialog ────────────────────────────────────────────────
    detailsTarget?.let { habit ->
        HabitDetailsDialog(
            habit = habit,
            dayKey = selectedDayKey,
            onDismiss = { detailsTarget = null },
            onEdit = {
                detailsTarget = null
                voicePrefillDraft = null
                editingHabit = habit
            },
            onRequestDelete = {
                detailsTarget = null
                deleteHabitTarget = habit
            },
        )
    }

    // ── Delete Confirmation ─────────────────────────────────────────────────
    deleteHabitTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteHabitTarget = null },
            containerColor = TrackerCardSurface,
            title = {
                Text(
                    text = "Delete Habit?",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = TrackerTextPrimary,
                )
            },
            text = {
                Text(
                    text = "Remove \"${target.title}\" and its recorded history?",
                    fontFamily = RhiviiTypography.UiSans,
                    color = TrackerTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        AlarmScheduler.cancel(context, "habit_${target.id}")
                        LifeManagementStore.saveHabits(context, track.habits.filterNot { it.id == target.id }, selectedDayKey)
                        refreshTrack()
                        deleteHabitTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrackerError),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { deleteHabitTarget = null }) {
                    Text("Cancel", color = TrackerTextSecondary)
                }
            },
        )
    }

    // ── 7-Day Activity History Sheet ────────────────────────────────────────
    if (showHistorySheet) {
        ModalBottomSheet(
            onDismissRequest = { showHistorySheet = false },
            containerColor = TrackerBg,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "7-Day Activity History",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 20.sp,
                    color = TrackerTextPrimary,
                )
                weeklyHistory.reversed().forEach { day ->
                    val doneCount = day.habits.count { it.completedToday }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TrackerCardSurface,
                        border = BorderStroke(1.dp, TrackerBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = formatTrackerDayLabel(day.dayKey),
                                fontFamily = RhiviiTypography.UiSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.5.sp,
                                color = TrackerTextPrimary,
                            )
                            Text(
                                text = "$doneCount/${day.habits.size} habits · ${day.waterGlasses} gl · ${day.steps} steps",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                color = TrackerTextSecondary,
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}

@Composable
private fun WeeklyDateStrip(
    selectedDayKey: String,
    weeklyHistory: List<DailyTrackData>,
    onSelectDay: (String) -> Unit,
) {
    val sdfKey = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }
    val sdfDayName = remember { SimpleDateFormat("EEE", Locale.getDefault()) }
    val sdfDayNum = remember { SimpleDateFormat("d", Locale.getDefault()) }

    val days = remember(selectedDayKey) {
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdfKey.parse(selectedDayKey) }.getOrNull() ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, -3)
        (0 until 7).map {
            val key = sdfKey.format(cal.time)
            val name = sdfDayName.format(cal.time)
            val num = sdfDayNum.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            Triple(key, name, num)
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        days.forEach { (key, dayName, dayNum) ->
            val selected = key == selectedDayKey
            val dayRecord = weeklyHistory.firstOrNull { it.dayKey == key }
            val hasActivity = (dayRecord?.hasAnyData == true) || (dayRecord?.habits?.any { it.completedToday } == true)
            Surface(
                onClick = { onSelectDay(key) },
                shape = RoundedCornerShape(12.dp),
                color = if (selected) TrackerPrimaryOrange else TrackerCardSurface,
                border = BorderStroke(1.dp, if (selected) TrackerPrimaryOrange else TrackerBorder),
                modifier = Modifier.weight(1f),
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Text(
                        text = dayName.take(3),
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = if (selected) Color.White.copy(alpha = 0.88f) else TrackerTextSecondary,
                    )
                    Text(
                        text = dayNum,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (selected) Color.White else TrackerTextPrimary,
                    )
                    Box(
                        modifier = Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    hasActivity && selected -> Color.White
                                    hasActivity -> TrackerPrimaryOrange
                                    else -> Color.Transparent
                                },
                            ),
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayHabitsProgressCard(
    dayKey: String,
    habits: List<HabitEntry>,
    onClick: () -> Unit,
) {
    val total = habits.size
    val completed = habits.count { it.completedToday }
    val pct = if (total == 0) 0 else ((completed.toFloat() / total) * 100f).toInt()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = TrackerCardSurface,
        border = BorderStroke(1.dp, TrackerBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .semantics { contentDescription = "Daily habit completion $pct percent" },
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 7.dp.toPx()
                    drawArc(
                        color = TrackerBorder,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                    drawArc(
                        color = TrackerPrimaryOrange,
                        startAngle = -90f,
                        sweepAngle = (pct / 100f) * 360f,
                        useCenter = false,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round),
                    )
                }
                Text(
                    text = "$pct%",
                    fontFamily = RhiviiTypography.UiSans,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp,
                    color = TrackerTextPrimary,
                )
            }
            Spacer(Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "Today's Progress",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = TrackerTextPrimary,
                )
                Text(
                    text = if (total == 0) {
                        "No habits scheduled for ${formatTrackerDayLabel(dayKey)}."
                    } else {
                        "$completed of $total habits completed"
                    },
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    color = TrackerTextSecondary,
                )
                Text(
                    text = "Tap to view insights",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = TrackerPrimaryOrange,
                )
            }
        }
    }
}

@Composable
private fun TrackerHabitsListSection(
    dayKey: String,
    habits: List<HabitEntry>,
    onAddHabit: () -> Unit,
    onVoiceAddHabit: () -> Unit,
    onToggleHabit: (HabitEntry, Boolean) -> Unit,
    onStepProgress: (HabitEntry, Float) -> Unit,
    onOpenDetails: (HabitEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Primary Actions: Prominent Add Habit + separate Voice Microphone shortcut
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Button(
                onClick = onAddHabit,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = TrackerPrimaryOrange),
                contentPadding = PaddingValues(vertical = 12.dp),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp),
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = "Add Habit",
                    color = Color.White,
                    fontFamily = RhiviiTypography.UiSans,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.5.sp,
                )
            }

            Surface(
                onClick = onVoiceAddHabit,
                shape = RoundedCornerShape(12.dp),
                color = TrackerLightOrange,
                border = BorderStroke(1.dp, TrackerPrimaryOrange.copy(alpha = 0.4f)),
                modifier = Modifier
                    .size(48.dp)
                    .semantics { contentDescription = "Create habit by voice" },
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.Mic,
                        contentDescription = "Voice Add Habit",
                        tint = TrackerPrimaryOrange,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
        }

        if (habits.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.CheckCircle,
                title = "No habits yet",
                description = "Tap Add Habit or use the microphone to create your first habit.",
                primaryActionLabel = "Add Habit",
                onPrimaryAction = onAddHabit,
                compact = true,
            )
        } else {
            habits.forEach { habit ->
                val recorded = habit.dailyProgress[dayKey] ?: 0f
                val hasNumericTarget = habit.targetValue > 0f
                val progressRatio = if (hasNumericTarget) (recorded / habit.targetValue).coerceIn(0f, 1f) else 0f
                val stepSize = if (habit.unit.equals("L", ignoreCase = true)) 0.5f else if (habit.targetValue >= 100f) 500f else 1f

                Surface(
                    onClick = { onOpenDetails(habit) },
                    shape = RoundedCornerShape(14.dp),
                    color = TrackerCardSurface,
                    border = BorderStroke(1.dp, TrackerBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (habit.completedToday) TrackerLightOrange else TrackerSurfaceSecondary,
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = materialHabitIcon(habit.category),
                                        contentDescription = null,
                                        tint = if (habit.completedToday) TrackerPrimaryOrange else TrackerIconDefault,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = habit.title,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 15.sp,
                                    color = if (habit.completedToday) TrackerTextSecondary else TrackerTextPrimary,
                                    textDecoration = if (habit.completedToday) TextDecoration.LineThrough else TextDecoration.None,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val sub = buildString {
                                    if (hasNumericTarget) {
                                        append("${formatAmount(recorded)} / ${formatAmount(habit.targetValue)} ${habit.unit}".trim())
                                    } else {
                                        append(habit.category)
                                    }
                                    val streak = habit.currentStreak(dayKey)
                                    if (streak > 0) append(" · ${streak}d streak")
                                }
                                Text(
                                    text = sub,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.5.sp,
                                    color = TrackerTextSecondary,
                                )
                            }
                            Checkbox(
                                checked = habit.completedToday,
                                onCheckedChange = { onToggleHabit(habit, it) },
                                colors = CheckboxDefaults.colors(
                                    checkedColor = TrackerPrimaryOrange,
                                    uncheckedColor = TrackerIconDefault.copy(alpha = 0.5f),
                                ),
                            )
                        }

                        if (hasNumericTarget) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                LinearProgressIndicator(
                                    progress = { progressRatio },
                                    color = TrackerPrimaryOrange,
                                    trackColor = TrackerBorder,
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(4.dp)),
                                )
                                Surface(
                                    onClick = { onStepProgress(habit, -stepSize) },
                                    shape = CircleShape,
                                    color = TrackerSurfaceSecondary,
                                    border = BorderStroke(1.dp, TrackerBorder),
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Remove,
                                            contentDescription = "Decrease ${habit.title}",
                                            tint = TrackerIconDefault,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                                Surface(
                                    onClick = { onStepProgress(habit, stepSize) },
                                    shape = CircleShape,
                                    color = TrackerPrimaryOrange,
                                    modifier = Modifier.size(30.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Filled.Add,
                                            contentDescription = "Increase ${habit.title}",
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackerGoalsSection(
    dayKey: String,
    track: DailyTrackData,
    onAdjustMetrics: (water: Int, sleepMins: Int, steps: Int) -> Unit,
    onSaveTargets: (waterTarget: Int, stepsTarget: Int) -> Unit,
    onOpenEmotionalSupport: () -> Unit,
) {
    var waterGoalInput by remember(track.waterTarget) { mutableStateOf(track.waterTarget.toString()) }
    var stepsGoalInput by remember(track.stepsTarget) { mutableStateOf(track.stepsTarget.toString()) }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TrackerCardSurface,
            border = BorderStroke(1.dp, TrackerBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Daily Activity & Targets (${formatTrackerDayLabel(dayKey)})",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 17.sp,
                    color = TrackerTextPrimary,
                )

                GoalMetricRow(
                    icon = Icons.Outlined.WaterDrop,
                    label = "Water Intake",
                    value = "${track.waterGlasses} / ${track.waterTarget} glasses",
                    onMinus = { onAdjustMetrics((track.waterGlasses - 1).coerceAtLeast(0), track.sleepMinutes, track.steps) },
                    onPlus = { onAdjustMetrics(track.waterGlasses + 1, track.sleepMinutes, track.steps) },
                )
                HorizontalDivider(color = TrackerBorder)
                GoalMetricRow(
                    icon = Icons.Outlined.Bedtime,
                    label = "Sleep",
                    value = if (track.sleepMinutes == 0) "Not logged" else "${track.sleepMinutes / 60}h ${track.sleepMinutes % 60}m",
                    onMinus = { onAdjustMetrics(track.waterGlasses, (track.sleepMinutes - 30).coerceAtLeast(0), track.steps) },
                    onPlus = { onAdjustMetrics(track.waterGlasses, track.sleepMinutes + 30, track.steps) },
                )
                HorizontalDivider(color = TrackerBorder)
                GoalMetricRow(
                    icon = Icons.AutoMirrored.Outlined.DirectionsWalk,
                    label = "Walking",
                    value = "${track.steps} / ${track.stepsTarget} steps",
                    onMinus = { onAdjustMetrics(track.waterGlasses, track.sleepMinutes, (track.steps - 500).coerceAtLeast(0)) },
                    onPlus = { onAdjustMetrics(track.waterGlasses, track.sleepMinutes, track.steps + 500) },
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = TrackerCardSurface,
            border = BorderStroke(1.dp, TrackerBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Edit Daily Targets",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = TrackerTextPrimary,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waterGoalInput,
                        onValueChange = { waterGoalInput = it.filter(Char::isDigit) },
                        label = { Text("Water (glasses)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = stepsGoalInput,
                        onValueChange = { stepsGoalInput = it.filter(Char::isDigit) },
                        label = { Text("Steps goal") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                }
                Button(
                    onClick = {
                        onSaveTargets(
                            waterGoalInput.toIntOrNull() ?: track.waterTarget,
                            stepsGoalInput.toIntOrNull() ?: track.stepsTarget,
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = TrackerPrimaryOrange),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) { Text("Save Targets", color = Color.White, fontWeight = FontWeight.SemiBold) }
            }
        }

        OutlinedButton(
            onClick = onOpenEmotionalSupport,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, TrackerBorder),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
        ) {
            Icon(Icons.Outlined.SelfImprovement, null, tint = TrackerPrimaryOrange, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(
                text = "Open Emotional Support & Mood Journal",
                color = TrackerTextPrimary,
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
            )
        }
    }
}

@Composable
private fun GoalMetricRow(
    icon: ImageVector,
    label: String,
    value: String,
    onMinus: () -> Unit,
    onPlus: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            Icon(icon, contentDescription = null, tint = TrackerPrimaryOrange, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(label, fontFamily = RhiviiTypography.UiSans, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TrackerTextPrimary)
                Text(value, fontFamily = RhiviiTypography.UiSans, fontSize = 12.5.sp, color = TrackerTextSecondary)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Surface(
                onClick = onMinus,
                shape = CircleShape,
                color = TrackerSurfaceSecondary,
                border = BorderStroke(1.dp, TrackerBorder),
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease $label", tint = TrackerIconDefault, modifier = Modifier.size(16.dp))
                }
            }
            Surface(
                onClick = onPlus,
                shape = CircleShape,
                color = TrackerPrimaryOrange,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase $label", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun TrackerInsightsSection(
    dayKey: String,
    habits: List<HabitEntry>,
) {
    var range by rememberSaveable { mutableStateOf(InsightsRange.WEEKLY) }
    val sdf = remember { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    val rangeDays = remember(dayKey, range) {
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
        cal.add(Calendar.DAY_OF_YEAR, -(range.days - 1))
        (0 until range.days).map {
            val k = sdf.format(cal.time)
            cal.add(Calendar.DAY_OF_YEAR, 1)
            k
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            InsightsRange.entries.forEach { r ->
                val active = range == r
                Surface(
                    onClick = { range = r },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) TrackerPrimaryOrange else TrackerCardSurface,
                    border = BorderStroke(1.dp, if (active) TrackerPrimaryOrange else TrackerBorder),
                    modifier = Modifier.weight(1f),
                ) {
                    Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 10.dp)) {
                        Text(
                            text = r.label,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (active) Color.White else TrackerTextPrimary,
                        )
                    }
                }
            }
        }

        if (habits.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Outlined.TrendingUp,
                title = "No habit insights yet",
                description = "Create and check off habits to view completion rates, charts, and streaks.",
                compact = true,
            )
        } else {
            val dailyRates = rangeDays.map { d ->
                val done = habits.count { it.completedDates.contains(d) }
                done.toFloat() / habits.size
            }
            val overallPct = (dailyRates.average() * 100.0).toInt()
            val bestStreakOverall = habits.maxOfOrNull { it.bestStreak() } ?: 0
            val currentStreakBest = habits.maxOfOrNull { it.currentStreak(dayKey) } ?: 0
            val mostConsistent = habits.sortedByDescending { h -> rangeDays.count { h.completedDates.contains(it) } }.take(3)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TrackerCardSurface,
                border = BorderStroke(1.dp, TrackerBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "${range.label} Completion ($overallPct%)",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 17.sp,
                        color = TrackerTextPrimary,
                    )
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .semantics { contentDescription = "${range.label} habit completion chart, average $overallPct percent" },
                    ) {
                        val slotW = size.width / dailyRates.size.coerceAtLeast(1)
                        val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                        dailyRates.forEachIndexed { idx, rate ->
                            val barH = ((size.height - 8.dp.toPx()) * rate).coerceAtLeast(4.dp.toPx())
                            drawRoundRect(
                                color = if (rate > 0f) TrackerPrimaryOrange else TrackerBorder,
                                topLeft = Offset(idx * slotW + (slotW - barW) / 2f, size.height - barH),
                                size = Size(barW, barH),
                                cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Current streak: $currentStreakBest days", fontFamily = RhiviiTypography.UiSans, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = TrackerTextPrimary)
                        Text("Best streak: $bestStreakOverall days", fontFamily = RhiviiTypography.UiSans, fontSize = 12.5.sp, fontWeight = FontWeight.Medium, color = TrackerPrimaryOrange)
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = TrackerCardSurface,
                border = BorderStroke(1.dp, TrackerBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Most Consistent Habits",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 16.sp,
                        color = TrackerTextPrimary,
                    )
                    mostConsistent.forEach { h ->
                        val daysDone = rangeDays.count { h.completedDates.contains(it) }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(h.title, fontFamily = RhiviiTypography.UiSans, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = TrackerTextPrimary)
                            Text("$daysDone / ${range.days} days", fontFamily = RhiviiTypography.UiSans, fontSize = 12.5.sp, color = TrackerTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HabitDetailsDialog(
    habit: HabitEntry,
    dayKey: String,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = TrackerCardSurface,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(materialHabitIcon(habit.category), null, tint = TrackerPrimaryOrange, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(habit.title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, color = TrackerTextPrimary)
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Category: ${habit.category}", fontFamily = RhiviiTypography.UiSans, fontSize = 13.sp, color = TrackerTextPrimary)
                if (habit.targetValue > 0f) {
                    Text("Target: ${formatAmount(habit.targetValue)} ${habit.unit}", fontFamily = RhiviiTypography.UiSans, fontSize = 13.sp, color = TrackerTextPrimary)
                }
                val scheduleText = buildString {
                    append(habit.frequency)
                    if (habit.frequency == "Custom" && habit.selectedWeekdays.isNotEmpty()) {
                        append(" (")
                        append(habit.selectedWeekdays.sorted().mapNotNull { weekdayLabel(it).takeIf(String::isNotBlank) }.joinToString(", "))
                        append(")")
                    }
                    if (habit.reminderTime.isNotBlank()) {
                        append(" at ${habit.reminderTime}")
                    }
                }
                Text("Schedule: $scheduleText", fontFamily = RhiviiTypography.UiSans, fontSize = 13.sp, color = TrackerTextPrimary)
                Text("Status today: ${if (habit.completedToday) "Completed" else "Pending"}", fontFamily = RhiviiTypography.UiSans, fontSize = 13.sp, color = TrackerTextPrimary)
                Text(
                    text = "Current streak: ${habit.currentStreak(dayKey)} days · Best streak: ${habit.bestStreak()} days",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    color = TrackerPrimaryOrange,
                    fontWeight = FontWeight.Medium,
                )
                val recentDates = habit.completedDates.sortedDescending().take(5)
                if (recentDates.isNotEmpty()) {
                    Text(
                        text = "Recent history: ${recentDates.joinToString(", ") { formatTrackerDayLabel(it) }}",
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        color = TrackerTextSecondary,
                    )
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(onClick = onEdit) {
                    Icon(Icons.Outlined.Edit, null, tint = TrackerPrimaryOrange, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", color = TrackerPrimaryOrange)
                }
                TextButton(onClick = onDismiss) { Text("Close", color = TrackerTextPrimary) }
            }
        },
        dismissButton = {
            TextButton(onClick = onRequestDelete) {
                Icon(Icons.Outlined.Delete, null, tint = TrackerError, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Delete", color = TrackerError)
            }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddHabitBottomSheet(
    initial: HabitEntry?,
    voicePrefill: ParsedVoiceHabitDraft?,
    defaultStartDate: String,
    onDismiss: () -> Unit,
    onOpenVoiceInput: () -> Unit,
    onSave: (HabitEntry) -> Unit,
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var name by remember { mutableStateOf(voicePrefill?.title ?: initial?.title ?: "") }
    var category by remember { mutableStateOf(voicePrefill?.category ?: initial?.category ?: "Water") }
    var targetInput by remember {
        mutableStateOf(
            when {
                voicePrefill != null && voicePrefill.targetValue > 0f -> formatAmount(voicePrefill.targetValue)
                initial != null && initial.targetValue > 0f -> formatAmount(initial.targetValue)
                else -> ""
            },
        )
    }
    var unit by remember {
        mutableStateOf(
            voicePrefill?.unit?.ifBlank { "glasses" }
                ?: initial?.unit?.ifBlank { "glasses" }
                ?: "glasses",
        )
    }
    var frequency by remember { mutableStateOf(voicePrefill?.frequency ?: initial?.frequency ?: "Daily") }
    var selectedWeekdays by remember { mutableStateOf(initial?.selectedWeekdays ?: emptySet()) }
    var reminderEnabled by remember { mutableStateOf(initial?.reminderTime?.isNotBlank() == true) }
    var reminderTime by remember { mutableStateOf(initial?.reminderTime?.ifBlank { "8:00 AM" } ?: "8:00 AM") }
    var startDate by remember { mutableStateOf(initial?.startDate?.ifBlank { defaultStartDate } ?: defaultStartDate) }

    LaunchedEffect(voicePrefill) {
        if (voicePrefill != null) {
            name = voicePrefill.title
            category = voicePrefill.category
            if (voicePrefill.targetValue > 0f) {
                targetInput = formatAmount(voicePrefill.targetValue)
            }
            if (voicePrefill.unit.isNotBlank()) {
                unit = voicePrefill.unit
            }
            frequency = voicePrefill.frequency
        }
    }

    val isCustomValid = frequency != "Custom" || selectedWeekdays.isNotEmpty()
    val targetValueParsed = targetInput.toFloatOrNull()
    val isTargetValid = targetInput.isBlank() || (targetValueParsed != null && targetValueParsed > 0f)
    val canSave = name.isNotBlank() && isCustomValid && isTargetValid

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = TrackerCardSurface,
        scrimColor = Color.Black.copy(alpha = 0.35f),
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .imePadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // Sheet Header
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = if (initial == null) "Add Habit" else "Edit Habit",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 22.sp,
                    color = TrackerTextPrimary,
                )
                Text(
                    text = "Create a new habit to stay on track.",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    color = TrackerTextSecondary,
                )
            }

            // Habit Name Input with integrated microphone icon
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Habit Name",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TrackerTextPrimary,
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    placeholder = { Text("e.g. Drink Water", color = TrackerTextSecondary) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TrackerPrimaryOrange,
                        unfocusedBorderColor = TrackerBorder,
                        focusedContainerColor = TrackerSurfaceSecondary,
                        unfocusedContainerColor = TrackerSurfaceSecondary,
                    ),
                    trailingIcon = {
                        IconButton(onClick = onOpenVoiceInput) {
                            Icon(
                                imageVector = Icons.Outlined.Mic,
                                contentDescription = "Speak habit name",
                                tint = TrackerPrimaryOrange,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Category Selection — 2-row grid of 8 categories
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Category",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TrackerTextPrimary,
                )
                val rows = HabitCategories.chunked(4)
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    rows.forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { cat ->
                                val active = category.equals(cat, ignoreCase = true)
                                Surface(
                                    onClick = { category = cat },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (active) TrackerLightOrange else TrackerCardSurface,
                                    border = BorderStroke(
                                        width = if (active) 1.5.dp else 1.dp,
                                        color = if (active) TrackerPrimaryOrange else TrackerBorder,
                                    ),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        Icon(
                                            imageVector = materialHabitIcon(cat),
                                            contentDescription = null,
                                            tint = if (active) TrackerPrimaryOrange else TrackerIconDefault,
                                            modifier = Modifier.size(22.dp),
                                        )
                                        Text(
                                            text = cat,
                                            fontFamily = RhiviiTypography.UiSans,
                                            fontSize = 11.sp,
                                            fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                            color = if (active) TrackerPrimaryOrange else TrackerTextPrimary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Target & Unit Selector
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Target",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TrackerTextPrimary,
                )
                OutlinedTextField(
                    value = targetInput,
                    onValueChange = { targetInput = it.filter { ch -> ch.isDigit() || ch == '.' } },
                    placeholder = { Text("e.g. 8", color = TrackerTextSecondary) },
                    label = { Text("Numeric target (optional)") },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = TrackerPrimaryOrange,
                        unfocusedBorderColor = TrackerBorder,
                        focusedContainerColor = TrackerSurfaceSecondary,
                        unfocusedContainerColor = TrackerSurfaceSecondary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HabitUnits.forEach { u ->
                        val active = unit == u
                        Surface(
                            onClick = { unit = u },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TrackerLightOrange else TrackerCardSurface,
                            border = BorderStroke(1.dp, if (active) TrackerPrimaryOrange else TrackerBorder),
                        ) {
                            Text(
                                text = u,
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                                color = if (active) TrackerPrimaryOrange else TrackerTextPrimary,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                            )
                        }
                    }
                }
            }

            // Repeat Schedule
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Repeat Schedule",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TrackerTextPrimary,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    HabitFrequencies.forEach { f ->
                        val active = frequency == f
                        Surface(
                            onClick = { frequency = f },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) TrackerPrimaryOrange else TrackerCardSurface,
                            border = BorderStroke(1.dp, if (active) TrackerPrimaryOrange else TrackerBorder),
                            modifier = Modifier.weight(1f),
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(vertical = 10.dp),
                            ) {
                                Text(
                                    text = f,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.sp,
                                    fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (active) Color.White else TrackerTextPrimary,
                                )
                            }
                        }
                    }
                }

                if (frequency == "Custom") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        WeekdayItems.forEach { (calDay, shortLabel) ->
                            val picked = selectedWeekdays.contains(calDay)
                            Surface(
                                onClick = {
                                    selectedWeekdays = if (picked) selectedWeekdays - calDay else selectedWeekdays + calDay
                                },
                                shape = CircleShape,
                                color = if (picked) TrackerPrimaryOrange else TrackerSurfaceSecondary,
                                border = BorderStroke(1.dp, if (picked) TrackerPrimaryOrange else TrackerBorder),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = shortLabel,
                                        fontFamily = RhiviiTypography.UiSans,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (picked) Color.White else TrackerTextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Reminder Toggle + Time Picker
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = TrackerSurfaceSecondary,
                border = BorderStroke(1.dp, TrackerBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Outlined.NotificationsActive,
                                contentDescription = null,
                                tint = if (reminderEnabled) TrackerPrimaryOrange else TrackerIconDefault,
                                modifier = Modifier.size(22.dp),
                            )
                            Spacer(Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = "Reminder",
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TrackerTextPrimary,
                                )
                                Text(
                                    text = if (reminderEnabled) "Notify at $reminderTime" else "Off",
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.sp,
                                    color = TrackerTextSecondary,
                                )
                            }
                        }
                        Switch(
                            checked = reminderEnabled,
                            onCheckedChange = { reminderEnabled = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = TrackerPrimaryOrange,
                            ),
                        )
                    }

                    if (reminderEnabled) {
                        OutlinedButton(
                            onClick = {
                                val cal = Calendar.getInstance()
                                TimePickerDialog(
                                    context,
                                    { _, h, m ->
                                        val amPm = if (h >= 12) "PM" else "AM"
                                        val hr12 = if (h % 12 == 0) 12 else h % 12
                                        reminderTime = String.format(Locale.US, "%d:%02d %s", hr12, m, amPm)
                                    },
                                    cal.get(Calendar.HOUR_OF_DAY),
                                    cal.get(Calendar.MINUTE),
                                    false,
                                ).show()
                            },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, TrackerBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = "Select Time: $reminderTime",
                                color = TrackerPrimaryOrange,
                                fontFamily = RhiviiTypography.UiSans,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 13.sp,
                            )
                        }
                    }
                }
            }

            // Bottom Actions: Cancel & Save Habit
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, TrackerBorder),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp),
                ) {
                    Text(
                        text = "Cancel",
                        color = TrackerTextPrimary,
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                    )
                }
                Button(
                    enabled = canSave,
                    onClick = {
                        val target = targetInput.toFloatOrNull() ?: 0f
                        onSave(
                            (initial ?: HabitEntry(title = name.trim())).copy(
                                title = name.trim(),
                                category = category,
                                frequency = frequency,
                                selectedWeekdays = if (frequency == "Custom") selectedWeekdays else emptySet(),
                                reminderTime = if (reminderEnabled) reminderTime else "",
                                startDate = startDate,
                                targetValue = target,
                                unit = if (target > 0f) unit else "",
                            ),
                        )
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = TrackerPrimaryOrange,
                        disabledContainerColor = TrackerBorder,
                    ),
                    modifier = Modifier
                        .weight(1.3f)
                        .height(48.dp),
                ) {
                    Text(
                        text = "Save Habit",
                        color = if (canSave) Color.White else TrackerTextSecondary,
                        fontFamily = RhiviiTypography.UiSans,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    )
                }
            }

            Spacer(Modifier.height(14.dp))
        }
    }
}

@Composable
private fun VoiceHabitCaptureDialog(
    onDismiss: () -> Unit,
    onApplyDraft: (ParsedVoiceHabitDraft) -> Unit,
    onConfirmSave: (ParsedVoiceHabitDraft) -> Unit,
) {
    val context = LocalContext.current
    var recState by remember { mutableStateOf("Ready") } // Ready | Recording | Paused | Processing | Stopped
    var elapsedSec by remember { mutableIntStateOf(0) }
    var waveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var transcript by remember { mutableStateOf("") }
    var editableTitle by remember { mutableStateOf("") }
    var parsedPreview by remember { mutableStateOf<ParsedVoiceHabitDraft?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var tempFile by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            errorMsg = "Microphone permission is required for voice habit creation."
        }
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
            waveform = (waveform + (amp / 18000f).coerceIn(0.08f, 1f)).takeLast(30)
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
            val f = File(context.cacheDir, "voice_habit_${System.currentTimeMillis()}.m4a")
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
                    override fun onEndOfSpeech() {
                        if (recState == "Recording") recState = "Processing"
                    }
                    override fun onError(error: Int) {
                        if (recState == "Recording" || recState == "Processing") {
                            errorMsg = "Could not transcribe speech clearly. Try again or edit below."
                            recState = "Stopped"
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        val txt = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (txt.isNotBlank()) {
                            transcript = txt
                            val parsed = parseSpokenHabit(txt)
                            parsedPreview = parsed
                            editableTitle = parsed.title
                        }
                        recState = "Stopped"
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
            errorMsg = "Could not start recording. Check microphone availability."
            recState = "Ready"
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        containerColor = TrackerCardSurface,
        title = {
            Text(
                text = "Voice Habit",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
                color = TrackerTextPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Try: \"Track drinking eight glasses of water daily\" or \"Add a thirty-minute workout habit\"",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 12.sp,
                    color = TrackerTextSecondary,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = recState,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TrackerPrimaryOrange,
                    )
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = TrackerTextPrimary,
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(42.dp),
                ) {
                    val bars = if (waveform.isEmpty()) List(20) { 0.1f } else waveform
                    val slotW = size.width / bars.size
                    val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                    bars.forEachIndexed { i, amp ->
                        val h = (size.height * amp).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = if (recState == "Recording") TrackerPrimaryOrange else TrackerBorder,
                            topLeft = Offset(i * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        color = TrackerError,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (recState == "Ready" || recState == "Stopped") {
                        Button(
                            onClick = { startRecording() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TrackerPrimaryOrange),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (recState == "Stopped") "Record Again" else "Start Recording", color = Color.White, fontSize = 12.5.sp)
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
                            shape = RoundedCornerShape(10.dp),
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
                                if (transcript.isNotBlank()) {
                                    val p = parseSpokenHabit(transcript)
                                    parsedPreview = p
                                    editableTitle = p.title
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = TrackerPrimaryOrange),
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
                        if (it.isNotBlank()) {
                            val p = parseSpokenHabit(it)
                            parsedPreview = p
                            editableTitle = p.title
                        } else {
                            parsedPreview = null
                            editableTitle = ""
                        }
                    },
                    label = { Text("Recognised speech") },
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                parsedPreview?.let { p ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = TrackerLightOrange.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, TrackerPrimaryOrange.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = "Preview & Confirm",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = TrackerPrimaryOrange,
                            )
                            OutlinedTextField(
                                value = editableTitle,
                                onValueChange = { editableTitle = it },
                                label = { Text("Habit Name") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            val targetLabel = if (p.targetValue > 0f) "${formatAmount(p.targetValue)} ${p.unit}" else "No numeric target"
                            Text(
                                text = "Category: ${p.category} · Target: $targetLabel · ${p.frequency}",
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                color = TrackerTextSecondary,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                TextButton(
                    enabled = editableTitle.isNotBlank() && parsedPreview != null,
                    onClick = {
                        val finalDraft = parsedPreview!!.copy(title = editableTitle.trim())
                        cleanup()
                        onApplyDraft(finalDraft)
                    },
                ) {
                    Text("Edit Details", color = TrackerPrimaryOrange)
                }
                Button(
                    enabled = editableTitle.isNotBlank() && parsedPreview != null,
                    onClick = {
                        val finalDraft = parsedPreview!!.copy(title = editableTitle.trim())
                        cleanup()
                        onConfirmSave(finalDraft)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = TrackerPrimaryOrange),
                ) {
                    Text("Save", color = Color.White)
                }
            }
        },
        dismissButton = {
            TextButton(onClick = { cleanup(); onDismiss() }) {
                Text("Cancel", color = TrackerTextSecondary)
            }
        },
    )
}
