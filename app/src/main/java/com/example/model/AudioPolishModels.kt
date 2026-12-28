package com.example.model

import java.util.UUID
import kotlin.math.abs

enum class VoiceTexturePreset(
    val label: String,
    val highPassHz: Float,
    val presenceGainDb: Float,
    val warmthGainDb: Float,
) {
    NATURAL("Natural", 65f, 0f, 0f),
    STUDIO_BROADCAST("Studio", 110f, 4.0f, 2.0f),
    WARM_PODCAST("Podcast", 95f, 2.5f, 4.5f),
    CRISP_VLOG("Crisp", 125f, 5.5f, -1.0f),
    VINTAGE("Vintage", 240f, 1.5f, -2.5f),
}

data class VoiceOverTrack(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val uriString: String,
    val sourceDurationMs: Long,
    val startOnTimelineMs: Long = 0L,
    val volume: Float = 1.0f,
    val waveformPeaks: List<Float> = emptyList(),
)

data class AudioPolishSettings(
    val autoDuckEnabled: Boolean = false,
    val duckLevel: Float = 0.22f, // 0.10f .. 0.45f target music gain while speech is active
    val videoDenoiseEnabled: Boolean = false,
    val voiceOverDenoiseEnabled: Boolean = false,
    val voiceTexture: VoiceTexturePreset = VoiceTexturePreset.NATURAL,
)

/**
 * Returns true if speech energy is likely active at `playheadMs` on either
 * the Voice Over track or a video clip's speech waveform.
 */
fun isSpeechActiveAt(
    playheadMs: Long,
    voiceOver: VoiceOverTrack?,
    hasVideoSpeechClip: Boolean,
    videoSpeechEnvelopes: List<Float> = emptyList(),
    totalDurationMs: Long = 1000L,
): Boolean {
    if (voiceOver != null) {
        val local = playheadMs - voiceOver.startOnTimelineMs
        if (local in 0L..voiceOver.sourceDurationMs) {
            if (voiceOver.waveformPeaks.isEmpty()) return true
            val frac = (local.toFloat() / voiceOver.sourceDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 0.999f)
            val idx = (frac * voiceOver.waveformPeaks.size).toInt().coerceIn(0, voiceOver.waveformPeaks.lastIndex)
            if (voiceOver.waveformPeaks[idx] >= 0.14f) return true
        }
    }
    if (hasVideoSpeechClip) {
        if (videoSpeechEnvelopes.isNotEmpty()) {
            val frac = (playheadMs.toFloat() / totalDurationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 0.999f)
            val idx = (frac * videoSpeechEnvelopes.size).toInt().coerceIn(0, videoSpeechEnvelopes.lastIndex)
            return videoSpeechEnvelopes[idx] >= 0.14f
        }
        return true
    }
    return false
}

/**
 * Real DSP chain for Noise Reduction (high-pass rumble cut + soft noise gate + dynamic compressor).
 * Applied directly to normalized PCM samples (-1f..1f) during export.
 */
fun applyDenoiseDspChain(
    samples: FloatArray,
    sampleRate: Int,
    highPassCutoffHz: Float = 115f,
    gateThreshold: Float = 0.025f,
    compressorThreshold: Float = 0.45f,
    compressorRatio: Float = 3.2f,
) {
    if (samples.isEmpty()) return
    val rc = 1.0f / (2f * Math.PI.toFloat() * highPassCutoffHz.coerceAtLeast(40f))
    val dt = 1.0f / sampleRate.coerceAtLeast(8000).toFloat()
    val alpha = rc / (rc + dt)

    var prevInput = 0f
    var prevOutput = 0f
    var envelope = 0f
    val attack = 0.12f
    val release = 0.008f

    for (i in samples.indices) {
        val x = samples[i]
        // 1. High-pass filter cuts low rumble, AC hum, and wind thump
        val hp = alpha * (prevOutput + x - prevInput)
        prevInput = x
        prevOutput = hp

        // 2. Smooth envelope follower
        val level = abs(hp)
        envelope += if (level > envelope) (level - envelope) * attack else (level - envelope) * release

        // 3. Soft noise gate suppresses background hiss between words
        val gateGain = if (envelope < gateThreshold) {
            (envelope / gateThreshold.coerceAtLeast(0.0001f)).let { it * it }
        } else 1f

        var y = hp * gateGain

        // 4. Dynamic compressor evens out spoken voice loudness
        val absY = abs(y)
        if (absY > compressorThreshold) {
            val excess = absY - compressorThreshold
            val compressed = compressorThreshold + excess / compressorRatio
            y = if (y >= 0f) compressed else -compressed
        }

        samples[i] = y.coerceIn(-0.98f, 0.98f)
    }
}
