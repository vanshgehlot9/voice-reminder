package com.voicereminder.ui

import android.content.Context
import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.TrendingUp
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.voicereminder.R
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.ui.components.RhiviiCalendarDatePickerDialog
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import java.text.SimpleDateFormat
import java.util.Locale

// Universal RHIVII Design System tokens
private val WellbeingBg = Color(0xFFFFFFFF)
private val WellbeingCardSurface = Color(0xFFFFFFFF)
private val WellbeingSurfaceSecondary = Color(0xFFFAFAFA)
private val WellbeingPrimaryOrange = Color(0xFFC96A2E)
private val WellbeingLightOrange = Color(0xFFFCEBDD)
private val WellbeingTextPrimary = Color(0xFF252525)
private val WellbeingTextSecondary = Color(0xFF6B6B6B)
private val WellbeingIconDefault = Color(0xFF303030)
private val WellbeingBorder = Color(0xFFEAEAEA)

// Restrained category icon tints (cards stay universal #FFFFFF)
private val AccentNutrition = Color(0xFFC96A2E)
private val AccentMedicine = Color(0xFF3977A8)
private val AccentEmotional = Color(0xFFB54B5A)
private val AccentDevotion = Color(0xFF258653)

private fun formatWellbeingDateLabel(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today's Overview"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return "Overview"
    return "Overview · " + SimpleDateFormat("d MMM", Locale.getDefault()).format(date)
}

private fun formatSelectedChipDate(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val date = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM yyyy", Locale.getDefault()).format(date)
}

@Composable
fun WellbeingScreen(
    uiState: HomeUiState,
    onBack: () -> Unit,
    onOpenNutrition: () -> Unit,
    onOpenMedicine: () -> Unit,
    onOpenEmotionalSupport: () -> Unit,
    onOpenDevotion: () -> Unit,
    onOpenNotes: () -> Unit,
    onStartVoiceRecording: () -> Unit,
    onSubmitVoiceCommand: (String) -> Unit,
    onOpenProfile: () -> Unit = {},
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val todayKey = remember { LifeManagementStore.todayKey() }
    var selectedDayKey by rememberSaveable { mutableStateOf(todayKey) }

    val profilePrefs = remember { context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE) }
    val userFullName = remember { profilePrefs.getString("full_name", "")?.trim().orEmpty() }
    val userInitial = remember(userFullName) { userFullName.firstOrNull()?.uppercaseChar()?.toString() ?: "V" }
    val profilePhotoPath = remember { profilePrefs.getString("profile_photo_path", null) }
    val profileBitmap = remember(profilePhotoPath) {
        if (!profilePhotoPath.isNullOrBlank()) {
            runCatching { BitmapFactory.decodeFile(profilePhotoPath)?.asImageBitmap() }.getOrNull()
        } else null
    }

    var nutrition by remember(selectedDayKey) { mutableStateOf(LifeManagementStore.getNutrition(context, selectedDayKey)) }
    var medicines by remember { mutableStateOf(LifeManagementStore.getMedicines(context)) }
    var moodEntries by remember { mutableStateOf(LifeManagementStore.getMoodEntries(context)) }
    var devotionalRoutines by remember { mutableStateOf(LifeManagementStore.getDevotionalRoutines(context)) }
    var devotionalLogs by remember { mutableStateOf(LifeManagementStore.getDevotionalLogs(context)) }

    var showCalendarPicker by remember { mutableStateOf(false) }
    var showVoiceIntentDialog by remember { mutableStateOf(false) }
    var pendingMedVoiceConfirm by remember { mutableStateOf<String?>(null) }

    DisposableEffect(lifecycleOwner, selectedDayKey) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                nutrition = LifeManagementStore.getNutrition(context, selectedDayKey)
                medicines = LifeManagementStore.getMedicines(context)
                moodEntries = LifeManagementStore.getMoodEntries(context)
                devotionalRoutines = LifeManagementStore.getDevotionalRoutines(context)
                devotionalLogs = LifeManagementStore.getDevotionalLogs(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = WellbeingBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        floatingActionButton = {
            // Global floating Chat bubble stacks directly above this FAB in MainActivity.kt
            FloatingActionButton(
                onClick = { showVoiceIntentDialog = true },
                shape = CircleShape,
                containerColor = WellbeingPrimaryOrange,
                contentColor = Color.White,
                elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                modifier = Modifier.size(56.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Mic,
                    contentDescription = "Voice Wellbeing Assistant",
                    modifier = Modifier.size(24.dp),
                )
            }
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(WellbeingBg)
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
                        color = WellbeingCardSurface,
                        border = BorderStroke(1.dp, WellbeingBorder),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = WellbeingIconDefault,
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
                        color = WellbeingTextPrimary,
                    )
                }

                Surface(
                    onClick = onOpenProfile,
                    shape = CircleShape,
                    color = WellbeingLightOrange,
                    border = BorderStroke(1.dp, WellbeingPrimaryOrange.copy(alpha = 0.25f)),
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
                                color = WellbeingPrimaryOrange,
                            )
                        }
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            // ── Heading + Subtitle + Branded Calendar Trigger ───────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Wellbeing",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = WellbeingTextPrimary,
                    )
                }

                Spacer(Modifier.width(12.dp))

                Surface(
                    onClick = { showCalendarPicker = true },
                    shape = CircleShape,
                    color = if (selectedDayKey != todayKey) WellbeingLightOrange else WellbeingCardSurface,
                    border = BorderStroke(
                        1.dp,
                        if (selectedDayKey != todayKey) WellbeingPrimaryOrange else WellbeingBorder,
                    ),
                    modifier = Modifier.size(48.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.CalendarMonth,
                            contentDescription = "Open Calendar Date Picker",
                            tint = if (selectedDayKey != todayKey) WellbeingPrimaryOrange else WellbeingIconDefault,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }

            if (selectedDayKey != todayKey) {
                Spacer(Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = { showCalendarPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = WellbeingLightOrange,
                        border = BorderStroke(1.dp, WellbeingPrimaryOrange.copy(alpha = 0.3f)),
                    ) {
                        Text(
                            text = formatSelectedChipDate(selectedDayKey),
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = WellbeingPrimaryOrange,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                    TextButton(
                        onClick = { selectedDayKey = todayKey },
                        modifier = Modifier.height(34.dp),
                    ) {
                        Text(
                            text = "Back to Today",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium,
                            color = WellbeingTextSecondary,
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            // ── Balanced 2-Column Feature Cards ─────────────────────────────
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WellbeingFeatureCard(
                    icon = Icons.Outlined.Restaurant,
                    accent = AccentNutrition,
                    title = "Nutrition",
                    subtitle = "Track meals, calories and health.",
                    onClick = onOpenNutrition,
                    modifier = Modifier.weight(1f),
                )
                WellbeingFeatureCard(
                    icon = Icons.Outlined.Medication,
                    accent = AccentMedicine,
                    title = "Medicine",
                    subtitle = "Manage medication schedules.",
                    onClick = onOpenMedicine,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                WellbeingFeatureCard(
                    icon = Icons.Outlined.FavoriteBorder,
                    accent = AccentEmotional,
                    title = "Emotional Support",
                    subtitle = "Talk, reflect and feel better.",
                    onClick = onOpenEmotionalSupport,
                    modifier = Modifier.weight(1f),
                )
                WellbeingFeatureCard(
                    icon = Icons.Outlined.SelfImprovement,
                    accent = AccentDevotion,
                    title = "Devotional Space",
                    subtitle = "Prayers, chants and daily practice.",
                    onClick = onOpenDevotion,
                    modifier = Modifier.weight(1f),
                )
            }

            Spacer(Modifier.height(16.dp))

            // ── Today's Overview Card (Real User Records for Selected Date) ─
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = WellbeingCardSurface,
                border = BorderStroke(1.dp, WellbeingBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = formatWellbeingDateLabel(selectedDayKey),
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 18.sp,
                            color = WellbeingTextPrimary,
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.TrendingUp,
                            contentDescription = null,
                            tint = WellbeingPrimaryOrange,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    HorizontalDivider(color = WellbeingBorder)

                    // 1. Nutrition
                    val calProgress = if (nutrition.calorieTarget > 0 && nutrition.meals.isNotEmpty()) {
                        (nutrition.totalCalories.toFloat() / nutrition.calorieTarget).coerceIn(0f, 1f)
                    } else null
                    val caloriesText = if (nutrition.meals.isEmpty()) {
                        "No meals logged"
                    } else {
                        "${nutrition.totalCalories} / ${nutrition.calorieTarget} kcal" +
                            if (nutrition.hasEstimatedValues) " (Est.)" else ""
                    }
                    WellbeingOverviewRow(
                        icon = Icons.Outlined.Restaurant,
                        accent = AccentNutrition,
                        label = "Calories consumed",
                        value = caloriesText,
                        progress = calProgress,
                        onClick = onOpenNutrition,
                    )

                    // 2. Medicine
                    val totalMeds = medicines.size
                    val takenMeds = medicines.count { med ->
                        val times = med.effectiveTimes
                        if (selectedDayKey == todayKey) {
                            med.takenToday || times.any { t -> med.doseLogs["$selectedDayKey|$t"] == "TAKEN" }
                        } else {
                            times.any { t -> med.doseLogs["$selectedDayKey|$t"] == "TAKEN" }
                        }
                    }
                    val medProgress = if (totalMeds > 0) takenMeds.toFloat() / totalMeds else null
                    val medText = if (totalMeds == 0) {
                        "No medicines scheduled"
                    } else {
                        "$takenMeds of $totalMeds taken"
                    }
                    WellbeingOverviewRow(
                        icon = Icons.Outlined.Medication,
                        accent = AccentMedicine,
                        label = "Medication completion",
                        value = medText,
                        progress = medProgress,
                        onClick = onOpenMedicine,
                    )

                    // 3. Mood Check-in
                    val dayMood = moodEntries.firstOrNull { it.dayKey == selectedDayKey }
                    val moodText = dayMood?.mood ?: if (selectedDayKey == todayKey) {
                        "No check-in today"
                    } else {
                        "No check-in recorded"
                    }
                    WellbeingOverviewRow(
                        icon = Icons.Outlined.FavoriteBorder,
                        accent = AccentEmotional,
                        label = "Latest mood check-in",
                        value = moodText,
                        progress = null,
                        onClick = onOpenEmotionalSupport,
                    )

                    // 4. Devotional Practice
                    val activeRoutines = devotionalRoutines.filter { it.enabled }
                    val dayLogs = devotionalLogs.filter { it.dayKey == selectedDayKey }
                    val doneRoutines = activeRoutines.count { it.completedDates.contains(selectedDayKey) }
                    val devotionProgress = if (activeRoutines.isNotEmpty()) {
                        doneRoutines.toFloat() / activeRoutines.size
                    } else null
                    val devotionText = when {
                        activeRoutines.isEmpty() && dayLogs.isEmpty() -> "No routines yet"
                        else -> {
                            val reps = dayLogs.sumOf { it.repetitions }
                            "$doneRoutines/${activeRoutines.size} routines · $reps reps"
                        }
                    }
                    WellbeingOverviewRow(
                        icon = Icons.Outlined.SelfImprovement,
                        accent = AccentDevotion,
                        label = "Devotional practice",
                        value = devotionText,
                        progress = devotionProgress,
                        onClick = onOpenDevotion,
                    )
                }
            }

            Spacer(Modifier.height(16.dp))

            // ── Voice Wellbeing Shortcuts Card ──────────────────────────────
            Surface(
                onClick = { showVoiceIntentDialog = true },
                shape = RoundedCornerShape(16.dp),
                color = WellbeingSurfaceSecondary,
                border = BorderStroke(1.dp, WellbeingBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(WellbeingLightOrange),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = null,
                            tint = WellbeingPrimaryOrange,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Voice Wellbeing Commands",
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.5.sp,
                            color = WellbeingTextPrimary,
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "Try \"Log my breakfast\", \"I am feeling stressed today\", or \"Play my morning mantra\".",
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            lineHeight = 16.sp,
                            color = WellbeingTextSecondary,
                        )
                    }
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = WellbeingTextSecondary,
                    )
                }
            }

            // Generous bottom spacer so stacked Mic + Chat FABs never overlap content
            Spacer(Modifier.height(148.dp))
        }
    }

    // ── Custom RHIVII Calendar Date Picker ──────────────────────────────────
    if (showCalendarPicker) {
        RhiviiCalendarDatePickerDialog(
            initialDayKey = selectedDayKey,
            disableFutureDates = true,
            onDismiss = { showCalendarPicker = false },
            onConfirm = { newKey ->
                selectedDayKey = newKey
                showCalendarPicker = false
            },
        )
    }

    // ── Voice Command / Quick Intent Dialog ─────────────────────────────────
    if (showVoiceIntentDialog) {
        var customCommand by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showVoiceIntentDialog = false },
            containerColor = WellbeingCardSurface,
            title = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Mic, null, tint = WellbeingPrimaryOrange, modifier = Modifier.size(24.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "RHIVII Wellbeing Voice",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        color = WellbeingTextPrimary,
                    )
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    val statusText = when (uiState.recordingState) {
                        is RecordingState.Recording -> "Listening..."
                        is RecordingState.Processing -> "Processing your command..."
                        else -> "Speak or choose a wellbeing command:"
                    }
                    Text(
                        text = statusText,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.5.sp,
                        fontWeight = if (uiState.recordingState !is RecordingState.Idle) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (uiState.recordingState !is RecordingState.Idle) WellbeingPrimaryOrange else WellbeingTextSecondary,
                    )
                    Button(
                        onClick = {
                            showVoiceIntentDialog = false
                            onStartVoiceRecording()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = WellbeingPrimaryOrange),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp),
                    ) {
                        Icon(Icons.Outlined.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Activate Microphone", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                    val quickPrompts = listOf(
                        "Log my breakfast" to {
                            showVoiceIntentDialog = false
                            onOpenNutrition()
                        },
                        "Remind me to take my medicine" to {
                            showVoiceIntentDialog = false
                            pendingMedVoiceConfirm = "Remind me to take my medicine"
                        },
                        "I am feeling stressed today" to {
                            showVoiceIntentDialog = false
                            onOpenEmotionalSupport()
                        },
                        "Play my morning mantra" to {
                            showVoiceIntentDialog = false
                            onOpenDevotion()
                        },
                        "Record thoughts as a note" to {
                            showVoiceIntentDialog = false
                            onOpenNotes()
                        },
                    )
                    quickPrompts.forEach { (label, action) ->
                        OutlinedButton(
                            onClick = action,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, WellbeingBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(label, fontFamily = RhiviiTypography.UiSans, fontSize = 12.5.sp, color = WellbeingTextPrimary)
                        }
                    }
                    OutlinedTextField(
                        value = customCommand,
                        onValueChange = { customCommand = it },
                        label = { Text("Or type a command") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = customCommand.isNotBlank(),
                    onClick = {
                        val cmd = customCommand.trim()
                        showVoiceIntentDialog = false
                        if (cmd.contains("medicine", ignoreCase = true) || cmd.contains("pill", ignoreCase = true)) {
                            pendingMedVoiceConfirm = cmd
                        } else {
                            onSubmitVoiceCommand(cmd)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WellbeingPrimaryOrange),
                ) { Text("Run", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showVoiceIntentDialog = false }) {
                    Text("Cancel", color = WellbeingTextSecondary)
                }
            },
        )
    }

    // ── Medication Voice Action Confirmation ────────────────────────────────
    pendingMedVoiceConfirm?.let { cmd ->
        AlertDialog(
            onDismissRequest = { pendingMedVoiceConfirm = null },
            containerColor = WellbeingCardSurface,
            title = {
                Text(
                    text = "Confirm Medication Action",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = WellbeingTextPrimary,
                )
            },
            text = {
                Text(
                    text = "You asked: \"$cmd\". Medication schedules require your review before saving or changing reminders. Open Medicine Manager?",
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    color = WellbeingTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        pendingMedVoiceConfirm = null
                        onOpenMedicine()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = WellbeingPrimaryOrange),
                ) { Text("Open Medicine", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { pendingMedVoiceConfirm = null }) {
                    Text("Cancel", color = WellbeingTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun WellbeingFeatureCard(
    icon: ImageVector,
    accent: Color,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(16.dp),
        color = WellbeingCardSurface,
        border = BorderStroke(1.dp, WellbeingBorder),
        modifier = modifier.height(124.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accent.copy(alpha = 0.10f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.5.sp,
                    color = WellbeingTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = WellbeingTextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun WellbeingOverviewRow(
    icon: ImageVector,
    accent: Color,
    label: String,
    value: String,
    progress: Float?,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = label,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.5.sp,
                        color = WellbeingTextPrimary,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = value,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.5.sp,
                        color = WellbeingTextSecondary,
                        fontWeight = FontWeight.SemiBold,
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                        contentDescription = null,
                        tint = WellbeingTextSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
            if (progress != null) {
                LinearProgressIndicator(
                    progress = { progress },
                    color = accent,
                    trackColor = WellbeingBorder,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 32.dp)
                        .height(5.dp)
                        .clip(RoundedCornerShape(4.dp)),
                )
            }
        }
    }
}
