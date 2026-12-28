package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.NearMe
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material.icons.filled.ZoomIn
import androidx.compose.material.icons.filled.ZoomOut
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import com.example.model.KeyframePoint
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.model.AudioAnalysisState
import com.example.model.ClipSource
import com.example.model.EditorUiState
import androidx.compose.material.icons.filled.Lyrics
import com.example.model.LyricLine
import com.example.model.OverlayItem
import com.example.model.SelectedElement
import com.example.model.SilentRegion
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.AmberOverlaySoft
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CoralPulseSoft
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage
import kotlin.math.ceil

@Composable
fun MultiTrackTimeline(
    state: EditorUiState,
    onSeek: (Long) -> Unit,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onToggleKeyframe: () -> Unit,
    onFreezeFrame: () -> Unit,
    onDetectSilences: () -> Unit,
    onCutAllSilences: () -> Unit,
    onAutoBeats: () -> Unit,
    onToggleSnapToBeat: () -> Unit,
    onAddClip: () -> Unit,
    onSelectElement: (SelectedElement) -> Unit,
    onTrimClip: (String, Long, Long, Boolean) -> Unit,
    onTrimAudio: (Long, Long, Boolean) -> Unit,
    onTrimOverlay: (String, Long, Long) -> Unit,
    onTrimLyricLine: (String, Long, Long) -> Unit,
    onMoveLyricLine: (String, Long) -> Unit,
    onZoomChange: (Float) -> Unit,
    onOpenMusicTab: () -> Unit,
    onOpenRatioPicker: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val pxPerSecondDp = (46f * state.timelineZoom).dp
    val density = LocalDensity.current
    val pxPerSecond = with(density) { pxPerSecondDp.toPx() }
    val totalDurationMs = state.totalDurationMs.coerceAtLeast(1000L)
    val totalWidthDp = ((totalDurationMs / 1000f) * pxPerSecondDp.value).coerceAtLeast(300f).dp
    val scrollState = rememberScrollState()
    val latestOnSeek by rememberUpdatedState(onSeek)
    val latestTotalMs by rememberUpdatedState(totalDurationMs)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface,
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Slim minimal timeline header (+ Clip, optional Snap / Silence badges, Zoom)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .background(ObsidianBase)
                    .padding(horizontal = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(rememberScrollState()),
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ElectricCyan,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onAddClip() }
                            .testTag("timeline_add_clip"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Add,
                                contentDescription = stringResource(R.string.add_media),
                                tint = InkOnAccent,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Clip",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkOnAccent,
                            )
                        }
                    }

                    RatioPillButton(
                        selectedRatio = state.aspectRatio,
                        onClick = onOpenRatioPicker,
                        testTag = "editor_ratio_button",
                    )

                    if (state.beatMarkersMs.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (state.snapToBeat) AmberOverlaySoft else StudioSurfaceElevated,
                            border = BorderStroke(1.dp, if (state.snapToBeat) AmberOverlay else StudioOutline),
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onToggleSnapToBeat() }
                                .testTag("timeline_snap_indicator"),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(if (state.snapToBeat) AmberOverlay else InkTertiary),
                                )
                                Text(
                                    text = "Snap",
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = if (state.snapToBeat) AmberOverlay else InkSecondary,
                                )
                            }
                        }
                    }

                    if (state.silentRegions.isNotEmpty()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = CoralPulse,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable { onCutAllSilences() }
                                .testTag("timeline_cut_silences_chip"),
                        ) {
                            Text(
                                text = "Cut ${state.silentRegions.size} silent",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                            )
                        }
                    }
                }

                // Compact zoom pill
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                ) {
                    IconButton(
                        onClick = { onZoomChange(state.timelineZoom - 0.25f) },
                        modifier = Modifier.testTag("timeline_zoom_out"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomOut,
                            contentDescription = "Zoom out timeline",
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = "${"%.1f".format(state.timelineZoom)}x",
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkTertiary,
                    )
                    IconButton(
                        onClick = { onZoomChange(state.timelineZoom + 0.25f) },
                        modifier = Modifier.testTag("timeline_zoom_in"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ZoomIn,
                            contentDescription = "Zoom in timeline",
                            tint = InkSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(StudioOutline.copy(alpha = 0.6f)),
            )

            // Track labels column + Horizontally scrollable lanes
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 6.dp),
            ) {
                // Compact Track Labels with generous vertical breathing room
                Column(
                    modifier = Modifier
                        .width(34.dp)
                        .padding(start = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Spacer(Modifier.height(18.dp))
                    TrackIconLabel(
                        icon = if (state.collage.isActive) Icons.Filled.GridView else Icons.Filled.Videocam,
                        tint = if (state.collage.isActive) VioletCollage else ElectricCyan,
                        height = 46.dp,
                    )
                    TrackIconLabel(
                        icon = Icons.Filled.MusicNote,
                        tint = CoralPulse,
                        height = 34.dp,
                    )
                    TrackIconLabel(
                        icon = Icons.Filled.TextFields,
                        tint = AmberOverlay,
                        height = 28.dp,
                    )
                    if (state.lyricsVideo.lines.isNotEmpty()) {
                        TrackIconLabel(
                            icon = Icons.Filled.Lyrics,
                            tint = VioletCollage,
                            height = 28.dp,
                        )
                    }
                }

                // Scrollable Multi-Track Canvas + Playhead
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .horizontalScroll(scrollState)
                        .padding(end = 28.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(totalWidthDp)
                            .pointerInput(pxPerSecond) {
                                detectTapGestures { offset ->
                                    val ms = ((offset.x / pxPerSecond) * 1000f).toLong()
                                        .coerceIn(0L, latestTotalMs)
                                    latestOnSeek(ms)
                                }
                            },
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            // Time Ruler with Yellow Beat Marker Dots
                            TimeRuler(
                                totalDurationMs = totalDurationMs,
                                pxPerSecondDp = pxPerSecondDp,
                                beatMarkersMs = state.beatMarkersMs,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(18.dp)
                                    .pointerInput(pxPerSecond) {
                                        detectDragGestures { change, _ ->
                                            change.consume()
                                            val ms = ((change.position.x / pxPerSecond) * 1000f).toLong()
                                                .coerceIn(0L, latestTotalMs)
                                            latestOnSeek(ms)
                                        }
                                    },
                            )

                            // Track 1: Video / Collage Track
                            if (state.collage.isActive) {
                                Box(
                                    modifier = Modifier
                                        .width(totalWidthDp)
                                        .height(46.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(VioletCollage.copy(alpha = 0.25f))
                                        .border(1.5.dp, VioletCollage, RoundedCornerShape(8.dp))
                                        .padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.CenterStart,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.GridView,
                                            contentDescription = null,
                                            tint = VioletCollage,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Collage • ${state.collage.layout.label} (${state.collage.layout.slotCount} slots)",
                                            style = MaterialTheme.typography.labelLarge,
                                            color = InkPrimary,
                                        )
                                    }
                                }
                            } else {
                                Box(modifier = Modifier.height(46.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxHeight(),
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        state.clips.forEach { clip ->
                                            val clipWidthDp = ((clip.durationMs / 1000f) * pxPerSecondDp.value)
                                                .coerceAtLeast(36f).dp
                                            val selected = (state.selectedElement as? SelectedElement.Clip)?.clipId == clip.id
                                            TimelineClipBlock(
                                                source = clip.source,
                                                title = clip.title,
                                                width = clipWidthDp,
                                                durationMs = clip.durationMs,
                                                keyframes = clip.keyframes,
                                                isSelected = selected,
                                                pxPerSecond = pxPerSecond,
                                                onSelect = { onSelectElement(SelectedElement.Clip(clip.id)) },
                                                onDragLeftHandle = { deltaMs, commit ->
                                                    onTrimClip(clip.id, clip.trimStartMs + deltaMs, clip.trimEndMs, commit)
                                                },
                                                onDragRightHandle = { deltaMs, commit ->
                                                    onTrimClip(clip.id, clip.trimStartMs, clip.trimEndMs + deltaMs, commit)
                                                },
                                            )
                                        }
                                    }
                                    // Red highlight bands over detected silent regions (>0.6s)
                                    SilenceOverlayBands(
                                        silences = state.silentRegions,
                                        pxPerSecondDp = pxPerSecondDp,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                }
                            }

                            // Subtle hairline divider separating Video and Audio
                            Box(
                                modifier = Modifier
                                    .width(totalWidthDp)
                                    .padding(vertical = 1.dp)
                                    .height(1.dp)
                                    .background(StudioOutline.copy(alpha = 0.35f)),
                            )

                            // Track 2: Music / Audio Track
                            val audio = state.audioTrack
                            if (audio != null) {
                                val startOffsetDp = ((audio.startOnTimelineMs / 1000f) * pxPerSecondDp.value).dp
                                val widthDp = ((audio.durationMs / 1000f) * pxPerSecondDp.value)
                                    .coerceAtLeast(48f).dp
                                val selected = state.selectedElement is SelectedElement.Audio
                                Box(modifier = Modifier.height(34.dp).fillMaxWidth()) {
                                    AudioTrackBlock(
                                        title = audio.title,
                                        peaks = audio.waveformPeaks,
                                        fadeIn = audio.fadeIn,
                                        fadeOut = audio.fadeOut,
                                        isSelected = selected,
                                        beatCount = state.beatMarkersMs.size,
                                        pxPerSecond = pxPerSecond,
                                        modifier = Modifier
                                            .offset(x = startOffsetDp)
                                            .width(widthDp)
                                            .fillMaxHeight(),
                                        onSelect = { onSelectElement(SelectedElement.Audio) },
                                        onAutoBeats = onAutoBeats,
                                        onDragLeft = { deltaMs, commit ->
                                            onTrimAudio(audio.trimStartMs + deltaMs, audio.trimEndMs, commit)
                                        },
                                        onDragRight = { deltaMs, commit ->
                                            onTrimAudio(audio.trimStartMs, audio.trimEndMs + deltaMs, commit)
                                        },
                                    )
                                    SilenceOverlayBands(
                                        silences = state.silentRegions,
                                        pxPerSecondDp = pxPerSecondDp,
                                        modifier = Modifier.matchParentSize(),
                                    )
                                    // Synthesized Vlog SFX markers on Audio track
                                    state.sfxPlacements.forEach { sfx ->
                                        val sfxOffsetDp = ((sfx.startMs / 1000f) * pxPerSecondDp.value).dp
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AmberOverlay,
                                            modifier = Modifier
                                                .offset(x = sfxOffsetDp, y = 4.dp)
                                                .height(20.dp),
                                        ) {
                                            Text(
                                                text = "${sfx.type.emoji} ${sfx.type.label}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkOnAccent,
                                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                                            )
                                        }
                                    }
                                }
                            } else if (state.sfxPlacements.isNotEmpty()) {
                                Box(modifier = Modifier.height(30.dp).width(totalWidthDp)) {
                                    state.sfxPlacements.forEach { sfx ->
                                        val sfxOffsetDp = ((sfx.startMs / 1000f) * pxPerSecondDp.value).dp
                                        Surface(
                                            shape = RoundedCornerShape(6.dp),
                                            color = AmberOverlay,
                                            border = BorderStroke(1.dp, ObsidianBase),
                                            modifier = Modifier
                                                .offset(x = sfxOffsetDp, y = 4.dp)
                                                .height(22.dp)
                                                .clickable { onSeek(sfx.startMs) },
                                        ) {
                                            Text(
                                                text = "${sfx.type.emoji} ${sfx.type.label}",
                                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                                color = InkOnAccent,
                                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            )
                                        }
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = StudioSurfaceElevated.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, StudioOutline),
                                    modifier = Modifier
                                        .width(totalWidthDp.coerceAtMost(240.dp))
                                        .height(30.dp)
                                        .clickable { onOpenMusicTab() }
                                        .testTag("timeline_empty_music_track"),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.MusicNote,
                                            contentDescription = null,
                                            tint = CoralPulse,
                                            modifier = Modifier.size(14.dp),
                                        )
                                        Text(
                                            text = "+ Add music track (MP3/WAV/M4A)",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = InkSecondary,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }

                            // Subtle hairline divider separating Audio and Overlays
                            Box(
                                modifier = Modifier
                                    .width(totalWidthDp)
                                    .padding(vertical = 1.dp)
                                    .height(1.dp)
                                    .background(StudioOutline.copy(alpha = 0.35f)),
                            )

                            // Track 3: Stickers & Text Overlays Track
                            Box(
                                modifier = Modifier
                                    .width(totalWidthDp)
                                    .height(28.dp),
                            ) {
                                if (state.overlays.isEmpty()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(StudioSurfaceElevated.copy(alpha = 0.35f)),
                                        contentAlignment = Alignment.CenterStart,
                                    ) {
                                        Text(
                                            text = "No text or sticker overlays",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkTertiary,
                                            modifier = Modifier.padding(horizontal = 8.dp),
                                        )
                                    }
                                } else {
                                    state.overlays.forEach { item ->
                                        val startX = ((item.startMs / 1000f) * pxPerSecondDp.value).dp
                                        val spanW = (((item.endMs - item.startMs) / 1000f) * pxPerSecondDp.value)
                                            .coerceAtLeast(36f).dp
                                        val selected = (state.selectedElement as? SelectedElement.Overlay)?.overlayId == item.id
                                        OverlayTrackPill(
                                            item = item,
                                            isSelected = selected,
                                            pxPerSecond = pxPerSecond,
                                            modifier = Modifier
                                                .offset(x = startX)
                                                .width(spanW)
                                                .fillMaxHeight(),
                                            onSelect = { onSelectElement(SelectedElement.Overlay(item.id)) },
                                            onDragLeft = { deltaMs ->
                                                onTrimOverlay(item.id, item.startMs + deltaMs, item.endMs)
                                            },
                                            onDragRight = { deltaMs ->
                                                onTrimOverlay(item.id, item.startMs, item.endMs + deltaMs)
                                            },
                                        )
                                    }
                                }
                            }

                            // Track 4: Dedicated Lyrics Track (drag/move & trim)
                            if (state.lyricsVideo.lines.isNotEmpty()) {
                                Box(
                                    modifier = Modifier
                                        .width(totalWidthDp)
                                        .padding(vertical = 1.dp)
                                        .height(1.dp)
                                        .background(StudioOutline.copy(alpha = 0.35f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(totalWidthDp)
                                        .height(28.dp),
                                ) {
                                    state.lyricsVideo.lines.forEach { line ->
                                        val startX = ((line.startMs / 1000f) * pxPerSecondDp.value).dp
                                        val spanW = (((line.endMs - line.startMs) / 1000f) * pxPerSecondDp.value)
                                            .coerceAtLeast(36f).dp
                                        val active = state.playheadMs in line.startMs..line.endMs
                                        LyricTrackPill(
                                            line = line,
                                            isActive = active,
                                            pxPerSecond = pxPerSecond,
                                            modifier = Modifier
                                                .offset(x = startX)
                                                .width(spanW)
                                                .fillMaxHeight(),
                                            onTap = { latestOnSeek(line.startMs) },
                                            onDragLeft = { deltaMs ->
                                                onTrimLyricLine(line.id, line.startMs + deltaMs, line.endMs)
                                            },
                                            onDragRight = { deltaMs ->
                                                onTrimLyricLine(line.id, line.startMs, line.endMs + deltaMs)
                                            },
                                            onMove = { deltaMs ->
                                                onMoveLyricLine(line.id, deltaMs)
                                            },
                                        )
                                    }
                                }
                            }
                        }

                        val hasLyricsTrack = state.lyricsVideo.lines.isNotEmpty()
                        val guideHeightDp = if (hasLyricsTrack) 155.dp else 126.dp
                        val scrubberHeightDp = if (hasLyricsTrack) 161.dp else 132.dp
                        val needleHeightDp = if (hasLyricsTrack) 149.dp else 120.dp

                        // Subtle vertical beat guide lines spanning tracks
                        if (state.beatMarkersMs.isNotEmpty()) {
                            Canvas(
                                modifier = Modifier
                                    .width(totalWidthDp)
                                    .height(guideHeightDp),
                            ) {
                                state.beatMarkersMs.forEach { beatMs ->
                                    val bx = (beatMs / 1000f) * pxPerSecond
                                    if (bx in 0f..size.width) {
                                        drawLine(
                                            color = AmberOverlay.copy(alpha = 0.25f),
                                            start = Offset(bx, 18.dp.toPx()),
                                            end = Offset(bx, size.height),
                                            strokeWidth = 1.dp.toPx(),
                                        )
                                    }
                                }
                            }
                        }

                        // Glowing vertical Playhead Scrubber Needle
                        val playheadX = ((state.playheadMs / 1000f) * pxPerSecondDp.value).dp
                        Box(
                            modifier = Modifier
                                .offset(x = playheadX - 8.dp)
                                .width(16.dp)
                                .height(scrubberHeightDp)
                                .pointerInput(pxPerSecond) {
                                    detectDragGestures { change, drag ->
                                        change.consume()
                                        val deltaMs = ((drag.x / pxPerSecond) * 1000f).toLong()
                                        latestOnSeek((state.playheadMs + deltaMs).coerceIn(0L, latestTotalMs))
                                    }
                                },
                            contentAlignment = Alignment.TopCenter,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(RoundedCornerShape(2.dp))
                                        .background(ElectricCyan),
                                )
                                Box(
                                    modifier = Modifier
                                        .width(2.dp)
                                        .height(needleHeightDp)
                                        .background(ElectricCyan),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TimelineActionChip(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    enabled: Boolean,
    tint: Color = InkPrimary,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceElevated,
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) tint else InkTertiary,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = if (enabled) InkPrimary else InkTertiary,
            )
        }
    }
}

@Composable
private fun TrackIconLabel(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    height: Dp,
) {
    Box(
        modifier = Modifier
            .width(26.dp)
            .height(height)
            .clip(RoundedCornerShape(6.dp))
            .background(StudioSurfaceElevated),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp),
        )
    }
}

@Composable
private fun TimeRuler(
    totalDurationMs: Long,
    pxPerSecondDp: Dp,
    beatMarkersMs: List<Long>,
    modifier: Modifier = Modifier,
) {
    val totalSeconds = ceil(totalDurationMs / 1000.0).toInt().coerceAtLeast(1)
    Box(modifier = modifier) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = pxPerSecondDp.toPx()
            for (s in 0..totalSeconds) {
                val x = s * stepPx
                drawLine(
                    color = StudioOutline,
                    start = Offset(x, size.height * 0.35f),
                    end = Offset(x, size.height),
                    strokeWidth = 1.dp.toPx(),
                )
                if (s < totalSeconds) {
                    val halfX = x + stepPx / 2f
                    drawLine(
                        color = StudioOutline.copy(alpha = 0.5f),
                        start = Offset(halfX, size.height * 0.65f),
                        end = Offset(halfX, size.height),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            // Yellow Beat Marker dots directly on the timeline ruler
            beatMarkersMs.forEach { beatMs ->
                val bx = (beatMs / 1000f) * stepPx
                if (bx in 0f..size.width) {
                    drawCircle(
                        color = Color(0xFFFFD60A),
                        radius = 3.6.dp.toPx(),
                        center = Offset(bx, size.height - 4.dp.toPx()),
                    )
                    drawCircle(
                        color = ObsidianBase,
                        radius = 1.2.dp.toPx(),
                        center = Offset(bx, size.height - 4.dp.toPx()),
                    )
                }
            }
        }
        for (s in 0..totalSeconds step 2) {
            Text(
                text = "${s}s",
                style = MaterialTheme.typography.labelSmall,
                color = InkTertiary,
                modifier = Modifier.offset(x = (s * pxPerSecondDp.value + 3f).dp),
            )
        }
    }
}

@Composable
private fun SilenceOverlayBands(
    silences: List<SilentRegion>,
    pxPerSecondDp: Dp,
    modifier: Modifier = Modifier,
) {
    if (silences.isEmpty()) return
    Canvas(modifier = modifier) {
        val pxPerSec = pxPerSecondDp.toPx()
        silences.forEach { region ->
            val xStart = (region.startMs / 1000f) * pxPerSec
            val xEnd = (region.endMs / 1000f) * pxPerSec
            val w = (xEnd - xStart).coerceAtLeast(3.dp.toPx())
            drawRect(
                color = Color(0x73FF1744),
                topLeft = Offset(xStart, 0f),
                size = Size(w, size.height),
            )
            drawLine(
                color = Color(0xFFFF1744),
                start = Offset(xStart, 0f),
                end = Offset(xStart, size.height),
                strokeWidth = 1.5.dp.toPx(),
            )
            drawLine(
                color = Color(0xFFFF1744),
                start = Offset(xStart + w, 0f),
                end = Offset(xStart + w, size.height),
                strokeWidth = 1.5.dp.toPx(),
            )
        }
    }
}

@Composable
private fun TimelineClipBlock(
    source: ClipSource,
    title: String,
    width: Dp,
    durationMs: Long,
    keyframes: List<KeyframePoint>,
    isSelected: Boolean,
    pxPerSecond: Float,
    onSelect: () -> Unit,
    onDragLeftHandle: (Long, Boolean) -> Unit,
    onDragRightHandle: (Long, Boolean) -> Unit,
) {
    val latestLeft by rememberUpdatedState(onDragLeftHandle)
    val latestRight by rememberUpdatedState(onDragRightHandle)
    val model: Any = when (source) {
        is ClipSource.SampleDrawable -> source.resId
        is ClipSource.DeviceUri -> Uri.parse(source.uriString)
    }
    val previewPainter = if (LocalInspectionMode.current && source is ClipSource.SampleDrawable) {
        painterResource(source.resId)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .width(width)
            .fillMaxHeight()
            .clip(RoundedCornerShape(8.dp))
            .background(StudioSurfaceElevated)
            .border(
                width = if (isSelected) 2.dp else 1.dp,
                color = if (isSelected) ElectricCyan else StudioOutline,
                shape = RoundedCornerShape(8.dp),
            )
            .clickable { onSelect() },
    ) {
        AsyncImage(
            model = model,
            contentDescription = title,
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.36f)),
        )
        Text(
            text = title,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
            color = InkPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(horizontal = 10.dp, vertical = 3.dp),
        )

        // Diamond keyframe markers along the clip block
        if (keyframes.isNotEmpty() && durationMs > 0L) {
            keyframes.forEach { kf ->
                val frac = (kf.timeMs.toFloat() / durationMs.toFloat()).coerceIn(0.04f, 0.96f)
                val xDp = (width.value * frac).dp
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .offset(x = xDp - 4.dp)
                        .size(8.dp)
                        .graphicsLayer { rotationZ = 45f }
                        .background(AmberOverlay)
                        .border(1.dp, InkOnAccent),
                )
            }
        }

        if (isSelected) {
            // Left Tactile Trim Handle (16.dp wide with dual grip lines)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(16.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(ElectricCyan)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures(
                            onDragEnd = { latestLeft(0L, true) },
                            onDrag = { change, drag ->
                                change.consume()
                                latestLeft(((drag.x / pxPerSecond) * 1000f).toLong(), false)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.width(2.dp).height(18.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
                    Box(Modifier.width(2.dp).height(18.dp).background(InkOnAccent.copy(alpha = 0.7f), RoundedCornerShape(1.dp)))
                }
            }
            // Right Tactile Trim Handle (16.dp wide with dual grip lines)
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(16.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .background(ElectricCyan)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures(
                            onDragEnd = { latestRight(0L, true) },
                            onDrag = { change, drag ->
                                change.consume()
                                latestRight(((drag.x / pxPerSecond) * 1000f).toLong(), false)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    Box(Modifier.width(2.dp).height(18.dp).background(InkOnAccent.copy(alpha = 0.7f), RoundedCornerShape(1.dp)))
                    Box(Modifier.width(2.dp).height(18.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
                }
            }
        }
    }
}

@Composable
private fun AudioTrackBlock(
    title: String,
    peaks: List<Float>,
    fadeIn: Boolean,
    fadeOut: Boolean,
    isSelected: Boolean,
    beatCount: Int,
    pxPerSecond: Float,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onAutoBeats: () -> Unit,
    onDragLeft: (Long, Boolean) -> Unit,
    onDragRight: (Long, Boolean) -> Unit,
) {
    val latestLeft by rememberUpdatedState(onDragLeft)
    val latestRight by rememberUpdatedState(onDragRight)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(CoralPulseSoft)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) CoralPulse else CoralPulse.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
            )
            .clickable { onSelect() },
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 4.dp)) {
            if (peaks.isNotEmpty()) {
                val barCount = (size.width / 5.dp.toPx()).toInt().coerceAtLeast(8)
                val step = size.width / barCount
                val barW = (step * 0.55f).coerceAtLeast(1.5.dp.toPx())
                for (i in 0 until barCount) {
                    val sample = peaks[(i * peaks.size) / barCount]
                    val barH = (sample * size.height).coerceAtLeast(3.dp.toPx())
                    drawRoundRect(
                        color = CoralPulse.copy(alpha = 0.78f),
                        topLeft = Offset(i * step, (size.height - barH) / 2f),
                        size = Size(barW, barH),
                        cornerRadius = CornerRadius(2f, 2f),
                    )
                }
            }
            // Fade In ramp visual
            if (fadeIn) {
                val w = (size.width * 0.16f).coerceAtMost(32.dp.toPx())
                val path = Path().apply {
                    moveTo(0f, size.height)
                    lineTo(0f, 0f)
                    lineTo(w, 0f)
                    close()
                }
                drawPath(path, Color.Black.copy(alpha = 0.45f))
            }
            // Fade Out ramp visual
            if (fadeOut) {
                val w = (size.width * 0.16f).coerceAtMost(32.dp.toPx())
                val path = Path().apply {
                    moveTo(size.width, size.height)
                    lineTo(size.width, 0f)
                    lineTo(size.width - w, 0f)
                    close()
                }
                drawPath(path, Color.Black.copy(alpha = 0.45f))
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(start = 12.dp, end = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = ObsidianBase.copy(alpha = 0.82f),
                border = BorderStroke(1.dp, AmberOverlay),
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .clickable { onAutoBeats() }
                    .testTag("music_track_auto_beats_button"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.GraphicEq,
                        contentDescription = "Auto Beats",
                        tint = AmberOverlay,
                        modifier = Modifier.size(11.dp),
                    )
                    Text(
                        text = if (beatCount > 0) "$beatCount beats" else "Auto Beats",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = AmberOverlay,
                    )
                }
            }
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 8.dp, bottomStart = 8.dp))
                    .background(CoralPulse)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures(
                            onDragEnd = { latestLeft(0L, true) },
                            onDrag = { change, drag ->
                                change.consume()
                                latestLeft(((drag.x / pxPerSecond) * 1000f).toLong(), false)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(2.dp).height(14.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 8.dp, bottomEnd = 8.dp))
                    .background(CoralPulse)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures(
                            onDragEnd = { latestRight(0L, true) },
                            onDrag = { change, drag ->
                                change.consume()
                                latestRight(((drag.x / pxPerSecond) * 1000f).toLong(), false)
                            },
                        )
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(2.dp).height(14.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
            }
        }
    }
}

@Composable
private fun OverlayTrackPill(
    item: OverlayItem,
    isSelected: Boolean,
    pxPerSecond: Float,
    modifier: Modifier = Modifier,
    onSelect: () -> Unit,
    onDragLeft: (Long) -> Unit,
    onDragRight: (Long) -> Unit,
) {
    val latestLeft by rememberUpdatedState(onDragLeft)
    val latestRight by rememberUpdatedState(onDragRight)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(AmberOverlaySoft)
            .border(
                width = if (isSelected) 1.5.dp else 1.dp,
                color = if (isSelected) AmberOverlay else AmberOverlay.copy(alpha = 0.6f),
                shape = RoundedCornerShape(6.dp),
            )
            .clickable { onSelect() },
    ) {
        Text(
            text = item.label,
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
            color = AmberOverlay,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier
                .align(Alignment.CenterStart)
                .padding(horizontal = 8.dp),
        )
        // Diamond keyframe markers along overlay pill
        val span = (item.endMs - item.startMs).coerceAtLeast(1L)
        if (item.keyframes.isNotEmpty()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                item.keyframes.forEach { kf ->
                    val frac = (kf.timeMs.toFloat() / span.toFloat()).coerceIn(0.06f, 0.94f)
                    val cx = size.width * frac
                    val cy = size.height * 0.5f
                    val r = 4.dp.toPx()
                    val diamond = Path().apply {
                        moveTo(cx, cy - r)
                        lineTo(cx + r, cy)
                        lineTo(cx, cy + r)
                        lineTo(cx - r, cy)
                        close()
                    }
                    drawPath(diamond, ElectricCyan)
                }
            }
        }
        if (isSelected) {
            Box(
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .width(14.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topStart = 6.dp, bottomStart = 6.dp))
                    .background(AmberOverlay)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            latestLeft(((drag.x / pxPerSecond) * 1000f).toLong())
                        }
                    },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(2.dp).height(12.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
            }
            Box(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .width(14.dp)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(topEnd = 6.dp, bottomEnd = 6.dp))
                    .background(AmberOverlay)
                    .pointerInput(pxPerSecond) {
                        detectDragGestures { change, drag ->
                            change.consume()
                            latestRight(((drag.x / pxPerSecond) * 1000f).toLong())
                        }
                },
                contentAlignment = Alignment.Center,
            ) {
                Box(Modifier.width(2.dp).height(12.dp).background(InkOnAccent, RoundedCornerShape(1.dp)))
            }
        }
    }
}

@Composable
private fun KeyframeDiamondButton(
    enabled: Boolean,
    isAtKeyframe: Boolean,
    count: Int,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isAtKeyframe) AmberOverlay.copy(alpha = 0.25f) else StudioSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = when {
                !enabled -> StudioOutline.copy(alpha = 0.4f)
                isAtKeyframe -> AmberOverlay
                else -> StudioOutline
            },
        ),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag("add_keyframe_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            // Crisp diamond shape indicator
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { rotationZ = 45f }
                    .background(if (isAtKeyframe) AmberOverlay else Color.Transparent)
                    .border(
                        width = 1.5.dp,
                        color = when {
                            !enabled -> InkTertiary
                            isAtKeyframe -> AmberOverlay
                            else -> ElectricCyan
                        },
                    ),
            )
            if (count > 0) {
                Text(
                    text = "$count",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isAtKeyframe) AmberOverlay else InkPrimary,
                )
            }
        }
    }
}

@Composable
private fun LyricTrackPill(
    line: LyricLine,
    isActive: Boolean,
    pxPerSecond: Float,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    onDragLeft: (Long) -> Unit,
    onDragRight: (Long) -> Unit,
    onMove: (Long) -> Unit,
) {
    val latestMove by rememberUpdatedState(onMove)
    val latestLeft by rememberUpdatedState(onDragLeft)
    val latestRight by rememberUpdatedState(onDragRight)
    Row(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (isActive) VioletCollage.copy(alpha = 0.55f) else VioletCollage.copy(alpha = 0.25f))
            .border(1.dp, if (isActive) ElectricCyan else VioletCollage, RoundedCornerShape(6.dp))
            .clickable { onTap() }
            .testTag("lyric_pill_${line.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(10.dp)
                .fillMaxHeight()
                .background(if (isActive) ElectricCyan.copy(alpha = 0.85f) else VioletCollage.copy(alpha = 0.8f))
                .pointerInput(line.id, pxPerSecond) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val deltaMs = ((drag.x / pxPerSecond) * 1000f).toLong()
                        latestLeft(deltaMs)
                    }
                },
        )
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .pointerInput(line.id, pxPerSecond) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val deltaMs = ((drag.x / pxPerSecond) * 1000f).toLong()
                        latestMove(deltaMs)
                    }
                }
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = line.text,
                style = MaterialTheme.typography.labelSmall,
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .width(10.dp)
                .fillMaxHeight()
                .background(if (isActive) ElectricCyan.copy(alpha = 0.85f) else VioletCollage.copy(alpha = 0.8f))
                .pointerInput(line.id, pxPerSecond) {
                    detectDragGestures { change, drag ->
                        change.consume()
                        val deltaMs = ((drag.x / pxPerSecond) * 1000f).toLong()
                        latestRight(deltaMs)
                    }
                },
        )
    }
}
