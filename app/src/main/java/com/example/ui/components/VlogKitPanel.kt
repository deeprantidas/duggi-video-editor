package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VideoCameraFront
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.EditorUiState
import com.example.model.VlogKitDefaults
import com.example.model.VlogSfxType
import com.example.ui.theme.AmberOverlay
import com.example.ui.theme.AmberOverlaySoft
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.CoralPulseSoft
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage

@Composable
fun VlogKitToolPanel(
    state: EditorUiState,
    onQuickVlogMontage: () -> Unit,
    onAddDateStamp: () -> Unit,
    onAddLocationTag: (String) -> Unit,
    onAddChapterCard: (String) -> Unit,
    onAddSubscribeBadge: () -> Unit,
    onSaveChannelHandle: (String) -> Unit,
    onDropWatermark: () -> Unit,
    onTriggerSfx: (VlogSfxType) -> Unit,
    onClearSfx: () -> Unit,
) {
    var locationInput by remember { mutableStateOf("Tokyo, Japan") }
    var handleInput by remember(state.channelHandle) {
        mutableStateOf(state.channelHandle.ifBlank { "@dailyvlogger" })
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 212.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // 1. One-Click "Day in the Life" Quick Montage
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = AmberOverlaySoft,
            border = BorderStroke(1.dp, AmberOverlay.copy(alpha = 0.7f)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.VideoCameraFront,
                        contentDescription = null,
                        tint = AmberOverlay,
                        modifier = Modifier.size(20.dp),
                    )
                    Column {
                        Text(
                            text = "Day in the Life Montage",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = InkPrimary,
                            maxLines = 1,
                        )
                        Text(
                            text = "2–4s snappy trims • cozy warm filter • smooth fade",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Spacer(Modifier.width(8.dp))
                Button(
                    onClick = onQuickVlogMontage,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = AmberOverlay,
                        contentColor = InkOnAccent,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("quick_vlog_button"),
                ) {
                    Icon(Icons.Filled.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Quick Vlog", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                }
            }
        }

        // 2. Vlog Intro, Outro & Lower-Thirds Pack
        Text(
            text = "Intro, Outro & Lower-Thirds",
            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
            color = InkSecondary,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VlogTemplateBtn(
                icon = Icons.Filled.Schedule,
                label = "Date Stamp",
                accent = ElectricCyan,
                onClick = onAddDateStamp,
                testTag = "vlog_add_date_stamp",
            )
            VlogTemplateBtn(
                icon = Icons.Filled.Subscriptions,
                label = "Like & Subscribe",
                accent = CoralPulse,
                onClick = onAddSubscribeBadge,
                testTag = "vlog_add_subscribe_badge",
            )
            VlogTemplateBtn(
                icon = Icons.Filled.Verified,
                label = "Drop Watermark",
                accent = VioletCollage,
                onClick = onDropWatermark,
                testTag = "vlog_drop_watermark",
            )
        }

        // Mini Chapter Cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Chapters:",
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                color = InkSecondary,
            )
            VlogKitDefaults.chapterCards.forEach { chapter ->
                FilterChip(
                    selected = false,
                    onClick = { onAddChapterCard(chapter) },
                    label = { Text(chapter, style = MaterialTheme.typography.labelSmall) },
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = StudioSurfaceElevated,
                        labelColor = InkPrimary,
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = false,
                        borderColor = StudioOutline,
                    ),
                    modifier = Modifier.testTag("chapter_${chapter.lowercase().replace(" ", "_")}"),
                )
            }
        }

        // Location Pin Tag input + one-click add
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = locationInput,
                onValueChange = { locationInput = it.take(28) },
                label = { Text("Location Pin", style = MaterialTheme.typography.labelSmall) },
                leadingIcon = {
                    Icon(Icons.Filled.LocationOn, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(16.dp))
                },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = InkPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = CoralPulse,
                    unfocusedBorderColor = StudioOutline,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("vlog_location_input"),
            )
            Button(
                onClick = { onAddLocationTag(locationInput) },
                colors = ButtonDefaults.buttonColors(containerColor = CoralPulse, contentColor = InkPrimary),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.testTag("vlog_add_location_button"),
            ) {
                Text("Pin Tag", style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }

        // Custom Channel Handle / Watermark (saved locally + optional manual Firestore sync)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedTextField(
                value = handleInput,
                onValueChange = { handleInput = it.take(30) },
                label = { Text("Channel @handle (saved locally)", style = MaterialTheme.typography.labelSmall) },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodySmall.copy(color = InkPrimary),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = VioletCollage,
                    unfocusedBorderColor = StudioOutline,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                ),
                modifier = Modifier
                    .weight(1f)
                    .testTag("vlog_channel_handle_input"),
            )
            OutlinedButton(
                onClick = { onSaveChannelHandle(handleInput) },
                border = BorderStroke(1.dp, VioletCollage),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 10.dp),
                modifier = Modifier.testTag("vlog_save_handle_button"),
            ) {
                Icon(Icons.Filled.BookmarkAdd, contentDescription = null, tint = VioletCollage, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Save", color = VioletCollage, style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold))
            }
        }

        // 3. Built-in Free SFX Board (100% on-device synthesized)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Filled.GraphicEq, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(16.dp))
                Text(
                    text = "Free SFX Board (Synthesized On-Device)",
                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                    color = EmeraldReady,
                )
            }
            if (state.sfxPlacements.isNotEmpty()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${state.sfxPlacements.size} added",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )
                    IconButton(
                        onClick = onClearSfx,
                        modifier = Modifier.testTag("clear_sfx_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Clear SFX",
                            tint = CoralPulse,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            VlogSfxType.entries.forEach { sfx ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onTriggerSfx(sfx) }
                        .testTag("sfx_${sfx.name.lowercase()}"),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Text(text = sfx.emoji, style = MaterialTheme.typography.bodySmall)
                        Text(
                            text = sfx.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InkPrimary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun VlogTemplateBtn(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    label: String,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    testTag: String,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (accent == ElectricCyan) ElectricCyanSoft else if (accent == CoralPulse) CoralPulseSoft else accent.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.7f)),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(10.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(imageVector = icon, contentDescription = label, tint = accent, modifier = Modifier.size(16.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                color = accent,
            )
        }
    }
}
