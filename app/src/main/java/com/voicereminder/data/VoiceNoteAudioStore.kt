package com.voicereminder.data

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class VoiceNoteAttachment(
    val noteId: String,
    val audioFilePath: String,
    val durationSec: Int,
    val waveformSamples: List<Float>,
    val transcript: String,
    val createdAtMs: Long = System.currentTimeMillis(),
)

object VoiceNoteAudioStore {
    private const val PREFS_NAME = "rhivii_voice_notes"

    fun getForNote(context: Context, noteId: String): VoiceNoteAttachment? {
        if (noteId.isBlank()) return null
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val raw = prefs.getString("voice_$noteId", null) ?: return null
        return runCatching {
            val o = JSONObject(raw)
            val path = o.optString("audioFilePath", "")
            val wfArr = o.optJSONArray("waveformSamples")
            val wf = if (wfArr == null) emptyList() else (0 until wfArr.length()).map { i ->
                wfArr.optDouble(i, 0.2).toFloat().coerceIn(0.05f, 1f)
            }
            VoiceNoteAttachment(
                noteId = noteId,
                audioFilePath = path,
                durationSec = o.optInt("durationSec", 0),
                waveformSamples = wf,
                transcript = o.optString("transcript", ""),
                createdAtMs = o.optLong("createdAtMs", System.currentTimeMillis()),
            )
        }.getOrNull()
    }

    fun saveForNote(context: Context, attachment: VoiceNoteAttachment) {
        val obj = JSONObject().apply {
            put("noteId", attachment.noteId)
            put("audioFilePath", attachment.audioFilePath)
            put("durationSec", attachment.durationSec)
            put("waveformSamples", JSONArray(attachment.waveformSamples.map { it.toDouble() }))
            put("transcript", attachment.transcript)
            put("createdAtMs", attachment.createdAtMs)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString("voice_${attachment.noteId}", obj.toString())
            .apply()
    }

    fun deleteAudioForNote(context: Context, noteId: String) {
        val existing = getForNote(context, noteId)
        if (existing != null && existing.audioFilePath.isNotBlank()) {
            runCatching { File(existing.audioFilePath).delete() }
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .remove("voice_$noteId")
            .apply()
    }
}
