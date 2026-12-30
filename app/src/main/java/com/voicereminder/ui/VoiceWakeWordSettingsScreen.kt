package com.voicereminder.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.BatteryChargingFull
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.RecordVoiceOver
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.voicereminder.R
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.voice.SherpaOnnxWakeWordEngine
import com.voicereminder.voice.VoiceSessionManager
import com.voicereminder.voice.VoiceState
import com.voicereminder.voice.VoiceUiState
import java.util.Locale
import kotlin.math.roundToInt

private data class AiVoiceProfile(
    val id: String,
    val name: String,
    val style: String,
    val pitch: Float,
    val rateOffset: Float,
)

private val AiVoiceProfiles = listOf(
    AiVoiceProfile("mira", "Mira", "Warm & Natural", pitch = 1.05f, rateOffset = 0.0f),
    AiVoiceProfile("arjun", "Arjun", "Calm & Clear", pitch = 0.94f, rateOffset = -0.04f),
    AiVoiceProfile("tara", "Tara", "Energetic & Friendly", pitch = 1.12f, rateOffset = 0.06f),
    AiVoiceProfile("dev", "Dev", "Deep & Focused", pitch = 0.86f, rateOffset = -0.02f),
)

private enum class ListeningModeOption(val id: String, val title: String, val subtitle: String) {
    ALWAYS_ON("always_on", "Always On", "Listen via foreground service when permissions are granted"),
    APP_ACTIVE("app_active", "App Active Only", "Listen for wake word only while RHIVII is open"),
    MANUAL("manual", "Manual Only", "Listen only when you tap the microphone"),
}

@Composable
fun VoiceWakeWordSettingsScreen(
    voiceUiState: VoiceUiState,
    hasMicPermission: Boolean,
    hasOverlayPermission: Boolean,
    onSetWakeWordEnabled: (Boolean) -> Unit,
    onMicPermissionGranted: () -> Unit = {},
    onClearVoiceHistory: () -> Unit,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val voicePrefs = remember { context.getSharedPreferences("rhivii_voice_settings", Context.MODE_PRIVATE) }
    val canonicalWakePrefs = remember { context.getSharedPreferences(VoiceSessionManager.PREFS_VOICE, Context.MODE_PRIVATE) }
    val charPrefs = remember { context.getSharedPreferences("rhivii_character_prefs", Context.MODE_PRIVATE) }

    var selectedVoiceId by rememberSaveable {
        mutableStateOf(voicePrefs.getString("selected_voice_id", "mira") ?: "mira")
    }
    var speechSpeed by remember {
        mutableFloatStateOf(voicePrefs.getFloat("speech_speed", charPrefs.getFloat("tts_rate", 1.0f)).coerceIn(0.75f, 1.5f))
    }
    var voiceVolume by remember {
        mutableFloatStateOf(voicePrefs.getFloat("voice_volume", 0.9f).coerceIn(0.2f, 1.0f))
    }

    var wakeWordEnabled by rememberSaveable {
        val initial = if (canonicalWakePrefs.contains("wake_word_enabled")) {
            canonicalWakePrefs.getBoolean("wake_word_enabled", false)
        } else {
            voicePrefs.getBoolean("wake_word_enabled", voiceUiState.isWakeWordEnabled)
        }
        mutableStateOf(initial)
    }
    var selectedWakeWord by rememberSaveable {
        mutableStateOf(voicePrefs.getString("wake_word", "Hey RHIVII") ?: "Hey RHIVII")
    }
    var listeningMode by rememberSaveable {
        val saved = voicePrefs.getString("listening_mode", ListeningModeOption.APP_ACTIVE.id)
        mutableStateOf(ListeningModeOption.entries.firstOrNull { it.id == saved } ?: ListeningModeOption.APP_ACTIVE)
    }

    var speakResponses by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("speak_responses", charPrefs.getBoolean("tts_enabled", true)))
    }
    var autoSpeakChat by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("auto_speak_chat", false))
    }
    var respectSilentMode by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("respect_silent_mode", true))
    }
    var saveTranscriptsConsent by rememberSaveable {
        mutableStateOf(voicePrefs.getBoolean("save_transcripts_consent", true))
    }

    var micGranted by remember {
        mutableStateOf(
            hasMicPermission ||
                ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED,
        )
    }
    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        micGranted = granted
        if (granted) {
            onMicPermissionGranted()
            if (wakeWordEnabled && listeningMode != ListeningModeOption.MANUAL) {
                canonicalWakePrefs.edit().putBoolean("wake_word_enabled", true).apply()
                voicePrefs.edit().putBoolean("wake_word_enabled", true).apply()
                onSetWakeWordEnabled(true)
            }
        }
    }

    var playingVoiceId by remember { mutableStateOf<String?>(null) }
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsReady by remember { mutableStateOf(false) }

    var isTestingWakeWord by remember { mutableStateOf(false) }
    var wakeWordTestResult by remember { mutableStateOf<String?>(null) }
    var testEngine by remember { mutableStateOf<SherpaOnnxWakeWordEngine?>(null) }

    var showPrivacyScreen by remember { mutableStateOf(false) }
    var showPrivacyPolicyDialog by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        lateinit var engine: TextToSpeech
        engine = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val res = engine.setLanguage(Locale.getDefault())
                if (res == TextToSpeech.LANG_MISSING_DATA || res == TextToSpeech.LANG_NOT_SUPPORTED) {
                    engine.setLanguage(Locale.US)
                }
                ttsReady = true
            }
        }
        engine.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {}
            override fun onDone(utteranceId: String?) { playingVoiceId = null }
            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) { playingVoiceId = null }
        })
        ttsEngine = engine
        onDispose {
            engine.stop()
            engine.shutdown()
            ttsEngine = null
            testEngine?.stop()
            testEngine?.destroy()
            testEngine = null
            VoiceSessionManager.instance?.resumeAfterTest()
        }
    }

    fun previewProfile(profile: AiVoiceProfile) {
        val engine = ttsEngine ?: return
        if (!ttsReady) return
        if (playingVoiceId == profile.id) {
            engine.stop()
            playingVoiceId = null
            return
        }
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (respectSilentMode && audioManager.ringerMode != AudioManager.RINGER_MODE_NORMAL) {
            // Respect silent/vibrate mode when configured
            return
        }
        engine.setPitch(profile.pitch)
        engine.setSpeechRate((speechSpeed + profile.rateOffset).coerceIn(0.65f, 1.6f))
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, AudioManager.STREAM_MUSIC)
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, voiceVolume)
        }
        playingVoiceId = profile.id
        engine.speak(
            "Hi, I'm ${profile.name}. Ready to help you stay organized.",
            TextToSpeech.QUEUE_FLUSH,
            params,
            "preview_${profile.id}",
        )
    }

    val isWakeLoopActive = voiceUiState.state == VoiceState.LISTENING_FOR_WAKE_WORD ||
        voiceUiState.state == VoiceState.STARTING_WAKE_WORD

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Spacer(Modifier.height(4.dp))

        // ── 1. Header ───────────────────────────────────────────────────────
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DeepCharcoal)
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
                    modifier = Modifier.height(18.dp).width(54.dp),
                    contentScale = ContentScale.Fit,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = "Voice & Wake Word Settings",
                style = TextStyle(
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontSize = 27.sp,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                ),
            )
        }

        // ── 2. Voice Settings ───────────────────────────────────────────────
        VoiceSectionCard(title = "AI Voice", icon = Icons.Outlined.RecordVoiceOver) {
            AiVoiceProfiles.forEach { profile ->
                val selected = selectedVoiceId == profile.id
                val isPlaying = playingVoiceId == profile.id
                Surface(
                    onClick = {
                        selectedVoiceId = profile.id
                        voicePrefs.edit().putString("selected_voice_id", profile.id).apply()
                        val profilePrefs = context.getSharedPreferences("rhivii_profile_prefs", Context.MODE_PRIVATE)
                        profilePrefs.edit().putString("default_voice", "${profile.name} · ${profile.style}").apply()
                    },
                    shape = RoundedCornerShape(14.dp),
                    color = if (selected) RhiviiColors.SecondaryCream.copy(alpha = 0.7f) else RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(if (selected) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                                contentAlignment = Alignment.Center,
                            ) {
                                if (selected) {
                                    Icon(Icons.Filled.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(14.dp))
                                }
                            }
                            Column {
                                Text(profile.name, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                                Text(profile.style, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
                            }
                        }

                        Surface(
                            onClick = { previewProfile(profile) },
                            shape = CircleShape,
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Filled.Stop else Icons.Filled.PlayArrow,
                                    contentDescription = "Preview ${profile.name}",
                                    tint = RhiviiColors.PrimaryOrange,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }
            }

            HorizontalDivider(color = RhiviiColors.BorderSubtle)

            // Speaking Speed Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Speaking Speed", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    Text("${(speechSpeed * 100).roundToInt() / 100f}x", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.PrimaryOrange)
                }
                Slider(
                    value = speechSpeed,
                    onValueChange = {
                        speechSpeed = it
                        voicePrefs.edit().putFloat("speech_speed", it).apply()
                        charPrefs.edit().putFloat("tts_rate", it).apply()
                    },
                    valueRange = 0.75f..1.5f,
                    colors = SliderDefaults.colors(
                        thumbColor = RhiviiColors.PrimaryOrange,
                        activeTrackColor = RhiviiColors.PrimaryOrange,
                        inactiveTrackColor = RhiviiColors.SecondaryCream,
                    ),
                )
            }

            // Voice Volume Slider
            Column {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Voice Volume", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    Text("${(voiceVolume * 100).roundToInt()}%", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.PrimaryOrange)
                }
                Slider(
                    value = voiceVolume,
                    onValueChange = {
                        voiceVolume = it
                        voicePrefs.edit().putFloat("voice_volume", it).apply()
                    },
                    valueRange = 0.2f..1.0f,
                    colors = SliderDefaults.colors(
                        thumbColor = RhiviiColors.PrimaryOrange,
                        activeTrackColor = RhiviiColors.PrimaryOrange,
                        inactiveTrackColor = RhiviiColors.SecondaryCream,
                    ),
                )
            }
        }

        // ── 3. Wake Word ────────────────────────────────────────────────────
        VoiceSectionCard(title = "Wake Word", icon = Icons.Outlined.GraphicEq) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Wake Word", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                    Text(
                        text = when {
                            !micGranted -> "Microphone permission required"
                            !voiceUiState.error.isNullOrBlank() -> voiceUiState.error
                            isWakeLoopActive -> "Active · Listening silently for '$selectedWakeWord'"
                            wakeWordEnabled && listeningMode == ListeningModeOption.MANUAL -> "Paused (Manual Only mode)"
                            wakeWordEnabled -> "Enabled (${listeningMode.title})"
                            else -> "Disabled"
                        },
                        fontSize = 12.sp,
                        color = when {
                            !voiceUiState.error.isNullOrBlank() -> Color(0xFFD93025)
                            isWakeLoopActive -> Color(0xFF2E9E5B)
                            else -> RhiviiColors.TextSecondary
                        },
                    )
                }
                Switch(
                    checked = wakeWordEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled && !micGranted) {
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                        if (enabled && listeningMode == ListeningModeOption.MANUAL) {
                            listeningMode = ListeningModeOption.APP_ACTIVE
                            voicePrefs.edit().putString("listening_mode", ListeningModeOption.APP_ACTIVE.id).apply()
                        }
                        wakeWordEnabled = enabled
                        canonicalWakePrefs.edit().putBoolean("wake_word_enabled", enabled).apply()
                        voicePrefs.edit().putBoolean("wake_word_enabled", enabled).apply()
                        if (enabled && micGranted) {
                            onMicPermissionGranted()
                        }
                        onSetWakeWordEnabled(enabled)
                    },
                    colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf("RHIVII", "Hey RHIVII").forEach { phrase ->
                    val active = selectedWakeWord == phrase
                    Surface(
                        onClick = {
                            selectedWakeWord = phrase
                            voicePrefs.edit().putString("wake_word", phrase).apply()
                        },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(50),
                        color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory,
                        border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = phrase,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                        )
                    }
                }
            }

            OutlinedButton(
                onClick = {
                    if (!micGranted) {
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        wakeWordTestResult = "Please grant microphone permission first."
                        return@OutlinedButton
                    }
                    if (isTestingWakeWord) {
                        testEngine?.stop()
                        testEngine?.destroy()
                        testEngine = null
                        isTestingWakeWord = false
                        wakeWordTestResult = "Wake-word test stopped."
                        VoiceSessionManager.instance?.resumeAfterTest()
                    } else {
                        isTestingWakeWord = true
                        wakeWordTestResult = "Listening offline (silent) — say \"$selectedWakeWord\"..."
                        VoiceSessionManager.instance?.pauseForTest()
                        SherpaOnnxWakeWordEngine.resetCrashGuard(context)
                        val engine = SherpaOnnxWakeWordEngine(context.applicationContext)
                        testEngine = engine
                        engine.start(
                            onWakeWordDetected = { transcript ->
                                isTestingWakeWord = false
                                val label = transcript?.removePrefix("@")?.replace("_", " ") ?: selectedWakeWord
                                wakeWordTestResult = "Test succeeded! Detected offline: \"$label\""
                                engine.stop()
                                engine.destroy()
                                testEngine = null
                                VoiceSessionManager.instance?.resumeAfterTest()
                            },
                            onError = { err ->
                                isTestingWakeWord = false
                                wakeWordTestResult = "Test failed: $err"
                                engine.stop()
                                engine.destroy()
                                testEngine = null
                                VoiceSessionManager.instance?.resumeAfterTest()
                            },
                        )
                    }
                },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(Icons.Outlined.Mic, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(17.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (isTestingWakeWord) "Stop Wake Word Test" else "Test Wake Word",
                    color = RhiviiColors.PrimaryOrange,
                    fontWeight = FontWeight.SemiBold,
                )
            }

            AnimatedVisibility(visible = wakeWordTestResult != null) {
                wakeWordTestResult?.let { msg ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = RhiviiColors.SecondaryCream,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = msg,
                            fontSize = 12.5.sp,
                            color = RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(12.dp),
                        )
                    }
                }
            }
        }

        // ── 4. Listening Mode ───────────────────────────────────────────────
        VoiceSectionCard(title = "Listening Mode", icon = Icons.Outlined.BatteryChargingFull) {
            ListeningModeOption.entries.forEach { mode ->
                val active = listeningMode == mode
                val alwaysOnNote = if (mode == ListeningModeOption.ALWAYS_ON && (!micGranted || !hasOverlayPermission)) {
                    "Requires microphone & overlay permissions; Android battery optimization may pause background listening."
                } else {
                    mode.subtitle
                }
                        Surface(
                            onClick = {
                                listeningMode = mode
                                voicePrefs.edit().putString("listening_mode", mode.id).apply()
                                val shouldEnable = wakeWordEnabled && mode != ListeningModeOption.MANUAL
                                canonicalWakePrefs.edit().putBoolean("wake_word_enabled", wakeWordEnabled).apply()
                                voicePrefs.edit().putBoolean("wake_word_enabled", wakeWordEnabled).apply()
                                if (shouldEnable && micGranted) {
                                    onMicPermissionGranted()
                                }
                                onSetWakeWordEnabled(shouldEnable)
                            },
                    shape = RoundedCornerShape(14.dp),
                    color = if (active) RhiviiColors.SecondaryCream.copy(alpha = 0.7f) else RhiviiColors.WarmIvory,
                    border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (active) Icon(Icons.Filled.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(mode.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                            Text(alwaysOnNote, fontSize = 11.5.sp, color = RhiviiColors.TextSecondary, lineHeight = 16.sp)
                        }
                    }
                }
            }
            if (!hasOverlayPermission) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = RhiviiColors.SecondaryCream.copy(alpha = 0.7f),
                    border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange.copy(alpha = 0.4f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Floating Pill Over Other Apps",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = RhiviiColors.DeepCharcoal,
                            )
                            Text(
                                "Grant 'Display over other apps' to show the wake-up floater outside RHIVII.",
                                fontSize = 11.5.sp,
                                color = RhiviiColors.TextSecondary,
                            )
                        }
                        TextButton(onClick = {
                            runCatching {
                                context.startActivity(
                                    Intent(
                                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                                        Uri.parse("package:${context.packageName}"),
                                    ),
                                )
                            }
                        }) {
                            Text("Allow", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // ── 5. Voice Response ───────────────────────────────────────────────
        VoiceSectionCard(title = "Voice Response", icon = Icons.AutoMirrored.Outlined.VolumeUp) {
            VoiceSwitchRow(
                title = "Speak Responses",
                subtitle = "Read voice assistant replies aloud",
                checked = speakResponses,
                onCheckedChange = {
                    speakResponses = it
                    voicePrefs.edit().putBoolean("speak_responses", it).apply()
                    charPrefs.edit().putBoolean("tts_enabled", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            VoiceSwitchRow(
                title = "Auto-speak in Chat",
                subtitle = "Automatically speak companion replies in Chat",
                checked = autoSpeakChat,
                onCheckedChange = {
                    autoSpeakChat = it
                    voicePrefs.edit().putBoolean("auto_speak_chat", it).apply()
                },
            )
            HorizontalDivider(color = RhiviiColors.BorderSubtle)
            VoiceSwitchRow(
                title = "Respect Silent Mode",
                subtitle = "Mute spoken responses when phone is silent or vibrate",
                checked = respectSilentMode,
                onCheckedChange = {
                    respectSilentMode = it
                    voicePrefs.edit().putBoolean("respect_silent_mode", it).apply()
                },
            )
        }

        // ── 6. Voice Privacy Entry ──────────────────────────────────────────
        Surface(
            onClick = { showPrivacyScreen = true },
            shape = RoundedCornerShape(18.dp),
            color = RhiviiColors.SurfaceWhite,
            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
            shadowElevation = 1.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Box(
                        modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(RhiviiColors.SecondaryCream),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(Icons.Outlined.Lock, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(20.dp))
                    }
                    Column {
                        Text("Voice Privacy & Permissions", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
                        Text(
                            text = if (micGranted) "Microphone granted • Manage transcripts" else "Microphone not granted",
                            fontSize = 12.sp,
                            color = RhiviiColors.TextSecondary,
                        )
                    }
                }
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = RhiviiColors.TextMuted)
            }
        }

        Spacer(Modifier.height(24.dp))
    }

    // Separate Voice Privacy Screen Dialog
    if (showPrivacyScreen) {
        Dialog(
            onDismissRequest = { showPrivacyScreen = false },
            properties = DialogProperties(usePlatformDefaultWidth = false),
        ) {
            Surface(modifier = Modifier.fillMaxSize(), color = RhiviiColors.WarmIvory) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = { showPrivacyScreen = false }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DeepCharcoal)
                        }
                        Text(
                            text = "Voice Privacy",
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold,
                            color = RhiviiColors.DeepCharcoal,
                        )
                    }

                    VoiceSectionCard(title = "Permissions", icon = Icons.Outlined.Mic) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Microphone Access", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
                                Text(
                                    text = if (micGranted) "Granted for voice & wake-word" else "Denied — tap to enable",
                                    fontSize = 12.sp,
                                    color = if (micGranted) Color(0xFF2E9E5B) else Color(0xFFD93025),
                                )
                            }
                            if (!micGranted) {
                                TextButton(onClick = { micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO) }) {
                                    Text("Grant", color = RhiviiColors.PrimaryOrange)
                                }
                            } else {
                                TextButton(onClick = {
                                    runCatching {
                                        context.startActivity(
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}")),
                                        )
                                    }
                                }) {
                                    Text("System", color = RhiviiColors.PrimaryOrange)
                                }
                            }
                        }
                    }

                    VoiceSectionCard(title = "Data & Storage", icon = Icons.Outlined.PrivacyTip) {
                        Text(
                            text = "Wake-word detection runs 100% offline on-device via Sherpa-ONNX. Raw microphone audio is never stored or uploaded.",
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            color = RhiviiColors.TextSecondary,
                        )
                        HorizontalDivider(color = RhiviiColors.BorderSubtle)
                        VoiceSwitchRow(
                            title = "Save Voice Transcripts",
                            subtitle = "Keep recognised text in your RHIVII chat history",
                            checked = saveTranscriptsConsent,
                            onCheckedChange = {
                                saveTranscriptsConsent = it
                                voicePrefs.edit().putBoolean("save_transcripts_consent", it).apply()
                            },
                        )
                        HorizontalDivider(color = RhiviiColors.BorderSubtle)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onClearVoiceHistory() }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025), modifier = Modifier.size(20.dp))
                            Text("Clear Voice History", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFD93025))
                        }
                        TextButton(onClick = { showPrivacyPolicyDialog = true }) {
                            Text("View Privacy Summary", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }

    if (showPrivacyPolicyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyPolicyDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("RHIVII Voice Privacy", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Text(
                    text = "RHIVII only activates command recognition after you tap the microphone or speak the wake word. Audio is not recorded or stored locally without your explicit action, and you can revoke microphone access or clear transcripts anytime.",
                    fontSize = 13.5.sp,
                    color = RhiviiColors.TextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = { showPrivacyPolicyDialog = false },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Got it", color = Color.White) }
            },
        )
    }
}

@Composable
private fun VoiceSectionCard(
    title: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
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
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(icon, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                Text(title, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = RhiviiColors.DeepCharcoal)
            }
            content()
        }
    }
}

@Composable
private fun VoiceSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.DeepCharcoal)
            Text(subtitle, fontSize = 12.sp, color = RhiviiColors.TextSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(checkedThumbColor = Color.White, checkedTrackColor = RhiviiColors.PrimaryOrange),
        )
    }
}
