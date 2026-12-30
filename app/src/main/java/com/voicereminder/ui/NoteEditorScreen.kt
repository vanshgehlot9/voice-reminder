package com.voicereminder.ui

import android.content.Intent
import android.media.MediaPlayer
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.FormatListBulleted
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.automirrored.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.rounded.FormatBold
import androidx.compose.material.icons.rounded.FormatClear
import androidx.compose.material.icons.rounded.FormatItalic
import androidx.compose.material.icons.rounded.FormatListNumbered
import androidx.compose.material.icons.rounded.FormatUnderlined
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.Title
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.data.ReminderEntity
import com.voicereminder.data.VoiceNoteAudioStore
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private data class EditorMeta(
    val isPinned: Boolean = false,
    val category: String = "My Notes",
    val tags: List<String> = emptyList(),
)

private fun parseEditorMeta(replyText: String?): EditorMeta {
    if (replyText.isNullOrBlank() || !replyText.startsWith("note|")) return EditorMeta()
    var pinned = false
    var cat = "My Notes"
    var tags = emptyList<String>()
    replyText.split("|").drop(1).forEach { part ->
        when {
            part.startsWith("pinned=") -> pinned = part.removePrefix("pinned=").toBooleanStrictOrNull() ?: false
            part.startsWith("cat=") -> cat = part.removePrefix("cat=").ifBlank { "My Notes" }
            part.startsWith("tags=") -> {
                tags = part.removePrefix("tags=")
                    .split(",")
                    .map { it.trim() }
                    .filter { it.isNotEmpty() }
            }
        }
    }
    return EditorMeta(isPinned = pinned, category = cat, tags = tags)
}

private fun formatEditorTimestamp(millis: Long): String {
    return SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(millis))
}

private fun countWords(text: String): Int {
    val clean = text.trim()
    if (clean.isEmpty()) return 0
    return clean.split(Regex("\\s+")).count { it.isNotBlank() }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    initialNote: ReminderEntity?,
    uiState: HomeUiState,
    availableCategories: List<String> = listOf("My Notes", "Ideas", "Study", "Work"),
    onBack: () -> Unit,
    onSaveNote: (
        id: String?,
        title: String,
        content: String,
        category: String,
        tags: String,
        isPinned: Boolean,
        isArchived: Boolean,
        createdAt: Long?,
    ) -> String,
    onDeleteNote: (ReminderEntity) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onDismissVoiceState: () -> Unit,
) {
    val context = LocalContext.current
    val initialMeta = remember(initialNote?.id) { parseEditorMeta(initialNote?.replyText) }

    var currentId by remember { mutableStateOf(initialNote?.id) }
    val createdAt = remember(initialNote?.id) { initialNote?.createdAt ?: System.currentTimeMillis() }
    var lastEditedAt by remember {
        mutableStateOf(initialNote?.scheduledAtIso?.toLongOrNull() ?: createdAt)
    }

    var title by remember { mutableStateOf(initialNote?.task ?: "") }
    var contentField by remember {
        val raw = initialNote?.transcript ?: ""
        mutableStateOf(TextFieldValue(text = raw, selection = TextRange(raw.length)))
    }
    var category by remember { mutableStateOf(initialMeta.category) }
    val tags = remember { mutableStateListOf<String>().apply { addAll(initialMeta.tags) } }
    var isPinned by remember { mutableStateOf(initialMeta.isPinned) }
    var isArchived by remember { mutableStateOf(initialNote?.isCompleted ?: false) }

    // Undo / Redo stacks
    val undoStack = remember { mutableStateListOf<TextFieldValue>() }
    val redoStack = remember { mutableStateListOf<TextFieldValue>() }

    var previewMode by remember { mutableStateOf(false) }
    var saveStatus by remember { mutableStateOf(if (initialNote != null) "Saved" else "Draft") }
    var titleError by remember { mutableStateOf<String?>(null) }

    var overflowExpanded by remember { mutableStateOf(false) }
    var showMoveCategoryDialog by remember { mutableStateOf(false) }
    var showAddTagDialog by remember { mutableStateOf(false) }
    var newTagInput by remember { mutableStateOf("") }
    var showLinkDialog by remember { mutableStateOf(false) }
    var linkLabelInput by remember { mutableStateOf("") }
    var linkUrlInput by remember { mutableStateOf("https://") }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var recognizedVoiceText by remember { mutableStateOf<String?>(null) }

    fun pushUndoSnapshot(prev: TextFieldValue) {
        if (undoStack.lastOrNull()?.text != prev.text) {
            undoStack.add(prev)
            if (undoStack.size > 40) undoStack.removeAt(0)
            redoStack.clear()
        }
    }

    fun updateContent(next: TextFieldValue) {
        if (next.text != contentField.text) {
            pushUndoSnapshot(contentField)
        }
        contentField = next
    }

    fun performSave(explicit: Boolean = false) {
        if (title.isBlank() && contentField.text.isBlank()) {
            if (explicit) titleError = "Enter a note title or content."
            return
        }
        runCatching {
            currentId = onSaveNote(
                currentId,
                title.trim().ifBlank { "Untitled Note" },
                contentField.text,
                category,
                tags.joinToString(", "),
                isPinned,
                isArchived,
                createdAt,
            )
            lastEditedAt = System.currentTimeMillis()
            saveStatus = "Saved"
        }.onFailure {
            saveStatus = "Save failed"
        }
    }

    // Periodic auto-save debounce
    LaunchedEffect(title, contentField.text, category, tags.toList(), isPinned, isArchived) {
        if (title.isBlank() && contentField.text.isBlank()) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(850L)
        performSave(explicit = false)
    }

    // Save on dispose / leaving editor
    DisposableEffect(Unit) {
        onDispose {
            if (title.isNotBlank() || contentField.text.isNotBlank()) {
                performSave(explicit = false)
            }
        }
    }

    // Voice recognition capture
    LaunchedEffect(uiState.recordingState) {
        val st = uiState.recordingState
        if (st is RecordingState.Success) {
            val spoken = st.response.transcript?.takeIf { it.isNotBlank() } ?: st.response.replyText
            if (spoken.isNotBlank()) {
                recognizedVoiceText = spoken
            }
            onDismissVoiceState()
        }
    }

    fun applyWrap(prefix: String, suffix: String) {
        val text = contentField.text
        val start = minOf(contentField.selection.start, contentField.selection.end)
        val end = maxOf(contentField.selection.start, contentField.selection.end)
        val updated = if (start != end) {
            val selected = text.substring(start, end)
            val newText = text.substring(0, start) + prefix + selected + suffix + text.substring(end)
            TextFieldValue(newText, TextRange(start + prefix.length + selected.length + suffix.length))
        } else {
            val placeholder = "text"
            val newText = text.substring(0, start) + prefix + placeholder + suffix + text.substring(end)
            TextFieldValue(newText, TextRange(start + prefix.length, start + prefix.length + placeholder.length))
        }
        updateContent(updated)
    }

    fun applyLinePrefix(prefix: String) {
        val text = contentField.text
        val cursor = contentField.selection.end.coerceIn(0, text.length)
        val insert = if (cursor == 0 || text[cursor - 1] == '\n') prefix else "\n$prefix"
        val newText = text.substring(0, cursor) + insert + text.substring(cursor)
        updateContent(TextFieldValue(newText, TextRange(cursor + insert.length)))
    }

    fun clearFormattingOnSelection() {
        val text = contentField.text
        val start = minOf(contentField.selection.start, contentField.selection.end)
        val end = maxOf(contentField.selection.start, contentField.selection.end)
        val target = if (start != end) text.substring(start, end) else text
        val cleaned = target
            .replace("**", "")
            .replace("__", "")
            .replace("*", "")
            .replace("## ", "")
        if (start != end) {
            val newText = text.substring(0, start) + cleaned + text.substring(end)
            updateContent(TextFieldValue(newText, TextRange(start + cleaned.length)))
        } else {
            updateContent(TextFieldValue(cleaned, TextRange(cleaned.length)))
        }
    }

    val shareNote: () -> Unit = {
        val shareText = buildString {
            append(title.ifBlank { "Untitled Note" })
            append("\n\n")
            append(contentField.text)
        }
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Untitled Note" })
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        context.startActivity(Intent.createChooser(intent, "Share Note"))
    }

    val isRecording = uiState.recordingState is RecordingState.Recording ||
        uiState.recordingState is RecordingState.Activating

    val wordCount = remember(contentField.text) { countWords(contentField.text) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(RhiviiColors.WarmIvory)
            .imePadding(),
    ) {
        // ── 1. Top Toolbar ──────────────────────────────────────────────────
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        performSave(explicit = false)
                        onBack()
                    },
                    modifier = Modifier.size(36.dp),
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = RhiviiColors.DeepCharcoal)
                }
                Image(
                    painter = painterResource(id = R.drawable.rhivii_symbol_transparent_charcoal_orange),
                    contentDescription = "RHIVII",
                    modifier = Modifier.size(22.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "RHIVII",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.sp,
                    color = RhiviiColors.DeepCharcoal,
                )
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { isPinned = !isPinned }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = if (isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                        contentDescription = "Pin",
                        tint = if (isPinned) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = { isArchived = !isArchived }, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Inventory2,
                        contentDescription = "Archive",
                        tint = if (isArchived) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal,
                        modifier = Modifier.size(19.dp),
                    )
                }
                IconButton(onClick = shareNote, modifier = Modifier.size(34.dp)) {
                    Icon(Icons.Outlined.Share, contentDescription = "Share", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(19.dp))
                }
                Box {
                    IconButton(onClick = { overflowExpanded = true }, modifier = Modifier.size(34.dp)) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = RhiviiColors.DeepCharcoal, modifier = Modifier.size(19.dp))
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false },
                        containerColor = RhiviiColors.SurfaceWhite,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Duplicate note") },
                            leadingIcon = { Icon(Icons.Outlined.ContentCopy, null, tint = RhiviiColors.PrimaryOrange) },
                            onClick = {
                                overflowExpanded = false
                                onSaveNote(
                                    null,
                                    "${title.ifBlank { "Untitled" }} (Copy)",
                                    contentField.text,
                                    category,
                                    tags.joinToString(", "),
                                    false,
                                    false,
                                    System.currentTimeMillis(),
                                )
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Move category") },
                            leadingIcon = { Icon(Icons.AutoMirrored.Outlined.DriveFileMove, null, tint = RhiviiColors.DeepCharcoal) },
                            onClick = {
                                overflowExpanded = false
                                showMoveCategoryDialog = true
                            },
                        )
                        DropdownMenuItem(
                            text = { Text("Export as text") },
                            leadingIcon = { Icon(Icons.Outlined.Share, null, tint = RhiviiColors.DeepCharcoal) },
                            onClick = {
                                overflowExpanded = false
                                shareNote()
                            },
                        )
                        if (initialNote != null || currentId != null) {
                            DropdownMenuItem(
                                text = { Text("Delete note", color = Color(0xFFD93025)) },
                                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null, tint = Color(0xFFD93025)) },
                                onClick = {
                                    overflowExpanded = false
                                    showDeleteConfirm = true
                                },
                            )
                        }
                    }
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = {
                        performSave(explicit = true)
                        if (titleError == null) onBack()
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Text("Save", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                }
            }
        }

        HorizontalDivider(color = RhiviiColors.BorderSubtle)

        // ── 2. Scrollable Writing Surface ───────────────────────────────────
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // Title field (auto-resizes for long titles)
            val noteIdForVoice = currentId ?: initialNote?.id
            var voiceAttachment by remember(noteIdForVoice) {
                mutableStateOf(noteIdForVoice?.let { VoiceNoteAudioStore.getForNote(context, it) })
            }
            voiceAttachment?.let { va ->
                var isPlayingAudio by remember { mutableStateOf(false) }
                var audioPlayer by remember { mutableStateOf<MediaPlayer?>(null) }
                var audioError by remember { mutableStateOf<String?>(null) }
                DisposableEffect(va.audioFilePath) {
                    onDispose {
                        runCatching { audioPlayer?.stop() }
                        audioPlayer?.release()
                        audioPlayer = null
                    }
                }
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFEAE6E1)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.GraphicEq, null, tint = Color(0xFFC96A2E), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text("Voice Recording (${va.durationSec}s)", fontWeight = FontWeight.SemiBold, fontSize = 13.5.sp, color = Color(0xFF302820))
                            }
                            TextButton(
                                onClick = {
                                    runCatching { audioPlayer?.stop() }
                                    audioPlayer?.release()
                                    audioPlayer = null
                                    isPlayingAudio = false
                                    noteIdForVoice?.let { VoiceNoteAudioStore.deleteAudioForNote(context, it) }
                                    voiceAttachment = null
                                },
                                contentPadding = PaddingValues(horizontal = 6.dp),
                            ) {
                                Text("Delete Audio", fontSize = 12.sp, color = Color(0xFFD93025))
                            }
                        }
                        if (audioError != null) {
                            Text(audioError!!, fontSize = 12.sp, color = Color(0xFFD93025))
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                onClick = {
                                    if (isPlayingAudio) {
                                        runCatching { audioPlayer?.pause() }
                                        isPlayingAudio = false
                                    } else {
                                        audioError = null
                                        runCatching {
                                            if (audioPlayer == null) {
                                                audioPlayer = MediaPlayer().apply {
                                                    setDataSource(context, Uri.fromFile(java.io.File(va.audioFilePath)))
                                                    prepare()
                                                    setOnCompletionListener { isPlayingAudio = false }
                                                }
                                            }
                                            audioPlayer?.start()
                                            isPlayingAudio = true
                                        }.onFailure {
                                            audioError = "Recording file is missing or cannot be played."
                                            isPlayingAudio = false
                                        }
                                    }
                                },
                                shape = CircleShape,
                                color = Color(0xFFC96A2E),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isPlayingAudio) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                                        contentDescription = if (isPlayingAudio) "Pause" else "Play",
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                            Canvas(modifier = Modifier.weight(1f).height(28.dp)) {
                                val bars = if (va.waveformSamples.isEmpty()) List(20) { 0.35f } else va.waveformSamples
                                val slotW = size.width / bars.size
                                val barW = (slotW * 0.55f).coerceAtLeast(2.dp.toPx())
                                bars.forEachIndexed { idx, amp ->
                                    val h = (size.height * amp).coerceAtLeast(4.dp.toPx())
                                    drawRoundRect(
                                        color = if (isPlayingAudio) Color(0xFFC96A2E) else Color(0xFFE9B17E),
                                        topLeft = Offset(idx * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                                        size = Size(barW, h),
                                        cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx()),
                                    )
                                }
                            }
                        }
                        val suggestedItems = remember(va.transcript) {
                            va.transcript.split(Regex("[.!?\\n]+"))
                                .map { it.trim() }
                                .filter { s ->
                                    s.length > 5 && listOf("need to", "must", "buy", "call", "finish", "prepare", "remind", "todo").any { kw ->
                                        s.contains(kw, ignoreCase = true)
                                    }
                                }
                                .take(3)
                        }
                        if (suggestedItems.isNotEmpty()) {
                            HorizontalDivider(color = Color(0xFFEAE6E1))
                            Text("AI Suggestions from Transcript", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFC96A2E))
                            suggestedItems.forEach { suggestion ->
                                Text("• $suggestion", fontSize = 12.5.sp, color = Color(0xFF786C63))
                            }
                        }
                    }
                }
            }
            val titleFontSize = if (title.length > 42) 21.sp else 26.sp
            Box(modifier = Modifier.fillMaxWidth()) {
                if (title.isEmpty()) {
                    Text(
                        text = "IR Midterm – Key Topics",
                        style = TextStyle(
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontSize = 26.sp,
                            fontWeight = FontWeight.Bold,
                            color = RhiviiColors.TextMuted,
                        ),
                    )
                }
                BasicTextField(
                    value = title,
                    onValueChange = {
                        if (it.length <= 120) {
                            title = it
                            titleError = null
                        }
                    },
                    textStyle = TextStyle(
                        fontFamily = RhiviiTypography.EditorialSerif,
                        fontSize = titleFontSize,
                        fontWeight = FontWeight.Bold,
                        color = RhiviiColors.DeepCharcoal,
                    ),
                    cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            titleError?.let { Text(it, color = Color(0xFFD93025), fontSize = 12.sp) }

            // Category & Tags row
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Surface(
                    onClick = { showMoveCategoryDialog = true },
                    shape = RoundedCornerShape(50),
                    color = RhiviiColors.PrimaryOrange,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(Icons.Outlined.FolderOpen, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Text(category, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }

                tags.forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = RhiviiColors.SecondaryCream,
                        border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            Text("#$tag", fontSize = 12.sp, color = RhiviiColors.DeepCharcoal, fontWeight = FontWeight.Medium)
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Remove tag",
                                tint = RhiviiColors.TextSecondary,
                                modifier = Modifier
                                    .size(14.dp)
                                    .clickable { tags.remove(tag) },
                            )
                        }
                    }
                }

                Surface(
                    onClick = { showAddTagDialog = true },
                    shape = RoundedCornerShape(50),
                    color = RhiviiColors.SurfaceWhite,
                    border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Icon(Icons.Filled.Add, null, tint = RhiviiColors.PrimaryOrange, modifier = Modifier.size(14.dp))
                        Text("Add Tag", fontSize = 12.sp, color = RhiviiColors.DeepCharcoal)
                    }
                }
            }

            // Voice recognition preview & insertion card
            AnimatedVisibility(visible = recognizedVoiceText != null) {
                recognizedVoiceText?.let { spoken ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = RhiviiColors.SecondaryCream,
                        border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                    ) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Text("Voice Dictation Ready", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = RhiviiColors.DeepCharcoal)
                            Text("\"$spoken\"", fontSize = 13.sp, color = RhiviiColors.TextSecondary)
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        val cursor = contentField.selection.end.coerceIn(0, contentField.text.length)
                                        val next = contentField.text.substring(0, cursor) + spoken + contentField.text.substring(cursor)
                                        updateContent(TextFieldValue(next, TextRange(cursor + spoken.length)))
                                        recognizedVoiceText = null
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                ) { Text("Insert at Cursor", color = Color.White, fontSize = 12.sp) }
                                TextButton(onClick = {
                                    val next = if (contentField.text.isBlank()) spoken else "${contentField.text}\n\n$spoken"
                                    updateContent(TextFieldValue(next, TextRange(next.length)))
                                    recognizedVoiceText = null
                                }) { Text("New Paragraph", color = RhiviiColors.PrimaryOrange, fontSize = 12.sp) }
                                TextButton(onClick = { recognizedVoiceText = null }) {
                                    Text("Dismiss", color = RhiviiColors.TextSecondary, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }

            // Rich-text Formatting Toolbar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = RhiviiColors.SurfaceWhite,
                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    ToolbarIconBtn(
                        icon = Icons.AutoMirrored.Rounded.Undo,
                        desc = "Undo",
                        enabled = undoStack.isNotEmpty(),
                        onClick = {
                            if (undoStack.isNotEmpty()) {
                                redoStack.add(contentField)
                                contentField = undoStack.removeAt(undoStack.lastIndex)
                            }
                        },
                    )
                    ToolbarIconBtn(
                        icon = Icons.AutoMirrored.Rounded.Redo,
                        desc = "Redo",
                        enabled = redoStack.isNotEmpty(),
                        onClick = {
                            if (redoStack.isNotEmpty()) {
                                undoStack.add(contentField)
                                contentField = redoStack.removeAt(redoStack.lastIndex)
                            }
                        },
                    )
                    ToolbarIconBtn(Icons.Rounded.Title, "Heading") { applyLinePrefix("## ") }
                    ToolbarIconBtn(Icons.Rounded.FormatBold, "Bold") { applyWrap("**", "**") }
                    ToolbarIconBtn(Icons.Rounded.FormatItalic, "Italic") { applyWrap("*", "*") }
                    ToolbarIconBtn(Icons.Rounded.FormatUnderlined, "Underline") { applyWrap("__", "__") }
                    ToolbarIconBtn(Icons.AutoMirrored.Rounded.FormatListBulleted, "Bullet List") { applyLinePrefix("• ") }
                    ToolbarIconBtn(Icons.Rounded.FormatListNumbered, "Numbered List") { applyLinePrefix("1. ") }
                    ToolbarIconBtn(Icons.Outlined.CheckBox, "Checklist") { applyLinePrefix("[ ] ") }
                    ToolbarIconBtn(Icons.Rounded.Link, "Insert Link") { showLinkDialog = true }
                    ToolbarIconBtn(Icons.Rounded.FormatClear, "Clear Formatting") { clearFormattingOnSelection() }
                    ToolbarIconBtn(
                        icon = if (isRecording) Icons.Filled.Stop else Icons.Outlined.Mic,
                        desc = "Dictate",
                        tint = if (isRecording) RhiviiColors.PrimaryOrange else RhiviiColors.DeepCharcoal,
                        onClick = { if (isRecording) onStopRecording() else onStartRecording() },
                    )
                    TextButton(
                        onClick = { previewMode = !previewMode },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    ) {
                        Text(
                            text = if (previewMode) "Edit" else "Preview",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = RhiviiColors.PrimaryOrange,
                        )
                    }
                }
            }

            // Editor Surface
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 320.dp),
                shape = RoundedCornerShape(18.dp),
                color = RhiviiColors.SurfaceWhite,
                border = BorderStroke(1.dp, RhiviiColors.BorderSubtle),
            ) {
                Box(modifier = Modifier.padding(16.dp)) {
                    if (previewMode) {
                        RichNotePreviewContent(
                            raw = contentField.text,
                            onToggleChecklistLine = { lineIndex, newChecked ->
                                val lines = contentField.text.lines().toMutableList()
                                if (lineIndex in lines.indices) {
                                    val line = lines[lineIndex]
                                    lines[lineIndex] = if (newChecked) {
                                        line.replaceFirst("[ ]", "[x]")
                                    } else {
                                        line.replaceFirst("[x]", "[ ]")
                                    }
                                    val updated = lines.joinToString("\n")
                                    updateContent(TextFieldValue(updated, TextRange(updated.length)))
                                }
                            },
                        )
                    } else {
                        if (contentField.text.isEmpty()) {
                            Text(
                                text = "Start writing, add headings with ##, or tap the mic to dictate...",
                                color = RhiviiColors.TextMuted,
                                fontSize = 15.sp,
                            )
                        }
                        BasicTextField(
                            value = contentField,
                            onValueChange = { updateContent(it) },
                            textStyle = TextStyle(
                                fontFamily = RhiviiTypography.UiSans,
                                fontSize = 15.sp,
                                lineHeight = 23.sp,
                                color = RhiviiColors.DeepCharcoal,
                            ),
                            cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                            modifier = Modifier
                                .fillMaxWidth()
                                .defaultMinSize(minHeight = 290.dp),
                        )
                    }
                }
            }
        }

        // ── 3. Bottom Metadata Bar ──────────────────────────────────────────
        HorizontalDivider(color = RhiviiColors.BorderSubtle)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(RhiviiColors.WarmIvory)
                .padding(horizontal = 20.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Edited ${formatEditorTimestamp(lastEditedAt)} • Created ${formatEditorTimestamp(createdAt)}",
                fontSize = 11.sp,
                color = RhiviiColors.TextSecondary,
            )
            Text(
                text = "$wordCount words • $saveStatus",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (saveStatus == "Save failed") Color(0xFFD93025) else RhiviiColors.PrimaryOrange,
            )
        }
    }

    if (showMoveCategoryDialog) {
        AlertDialog(
            onDismissRequest = { showMoveCategoryDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Select Category", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    availableCategories.forEach { cat ->
                        val active = category == cat
                        Surface(
                            onClick = {
                                category = cat
                                showMoveCategoryDialog = false
                            },
                            shape = RoundedCornerShape(12.dp),
                            color = if (active) RhiviiColors.SecondaryCream else RhiviiColors.WarmIvory,
                            border = BorderStroke(1.dp, if (active) RhiviiColors.PrimaryOrange else RhiviiColors.BorderSubtle),
                        ) {
                            Text(
                                text = cat,
                                modifier = Modifier.fillMaxWidth().padding(12.dp),
                                color = RhiviiColors.DeepCharcoal,
                                fontWeight = if (active) FontWeight.SemiBold else FontWeight.Normal,
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showMoveCategoryDialog = false }) { Text("Close", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showAddTagDialog) {
        AlertDialog(
            onDismissRequest = { showAddTagDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Add Tag", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = newTagInput,
                    onValueChange = { newTagInput = it },
                    singleLine = true,
                    placeholder = { Text("e.g. Midterm, Revision") },
                    colors = OutlinedTextFieldDefaults.colors(focusedBorderColor = RhiviiColors.PrimaryOrange),
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val clean = newTagInput.trim().replace(",", "").replace("|", "")
                        if (clean.isNotEmpty() && clean !in tags) {
                            tags.add(clean)
                        }
                        newTagInput = ""
                        showAddTagDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Add", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showAddTagDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showLinkDialog) {
        AlertDialog(
            onDismissRequest = { showLinkDialog = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Insert Link", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = linkLabelInput,
                        onValueChange = { linkLabelInput = it },
                        label = { Text("Label") },
                        singleLine = true,
                    )
                    OutlinedTextField(
                        value = linkUrlInput,
                        onValueChange = { linkUrlInput = it },
                        label = { Text("URL") },
                        singleLine = true,
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val label = linkLabelInput.trim().ifEmpty { linkUrlInput.trim() }
                        val url = linkUrlInput.trim()
                        if (url.isNotEmpty()) {
                            val md = "[$label]($url)"
                            val cursor = contentField.selection.end.coerceIn(0, contentField.text.length)
                            val next = contentField.text.substring(0, cursor) + md + contentField.text.substring(cursor)
                            updateContent(TextFieldValue(next, TextRange(cursor + md.length)))
                        }
                        linkLabelInput = ""
                        linkUrlInput = "https://"
                        showLinkDialog = false
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                ) { Text("Insert", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showLinkDialog = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }

    if (showDeleteConfirm && initialNote != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = RhiviiColors.SurfaceWhite,
            title = { Text("Delete Note?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.Bold) },
            text = { Text("This note will be permanently deleted.", color = RhiviiColors.TextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        showDeleteConfirm = false
                        onDeleteNote(initialNote)
                        onBack()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = RhiviiColors.TextSecondary) }
            },
        )
    }
}

@Composable
private fun ToolbarIconBtn(
    icon: ImageVector,
    desc: String,
    enabled: Boolean = true,
    tint: Color = RhiviiColors.DeepCharcoal,
    onClick: () -> Unit,
) {
    IconButton(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier.size(34.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = desc,
            tint = if (enabled) tint else RhiviiColors.TextMuted.copy(alpha = 0.4f),
            modifier = Modifier.size(18.dp),
        )
    }
}

@Composable
private fun RichNotePreviewContent(
    raw: String,
    onToggleChecklistLine: (Int, Boolean) -> Unit,
) {
    if (raw.isBlank()) {
        Text("Nothing written yet.", color = RhiviiColors.TextMuted, fontSize = 15.sp)
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        raw.lines().forEachIndexed { idx, line ->
            when {
                line.startsWith("## ") -> {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = RhiviiColors.SecondaryCream.copy(alpha = 0.5f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = line.removePrefix("## "),
                            fontFamily = RhiviiTypography.EditorialSerif,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = RhiviiColors.DeepCharcoal,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                line.startsWith("[ ] ") || line.startsWith("[x] ") -> {
                    val checked = line.startsWith("[x] ")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Checkbox(
                            checked = checked,
                            onCheckedChange = { onToggleChecklistLine(idx, it) },
                            colors = CheckboxDefaults.colors(checkedColor = RhiviiColors.PrimaryOrange),
                        )
                        Text(
                            text = line.drop(4),
                            fontSize = 14.5.sp,
                            color = if (checked) RhiviiColors.TextMuted else RhiviiColors.DeepCharcoal,
                            textDecoration = if (checked) TextDecoration.LineThrough else TextDecoration.None,
                        )
                    }
                }
                else -> {
                    Text(
                        text = buildFormattedLine(line),
                        fontSize = 15.sp,
                        lineHeight = 23.sp,
                        color = RhiviiColors.DeepCharcoal,
                    )
                }
            }
        }
    }
}

private fun buildFormattedLine(raw: String): AnnotatedString {
    return buildAnnotatedString {
        var i = 0
        while (i < raw.length) {
            when {
                raw.startsWith("**", i) -> {
                    val end = raw.indexOf("**", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontWeight = FontWeight.Bold))
                        append(raw.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append(raw[i]); i++
                    }
                }
                raw.startsWith("__", i) -> {
                    val end = raw.indexOf("__", i + 2)
                    if (end != -1) {
                        pushStyle(SpanStyle(textDecoration = TextDecoration.Underline))
                        append(raw.substring(i + 2, end))
                        pop()
                        i = end + 2
                    } else {
                        append(raw[i]); i++
                    }
                }
                raw[i] == '*' -> {
                    val end = raw.indexOf('*', i + 1)
                    if (end != -1) {
                        pushStyle(SpanStyle(fontStyle = FontStyle.Italic))
                        append(raw.substring(i + 1, end))
                        pop()
                        i = end + 1
                    } else {
                        append(raw[i]); i++
                    }
                }
                else -> {
                    append(raw[i]); i++
                }
            }
        }
    }
}
