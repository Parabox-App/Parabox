package com.ojhdtapp.parabox.core.util.audio

import android.content.Context
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.staticCompositionLocalOf
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.util.Collections
import kotlin.math.ln
import kotlin.math.roundToInt

data class RecordingLiveState(
    val isRecording: Boolean = false,
    val elapsedMs: Long = 0L,
    /** Recent live bars (up to 28) for real-time spectrum rendering while recording. */
    val liveBars: List<Float> = emptyList(),
)

/**
 * Lightweight in-memory LRU cache mapping sent audio resource keys (URI string)
 * to the real 28-bar waveform captured during recording, so newly sent voice bubbles
 * preserve the exact spectrum rendered while recording.
 */
object AudioWaveformCache {
    private const val MAX_ENTRIES = 64
    private val map: MutableMap<String, List<Float>> = Collections.synchronizedMap(
        object : LinkedHashMap<String, List<Float>>(MAX_ENTRIES, 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Float>>?): Boolean {
                return size > MAX_ENTRIES
            }
        }
    )

    fun put(key: String, bars: List<Float>) {
        if (key.isNotBlank() && bars.isNotEmpty()) {
            map[key] = bars
        }
    }

    fun get(key: String): List<Float>? = if (key.isBlank()) null else map[key]
}

object AudioRecorder {
    const val WAVEFORM_BAR_COUNT = 28
    private const val SAMPLE_INTERVAL_MS = 75L
    private const val MAX_AMPLITUDE_RAW = 32767f

    private var recorder: MediaRecorder? = null
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var samplerJob: Job? = null
    private var startedAtMs: Long = 0L
    private val allSamples = ArrayList<Float>(128)

    private val _recordingState = MutableStateFlow(RecordingLiveState())
    val recordingState: StateFlow<RecordingLiveState> = _recordingState.asStateFlow()

    @Volatile
    private var lastFinalWaveform: List<Float> = emptyList()

    private fun createRecorder(context: Context): MediaRecorder {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            MediaRecorder(context)
        } else {
            @Suppress("DEPRECATION")
            MediaRecorder()
        }
    }

    fun start(context: Context, outputFile: File) {
        stopSampler()
        synchronized(allSamples) { allSamples.clear() }
        lastFinalWaveform = emptyList()
        startedAtMs = System.currentTimeMillis()
        _recordingState.value = RecordingLiveState(
            isRecording = true,
            elapsedMs = 0L,
            liveBars = emptyList(),
        )
        createRecorder(context).apply {
            setAudioSource(MediaRecorder.AudioSource.MIC)
            setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            setOutputFile(FileOutputStream(outputFile).fd)

            prepare()
            start()

            recorder = this
        }
        startSampler()
    }

    fun stop(): Boolean {
        stopSampler()
        val finalElapsed = if (startedAtMs > 0L) {
            (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
        } else {
            _recordingState.value.elapsedMs
        }
        val resampled = synchronized(allSamples) {
            resampleWaveform(allSamples, WAVEFORM_BAR_COUNT)
        }
        lastFinalWaveform = resampled
        _recordingState.value = RecordingLiveState(
            isRecording = false,
            elapsedMs = finalElapsed,
            liveBars = resampled,
        )
        return try {
            recorder?.stop()
            recorder?.reset()
            recorder?.release()
            recorder = null
            true
        } catch (e: Exception) {
            e.printStackTrace()
            runCatching { recorder?.release() }
            recorder = null
            false
        }
    }

    fun consumeFinalWaveform(): List<Float> {
        val current = lastFinalWaveform
        lastFinalWaveform = emptyList()
        return current
    }

    fun peekFinalWaveform(): List<Float> = lastFinalWaveform

    fun resetState() {
        stopSampler()
        synchronized(allSamples) { allSamples.clear() }
        lastFinalWaveform = emptyList()
        startedAtMs = 0L
        _recordingState.value = RecordingLiveState()
    }

    private fun startSampler() {
        samplerJob = scope.launch {
            while (isActive) {
                val rawAmp = runCatching { recorder?.maxAmplitude ?: 0 }.getOrDefault(0)
                val normalized = normalizeAmplitude(rawAmp)
                val elapsed = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
                val window = synchronized(allSamples) {
                    allSamples.add(normalized)
                    if (allSamples.size <= WAVEFORM_BAR_COUNT) {
                        allSamples.toList()
                    } else {
                        allSamples.subList(allSamples.size - WAVEFORM_BAR_COUNT, allSamples.size).toList()
                    }
                }
                _recordingState.value = RecordingLiveState(
                    isRecording = true,
                    elapsedMs = elapsed,
                    liveBars = window,
                )
                delay(SAMPLE_INTERVAL_MS)
            }
        }
    }

    private fun stopSampler() {
        samplerJob?.cancel()
        samplerJob = null
    }

    /**
     * Perceptual logarithmic normalization of MediaRecorder [maxAmplitude] (0..32767)
     * into [0.14f, 1.0f] so soft speech remains expressive while loud peaks never clip awkwardly.
     */
    fun normalizeAmplitude(rawAmplitude: Int): Float {
        if (rawAmplitude <= 0) return 0.14f
        val linear = (rawAmplitude.toFloat() / MAX_AMPLITUDE_RAW).coerceIn(0f, 1f)
        val perceptual = (ln(1f + linear * 15f) / ln(16f)).coerceIn(0f, 1f)
        return (0.14f + perceptual * 0.86f).coerceIn(0.14f, 1f)
    }

    /**
     * Resamples an arbitrary-length sequence of normalized amplitude samples into [targetCount]
     * bars in [0.14f, 1.0f] for the final voice bubble spectrum.
     */
    fun resampleWaveform(samples: List<Float>, targetCount: Int = WAVEFORM_BAR_COUNT): List<Float> {
        if (targetCount <= 0) return emptyList()
        if (samples.isEmpty()) {
            return List(targetCount) { 0.22f }
        }
        if (samples.size == targetCount) {
            return samples.map { it.coerceIn(0.14f, 1f) }
        }
        if (samples.size < targetCount) {
            return List(targetCount) { idx ->
                val srcPos = idx.toFloat() * (samples.size - 1).coerceAtLeast(0) / (targetCount - 1).coerceAtLeast(1)
                val low = srcPos.toInt().coerceIn(0, samples.lastIndex)
                val high = (low + 1).coerceIn(0, samples.lastIndex)
                val frac = srcPos - low
                val interp = samples[low] * (1f - frac) + samples[high] * frac
                interp.coerceIn(0.14f, 1f)
            }
        }
        val bucketSize = samples.size.toFloat() / targetCount.toFloat()
        return List(targetCount) { idx ->
            val start = (idx * bucketSize).toInt().coerceIn(0, samples.lastIndex)
            val end = (((idx + 1) * bucketSize).roundToInt()).coerceIn(start + 1, samples.size)
            var peak = 0.14f
            var sum = 0f
            for (i in start until end) {
                val v = samples[i].coerceIn(0.14f, 1f)
                if (v > peak) peak = v
                sum += v
            }
            val avg = sum / (end - start).coerceAtLeast(1)
            (peak * 0.65f + avg * 0.35f).coerceIn(0.14f, 1f)
        }
    }
}

val LocalAudioRecorder = staticCompositionLocalOf<AudioRecorder> {
    AudioRecorder
}
