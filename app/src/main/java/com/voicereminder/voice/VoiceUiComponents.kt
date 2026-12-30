package com.voicereminder.voice

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.automirrored.outlined.VolumeUp
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.voicereminder.R
import com.voicereminder.ui.theme.RhiviiColors
import com.voicereminder.ui.theme.RhiviiTypography
import kotlin.math.roundToInt

private val PillSurfaceDark = Color(0xEB221814)
private val PillSurfaceMid = Color(0xEB30231E)
private val PillBorderOrange = Color(0xCCF47716)
private val PillSubtleGlow = Color(0x4DF47716)

/**
 * In-app draggable floating voice assistant overlay.
 * Renders the compact standby pill when wake-word listening is actively running,
 * and expands into the full interactive pill during listening, processing, speaking, or errors.
 */
@Composable
fun VoiceActivationOverlay(
    uiState: VoiceUiState,
    onCancel: () -> Unit,
    onMicTap: () -> Unit = {},
    onConfirmCommand: (String) -> Unit = {},
    bottomPadding: androidx.compose.ui.unit.Dp = 18.dp,
    applySystemBarPadding: Boolean = true,
) {
    val showStandbyPill = uiState.isWakeWordEnabled && uiState.state == VoiceState.LISTENING_FOR_WAKE_WORD
    if (uiState.state == VoiceState.IDLE || (uiState.state == VoiceState.LISTENING_FOR_WAKE_WORD && !showStandbyPill)) {
        return
    }

    var offsetX by remember { mutableFloatStateOf(0f) }
    var offsetY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .then(
                if (applySystemBarPadding) {
                    Modifier.statusBarsPadding().navigationBarsPadding().displayCutoutPadding()
                } else {
                    Modifier
                }
            )
            .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = bottomPadding),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.roundToInt(), offsetY.roundToInt()) }
                .pointerInput(Unit) {
                    detectDragGestures(
                        onDragEnd = { offsetX = 0f },
                    ) { change, dragAmount ->
                        change.consume()
                        offsetX += dragAmount.x
                        offsetY = (offsetY + dragAmount.y).coerceIn(-600f, 40f)
                    }
                },
        ) {
            RhiviiFloatingAssistantPill(
                uiState = uiState,
                onMicTap = onMicTap,
                onConfirmCommand = onConfirmCommand,
                onCancel = onCancel,
            )
        }
    }
}

/**
 * Unified RHIVII Floating Voice Assistant Pill supporting all 7 states:
 * 1. Idle / Wake-word standby
 * 2. Listening
 * 3. Processing
 * 4. Command recognised (Confirm / Edit / Cancel)
 * 5. Confirmation
 * 6. Speaking response
 * 7. Error / Permission denied
 */
@Composable
fun RhiviiFloatingAssistantPill(
    uiState: VoiceUiState,
    onMicTap: () -> Unit,
    onConfirmCommand: (String) -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "rhivii_pill_glow")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse",
    )

    val isIdle = uiState.state == VoiceState.IDLE ||
        uiState.state == VoiceState.STARTING_WAKE_WORD ||
        uiState.state == VoiceState.LISTENING_FOR_WAKE_WORD

    Surface(
        shape = RoundedCornerShape(32.dp),
        color = Color.Transparent,
        border = BorderStroke(
            width = if (isIdle) 1.dp else 1.4.dp,
            brush = Brush.horizontalGradient(
                colors = listOf(
                    PillBorderOrange.copy(alpha = if (isIdle) 0.45f else 0.9f),
                    Color(0xFFFFB26B).copy(alpha = if (isIdle) 0.3f else 0.75f),
                    PillBorderOrange.copy(alpha = if (isIdle) 0.45f else 0.9f),
                ),
            ),
        ),
        modifier = modifier
            .shadow(
                elevation = if (isIdle) 10.dp else 18.dp,
                shape = RoundedCornerShape(32.dp),
                ambientColor = RhiviiColors.PrimaryOrange,
                spotColor = RhiviiColors.PrimaryOrange,
            )
            .animateContentSize(animationSpec = tween(260, easing = FastOutSlowInEasing)),
    ) {
        Box(
            modifier = Modifier
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(PillSurfaceDark, PillSurfaceMid, PillSurfaceDark),
                    ),
                )
                .padding(
                    horizontal = if (isIdle) 14.dp else 16.dp,
                    vertical = if (isIdle) 10.dp else 12.dp,
                ),
        ) {
            when (uiState.state) {
                VoiceState.IDLE,
                VoiceState.STARTING_WAKE_WORD,
                VoiceState.LISTENING_FOR_WAKE_WORD -> {
                    IdleStandbyContent(
                        pulse = pulse,
                        wakePhrase = uiState.wakePhrase,
                        isWakeWordEnabled = uiState.isWakeWordEnabled,
                        isListening = uiState.state == VoiceState.LISTENING_FOR_WAKE_WORD,
                        onMicTap = onMicTap,
                    )
                }

                VoiceState.WAKE_WORD_DETECTED,
                VoiceState.ACTIVATING,
                VoiceState.LISTENING_FOR_COMMAND -> {
                    ListeningContent(
                        transcript = uiState.transcript,
                        amplitude = uiState.waveformAmplitude,
                        pulse = pulse,
                        onMicTap = onMicTap,
                        onCancel = onCancel,
                    )
                }

                VoiceState.PROCESSING_COMMAND -> {
                    ProcessingContent(
                        transcript = uiState.transcript,
                        onCancel = onCancel,
                    )
                }

                VoiceState.COMMAND_RECOGNIZED -> {
                    RecognizedCommandContent(
                        transcript = uiState.transcript,
                        preview = uiState.reminderPreview,
                        onConfirm = onConfirmCommand,
                        onCancel = onCancel,
                    )
                }

                VoiceState.SPEAKING_RESPONSE -> {
                    SpeakingResponseContent(
                        message = uiState.response?.message ?: "Done.",
                        pulse = pulse,
                        onDismiss = onCancel,
                    )
                }

                VoiceState.ERROR -> {
                    ErrorContent(
                        error = uiState.error ?: "Something went wrong",
                        onRetry = onMicTap,
                        onClose = onCancel,
                    )
                }
            }
        }
    }
}

@Composable
private fun IdleStandbyContent(
    pulse: Float,
    wakePhrase: String,
    isWakeWordEnabled: Boolean,
    isListening: Boolean,
    onMicTap: () -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.clickable(onClick = onMicTap),
    ) {
        Image(
            painter = painterResource(id = R.drawable.rhivii_symbol_transparent_ivory_orange),
            contentDescription = "RHIVII",
            modifier = Modifier.size(24.dp),
            contentScale = ContentScale.Fit,
        )

        Column {
            Text(
                text = if (isListening) "Listening · $wakePhrase" else "Hey RHIVII",
                color = RhiviiColors.WarmIvory,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold,
            )
            Text(
                text = if (isListening) "Silent wake word active · tap to speak" else if (isWakeWordEnabled) "Tap or say the wake word" else "Tap mic to speak",
                color = RhiviiColors.WarmIvory.copy(alpha = 0.72f),
                fontSize = 10.5.sp,
            )
        }

        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size((36 * pulse).dp)
                    .clip(CircleShape)
                    .background(PillSubtleGlow),
            )
            Surface(
                onClick = onMicTap,
                shape = CircleShape,
                color = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Activate RHIVII",
                        tint = Color.White,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun ListeningContent(
    transcript: String,
    amplitude: Float,
    pulse: Float,
    onMicTap: () -> Unit,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier.widthIn(min = 290.dp, max = 350.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.weight(1f),
        ) {
            Image(
                painter = painterResource(id = R.drawable.rhivii_symbol_transparent_ivory_orange),
                contentDescription = "RHIVII",
                modifier = Modifier.size(26.dp),
                contentScale = ContentScale.Fit,
            )
            Spacer(Modifier.width(10.dp))
            Column {
                Text(
                    text = "Listening...",
                    color = RhiviiColors.WarmIvory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                Text(
                    text = transcript.ifBlank { "Go ahead, I'm here." },
                    color = RhiviiColors.WarmIvory.copy(alpha = 0.78f),
                    fontSize = 11.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        // Glowing central orange microphone button
        Box(contentAlignment = Alignment.Center) {
            Box(
                modifier = Modifier
                    .size((48 * pulse).dp)
                    .clip(CircleShape)
                    .background(RhiviiColors.PrimaryOrange.copy(alpha = 0.28f)),
            )
            Surface(
                onClick = onMicTap,
                shape = CircleShape,
                color = RhiviiColors.PrimaryOrange,
                border = BorderStroke(1.5.dp, Color(0xFFFFC188)),
                modifier = Modifier.size(44.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Filled.Mic,
                        contentDescription = "Listening",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }

        Spacer(Modifier.width(10.dp))

        // Live waveform driven by microphone amplitude
        Row(
            horizontalArrangement = Arrangement.spacedBy(2.5.dp),
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.height(26.dp),
        ) {
            val level = (amplitude + 0.25f).coerceIn(0.25f, 1.0f)
            listOf(0.4f, 0.7f, 1.0f, 0.8f, 0.5f, 0.35f).forEachIndexed { idx, base ->
                val h = (24.dp * (base * level * if (idx % 2 == 0) pulse else 1f)).coerceIn(5.dp, 24.dp)
                Box(
                    modifier = Modifier
                        .width(2.5.dp)
                        .height(h)
                        .clip(RoundedCornerShape(2.dp))
                        .background(if (idx in 1..3) RhiviiColors.PrimaryOrange else RhiviiColors.WarmIvory),
                )
            }
        }

        Spacer(Modifier.width(10.dp))

        Surface(
            onClick = onCancel,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Filled.Close,
                    contentDescription = "Close",
                    tint = RhiviiColors.WarmIvory,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun ProcessingContent(
    transcript: String,
    onCancel: () -> Unit,
) {
    Row(
        modifier = Modifier.widthIn(min = 270.dp, max = 340.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
            CircularProgressIndicator(
                color = RhiviiColors.PrimaryOrange,
                strokeWidth = 2.5.dp,
                modifier = Modifier.size(24.dp),
            )
            Spacer(Modifier.width(12.dp))
            Column {
                Text(
                    text = "Understanding...",
                    color = RhiviiColors.WarmIvory,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                )
                if (transcript.isNotBlank()) {
                    Text(
                        text = "\"$transcript\"",
                        color = RhiviiColors.WarmIvory.copy(alpha = 0.78f),
                        fontSize = 11.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Spacer(Modifier.width(8.dp))
        Surface(
            onClick = onCancel,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = "Cancel", tint = RhiviiColors.WarmIvory, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun RecognizedCommandContent(
    transcript: String,
    preview: ExtractedReminderPreview?,
    onConfirm: (String) -> Unit,
    onCancel: () -> Unit,
) {
    var isEditing by remember(transcript) { mutableStateOf(false) }
    var editableText by remember(transcript) { mutableStateOf(transcript) }

    Column(
        modifier = Modifier.widthIn(min = 280.dp, max = 340.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Image(
                    painter = painterResource(id = R.drawable.rhivii_symbol_transparent_ivory_orange),
                    contentDescription = null,
                    modifier = Modifier.size(20.dp),
                    contentScale = ContentScale.Fit,
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (preview != null) "Reminder detected" else "Recognised command",
                    color = Color(0xFFFFC188),
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                )
            }
            Icon(
                imageVector = Icons.Filled.Close,
                contentDescription = "Cancel",
                tint = RhiviiColors.WarmIvory.copy(alpha = 0.7f),
                modifier = Modifier
                    .size(18.dp)
                    .clickable(onClick = onCancel),
            )
        }

        if (isEditing) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.1f),
                border = BorderStroke(1.dp, RhiviiColors.PrimaryOrange),
                modifier = Modifier.fillMaxWidth(),
            ) {
                BasicTextField(
                    value = editableText,
                    onValueChange = { editableText = it },
                    textStyle = TextStyle(color = RhiviiColors.WarmIvory, fontSize = 13.5.sp),
                    cursorBrush = SolidColor(RhiviiColors.PrimaryOrange),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
            }
        } else {
            Text(
                text = "\"$editableText\"",
                color = RhiviiColors.WarmIvory,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
            )
            if (preview != null) {
                Text(
                    text = "${preview.title} · ${preview.dateLabel} · ${preview.timeLabel}",
                    color = RhiviiColors.WarmIvory.copy(alpha = 0.72f),
                    fontSize = 11.5.sp,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = { isEditing = !isEditing },
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier.height(34.dp),
            ) {
                Icon(Icons.Filled.Edit, contentDescription = null, tint = RhiviiColors.WarmIvory, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isEditing) "Done" else "Edit", color = RhiviiColors.WarmIvory, fontSize = 12.sp)
            }

            Button(
                onClick = { onConfirm(editableText) },
                shape = RoundedCornerShape(50),
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                modifier = Modifier.weight(1f).height(34.dp),
            ) {
                Icon(Icons.Filled.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text("Confirm", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}

@Composable
private fun SpeakingResponseContent(
    message: String,
    pulse: Float,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier.widthIn(min = 270.dp, max = 340.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size((34 * pulse).dp.coerceIn(30.dp, 38.dp))
                .clip(CircleShape)
                .background(RhiviiColors.PrimaryOrange.copy(alpha = 0.22f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.VolumeUp,
                contentDescription = "Speaking",
                tint = RhiviiColors.PrimaryOrange,
                modifier = Modifier.size(19.dp),
            )
        }
        Spacer(Modifier.width(10.dp))
        Text(
            text = message,
            color = RhiviiColors.WarmIvory,
            fontSize = 13.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        Surface(
            onClick = onDismiss,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(30.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = "Dismiss", tint = RhiviiColors.WarmIvory, modifier = Modifier.size(16.dp))
            }
        }
    }
}

@Composable
private fun ErrorContent(
    error: String,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    Row(
        modifier = Modifier.widthIn(min = 270.dp, max = 340.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Icon(
            imageVector = Icons.Outlined.WarningAmber,
            contentDescription = null,
            tint = RhiviiColors.PrimaryOrange,
            modifier = Modifier.size(22.dp),
        )
        Spacer(Modifier.width(10.dp))
        Text(
            text = error,
            color = RhiviiColors.WarmIvory,
            fontSize = 12.5.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onRetry, contentPadding = PaddingValues(horizontal = 8.dp)) {
            Text("Retry", color = RhiviiColors.PrimaryOrange, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
        }
        Surface(
            onClick = onClose,
            shape = CircleShape,
            color = Color.White.copy(alpha = 0.12f),
            modifier = Modifier.size(28.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Filled.Close, contentDescription = "Close", tint = RhiviiColors.WarmIvory, modifier = Modifier.size(15.dp))
            }
        }
    }
}

@Composable
fun OverlayPermissionExplanationDialog(
    onDismiss: () -> Unit,
    onGrantPermission: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = RhiviiColors.WarmIvory,
        title = {
            Text(
                text = "Enable Floating Assistant",
                fontFamily = RhiviiTypography.EditorialSerif,
                fontWeight = FontWeight.Bold,
                color = RhiviiColors.TextPrimary,
            )
        },
        text = {
            Text(
                text = "Allow RHIVII to display its compact floating pill over your home screen and other apps so you can say \"Hey RHIVII\" or tap to create reminders anywhere.",
                color = RhiviiColors.TextSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
            )
        },
        confirmButton = {
            Button(
                onClick = onGrantPermission,
                colors = ButtonDefaults.buttonColors(containerColor = RhiviiColors.PrimaryOrange),
            ) {
                Text("Allow Over Apps", color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Not Now", color = RhiviiColors.TextSecondary)
            }
        },
    )
}
