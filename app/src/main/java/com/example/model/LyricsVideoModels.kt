package com.example.model

import androidx.compose.ui.graphics.Color
import java.util.UUID
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

data class LyricLine(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(300L)

    fun splitInHalf(): Pair<LyricLine, LyricLine>? {
        val words = text.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        if (words.size < 2) return null
        val midWord = words.size / 2
        val firstText = words.take(midWord).joinToString(" ")
        val secondText = words.drop(midWord).joinToString(" ")
        val midMs = startMs + ((endMs - startMs) * midWord / words.size).coerceAtLeast(300L)
        if (midMs >= endMs - 200L) return null
        return LyricLine(
            id = id,
            text = firstText,
            startMs = startMs,
            endMs = midMs,
        ) to LyricLine(
            text = secondText,
            startMs = midMs,
            endMs = endMs,
        )
    }
}

enum class LyricAnimationStyle(val label: String, val subtitle: String) {
    KARAOKE_SWEEP("Karaoke Sweep", "Smooth word fill"),
    FADE_FLOAT("Fade & Float", "Soft cinematic rise"),
    KINETIC_POP("Beat Bounce", "Scales on music beats"),
    TYPEWRITER_GLOW("Typewriter Glow", "Neon letter reveal"),
    MINIMAL_CENTER_REEL("Minimal Reel", "Centered lyric card"),
}

enum class VisualizerStyle(val label: String) {
    NONE("Off"),
    BAR_EQUALIZER("Bar EQ"),
    CIRCULAR_WAVEFORM("Circle Wave"),
    GLOW_PULSE("Glow Pulse"),
}

enum class LyricsBackgroundMode(val label: String) {
    TIMELINE_MEDIA("Video"),
    GRADIENT("Gradient"),
    BLURRED_PHOTO("Blur Photo"),
}

enum class LyricsGradientPreset(
    val label: String,
    val startArgb: Long,
    val midArgb: Long,
    val endArgb: Long,
) {
    MIDNIGHT_NEON("Midnight", 0xFF0A0F24L, 0xFF1F1147L, 0xFF082032L),
    SUNSET_LOFI("Sunset", 0xFF2D0A31L, 0xFF7B1F42L, 0xFFD9643AL),
    EMERALD_MIST("Emerald", 0xFF071E22L, 0xFF0E4045L, 0xFF1D6F6AL),
    ROYAL_VELVET("Velvet", 0xFF140B29L, 0xFF3E1859L, 0xFF721B65L),
    OBSIDIAN_GOLD("Noir Gold", 0xFF0B0D12L, 0xFF1F1B16L, 0xFF423217L),
}

enum class LyricsLanguageOption(val label: String, val directive: String) {
    AUTO("Auto", "Detect the sung language automatically (supports English, Bengali/বাংলা, Hindi/हिन्दी, or mixed lyrics) and preserve its native script."),
    ENGLISH("English", "Transcribe sung lyrics accurately in English."),
    BENGALI("বাংলা", "Transcribe sung Bengali lyrics accurately in native Bengali script (বাংলা). Keep exact poetic spelling."),
    HINDI("हिन्दी", "Transcribe sung Hindi lyrics accurately in native Devanagari script (हिन्दी). Keep exact poetic spelling."),
}

sealed class LyricsDecodeUiState {
    data object Idle : LyricsDecodeUiState()
    data class Loading(val status: String) : LyricsDecodeUiState()
    data class Success(val lineCount: Int, val sourceLabel: String) : LyricsDecodeUiState()
    data class Error(val message: String) : LyricsDecodeUiState()
}

data class LyricsVideoSettings(
    val lines: List<LyricLine> = emptyList(),
    val language: LyricsLanguageOption = LyricsLanguageOption.AUTO,
    val style: LyricAnimationStyle = LyricAnimationStyle.KARAOKE_SWEEP,
    val font: EditorFontOption = EditorFontOption.NOTO_BENGALI,
    val fontSizeSp: Float = 24f,
    val textColorArgb: Long = 0xFFFFFFFFL,
    val highlightColorArgb: Long = 0xFF00E5FFL,
    val showOutline: Boolean = true,
    val showShadow: Boolean = true,
    val yNorm: Float = 0.56f,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.NONE,
    val visualizerColorArgb: Long = 0xFF00E5FFL,
    val bgMode: LyricsBackgroundMode = LyricsBackgroundMode.TIMELINE_MEDIA,
    val gradientPreset: LyricsGradientPreset = LyricsGradientPreset.MIDNIGHT_NEON,
    val bgPhotoUri: String? = null,
    val bgBlurDp: Float = 14f,
    val bgDimmer: Float = 0.35f,
    val enabledInExport: Boolean = true,
) {
    fun activeLineAt(timeMs: Long): LyricLine? =
        lines.firstOrNull { timeMs in it.startMs..it.endMs }

    fun activeLineIndexAt(timeMs: Long): Int =
        lines.indexOfFirst { timeMs in it.startMs..it.endMs }

    companion object {
        val recommendedFonts: List<EditorFontOption> = listOf(
            EditorFontOption.NOTO_BENGALI,
            EditorFontOption.HIND_SILIGURI,
            EditorFontOption.BALOO_DA_2,
            EditorFontOption.POPPINS,
            EditorFontOption.PLAYFAIR,
            EditorFontOption.PACIFICO,
            EditorFontOption.NOTO_HINDI,
            EditorFontOption.MONTSERRAT,
            EditorFontOption.BEBAS_NEUE,
        )

        val textSwatches: List<Long> = listOf(
            0xFFFFFFFFL,
            0xFFFFE5B4L,
            0xFFE2E8F0L,
            0xFFFFD60AL,
            0xFF00E5FFL,
            0xFFFF6B9DL,
        )

        val highlightSwatches: List<Long> = listOf(
            0xFF00E5FFL,
            0xFFFFD60AL,
            0xFFFF4D6DL,
            0xFF2CE59BL,
            0xFFA78BFAL,
            0xFFFF9F1CL,
        )
    }
}

object LyricsImportParser {

    private val lrcLineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:[.:](\d{1,3}))?](.*)""")
    private val srtTimeRegex = Regex(
        """(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})\s*-->\s*(\d{1,2}):(\d{2}):(\d{2})[,.](\d{1,3})""",
    )

    fun parseImportedText(raw: String, totalDurationMs: Long): List<LyricLine> {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return emptyList()
        val lrc = parseLrc(trimmed, totalDurationMs)
        if (lrc.isNotEmpty()) return lrc
        val srt = parseSrt(trimmed, totalDurationMs)
        if (srt.isNotEmpty()) return srt
        return parsePlainLyrics(trimmed, totalDurationMs)
    }

    fun parseLrc(raw: String, totalDurationMs: Long): List<LyricLine> {
        val entries = mutableListOf<Pair<Long, String>>()
        raw.lineSequence().forEach { line ->
            val match = lrcLineRegex.find(line.trim()) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracRaw = match.groupValues[3]
            val msPart = when (fracRaw.length) {
                0 -> 0L
                1 -> (fracRaw.toLongOrNull() ?: 0L) * 100L
                2 -> (fracRaw.toLongOrNull() ?: 0L) * 10L
                else -> fracRaw.take(3).toLongOrNull() ?: 0L
            }
            val lyric = match.groupValues[4].trim()
            if (lyric.isNotEmpty()) {
                entries.add((min * 60_000L + sec * 1000L + msPart) to lyric)
            }
        }
        if (entries.isEmpty()) return emptyList()
        val sorted = entries.sortedBy { it.first }
        return sorted.mapIndexed { idx, (startMs, text) ->
            val nextStart = sorted.getOrNull(idx + 1)?.first ?: (startMs + 3500L).coerceAtLeast(totalDurationMs)
            val endMs = max(startMs + 600L, nextStart - 40L)
            LyricLine(text = text, startMs = startMs, endMs = endMs)
        }
    }

    fun parseSrt(raw: String, totalDurationMs: Long): List<LyricLine> {
        val blocks = raw.replace("\r\n", "\n").split(Regex("\n\\s*\n"))
        val result = mutableListOf<LyricLine>()
        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            val timeLineIdx = lines.indexOfFirst { srtTimeRegex.containsMatchIn(it) }
            if (timeLineIdx < 0) continue
            val m = srtTimeRegex.find(lines[timeLineIdx]) ?: continue
            val startMs = toMs(m.groupValues[1], m.groupValues[2], m.groupValues[3], m.groupValues[4])
            val endMs = toMs(m.groupValues[5], m.groupValues[6], m.groupValues[7], m.groupValues[8])
            val text = lines.drop(timeLineIdx + 1).joinToString(" ").trim()
            if (text.isNotEmpty()) {
                result.add(
                    LyricLine(
                        text = text,
                        startMs = startMs.coerceAtLeast(0L),
                        endMs = max(startMs + 500L, endMs.coerceAtMost(totalDurationMs.coerceAtLeast(endMs))),
                    ),
                )
            }
        }
        return result.sortedBy { it.startMs }
    }

    fun parsePlainLyrics(raw: String, totalDurationMs: Long): List<LyricLine> {
        val lines = raw.lineSequence()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .toList()
        if (lines.isEmpty()) return emptyList()
        val safeTotal = totalDurationMs.coerceAtLeast(lines.size * 2200L)
        val perLine = (safeTotal / lines.size).coerceIn(1500L, 4500L)
        var cursor = 0L
        return lines.map { text ->
            val start = cursor
            val end = (cursor + perLine - 80L).coerceAtLeast(start + 800L)
            cursor += perLine
            LyricLine(text = text, startMs = start, endMs = end)
        }
    }

    private fun toMs(h: String, m: String, s: String, ms: String): Long {
        val hh = h.toLongOrNull() ?: 0L
        val mm = m.toLongOrNull() ?: 0L
        val ss = s.toLongOrNull() ?: 0L
        val frac = ms.padEnd(3, '0').take(3).toLongOrNull() ?: 0L
        return hh * 3_600_000L + mm * 60_000L + ss * 1000L + frac
    }
}

data class VisualizerFrame(
    val bars: FloatArray,
    val bassEnergy: Float,
    val beatPulse: Float,
)

/**
 * Deterministic audio-reactive visualizer frame driven by real extracted PCM waveform peaks
 * and Beat Markers. Works identically in live Compose preview and frame-accurate MP4 export
 * with zero runtime mic permission and zero external APIs.
 */
fun computeVisualizerFrame(
    playheadMs: Long,
    totalDurationMs: Long,
    audioTrack: AudioTrack?,
    beatMarkersMs: List<Long>,
    barCount: Int = 24,
): VisualizerFrame {
    val tSec = playheadMs / 1000.0
    val nearestBeatDelta = beatMarkersMs.minOfOrNull { abs(it - playheadMs) } ?: 9999L
    val beatPulse = if (nearestBeatDelta < 220L) {
        (1f - nearestBeatDelta / 220f).coerceIn(0f, 1f)
    } else 0f

    val peaks = audioTrack?.waveformPeaks.orEmpty()
    val baseEnergy = if (peaks.isNotEmpty() && audioTrack != null) {
        val rel = (playheadMs - audioTrack.startOnTimelineMs).coerceAtLeast(0L)
        val dur = audioTrack.durationMs.coerceAtLeast(1000L)
        val frac = (rel.toFloat() / dur.toFloat()).coerceIn(0f, 0.999f)
        val idx = (frac * peaks.size).toInt().coerceIn(0, peaks.lastIndex)
        (peaks[idx] * 0.85f + 0.15f).coerceIn(0.12f, 1f)
    } else {
        val fall = (playheadMs.toFloat() / totalDurationMs.coerceAtLeast(1000L).toFloat())
        (0.42f + 0.25f * sin(tSec * 4.5 + fall * PI).toFloat()).coerceIn(0.18f, 0.85f)
    }

    val bars = FloatArray(barCount) { i ->
        val norm = i.toFloat() / (barCount - 1).coerceAtLeast(1).toFloat()
        val arch = 1f - abs(norm - 0.5f) * 1.15f
        val waveA = 0.5f + 0.5f * sin(tSec * (6.2 + (i % 5) * 1.15) + i * 0.62).toFloat()
        val waveB = 0.5f + 0.5f * cos(tSec * (3.9 + (i % 3) * 0.9) - i * 0.43).toFloat()
        val raw = baseEnergy * (0.45f + 0.55f * (waveA * 0.6f + waveB * 0.4f)) * arch + beatPulse * 0.35f
        raw.coerceIn(0.08f, 1f)
    }
    val bass = (baseEnergy * 0.7f + beatPulse * 0.55f).coerceIn(0.08f, 1f)
    return VisualizerFrame(bars = bars, bassEnergy = bass, beatPulse = beatPulse)
}

fun LyricsGradientPreset.toColors(): List<Color> = listOf(
    Color(startArgb),
    Color(midArgb),
    Color(endArgb),
)
