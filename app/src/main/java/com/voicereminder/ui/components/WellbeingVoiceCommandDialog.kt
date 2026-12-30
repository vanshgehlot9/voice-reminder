package com.voicereminder.ui.components

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import com.voicereminder.ui.theme.RhiviiTypography
import kotlinx.coroutines.delay
import java.io.File
import java.util.Locale

private val VoiceOrange = Color(0xFFC96A2E)
private val VoiceLightOrange = Color(0xFFFCEBDD)
private val VoiceCardWhite = Color(0xFFFFFFFF)
private val VoiceTextPrimary = Color(0xFF252525)
private val VoiceTextSecondary = Color(0xFF6B6B6B)
private val VoiceBorder = Color(0xFFEAEAEA)
private val VoiceError = Color(0xFFC84444)

/**
 * Shared RHIVII Wellbeing voice command dialog providing a unified recording,
 * live waveform, speech transcription, and editable confirmation workflow across
 * Medicine, Emotional Support, Nutrition, and Devotional Space.
 */
@Composable
fun WellbeingVoiceCommandDialog(
    title: String,
    exampleHint: String,
    confirmationLabel: String = "Confirm",
    disclaimer: String? = null,
    onDismiss: () -> Unit,
    onConfirmTranscript: (String) -> Unit,
) {
    val context = LocalContext.current
    var recState by remember { mutableStateOf("Ready") } // Ready | Recording | Paused | Processing | Stopped
    var elapsedSec by remember { mutableIntStateOf(0) }
    var waveform by remember { mutableStateOf<List<Float>>(emptyList()) }
    var transcript by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var tempFile by remember { mutableStateOf<String?>(null) }

    val micPermLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (!granted) {
            errorMsg = "Microphone permission is required to record voice commands."
        }
    }

    fun cleanup() {
        runCatching { recorder?.stop() }
        recorder?.release()
        recorder = null
        runCatching { speechRecognizer?.destroy() }
        speechRecognizer = null
        tempFile?.let { runCatching { File(it).delete() } }
    }

    DisposableEffect(Unit) { onDispose { cleanup() } }

    LaunchedEffect(recState) {
        while (recState == "Recording") {
            delay(180L)
            val amp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
            waveform = (waveform + (amp / 18000f).coerceIn(0.08f, 1f)).takeLast(30)
        }
    }
    LaunchedEffect(recState) {
        while (recState == "Recording") {
            delay(1000L)
            elapsedSec++
        }
    }

    fun startRecording() {
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            micPermLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }
        errorMsg = null
        runCatching {
            val f = File(context.cacheDir, "wb_voice_${System.currentTimeMillis()}.m4a")
            val r = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            tempFile = f.absolutePath
            elapsedSec = 0
            waveform = emptyList()
            recState = "Recording"

            if (SpeechRecognizer.isRecognitionAvailable(context)) {
                val sr = SpeechRecognizer.createSpeechRecognizer(context)
                sr.setRecognitionListener(object : RecognitionListener {
                    override fun onReadyForSpeech(params: Bundle?) {}
                    override fun onBeginningOfSpeech() {}
                    override fun onRmsChanged(rmsdB: Float) {}
                    override fun onBufferReceived(buffer: ByteArray?) {}
                    override fun onEndOfSpeech() {
                        if (recState == "Recording") recState = "Processing"
                    }
                    override fun onError(error: Int) {
                        if (recState == "Recording" || recState == "Processing") {
                            errorMsg = "Could not transcribe clearly. Try again or type below."
                            recState = "Stopped"
                        }
                    }
                    override fun onResults(results: Bundle?) {
                        val txt = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (txt.isNotBlank()) transcript = txt
                        recState = "Stopped"
                    }
                    override fun onPartialResults(partialResults: Bundle?) {
                        val txt = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull().orEmpty()
                        if (txt.isNotBlank()) transcript = txt
                    }
                    override fun onEvent(eventType: Int, params: Bundle?) {}
                })
                val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                    putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
                }
                sr.startListening(intent)
                speechRecognizer = sr
            }
        }.onFailure {
            errorMsg = "Could not start recording. Check microphone availability."
            recState = "Ready"
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanup()
            onDismiss()
        },
        containerColor = VoiceCardWhite,
        title = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Mic, contentDescription = null, tint = VoiceOrange, modifier = Modifier.size(24.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    fontFamily = RhiviiTypography.EditorialSerif,
                    fontWeight = FontWeight.SemiBold,
                    color = VoiceTextPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = exampleHint,
                    fontFamily = RhiviiTypography.UiSans,
                    fontSize = 12.sp,
                    color = VoiceTextSecondary,
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        text = recState,
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = VoiceOrange,
                    )
                    Text(
                        text = String.format(Locale.US, "%02d:%02d", elapsedSec / 60, elapsedSec % 60),
                        fontFamily = RhiviiTypography.UiSans,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = VoiceTextPrimary,
                    )
                }

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(40.dp),
                ) {
                    val bars = if (waveform.isEmpty()) List(20) { 0.1f } else waveform
                    val slotW = size.width / bars.size
                    val barW = (slotW * 0.55f).coerceAtLeast(3.dp.toPx())
                    bars.forEachIndexed { i, amp ->
                        val h = (size.height * amp).coerceAtLeast(4.dp.toPx())
                        drawRoundRect(
                            color = if (recState == "Recording") VoiceOrange else VoiceBorder,
                            topLeft = Offset(i * slotW + (slotW - barW) / 2f, (size.height - h) / 2f),
                            size = Size(barW, h),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        )
                    }
                }

                if (errorMsg != null) {
                    Text(errorMsg!!, fontFamily = RhiviiTypography.UiSans, fontSize = 12.sp, color = VoiceError)
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (recState == "Ready" || recState == "Stopped") {
                        Button(
                            onClick = { startRecording() },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VoiceOrange),
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Icon(Icons.Outlined.Mic, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (recState == "Stopped") "Record Again" else "Start Recording",
                                color = Color.White,
                                fontSize = 12.5.sp,
                            )
                        }
                    } else {
                        OutlinedButton(
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                                    if (recState == "Recording") {
                                        runCatching { recorder?.pause() }
                                        recState = "Paused"
                                    } else {
                                        runCatching { recorder?.resume() }
                                        recState = "Recording"
                                    }
                                }
                            },
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Icon(if (recState == "Paused") Icons.Filled.PlayArrow else Icons.Filled.Pause, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (recState == "Paused") "Resume" else "Pause", fontSize = 12.sp)
                        }
                        Button(
                            onClick = {
                                runCatching { recorder?.stop() }
                                recorder?.release()
                                recorder = null
                                runCatching { speechRecognizer?.stopListening() }
                                recState = "Stopped"
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = VoiceOrange),
                            modifier = Modifier.weight(1f).height(44.dp),
                        ) {
                            Icon(Icons.Filled.Stop, null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Stop", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }

                OutlinedTextField(
                    value = transcript,
                    onValueChange = { transcript = it },
                    label = { Text("Recognised speech (editable)") },
                    maxLines = 3,
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth(),
                )

                if (disclaimer != null && transcript.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = VoiceLightOrange.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, VoiceOrange.copy(alpha = 0.3f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = disclaimer,
                            fontFamily = RhiviiTypography.UiSans,
                            fontSize = 11.5.sp,
                            color = VoiceTextPrimary,
                            modifier = Modifier.padding(10.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = transcript.isNotBlank(),
                onClick = {
                    val result = transcript.trim()
                    cleanup()
                    onConfirmTranscript(result)
                },
                colors = ButtonDefaults.buttonColors(containerColor = VoiceOrange),
            ) {
                Text(confirmationLabel, color = Color.White)
            }
        },
        dismissButton = {
            TextButton(onClick = { cleanup(); onDismiss() }) {
                Text("Cancel", color = VoiceTextSecondary)
            }
        },
    )
}
