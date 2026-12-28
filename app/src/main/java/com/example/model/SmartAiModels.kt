package com.example.model

import java.util.UUID

enum class CaptionStylePreset(
    val label: String,
    val description: String,
) {
    BOLD_VIRAL_POP("Viral Pop", "Active word scales & pops in color"),
    KARAOKE_HIGHLIGHT("Karaoke", "Bright pill sweeps across spoken words"),
    MINIMAL_CLEAN("Minimal", "Crisp clean subtitle with subtle accent"),
    NEON_GLOW("Neon Glow", "Electric glow highlights active word"),
}

enum class CaptionLanguageOption(val label: String, val promptDirective: String) {
    AUTO("Auto", "Detect the spoken language automatically (English, Bengali, Hindi, etc.)."),
    ENGLISH("English", "Transcribe/generate captions in natural English."),
    BENGALI("বাংলা", "Transcribe/generate captions in natural Bengali (বাংলা script)."),
    HINDI("हिन्दी", "Transcribe/generate captions in natural Hindi (देवनागरी script)."),
}

data class CaptionWord(
    val id: String = UUID.randomUUID().toString(),
    val text: String,
    val startMs: Long,
    val endMs: Long,
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(80L)
}

data class CaptionChunk(
    val words: List<CaptionWord>,
    val activeWordId: String?,
)

data class CaptionSettings(
    val words: List<CaptionWord> = emptyList(),
    val style: CaptionStylePreset = CaptionStylePreset.BOLD_VIRAL_POP,
    val font: EditorFontOption = EditorFontOption.BEBAS_NEUE,
    val fontSizeSp: Float = 24f,
    val yNorm: Float = 0.78f,
    val highlightColorArgb: Long = 0xFFFFD60AL,
    val baseColorArgb: Long = 0xFFFFFFFFL,
    val enabledInExport: Boolean = true,
    val language: CaptionLanguageOption = CaptionLanguageOption.AUTO,
) {
    fun visibleChunkAt(timeMs: Long, wordsPerLine: Int = 4): CaptionChunk? {
        if (words.isEmpty()) return null
        val sorted = words.sortedBy { it.startMs }
        val activeIdx = sorted.indexOfFirst { timeMs in it.startMs..it.endMs }
            .takeIf { it >= 0 }
            ?: run {
                // Keep showing the phrase briefly during micro-pauses (< 550ms)
                val lastEndedIdx = sorted.indexOfLast { it.endMs < timeMs && (timeMs - it.endMs) <= 550L }
                if (lastEndedIdx >= 0) lastEndedIdx else return null
            }
        val chunkStart = (activeIdx / wordsPerLine) * wordsPerLine
        val chunkEnd = (chunkStart + wordsPerLine).coerceAtMost(sorted.size)
        val chunkWords = sorted.subList(chunkStart, chunkEnd)
        val exactActive = sorted.getOrNull(activeIdx)?.takeIf { timeMs in it.startMs..it.endMs }
        return CaptionChunk(
            words = chunkWords,
            activeWordId = exactActive?.id,
        )
    }
}

data class SilentRegion(
    val id: String = UUID.randomUUID().toString(),
    val startMs: Long,
    val endMs: Long,
    val source: SilentSource = SilentSource.VIDEO_CLIP,
) {
    val durationMs: Long get() = (endMs - startMs).coerceAtLeast(0L)
}

enum class SilentSource {
    VIDEO_CLIP,
    MUSIC_TRACK,
}

sealed interface CaptionUiState {
    data object Idle : CaptionUiState
    data class Loading(val status: String) : CaptionUiState
    data class Success(val wordCount: Int, val sourceLabel: String) : CaptionUiState
    data class Error(val message: String) : CaptionUiState
}

sealed interface AudioAnalysisState {
    data object Idle : AudioAnalysisState
    data class Analyzing(val status: String) : AudioAnalysisState
    data class Done(val summary: String) : AudioAnalysisState
    data class Error(val message: String) : AudioAnalysisState
}
