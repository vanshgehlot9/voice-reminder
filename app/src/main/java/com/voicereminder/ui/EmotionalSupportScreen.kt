package com.voicereminder.ui

import android.app.DatePickerDialog
import android.content.Intent
import android.speech.tts.TextToSpeech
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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.Book
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.SentimentDissatisfied
import androidx.compose.material.icons.outlined.SentimentNeutral
import androidx.compose.material.icons.outlined.SentimentSatisfied
import androidx.compose.material.icons.outlined.SentimentVerySatisfied
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Support
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.material3.Scaffold
import com.voicereminder.ui.components.RhiviiCalendarDatePickerDialog
import com.voicereminder.ui.components.WellbeingVoiceCommandDialog
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.data.EmotionalJournalEntry
import com.voicereminder.data.LifeManagementStore
import com.voicereminder.data.MoodEntry
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private enum class EmotionalTab(val label: String) {
    CHECK_IN("Check-in"),
    JOURNAL("Journal"),
    TOOLS("Tools"),
    INSIGHTS("Insights"),
}

private data class SupportMoodChoice(
    val label: String,
    val icon: ImageVector,
    val tint: Color,
)

private val SupportMoodChoices = listOf(
    SupportMoodChoice("Great", Icons.Outlined.SentimentVerySatisfied, Color(0xFF2D8A57)),
    SupportMoodChoice("Good", Icons.Outlined.SentimentSatisfied, Color(0xFF4B8B6B)),
    SupportMoodChoice("Calm", Icons.Outlined.Spa, Color(0xFF5D7FA3)),
    SupportMoodChoice("Okay", Icons.Outlined.SentimentNeutral, Color(0xFFC96A2E)),
    SupportMoodChoice("Low", Icons.Outlined.SentimentDissatisfied, Color(0xFF8B6F5C)),
    SupportMoodChoice("Anxious", Icons.Outlined.SelfImprovement, Color(0xFFB36A3E)),
    SupportMoodChoice("Stressed", Icons.Outlined.LocalFireDepartment, Color(0xFFC24B3B)),
)

private val EmotionContextTags = listOf(
    "Work", "Family", "Rest", "Health", "Study", "Gratitude", "Overwhelmed", "Hopeful",
)

private val SuggestedJournalPrompts = listOf(
    "What is on your mind today?",
    "What went well today?",
    "What is worrying you?",
    "What are you grateful for?",
    "What would help you tomorrow?",
)

private data class SupportToolItem(
    val id: String,
    val title: String,
    val category: String,
    val durationLabel: String,
    val instructions: String,
    val spokenCue: String,
    val icon: ImageVector,
)

private val SupportToolCatalog = listOf(
    SupportToolItem(
        id = "breathing_446",
        title = "Guided Breathing (4-4-6)",
        category = "Breathing",
        durationLabel = "2 min",
        instructions = "Inhale gently for 4 seconds, hold for 4 seconds, and exhale slowly for 6 seconds.",
        spokenCue = "Let's pause together. Breathe in slowly for four seconds. Hold gently for four seconds. And breathe out slowly for six seconds.",
        icon = Icons.Outlined.Spa,
    ),
    SupportToolItem(
        id = "grounding_54321",
        title = "5-4-3-2-1 Grounding",
        category = "Mindfulness",
        durationLabel = "3 min",
        instructions = "Notice 5 things you can see, 4 you can touch, 3 you can hear, 2 you can smell, and 1 you can taste.",
        spokenCue = "Look around gently. Name five things you can see, four things you can feel, three sounds you can hear, two things you can smell, and one thing you can taste.",
        icon = Icons.Outlined.SelfImprovement,
    ),
    SupportToolItem(
        id = "relaxation_body_scan",
        title = "Shoulder & Jaw Release",
        category = "Relaxation",
        durationLabel = "3 min",
        instructions = "Drop your shoulders away from your ears, unclench your jaw, and take three slow, unhurried breaths.",
        spokenCue = "Allow your shoulders to drop gently. Unclench your jaw. Take a slow breath in, and let the tension soften as you breathe out.",
        icon = Icons.Outlined.AutoAwesome,
    ),
    SupportToolItem(
        id = "mindful_pause",
        title = "Short Mindfulness Pause",
        category = "Focus",
        durationLabel = "2 min",
        instructions = "Close or soften your eyes. Observe your thoughts like passing clouds without needing to fix anything right now.",
        spokenCue = "Take two quiet minutes for yourself. Notice your breathing without trying to change it, and let thoughts pass gently.",
        icon = Icons.Outlined.Timer,
    ),
    SupportToolItem(
        id = "positive_reflection",
        title = "Positive Reflection Prompt",
        category = "Emotional reflection",
        durationLabel = "5 min",
        instructions = "Think of one small moment today that felt steady, kind, or helpful — even if the day as a whole felt heavy.",
        spokenCue = "Think of one small moment today that brought a bit of calm or steadiness. Give yourself credit for getting through today.",
        icon = Icons.Outlined.Psychology,
    ),
    SupportToolItem(
        id = "sleep_wind_down",
        title = "Sleep Preparation Routine",
        category = "Sleep",
        durationLabel = "5 min",
        instructions = "Dim bright screens, sip water if needed, write down tomorrow's top worry so you can set it aside for the night.",
        spokenCue = "As you prepare for rest, dim your surroundings and set tomorrow's worries aside for tonight. You have done enough for today.",
        icon = Icons.Outlined.Bedtime,
    ),
)

private val SupportCategories = listOf(
    "All", "Breathing", "Relaxation", "Mindfulness", "Sleep", "Focus", "Emotional reflection",
)

private fun formatEmotionalDay(dayKey: String): String {
    if (dayKey == LifeManagementStore.todayKey()) return "Today"
    val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    val d = runCatching { sdf.parse(dayKey) }.getOrNull() ?: return dayKey
    return SimpleDateFormat("EEE, d MMM", Locale.getDefault()).format(d)
}

@Composable
fun EmotionalSupportScreen(
    onBack: () -> Unit,
    onStartSupportChat: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedTab by rememberSaveable { mutableStateOf(EmotionalTab.CHECK_IN) }
    var selectedDayKey by rememberSaveable { mutableStateOf(LifeManagementStore.todayKey()) }

    var moodEntries by remember { mutableStateOf(LifeManagementStore.getMoodEntries(context)) }
    var journalEntries by remember { mutableStateOf(LifeManagementStore.getJournalEntries(context)) }
    var favoriteTools by remember { mutableStateOf(LifeManagementStore.getFavoriteSupportTools(context)) }
    var trackingPaused by remember { mutableStateOf(LifeManagementStore.isMoodTrackingPaused(context)) }

    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteAllConfirm by remember { mutableStateOf(false) }
    var editingMoodEntry by remember { mutableStateOf<MoodEntry?>(null) }
    var showJournalDialog by remember { mutableStateOf(false) }
    var editingJournal by remember { mutableStateOf<EmotionalJournalEntry?>(null) }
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
                Icon(Icons.Outlined.Mic, contentDescription = "Voice Journal & Support", modifier = Modifier.size(24.dp))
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
                        text = "Emotional Support",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 24.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Surface(
                    onClick = { openDatePicker() },
                    shape = CircleShape,
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.CalendarMonth, contentDescription = "Select date", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
                Surface(
                    onClick = { showPrivacyDialog = true },
                    shape = CircleShape,
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.size(38.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Privacy controls", tint = RhiviiColors.DashboardTextPrimary, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        // ── Four Tabs: Check-in | Journal | Tools | Insights ────────────────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            EmotionalTab.entries.forEach { tab ->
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
            EmotionalTab.CHECK_IN -> EmotionalCheckInTab(
                dayKey = selectedDayKey,
                trackingPaused = trackingPaused,
                moodEntries = moodEntries,
                onSaveCheckIn = { mood, thoughts, tags ->
                    val entry = MoodEntry(
                        mood = mood,
                        journalNote = thoughts,
                        dayKey = selectedDayKey,
                        tags = tags,
                    )
                    moodEntries = LifeManagementStore.saveMoodEntries(context, listOf(entry) + moodEntries)
                },
                onEditEntry = { editingMoodEntry = it },
                onDeleteEntry = { id ->
                    moodEntries = LifeManagementStore.saveMoodEntries(context, moodEntries.filterNot { it.id == id })
                },
                onResumeTracking = {
                    LifeManagementStore.setMoodTrackingPaused(context, false)
                    trackingPaused = false
                },
                onStartSupportChat = onStartSupportChat,
            )

            EmotionalTab.JOURNAL -> EmotionalJournalTab(
                entries = journalEntries,
                onNewEntry = {
                    editingJournal = null
                    showJournalDialog = true
                },
                onEditEntry = {
                    editingJournal = it
                    showJournalDialog = true
                },
                onExportEntry = { entry ->
                    val text = buildString {
                        appendLine(entry.title)
                        appendLine(formatEmotionalDay(entry.dayKey))
                        if (entry.mood.isNotBlank()) appendLine("Mood: ${entry.mood}")
                        appendLine()
                        appendLine(entry.content)
                    }
                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                        type = "text/plain"
                        putExtra(Intent.EXTRA_SUBJECT, entry.title)
                        putExtra(Intent.EXTRA_TEXT, text)
                    }
                    context.startActivity(Intent.createChooser(shareIntent, "Export Journal Entry"))
                },
                onDeleteEntry = { id ->
                    journalEntries = LifeManagementStore.saveJournalEntries(context, journalEntries.filterNot { it.id == id })
                },
            )

            EmotionalTab.TOOLS -> EmotionalToolsTab(
                favoriteIds = favoriteTools,
                onToggleFavorite = { id ->
                    val updated = if (favoriteTools.contains(id)) favoriteTools - id else favoriteTools + id
                    favoriteTools = LifeManagementStore.saveFavoriteSupportTools(context, updated)
                },
            )

            EmotionalTab.INSIGHTS -> EmotionalInsightsTab(
                moodEntries = moodEntries,
                journalCount = journalEntries.size,
            )
        }

        Spacer(Modifier.height(92.dp))
    }
    }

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

    if (showVoiceDialog) {
        WellbeingVoiceCommandDialog(
            title = "Voice Reflection & Support",
            exampleHint = "Try: \"I am feeling stressed today.\"",
            confirmationLabel = "Save to Journal",
            disclaimer = "RHIVII is a supportive companion and not a replacement for professional mental-health care.",
            onDismiss = { showVoiceDialog = false },
            onConfirmTranscript = { spoken ->
                val newEntry = EmotionalJournalEntry(
                    title = "Voice Reflection",
                    content = spoken,
                    dayKey = selectedDayKey,
                )
                journalEntries = LifeManagementStore.saveJournalEntries(context, listOf(newEntry) + journalEntries)
                showVoiceDialog = false
                selectedTab = EmotionalTab.JOURNAL
            },
        )
    }

    // ── Edit Mood Entry Dialog ──────────────────────────────────────────────────
    editingMoodEntry?.let { target ->
        var mood by remember(target.id) { mutableStateOf(target.mood) }
        var note by remember(target.id) { mutableStateOf(target.journalNote) }
        AlertDialog(
            onDismissRequest = { editingMoodEntry = null },
            containerColor = RhiviiColors.DashboardSurface,
            title = { Text("Edit Check-in", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        SupportMoodChoices.forEach { m ->
                            val active = mood == m.label
                            Surface(
                                onClick = { mood = m.label },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(m.label, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it },
                        label = { Text("Thoughts") },
                        maxLines = 4,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updated = target.copy(mood = mood, journalNote = note.trim())
                        moodEntries = LifeManagementStore.saveMoodEntries(context, moodEntries.map { if (it.id == target.id) updated else it })
                        editingMoodEntry = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                ) { Text("Save", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { editingMoodEntry = null }) { Text("Cancel") } },
        )
    }

    // ── New / Edit Journal Dialog ───────────────────────────────────────────────
    if (showJournalDialog) {
        JournalEntryEditorDialog(
            initial = editingJournal,
            dayKey = selectedDayKey,
            onDismiss = {
                showJournalDialog = false
                editingJournal = null
            },
            onSave = { saved ->
                val updated = if (editingJournal != null) {
                    journalEntries.map { if (it.id == saved.id) saved else it }
                } else {
                    listOf(saved) + journalEntries
                }
                journalEntries = LifeManagementStore.saveJournalEntries(context, updated)
                showJournalDialog = false
                editingJournal = null
            },
        )
    }

    // ── Privacy Controls Dialog ─────────────────────────────────────────────────
    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            containerColor = RhiviiColors.DashboardSurface,
            title = { Text("Emotional Support Privacy", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = "Your mood check-ins and journal entries are stored privately on your device and are never used for unrelated personalisation without your consent.",
                        fontSize = 12.5.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Pause mood tracking", fontSize = 13.5.sp, fontWeight = FontWeight.Medium)
                        Switch(
                            checked = trackingPaused,
                            onCheckedChange = {
                                LifeManagementStore.setMoodTrackingPaused(context, it)
                                trackingPaused = it
                            },
                            colors = SwitchDefaults.colors(checkedTrackColor = RhiviiColors.DashboardPrimary),
                        )
                    }
                    OutlinedButton(
                        onClick = {
                            val exportText = buildString {
                                appendLine("RHIVII Emotional Support Export")
                                appendLine()
                                moodEntries.forEach {
                                    appendLine("Mood: ${it.mood} (${it.dayKey}) - ${it.journalNote}")
                                }
                                appendLine()
                                journalEntries.forEach {
                                    appendLine("Journal: ${it.title} (${it.dayKey})")
                                    appendLine(it.content)
                                    appendLine()
                                }
                            }
                            val intent = Intent(Intent.ACTION_SEND).apply {
                                type = "text/plain"
                                putExtra(Intent.EXTRA_SUBJECT, "RHIVII Emotional Support Records")
                                putExtra(Intent.EXTRA_TEXT, exportText)
                            }
                            context.startActivity(Intent.createChooser(intent, "Export Emotional Records"))
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Icon(Icons.Outlined.IosShare, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Export All Records")
                    }
                    TextButton(
                        onClick = {
                            showPrivacyDialog = false
                            showDeleteAllConfirm = true
                        },
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Delete All Emotional Support Records", color = Color(0xFFD93025))
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close", color = RhiviiColors.DashboardPrimary) }
            },
        )
    }

    if (showDeleteAllConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteAllConfirm = false },
            containerColor = RhiviiColors.DashboardSurface,
            title = { Text("Delete All Records?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = { Text("This permanently deletes all mood check-ins and private journal entries from this device.", color = RhiviiColors.DashboardTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        LifeManagementStore.deleteAllEmotionalSupportRecords(context)
                        moodEntries = emptyList()
                        journalEntries = emptyList()
                        favoriteTools = emptySet()
                        showDeleteAllConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete All", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { showDeleteAllConfirm = false }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun EmotionalCheckInTab(
    dayKey: String,
    trackingPaused: Boolean,
    moodEntries: List<MoodEntry>,
    onSaveCheckIn: (mood: String, thoughts: String, tags: List<String>) -> Unit,
    onEditEntry: (MoodEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
    onResumeTracking: () -> Unit,
    onStartSupportChat: (String) -> Unit,
) {
    var selectedMood by remember { mutableStateOf("Good") }
    var thoughts by remember { mutableStateOf("") }
    var selectedTags by remember { mutableStateOf(emptySet<String>()) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (trackingPaused) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Mood tracking is paused", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("Take a break whenever you need. Your existing entries remain private on your device.", fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)
                    OutlinedButton(onClick = onResumeTracking) {
                        Text("Resume Check-ins", color = RhiviiColors.DashboardPrimary)
                    }
                }
            }
        } else {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(
                        text = "How are you feeling today?",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 19.sp,
                        color = RhiviiColors.DashboardTextPrimary,
                    )

                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SupportMoodChoices.forEach { m ->
                            val active = selectedMood == m.label
                            Surface(
                                onClick = { selectedMood = m.label },
                                shape = RoundedCornerShape(14.dp),
                                color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(m.icon, null, tint = if (active) Color.White else m.tint, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(m.label, fontSize = 12.5.sp, fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary)
                                }
                            }
                        }
                    }

                    Text("Optional tags", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        EmotionContextTags.forEach { tag ->
                            val active = selectedTags.contains(tag)
                            Surface(
                                onClick = {
                                    selectedTags = if (active) selectedTags - tag else selectedTags + tag
                                },
                                shape = RoundedCornerShape(10.dp),
                                color = if (active) RhiviiColors.DashboardPrimary.copy(alpha = 0.14f) else RhiviiColors.DashboardBg,
                                border = BorderStroke(1.dp, if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder),
                            ) {
                                Text(tag, fontSize = 11.5.sp, color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = thoughts,
                        onValueChange = { thoughts = it },
                        label = { Text("Optional thoughts") },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RhiviiColors.DashboardPrimary,
                            unfocusedBorderColor = RhiviiColors.DashboardBorder,
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Button(
                        onClick = {
                            onSaveCheckIn(selectedMood, thoughts.trim(), selectedTags.toList())
                            thoughts = ""
                            selectedTags = emptySet()
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text("Save Check-in (${formatEmotionalDay(dayKey)})", color = Color.White, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        // ── AI Emotional Support Chat Launcher ──────────────────────────────────
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.ChatBubbleOutline, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Talk with Your RHIVII Companion", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                }
                val chatModes = listOf(
                    "Talk about how I feel" to "I'd like to talk about how I'm feeling right now. Can you listen with empathy?",
                    "Help me organise my thoughts" to "Help me gently organise what's on my mind right now.",
                    "Guide me through a breathing exercise" to "Guide me through a calm, slow breathing exercise.",
                    "Help me reflect" to "Ask me a gentle reflection question to help me unwind.",
                    "Simply listen" to "I just need someone to listen right now without jumping to fix things.",
                )
                chatModes.forEach { (label, prompt) ->
                    Surface(
                        onClick = { onStartSupportChat(prompt) },
                        shape = RoundedCornerShape(12.dp),
                        color = RhiviiColors.DashboardBg,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(label, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = RhiviiColors.DashboardTextPrimary)
                            Text("Start →", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardPrimary)
                        }
                    }
                }
            }
        }

        // ── Recent Check-ins ────────────────────────────────────────────────────
        if (moodEntries.isNotEmpty()) {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Recent Check-ins", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    moodEntries.take(8).forEach { entry ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("${entry.mood} · ${formatEmotionalDay(entry.dayKey)}", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold)
                                if (entry.tags.isNotEmpty()) {
                                    Text(entry.tags.joinToString(", "), fontSize = 11.5.sp, color = RhiviiColors.DashboardPrimary)
                                }
                                if (entry.journalNote.isNotBlank()) {
                                    Text(entry.journalNote, fontSize = 12.5.sp, color = RhiviiColors.DashboardTextSecondary)
                                }
                            }
                            Row {
                                IconButton(onClick = { onEditEntry(entry) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // ── Safety & Crisis Support Notice ──────────────────────────────────────
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = RhiviiColors.DashboardSurface,
            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(modifier = Modifier.padding(14.dp), verticalAlignment = Alignment.Top) {
                Icon(Icons.Outlined.Support, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "RHIVII is a supportive personal companion, not a therapist or medical professional. If you are experiencing severe distress or feel unsafe, please reach out to a trusted person, healthcare provider, or your local crisis helpline.",
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp,
                    color = RhiviiColors.DashboardTextSecondary,
                )
            }
        }
    }
}

@Composable
private fun EmotionalJournalTab(
    entries: List<EmotionalJournalEntry>,
    onNewEntry: () -> Unit,
    onEditEntry: (EmotionalJournalEntry) -> Unit,
    onExportEntry: (EmotionalJournalEntry) -> Unit,
    onDeleteEntry: (String) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var moodFilter by rememberSaveable { mutableStateOf("All") }

    val filtered = remember(entries, query, moodFilter) {
        val q = query.trim()
        entries.filter { e ->
            val matchesMood = moodFilter == "All" || e.mood.equals(moodFilter, ignoreCase = true)
            val matchesQ = q.isEmpty() ||
                e.title.contains(q, ignoreCase = true) ||
                e.content.contains(q, ignoreCase = true) ||
                e.tags.any { it.contains(q, ignoreCase = true) }
            matchesMood && matchesQ
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Button(
            onClick = onNewEntry,
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Icon(Icons.Filled.Add, null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("New Journal Entry", color = Color.White, fontWeight = FontWeight.SemiBold)
        }

        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search private journal...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (listOf("All") + SupportMoodChoices.map { it.label }).forEach { m ->
                val active = moodFilter == m
                Surface(
                    onClick = { moodFilter = m },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                ) {
                    Text(m, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                }
            }
        }

        if (filtered.isEmpty()) {
            EmptyStateView(
                icon = Icons.Outlined.Book,
                title = "No journal entries yet",
                description = "Write freely using a reflection prompt or your own thoughts. Entries stay private on your device.",
                primaryActionLabel = "Write Entry",
                onPrimaryAction = onNewEntry,
                compact = true,
            )
        } else {
            filtered.forEach { entry ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(entry.title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, modifier = Modifier.weight(1f))
                            if (entry.mood.isNotBlank()) {
                                Text(entry.mood, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardPrimary)
                            }
                        }
                        Text(entry.content, fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary, maxLines = 4, overflow = TextOverflow.Ellipsis)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(formatEmotionalDay(entry.dayKey), fontSize = 11.5.sp, color = RhiviiColors.DashboardTextSecondary)
                            Row {
                                IconButton(onClick = { onExportEntry(entry) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.IosShare, contentDescription = "Export", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onEditEntry(entry) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Edit", modifier = Modifier.size(16.dp))
                                }
                                IconButton(onClick = { onDeleteEntry(entry.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete", modifier = Modifier.size(16.dp))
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
private fun EmotionalToolsTab(
    favoriteIds: Set<String>,
    onToggleFavorite: (String) -> Unit,
) {
    val context = LocalContext.current
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var activeToolId by remember { mutableStateOf<String?>(null) }
    var breathingRunning by remember { mutableStateOf(false) }
    var breathingSeconds by remember { mutableIntStateOf(0) }
    var ttsReady by remember { mutableStateOf(false) }

    val tts = remember {
        var instance: TextToSpeech? = null
        instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                instance?.language = Locale.getDefault()
                ttsReady = true
            }
        }
        instance
    }

    DisposableEffect(Unit) {
        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    LaunchedEffect(breathingRunning) {
        while (breathingRunning) {
            delay(1000L)
            breathingSeconds++
        }
    }

    val visibleTools = remember(selectedCategory) {
        if (selectedCategory == "All") SupportToolCatalog
        else SupportToolCatalog.filter { it.category.equals(selectedCategory, ignoreCase = true) }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            SupportCategories.forEach { cat ->
                val active = selectedCategory == cat
                Surface(
                    onClick = { selectedCategory = cat },
                    shape = RoundedCornerShape(10.dp),
                    color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardSurface,
                    border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                ) {
                    Text(cat, fontSize = 12.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp))
                }
            }
        }

        visibleTools.forEach { tool ->
            val isFav = favoriteIds.contains(tool.id)
            val isPlaying = activeToolId == tool.id && breathingRunning
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier.size(38.dp).clip(RoundedCornerShape(10.dp)).background(RhiviiColors.DashboardPrimary.copy(alpha = 0.10f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(tool.icon, null, tint = RhiviiColors.DashboardPrimary, modifier = Modifier.size(19.dp))
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tool.title, fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 15.5.sp)
                            Text("${tool.category} · ${tool.durationLabel}", fontSize = 11.5.sp, color = RhiviiColors.DashboardPrimary)
                        }
                        IconButton(onClick = { onToggleFavorite(tool.id) }, modifier = Modifier.size(30.dp)) {
                            Icon(
                                if (isFav) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                                contentDescription = "Save exercise",
                                tint = if (isFav) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardTextSecondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Text(tool.instructions, fontSize = 13.sp, color = RhiviiColors.DashboardTextSecondary)

                    if (tool.id == "breathing_446" && isPlaying) {
                        val phaseSec = breathingSeconds % 14
                        val phaseText = when {
                            phaseSec < 4 -> "Inhale (${4 - phaseSec}s)"
                            phaseSec < 8 -> "Hold (${8 - phaseSec}s)"
                            else -> "Exhale (${14 - phaseSec}s)"
                        }
                        Text(phaseText, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, color = RhiviiColors.DashboardPrimary)
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(
                            onClick = {
                                if (isPlaying) {
                                    breathingRunning = false
                                    tts.stop()
                                    activeToolId = null
                                } else {
                                    activeToolId = tool.id
                                    breathingSeconds = 0
                                    breathingRunning = true
                                    if (ttsReady) {
                                        tts.speak(tool.spokenCue, TextToSpeech.QUEUE_FLUSH, null, tool.id)
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        ) {
                            Icon(if (isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isPlaying) "Pause Audio" else "Play Guide", fontSize = 12.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmotionalInsightsTab(
    moodEntries: List<MoodEntry>,
    journalCount: Int,
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        if (moodEntries.size < 2 && journalCount == 0) {
            EmptyStateView(
                icon = Icons.Outlined.Psychology,
                title = "Not enough records for insights yet",
                description = "Record at least two mood check-ins or a journal entry to view your personal patterns.",
                compact = true,
            )
        } else {
            val now = System.currentTimeMillis()
            val weekly = moodEntries.filter { now - it.timestampMs <= 7L * 24 * 60 * 60 * 1000L }
            val monthly = moodEntries.filter { now - it.timestampMs <= 30L * 24 * 60 * 60 * 1000L }
            val counts = SupportMoodChoices.map { c -> c.label to moodEntries.count { it.mood == c.label } }
            val maxCount = (counts.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Mood Distribution", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                            .semantics { contentDescription = "Mood distribution chart across ${moodEntries.size} check-ins" },
                    ) {
                        val slotW = size.width / counts.size
                        val barW = slotW * 0.48f
                        counts.forEachIndexed { idx, (_, c) ->
                            val ratio = (c.toFloat() / maxCount).coerceIn(0f, 1f)
                            val barH = (size.height - 8.dp.toPx()) * ratio
                            drawRoundRect(
                                color = if (c > 0) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBorder,
                                topLeft = Offset(idx * slotW + (slotW - barW) / 2f, size.height - barH.coerceAtLeast(4.dp.toPx())),
                                size = Size(barW, barH.coerceAtLeast(4.dp.toPx())),
                                cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                            )
                        }
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        counts.forEach { (label, _) ->
                            Text(label.take(4), fontSize = 10.sp, color = RhiviiColors.DashboardTextSecondary)
                        }
                    }
                }
            }

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.DashboardSurface,
                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Summary", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp)
                    Text("Weekly check-ins (7 days): ${weekly.size}", fontSize = 13.5.sp)
                    Text("Monthly check-ins (30 days): ${monthly.size}", fontSize = 13.5.sp)
                    Text("Private journal entries: $journalCount", fontSize = 13.5.sp)
                    Text(
                        text = "Insights reflect only what you chose to record and are not a mental-health diagnosis.",
                        fontSize = 11.5.sp,
                        color = RhiviiColors.DashboardTextSecondary,
                    )
                }
            }
        }
    }
}

@Composable
private fun JournalEntryEditorDialog(
    initial: EmotionalJournalEntry?,
    dayKey: String,
    onDismiss: () -> Unit,
    onSave: (EmotionalJournalEntry) -> Unit,
) {
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var content by remember { mutableStateOf(initial?.content ?: "") }
    var promptUsed by remember { mutableStateOf(initial?.promptUsed ?: "") }
    var mood by remember { mutableStateOf(initial?.mood ?: "") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.DashboardSurface,
        title = {
            Text(
                text = if (initial == null) "New Journal Entry" else "Edit Journal Entry",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.SemiBold,
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text("Suggested Prompts", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DashboardTextSecondary)
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SuggestedJournalPrompts.forEach { p ->
                        val active = promptUsed == p
                        Surface(
                            onClick = {
                                promptUsed = p
                                if (title.isBlank()) title = p
                            },
                            shape = RoundedCornerShape(10.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(p, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp))
                        }
                    }
                }
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = content, onValueChange = { content = it }, label = { Text("Your reflection") }, minLines = 4, maxLines = 8, modifier = Modifier.fillMaxWidth())
                Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    SupportMoodChoices.forEach { m ->
                        val active = mood == m.label
                        Surface(
                            onClick = { mood = if (active) "" else m.label },
                            shape = RoundedCornerShape(8.dp),
                            color = if (active) RhiviiColors.DashboardPrimary else RhiviiColors.DashboardBg,
                            border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        ) {
                            Text(m.label, fontSize = 11.5.sp, color = if (active) Color.White else RhiviiColors.DashboardTextPrimary, modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = content.isNotBlank(),
                onClick = {
                    onSave(
                        (initial ?: EmotionalJournalEntry(title = title.trim().ifEmpty { "Journal Entry" }, content = content.trim(), dayKey = dayKey)).copy(
                            title = title.trim().ifEmpty { "Journal Entry" },
                            content = content.trim(),
                            promptUsed = promptUsed,
                            mood = mood,
                        ),
                    )
                },
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
            ) { Text("Save Entry", color = Color.White) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
