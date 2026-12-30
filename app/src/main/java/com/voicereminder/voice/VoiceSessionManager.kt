package com.voicereminder.voice

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * Central voice state machine.
 *
 * Architecture:
 *  - Offline, zero-beep Sherpa-ONNX wake-word engine runs HERE via raw AudioRecord.
 *  - WakeWordService provides the foreground notification + microphone FGS declaration
 *    required on Android 14+ when wake word is enabled.
 *  - Command SpeechRecognizer runs only AFTER the wake word triggers or the user taps the mic.
 */
class VoiceSessionManager(
    private val context: Context,
    private val coroutineScope: CoroutineScope,
    private val commandProcessor: (String) -> Unit
) {
    private val TAG = "VoiceSessionManager"

    companion object {
        const val PREFS_VOICE = "rhivii_voice_prefs"
        const val PREFS_VOICE_SETTINGS = "rhivii_voice_settings"
        const val KEY_WAKE_WORD_ENABLED = "wake_word_enabled"
        const val KEY_LISTENING_MODE = "listening_mode"
        const val KEY_WAKE_WORD = "wake_word"

        const val MODE_ALWAYS_ON = "always_on"
        const val MODE_APP_ACTIVE = "app_active"
        const val MODE_MANUAL = "manual"

        @Volatile var instance: VoiceSessionManager? = null
        @Volatile var isAppInForeground: Boolean = true
    }

    private val voicePrefs = context.getSharedPreferences(PREFS_VOICE, Context.MODE_PRIVATE)
    private val settingsPrefs = context.getSharedPreferences(PREFS_VOICE_SETTINGS, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(
        VoiceUiState(
            isWakeWordEnabled = readWakeWordEnabled(),
            wakePhrase = settingsPrefs.getString(KEY_WAKE_WORD, "Hey RHIVII") ?: "Hey RHIVII",
        ),
    )
    val uiState: StateFlow<VoiceUiState> = _uiState.asStateFlow()

    // ── Offline zero-beep wake-word engine (Sherpa-ONNX) ──────────────────────
    private var wakeWordEngine: WakeWordEngine? = null
    @Volatile private var pausedForTest: Boolean = false

    // ── Command recognizer ────────────────────────────────────────────────────
    private var commandRecognizer: SpeechRecognizer? = null

    private var timeoutJob: Job? = null
    private var cooldownJob: Job? = null

    init {
        instance = this
        // Sync any legacy split-pref value so both files agree from startup.
        val enabled = readWakeWordEnabled()
        if (enabled && SherpaOnnxWakeWordEngine.isNativeCrashGuardTripped(context)) {
            Log.w(TAG, "Disabling wake word automatically after previous native startup crash")
            persistWakeWordEnabled(false)
            _uiState.update {
                it.copy(
                    isWakeWordEnabled = false,
                    state = VoiceState.ERROR,
                    error = "Wake word was paused after an unexpected crash. Tap Enable in Voice Settings to retry.",
                )
            }
        } else {
            persistWakeWordEnabled(enabled)
            if (enabled && shouldListenNow()) {
                // Delay startup slightly so Compose/Rive first frame finishes cleanly before FGS + ONNX load.
                cooldownJob = coroutineScope.launch(Dispatchers.Main) {
                    delay(1200)
                    if (shouldListenNow() && isAppInForeground) {
                        startNotificationService()
                        startWakeWordLoop()
                    }
                }
            }
        }
    }

    private fun readWakeWordEnabled(): Boolean {
        return if (voicePrefs.contains(KEY_WAKE_WORD_ENABLED)) {
            voicePrefs.getBoolean(KEY_WAKE_WORD_ENABLED, false)
        } else {
            settingsPrefs.getBoolean(KEY_WAKE_WORD_ENABLED, false)
        }
    }

    private fun persistWakeWordEnabled(enabled: Boolean) {
        voicePrefs.edit().putBoolean(KEY_WAKE_WORD_ENABLED, enabled).apply()
        settingsPrefs.edit().putBoolean(KEY_WAKE_WORD_ENABLED, enabled).apply()
    }

    private fun currentListeningMode(): String {
        return settingsPrefs.getString(KEY_LISTENING_MODE, MODE_APP_ACTIVE) ?: MODE_APP_ACTIVE
    }

    private fun hasMicPermission(): Boolean {
        return ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
    }

    private fun shouldListenNow(): Boolean {
        if (!readWakeWordEnabled()) return false
        if (pausedForTest) return false
        if (!hasMicPermission()) return false
        return when (currentListeningMode()) {
            MODE_ALWAYS_ON -> true
            MODE_APP_ACTIVE -> isAppInForeground
            MODE_MANUAL -> false
            else -> isAppInForeground
        }
    }

    // ── Lifecycle hooks from MainActivity ─────────────────────────────────────

    fun onAppResumed() {
        isAppInForeground = true
        val enabled = readWakeWordEnabled()
        if (enabled && SherpaOnnxWakeWordEngine.isNativeCrashGuardTripped(context)) {
            persistWakeWordEnabled(false)
            _uiState.update {
                it.copy(
                    isWakeWordEnabled = false,
                    state = VoiceState.ERROR,
                    error = "Wake word paused after a crash. Tap Enable in Voice Settings to retry.",
                )
            }
            return
        }
        _uiState.update { it.copy(isWakeWordEnabled = enabled) }
        if (enabled && shouldListenNow()) {
            if (_uiState.value.state == VoiceState.IDLE || _uiState.value.state == VoiceState.ERROR) {
                if (currentListeningMode() == MODE_ALWAYS_ON) {
                    startNotificationService()
                }
                startWakeWordLoop()
            }
        }
    }

    fun onAppPaused() {
        isAppInForeground = false
        val mode = currentListeningMode()
        if (mode != MODE_ALWAYS_ON && _uiState.value.state == VoiceState.LISTENING_FOR_WAKE_WORD) {
            Log.d(TAG, "Pausing wake-word loop in background (mode=$mode)")
            stopWakeWordLoop()
            _uiState.update { it.copy(state = VoiceState.IDLE) }
            stopNotificationService()
        }
    }

    // ── Test-mode coordination (prevents two AudioRecord instances colliding) ─

    fun pauseForTest() {
        pausedForTest = true
        cooldownJob?.cancel()
        if (_uiState.value.state == VoiceState.LISTENING_FOR_WAKE_WORD ||
            _uiState.value.state == VoiceState.STARTING_WAKE_WORD
        ) {
            stopWakeWordLoop()
            _uiState.update { it.copy(state = VoiceState.IDLE, error = null) }
        }
    }

    fun resumeAfterTest() {
        pausedForTest = false
        if (shouldListenNow() &&
            (_uiState.value.state == VoiceState.IDLE || _uiState.value.state == VoiceState.ERROR)
        ) {
            startWakeWordLoop()
        }
    }

    // ── Wake-word loop ────────────────────────────────────────────────────────

    private fun startWakeWordLoop() {
        if (!readWakeWordEnabled() || !_uiState.value.isWakeWordEnabled) {
            stopWakeWordLoop()
            stopNotificationService()
            _uiState.update { it.copy(state = VoiceState.IDLE, isWakeWordEnabled = false) }
            return
        }
        if (pausedForTest) return
        if (!hasMicPermission()) {
            stopWakeWordLoop()
            stopNotificationService()
            _uiState.update {
                it.copy(
                    state = VoiceState.ERROR,
                    error = "Microphone permission is required for wake word.",
                )
            }
            return
        }
        if (!shouldListenNow()) {
            stopWakeWordLoop()
            _uiState.update { it.copy(state = VoiceState.IDLE) }
            return
        }

        val currentState = _uiState.value.state
        if (currentState != VoiceState.IDLE && currentState != VoiceState.ERROR) return

        val phrase = settingsPrefs.getString(KEY_WAKE_WORD, "Hey RHIVII") ?: "Hey RHIVII"
        _uiState.update {
            it.copy(
                state = VoiceState.LISTENING_FOR_WAKE_WORD,
                wakePhrase = phrase,
                transcript = "",
                error = null,
            )
        }
        Log.d(TAG, "Starting offline Sherpa-ONNX wake-word loop (mode=${currentListeningMode()})")

        wakeWordEngine?.stop()
        wakeWordEngine?.destroy()
        wakeWordEngine = SherpaOnnxWakeWordEngine(context.applicationContext)
        wakeWordEngine!!.start(
            onWakeWordDetected = { transcript -> onWakeWordDetected(transcript) },
            onError = { msg ->
                Log.e(TAG, "Wake-word error: $msg")
                stopWakeWordLoop()
                _uiState.update {
                    it.copy(
                        state = VoiceState.ERROR,
                        error = "Wake word unavailable: $msg",
                    )
                }
            },
        )
    }

    private fun stopWakeWordLoop() {
        wakeWordEngine?.stop()
        wakeWordEngine?.destroy()
        wakeWordEngine = null
    }

    private fun onWakeWordDetected(spokenText: String? = null) {
        if (_uiState.value.state != VoiceState.LISTENING_FOR_WAKE_WORD) return
        Log.i(TAG, "Wake word detected! spokenText=$spokenText, isAppInForeground=$isAppInForeground")

        // If app is in the background, launch the translucent floating Assistant overlay too
        if (!isAppInForeground) {
            launchAssistantOverlay()
        }

        stopWakeWordLoop()

        val cleaned = spokenText?.let { cleanWakeWord(it) }?.trim()

        if (!cleaned.isNullOrBlank() && !isOnlyGreeting(cleaned)) {
            Log.d(TAG, "Full command received with wake word: '$cleaned'")
            _uiState.update { it.copy(state = VoiceState.PROCESSING_COMMAND, transcript = cleaned) }
            commandProcessor(cleaned)
        } else {
            Log.d(TAG, "Wake word only — opening listening floater for follow-up command...")
            _uiState.update { it.copy(state = VoiceState.WAKE_WORD_DETECTED, transcript = "", error = null) }
            coroutineScope.launch(Dispatchers.Main) {
                delay(450)
                startCommandListening()
            }
        }
    }

    private fun normalizeWakeLabel(text: String): String {
        return text
            .trim()
            .removePrefix("@")
            .replace("_", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    private fun cleanWakeWord(transcript: String): String {
        val normalized = normalizeWakeLabel(transcript)
        return normalized
            .replace(
                Regex("(?i)^(hey rhivii|hey rhivi|hi rhivii|hi rhivi|okay rhivii|okay rhivi|ok rhivii|rhivii|rhivi|hey voicereminder|hey voicebox|hey assistant|hey jarvis|hey siri|hey google|ok google|okay google|hey|hello|hi|ok voice|okay|voicebox|voice box|voice reminder|voicereminder|suno|batao)\\s*"),
                "",
            )
            .trim()
    }

    private fun isOnlyGreeting(text: String): Boolean {
        val t = normalizeWakeLabel(text).lowercase()
        return t.isBlank() || t in listOf(
            "hello", "hey", "hi", "rhivii", "rhivi", "hey rhivii", "hi rhivii",
            "okay rhivii", "ok rhivii", "siri", "jarvis", "alexa", "ok", "okay", "suno", "batao",
        )
    }

    private fun launchAssistantOverlay() {
        try {
            val intent = Intent(context, VoiceAssistantActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            context.startActivity(intent)
            Log.i(TAG, "Launched VoiceAssistantActivity translucent overlay successfully")
        } catch (e: Exception) {
            Log.e(TAG, "Could not launch VoiceAssistantActivity directly", e)
        }
    }

    // ── Manual trigger (mic button or tapping floating pill) ──────────────────

    fun manualTrigger() {
        cooldownJob?.cancel()
        stopWakeWordLoop()
        destroyCommandRecognizer()
        if (!hasMicPermission()) {
            _uiState.update {
                it.copy(state = VoiceState.ERROR, error = "Microphone permission required.")
            }
            return
        }
        _uiState.update {
            it.copy(state = VoiceState.WAKE_WORD_DETECTED, transcript = "", error = null, response = null)
        }
        coroutineScope.launch(Dispatchers.Main) {
            delay(350)
            startCommandListening()
        }
    }

    // ── Command listening ─────────────────────────────────────────────────────

    private fun startCommandListening() {
        _uiState.update { it.copy(state = VoiceState.LISTENING_FOR_COMMAND, transcript = "") }

        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            handleError("Speech recognition not available on this device")
            return
        }

        commandRecognizer = SpeechRecognizer.createSpeechRecognizer(context).apply {
            setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {
                    Log.d(TAG, "Command recognizer ready")
                    startTimeout()
                }
                override fun onBeginningOfSpeech() { cancelTimeout() }
                override fun onRmsChanged(rmsdB: Float) {
                    val normalized = (rmsdB / 10f).coerceIn(0f, 1f)
                    _uiState.update { it.copy(waveformAmplitude = normalized) }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        _uiState.update { it.copy(transcript = partial) }
                    }
                }
                override fun onResults(results: Bundle?) {
                    val transcript = results
                        ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                        ?.firstOrNull() ?: ""
                    handleCommandResult(transcript)
                }
                override fun onError(error: Int) {
                    if (error == SpeechRecognizer.ERROR_NO_MATCH ||
                        error == SpeechRecognizer.ERROR_SPEECH_TIMEOUT
                    ) {
                        returnToIdle("Timeout")
                    } else {
                        handleError("Recognition error: $error")
                    }
                }
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() {}
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })

            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            }
            startListening(intent)
        }
    }

    // ── Command result ────────────────────────────────────────────────────────

    private fun handleCommandResult(transcript: String) {
        destroyCommandRecognizer()

        val cleaned = cleanWakeWord(transcript)
        val finalCommand = if (cleaned.isNotBlank()) cleaned else transcript.trim()

        if (finalCommand.isBlank()) {
            returnToIdle("Nothing heard")
            return
        }

        val preview = extractReminderPreview(finalCommand)
        _uiState.update {
            it.copy(
                state = VoiceState.COMMAND_RECOGNIZED,
                transcript = finalCommand,
                reminderPreview = preview,
            )
        }
    }

    fun confirmRecognizedCommand(commandText: String = _uiState.value.transcript) {
        val finalText = commandText.trim()
        if (finalText.isBlank()) {
            returnToIdle("Empty command")
            return
        }
        _uiState.update {
            it.copy(
                state = VoiceState.PROCESSING_COMMAND,
                transcript = finalText,
            )
        }
        commandProcessor(finalText)
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        cooldownJob?.cancel()
        persistWakeWordEnabled(enabled)
        if (enabled) {
            // Explicit user toggle clears any previous native crash-guard pause so they can retry.
            SherpaOnnxWakeWordEngine.resetCrashGuard(context)
        }
        _uiState.update {
            it.copy(
                isWakeWordEnabled = enabled,
                wakePhrase = settingsPrefs.getString(KEY_WAKE_WORD, "Hey RHIVII") ?: "Hey RHIVII",
                error = null,
            )
        }
        if (enabled) {
            if (!hasMicPermission()) {
                stopWakeWordLoop()
                stopNotificationService()
                _uiState.update {
                    it.copy(state = VoiceState.ERROR, error = "Microphone permission is required.")
                }
                return
            }
            if (currentListeningMode() == MODE_MANUAL) {
                // Keep prefs consistent if called directly while mode was manual
                stopWakeWordLoop()
                stopNotificationService()
                _uiState.update { it.copy(state = VoiceState.IDLE, transcript = "", error = null) }
                return
            }
            if (currentListeningMode() == MODE_ALWAYS_ON || isAppInForeground) {
                startNotificationService()
                if (_uiState.value.state == VoiceState.IDLE ||
                    _uiState.value.state == VoiceState.ERROR ||
                    _uiState.value.state == VoiceState.LISTENING_FOR_WAKE_WORD
                ) {
                    _uiState.update { it.copy(state = VoiceState.IDLE) }
                    startWakeWordLoop()
                }
            }
        } else {
            stopWakeWordLoop()
            stopNotificationService()
            RhiviiOverlayService.stop(context)
            _uiState.update { it.copy(state = VoiceState.IDLE, transcript = "", error = null) }
        }
    }

    private fun extractReminderPreview(command: String): ExtractedReminderPreview? {
        val lower = command.lowercase()
        if ("remind" !in lower && "alarm" !in lower && "schedule" !in lower && "wake" !in lower) {
            return null
        }
        val dateLabel = when {
            "tomorrow" in lower -> "Tomorrow"
            "next week" in lower -> "Next Week"
            else -> "Today"
        }
        val timeRegex = Regex("""(\d{1,2}(?::\d{2})?\s*(?:am|pm))""", RegexOption.IGNORE_CASE)
        val timeLabel = timeRegex.find(command)?.value?.uppercase() ?: "Scheduled"
        val title = command
            .replace(Regex("""(?i)\b(remind me to|remind me|set a reminder to|set reminder for|set an alarm for)\b"""), "")
            .replace(Regex("""(?i)\b(today|tomorrow|next week|at)\b"""), "")
            .replace(timeRegex, "")
            .trim()
            .replaceFirstChar { it.uppercase() }
            .ifBlank { command }
        return ExtractedReminderPreview(
            title = title,
            dateLabel = dateLabel,
            timeLabel = timeLabel,
        )
    }

    fun completeCommand(result: VoiceCommandResult) {
        _uiState.update { it.copy(state = VoiceState.SPEAKING_RESPONSE, response = result) }
        coroutineScope.launch(Dispatchers.Main) {
            delay(6000)
            if (_uiState.value.state == VoiceState.SPEAKING_RESPONSE) {
                returnToIdle("Fallback speaking timeout")
            }
        }
    }

    fun onTtsFinished() {
        if (_uiState.value.state == VoiceState.SPEAKING_RESPONSE) {
            coroutineScope.launch(Dispatchers.Main) {
                delay(1200)
                returnToIdle("TTS finished")
            }
        }
    }

    fun cancel() {
        destroyCommandRecognizer()
        returnToIdle("Cancelled")
    }

    // ── Error / idle helpers ──────────────────────────────────────────────────

    private fun handleError(message: String) {
        Log.e(TAG, "Error: $message")
        destroyCommandRecognizer()
        _uiState.update { it.copy(state = VoiceState.ERROR, error = message) }
        coroutineScope.launch(Dispatchers.Main) {
            delay(2500)
            if (_uiState.value.state == VoiceState.ERROR) {
                returnToIdle()
            }
        }
    }

    private fun returnToIdle(reason: String = "") {
        Log.d(TAG, "Returning to IDLE${if (reason.isNotBlank()) ": $reason" else ""}")
        destroyCommandRecognizer()
        _uiState.update {
            it.copy(
                state = VoiceState.IDLE,
                transcript = "",
                waveformAmplitude = 0f,
                error = null,
                response = null,
            )
        }
        cooldownJob?.cancel()
        cooldownJob = coroutineScope.launch(Dispatchers.Main) {
            delay(900) // mic release window before reopening offline Sherpa-ONNX loop
            if (shouldListenNow()) {
                startWakeWordLoop()
            }
        }
    }

    // ── Timeout (command mode) ────────────────────────────────────────────────

    private fun startTimeout() {
        timeoutJob?.cancel()
        timeoutJob = coroutineScope.launch {
            delay(7000)
            destroyCommandRecognizer()
            returnToIdle("Timeout")
        }
    }

    private fun cancelTimeout() { timeoutJob?.cancel() }

    // ── Cleanup helpers ───────────────────────────────────────────────────────

    private fun destroyCommandRecognizer() {
        try {
            commandRecognizer?.stopListening()
            commandRecognizer?.destroy()
        } catch (_: Exception) {}
        commandRecognizer = null
    }

    fun destroy() {
        stopWakeWordLoop()
        destroyCommandRecognizer()
        timeoutJob?.cancel()
        cooldownJob?.cancel()
        stopNotificationService()
        if (instance === this) {
            instance = null
        }
    }

    // ── Notification service (foreground mic declaration only) ────────────────

    private fun startNotificationService() {
        if (!hasMicPermission()) return
        // On Android 12+ / 14+, only call startForegroundService while the app is in foreground.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && !isAppInForeground) {
            Log.d(TAG, "Skipping WakeWordService FGS launch while app is not in foreground")
            return
        }
        // On Android 13+, skip FGS notification if POST_NOTIFICATIONS is denied to avoid OEM FGS crashes.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            Log.d(TAG, "Skipping WakeWordService FGS launch without POST_NOTIFICATIONS permission")
            return
        }
        val intent = Intent(context, WakeWordService::class.java)
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        } catch (e: Exception) {
            Log.e(TAG, "Could not start WakeWordService", e)
        }
    }

    private fun stopNotificationService() {
        try {
            context.stopService(Intent(context, WakeWordService::class.java))
        } catch (_: Exception) {}
    }
}
