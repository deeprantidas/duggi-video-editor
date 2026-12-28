package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Diamond
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.filled.VideoCameraFront
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material.icons.filled.VolumeOff
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.model.AspectRatioPreset
import com.example.model.AudioAnalysisState
import com.example.model.EditorTab
import com.example.model.EditorUiState
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.InkTertiary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

/**
 * Clean 6-tab CapCut-inspired navigation structure.
 * Keeps every existing feature & EditorTab accessible inside a contextual slide-up drawer.
 */
enum class MainNavGroup(
    val label: String,
    val icon: ImageVector,
    val accent: Color,
) {
    EDIT("Edit", Icons.Filled.ContentCut, ElectricCyan),
    AUDIO("Audio", Icons.Filled.MusicNote, CoralPulse),
    TEXT("Text", Icons.Filled.TextFields, AmberOverlay),
    VISUALS("Visuals", Icons.Filled.AutoAwesome, VioletCollage),
    VLOG("Vlog", Icons.Filled.VideoCameraFront, AmberOverlay),
    MORE("More", Icons.Filled.MoreHoriz, InkPrimary),
}

fun EditorTab.toMainNavGroup(): MainNavGroup = when (this) {
    EditorTab.MEDIA, EditorTab.CROP, EditorTab.SPEED, EditorTab.MASK -> MainNavGroup.EDIT
    EditorTab.MUSIC -> MainNavGroup.AUDIO
    EditorTab.TEXT, EditorTab.CAPTIONS, EditorTab.LYRICS_VIDEO -> MainNavGroup.TEXT
    EditorTab.STICKERS, EditorTab.COLLAGE, EditorTab.EFFECTS -> MainNavGroup.VISUALS
    EditorTab.VLOG_KIT -> MainNavGroup.VLOG
}

enum class EditSubMode { ACTIONS, MEDIA, SPEED, CROP, MASK }
enum class VisualSubMode { STICKERS, COLLAGE, EFFECTS, PRO_COLOR }

@Composable
fun CapCutBottomToolbar(
    activeGroup: MainNavGroup,
    drawerOpen: Boolean,
    onSelectGroup: (MainNavGroup) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        color = StudioSurface,
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(WindowInsets.navigationBars),
        ) {
            HorizontalDivider(color = StudioOutline.copy(alpha = 0.6f))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                MainNavGroup.entries.forEach { group ->
                    val selected = drawerOpen && activeGroup == group
                    val tintColor = if (selected) group.accent else InkSecondary
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (selected) group.accent.copy(alpha = 0.16f) else Color.Transparent,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .width(64.dp)
                            .clip(RoundedCornerShape(14.dp))
                            .clickable { onSelectGroup(group) }
                            .testTag("main_tab_${group.name.lowercase()}"),
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = group.icon,
                                contentDescription = group.label,
                                tint = tintColor,
                                modifier = Modifier.size(21.dp),
                            )
                            Text(
                                text = group.label,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                                color = tintColor,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ContextualToolDrawer(
    visible: Boolean,
    group: MainNavGroup,
    headerExtra: @Composable (() -> Unit)? = null,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(
        visible = visible,
        enter = slideInVertically(initialOffsetY = { it / 2 }) + fadeIn(),
        exit = slideOutVertically(targetOffsetY = { it / 2 }) + fadeOut(),
        modifier = modifier.fillMaxWidth(),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = ObsidianBase,
            shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
            border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.85f)),
            tonalElevation = 6.dp,
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Sleek drawer handle + header + close (✕) button
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .width(34.dp)
                            .height(3.5.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(StudioOutline),
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 14.dp, end = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Icon(
                            imageVector = group.icon,
                            contentDescription = null,
                            tint = group.accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = group.label,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                            ),
                            color = InkPrimary,
                        )
                        if (headerExtra != null) {
                            headerExtra()
                        }
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("close_tool_drawer_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close drawer",
                            tint = InkSecondary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                HorizontalDivider(color = StudioOutline.copy(alpha = 0.45f))

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
fun SubToolChipStrip(
    items: List<Triple<String, ImageVector, Boolean>>,
    accent: Color,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        items.forEachIndexed { index, (label, icon, selected) ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (selected) accent.copy(alpha = 0.18f) else StudioSurfaceElevated,
                border = BorderStroke(1.dp, if (selected) accent else StudioOutline),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { onClick(index) }
                    .testTag("subtool_chip_${label.lowercase().replace(' ', '_')}"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = if (selected) accent else InkSecondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        ),
                        color = if (selected) accent else InkPrimary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
fun EditActionsSubPanel(
    state: EditorUiState,
    onSplit: () -> Unit,
    onDelete: () -> Unit,
    onFreezeFrame: () -> Unit,
    onToggleKeyframe: () -> Unit,
    onDetectSilences: () -> Unit,
    onCutAllSilences: () -> Unit,
    onToggleSnapToBeat: () -> Unit,
    onOpenAddMedia: () -> Unit,
    onOpenSpeed: () -> Unit,
    onOpenCrop: () -> Unit,
    onOpenMask: () -> Unit,
) {
    val isScanning = state.audioAnalysisState is AudioAnalysisState.Analyzing
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Primary cut & clip actions
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrawerActionTile(
                icon = Icons.Filled.ContentCut,
                label = "Split",
                enabled = !state.collage.isActive,
                accent = ElectricCyan,
                testTag = "split_clip_button",
                onClick = onSplit,
            )
            DrawerActionTile(
                icon = Icons.Filled.DeleteOutline,
                label = "Delete",
                enabled = state.selectedElement != null || state.clips.size > 1,
                accent = CoralPulse,
                testTag = "delete_selected_button",
                onClick = onDelete,
            )
            DrawerActionTile(
                icon = Icons.Filled.Speed,
                label = "Speed",
                enabled = true,
                accent = EmeraldReady,
                testTag = "edit_open_speed_button",
                onClick = onOpenSpeed,
            )
            DrawerActionTile(
                icon = Icons.Filled.Crop,
                label = "Crop",
                enabled = true,
                accent = ElectricCyan,
                testTag = "edit_open_crop_button",
                onClick = onOpenCrop,
            )
            DrawerActionTile(
                icon = Icons.Filled.Vignette,
                label = "Mask",
                enabled = true,
                accent = VioletCollage,
                testTag = "edit_open_mask_button",
                onClick = onOpenMask,
            )
            DrawerActionTile(
                icon = Icons.Filled.CameraAlt,
                label = "Freeze",
                enabled = !state.collage.isActive && state.clips.isNotEmpty(),
                accent = ElectricCyan,
                testTag = "freeze_frame_button",
                onClick = onFreezeFrame,
            )
            DrawerActionTile(
                icon = Icons.Filled.Diamond,
                label = if (state.selectedKeyframes.isNotEmpty()) "Key (${state.selectedKeyframes.size})" else "Keyframe",
                enabled = state.canKeyframeSelected,
                accent = if (state.hasKeyframeAtPlayhead) AmberOverlay else ElectricCyan,
                testTag = "add_keyframe_button",
                onClick = onToggleKeyframe,
            )
            DrawerActionTile(
                icon = Icons.Filled.VolumeOff,
                label = if (isScanning) "Scan..." else "Silence",
                enabled = !isScanning,
                accent = if (state.silentRegions.isNotEmpty()) CoralPulse else InkPrimary,
                testTag = "remove_silence_button",
                onClick = onDetectSilences,
            )
            DrawerActionTile(
                icon = Icons.Filled.AddPhotoAlternate,
                label = "Media",
                enabled = true,
                accent = ElectricCyan,
                testTag = "edit_open_media_button",
                onClick = onOpenAddMedia,
            )
        }

        // Contextual banners: Cut All silences or Snap to Beat
        if (state.silentRegions.isNotEmpty() || state.beatMarkersMs.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                if (state.silentRegions.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = CoralPulse,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onCutAllSilences() }
                            .testTag("cut_all_silences_button"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = null,
                                tint = InkPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = "Cut All Silences (${state.silentRegions.size})",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary,
                            )
                        }
                    }
                }
                if (state.beatMarkersMs.isNotEmpty()) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (state.snapToBeat) AmberOverlay.copy(alpha = 0.2f) else StudioSurfaceElevated,
                        border = BorderStroke(1.dp, if (state.snapToBeat) AmberOverlay else StudioOutline),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onToggleSnapToBeat() }
                            .testTag("snap_to_beat_toggle"),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Filled.GraphicEq,
                                contentDescription = null,
                                tint = if (state.snapToBeat) AmberOverlay else InkSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (state.snapToBeat) "Snap to Beat: ON" else "Snap to Beat: OFF",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = if (state.snapToBeat) AmberOverlay else InkPrimary,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DrawerActionTile(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    accent: Color,
    testTag: String,
    onClick: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (enabled) StudioOutline else StudioOutline.copy(alpha = 0.35f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .width(72.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(enabled = enabled) { onClick() }
            .testTag(testTag),
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (enabled) accent else InkTertiary,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (enabled) InkPrimary else InkTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun AudioMutePillButton(
    isMuted: Boolean,
    onToggleMute: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (isMuted) CoralPulse.copy(alpha = 0.18f) else StudioSurfaceElevated,
        border = BorderStroke(1.dp, if (isMuted) CoralPulse else StudioOutline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onToggleMute() }
            .testTag("mute_toggle_button"),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                contentDescription = if (isMuted) "Unmute" else "Mute",
                tint = if (isMuted) CoralPulse else ElectricCyan,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = if (isMuted) "Muted" else "Sound",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = if (isMuted) CoralPulse else InkPrimary,
            )
        }
    }
}

@Composable
fun MoreToolsSubPanel(
    state: EditorUiState,
    draftCount: Int,
    onSelectAspectRatio: (AspectRatioPreset) -> Unit,
    onSaveCoverFrame: () -> Unit,
    onOpenSaveTemplate: () -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Creator utilities row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DrawerActionTile(
                icon = Icons.Filled.PhotoCamera,
                label = "Cover",
                enabled = state.clips.isNotEmpty(),
                accent = ElectricCyan,
                testTag = "more_save_cover_button",
                onClick = onSaveCoverFrame,
            )
            DrawerActionTile(
                icon = Icons.Filled.BookmarkAdd,
                label = "Template",
                enabled = true,
                accent = AmberOverlay,
                testTag = "more_save_template_button",
                onClick = onOpenSaveTemplate,
            )
            DrawerActionTile(
                icon = Icons.Filled.FolderOpen,
                label = if (draftCount > 0) "Drafts ($draftCount)" else "Drafts",
                enabled = true,
                accent = ElectricCyan,
                testTag = "more_drafts_button",
                onClick = onOpenDrafts,
            )
            DrawerActionTile(
                icon = Icons.Filled.Settings,
                label = "Settings",
                enabled = true,
                accent = InkPrimary,
                testTag = "more_settings_button",
                onClick = onOpenSettings,
            )
        }

        // Optional Duggi watermark toggle (OFF by default)
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = StudioSurfaceElevated,
            border = BorderStroke(1.dp, StudioOutline),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Made with Duggi watermark",
                        style = MaterialTheme.typography.labelLarge,
                        color = InkPrimary,
                    )
                    Text(
                        text = "Off by default for free clean exports",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                Switch(
                    checked = state.includeExportWatermark,
                    onCheckedChange = onToggleWatermark,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = InkOnAccent,
                        checkedTrackColor = ElectricCyan,
                    ),
                    modifier = Modifier.testTag("more_watermark_toggle"),
                )
            }
        }
    }
}
