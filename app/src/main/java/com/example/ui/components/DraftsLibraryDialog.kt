package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.credentials.CredentialManager
import coil.compose.AsyncImage
import com.example.data.cloud.CloudDraft
import com.example.data.cloud.onGoogleSignInClicked
import com.example.data.cloud.signOutFromCloud
import com.example.data.db.ProjectDraftEntity
import com.example.model.formatTimecode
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
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DraftsLibraryDialog(
    activeDraftId: String,
    activeDraftTitle: String,
    lastLocalSavedMs: Long?,
    lastCloudSavedMs: Long?,
    isSavingToCloud: Boolean,
    drafts: List<ProjectDraftEntity>,
    signedInEmail: String?,
    cloudDrafts: List<CloudDraft>,
    cloudLoading: Boolean,
    cloudError: String?,
    onRenameActive: (String) -> Unit,
    onSaveLocalNow: () -> Unit,
    onSaveToCloud: () -> Unit,
    onRefreshCloud: () -> Unit,
    onDeleteCloudDraft: (String) -> Unit,
    onAuthChanged: () -> Unit,
    onSignedOut: () -> Unit,
    onNewProject: () -> Unit,
    onResumeDraft: (String) -> Unit,
    onDuplicateDraft: (String) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var titleInput by remember(activeDraftId, activeDraftTitle) { mutableStateOf(activeDraftTitle) }
    var authLoading by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .heightIn(max = 700.dp)
                .testTag("drafts_library_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = StudioSurface,
            border = BorderStroke(1.dp, StudioOutline),
            tonalElevation = 8.dp,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(ElectricCyanSoft),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Filled.FolderOpen,
                                contentDescription = null,
                                tint = ElectricCyan,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        Column {
                            Text(
                                text = "Drafts & Cloud Sync",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = InkPrimary,
                            )
                            Text(
                                text = "Manual save · Free Spark tier friendly",
                                style = MaterialTheme.typography.labelSmall,
                                color = EmeraldReady,
                            )
                        }
                    }
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.testTag("close_drafts_dialog"),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Close,
                            contentDescription = "Close drafts",
                            tint = InkSecondary,
                        )
                    }
                }

                // Local-only media guarantee pill
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = EmeraldReady.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, EmeraldReady.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            tint = EmeraldReady,
                            modifier = Modifier.size(16.dp),
                        )
                        Text(
                            text = "All editing, audio DSP, beats & raw videos/audio stay on-device. Cloud saves metadata only.",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                        )
                    }
                }

                // Active Project Control Card
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = StudioSurfaceElevated,
                    border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.45f)),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "CURRENT PROJECT",
                                style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                                color = ElectricCyan,
                            )
                            val meta = buildString {
                                if (lastLocalSavedMs != null) append("Local ${formatRelativeTime(lastLocalSavedMs)}")
                                if (lastLocalSavedMs != null && lastCloudSavedMs != null) append(" · ")
                                if (lastCloudSavedMs != null) append("Cloud ${formatRelativeTime(lastCloudSavedMs)}")
                            }
                            if (meta.isNotEmpty()) {
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = InkSecondary,
                                )
                            }
                        }

                        OutlinedTextField(
                            value = titleInput,
                            onValueChange = {
                                titleInput = it.take(36)
                                onRenameActive(titleInput)
                            },
                            label = { Text("Project title") },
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
                                .testTag("active_draft_title_input"),
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            OutlinedButton(
                                onClick = {
                                    onRenameActive(titleInput)
                                    onSaveLocalNow()
                                },
                                border = BorderStroke(1.dp, ElectricCyan),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_draft_local_button"),
                            ) {
                                Icon(Icons.Filled.Save, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Save Local", color = ElectricCyan, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold))
                            }

                            Button(
                                onClick = {
                                    onRenameActive(titleInput)
                                    if (signedInEmail == null) {
                                        authLoading = true
                                        authError = null
                                        onGoogleSignInClicked(
                                            context = context,
                                            credentialManager = credentialManager,
                                            scope = scope,
                                            onAuthSuccess = {
                                                authLoading = false
                                                onAuthChanged()
                                                onSaveToCloud()
                                            },
                                            onAuthError = { msg ->
                                                authLoading = false
                                                authError = msg
                                            },
                                            onAuthCancelled = {
                                                authLoading = false
                                            },
                                        )
                                    } else {
                                        onSaveToCloud()
                                    }
                                },
                                enabled = !isSavingToCloud && !authLoading,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = EmeraldReady,
                                    contentColor = InkOnAccent,
                                ),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("save_to_cloud_button"),
                            ) {
                                if (isSavingToCloud || authLoading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        color = InkOnAccent,
                                        strokeWidth = 2.dp,
                                    )
                                } else {
                                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                                Spacer(Modifier.width(5.dp))
                                Text("Save to Cloud", style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold))
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                onNewProject()
                                onDismiss()
                            },
                            border = BorderStroke(1.dp, StudioOutline),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("new_draft_project_button"),
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, tint = InkPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Start New Project", color = InkPrimary, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }

                // Scrollable body combining Cloud Metadata Backup + Local Drafts
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Cloud Backup Section
                    item {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = ObsidianBase,
                            border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.7f)),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.CloudDone,
                                            contentDescription = null,
                                            tint = EmeraldReady,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "Cloud Metadata Snapshots (${cloudDrafts.size})",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                            color = InkPrimary,
                                        )
                                    }
                                    if (signedInEmail != null) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            IconButton(
                                                onClick = onRefreshCloud,
                                                enabled = !cloudLoading,
                                                modifier = Modifier.testTag("refresh_cloud_drafts_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Filled.Refresh,
                                                    contentDescription = "Refresh cloud drafts",
                                                    tint = ElectricCyan,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                            IconButton(
                                                onClick = {
                                                    signOutFromCloud(credentialManager, scope) {
                                                        onSignedOut()
                                                        onAuthChanged()
                                                    }
                                                },
                                                modifier = Modifier.testTag("cloud_sign_out_button"),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                                    contentDescription = "Sign out of cloud",
                                                    tint = CoralPulse,
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (signedInEmail == null) {
                                    Text(
                                        text = "Sign in with Google to manually back up lightweight project settings (title, ratios, effects, voice texture & Ducking). No videos or audio leave your device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkSecondary,
                                    )
                                    Button(
                                        onClick = {
                                            authLoading = true
                                            authError = null
                                            onGoogleSignInClicked(
                                                context = context,
                                                credentialManager = credentialManager,
                                                scope = scope,
                                                onAuthSuccess = {
                                                    authLoading = false
                                                    onAuthChanged()
                                                    onRefreshCloud()
                                                },
                                                onAuthError = { msg ->
                                                    authLoading = false
                                                    authError = msg
                                                },
                                                onAuthCancelled = {
                                                    authLoading = false
                                                },
                                            )
                                        },
                                        enabled = !authLoading,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = ElectricCyan,
                                            contentColor = InkOnAccent,
                                        ),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .testTag("google_sign_in_button"),
                                    ) {
                                        if (authLoading) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = InkOnAccent,
                                                strokeWidth = 2.dp,
                                            )
                                            Spacer(Modifier.width(8.dp))
                                        }
                                        Text(
                                            text = "Sign in with Google",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        )
                                    }
                                } else {
                                    Text(
                                        text = "Signed in as $signedInEmail · No auto-polling (tap Refresh)",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = InkSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (cloudLoading) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(16.dp),
                                                color = ElectricCyan,
                                                strokeWidth = 2.dp,
                                            )
                                            Text("Loading cloud snapshots...", style = MaterialTheme.typography.labelSmall, color = InkSecondary)
                                        }
                                    } else if (cloudDrafts.isEmpty()) {
                                        Text(
                                            text = "No cloud snapshots yet. Tap Save to Cloud whenever you want a backup.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = InkTertiary,
                                        )
                                    } else {
                                        cloudDrafts.forEach { cd ->
                                            CloudDraftRow(
                                                draft = cd,
                                                onDelete = { onDeleteCloudDraft(cd.id) },
                                            )
                                        }
                                    }
                                }

                                val shownErr = authError ?: cloudError
                                if (shownErr != null) {
                                    Text(
                                        text = shownErr,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = CoralPulse,
                                    )
                                }
                            }
                        }
                    }

                    item {
                        HorizontalDivider(color = StudioOutline.copy(alpha = 0.5f))
                        Spacer(Modifier.height(2.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Local Device Drafts (${drafts.size})",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                color = InkPrimary,
                            )
                            Text(
                                text = "0 cloud reads/writes",
                                style = MaterialTheme.typography.labelSmall,
                                color = InkTertiary,
                            )
                        }
                    }

                    if (drafts.isEmpty()) {
                        item {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ObsidianBase,
                                border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.5f)),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 20.dp, horizontal = 16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.MovieCreation,
                                        contentDescription = null,
                                        tint = InkTertiary,
                                        modifier = Modifier.size(28.dp),
                                    )
                                    Text(
                                        text = "No local drafts saved yet",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = InkSecondary,
                                    )
                                    Text(
                                        text = "Tap Save Local to store the full timeline & media references on this device.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = InkTertiary,
                                    )
                                }
                            }
                        }
                    } else {
                        items(drafts, key = { it.id }) { draft ->
                            DraftRowCard(
                                draft = draft,
                                isCurrent = draft.id == activeDraftId,
                                onResume = {
                                    onResumeDraft(draft.id)
                                    onDismiss()
                                },
                                onDuplicate = { onDuplicateDraft(draft.id) },
                                onDelete = { onDeleteDraft(draft.id) },
                            )
                        }
                    }
                }

                HorizontalDivider(color = StudioOutline.copy(alpha = 0.45f))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    DuggiLogoMark(size = 18.dp)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Duggi Video Editor",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = InkSecondary,
                        modifier = Modifier.testTag("drafts_footer_brand"),
                    )
                    Text(
                        text = " · Free local-first studio",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkTertiary,
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudDraftRow(
    draft: CloudDraft,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = StudioSurfaceElevated,
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.6f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("cloud_draft_${draft.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = draft.title,
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val ts = draft.updatedAt?.toDate()?.time
                val sub = buildString {
                    append("${draft.clipCount} clips · ${formatTimecode(draft.durationMs)}")
                    append(" · ${draft.audioPolish.voiceTexture}")
                    if (draft.localMediaCount > 0) append(" · ${draft.localMediaCount} local media")
                    if (ts != null) append(" · ${formatRelativeTime(ts)}")
                }
                Text(
                    text = sub,
                    style = MaterialTheme.typography.labelSmall,
                    color = AmberOverlay.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            IconButton(
                onClick = onDelete,
                modifier = Modifier.testTag("delete_cloud_draft_${draft.id}"),
            ) {
                Icon(
                    imageVector = Icons.Filled.DeleteOutline,
                    contentDescription = "Delete cloud draft",
                    tint = CoralPulse,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun DraftRowCard(
    draft: ProjectDraftEntity,
    isCurrent: Boolean,
    onResume: () -> Unit,
    onDuplicate: () -> Unit,
    onDelete: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (isCurrent) ElectricCyanSoft.copy(alpha = 0.35f) else StudioSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (isCurrent) ElectricCyan else StudioOutline.copy(alpha = 0.7f),
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("draft_item_${draft.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 64.dp, height = 54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(ObsidianBase)
                        .border(1.dp, StudioOutline, RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    val model: Any? = draft.thumbnailUri?.takeIf { it.isNotBlank() }?.let { Uri.parse(it) }
                        ?: draft.thumbnailResId
                    val fallbackPainter = if (LocalInspectionMode.current && draft.thumbnailResId != null) {
                        painterResource(draft.thumbnailResId)
                    } else null

                    if (model != null) {
                        AsyncImage(
                            model = model,
                            contentDescription = draft.title,
                            placeholder = fallbackPainter,
                            error = fallbackPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Filled.MovieCreation,
                            contentDescription = null,
                            tint = InkTertiary,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(4.dp),
                        color = ObsidianBase.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(3.dp),
                    ) {
                        Text(
                            text = formatTimecode(draft.durationMs),
                            style = MaterialTheme.typography.labelSmall,
                            color = InkPrimary,
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = draft.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = InkPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isCurrent) {
                            Icon(
                                imageVector = Icons.Filled.CheckCircle,
                                contentDescription = "Active draft",
                                tint = ElectricCyan,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }

                    Text(
                        text = "Saved ${formatRelativeTime(draft.lastEditedMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DraftMetaChip(draft.aspectRatioLabel)
                        DraftMetaChip("${draft.clipCount} clip${if (draft.clipCount == 1) "" else "s"}")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Button(
                    onClick = onResume,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isCurrent) StudioOutline else ElectricCyan,
                        contentColor = if (isCurrent) InkPrimary else InkOnAccent,
                    ),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("resume_draft_${draft.id}"),
                ) {
                    Icon(Icons.Filled.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = if (isCurrent) "Active" else "Resume",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    )
                }

                IconButton(
                    onClick = onDuplicate,
                    modifier = Modifier.testTag("duplicate_draft_${draft.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.ContentCopy,
                        contentDescription = "Duplicate draft",
                        tint = ElectricCyan,
                        modifier = Modifier.size(18.dp),
                    )
                }

                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.testTag("delete_draft_${draft.id}"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.DeleteOutline,
                        contentDescription = "Delete draft",
                        tint = CoralPulse,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun DraftMetaChip(text: String) {
    Surface(
        shape = RoundedCornerShape(6.dp),
        color = ObsidianBase.copy(alpha = 0.75f),
        border = BorderStroke(1.dp, StudioOutline.copy(alpha = 0.5f)),
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
        )
    }
}

private fun formatRelativeTime(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val sec = diffMs / 1000L
    val min = sec / 60L
    val hr = min / 60L
    return when {
        sec < 15 -> "just now"
        sec < 60 -> "${sec}s ago"
        min < 60 -> "${min}m ago"
        hr < 24 -> "${hr}h ago"
        else -> SimpleDateFormat("MMM d, h:mm a", Locale.getDefault()).format(Date(timestampMs))
    }
}
