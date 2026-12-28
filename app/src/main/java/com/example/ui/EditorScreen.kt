package com.example.ui

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.Crop
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Lyrics
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Subtitles
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Vignette
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.db.ProjectDraftEntity
import com.example.model.AppDestination
import com.example.model.AspectRatioPreset
import com.example.model.EditorTab
import com.example.model.OverlayItem
import com.example.model.SelectedElement
import com.example.ui.components.ActiveToolPanel
import com.example.ui.components.AudioMutePillButton
import com.example.ui.components.CanvasPreviewStage
import com.example.ui.components.CapCutBottomToolbar
import com.example.ui.components.ContextualToolDrawer
import com.example.ui.components.DraftsLibraryDialog
import com.example.ui.components.EditActionsSubPanel
import com.example.ui.components.EditSubMode
import com.example.ui.components.ExportPresetSheetDialog
import com.example.ui.components.ExportStatusDialog
import com.example.ui.components.HomeDashboardScreen
import com.example.ui.components.HomeSettingsDialog
import com.example.ui.components.MainNavGroup
import com.example.ui.components.MoreToolsSubPanel
import com.example.ui.components.MultiTrackTimeline
import com.example.ui.components.RatioPickerDialog
import com.example.ui.components.RenameDraftDialog
import com.example.ui.components.SaveStyleTemplateDialog
import com.example.ui.components.SubToolChipStrip
import com.example.ui.components.TextOverlayEditorDialog
import com.example.ui.components.TopEditorBar
import com.example.ui.components.VisualSubMode
import com.example.ui.components.WelcomeSplashScreen
import com.example.ui.components.toMainNavGroup
import com.example.ui.theme.ObsidianBase
import com.example.ui.theme.ObsidianVoid
import com.example.viewmodel.EditorViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

@Composable
fun EditorScreen(
    viewModel: EditorViewModel = viewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val drafts by viewModel.drafts.collectAsStateWithLifecycle()
    val cloudDrafts by viewModel.cloudDrafts.collectAsStateWithLifecycle()
    val cloudLoading by viewModel.cloudLoading.collectAsStateWithLifecycle()
    val cloudError by viewModel.cloudError.collectAsStateWithLifecycle()
    val templates by viewModel.templates.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }

    var currentDestination by remember { mutableStateOf(AppDestination.SPLASH) }
    var hasActiveSession by remember { mutableStateOf(false) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth -> currentUser = auth.currentUser }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    var showTextDialog by remember { mutableStateOf(false) }
    var showDraftsDialog by remember { mutableStateOf(false) }
    var selectedHomeRatio by remember { mutableStateOf(AspectRatioPreset.RATIO_9_16) }
    var showHomeRatioPicker by remember { mutableStateOf(false) }
    var showEditorRatioPicker by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showSaveTemplateDialog by remember { mutableStateOf(false) }
    var renamingDraft by remember { mutableStateOf<ProjectDraftEntity?>(null) }
    var editingTextOverlay by remember { mutableStateOf<OverlayItem.TextOverlay?>(null) }
    var pendingCollageSlotIndex by remember { mutableIntStateOf(0) }

    // CapCut-inspired navigation state: drawer hidden by default so preview gets max vertical space
    var activeNavGroup by remember { mutableStateOf(MainNavGroup.EDIT) }
    var drawerOpen by remember { mutableStateOf(false) }
    var editSubMode by remember { mutableStateOf(EditSubMode.ACTIONS) }
    var visualSubMode by remember { mutableStateOf(VisualSubMode.EFFECTS) }
    var isFullscreenPreview by remember { mutableStateOf(false) }
    var holdCompareOriginal by remember { mutableStateOf(false) }

    fun openNavGroup(group: MainNavGroup) {
        if (drawerOpen && activeNavGroup == group) {
            drawerOpen = false
            return
        }
        activeNavGroup = group
        drawerOpen = true
        when (group) {
            MainNavGroup.EDIT -> {
                editSubMode = EditSubMode.ACTIONS
            }
            MainNavGroup.AUDIO -> viewModel.selectTab(EditorTab.MUSIC)
            MainNavGroup.TEXT -> {
                if (state.activeTab != EditorTab.TEXT &&
                    state.activeTab != EditorTab.CAPTIONS &&
                    state.activeTab != EditorTab.LYRICS_VIDEO
                ) {
                    viewModel.selectTab(EditorTab.TEXT)
                }
            }
            MainNavGroup.VISUALS -> {
                when (visualSubMode) {
                    VisualSubMode.STICKERS -> viewModel.selectTab(EditorTab.STICKERS)
                    VisualSubMode.COLLAGE -> viewModel.selectTab(EditorTab.COLLAGE)
                    VisualSubMode.EFFECTS, VisualSubMode.PRO_COLOR -> viewModel.selectTab(EditorTab.EFFECTS)
                }
            }
            MainNavGroup.VLOG -> viewModel.selectTab(EditorTab.VLOG_KIT)
            MainNavGroup.MORE -> Unit
        }
    }

    val mediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(maxItems = 10),
    ) { uris ->
        if (uris.isNotEmpty()) {
            uris.forEach { uri ->
                try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            }
            viewModel.importVisualMedia(uris)
        }
    }

    val slotMediaPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            viewModel.assignMediaToCollageSlot(uri, pendingCollageSlotIndex)
        }
    }

    val customStickerPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            viewModel.addCustomStickerImage(uri)
        }
    }

    val audioPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            viewModel.importAudio(uri)
        }
    }

    val voiceOverPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            viewModel.importVoiceOver(uri)
        }
    }

    val lyricsFilePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importLyricsFromUri(uri)
        }
    }

    val lyricsBgPhotoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            try { context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION) } catch (_: Exception) {}
            viewModel.setLyricBgPhotoUri(uri)
        }
    }

    val cubeLutPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            viewModel.importCubeLut(uri)
        }
    }

    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (msg != null) {
            snackbarHostState.showSnackbar(msg)
            viewModel.dismissToast()
        }
    }

    Crossfade(
        targetState = currentDestination,
        animationSpec = tween(durationMillis = 320),
        label = "app_destination_transition",
    ) { destination ->
        when (destination) {
            AppDestination.SPLASH -> {
                WelcomeSplashScreen(
                    onFinished = { currentDestination = AppDestination.HOME },
                )
            }
            AppDestination.HOME -> {
                HomeDashboardScreen(
                    activeDraftTitle = state.activeDraftTitle,
                    selectedRatio = selectedHomeRatio,
                    hasActiveSession = hasActiveSession,
                    drafts = drafts,
                    cloudDrafts = cloudDrafts,
                    templates = templates,
                    signedInEmail = currentUser?.email,
                    onOpenNewProject = {
                        viewModel.startNewProjectWithRatio(selectedHomeRatio)
                        hasActiveSession = true
                        drawerOpen = false
                        currentDestination = AppDestination.EDITOR
                    },
                    onOpenRatioPicker = { showHomeRatioPicker = true },
                    onContinueCurrent = { currentDestination = AppDestination.EDITOR },
                    onQuickStart = { workflow ->
                        viewModel.startQuickWorkflow(workflow)
                        hasActiveSession = true
                        when (workflow) {
                            com.example.model.QuickStartWorkflow.DAILY_VLOG -> {
                                activeNavGroup = MainNavGroup.VLOG
                                drawerOpen = true
                            }
                            com.example.model.QuickStartWorkflow.LYRICAL_VIDEO -> {
                                activeNavGroup = MainNavGroup.TEXT
                                drawerOpen = true
                            }
                            com.example.model.QuickStartWorkflow.PHOTO_COLLAGE -> {
                                activeNavGroup = MainNavGroup.VISUALS
                                visualSubMode = VisualSubMode.COLLAGE
                                drawerOpen = true
                            }
                            com.example.model.QuickStartWorkflow.REELS_SHORTS -> {
                                activeNavGroup = MainNavGroup.EDIT
                                drawerOpen = false
                            }
                        }
                        currentDestination = AppDestination.EDITOR
                    },
                    onResumeDraft = { draftId ->
                        viewModel.resumeDraft(draftId)
                        hasActiveSession = true
                        drawerOpen = false
                        currentDestination = AppDestination.EDITOR
                    },
                    onDuplicateDraft = viewModel::duplicateDraft,
                    onRequestRenameDraft = { draft -> renamingDraft = draft },
                    onDeleteDraft = viewModel::deleteDraft,
                    onApplyTemplate = { tpl ->
                        viewModel.applyTemplateToNewProject(tpl)
                        hasActiveSession = true
                        drawerOpen = false
                        currentDestination = AppDestination.EDITOR
                    },
                    onOpenSaveTemplate = { showSaveTemplateDialog = true },
                    onDeleteTemplate = viewModel::deleteCustomTemplate,
                    onOpenDraftsModal = { showDraftsDialog = true },
                    onOpenSettings = { showSettingsDialog = true },
                )
            }
            AppDestination.EDITOR -> {
                BackHandler {
                    when {
                        isFullscreenPreview -> isFullscreenPreview = false
                        drawerOpen -> drawerOpen = false
                        else -> {
                            viewModel.pause()
                            currentDestination = AppDestination.HOME
                        }
                    }
                }
                Scaffold(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(ObsidianBase)
                        .onPreviewKeyEvent { ev ->
                            if (state.tapSyncActive && ev.type == KeyEventType.KeyDown && ev.key == Key.Spacebar) {
                                viewModel.tapSyncCurrentLine()
                                true
                            } else {
                                false
                            }
                        },
                    containerColor = ObsidianBase,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                ) { _ ->
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing),
                    ) {
                        TopEditorBar(
                            aspectRatio = state.aspectRatio,
                            canUndo = state.canUndo,
                            canRedo = state.canRedo,
                            draftCount = drafts.size,
                            onOpenDrafts = { showDraftsDialog = true },
                            onNavigateHome = {
                                viewModel.pause()
                                isFullscreenPreview = false
                                currentDestination = AppDestination.HOME
                            },
                            onSelectAspectRatio = viewModel::setAspectRatio,
                            onUndo = viewModel::undo,
                            onRedo = viewModel::redo,
                            onExport = viewModel::openExportPresetModal,
                            onSaveCoverFrame = viewModel::saveCurrentFrameAsCover,
                            onOpenSaveTemplate = { showSaveTemplateDialog = true },
                            onOpenSettings = { showSettingsDialog = true },
                        )

                        BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                            val isExpanded = maxWidth >= 720.dp
                            val launchVisualPicker = {
                                mediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }
                            val launchSlotPicker: (Int) -> Unit = { slotIdx ->
                                pendingCollageSlotIndex = slotIdx
                                slotMediaPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageAndVideo))
                            }
                            val launchAudioPicker = {
                                audioPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/mp4", "audio/x-m4a", "audio/*"))
                            }
                            val launchCustomStickerPicker = {
                                customStickerPicker.launch(arrayOf("image/png", "image/webp", "image/*"))
                            }
                            val launchVoiceOverPicker = {
                                voiceOverPicker.launch(arrayOf("audio/mpeg", "audio/wav", "audio/mp4", "audio/x-m4a", "audio/*"))
                            }
                            val launchLyricsFilePicker = {
                                lyricsFilePicker.launch(arrayOf("text/*", "application/x-subrip", "application/octet-stream", "*/*"))
                            }
                            val launchLyricBgPicker = {
                                lyricsBgPhotoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                            }
                            val launchCubeLutPicker = {
                                cubeLutPicker.launch(arrayOf("*/*"))
                            }
                            val openTextDlg: (OverlayItem.TextOverlay?) -> Unit = { existing ->
                                editingTextOverlay = existing
                                showTextDialog = true
                            }

                            if (isExpanded) {
                                Row(modifier = Modifier.fillMaxSize()) {
                                    EditorPreviewPane(
                                        state = state,
                                        viewModel = viewModel,
                                        isFullscreen = false,
                                        holdCompareOriginal = holdCompareOriginal,
                                        onToggleFullscreen = { isFullscreenPreview = true },
                                        onEditText = openTextDlg,
                                        modifier = Modifier.weight(1f).fillMaxHeight(),
                                    )
                                    Column(modifier = Modifier.width(380.dp).fillMaxHeight()) {
                                        EditorTimelinePane(
                                            state = state,
                                            viewModel = viewModel,
                                            onAddClip = launchVisualPicker,
                                            onOpenAudioTab = { openNavGroup(MainNavGroup.AUDIO) },
                                            onOpenRatioPicker = { showEditorRatioPicker = true },
                                            onOpenEditOnSelect = { elem ->
                                                viewModel.selectElement(elem)
                                                when (elem) {
                                                    is SelectedElement.Audio -> {
                                                        activeNavGroup = MainNavGroup.AUDIO
                                                        viewModel.selectTab(EditorTab.MUSIC)
                                                    }
                                                    is SelectedElement.Overlay -> {
                                                        activeNavGroup = MainNavGroup.TEXT
                                                    }
                                                    else -> {
                                                        activeNavGroup = MainNavGroup.EDIT
                                                    }
                                                }
                                            },
                                        )
                                        ContextualToolDrawer(
                                            visible = drawerOpen,
                                            group = activeNavGroup,
                                            headerExtra = if (activeNavGroup == MainNavGroup.AUDIO) {
                                                { AudioMutePillButton(isMuted = state.isMuted, onToggleMute = viewModel::toggleMute) }
                                            } else null,
                                            onClose = { drawerOpen = false },
                                            modifier = Modifier.weight(1f),
                                        ) {
                                            EditorDrawerContent(
                                                group = activeNavGroup,
                                                editSubMode = editSubMode,
                                                visualSubMode = visualSubMode,
                                                draftCount = drafts.size,
                                                state = state,
                                                viewModel = viewModel,
                                                isHoldComparing = holdCompareOriginal,
                                                onHoldCompareChange = { holdCompareOriginal = it },
                                                onSelectEditSubMode = { mode ->
                                                    editSubMode = mode
                                                    when (mode) {
                                                        EditSubMode.MEDIA -> viewModel.selectTab(EditorTab.MEDIA)
                                                        EditSubMode.SPEED -> viewModel.selectTab(EditorTab.SPEED)
                                                        EditSubMode.CROP -> viewModel.selectTab(EditorTab.CROP)
                                                        EditSubMode.MASK -> viewModel.selectTab(EditorTab.MASK)
                                                        EditSubMode.ACTIONS -> Unit
                                                    }
                                                },
                                                onSelectVisualSubMode = { mode ->
                                                    visualSubMode = mode
                                                    when (mode) {
                                                        VisualSubMode.STICKERS -> viewModel.selectTab(EditorTab.STICKERS)
                                                        VisualSubMode.COLLAGE -> viewModel.selectTab(EditorTab.COLLAGE)
                                                        VisualSubMode.EFFECTS, VisualSubMode.PRO_COLOR -> viewModel.selectTab(EditorTab.EFFECTS)
                                                    }
                                                },
                                                onPickVisualMedia = launchVisualPicker,
                                                onPickSlotMedia = launchSlotPicker,
                                                onPickAudio = launchAudioPicker,
                                                onUploadCustomSticker = launchCustomStickerPicker,
                                                onOpenTextDialog = openTextDlg,
                                                onPickVoiceOver = launchVoiceOverPicker,
                                                onImportLyricsFile = launchLyricsFilePicker,
                                                onPickLyricBgPhoto = launchLyricBgPicker,
                                                onImportCubeLut = launchCubeLutPicker,
                                                onOpenDrafts = { showDraftsDialog = true },
                                                onOpenSaveTemplate = { showSaveTemplateDialog = true },
                                                onOpenSettings = { showSettingsDialog = true },
                                            )
                                        }
                                    }
                                }
                            } else {
                                Column(modifier = Modifier.fillMaxSize()) {
                                    // Give center preview maximum space (≥45–50% vertical height when drawer closed)
                                    EditorPreviewPane(
                                        state = state,
                                        viewModel = viewModel,
                                        isFullscreen = false,
                                        holdCompareOriginal = holdCompareOriginal,
                                        onToggleFullscreen = { isFullscreenPreview = true },
                                        onEditText = openTextDlg,
                                        modifier = Modifier.weight(1f).fillMaxWidth(),
                                    )
                                    EditorTimelinePane(
                                        state = state,
                                        viewModel = viewModel,
                                        onAddClip = launchVisualPicker,
                                        onOpenAudioTab = { openNavGroup(MainNavGroup.AUDIO) },
                                        onOpenRatioPicker = { showEditorRatioPicker = true },
                                        onOpenEditOnSelect = { elem ->
                                            viewModel.selectElement(elem)
                                            when (elem) {
                                                is SelectedElement.Audio -> {
                                                    activeNavGroup = MainNavGroup.AUDIO
                                                    viewModel.selectTab(EditorTab.MUSIC)
                                                }
                                                is SelectedElement.Overlay -> {
                                                    activeNavGroup = MainNavGroup.TEXT
                                                }
                                                else -> {
                                                    activeNavGroup = MainNavGroup.EDIT
                                                }
                                            }
                                        },
                                    )
                                    ContextualToolDrawer(
                                        visible = drawerOpen,
                                        group = activeNavGroup,
                                        headerExtra = if (activeNavGroup == MainNavGroup.AUDIO) {
                                            { AudioMutePillButton(isMuted = state.isMuted, onToggleMute = viewModel::toggleMute) }
                                        } else null,
                                        onClose = { drawerOpen = false },
                                    ) {
                                        EditorDrawerContent(
                                            group = activeNavGroup,
                                            editSubMode = editSubMode,
                                            visualSubMode = visualSubMode,
                                            draftCount = drafts.size,
                                            state = state,
                                            viewModel = viewModel,
                                            isHoldComparing = holdCompareOriginal,
                                            onHoldCompareChange = { holdCompareOriginal = it },
                                            onSelectEditSubMode = { mode ->
                                                editSubMode = mode
                                                when (mode) {
                                                    EditSubMode.MEDIA -> viewModel.selectTab(EditorTab.MEDIA)
                                                    EditSubMode.SPEED -> viewModel.selectTab(EditorTab.SPEED)
                                                    EditSubMode.CROP -> viewModel.selectTab(EditorTab.CROP)
                                                    EditSubMode.MASK -> viewModel.selectTab(EditorTab.MASK)
                                                    EditSubMode.ACTIONS -> Unit
                                                }
                                            },
                                            onSelectVisualSubMode = { mode ->
                                                visualSubMode = mode
                                                when (mode) {
                                                    VisualSubMode.STICKERS -> viewModel.selectTab(EditorTab.STICKERS)
                                                    VisualSubMode.COLLAGE -> viewModel.selectTab(EditorTab.COLLAGE)
                                                    VisualSubMode.EFFECTS, VisualSubMode.PRO_COLOR -> viewModel.selectTab(EditorTab.EFFECTS)
                                                }
                                            },
                                            onPickVisualMedia = launchVisualPicker,
                                            onPickSlotMedia = launchSlotPicker,
                                            onPickAudio = launchAudioPicker,
                                            onUploadCustomSticker = launchCustomStickerPicker,
                                            onOpenTextDialog = openTextDlg,
                                            onPickVoiceOver = launchVoiceOverPicker,
                                            onImportLyricsFile = launchLyricsFilePicker,
                                            onPickLyricBgPhoto = launchLyricBgPicker,
                                            onImportCubeLut = launchCubeLutPicker,
                                            onOpenDrafts = { showDraftsDialog = true },
                                            onOpenSaveTemplate = { showSaveTemplateDialog = true },
                                            onOpenSettings = { showSettingsDialog = true },
                                        )
                                    }
                                }
                            }
                        }

                        CapCutBottomToolbar(
                            activeGroup = activeNavGroup,
                            drawerOpen = drawerOpen,
                            onSelectGroup = { openNavGroup(it) },
                        )
                    }

                    // Fullscreen Preview Overlay
                    AnimatedVisibility(
                        visible = isFullscreenPreview,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(180)),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(ObsidianVoid)
                                .windowInsetsPadding(WindowInsets.safeDrawing),
                        ) {
                            EditorPreviewPane(
                                state = state,
                                viewModel = viewModel,
                                isFullscreen = true,
                                holdCompareOriginal = holdCompareOriginal,
                                onToggleFullscreen = { isFullscreenPreview = false },
                                onEditText = { existing ->
                                    isFullscreenPreview = false
                                    editingTextOverlay = existing
                                    showTextDialog = true
                                },
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }

    if (showTextDialog) {
        TextOverlayEditorDialog(
            initial = editingTextOverlay,
            onDismiss = { showTextDialog = false },
            onConfirm = { text, colorArgb, preset ->
                if (editingTextOverlay == null) {
                    viewModel.addTextOverlay(text, colorArgb, preset)
                } else {
                    viewModel.updateSelectedText(text, colorArgb, preset)
                }
                showTextDialog = false
            },
        )
    }

    if (showDraftsDialog) {
        DraftsLibraryDialog(
            activeDraftId = state.activeDraftId,
            activeDraftTitle = state.activeDraftTitle,
            lastLocalSavedMs = state.lastAutoSavedMs,
            lastCloudSavedMs = state.lastCloudSavedMs,
            isSavingToCloud = state.isSavingToCloud,
            drafts = drafts,
            signedInEmail = currentUser?.email ?: currentUser?.displayName,
            cloudDrafts = cloudDrafts,
            cloudLoading = cloudLoading,
            cloudError = cloudError,
            onRenameActive = viewModel::renameActiveDraft,
            onSaveLocalNow = viewModel::saveDraftNow,
            onSaveToCloud = viewModel::saveDraftToCloud,
            onRefreshCloud = viewModel::refreshCloudDrafts,
            onDeleteCloudDraft = viewModel::deleteCloudDraft,
            onAuthChanged = { currentUser = Firebase.auth.currentUser },
            onSignedOut = viewModel::clearCloudStateOnSignOut,
            onNewProject = {
                viewModel.startNewDraft()
                hasActiveSession = true
                currentDestination = AppDestination.EDITOR
            },
            onResumeDraft = { draftId ->
                viewModel.resumeDraft(draftId)
                hasActiveSession = true
                currentDestination = AppDestination.EDITOR
            },
            onDuplicateDraft = viewModel::duplicateDraft,
            onDeleteDraft = viewModel::deleteDraft,
            onDismiss = { showDraftsDialog = false },
        )
    }

    if (showHomeRatioPicker) {
        RatioPickerDialog(
            selectedRatio = selectedHomeRatio,
            title = "Select Ratio & Format",
            onSelectRatio = { ratio ->
                selectedHomeRatio = ratio
                showHomeRatioPicker = false
            },
            onDismiss = { showHomeRatioPicker = false },
        )
    }

    if (showEditorRatioPicker) {
        RatioPickerDialog(
            selectedRatio = state.aspectRatio,
            title = "Select Ratio & Format",
            onSelectRatio = { ratio ->
                showEditorRatioPicker = false
                viewModel.applyRatioWithDefaults(ratio)
                when (ratio) {
                    AspectRatioPreset.RATIO_16_9 -> activeNavGroup = MainNavGroup.VLOG
                    AspectRatioPreset.RATIO_1_1 -> {
                        activeNavGroup = MainNavGroup.VISUALS
                        visualSubMode = VisualSubMode.COLLAGE
                    }
                    else -> Unit
                }
            },
            onDismiss = { showEditorRatioPicker = false },
        )
    }

    renamingDraft?.let { draft ->
        RenameDraftDialog(
            initialTitle = draft.title,
            onConfirm = { newTitle ->
                viewModel.renameDraftById(draft.id, newTitle)
                renamingDraft = null
            },
            onDismiss = { renamingDraft = null },
        )
    }

    if (showSaveTemplateDialog) {
        SaveStyleTemplateDialog(
            onConfirm = { name ->
                viewModel.saveCurrentStyleAsTemplate(name)
                showSaveTemplateDialog = false
            },
            onDismiss = { showSaveTemplateDialog = false },
        )
    }

    if (showSettingsDialog) {
        HomeSettingsDialog(
            channelHandle = state.channelHandle,
            includeExportWatermark = state.includeExportWatermark,
            signedInEmail = currentUser?.email,
            cloudLoading = cloudLoading,
            onSaveChannelHandle = viewModel::saveChannelHandle,
            onToggleWatermark = viewModel::setIncludeExportWatermark,
            onOpenSaveTemplate = {
                showSettingsDialog = false
                showSaveTemplateDialog = true
            },
            onAuthChanged = { currentUser = Firebase.auth.currentUser },
            onRefreshCloud = viewModel::refreshCloudDrafts,
            onSignedOut = viewModel::clearCloudStateOnSignOut,
            onDismiss = { showSettingsDialog = false },
        )
    }

    if (state.showExportSheet) {
        ExportPresetSheetDialog(
            selectedPreset = state.selectedExportPreset,
            includeWatermark = state.includeExportWatermark,
            onSelectPreset = viewModel::selectExportPreset,
            onToggleWatermark = viewModel::setIncludeExportWatermark,
            onConfirmExport = viewModel::confirmStartExport,
            onDismiss = viewModel::dismissExportPresetModal,
        )
    }

    ExportStatusDialog(
        exportState = state.exportState,
        onDismiss = viewModel::dismissExportDialog,
    )
}

@Composable
private fun EditorPreviewPane(
    state: com.example.model.EditorUiState,
    viewModel: EditorViewModel,
    isFullscreen: Boolean,
    onToggleFullscreen: () -> Unit,
    onEditText: (OverlayItem.TextOverlay) -> Unit,
    holdCompareOriginal: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val activeLut = remember(state.colorGrading.activeLutId, state.savedLuts) {
        viewModel.getActiveCubeLut()
    }
    CanvasPreviewStage(
        state = state,
        onTogglePlay = viewModel::togglePlayPause,
        onRestart = { viewModel.seekTo(0L) },
        onToggleMute = viewModel::toggleMute,
        onSelectCollageSlot = viewModel::selectCollageSlot,
        onCropChange = viewModel::updateCrop,
        onMaskChange = { mask, commit -> viewModel.updateActiveMask(commit) { mask } },
        onSelectOverlay = { id -> viewModel.selectElement(SelectedElement.Overlay(id)) },
        onTransformOverlay = viewModel::syncOverlayKeyframeTransform,
        onDeleteOverlay = { id ->
            viewModel.selectElement(SelectedElement.Overlay(id))
            viewModel.deleteSelected()
        },
        onEditTextOverlay = onEditText,
        activeCubeLut = activeLut,
        onCompareSplitChange = viewModel::setColorCompareSplit,
        isFullscreen = isFullscreen,
        onToggleFullscreen = onToggleFullscreen,
        holdCompareOriginal = holdCompareOriginal,
        modifier = modifier,
    )
}

@Composable
private fun EditorTimelinePane(
    state: com.example.model.EditorUiState,
    viewModel: EditorViewModel,
    onAddClip: () -> Unit,
    onOpenAudioTab: () -> Unit,
    onOpenRatioPicker: () -> Unit,
    onOpenEditOnSelect: (SelectedElement) -> Unit,
) {
    MultiTrackTimeline(
        state = state,
        onSeek = viewModel::seekTo,
        onSplit = viewModel::splitAtPlayhead,
        onDelete = viewModel::deleteSelected,
        onToggleKeyframe = viewModel::toggleKeyframeAtPlayhead,
        onFreezeFrame = viewModel::freezeFrameAtPlayhead,
        onDetectSilences = viewModel::detectSilences,
        onCutAllSilences = viewModel::cutAllSilences,
        onAutoBeats = viewModel::detectMusicBeats,
        onToggleSnapToBeat = viewModel::toggleSnapToBeat,
        onAddClip = onAddClip,
        onSelectElement = onOpenEditOnSelect,
        onTrimClip = viewModel::trimClip,
        onTrimAudio = viewModel::trimAudio,
        onTrimOverlay = viewModel::trimOverlay,
        onTrimLyricLine = viewModel::trimLyricLine,
        onMoveLyricLine = viewModel::moveLyricLine,
        onZoomChange = viewModel::setTimelineZoom,
        onOpenMusicTab = onOpenAudioTab,
        onOpenRatioPicker = onOpenRatioPicker,
    )
}

@Composable
private fun EditorDrawerContent(
    group: MainNavGroup,
    editSubMode: EditSubMode,
    visualSubMode: VisualSubMode,
    draftCount: Int,
    state: com.example.model.EditorUiState,
    viewModel: EditorViewModel,
    onSelectEditSubMode: (EditSubMode) -> Unit,
    onSelectVisualSubMode: (VisualSubMode) -> Unit,
    onPickVisualMedia: () -> Unit,
    onPickSlotMedia: (Int) -> Unit,
    onPickAudio: () -> Unit,
    onUploadCustomSticker: () -> Unit,
    onOpenTextDialog: (OverlayItem.TextOverlay?) -> Unit,
    onPickVoiceOver: () -> Unit,
    onImportLyricsFile: () -> Unit,
    onPickLyricBgPhoto: () -> Unit,
    onImportCubeLut: () -> Unit,
    onOpenDrafts: () -> Unit,
    onOpenSaveTemplate: () -> Unit,
    onOpenSettings: () -> Unit,
    isHoldComparing: Boolean = false,
    onHoldCompareChange: (Boolean) -> Unit = {},
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        when (group) {
            MainNavGroup.EDIT -> {
                SubToolChipStrip(
                    items = listOf(
                        Triple("Tools", Icons.Filled.ContentCut, editSubMode == EditSubMode.ACTIONS),
                        Triple("Speed", Icons.Filled.Speed, editSubMode == EditSubMode.SPEED),
                        Triple("Crop", Icons.Filled.Crop, editSubMode == EditSubMode.CROP),
                        Triple("Mask", Icons.Filled.Vignette, editSubMode == EditSubMode.MASK),
                        Triple("Media", Icons.Filled.AddPhotoAlternate, editSubMode == EditSubMode.MEDIA),
                    ),
                    accent = group.accent,
                    onClick = { idx ->
                        val next = when (idx) {
                            0 -> EditSubMode.ACTIONS
                            1 -> EditSubMode.SPEED
                            2 -> EditSubMode.CROP
                            3 -> EditSubMode.MASK
                            else -> EditSubMode.MEDIA
                        }
                        onSelectEditSubMode(next)
                    },
                )
                if (editSubMode == EditSubMode.ACTIONS) {
                    EditActionsSubPanel(
                        state = state,
                        onSplit = viewModel::splitAtPlayhead,
                        onDelete = viewModel::deleteSelected,
                        onFreezeFrame = viewModel::freezeFrameAtPlayhead,
                        onToggleKeyframe = viewModel::toggleKeyframeAtPlayhead,
                        onDetectSilences = viewModel::detectSilences,
                        onCutAllSilences = viewModel::cutAllSilences,
                        onToggleSnapToBeat = viewModel::toggleSnapToBeat,
                        onOpenAddMedia = { onSelectEditSubMode(EditSubMode.MEDIA) },
                        onOpenSpeed = { onSelectEditSubMode(EditSubMode.SPEED) },
                        onOpenCrop = { onSelectEditSubMode(EditSubMode.CROP) },
                        onOpenMask = { onSelectEditSubMode(EditSubMode.MASK) },
                    )
                    return@Column
                }
            }
            MainNavGroup.TEXT -> {
                SubToolChipStrip(
                    items = listOf(
                        Triple("Text & Fonts", Icons.Filled.TextFields, state.activeTab == EditorTab.TEXT),
                        Triple("Auto-Captions", Icons.Filled.Subtitles, state.activeTab == EditorTab.CAPTIONS),
                        Triple("Lyrics Studio", Icons.Filled.Lyrics, state.activeTab == EditorTab.LYRICS_VIDEO),
                    ),
                    accent = group.accent,
                    onClick = { idx ->
                        viewModel.selectTab(
                            when (idx) {
                                0 -> EditorTab.TEXT
                                1 -> EditorTab.CAPTIONS
                                else -> EditorTab.LYRICS_VIDEO
                            },
                        )
                    },
                )
            }
            MainNavGroup.VISUALS -> {
                SubToolChipStrip(
                    items = listOf(
                        Triple("Effects", Icons.Filled.AutoAwesome, visualSubMode == VisualSubMode.EFFECTS),
                        Triple("Pro Color", Icons.Filled.Palette, visualSubMode == VisualSubMode.PRO_COLOR),
                        Triple("Stickers", Icons.Filled.EmojiEmotions, visualSubMode == VisualSubMode.STICKERS),
                        Triple("Collage", Icons.Filled.GridView, visualSubMode == VisualSubMode.COLLAGE),
                    ),
                    accent = group.accent,
                    onClick = { idx ->
                        val next = when (idx) {
                            0 -> VisualSubMode.EFFECTS
                            1 -> VisualSubMode.PRO_COLOR
                            2 -> VisualSubMode.STICKERS
                            else -> VisualSubMode.COLLAGE
                        }
                        onSelectVisualSubMode(next)
                    },
                )
            }
            MainNavGroup.MORE -> {
                MoreToolsSubPanel(
                    state = state,
                    draftCount = draftCount,
                    onSelectAspectRatio = viewModel::setAspectRatio,
                    onSaveCoverFrame = viewModel::saveCurrentFrameAsCover,
                    onOpenSaveTemplate = onOpenSaveTemplate,
                    onToggleWatermark = viewModel::setIncludeExportWatermark,
                    onOpenDrafts = onOpenDrafts,
                    onOpenSettings = onOpenSettings,
                )
                return@Column
            }
            else -> Unit
        }

        EditorToolPanelPane(
            state = state,
            viewModel = viewModel,
            onPickVisualMedia = onPickVisualMedia,
            onPickSlotMedia = onPickSlotMedia,
            onPickAudio = onPickAudio,
            onUploadCustomSticker = onUploadCustomSticker,
            onOpenTextDialog = onOpenTextDialog,
            onPickVoiceOver = onPickVoiceOver,
            onImportLyricsFile = onImportLyricsFile,
            onPickLyricBgPhoto = onPickLyricBgPhoto,
            onImportCubeLut = onImportCubeLut,
            isHoldComparing = isHoldComparing,
            onHoldCompareChange = onHoldCompareChange,
            initialProColorMode = group == MainNavGroup.VISUALS && visualSubMode == VisualSubMode.PRO_COLOR,
        )
    }
}

@Composable
private fun EditorToolPanelPane(
    state: com.example.model.EditorUiState,
    viewModel: EditorViewModel,
    onPickVisualMedia: () -> Unit,
    onPickSlotMedia: (Int) -> Unit,
    onPickAudio: () -> Unit,
    onUploadCustomSticker: () -> Unit,
    onOpenTextDialog: (OverlayItem.TextOverlay?) -> Unit,
    onPickVoiceOver: () -> Unit,
    onImportLyricsFile: () -> Unit,
    onPickLyricBgPhoto: () -> Unit,
    onImportCubeLut: () -> Unit,
    isHoldComparing: Boolean = false,
    onHoldCompareChange: (Boolean) -> Unit = {},
    initialProColorMode: Boolean = false,
    modifier: Modifier = Modifier,
) {
    ActiveToolPanel(
        state = state,
        onPickVisualMedia = onPickVisualMedia,
        onAddSample = viewModel::addSampleMedia,
        onSelectAspectRatio = viewModel::setAspectRatio,
        onRotate90 = viewModel::rotateActive90,
        onFlipH = viewModel::flipActiveHorizontal,
        onFlipV = viewModel::flipActiveVertical,
        onResetCrop = viewModel::resetActiveCrop,
        onSelectCollageLayout = viewModel::setCollageLayout,
        onSelectCollageSlot = viewModel::selectCollageSlot,
        onPickSlotMedia = onPickSlotMedia,
        onAssignSampleToSlot = viewModel::assignSampleToCollageSlot,
        onCollageBorderThickness = viewModel::setCollageBorderThickness,
        onCollageCornerRadius = viewModel::setCollageCornerRadius,
        onCollageBorderColor = viewModel::setCollageBorderColor,
        onSelectFilter = viewModel::setFilterPreset,
        onFilterIntensity = viewModel::setFilterIntensity,
        onUpdateEffects = viewModel::updateEffects,
        onToggleAnimatedEffect = viewModel::toggleEffectAnimated,
        onResetEffects = viewModel::resetEffects,
        onUpdateLift = viewModel::updateLiftWheel,
        onUpdateGamma = viewModel::updateGammaWheel,
        onUpdateGain = viewModel::updateGainWheel,
        onResetWheels = viewModel::resetColorWheels,
        onSelectLut = viewModel::selectLutPreset,
        onLutIntensityChange = viewModel::setLutIntensity,
        onImportCubeLut = onImportCubeLut,
        onDeleteCustomLut = viewModel::deleteCustomLut,
        onToggleColorCompare = viewModel::toggleColorCompare,
        onPickAudio = onPickAudio,
        onRemoveAudio = viewModel::removeAudioTrack,
        onOriginalVolume = viewModel::setOriginalVolume,
        onMusicVolume = viewModel::setMusicVolume,
        onToggleFadeIn = viewModel::toggleFadeIn,
        onToggleFadeOut = viewModel::toggleFadeOut,
        onTrimAudio = viewModel::trimAudio,
        onSyncAudio = viewModel::syncAudioToVideoLength,
        onSelectStickerCategory = viewModel::selectStickerCategory,
        onAddSticker = viewModel::addSticker,
        onUploadCustomSticker = onUploadCustomSticker,
        onOpenTextDialog = onOpenTextDialog,
        onMutateText = viewModel::mutateSelectedText,
        onScaleOverlay = viewModel::scaleSelectedOverlay,
        onRotateOverlay = viewModel::rotateSelectedOverlay,
        onTrimOverlay = viewModel::trimOverlay,
        onSelectSpeedPreset = viewModel::setClipSpeedPreset,
        onFlatSpeedChange = viewModel::setClipFlatSpeed,
        onKeyframeEasingChange = viewModel::setKeyframeEasing,
        onOpacityChange = viewModel::updateSelectedOpacity,
        onSelectMaskShape = viewModel::setMaskShape,
        onUpdateMask = viewModel::updateActiveMask,
        onAutoBeats = viewModel::detectMusicBeats,
        onSelectCaptionLanguage = viewModel::setCaptionLanguage,
        onGenerateCaptions = viewModel::generateKineticCaptions,
        onSelectCaptionStyle = viewModel::setCaptionStyle,
        onSelectCaptionFont = viewModel::setCaptionFont,
        onCaptionFontSize = viewModel::setCaptionFontSize,
        onCaptionYNorm = viewModel::setCaptionYNorm,
        onCaptionHighlightColor = viewModel::setCaptionHighlightColor,
        onToggleCaptionExport = viewModel::toggleCaptionsInExport,
        onUpdateCaptionWord = viewModel::updateCaptionWord,
        onDeleteCaptionWord = viewModel::deleteCaptionWord,
        onClearCaptions = viewModel::clearCaptions,
        onSeekToMs = viewModel::seekTo,
        onPickVoiceOver = onPickVoiceOver,
        onRemoveVoiceOver = viewModel::removeVoiceOver,
        onVoiceOverVolume = viewModel::setVoiceOverVolume,
        onToggleAutoDuck = viewModel::toggleAutoDuckMusic,
        onDuckLevel = viewModel::setDuckLevel,
        onToggleVideoDenoise = viewModel::toggleVideoDenoise,
        onToggleVoiceOverDenoise = viewModel::toggleVoiceOverDenoise,
        onSelectVoiceTexture = viewModel::setVoiceTexture,
        onQuickVlogMontage = viewModel::applyQuickVlogMontage,
        onAddDateStamp = viewModel::addVlogDateStamp,
        onAddLocationTag = viewModel::addLocationPinTag,
        onAddChapterCard = viewModel::addChapterCard,
        onAddSubscribeBadge = viewModel::addSubscribeEndBadge,
        onSaveChannelHandle = viewModel::saveChannelHandle,
        onDropWatermark = viewModel::dropChannelWatermark,
        onTriggerSfx = viewModel::triggerAndAddSfx,
        onClearSfx = viewModel::clearSfxPlacements,
        onSelectLyricsLanguage = viewModel::setLyricsLanguage,
        onAutoDecodeLyrics = viewModel::autoDecodeLyrics,
        onImportLyricsFile = onImportLyricsFile,
        onPasteRawLyrics = { raw -> viewModel.importRawLyrics(raw) },
        onStartTapSync = viewModel::startTapSync,
        onTapSyncLine = viewModel::tapSyncCurrentLine,
        onStopTapSync = viewModel::stopTapSync,
        onUpdateLyricLineText = viewModel::updateLyricLineText,
        onSplitLyricLine = viewModel::splitLyricLine,
        onDeleteLyricLine = viewModel::deleteLyricLine,
        onClearLyrics = viewModel::clearLyrics,
        onSelectLyricStyle = viewModel::setLyricStyle,
        onSelectLyricFont = viewModel::setLyricFont,
        onLyricTextColor = viewModel::setLyricTextColor,
        onLyricHighlightColor = viewModel::setLyricHighlightColor,
        onToggleLyricOutline = viewModel::toggleLyricOutline,
        onToggleLyricShadow = viewModel::toggleLyricShadow,
        onLyricFontSize = viewModel::setLyricFontSize,
        onLyricYNorm = viewModel::setLyricYNorm,
        onSelectVisualizer = viewModel::setVisualizerStyle,
        onSelectLyricBgMode = viewModel::setLyricBgMode,
        onSelectLyricGradient = viewModel::setLyricGradient,
        onPickLyricBgPhoto = onPickLyricBgPhoto,
        onLyricBgBlur = viewModel::setLyricBgBlur,
        onLyricBgDimmer = viewModel::setLyricBgDimmer,
        onToggleLyricExport = viewModel::toggleLyricExport,
        isHoldComparing = isHoldComparing,
        onHoldCompareChange = onHoldCompareChange,
        initialProColorMode = initialProColorMode,
        modifier = modifier,
    )
}
