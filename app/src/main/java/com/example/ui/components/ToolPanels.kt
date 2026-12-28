package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Flip
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NoiseAware
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Texture
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.VideoCameraFront
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Crop
import androidx.compose.material.icons.outlined.EmojiEmotions
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.PermMedia
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.TextFields
import androidx.compose.material.icons.filled.PermMedia
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.SampleMediaItem
import com.example.data.StickerAsset
import com.example.data.StudioCatalog
import com.example.model.AspectRatioPreset
import com.example.model.CaptionLanguageOption
import com.example.model.CaptionStylePreset
import com.example.model.ClipSource
import com.example.model.CollageLayout
import com.example.model.ColorWheelValue
import com.example.model.EditorFontOption
import com.example.model.EditorTab
import com.example.model.EditorUiState
import com.example.model.EffectAdjustments
import com.example.model.FilterPreset
import com.example.model.KeyframeEasing
import com.example.model.MaskSettings
import com.example.model.MaskShape
import com.example.model.MediaKind
import com.example.model.OverlayItem
import com.example.model.SpeedCurvePreset
import com.example.model.StickerCategory
import com.example.model.LyricAnimationStyle
import com.example.model.LyricsBackgroundMode
import com.example.model.LyricsGradientPreset
import com.example.model.LyricsLanguageOption
import com.example.model.TextStylePreset
import com.example.model.VisualizerStyle
import com.example.model.VlogSfxType
import com.example.model.VoiceTexturePreset
import com.example.ui.theme.EmeraldReady
import com.example.model.formatTimecode
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

@Composable
fun ActiveToolPanel(
    state: EditorUiState,
    onPickVisualMedia: () -> Unit,
    onAddSample: (SampleMediaItem) -> Unit,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onResetCrop: () -> Unit,
    onSelectCollageLayout: (CollageLayout) -> Unit,
    onSelectCollageSlot: (Int) -> Unit,
    onPickSlotMedia: (Int) -> Unit,
    onAssignSampleToSlot: (SampleMediaItem, Int) -> Unit,
    onCollageBorderThickness: (Float) -> Unit,
    onCollageCornerRadius: (Float) -> Unit,
    onCollageBorderColor: (Long) -> Unit,
    onSelectFilter: (FilterPreset) -> Unit,
    onFilterIntensity: (Float) -> Unit,
    onUpdateEffects: ((EffectAdjustments) -> EffectAdjustments) -> Unit,
    onToggleAnimatedEffect: ((EffectAdjustments) -> EffectAdjustments) -> Unit,
    onResetEffects: () -> Unit,
    onUpdateLift: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGamma: (ColorWheelValue, Boolean) -> Unit,
    onUpdateGain: (ColorWheelValue, Boolean) -> Unit,
    onResetWheels: () -> Unit,
    onSelectLut: (String?) -> Unit,
    onLutIntensityChange: (Float) -> Unit,
    onImportCubeLut: () -> Unit,
    onDeleteCustomLut: (String) -> Unit,
    onToggleColorCompare: () -> Unit,
    onPickAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onOriginalVolume: (Float) -> Unit,
    onMusicVolume: (Float) -> Unit,
    onToggleFadeIn: () -> Unit,
    onToggleFadeOut: () -> Unit,
    onTrimAudio: (Long, Long, Boolean) -> Unit,
    onSyncAudio: () -> Unit,
    onSelectStickerCategory: (StickerCategory) -> Unit,
    onAddSticker: (StickerAsset) -> Unit,
    onUploadCustomSticker: () -> Unit,
    onOpenTextDialog: (OverlayItem.TextOverlay?) -> Unit,
    onMutateText: (Boolean, (OverlayItem.TextOverlay) -> OverlayItem.TextOverlay) -> Unit,
    onScaleOverlay: (Float) -> Unit,
    onRotateOverlay: (Float) -> Unit,
    onTrimOverlay: (String, Long, Long) -> Unit,
    onSelectSpeedPreset: (SpeedCurvePreset) -> Unit,
    onFlatSpeedChange: (Float) -> Unit,
    onKeyframeEasingChange: (KeyframeEasing) -> Unit,
    onOpacityChange: (Float) -> Unit,
    onSelectMaskShape: (MaskShape) -> Unit,
    onUpdateMask: (Boolean, (MaskSettings) -> MaskSettings) -> Unit,
    onAutoBeats: () -> Unit,
    onSelectCaptionLanguage: (CaptionLanguageOption) -> Unit,
    onGenerateCaptions: (String) -> Unit,
    onSelectCaptionStyle: (CaptionStylePreset) -> Unit,
    onSelectCaptionFont: (EditorFontOption) -> Unit,
    onCaptionFontSize: (Float) -> Unit,
    onCaptionYNorm: (Float) -> Unit,
    onCaptionHighlightColor: (Long) -> Unit,
    onToggleCaptionExport: () -> Unit,
    onUpdateCaptionWord: (String, String) -> Unit,
    onDeleteCaptionWord: (String) -> Unit,
    onClearCaptions: () -> Unit,
    onSeekToMs: (Long) -> Unit,
    onPickVoiceOver: () -> Unit,
    onRemoveVoiceOver: () -> Unit,
    onVoiceOverVolume: (Float) -> Unit,
    onToggleAutoDuck: () -> Unit,
    onDuckLevel: (Float) -> Unit,
    onToggleVideoDenoise: () -> Unit,
    onToggleVoiceOverDenoise: () -> Unit,
    onSelectVoiceTexture: (VoiceTexturePreset) -> Unit,
    onQuickVlogMontage: () -> Unit,
    onAddDateStamp: () -> Unit,
    onAddLocationTag: (String) -> Unit,
    onAddChapterCard: (String) -> Unit,
    onAddSubscribeBadge: () -> Unit,
    onSaveChannelHandle: (String) -> Unit,
    onDropWatermark: () -> Unit,
    onTriggerSfx: (VlogSfxType) -> Unit,
    onClearSfx: () -> Unit,
    onSelectLyricsLanguage: (LyricsLanguageOption) -> Unit,
    onAutoDecodeLyrics: () -> Unit,
    onImportLyricsFile: () -> Unit,
    onPasteRawLyrics: (String) -> Unit,
    onStartTapSync: () -> Unit,
    onTapSyncLine: () -> Unit,
    onStopTapSync: () -> Unit,
    onUpdateLyricLineText: (String, String) -> Unit,
    onSplitLyricLine: (String) -> Unit,
    onDeleteLyricLine: (String) -> Unit,
    onClearLyrics: () -> Unit,
    onSelectLyricStyle: (LyricAnimationStyle) -> Unit,
    onSelectLyricFont: (EditorFontOption) -> Unit,
    onLyricTextColor: (Long) -> Unit,
    onLyricHighlightColor: (Long) -> Unit,
    onToggleLyricOutline: () -> Unit,
    onToggleLyricShadow: () -> Unit,
    onLyricFontSize: (Float) -> Unit,
    onLyricYNorm: (Float) -> Unit,
    onSelectVisualizer: (VisualizerStyle) -> Unit,
    onSelectLyricBgMode: (LyricsBackgroundMode) -> Unit,
    onSelectLyricGradient: (LyricsGradientPreset) -> Unit,
    onPickLyricBgPhoto: () -> Unit,
    onLyricBgBlur: (Float) -> Unit,
    onLyricBgDimmer: (Float) -> Unit,
    onToggleLyricExport: () -> Unit,
    isHoldComparing: Boolean = false,
    onHoldCompareChange: (Boolean) -> Unit = {},
    initialProColorMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = ObsidianBase,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when (state.activeTab) {
                EditorTab.MEDIA -> MediaToolPanel(
                    onPickVisualMedia = onPickVisualMedia,
                    onAddSample = onAddSample,
                )
                EditorTab.CROP -> CropToolPanel(
                    state = state,
                    onSelectAspectRatio = onSelectAspectRatio,
                    onRotate90 = onRotate90,
                    onFlipH = onFlipH,
                    onFlipV = onFlipV,
                    onResetCrop = onResetCrop,
                )
                EditorTab.COLLAGE -> CollageToolPanel(
                    state = state,
                    onSelectLayout = onSelectCollageLayout,
                    onSelectSlot = onSelectCollageSlot,
                    onPickSlotMedia = onPickSlotMedia,
                    onAssignSample = onAssignSampleToSlot,
                    onBorderThickness = onCollageBorderThickness,
                    onCornerRadius = onCollageCornerRadius,
                    onBorderColor = onCollageBorderColor,
                )
                EditorTab.SPEED -> SpeedRampToolPanel(
                    state = state,
                    onSelectPreset = onSelectSpeedPreset,
                    onFlatSpeedChange = onFlatSpeedChange,
                    onEasingChange = onKeyframeEasingChange,
                    onOpacityChange = onOpacityChange,
                )
                EditorTab.MASK -> MaskToolPanel(
                    mask = state.activeMaskTarget,
                    targetLabel = state.selectedOverlay?.label ?: state.selectedClip?.title ?: "Clip",
                    onSelectShape = onSelectMaskShape,
                    onUpdateMask = onUpdateMask,
                )
                EditorTab.EFFECTS -> RichEffectsToolPanel(
                    state = state,
                    onSelectFilter = onSelectFilter,
                    onIntensityChange = onFilterIntensity,
                    onUpdateEffects = onUpdateEffects,
                    onToggleAnimated = onToggleAnimatedEffect,
                    onResetEffects = onResetEffects,
                    onUpdateLift = onUpdateLift,
                    onUpdateGamma = onUpdateGamma,
                    onUpdateGain = onUpdateGain,
                    onResetWheels = onResetWheels,
                    onSelectLut = onSelectLut,
                    onLutIntensityChange = onLutIntensityChange,
                    onImportCubeLut = onImportCubeLut,
                    onDeleteCustomLut = onDeleteCustomLut,
                    onToggleCompare = onToggleColorCompare,
                    isHoldComparing = isHoldComparing,
                    onHoldCompareChange = onHoldCompareChange,
                    initialProColorMode = initialProColorMode,
                )
                EditorTab.MUSIC -> MusicToolPanel(
                    state = state,
                    onPickAudio = onPickAudio,
                    onRemoveAudio = onRemoveAudio,
                    onOriginalVolume = onOriginalVolume,
                    onMusicVolume = onMusicVolume,
                    onToggleFadeIn = onToggleFadeIn,
                    onToggleFadeOut = onToggleFadeOut,
                    onTrimAudio = onTrimAudio,
                    onSyncAudio = onSyncAudio,
                    onAutoBeats = onAutoBeats,
                    onPickVoiceOver = onPickVoiceOver,
                    onRemoveVoiceOver = onRemoveVoiceOver,
                    onVoiceOverVolume = onVoiceOverVolume,
                    onToggleAutoDuck = onToggleAutoDuck,
                    onDuckLevel = onDuckLevel,
                    onToggleVideoDenoise = onToggleVideoDenoise,
                    onToggleVoiceOverDenoise = onToggleVoiceOverDenoise,
                    onSelectVoiceTexture = onSelectVoiceTexture,
                )
                EditorTab.STICKERS -> RichStickersToolPanel(
                    selectedCategory = state.selectedStickerCategory,
                    selectedSticker = state.selectedOverlay as? OverlayItem.StickerOverlay,
                    totalDurationMs = state.totalDurationMs,
                    onSelectCategory = onSelectStickerCategory,
                    onAddSticker = onAddSticker,
                    onUploadCustomSticker = onUploadCustomSticker,
                    onScaleOverlay = onScaleOverlay,
                    onRotateOverlay = onRotateOverlay,
                    onTrimOverlay = onTrimOverlay,
                )
                EditorTab.TEXT -> RichTextToolPanel(
                    selectedText = state.selectedOverlay as? OverlayItem.TextOverlay,
                    totalDurationMs = state.totalDurationMs,
                    onAddNew = { onOpenTextDialog(null) },
                    onEditSelected = { onOpenTextDialog(it) },
                    onMutateText = onMutateText,
                    onScaleOverlay = onScaleOverlay,
                    onRotateOverlay = onRotateOverlay,
                    onTrimOverlay = onTrimOverlay,
                )
                EditorTab.CAPTIONS -> CaptionsToolPanel(
                    captions = state.captions,
                    uiState = state.captionUiState,
                    playheadMs = state.playheadMs,
                    hasDeviceAudioOrVideo = state.audioTrack != null ||
                        state.clips.any { it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri },
                    onSelectLanguage = onSelectCaptionLanguage,
                    onGenerate = onGenerateCaptions,
                    onSelectStyle = onSelectCaptionStyle,
                    onSelectFont = onSelectCaptionFont,
                    onFontSizeChange = onCaptionFontSize,
                    onYNormChange = onCaptionYNorm,
                    onHighlightColorChange = onCaptionHighlightColor,
                    onToggleExport = onToggleCaptionExport,
                    onUpdateWord = onUpdateCaptionWord,
                    onDeleteWord = onDeleteCaptionWord,
                    onClearCaptions = onClearCaptions,
                    onSeekToWord = onSeekToMs,
                )
                EditorTab.VLOG_KIT -> VlogKitToolPanel(
                    state = state,
                    onQuickVlogMontage = onQuickVlogMontage,
                    onAddDateStamp = onAddDateStamp,
                    onAddLocationTag = onAddLocationTag,
                    onAddChapterCard = onAddChapterCard,
                    onAddSubscribeBadge = onAddSubscribeBadge,
                    onSaveChannelHandle = onSaveChannelHandle,
                    onDropWatermark = onDropWatermark,
                    onTriggerSfx = onTriggerSfx,
                    onClearSfx = onClearSfx,
                )
                EditorTab.LYRICS_VIDEO -> LyricsVideoToolPanel(
                    state = state,
                    onSelectLanguage = onSelectLyricsLanguage,
                    onAutoDecodeLyrics = onAutoDecodeLyrics,
                    onImportLyricsFile = onImportLyricsFile,
                    onPasteRawLyrics = onPasteRawLyrics,
                    onStartTapSync = onStartTapSync,
                    onTapSyncLine = onTapSyncLine,
                    onStopTapSync = onStopTapSync,
                    onUpdateLineText = onUpdateLyricLineText,
                    onSplitLine = onSplitLyricLine,
                    onDeleteLine = onDeleteLyricLine,
                    onClearLyrics = onClearLyrics,
                    onSeekToMs = onSeekToMs,
                    onSelectStyle = onSelectLyricStyle,
                    onSelectFont = onSelectLyricFont,
                    onTextColor = onLyricTextColor,
                    onHighlightColor = onLyricHighlightColor,
                    onToggleOutline = onToggleLyricOutline,
                    onToggleShadow = onToggleLyricShadow,
                    onFontSizeChange = onLyricFontSize,
                    onYNormChange = onLyricYNorm,
                    onSelectVisualizer = onSelectVisualizer,
                    onSelectBgMode = onSelectLyricBgMode,
                    onSelectGradient = onSelectLyricGradient,
                    onPickBgPhoto = onPickLyricBgPhoto,
                    onBgBlurChange = onLyricBgBlur,
                    onBgDimmerChange = onLyricBgDimmer,
                    onToggleExport = onToggleLyricExport,
                )
            }
        }
    }
}

@Composable
private fun MediaToolPanel(
    onPickVisualMedia: () -> Unit,
    onAddSample: (SampleMediaItem) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = ElectricCyanSoft,
            border = BorderStroke(1.dp, ElectricCyan),
            modifier = Modifier
                .width(104.dp)
                .height(64.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable { onPickVisualMedia() }
                .testTag("import_media_button"),
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = "Import photos or videos",
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Device Media",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricCyan,
                )
            }
        }

        StudioCatalog.sampleMedia.forEach { sample ->
            val previewPainter = if (LocalInspectionMode.current) painterResource(sample.resId) else null
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(64.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, StudioOutline, RoundedCornerShape(10.dp))
                    .clickable { onAddSample(sample) }
                    .testTag("sample_media_${sample.id}"),
            ) {
                AsyncImage(
                    model = sample.resId,
                    contentDescription = sample.title,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.matchParentSize(),
                )
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .background(Color.Black.copy(alpha = 0.35f)),
                )
                Text(
                    text = sample.title,
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(6.dp),
                )
            }
        }
    }
}

@Composable
private fun CropToolPanel(
    state: EditorUiState,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onRotate90: () -> Unit,
    onFlipH: () -> Unit,
    onFlipV: () -> Unit,
    onResetCrop: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            TransformActionBtn(
                icon = Icons.AutoMirrored.Filled.RotateRight,
                label = stringResource(R.string.rotate_90),
                onClick = onRotate90,
                modifier = Modifier.weight(1f),
                testTag = "rotate_90_button",
            )
            TransformActionBtn(
                icon = Icons.Filled.Flip,
                label = stringResource(R.string.flip_horizontal),
                active = state.activeCropTarget.flipH,
                onClick = onFlipH,
                modifier = Modifier.weight(1f),
                testTag = "flip_h_button",
            )
            TransformActionBtn(
                icon = Icons.Filled.Flip,
                label = stringResource(R.string.flip_vertical),
                active = state.activeCropTarget.flipV,
                onClick = onFlipV,
                modifier = Modifier.weight(1f),
                testTag = "flip_v_button",
            )
            TransformActionBtn(
                icon = Icons.Filled.Refresh,
                label = stringResource(R.string.reset_crop),
                onClick = onResetCrop,
                modifier = Modifier.weight(1f),
                testTag = "reset_crop_button",
            )
        }
    }
}

@Composable
private fun TransformActionBtn(
    icon: ImageVector,
    label: String,
    active: Boolean = false,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (active) ElectricCyanSoft else StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (active) ElectricCyan else StudioOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(vertical = 7.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (active) ElectricCyan else InkPrimary,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (active) ElectricCyan else InkSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CollageToolPanel(
    state: EditorUiState,
    onSelectLayout: (CollageLayout) -> Unit,
    onSelectSlot: (Int) -> Unit,
    onPickSlotMedia: (Int) -> Unit,
    onAssignSample: (SampleMediaItem, Int) -> Unit,
    onBorderThickness: (Float) -> Unit,
    onCornerRadius: (Float) -> Unit,
    onBorderColor: (Long) -> Unit,
) {
    val collage = state.collage
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        // Template picker row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            CollageLayout.entries.forEach { layout ->
                val selected = collage.layout == layout
                FilterChip(
                    selected = selected,
                    onClick = { onSelectLayout(layout) },
                    label = { Text(layout.label, style = MaterialTheme.typography.labelMedium) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = VioletCollage.copy(alpha = 0.25f),
                        selectedLabelColor = VioletCollage,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = VioletCollage,
                    ),
                    modifier = Modifier.testTag("collage_layout_${layout.name}"),
                )
            }
        }

        if (collage.isActive) {
            // Slot assignment + pick button
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                for (i in 0 until collage.layout.slotCount) {
                    val active = state.activeCollageSlot == i
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (active) ElectricCyanSoft else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (active) ElectricCyan else StudioOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { onSelectSlot(i) },
                    ) {
                        Text(
                            text = "Slot ${i + 1}",
                            style = MaterialTheme.typography.labelMedium,
                            color = if (active) ElectricCyan else InkSecondary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        )
                    }
                }
                OutlinedButton(
                    onClick = { onPickSlotMedia(state.activeCollageSlot) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(34.dp).testTag("collage_pick_slot_media"),
                ) {
                    Icon(Icons.Filled.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Fill Slot ${state.activeCollageSlot + 1}", style = MaterialTheme.typography.labelSmall)
                }
                StudioCatalog.sampleMedia.forEach { sample ->
                    val previewPainter = if (LocalInspectionMode.current) painterResource(sample.resId) else null
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .border(1.dp, StudioOutline, RoundedCornerShape(8.dp))
                            .clickable { onAssignSample(sample, state.activeCollageSlot) },
                    ) {
                        AsyncImage(
                            model = sample.resId,
                            contentDescription = sample.title,
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.matchParentSize(),
                        )
                    }
                }
            }

            // Border Thickness & Corner Roundness sliders + color swatches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Border ${collage.borderThicknessDp.toInt()}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    Slider(
                        value = collage.borderThicknessDp,
                        onValueChange = onBorderThickness,
                        valueRange = 0f..16f,
                        colors = SliderDefaults.colors(thumbColor = VioletCollage, activeTrackColor = VioletCollage),
                        modifier = Modifier.height(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Roundness ${collage.cornerRadiusDp.toInt()}dp",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    Slider(
                        value = collage.cornerRadiusDp,
                        onValueChange = onCornerRadius,
                        valueRange = 0f..32f,
                        colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                        modifier = Modifier.height(24.dp),
                    )
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text("Frame:", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                StudioCatalog.collageBorderColors.forEach { argb ->
                    val selected = collage.borderColorArgb == argb
                    Box(
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(Color(argb))
                            .border(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) ElectricCyan else StudioOutline,
                                shape = CircleShape,
                            )
                            .clickable { onBorderColor(argb) },
                    )
                }
            }
        }
    }
}

@Composable
private fun MusicToolPanel(
    state: EditorUiState,
    onPickAudio: () -> Unit,
    onRemoveAudio: () -> Unit,
    onOriginalVolume: (Float) -> Unit,
    onMusicVolume: (Float) -> Unit,
    onToggleFadeIn: () -> Unit,
    onToggleFadeOut: () -> Unit,
    onTrimAudio: (Long, Long, Boolean) -> Unit,
    onSyncAudio: () -> Unit,
    onAutoBeats: () -> Unit,
    onPickVoiceOver: () -> Unit,
    onRemoveVoiceOver: () -> Unit,
    onVoiceOverVolume: (Float) -> Unit,
    onToggleAutoDuck: () -> Unit,
    onDuckLevel: (Float) -> Unit,
    onToggleVideoDenoise: () -> Unit,
    onToggleVoiceOverDenoise: () -> Unit,
    onSelectVoiceTexture: (VoiceTexturePreset) -> Unit,
) {
    val audio = state.audioTrack
    val vo = state.voiceOverTrack
    val polish = state.audioPolish

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 196.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Import Music + Voice Over + Track Actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Button(
                onClick = onPickAudio,
                colors = ButtonDefaults.buttonColors(containerColor = CoralPulse, contentColor = InkPrimary),
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp).testTag("import_audio_button"),
            ) {
                Icon(Icons.Filled.MusicNote, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (audio == null) "Add Music" else "Replace Music",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                )
            }
            OutlinedButton(
                onClick = onPickVoiceOver,
                border = BorderStroke(1.dp, ElectricCyan),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                modifier = Modifier.height(36.dp).testTag("import_voiceover_button"),
            ) {
                Icon(Icons.Filled.Mic, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = if (vo == null) "Voice Over" else "Replace VO",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = ElectricCyan,
                )
            }
            if (vo != null) {
                Surface(
                    shape = CircleShape,
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clickable { onRemoveVoiceOver() }
                        .testTag("remove_voiceover_button"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove voice over",
                            tint = ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
            if (audio != null) {
                OutlinedButton(
                    onClick = onAutoBeats,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    border = BorderStroke(1.dp, AmberOverlay),
                    modifier = Modifier.height(36.dp).testTag("auto_beats_panel_button"),
                ) {
                    Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = AmberOverlay, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (state.beatMarkersMs.isNotEmpty()) "${state.beatMarkersMs.size} Beats · ${state.estimatedBpm} BPM" else "Auto Beats",
                        style = MaterialTheme.typography.labelSmall,
                        color = AmberOverlay,
                    )
                }
                OutlinedButton(
                    onClick = onSyncAudio,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.height(36.dp).testTag("sync_music_button"),
                ) {
                    Icon(Icons.Filled.Sync, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(stringResource(R.string.sync_to_video), style = MaterialTheme.typography.labelSmall)
                }
                Surface(
                    shape = CircleShape,
                    color = StudioSurfaceElevated,
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clickable { onRemoveAudio() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Remove music",
                            tint = CoralPulse,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        // Volume Sliders (Original Video Audio + Added Music + Voice Over if loaded)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Video Vol ${(state.originalVolume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                )
                Slider(
                    value = state.originalVolume,
                    onValueChange = onOriginalVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.height(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                val mv = audio?.volume ?: 0f
                val label = if (state.isDuckingActive && audio != null) {
                    "Music ${(mv * 100).toInt()}% → ${(polish.duckLevel * 100).toInt()}%"
                } else {
                    "Music Vol ${(mv * 100).toInt()}%"
                }
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (state.isDuckingActive && audio != null) EmeraldReady else InkSecondary,
                    maxLines = 1,
                )
                Slider(
                    value = mv,
                    enabled = audio != null,
                    onValueChange = onMusicVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = CoralPulse, activeTrackColor = CoralPulse),
                    modifier = Modifier.height(24.dp),
                )
            }
        }

        if (vo != null) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Voice Over (${vo.title}) · ${(vo.volume * 100).toInt()}%",
                    style = MaterialTheme.typography.labelSmall,
                    color = ElectricCyan,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Slider(
                    value = vo.volume,
                    onValueChange = onVoiceOverVolume,
                    valueRange = 0f..1f,
                    colors = SliderDefaults.colors(thumbColor = ElectricCyan, activeTrackColor = ElectricCyan),
                    modifier = Modifier.height(24.dp).testTag("voiceover_volume_slider"),
                )
            }
        }

        // Auto Audio Ducking card
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(
                width = 1.dp,
                color = if (polish.autoDuckEnabled) EmeraldReady.copy(alpha = 0.7f) else StudioOutline,
            ),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Auto Duck Music",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (polish.autoDuckEnabled) EmeraldReady else InkPrimary,
                            )
                            if (state.isDuckingActive) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = EmeraldReady.copy(alpha = 0.2f),
                                ) {
                                    Text(
                                        text = "DUCKING",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                        color = EmeraldReady,
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                    )
                                }
                            }
                        }
                        Text(
                            text = "Fades music to ${(polish.duckLevel * 100).toInt()}% during speech",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                        )
                    }
                    Switch(
                        checked = polish.autoDuckEnabled,
                        onCheckedChange = { onToggleAutoDuck() },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = InkOnAccent,
                            checkedTrackColor = EmeraldReady,
                        ),
                        modifier = Modifier.testTag("auto_duck_switch"),
                    )
                }
                if (polish.autoDuckEnabled) {
                    Slider(
                        value = polish.duckLevel,
                        onValueChange = onDuckLevel,
                        valueRange = 0.10f..0.45f,
                        colors = SliderDefaults.colors(thumbColor = EmeraldReady, activeTrackColor = EmeraldReady),
                        modifier = Modifier.height(24.dp).testTag("auto_duck_level_slider"),
                    )
                }
            }
        }

        // One-Click Noise Reduction (Denoise) toggles + Voice Texture Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FilterChip(
                selected = polish.videoDenoiseEnabled,
                onClick = onToggleVideoDenoise,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.NoiseAware,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("Video Denoise", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricCyanSoft,
                    selectedLabelColor = ElectricCyan,
                    selectedLeadingIconColor = ElectricCyan,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = polish.videoDenoiseEnabled,
                    borderColor = StudioOutline,
                    selectedBorderColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("video_denoise_chip"),
            )
            FilterChip(
                selected = polish.voiceOverDenoiseEnabled,
                onClick = onToggleVoiceOverDenoise,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Filled.NoiseAware,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                },
                label = { Text("VO Denoise", style = MaterialTheme.typography.labelSmall) },
                colors = FilterChipDefaults.filterChipColors(
                    selectedContainerColor = ElectricCyanSoft,
                    selectedLabelColor = ElectricCyan,
                    selectedLeadingIconColor = ElectricCyan,
                ),
                border = FilterChipDefaults.filterChipBorder(
                    enabled = true,
                    selected = polish.voiceOverDenoiseEnabled,
                    borderColor = StudioOutline,
                    selectedBorderColor = ElectricCyan,
                ),
                modifier = Modifier.testTag("voiceover_denoise_chip"),
            )
        }

        // Voice Texture Presets
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Voice:",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = InkSecondary,
            )
            VoiceTexturePreset.entries.forEach { preset ->
                val selected = polish.voiceTexture == preset
                FilterChip(
                    selected = selected,
                    onClick = { onSelectVoiceTexture(preset) },
                    label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = AmberOverlay.copy(alpha = 0.22f),
                        selectedLabelColor = AmberOverlay,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = selected,
                        borderColor = StudioOutline,
                        selectedBorderColor = AmberOverlay,
                    ),
                    modifier = Modifier.testTag("voice_texture_${preset.name}"),
                )
            }
        }

        // Fade In / Fade Out toggles + Trim range readout
        if (audio != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = audio.fadeIn,
                        onClick = onToggleFadeIn,
                        label = { Text(stringResource(R.string.fade_in), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralPulse.copy(alpha = 0.25f),
                            selectedLabelColor = CoralPulse,
                        ),
                        modifier = Modifier.testTag("fade_in_toggle"),
                    )
                    FilterChip(
                        selected = audio.fadeOut,
                        onClick = onToggleFadeOut,
                        label = { Text(stringResource(R.string.fade_out), style = MaterialTheme.typography.labelSmall) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = CoralPulse.copy(alpha = 0.25f),
                            selectedLabelColor = CoralPulse,
                        ),
                        modifier = Modifier.testTag("fade_out_toggle"),
                    )
                }
                Text(
                    text = "${formatTimecode(audio.trimStartMs)}–${formatTimecode(audio.trimEndMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = CoralPulse,
                )
            }
        }
    }
}

@Composable
fun BottomToolBar(
    activeTab: EditorTab,
    onSelectTab: (EditorTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface,
        tonalElevation = 4.dp,
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(StudioOutline.copy(alpha = 0.6f)),
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 6.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                EditorTab.entries.forEach { tab ->
                    val selected = tab == activeTab
                    val icon = when (tab) {
                        EditorTab.MEDIA -> if (selected) Icons.Filled.PermMedia else Icons.Outlined.PermMedia
                        EditorTab.CROP -> if (selected) Icons.Filled.Crop else Icons.Outlined.Crop
                        EditorTab.COLLAGE -> if (selected) Icons.Filled.GridView else Icons.Outlined.GridView
                        EditorTab.SPEED -> Icons.Filled.Speed
                        EditorTab.MASK -> Icons.Filled.Texture
                        EditorTab.EFFECTS -> if (selected) Icons.Filled.AutoAwesome else Icons.Outlined.AutoAwesome
                        EditorTab.MUSIC -> if (selected) Icons.Filled.LibraryMusic else Icons.Outlined.LibraryMusic
                        EditorTab.STICKERS -> if (selected) Icons.Filled.EmojiEmotions else Icons.Outlined.EmojiEmotions
                        EditorTab.TEXT -> if (selected) Icons.Filled.TextFields else Icons.Outlined.TextFields
                        EditorTab.CAPTIONS -> if (selected) Icons.Filled.Subtitles else Icons.Outlined.Subtitles
                        EditorTab.VLOG_KIT -> Icons.Filled.VideoCameraFront
                        EditorTab.LYRICS_VIDEO -> Icons.Filled.Lyrics
                    }
                    val activeTint = when (tab) {
                        EditorTab.COLLAGE -> VioletCollage
                        EditorTab.SPEED -> EmeraldReady
                        EditorTab.MASK -> ElectricCyan
                        EditorTab.MUSIC -> CoralPulse
                        EditorTab.STICKERS, EditorTab.TEXT -> AmberOverlay
                        EditorTab.CAPTIONS -> ElectricCyan
                        EditorTab.VLOG_KIT -> AmberOverlay
                        EditorTab.LYRICS_VIDEO -> VioletCollage
                        else -> ElectricCyan
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (selected) activeTint.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectTab(tab) }
                            .testTag("tab_${tab.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = tab.label,
                                tint = if (selected) activeTint else InkSecondary,
                                modifier = Modifier.size(20.dp),
                            )
                            Text(
                                text = tab.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = if (selected) activeTint else InkSecondary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TextOverlayEditorDialog(
    initial: OverlayItem.TextOverlay?,
    onDismiss: () -> Unit,
    onConfirm: (String, Long, TextStylePreset) -> Unit,
) {
    var text by remember(initial) { mutableStateOf(initial?.text ?: "VIBE CHECK") }
    var colorArgb by remember(initial) { mutableLongStateOf(initial?.colorArgb ?: 0xFFFFFFFFL) }
    var preset by remember(initial) { mutableStateOf(initial?.stylePreset ?: TextStylePreset.BOLD_PILL) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Text(
                text = if (initial == null) "Add Text Overlay" else "Edit Text Overlay",
                style = MaterialTheme.typography.titleMedium,
                color = InkPrimary,
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it.take(40) },
                    label = { Text("Overlay text") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        focusedLabelColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("text_overlay_input"),
                )

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextStylePreset.entries.forEach { p ->
                        FilterChip(
                            selected = preset == p,
                            onClick = { preset = p },
                            label = { Text(p.label, style = MaterialTheme.typography.labelSmall) },
                        )
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudioCatalog.textColors.forEach { c ->
                        val selected = colorArgb == c
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(c))
                                .border(
                                    width = if (selected) 2.dp else 1.dp,
                                    color = if (selected) ElectricCyan else StudioOutline,
                                    shape = CircleShape,
                                )
                                .clickable { colorArgb = c },
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(text, colorArgb, preset) },
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                modifier = Modifier.testTag("confirm_text_overlay_button"),
            ) {
                Text(if (initial == null) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        },
    )
}
