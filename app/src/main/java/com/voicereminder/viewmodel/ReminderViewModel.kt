package com.voicereminder.viewmodel

import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.voicereminder.alarm.AlarmScheduler
import com.voicereminder.data.ReminderDatabase
import com.voicereminder.data.ReminderEntity
import com.voicereminder.network.MobileCommandResponse
import com.voicereminder.network.MobileTextCommandRequest
import com.voicereminder.network.VoiceboxApiClient
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.OffsetDateTime
import java.util.*

private const val TAG = "VoiceboxVM"

// ============================================================
// UI State
// ============================================================

sealed class RecordingState {
    object Idle       : RecordingState()
    object Activating : RecordingState()
    object Recording  : RecordingState()
    object Processing : RecordingState()
    data class Success(val response: MobileCommandResponse) : RecordingState()
    data class Error(val message: String) : RecordingState()
}

enum class MessageSender { USER, ASSISTANT }

data class ChatMessage(
    val id       : String = UUID.randomUUID().toString(),
    val sender   : MessageSender,
    val text     : String,
    val isError  : Boolean = false,
    val characterKey: String = "ARIA",
    val timestampMs: Long = System.currentTimeMillis(),
    val attachmentName: String? = null,
    val attachmentMime: String? = null,
    val attachmentSizeBytes: Long? = null,
    val attachmentUri: String? = null,
    val replyToText: String? = null,
    val reaction: String? = null,
    val isEdited: Boolean = false,
    val structuredType: String? = null,
    val structuredTitle: String? = null,
    val structuredDetail: String? = null,
)

data class ConversationSummary(
    val characterKey: String,
    val title: String?,
    val lastMessage: String,
    val lastTimestampMs: Long,
    val messageCount: Int,
)

data class HomeUiState(
    val recordingState  : RecordingState   = RecordingState.Idle,
    val liveTranscript  : String           = "",
    val voiceRmsDb      : Float            = 0f,
    val recordingStartedAtMs: Long?        = null,
    val serverReachable : Boolean?         = null,
    val pendingCount    : Int              = 0,
    val messages        : List<ChatMessage> = emptyList(),
    val isAutoMode      : Boolean          = true  // Siri-like continuous mode
)

// ============================================================
// ViewModel — Siri/Gemini-style continuous voice assistant
// ============================================================

class ReminderViewModel(application: Application) : AndroidViewModel(application) {

    private val context : Context get() = getApplication()
    private val db      = ReminderDatabase.getInstance(context)
    private val dao     = db.reminderDao()
    private val api     get() = VoiceboxApiClient.get()  // always fresh after login

    private var tts             : TextToSpeech?    = null
    // Replaced with true Voice architecture
    private var voiceSessionManager: com.voicereminder.voice.VoiceSessionManager? = null

    // Stable StateFlow that Compose collects — NEVER replaced, only its VALUE changes.
    // This fixes the bug where Compose locked onto a dead dummy flow.
    private val _voiceUiState = MutableStateFlow(com.voicereminder.voice.VoiceUiState())
    val voiceUiState: StateFlow<com.voicereminder.voice.VoiceUiState> = _voiceUiState.asStateFlow()
    private var processingJob   : Job?              = null

    // Prevents double-submit race between onResults and stopRecordingAndProcess
    @Volatile private var finalResultReceived = false
    // Prevents auto-restart loop when user explicitly cancels
    @Volatile private var userCancelled       = false
    // Whether TTS finished speaking (we wait before auto-listening)
    @Volatile private var ttsSpeaking         = false

    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState: StateFlow<HomeUiState> = _uiState.asStateFlow()

    val pendingReminders: StateFlow<List<ReminderEntity>> =
        dao.observePending().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val allReminders: StateFlow<List<ReminderEntity>> =
        dao.observeAll().stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _activeCharacterKey = MutableStateFlow("ARIA")
    val activeCharacterKey: StateFlow<String> = _activeCharacterKey.asStateFlow()

    private val chatPrefs by lazy {
        context.getSharedPreferences("rhivii_chat_history", Context.MODE_PRIVATE)
    }

    init {
        initTts()
        checkServerHealth()
        observePendingCount()
        loadConversation(_activeCharacterKey.value)
        // VoiceSessionManager is started only after RECORD_AUDIO permission is granted.
        // Call onMicPermissionGranted() from the Activity once the permission dialog is accepted.
    }

    /** Call this from MainActivity once RECORD_AUDIO permission is confirmed. */
    fun onMicPermissionGranted() {
        if (voiceSessionManager != null) return // already started
        voiceSessionManager = com.voicereminder.voice.VoiceSessionManager(
            context = getApplication(),
            coroutineScope = viewModelScope,
            commandProcessor = { text -> submitVoiceCommand(text) }
        )
        // Pipe VoiceSessionManager states into both StateFlows so Compose and all screens see live updates
        viewModelScope.launch {
            voiceSessionManager!!.uiState.collect { state ->
                _voiceUiState.value = state
                _uiState.update { home ->
                    when (state.state) {
                        com.voicereminder.voice.VoiceState.IDLE,
                        com.voicereminder.voice.VoiceState.STARTING_WAKE_WORD,
                        com.voicereminder.voice.VoiceState.LISTENING_FOR_WAKE_WORD ->
                            home.copy(
                                recordingState = if (home.recordingState is RecordingState.Success || home.recordingState is RecordingState.Error) home.recordingState else RecordingState.Idle,
                                liveTranscript = "",
                                voiceRmsDb = 0f
                            )
                        com.voicereminder.voice.VoiceState.WAKE_WORD_DETECTED,
                        com.voicereminder.voice.VoiceState.ACTIVATING ->
                            home.copy(
                                recordingState = RecordingState.Activating,
                                liveTranscript = "",
                                voiceRmsDb = 0f
                            )
                        com.voicereminder.voice.VoiceState.LISTENING_FOR_COMMAND ->
                            home.copy(
                                recordingState = RecordingState.Recording,
                                liveTranscript = state.transcript,
                                voiceRmsDb = state.waveformAmplitude * 10f,
                                recordingStartedAtMs = home.recordingStartedAtMs ?: System.currentTimeMillis()
                            )
                        com.voicereminder.voice.VoiceState.COMMAND_RECOGNIZED ->
                            home.copy(
                                recordingState = RecordingState.Recording,
                                liveTranscript = state.transcript,
                            )
                        com.voicereminder.voice.VoiceState.PROCESSING_COMMAND ->
                            home.copy(
                                recordingState = RecordingState.Processing,
                                liveTranscript = state.transcript
                            )
                        com.voicereminder.voice.VoiceState.SPEAKING_RESPONSE ->
                            home
                        com.voicereminder.voice.VoiceState.ERROR ->
                            home.copy(
                                recordingState = RecordingState.Error(state.error ?: "Error")
                            )
                        else -> home
                    }
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // TTS — waits for init then auto-starts listening
    // ------------------------------------------------------------------

    private fun initTts() {
        tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                val result = tts?.setLanguage(Locale.US)
                if (result == TextToSpeech.LANG_MISSING_DATA || result == TextToSpeech.LANG_NOT_SUPPORTED) {
                    tts?.setLanguage(Locale.getDefault())
                }
                Log.d(TAG, "TTS initialized successfully")
            } else {
                Log.w(TAG, "TTS init failed")
            }
        }
    }

    /**
     * Speak [text] via TTS on the media stream
     */
    private fun speakThenListen(text: String, isFirstStart: Boolean = false) {
        if (tts == null) return
        ttsSpeaking = true
        val utteranceId = "vb_${System.currentTimeMillis()}"
        tts?.setOnUtteranceProgressListener(object : android.speech.tts.UtteranceProgressListener() {
            override fun onStart(id: String?) { ttsSpeaking = true }
            override fun onDone(id: String?) {
                ttsSpeaking = false
                viewModelScope.launch(Dispatchers.Main) {
                    voiceSessionManager?.onTtsFinished()
                }
            }
            override fun onError(id: String?) {
                ttsSpeaking = false
                viewModelScope.launch(Dispatchers.Main) {
                    voiceSessionManager?.onTtsFinished()
                }
            }
        })
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
        }
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, params, utteranceId)
    }

    
    fun startRecording() {
        voiceSessionManager?.manualTrigger()
    }

    fun stopRecordingAndProcess() {
        // VoiceSessionManager handles this via timeout or results
    }

    fun cancelRecording() {
        voiceSessionManager?.cancel()
    }

    fun confirmVoiceCommand(editedText: String) {
        voiceSessionManager?.confirmRecognizedCommand(editedText)
    }

    fun setWakeWordEnabled(enabled: Boolean) {
        voiceSessionManager?.setWakeWordEnabled(enabled)
    }

    fun dismissState() {
        voiceSessionManager?.cancel()
    }

    // ------------------------------------------------------------------
    // Network calls
    // ------------------------------------------------------------------

    fun submitManualText(text: String) {
        viewModelScope.launch(Dispatchers.Main) {
            _uiState.update { it.copy(recordingState = RecordingState.Processing) }
            submitVoiceCommand(text)
        }
    }

    fun submitVoiceCommand(transcript: String) {
        addUserMessage(transcript)
        processingJob?.cancel()
        processingJob = viewModelScope.launch(Dispatchers.IO) {
            try {
                val timezone = TimeZone.getDefault().id
                val response = api.processTextCommand(
                    MobileTextCommandRequest(buildConfiguredCommand(transcript), timezone, "1.7B")
                )

                if (!response.isSuccessful) {
                    val msg = when (response.code()) {
                        401  -> "Session expired. Please log in again."
                        404  -> "Backend endpoint not found. Is the server running?"
                        500  -> "Server error. The backend may be busy."
                        else -> "Server returned ${response.code()}."
                    }
                    addAssistantMessage(msg, isError = true)
                    voiceSessionManager?.completeCommand(com.voicereminder.voice.VoiceCommandResult(false, "error", msg))
                    _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                    withContext(Dispatchers.Main) {
                        speakThenListen("Sorry, $msg")
                    }
                    return@launch
                }

                val body = response.body()
                if (body == null) {
                    val msg = "I got an empty response. Please try again."
                    addAssistantMessage(msg, isError = true)
                    voiceSessionManager?.completeCommand(com.voicereminder.voice.VoiceCommandResult(false, "error", msg))
                    _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                    withContext(Dispatchers.Main) { speakThenListen(msg) }
                    return@launch
                }

                val reply = body.replyText.ifBlank { "Got it." }
                val sType = when {
                    body.intent == "create_reminder" -> "reminder"
                    body.intent == "create_task" -> "task"
                    body.intent == "create_note" -> "note"
                    else -> null
                }
                addAssistantMessage(
                    text = reply,
                    isError = false,
                    structuredType = sType,
                    structuredTitle = body.task,
                    structuredDetail = body.scheduledAt,
                )
                voiceSessionManager?.completeCommand(com.voicereminder.voice.VoiceCommandResult(true, body.intent ?: "", reply))
                _uiState.update { it.copy(recordingState = RecordingState.Success(body), liveTranscript = "") }

                if (body.success && body.intent == "create_reminder" && body.scheduledAt != null) {
                    saveAndScheduleReminder(body, timezone)
                }

                // Handle Device Actions (open_app, call, play_music, web_search)
                when (body.intent) {
                    "open_app" -> {
                        withContext(Dispatchers.Main) {
                            com.voicereminder.util.DeviceActionHandler.openApp(context, body.actionTarget ?: "google")
                        }
                    }
                    "call" -> {
                        withContext(Dispatchers.Main) {
                            com.voicereminder.util.DeviceActionHandler.makeCall(context, body.actionTarget ?: "")
                        }
                    }
                    "play_music" -> {
                        withContext(Dispatchers.Main) {
                            com.voicereminder.util.DeviceActionHandler.playMusic(context, body.actionTarget ?: "music")
                        }
                    }
                    "web_search" -> {
                        withContext(Dispatchers.Main) {
                            com.voicereminder.util.DeviceActionHandler.searchWeb(context, body.actionTarget ?: "")
                        }
                    }
                    "create_document", "create_note" -> {
                        val docTitle = body.documentTitle ?: body.task ?: "Note"
                        val docContent = body.documentContent ?: body.transcript ?: ""
                        // 1. Save in Room DB so it immediately appears in Notes & Documents
                        val noteEntity = ReminderEntity(
                            id = UUID.randomUUID().toString(),
                            task = docTitle,
                            scheduledAt = 0L,
                            scheduledAtIso = "",
                            timezone = timezone,
                            transcript = docContent,
                            replyText = reply,
                            isCompleted = false,
                            createdAt = System.currentTimeMillis()
                        )
                        dao.insert(noteEntity)

                        // 2. Generate PDF document automatically
                        try {
                            val pdfFile = com.voicereminder.util.PdfGenerator.generateDocumentPdf(context, docTitle, docContent)
                            Log.i(TAG, "Generated PDF document: ${pdfFile?.absolutePath}")
                        } catch (e: Exception) {
                            Log.e(TAG, "Failed to generate PDF: ${e.message}")
                        }
                    }
                }

                withContext(Dispatchers.Main) { speakThenListen(reply) }

            } catch (e: Exception) {
                Log.e(TAG, "submitVoiceCommand error: ${e.message}", e)
                val msg = when {
                    e.message?.contains("Unable to resolve host") == true ->
                        "I can't reach the server. Make sure your phone and laptop are on the same WiFi."
                    e.message?.contains("timeout", ignoreCase = true) == true ->
                        "The server took too long to respond. Try again."
                    else -> "Connection error. Please check the server."
                }
                addAssistantMessage(msg, isError = true)
                voiceSessionManager?.completeCommand(com.voicereminder.voice.VoiceCommandResult(false, "error", msg))
                _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                withContext(Dispatchers.Main) {
                    speakThenListen("Sorry, $msg")
                }
            }
        }
    }

    // ------------------------------------------------------------------
    // Health check
    // ------------------------------------------------------------------

    fun checkServerHealth() {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val res = api.healthCheck()
                _uiState.update { it.copy(serverReachable = res.isSuccessful) }
            } catch (e: Exception) {
                _uiState.update { it.copy(serverReachable = false) }
            }
        }
    }

    // ------------------------------------------------------------------
    // Helpers
    // ------------------------------------------------------------------

    private fun addUserMessage(
        text: String,
        attachmentName: String? = null,
        attachmentMime: String? = null,
        attachmentSizeBytes: Long? = null,
        attachmentUri: String? = null,
        replyToText: String? = null,
    ) {
        val key = _activeCharacterKey.value
        val msg = ChatMessage(
            sender = MessageSender.USER,
            text = text,
            characterKey = key,
            attachmentName = attachmentName,
            attachmentMime = attachmentMime,
            attachmentSizeBytes = attachmentSizeBytes,
            attachmentUri = attachmentUri,
            replyToText = replyToText,
        )
        _uiState.update { s ->
            val updated = s.messages + msg
            saveConversation(key, updated)
            s.copy(messages = updated)
        }
    }

    private fun addAssistantMessage(
        text: String,
        isError: Boolean = false,
        structuredType: String? = null,
        structuredTitle: String? = null,
        structuredDetail: String? = null,
    ) {
        val key = _activeCharacterKey.value
        val msg = ChatMessage(
            sender = MessageSender.ASSISTANT,
            text = text,
            isError = isError,
            characterKey = key,
            structuredType = structuredType,
            structuredTitle = structuredTitle,
            structuredDetail = structuredDetail,
        )
        _uiState.update { s ->
            val updated = s.messages + msg
            saveConversation(key, updated)
            s.copy(messages = updated)
        }
        val notifPrefs = context.getSharedPreferences("rhivii_notification_prefs", Context.MODE_PRIVATE)
        if (!isError && notifPrefs.getBoolean("master_enabled", true) && notifPrefs.getBoolean("chat_replies_enabled", true)) {
            com.voicereminder.notification.NotificationCentreStore.record(
                context,
                com.voicereminder.notification.RhiviiNotificationRecord(
                    id = "chat_${msg.id}",
                    type = com.voicereminder.notification.NotificationCategory.CHAT,
                    title = "New Chat Reply",
                    message = text.take(120),
                    createdAtMs = msg.timestampMs,
                    isRead = false,
                    relatedEntityType = "chat",
                    relatedEntityId = key,
                ),
            )
        }
    }

    fun setActiveCharacter(characterKey: String) {
        val prev = _activeCharacterKey.value
        if (prev != characterKey) {
            saveConversation(prev, _uiState.value.messages)
            _activeCharacterKey.value = characterKey
            loadConversation(characterKey)
        }
    }

    fun submitChatMessage(text: String, replyToText: String? = null) {
        val clean = text.trim()
        if (clean.isEmpty()) return
        if (replyToText.isNullOrBlank()) {
            submitManualText(clean)
        } else {
            viewModelScope.launch(Dispatchers.Main) {
                _uiState.update { it.copy(recordingState = RecordingState.Processing) }
                addUserMessage(clean, replyToText = replyToText)
                processingJob?.cancel()
                processingJob = viewModelScope.launch(Dispatchers.IO) {
                    try {
                        val timezone = TimeZone.getDefault().id
                        val response = api.processTextCommand(
                            MobileTextCommandRequest(buildConfiguredCommand("Replying to \"$replyToText\": $clean"), timezone, "1.7B")
                        )
                        val body = response.body()
                        if (response.isSuccessful && body != null) {
                            val reply = body.replyText.ifBlank { "Got it." }
                            addAssistantMessage(reply)
                            _uiState.update { it.copy(recordingState = RecordingState.Success(body), liveTranscript = "") }
                        } else {
                            addAssistantMessage("Could not process reply (${response.code()}).", isError = true)
                            _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                        }
                    } catch (e: Exception) {
                        addAssistantMessage("Connection error. Please check the server.", isError = true)
                        _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                    }
                }
            }
        }
    }

    fun sendAttachmentMessage(
        displayName: String,
        mimeType: String,
        sizeBytes: Long,
        uriString: String,
        caption: String = "",
    ) {
        val label = caption.ifBlank { "Shared file: $displayName" }
        addUserMessage(
            text = label,
            attachmentName = displayName,
            attachmentMime = mimeType,
            attachmentSizeBytes = sizeBytes,
            attachmentUri = uriString,
        )
        viewModelScope.launch(Dispatchers.IO) {
            _uiState.update { it.copy(recordingState = RecordingState.Processing) }
            try {
                val timezone = TimeZone.getDefault().id
                val response = api.processTextCommand(
                    MobileTextCommandRequest(
                        "The user attached a file named '$displayName' ($mimeType). $caption".trim(),
                        timezone,
                        "1.7B",
                    ),
                )
                val body = response.body()
                if (response.isSuccessful && body != null) {
                    addAssistantMessage(body.replyText.ifBlank { "Received $displayName." })
                    _uiState.update { it.copy(recordingState = RecordingState.Success(body), liveTranscript = "") }
                } else {
                    addAssistantMessage("Received $displayName. Let me know what you'd like to do with it.")
                    _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
                }
            } catch (_: Exception) {
                addAssistantMessage("Attached $displayName locally.")
                _uiState.update { it.copy(recordingState = RecordingState.Idle, liveTranscript = "") }
            }
        }
    }

    fun deleteMessage(messageId: String) {
        val key = _activeCharacterKey.value
        _uiState.update { s ->
            val updated = s.messages.filterNot { it.id == messageId }
            saveConversation(key, updated)
            s.copy(messages = updated)
        }
    }

    fun editUserMessage(messageId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        val key = _activeCharacterKey.value
        _uiState.update { s ->
            val updated = s.messages.map {
                if (it.id == messageId) it.copy(text = clean, isEdited = true) else it
            }
            saveConversation(key, updated)
            s.copy(messages = updated)
        }
    }

    fun toggleMessageReaction(messageId: String, emoji: String) {
        val key = _activeCharacterKey.value
        _uiState.update { s ->
            val updated = s.messages.map {
                if (it.id == messageId) {
                    it.copy(reaction = if (it.reaction == emoji) null else emoji)
                } else {
                    it
                }
            }
            saveConversation(key, updated)
            s.copy(messages = updated)
        }
    }

    fun regenerateLastResponse() {
        val lastUser = _uiState.value.messages.lastOrNull { it.sender == MessageSender.USER } ?: return
        submitManualText(lastUser.text)
    }

    fun clearConversation(characterKey: String = _activeCharacterKey.value) {
        chatPrefs.edit().remove("msgs_$characterKey").remove("title_$characterKey").apply()
        if (characterKey == _activeCharacterKey.value) {
            _uiState.update { it.copy(messages = emptyList()) }
        }
    }

    fun renameConversation(characterKey: String, newTitle: String) {
        chatPrefs.edit().putString("title_$characterKey", newTitle.trim()).apply()
    }

    fun getConversationSummaries(): List<ConversationSummary> {
        return chatPrefs.all.keys
            .filter { it.startsWith("msgs_") }
            .mapNotNull { prefKey ->
                val charKey = prefKey.removePrefix("msgs_")
                val msgs = readConversation(charKey)
                val last = msgs.lastOrNull() ?: return@mapNotNull null
                ConversationSummary(
                    characterKey = charKey,
                    title = chatPrefs.getString("title_$charKey", null)?.takeIf { it.isNotBlank() },
                    lastMessage = last.text,
                    lastTimestampMs = last.timestampMs,
                    messageCount = msgs.size,
                )
            }
            .sortedByDescending { it.lastTimestampMs }
    }

    fun getAllSearchableChatMessages(): List<Pair<String?, ChatMessage>> {
        return chatPrefs.all.keys
            .filter { it.startsWith("msgs_") }
            .flatMap { prefKey ->
                val charKey = prefKey.removePrefix("msgs_")
                val customTitle = chatPrefs.getString("title_$charKey", null)?.takeIf { it.isNotBlank() }
                readConversation(charKey).map { msg -> customTitle to msg }
            }
            .sortedByDescending { it.second.timestampMs }
    }

    fun speakMessage(text: String) {
        val engine = tts ?: return
        val params = Bundle().apply {
            putInt(TextToSpeech.Engine.KEY_PARAM_STREAM, android.media.AudioManager.STREAM_MUSIC)
        }
        engine.speak(text, TextToSpeech.QUEUE_FLUSH, params, "chat_tts_${System.currentTimeMillis()}")
    }

    fun stopSpeaking() {
        tts?.stop()
    }

    private fun loadConversation(characterKey: String) {
        val msgs = readConversation(characterKey)
        _uiState.update { it.copy(messages = msgs) }
    }

    private fun saveConversation(characterKey: String, messages: List<ChatMessage>) {
        val arr = org.json.JSONArray()
        messages.takeLast(100).forEach { m ->
            arr.put(
                org.json.JSONObject().apply {
                    put("id", m.id)
                    put("sender", m.sender.name)
                    put("text", m.text)
                    put("isError", m.isError)
                    put("characterKey", m.characterKey)
                    put("timestampMs", m.timestampMs)
                    if (m.attachmentName != null) put("attachmentName", m.attachmentName)
                    if (m.attachmentMime != null) put("attachmentMime", m.attachmentMime)
                    if (m.attachmentSizeBytes != null) put("attachmentSizeBytes", m.attachmentSizeBytes)
                    if (m.attachmentUri != null) put("attachmentUri", m.attachmentUri)
                    if (m.replyToText != null) put("replyToText", m.replyToText)
                    if (m.reaction != null) put("reaction", m.reaction)
                    put("isEdited", m.isEdited)
                    if (m.structuredType != null) put("structuredType", m.structuredType)
                    if (m.structuredTitle != null) put("structuredTitle", m.structuredTitle)
                    if (m.structuredDetail != null) put("structuredDetail", m.structuredDetail)
                },
            )
        }
        chatPrefs.edit().putString("msgs_$characterKey", arr.toString()).apply()
    }

    private fun readConversation(characterKey: String): List<ChatMessage> {
        val raw = chatPrefs.getString("msgs_$characterKey", null) ?: return emptyList()
        return runCatching {
            val arr = org.json.JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ChatMessage(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            sender = runCatching { MessageSender.valueOf(o.optString("sender", "USER")) }
                                .getOrDefault(MessageSender.USER),
                            text = o.optString("text", ""),
                            isError = o.optBoolean("isError", false),
                            characterKey = o.optString("characterKey", characterKey),
                            timestampMs = o.optLong("timestampMs", System.currentTimeMillis()),
                            attachmentName = o.optString("attachmentName", "").takeIf { it.isNotEmpty() },
                            attachmentMime = o.optString("attachmentMime", "").takeIf { it.isNotEmpty() },
                            attachmentSizeBytes = if (o.has("attachmentSizeBytes")) o.optLong("attachmentSizeBytes") else null,
                            attachmentUri = o.optString("attachmentUri", "").takeIf { it.isNotEmpty() },
                            replyToText = o.optString("replyToText", "").takeIf { it.isNotEmpty() },
                            reaction = o.optString("reaction", "").takeIf { it.isNotEmpty() },
                            isEdited = o.optBoolean("isEdited", false),
                            structuredType = o.optString("structuredType", "").takeIf { it.isNotEmpty() },
                            structuredTitle = o.optString("structuredTitle", "").takeIf { it.isNotEmpty() },
                            structuredDetail = o.optString("structuredDetail", "").takeIf { it.isNotEmpty() },
                        ),
                    )
                }
            }
        }.getOrDefault(emptyList())
    }

    private suspend fun saveAndScheduleReminder(body: MobileCommandResponse, timezone: String) {
        try {
            val millis = OffsetDateTime.parse(body.scheduledAt).toInstant().toEpochMilli()
            val id     = UUID.randomUUID().toString()
            val entity = ReminderEntity(
                id             = id,
                task           = body.task ?: "Reminder",
                scheduledAt    = millis,
                scheduledAtIso = body.scheduledAt ?: "",
                timezone       = timezone,
                transcript     = body.transcript ?: "",
                replyText      = body.replyText,
            )
            dao.insert(entity)
            AlarmScheduler.schedule(context, id, entity.task, millis)
            Log.i(TAG, "Saved reminder: '${entity.task}' at ${entity.scheduledAtIso}")
        } catch (e: Exception) {
            Log.e(TAG, "saveAndScheduleReminder: ${e.message}", e)
        }
    }

    fun deleteReminder(reminder: ReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancel(context, reminder.id)
            dao.deleteById(reminder.id)
        }
    }

    fun updateReminder(reminder: ReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(reminder)
            if (!reminder.isCompleted) {
                AlarmScheduler.schedule(context, reminder.id, reminder.task, reminder.scheduledAt)
            }
        }
    }

    fun markReminderCompleted(reminder: ReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancel(context, reminder.id)
            dao.update(reminder.copy(isCompleted = true))
        }
    }

    fun restoreReminder(reminder: ReminderEntity) {
        viewModelScope.launch(Dispatchers.IO) {
            val restored = reminder.copy(isCompleted = false)
            dao.update(restored)
            if (restored.scheduledAt > System.currentTimeMillis()) {
                AlarmScheduler.schedule(context, restored.id, restored.task, restored.scheduledAt)
            }
        }
    }

    fun createManualReminder(
        title: String,
        description: String,
        scheduledAtMillis: Long,
        repeatFrequency: String,
        notify: Boolean,
        priority: String,
    ) {
        val cleanTitle = title.trim()
        if (cleanTitle.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val tz = TimeZone.getDefault().id
            val id = UUID.randomUUID().toString()
            val iso = java.time.Instant.ofEpochMilli(scheduledAtMillis)
                .atZone(java.time.ZoneId.systemDefault())
                .toOffsetDateTime()
                .toString()
            val noteSuffix = buildString {
                if (description.isNotBlank()) append(description.trim())
                if (repeatFrequency != "Once") {
                    if (isNotEmpty()) append(" · ")
                    append("Repeat: $repeatFrequency")
                }
                if (priority != "Normal") {
                    if (isNotEmpty()) append(" · ")
                    append("Priority: $priority")
                }
            }
            val entity = ReminderEntity(
                id = id,
                task = cleanTitle,
                scheduledAt = scheduledAtMillis,
                scheduledAtIso = iso,
                timezone = tz,
                transcript = noteSuffix,
                replyText = "Reminder set for $cleanTitle",
            )
            dao.insert(entity)
            val notifPrefs = context.getSharedPreferences("rhivii_notification_prefs", Context.MODE_PRIVATE)
            val offsetMillis = notifPrefs.getInt("alert_offset_min", 0) * 60_000L
            val triggerMillis = (scheduledAtMillis - offsetMillis).coerceAtLeast(System.currentTimeMillis() + 5_000L)
            if (notify && scheduledAtMillis > System.currentTimeMillis()) {
                AlarmScheduler.schedule(context, id, cleanTitle, triggerMillis)
            }
            if (notifPrefs.getBoolean("master_enabled", true) && notifPrefs.getBoolean("reminders_enabled", true)) {
                val whenLabel = java.text.SimpleDateFormat("EEE, d MMM · h:mm a", Locale.getDefault())
                    .format(java.util.Date(scheduledAtMillis))
                com.voicereminder.notification.NotificationCentreStore.record(
                    context,
                    com.voicereminder.notification.RhiviiNotificationRecord(
                        id = "rem_$id",
                        type = com.voicereminder.notification.NotificationCategory.REMINDER,
                        title = "Reminder Scheduled",
                        message = "$cleanTitle · $whenLabel",
                        createdAtMs = System.currentTimeMillis(),
                        isRead = false,
                        relatedEntityType = "reminder",
                        relatedEntityId = id,
                    ),
                )
            }
        }
    }

    /** Create and schedule multiple reminders from an AI-suggested daily plan. */
    fun createQuickReminders(tasks: List<String>) {
        if (tasks.isEmpty()) return
        viewModelScope.launch(Dispatchers.IO) {
            val tz = TimeZone.getDefault().id
            val baseMillis = System.currentTimeMillis() + 30 * 60_000L
            tasks.forEachIndexed { idx, title ->
                val scheduledAt = baseMillis + idx * 30 * 60_000L
                val id = UUID.randomUUID().toString()
                val iso = java.time.Instant.ofEpochMilli(scheduledAt)
                    .atZone(java.time.ZoneId.systemDefault())
                    .toOffsetDateTime()
                    .toString()
                val entity = ReminderEntity(
                    id = id,
                    task = title,
                    scheduledAt = scheduledAt,
                    scheduledAtIso = iso,
                    timezone = tz,
                    transcript = title,
                    replyText = "Reminder set for $title",
                )
                dao.insert(entity)
                AlarmScheduler.schedule(context, id, entity.task, scheduledAt)
            }
        }
    }

    fun snoozeReminder(reminder: ReminderEntity, snoozeMinutes: Long = 10L) {
        viewModelScope.launch(Dispatchers.IO) {
            val newScheduledAt = System.currentTimeMillis() + snoozeMinutes * 60_000L
            AlarmScheduler.cancel(context, reminder.id)
            dao.update(
                reminder.copy(
                    scheduledAt = newScheduledAt,
                    scheduledAtIso = java.time.Instant.ofEpochMilli(newScheduledAt).atOffset(java.time.ZoneOffset.UTC).toString(),
                    isCompleted = false,
                )
            )
            AlarmScheduler.schedule(context, reminder.id, reminder.task, newScheduledAt)
        }
    }

    fun rescheduleReminder(reminder: ReminderEntity, scheduledAtMillis: Long = System.currentTimeMillis() + 60 * 60 * 1000L) {
        viewModelScope.launch(Dispatchers.IO) {
            AlarmScheduler.cancel(context, reminder.id)
            dao.update(
                reminder.copy(
                    scheduledAt = scheduledAtMillis,
                    scheduledAtIso = java.time.Instant.ofEpochMilli(scheduledAtMillis).atOffset(java.time.ZoneOffset.UTC).toString(),
                    isCompleted = false,
                )
            )
            AlarmScheduler.schedule(context, reminder.id, reminder.task, scheduledAtMillis)
        }
    }

    fun saveNote(
        id: String? = null,
        title: String,
        content: String,
        category: String = "My Notes",
        tags: String = "",
        isPinned: Boolean = false,
        isArchived: Boolean = false,
        createdAt: Long? = null,
    ): String {
        val noteId = id ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val safeTitle = title.trim().ifEmpty { "Untitled Note" }
        val meta = encodeNoteMeta(isPinned = isPinned, category = category, tags = tags)
        val entity = ReminderEntity(
            id = noteId,
            task = safeTitle,
            scheduledAt = 0L,
            scheduledAtIso = now.toString(),
            timezone = TimeZone.getDefault().id,
            transcript = content,
            replyText = meta,
            isCompleted = isArchived,
            createdAt = createdAt ?: now,
        )
        viewModelScope.launch(Dispatchers.IO) {
            dao.insert(entity)
        }
        val notifPrefs = context.getSharedPreferences("rhivii_notification_prefs", Context.MODE_PRIVATE)
        if (notifPrefs.getBoolean("master_enabled", true) && notifPrefs.getBoolean("notes_enabled", true)) {
            com.voicereminder.notification.NotificationCentreStore.record(
                context,
                com.voicereminder.notification.RhiviiNotificationRecord(
                    id = "note_${noteId}_${now / 60_000L}",
                    type = com.voicereminder.notification.NotificationCategory.NOTE,
                    title = "Note Updated",
                    message = "$safeTitle was saved and synced.",
                    createdAtMs = now,
                    isRead = false,
                    relatedEntityType = "note",
                    relatedEntityId = noteId,
                ),
            )
        }
        return noteId
    }

    fun toggleNotePin(note: ReminderEntity, currentPinned: Boolean, category: String, tags: String) {
        val now = System.currentTimeMillis()
        val meta = encodeNoteMeta(isPinned = !currentPinned, category = category, tags = tags)
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(
                note.copy(
                    replyText = meta,
                    scheduledAtIso = now.toString(),
                )
            )
        }
    }

    fun toggleNoteArchive(note: ReminderEntity) {
        val now = System.currentTimeMillis()
        viewModelScope.launch(Dispatchers.IO) {
            dao.update(
                note.copy(
                    isCompleted = !note.isCompleted,
                    scheduledAtIso = now.toString(),
                )
            )
        }
    }

    private fun encodeNoteMeta(isPinned: Boolean, category: String, tags: String): String {
        val safeCat = category.replace("|", " ").trim().ifEmpty { "My Notes" }
        val safeTags = tags.replace("|", " ").trim()
        return "note|pinned=$isPinned|cat=$safeCat|tags=$safeTags"
    }

    private fun buildConfiguredCommand(rawCommand: String): String {
        val aiPrefs = context.getSharedPreferences("rhivii_ai_behaviour", Context.MODE_PRIVATE)
        if (aiPrefs.getBoolean("incognito_chat", false)) return rawCommand
        val rememberPrefs = aiPrefs.getBoolean("remember_preferences", true)
        val useHistory = aiPrefs.getBoolean("use_chat_history", true)
        val custom = aiPrefs.getString("custom_instructions", "")?.trim().orEmpty()
        if (!rememberPrefs && !useHistory && custom.isEmpty()) return rawCommand

        val parts = mutableListOf<String>()
        if (rememberPrefs) {
            val style = aiPrefs.getString("response_style", "Balanced") ?: "Balanced"
            val tones = aiPrefs.getString("personality_tones", "")?.trim().orEmpty()
            val interests = aiPrefs.getString("interests", "")?.trim().orEmpty()
            parts.add("Style: $style")
            if (tones.isNotEmpty()) parts.add("Tone: $tones")
            if (interests.isNotEmpty()) parts.add("Focus: $interests")

            val memRaw = context.getSharedPreferences("rhivii_saved_memories", Context.MODE_PRIVATE)
                .getString("items", null)
            if (!memRaw.isNullOrBlank()) {
                val memSnippets = runCatching {
                    val arr = org.json.JSONArray(memRaw)
                    (0 until minOf(arr.length(), 4)).mapNotNull { idx ->
                        val o = arr.getJSONObject(idx)
                        val t = o.optString("title", "")
                        val d = o.optString("description", "")
                        if (t.isNotBlank() && d.isNotBlank()) "$t: ${d.take(60)}" else null
                    }
                }.getOrDefault(emptyList())
                if (memSnippets.isNotEmpty()) parts.add("User memories: ${memSnippets.joinToString("; ")}")
            }
        }
        if (custom.isNotEmpty()) {
            parts.add("Instructions: $custom")
        }
        if (useHistory) {
            val recent = _uiState.value.messages
                .dropLast(1)
                .takeLast(2)
                .joinToString(" | ") { "${it.sender.name}: ${it.text.take(80)}" }
            if (recent.isNotEmpty()) parts.add("Recent context: $recent")
        }
        return if (parts.isEmpty()) rawCommand else "[${parts.joinToString("; ")}] $rawCommand"
    }

    private fun observePendingCount() {
        viewModelScope.launch {
            dao.observePending().collect { list ->
                _uiState.update { it.copy(pendingCount = list.size) }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        processingJob?.cancel()
        tts?.stop()
        tts?.shutdown()
        voiceSessionManager?.destroy()
    }
}
