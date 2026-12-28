package com.example.ui.components

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Style
import androidx.compose.material.icons.filled.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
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
import com.example.data.cloud.CloudDraft
import com.example.data.db.ProjectDraftEntity
import com.example.model.BrandStyleTemplate
import com.example.model.QuickStartWorkflow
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
import com.example.ui.theme.ObsidianVoid
import com.example.ui.theme.StudioOutline
import com.example.ui.theme.StudioSurface
import com.example.ui.theme.StudioSurfaceElevated
import com.example.ui.theme.VioletCollage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun HomeDashboardScreen(
    activeDraftTitle: String,
    selectedRatio: com.example.model.AspectRatioPreset,
    hasActiveSession: Boolean,
    drafts: List<ProjectDraftEntity>,
    cloudDrafts: List<CloudDraft>,
    templates: List<BrandStyleTemplate>,
    signedInEmail: String?,
    onOpenNewProject: () -> Unit,
    onOpenRatioPicker: () -> Unit,
    onContinueCurrent: () -> Unit,
    onQuickStart: (QuickStartWorkflow) -> Unit,
    onResumeDraft: (String) -> Unit,
    onDuplicateDraft: (String) -> Unit,
    onRequestRenameDraft: (ProjectDraftEntity) -> Unit,
    onDeleteDraft: (String) -> Unit,
    onApplyTemplate: (BrandStyleTemplate) -> Unit,
    onOpenSaveTemplate: () -> Unit,
    onDeleteTemplate: (String) -> Unit,
    onOpenDraftsModal: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianVoid)
            .drawBehind {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.14f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.15f, size.height * 0.04f),
                        radius = size.maxDimension * 0.55f,
                    ),
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            CoralPulse.copy(alpha = 0.10f),
                            Color.Transparent,
                        ),
                        center = Offset(size.width * 0.9f, size.height * 0.12f),
                        radius = size.maxDimension * 0.45f,
                    ),
                )
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .testTag("home_dashboard_screen"),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWide = maxWidth >= 680.dp

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp)
                    .align(Alignment.TopCenter),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
            ) {
                // Top Header: Logo + Status Pill + Settings
                item {
                    HomeHeaderRow(
                        signedInEmail = signedInEmail,
                        cloudCount = cloudDrafts.size,
                        onOpenDraftsModal = onOpenDraftsModal,
                        onOpenSettings = onOpenSettings,
                    )
                }

                // Hero Action Banner: + New Project + single Ratio pill button
                item {
                    HeroNewProjectCard(
                        selectedRatio = selectedRatio,
                        hasActiveSession = hasActiveSession,
                        activeDraftTitle = activeDraftTitle,
                        onOpenNewProject = onOpenNewProject,
                        onOpenRatioPicker = onOpenRatioPicker,
                        onContinueCurrent = onContinueCurrent,
                    )
                }

                // Recent Drafts Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SectionHeader(
                                title = "Recent Drafts (${drafts.size})",
                                subtitle = if (cloudDrafts.isNotEmpty()) {
                                    "${cloudDrafts.size} cloud metadata backup${if (cloudDrafts.size == 1) "" else "s"} synced"
                                } else {
                                    "Saved locally on your device"
                                },
                            )
                            TextButton(
                                onClick = onOpenDraftsModal,
                                modifier = Modifier.testTag("home_manage_drafts_button"),
                            ) {
                                Text(
                                    text = if (signedInEmail != null) "Sync / All" else "Manage",
                                    color = ElectricCyan,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }

                        if (drafts.isEmpty()) {
                            EmptyRecentDraftsCard(onCreateNew = onOpenNewProject)
                        } else {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(drafts, key = { it.id }) { draft ->
                                    RecentDraftCard(
                                        draft = draft,
                                        onResume = { onResumeDraft(draft.id) },
                                        onDuplicate = { onDuplicateDraft(draft.id) },
                                        onRename = { onRequestRenameDraft(draft) },
                                        onDelete = { onDeleteDraft(draft.id) },
                                    )
                                }
                            }
                        }
                    }
                }

                // My Templates Section
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            SectionHeader(
                                title = "My Templates",
                                subtitle = "Apply saved style & brand presets in one tap",
                            )
                            TextButton(
                                onClick = onOpenSaveTemplate,
                                modifier = Modifier.testTag("home_save_template_button"),
                            ) {
                                Icon(Icons.Filled.Add, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(3.dp))
                                Text(
                                    text = "Save Style",
                                    color = ElectricCyan,
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }

                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            items(templates, key = { it.id }) { tpl ->
                                StyleTemplateCard(
                                    template = tpl,
                                    onApply = { onApplyTemplate(tpl) },
                                    onDelete = if (!tpl.isBuiltIn) ({ onDeleteTemplate(tpl.id) }) else null,
                                )
                            }
                        }
                    }
                }

                // Brand Footer
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        DuggiLogoMark(size = 18.dp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = "Duggi Video Editor · Free local-first studio",
                            style = MaterialTheme.typography.labelSmall,
                            color = InkTertiary,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeHeaderRow(
    signedInEmail: String?,
    cloudCount: Int,
    onOpenDraftsModal: () -> Unit,
    onOpenSettings: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.weight(1f),
        ) {
            DuggiLogoMark(size = 34.dp)
            Column {
                Text(
                    text = stringResource(R.string.app_name),
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.3).sp,
                    ),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "Mobile Studio",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                )
            }
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = if (signedInEmail != null) EmeraldReady.copy(alpha = 0.14f) else StudioSurfaceElevated,
                border = BorderStroke(
                    1.dp,
                    if (signedInEmail != null) EmeraldReady.copy(alpha = 0.45f) else StudioOutline,
                ),
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable { onOpenDraftsModal() }
                    .testTag("home_status_pill"),
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    Icon(
                        imageVector = if (signedInEmail != null) Icons.Filled.CloudDone else Icons.Filled.CloudOff,
                        contentDescription = null,
                        tint = if (signedInEmail != null) EmeraldReady else InkSecondary,
                        modifier = Modifier.size(13.dp),
                    )
                    Text(
                        text = if (signedInEmail != null) "Cloud ($cloudCount)" else "Offline Ready",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        color = if (signedInEmail != null) EmeraldReady else InkPrimary,
                        maxLines = 1,
                    )
                }
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("home_settings_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "Settings",
                    tint = InkPrimary,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun HeroNewProjectCard(
    selectedRatio: com.example.model.AspectRatioPreset,
    hasActiveSession: Boolean,
    activeDraftTitle: String,
    onOpenNewProject: () -> Unit,
    onOpenRatioPicker: () -> Unit,
    onContinueCurrent: () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, ElectricCyan.copy(alpha = 0.35f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.linearGradient(
                        colors = listOf(
                            ElectricCyan.copy(alpha = 0.16f),
                            StudioSurfaceElevated,
                            CoralPulse.copy(alpha = 0.12f),
                        ),
                    ),
                )
                .padding(18.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = "Cut, grade & sync your story",
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = (-0.4).sp,
                            ),
                            color = InkPrimary,
                        )
                        Text(
                            text = "${selectedRatio.label} · ${selectedRatio.subtitle}",
                            style = MaterialTheme.typography.bodySmall,
                            color = InkSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    RatioPillButton(
                        selectedRatio = selectedRatio,
                        onClick = onOpenRatioPicker,
                        testTag = "home_ratio_button",
                    )
                }

                Button(
                    onClick = onOpenNewProject,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = ElectricCyan,
                        contentColor = InkOnAccent,
                    ),
                    contentPadding = PaddingValues(vertical = 14.dp, horizontal = 20.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_new_project_button"),
                ) {
                    Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "New Project",
                        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.ExtraBold),
                    )
                }

                if (hasActiveSession) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = ObsidianBase.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, StudioOutline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable { onContinueCurrent() }
                            .testTag("home_continue_session_button"),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(18.dp))
                                Text(
                                    text = "Return to \"$activeDraftTitle\"",
                                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                                    color = InkPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                                contentDescription = null,
                                tint = InkSecondary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickStartCard(
    workflow: QuickStartWorkflow,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (accent, icon) = remember(workflow) {
        when (workflow) {
            QuickStartWorkflow.DAILY_VLOG -> AmberOverlay to Icons.Filled.Videocam
            QuickStartWorkflow.LYRICAL_VIDEO -> VioletCollage to Icons.Filled.Lyrics
            QuickStartWorkflow.PHOTO_COLLAGE -> CoralPulse to Icons.Filled.GridView
            QuickStartWorkflow.REELS_SHORTS -> ElectricCyan to Icons.Filled.Bolt
        }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.36f)),
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() }
            .testTag("quickstart_${workflow.name.lowercase()}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.verticalGradient(
                        listOf(accent.copy(alpha = 0.14f), Color.Transparent),
                    ),
                )
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ObsidianBase.copy(alpha = 0.72f),
                ) {
                    Text(
                        text = workflow.badge,
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = accent,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                    )
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = workflow.title,
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = workflow.subtitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun RecentDraftCard(
    draft: ProjectDraftEntity,
    onResume: () -> Unit,
    onDuplicate: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline),
        modifier = Modifier
            .width(178.dp)
            .clip(RoundedCornerShape(16.dp))
            .clickable { onResume() }
            .testTag("home_draft_card_${draft.id}"),
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp)
                    .background(ObsidianBase),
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
                    Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = InkTertiary, modifier = Modifier.size(28.dp))
                }

                // Ratio chip top-left
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianBase.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(6.dp),
                ) {
                    Text(
                        text = draft.aspectRatioLabel,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                        color = ElectricCyan,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }

                // Duration badge bottom-right
                Surface(
                    shape = RoundedCornerShape(6.dp),
                    color = ObsidianBase.copy(alpha = 0.82f),
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(6.dp),
                ) {
                    Text(
                        text = formatTimecode(draft.durationMs),
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                        color = InkPrimary,
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, end = 2.dp, top = 6.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = draft.title,
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = InkPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = formatHomeRelativeDate(draft.lastEditedMs),
                        style = MaterialTheme.typography.labelSmall,
                        color = InkSecondary,
                        maxLines = 1,
                    )
                }
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.testTag("home_draft_menu_${draft.id}"),
                    ) {
                        Icon(Icons.Filled.MoreVert, contentDescription = "Draft options", tint = InkSecondary, modifier = Modifier.size(18.dp))
                    }
                    DropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        containerColor = StudioSurfaceElevated,
                    ) {
                        DropdownMenuItem(
                            text = { Text("Resume", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Filled.PlayArrow, contentDescription = null, tint = ElectricCyan) },
                            onClick = { menuExpanded = false; onResume() },
                        )
                        DropdownMenuItem(
                            text = { Text("Rename", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Filled.Edit, contentDescription = null, tint = InkSecondary) },
                            onClick = { menuExpanded = false; onRename() },
                        )
                        DropdownMenuItem(
                            text = { Text("Duplicate", color = InkPrimary) },
                            leadingIcon = { Icon(Icons.Filled.ContentCopy, contentDescription = null, tint = ElectricCyan) },
                            onClick = { menuExpanded = false; onDuplicate() },
                        )
                        DropdownMenuItem(
                            text = { Text("Delete", color = CoralPulse) },
                            leadingIcon = { Icon(Icons.Filled.DeleteOutline, contentDescription = null, tint = CoralPulse) },
                            onClick = { menuExpanded = false; onDelete() },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyRecentDraftsCard(onCreateNew: () -> Unit) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, StudioOutline),
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onCreateNew() },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(ElectricCyanSoft),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Filled.MovieCreation, contentDescription = null, tint = ElectricCyan, modifier = Modifier.size(20.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "No saved drafts yet",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = InkPrimary,
                )
                Text(
                    text = "Tap New Project or any Quick Start shortcut, then save locally from Drafts.",
                    style = MaterialTheme.typography.labelSmall,
                    color = InkSecondary,
                )
            }
        }
    }
}

@Composable
private fun StyleTemplateCard(
    template: BrandStyleTemplate,
    onApply: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val accent = Color(template.accentArgb)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = StudioSurface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
        modifier = Modifier
            .width(168.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable { onApply() }
            .testTag("template_card_${template.id}"),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.horizontalGradient(listOf(accent.copy(alpha = 0.14f), Color.Transparent)))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accent.copy(alpha = 0.2f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(Icons.Filled.Style, contentDescription = null, tint = accent, modifier = Modifier.size(14.dp))
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete) {
                        Icon(Icons.Filled.DeleteOutline, contentDescription = "Delete template", tint = CoralPulse, modifier = Modifier.size(18.dp))
                    }
                } else {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = ObsidianBase.copy(alpha = 0.7f),
                    ) {
                        Text(
                            text = template.aspectRatio.label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp, fontWeight = FontWeight.Bold),
                            color = accent,
                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                        )
                    }
                }
            }
            Text(
                text = template.name,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = InkPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = template.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = InkSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    subtitle: String,
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = InkPrimary,
        )
        Text(
            text = subtitle,
            style = MaterialTheme.typography.labelSmall,
            color = InkSecondary,
        )
    }
}

private fun formatHomeRelativeDate(timestampMs: Long): String {
    val diffMs = (System.currentTimeMillis() - timestampMs).coerceAtLeast(0L)
    val sec = diffMs / 1000L
    val min = sec / 60L
    val hr = min / 60L
    return when {
        sec < 60 -> "Just now"
        min < 60 -> "${min}m ago"
        hr < 24 -> "${hr}h ago"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(timestampMs))
    }
}
