package com.example.audio

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.Log
import com.example.model.SilentRegion
import com.example.model.SilentSource
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.nio.ByteOrder
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

private const val TAG = "AudioAnalyzer"

data class EnergyEnvelope(
    val windowMs: Long,
    val rmsValues: List<Float>, // normalized 0..1
    val durationMs: Long,
)

data class BeatDetectionResult(
    val beatTimesMs: List<Long>,
    val estimatedBpm: Int,
)

/**
 * Real on-device PCM audio waveform analyzer using Android MediaExtractor + MediaCodec.
 * Powers Waveform extraction, AI Silence / Dead Air Detection (>0.6s), and Music Beat Peak Detection.
 */
class AudioAnalyzer(private val context: Context) {

    /**
     * Decodes up to `maxAnalyzeMs` of the first audio track from `uri` into normalized RMS windows.
     */
    suspend fun decodeEnergyEnvelope(
        uri: Uri,
        windowMs: Long = 50L,
        maxAnalyzeMs: Long = 90_000L,
    ): EnergyEnvelope? = withContext(Dispatchers.IO) {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        try {
            extractor.setDataSource(context, uri, null)
            var audioTrackIndex = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val f = extractor.getTrackFormat(i)
                val mime = f.getString(MediaFormat.KEY_MIME).orEmpty()
                if (mime.startsWith("audio/")) {
                    audioTrackIndex = i
                    format = f
                    break
                }
            }
            if (audioTrackIndex < 0 || format == null) return@withContext null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return@withContext null
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE).coerceAtLeast(8000)
            val channels = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            val samplesPerWindow = ((sampleRate * windowMs) / 1000L).toInt().coerceAtLeast(64) * channels

            extractor.selectTrack(audioTrackIndex)
            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val rawRms = mutableListOf<Float>()
            var sumSq = 0.0
            var sampleCount = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val maxUs = maxAnalyzeMs * 1000L

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(10_000L)
                    if (inIdx >= 0) {
                        val inBuf = codec.getInputBuffer(inIdx)
                        if (inBuf != null) {
                            val size = extractor.readSampleData(inBuf, 0)
                            val sampleTimeUs = extractor.sampleTime
                            if (size < 0 || sampleTimeUs > maxUs) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                codec.queueInputBuffer(inIdx, 0, size, sampleTimeUs, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 10_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        while (shortBuf.hasRemaining()) {
                            val norm = shortBuf.get() / 32768.0
                            sumSq += norm * norm
                            sampleCount++
                            if (sampleCount >= samplesPerWindow) {
                                rawRms.add(sqrt(sumSq / sampleCount).toFloat())
                                sumSq = 0.0
                                sampleCount = 0
                            }
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                } else if (outIdx == MediaCodec.INFO_TRY_AGAIN_LATER && inputDone) {
                    break
                }
            }

            if (sampleCount > 0) {
                rawRms.add(sqrt(sumSq / sampleCount).toFloat())
            }
            if (rawRms.isEmpty()) return@withContext null

            val maxRms = rawRms.maxOrNull()?.coerceAtLeast(0.0001f) ?: 1f
            val normalized = rawRms.map { (it / maxRms).coerceIn(0f, 1f) }
            EnergyEnvelope(
                windowMs = windowMs,
                rmsValues = normalized,
                durationMs = normalized.size * windowMs,
            )
        } catch (e: Exception) {
            Log.w(TAG, "PCM decode failed for $uri", e)
            null
        } finally {
            try { codec?.stop() } catch (_: Exception) {}
            try { codec?.release() } catch (_: Exception) {}
            try { extractor.release() } catch (_: Exception) {}
        }
    }

    suspend fun extractWaveformPeaks(uri: Uri, targetBars: Int = 72): List<Float>? {
        val env = decodeEnergyEnvelope(uri, windowMs = 60L, maxAnalyzeMs = 120_000L) ?: return null
        val src = env.rmsValues
        if (src.isEmpty()) return null
        return List(targetBars) { i ->
            val start = (i * src.size) / targetBars
            val end = max(start + 1, ((i + 1) * src.size) / targetBars).coerceAtMost(src.size)
            var peak = 0f
            for (k in start until end) {
                if (src[k] > peak) peak = src[k]
            }
            peak.coerceIn(0.08f, 1f)
        }
    }

    /**
     * Detects contiguous silent regions where normalized RMS energy remains below threshold
     * for at least `minSilenceMs` (default 600ms = 0.6s).
     */
    suspend fun detectSilences(
        uri: Uri,
        source: SilentSource,
        timelineOffsetMs: Long = 0L,
        trimStartMs: Long = 0L,
        maxDurationMs: Long = 60_000L,
        amplitudeThreshold: Float = 0.08f,
        minSilenceMs: Long = 600L,
    ): List<SilentRegion> {
        val env = decodeEnergyEnvelope(uri, windowMs = 50L, maxAnalyzeMs = trimStartMs + maxDurationMs)
            ?: return emptyList()
        val regions = mutableListOf<SilentRegion>()
        val startIdx = (trimStartMs / env.windowMs).toInt().coerceIn(0, env.rmsValues.size)
        val endIdx = ((trimStartMs + maxDurationMs) / env.windowMs).toInt().coerceIn(startIdx, env.rmsValues.size)

        var silentRunStart = -1L
        for (i in startIdx until endIdx) {
            val energy = env.rmsValues[i]
            val localMs = (i - startIdx) * env.windowMs
            if (energy <= amplitudeThreshold) {
                if (silentRunStart < 0L) silentRunStart = localMs
            } else if (silentRunStart >= 0L) {
                val dur = localMs - silentRunStart
                if (dur >= minSilenceMs) {
                    regions.add(
                        SilentRegion(
                            startMs = timelineOffsetMs + silentRunStart,
                            endMs = timelineOffsetMs + localMs,
                            source = source,
                        ),
                    )
                }
                silentRunStart = -1L
            }
        }
        if (silentRunStart >= 0L) {
            val endMs = (endIdx - startIdx) * env.windowMs
            if (endMs - silentRunStart >= minSilenceMs) {
                regions.add(
                    SilentRegion(
                        startMs = timelineOffsetMs + silentRunStart,
                        endMs = timelineOffsetMs + endMs,
                        source = source,
                    ),
                )
            }
        }
        return regions
    }

    /**
     * Detects musical beats via positive RMS energy-onset flux above a local adaptive threshold.
     */
    suspend fun detectBeats(
        uri: Uri,
        trimStartMs: Long = 0L,
        timelineOffsetMs: Long = 0L,
        maxDurationMs: Long = 60_000L,
        minInterBeatMs: Long = 290L,
    ): BeatDetectionResult? {
        val env = decodeEnergyEnvelope(uri, windowMs = 40L, maxAnalyzeMs = trimStartMs + maxDurationMs)
            ?: return null
        val startIdx = (trimStartMs / env.windowMs).toInt().coerceIn(0, env.rmsValues.size)
        val endIdx = ((trimStartMs + maxDurationMs) / env.windowMs).toInt().coerceIn(startIdx, env.rmsValues.size)
        val slice = env.rmsValues.subList(startIdx, endIdx)
        if (slice.size < 8) return BeatDetectionResult(emptyList(), 0)

        // Compute positive onset flux (derivative)
        val flux = FloatArray(slice.size) { i ->
            if (i == 0) 0f else (slice[i] - slice[i - 1]).coerceAtLeast(0f)
        }
        val radius = 10 // ~400ms rolling window
        val peaks = mutableListOf<Long>()
        var lastBeatMs = -minInterBeatMs

        for (i in 1 until flux.lastIndex) {
            val v = flux[i]
            if (v <= 0.06f) continue
            // Local maximum check
            if (v < flux[i - 1] || v < flux[i + 1]) continue

            val wStart = (i - radius).coerceAtLeast(0)
            val wEnd = (i + radius).coerceAtMost(flux.lastIndex)
            var sum = 0f
            for (k in wStart..wEnd) sum += flux[k]
            val mean = sum / (wEnd - wStart + 1)
            val threshold = (mean * 1.85f).coerceAtLeast(0.08f)

            val tMs = i * env.windowMs
            if (v >= threshold && slice[i] >= 0.25f && (tMs - lastBeatMs) >= minInterBeatMs) {
                peaks.add(timelineOffsetMs + tMs)
                lastBeatMs = tMs
            }
        }

        val bpm = if (peaks.size >= 2) {
            val intervals = peaks.zipWithNext { a, b -> (b - a).toDouble() }
            val avg = intervals.average().coerceAtLeast(250.0)
            (60_000.0 / avg).toInt().coerceIn(60, 200)
        } else 0

        return BeatDetectionResult(beatTimesMs = peaks, estimatedBpm = bpm)
    }

    /**
     * Lightweight fallback beat detection directly from an existing waveform peak array
     * when a device container codec cannot be decoded on emulator.
     */
    fun detectBeatsFromWaveform(
        peaks: List<Float>,
        startOnTimelineMs: Long,
        durationMs: Long,
        minInterBeatMs: Long = 320L,
    ): BeatDetectionResult {
        if (peaks.size < 4 || durationMs < 600L) return BeatDetectionResult(emptyList(), 0)
        val stepMs = durationMs.toFloat() / peaks.size.toFloat()
        val avg = peaks.average().toFloat()
        val threshold = (avg * 1.15f).coerceIn(0.45f, 0.90f)
        val beats = mutableListOf<Long>()
        var lastMs = -minInterBeatMs
        for (i in 1 until peaks.lastIndex) {
            val v = peaks[i]
            val tMs = (i * stepMs).toLong()
            if (v >= threshold && v >= peaks[i - 1] && v >= peaks[i + 1] && (tMs - lastMs) >= minInterBeatMs) {
                beats.add(startOnTimelineMs + tMs)
                lastMs = tMs
            }
        }
        val bpm = if (beats.size >= 2) {
            val avgInt = beats.zipWithNext { a, b -> (b - a).toDouble() }.average().coerceAtLeast(280.0)
            (60_000.0 / avgInt).toInt().coerceIn(60, 200)
        } else 0
        return BeatDetectionResult(beatTimesMs = beats, estimatedBpm = bpm)
    }

    /**
     * Fallback silence detection from normalized waveform peaks for containers without PCM decoding.
     */
    fun detectSilencesFromWaveform(
        peaks: List<Float>,
        startOnTimelineMs: Long,
        durationMs: Long,
        source: SilentSource,
        threshold: Float = 0.22f,
        minSilenceMs: Long = 600L,
    ): List<SilentRegion> {
        if (peaks.isEmpty() || durationMs <= minSilenceMs) return emptyList()
        val stepMs = durationMs.toFloat() / peaks.size.toFloat()
        val out = mutableListOf<SilentRegion>()
        var runStart = -1L
        peaks.forEachIndexed { idx, value ->
            val tMs = (idx * stepMs).toLong()
            if (value <= threshold) {
                if (runStart < 0L) runStart = tMs
            } else if (runStart >= 0L) {
                if (tMs - runStart >= minSilenceMs) {
                    out.add(SilentRegion(startMs = startOnTimelineMs + runStart, endMs = startOnTimelineMs + tMs, source = source))
                }
                runStart = -1L
            }
        }
        if (runStart >= 0L && durationMs - runStart >= minSilenceMs) {
            out.add(SilentRegion(startMs = startOnTimelineMs + runStart, endMs = startOnTimelineMs + durationMs, source = source))
        }
        return out
    }
}
