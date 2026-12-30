package com.voicereminder.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaRecorder
import android.os.Build
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.data.ReminderEntity
import com.voicereminder.data.VoiceNoteAttachment
import com.voicereminder.data.VoiceNoteAudioStore
import com.voicereminder.ui.components.EmptyStateView
import com.voicereminder.ui.theme.RhiviiTypography
import com.voicereminder.viewmodel.HomeUiState
import com.voicereminder.viewmodel.RecordingState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private val NotesPaperBg = Color(0xFFFFFFFF)
private val NotesCardWhite = Color(0xFFFFFFFF)
private val NotesPrimaryOrange = Color(0xFFC96A2E)
private val NotesSecondaryOrange = Color(0xFFE9B17E)
private val NotesTextPrimary = Color(0xFF302820)
private val NotesTextSecondary = Color(0xFF786C63)
private val NotesBorder = Color(0xFFEAE6E1)

private val NoteDashboardCategories = listOf("All", "Study", "Work", "Personal")

private data class NoteMetaParsed(
    val isPinned: Boolean = false,
    val category: String = "Personal",
    val tags: String = "",
)

private data class ParsedNoteItem(
    val entity: ReminderEntity,
    val meta: NoteMetaParsed,
    val updatedAt: Long,
    val hasVoiceAudio: Boolean,
)

private fun parseNoteMetadata(replyText: String?): NoteMetaParsed {
    if (replyText.isNullOrBlank() || !replyText.startsWith("note|")) return NoteMetaParsed()
    var isPinned = false
    var category = "Personal"
    var tags = ""
    replyText.split("|").drop(1).forEach { part ->
        when {
            part.startsWith("pinned=") -> isPinned = part.removePrefix("pinned=").toBooleanStrictOrNull() ?: false
            part.startsWith("cat=") -> category = part.removePrefix("cat=").ifBlank { "Personal" }
            part.startsWith("tags=") -> tags = part.removePrefix("tags=")
        }
    }
    return NoteMetaParsed(isPinned = isPinned, category = category, tags = tags)
}

private fun formatNoteTime(millis: Long): String {
    val nowCal = Calendar.getInstance()
    val targetCal = Calendar.getInstance().apply { timeInMillis = millis }
    val tf = SimpleDateFormat("h:mm a", Locale.getDefault())
    val sameYear = nowCal.get(Calendar.YEAR) == targetCal.get(Calendar.YEAR)
    val dayDiff = nowCal.get(Calendar.DAY_OF_YEAR) - targetCal.get(Calendar.DAY_OF_YEAR)
    return when {
        sameYear && dayDiff == 0 -> "Today, ${tf.format(Date(millis))}"
        sameYear && dayDiff == 1 -> "Yesterday, ${tf.format(Date(millis))}"
        else -> SimpleDateFormat("d MMM, h:mm a", Locale.getDefault()).format(Date(millis))
    }
}

private fun stripNoteMarkers(raw: String): String =
    raw.replace("**", "").replace("__", "").replace("*", "").replace("\n", " ").trim()

@Composable
fun NotesScreen(
    notes: List<ReminderEntity>,
    uiState: HomeUiState,
    onBack: () -> Unit,
    onOpenNoteEditor: ((ReminderEntity?) -> Unit)? = null,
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
    onTogglePin: (ReminderEntity, Boolean, String, String) -> Unit,
    onToggleArchive: (ReminderEntity) -> Unit,
    onDelete: (ReminderEntity) -> Unit,
    onStartRecording: () -> Unit,
    onStopRecording: () -> Unit,
    onCancelRecording: () -> Unit,
    onDismissState: () -> Unit,
    onSubmitText: (String) -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedCategory by rememberSaveable { mutableStateOf("All") }
    var showVoiceRecorder by remember { mutableStateOf(false) }
    var deleteConfirmNote by remember { mutableStateOf<ReminderEntity?>(null) }
    var voiceVersion by remember { mutableIntStateOf(0) }

    LaunchedEffect(uiState.recordingState) {
        if (uiState.recordingState is RecordingState.Success) {
            snackbarHostState.showSnackbar("Voice note processed", duration = SnackbarDuration.Short)
            onDismissState()
        } else if (uiState.recordingState is RecordingState.Error) {
            snackbarHostState.showSnackbar((uiState.recordingState as RecordingState.Error).message, duration = SnackbarDuration.Short)
            onDismissState()
        }
    }

    val parsedNotes = remember(notes, voiceVersion) {
        notes.filter { it.scheduledAt == 0L && !it.isCompleted }.map { entity ->
            val updatedAt = entity.scheduledAtIso.toLongOrNull() ?: entity.createdAt
            ParsedNoteItem(
                entity = entity,
                meta = parseNoteMetadata(entity.replyText),
                updatedAt = updatedAt,
                hasVoiceAudio = VoiceNoteAudioStore.getForNote(context, entity.id) != null,
            )
        }.sortedByDescending { it.updatedAt }
    }

    val filtered = remember(parsedNotes, searchQuery, selectedCategory) {
        val q = searchQuery.trim()
        parsedNotes.filter { item ->
            val catMatch = selectedCategory == "All" ||
                item.meta.category.equals(selectedCategory, ignoreCase = true)
            val qMatch = q.isEmpty() ||
                item.entity.task.contains(q, ignoreCase = true) ||
                item.entity.transcript.contains(q, ignoreCase = true) ||
                item.meta.tags.contains(q, ignoreCase = true)
            catMatch && qMatch
        }
    }

    val pinnedNotes = remember(filtered) { filtered.filter { it.meta.isPinned } }
    val recentNotes = remember(filtered) { filtered.filterNot { it.meta.isPinned } }

    Scaffold(
        containerColor = NotesPaperBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            Row(
                modifier = Modifier.navigationBarsPadding(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FloatingActionButton(
                    onClick = { showVoiceRecorder = true },
                    shape = CircleShape,
                    containerColor = NotesCardWhite,
                    contentColor = NotesPrimaryOrange,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 3.dp),
                    modifier = Modifier.size(50.dp),
                ) {
                    Icon(Icons.Outlined.Mic, contentDescription = "Record Voice Note", modifier = Modifier.size(24.dp))
                }
                FloatingActionButton(
                    onClick = { onOpenNoteEditor?.invoke(null) },
                    shape = CircleShape,
                    containerColor = NotesPrimaryOrange,
                    contentColor = Color.White,
                    elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 4.dp),
                    modifier = Modifier.size(54.dp),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add Note", modifier = Modifier.size(24.dp))
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(NotesPaperBg),
        ) {
            // Subtle paper texture
            Canvas(modifier = Modifier.fillMaxSize()) {
                val step = 28.dp.toPx()
                var y = 0f
                while (y < size.height) {
                    var x = ((y.toInt() % 2) * (step * 0.5f))
                    while (x < size.width) {
                        drawCircle(
                            color = NotesTextPrimary.copy(alpha = 0.016f),
                            radius = 0.8.dp.toPx(),
                            center = Offset(x, y),
                        )
                        x += step
                    }
                    y += step
                }
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // ── Header ──────────────────────────────────────────────────────
                item(key = "header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Surface(
                            onClick = onBack,
                            shape = CircleShape,
                            color = NotesCardWhite,
                            border = BorderStroke(1.dp, NotesBorder),
                            modifier = Modifier.size(40.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = NotesTextPrimary, modifier = Modifier.size(22.dp))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "My Notes",
                                fontFamily = RhiviiTypography.EditorialSerif,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 25.sp,
                                color = NotesTextPrimary,
                            )
                        }
                    }
                }

                // ── Search with Integrated Mic ──────────────────────────────────
                item(key = "search") {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = NotesCardWhite,
                        border = BorderStroke(1.dp, NotesBorder),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Icon(Icons.Outlined.Search, contentDescription = null, tint = NotesTextSecondary, modifier = Modifier.size(22.dp))
                            Spacer(Modifier.width(10.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (searchQuery.isEmpty()) {
                                    Text("Search notes or transcripts...", fontSize = 14.sp, color = NotesTextSecondary)
                                }
                                BasicTextField(
                                    value = searchQuery,
                                    onValueChange = { searchQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 14.sp, color = NotesTextPrimary),
                                    cursorBrush = SolidColor(NotesPrimaryOrange),
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Filled.Close, contentDescription = "Clear search", tint = NotesTextSecondary, modifier = Modifier.size(18.dp))
                                }
                            }
                            IconButton(onClick = { showVoiceRecorder = true }, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.Outlined.Mic, contentDescription = "Voice note", tint = NotesPrimaryOrange, modifier = Modifier.size(22.dp))
                            }
                        }
                    }
                }

                // ── Prominent Voice Note Shortcut ───────────────────────────────
                item(key = "voice_shortcut") {
                    Surface(
                        onClick = { showVoiceRecorder = true },
                        shape = RoundedCornerShape(16.dp),
                        color = NotesCardWhite,
                        border = BorderStroke(1.dp, NotesPrimaryOrange.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(NotesPrimaryOrange.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(Icons.Outlined.Mic, contentDescription = null, tint = NotesPrimaryOrange, modifier = Modifier.size(24.dp))
                            }
                            Spacer(Modifier.width(14.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Record Voice Note",
                                    fontFamily = RhiviiTypography.EditorialSerif,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 17.sp,
                                    color = NotesTextPrimary,
                                )
                                Text(
                                    text = "Speak naturally — save audio and live transcript.",
                                    fontSize = 12.5.sp,
                                    color = NotesTextSecondary,
                                )
                            }
                            Icon(Icons.Outlined.GraphicEq, contentDescription = null, tint = NotesPrimaryOrange, modifier = Modifier.size(24.dp))
                        }
                    }
                }

                // ── Categories: All, Study, Work, Personal ──────────────────────
                item(key = "categories") {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        NoteDashboardCategories.forEach { cat ->
                            val active = selectedCategory == cat
                            Surface(
                                onClick = { selectedCategory = cat },
                                shape = RoundedCornerShape(12.dp),
                                color = if (active) NotesPrimaryOrange else NotesCardWhite,
                                border = BorderStroke(1.dp, if (active) NotesPrimaryOrange else NotesBorder),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Folder,
                                        contentDescription = null,
                                        tint = if (active) Color.White else NotesTextPrimary,
                                        modifier = Modifier.size(16.dp),
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = cat,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (active) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (active) Color.White else NotesTextPrimary,
                                    )
                                }
                            }
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateView(
                            icon = Icons.Outlined.Description,
                            title = if (searchQuery.isNotBlank()) "No matching notes" else "No notes yet",
                            description = "Tap Record Voice Note to speak a thought or + to write a note.",
                            primaryActionLabel = "Record Voice Note",
                            onPrimaryAction = { showVoiceRecorder = true },
                            compact = true,
                        )
                    }
                } else {
                    if (pinnedNotes.isNotEmpty()) {
                        item(key = "pinned_header") {
                            Text("Pinned Notes (${pinnedNotes.size})", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = NotesTextPrimary)
                        }
                        items(pinnedNotes, key = { "pin_${it.entity.id}" }) { item ->
                            VoiceFirstNoteCard(
                                item = item,
                                onOpen = { onOpenNoteEditor?.invoke(item.entity) },
                                onTogglePin = { onTogglePin(item.entity, false, item.meta.category, item.meta.tags) },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, item.entity.task)
                                        putExtra(Intent.EXTRA_TEXT, "${item.entity.task}\n\n${stripNoteMarkers(item.entity.transcript)}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Note"))
                                },
                                onDelete = { deleteConfirmNote = item.entity },
                            )
                        }
                    }

                    if (recentNotes.isNotEmpty()) {
                        item(key = "recent_header") {
                            Text("Recent Notes (${recentNotes.size})", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold, fontSize = 17.sp, color = NotesTextPrimary)
                        }
                        items(recentNotes, key = { "rec_${it.entity.id}" }) { item ->
                            VoiceFirstNoteCard(
                                item = item,
                                onOpen = { onOpenNoteEditor?.invoke(item.entity) },
                                onTogglePin = { onTogglePin(item.entity, true, item.meta.category, item.meta.tags) },
                                onShare = {
                                    val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_SUBJECT, item.entity.task)
                                        putExtra(Intent.EXTRA_TEXT, "${item.entity.task}\n\n${stripNoteMarkers(item.entity.transcript)}")
                                    }
                                    context.startActivity(Intent.createChooser(shareIntent, "Share Note"))
                                },
                                onDelete = { deleteConfirmNote = item.entity },
                            )
                        }
                    }
                }
            }
        }
    }

    // ── Voice Note Recording Interface ──────────────────────────────────────────
    if (showVoiceRecorder) {
        VoiceNoteRecorderDialog(
            onDismiss = { showVoiceRecorder = false },
            onSaveVoiceNote = { title, transcript, audioPath, durationSec, waveform ->
                val noteId = onSaveNote(
                    null,
                    title,
                    transcript,
                    if (selectedCategory == "All") "Personal" else selectedCategory,
                    "voice",
                    false,
                    false,
                    System.currentTimeMillis(),
                )
                if (audioPath != null) {
                    VoiceNoteAudioStore.saveForNote(
                        context,
                        VoiceNoteAttachment(
                            noteId = noteId,
                            audioFilePath = audioPath,
                            durationSec = durationSec,
                            waveformSamples = waveform,
                            transcript = transcript,
                        ),
                    )
                    voiceVersion++
                }
                showVoiceRecorder = false
                coroutineScope.launch { snackbarHostState.showSnackbar("Voice note saved") }
            },
        )
    }

    // ── Delete Confirmation ─────────────────────────────────────────────────────
    deleteConfirmNote?.let { target ->
        AlertDialog(
            onDismissRequest = { deleteConfirmNote = null },
            containerColor = NotesCardWhite,
            title = { Text("Delete Note?", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold) },
            text = { Text("Delete \"${target.task}\" and any attached audio recording?", color = NotesTextSecondary) },
            confirmButton = {
                Button(
                    onClick = {
                        VoiceNoteAudioStore.deleteAudioForNote(context, target.id)
                        onDelete(target)
                        deleteConfirmNote = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD93025)),
                ) { Text("Delete", color = Color.White) }
            },
            dismissButton = { TextButton(onClick = { deleteConfirmNote = null }) { Text("Cancel") } },
        )
    }
}

@Composable
private fun VoiceFirstNoteCard(
    item: ParsedNoteItem,
    onOpen: () -> Unit,
    onTogglePin: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuOpen by remember { mutableStateOf(false) }

    Surface(
        onClick = onOpen,
        shape = RoundedCornerShape(16.dp),
        color = NotesCardWhite,
        border = BorderStroke(1.dp, NotesBorder),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Icon(
                imageVector = if (item.hasVoiceAudio) Icons.Outlined.GraphicEq else Icons.Outlined.Description,
                contentDescription = null,
                tint = NotesPrimaryOrange,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = item.entity.task,
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 16.sp,
                    color = NotesTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val preview = stripNoteMarkers(item.entity.transcript)
                if (preview.isNotBlank()) {
                    Text(
                        text = preview,
                        fontSize = 13.sp,
                        color = NotesTextSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = "${item.meta.category} · ${formatNoteTime(item.updatedAt)}" +
                        if (item.hasVoiceAudio) " · Voice Audio" else "",
                    fontSize = 11.5.sp,
                    color = NotesTextSecondary,
                )
            }
            Box {
                IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "Note actions", tint = NotesTextSecondary, modifier = Modifier.size(18.dp))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }, containerColor = NotesCardWhite) {
                    DropdownMenuItem(
                        text = { Text(if (item.meta.isPinned) "Unpin" else "Pin") },
                        leadingIcon = { Icon(if (item.meta.isPinned) Icons.Filled.PushPin else Icons.Outlined.PushPin, null, tint = NotesPrimaryOrange) },
                        onClick = {
                            menuOpen = false
                            onTogglePin()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Share") },
                        leadingIcon = { Icon(Icons.Outlined.Share, null) },
                        onClick = {
                            menuOpen = false
                            onShare()
                        },
                    )
                    DropdownMenuItem(
                        text = { Text("Delete", color = Color(0xFFD93025)) },
                        leadingIcon = { Icon(Icons.Outlined.Delete, null, tint = Color(0xFFD93025)) },
                        onClick = {
                            menuOpen = false
                            onDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun VoiceNoteRecorderDialog(
    onDismiss: () -> Unit,
    onSaveVoiceNote: (title: String, transcript: String, audioPath: String?, durationSec: Int, waveform: List<Float>) -> Unit,
) {
    val context = LocalContext.current
    var recordingStatus by remember { mutableStateOf("Ready") } // Ready | Recording | Paused | Stopped
    var transcriptionStatus by remember { mutableStateOf("Tap Mic to begin") }
    var elapsedSeconds by remember { mutableIntStateOf(0) }
    var title by remember { mutableStateOf("") }
    var transcript by remember { mutableStateOf("") }
    var waveformSamples by remember { mutableStateOf<List<Float>>(emptyList()) }
    var audioFilePath by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            errorMsg = "Microphone permission denied. You can still type your note or enable mic access in Settings."
        }
    }

    fun cleanup() {
        runCatching { recorder?.stop() }
        recorder?.release()
        recorder = null
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
    }

    DisposableEffect(Unit) {
        onDispose { cleanup() }
    }

    // Live amplitude + duration polling while Recording
    LaunchedEffect(recordingStatus) {
        while (recordingStatus == "Recording") {
            delay(200L)
            val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            val normalized = (amp / 18000f).coerceIn(0.08f, 1f)
            waveformSamples = (waveformSamples + normalized).takeLast(36)
        }
    }
    LaunchedEffect(recordingStatus) {
        while (recordingStatus == "Recording") {
            delay(1000L)
            elapsedSeconds++
        }
    }

    fun startSpeechToText() {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            transcriptionStatus = "Live transcription unavailable on device — audio still recorded"
            return
        }
        runCatching {
            val sr = SpeechRecognizer.createSpeechRecognizer(context)
            sr.setRecognitionListener(object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) { transcriptionStatus = "Listening..." }
                override fun onBeginningOfSpeech() { transcriptionStatus = "Transcribing speech..." }
                override fun onRmsChanged(rmsdB: Float) {}
                override fun onBufferReceived(buffer: ByteArray?) {}
                override fun onEndOfSpeech() { transcriptionStatus = "Processing transcript..." }
                override fun onError(error: Int) { transcriptionStatus = "Transcript paused (offline or silence)" }
                override fun onResults(results: Bundle?) {
                    val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    val text = matches?.firstOrNull().orEmpty()
                    if (text.isNotBlank()) {
                        transcript = if (transcript.isBlank()) text else "$transcript $text"
                        transcriptionStatus = "Transcript updated"
                    }
                }
                override fun onPartialResults(partialResults: Bundle?) {
                    val partial = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                    if (!partial.isNullOrBlank()) {
                        transcriptionStatus = "Listening: $partial"
                    }
                }
                override fun onEvent(eventType: Int, params: Bundle?) {}
            })
            val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Locale.getDefault())
            }
            sr.startListening(intent)
            speechRecognizer = sr
        }
    }

    fun startRecordingSession() {
        val hasPerm = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        if (!hasPerm) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        errorMsg = null
        val am = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            am.requestAudioFocus(
                AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT)
                    .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_MEDIA).build())
                    .build(),
            )
        }
        runCatching {
            val outFile = File(context.filesDir, "voicenote_${System.currentTimeMillis()}.m4a")
            val rec = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            rec.setAudioSource(MediaRecorder.AudioSource.MIC)
            rec.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            rec.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            rec.setOutputFile(outFile.absolutePath)
            rec.prepare()
            rec.start()
            recorder = rec
            audioFilePath = outFile.absolutePath
            elapsedSeconds = 0
            waveformSamples = emptyList()
            recordingStatus = "Recording"
            startSpeechToText()
        }.onFailure {
            errorMsg = "Could not start microphone recording."
            recordingStatus = "Ready"
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        containerColor = NotesCardWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Mic, null, tint = NotesPrimaryOrange, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text("Voice Note", fontFamily = RhiviiTypography.EditorialSerif, fontWeight = FontWeight.SemiBold)
            }
        },
        text = {
            Column(modifier = Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Separate Recording & Transcription status
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Rec: $recordingStatus", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = NotesPrimaryOrange)
                    Text(String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60), fontSize = 12.sp, fontWeight = FontWeight.Bold, color = NotesTextPrimary)
                }
                Text(transcriptionStatus, fontSize = 11.5.sp, color = NotesTextSecondary, maxLines = 2, overflow = TextOverflow.Ellipsis)

                if (errorMsg != null) {
                    Text(errorMsg!!, fontSize = 12.sp, color = Color(0xFFD93025))
                }

                // Live Audio Waveform from MediaRecorder.maxAmplitude
                Canvas(modifier = Modifier.fillMaxWidth().height(48.dp)) {
                    val bars = if (waveformSamples.isEmpty()) List(24) { 0.1f } else waveformSamples
                    val slotW = size.width / bars.size
                    val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                    bars.forEachIndexed { idx, amp ->
                        val h = (size.height * amp).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = if (recordingStatus == "Recording") NotesPrimaryOrange else NotesBorder,
                            topLeft = Offset(idx * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }

                // Pause, Resume, Stop, Cancel controls
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recordingStatus == "Ready" || recordingStatus == "Stopped") {
                        Button(
                            onClick = { startRecordingSession() },
                            colors = ButtonDefaults.buttonColors(containerColor = NotesPrimaryOrange),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Record", color = Color.White)
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    if (recordingStatus == "Recording") {
                                        runCatching { recorder?.pause() }
                                        recordingStatus = "Paused"
                                    } else {
                                        runCatching { recorder?.resume() }
                                        recordingStatus = "Recording"
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(if (recordingStatus == "Paused") Icons.Filled.PlayArrow else Icons.Filled.Pause, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (recordingStatus == "Paused") "Resume" else "Pause", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                runCatching { recorder?.stop() }
                                recorder?.release()
                                recorder = null
                                runCatching { speechRecognizer?.stopListening() }
                                recordingStatus = "Stopped"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = NotesPrimaryOrange),
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Filled.Stop, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Note title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = transcript, onValueChange = { transcript = it }, label = { Text("Transcript (editable)") }, minLines = 3, maxLines = 6, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                enabled = transcript.isNotBlank() || audioFilePath != null,
                onClick = {
                    cleanup()
                    val cleanTitle = title.trim().ifEmpty {
                        transcript.trim().lineSequence().firstOrNull()?.take(40)?.ifBlank { "Voice Note" } ?: "Voice Note"
                    }
                    onSaveVoiceNote(cleanTitle, transcript.trim(), audioFilePath, elapsedSeconds, waveformSamples)
                },
                colors = ButtonDefaults.buttonColors(containerColor = NotesPrimaryOrange),
            ) { Text("Save Note", color = Color.White) }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    cleanup()
                    audioFilePath?.let { runCatching { File(it).delete() } }
                    onDismiss()
                },
            ) { Text("Cancel", color = NotesTextSecondary) }
        },
    )
}
