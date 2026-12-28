package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutFromCloud
import com.example.model.AspectRatioPreset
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
import com.example.ui.theme.StudioSurfaceElevated

@Composable
fun RatioPillButton(
    selectedRatio: AspectRatioPreset,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String = "ratio_selector_button",
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutline),
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onClick() }
            .testTag(testTag),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${selectedRatio.label} ▾",
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                color = ElectricCyan,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RatioPickerDialog(
    selectedRatio: AspectRatioPreset,
    title: String = "Select Ratio & Format",
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    data class RatioOption(
        val preset: AspectRatioPreset,
        val headline: String,
        val detail: String,
        val wDp: Int,
        val hDp: Int,
    )

    val options = listOf(
        RatioOption(
            preset = AspectRatioPreset.RATIO_16_9,
            headline = "YouTube / Daily Vlog",
            detail = "1280×720 · Vlog Kit ready",
            wDp = 38,
            hDp = 22,
        ),
        RatioOption(
            preset = AspectRatioPreset.RATIO_9_16,
            headline = "Shorts / Reels / Lyrical",
            detail = "720×1280 · Vertical frame",
            wDp = 22,
            hDp = 38,
        ),
        RatioOption(
            preset = AspectRatioPreset.RATIO_4_5,
            headline = "Facebook / IG Feed",
            detail = "720×900 · Portrait feed",
            wDp = 26,
            hDp = 32,
        ),
        RatioOption(
            preset = AspectRatioPreset.RATIO_1_1,
            headline = "Square / Collage",
            detail = "720×720 · Grid ready",
            wDp = 28,
            hDp = 28,
        ),
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                DuggiLogoMark(size = 24.dp)
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                options.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        pair.forEach { opt ->
                            val isSelected = opt.preset == selectedRatio
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) ElectricCyanSoft else ObsidianBase,
                                border = BorderStroke(
                                    width = if (isSelected) 1.5.dp else 1.dp,
                                    color = if (isSelected) ElectricCyan else StudioOutline,
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable {
                                        onSelectRatio(opt.preset)
                                        onDismiss()
                                    }
                                    .testTag("ratio_option_${opt.preset.name.lowercase()}"),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 12.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Box(
                                        modifier = Modifier.size(44.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(width = opt.wDp.dp, height = opt.hDp.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(
                                                    if (isSelected) ElectricCyan else StudioOutline.copy(alpha = 0.85f),
                                                ),
                                        )
                                    }
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = opt.preset.label,
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                                            color = if (isSelected) ElectricCyan else InkPrimary,
                                        )
                                        Text(
                                            text = opt.headline,
                                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                            color = InkPrimary,
                                            maxLines = 2,
                                            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        )
                                        Text(
                                            text = opt.detail,
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                                            color = InkSecondary,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = InkSecondary)
            }
        },
        confirmButton = {},
    )
}

@Composable
fun NewProjectRatioDialog(
    onSelectRatio: (AspectRatioPreset) -> Unit,
    onDismiss: () -> Unit,
) {
    RatioPickerDialog(
        selectedRatio = AspectRatioPreset.RATIO_9_16,
        title = "New Project Ratio",
        onSelectRatio = onSelectRatio,
        onDismiss = onDismiss,
    )
}

@Composable
fun RenameDraftDialog(
    initialTitle: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var input by remember(initialTitle) { mutableStateOf(initialTitle) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Text(
                text = "Rename Project",
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
            )
        },
        text = {
            OutlinedTextField(
                value = input,
                onValueChange = { input = it.take(36) },
                label = { Text("Project name") },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = ElectricCyan,
                    unfocusedBorderColor = StudioOutline,
                    focusedLabelColor = ElectricCyan,
                    focusedTextColor = InkPrimary,
                    unfocusedTextColor = InkPrimary,
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("rename_draft_input"),
            )
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(input) },
                enabled = input.trim().isNotEmpty(),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = InkOnAccent,
                ),
                modifier = Modifier.testTag("confirm_rename_draft_button"),
            ) {
                Text("Save")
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
fun SaveStyleTemplateDialog(
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var nameInput by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Style, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Text(
                    text = "Save Style Template",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Saves your current ratio, color filter, channel handle, watermark preference, and lyric style locally for one-click reuse.",
                    style = MaterialTheme.typography.bodySmall,
                    color = InkSecondary,
                )
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it.take(28) },
                    label = { Text("Template name") },
                    placeholder = { Text("e.g., My Weekend Vlog") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = StudioOutline,
                        focusedLabelColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("save_template_name_input"),
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(nameInput.trim().ifBlank { "My Style Template" }) },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = InkOnAccent,
                ),
                modifier = Modifier.testTag("confirm_save_template_button"),
            ) {
                Text("Save")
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
fun HomeSettingsDialog(
    channelHandle: String,
    includeExportWatermark: Boolean,
    signedInEmail: String?,
    cloudLoading: Boolean,
    onSaveChannelHandle: (String) -> Unit,
    onToggleWatermark: (Boolean) -> Unit,
    onOpenSaveTemplate: () -> Unit,
    onAuthChanged: () -> Unit,
    onRefreshCloud: () -> Unit,
    onSignedOut: () -> Unit,
    onDismiss: () -> Unit,
) {
    var handleInput by remember(channelHandle) { mutableStateOf(channelHandle) }
    var authBusy by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = StudioSurfaceElevated,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(Icons.Filled.Settings, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
                Text(
                    text = "Studio Settings",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = handleInput,
                    onValueChange = { handleInput = it.take(32) },
                    label = { Text("Saved Channel Handle") },
                    placeholder = { Text("@yourchannel") },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = ElectricCyan,
                        unfocusedBorderColor = StudioOutline,
                        focusedLabelColor = ElectricCyan,
                        focusedTextColor = InkPrimary,
                        unfocusedTextColor = InkPrimary,
                    ),
                    modifier = Modifier.fillMaxWidth(),
                )

                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBase,
                    border = BorderStroke(1.dp, StudioOutline),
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
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = InkPrimary,
                            )
                            Text(
                                text = "Default export watermark (OFF = clean free)",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                        }
                        Switch(
                            checked = includeExportWatermark,
                            onCheckedChange = onToggleWatermark,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = InkOnAccent,
                                checkedTrackColor = ElectricCyan,
                            ),
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        onSaveChannelHandle(handleInput)
                        onOpenSaveTemplate()
                    },
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.7f)),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(Icons.Filled.Style, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Save Current Style as Template", color = ElectricCyan, style = MaterialTheme.typography.labelMedium)
                }

                HorizontalDivider(color = StudioOutline.copy(alpha = 0.6f))

                // Manual Firestore sync controls
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = ObsidianBase,
                    border = BorderStroke(1.dp, StudioOutline),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Icon(
                                imageVector = if (signedInEmail != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                                contentDescription = null,
                                tint = if (signedInEmail != null) EmeraldReady else InkSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = if (signedInEmail != null) "Cloud Synced (Manual)" else "Offline · Cloud Ready",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = InkPrimary,
                            )
                        }

                        if (signedInEmail != null) {
                            Text(
                                text = signedInEmail,
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                OutlinedButton(
                                    onClick = onRefreshCloud,
                                    enabled = !cloudLoading,
                                    border = BorderStroke(1.dp, ElectricCyan),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    if (cloudLoading) {
                                        CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = ElectricCyan)
                                    } else {
                                        Icon(Icons.Filled.Refresh, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(15.dp))
                                    }
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sync Now", color = ElectricCyan, style = MaterialTheme.typography.labelSmall)
                                }
                                OutlinedButton(
                                    onClick = {
                                        signOutFromCloud(credentialManager, scope) {
                                            onSignedOut()
                                            onAuthChanged()
                                        }
                                    },
                                    border = BorderStroke(1.dp, CoralPulse.copy(alpha = 0.7f)),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = null, tint = CoralPulse, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Sign Out", color = CoralPulse, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        } else {
                            Text(
                                text = "Sign in to manually back up lightweight draft metadata. Raw media always stays on-device.",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkSecondary,
                            )
                            Button(
                                onClick = {
                                    authBusy = true
                                    authError = null
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        scope = scope,
                                        onAuthSuccess = {
                                            authBusy = false
                                            onAuthChanged()
                                            onRefreshCloud()
                                        },
                                        onAuthError = { msg ->
                                            authBusy = false
                                            authError = msg
                                        },
                                        onAuthCancelled = { authBusy = false },
                                    )
                                },
                                enabled = !authBusy,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ElectricCyan,
                                    contentColor = InkOnAccent,
                                ),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(if (authBusy) "Connecting..." else "Connect Google Cloud Backup")
                            }
                        }

                        if (authError != null) {
                            Text(authError.orEmpty(), style = MaterialTheme.typography.labelSmall, color = CoralPulse)
                        }
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Filled.Lock, contentDescription = null, tint = EmeraldReady, modifier = Modifier.size(14.dp))
                    Text(
                        text = "100% free client-side editing · No cloud media uploads",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSaveChannelHandle(handleInput)
                    onDismiss()
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = ElectricCyan,
                    contentColor = InkOnAccent,
                ),
            ) {
                Text("Done")
            }
        },
    )
}
