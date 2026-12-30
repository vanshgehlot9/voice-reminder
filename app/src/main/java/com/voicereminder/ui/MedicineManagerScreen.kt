package com.voicereminder.ui

import android.app.DatePickerDialog
import android.app.TimePickerDialog
import android.content.Context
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
import androidx.compose.material.icons.filled.ChevronLeft
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Medication
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsPaused
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Snooze
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import com.voicereminder.ui.components.RhiviiCalendarDatePickerDialog
import com.voicereminder.ui.components.WellbeingVoiceCommandDialog
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.voicereminder.alarm.AlarmScheduler
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.MedicineEntry
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class MedicineTab(val label: String) {
    TODAY("Today"),
    ALL("All Medicines"),
    HISTORY("History"),
}

private enum class DoseStatus(val label: String, val color: Color) {
    UPCOMING("Upcoming", Color(0xFFC96A2E)),
    TAKEN("Taken", Color(0xFF2D8A57)),
    SKIPPED("Skipped", Color(0xFF786C63)),
    MISSED("Missed", Color(0xFFC24B3B)),
}

private data class ScheduledDoseItem(
    val medicine: MedicineEntry,
    val timeLabel: String,
    val status: DoseStatus,
)

private val DosageUnits = listOf("mg", "ml", "tablet", "capsule", "drops", "puff")
private val MedFrequencies = listOf("Daily", "Alternate days", "Selected weekdays", "Custom schedule")
private val WeekdayChoices = listOf(
    Calendar.MONDAY to "Mon",
    Calendar.TUESDAY to "Tue",
    Calendar.WEDNESDAY to "Wed",
    Calendar.THURSDAY to "Thu",
    Calendar.FRIDAY to "Fri",
    Calendar.SATURDAY to "Sat",
    Calendar.SUNDAY to "Sun",
)

private fun parseTimeLabelToTodayMillis(dayKey: String, timeLabel: String): Long? {
    val sdfDay = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val sdfTime = SimpleDateFormat("h:mm a", Locale.US)
    val d = runCatching { sdfDay.parse(dayKey) }.getOrNull() ?: return null
    val t = runCatching { sdfTime.parse(timeLabel.trim().uppercase(Locale.US)) }.getOrNull() ?: return null
    val calDay = Calendar.getInstance().apply { time = d }
    val calTime = Calendar.getInstance().apply { time = t }
    calDay.set(Calendar.HOUR_OF_DAY, calTime.get(Calendar.HOUR_OF_DAY))
    calDay.set(Calendar.MINUTE, calTime.get(Calendar.MINUTE))
    calDay.set(Calendar.SECOND, 0)
    calDay.set(Calendar.MILLISECOND, 0)
    return calDay.timeInMillis
}

private fun isMedicineScheduledOnDay(med: MedicineEntry, dayKey: String): Boolean {
    if (med.startDate.isNotBlank() && dayKey < med.startDate) return false
    if (med.endDate.isNotBlank() && dayKey > med.endDate) return false

    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val targetDate = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return true
    val cal = Calendar.getInstance().apply { time = targetDate }

    return when (med.frequency) {
        "Alternate days" -> {
            val start = med.startDate.takeIf { it.isNotBlank() }?.let { runCatching { sdf.parse(it) }.getOrNull() } ?: targetDate
            val diffDays = ((targetDate.time - start.time) / (1000L * 60L * 60L * 24L)).toInt()
            diffDays % 2 == 0
        }
        "Selected weekdays" -> {
            med.selectedWeekdays.isEmpty() || med.selectedWeekdays.contains(cal.get(Calendar.DAY_OF_WEEK))
        }
        else -> true
    }
}

private fun computeDoseStatus(med: MedicineEntry, timeLabel: String, dayKey: String): DoseStatus {
    val logged = med.doseLogs["$dayKey|$timeLabel"]
    if (logged == "TAKEN") return DoseStatus.TAKEN
    if (logged == "SKIPPED") return DoseStatus.SKIPPED
    val today = LifeManagementStore.todayKey()
    if (dayKey < today) return DoseStatus.MISSED
    if (dayKey > today) return DoseStatus.UPCOMING
    val schedMillis = parseTimeLabelToTodayMillis(dayKey, timeLabel) ?: return DoseStatus.UPCOMING
    return if (System.currentTimeMillis() > schedMillis + 15 * 60_000L) DoseStatus.MISSED else DoseStatus.UPCOMING
}

private fun syncMedicineAlarms(context: Context, med: MedicineEntry) {
    val times = med.effectiveTimes
    times.forEachIndexed { idx, timeLabel ->
        val alarmId = "med_${med.id}_$idx"
        AlarmScheduler.cancel(context, alarmId)
        if (!med.remindersPaused) {
            val today = LifeManagementStore.todayKey()
            var targetMillis = parseTimeLabelToTodayMillis(today, timeLabel)
            if (targetMillis != null) {
                if (targetMillis <= System.currentTimeMillis()) {
                    targetMillis += 24 * 60 * 60 * 1000L
                }
                val label = buildString {
                    append("Medicine: ${med.name}")
                    if (med.dosage.isNotBlank()) append(" (${med.dosage})")
                }
                AlarmScheduler.schedule(context, alarmId, label, targetMillis)
            }
        }
    }
}

private fun cancelMedicineAlarms(context: Context, med: MedicineEntry) {
    med.effectiveTimes.forEachIndexed { idx, _ ->
        AlarmScheduler.cancel(context, "med_${med.id}_$idx")
    }
}

private fun formatMedDayLabel(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(d)
}

private fun shiftMedDay(dayKey: String, delta: Int): String {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(dayKey) }.getOrNull() ?: Date()
    cal.add(Calendar.DAY_OF_YEAR, delta)
    return sdf.format(cal.time)
}

@Composable
fun MedicineManagerScreen(
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(MedicineTab.TODAY) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }
    var medicines by remember { mutableStateOf(LifeManagementStore.getMedicines(context)) }
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    var showAddDialog by remember { mutableStateOf(false) }
    var editingMedicine by remember { mutableStateOf<MedicineEntry?>(null) }
    var detailsTarget by remember { mutableStateOf<MedicineEntry?>(null) }
    var deleteConfirmTarget by remember { mutableStateOf<MedicineEntry?>(null) }
    var showCalendarPicker by remember { mutableStateOf(false) }
    var showVoiceDialog by remember { mutableStateOf(false) }

    fun saveAndRefresh(updatedList: List<MedicineEntry>) {
        medicines = LifeManagementStore.saveMedicines(context, updatedList)
    }

    fun openDatePicker() {
        showCalendarPicker = true
    }

    val dayDoses = remember(medicines, selectedDayKey, searchQuery) {
        val q = searchQuery.trim()
        medicines
            .filter { isMedicineScheduledOnDay(it, selectedDayKey) }
            .filter { q.isEmpty() || it.name.contains(q, ignoreCase = true) || it.instructions.contains(q, ignoreCase = true) }
            .flatMap { med ->
                med.effectiveTimes.map { time ->
                    ScheduledDoseItem(
                        medicine = med,
                        timeLabel = time,
                        status = computeDoseStatus(med, time, selectedDayKey),
                    )
                }
            }
            .sortedBy { parseTimeLabelToTodayMillis(selectedDayKey, it.timeLabel) ?: Long.MAX_VALUE }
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
                Icon(Icons.Outlined.Mic, contentDescription = "Voice Medicine Command", modifier = Modifier.size(24.dp))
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
                        text = "Medicine",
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
                        Icon(Icons.Outlined.Search, contentDescription = "Search medicines", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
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
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Open calendar", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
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
                    placeholder = { Text("Search medicines or instructions...") },
                    singleLine = true,
                    trailingIcon = {
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Filled.Close, contentDescription = "Clear")
                            }
                        }
                    },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        Spacer(Modifier.height(12.dp))

        // ── Date Bar ────────────────────────────────────────────────────────────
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
                IconButton(onClick = { selectedDayKey = shiftMedDay(selectedDayKey, -1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.ChevronLeft, contentDescription = "Previous day")
                }
                Text(
                    text = formatMedDayLabel(selectedDayKey),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.5.sp,
                    color = RhiviiColors.DashboardTextPrimary,
                    modifier = Modifier.clickable { openDatePicker() },
                )
                IconButton(onClick = { selectedDayKey = shiftMedDay(selectedDayKey, 1) }, modifier = Modifier.size(32.dp)) {
                    Icon(Icons.Filled.ChevronRight, contentDescription = "Next day")
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── Tabs: Today | All Medicines | History ───────────────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MedicineTab.entries.forEach { tab ->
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
            MedicineTab.TODAY -> MedicineTodaySection(
                dayKey = selectedDayKey,
                doses = dayDoses,
                onAddMedicine = { showAddDialog = true },
                onMarkTaken = { dose ->
                    val med = dose.medicine
                    val updatedLogs = med.doseLogs.toMutableMap().apply {
                        put("$selectedDayKey|${dose.timeLabel}", "TAKEN")
                    }
                    val updatedRemaining = med.remainingQuantity?.let { (it - 1).coerceAtLeast(0) }
                    val updatedMed = med.copy(
                        doseLogs = updatedLogs,
                        takenToday = true,
                        remainingQuantity = updatedRemaining,
                    )
                    saveAndRefresh(medicines.map { if (it.id == med.id) updatedMed else it })
                },
                onSkip = { dose ->
                    val med = dose.medicine
                    val updatedLogs = med.doseLogs.toMutableMap().apply {
                        put("$selectedDayKey|${dose.timeLabel}", "SKIPPED")
                    }
                    val updatedMed = med.copy(doseLogs = updatedLogs)
                    saveAndRefresh(medicines.map { if (it.id == med.id) updatedMed else it })
                },
                onSnooze = { dose ->
                    val snoozeAt = System.currentTimeMillis() + 15 * 60_000L
                    AlarmScheduler.schedule(
                        context,
                        "med_snooze_${dose.medicine.id}",
                        "Snoozed Medicine: ${dose.medicine.name} (${dose.medicine.dosage})",
                        snoozeAt,
                    )
                },
                onViewDetails = { detailsTarget = it },
            )

            MedicineTab.ALL -> MedicineAllSection(
                medicines = medicines.filter {
                    val q = searchQuery.trim()
                    q.isEmpty() || it.name.contains(q, ignoreCase = true)
                },
                onAddMedicine = { showAddDialog = true },
                onViewDetails = { detailsTarget = it },
            )

            MedicineTab.HISTORY -> MedicineHistorySection(
                medicines = medicines,
                selectedDayKey = selectedDayKey,
            )
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = "Reminder tool only — follow your healthcare professional's prescription and instructions. RHIVII does not provide medical advice.",
            fontSize = 11.5.sp,
            color = RhiviiColors.DashboardTextSecondary,
        )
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
            title = "Voice Medicine Reminder",
            exampleHint = "Try: \"Remind me to take my medicine after dinner.\"",
            confirmationLabel = "Review & Add",
            disclaimer = "Medication schedules require your review before saving. RHIVII will never change prescribed dosages automatically.",
            onDismiss = { showVoiceDialog = false },
            onConfirmTranscript = { _ ->
                showVoiceDialog = false
                editingMedicine = null
                showAddDialog = true
            },
        )
    }

    // ── Add / Edit Medicine Dialog ──────────────────────────────────────────────
    if (showAddDialog || editingMedicine != null) {
        AddOrEditMedicineDialog(
            initial = editingMedicine,
            defaultStartDate = selectedDayKey,
            onDismiss = {
                showAddDialog = false
                editingMedicine = null
            },
            onSave = { saved ->
                val updatedList = if (editingMedicine != null) {
                    medicines.map { if (it.id == saved.id) saved else it }
                } else {
                    medicines + saved
                }
                saveAndRefresh(updatedList)
                syncMedicineAlarms(context, saved)
                showAddDialog = false
                editingMedicine = null
            },
        )
    }

    // ── Medicine Details Dialog ─────────────────────────────────────────────────
    detailsTarget?.let { med ->
        MedicineDetailsDialog(
            medicine = med,
            onDismiss = { detailsTarget = null },
            onEdit = {
                detailsTarget = null
                editingMedicine = med
            },
            onTogglePause = {
                val updated = med.copy(remindersPaused = !med.remindersPaused)
                saveAndRefresh(medicines.map { if (it.id == med.id) updated else it })
                syncMedicineAlarms(context, updated)
                detailsTarget = updated
            },
            onRequestDelete = {
                detailsTarget = null
                deleteConfirmTarget = med
            },
        )
    }

    // ── Delete Confirmation ─────────────────────────────────────────────────────
    deleteConfirmTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmTarget = null },
            containerColor = RhiviiColors.DashboardSurface,
            title = {
                Text(
                    text = "Delete ${target.name}?",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DashboardTextPrimary,
                )
            },
            text = {
                Text(
                    text = "This will remove ${target.name}, its reminders, and its dose history from this device.",
                    color = RhiviiColors.DashboardTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        cancelMedicineAlarms(context, target)
                        saveAndRefresh(medicines.filterNot { it.id == target.id })
                        deleteConfirmTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) {
                    Text("Delete", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteConfirmTarget = null }) {
                    Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
                }
            },
        )
    }
}

@Composable
private fun MedicineTodaySection(
    dayKey: String,
    doses: List<ScheduledDoseItem>,
    onAddMedicine: () -> Unit,
    onMarkTaken: (ScheduledDoseItem) -> Unit,
    onSkip: (ScheduledDoseItem) -> Unit,
    onSnooze: (ScheduledDoseItem) -> Unit,
    onViewDetails: (MedicineEntry) -> Unit,
) {
    val takenCount = doses.count { it.status == DoseStatus.TAKEN }
    val upcomingCount = doses.count { it.status == DoseStatus.UPCOMING }
    val missedCount = doses.count { it.status == DoseStatus.MISSED }
    val nextDose = doses.firstOrNull { it.status == DoseStatus.UPCOMING }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // ── Today's Overview Card ───────────────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Today's Overview",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 18.sp,
                    color = RhiviiColors.DashboardTextPrimary,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    DoseStatPill("Scheduled", doses.size.toString(), RhiviiColors.DashboardTextPrimary, Modifier.weight(1f))
                    DoseStatPill("Taken", takenCount.toString(), DoseStatus.TAKEN.color, Modifier.weight(1f))
                    DoseStatPill("Upcoming", upcomingCount.toString(), DoseStatus.UPCOMING.color, Modifier.weight(1f))
                    DoseStatPill("Missed", missedCount.toString(), DoseStatus.MISSED.color, Modifier.weight(1f))
                }

                if (nextDose != null) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = RhiviiColors.DashboardPrimary.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, RhiviiColors.DashboardPrimary.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.NotificationsActive, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Next Scheduled Dose", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardPrimary)
                                Text("${nextDose.medicine.name} · ${nextDose.medicine.dosage} at ${nextDose.timeLabel}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextPrimary)
                            }
                        }
                    }
                }
            }
        }

        Button(
            onClick = onAddMedicine,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            contentPadding = PaddingValues(vertical = 12.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Medicine", color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        }

        if (doses.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Medication,
                title = "No medicines scheduled",
                description = "Add your prescribed medicines and reminder times to track daily doses.",
                primaryActionLabel = "Add Medicine",
                onPrimaryAction = onAddMedicine,
                compact = true,
            )
        } else {
            doses.forEach { dose ->
                val med = dose.medicine
                Surface(
                    onClick = { onViewDetails(med) },
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = med.name,
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 16.sp,
                                    color = RhiviiColors.DashboardTextPrimary,
                                )
                                Text(
                                    text = "${med.dosage} · ${dose.timeLabel}",
                                    fontSize = 13.sp,
                                    color = RhiviiColors.DashboardTextSecondary,
                                )
                                if (med.instructions.isNotBlank()) {
                                    Text(
                                        text = med.instructions,
                                        fontSize = 12.sp,
                                        color = RhiviiColors.DashboardPrimary,
                                    )
                                }
                            }
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = dose.status.color.copy(alpha = 0.12f),
                            ) {
                                Text(
                                    text = dose.status.label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = dose.status.color,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                )
                            }
                        }

                        if (dose.status != DoseStatus.TAKEN) {
                            HorizontalDivider(color = RhiviiColors.DashboardBorder)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Button(
                                    onClick = { onMarkTaken(dose) },
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.Outlined.CheckCircle, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Mark Taken", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                }
                                if (dose.status == DoseStatus.UPCOMING) {
                                    OutlinedButton(
                                        onClick = { onSnooze(dose) },
                                        shape = RoundedCornerShape(10.dp),
                                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                    ) {
                                        Icon(Icons.Outlined.Snooze, null, tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(15.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("15m", fontSize = 12.sp, color = RhiviiColors.DashboardTextPrimary)
                                    }
                                }
                                TextButton(onClick = { onSkip(dose) }, contentPadding = PaddingValues(horizontal = 8.dp)) {
                                    Text("Skip", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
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
private fun DoseStatPill(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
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
private fun MedicineAllSection(
    medicines: List<MedicineEntry>,
    onAddMedicine: () -> Unit,
    onViewDetails: (MedicineEntry) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onAddMedicine,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Medicine", color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        if (medicines.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Medication,
                title = "No medicines added",
                description = "Tap Add Medicine to set up dosages, times, and refill tracking.",
                compact = true,
            )
        } else {
            medicines.forEach { med ->
                Surface(
                    onClick = { onViewDetails(med) },
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(RhiviiColors.DashboardPrimary.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Outlined.Medication, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(med.name, fontWeight = FontWeight.SemiBold, fontSize = 15.sp, color = RhiviiColors.DashboardTextPrimary)
                            Text("${med.dosage} · ${med.frequency} · ${med.effectiveTimes.joinToString(", ")}", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            if (med.remainingQuantity != null) {
                                val low = med.refillThreshold != null && med.remainingQuantity <= med.refillThreshold
                                Text(
                                    text = "Remaining: ${med.remainingQuantity} units" + if (low) " (Refill soon)" else "",
                                    fontSize = 11.5.sp,
                                    color = if (low) DoseStatus.MISSED.color else RhiviiColors.DashboardTextSecondary,
                                )
                            }
                        }
                        Icon(
                            imageVector = if (med.remindersPaused) Icons.Outlined.NotificationsPaused else Icons.Outlined.NotificationsActive,
                            contentDescription = if (med.remindersPaused) "Paused" else "Active",
                            tint = if (med.remindersPaused) RhiviiColors.DashboardTextSecondary else RhiviiColors.DashboardPrimary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicineHistorySection(
    medicines: List<MedicineEntry>,
    selectedDayKey: String,
) {
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val cal = Calendar.getInstance()
    cal.time = runCatching { sdf.parse(selectedDayKey) }.getOrNull() ?: Date()
    cal.add(Calendar.DAY_OF_YEAR, -6)
    val weekDays = (0 until 7).map {
        val k = sdf.format(cal.time)
        cal.add(Calendar.DAY_OF_YEAR, 1)
        k
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (medicines.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.CalendarMonth,
                title = "No medication history",
                description = "Your daily and weekly medication records will appear here once you add medicines.",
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
                    Text("7-Day Medication History", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    weekDays.reversed().forEach { day ->
                        val dayDoses = medicines.filter { isMedicineScheduledOnDay(it, day) }
                            .flatMap { m -> m.effectiveTimes.map { t -> computeDoseStatus(m, t, day) } }
                        val taken = dayDoses.count { it == DoseStatus.TAKEN }
                        val skipped = dayDoses.count { it == DoseStatus.SKIPPED }
                        val missed = dayDoses.count { it == DoseStatus.MISSED }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(formatMedDayLabel(day), fontSize = 13.sp, fontWeight = FontWeight.Medium)
                            Text(
                                text = "${dayDoses.size} sched · $taken taken · $skipped skipped · $missed missed",
                                fontSize = 12.sp,
                                color = RhiviiColors.DashboardTextSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MedicineDetailsDialog(
    medicine: MedicineEntry,
    onDismiss: () -> Unit,
    onEdit: () -> Unit,
    onTogglePause: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text(medicine.name, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Dosage: ${medicine.dosage}", fontSize = 13.5.sp)
                Text("Schedule: ${medicine.frequency} (${medicine.effectiveTimes.joinToString(", ")})", fontSize = 13.5.sp)
                if (medicine.startDate.isNotBlank()) {
                    val endPart = if (medicine.endDate.isNotBlank()) " to ${medicine.endDate}" else ""
                    Text("Duration: From ${medicine.startDate}$endPart", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                }
                if (medicine.instructions.isNotBlank()) {
                    Text("Instructions: ${medicine.instructions}", fontSize = 13.sp)
                }
                if (medicine.notes.isNotBlank()) {
                    Text("Notes: ${medicine.notes}", fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
                }
                Text(
                    text = "Reminders: ${if (medicine.remindersPaused) "Paused" else "Active"}",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (medicine.remindersPaused) RhiviiColors.DashboardTextSecondary else RhiviiColors.DashboardPrimary,
                )
                if (medicine.remainingQuantity != null) {
                    Text("Remaining quantity: ${medicine.remainingQuantity}", fontSize = 13.sp)
                }
                val takenHistory = medicine.doseLogs.entries.filter { it.value == "TAKEN" }.take(5)
                if (takenHistory.isNotEmpty()) {
                    Spacer(Modifier.height(4.dp))
                    Text("Recent Taken Doses:", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                    takenHistory.forEach { (k, _) ->
                        Text("• ${k.replace("|", " at ")}", fontSize = 12.sp, color = RhiviiColors.DashboardTextSecondary)
                    }
                }
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = onEdit, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.Edit, null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Edit", fontSize = 12.sp)
                    }
                    OutlinedButton(onClick = onTogglePause, modifier = Modifier.weight(1f)) {
                        Text(if (medicine.remindersPaused) "Resume" else "Pause", fontSize = 12.sp)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = RhiviiColors.DashboardPrimary) }
        },
        dismissButton = {
            TextButton(onClick = onRequestDelete) { Text("Delete", color = Color(0xFFD93025)) }
        },
    )
}

@Composable
private fun AddOrEditMedicineDialog(
    initial: MedicineEntry?,
    defaultStartDate: String,
    onDismiss: () -> Unit,
    onSave: (MedicineEntry) -> Unit,
) {
    val context = LocalContext.current
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var amount by remember { mutableStateOf(initial?.dosageAmount?.ifBlank { initial.dosage } ?: "") }
    var unit by remember { mutableStateOf(initial?.dosageUnit ?: "mg") }
    var frequency by remember { mutableStateOf(initial?.frequency ?: "Daily") }
    var weekdays by remember { mutableStateOf(initial?.selectedWeekdays ?: emptySet()) }
    var times by remember { mutableStateOf(initial?.effectiveTimes?.ifEmpty { listOf("8:00 AM") } ?: listOf("8:00 AM")) }
    var startDate by remember { mutableStateOf(initial?.startDate?.ifBlank { defaultStartDate } ?: defaultStartDate) }
    var endDate by remember { mutableStateOf(initial?.endDate ?: "") }
    var instructions by remember { mutableStateOf(initial?.instructions ?: "") }
    var notes by remember { mutableStateOf(initial?.notes ?: "") }
    var totalQty by remember { mutableStateOf(initial?.totalQuantity?.toString() ?: "") }
    var remainingQty by remember { mutableStateOf(initial?.remainingQuantity?.toString() ?: "") }
    var thresholdQty by remember { mutableStateOf(initial?.refillThreshold?.toString() ?: "") }
    var refillReminder by remember { mutableStateOf(initial?.refillReminderEnabled ?: false) }

    fun pickDate(current: String, onPicked: (String) -> Unit) {
        val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val cal = Calendar.getInstance()
        cal.time = runCatching { sdf.parse(current) }.getOrNull() ?: Date()
        DatePickerDialog(
            context,
            { _, y, m, d ->
                cal.set(y, m, d)
                onPicked(sdf.format(cal.time))
            },
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH),
            cal.get(Calendar.DAY_OF_MONTH),
        ).show()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text(
                text = if (initial == null) "Add Medicine" else "Edit Medicine",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Medicine name") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = amount, onValueChange = { amount = it }, label = { Text("Dosage") }, singleLine = true, modifier = Modifier.weight(1f))
                    Row(modifier = Modifier.weight(1.3f).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        DosageUnits.forEach { u ->
                            val active = unit == u
                            Surface(
                                onClick = { unit = u },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(u, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 10.dp))
                            }
                        }
                    }
                }

                Text("Frequency", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MedFrequencies.forEach { f ->
                        val active = frequency == f
                        Surface(
                            onClick = { frequency = f },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(f, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                        }
                    }
                }

                if (frequency == "Selected weekdays") {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        WeekdayChoices.forEach { (dayInt, label) ->
                            val active = weekdays.contains(dayInt)
                            Surface(
                                onClick = {
                                    weekdays = if (active) weekdays - dayInt else weekdays + dayInt
                                },
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(label, fontSize = 11.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text("Reminder Times", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                    TextButton(
                        onClick = {
                            val cal = Calendar.getInstance()
                            TimePickerDialog(
                                context,
                                { _, h, m ->
                                    val amPm = if (h >= 12) "PM" else "AM"
                                    val hr12 = if (h % 12 == 0) 12 else h % 12
                                    val label = String.format(Locale.US, "%d:%02d %s", hr12, m, amPm)
                                    if (!times.contains(label)) times = times + label
                                },
                                cal.get(Calendar.HOUR_OF_DAY),
                                cal.get(Calendar.MINUTE),
                                false,
                            ).show()
                        },
                    ) { Text("+ Add Time", color = RhiviiColors.DashboardPrimary, fontSize = 12.sp) }
                }

                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    times.forEach { t ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Row(modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(t, fontSize = 11.5.sp)
                                if (times.size > 1) {
                                    Spacer(Modifier.width(4.dp))
                                    Icon(
                                        Icons.Filled.Close,
                                        contentDescription = "Remove time",
                                        modifier = Modifier.size(13.dp).clickable { times = times - t },
                                    )
                                }
                            }
                        }
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { pickDate(startDate) { startDate = it } }, modifier = Modifier.weight(1f)) {
                        Text("Start: ${formatMedDayLabel(startDate)}", fontSize = 11.5.sp, maxLines = 1)
                    }
                    OutlinedButton(onClick = { pickDate(endDate.ifBlank { startDate }) { endDate = it } }, modifier = Modifier.weight(1f)) {
                        Text(if (endDate.isBlank()) "End Date" else "End: ${formatMedDayLabel(endDate)}", fontSize = 11.5.sp, maxLines = 1)
                    }
                }

                OutlinedTextField(value = instructions, onValueChange = { instructions = it }, label = { Text("Instructions (e.g. After meal)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Optional notes") }, maxLines = 2, modifier = Modifier.fillMaxWidth())

                Text("Refill Management (Optional)", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(value = totalQty, onValueChange = { totalQty = it.filter(Char::isDigit) }, label = { Text("Qty") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = remainingQty, onValueChange = { remainingQty = it.filter(Char::isDigit) }, label = { Text("Left") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = thresholdQty, onValueChange = { thresholdQty = it.filter(Char::isDigit) }, label = { Text("Alert") }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Refill reminder", fontSize = 12.5.sp)
                    Switch(checked = refillReminder, onCheckedChange = { refillReminder = it }, colors = SwitchDefaults.colors(checkedTrackColor = RhiviiColors.DashboardPrimary))
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank(),
                onClick = {
                    val cleanDosage = if (amount.isBlank()) "1 $unit" else "${amount.trim()} $unit"
                    onSave(
                        (initial ?: MedicineEntry(name = name.trim(), dosage = cleanDosage, timeLabel = times.first())).copy(
                            name = name.trim(),
                            dosage = cleanDosage,
                            timeLabel = times.first(),
                            dosageAmount = amount.trim(),
                            dosageUnit = unit,
                            frequency = frequency,
                            selectedWeekdays = weekdays,
                            reminderTimes = times,
                            startDate = startDate,
                            endDate = endDate,
                            instructions = instructions.trim(),
                            notes = notes.trim(),
                            totalQuantity = totalQty.toIntOrNull(),
                            remainingQuantity = remainingQty.toIntOrNull(),
                            refillThreshold = thresholdQty.toIntOrNull(),
                            refillReminderEnabled = refillReminder,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) {
                Text("Save Medicine", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
            }
        },
    )
}
