package com.voicereminder.ui

import android.Manifest
import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Spa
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
import androidx.compose.material3.Surface
import com.voicereminder.ui.components.RhiviiCalendarDatePickerDialog
import com.voicereminder.ui.components.WellbeingVoiceCommandDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.alarm.AlarmScheduler
import com.voicereminder.data.DevotionalRoutine
import com.voicereminder.data.DevotionalSessionLog
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.MantraLibraryItem
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.delay
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class DevotionalTab(val label: String) {
    TODAY("Today"),
    CHANT("Chant"),
    ROUTINES("Routines"),
    LIBRARY("Library"),
}

private val LibraryCategories = listOf(
    "All", "Mantras", "Prayers", "Chants", "Scripture Reading", "Saved Audio", "Personal Recordings",
)

private val RepetitionPresets = listOf(11, 21, 51, 108)

private fun parseDevotionalTimeToMillis(timeLabel: String): Long? {
    val sdfTime = SimpleDateFormat("h:mm a", Locale.US)
    val t = runCatching { sdfTime.parse(timeLabel.trim().uppercase(Locale.US)) }.getOrNull() ?: return null
    val calNow = Calendar.getInstance()
    val calTime = Calendar.getInstance().apply { time = t }
    calNow.set(Calendar.HOUR_OF_DAY, calTime.get(Calendar.HOUR_OF_DAY))
    calNow.set(Calendar.MINUTE, calTime.get(Calendar.MINUTE))
    calNow.set(Calendar.SECOND, 0)
    calNow.set(Calendar.MILLISECOND, 0)
    if (calNow.timeInMillis <= System.currentTimeMillis()) {
        calNow.add(Calendar.DAY_OF_YEAR, 1)
    }
    return calNow.timeInMillis
}

private fun syncDevotionalAlarm(context: Context, routine: DevotionalRoutine) {
    val alarmId = "dev_${routine.id}"
    AlarmScheduler.cancel(context, alarmId)
    if (routine.enabled) {
        val targetMillis = parseDevotionalTimeToMillis(routine.scheduledTime) ?: return
        AlarmScheduler.schedule(
            context,
            alarmId,
            "${routine.title}: ${routine.phrase.ifBlank { routine.title }}",
            targetMillis,
        )
    }
}

private fun formatDevotionalDay(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(d)
}

@Composable
fun DevotionalSpaceScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(DevotionalTab.TODAY) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var routines by remember { mutableStateOf(LifeManagementStore.getDevotionalRoutines(context)) }
    var library by remember { mutableStateOf(LifeManagementStore.getMantraLibrary(context)) }
    var logs by remember { mutableStateOf(LifeManagementStore.getDevotionalLogs(context)) }

    var showRoutineDialog by remember { mutableStateOf(false) }
    var editingRoutine by remember { mutableStateOf<DevotionalRoutine?>(null) }
    var showAddPhraseDialog by remember { mutableStateOf(false) }
    var activeItemIndex by rememberSaveable { mutableIntStateOf(0) }
    var showCalendarPicker by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    fun openDatePicker() {
        showCalendarPicker = true
    }

    Scaffold(
        containerColor = RhiviiColors.DashboardBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showVoiceDialog = true },
                shape = CircleShape,
                containerColor = RhiviiColors.DashboardPrimary,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier.size(56.dp),
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = "Voice Devotional Command", modifier = Modifier.size(24.dp))
            }
        },
    ) { innerPadding ->
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(innerPadding)
            .background(RhiviiColors.DashboardBg)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp),
    ) {
        Spacer(Modifier.height(8.dp))

        // ── Header ──────────────────────────────────────────────────────────────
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
                        text = "Devotional Space",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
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
                        Icon(Icons.Outlined.Search, contentDescription = "Search", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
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
                    placeholder = { Text("Search phrases, routines or audio...") },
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

        Spacer(Modifier.height(14.dp))

        // ── Tabs: Today | Chant | Routines | Library ────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DevotionalTab.entries.forEach { tab ->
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
                            fontSize = 12.5.sp,
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            color = if (selected) Color.White else RhiviiColors.DashboardTextPrimary,
                            maxLines = 1,
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        when (selectedTab) {
            DevotionalTab.TODAY -> DevotionalTodaySection(
                dayKey = selectedDayKey,
                routines = routines,
                logs = logs,
                onToggleRoutineDone = { routine, checked ->
                    val updatedDates = routine.completedDates.toMutableSet()
                    if (checked) updatedDates.add(selectedDayKey) else updatedDates.remove(selectedDayKey)
                    val updated = routines.map {
                        if (it.id == routine.id) it.copy(completedDates = updatedDates) else it
                    }
                    routines = LifeManagementStore.saveDevotionalRoutines(context, updated)
                },
                onCreateRoutine = { showRoutineDialog = true },
                onOpenChant = { selectedTab = DevotionalTab.CHANT },
            )

            DevotionalTab.CHANT -> DevotionalChantPlayerSection(
                library = library,
                activeIndex = activeItemIndex,
                onSelectIndex = { activeItemIndex = it },
                onToggleFavorite = { item ->
                    library = LifeManagementStore.saveMantraLibrary(
                        context,
                        library.map { if (it.id == item.id) it.copy(isFavorite = !it.isFavorite) else it },
                    )
                },
                onLogSession = { title, reps, mins ->
                    val entry = DevotionalSessionLog(title = title, repetitions = reps, minutesSpent = mins, dayKey = selectedDayKey)
                    logs = LifeManagementStore.saveDevotionalLogs(context, listOf(entry) + logs)
                },
                onAddPhrase = { showAddPhraseDialog = true },
            )

            DevotionalTab.ROUTINES -> DevotionalRoutinesSection(
                routines = routines.filter {
                    val q = searchQuery.trim()
                    q.isEmpty() || it.title.contains(q, ignoreCase = true) || it.phrase.contains(q, ignoreCase = true)
                },
                onCreateRoutine = {
                    editingRoutine = null
                    showRoutineDialog = true
                },
                onEditRoutine = {
                    editingRoutine = it
                    showRoutineDialog = true
                },
                onToggleEnabled = { r, enabled ->
                    val updated = r.copy(enabled = enabled)
                    routines = LifeManagementStore.saveDevotionalRoutines(
                        context,
                        routines.map { if (it.id == r.id) updated else it },
                    )
                    syncDevotionalAlarm(context, updated)
                },
                onDeleteRoutine = { r ->
                    AlarmScheduler.cancel(context, "dev_${r.id}")
                    routines = LifeManagementStore.saveDevotionalRoutines(
                        context,
                        routines.filterNot { it.id == r.id },
                    )
                },
            )

            DevotionalTab.LIBRARY -> DevotionalLibrarySection(
                library = library,
                searchQuery = searchQuery,
                onAddPhrase = { showAddPhraseDialog = true },
                onToggleFavorite = { item ->
                    library = LifeManagementStore.saveMantraLibrary(
                        context,
                        library.map { if (it.id == item.id) it.copy(isFavorite = !it.isFavorite) else it },
                    )
                },
                onPlayInChant = { item ->
                    val idx = library.indexOfFirst { it.id == item.id }
                    if (idx >= 0) activeItemIndex = idx
                    selectedTab = DevotionalTab.CHANT
                },
                onDeleteItem = { item ->
                    library = LifeManagementStore.saveMantraLibrary(context, library.filterNot { it.id == item.id })
                },
            )
        }

        Spacer(Modifier.height(92.dp))
    }
    }

    if (showCalendarPicker) {
        RhiviiCalendarDatePickerDialog(
            initialDayKey = selectedDayKey,
            disableFutureDates = false,
            onDismiss = { showCalendarPicker = false },
            onConfirm = { newKey ->
                selectedDayKey = newKey
                showCalendarPicker = false
            },
        )
    }

    if (showVoiceDialog) {
        WellbeingVoiceCommandDialog(
            title = "Voice Devotional Command",
            exampleHint = "Try: \"Play my morning mantra.\"",
            confirmationLabel = "Open Chant Player",
            onDismiss = { showVoiceDialog = false },
            onConfirmTranscript = { _ ->
                showVoiceDialog = false
                selectedTab = DevotionalTab.CHANT
            },
        )
    }

    // ── Create / Edit Routine Dialog ────────────────────────────────────────────
    if (showRoutineDialog) {
        DevotionalRoutineDialog(
            initial = editingRoutine,
            library = library,
            onDismiss = {
                showRoutineDialog = false
                editingRoutine = null
            },
            onSave = { saved ->
                val updated = if (editingRoutine != null) {
                    routines.map { if (it.id == saved.id) saved else it }
                } else {
                    routines + saved
                }
                routines = LifeManagementStore.saveDevotionalRoutines(context, updated)
                syncDevotionalAlarm(context, saved)
                showRoutineDialog = false
                editingRoutine = null
            },
        )
    }

    // ── Add Custom Phrase / Audio / Recording Dialog ────────────────────────────
    if (showAddPhraseDialog) {
        AddPhraseOrAudioDialog(
            onDismiss = { showAddPhraseDialog = false },
            onSave = { item ->
                library = LifeManagementStore.saveMantraLibrary(context, listOf(item) + library)
                showAddPhraseDialog = false
            },
        )
    }
}

@Composable
private fun DevotionalTodaySection(
    dayKey: String,
    routines: List<DevotionalRoutine>,
    logs: List<DevotionalSessionLog>,
    onToggleRoutineDone: (DevotionalRoutine, Boolean) -> Unit,
    onCreateRoutine: () -> Unit,
    onOpenChant: () -> Unit,
) {
    val dayLogs = logs.filter { it.dayKey == dayKey }
    val totalReps = dayLogs.sumOf { it.repetitions }
    val totalMins = dayLogs.sumOf { it.minutesSpent }
    val activeRoutines = routines.filter { it.enabled }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── Daily Progress Card ─────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Daily Progress (${formatDevotionalDay(dayKey)})",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = RhiviiColors.DashboardTextPrimary,
                )
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DevotionalStatPill("Routines", "${activeRoutines.count { it.completedDates.contains(dayKey) }}/${activeRoutines.size}", RhiviiColors.DashboardPrimary, Modifier.weight(1f))
                    DevotionalStatPill("Repetitions", totalReps.toString(), RhiviiColors.DashboardTextPrimary, Modifier.weight(1f))
                    DevotionalStatPill("Minutes", "${totalMins}m", RhiviiColors.DashboardTextPrimary, Modifier.weight(1f))
                }
                Text(
                    text = "All devotional routines are optional and paced to your own preference.",
                    fontSize = 11.5.sp,
                    color = RhiviiColors.DashboardTextSecondary,
                )
            }
        }

        // ── Active Routines ─────────────────────────────────────────────────────
        if (activeRoutines.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.SelfImprovement,
                title = "No devotional routines enabled",
                description = "Devotional routines are completely optional. Create your own prayer, mantra, or reflection routine whenever you wish.",
                primaryActionLabel = "Create Routine",
                onPrimaryAction = onCreateRoutine,
                secondaryActionLabel = "Open Chant Counter",
                onSecondaryAction = onOpenChant,
                compact = true,
            )
        } else {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Today's Devotional Routines", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    activeRoutines.forEach { r ->
                        val done = r.completedDates.contains(dayKey)
                        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                            Checkbox(
                                checked = done,
                                onCheckedChange = { onToggleRoutineDone(r, it) },
                                colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.DashboardPrimary),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title, fontWeight = FontWeight.SemiBold, fontSize = 14.5.sp)
                                Text("${r.phrase} · ${r.scheduledTime} · Target ${r.repetitionTarget}", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                        }
                    }
                }
            }
        }

        // ── Weekly History ──────────────────────────────────────────────────────
        if (logs.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Recent Sessions", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    logs.take(5).forEach { log ->
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("${log.title} (${formatDevotionalDay(log.dayKey)})", fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text("${log.repetitions} reps · ${log.minutesSpent}m", fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevotionalStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = RhiviiColors.DashboardBg,
        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
        modifier = modifier,
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(value, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = color)
            Text(label, fontSize = 10.5.sp, color = RhiviiColors.DashboardTextSecondary, maxLines = 1)
        }
    }
}

@Composable
private fun DevotionalChantPlayerSection(
    library: List<MantraLibraryItem>,
    activeIndex: Int,
    onSelectIndex: (Int) -> Unit,
    onToggleFavorite: (MantraLibraryItem) -> Unit,
    onLogSession: (title: String, reps: Int, mins: Int) -> Unit,
    onAddPhrase: () -> Unit,
) {
    val context = LocalContext.current
    var currentPhrase by rememberSaveable { mutableStateOf("Radhe Radhe") }
    var targetCount by rememberSaveable { mutableIntStateOf(108) }
    var currentCount by rememberSaveable { mutableIntStateOf(0) }
    var customTargetInput by rememberSaveable { mutableStateOf("") }
    var repeatMode by rememberSaveable { mutableStateOf(false) }
    var playbackSpeed by rememberSaveable { mutableFloatStateOf(1.0f) }
    var isPlaying by remember { mutableStateOf(false) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var sessionSavedNotice by remember { mutableStateOf(false) }

    val activeItem = library.getOrNull(activeIndex)
    LaunchedEffect(activeItem?.id) {
        if (activeItem != null) {
            currentPhrase = activeItem.phrase.ifBlank { activeItem.title }
        }
    }

    var player by remember { mutableStateOf<MediaPlayer?>(null) }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                engine.language = Locale.getDefault()
                ttsReady = true
            }
        }
        tts = engine
        onDispose {
            player?.release()
            player = null
            engine.stop()
            engine.shutdown()
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                am.abandonAudioFocusRequest(
                    AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN).build(),
                )
            }
        }
    }

    LaunchedEffect(isPlaying) {
        while (isPlaying) {
            delay(1000L)
            elapsedSeconds++
        }
    }

    fun stopAudio() {
        runCatching { player?.stop() }
        player?.release()
        player = null
        tts?.stop()
        isPlaying = false
    }

    fun startAudio() {
        playbackError = null
        val uriStr = activeItem?.audioUri
        if (!uriStr.isNullOrBlank()) {
            runCatching {
                player?.release()
                val mp = MediaPlayer().apply {
                    setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .build(),
                    )
                    setDataSource(context, Uri.parse(uriStr))
                    isLooping = repeatMode
                    prepare()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                        playbackParams = playbackParams.setSpeed(playbackSpeed)
                    }
                    setOnCompletionListener {
                        if (!repeatMode) isPlaying = false
                    }
                    start()
                }
                player = mp
                isPlaying = true
            }.onFailure {
                playbackError = "Audio file is missing or cannot be played."
                isPlaying = false
            }
        } else if (ttsReady) {
            tts?.setSpeechRate(playbackSpeed)
            tts?.speak(currentPhrase, TextToSpeech.QUEUE_FLUSH, null, "chant_tts")
            isPlaying = true
        } else {
            playbackError = "No audio file attached and speech engine is not ready."
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── Audio & Chant Player Card ───────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = activeItem?.title ?: currentPhrase,
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 20.sp,
                            color = RhiviiColors.DashboardTextPrimary,
                        )
                        Text(
                            text = if (activeItem?.audioUri != null) "User audio · ${elapsedSeconds / 60}m ${elapsedSeconds % 60}s"
                            else "Spoken phrase · ${elapsedSeconds / 60}m ${elapsedSeconds % 60}s",
                            fontSize = 12.sp,
                            color = RhiviiColors.DashboardTextSecondary,
                        )
                    }
                    if (activeItem != null) {
                        IconButton(onClick = { onToggleFavorite(activeItem) }) {
                            Icon(
                                if (activeItem.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Favourite",
                                tint = if (activeItem.isFavorite) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary,
                            )
                        }
                    }
                }

                if (playbackError != null) {
                    Text(playbackError!!, fontSize = 12.sp, color = Color(0xFFD93025))
                }

                LinearProgressIndicator(
                    progress = { (currentCount.toFloat() / targetCount.coerceAtLeast(1)).coerceIn(0f, 1f) },
                    color = RhiviiColors.DashboardPrimary,
                    trackColor = RhiviiColors.DashboardBorder,
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            if (library.isNotEmpty()) {
                                stopAudio()
                                onSelectIndex((activeIndex - 1 + library.size) % library.size)
                            }
                        },
                    ) { Icon(Icons.Filled.SkipPrevious, contentDescription = "Previous") }

                    Surface(
                        onClick = { if (isPlaying) stopAudio() else startAudio() },
                        shape = CircleShape,
                        color = RhiviiColors.DashboardPrimary,
                        modifier = Modifier.size(54.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                contentDescription = if (isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(26.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            if (library.isNotEmpty()) {
                                stopAudio()
                                onSelectIndex((activeIndex + 1) % library.size)
                            }
                        },
                    ) { Icon(Icons.Filled.SkipNext, contentDescription = "Next") }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf(0.75f, 1.0f, 1.25f).forEach { spd ->
                            val active = playbackSpeed == spd
                            Surface(
                                onClick = { playbackSpeed = spd },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary.copy(alpha = 0.14f) else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                            ) {
                                Text("${spd}x", fontSize = 11.5.sp, color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }
                    Surface(
                        onClick = { repeatMode = !repeatMode },
                        shape = RoundedCornerShape(8.dp),
                        color = if (repeatMode) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Repeat, null, tint = if (repeatMode) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Repeat", fontSize = 11.5.sp, color = if (repeatMode) Color.White else RhiviiColors.DashboardTextPrimary)
                        }
                    }
                }
            }
        }

        // ── Repetition Counter ──────────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text("Repetition Counter", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                Text(
                    text = "$currentCount / $targetCount",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DashboardPrimary,
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.horizontalScroll(rememberScrollState())) {
                    RepetitionPresets.forEach { preset ->
                        val active = targetCount == preset
                        Surface(
                            onClick = { targetCount = preset },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text("$preset", fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = customTargetInput,
                        onValueChange = { customTargetInput = it.filter(Char::isDigit) },
                        label = { Text("Custom count") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedButton(
                        onClick = {
                            val v = customTargetInput.toIntOrNull()
                            if (v != null && v > 0) targetCount = v
                        },
                    ) { Text("Set") }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedButton(onClick = { if (currentCount > 0) currentCount-- }) {
                        Icon(Icons.Filled.Remove, contentDescription = "Decrement")
                    }
                    Button(
                        onClick = { currentCount++ },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                    ) {
                        Text("+1 Chant", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                    }
                    TextButton(onClick = { currentCount = 0 }) { Text("Reset") }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = onAddPhrase,
                        modifier = Modifier.weight(1f),
                    ) { Text("Custom Phrase", fontSize = 12.5.sp) }
                    Button(
                        enabled = currentCount > 0,
                        onClick = {
                            onLogSession(activeItem?.title ?: currentPhrase, currentCount, (elapsedSeconds / 60).coerceAtLeast(1))
                            sessionSavedNotice = true
                            currentCount = 0
                            elapsedSeconds = 0
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                        modifier = Modifier.weight(1f),
                    ) { Text("Log Session", color = Color.White, fontSize = 12.5.sp) }
                }
                if (sessionSavedNotice) {
                    Text("Session saved to Today's progress.", fontSize = 12.sp, color = Color(0xFF2D8A57))
                }
            }
        }
    }
}

@Composable
private fun DevotionalRoutinesSection(
    routines: List<DevotionalRoutine>,
    onCreateRoutine: () -> Unit,
    onEditRoutine: (DevotionalRoutine) -> Unit,
    onToggleEnabled: (DevotionalRoutine, Boolean) -> Unit,
    onDeleteRoutine: (DevotionalRoutine) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onCreateRoutine,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Create Routine", color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        if (routines.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Schedule,
                title = "No personal routines yet",
                description = "Create routines like Morning Prayer, Daily Chant, Evening Reflection, or Gratitude Practice.",
                compact = true,
            )
        } else {
            routines.forEach { r ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(r.title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                                Text("${r.phrase} · ${r.scheduledTime} · ${r.frequency} · Target ${r.repetitionTarget}", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                            }
                            Switch(
                                checked = r.enabled,
                                onCheckedChange = { onToggleEnabled(r, it) },
                                colors = SwitchDefaults.colors(checkedTrackColor = RhiviiColors.DashboardPrimary),
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            TextButton(onClick = { onEditRoutine(r) }) {
                                Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Edit", fontSize = 12.sp)
                            }
                            TextButton(onClick = { onDeleteRoutine(r) }) {
                                Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025), modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Delete", fontSize = 12.sp, color = Color(0xFFD93025))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevotionalLibrarySection(
    library: List<MantraLibraryItem>,
    searchQuery: String,
    onAddPhrase: () -> Unit,
    onToggleFavorite: (MantraLibraryItem) -> Unit,
    onPlayInChant: (MantraLibraryItem) -> Unit,
    onDeleteItem: (MantraLibraryItem) -> Unit,
) {
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    val filtered = remember(library, selectedCategory, searchQuery) {
        val q = searchQuery.trim()
        library.filter { item ->
            val catOk = selectedCategory == "All" || item.category.equals(selectedCategory, ignoreCase = true)
            val qOk = q.isEmpty() || item.title.contains(q, ignoreCase = true) || item.phrase.contains(q, ignoreCase = true)
            catOk && qOk
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onAddPhrase,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Phrase, Audio or Recording", color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LibraryCategories.forEach { cat ->
                val active = selectedCategory == cat
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                ) {
                    Text(cat, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.AutoMirrored.Outlined.MenuBook,
                title = "Your personal library is empty",
                description = "Add your own phrases (such as Radhe Radhe, Jai Shree Ram, Om Namah Shivaya, or personal prayers), upload audio, or record your voice.",
                primaryActionLabel = "Add Entry",
                onPrimaryAction = onAddPhrase,
                compact = true,
            )
        } else {
            filtered.forEach { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = 15.sp)
                            Text("${item.category} · User-provided", fontSize = 11.5.sp, color = RhiviiColors.DashboardPrimary)
                            if (item.description.isNotBlank()) {
                                Text(item.description, fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { onToggleFavorite(item) }, modifier = Modifier.size(30.dp)) {
                            Icon(if (item.isFavorite) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder, contentDescription = "Favourite", tint = if (item.isFavorite) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary, modifier = Modifier.size(18.dp))
                        }
                        IconButton(onClick = { onPlayInChant(item) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Filled.PlayArrow, contentDescription = "Open in player", tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = { onDeleteItem(item) }, modifier = Modifier.size(30.dp)) {
                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(17.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DevotionalRoutineDialog(
    initial: DevotionalRoutine?,
    library: List<MantraLibraryItem>,
    onDismiss: () -> Unit,
    onSave: (DevotionalRoutine) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var phrase by remember { mutableStateOf(initial?.phrase ?: "") }
    var scheduledTime by remember { mutableStateOf(initial?.scheduledTime ?: "7:00 AM") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: "Daily") }
    var repTarget by remember { mutableStateOf((initial?.repetitionTarget ?: 108).toString()) }
    var audioUri by remember { mutableStateOf(initial?.audioUri) }
    var notificationMode by remember { mutableStateOf(initial?.notificationMode ?: "Silent") }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) audioUri = uri.toString()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text(if (initial == null) "Create Devotional Routine" else "Edit Routine", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Routine title (e.g. Morning Prayer)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phrase, onValueChange = { phrase = it }, label = { Text("Mantra or reflection phrase") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                if (library.isNotEmpty()) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        library.take(5).forEach { lib ->
                            Surface(
                                onClick = {
                                    phrase = lib.phrase.ifBlank { lib.title }
                                    if (lib.audioUri != null) audioUri = lib.audioUri
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) { Text(lib.title, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = {
                            val cal = Calendar.getInstance()
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    val amPm = if (h >= 12) "PM" else "AM"
                                    val hr12 = if (h % 12 == 0) 12 else h % 12
                                    scheduledTime = String.format(Locale.US, "%d:%02d %s", hr12, m, amPm)
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false,
                            ).show()
                        },
                        modifier = Modifier.weight(1f),
                    ) { Text(scheduledTime, fontSize = 12.sp) }
                    OutlinedButton(onClick = { audioPicker.launch("audio/*") }, modifier = Modifier.weight(1f)) {
                        Text(if (audioUri != null) "Audio Set" else "Pick Audio", fontSize = 12.sp)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = repTarget,
                        onValueChange = { repTarget = it.filter(Char::isDigit) },
                        label = { Text("Repetition target") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.weight(1f),
                    )
                    Row(modifier = Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        listOf("Silent", "Spoken").forEach { mode ->
                            val active = notificationMode == mode
                            Surface(
                                onClick = { notificationMode = mode },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                                modifier = Modifier.weight(1f),
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(vertical = 12.dp)) {
                                    Text(mode, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary)
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: DevotionalRoutine(title = title.trim(), phrase = phrase.trim())).copy(
                            title = title.trim(),
                            phrase = phrase.trim().ifEmpty { title.trim() },
                            scheduledTime = scheduledTime,
                            frequency = frequency,
                            repetitionTarget = repTarget.toIntOrNull()?.coerceAtLeast(1) ?: 108,
                            audioUri = audioUri,
                            notificationMode = notificationMode,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save Routine", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun AddPhraseOrAudioDialog(
    onDismiss: () -> Unit,
    onSave: (MantraLibraryItem) -> Unit,
) {
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var phrase by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Mantras") }
    var description by remember { mutableStateOf("") }
    var audioUri by remember { mutableStateOf<String?>(null) }
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var recordedPath by remember { mutableStateOf<String?>(null) }
    var recordError by remember { mutableStateOf<String?>(null) }

    val audioPicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) audioUri = uri.toString()
    }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) recordError = "Microphone permission is needed to record your voice."
    }

    DisposableEffect(Unit) {
        onDispose {
            runCatching { recorder?.stop() }
            recorder?.release()
            recorder = null
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = { Text("Add Phrase or Audio", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Radhe Radhe", "Jai Shree Ram", "Om Namah Shivaya").forEach { ex ->
                        Surface(
                            onClick = {
                                if (title.isBlank()) title = ex
                                phrase = ex
                            },
                            shape = RoundedCornerShape(8.dp),
                            color = RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) { Text(ex, fontSize = 11.5.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phrase, onValueChange = { phrase = it }, label = { Text("Phrase / Text") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    LibraryCategories.filterNot { it == "All" }.forEach { c ->
                        val active = category == c
                        Surface(
                            onClick = { category = c },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) { Text(c, fontSize = 11.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)) }
                    }
                }

                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { audioPicker.launch("audio/*") }, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.MusicNote, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (audioUri != null) "Audio Set" else "Upload Audio", fontSize = 11.5.sp)
                    }
                    OutlinedButton(
                        onClick = {
                            if (isRecording) {
                                runCatching { recorder?.stop() }
                                recorder?.release()
                                recorder = null
                                isRecording = false
                                recordedPath?.let { audioUri = Uri.fromFile(File(it)).toString() }
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                if (!hasPerm) {
                                    micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                } else {
                                    runCatching {
                                        val outFile = File(context.filesDir, "devotion_${System.currentTimeMillis()}.m4a")
                                        val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
                                        rec.setAudioSource(MediaRecorder.AudioSource.MIC)
                                        rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                                        rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                                        rec.setOutputFile(outFile.absolutePath)
                                        rec.prepare()
                                        rec.start()
                                        recorder = rec
                                        recordedPath = outFile.absolutePath
                                        isRecording = true
                                        recordError = null
                                    }.onFailure {
                                        recordError = "Could not start recording."
                                    }
                                }
                            }
                        },
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(if (isRecording) Icons.Filled.Stop else Icons.Outlined.Mic, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (isRecording) "Stop Rec" else "Record Voice", fontSize = 11.5.sp)
                    }
                }
                if (recordError != null) {
                    Text(recordError!!, fontSize = 11.5.sp, color = Color(0xFFD93025))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = title.isNotBlank() || phrase.isNotBlank(),
                onClick = {
                    val cleanTitle = title.trim().ifEmpty { phrase.trim() }
                    val cleanPhrase = phrase.trim().ifEmpty { cleanTitle }
                    onSave(
                        MantraLibraryItem(
                            title = cleanTitle,
                            phrase = cleanPhrase,
                            category = category,
                            description = description.trim(),
                            audioUri = audioUri,
                            isUserProvided = true,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
