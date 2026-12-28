package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.ClipSource
import com.example.model.EditorUiState
import com.example.model.FilterPreset
import com.example.model.INSTA_FILTER_PRESETS
import com.example.model.InstaFilterOverlayLayer
import com.example.model.MediaKind
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max

/**
 * Clean mobile-friendly "Insta Filters" strip with live playhead frame thumbnails,
 * a smooth 0%–100% Intensity slider, and a tactile Hold-to-Compare eye button.
 */
@Composable
fun InstaFiltersStrip(
    state: EditorUiState,
    isHoldComparing: Boolean,
    onSelectFilter: (FilterPreset) -> Unit,
    onIntensityChange: (Float) -> Unit,
    onHoldCompareChange: (Boolean) -> Unit,
    onResetEffects: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    // Release hold-compare safely if the drawer closes or leaves composition
    DisposableEffect(Unit) {
        onDispose { onHoldCompareChange(false) }
    }

    // Resolve the current active clip (or first populated collage slot) for live thumbnails
    val activeClip = state.activeClip
    val collageFallback = remember(state.collage) {
        if (state.collage.isActive) {
            state.collage.slots.firstOrNull { it.source != null }
        } else null
    }
    val thumbSource: ClipSource? = activeClip?.source ?: collageFallback?.source
    val thumbKind: MediaKind = activeClip?.kind ?: collageFallback?.kind ?: MediaKind.PHOTO

    // Quantize seek time to reduce decoder thrashing while still reflecting scene changes
    val rawSeekMs = remember(activeClip?.id, state.playheadMs, state.activeClipStartMs) {
        if (activeClip != null && activeClip.kind == MediaKind.VIDEO) {
            val localMs = (state.playheadMs - state.activeClipStartMs).coerceAtLeast(0L)
            val progress = (localMs.toFloat() / activeClip.durationMs.coerceAtLeast(1L).toFloat())
                .coerceIn(0f, 1f)
            activeClip.speed.mapProgressToSourceMs(
                progressNorm = progress,
                sourceTrimStartMs = activeClip.trimStartMs,
                sourceTrimSpanMs = activeClip.rawTrimDurationMs,
            )
        } else 0L
    }
    val quantizedSeekMs = if (thumbKind == MediaKind.VIDEO) (rawSeekMs / 1500L) * 1500L else 0L

    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }
    LaunchedEffect(thumbSource, thumbKind, quantizedSeekMs) {
        val loaded = if (thumbSource != null) {
            loadFilterThumbnail(context, thumbSource, thumbKind, quantizedSeekMs)
        } else null
        previewBitmap = loaded?.asImageBitmap()
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        // Section header with title + Hold-to-Compare Eye button + Reset
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Insta Filters",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = InkPrimary,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                // Hold to Compare Eye Control (minimum 48dp touch target)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isHoldComparing) ElectricCyan else StudioSurfaceElevated,
                    border = BorderStroke(1.dp, if (isHoldComparing) ElectricCyan else StudioOutline),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .semantics { contentDescription = "Hold to compare original video" }
                        .pointerInput(Unit) {
                            detectTapGestures(
                                onPress = {
                                    onHoldCompareChange(true)
                                    try {
                                        tryAwaitRelease()
                                    } finally {
                                        onHoldCompareChange(false)
                                    }
                                },
                            )
                        }
                        .testTag("insta_filter_hold_compare"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = if (isHoldComparing) Icons.Filled.Visibility else Icons.Outlined.Visibility,
                            contentDescription = null,
                            tint = if (isHoldComparing) InkOnAccent else ElectricCyan,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = if (isHoldComparing) "Original" else "Compare",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.sp,
                            ),
                            color = if (isHoldComparing) InkOnAccent else InkPrimary,
                        )
                    }
                }

                OutlinedButton(
                    onClick = onResetEffects,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .height(34.dp)
                        .testTag("reset_effects_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = "Reset effects",
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("Reset", style = MaterialTheme.typography.labelSmall)
                }
            }
        }

        // Horizontally scrollable live thumbnail cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .testTag("insta_filters_strip"),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            INSTA_FILTER_PRESETS.forEach { preset ->
                val selected = state.filterPreset == preset
                val filterColorMatrix = remember(preset) {
                    ColorFilter.colorMatrix(ColorMatrix(preset.matrix))
                }
                Column(
                    modifier = Modifier
                        .width(62.dp)
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            onSelectFilter(preset)
                            if (preset != FilterPreset.NONE && state.filterIntensity <= 0.02f) {
                                onIntensityChange(1f)
                            }
                        }
                        .testTag("filter_${preset.name}"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = StudioSurfaceElevated,
                        border = BorderStroke(
                            width = if (selected) 2.dp else 1.dp,
                            color = if (selected) ElectricCyan else StudioOutline,
                        ),
                        modifier = Modifier
                            .width(62.dp)
                            .height(62.dp),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (previewBitmap != null) {
                                Image(
                                    bitmap = previewBitmap!!,
                                    contentDescription = "${preset.label} filter preview",
                                    contentScale = ContentScale.Crop,
                                    colorFilter = filterColorMatrix,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            } else {
                                // Clean fallback gradient preview when no clip is loaded
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    Color(preset.previewTint),
                                                    Color(0xFF1F2937),
                                                ),
                                            ),
                                        ),
                                )
                            }

                            // Render the exact tint/glow/vignette overlay on top of the thumbnail
                            InstaFilterOverlayLayer(
                                preset = preset,
                                intensity = 1f,
                                modifier = Modifier.fillMaxSize(),
                            )

                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .fillMaxWidth()
                                        .height(3.dp)
                                        .background(ElectricCyan),
                                )
                            }
                        }
                    }
                    Text(
                        text = preset.label,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) ElectricCyan else InkSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        // Single clean Intensity slider directly below the strip
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = "Intensity",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                color = if (state.filterPreset == FilterPreset.NONE) InkSecondary.copy(alpha = 0.5f) else InkSecondary,
            )
            Slider(
                value = state.filterIntensity,
                onValueChange = onIntensityChange,
                valueRange = 0f..1f,
                enabled = state.filterPreset != FilterPreset.NONE,
                colors = SliderDefaults.colors(
                    thumbColor = ElectricCyan,
                    activeTrackColor = ElectricCyan,
                    inactiveTrackColor = StudioOutline,
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .testTag("insta_filter_intensity_slider"),
            )
            Text(
                text = "${(state.filterIntensity * 100).toInt()}%",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (state.filterPreset == FilterPreset.NONE) InkSecondary.copy(alpha = 0.5f) else ElectricCyan,
                ),
                modifier = Modifier.width(34.dp),
            )
        }
    }
}

private suspend fun loadFilterThumbnail(
    context: Context,
    source: ClipSource,
    kind: MediaKind,
    seekMs: Long,
): Bitmap? = withContext(Dispatchers.IO) {
    val targetPx = 160
    try {
        when (source) {
            is ClipSource.SampleDrawable -> {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeResource(context.resources, source.resId, bounds)
                val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                BitmapFactory.decodeResource(context.resources, source.resId, opts)
            }
            is ClipSource.DeviceUri -> {
                val uri = Uri.parse(source.uriString)
                if (kind == MediaKind.VIDEO) {
                    val retriever = MediaMetadataRetriever()
                    try {
                        retriever.setDataSource(context, uri)
                        val timeUs = (seekMs.coerceAtLeast(0L)) * 1000L
                        val raw = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                            retriever.getScaledFrameAtTime(
                                timeUs,
                                MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                                targetPx,
                                targetPx,
                            )
                        } else {
                            retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                        }
                        raw?.let { downscaleIfNeeded(it, targetPx) }
                    } finally {
                        try { retriever.release() } catch (_: Exception) {}
                    }
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, bounds)
                    }
                    val sample = computeInSampleSize(bounds.outWidth, bounds.outHeight, targetPx)
                    val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                    context.contentResolver.openInputStream(uri)?.use {
                        BitmapFactory.decodeStream(it, null, opts)
                    }
                }
            }
        }
    } catch (_: Exception) {
        null
    }
}

private fun computeInSampleSize(srcW: Int, srcH: Int, targetPx: Int): Int {
    var sample = 1
    val largest = max(srcW, srcH)
    if (largest <= 0) return 1
    while (largest / (sample * 2) >= targetPx) {
        sample *= 2
    }
    return sample
}

private fun downscaleIfNeeded(src: Bitmap, maxDim: Int): Bitmap {
    val largest = max(src.width, src.height)
    if (largest <= maxDim) return src
    val scale = maxDim.toFloat() / largest.toFloat()
    val w = (src.width * scale).toInt().coerceAtLeast(1)
    val h = (src.height * scale).toInt().coerceAtLeast(1)
    return Bitmap.createScaledBitmap(src, w, h, true).also {
        if (it !== src) src.recycle()
    }
}
