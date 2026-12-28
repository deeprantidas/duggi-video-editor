package com.example.ui.components

import android.graphics.SurfaceTexture
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.net.Uri
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import coil.compose.AsyncImage
import com.example.R
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.LayoutDirection
import com.example.model.ClipSource
import com.example.model.CollageLayout
import com.example.model.CollageSlot
import com.example.model.CropSettings
import com.example.model.CubeLut3D
import com.example.model.EditorTab
import com.example.model.EditorUiState
import com.example.model.FilterPreset
import com.example.model.InstaFilterOverlayLayer
import com.example.model.MaskSettings
import com.example.model.MediaKind
import com.example.model.OverlayItem
import com.example.model.OverlayTextAlign
import com.example.model.ResolvedTransform
import com.example.model.SelectedElement
import androidx.compose.ui.text.font.FontSynthesis
import com.example.model.TextStylePreset
import com.example.model.buildMixedLanguageAnnotatedText
import com.example.model.computeAnimatedEffects
import com.example.model.computeTextAnimation
import com.example.model.containsBengali
import com.example.model.formatTimecode
import com.example.model.interpolateKeyframes
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

@Composable
fun CanvasPreviewStage(
    state: EditorUiState,
    onTogglePlay: () -> Unit,
    onRestart: () -> Unit,
    onToggleMute: () -> Unit,
    onSelectCollageSlot: (Int) -> Unit,
    onCropChange: (CropSettings, Boolean) -> Unit,
    onMaskChange: (MaskSettings, Boolean) -> Unit,
    onSelectOverlay: (String) -> Unit,
    onTransformOverlay: (String, Float?, Float?, Float?, Float?) -> Unit,
    onDeleteOverlay: (String) -> Unit,
    onEditTextOverlay: (OverlayItem.TextOverlay) -> Unit,
    activeCubeLut: CubeLut3D? = null,
    onCompareSplitChange: (Float) -> Unit = {},
    isFullscreen: Boolean = false,
    onToggleFullscreen: () -> Unit = {},
    holdCompareOriginal: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val colorFilter = remember(
        state.filterPreset,
        state.filterIntensity,
        state.effects,
        state.colorGrading,
        activeCubeLut,
    ) {
        ColorFilter.colorMatrix(
            ColorMatrix(
                state.colorGrading.buildCombinedColorMatrix(
                    effects = state.effects,
                    filterPreset = state.filterPreset,
                    filterIntensity = state.filterIntensity,
                    lut = activeCubeLut,
                ),
            ),
        )
    }
    val neutralColorFilter = remember {
        ColorFilter.colorMatrix(ColorMatrix())
    }
    val effectiveColorFilter = if (holdCompareOriginal) neutralColorFilter else colorFilter
    val animFx = computeAnimatedEffects(
        effects = state.effects,
        playheadMs = state.playheadMs,
        totalDurationMs = state.totalDurationMs,
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(ObsidianVoid, ObsidianBase, ObsidianVoid),
                ),
            ),
    ) {
        // Aspect-ratio preview viewport
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(
                    horizontal = if (isFullscreen) 8.dp else 20.dp,
                    vertical = if (isFullscreen) 10.dp else 14.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val density = LocalDensity.current
            val availW = maxWidth
            val availH = maxHeight
            val targetRatio = state.aspectRatio.ratio

            val stageW = if (availW / availH > targetRatio) availH * targetRatio else availW
            val stageH = if (availW / availH > targetRatio) availH else availW / targetRatio
            val stageWPx = with(density) { stageW.toPx() }.coerceAtLeast(1f)
            val stageHPx = with(density) { stageH.toPx() }.coerceAtLeast(1f)

            Box(
                modifier = Modifier
                    .width(stageW)
                    .height(stageH)
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioSurface)
                    .border(
                        width = 1.dp,
                        color = if (state.activeTab == EditorTab.CROP) ElectricCyan else StudioOutline,
                        shape = RoundedCornerShape(10.dp),
                    )
                    .clipToBounds()
                    .testTag("preview_canvas_stage"),
            ) {
                // Layer 1: Single Clip OR Multi-slot Collage with live blur, zoom pulse, and shake
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .then(
                            if (state.effects.blurDp > 0.1f) {
                                Modifier.blur(state.effects.blurDp.dp)
                            } else Modifier,
                        )
                        .graphicsLayer {
                            scaleX = animFx.zoomFactor
                            scaleY = animFx.zoomFactor
                            translationX = animFx.offsetXFraction * size.width
                            translationY = animFx.offsetYFraction * size.height
                        },
                ) {
                    if (state.collage.isActive) {
                        CollagePreviewGrid(
                            state = state,
                            colorFilter = effectiveColorFilter,
                            onSelectSlot = onSelectCollageSlot,
                        )
                    } else {
                        val clip = state.activeClip
                        if (clip != null) {
                            val localMs = (state.playheadMs - state.activeClipStartMs).coerceAtLeast(0L)
                            val progress = (localMs.toFloat() / clip.durationMs.coerceAtLeast(1L).toFloat())
                                .coerceIn(0f, 1f)
                            val sourceSeekMs = clip.speed.mapProgressToSourceMs(
                                progressNorm = progress,
                                sourceTrimStartMs = clip.trimStartMs,
                                sourceTrimSpanMs = clip.rawTrimDurationMs,
                            )
                            val clipKf = interpolateKeyframes(
                                keyframes = clip.keyframes,
                                localTimeMs = localMs,
                                fallback = ResolvedTransform(0.5f, 0.5f, 1f, 0f, clip.opacity),
                            )
                            val mappedKenBurns = if (clip.kind == MediaKind.PHOTO) {
                                val srcFrac = ((sourceSeekMs - clip.trimStartMs).toFloat() / clip.rawTrimDurationMs.coerceAtLeast(1L).toFloat())
                                    .coerceIn(0f, 1f)
                                1f + 0.08f * srcFrac
                            } else 1f

                            MediaSurface(
                                source = clip.source,
                                kind = clip.kind,
                                crop = clip.crop,
                                colorFilter = effectiveColorFilter,
                                isPlaying = state.isPlaying,
                                seekPositionMs = sourceSeekMs,
                                volume = if (state.isMuted) 0f else state.originalVolume,
                                kenBurnsZoom = mappedKenBurns,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .applyShapeMask(clip.mask)
                                    .graphicsLayer {
                                        translationX = (clipKf.xNorm - 0.5f) * size.width
                                        translationY = (clipKf.yNorm - 0.5f) * size.height
                                        scaleX = clipKf.scale
                                        scaleY = clipKf.scale
                                        rotationZ = clipKf.rotationDeg
                                        alpha = clipKf.opacity
                                    },
                            )
                        } else {
                            EmptyCanvasPlaceholder()
                        }
                    }
                }

                // Layer 1.8: Optional Lyrics Video Background (Gradient / Blurred Photo) + Dark Dimmer
                if (state.lyricsVideo.bgMode != com.example.model.LyricsBackgroundMode.TIMELINE_MEDIA ||
                    (state.lyricsVideo.lines.isNotEmpty() && state.lyricsVideo.bgDimmer > 0.01f)
                ) {
                    LyricsBackgroundLayer(
                        settings = state.lyricsVideo,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Layer 1.9: Live Audio-Reactive Visualizer Overlay
                if (state.lyricsVideo.visualizerStyle != com.example.model.VisualizerStyle.NONE) {
                    AudioVisualizerOverlay(
                        settings = state.lyricsVideo,
                        playheadMs = state.playheadMs,
                        totalDurationMs = state.totalDurationMs,
                        audioTrack = state.audioTrack,
                        beatMarkersMs = state.beatMarkersMs,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Layer 1.95: Insta Filter tint wash, warm radial glow & vignette overlay
                if (!holdCompareOriginal && state.filterPreset != FilterPreset.NONE) {
                    val rightClipShape = if (state.colorGrading.compareEnabled) {
                        val splitX = state.colorGrading.compareSplitX.coerceIn(0.08f, 0.92f)
                        remember(splitX) {
                            object : Shape {
                                override fun createOutline(
                                    size: Size,
                                    layoutDirection: LayoutDirection,
                                    density: androidx.compose.ui.unit.Density,
                                ): androidx.compose.ui.graphics.Outline {
                                    return androidx.compose.ui.graphics.Outline.Rectangle(
                                        Rect(size.width * splitX, 0f, size.width, size.height),
                                    )
                                }
                            }
                        }
                    } else null
                    InstaFilterOverlayLayer(
                        preset = state.filterPreset,
                        intensity = state.filterIntensity,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(if (rightClipShape != null) Modifier.clip(rightClipShape) else Modifier),
                    )
                }

                // Layer 2: Adjustable Vignette Intensity
                if (!holdCompareOriginal && state.effects.vignette > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.Black.copy(alpha = (state.effects.vignette * 0.85f).coerceIn(0f, 0.9f)),
                                    ),
                                    radius = stageWPx.coerceAtLeast(stageHPx) * 0.68f,
                                ),
                            ),
                    )
                }

                // Layer 2.5: Glitch Tint overlay effect
                if (animFx.glitchActive) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        drawRect(
                            color = ElectricCyan.copy(alpha = 0.16f),
                            topLeft = Offset(-6f, size.height * (0.18f + animFx.glitchPhase * 0.4f)),
                            size = Size(size.width, size.height * 0.07f),
                        )
                        drawRect(
                            color = CoralPulse.copy(alpha = 0.18f),
                            topLeft = Offset(6f, size.height * (0.58f - animFx.glitchPhase * 0.3f)),
                            size = Size(size.width, size.height * 0.055f),
                        )
                        drawRect(
                            color = ElectricCyan.copy(alpha = 0.08f),
                            size = size,
                        )
                    }
                }

                // Layer 3: Draggable, Resizable, Rotatable Overlays (Stickers & Text)
                val visibleOverlays = state.overlays.filter {
                    state.playheadMs in it.startMs..it.endMs
                }
                visibleOverlays.forEach { overlay ->
                    val selected = (state.selectedElement as? SelectedElement.Overlay)?.overlayId == overlay.id
                    DraggableOverlayView(
                        overlay = overlay,
                        playheadMs = state.playheadMs,
                        stageWidthPx = stageWPx,
                        stageHeightPx = stageHPx,
                        isSelected = selected && state.activeTab != EditorTab.CROP,
                        onSelect = { onSelectOverlay(overlay.id) },
                        onTransform = { x, y, s, r -> onTransformOverlay(overlay.id, x, y, s, r) },
                        onDelete = { onDeleteOverlay(overlay.id) },
                        onDoubleTapText = onEditTextOverlay,
                    )
                }

                // Layer 3.2: Live Kinetic Auto-Captions (Word-by-Word Highlight)
                if (state.captions.words.isNotEmpty()) {
                    KineticCaptionOverlay(
                        captions = state.captions,
                        playheadMs = state.playheadMs,
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset {
                                IntOffset(
                                    x = 0,
                                    y = ((state.captions.yNorm - 0.08f) * stageHPx).roundToInt(),
                                )
                            },
                    )
                }

                // Layer 3.3: Animated Lyrical Music Video Overlay
                if (state.lyricsVideo.lines.isNotEmpty()) {
                    LyricsVideoStageOverlay(
                        settings = state.lyricsVideo,
                        playheadMs = state.playheadMs,
                        beatMarkersMs = state.beatMarkersMs,
                        stageHeightPx = stageHPx,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Layer 3.5: Fade In / Out animated black veil
                if (animFx.blackFadeAlpha > 0.01f) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = animFx.blackFadeAlpha)),
                    )
                }

                // Layer 4: Interactive Crop Box when Crop tab is active
                androidx.compose.animation.AnimatedVisibility(
                    visible = state.activeTab == EditorTab.CROP,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    InteractiveCropBoxOverlay(
                        crop = state.activeCropTarget,
                        onCropChange = onCropChange,
                    )
                }

                // Layer 4.5: Interactive Shape Mask handles when Mask tab is active
                if (state.activeTab == EditorTab.MASK && state.activeMaskTarget.isActive) {
                    InteractiveMaskOverlay(
                        mask = state.activeMaskTarget,
                        stageWidthPx = stageWPx,
                        stageHeightPx = stageHPx,
                        onMaskChange = onMaskChange,
                    )
                }

                // Hold-to-Compare badge when user holds the Eye compare button
                if (holdCompareOriginal) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = Color.Black.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(10.dp)
                            .testTag("hold_compare_original_badge"),
                    ) {
                        Text(
                            text = "ORIGINAL",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp,
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }

                // Layer 4.8: Before / After Split Compare Preview (Original ungraded left vs Graded right)
                if (!holdCompareOriginal && state.colorGrading.compareEnabled) {
                    val splitX = state.colorGrading.compareSplitX.coerceIn(0.08f, 0.92f)
                    val leftClipShape = remember(splitX) {
                        object : Shape {
                            override fun createOutline(
                                size: Size,
                                layoutDirection: LayoutDirection,
                                density: androidx.compose.ui.unit.Density,
                            ): androidx.compose.ui.graphics.Outline {
                                return androidx.compose.ui.graphics.Outline.Rectangle(
                                    Rect(0f, 0f, size.width * splitX, size.height),
                                )
                            }
                        }
                    }

                    // Ungraded original footage clipped to left half
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(leftClipShape)
                            .graphicsLayer {
                                scaleX = animFx.zoomFactor
                                scaleY = animFx.zoomFactor
                                translationX = animFx.offsetXFraction * size.width
                                translationY = animFx.offsetYFraction * size.height
                            },
                    ) {
                        if (state.collage.isActive) {
                            CollagePreviewGrid(
                                state = state,
                                colorFilter = neutralColorFilter,
                                onSelectSlot = onSelectCollageSlot,
                            )
                        } else {
                            val clip = state.activeClip
                            if (clip != null) {
                                val localMs = (state.playheadMs - state.activeClipStartMs).coerceAtLeast(0L)
                                val progress = (localMs.toFloat() / clip.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
                                val sourceSeekMs = clip.speed.mapProgressToSourceMs(
                                    progressNorm = progress,
                                    sourceTrimStartMs = clip.trimStartMs,
                                    sourceTrimSpanMs = clip.rawTrimDurationMs,
                                )
                                MediaSurface(
                                    source = clip.source,
                                    kind = clip.kind,
                                    crop = clip.crop,
                                    colorFilter = neutralColorFilter,
                                    isPlaying = false,
                                    seekPositionMs = sourceSeekMs,
                                    volume = 0f,
                                    kenBurnsZoom = 1f,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }
                        }
                    }

                    // Draggable vertical divider line + Before / After labels
                    val latestSplit by rememberUpdatedState(splitX)
                    val latestOnSplit by rememberUpdatedState(onCompareSplitChange)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(stageWPx) {
                                detectDragGestures { change, drag ->
                                    change.consume()
                                    val next = (latestSplit + drag.x / stageWPx).coerceIn(0.08f, 0.92f)
                                    latestOnSplit(next)
                                }
                            }
                            .testTag("color_compare_split_overlay"),
                    ) {
                        val lineOffsetX = (splitX * stageWPx).roundToInt()
                        Box(
                            modifier = Modifier
                                .offset { IntOffset(x = lineOffsetX - 1, y = 0) }
                                .width(2.dp)
                                .fillMaxHeight()
                                .background(Color.White.copy(alpha = 0.92f)),
                        )
                        Surface(
                            shape = CircleShape,
                            color = ElectricCyan,
                            border = BorderStroke(1.5.dp, Color.White),
                            modifier = Modifier
                                .align(Alignment.CenterStart)
                                .offset { IntOffset(x = (splitX * stageWPx - 14.dp.toPx()).roundToInt(), y = 0) }
                                .size(28.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text("⇆", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = InkOnAccent)
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = Color.Black.copy(alpha = 0.62f),
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "BEFORE",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = ElectricCyan.copy(alpha = 0.88f),
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                        ) {
                            Text(
                                text = "AFTER",
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, fontWeight = FontWeight.Bold),
                                color = InkOnAccent,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            )
                        }
                    }
                }

                // Optional subtle brand watermark preview (OFF by default)
                if (state.includeExportWatermark) {
                    Surface(
                        color = Color.Black.copy(alpha = 0.42f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(10.dp)
                            .testTag("preview_duggi_watermark"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                        ) {
                            DuggiLogoMark(size = 13.dp)
                            Text(
                                text = stringResource(R.string.duggi_watermark_text),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = Color.White.copy(alpha = 0.88f),
                            )
                        }
                    }
                }

                // Active badge tag
                if (state.collage.isActive) {
                    Surface(
                        color = ObsidianBase.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GridView,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${state.collage.layout.label} • Slot ${state.activeCollageSlot + 1}",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkPrimary,
                            )
                        }
                    }
                }
            }
        }

        // Slim playback bar: Play/Pause, current / total timestamp, Fullscreen toggle
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .background(ObsidianVoid)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.width(104.dp),
            ) {
                Text(
                    text = formatTimecode(state.playheadMs),
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = ElectricCyan,
                    maxLines = 1,
                    modifier = Modifier.testTag("playhead_timecode"),
                )
                Text(
                    text = "/ ${formatTimecode(state.totalDurationMs)}",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                    color = InkSecondary,
                    maxLines = 1,
                )
            }

            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.testTag("play_pause_button"),
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(InkPrimary),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (state.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                        contentDescription = stringResource(
                            if (state.isPlaying) R.string.pause else R.string.play,
                        ),
                        tint = ObsidianVoid,
                        modifier = Modifier.size(21.dp),
                    )
                }
            }

            Box(
                modifier = Modifier.width(104.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                IconButton(
                    onClick = onToggleFullscreen,
                    modifier = Modifier.testTag("fullscreen_toggle_button"),
                ) {
                    Icon(
                        imageVector = if (isFullscreen) {
                            Icons.Filled.FullscreenExit
                        } else {
                            Icons.Filled.Fullscreen
                        },
                        contentDescription = if (isFullscreen) "Exit fullscreen" else "Fullscreen preview",
                        tint = InkSecondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun CollagePreviewGrid(
    state: EditorUiState,
    colorFilter: ColorFilter,
    onSelectSlot: (Int) -> Unit,
) {
    val collage = state.collage
    val gap = collage.borderThicknessDp.dp
    val corner = collage.cornerRadiusDp.dp
    val borderColor = Color(collage.borderColorArgb)
    val volume = if (state.isMuted) 0f else state.originalVolume

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(borderColor)
            .padding(gap),
    ) {
        when (collage.layout) {
            CollageLayout.SPLIT_SIDE_BY_SIDE -> {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.spacedBy(gap),
                ) {
                    CollageSlotCell(collage.slots[0], corner, state.activeCollageSlot == 0, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(0) }, Modifier.weight(1f).fillMaxHeight())
                    CollageSlotCell(collage.slots[1], corner, state.activeCollageSlot == 1, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(1) }, Modifier.weight(1f).fillMaxHeight())
                }
            }
            CollageLayout.SPLIT_TOP_BOTTOM -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    CollageSlotCell(collage.slots[0], corner, state.activeCollageSlot == 0, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(0) }, Modifier.weight(1f).fillMaxWidth())
                    CollageSlotCell(collage.slots[1], corner, state.activeCollageSlot == 1, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(1) }, Modifier.weight(1f).fillMaxWidth())
                }
            }
            CollageLayout.GRID_3 -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    CollageSlotCell(collage.slots[0], corner, state.activeCollageSlot == 0, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(0) }, Modifier.weight(1f).fillMaxWidth())
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        CollageSlotCell(collage.slots[1], corner, state.activeCollageSlot == 1, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(1) }, Modifier.weight(1f).fillMaxHeight())
                        CollageSlotCell(collage.slots[2], corner, state.activeCollageSlot == 2, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(2) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
            CollageLayout.GRID_4, CollageLayout.NONE -> {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(gap),
                ) {
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        CollageSlotCell(collage.slots[0], corner, state.activeCollageSlot == 0, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(0) }, Modifier.weight(1f).fillMaxHeight())
                        CollageSlotCell(collage.slots[1], corner, state.activeCollageSlot == 1, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(1) }, Modifier.weight(1f).fillMaxHeight())
                    }
                    Row(
                        modifier = Modifier.weight(1f).fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(gap),
                    ) {
                        CollageSlotCell(collage.slots[2], corner, state.activeCollageSlot == 2, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(2) }, Modifier.weight(1f).fillMaxHeight())
                        CollageSlotCell(collage.slots[3], corner, state.activeCollageSlot == 3, state.isPlaying, state.playheadMs, volume, colorFilter, { onSelectSlot(3) }, Modifier.weight(1f).fillMaxHeight())
                    }
                }
            }
        }
    }
}

@Composable
private fun CollageSlotCell(
    slot: CollageSlot,
    corner: androidx.compose.ui.unit.Dp,
    isSelected: Boolean,
    isPlaying: Boolean,
    playheadMs: Long,
    volume: Float,
    colorFilter: ColorFilter,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .clip(shape)
            .background(StudioSurfaceElevated)
            .then(
                if (isSelected) Modifier.border(BorderStroke(2.dp, ElectricCyan), shape) else Modifier,
            )
            .clickable { onClick() }
            .testTag("collage_slot_${slot.index}"),
        contentAlignment = Alignment.Center,
    ) {
        val src = slot.source
        if (src != null) {
            val zoom = if (slot.kind == MediaKind.PHOTO) {
                1f + 0.04f * ((playheadMs % 8000L) / 8000f)
            } else 1f
            MediaSurface(
                source = src,
                kind = slot.kind,
                crop = slot.crop,
                colorFilter = colorFilter,
                isPlaying = isPlaying,
                seekPositionMs = playheadMs % slot.videoDurationMs.coerceAtLeast(1000L),
                volume = volume,
                kenBurnsZoom = zoom,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.AddPhotoAlternate,
                    contentDescription = "Add media to slot ${slot.index + 1}",
                    tint = ElectricCyan,
                    modifier = Modifier.size(24.dp),
                )
                Text("Slot ${slot.index + 1}", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
            }
        }
    }
}

@Composable
private fun MediaSurface(
    source: ClipSource,
    kind: MediaKind,
    crop: CropSettings,
    colorFilter: ColorFilter,
    isPlaying: Boolean,
    seekPositionMs: Long,
    volume: Float,
    kenBurnsZoom: Float,
    modifier: Modifier = Modifier,
) {
    val c = crop.normalized()
    val cropW = (c.right - c.left).coerceAtLeast(0.15f)
    val cropH = (c.bottom - c.top).coerceAtLeast(0.15f)
    val cropZoom = (1f / min(cropW, cropH)).coerceIn(1f, 3.5f)
    val centerOffsetX = (0.5f - (c.left + c.right) / 2f)
    val centerOffsetY = (0.5f - (c.top + c.bottom) / 2f)

    Box(
        modifier = modifier
            .clipToBounds()
            .graphicsLayer {
                val totalZoom = cropZoom * kenBurnsZoom
                translationX = centerOffsetX * size.width * cropZoom
                translationY = centerOffsetY * size.height * cropZoom
                scaleX = (if (c.flipH) -totalZoom else totalZoom)
                scaleY = (if (c.flipV) -totalZoom else totalZoom)
                rotationZ = c.rotationDeg.toFloat()
            },
    ) {
        if (kind == MediaKind.VIDEO && source is ClipSource.DeviceUri) {
            SyncedVideoTexture(
                uriString = source.uriString,
                isPlaying = isPlaying,
                seekPositionMs = seekPositionMs,
                volume = volume,
                modifier = Modifier.fillMaxSize(),
            )
        } else {
            val model: Any = when (source) {
                is ClipSource.SampleDrawable -> source.resId
                is ClipSource.DeviceUri -> Uri.parse(source.uriString)
            }
            val previewPainter = if (LocalInspectionMode.current && source is ClipSource.SampleDrawable) {
                painterResource(source.resId)
            } else null
            AsyncImage(
                model = model,
                contentDescription = source.label,
                placeholder = previewPainter,
                error = previewPainter,
                colorFilter = colorFilter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}

@Composable
private fun SyncedVideoTexture(
    uriString: String,
    isPlaying: Boolean,
    seekPositionMs: Long,
    volume: Float,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var mediaPlayer by remember(uriString) { mutableStateOf<MediaPlayer?>(null) }
    var isPrepared by remember(uriString) { mutableStateOf(false) }

    DisposableEffect(uriString) {
        onDispose {
            try { mediaPlayer?.stop() } catch (_: Exception) {}
            try { mediaPlayer?.release() } catch (_: Exception) {}
            mediaPlayer = null
            isPrepared = false
        }
    }

    LaunchedEffect(isPlaying, volume, isPrepared, mediaPlayer) {
        val mp = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        try {
            mp.setVolume(volume, volume)
            if (isPlaying && !mp.isPlaying) mp.start()
            else if (!isPlaying && mp.isPlaying) mp.pause()
        } catch (_: Exception) {}
    }

    LaunchedEffect(seekPositionMs, isPlaying, isPrepared) {
        val mp = mediaPlayer ?: return@LaunchedEffect
        if (!isPrepared) return@LaunchedEffect
        try {
            val drift = abs(mp.currentPosition - seekPositionMs.toInt())
            if ((!isPlaying && drift > 120) || drift > 450) {
                mp.seekTo(seekPositionMs.toInt())
            }
        } catch (_: Exception) {}
    }

    AndroidView(
        factory = { ctx ->
            TextureView(ctx).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(surfaceTexture: SurfaceTexture, width: Int, height: Int) {
                        val mp = MediaPlayer()
                        try {
                            mp.setSurface(Surface(surfaceTexture))
                            mp.setAudioAttributes(
                                AudioAttributes.Builder()
                                    .setUsage(AudioAttributes.USAGE_MEDIA)
                                    .setContentType(AudioAttributes.CONTENT_TYPE_MOVIE)
                                    .build(),
                            )
                            mp.setDataSource(context, Uri.parse(uriString))
                            mp.isLooping = true
                            mp.setOnPreparedListener {
                                isPrepared = true
                                it.setVolume(volume, volume)
                                it.seekTo(seekPositionMs.toInt())
                                if (isPlaying) it.start()
                            }
                            mp.prepareAsync()
                            mediaPlayer = mp
                        } catch (_: Exception) {
                            mp.release()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(surface: SurfaceTexture, width: Int, height: Int) = Unit

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        try {
                            mediaPlayer?.stop()
                            mediaPlayer?.release()
                        } catch (_: Exception) {}
                        mediaPlayer = null
                        isPrepared = false
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
        modifier = modifier,
    )
}

@Composable
private fun DraggableOverlayView(
    overlay: OverlayItem,
    playheadMs: Long,
    stageWidthPx: Float,
    stageHeightPx: Float,
    isSelected: Boolean,
    onSelect: () -> Unit,
    onTransform: (Float?, Float?, Float?, Float?) -> Unit,
    onDelete: () -> Unit,
    onDoubleTapText: (OverlayItem.TextOverlay) -> Unit,
) {
    val latestOnTransform by rememberUpdatedState(onTransform)
    var xNorm by remember(overlay.id) { mutableFloatStateOf(overlay.xNorm) }
    var yNorm by remember(overlay.id) { mutableFloatStateOf(overlay.yNorm) }
    var scaleVal by remember(overlay.id) { mutableFloatStateOf(overlay.scale) }
    var rotVal by remember(overlay.id) { mutableFloatStateOf(overlay.rotationDeg) }

    LaunchedEffect(overlay.xNorm, overlay.yNorm, overlay.scale, overlay.rotationDeg) {
        xNorm = overlay.xNorm
        yNorm = overlay.yNorm
        scaleVal = overlay.scale
        rotVal = overlay.rotationDeg
    }

    val localMs = (playheadMs - overlay.startMs).coerceAtLeast(0L)
    val resolvedKf = interpolateKeyframes(
        keyframes = overlay.keyframes,
        localTimeMs = localMs,
        fallback = ResolvedTransform(xNorm, yNorm, scaleVal, rotVal, overlay.opacity),
    )
    val displayX = if (overlay.keyframes.size >= 2) resolvedKf.xNorm else xNorm
    val displayY = if (overlay.keyframes.size >= 2) resolvedKf.yNorm else yNorm
    val displayScale = if (overlay.keyframes.size >= 2) resolvedKf.scale else scaleVal
    val displayRot = if (overlay.keyframes.size >= 2) resolvedKf.rotationDeg else rotVal
    val displayOpacity = resolvedKf.opacity

    val anim = if (overlay is OverlayItem.TextOverlay) {
        computeTextAnimation(
            animation = overlay.animation,
            localMs = localMs,
            durationMs = (overlay.endMs - overlay.startMs).coerceAtLeast(400L),
        )
    } else {
        com.example.model.OverlayAnimState()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .offset {
                IntOffset(
                    x = ((displayX - 0.5f) * stageWidthPx).roundToInt(),
                    y = (((displayY + anim.offsetYFraction) - 0.5f) * stageHeightPx).roundToInt(),
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    val s = displayScale * anim.scale
                    scaleX = s
                    scaleY = s
                    rotationZ = displayRot
                    alpha = (displayOpacity * anim.alpha).coerceIn(0f, 1f)
                }
                .then(
                    if (isSelected) {
                        Modifier
                            .border(1.5.dp, ElectricCyan, RoundedCornerShape(10.dp))
                            .padding(4.dp)
                    } else Modifier,
                )
                .pointerInput(overlay.id, stageWidthPx, stageHeightPx) {
                    detectTransformGestures { _, pan, zoom, rotation ->
                        onSelect()
                        xNorm = (xNorm + pan.x / stageWidthPx).coerceIn(0.06f, 0.94f)
                        yNorm = (yNorm + pan.y / stageHeightPx).coerceIn(0.06f, 0.94f)
                        scaleVal = (scaleVal * zoom).coerceIn(0.45f, 3.0f)
                        rotVal = (rotVal + rotation) % 360f
                        latestOnTransform(xNorm, yNorm, scaleVal, rotVal)
                    }
                }
                .clickable {
                    if (isSelected && overlay is OverlayItem.TextOverlay) {
                        onDoubleTapText(overlay)
                    } else {
                        onSelect()
                    }
                }
                .testTag("overlay_item_${overlay.id}"),
        ) {
            Box(modifier = Modifier.applyShapeMask(overlay.mask)) {
                when (overlay) {
                    is OverlayItem.TextOverlay -> RichTextOverlayContent(overlay)
                    is OverlayItem.StickerOverlay -> RichStickerOverlayContent(overlay)
                }
            }

            if (isSelected) {
                // Top-Right Delete Button
                Surface(
                    shape = CircleShape,
                    color = CoralPulse,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 12.dp, y = (-12).dp)
                        .minimumInteractiveComponentSize()
                        .size(22.dp)
                        .clickable { onDelete() },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Remove overlay",
                            tint = InkPrimary,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }

                // Bottom-Right One-Finger Resize & Rotate Handle
                Surface(
                    shape = CircleShape,
                    color = ElectricCyan,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .offset(x = 12.dp, y = 12.dp)
                        .size(22.dp)
                        .pointerInput(overlay.id) {
                            detectDragGestures { change, drag ->
                                change.consume()
                                onSelect()
                                val scaleDelta = (drag.x + drag.y) / 180f
                                val rotDelta = atan2(drag.y, drag.x) * 0.08f
                                scaleVal = (scaleVal + scaleDelta).coerceIn(0.45f, 3.0f)
                                if (hypot(drag.x, drag.y) > 4f && abs(drag.x - drag.y) > 3f) {
                                    rotVal = (rotVal + drag.x * 0.35f) % 360f
                                } else {
                                    rotVal = (rotVal + rotDelta) % 360f
                                }
                                latestOnTransform(null, null, scaleVal, rotVal)
                            }
                        },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Filled.RotateRight,
                            contentDescription = "Resize or rotate",
                            tint = InkOnAccent,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun RichTextOverlayContent(overlay: OverlayItem.TextOverlay) {
    val textColor = Color(overlay.colorArgb)
    val bgColor = if (overlay.showBackground) Color(overlay.bgColorArgb) else Color.Transparent
    val align = when (overlay.alignment) {
        OverlayTextAlign.LEFT -> TextAlign.Start
        OverlayTextAlign.CENTER -> TextAlign.Center
        OverlayTextAlign.RIGHT -> TextAlign.End
    }
    val hasBengali = remember(overlay.text) { containsBengali(overlay.text) }
    val annotated = remember(overlay.text, overlay.font) {
        buildMixedLanguageAnnotatedText(overlay.text, overlay.font)
    }
    val fontFamily = remember(overlay.font) { overlay.font.composeFontFamily }
    val baseStyle = MaterialTheme.typography.titleLarge.copy(
        fontFamily = fontFamily,
        fontSize = overlay.fontSizeSp.sp,
        // Bengali Script Protection: zero tracking, generous 1.5x line height, no synthetic bold/italic
        letterSpacing = if (hasBengali) 0.sp else 0.2.sp,
        lineHeight = (overlay.fontSizeSp * if (hasBengali) 1.5f else 1.2f).sp,
        fontSynthesis = if (hasBengali) FontSynthesis.None else FontSynthesis.All,
        textAlign = align,
    )
    val shape = RoundedCornerShape(10.dp)

    val textBrush: Brush? = when {
        overlay.useGoldGradient -> Brush.verticalGradient(
            colors = listOf(
                Color(0xFFFFF3B0),
                Color(0xFFFFD54F),
                Color(0xFFD99018),
            ),
        )
        overlay.isNeonGradient -> Brush.horizontalGradient(
            colors = listOf(
                Color(0xFF00E5FF),
                Color(0xFFB388FF),
                Color(0xFFFF2EE6),
            ),
        )
        else -> null
    }

    val resolvedShadow: Shadow? = when {
        overlay.glowColorArgb != null && overlay.glowRadiusDp > 0f ->
            Shadow(
                color = Color(overlay.glowColorArgb),
                offset = Offset.Zero,
                blurRadius = overlay.glowRadiusDp * 1.4f,
            )
        overlay.stylePreset == TextStylePreset.NEON_GLOW ->
            Shadow(color = textColor, blurRadius = 20f)
        overlay.showShadow ->
            Shadow(color = Color.Black.copy(alpha = 0.8f), offset = Offset(2f, 3f), blurRadius = 6f)
        else -> null
    }

    Box(
        modifier = Modifier
            .background(bgColor, shape)
            .padding(
                horizontal = if (overlay.showBackground) 12.dp else 8.dp,
                vertical = if (overlay.showBackground) 6.dp else if (hasBengali) 4.dp else 2.dp,
            ),
        contentAlignment = when (overlay.alignment) {
            OverlayTextAlign.LEFT -> Alignment.CenterStart
            OverlayTextAlign.CENTER -> Alignment.Center
            OverlayTextAlign.RIGHT -> Alignment.CenterEnd
        },
    ) {
        if (overlay.showOutline) {
            Text(
                text = annotated,
                style = baseStyle.copy(
                    drawStyle = Stroke(
                        width = (overlay.outlineWidthDp * 1.7f).coerceAtLeast(2f),
                        join = StrokeJoin.Round,
                    ),
                ),
                color = Color(overlay.outlineColorArgb),
                maxLines = 3,
            )
        }
        val fillStyle = if (textBrush != null) {
            baseStyle.copy(brush = textBrush, shadow = resolvedShadow)
        } else {
            baseStyle.copy(color = textColor, shadow = resolvedShadow)
        }
        Text(
            text = annotated,
            style = fillStyle,
            maxLines = 3,
        )
    }
}

@Composable
private fun RichStickerOverlayContent(overlay: OverlayItem.StickerOverlay) {
    val customUri = overlay.customImageUri
    when {
        customUri != null -> {
            AsyncImage(
                model = Uri.parse(customUri),
                contentDescription = "Custom sticker",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(92.dp),
            )
        }
        overlay.isBadgeStyle -> {
            Surface(
                color = StudioSurfaceElevated.copy(alpha = 0.92f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.5.dp, Color(overlay.accentArgb)),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Text(text = overlay.symbol, fontSize = 18.sp, color = Color(overlay.accentArgb))
                    if (overlay.caption.isNotBlank()) {
                        Text(
                            text = overlay.caption,
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.ExtraBold),
                            color = Color(overlay.accentArgb),
                        )
                    }
                }
            }
        }
        else -> {
            Text(
                text = overlay.symbol,
                fontSize = 44.sp,
                color = Color(overlay.accentArgb),
                modifier = Modifier.padding(4.dp),
            )
        }
    }
}

@Composable
private fun InteractiveCropBoxOverlay(
    crop: CropSettings,
    onCropChange: (CropSettings, Boolean) -> Unit,
) {
    val latestCrop by rememberUpdatedState(crop)
    val latestOnChange by rememberUpdatedState(onCropChange)
    var activeHandle by remember { mutableStateOf<Int?>(null) }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(Unit) {
                detectDragGestures(
                    onDragStart = { start ->
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val nx = start.x / w
                        val ny = start.y / h
                        val c = latestCrop
                        val corners = listOf(
                            Offset(c.left, c.top),
                            Offset(c.right, c.top),
                            Offset(c.left, c.bottom),
                            Offset(c.right, c.bottom),
                        )
                        val nearest = corners.withIndex().minByOrNull { (_, pt) ->
                            (pt.x - nx) * (pt.x - nx) + (pt.y - ny) * (pt.y - ny)
                        }
                        activeHandle = nearest?.index ?: 0
                    },
                    onDragEnd = {
                        latestOnChange(latestCrop, true)
                        activeHandle = null
                    },
                    onDragCancel = { activeHandle = null },
                    onDrag = { change, drag ->
                        change.consume()
                        val w = size.width.toFloat().coerceAtLeast(1f)
                        val h = size.height.toFloat().coerceAtLeast(1f)
                        val dx = drag.x / w
                        val dy = drag.y / h
                        val c = latestCrop
                        val next = when (activeHandle) {
                            0 -> c.copy(left = c.left + dx, top = c.top + dy)
                            1 -> c.copy(right = c.right + dx, top = c.top + dy)
                            2 -> c.copy(left = c.left + dx, bottom = c.bottom + dy)
                            3 -> c.copy(right = c.right + dx, bottom = c.bottom + dy)
                            else -> c
                        }.normalized()
                        latestOnChange(next, false)
                    },
                )
            }
            .testTag("visual_crop_box"),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val l = crop.left * size.width
            val t = crop.top * size.height
            val r = crop.right * size.width
            val b = crop.bottom * size.height
            val cropRect = Rect(l, t, r, b)

            val dimColor = Color.Black.copy(alpha = 0.56f)
            drawRect(dimColor, Offset.Zero, Size(size.width, t))
            drawRect(dimColor, Offset(0f, b), Size(size.width, size.height - b))
            drawRect(dimColor, Offset(0f, t), Size(l, b - t))
            drawRect(dimColor, Offset(r, t), Size(size.width - r, b - t))

            drawRect(
                color = ElectricCyan,
                topLeft = cropRect.topLeft,
                size = cropRect.size,
                style = Stroke(width = 2.dp.toPx()),
            )

            val gridColor = Color.White.copy(alpha = 0.45f)
            val thirdW = cropRect.width / 3f
            val thirdH = cropRect.height / 3f
            drawLine(gridColor, Offset(l + thirdW, t), Offset(l + thirdW, b), 1.dp.toPx())
            drawLine(gridColor, Offset(l + thirdW * 2, t), Offset(l + thirdW * 2, b), 1.dp.toPx())
            drawLine(gridColor, Offset(l, t + thirdH), Offset(r, t + thirdH), 1.dp.toPx())
            drawLine(gridColor, Offset(l, t + thirdH * 2), Offset(r, t + thirdH * 2), 1.dp.toPx())

            val arm = 18.dp.toPx()
            val thick = 4.dp.toPx()
            drawLine(ElectricCyan, Offset(l, t), Offset(l + arm, t), thick)
            drawLine(ElectricCyan, Offset(l, t), Offset(l, t + arm), thick)
            drawLine(ElectricCyan, Offset(r, t), Offset(r - arm, t), thick)
            drawLine(ElectricCyan, Offset(r, t), Offset(r, t + arm), thick)
            drawLine(ElectricCyan, Offset(l, b), Offset(l + arm, b), thick)
            drawLine(ElectricCyan, Offset(l, b), Offset(l, b - arm), thick)
            drawLine(ElectricCyan, Offset(r, b), Offset(r - arm, b), thick)
            drawLine(ElectricCyan, Offset(r, b), Offset(r, b - arm), thick)
        }
    }
}

@Composable
private fun EmptyCanvasPlaceholder() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        DuggiLogoMark(size = 48.dp)
        Spacer(Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
            modifier = Modifier.testTag("empty_state_brand_title"),
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "Tap Media below to add clips and start editing",
            style = MaterialTheme.typography.bodySmall,
            color = InkSecondary,
            textAlign = TextAlign.Center,
        )
    }
}
