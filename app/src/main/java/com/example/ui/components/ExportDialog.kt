package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.filled.FileDownload
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.TextButton
import com.example.R
import com.example.model.ExportState
import com.example.model.PlatformExportPreset
import com.example.ui.theme.CoralPulse
import com.example.ui.theme.ElectricCyan
import com.example.ui.theme.ElectricCyanSoft
import com.example.ui.theme.EmeraldReady
import com.example.ui.theme.InkOnAccent
import com.example.ui.theme.InkPrimary
import com.example.ui.theme.InkSecondary
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun ExportPresetSheetDialog(
    selectedPreset: PlatformExportPreset,
    includeWatermark: Boolean,
    onSelectPreset: (PlatformExportPreset) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onConfirmExport: () -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.FileDownload,
                    contentDescription = null,
                    tint = ElectricCyan,
                    modifier = Modifier.size(22.dp),
                )
                Text(
                    text = "Export Presets (1080p)",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Pick a clean posting preset for your daily vlog:",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
                PlatformExportPreset.entries.forEach { preset ->
                    val active = preset == selectedPreset
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = if (active) ElectricCyanSoft else ObsidianBase,
                        border = BorderStroke(1.dp, if (active) ElectricCyan else StudioOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onSelectPreset(preset) }
                            .testTag("export_preset_${preset.name.lowercase()}"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = preset.title,
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) ElectricCyan else InkPrimary,
                                )
                                Text(
                                    text = preset.subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (active) ElectricCyan else StudioSurfaceElevated,
                            ) {
                                Text(
                                    text = preset.badge,
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                    color = if (active) InkOnAccent else InkPrimary,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                    }
                }
                // Optional subtle brand watermark toggle (OFF by default)
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBase,
                    border = BorderStroke(
                        1.dp,
                        if (includeWatermark) ElectricCyan.copy(alpha = 0.6f) else StudioOutline,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable { onToggleWatermark(!includeWatermark) },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(
                                text = stringResource(R.string.duggi_watermark_text),
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = InkPrimary,
                            )
                            Text(
                                text = "Optional subtle watermark (OFF by default)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                        }
                        Switch(
                            checked = includeWatermark,
                            onCheckedChange = onToggleWatermark,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = InkOnAccent,
                                checkedTrackColor = ElectricCyan,
                            ),
                            modifier = Modifier.testTag("export_watermark_toggle"),
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(top = 4.dp),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(14.dp))
                    Text(
                        text = "Rendered 100% locally on-device · Zero cloud upload",
                        style = MaterialTheme.typography.labelSmall,
                        color = EmeraldReady,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirmExport,
                colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                modifier = Modifier.testTag("confirm_export_preset_button"),
            ) {
                Icon(Icons.Filled.FileDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.size(4.dp))
                Text("Export ${selectedPreset.width}×${selectedPreset.height}")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = InkSecondary)
            }
        },
    )
}

@Composable
fun ExportStatusDialog(
    exportState: ExportState,
    onDismiss: () -> Unit,
) {
    if (exportState is ExportState.Idle) return
    val context = LocalContext.current

    AlertDialog(
        onDismissRequest = {
            if (exportState !is ExportState.Exporting) onDismiss()
        },
        containerColor = StudioSurfaceElevated,
        title = {
            when (exportState) {
                is ExportState.Exporting -> Text(
                    text = "Exporting Video...",
                    style = MaterialTheme.typography.titleMedium,
                    color = InkPrimary,
                )
                is ExportState.Completed -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = null,
                        tint = EmeraldReady,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = stringResource(R.string.export_done),
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                }
                is ExportState.Error -> Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ErrorOutline,
                        contentDescription = null,
                        tint = CoralPulse,
                        modifier = Modifier.size(22.dp),
                    )
                    Text(
                        text = "Export Failed",
                        style = MaterialTheme.typography.titleMedium,
                        color = InkPrimary,
                    )
                }
                ExportState.Idle -> Unit
            }
        },
        text = {
            when (exportState) {
                is ExportState.Exporting -> Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    LinearProgressIndicator(
                        progress = { exportState.progress.coerceIn(0f, 1f) },
                        color = ElectricCyan,
                        trackColor = InkSecondary.copy(alpha = 0.25f),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(4.dp)),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = exportState.status,
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                        )
                        Text(
                            text = "${(exportState.progress * 100).toInt()}%",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ElectricCyan,
                        )
                    }
                }
                is ExportState.Completed -> Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Saved to Movies/Duggi Video Editor as ${exportState.fileName}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = InkPrimary,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ExportMetaBadge("MP4 H.264")
                        ExportMetaBadge(exportState.resolution)
                        ExportMetaBadge(exportState.sizeLabel)
                    }
                    Text(
                        text = if (exportState.includedAudio) {
                            "Custom AAC/M4A audio track muxed into video."
                        } else {
                            "Video exported cleanly (attach AAC/M4A for embedded audio muxing)."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = InkSecondary,
                    )
                }
                is ExportState.Error -> Text(
                    text = exportState.message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = InkSecondary,
                )
                ExportState.Idle -> Unit
            }
        },
        confirmButton = {
            when (exportState) {
                is ExportState.Completed -> Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = ElectricCyan, contentColor = InkOnAccent),
                    modifier = Modifier.testTag("export_done_button"),
                ) {
                    Text(stringResource(R.string.done))
                }
                is ExportState.Error -> Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = CoralPulse, contentColor = InkPrimary),
                ) {
                    Text(stringResource(R.string.done))
                }
                else -> Unit
            }
        },
        dismissButton = {
            if (exportState is ExportState.Completed) {
                OutlinedButton(
                    onClick = {
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "video/mp4"
                            putExtra(Intent.EXTRA_STREAM, Uri.parse(exportState.uriString))
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        context.startActivity(Intent.createChooser(shareIntent, "Share Duggi Video Editor Video"))
                    },
                ) {
                    Icon(Icons.Filled.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.size(4.dp))
                    Text(stringResource(R.string.share_video))
                }
            }
        },
    )
}

@Composable
private fun ExportMetaBadge(label: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(ElectricCyan.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = ElectricCyan,
        )
    }
}
