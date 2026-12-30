package com.voicereminder.ui

import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.CameraAlt
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.IosShare
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Reply
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelfImprovement
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.TrackChanges
import androidx.compose.material.icons.outlined.UploadFile
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.voicereminder.ui.components.RhiviiCharacterSymbolIcon
import com.voicereminder.ui.components.RhiviiSearchEmptyState
import com.voicereminder.ui.components.RhiviiServerErrorState
import com.voicereminder.ui.theme.CompanionCharacter
import com.voicereminder.ui.theme.CompanionCharacterId
import com.voicereminder.ui.theme.DefaultCompanions
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.ChatMessage
import com.voicereminder.viewmodel.ConversationSummary
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.MessageSender
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val IncomingCreamBubble = Color(0xFFFFFFFF)
private val OutgoingPeachBubble = Color(0xFFFDF2EA)

private enum class QuickCaptureKind(val label: String, val icon: ImageVector) {
    TASK("Tasks", Icons.Outlined.CheckBox),
    NOTE("Notes", Icons.Outlined.Description),
    REMINDER("Reminders", Icons.Outlined.EventNote),
    PLAN("Plan", Icons.Outlined.TrackChanges),
}

private fun formatFileSize(bytes: Long?): String {
    if (bytes == null || bytes <= 0L) return "File"
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "${bytes / 1024L} KB"
        else -> String.format(Locale.getDefault(), "%.1f MB", bytes / (1024.0 * 1024.0))
    }
}

private fun formatChatTime(ms: Long): String {
    return SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ms))
}

private fun formatChatDateDivider(ms: Long): String {
    val cal = Calendar.getInstance().apply { timeInMillis = ms }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    return when {
        cal.get(Calendar.YEAR) == today.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == today.get(Calendar.DAY_OF_YEAR) -> "Today"
        cal.get(Calendar.YEAR) == yesterday.get(Calendar.YEAR) &&
            cal.get(Calendar.DAY_OF_YEAR) == yesterday.get(Calendar.DAY_OF_YEAR) -> "Yesterday"
        else -> SimpleDateFormat("d MMM yyyy", Locale.getDefault()).format(Date(ms))
    }
}

private fun isSameCalendarDay(aMs: Long, bMs: Long): Boolean {
    val a = Calendar.getInstance().apply { timeInMillis = aMs }
    val b = Calendar.getInstance().apply { timeInMillis = bMs }
    return a.get(Calendar.YEAR) == b.get(Calendar.YEAR) &&
        a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RhiviiChatScreen(
    companion: CompanionCharacter,
    uiState: HomeUiState,
    conversationSummaries: () -> List<ConversationSummary> = { emptyList() },
    onBack: () -> Unit,
    onSubmitText: (String, String?) -> Unit,
    onSendAttachment: (displayName: String, mimeType: String, sizeBytes: Long, uriString: String) -> Unit = { _, _, _, _ -> },
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit = {},
    onCancelRecording: () -> Unit = {},
    onDeleteMessage: (String) -> Unit = {},
    onEditMessage: (String, String) -> Unit = { _, _ -> },
    onReactMessage: (String, String) -> Unit = { _, _ -> },
    onRegenerateLast: () -> Unit = {},
    onSpeakMessage: (String) -> Unit = {},
    onClearConversation: (String) -> Unit = {},
    onRenameConversation: (String, String) -> Unit = { _, _ -> },
    onSwitchCompanion: (CompanionCharacter) -> Unit = {},
    onOpenCharacterProfile: (CompanionCharacter) -> Unit = {},
    onSaveReminderOrTask: (title: String, scheduledAtMillis: Long, isTask: Boolean) -> Unit = { _, _, _ -> },
    onSaveNote: (title: String, content: String) -> Unit = { _, _ -> },
    onOpenCharacters: () -> Unit,
    onOpenReminders: () -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var inputText by rememberSaveable { mutableStateOf("") }
    var menuExpanded by remember { mutableStateOf(false) }
    var searchVisible by rememberSaveable { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }
    var replyTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var editingTarget by remember { mutableStateOf<ChatMessage?>(null) }
    var showPlusSheet by remember { mutableStateOf(false) }
    var showHistoryDialog by remember { mutableStateOf(false) }
    var showSwitchSheet by remember { mutableStateOf(false) }
    var quickCaptureKind by remember { mutableStateOf<QuickCaptureKind?>(null) }
    var quickCaptureTitle by remember { mutableStateOf("") }
    var quickCaptureBody by remember { mutableStateOf("") }
    var showClearConfirm by remember { mutableStateOf(false) }
    var showRenameDialog by remember { mutableStateOf(false) }
    var showReportDialog by remember { mutableStateOf(false) }
    var showAttachNoteDialog by remember { mutableStateOf(false) }
    var visibleMessageLimit by rememberSaveable(companion.key) { mutableIntStateOf(40) }

    fun resolveAndSendUri(uri: Uri, fallbackMime: String) {
        var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "attachment"
        var sizeBytes = 0L
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                if (cursor.moveToFirst()) {
                    if (nameIdx >= 0) displayName = cursor.getString(nameIdx) ?: displayName
                    if (sizeIdx >= 0) sizeBytes = cursor.getLong(sizeIdx)
                }
            }
        }
        val mime = context.contentResolver.getType(uri) ?: fallbackMime
        onSendAttachment(displayName, mime, sizeBytes, uri.toString())
    }

    val imagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) resolveAndSendUri(uri, "image/*")
    }

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) resolveAndSendUri(uri, "application/octet-stream")
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        if (uri != null) resolveAndSendUri(uri, "audio/*")
    }

    val cameraPreviewLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.TakePicturePreview(),
    ) { bitmap ->
        if (bitmap != null) {
            onSendAttachment(
                "Camera_${SimpleDateFormat("HHmmss", Locale.getDefault()).format(Date())}.jpg",
                "image/jpeg",
                (bitmap.byteCount / 10).toLong(),
                "",
            )
        }
    }

    val displayedMessages = remember(uiState.messages, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) {
            uiState.messages
        } else {
            uiState.messages.filter {
                it.text.lowercase().contains(q) ||
                    (it.attachmentName?.lowercase()?.contains(q) == true)
            }
        }
    }

    LaunchedEffect(uiState.messages.size) {
        if (uiState.messages.isNotEmpty() && searchQuery.isEmpty()) {
            listState.animateScrollToItem(uiState.messages.lastIndex)
        }
    }

    val isRecordingActive = uiState.recordingState is RecordingState.Recording ||
        uiState.recordingState is RecordingState.Activating
    val isThinking = uiState.recordingState is RecordingState.Processing

    Scaffold(
        containerColor = Color.White,
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
        topBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .statusBarsPadding(),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(38.dp)) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RhiviiColors.DeepCharcoal,
                        )
                    }

                    Box(
                        modifier = Modifier.clickable { onOpenCharacterProfile(companion) },
                    ) {
                        RhiviiCharacterSymbolIcon(
                            characterId = companion.id,
                            backdropColor = companion.cardBackdrop,
                            modifier = Modifier.size(40.dp),
                        )
                    }

                    Spacer(Modifier.width(10.dp))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable { onOpenCharacterProfile(companion) },
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = companion.name,
                                color = RhiviiColors.TextPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            if (companion.id != CompanionCharacterId.CUSTOM) {
                                Spacer(Modifier.width(5.dp))
                                Icon(
                                    imageVector = Icons.Filled.Verified,
                                    contentDescription = "Verified companion",
                                    tint = RhiviiColors.PrimaryOrange,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            if (uiState.serverReachable != null) {
                                val statusColor = if (uiState.serverReachable == true) Color(0xFF2E9E5B) else Color(0xFFD93025)
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(statusColor),
                                )
                            }
                            val statusSuffix = when (uiState.serverReachable) {
                                true -> " · Online"
                                false -> " · Offline"
                                null -> ""
                            }
                            Text(
                                text = "Your AI Companion$statusSuffix",
                                color = Color(0xFF786C63),
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Surface(
                        onClick = onStartRecording,
                        shape = CircleShape,
                        color = RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.Call,
                                contentDescription = "Voice call",
                                tint = RhiviiColors.DeepCharcoal,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }

                    Spacer(Modifier.width(4.dp))

                    Box {
                        IconButton(onClick = { menuExpanded = true }, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = Icons.Filled.MoreVert,
                                contentDescription = "Chat options",
                                tint = RhiviiColors.DeepCharcoal,
                            )
                        }
                        DropdownMenu(
                            expanded = menuExpanded,
                            onDismissRequest = { menuExpanded = false },
                            containerColor = RhiviiColors.DashboardSurface,
                        ) {
                            DropdownMenuItem(
                                text = { Text("View companion details", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Person, null, tint = RhiviiColors.DashboardPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    onOpenCharacterProfile(companion)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Search conversation", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Search, null, tint = RhiviiColors.DashboardTextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    searchVisible = !searchVisible
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("View chat history", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.History, null, tint = RhiviiColors.DashboardPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showHistoryDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Rename conversation", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Edit, null, tint = RhiviiColors.DashboardTextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showRenameDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Switch companion", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.SwapHoriz, null, tint = RhiviiColors.DashboardTextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showSwitchSheet = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Export conversation", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.IosShare, null, tint = RhiviiColors.DashboardTextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    if (uiState.messages.isEmpty()) {
                                        coroutineScope.launch { snackbarHostState.showSnackbar("No messages to export") }
                                    } else {
                                        val transcript = buildString {
                                            appendLine("RHIVII Chat with ${companion.name}")
                                            appendLine()
                                            uiState.messages.forEach { m ->
                                                val who = if (m.sender == MessageSender.USER) "You" else companion.name
                                                appendLine("[$who · ${formatChatTime(m.timestampMs)}]")
                                                appendLine(m.text)
                                                appendLine()
                                            }
                                        }
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "RHIVII Chat with ${companion.name}")
                                            putExtra(Intent.EXTRA_TEXT, transcript)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Export Conversation"))
                                    }
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Report a problem", color = RhiviiColors.DashboardTextPrimary) },
                                leadingIcon = { Icon(Icons.Outlined.Flag, null, tint = RhiviiColors.DashboardTextPrimary) },
                                onClick = {
                                    menuExpanded = false
                                    showReportDialog = true
                                },
                            )
                            DropdownMenuItem(
                                text = { Text("Clear conversation", color = Color(0xFFD93025)) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025)) },
                                onClick = {
                                    menuExpanded = false
                                    showClearConfirm = true
                                },
                            )
                        }
                    }
                }

                AnimatedVisibility(visible = searchVisible) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                        shape = RoundedCornerShape(14.dp),
                        color = RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search messages...", color = RhiviiColors.TextMuted, fontSize = 13.sp)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 13.5.sp),
                                    cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            IconButton(
                                onClick = {
                                    searchQuery = ""
                                    searchVisible = false
                                },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(Icons.Filled.Close, contentDescription = "Close search", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                HorizontalDivider(color = RhiviiColors.BorderSubtle, thickness = 0.8.dp)
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .navigationBarsPadding()
                    .imePadding(),
            ) {
                HorizontalDivider(color = Color(0xFFEAE6E1), thickness = 0.8.dp)

                // Active Reply Preview Banner
                AnimatedVisibility(visible = replyTarget != null) {
                    replyTarget?.let { target ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 4.dp),
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.SecondaryCream,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (target.sender == MessageSender.USER) "Replying to you" else "Replying to ${companion.name}",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RhiviiColors.PrimaryOrange,
                                    )
                                    Text(
                                        text = target.text,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        fontSize = 12.5.sp,
                                        color = RhiviiColors.DeepCharcoal,
                                    )
                                }
                                IconButton(onClick = { replyTarget = null }, modifier = Modifier.size(24.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cancel reply", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // Voice Error Retry Banner
                if (uiState.recordingState is RecordingState.Error) {
                    RhiviiServerErrorState(
                        errorMessage = uiState.recordingState.message,
                        onRetry = onStartRecording,
                        compact = true,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                    )
                }

                // Voice Recording Bar OR Standard Composer
                if (isRecordingActive) {
                    VoiceRecordingComposerBar(
                        voiceRmsDb = uiState.voiceRmsDb,
                        startedAtMs = uiState.recordingStartedAtMs,
                        liveTranscript = uiState.liveTranscript,
                        onCancel = onCancelRecording,
                        onStopAndSend = onStopRecording,
                    )
                } else {
                    Surface(
                        color = RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        shadowElevation = 4.dp,
                        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Surface(
                                onClick = { showPlusSheet = true },
                                shape = CircleShape,
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Filled.Add, contentDescription = "More actions", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(20.dp))
                                }
                            }

                            Surface(
                                shape = RoundedCornerShape(22.dp),
                                color = RhiviiColors.WarmIvory,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                modifier = Modifier.weight(1f),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(modifier = Modifier.weight(1f)) {
                                        if (inputText.isEmpty()) {
                                            Text(
                                                text = "Message your companion...",
                                                color = Color(0xFF786C63),
                                                fontSize = 14.sp,
                                            )
                                        }
                                        BasicTextField(
                                            value = inputText,
                                            onValueChange = { inputText = it },
                                            maxLines = 4,
                                            textStyle = TextStyle(color = RhiviiColors.TextPrimary, fontSize = 14.sp),
                                            cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Send),
                                            keyboardActions = KeyboardActions(
                                                onSend = {
                                                    val trimmed = inputText.trim()
                                                    if (trimmed.isNotEmpty()) {
                                                        onSubmitText(trimmed, replyTarget?.text)
                                                        inputText = ""
                                                        replyTarget = null
                                                    }
                                                },
                                            ),
                                            modifier = Modifier.fillMaxWidth(),
                                        )
                                    }

                                    IconButton(
                                        onClick = { imagePicker.launch("image/*") },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.Image, contentDescription = "Gallery", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(
                                        onClick = { filePicker.launch(arrayOf("*/*")) },
                                        modifier = Modifier.size(28.dp),
                                    ) {
                                        Icon(Icons.Outlined.AttachFile, contentDescription = "Attach file", tint = RhiviiColors.TextSecondary, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }

                            Surface(
                                onClick = onStartRecording,
                                shape = CircleShape,
                                color = RhiviiColors.SecondaryCream,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                                modifier = Modifier.size(40.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Outlined.Mic, contentDescription = "Voice message", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(19.dp))
                                }
                            }

                            val canSend = inputText.trim().isNotEmpty()
                            AnimatedVisibility(visible = canSend) {
                                Surface(
                                    onClick = {
                                        onSubmitText(inputText.trim(), replyTarget?.text)
                                        inputText = ""
                                        replyTarget = null
                                    },
                                    shape = CircleShape,
                                    color = RhiviiColors.DashboardPrimary,
                                    modifier = Modifier.size(40.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Filled.Send,
                                            contentDescription = "Send",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (displayedMessages.isEmpty() && !isThinking) {
            // Empty Conversation State (no fake hardcoded conversation)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 24.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                RhiviiCharacterSymbolIcon(
                    characterId = companion.id,
                    backdropColor = companion.cardBackdrop,
                    modifier = Modifier.size(72.dp),
                )
                Spacer(Modifier.height(14.dp))
                Text(
                    text = if (searchQuery.isNotBlank()) "No matching messages" else "Start a conversation with ${companion.name}",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = if (searchQuery.isNotBlank()) {
                        "Try another keyword or clear your search."
                    } else {
                        companion.bio
                    },
                    fontSize = 13.5.sp,
                    color = RhiviiColors.TextSecondary,
                )
                if (searchQuery.isBlank()) {
                    Spacer(Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf("Plan my day", "Set a reminder").forEach { prompt ->
                            Surface(
                                onClick = { onSubmitText(prompt, null) },
                                shape = RoundedCornerShape(50),
                                color = RhiviiColors.SurfaceWhite,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Text(
                                    text = prompt,
                                    fontSize = 12.5.sp,
                                    color = RhiviiColors.DeepCharcoal,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                )
                            }
                        }
                    }
                }
            }
        } else {
            val totalCount = displayedMessages.size
            val pagedMessages = if (totalCount > visibleMessageLimit) {
                displayedMessages.takeLast(visibleMessageLimit)
            } else {
                displayedMessages
            }
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .padding(horizontal = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                contentPadding = PaddingValues(top = 12.dp, bottom = 16.dp),
            ) {
                if (totalCount > visibleMessageLimit) {
                    item(key = "load_earlier") {
                        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                            Surface(
                                onClick = { visibleMessageLimit += 40 },
                                shape = RoundedCornerShape(50),
                                color = RhiviiColors.DashboardSurface,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(
                                    text = "Load earlier messages (${totalCount - visibleMessageLimit})",
                                    fontFamily = RhiviiTypography.UiSans,
                                    color = RhiviiColors.DashboardPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }

                itemsIndexed(pagedMessages, key = { _, msg -> msg.id }) { index, msg ->
                    val showDateHeader = index == 0 ||
                        !isSameCalendarDay(pagedMessages[index - 1].timestampMs, msg.timestampMs)
                    if (showDateHeader) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = RhiviiColors.DashboardSurface,
                                border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                            ) {
                                Text(
                                    text = formatChatDateDivider(msg.timestampMs),
                                    fontFamily = RhiviiTypography.UiSans,
                                    color = RhiviiColors.DashboardTextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                    ChatMessageItem(
                        message = msg,
                        companion = companion,
                        onCopy = {
                            clipboard.setText(AnnotatedString(msg.text))
                            coroutineScope.launch { snackbarHostState.showSnackbar("Copied to clipboard") }
                        },
                        onReply = { replyTarget = msg },
                        onEdit = { editingTarget = msg },
                        onDelete = { onDeleteMessage(msg.id) },
                        onReact = { emoji -> onReactMessage(msg.id, emoji) },
                        onRegenerate = onRegenerateLast,
                        onSpeak = { onSpeakMessage(msg.text) },
                        onOpenAttachment = { uriStr, mime ->
                            if (uriStr.isNotBlank()) {
                                runCatching {
                                    val intent = Intent(Intent.ACTION_VIEW).apply {
                                        setDataAndType(Uri.parse(uriStr), mime ?: "*/*")
                                        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                                    }
                                    context.startActivity(intent)
                                }.onFailure {
                                    coroutineScope.launch { snackbarHostState.showSnackbar("Cannot open this file directly") }
                                }
                            }
                        },
                        onConfirmStructured = {
                            when (msg.structuredType) {
                                "reminder" -> onOpenReminders()
                                "task" -> onSaveReminderOrTask(msg.structuredTitle ?: msg.text.take(50), 0L, true)
                                "note" -> onSaveNote(msg.structuredTitle ?: "Chat Note", msg.text)
                            }
                            coroutineScope.launch { snackbarHostState.showSnackbar("Saved to RHIVII") }
                        },
                    )
                }

                if (isThinking) {
                    item {
                        AiThinkingIndicator(companion = companion)
                    }
                } else {
                    val lastAiMsg = pagedMessages.lastOrNull { it.sender == MessageSender.ASSISTANT && !it.isError }
                    if (lastAiMsg != null) {
                        item(key = "contextual_ai_actions") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState())
                                    .padding(start = 38.dp, top = 2.dp, bottom = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val latestText = lastAiMsg.text
                                val contextualActions = listOf(
                                    Triple("Create a Task", Icons.Outlined.CheckBox) {
                                        quickCaptureTitle = latestText.lineSequence().firstOrNull()?.take(60) ?: ""
                                        quickCaptureBody = latestText
                                        quickCaptureKind = QuickCaptureKind.TASK
                                    },
                                    Triple("Set a Reminder", Icons.Outlined.EventNote) {
                                        quickCaptureTitle = latestText.lineSequence().firstOrNull()?.take(60) ?: ""
                                        quickCaptureBody = latestText
                                        quickCaptureKind = QuickCaptureKind.REMINDER
                                    },
                                    Triple("Save as Note", Icons.Outlined.Description) {
                                        quickCaptureTitle = latestText.lineSequence().firstOrNull()?.take(60) ?: ""
                                        quickCaptureBody = latestText
                                        quickCaptureKind = QuickCaptureKind.NOTE
                                    },
                                    Triple("Plan My Day", Icons.Outlined.TrackChanges) {
                                        onSubmitText("Help me plan my day", null)
                                    },
                                )
                                contextualActions.forEach { (label, icon, action) ->
                                    Surface(
                                        onClick = action,
                                        shape = RoundedCornerShape(50),
                                        color = Color.White,
                                        border = BorderStroke(1.dp, Color(0xFFEAE6E1)),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        ) {
                                            Icon(icon, contentDescription = null, tint = Color(0xFFC96A2E), modifier = Modifier.size(14.dp))
                                            Text(
                                                text = label,
                                                fontFamily = RhiviiTypography.UiSans,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Medium,
                                                color = Color(0xFF302820),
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

    // Attachment Menu Sheet
    if (showPlusSheet) {
        ModalBottomSheet(
            onDismissRequest = { showPlusSheet = false },
            containerColor = RhiviiColors.DashboardBg,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(
                    text = "Share or Create with ${companion.name}",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DashboardTextPrimary,
                )
                val sheetItems = listOf(
                    Triple("Image", "Choose a photo from your device", Icons.Outlined.Image) to {
                        showPlusSheet = false
                        imagePicker.launch("image/*")
                    },
                    Triple("Document", "Share a PDF, doc, or text file", Icons.Outlined.UploadFile) to {
                        showPlusSheet = false
                        filePicker.launch(arrayOf("application/pdf", "text/*", "application/*"))
                    },
                    Triple("Voice Message", "Speak directly to ${companion.name}", Icons.Outlined.Mic) to {
                        showPlusSheet = false
                        onStartRecording()
                    },
                    Triple("Attach Note", "Share a note or quick thought in chat", Icons.Outlined.Description) to {
                        showPlusSheet = false
                        showAttachNoteDialog = true
                    },
                    Triple("Create Task", "Save a task from this conversation", Icons.Outlined.CheckBox) to {
                        showPlusSheet = false
                        val latestText = uiState.messages.lastOrNull { !it.isError }?.text ?: ""
                        quickCaptureTitle = latestText.lineSequence().firstOrNull()?.take(60) ?: ""
                        quickCaptureBody = latestText
                        quickCaptureKind = QuickCaptureKind.TASK
                    },
                    Triple("Create Reminder", "Schedule a reminder from this chat", Icons.Outlined.EventNote) to {
                        showPlusSheet = false
                        val latestText = uiState.messages.lastOrNull { !it.isError }?.text ?: ""
                        quickCaptureTitle = latestText.lineSequence().firstOrNull()?.take(60) ?: ""
                        quickCaptureBody = latestText
                        quickCaptureKind = QuickCaptureKind.REMINDER
                    },
                )
                sheetItems.forEach { (meta, action) ->
                    Surface(
                        onClick = action,
                        shape = RoundedCornerShape(14.dp),
                        color = RhiviiColors.DashboardSurface,
                        border = BorderStroke(1.dp, RhiviiColors.DashboardBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(RhiviiColors.DashboardPrimary.copy(alpha = 0.10f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = meta.third,
                                    contentDescription = null,
                                    tint = RhiviiColors.DashboardPrimary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = meta.first,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp,
                                    color = RhiviiColors.DashboardTextPrimary,
                                )
                                Text(
                                    text = meta.second,
                                    fontFamily = RhiviiTypography.UiSans,
                                    fontSize = 12.sp,
                                    color = RhiviiColors.DashboardTextSecondary,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
            }
        }
    }

    if (showRenameDialog) {
        var newTitle by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showRenameDialog = false },
            containerColor = Color.White,
            title = {
                Text(
                    text = "Rename Conversation",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF302820),
                )
            },
            text = {
                OutlinedTextField(
                    value = newTitle,
                    onValueChange = { newTitle = it },
                    label = { Text("Conversation title") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Color(0xFFC96A2E),
                        unfocusedBorderColor = Color(0xFFEAE6E1),
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = newTitle.isNotBlank(),
                    onClick = {
                        onRenameConversation(companion.key, newTitle.trim())
                        showRenameDialog = false
                        coroutineScope.launch { snackbarHostState.showSnackbar("Conversation renamed") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC96A2E)),
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRenameDialog = false }) {
                    Text("Cancel", color = Color(0xFF786C63))
                }
            },
        )
    }

    if (showClearConfirm) {
        AlertDialog(
            onDismissRequest = { showClearConfirm = false },
            containerColor = RhiviiColors.DashboardSurface,
            title = {
                Text(
                    text = "Clear Conversation?",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DashboardTextPrimary,
                )
            },
            text = {
                Text(
                    text = "This removes your message history with ${companion.name} from this device. This action cannot be undone.",
                    fontFamily = RhiviiTypography.UiSans,
                    color = RhiviiColors.DashboardTextSecondary,
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showClearConfirm = false
                        onClearConversation(companion.key)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) {
                    Text("Clear", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearConfirm = false }) {
                    Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
                }
            },
        )
    }

    if (showReportDialog) {
        var issueText by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showReportDialog = false },
            containerColor = RhiviiColors.DashboardSurface,
            title = {
                Text(
                    text = "Report a Problem",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DashboardTextPrimary,
                )
            },
            text = {
                OutlinedTextField(
                    value = issueText,
                    onValueChange = { issueText = it },
                    label = { Text("Describe what went wrong") },
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = RhiviiColors.DashboardPrimary,
                        unfocusedBorderColor = RhiviiColors.DashboardBorder,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )
            },
            confirmButton = {
                Button(
                    enabled = issueText.isNotBlank(),
                    onClick = {
                        showReportDialog = false
                        coroutineScope.launch { snackbarHostState.showSnackbar("Thank you. Report noted.") }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                ) {
                    Text("Submit", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showReportDialog = false }) {
                    Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
                }
            },
        )
    }

    if (showAttachNoteDialog) {
        var noteTitle by remember { mutableStateOf("") }
        var noteBody by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAttachNoteDialog = false },
            containerColor = RhiviiColors.DashboardSurface,
            title = {
                Text(
                    text = "Attach Note to Chat",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = RhiviiColors.DashboardTextPrimary,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = noteTitle,
                        onValueChange = { noteTitle = it },
                        label = { Text("Note title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RhiviiColors.DashboardPrimary,
                            unfocusedBorderColor = RhiviiColors.DashboardBorder,
                        ),
                    )
                    OutlinedTextField(
                        value = noteBody,
                        onValueChange = { noteBody = it },
                        label = { Text("Note content") },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = RhiviiColors.DashboardPrimary,
                            unfocusedBorderColor = RhiviiColors.DashboardBorder,
                        ),
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = noteBody.isNotBlank(),
                    onClick = {
                        val header = noteTitle.trim().ifEmpty { "Note" }
                        onSubmitText("[$header]\n${noteBody.trim()}", null)
                        showAttachNoteDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.DashboardPrimary),
                ) {
                    Text("Send Note", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { showAttachNoteDialog = false }) {
                    Text("Cancel", color = RhiviiColors.DashboardTextSecondary)
                }
            },
        )
    }

    // Edit Message Dialog
    editingTarget?.let { target ->
        var editedText by remember(target.id) { mutableStateOf(target.text) }
        AlertDialog(
            onDismissRequest = { editingTarget = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Edit Message", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = editedText,
                    onValueChange = { editedText = it },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditMessage(target.id, editedText)
                        editingTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTarget = null }) {
                    Text("Cancel", color = RhiviiColors.TextSecondary)
                }
            },
        )
    }

    // Quick Capture Confirmation Dialog (Tasks / Notes / Reminders / Plan)
    quickCaptureKind?.let { kind ->
        AlertDialog(
            onDismissRequest = { quickCaptureKind = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = {
                Text(
                    text = "Create ${kind.label.dropLast(if (kind == QuickCaptureKind.PLAN) 0 else 1)} from Chat",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = quickCaptureTitle,
                        onValueChange = { quickCaptureTitle = it },
                        label = { Text("Title") },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                    )
                    OutlinedTextField(
                        value = quickCaptureBody,
                        onValueChange = { quickCaptureBody = it },
                        label = { Text("Details") },
                        maxLines = 4,
                        colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val title = quickCaptureTitle.trim().ifEmpty { "From chat with ${companion.name}" }
                        val body = quickCaptureBody.trim()
                        when (kind) {
                            QuickCaptureKind.NOTE -> onSaveNote(title, body)
                            QuickCaptureKind.TASK -> onSaveReminderOrTask(title, System.currentTimeMillis() + 3600_000L, true)
                            QuickCaptureKind.REMINDER -> onSaveReminderOrTask(title, System.currentTimeMillis() + 3600_000L, false)
                            QuickCaptureKind.PLAN -> onSubmitText("Create a daily plan for: $title", null)
                        }
                        quickCaptureKind = null
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar("Saved to ${kind.label}", duration = SnackbarDuration.Short)
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) {
                    Text("Confirm", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { quickCaptureKind = null }) {
                    Text("Cancel", color = RhiviiColors.TextSecondary)
                }
            },
        )
    }

    // Character Switcher Sheet
    if (showSwitchSheet) {
        ModalBottomSheet(
            onDismissRequest = { showSwitchSheet = false },
            containerColor = RhiviiColors.WarmIvory,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "Switch Companion",
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = RhiviiColors.DeepCharcoal,
                )
                DefaultCompanions.forEach { item ->
                    val active = item.key == companion.key
                    Surface(
                        onClick = {
                            showSwitchSheet = false
                            onSwitchCompanion(item)
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = if (active) RhiviiColors.SecondaryCream else RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RhiviiCharacterSymbolIcon(
                                characterId = item.id,
                                backdropColor = item.cardBackdrop,
                                modifier = Modifier.size(42.dp),
                            )
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.name, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = RhiviiColors.DeepCharcoal)
                                Text(item.tagline.replace("\n", " "), fontSize = 12.sp, color = RhiviiColors.TextSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                            if (active) {
                                Text("Active", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = RhiviiColors.PrimaryOrange)
                            }
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }

    // Chat History Full-Screen Dialog
    if (showHistoryDialog) {
        ChatHistoryDialog(
            summaries = conversationSummaries(),
            onDismiss = { showHistoryDialog = false },
            onSelectConversation = { summary ->
                val target = DefaultCompanions.firstOrNull { it.key == summary.characterKey }
                if (target != null) {
                    onSwitchCompanion(target)
                }
                showHistoryDialog = false
            },
            onRenameConversation = onRenameConversation,
            onDeleteConversation = onClearConversation,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ChatMessageItem(
    message: ChatMessage,
    companion: CompanionCharacter,
    onCopy: () -> Unit,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onReact: (String) -> Unit,
    onRegenerate: () -> Unit,
    onSpeak: () -> Unit,
    onOpenAttachment: (String, String?) -> Unit,
    onConfirmStructured: () -> Unit,
) {
    val isUser = message.sender == MessageSender.USER
    var menuOpen by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start,
        verticalAlignment = Alignment.Bottom,
    ) {
        if (!isUser) {
            RhiviiCharacterSymbolIcon(
                characterId = companion.id,
                backdropColor = companion.cardBackdrop,
                modifier = Modifier.size(30.dp),
            )
            Spacer(Modifier.width(8.dp))
        }

        Box {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = if (isUser) 18.dp else 4.dp,
                    bottomEnd = if (isUser) 4.dp else 18.dp,
                ),
                color = when {
                    message.isError -> Color(0xFFFFEDE8)
                    isUser -> OutgoingPeachBubble
                    else -> IncomingCreamBubble
                },
                border = BorderStroke(
                    1.dp,
                    if (isUser) RhiviiColors.PrimaryOrange.copy(alpha = 0.25f) else RhiviiColors.BorderSubtle,
                ),
                shadowElevation = 1.dp,
                modifier = Modifier
                    .widthIn(max = 285.dp)
                    .combinedClickable(
                        onClick = {},
                        onLongClick = { menuOpen = true },
                    ),
            ) {
                Column(modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp)) {
                    if (!message.replyToText.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = RhiviiColors.WarmIvory,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                        ) {
                            Text(
                                text = message.replyToText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 11.5.sp,
                                color = RhiviiColors.TextSecondary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            )
                        }
                    }

                    if (!message.attachmentName.isNullOrBlank()) {
                        Surface(
                            onClick = { onOpenAttachment(message.attachmentUri.orEmpty(), message.attachmentMime) },
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 6.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    imageVector = if (message.attachmentMime?.startsWith("image") == true) {
                                        Icons.Outlined.Image
                                    } else {
                                        Icons.Outlined.Description
                                    },
                                    contentDescription = null,
                                    tint = RhiviiColors.PrimaryOrange,
                                    modifier = Modifier.size(20.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = message.attachmentName,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RhiviiColors.DeepCharcoal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = formatFileSize(message.attachmentSizeBytes),
                                        fontSize = 11.sp,
                                        color = RhiviiColors.TextSecondary,
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = message.text,
                        color = RhiviiColors.DeepCharcoal,
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    )

                    // Structured AI response card (Reminder / Task / Note)
                    if (!isUser && !message.structuredType.isNullOrBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = message.structuredTitle ?: message.structuredType.replaceFirstChar { it.uppercase() },
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RhiviiColors.DeepCharcoal,
                                    )
                                    if (!message.structuredDetail.isNullOrBlank()) {
                                        Text(
                                            text = message.structuredDetail,
                                            fontSize = 11.sp,
                                            color = RhiviiColors.TextSecondary,
                                        )
                                    }
                                }
                                TextButton(onClick = onConfirmStructured) {
                                    Text("Open", color = RhiviiColors.PrimaryOrange, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!message.reaction.isNullOrBlank()) {
                                Text(text = message.reaction, fontSize = 12.sp)
                            }
                            if (!isUser) {
                                if (message.isError) {
                                    Surface(
                                        onClick = onRegenerate,
                                        shape = RoundedCornerShape(8.dp),
                                        color = RhiviiColors.DashboardPrimary.copy(alpha = 0.12f),
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Refresh,
                                                contentDescription = "Retry",
                                                tint = RhiviiColors.DashboardPrimary,
                                                modifier = Modifier.size(13.dp),
                                            )
                                            Text(
                                                text = "Retry",
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = RhiviiColors.DashboardPrimary,
                                            )
                                        }
                                    }
                                } else {
                                    Icon(
                                        imageVector = Icons.Outlined.VolumeUp,
                                        contentDescription = "Speak aloud",
                                        tint = RhiviiColors.DashboardPrimary,
                                        modifier = Modifier
                                            .size(15.dp)
                                            .clickable(onClick = onSpeak),
                                    )
                                }
                            }
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            if (message.isEdited) {
                                Text("Edited", fontSize = 10.sp, color = RhiviiColors.TextMuted)
                            }
                            Text(
                                text = formatChatTime(message.timestampMs),
                                fontSize = 10.5.sp,
                                color = RhiviiColors.TextSecondary,
                            )
                            if (isUser) {
                                Icon(
                                    imageVector = Icons.Filled.DoneAll,
                                    contentDescription = "Sent",
                                    tint = RhiviiColors.PrimaryOrange,
                                    modifier = Modifier.size(13.dp),
                                )
                            }
                        }
                    }
                }
            }

            DropdownMenu(
                expanded = menuOpen,
                onDismissRequest = { menuOpen = false },
                containerColor = RhiviiColors.SurfaceWhite,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    listOf("👍", "❤️", "✨").forEach { emoji ->
                        Text(
                            text = emoji,
                            fontSize = 18.sp,
                            modifier = Modifier.clickable {
                                menuOpen = false
                                onReact(emoji)
                            },
                        )
                    }
                }
                DropdownMenuItem(
                    text = { Text("Copy") },
                    leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                    onClick = { menuOpen = false; onCopy() },
                )
                DropdownMenuItem(
                    text = { Text("Reply") },
                    leadingIcon = { Icon(Icons.Outlined.Reply, null) },
                    onClick = { menuOpen = false; onReply() },
                )
                if (isUser) {
                    DropdownMenuItem(
                        text = { Text("Edit") },
                        leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                        onClick = { menuOpen = false; onEdit() },
                    )
                } else {
                    DropdownMenuItem(
                        text = { Text("Regenerate") },
                        leadingIcon = { Icon(Icons.Outlined.Refresh, null) },
                        onClick = { menuOpen = false; onRegenerate() },
                    )
                }
                DropdownMenuItem(
                    text = { Text("Delete", color = Color(0xFFD93025)) },
                    leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025)) },
                    onClick = { menuOpen = false; onDelete() },
                )
            }
        }
    }
}

@Composable
private fun AiThinkingIndicator(companion: CompanionCharacter) {
    val transition = rememberInfiniteTransition(label = "typing")
    val alpha1 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550), RepeatMode.Reverse), label = "d1")
    val alpha2 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550, delayMillis = 150), RepeatMode.Reverse), label = "d2")
    val alpha3 by transition.animateFloat(0.25f, 1f, infiniteRepeatable(tween(550, delayMillis = 300), RepeatMode.Reverse), label = "d3")

    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RhiviiCharacterSymbolIcon(
            characterId = companion.id,
            backdropColor = companion.cardBackdrop,
            modifier = Modifier.size(28.dp),
        )
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = IncomingCreamBubble,
            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                listOf(alpha1, alpha2, alpha3).forEach { a ->
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(RhiviiColors.PrimaryOrange.copy(alpha = a)),
                    )
                }
                Spacer(Modifier.width(4.dp))
                Text(
                    text = "${companion.name} is thinking...",
                    fontSize = 12.sp,
                    color = RhiviiColors.TextSecondary,
                )
            }
        }
    }
}

@Composable
private fun VoiceRecordingComposerBar(
    voiceRmsDb: Float,
    startedAtMs: Long?,
    liveTranscript: String,
    onCancel: () -> Unit,
    onStopAndSend: () -> Unit,
) {
    var elapsedSec by remember { mutableLongStateOf(0L) }
    LaunchedEffect(startedAtMs) {
        val start = startedAtMs ?: System.currentTimeMillis()
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - start) / 1000L).coerceAtLeast(0L)
            delay(500L)
        }
    }
    val norm = ((voiceRmsDb + 2f) / 12f).coerceIn(0.15f, 1f)

    Surface(
        color = RhiviiColors.DeepCharcoal,
        shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            IconButton(onClick = onCancel, modifier = Modifier.size(36.dp)) {
                Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = Color.White)
            }

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = String.format(Locale.getDefault(), "%d:%02d", elapsedSec / 60, elapsedSec % 60),
                        color = RhiviiColors.PrimaryOrange,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    Spacer(Modifier.width(6.dp))
                    listOf(0.5f, 0.9f, 0.7f, 1f, 0.6f, 0.85f).forEach { factor ->
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height((8 + 18 * norm * factor).dp)
                                .clip(CircleShape)
                                .background(RhiviiColors.PrimaryOrange),
                        )
                    }
                }
                if (liveTranscript.isNotBlank()) {
                    Text(
                        text = liveTranscript,
                        color = RhiviiColors.SecondaryCream,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Surface(
                onClick = onStopAndSend,
                shape = CircleShape,
                color = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Filled.Stop, contentDescription = "Stop and send", tint = Color.White)
                }
            }
        }
    }
}

@Composable
private fun AttachmentOptionTile(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.height(78.dp),
        shape = RoundedCornerShape(16.dp),
        color = RhiviiColors.SurfaceWhite,
        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, contentDescription = label, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(22.dp))
            Spacer(Modifier.height(6.dp))
            Text(label, fontSize = 11.5.sp, color = RhiviiColors.DeepCharcoal, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun ChatHistoryDialog(
    summaries: List<ConversationSummary>,
    onDismiss: () -> Unit,
    onSelectConversation: (ConversationSummary) -> Unit,
    onRenameConversation: (String, String) -> Unit,
    onDeleteConversation: (String) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    var filterCharKey by remember { mutableStateOf<String?>(null) }
    var renameTarget by remember { mutableStateOf<ConversationSummary?>(null) }
    var localList by remember(summaries) { mutableStateOf(summaries) }

    val filtered = remember(localList, query, filterCharKey) {
        localList.filter { s ->
            val charName = DefaultCompanions.firstOrNull { it.key == s.characterKey }?.name ?: s.characterKey
            val matchesFilter = filterCharKey == null || s.characterKey == filterCharKey
            val q = query.trim().lowercase()
            val matchesSearch = q.isEmpty() ||
                charName.lowercase().contains(q) ||
                (s.title?.lowercase()?.contains(q) == true) ||
                s.lastMessage.lowercase().contains(q)
            matchesFilter && matchesSearch
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = RhiviiColors.WarmIvory,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DeepCharcoal)
                    }
                    Text(
                        text = "Chat History",
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = RhiviiColors.DeepCharcoal,
                    )
                }

                Surface(
                    shape = RoundedCornerShape(50),
                    color = RhiviiColors.SurfaceWhite,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.Search, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Box(modifier = Modifier.weight(1f)) {
                            if (query.isEmpty()) Text("Search conversations...", color = RhiviiColors.TextMuted, fontSize = 13.5.sp)
                            BasicTextField(
                                value = query,
                                onValueChange = { query = it },
                                singleLine = true,
                                textStyle = TextStyle(color = RhiviiColors.DeepCharcoal, fontSize = 14.sp),
                                cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = { filterCharKey = null },
                        shape = RoundedCornerShape(50),
                        color = if (filterCharKey == null) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Text(
                            text = "All",
                            fontSize = 12.sp,
                            color = if (filterCharKey == null) Color.White else RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        )
                    }
                    DefaultCompanions.forEach { c ->
                        val active = filterCharKey == c.key
                        Surface(
                            onClick = { filterCharKey = if (active) null else c.key },
                            shape = RoundedCornerShape(50),
                            color = if (active) RhiviiColors.PrimaryOrange else RhiviiColors.SurfaceWhite,
                            border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = c.name,
                                fontSize = 12.sp,
                                color = if (active) Color.White else RhiviiColors.DeepCharcoal,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("No saved conversations yet.", color = RhiviiColors.TextSecondary, fontSize = 14.sp)
                    }
                } else {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(filtered, key = { it.characterKey }) { summary ->
                            val companion = DefaultCompanions.firstOrNull { it.key == summary.characterKey }
                                ?: DefaultCompanions.first()
                            var menuOpen by remember { mutableStateOf(false) }

                            Surface(
                                onClick = { onSelectConversation(summary) },
                                shape = RoundedCornerShape(18.dp),
                                color = RhiviiColors.SurfaceWhite,
                                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    RhiviiCharacterSymbolIcon(
                                        characterId = companion.id,
                                        backdropColor = companion.cardBackdrop,
                                        modifier = Modifier.size(44.dp),
                                    )
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Text(
                                                text = summary.title ?: companion.name,
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.5.sp,
                                                color = RhiviiColors.DeepCharcoal,
                                            )
                                            Text(
                                                text = formatChatTime(summary.lastTimestampMs),
                                                fontSize = 11.sp,
                                                color = RhiviiColors.TextSecondary,
                                            )
                                        }
                                        Text(
                                            text = summary.lastMessage,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            fontSize = 12.5.sp,
                                            color = RhiviiColors.TextSecondary,
                                        )
                                    }
                                    Box {
                                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                                            Icon(Icons.Filled.MoreVert, null, tint = RhiviiColors.DeepCharcoal)
                                        }
                                        DropdownMenu(
                                            expanded = menuOpen,
                                            onDismissRequest = { menuOpen = false },
                                            containerColor = RhiviiColors.SurfaceWhite,
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Rename") },
                                                onClick = {
                                                    menuOpen = false
                                                    renameTarget = summary
                                                },
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Delete", color = Color(0xFFD93025)) },
                                                onClick = {
                                                    menuOpen = false
                                                    onDeleteConversation(summary.characterKey)
                                                    localList = localList.filterNot { it.characterKey == summary.characterKey }
                                                },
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

    renameTarget?.let { target ->
        var newName by remember(target.characterKey) { mutableStateOf(target.title ?: "") }
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Rename Conversation", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newName,
                    onValueChange = { newName = it },
                    singleLine = true,
                    placeholder = { Text("Conversation title") },
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        onRenameConversation(target.characterKey, newName)
                        localList = localList.map {
                            if (it.characterKey == target.characterKey) it.copy(title = newName.trim().ifEmpty { null }) else it
                        }
                        renameTarget = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) {
                    Text("Save", color = Color.White)
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel", color = RhiviiColors.TextSecondary)
                }
            },
        )
    }
}
