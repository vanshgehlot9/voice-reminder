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
 * Uses Android's raw [AudioRecord] stream directly — NO Google SpeechRecognizer loop,
 * NO start/stop chime/beep, NO audio muting hacks, NO cloud API key, and minimal CPU.
 */
class SherpaOnnxWakeWordEngine(private val context: Context) : WakeWordEngine {

    private companion object {
        const val TAG = "SherpaWakeWord"
        const val SAMPLE_RATE = 16000
        const val ASSET_DIR = "sherpa-kws"
        const val ENCODER = "$ASSET_DIR/encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
        const val DECODER = "$ASSET_DIR/decoder-epoch-12-avg-2-chunk-16-left-64.onnx"
        const val JOINER = "$ASSET_DIR/joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx"
        const val TOKENS = "$ASSET_DIR/tokens.txt"
        const val KEYWORDS_FILE = "$ASSET_DIR/keywords.txt"
    }

    private val mainHandler = Handler(Looper.getMainLooper())
    private val sessionGen = AtomicInteger(0)
    @Volatile private var isRunning = false
    @Volatile private var activeRecord: AudioRecord? = null
    private var workerThread: Thread? = null

    @SuppressLint("MissingPermission")
    override fun start(onWakeWordDetected: (transcript: String?) -> Unit, onError: (String) -> Unit) {
        stop()
        val myGen = sessionGen.incrementAndGet()
        isRunning = true

        workerThread = Thread({
            var spotter: KeywordSpotter? = null
            var stream: OnlineStream? = null
            var record: AudioRecord? = null
            try {
                Log.i(TAG, "Initializing Sherpa-ONNX KeywordSpotter (gen=$myGen)...")
                val modelConfig = OnlineModelConfig(
                    transducer = OnlineTransducerModelConfig(
                        encoder = ENCODER,
                        decoder = DECODER,
                        joiner = JOINER,
                    ),
                    tokens = TOKENS,
                    numThreads = 2,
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
                if (sessionGen.get() != myGen || !isRunning) {
                    kws.release()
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
                val bufferBytes = (minBuf * 2).coerceAtLeast(SAMPLE_RATE) // >= ~500 ms buffer

                // Prefer VOICE_RECOGNITION (cleaner, no aggressive AGC distortion) and fall back to MIC
                record = createAudioRecord(MediaRecorder.AudioSource.VOICE_RECOGNITION, bufferBytes)
                    ?: createAudioRecord(MediaRecorder.AudioSource.MIC, bufferBytes)
                    ?: throw IllegalStateException("AudioRecord failed to initialize (mic busy or permission missing)")

                if (sessionGen.get() != myGen || !isRunning) {
                    return@Thread
                }
                activeRecord = record
                record.startRecording()
                if (record.recordingState != AudioRecord.RECORDSTATE_RECORDING) {
                    throw IllegalStateException("Microphone could not start recording (another app may be using it)")
                }
                Log.i(TAG, "Sherpa-ONNX offline wake-word listening (silent, zero-beep, gen=$myGen)")

                val shortBuf = ShortArray(1600) // 100 ms chunks at 16 kHz
                val floatBuf = FloatArray(shortBuf.size)
                var consecutiveReadErrors = 0

                while (isRunning && sessionGen.get() == myGen) {
                    val read = record.read(shortBuf, 0, shortBuf.size)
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
                if (sessionGen.get() == myGen) {
                    Log.e(TAG, "Sherpa-ONNX wake-word error (gen=$myGen)", e)
                    val msg = e.localizedMessage ?: e.javaClass.simpleName ?: "Sherpa-ONNX init failed"
                    mainHandler.post { onError(msg) }
                }
            } finally {
                runCatching { record?.stop() }
                runCatching { record?.release() }
                if (activeRecord === record) {
                    activeRecord = null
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
        runCatching { activeRecord?.stop() }
        workerThread?.let { t ->
            if (t !== Thread.currentThread()) {
                runCatching { t.join(800L) }
            }
        }
        workerThread = null
    }

    override fun destroy() = stop()
}
