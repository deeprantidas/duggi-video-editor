package com.example.model

import java.util.UUID

enum class AppDestination {
    SPLASH,
    HOME,
    EDITOR,
}

enum class QuickStartWorkflow(
    val title: String,
    val subtitle: String,
    val badge: String,
    val aspectRatio: AspectRatioPreset,
    val initialTab: EditorTab,
) {
    DAILY_VLOG(
        title = "Daily Vlog",
        subtitle = "Date stamp & Vlog Kit ready",
        badge = "16:9",
        aspectRatio = AspectRatioPreset.RATIO_16_9,
        initialTab = EditorTab.VLOG_KIT,
    ),
    LYRICAL_VIDEO(
        title = "Lyrical Video",
        subtitle = "Gradient & visualizer ready",
        badge = "9:16",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        initialTab = EditorTab.LYRICS_VIDEO,
    ),
    PHOTO_COLLAGE(
        title = "Photo / Video Collage",
        subtitle = "Split-screen grid selector",
        badge = "2×2",
        aspectRatio = AspectRatioPreset.RATIO_1_1,
        initialTab = EditorTab.COLLAGE,
    ),
    REELS_SHORTS(
        title = "Reels / Shorts Edit",
        subtitle = "Fast vertical timeline cuts",
        badge = "9:16",
        aspectRatio = AspectRatioPreset.RATIO_9_16,
        initialTab = EditorTab.MEDIA,
    ),
}

data class BrandStyleTemplate(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val subtitle: String,
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val filterPreset: FilterPreset = FilterPreset.NONE,
    val filterIntensity: Float = 0.8f,
    val font: EditorFontOption = EditorFontOption.POPPINS,
    val channelHandle: String = "",
    val includeWatermark: Boolean = false,
    val lyricAnimationStyle: LyricAnimationStyle = LyricAnimationStyle.KARAOKE_SWEEP,
    val visualizerStyle: VisualizerStyle = VisualizerStyle.NONE,
    val gradientPreset: LyricsGradientPreset = LyricsGradientPreset.MIDNIGHT_NEON,
    val accentArgb: Long = 0xFF00E5FFL,
    val isBuiltIn: Boolean = false,
)

object HomeTemplateCatalog {
    fun builtInTemplates(): List<BrandStyleTemplate> = listOf(
        BrandStyleTemplate(
            id = "builtin_cozy_vlog",
            name = "Cozy Daily Vlog",
            subtitle = "16:9 · Warm filter · Poppins",
            aspectRatio = AspectRatioPreset.RATIO_16_9,
            filterPreset = FilterPreset.WARM,
            filterIntensity = 0.72f,
            font = EditorFontOption.POPPINS,
            accentArgb = 0xFFFFB703L,
            isBuiltIn = true,
        ),
        BrandStyleTemplate(
            id = "builtin_neon_lyric",
            name = "Neon Lyric Reel",
            subtitle = "9:16 · Karaoke · Bar EQ",
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            filterPreset = FilterPreset.CINEMA,
            filterIntensity = 0.65f,
            font = EditorFontOption.HIND_SILIGURI,
            lyricAnimationStyle = LyricAnimationStyle.KARAOKE_SWEEP,
            visualizerStyle = VisualizerStyle.BAR_EQUALIZER,
            gradientPreset = LyricsGradientPreset.MIDNIGHT_NEON,
            accentArgb = 0xFF9B72FFL,
            isBuiltIn = true,
        ),
        BrandStyleTemplate(
            id = "builtin_clean_reel",
            name = "Clean Creator Cut",
            subtitle = "9:16 · Vibrant · Zero watermark",
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            filterPreset = FilterPreset.VIVID,
            filterIntensity = 0.6f,
            font = EditorFontOption.BEBAS_NEUE,
            includeWatermark = false,
            accentArgb = 0xFF00E5FFL,
            isBuiltIn = true,
        ),
    )
}
