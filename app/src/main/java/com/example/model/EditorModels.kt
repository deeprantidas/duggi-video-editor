package com.example.model

import androidx.annotation.DrawableRes
import androidx.compose.ui.graphics.Color
import java.util.UUID

enum class AspectRatioPreset(
    val label: String,
    val subtitle: String,
    val ratio: Float,
    val exportWidth: Int,
    val exportHeight: Int,
) {
    RATIO_16_9("16:9", "YouTube / Daily Vlog", 16f / 9f, 1280, 720),
    RATIO_9_16("9:16", "YouTube Shorts / Reels / Lyrical Video", 9f / 16f, 720, 1280),
    RATIO_4_5("4:5", "Facebook / Instagram Feed", 4f / 5f, 720, 900),
    RATIO_1_1("1:1", "Square / Collage", 1f, 720, 720),
}

enum class EditorTab(val label: String) {
    MEDIA("Media"),
    CROP("Crop"),
    COLLAGE("Collage"),
    SPEED("Speed"),
    MASK("Mask"),
    EFFECTS("Effects"),
    MUSIC("Music"),
    STICKERS("Stickers"),
    TEXT("Text"),
    CAPTIONS("Captions"),
    VLOG_KIT("Vlog Kit"),
    LYRICS_VIDEO("Lyrics"),
}

enum class MediaKind {
    VIDEO,
    PHOTO,
}

sealed class ClipSource {
    data class DeviceUri(
        val uriString: String,
        val displayName: String,
    ) : ClipSource()

    data class SampleDrawable(
        @DrawableRes val resId: Int,
        val displayName: String,
    ) : ClipSource()

    val label: String
        get() = when (this) {
            is DeviceUri -> displayName
            is SampleDrawable -> displayName
        }
}

data class CropSettings(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
    val rotationDeg: Int = 0,
    val flipH: Boolean = false,
    val flipV: Boolean = false,
) {
    val isDefault: Boolean
        get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f &&
            rotationDeg % 360 == 0 && !flipH && !flipV

    fun normalized(): CropSettings {
        val minSpan = 0.15f
        val l = left.coerceIn(0f, 1f - minSpan)
        val t = top.coerceIn(0f, 1f - minSpan)
        val r = right.coerceIn(l + minSpan, 1f)
        val b = bottom.coerceIn(t + minSpan, 1f)
        return copy(
            left = l,
            top = t,
            right = r,
            bottom = b,
            rotationDeg = ((rotationDeg % 360) + 360) % 360,
        )
    }
}

enum class FilterPreset(
    val label: String,
    val matrix: FloatArray,
    val previewTint: Long,
) {
    NONE(
        label = "Normal",
        matrix = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFF8A94A6,
    ),
    CLARENDON(
        label = "Clarendon",
        matrix = composeInstaMatrix(
            brightness = 0.03f,
            contrast = 1.22f,
            saturation = 1.26f,
            rScale = 0.98f,
            gScale = 1.02f,
            bScale = 1.08f,
            bBias = 4f,
        ),
        previewTint = 0xFF56CCF2,
    ),
    JUNO(
        label = "Juno",
        matrix = composeInstaMatrix(
            brightness = 0.05f,
            contrast = 1.18f,
            saturation = 1.38f,
            rScale = 1.06f,
            gScale = 1.02f,
            bScale = 0.94f,
            rBias = 5f,
            gBias = 2f,
        ),
        previewTint = 0xFFFFB74D,
    ),
    LARK(
        label = "Lark",
        matrix = composeInstaMatrix(
            brightness = 0.08f,
            contrast = 0.94f,
            saturation = 1.06f,
            rScale = 0.94f,
            gScale = 1.05f,
            bScale = 1.06f,
        ),
        previewTint = 0xFF64DFDF,
    ),
    GINGHAM(
        label = "Gingham",
        matrix = composeInstaMatrix(
            brightness = 0.05f,
            contrast = 0.88f,
            saturation = 0.78f,
            sepia = 0.14f,
            hueRotateDeg = -10f,
        ),
        previewTint = 0xFFD8D0E3,
    ),
    VALENCIA(
        label = "Valencia",
        matrix = composeInstaMatrix(
            brightness = 0.08f,
            contrast = 1.08f,
            saturation = 1.12f,
            sepia = 0.12f,
            rScale = 1.04f,
            gScale = 1.01f,
            bScale = 0.92f,
        ),
        previewTint = 0xFFF4B961,
    ),
    REYES(
        label = "Reyes",
        matrix = composeInstaMatrix(
            brightness = 0.10f,
            contrast = 0.84f,
            saturation = 0.72f,
            sepia = 0.24f,
        ),
        previewTint = 0xFFD7BFAE,
    ),
    MOON(
        label = "Moon",
        matrix = composeInstaMatrix(
            brightness = 0.06f,
            contrast = 1.26f,
            grayscale = 1.0f,
        ),
        previewTint = 0xFFB0BEC5,
    ),
    ADEN(
        label = "Aden",
        matrix = composeInstaMatrix(
            brightness = 0.11f,
            contrast = 0.88f,
            saturation = 0.82f,
            hueRotateDeg = -14f,
            rScale = 1.03f,
            bScale = 0.97f,
        ),
        previewTint = 0xFFEBB4AA,
    ),
    LO_FI(
        label = "Lo-Fi",
        matrix = composeInstaMatrix(
            brightness = -0.02f,
            contrast = 1.34f,
            saturation = 1.32f,
        ),
        previewTint = 0xFFFF6B6B,
    ),
    X_PRO_II(
        label = "X-Pro II",
        matrix = composeInstaMatrix(
            brightness = -0.02f,
            contrast = 1.24f,
            saturation = 1.26f,
            sepia = 0.22f,
            rScale = 1.05f,
            bScale = 0.90f,
        ),
        previewTint = 0xFFD98A36,
    ),
    SLUMBER(
        label = "Slumber",
        matrix = composeInstaMatrix(
            brightness = 0.06f,
            contrast = 0.92f,
            saturation = 0.68f,
            sepia = 0.10f,
            rScale = 1.02f,
            bScale = 0.92f,
        ),
        previewTint = 0xFFC5A880,
    ),
    VINTAGE(
        label = "Vintage",
        matrix = floatArrayOf(
            0.95f, 0.25f, 0.10f, 0f, 10f,
            0.12f, 0.88f, 0.12f, 0f, 6f,
            0.05f, 0.18f, 0.72f, 0f, -4f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFFD97706,
    ),
    WARM(
        label = "Warm",
        matrix = floatArrayOf(
            1.18f, 0f, 0f, 0f, 14f,
            0f, 1.05f, 0f, 0f, 6f,
            0f, 0f, 0.85f, 0f, -10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFFFFB703,
    ),
    COOL(
        label = "Cool",
        matrix = floatArrayOf(
            0.88f, 0f, 0f, 0f, -8f,
            0f, 1.04f, 0f, 0f, 4f,
            0f, 0f, 1.22f, 0f, 14f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFF38BDF8,
    ),
    NOIR(
        label = "B&W",
        matrix = floatArrayOf(
            0.35f, 0.59f, 0.11f, 0f, -8f,
            0.35f, 0.59f, 0.11f, 0f, -8f,
            0.35f, 0.59f, 0.11f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFFCBD5E1,
    ),
    CINEMA(
        label = "Cinematic",
        matrix = floatArrayOf(
            1.12f, 0f, 0f, 0f, -12f,
            0f, 1.05f, 0f, 0f, -5f,
            0f, 0f, 1.18f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFF00B4D8,
    ),
    VIVID(
        label = "Vibrant",
        matrix = floatArrayOf(
            1.28f, -0.10f, -0.10f, 0f, 6f,
            -0.10f, 1.28f, -0.10f, 0f, 6f,
            -0.10f, -0.10f, 1.28f, 0f, 6f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFFFF6B6B,
    ),
    NEON(
        label = "Cyber",
        matrix = floatArrayOf(
            1.22f, 0f, 0.24f, 0f, -12f,
            0f, 1.08f, 0.10f, 0f, -8f,
            0.16f, 0.08f, 1.35f, 0f, 10f,
            0f, 0f, 0f, 1f, 0f,
        ),
        previewTint = 0xFFE879F9,
    );

    fun blendedMatrix(intensity: Float): FloatArray {
        val t = intensity.coerceIn(0f, 1f)
        val identity = NONE.matrix
        return FloatArray(20) { i ->
            identity[i] + (matrix[i] - identity[i]) * t
        }
    }
}

data class VideoClip(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val source: ClipSource,
    val kind: MediaKind,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val crop: CropSettings = CropSettings(),
    val speed: SpeedSettings = SpeedSettings(),
    val mask: MaskSettings = MaskSettings(),
    val opacity: Float = 1f,
    val keyframes: List<KeyframePoint> = emptyList(),
    val thumbnailResId: Int? = null,
) {
    val rawTrimDurationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(300L)

    val durationMs: Long
        get() = (rawTrimDurationMs / speed.averageSpeed()).toLong().coerceAtLeast(300L)
}

enum class CollageLayout(val label: String, val slotCount: Int) {
    NONE("Single", 1),
    SPLIT_SIDE_BY_SIDE("2 Side", 2),
    SPLIT_TOP_BOTTOM("2 Stack", 2),
    GRID_3("3 Grid", 3),
    GRID_4("4 Grid", 4),
}

data class CollageSlot(
    val index: Int,
    val source: ClipSource? = null,
    val kind: MediaKind = MediaKind.PHOTO,
    val videoDurationMs: Long = 6000L,
    val crop: CropSettings = CropSettings(),
)

data class CollageSettings(
    val layout: CollageLayout = CollageLayout.NONE,
    val borderThicknessDp: Float = 4f,
    val borderColorArgb: Long = 0xFF0B0D12,
    val cornerRadiusDp: Float = 14f,
    val durationMs: Long = 8000L,
    val slots: List<CollageSlot> = List(4) { CollageSlot(index = it) },
) {
    val isActive: Boolean
        get() = layout != CollageLayout.NONE
}

data class AudioTrack(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val uriString: String,
    val sourceDurationMs: Long,
    val trimStartMs: Long = 0L,
    val trimEndMs: Long = sourceDurationMs,
    val startOnTimelineMs: Long = 0L,
    val volume: Float = 0.85f,
    val fadeIn: Boolean = false,
    val fadeOut: Boolean = true,
    val waveformPeaks: List<Float> = emptyList(),
) {
    val durationMs: Long
        get() = (trimEndMs - trimStartMs).coerceAtLeast(300L)
}

enum class TextStylePreset(val label: String) {
    BOLD_PILL("Pill"),
    NEON_GLOW("Neon"),
    CLEAN("Clean"),
    CINEMA_TAG("Cinema"),
}

sealed class OverlayItem {
    abstract val id: String
    abstract val xNorm: Float
    abstract val yNorm: Float
    abstract val scale: Float
    abstract val rotationDeg: Float
    abstract val opacity: Float
    abstract val startMs: Long
    abstract val endMs: Long
    abstract val keyframes: List<KeyframePoint>
    abstract val mask: MaskSettings
    abstract val label: String

    data class TextOverlay(
        override val id: String = UUID.randomUUID().toString(),
        val text: String,
        val font: EditorFontOption = EditorFontOption.BEBAS_NEUE,
        val fontSizeSp: Float = 24f,
        val colorArgb: Long = 0xFFFFFFFFL,
        val showBackground: Boolean = true,
        val bgColorArgb: Long = 0xCC0B0D12L,
        val showOutline: Boolean = false,
        val outlineColorArgb: Long = 0xFF000000L,
        val outlineWidthDp: Float = 3.5f,
        val showShadow: Boolean = true,
        val useGoldGradient: Boolean = false,
        val isNeonGradient: Boolean = false,
        val glowColorArgb: Long? = null,
        val glowRadiusDp: Float = 0f,
        val alignment: OverlayTextAlign = OverlayTextAlign.CENTER,
        val animation: TextEntranceAnimation = TextEntranceAnimation.POP,
        val stylePreset: TextStylePreset = TextStylePreset.BOLD_PILL,
        override val xNorm: Float = 0.5f,
        override val yNorm: Float = 0.72f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f,
        override val opacity: Float = 1f,
        override val startMs: Long = 0L,
        override val endMs: Long = 4000L,
        override val keyframes: List<KeyframePoint> = emptyList(),
        override val mask: MaskSettings = MaskSettings(),
    ) : OverlayItem() {
        override val label: String get() = text.ifBlank { "Text" }
    }

    data class StickerOverlay(
        override val id: String = UUID.randomUUID().toString(),
        val symbol: String,
        val caption: String,
        val accentArgb: Long = 0xFF00E5FFL,
        val category: StickerCategory = StickerCategory.EMOJIS,
        val isBadgeStyle: Boolean = false,
        val customImageUri: String? = null,
        override val xNorm: Float = 0.5f,
        override val yNorm: Float = 0.35f,
        override val scale: Float = 1f,
        override val rotationDeg: Float = 0f,
        override val opacity: Float = 1f,
        override val startMs: Long = 0L,
        override val endMs: Long = 4000L,
        override val keyframes: List<KeyframePoint> = emptyList(),
        override val mask: MaskSettings = MaskSettings(),
    ) : OverlayItem() {
        override val label: String
            get() = when {
                customImageUri != null -> "Image Sticker"
                caption.isNotBlank() -> "$symbol $caption"
                else -> symbol
            }
    }
}

sealed class SelectedElement {
    data class Clip(val clipId: String) : SelectedElement()
    data object Audio : SelectedElement()
    data class Overlay(val overlayId: String) : SelectedElement()
    data class Slot(val slotIndex: Int) : SelectedElement()
}

data class EditorSnapshot(
    val aspectRatio: AspectRatioPreset,
    val clips: List<VideoClip>,
    val collage: CollageSettings,
    val audioTrack: AudioTrack?,
    val voiceOverTrack: VoiceOverTrack?,
    val audioPolish: AudioPolishSettings,
    val originalVolume: Float,
    val filterPreset: FilterPreset,
    val filterIntensity: Float,
    val effects: EffectAdjustments,
    val colorGrading: ColorGradingState,
    val overlays: List<OverlayItem>,
    val beatMarkersMs: List<Long>,
    val silentRegions: List<SilentRegion>,
    val captions: CaptionSettings,
    val lyricsVideo: LyricsVideoSettings,
)

sealed class ExportState {
    data object Idle : ExportState()
    data class Exporting(val progress: Float, val status: String) : ExportState()
    data class Completed(
        val uriString: String,
        val fileName: String,
        val sizeLabel: String,
        val resolution: String,
        val includedAudio: Boolean,
    ) : ExportState()
    data class Error(val message: String) : ExportState()
}

data class EditorUiState(
    val aspectRatio: AspectRatioPreset = AspectRatioPreset.RATIO_9_16,
    val activeTab: EditorTab = EditorTab.MEDIA,
    val clips: List<VideoClip> = emptyList(),
    val collage: CollageSettings = CollageSettings(),
    val activeCollageSlot: Int = 0,
    val audioTrack: AudioTrack? = null,
    val voiceOverTrack: VoiceOverTrack? = null,
    val audioPolish: AudioPolishSettings = AudioPolishSettings(),
    val isDuckingActive: Boolean = false,
    val activeDraftId: String = UUID.randomUUID().toString(),
    val activeDraftTitle: String = "Midnight Reel",
    val lastAutoSavedMs: Long? = null,
    val lastCloudSavedMs: Long? = null,
    val isSavingToCloud: Boolean = false,
    val originalVolume: Float = 0.85f,
    val isMuted: Boolean = false,
    val filterPreset: FilterPreset = FilterPreset.NONE,
    val filterIntensity: Float = 1f,
    val effects: EffectAdjustments = EffectAdjustments(),
    val colorGrading: ColorGradingState = ColorGradingState(),
    val savedLuts: List<SavedLutPreset> = BuiltInLutPresets.metadata,
    val selectedStickerCategory: StickerCategory = StickerCategory.EMOJIS,
    val overlays: List<OverlayItem> = emptyList(),
    val selectedElement: SelectedElement? = null,
    val playheadMs: Long = 0L,
    val isPlaying: Boolean = false,
    val timelineZoom: Float = 1f,
    val beatMarkersMs: List<Long> = emptyList(),
    val estimatedBpm: Int = 0,
    val snapToBeat: Boolean = true,
    val silentRegions: List<SilentRegion> = emptyList(),
    val sfxPlacements: List<SfxPlacement> = emptyList(),
    val channelHandle: String = "",
    val captions: CaptionSettings = CaptionSettings(),
    val captionUiState: CaptionUiState = CaptionUiState.Idle,
    val lyricsVideo: LyricsVideoSettings = LyricsVideoSettings(),
    val lyricsDecodeState: LyricsDecodeUiState = LyricsDecodeUiState.Idle,
    val tapSyncActive: Boolean = false,
    val tapSyncIndex: Int = 0,
    val audioAnalysisState: AudioAnalysisState = AudioAnalysisState.Idle,
    val showExportSheet: Boolean = false,
    val selectedExportPreset: PlatformExportPreset = PlatformExportPreset.REELS_SHORTS,
    val includeExportWatermark: Boolean = false,
    val customExportWidth: Int? = null,
    val customExportHeight: Int? = null,
    val canUndo: Boolean = false,
    val canRedo: Boolean = false,
    val exportState: ExportState = ExportState.Idle,
    val toastMessage: String? = null,
) {
    val totalDurationMs: Long
        get() = if (collage.isActive) {
            collage.durationMs
        } else {
            clips.sumOf { it.durationMs }.coerceAtLeast(1000L)
        }

    val activeClipIndex: Int
        get() {
            if (clips.isEmpty()) return -1
            var acc = 0L
            clips.forEachIndexed { index, clip ->
                val end = acc + clip.durationMs
                if (playheadMs < end) return index
                acc = end
            }
            return clips.lastIndex
        }

    val activeClipStartMs: Long
        get() {
            val idx = activeClipIndex
            if (idx <= 0) return 0L
            var acc = 0L
            for (i in 0 until idx) acc += clips[i].durationMs
            return acc
        }

    val activeClip: VideoClip?
        get() {
            val idx = activeClipIndex
            return if (idx in clips.indices) clips[idx] else null
        }

    val selectedClip: VideoClip?
        get() = (selectedElement as? SelectedElement.Clip)?.let { sel ->
            clips.find { it.id == sel.clipId }
        } ?: activeClip

    val selectedOverlay: OverlayItem?
        get() = (selectedElement as? SelectedElement.Overlay)?.let { sel ->
            overlays.find { it.id == sel.overlayId }
        }

    val activeCropTarget: CropSettings
        get() = if (collage.isActive) {
            collage.slots.getOrNull(activeCollageSlot)?.crop ?: CropSettings()
        } else {
            selectedClip?.crop ?: CropSettings()
        }

    val activeMaskTarget: MaskSettings
        get() = selectedOverlay?.mask ?: selectedClip?.mask ?: MaskSettings()

    val activeSpeedTarget: SpeedSettings
        get() = selectedClip?.speed ?: SpeedSettings()

    val canKeyframeSelected: Boolean
        get() = selectedOverlay != null || (!collage.isActive && selectedClip != null)

    val selectedLocalTimeMs: Long
        get() {
            val ov = selectedOverlay
            if (ov != null) return (playheadMs - ov.startMs).coerceIn(0L, (ov.endMs - ov.startMs).coerceAtLeast(1L))
            val clip = selectedClip ?: return 0L
            var acc = 0L
            for (c in clips) {
                if (c.id == clip.id) break
                acc += c.durationMs
            }
            return (playheadMs - acc).coerceIn(0L, clip.durationMs)
        }

    val selectedKeyframes: List<KeyframePoint>
        get() = selectedOverlay?.keyframes ?: selectedClip?.keyframes ?: emptyList()

    val hasKeyframeAtPlayhead: Boolean
        get() {
            val local = selectedLocalTimeMs
            return selectedKeyframes.any { kotlin.math.abs(it.timeMs - local) <= 180L }
        }

    val activeSpeedEasing: KeyframeEasing
        get() {
            val local = selectedLocalTimeMs
            return selectedKeyframes.minByOrNull { kotlin.math.abs(it.timeMs - local) }?.easing
                ?: KeyframeEasing.EASE_IN_OUT
        }

    val activeSelectedOpacity: Float
        get() = selectedOverlay?.opacity ?: selectedClip?.opacity ?: 1f

    fun snapMsToBeat(rawMs: Long, thresholdMs: Long = 170L): Long {
        if (!snapToBeat || beatMarkersMs.isEmpty()) return rawMs
        val nearest = beatMarkersMs.minByOrNull { kotlin.math.abs(it - rawMs) } ?: return rawMs
        return if (kotlin.math.abs(nearest - rawMs) <= thresholdMs) nearest else rawMs
    }

    fun toSnapshot(): EditorSnapshot = EditorSnapshot(
        aspectRatio = aspectRatio,
        clips = clips,
        collage = collage,
        audioTrack = audioTrack,
        voiceOverTrack = voiceOverTrack,
        audioPolish = audioPolish,
        originalVolume = originalVolume,
        filterPreset = filterPreset,
        filterIntensity = filterIntensity,
        effects = effects,
        colorGrading = colorGrading,
        overlays = overlays,
        beatMarkersMs = beatMarkersMs,
        silentRegions = silentRegions,
        captions = captions,
        lyricsVideo = lyricsVideo,
    )
}

fun formatTimecode(ms: Long): String {
    val safe = ms.coerceAtLeast(0L)
    val totalSeconds = safe / 1000L
    val minutes = totalSeconds / 60L
    val seconds = totalSeconds % 60L
    val tenths = (safe % 1000L) / 100L
    return "%02d:%02d.%d".format(minutes, seconds, tenths)
}

fun Color.toArgbLong(): Long {
    val a = (alpha * 255f).toInt().coerceIn(0, 255)
    val r = (red * 255f).toInt().coerceIn(0, 255)
    val g = (green * 255f).toInt().coerceIn(0, 255)
    val b = (blue * 255f).toInt().coerceIn(0, 255)
    return ((a.toLong() shl 24) or (r.toLong() shl 16) or (g.toLong() shl 8) or b.toLong())
}
