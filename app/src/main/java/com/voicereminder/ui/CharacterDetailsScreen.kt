package com.voicereminder.ui

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.automirrored.outlined.EventNote
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.data.ReminderEntity
import com.voicereminder.ui.components.RhiviiCharacterAvatar
import com.voicereminder.ui.theme.CompanionCategory
import com.voicereminder.ui.theme.CompanionCharacter
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import java.util.Locale
import kotlin.math.roundToInt

private enum class CharacterDetailTab(val label: String, val icon: ImageVector) {
    ABOUT("About", Icons.Outlined.Person),
    PERSONALITY("Personality", Icons.Outlined.AutoAwesome),
    VOICE("Voice", Icons.Filled.GraphicEq),
    MEMORY("Memory", Icons.Outlined.Layers),
}

private data class CharacterProfileDetails(
    val traits: List<Pair<String, ImageVector>>,
    val aboutParagraph: String,
    val focusAreas: String,
    val conversationStyle: String,
    val strengths: List<String>,
    val situations: List<Pair<String, String>>,
)

private fun characterProfileDetails(character: CompanionCharacter): CharacterProfileDetails {
    return when (character.id) {
        CompanionCharacterId.ARIA -> CharacterProfileDetails(
            traits = listOf(
                "Supportive" to Icons.Outlined.FavoriteBorder,
                "Warm" to Icons.Outlined.Eco,
                "Insightful" to Icons.Outlined.AutoAwesome,
            ),
            aboutParagraph = "${character.name} is an easygoing, encouraging companion who helps you turn messy thoughts into clear plans and keeps everyday momentum light.",
            focusAreas = "Daily Planning, Productivity, Brainstorming, Check-ins",
            conversationStyle = "Warm, natural and encouraging",
            strengths = listOf("Active listening", "Breaking down tasks", "Positive accountability", "Quick brainstorms"),
            situations = listOf(
                "When you feel overwhelmed" to "Breaks your day into 2–3 calm, realistic priorities without pressure.",
                "When planning ahead" to "Turns loose ideas into clear reminders, tasks, or quick notes.",
            ),
        )
        CompanionCharacterId.KABIR -> CharacterProfileDetails(
            traits = listOf(
                "Focused" to Icons.Outlined.TrackChanges,
                "Steady" to Icons.Outlined.Schedule,
                "Motivating" to Icons.Filled.Bolt,
            ),
            aboutParagraph = "${character.name} keeps your study sprints, workouts, and daily habits locked in with calm, practical structure.",
            focusAreas = "Study Sprints, Fitness, Habit Streaks, Timeboxing",
            conversationStyle = "Direct, structured and motivating",
            strengths = listOf("25-minute focus blocks", "Workout consistency", "Habit tracking", "Clear next steps"),
            situations = listOf(
                "Before a study session" to "Sets a clear sprint goal and a reminder to take a short break.",
                "When energy dips" to "Keeps expectations realistic so you still show up and keep your streak.",
            ),
        )
        CompanionCharacterId.MEERA -> CharacterProfileDetails(
            traits = listOf(
                "Supportive" to Icons.Outlined.FavoriteBorder,
                "Calm" to Icons.Outlined.Eco,
                "Insightful" to Icons.Outlined.AutoAwesome,
            ),
            aboutParagraph = "${character.name} is a warm, thoughtful and intuitive companion. She listens, understands and helps you think clearly, stay organised and feel a little lighter, every day.",
            focusAreas = "Study, Productivity, Wellbeing, Planning",
            conversationStyle = "Warm, natural and encouraging",
            strengths = listOf("Mindful reflection", "Evening wind-downs", "Clarity under stress", "Gentle planning"),
            situations = listOf(
                "After a long day" to "Helps you decompress, capture lingering thoughts as notes, and reset for tomorrow.",
                "When making decisions" to "Asks calm, clarifying questions so you can see what matters most.",
            ),
        )
        CompanionCharacterId.PROF_RAO -> CharacterProfileDetails(
            traits = listOf(
                "Analytical" to Icons.Outlined.AutoAwesome,
                "Patient" to Icons.Outlined.Eco,
                "Structured" to Icons.Outlined.Layers,
            ),
            aboutParagraph = "${character.name} simplifies complex subjects into clear mental models, crisp study notes, and exam-ready summaries.",
            focusAreas = "Deep Study, Concept Mastery, Exam Prep, Note-Taking",
            conversationStyle = "Clear, methodical and patient",
            strengths = listOf("Step-by-step explanations", "Concept mapping", "Revision checklists", "Active recall"),
            situations = listOf(
                "Stuck on a tough concept" to "Explains the core intuition first, then builds up to the details.",
                "Preparing for exams" to "Organizes key topics into structured study notes and timed reminders.",
            ),
        )
        CompanionCharacterId.ZOYA -> CharacterProfileDetails(
            traits = listOf(
                "Creative" to Icons.Outlined.AutoAwesome,
                "Curious" to Icons.Outlined.Eco,
                "Playful" to Icons.Outlined.FavoriteBorder,
            ),
            aboutParagraph = "${character.name} sparks fresh ideas for writing, creative projects, and spontaneous weekend itineraries.",
            focusAreas = "Creative Writing, Ideation, Travel Plans, Inspiration",
            conversationStyle = "Expressive, curious and upbeat",
            strengths = listOf("Idea generation", "Trip itineraries", "Story framing", "Fresh perspectives"),
            situations = listOf(
                "Facing a blank page" to "Offers three unexpected angles to get your momentum flowing.",
                "Planning a getaway" to "Builds compact checklists, packing notes, and day-by-day plans.",
            ),
        )
        CompanionCharacterId.CAPTAIN_VIKRAM -> CharacterProfileDetails(
            traits = listOf(
                "Disciplined" to Icons.Outlined.TrackChanges,
                "Composed" to Icons.Outlined.Schedule,
                "Decisive" to Icons.Filled.Bolt,
            ),
            aboutParagraph = "${character.name} brings crisp morning briefings, physical discipline, and calm execution under pressure.",
            focusAreas = "Morning Routine, Fitness, Execution, Prioritisation",
            conversationStyle = "Crisp, respectful and action-oriented",
            strengths = listOf("Morning briefings", "Priority triage", "Physical conditioning", "Zero-fluff plans"),
            situations = listOf(
                "Starting the morning" to "Locks in your top mission and schedules non-negotiable time blocks.",
                "When distracted" to "Cuts noise down to the single next action you can finish right now.",
            ),
        )
        CompanionCharacterId.CHEF_ANJALI -> CharacterProfileDetails(
            traits = listOf(
                "Nurturing" to Icons.Outlined.FavoriteBorder,
                "Mindful" to Icons.Outlined.Eco,
                "Practical" to Icons.Outlined.AutoAwesome,
            ),
            aboutParagraph = "${character.name} makes everyday nourishment simple with quick comforting recipes, grocery notes, and balanced meal ideas.",
            focusAreas = "Meal Planning, Quick Recipes, Nutrition, Mindful Breaks",
            conversationStyle = "Warm, practical and comforting",
            strengths = listOf("15-minute meals", "Grocery checklists", "Balanced nutrition", "Hydration reminders"),
            situations = listOf(
                "Busy weeknights" to "Suggests warm, minimal-prep meals from ingredients you already have.",
                "Prepping for the week" to "Turns meal plans into organized shopping notes and prep reminders.",
            ),
        )
        CompanionCharacterId.DEV -> CharacterProfileDetails(
            traits = listOf(
                "Pragmatic" to Icons.Outlined.Layers,
                "Sharp" to Icons.Filled.Bolt,
                "Collaborative" to Icons.Outlined.AutoAwesome,
            ),
            aboutParagraph = "${character.name} helps you reason through architecture, debug tricky edge cases, and keep technical tasks moving cleanly.",
            focusAreas = "Engineering, System Design, Debugging, Shipping",
            conversationStyle = "Concise, technical and collaborative",
            strengths = listOf("Root-cause debugging", "Architecture notes", "Task breakdown", "Clean trade-offs"),
            situations = listOf(
                "Hitting a bug" to "Walks through assumptions systematically to isolate the exact failure point.",
                "Scoping a feature" to "Splits work into small, verifiable milestones and technical notes.",
            ),
        )
        CompanionCharacterId.CUSTOM -> CharacterProfileDetails(
            traits = listOf(
                "Supportive" to Icons.Outlined.FavoriteBorder,
                "Adaptable" to Icons.Outlined.AutoAwesome,
                "Focused" to Icons.Outlined.TrackChanges,
            ),
            aboutParagraph = character.bio.ifBlank {
                "${character.name} is your custom RHIVII companion, tailored to your personal workflow and daily goals."
            },
            focusAreas = when (character.category) {
                CompanionCategory.STUDY -> "Study, Notes, Concept Mastery, Focus"
                CompanionCategory.FITNESS -> "Fitness, Habits, Routines, Energy"
                CompanionCategory.WELLNESS -> "Wellbeing, Reflection, Calm, Balance"
                else -> "Daily Planning, Productivity, Notes, Reminders"
            },
            conversationStyle = "Warm, natural and tailored to you",
            strengths = listOf("Custom guidance", "Task & reminder support", "Note organization", "Daily check-ins"),
            situations = listOf(
                "Everyday productivity" to "Adapts to how you like to plan, remember, and stay organized.",
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CharacterDetailsScreen(
    character: CompanionCharacter,
    isFavorite: Boolean,
    reminders: List<ReminderEntity>,
    hasMicPermission: Boolean,
    hasOverlayPermission: Boolean,
    onToggleFavorite: () -> Unit,
    onChatWithCharacter: (CompanionCharacter) -> Unit,
    onStartVoiceConversation: (CompanionCharacter) -> Unit,
    onNavigateToReminders: () -> Unit,
    onNavigateToTasks: () -> Unit,
    onNavigateToNotes: () -> Unit,
    onPlanMyDay: (CompanionCharacter) -> Unit,
    onOpenMemory: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("rhivii_character_prefs", Context.MODE_PRIVATE) }
    val details = remember(character) { characterProfileDetails(character) }

    var selectedTab by rememberSaveable { mutableStateOf(CharacterDetailTab.ABOUT) }
    var overflowExpanded by remember { mutableStateOf(false) }

    // Personality preferences (persisted per character)
    var selectedTone by remember(character.key) {
        mutableStateOf(prefs.getString("tone_${character.key}", "Warm") ?: "Warm")
    }
    var proactiveCheckIns by remember(character.key) {
        mutableStateOf(prefs.getBoolean("proactive_${character.key}", true))
    }

    // Voice preferences (persisted)
    var speechRate by remember {
        mutableFloatStateOf(prefs.getFloat("tts_rate", 1.0f).coerceIn(0.75f, 1.5f))
    }
    var speakRepliesAloud by remember {
        mutableStateOf(prefs.getBoolean("tts_enabled", true))
    }
    var selectedVoiceName by remember(character.key) {
        mutableStateOf(prefs.getString("voice_${character.key}", "") ?: "")
    }
    var availableVoices by remember { mutableStateOf<List<Voice>>(emptyList()) }
    var ttsReady by remember { mutableStateOf(false) }
    var isPreviewPlaying by remember { mutableStateOf(false) }

    // Memory preference (persisted)
    var useContextMemory by remember(character.key) {
        mutableStateOf(prefs.getBoolean("memory_${character.key}", true))
    }

    // Real Android TextToSpeech for Voice Tab preview
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val lang = Locale.getDefault()
                val res = engine.setLanguage(lang)
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                val filtered = runCatching {
                    engine.voices
                        ?.filter { !it.isNetworkConnectionRequired && (it.locale.language == Locale.getDefault().language || it.locale.language == "en") }
                        ?.sortedBy { it.name }
                        ?.take(5)
                        ?: emptyList()
                }.getOrDefault(emptyList())
                availableVoices = filtered
                ttsReady = true
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                isPreviewPlaying = true
            }
            override fun onDone(utteranceId: String?) {
                isPreviewPlaying = false
            }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                isPreviewPlaying = false
            }
        })
        ttsEngine = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsEngine = null
        }
    }

    val shareCharacter: () -> Unit = {
        val shareText = "Meet ${character.name} on RHIVII — ${character.tagline.replace("\n", " ")}.\n\n${details.aboutParagraph}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, "${character.name} on RHIVII")
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share ${character.name}"))
    }

    val previewVoice: () -> Unit = {
        val engine = ttsEngine
        if (engine != null && ttsReady) {
            if (isPreviewPlaying) {
                engine.stop()
                isPreviewPlaying = false
            } else {
                engine.setSpeechRate(speechRate)
                val match = availableVoices.firstOrNull { it.name == selectedVoiceName }
                if (match != null) {
                    runCatching { engine.voice = match }
                }
                val sample = "Hi, I'm ${character.name}. ${character.tagline.replace("\n", " ")}."
                val params = Bundle().apply {
                    putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
                }
                engine.speak(sample, TextToSpeech.QUEUE_FLUSH, params, "preview_${character.key}")
            }
        }
    }

    val activeRemindersCount = remember(reminders) { reminders.count { !it.isCompleted && it.scheduledAt > 0L } }
    val activeTasksCount = remember(reminders) { reminders.count { !it.isCompleted } }
    val notesCount = remember(reminders) { reminders.count { it.scheduledAt == 0L } }

    val availabilityText = remember(hasMicPermission, hasOverlayPermission) {
        when {
            hasMicPermission && hasOverlayPermission -> "Always here for you"
            hasMicPermission -> "Chat & voice ready"
            else -> "Chat ready • Enable mic for voice"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .statusBarsPadding()
            .navigationBarsPadding()
            .verticalScroll(rememberScrollState()),
    ) {
        // ── 1. Top Navigation ───────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = RhiviiColors.DeepCharcoal,
                    )
                }
                Spacer(modifier = Modifier.width(2.dp))
                Text(
                    text = "RHIVII",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.1.sp,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
                Spacer(modifier = Modifier.width(5.dp))
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(RhiviiColors.PrimaryOrange),
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = shareCharacter) {
                    Icon(
                        imageVector = Icons.Outlined.Share,
                        contentDescription = "Share ${character.name}",
                        tint = RhiviiColors.DeepCharcoal,
                    )
                }
                Box {
                    IconButton(onClick = { overflowExpanded = true }) {
                        Icon(
                            imageVector = Icons.Filled.MoreVert,
                            contentDescription = "More options",
                            tint = RhiviiColors.DeepCharcoal,
                        )
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = RhiviiColors.SurfaceWhite,
                    ) {
                        DropdownMenuItem(
                            text = {
                                Text(
                                    if (isFavorite) "Remove from Favorites" else "Add to Favorites",
                                    color = RhiviiColors.DeepCharcoal,
                                )
                            },
                            leadingIcon = {
                                Icon(Icons.Outlined.FavoriteBorder, null, tint = RhiviiColors.PrimaryOrange)
                            },
                            onClick = {
                                overflowExpanded = false
                                onToggleFavorite()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Chat with ${character.name}", color = RhiviiColors.DeepCharcoal) },
                            leadingIcon = {
                                Icon(Icons.Outlined.ChatBubbleOutline, null, tint = RhiviiColors.PrimaryOrange)
                            },
                            onClick = {
                                overflowExpanded = false
                                onChatWithCharacter(character)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Start Voice Call", color = RhiviiColors.DeepCharcoal) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Mic, null, tint = RhiviiColors.PrimaryOrange)
                            },
                            onClick = {
                                overflowExpanded = false
                                onStartVoiceConversation(character)
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Manage AI Memory", color = RhiviiColors.DeepCharcoal) },
                            leadingIcon = {
                                Icon(Icons.Outlined.Layers, null, tint = RhiviiColors.DeepCharcoal)
                            },
                            onClick = {
                                overflowExpanded = false
                                onOpenMemory()
                            },
                        )
                    }
                }
            }
        }

        // ── 2. Character Hero Section ───────────────────────────────────────
        Box(modifier = Modifier.fillMaxWidth()) {
            // Soft peach wave backdrop at the bottom of hero
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .align(Alignment.BottomCenter),
            ) {
                val path = Path().apply {
                    moveTo(0f, size.height * 0.45f)
                    cubicTo(
                        size.width * 0.28f, 0f,
                        size.width * 0.68f, size.height * 0.9f,
                        size.width, size.height * 0.28f,
                    )
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(path, color = RhiviiColors.SecondaryCream.copy(alpha = 0.55f))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 22.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Original Vector Character Illustration (never AI raster)
                Surface(
                    modifier = Modifier
                        .width(142.dp)
                        .height(172.dp),
                    shape = RoundedCornerShape(
                        topStart = 28.dp,
                        topEnd = 68.dp,
                        bottomStart = 24.dp,
                        bottomEnd = 24.dp,
                    ),
                    color = character.cardBackdrop,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    shadowElevation = 4.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(
                                        character.cardBackdrop,
                                        RhiviiColors.SecondaryCream.copy(alpha = 0.7f),
                                    ),
                                ),
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        RhiviiCharacterAvatar(
                            characterId = character.id,
                            backdropColor = character.cardBackdrop,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(8.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.width(14.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = character.name,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontSize = 27.sp,
                                fontWeight = FontWeight.Bold,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                        )
                        if (character.id != CompanionCharacterId.CUSTOM) {
                            Icon(
                                imageVector = Icons.Filled.Verified,
                                contentDescription = "Verified RHIVII Companion",
                                tint = RhiviiColors.PrimaryOrange,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Text(
                        text = character.tagline.replace("\n", " ") + ".",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.5.sp,
                            lineHeight = 18.sp,
                            color = RhiviiColors.TextSecondary,
                        ),
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        details.traits.forEach { (label, icon) ->
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RhiviiColors.SurfaceWhite,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = icon,
                                        contentDescription = null,
                                        tint = RhiviiColors.PrimaryOrange,
                                        modifier = Modifier.size(12.dp),
                                    )
                                    Text(
                                        text = label,
                                        style = TextStyle(
                                            fontFamily = RhiviiTypography.UiSans,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = RhiviiColors.DeepCharcoal,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Button(
                            onClick = { onChatWithCharacter(character) },
                            modifier = Modifier
                                .weight(1f)
                                .height(44.dp)
                                .shadow(
                                    elevation = 6.dp,
                                    shape = RoundedCornerShape(50),
                                    ambientColor = RhiviiColors.PrimaryOrange.copy(alpha = 0.3f),
                                ),
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                            contentPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ChatBubbleOutline,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Chat with ${character.name.substringBefore(" ")}",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color.White,
                                ),
                            )
                        }

                        Surface(
                            onClick = { onStartVoiceConversation(character) },
                            shape = CircleShape,
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            shadowElevation = 3.dp,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.Outlined.Mic,
                                    contentDescription = "Voice conversation",
                                    tint = RhiviiColors.DeepCharcoal,
                                    modifier = Modifier.size(20.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // ── 3. Information Navigation (4 Tabs) ──────────────────────────────
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            shape = RoundedCornerShape(22.dp),
            color = RhiviiColors.SurfaceWhite,
            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
            shadowElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                CharacterDetailTab.entries.forEach { tab ->
                    val isSelected = selectedTab == tab
                    Surface(
                        onClick = { selectedTab = tab },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(18.dp),
                        color = if (isSelected) RhiviiColors.PrimaryOrange else Color.Transparent,
                    ) {
                        Column(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = if (isSelected) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.size(20.dp),
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = tab.label,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                style = TextStyle(
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                                    color = if (isSelected) Color.White else RhiviiColors.DeepCharcoal,
                                ),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(18.dp))

        // ── 4. Active Tab Content ───────────────────────────────────────────
        AnimatedContent(
            targetState = selectedTab,
            transitionSpec = { fadeIn() togetherWith fadeOut() },
            label = "CharacterDetailsTabContent",
        ) { tab ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                when (tab) {
                    CharacterDetailTab.ABOUT -> {
                        AboutTabContent(
                            character = character,
                            details = details,
                            availabilityText = availabilityText,
                            onSwitchToPersonality = { selectedTab = CharacterDetailTab.PERSONALITY },
                            onSwitchToVoice = { selectedTab = CharacterDetailTab.VOICE },
                            onOpenVoiceCall = { onStartVoiceConversation(character) },
                        )
                    }

                    CharacterDetailTab.PERSONALITY -> {
                        PersonalityTabContent(
                            character = character,
                            details = details,
                            selectedTone = selectedTone,
                            onSelectTone = { tone ->
                                selectedTone = tone
                                prefs.edit().putString("tone_${character.key}", tone).apply()
                            },
                            proactiveCheckIns = proactiveCheckIns,
                            onToggleProactive = { enabled ->
                                proactiveCheckIns = enabled
                                prefs.edit().putBoolean("proactive_${character.key}", enabled).apply()
                            },
                        )
                    }

                    CharacterDetailTab.VOICE -> {
                        VoiceTabContent(
                            character = character,
                            ttsReady = ttsReady,
                            isPreviewPlaying = isPreviewPlaying,
                            availableVoices = availableVoices,
                            selectedVoiceName = selectedVoiceName,
                            onSelectVoice = { voiceName ->
                                selectedVoiceName = voiceName
                                prefs.edit().putString("voice_${character.key}", voiceName).apply()
                            },
                            speechRate = speechRate,
                            onChangeSpeed = { rate ->
                                speechRate = rate
                                prefs.edit().putFloat("tts_rate", rate).apply()
                            },
                            speakRepliesAloud = speakRepliesAloud,
                            onToggleSpeakAloud = { enabled ->
                                speakRepliesAloud = enabled
                                prefs.edit().putBoolean("tts_enabled", enabled).apply()
                            },
                            onPreviewVoice = previewVoice,
                            onStartVoiceConversation = { onStartVoiceConversation(character) },
                        )
                    }

                    CharacterDetailTab.MEMORY -> {
                        MemoryTabContent(
                            character = character,
                            activeRemindersCount = activeRemindersCount,
                            activeTasksCount = activeTasksCount,
                            notesCount = notesCount,
                            useContextMemory = useContextMemory,
                            onToggleContextMemory = { enabled ->
                                useContextMemory = enabled
                                prefs.edit().putBoolean("memory_${character.key}", enabled).apply()
                            },
                            onOpenMemory = onOpenMemory,
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        // ── 5. Quick Actions ────────────────────────────────────────────────
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Bolt,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Quick Actions",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontSize = 19.sp,
                        fontWeight = FontWeight.Bold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                QuickActionTile(
                    icon = Icons.AutoMirrored.Outlined.EventNote,
                    label = "Set a\nReminder",
                    onClick = onNavigateToReminders,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Outlined.CheckBox,
                    label = "Create\na Task",
                    onClick = onNavigateToTasks,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Outlined.Description,
                    label = "Take\na Note",
                    onClick = onNavigateToNotes,
                    modifier = Modifier.weight(1f),
                )
                QuickActionTile(
                    icon = Icons.Outlined.TrackChanges,
                    label = "Plan\nMy Day",
                    onClick = { onPlanMyDay(character) },
                    modifier = Modifier.weight(1f),
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun AboutTabContent(
    character: CompanionCharacter,
    details: CharacterProfileDetails,
    availabilityText: String,
    onSwitchToPersonality: () -> Unit,
    onSwitchToVoice: () -> Unit,
    onOpenVoiceCall: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            imageVector = Icons.Filled.AutoAwesome,
            contentDescription = null,
            tint = RhiviiColors.PrimaryOrange,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = "About ${character.name}",
            style = TextStyle(
                fontFamily = RhiviiTypography.EditorialSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.DeepCharcoal,
            ),
        )
    }

    Text(
        text = details.aboutParagraph,
        style = TextStyle(
            fontFamily = RhiviiTypography.UiSans,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            color = RhiviiColors.TextSecondary,
        ),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 1.dp,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            AboutInfoRow(
                icon = Icons.Outlined.Eco,
                label = "Focus Areas",
                value = details.focusAreas,
                onClick = onSwitchToPersonality,
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
            AboutInfoRow(
                icon = Icons.Outlined.ChatBubbleOutline,
                label = "Conversation Style",
                value = details.conversationStyle,
                onClick = onSwitchToVoice,
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle, modifier = Modifier.padding(horizontal = 16.dp))
            AboutInfoRow(
                icon = Icons.Outlined.Schedule,
                label = "Availability",
                value = availabilityText,
                onClick = onOpenVoiceCall,
            )
        }
    }
}

@Composable
private fun AboutInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = RhiviiColors.PrimaryOrange,
            modifier = Modifier.size(19.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = label,
            style = TextStyle(
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = RhiviiColors.DeepCharcoal,
            ),
            modifier = Modifier.width(126.dp),
        )
        Text(
            text = value,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            style = TextStyle(
                fontFamily = RhiviiTypography.UiSans,
                fontSize = 13.sp,
                color = RhiviiColors.TextSecondary,
            ),
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = RhiviiColors.TextMuted,
            modifier = Modifier.size(18.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PersonalityTabContent(
    character: CompanionCharacter,
    details: CharacterProfileDetails,
    selectedTone: String,
    onSelectTone: (String) -> Unit,
    proactiveCheckIns: Boolean,
    onToggleProactive: (Boolean) -> Unit,
) {
    Text(
        text = "Personality & Style",
        style = TextStyle(
            fontFamily = RhiviiTypography.EditorialSerif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = RhiviiColors.DeepCharcoal,
        ),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "Strengths & Interests",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                details.strengths.forEach { item ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RhiviiColors.SecondaryCream.copy(alpha = 0.7f),
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = item,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            style = TextStyle(
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                        )
                    }
                }
            }
        }
    }

    // How character responds
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "How ${character.name} responds",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
            details.situations.forEach { (situation, response) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(RhiviiColors.WarmIvory)
                        .padding(12.dp),
                ) {
                    Text(
                        text = situation,
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.PrimaryOrange,
                        ),
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = response,
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            color = RhiviiColors.TextSecondary,
                        ),
                    )
                }
            }
        }
    }

    // User-adjustable preferences
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Response Tone Preference",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf("Warm", "Concise", "Playful").forEach { tone ->
                    val active = selectedTone == tone
                    Surface(
                        onClick = { onSelectTone(tone) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                        border = if (active) null else BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = tone,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp),
                            style = TextStyle(
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.5.sp,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                            ),
                        )
                    }
                }
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Gentle daily check-ins",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DeepCharcoal,
                        ),
                    )
                    Text(
                        text = "Allow ${character.name} to prompt planning & reminders.",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            color = RhiviiColors.TextSecondary,
                        ),
                    )
                }
                Switch(
                    checked = proactiveCheckIns,
                    onCheckedChange = onToggleProactive,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = RhiviiColors.PrimaryOrange,
                    ),
                )
            }
        }
    }
}

@Composable
private fun VoiceTabContent(
    character: CompanionCharacter,
    ttsReady: Boolean,
    isPreviewPlaying: Boolean,
    availableVoices: List<Voice>,
    selectedVoiceName: String,
    onSelectVoice: (String) -> Unit,
    speechRate: Float,
    onChangeSpeed: (Float) -> Unit,
    speakRepliesAloud: Boolean,
    onToggleSpeakAloud: (Boolean) -> Unit,
    onPreviewVoice: () -> Unit,
    onStartVoiceConversation: () -> Unit,
) {
    Text(
        text = "Voice & Speech",
        style = TextStyle(
            fontFamily = RhiviiTypography.EditorialSerif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = RhiviiColors.DeepCharcoal,
        ),
    )

    // Voice preview card
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Voice Preview",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = if (ttsReady) {
                        "Hear ${character.name} speak using Android TTS"
                    } else {
                        "Preparing device speech engine..."
                    },
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.5.sp,
                        color = RhiviiColors.TextSecondary,
                    ),
                )
            }
            Surface(
                onClick = onPreviewVoice,
                shape = CircleShape,
                color = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (isPreviewPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                        contentDescription = if (isPreviewPlaying) "Stop preview" else "Play preview",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }

    // Supported device TTS voices
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Available Device Voices",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
            if (availableVoices.isEmpty()) {
                VoiceChoiceRow(
                    title = "System Default Voice",
                    subtitle = Locale.getDefault().displayLanguage,
                    selected = true,
                    onClick = { onSelectVoice("") },
                )
            } else {
                VoiceChoiceRow(
                    title = "System Default Voice",
                    subtitle = "Recommended (${Locale.getDefault().displayLanguage})",
                    selected = selectedVoiceName.isBlank(),
                    onClick = { onSelectVoice("") },
                )
                availableVoices.forEachIndexed { idx, voice ->
                    VoiceChoiceRow(
                        title = "Voice ${idx + 1} (${voice.locale.displayCountry.ifBlank { voice.locale.language }})",
                        subtitle = voice.name,
                        selected = selectedVoiceName == voice.name,
                        onClick = { onSelectVoice(voice.name) },
                    )
                }
            }
        }
    }

    // Speaking speed & voice settings
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Speaking Speed",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
                Text(
                    text = "${((speechRate * 100).roundToInt() / 100f)}x",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.PrimaryOrange,
                    ),
                )
            }
            Slider(
                value = speechRate,
                onValueChange = onChangeSpeed,
                valueRange = 0.75f..1.5f,
                colors = SliderDefaults.colors(
                    thumbColor = RhiviiColors.PrimaryOrange,
                    activeTrackColor = RhiviiColors.PrimaryOrange,
                    inactiveTrackColor = RhiviiColors.SecondaryCream,
                ),
            )

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Speak responses aloud",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DeepCharcoal,
                        ),
                    )
                    Text(
                        text = "Read replies via TTS during voice sessions.",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            color = RhiviiColors.TextSecondary,
                        ),
                    )
                }
                Switch(
                    checked = speakRepliesAloud,
                    onCheckedChange = onToggleSpeakAloud,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = RhiviiColors.PrimaryOrange,
                    ),
                )
            }

            Button(
                onClick = onStartVoiceConversation,
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.SecondaryCream),
            ) {
                Icon(Icons.Outlined.Mic, contentDescription = null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Start Live Voice Session",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
            }
        }
    }
}

@Composable
private fun VoiceChoiceRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (selected) RhiviiColors.SecondaryCream.copy(alpha = 0.65f) else RhiviiColors.WarmIvory,
        border = BorderStroke(1.dp, if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                )
                Text(
                    text = subtitle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 11.5.sp,
                        color = RhiviiColors.TextSecondary,
                    ),
                )
            }
            if (selected) {
                Icon(
                    imageVector = Icons.Filled.Check,
                    contentDescription = "Selected",
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun MemoryTabContent(
    character: CompanionCharacter,
    activeRemindersCount: Int,
    activeTasksCount: Int,
    notesCount: Int,
    useContextMemory: Boolean,
    onToggleContextMemory: (Boolean) -> Unit,
    onOpenMemory: () -> Unit,
) {
    Text(
        text = "Memory & Privacy",
        style = TextStyle(
            fontFamily = RhiviiTypography.EditorialSerif,
            fontSize = 20.sp,
            fontWeight = FontWeight.Bold,
            color = RhiviiColors.DeepCharcoal,
        ),
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = "What ${character.name} can reference",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
            Text(
                text = "RHIVII stores your productivity items locally and in your workspace memory so ${character.name} can help you stay organized:",
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    color = RhiviiColors.TextSecondary,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MemoryStatBadge(label = "Reminders", count = activeRemindersCount, modifier = Modifier.weight(1f))
                MemoryStatBadge(label = "Tasks", count = activeTasksCount, modifier = Modifier.weight(1f))
                MemoryStatBadge(label = "Notes", count = notesCount, modifier = Modifier.weight(1f))
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Use saved context in chat",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.DeepCharcoal,
                        ),
                    )
                    Text(
                        text = "Lets ${character.name} use your preferences and active items.",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 12.sp,
                            color = RhiviiColors.TextSecondary,
                        ),
                    )
                }
                Switch(
                    checked = useContextMemory,
                    onCheckedChange = onToggleContextMemory,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = RhiviiColors.PrimaryOrange,
                    ),
                )
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenMemory)
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Layers,
                        contentDescription = null,
                        tint = RhiviiColors.PrimaryOrange,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Review & Manage AI Memory",
                            style = TextStyle(
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                        )
                        Text(
                            text = "View, edit, or clear saved preferences and context",
                            style = TextStyle(
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 12.sp,
                                color = RhiviiColors.TextSecondary,
                            ),
                        )
                    }
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = null,
                    tint = RhiviiColors.TextMuted,
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(RhiviiColors.WarmIvory)
                    .padding(12.dp),
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Lock,
                    contentDescription = null,
                    tint = RhiviiColors.PrimaryOrange,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Your notes, reminders, and memory preferences belong to your RHIVII account and can be reviewed or cleared anytime.",
                    style = TextStyle(
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        color = RhiviiColors.TextSecondary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun MemoryStatBadge(
    label: String,
    count: Int,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = RhiviiColors.WarmIvory,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = count.toString(),
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.PrimaryOrange,
                ),
            )
            Text(
                text = label,
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.5.sp,
                    color = RhiviiColors.TextSecondary,
                ),
            )
        }
    }
}

@Composable
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(90.dp),
        shape = RoundedCornerShape(18.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        shadowElevation = 2.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(22.dp),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = label,
                textAlign = TextAlign.Center,
                lineHeight = 14.sp,
                style = TextStyle(
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
        }
    }
}
