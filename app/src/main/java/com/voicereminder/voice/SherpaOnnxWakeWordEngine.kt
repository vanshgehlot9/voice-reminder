package com.voicereminder.voice

import android.annotation.SuppressLint
import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.KeywordSpotter
import com.k2fsa.sherpa.onnx.KeywordSpotterConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import java.util.concurrent.atomic.AtomicInteger

/**
 * 100% free, open-source, offline wake-word engine powered by Sherpa-ONNX KeywordSpotter.
 *
 * Crash-hardened:
 *  - Serializes AudioRecord stop/release behind a lock so native libaudioclient cannot segfault.
 *  - Never joins worker threads on the UI thread (prevents ANR).
 *  - Persists a crash-guard flag around native KeywordSpotter loading so a native SIGABRT
 *    cannot crash-loop the app on every launch.
 */
class SherpaOnnxWakeWordEngine(private val context: Context) : WakeWordEngine {

    companion object {
        private const val TAG = "SherpaWakeWord"
        private const val SAMPLE_RATE = 16000
        private const val ASSET_DIR = "sherpa-kws"
        private const val ENCODER = "$ASSET_DIR/encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
        private const val DECODER = "$ASSET_DIR/decoder-epoch-12-avg-2-chunk-16-left-64.onnx"
        private const val JOINER = "$ASSET_DIR/joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
        private const val TOKENS = "$ASSET_DIR/tokens.txt"
        private const val KEYWORDS_FILE = "$ASSET_DIR/keywords.txt"

        private const val GUARD_PREFS = "rhivii_kws_guard"
        private const val KEY_INIT_IN_PROGRESS = "kws_init_in_progress"
        private const val KEY_INIT_FAILED_REASON = "kws_init_failed_reason"

        fun isNativeCrashGuardTripped(context: Context): Boolean {
            return context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .getBoolean(KEY_INIT_IN_PROGRESS, false)
        }

        fun getLastFailureReason(context: Context): String? {
            return context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .getString(KEY_INIT_FAILED_REASON, null)
                ?.takeIf { it.isNotBlank() }
        }

        fun resetCrashGuard(context: Context) {
            context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_INIT_IN_PROGRESS, false)
                .remove(KEY_INIT_FAILED_REASON)
                .commit()
        }

        private fun markInitStarted(context: Context) {
            context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_INIT_IN_PROGRESS, true)
                .putString(KEY_INIT_FAILED_REASON, "Previous wake-word engine startup crashed natively.")
                .commit()
        }

        private fun markInitSucceeded(context: Context) {
            context.getSharedPreferences(GUARD_PREFS, Context.MODE_PRIVATE)
                .edit()
                .putBoolean(KEY_INIT_IN_PROGRESS, false)
                .remove(KEY_INIT_FAILED_REASON)
                .apply()
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionGen = AtomicInteger(0)
    private val recordLock = Any()
    @Volatile private var isRunning = false
    private var activeRecord: AudioRecord? = null

    @SuppressLint("MissingPermission")
    override fun start(onWakeWordDetected: (transcript: String?) -> Unit, onError: (String) -> Unit) {
        if (isNativeCrashGuardTripped(context)) {
            val reason = getLastFailureReason(context)
                ?: "Offline wake-word disabled after a previous crash. Re-enable manually to retry."
            mainHandler.post { onError(reason) }
            return
        }

        stop()
        val myGen = sessionGen.incrementAndGet()
        isRunning = true

        Thread({
            var spotter: KeywordSpotter? = null
            var stream: OnlineStream? = null
            var record: AudioRecord? = null
            var guardActive = false
            try {
                // Verify all required assets exist before touching native code.
                val assetFiles = context.assets.list(ASSET_DIR)?.toSet().orEmpty()
                val required = listOf(
                    "encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx",
                    "decoder-epoch-12-avg-2-chunk-16-left-64.onnx",
                    "joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx",
                    "tokens.txt",
                    "keywords.txt",
                )
                val missing = required.filterNot { it in assetFiles }
                if (missing.isNotEmpty()) {
                    throw IllegalStateException("Missing wake-word model files: ${missing.joinToString()}")
                }

                // Mark native init in progress (sync commit) to prevent crash-loops if JNI aborts.
                markInitStarted(context)
                guardActive = true

                Log.i(TAG, "Initializing Sherpa-ONNX KeywordSpotter (gen=$myGen)...")
                val modelConfig = OnlineModelConfig(
                    transducer = OnlineTransducerModelConfig(
                        encoder = ENCODER,
                        decoder = DECODER,
                        joiner = JOINER,
                    ),
                    tokens = TOKENS,
                    numThreads = 1,
                    debug = false,
                    provider = "cpu",
                )
                val config = KeywordSpotterConfig(
                    featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                    modelConfig = modelConfig,
                    maxActivePaths = 4,
                    keywordsFile = KEYWORDS_FILE,
                    keywordsScore = 2.0f,
                    keywordsThreshold = 0.20f,
                    numTrailingBlanks = 1,
                )

                val kws = KeywordSpotter(assetManager = context.assets, config = config)
                markInitSucceeded(context)
                guardActive = false

                if (sessionGen.get() != myGen || !isRunning) {
                    runCatching { kws.release() }
                    return@Thread
                }
                spotter = kws
                stream = kws.createStream()

                val minBuf = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                )
                if (minBuf <= 0) {
                    throw IllegalStateException("Microphone buffer size invalid ($minBuf)")
                }
                val bufferBytes = (minBuf * 2).coerceAtLeast(SAMPLE_RATE)

                val createdRecord = createAudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, bufferBytes)
                    ?: createAudioRecord(MediaRecorder.AudioSource.MIC, bufferBytes)
                    ?: throw IllegalStateException("AudioRecord failed to initialize (mic busy or permission missing)")
                record = createdRecord

                synchronized(recordLock) {
                    if (sessionGen.get() != myGen || !isRunning) {
                        runCatching { createdRecord.release() }
                        record = null
                        return@Thread
                    }
                    activeRecord = createdRecord
                    createdRecord.startRecording()
                }
                if (createdRecord.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    throw IllegalStateException("Microphone could not start recording (another app may be using it)")
                }
                Log.i(TAG, "Sherpa-ONNX offline wake-word listening (silent, zero-beep, gen=$myGen)")

                val shortBuf = ShortArray(1600) // 100 ms chunks at 16 kHz
                val floatBuf = FloatArray(shortBuf.size)
                var consecutiveReadErrors = 0

                while (isRunning && sessionGen.get() == myGen) {
                    val rec = record ?: break
                    val read = try {
                        rec.read(shortBuf, 0, shortBuf.size)
                    } catch (e: IllegalStateException) {
                        break
                    }
                    if (read > 0) {
                        consecutiveReadErrors = 0
                        for (i in 0 until read) {
                            floatBuf[i] = shortBuf[i] / 32768.0f
                        }
                        stream.acceptWaveform(
                            if (read == floatBuf.size) floatBuf else floatBuf.copyOf(read),
                            SAMPLE_RATE,
                        )
                        while (kws.isReady(stream)) {
                            kws.decode(stream)
                        }
                        val result = kws.getResult(stream)
                        val kw = result.keyword
                        if (!kw.isNullOrBlank()) {
                            Log.i(TAG, "Wake word detected (offline): '$kw'")
                            kws.reset(stream)
                            if (sessionGen.get() == myGen && isRunning) {
                                isRunning = false
                                mainHandler.post { onWakeWordDetected(kw) }
                            }
                            break
                        }
                    } else if (read < 0) {
                        consecutiveReadErrors++
                        Log.w(TAG, "AudioRecord.read returned error code $read (count=$consecutiveReadErrors)")
                        if (consecutiveReadErrors >= 5) {
                            throw IllegalStateException("Microphone read failed (error $read)")
                        }
                        Thread.sleep(50L)
                    }
                }
            } catch (e: Throwable) {
                if (guardActive) {
                    // Normal Kotlin/Java throwable was caught safely — clear native crash guard
                    // so we report the real error instead of blaming a native abort.
                    markInitSucceeded(context)
                }
                if (sessionGen.get() == myGen) {
                    Log.e(TAG, "Sherpa-ONNX wake-word error (gen=$myGen)", e)
                    val msg = e.localizedMessage ?: e.javaClass.simpleName ?: "Sherpa-ONNX init failed"
                    mainHandler.post { onError(msg) }
                }
            } finally {
                synchronized(recordLock) {
                    val rec = record
                    if (rec != null) {
                        runCatching {
                            if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                                rec.stop()
                            }
                        }
                        runCatching { rec.release() }
                    }
                    if (activeRecord === rec) {
                        activeRecord = null
                    }
                }
                runCatching { stream?.release() }
                runCatching { spotter?.release() }
                if (sessionGen.get() == myGen) {
                    isRunning = false
                }
            }
        }, "SherpaWakeWordThread-$myGen").apply {
            isDaemon = true
            start()
        }
    }

    @SuppressLint("MissingPermission")
    private fun createAudioRecord(source: Int, bufferBytes: Int): AudioRecord? {
        return try {
            val rec = AudioRecord(
                source,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferBytes,
            )
            if (rec.state == AudioRecord.STATE_INITIALIZED) {
                rec
            } else {
                runCatching { rec.release() }
                null
            }
        } catch (e: Exception) {
            Log.w(TAG, "AudioRecord source=$source failed: ${e.message}")
            null
        }
    }

    override fun stop() {
        sessionGen.incrementAndGet()
        isRunning = false
        // Stop active recording safely under lock without blocking the UI thread with join().
        synchronized(recordLock) {
            activeRecord?.let { rec ->
                runCatching {
                    if (rec.recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                        rec.stop()
                    }
                }
            }
        }
    }

    override fun destroy() = stop()
}
