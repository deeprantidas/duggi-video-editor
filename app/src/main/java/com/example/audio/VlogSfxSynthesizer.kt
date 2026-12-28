package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.model.SfxPlacement
import com.example.model.VlogSfxType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% on-device synthesized sound effects board for daily vloggers.
 * Zero external audio downloads, zero network calls, zero paid assets.
 */
object VlogSfxSynthesizer {
    private const val PREVIEW_RATE = 44100
    private val previewScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val cache = mutableMapOf<VlogSfxType, FloatArray>()

    fun synthesizePcm(type: VlogSfxType, sampleRate: Int = PREVIEW_RATE): FloatArray {
        val keyRateOk = sampleRate == PREVIEW_RATE
        if (keyRateOk) {
            cache[type]?.let { return it }
        }
        val numSamples = ((type.durationMs / 1000.0) * sampleRate).toInt().coerceAtLeast(512)
        val out = FloatArray(numSamples)
        val rng = Random(type.ordinal * 997 + 42)

        when (type) {
            VlogSfxType.CAMERA_SHUTTER -> {
                var lp = 0f
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val click1 = exp(-t * 110f) * (if (t < 0.045f) 1f else 0f)
                    val t2 = (t - 0.085f).coerceAtLeast(0f)
                    val click2 = if (t >= 0.085f) exp(-t2 * 90f) * 0.85f else 0f
                    val noise = (rng.nextFloat() * 2f - 1f)
                    lp = lp * 0.35f + noise * 0.65f
                    val snap = sin(2.0 * PI * 1850.0 * t).toFloat() * 0.25f * click1
                    out[i] = ((lp * 0.9f + snap) * (click1 + click2)).coerceIn(-0.95f, 0.95f)
                }
            }
            VlogSfxType.WHOOSH -> {
                var lp = 0f
                for (i in 0 until numSamples) {
                    val progress = i.toFloat() / numSamples.toFloat()
                    // Smooth bell envelope rising swiftly then trailing out
                    val env = sin(progress * PI).toFloat().let { it * it }
                    val noise = rng.nextFloat() * 2f - 1f
                    // Sweep low-pass coefficient to create a moving filter swoosh
                    val cutoff = 0.05f + 0.55f * sin(progress * PI).toFloat()
                    lp += (noise - lp) * cutoff
                    val air = sin(2.0 * PI * (180.0 + 480.0 * progress) * (i.toDouble() / sampleRate)).toFloat() * 0.12f
                    out[i] = ((lp * 1.15f + air) * env * 0.85f).coerceIn(-0.95f, 0.95f)
                }
            }
            VlogSfxType.POP_BUBBLE -> {
                var phase = 0.0
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val progress = i.toFloat() / numSamples.toFloat()
                    val freq = 230.0 + 780.0 * progress * progress
                    phase += 2.0 * PI * freq / sampleRate
                    val env = exp(-t * 28f) * sin(min(1f, t / 0.008f) * (PI / 2f)).toFloat()
                    out[i] = (sin(phase).toFloat() * env * 0.9f).coerceIn(-0.95f, 0.95f)
                }
            }
            VlogSfxType.SOFT_DING -> {
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val env = exp(-t * 5.2f) * sin(min(1f, t / 0.005f) * (PI / 2f)).toFloat()
                    val f1 = sin(2.0 * PI * 1046.5 * t).toFloat() * 0.65f
                    val f2 = sin(2.0 * PI * 2093.0 * t).toFloat() * 0.25f * exp(-t * 7.5f)
                    val f3 = sin(2.0 * PI * 3136.0 * t).toFloat() * 0.12f * exp(-t * 11f)
                    out[i] = ((f1 + f2 + f3) * env * 0.85f).coerceIn(-0.95f, 0.95f)
                }
            }
            VlogSfxType.CINEMATIC_BOOM -> {
                var phase = 0.0
                var lp = 0f
                for (i in 0 until numSamples) {
                    val t = i.toFloat() / sampleRate
                    val freq = 140.0 * exp(-t * 4.5f) + 34.0
                    phase += 2.0 * PI * freq / sampleRate
                    val sub = sin(phase).toFloat()
                    val noise = rng.nextFloat() * 2f - 1f
                    lp = lp * 0.92f + noise * 0.08f
                    val env = exp(-t * 2.7f) * sin(min(1f, t / 0.012f) * (PI / 2f)).toFloat()
                    val punch = (sub * 0.85f + lp * 0.6f) * env
                    // Soft saturation for cinematic warmth
                    out[i] = (punch / (1f + kotlin.math.abs(punch) * 0.45f)).coerceIn(-0.95f, 0.95f)
                }
            }
        }

        if (keyRateOk) cache[type] = out
        return out
    }

    fun playPreview(type: VlogSfxType) {
        previewScope.launch {
            val samples = synthesizePcm(type, PREVIEW_RATE)
            val pcm16 = ShortArray(samples.size) { i ->
                (samples[i] * 32767f).toInt().coerceIn(-32768, 32767).toShort()
            }
            var track: AudioTrack? = null
            try {
                val byteLen = pcm16.size * 2
                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_MEDIA)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build(),
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(PREVIEW_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build(),
                    )
                    .setBufferSizeInBytes(byteLen)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
                track.write(pcm16, 0, pcm16.size)
                track.play()
                Thread.sleep(type.durationMs + 120L)
            } catch (_: Exception) {
                // Swallow preview audio errors safely on restricted devices
            } finally {
                try { track?.stop() } catch (_: Exception) {}
                try { track?.release() } catch (_: Exception) {}
            }
        }
    }

    fun mixSfxIntoPcm(
        target: FloatArray,
        placements: List<SfxPlacement>,
        sampleRate: Int,
        gain: Float = 0.85f,
    ) {
        if (placements.isEmpty() || target.isEmpty()) return
        for (p in placements) {
            val startIdx = ((p.startMs.coerceAtLeast(0L) / 1000.0) * sampleRate).toInt()
            if (startIdx >= target.size) continue
            val sfx = synthesizePcm(p.type, sampleRate)
            val count = min(sfx.size, target.size - startIdx)
            for (i in 0 until count) {
                target[startIdx + i] = (target[startIdx + i] + sfx[i] * gain).coerceIn(-0.98f, 0.98f)
            }
        }
    }
}
