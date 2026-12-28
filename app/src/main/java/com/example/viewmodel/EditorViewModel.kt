package com.example.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ai.GeminiCaptionService
import com.example.ai.GeminiLyricsService
import com.example.audio.AudioAnalyzer
import com.example.audio.AudioPreviewEngine
import com.example.audio.VlogSfxSynthesizer
import com.example.data.MediaRepository
import com.example.data.SampleMediaItem
import com.example.data.StickerAsset
import com.example.data.StudioCatalog
import com.example.data.db.CutFlowDatabase
import com.example.data.db.DraftRepository
import com.example.data.db.ProjectDraftEntity
import com.example.export.VideoExporter
import com.example.model.AspectRatioPreset
import com.example.model.AudioAnalysisState
import com.example.model.AudioTrack
import com.example.model.VoiceOverTrack
import com.example.model.VoiceTexturePreset
import com.example.model.isSpeechActiveAt
import com.example.model.CaptionLanguageOption
import com.example.model.CaptionStylePreset
import com.example.model.CaptionUiState
import com.example.model.ClipSource
import com.example.model.CollageLayout
import com.example.model.CropSettings
import com.example.model.EditorFontOption
import com.example.model.EditorSnapshot
import com.example.model.EditorTab
import com.example.model.EditorUiState
import com.example.model.EffectAdjustments
import com.example.model.ExportState
import com.example.model.FilterPreset
import com.example.model.KeyframeEasing
import com.example.model.KeyframePoint
import com.example.model.MaskSettings
import com.example.model.MaskShape
import com.example.model.MediaKind
import com.example.model.OverlayItem
import com.example.model.ResolvedTransform
import com.example.model.SelectedElement
import com.example.model.SilentRegion
import com.example.model.SilentSource
import com.example.model.SpeedCurvePreset
import com.example.model.SpeedSettings
import com.example.model.StickerCategory
import com.example.model.TextStylePreset
import com.example.model.OverlayTextAlign
import com.example.model.PlatformExportPreset
import com.example.model.SfxPlacement
import com.example.model.TextEntranceAnimation
import com.example.model.VideoClip
import com.example.model.LyricAnimationStyle
import com.example.model.LyricLine
import com.example.model.LyricsBackgroundMode
import com.example.model.LyricsDecodeUiState
import com.example.model.LyricsGradientPreset
import com.example.model.LyricsImportParser
import com.example.model.LyricsLanguageOption
import com.example.model.LyricsVideoSettings
import com.example.model.VisualizerStyle
import com.example.model.VlogKitDefaults
import com.example.model.VlogSfxType
import com.example.model.interpolateKeyframes
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import android.util.Log
import com.example.data.CubeLutStore
import com.example.data.cloud.CloudDraft
import com.example.data.cloud.CloudDraftRepository
import com.example.data.cloud.friendlyCloudErrorMessage
import com.example.model.BrandStyleTemplate
import com.example.model.ColorGradingState
import com.example.model.ColorWheelValue
import com.example.model.CubeLut3D
import com.example.model.HomeTemplateCatalog
import com.example.model.QuickStartWorkflow
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class EditorViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = MediaRepository(application.applicationContext)
    private val audioEngine = AudioPreviewEngine(application.applicationContext)
    private val audioAnalyzer = AudioAnalyzer(application.applicationContext)
    private val captionService = GeminiCaptionService(application.applicationContext)
    private val lyricsService = GeminiLyricsService(application.applicationContext)
    private val exporter = VideoExporter(application.applicationContext)
    private val draftRepository = DraftRepository(
        CutFlowDatabase.getInstance(application.applicationContext).projectDraftDao(),
    )
    private val cloudRepository = CloudDraftRepository(application.applicationContext)
    private val lutStore = CubeLutStore(application.applicationContext)

    val drafts: StateFlow<List<ProjectDraftEntity>> = draftRepository.allDrafts
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    private val _cloudDrafts = MutableStateFlow<List<CloudDraft>>(emptyList())
    val cloudDrafts: StateFlow<List<CloudDraft>> = _cloudDrafts.asStateFlow()

    private val _cloudLoading = MutableStateFlow(false)
    val cloudLoading: StateFlow<Boolean> = _cloudLoading.asStateFlow()

    private val _cloudError = MutableStateFlow<String?>(null)
    val cloudError: StateFlow<String?> = _cloudError.asStateFlow()

    private val _templates = MutableStateFlow(HomeTemplateCatalog.builtInTemplates())
    val templates: StateFlow<List<BrandStyleTemplate>> = _templates.asStateFlow()

    private val undoStack = ArrayDeque<EditorSnapshot>()
    private val redoStack = ArrayDeque<EditorSnapshot>()
    private val maxHistory = 30

    private var playbackJob: Job? = null
    private var exportJob: Job? = null
    private var dirtyForAutoSave: Boolean = true

    private val _uiState = MutableStateFlow(
        EditorUiState(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            activeTab = EditorTab.MEDIA,
            clips = StudioCatalog.defaultClips(),
            collage = com.example.model.CollageSettings(
                layout = CollageLayout.NONE,
                slots = StudioCatalog.defaultCollageSlots(),
            ),
            overlays = listOf(
                OverlayItem.TextOverlay(
                    text = "MIDNIGHT REEL",
                    colorArgb = 0xFFFFFFFFL,
                    bgColorArgb = 0xCC0B0D12L,
                    stylePreset = TextStylePreset.BOLD_PILL,
                    xNorm = 0.5f,
                    yNorm = 0.78f,
                    startMs = 0L,
                    endMs = 4500L,
                ),
            ),
            selectedElement = null,
        ),
    )
    val uiState: StateFlow<EditorUiState> = _uiState.asStateFlow()

    init {
        val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val savedHandle = prefs.getString(KEY_CHANNEL_HANDLE, "").orEmpty()
        val savedTemplates = loadCustomTemplatesFromPrefs(prefs)
        _templates.value = HomeTemplateCatalog.builtInTemplates() + savedTemplates
        val firstId = _uiState.value.clips.firstOrNull()?.id
        val loadedLuts = lutStore.loadAllPresets()
        _uiState.update {
            it.copy(
                selectedElement = firstId?.let { id -> SelectedElement.Clip(id) },
                channelHandle = savedHandle,
                savedLuts = loadedLuts,
            )
        }
        // Manual Save only: no periodic background auto-save timer to stay within free Spark limits.
    }

    private fun commitChange(transform: (EditorUiState) -> EditorUiState) {
        val current = _uiState.value
        undoStack.addLast(current.toSnapshot())
        if (undoStack.size > maxHistory) undoStack.removeFirst()
        redoStack.clear()
        dirtyForAutoSave = true
        _uiState.value = transform(current).let { updated ->
            updated.copy(
                canUndo = undoStack.isNotEmpty(),
                canRedo = false,
                playheadMs = updated.playheadMs.coerceIn(0L, updated.totalDurationMs),
            )
        }
        syncAudio()
    }

    private fun updateTransient(transform: (EditorUiState) -> EditorUiState) {
        dirtyForAutoSave = true
        _uiState.update { current ->
            val updated = transform(current)
            updated.copy(playheadMs = updated.playheadMs.coerceIn(0L, updated.totalDurationMs))
        }
        syncAudio()
    }

    private fun syncAudio() {
        val s = _uiState.value
        val hasVideoSpeech = s.clips.any { it.kind == MediaKind.VIDEO }
        val speechActive = isSpeechActiveAt(
            playheadMs = s.playheadMs,
            voiceOver = s.voiceOverTrack,
            hasVideoSpeechClip = hasVideoSpeech,
            totalDurationMs = s.totalDurationMs,
        )
        val duckingNow = audioEngine.sync(
            track = s.audioTrack,
            voiceOver = s.voiceOverTrack,
            polish = s.audioPolish,
            isSpeechActive = speechActive && s.isPlaying,
            playheadMs = s.playheadMs,
            isPlaying = s.isPlaying,
            isMuted = s.isMuted,
        )
        if (s.isDuckingActive != duckingNow) {
            _uiState.update { it.copy(isDuckingActive = duckingNow) }
        }
    }

    fun undo() {
        if (undoStack.isEmpty()) return
        val current = _uiState.value
        redoStack.addLast(current.toSnapshot())
        val prev = undoStack.removeLast()
        _uiState.value = applySnapshot(current, prev)
        syncAudio()
    }

    fun redo() {
        if (redoStack.isEmpty()) return
        val current = _uiState.value
        undoStack.addLast(current.toSnapshot())
        val next = redoStack.removeLast()
        _uiState.value = applySnapshot(current, next)
        syncAudio()
    }

    private fun applySnapshot(current: EditorUiState, snap: EditorSnapshot): EditorUiState {
        return current.copy(
            aspectRatio = snap.aspectRatio,
            clips = snap.clips,
            collage = snap.collage,
            audioTrack = snap.audioTrack,
            voiceOverTrack = snap.voiceOverTrack,
            audioPolish = snap.audioPolish,
            originalVolume = snap.originalVolume,
            filterPreset = snap.filterPreset,
            filterIntensity = snap.filterIntensity,
            effects = snap.effects,
            colorGrading = snap.colorGrading,
            overlays = snap.overlays,
            beatMarkersMs = snap.beatMarkersMs,
            silentRegions = snap.silentRegions,
            captions = snap.captions,
            lyricsVideo = snap.lyricsVideo,
            canUndo = undoStack.isNotEmpty(),
            canRedo = redoStack.isNotEmpty(),
        ).let { s ->
            s.copy(playheadMs = s.playheadMs.coerceIn(0L, s.totalDurationMs))
        }
    }

    // Navigation & selection
    fun selectTab(tab: EditorTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun setAspectRatio(preset: AspectRatioPreset) {
        if (_uiState.value.aspectRatio == preset) return
        commitChange { it.copy(aspectRatio = preset) }
        showToast("Canvas set to ${preset.label} (${preset.subtitle})")
    }

    fun selectElement(element: SelectedElement?) {
        _uiState.update {
            when (element) {
                is SelectedElement.Slot -> it.copy(
                    selectedElement = element,
                    activeCollageSlot = element.slotIndex,
                )
                else -> it.copy(selectedElement = element)
            }
        }
    }

    fun toggleMute() {
        _uiState.update { it.copy(isMuted = !it.isMuted) }
        syncAudio()
    }

    fun setTimelineZoom(zoom: Float) {
        _uiState.update { it.copy(timelineZoom = zoom.coerceIn(0.6f, 2.4f)) }
    }

    fun dismissToast() {
        _uiState.update { it.copy(toastMessage = null) }
    }

    private fun showToast(message: String) {
        _uiState.update { it.copy(toastMessage = message) }
    }

    // Playback
    fun togglePlayPause() {
        if (_uiState.value.isPlaying) {
            pause()
        } else {
            play()
        }
    }

    fun play() {
        if (_uiState.value.isPlaying) return
        if (_uiState.value.playheadMs >= _uiState.value.totalDurationMs - 40L) {
            _uiState.update { it.copy(playheadMs = 0L) }
        }
        _uiState.update { it.copy(isPlaying = true) }
        playbackJob?.cancel()
        playbackJob = viewModelScope.launch {
            var lastNanos = System.nanoTime()
            while (_uiState.value.isPlaying) {
                delay(33L)
                val now = System.nanoTime()
                val deltaMs = ((now - lastNanos) / 1_000_000L).coerceIn(1L, 120L)
                lastNanos = now
                val current = _uiState.value
                val prevMs = current.playheadMs
                val next = current.playheadMs + deltaMs
                if (next >= current.totalDurationMs) {
                    _uiState.update { it.copy(playheadMs = 0L) }
                } else {
                    _uiState.update { it.copy(playheadMs = next) }
                    if (!current.isMuted && current.sfxPlacements.isNotEmpty()) {
                        current.sfxPlacements.forEach { sfx ->
                            if (sfx.startMs in (prevMs + 1L)..next) {
                                VlogSfxSynthesizer.playPreview(sfx.type)
                            }
                        }
                    }
                }
                syncAudio()
            }
        }
    }

    fun pause() {
        playbackJob?.cancel()
        playbackJob = null
        _uiState.update { it.copy(isPlaying = false) }
        syncAudio()
    }

    fun seekTo(ms: Long) {
        updateTransient { state ->
            val target = if (!state.isPlaying) state.snapMsToBeat(ms) else ms
            state.copy(playheadMs = target.coerceIn(0L, state.totalDurationMs))
        }
    }

    // Media operations
    fun importVisualMedia(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = uris.map { repository.importVisualMedia(it) }
            commitChange { state ->
                val updated = state.clips + imported
                state.copy(
                    clips = updated,
                    collage = if (state.collage.isActive) {
                        state.collage.copy(layout = CollageLayout.NONE)
                    } else {
                        state.collage
                    },
                    selectedElement = SelectedElement.Clip(imported.first().id),
                )
            }
            showToast("Added ${imported.size} clip${if (imported.size > 1) "s" else ""}")
        }
    }

    fun addSampleMedia(item: SampleMediaItem) {
        val newClip = VideoClip(
            title = item.title,
            source = ClipSource.SampleDrawable(item.resId, item.title),
            kind = MediaKind.PHOTO,
            sourceDurationMs = item.defaultDurationMs,
            thumbnailResId = item.resId,
        )
        commitChange { state ->
            state.copy(
                clips = state.clips + newClip,
                selectedElement = SelectedElement.Clip(newClip.id),
            )
        }
        showToast("Added ${item.title}")
    }

    fun splitAtPlayhead() {
        val state = _uiState.value
        if (state.collage.isActive) {
            showToast("Exit Collage mode to split individual clips")
            return
        }
        val idx = state.activeClipIndex
        if (idx !in state.clips.indices) return
        val clip = state.clips[idx]
        val localMs = state.playheadMs - state.activeClipStartMs
        if (localMs < 350L || clip.durationMs - localMs < 350L) {
            showToast("Move playhead away from clip edges to split")
            return
        }
        val splitPoint = clip.trimStartMs + localMs
        val firstHalf = clip.copy(
            trimEndMs = splitPoint,
        )
        val secondHalf = clip.copy(
            id = UUID.randomUUID().toString(),
            trimStartMs = splitPoint,
        )
        commitChange { s ->
            val mutable = s.clips.toMutableList()
            mutable.removeAt(idx)
            mutable.add(idx, firstHalf)
            mutable.add(idx + 1, secondHalf)
            s.copy(
                clips = mutable,
                selectedElement = SelectedElement.Clip(secondHalf.id),
            )
        }
        showToast("Split clip into 2 parts")
    }

    fun deleteSelected() {
        val state = _uiState.value
        when (val sel = state.selectedElement) {
            is SelectedElement.Clip -> {
                if (state.clips.size <= 1) {
                    showToast("Keep at least 1 clip on the timeline")
                    return
                }
                commitChange { s ->
                    val nextClips = s.clips.filterNot { it.id == sel.clipId }
                    s.copy(
                        clips = nextClips,
                        selectedElement = nextClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
                    )
                }
                showToast("Clip removed")
            }
            is SelectedElement.Audio -> removeAudioTrack()
            is SelectedElement.Overlay -> {
                commitChange { s ->
                    s.copy(
                        overlays = s.overlays.filterNot { it.id == sel.overlayId },
                        selectedElement = null,
                    )
                }
                showToast("Overlay removed")
            }
            is SelectedElement.Slot -> {
                commitChange { s ->
                    val nextSlots = s.collage.slots.map { slot ->
                        if (slot.index == sel.slotIndex) slot.copy(source = null) else slot
                    }
                    s.copy(collage = s.collage.copy(slots = nextSlots))
                }
            }
            null -> {
                val active = state.activeClip
                if (active != null && state.clips.size > 1) {
                    commitChange { s ->
                        val nextClips = s.clips.filterNot { it.id == active.id }
                        s.copy(
                            clips = nextClips,
                            selectedElement = nextClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
                        )
                    }
                }
            }
        }
    }

    fun trimClip(clipId: String, newStartMs: Long, newEndMs: Long, commit: Boolean) {
        val updater: (EditorUiState) -> EditorUiState = { s ->
            var acc = 0L
            s.copy(
                clips = s.clips.map { clip ->
                    val clipTimelineStart = acc
                    acc += clip.durationMs
                    if (clip.id == clipId) {
                        val snappedStartRel = s.snapMsToBeat(clipTimelineStart + (newStartMs - clip.trimStartMs)) - clipTimelineStart
                        val snappedEndRel = s.snapMsToBeat(clipTimelineStart + (newEndMs - clip.trimStartMs)) - clipTimelineStart
                        val adjStart = if (newStartMs != clip.trimStartMs) clip.trimStartMs + snappedStartRel else newStartMs
                        val adjEnd = if (newEndMs != clip.trimEndMs) clip.trimStartMs + snappedEndRel else newEndMs
                        val safeStart = adjStart.coerceIn(0L, clip.sourceDurationMs - 400L)
                        val safeEnd = adjEnd.coerceIn(safeStart + 400L, clip.sourceDurationMs)
                        clip.copy(trimStartMs = safeStart, trimEndMs = safeEnd)
                    } else clip
                },
            )
        }
        if (commit) commitChange(updater) else updateTransient(updater)
    }

    // Crop, Rotate, Flip
    fun updateCrop(crop: CropSettings, commit: Boolean) {
        val normalized = crop.normalized()
        val updater: (EditorUiState) -> EditorUiState = { s ->
            if (s.collage.isActive) {
                val slotIdx = s.activeCollageSlot
                s.copy(
                    collage = s.collage.copy(
                        slots = s.collage.slots.map { slot ->
                            if (slot.index == slotIdx) slot.copy(crop = normalized) else slot
                        },
                    ),
                )
            } else {
                val targetId = s.selectedClip?.id ?: s.activeClip?.id
                s.copy(
                    clips = s.clips.map { clip ->
                        if (clip.id == targetId) clip.copy(crop = normalized) else clip
                    },
                )
            }
        }
        if (commit) commitChange(updater) else updateTransient(updater)
    }

    fun rotateActive90() {
        val current = _uiState.value.activeCropTarget
        updateCrop(current.copy(rotationDeg = (current.rotationDeg + 90) % 360), commit = true)
    }

    fun flipActiveHorizontal() {
        val current = _uiState.value.activeCropTarget
        updateCrop(current.copy(flipH = !current.flipH), commit = true)
    }

    fun flipActiveVertical() {
        val current = _uiState.value.activeCropTarget
        updateCrop(current.copy(flipV = !current.flipV), commit = true)
    }

    fun resetActiveCrop() {
        updateCrop(CropSettings(), commit = true)
    }

    // Collage mode
    fun setCollageLayout(layout: CollageLayout) {
        commitChange { s ->
            s.copy(
                collage = s.collage.copy(layout = layout),
                activeCollageSlot = s.activeCollageSlot.coerceIn(0, (layout.slotCount - 1).coerceAtLeast(0)),
                playheadMs = 0L,
            )
        }
    }

    fun selectCollageSlot(slotIndex: Int) {
        _uiState.update {
            it.copy(
                activeCollageSlot = slotIndex,
                selectedElement = SelectedElement.Slot(slotIndex),
            )
        }
    }

    fun assignMediaToCollageSlot(uri: Uri, slotIndex: Int) {
        viewModelScope.launch {
            val slot = repository.inspectCollageSlot(uri, slotIndex)
            commitChange { s ->
                val updatedSlots = s.collage.slots.map {
                    if (it.index == slotIndex) slot else it
                }
                s.copy(
                    collage = s.collage.copy(slots = updatedSlots),
                    activeCollageSlot = slotIndex,
                )
            }
            showToast("Updated Slot ${slotIndex + 1}")
        }
    }

    fun assignSampleToCollageSlot(item: SampleMediaItem, slotIndex: Int) {
        commitChange { s ->
            val updatedSlots = s.collage.slots.map {
                if (it.index == slotIndex) {
                    it.copy(
                        source = ClipSource.SampleDrawable(item.resId, item.title),
                        kind = MediaKind.PHOTO,
                        videoDurationMs = item.defaultDurationMs,
                    )
                } else it
            }
            s.copy(collage = s.collage.copy(slots = updatedSlots))
        }
    }

    fun setCollageBorderThickness(dp: Float) {
        updateTransient { s ->
            s.copy(collage = s.collage.copy(borderThicknessDp = dp.coerceIn(0f, 18f)))
        }
    }

    fun setCollageCornerRadius(dp: Float) {
        updateTransient { s ->
            s.copy(collage = s.collage.copy(cornerRadiusDp = dp.coerceIn(0f, 36f)))
        }
    }

    fun setCollageBorderColor(argb: Long) {
        commitChange { s ->
            s.copy(collage = s.collage.copy(borderColorArgb = argb))
        }
    }

    // Effects
    fun setFilterPreset(preset: FilterPreset) {
        commitChange { it.copy(filterPreset = preset) }
    }

    fun setFilterIntensity(intensity: Float) {
        updateTransient { it.copy(filterIntensity = intensity.coerceIn(0f, 1f)) }
    }

    fun updateEffects(transform: (EffectAdjustments) -> EffectAdjustments) {
        updateTransient { it.copy(effects = transform(it.effects)) }
    }

    fun toggleEffectAnimated(transform: (EffectAdjustments) -> EffectAdjustments) {
        commitChange { it.copy(effects = transform(it.effects)) }
    }

    fun resetEffects() {
        commitChange {
            it.copy(
                filterPreset = FilterPreset.NONE,
                filterIntensity = 1f,
                effects = EffectAdjustments(),
                colorGrading = ColorGradingState(),
            )
        }
        showToast("Effects & color grading reset")
    }

    // Pro Color Grading (Lift / Gamma / Gain + .cube 3D LUTs + Before/After Compare)
    fun getActiveCubeLut(): CubeLut3D? = lutStore.getLutById(_uiState.value.colorGrading.activeLutId)

    fun updateLiftWheel(value: ColorWheelValue, commit: Boolean) {
        if (commit) {
            commitChange { it.copy(colorGrading = it.colorGrading.copy(lift = value)) }
        } else {
            updateTransient { it.copy(colorGrading = it.colorGrading.copy(lift = value)) }
        }
    }

    fun updateGammaWheel(value: ColorWheelValue, commit: Boolean) {
        if (commit) {
            commitChange { it.copy(colorGrading = it.colorGrading.copy(gamma = value)) }
        } else {
            updateTransient { it.copy(colorGrading = it.colorGrading.copy(gamma = value)) }
        }
    }

    fun updateGainWheel(value: ColorWheelValue, commit: Boolean) {
        if (commit) {
            commitChange { it.copy(colorGrading = it.colorGrading.copy(gain = value)) }
        } else {
            updateTransient { it.copy(colorGrading = it.colorGrading.copy(gain = value)) }
        }
    }

    fun resetColorWheels() {
        commitChange {
            it.copy(
                colorGrading = it.colorGrading.copy(
                    lift = ColorWheelValue(),
                    gamma = ColorWheelValue(),
                    gain = ColorWheelValue(),
                ),
            )
        }
        showToast("Color wheels reset")
    }

    fun selectLutPreset(lutId: String?) {
        commitChange {
            it.copy(colorGrading = it.colorGrading.copy(activeLutId = lutId))
        }
        val label = _uiState.value.savedLuts.firstOrNull { it.id == lutId }?.name
        if (label != null) showToast("LUT: $label")
    }

    fun setLutIntensity(intensity: Float) {
        updateTransient {
            it.copy(colorGrading = it.colorGrading.copy(lutIntensity = intensity.coerceIn(0f, 1f)))
        }
    }

    fun importCubeLut(uri: Uri) {
        viewModelScope.launch {
            val result = lutStore.importCubeLut(uri)
            result.onSuccess { preset ->
                val all = lutStore.loadAllPresets()
                commitChange {
                    it.copy(
                        savedLuts = all,
                        colorGrading = it.colorGrading.copy(
                            activeLutId = preset.id,
                            lutIntensity = 0.85f,
                        ),
                    )
                }
                showToast("Imported LUT \"${preset.name}\" (${preset.size}³)")
            }.onFailure { err ->
                showToast(err.message ?: "Failed to import .cube LUT")
            }
        }
    }

    fun deleteCustomLut(lutId: String) {
        lutStore.deleteCustomLut(lutId)
        val all = lutStore.loadAllPresets()
        _uiState.update {
            it.copy(
                savedLuts = all,
                colorGrading = if (it.colorGrading.activeLutId == lutId) {
                    it.colorGrading.copy(activeLutId = null)
                } else it.colorGrading,
            )
        }
        showToast("Custom LUT removed")
    }

    fun toggleColorCompare() {
        _uiState.update {
            it.copy(
                colorGrading = it.colorGrading.copy(
                    compareEnabled = !it.colorGrading.compareEnabled,
                ),
            )
        }
    }

    fun setColorCompareSplit(splitX: Float) {
        _uiState.update {
            it.copy(
                colorGrading = it.colorGrading.copy(
                    compareSplitX = splitX.coerceIn(0.08f, 0.92f),
                ),
            )
        }
    }

    // Music & Audio
    fun importAudio(uri: Uri) {
        viewModelScope.launch {
            val baseTrack = repository.importAudioTrack(uri)
            val realPeaks = audioAnalyzer.extractWaveformPeaks(uri, targetBars = 72)
            val track = if (realPeaks != null) baseTrack.copy(waveformPeaks = realPeaks) else baseTrack
            commitChange { s ->
                s.copy(
                    audioTrack = track,
                    beatMarkersMs = emptyList(),
                    estimatedBpm = 0,
                    silentRegions = emptyList(),
                    selectedElement = SelectedElement.Audio,
                )
            }
            showToast("Loaded ${track.title}")
        }
    }

    fun removeAudioTrack() {
        commitChange { s ->
            s.copy(
                audioTrack = null,
                beatMarkersMs = emptyList(),
                estimatedBpm = 0,
                selectedElement = if (s.selectedElement is SelectedElement.Audio) null else s.selectedElement,
            )
        }
        audioEngine.release()
        showToast("Music track removed")
    }

    fun setOriginalVolume(vol: Float) {
        updateTransient { it.copy(originalVolume = vol.coerceIn(0f, 1f)) }
    }

    fun setMusicVolume(vol: Float) {
        updateTransient { s ->
            s.copy(audioTrack = s.audioTrack?.copy(volume = vol.coerceIn(0f, 1f)))
        }
    }

    fun toggleFadeIn() {
        commitChange { s ->
            s.copy(audioTrack = s.audioTrack?.copy(fadeIn = !(s.audioTrack.fadeIn)))
        }
    }

    fun toggleFadeOut() {
        commitChange { s ->
            s.copy(audioTrack = s.audioTrack?.copy(fadeOut = !(s.audioTrack.fadeOut)))
        }
    }

    fun trimAudio(newStartMs: Long, newEndMs: Long, commit: Boolean) {
        val updater: (EditorUiState) -> EditorUiState = { s ->
            val track = s.audioTrack
            if (track == null) {
                s
            } else {
                val snappedStart = if (newStartMs != track.trimStartMs) {
                    s.snapMsToBeat(track.startOnTimelineMs + (newStartMs - track.trimStartMs)) - track.startOnTimelineMs + track.trimStartMs
                } else newStartMs
                val snappedEnd = if (newEndMs != track.trimEndMs) {
                    s.snapMsToBeat(track.startOnTimelineMs + (newEndMs - track.trimStartMs)) - track.startOnTimelineMs + track.trimStartMs
                } else newEndMs
                val safeStart = snappedStart.coerceIn(0L, (track.sourceDurationMs - 400L).coerceAtLeast(0L))
                val safeEnd = snappedEnd.coerceIn(safeStart + 400L, track.sourceDurationMs)
                s.copy(audioTrack = track.copy(trimStartMs = safeStart, trimEndMs = safeEnd))
            }
        }
        if (commit) commitChange(updater) else updateTransient(updater)
    }

    fun syncAudioToVideoLength() {
        commitChange { s ->
            val track = s.audioTrack ?: return@commitChange s
            val videoLen = s.totalDurationMs
            val newEnd = (track.trimStartMs + videoLen).coerceAtMost(track.sourceDurationMs)
            s.copy(
                audioTrack = track.copy(
                    startOnTimelineMs = 0L,
                    trimEndMs = newEnd.coerceAtLeast(track.trimStartMs + 400L),
                ),
            )
        }
        showToast("Music synced to video duration")
    }

    // Overlays (Stickers & Text)
    fun selectStickerCategory(category: StickerCategory) {
        _uiState.update { it.copy(selectedStickerCategory = category) }
    }

    fun addSticker(asset: StickerAsset) {
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 1000L).coerceAtLeast(0L))
        val end = (start + 3500L).coerceAtMost(s.totalDurationMs)
        val item = OverlayItem.StickerOverlay(
            symbol = asset.symbol,
            caption = asset.caption,
            accentArgb = asset.accentArgb,
            category = asset.category,
            isBadgeStyle = asset.isBadgeStyle,
            xNorm = 0.5f,
            yNorm = 0.36f,
            startMs = start,
            endMs = end.coerceAtLeast(start + 500L),
        )
        commitChange {
            it.copy(
                overlays = it.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
    }

    fun addCustomStickerImage(uri: Uri) {
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 1000L).coerceAtLeast(0L))
        val end = (start + 4000L).coerceAtMost(s.totalDurationMs)
        val item = OverlayItem.StickerOverlay(
            symbol = "",
            caption = "",
            customImageUri = uri.toString(),
            xNorm = 0.5f,
            yNorm = 0.42f,
            scale = 1.0f,
            startMs = start,
            endMs = end.coerceAtLeast(start + 500L),
        )
        commitChange {
            it.copy(
                overlays = it.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
        showToast("Custom sticker added")
    }

    fun addTextOverlay(
        text: String,
        colorArgb: Long,
        stylePreset: TextStylePreset,
    ) {
        val clean = text.trim().ifBlank { "Duggi Video Editor" }
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 1000L).coerceAtLeast(0L))
        val end = (start + 4000L).coerceAtMost(s.totalDurationMs)
        val item = OverlayItem.TextOverlay(
            text = clean,
            colorArgb = colorArgb,
            showBackground = stylePreset == TextStylePreset.BOLD_PILL || stylePreset == TextStylePreset.CINEMA_TAG,
            bgColorArgb = if (colorArgb == 0xFF0B0D12L) 0xE6FFFFFFL else 0xCC0B0D12L,
            stylePreset = stylePreset,
            xNorm = 0.5f,
            yNorm = 0.72f,
            startMs = start,
            endMs = end.coerceAtLeast(start + 500L),
        )
        commitChange {
            it.copy(
                overlays = it.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
    }

    fun updateSelectedText(text: String, colorArgb: Long, stylePreset: TextStylePreset) {
        val sel = _uiState.value.selectedElement as? SelectedElement.Overlay ?: return
        commitChange { s ->
            s.copy(
                overlays = s.overlays.map { item ->
                    if (item.id == sel.overlayId && item is OverlayItem.TextOverlay) {
                        item.copy(
                            text = text.trim().ifBlank { item.text },
                            colorArgb = colorArgb,
                            bgColorArgb = if (colorArgb == 0xFF0B0D12L) 0xE6FFFFFFL else 0xCC0B0D12L,
                            stylePreset = stylePreset,
                        )
                    } else item
                },
            )
        }
    }

    fun mutateSelectedText(commit: Boolean = false, transform: (OverlayItem.TextOverlay) -> OverlayItem.TextOverlay) {
        val sel = _uiState.value.selectedElement as? SelectedElement.Overlay ?: return
        val updater: (EditorUiState) -> EditorUiState = { s ->
            s.copy(
                overlays = s.overlays.map { item ->
                    if (item.id == sel.overlayId && item is OverlayItem.TextOverlay) {
                        transform(item)
                    } else item
                },
            )
        }
        if (commit) commitChange(updater) else updateTransient(updater)
    }

    fun moveOverlay(overlayId: String, xNorm: Float, yNorm: Float) {
        updateTransient { s ->
            s.copy(
                overlays = s.overlays.map { item ->
                    val cx = xNorm.coerceIn(0.06f, 0.94f)
                    val cy = yNorm.coerceIn(0.06f, 0.94f)
                    if (item.id == overlayId) {
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(xNorm = cx, yNorm = cy)
                            is OverlayItem.StickerOverlay -> item.copy(xNorm = cx, yNorm = cy)
                        }
                    } else item
                },
            )
        }
    }

    fun transformOverlay(
        overlayId: String,
        xNorm: Float? = null,
        yNorm: Float? = null,
        scale: Float? = null,
        rotationDeg: Float? = null,
    ) {
        updateTransient { s ->
            s.copy(
                overlays = s.overlays.map { item ->
                    if (item.id != overlayId) return@map item
                    val cx = (xNorm ?: item.xNorm).coerceIn(0.06f, 0.94f)
                    val cy = (yNorm ?: item.yNorm).coerceIn(0.06f, 0.94f)
                    val sc = (scale ?: item.scale).coerceIn(0.45f, 3.0f)
                    val rot = rotationDeg ?: item.rotationDeg
                    when (item) {
                        is OverlayItem.TextOverlay -> item.copy(xNorm = cx, yNorm = cy, scale = sc, rotationDeg = rot)
                        is OverlayItem.StickerOverlay -> item.copy(xNorm = cx, yNorm = cy, scale = sc, rotationDeg = rot)
                    }
                },
            )
        }
    }

    fun scaleSelectedOverlay(scale: Float) {
        val sel = _uiState.value.selectedElement as? SelectedElement.Overlay ?: return
        transformOverlay(sel.overlayId, scale = scale)
    }

    fun rotateSelectedOverlay(rotationDeg: Float) {
        val sel = _uiState.value.selectedElement as? SelectedElement.Overlay ?: return
        transformOverlay(sel.overlayId, rotationDeg = rotationDeg)
    }

    fun trimOverlay(overlayId: String, newStartMs: Long, newEndMs: Long) {
        updateTransient { s ->
            val maxDur = s.totalDurationMs
            val snappedStart = s.snapMsToBeat(newStartMs)
            val snappedEnd = s.snapMsToBeat(newEndMs)
            val safeStart = snappedStart.coerceIn(0L, (maxDur - 400L).coerceAtLeast(0L))
            val safeEnd = snappedEnd.coerceIn(safeStart + 400L, maxDur)
            s.copy(
                overlays = s.overlays.map { item ->
                    if (item.id == overlayId) {
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(startMs = safeStart, endMs = safeEnd)
                            is OverlayItem.StickerOverlay -> item.copy(startMs = safeStart, endMs = safeEnd)
                        }
                    } else item
                },
            )
        }
    }

    // --- Keyframe Animation ---
    fun toggleKeyframeAtPlayhead() {
        val s = _uiState.value
        val localMs = s.selectedLocalTimeMs
        val overlay = s.selectedOverlay
        if (overlay != null) {
            val existing = overlay.keyframes.find { kotlin.math.abs(it.timeMs - localMs) <= 180L }
            commitChange { st ->
                st.copy(
                    overlays = st.overlays.map { item ->
                        if (item.id != overlay.id) return@map item
                        val nextKfs = if (existing != null) {
                            item.keyframes.filterNot { it.id == existing.id }
                        } else {
                            val resolved = interpolateKeyframes(
                                item.keyframes,
                                localMs,
                                ResolvedTransform(item.xNorm, item.yNorm, item.scale, item.rotationDeg, item.opacity),
                            )
                            (item.keyframes + KeyframePoint(
                                timeMs = localMs,
                                xNorm = resolved.xNorm,
                                yNorm = resolved.yNorm,
                                scale = resolved.scale,
                                rotationDeg = resolved.rotationDeg,
                                opacity = resolved.opacity,
                            )).sortedBy { it.timeMs }
                        }
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(keyframes = nextKfs)
                            is OverlayItem.StickerOverlay -> item.copy(keyframes = nextKfs)
                        }
                    },
                )
            }
            showToast(if (existing != null) "Keyframe removed" else "Keyframe added")
            return
        }

        val clip = s.selectedClip ?: return
        val existing = clip.keyframes.find { kotlin.math.abs(it.timeMs - localMs) <= 180L }
        commitChange { st ->
            st.copy(
                clips = st.clips.map { c ->
                    if (c.id != clip.id) return@map c
                    val nextKfs = if (existing != null) {
                        c.keyframes.filterNot { it.id == existing.id }
                    } else {
                        val resolved = interpolateKeyframes(
                            c.keyframes,
                            localMs,
                            ResolvedTransform(0.5f, 0.5f, 1f, 0f, c.opacity),
                        )
                        (c.keyframes + KeyframePoint(
                            timeMs = localMs,
                            xNorm = resolved.xNorm,
                            yNorm = resolved.yNorm,
                            scale = resolved.scale,
                            rotationDeg = resolved.rotationDeg,
                            opacity = resolved.opacity,
                        )).sortedBy { it.timeMs }
                    }
                    c.copy(keyframes = nextKfs)
                },
            )
        }
        showToast(if (existing != null) "Keyframe removed" else "Keyframe added")
    }

    fun setKeyframeEasing(easing: KeyframeEasing) {
        val s = _uiState.value
        val localMs = s.selectedLocalTimeMs
        val overlay = s.selectedOverlay
        if (overlay != null && overlay.keyframes.isNotEmpty()) {
            commitChange { st ->
                st.copy(
                    overlays = st.overlays.map { item ->
                        if (item.id != overlay.id) return@map item
                        val target = item.keyframes.minByOrNull { kotlin.math.abs(it.timeMs - localMs) }
                        val next = item.keyframes.map { kf -> if (kf.id == target?.id) kf.copy(easing = easing) else kf }
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(keyframes = next)
                            is OverlayItem.StickerOverlay -> item.copy(keyframes = next)
                        }
                    },
                )
            }
            return
        }
        val clip = s.selectedClip ?: return
        if (clip.keyframes.isEmpty()) return
        commitChange { st ->
            st.copy(
                clips = st.clips.map { c ->
                    if (c.id != clip.id) return@map c
                    val target = c.keyframes.minByOrNull { kotlin.math.abs(it.timeMs - localMs) }
                    c.copy(keyframes = c.keyframes.map { kf -> if (kf.id == target?.id) kf.copy(easing = easing) else kf })
                },
            )
        }
    }

    fun updateSelectedOpacity(opacity: Float) {
        val op = opacity.coerceIn(0.05f, 1f)
        val s = _uiState.value
        val localMs = s.selectedLocalTimeMs
        val overlay = s.selectedOverlay
        if (overlay != null) {
            updateTransient { st ->
                st.copy(
                    overlays = st.overlays.map { item ->
                        if (item.id != overlay.id) return@map item
                        val nextKfs = item.keyframes.map { kf ->
                            if (kotlin.math.abs(kf.timeMs - localMs) <= 180L) kf.copy(opacity = op) else kf
                        }
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(opacity = op, keyframes = nextKfs)
                            is OverlayItem.StickerOverlay -> item.copy(opacity = op, keyframes = nextKfs)
                        }
                    },
                )
            }
            return
        }
        val clip = s.selectedClip ?: return
        updateTransient { st ->
            st.copy(
                clips = st.clips.map { c ->
                    if (c.id != clip.id) return@map c
                    val nextKfs = c.keyframes.map { kf ->
                        if (kotlin.math.abs(kf.timeMs - localMs) <= 180L) kf.copy(opacity = op) else kf
                    }
                    c.copy(opacity = op, keyframes = nextKfs)
                },
            )
        }
    }

    // Update nearby keyframe when user drags/scales/rotates an overlay that already has a keyframe at playhead
    fun syncOverlayKeyframeTransform(overlayId: String, xNorm: Float?, yNorm: Float?, scale: Float?, rotationDeg: Float?) {
        val s = _uiState.value
        val overlay = s.overlays.find { it.id == overlayId } ?: return
        val localMs = (s.playheadMs - overlay.startMs).coerceIn(0L, (overlay.endMs - overlay.startMs).coerceAtLeast(1L))
        updateTransient { st ->
            st.copy(
                overlays = st.overlays.map { item ->
                    if (item.id != overlayId) return@map item
                    val cx = (xNorm ?: item.xNorm).coerceIn(0.06f, 0.94f)
                    val cy = (yNorm ?: item.yNorm).coerceIn(0.06f, 0.94f)
                    val sc = (scale ?: item.scale).coerceIn(0.45f, 3.0f)
                    val rot = rotationDeg ?: item.rotationDeg
                    val nextKfs = if (item.keyframes.any { kotlin.math.abs(it.timeMs - localMs) <= 180L }) {
                        item.keyframes.map { kf ->
                            if (kotlin.math.abs(kf.timeMs - localMs) <= 180L) {
                                kf.copy(xNorm = cx, yNorm = cy, scale = sc, rotationDeg = rot)
                            } else kf
                        }
                    } else item.keyframes
                    when (item) {
                        is OverlayItem.TextOverlay -> item.copy(xNorm = cx, yNorm = cy, scale = sc, rotationDeg = rot, keyframes = nextKfs)
                        is OverlayItem.StickerOverlay -> item.copy(xNorm = cx, yNorm = cy, scale = sc, rotationDeg = rot, keyframes = nextKfs)
                    }
                },
            )
        }
    }

    // --- Speed Ramping (Velocity Curves) ---
    fun setClipSpeedPreset(preset: SpeedCurvePreset) {
        val targetId = _uiState.value.selectedClip?.id ?: _uiState.value.activeClip?.id ?: return
        commitChange { st ->
            st.copy(
                clips = st.clips.map { clip ->
                    if (clip.id == targetId) {
                        clip.copy(speed = clip.speed.copy(preset = preset))
                    } else clip
                },
            )
        }
        showToast("Speed curve: ${preset.label}")
    }

    fun setClipFlatSpeed(speed: Float) {
        val targetId = _uiState.value.selectedClip?.id ?: _uiState.value.activeClip?.id ?: return
        val clamped = speed.coerceIn(0.25f, 4.0f)
        updateTransient { st ->
            st.copy(
                clips = st.clips.map { clip ->
                    if (clip.id == targetId) {
                        clip.copy(speed = SpeedSettings(flatSpeed = clamped, preset = SpeedCurvePreset.NORMAL))
                    } else clip
                },
            )
        }
    }

    // --- Shape Masking ---
    fun setMaskShape(shape: MaskShape) {
        updateActiveMask(commit = true) { current ->
            if (shape == MaskShape.NONE) MaskSettings()
            else current.copy(shape = shape)
        }
    }

    fun updateActiveMask(commit: Boolean = false, transform: (MaskSettings) -> MaskSettings) {
        val s = _uiState.value
        val overlay = s.selectedOverlay
        val updater: (EditorUiState) -> EditorUiState = if (overlay != null) {
            { st ->
                st.copy(
                    overlays = st.overlays.map { item ->
                        if (item.id != overlay.id) return@map item
                        val nextMask = transform(item.mask)
                        when (item) {
                            is OverlayItem.TextOverlay -> item.copy(mask = nextMask)
                            is OverlayItem.StickerOverlay -> item.copy(mask = nextMask)
                        }
                    },
                )
            }
        } else {
            val targetId = s.selectedClip?.id ?: s.activeClip?.id
            if (targetId == null) return
            { st ->
                st.copy(
                    clips = st.clips.map { clip ->
                        if (clip.id == targetId) clip.copy(mask = transform(clip.mask)) else clip
                    },
                )
            }
        }
        if (commit) commitChange(updater) else updateTransient(updater)
    }

    // --- Smart AI Editing: Kinetic Auto-Captions (Gemini via Firebase AI Logic) ---
    fun generateKineticCaptions(scriptNotes: String) {
        val snapshot = _uiState.value
        val audioUri = snapshot.audioTrack?.uriString
        val videoClipUri = snapshot.clips.firstOrNull {
            it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri
        }?.let { (it.source as ClipSource.DeviceUri).uriString }
        val mediaUri = videoClipUri ?: audioUri
        val mediaMime = if (videoClipUri != null) "video/mp4" else "audio/mpeg"

        _uiState.update {
            it.copy(captionUiState = CaptionUiState.Loading("Analyzing speech & generating word timestamps..."))
        }
        viewModelScope.launch {
            try {
                val result = captionService.generateWordLevelCaptions(
                    mediaUriString = mediaUri,
                    mediaMimeFallback = mediaMime,
                    totalDurationMs = snapshot.totalDurationMs,
                    language = snapshot.captions.language,
                    scriptOrPrompt = scriptNotes,
                )
                commitChange { st ->
                    st.copy(
                        captions = st.captions.copy(
                            words = result.words,
                            enabledInExport = true,
                        ),
                        captionUiState = CaptionUiState.Success(result.words.size, result.sourceLabel),
                    )
                }
                showToast("Generated ${result.words.size} kinetic words")
            } catch (e: TimeoutCancellationException) {
                Log.e("EditorViewModel", "Caption generation timed out", e)
                _uiState.update {
                    it.copy(captionUiState = CaptionUiState.Error("Caption generation timed out. Please retry."))
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EditorViewModel", "Caption generation failed", e)
                _uiState.update {
                    it.copy(captionUiState = CaptionUiState.Error(e.localizedMessage ?: "Failed to generate captions."))
                }
            }
        }
    }

    fun setCaptionStyle(style: CaptionStylePreset) {
        commitChange { st ->
            val nextHighlight = when (style) {
                CaptionStylePreset.BOLD_VIRAL_POP -> 0xFFFFD60AL
                CaptionStylePreset.KARAOKE_HIGHLIGHT -> 0xFF00E5FFL
                CaptionStylePreset.MINIMAL_CLEAN -> 0xFF2CE59BL
                CaptionStylePreset.NEON_GLOW -> 0xFFFF4D6DL
            }
            st.copy(captions = st.captions.copy(style = style, highlightColorArgb = nextHighlight))
        }
    }

    fun setCaptionFont(font: EditorFontOption) {
        commitChange { st -> st.copy(captions = st.captions.copy(font = font)) }
    }

    fun setCaptionLanguage(language: CaptionLanguageOption) {
        _uiState.update { st -> st.copy(captions = st.captions.copy(language = language)) }
    }

    fun setCaptionFontSize(sizeSp: Float) {
        updateTransient { st -> st.copy(captions = st.captions.copy(fontSizeSp = sizeSp.coerceIn(14f, 44f))) }
    }

    fun setCaptionYNorm(yNorm: Float) {
        updateTransient { st -> st.copy(captions = st.captions.copy(yNorm = yNorm.coerceIn(0.14f, 0.90f))) }
    }

    fun setCaptionHighlightColor(argb: Long) {
        commitChange { st -> st.copy(captions = st.captions.copy(highlightColorArgb = argb)) }
    }

    fun toggleCaptionsInExport() {
        commitChange { st ->
            st.copy(captions = st.captions.copy(enabledInExport = !st.captions.enabledInExport))
        }
    }

    fun updateCaptionWord(wordId: String, newText: String) {
        val cleaned = newText.trim()
        if (cleaned.isEmpty()) return
        commitChange { st ->
            st.copy(
                captions = st.captions.copy(
                    words = st.captions.words.map { w ->
                        if (w.id == wordId) w.copy(text = cleaned) else w
                    },
                ),
            )
        }
    }

    fun deleteCaptionWord(wordId: String) {
        commitChange { st ->
            st.copy(
                captions = st.captions.copy(
                    words = st.captions.words.filterNot { it.id == wordId },
                ),
            )
        }
    }

    fun clearCaptions() {
        commitChange { st ->
            st.copy(
                captions = st.captions.copy(words = emptyList()),
                captionUiState = CaptionUiState.Idle,
            )
        }
    }

    // --- Smart AI Editing: Silence / Dead Air Detection & One-Click Cut ---
    fun detectSilences() {
        val state = _uiState.value
        val videoClips = state.clips.filter { it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri }
        val audioTrack = state.audioTrack

        if (videoClips.isEmpty() && audioTrack == null) {
            _uiState.update {
                it.copy(
                    audioAnalysisState = AudioAnalysisState.Error(
                        "Import a video with speech or an audio track first to detect silences (>0.6s).",
                    ),
                )
            }
            showToast("Add a video or audio track to detect silences")
            return
        }

        _uiState.update {
            it.copy(audioAnalysisState = AudioAnalysisState.Analyzing("Scanning audio waveform for pauses >0.6s..."))
        }
        viewModelScope.launch {
            val found = mutableListOf<SilentRegion>()
            if (videoClips.isNotEmpty()) {
                var acc = 0L
                for (clip in state.clips) {
                    if (clip.kind == MediaKind.VIDEO && clip.source is ClipSource.DeviceUri) {
                        val regions = audioAnalyzer.detectSilences(
                            uri = Uri.parse(clip.source.uriString),
                            source = SilentSource.VIDEO_CLIP,
                            timelineOffsetMs = acc,
                            trimStartMs = clip.trimStartMs,
                            maxDurationMs = clip.rawTrimDurationMs,
                            amplitudeThreshold = 0.08f,
                            minSilenceMs = 600L,
                        )
                        found.addAll(regions)
                    }
                    acc += clip.durationMs
                }
            }
            if (found.isEmpty() && audioTrack != null) {
                val decoded = audioAnalyzer.detectSilences(
                    uri = Uri.parse(audioTrack.uriString),
                    source = SilentSource.MUSIC_TRACK,
                    timelineOffsetMs = audioTrack.startOnTimelineMs,
                    trimStartMs = audioTrack.trimStartMs,
                    maxDurationMs = audioTrack.durationMs,
                    amplitudeThreshold = 0.08f,
                    minSilenceMs = 600L,
                )
                if (decoded.isNotEmpty()) {
                    found.addAll(decoded)
                } else {
                    found.addAll(
                        audioAnalyzer.detectSilencesFromWaveform(
                            peaks = audioTrack.waveformPeaks,
                            startOnTimelineMs = audioTrack.startOnTimelineMs,
                            durationMs = audioTrack.durationMs,
                            source = SilentSource.MUSIC_TRACK,
                        ),
                    )
                }
            }

            _uiState.update {
                it.copy(
                    silentRegions = found.sortedBy { r -> r.startMs },
                    audioAnalysisState = if (found.isEmpty()) {
                        AudioAnalysisState.Done("No pauses longer than 0.6s found")
                    } else {
                        AudioAnalysisState.Done("Found ${found.size} silent gap${if (found.size > 1) "s" else ""}")
                    },
                )
            }
            showToast(
                if (found.isEmpty()) "No dead air (>0.6s) detected"
                else "Highlighted ${found.size} silent region${if (found.size > 1) "s" else ""}",
            )
        }
    }

    fun cutAllSilences() {
        val state = _uiState.value
        val silences = state.silentRegions.sortedBy { it.startMs }
        if (silences.isEmpty()) return

        if (state.collage.isActive) {
            showToast("Exit Collage mode to auto-cut silent gaps")
            return
        }

        // Split & drop silent intervals from video clips, closing gaps automatically
        val nextClips = mutableListOf<VideoClip>()
        var timelineCursor = 0L
        for (clip in state.clips) {
            val clipStart = timelineCursor
            val clipEnd = timelineCursor + clip.durationMs
            val overlapping = silences.filter { it.endMs > clipStart && it.startMs < clipEnd }
            if (overlapping.isEmpty()) {
                nextClips.add(clip)
            } else {
                var segStart = clipStart
                for (sil in overlapping) {
                    val cutStart = sil.startMs.coerceIn(clipStart, clipEnd)
                    val cutEnd = sil.endMs.coerceIn(cutStart, clipEnd)
                    if (cutStart - segStart >= 350L) {
                        val localFrom = ((segStart - clipStart) * clip.speed.averageSpeed()).toLong()
                        val localTo = ((cutStart - clipStart) * clip.speed.averageSpeed()).toLong()
                        nextClips.add(
                            clip.copy(
                                id = UUID.randomUUID().toString(),
                                trimStartMs = (clip.trimStartMs + localFrom).coerceAtLeast(0L),
                                trimEndMs = (clip.trimStartMs + localTo).coerceAtMost(clip.sourceDurationMs),
                            ),
                        )
                    }
                    segStart = cutEnd
                }
                if (clipEnd - segStart >= 350L) {
                    val localFrom = ((segStart - clipStart) * clip.speed.averageSpeed()).toLong()
                    nextClips.add(
                        clip.copy(
                            id = UUID.randomUUID().toString(),
                            trimStartMs = (clip.trimStartMs + localFrom).coerceAtLeast(0L),
                            trimEndMs = clip.trimEndMs,
                        ),
                    )
                }
            }
            timelineCursor = clipEnd
        }

        if (nextClips.isEmpty()) {
            showToast("Cannot cut entire video—silences span whole clip")
            return
        }

        fun shiftTimestamp(t: Long): Long {
            var removed = 0L
            for (sil in silences) {
                when {
                    sil.endMs <= t -> removed += sil.durationMs
                    sil.startMs < t -> removed += (t - sil.startMs)
                }
            }
            return (t - removed).coerceAtLeast(0L)
        }

        val removedMs = silences.sumOf { it.durationMs }
        val newTotal = nextClips.sumOf { it.durationMs }.coerceAtLeast(1000L)

        commitChange { st ->
            val shiftedOverlays = st.overlays.map { item ->
                val ns = shiftTimestamp(item.startMs).coerceIn(0L, newTotal - 200L)
                val ne = shiftTimestamp(item.endMs).coerceIn(ns + 250L, newTotal)
                when (item) {
                    is OverlayItem.TextOverlay -> item.copy(startMs = ns, endMs = ne)
                    is OverlayItem.StickerOverlay -> item.copy(startMs = ns, endMs = ne)
                }
            }
            val shiftedWords = st.captions.words.mapNotNull { w ->
                val ns = shiftTimestamp(w.startMs)
                val ne = shiftTimestamp(w.endMs)
                if (ns >= newTotal) null else w.copy(startMs = ns, endMs = ne.coerceIn(ns + 80L, newTotal))
            }
            val nextAudio = st.audioTrack?.let { audio ->
                audio.copy(
                    trimEndMs = (audio.trimStartMs + newTotal).coerceIn(audio.trimStartMs + 400L, audio.sourceDurationMs),
                )
            }
            st.copy(
                clips = nextClips,
                overlays = shiftedOverlays,
                captions = st.captions.copy(words = shiftedWords),
                audioTrack = nextAudio,
                silentRegions = emptyList(),
                audioAnalysisState = AudioAnalysisState.Done("Removed ${silences.size} gaps (${removedMs / 1000f}s)"),
                selectedElement = nextClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
            )
        }
        showToast("Cut ${silences.size} silences (${"%.1f".format(removedMs / 1000f)}s removed)")
    }

    fun clearSilences() {
        _uiState.update { it.copy(silentRegions = emptyList()) }
    }

    // --- Smart AI Editing: Music Beat Detection & Snap to Beat ---
    fun detectMusicBeats() {
        val audio = _uiState.value.audioTrack
        if (audio == null) {
            showToast("Add a music track first to detect beats")
            selectTab(EditorTab.MUSIC)
            return
        }
        _uiState.update {
            it.copy(audioAnalysisState = AudioAnalysisState.Analyzing("Detecting beat energy peaks..."))
        }
        viewModelScope.launch {
            val decoded = audioAnalyzer.detectBeats(
                uri = Uri.parse(audio.uriString),
                trimStartMs = audio.trimStartMs,
                timelineOffsetMs = audio.startOnTimelineMs,
                maxDurationMs = audio.durationMs,
            )
            val result = if (decoded != null && decoded.beatTimesMs.isNotEmpty()) {
                decoded
            } else {
                audioAnalyzer.detectBeatsFromWaveform(
                    peaks = audio.waveformPeaks,
                    startOnTimelineMs = audio.startOnTimelineMs,
                    durationMs = audio.durationMs,
                )
            }
            commitChange { st ->
                st.copy(
                    beatMarkersMs = result.beatTimesMs,
                    estimatedBpm = result.estimatedBpm,
                    snapToBeat = true,
                    audioAnalysisState = if (result.beatTimesMs.isEmpty()) {
                        AudioAnalysisState.Done("No strong beat peaks found")
                    } else {
                        AudioAnalysisState.Done("${result.beatTimesMs.size} beats • ~${result.estimatedBpm} BPM")
                    },
                )
            }
            showToast(
                if (result.beatTimesMs.isEmpty()) "No strong beat peaks detected"
                else "Added ${result.beatTimesMs.size} beats (~${result.estimatedBpm} BPM) • Snap ON",
            )
        }
    }

    fun toggleSnapToBeat() {
        _uiState.update { st ->
            val next = !st.snapToBeat
            st.copy(
                snapToBeat = next,
                toastMessage = if (next) "Snap to Beat enabled" else "Snap to Beat off",
            )
        }
    }

    // --- Pro Audio Polish: Voice Over, Auto Ducking, Denoise & Voice Texture ---
    fun importVoiceOver(uri: Uri) {
        viewModelScope.launch {
            val baseTrack = repository.importAudioTrack(uri)
            val realPeaks = audioAnalyzer.extractWaveformPeaks(uri, targetBars = 72)
            val vo = VoiceOverTrack(
                title = baseTrack.title.take(24),
                uriString = baseTrack.uriString,
                sourceDurationMs = baseTrack.sourceDurationMs,
                startOnTimelineMs = 0L,
                volume = 1.0f,
                waveformPeaks = realPeaks ?: baseTrack.waveformPeaks,
            )
            commitChange { s -> s.copy(voiceOverTrack = vo) }
            showToast("Voice Over loaded: ${vo.title}")
        }
    }

    fun removeVoiceOver() {
        commitChange { s -> s.copy(voiceOverTrack = null) }
        showToast("Voice Over removed")
    }

    fun setVoiceOverVolume(vol: Float) {
        updateTransient { s ->
            s.copy(voiceOverTrack = s.voiceOverTrack?.copy(volume = vol.coerceIn(0f, 1f)))
        }
    }

    fun toggleAutoDuckMusic() {
        commitChange { s ->
            val next = !s.audioPolish.autoDuckEnabled
            s.copy(audioPolish = s.audioPolish.copy(autoDuckEnabled = next))
        }
        val on = _uiState.value.audioPolish.autoDuckEnabled
        showToast(if (on) "Auto Duck Music ON (${(_uiState.value.audioPolish.duckLevel * 100).toInt()}%)" else "Auto Duck Music OFF")
    }

    fun setDuckLevel(level: Float) {
        updateTransient { s ->
            s.copy(audioPolish = s.audioPolish.copy(duckLevel = level.coerceIn(0.10f, 0.45f)))
        }
    }

    fun toggleVideoDenoise() {
        commitChange { s ->
            s.copy(audioPolish = s.audioPolish.copy(videoDenoiseEnabled = !s.audioPolish.videoDenoiseEnabled))
        }
        showToast(if (_uiState.value.audioPolish.videoDenoiseEnabled) "Video Denoise ON" else "Video Denoise OFF")
    }

    fun toggleVoiceOverDenoise() {
        commitChange { s ->
            s.copy(audioPolish = s.audioPolish.copy(voiceOverDenoiseEnabled = !s.audioPolish.voiceOverDenoiseEnabled))
        }
        showToast(if (_uiState.value.audioPolish.voiceOverDenoiseEnabled) "Voice Over Denoise ON" else "Voice Over Denoise OFF")
    }

    fun setVoiceTexture(preset: VoiceTexturePreset) {
        commitChange { s ->
            s.copy(audioPolish = s.audioPolish.copy(voiceTexture = preset))
        }
        showToast("Voice preset: ${preset.label}")
    }

    // --- Manual Local Save (Room SQLite) & Manual Cloud Backup (Firestore metadata only) ---
    fun saveDraftNow() {
        val snap = _uiState.value
        viewModelScope.launch {
            val saved = draftRepository.saveDraft(snap.activeDraftId, snap.activeDraftTitle, snap)
            dirtyForAutoSave = false
            _uiState.update {
                it.copy(
                    lastAutoSavedMs = saved.lastEditedMs,
                    toastMessage = "Saved locally: \"${saved.title}\" (0 cloud writes)",
                )
            }
        }
    }

    fun saveDraftToCloud() {
        val snap = _uiState.value
        if (snap.isSavingToCloud) return
        _uiState.update { it.copy(isSavingToCloud = true) }
        _cloudError.value = null
        viewModelScope.launch {
            // Also persist the full editable state locally on-device so raw media stays local.
            val localSaved = draftRepository.saveDraft(snap.activeDraftId, snap.activeDraftTitle, snap)
            dirtyForAutoSave = false
            val result = cloudRepository.saveDraftToCloud(snap.activeDraftId, snap.activeDraftTitle, snap)
            result.onSuccess {
                val now = System.currentTimeMillis()
                _uiState.update {
                    it.copy(
                        isSavingToCloud = false,
                        lastAutoSavedMs = localSaved.lastEditedMs,
                        lastCloudSavedMs = now,
                        toastMessage = "Saved metadata to cloud (media kept on device)",
                    )
                }
                refreshCloudDrafts()
            }.onFailure { err ->
                val friendly = friendlyCloudErrorMessage(err)
                _cloudError.value = friendly
                _uiState.update {
                    it.copy(
                        isSavingToCloud = false,
                        lastAutoSavedMs = localSaved.lastEditedMs,
                        toastMessage = friendly,
                    )
                }
            }
        }
    }

    fun refreshCloudDrafts() {
        _cloudLoading.value = true
        _cloudError.value = null
        viewModelScope.launch {
            cloudRepository.fetchCloudDrafts()
                .onSuccess { list ->
                    _cloudDrafts.value = list
                    _cloudLoading.value = false
                }
                .onFailure { err ->
                    _cloudError.value = friendlyCloudErrorMessage(err)
                    _cloudLoading.value = false
                }
        }
    }

    fun deleteCloudDraft(draftId: String) {
        viewModelScope.launch {
            cloudRepository.deleteCloudDraft(draftId)
                .onSuccess {
                    _cloudDrafts.update { list -> list.filterNot { it.id == draftId } }
                    showToast("Removed cloud snapshot")
                }
                .onFailure { err ->
                    val friendly = friendlyCloudErrorMessage(err)
                    _cloudError.value = friendly
                    showToast(friendly)
                }
        }
    }

    fun clearCloudStateOnSignOut() {
        _cloudDrafts.value = emptyList()
        _cloudError.value = null
        _cloudLoading.value = false
    }

    fun renameActiveDraft(newTitle: String) {
        val clean = newTitle.trim().take(36).ifBlank { "Untitled Project" }
        _uiState.update { it.copy(activeDraftTitle = clean) }
        dirtyForAutoSave = true
    }

    fun resumeDraft(draftId: String) {
        pause()
        viewModelScope.launch {
            val loaded = draftRepository.loadDraft(draftId) ?: return@launch
            val (entity, restored) = loaded
            undoStack.clear()
            redoStack.clear()
            dirtyForAutoSave = false
            _uiState.value = restored.copy(
                activeDraftId = entity.id,
                activeDraftTitle = entity.title,
                lastAutoSavedMs = entity.lastEditedMs,
                selectedElement = restored.clips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
                toastMessage = "Resumed \"${entity.title}\"",
            )
            syncAudio()
        }
    }

    fun duplicateDraft(draftId: String) {
        viewModelScope.launch {
            val copy = draftRepository.duplicateDraft(draftId)
            if (copy != null) {
                showToast("Duplicated as \"${copy.title}\"")
            }
        }
    }

    fun deleteDraft(draftId: String) {
        viewModelScope.launch {
            draftRepository.deleteDraft(draftId)
            showToast("Draft deleted")
        }
    }

    fun startNewDraft() {
        pause()
        val newId = UUID.randomUUID().toString()
        val nextTitle = "Project ${drafts.value.size + 1}"
        undoStack.clear()
        redoStack.clear()
        val defaultClips = StudioCatalog.defaultClips()
        dirtyForAutoSave = true
        _uiState.value = EditorUiState(
            aspectRatio = AspectRatioPreset.RATIO_9_16,
            activeTab = EditorTab.MEDIA,
            clips = defaultClips,
            collage = com.example.model.CollageSettings(
                layout = CollageLayout.NONE,
                slots = StudioCatalog.defaultCollageSlots(),
            ),
            activeDraftId = newId,
            activeDraftTitle = nextTitle,
            channelHandle = _uiState.value.channelHandle,
            selectedElement = defaultClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
            toastMessage = "Created \"$nextTitle\"",
        )
        syncAudio()
    }

    fun renameDraftById(draftId: String, newTitle: String) {
        val clean = newTitle.trim().take(36)
        if (clean.isEmpty()) return
        viewModelScope.launch {
            val updated = draftRepository.renameDraft(draftId, clean)
            if (updated != null && _uiState.value.activeDraftId == draftId) {
                _uiState.update { it.copy(activeDraftTitle = updated.title) }
            }
            if (updated != null) {
                showToast("Renamed to \"${updated.title}\"")
            }
        }
    }

    fun applyRatioWithDefaults(ratio: AspectRatioPreset) {
        val current = _uiState.value
        val nextTab = when (ratio) {
            AspectRatioPreset.RATIO_16_9 -> EditorTab.VLOG_KIT
            AspectRatioPreset.RATIO_1_1 -> EditorTab.COLLAGE
            else -> current.activeTab
        }
        val toast = when (ratio) {
            AspectRatioPreset.RATIO_16_9 -> "16:9 · YouTube / Daily Vlog"
            AspectRatioPreset.RATIO_9_16 -> "9:16 · Shorts / Reels / Lyrical"
            AspectRatioPreset.RATIO_4_5 -> "4:5 · Facebook / IG Feed"
            AspectRatioPreset.RATIO_1_1 -> "1:1 · Square / Collage"
        }
        commitChange { st ->
            st.copy(
                aspectRatio = ratio,
                activeTab = nextTab,
            )
        }
        showToast(toast)
    }

    fun startNewProjectWithRatio(ratio: AspectRatioPreset) {
        pause()
        val newId = UUID.randomUUID().toString()
        val nextTitle = when (ratio) {
            AspectRatioPreset.RATIO_16_9 -> "Vlog ${drafts.value.size + 1}"
            AspectRatioPreset.RATIO_9_16 -> "Reel ${drafts.value.size + 1}"
            AspectRatioPreset.RATIO_4_5 -> "Feed ${drafts.value.size + 1}"
            AspectRatioPreset.RATIO_1_1 -> "Collage ${drafts.value.size + 1}"
        }
        undoStack.clear()
        redoStack.clear()
        val defaultClips = StudioCatalog.defaultClips()
        dirtyForAutoSave = true

        val initialTab = when (ratio) {
            AspectRatioPreset.RATIO_16_9 -> EditorTab.VLOG_KIT
            AspectRatioPreset.RATIO_1_1 -> EditorTab.COLLAGE
            else -> EditorTab.MEDIA
        }
        val initialFilter = if (ratio == AspectRatioPreset.RATIO_16_9) FilterPreset.WARM else FilterPreset.NONE
        val initialCollageLayout = if (ratio == AspectRatioPreset.RATIO_1_1) CollageLayout.GRID_4 else CollageLayout.NONE
        val initialOverlays = if (ratio == AspectRatioPreset.RATIO_16_9) {
            listOf(
                OverlayItem.TextOverlay(
                    text = VlogKitDefaults.formatDateStamp(dayNumber = 1),
                    font = EditorFontOption.ROBOTO_MONO,
                    fontSizeSp = 15f,
                    colorArgb = 0xFFFFFFFFL,
                    showBackground = true,
                    bgColorArgb = 0xCC0B0D12L,
                    alignment = OverlayTextAlign.LEFT,
                    animation = TextEntranceAnimation.SLIDE,
                    stylePreset = TextStylePreset.CINEMA_TAG,
                    xNorm = 0.34f,
                    yNorm = 0.12f,
                    startMs = 0L,
                    endMs = 3800L,
                ),
            )
        } else {
            emptyList()
        }

        _uiState.value = EditorUiState(
            aspectRatio = ratio,
            activeTab = initialTab,
            clips = defaultClips,
            filterPreset = initialFilter,
            filterIntensity = if (ratio == AspectRatioPreset.RATIO_16_9) 0.6f else 1f,
            overlays = initialOverlays,
            collage = com.example.model.CollageSettings(
                layout = initialCollageLayout,
                slots = StudioCatalog.defaultCollageSlots(),
            ),
            activeDraftId = newId,
            activeDraftTitle = nextTitle,
            channelHandle = _uiState.value.channelHandle,
            includeExportWatermark = _uiState.value.includeExportWatermark,
            selectedElement = defaultClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
            toastMessage = "New ${ratio.label} (${ratio.subtitle}) ready",
        )
        syncAudio()
    }

    fun startQuickWorkflow(workflow: QuickStartWorkflow) {
        pause()
        val newId = UUID.randomUUID().toString()
        val defaultClips = StudioCatalog.defaultClips()
        undoStack.clear()
        redoStack.clear()
        dirtyForAutoSave = true

        val baseState = EditorUiState(
            aspectRatio = workflow.aspectRatio,
            activeTab = workflow.initialTab,
            clips = defaultClips,
            collage = com.example.model.CollageSettings(
                layout = if (workflow == QuickStartWorkflow.PHOTO_COLLAGE) CollageLayout.GRID_4 else CollageLayout.NONE,
                slots = StudioCatalog.defaultCollageSlots(),
            ),
            activeDraftId = newId,
            activeDraftTitle = "${workflow.title} ${drafts.value.size + 1}".take(36),
            channelHandle = _uiState.value.channelHandle,
            includeExportWatermark = _uiState.value.includeExportWatermark,
            selectedElement = defaultClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
        )

        _uiState.value = when (workflow) {
            QuickStartWorkflow.DAILY_VLOG -> {
                val dateOverlay = OverlayItem.TextOverlay(
                    text = VlogKitDefaults.formatDateStamp(dayNumber = 1),
                    font = EditorFontOption.ROBOTO_MONO,
                    fontSizeSp = 15f,
                    colorArgb = 0xFFFFFFFFL,
                    showBackground = true,
                    bgColorArgb = 0xCC0B0D12L,
                    alignment = OverlayTextAlign.LEFT,
                    animation = TextEntranceAnimation.SLIDE,
                    stylePreset = TextStylePreset.CINEMA_TAG,
                    xNorm = 0.34f,
                    yNorm = 0.12f,
                    startMs = 0L,
                    endMs = 3800L,
                )
                baseState.copy(
                    filterPreset = FilterPreset.WARM,
                    filterIntensity = 0.65f,
                    overlays = listOf(dateOverlay),
                    toastMessage = "Daily Vlog ready with date stamp",
                )
            }
            QuickStartWorkflow.LYRICAL_VIDEO -> baseState.copy(
                lyricsVideo = baseState.lyricsVideo.copy(
                    bgMode = LyricsBackgroundMode.GRADIENT,
                    gradientPreset = LyricsGradientPreset.MIDNIGHT_NEON,
                    visualizerStyle = VisualizerStyle.BAR_EQUALIZER,
                ),
                toastMessage = "Lyrical Video & Bar EQ ready",
            )
            QuickStartWorkflow.PHOTO_COLLAGE -> baseState.copy(
                toastMessage = "Collage 2×2 grid ready",
            )
            QuickStartWorkflow.REELS_SHORTS -> baseState.copy(
                toastMessage = "9:16 Reels timeline ready",
            )
        }
        syncAudio()
    }

    fun applyTemplateToNewProject(template: BrandStyleTemplate) {
        pause()
        val newId = UUID.randomUUID().toString()
        val defaultClips = StudioCatalog.defaultClips()
        undoStack.clear()
        redoStack.clear()
        dirtyForAutoSave = true
        _uiState.value = EditorUiState(
            aspectRatio = template.aspectRatio,
            activeTab = if (template.visualizerStyle != VisualizerStyle.NONE) EditorTab.LYRICS_VIDEO else EditorTab.MEDIA,
            clips = defaultClips,
            collage = com.example.model.CollageSettings(
                layout = CollageLayout.NONE,
                slots = StudioCatalog.defaultCollageSlots(),
            ),
            filterPreset = template.filterPreset,
            filterIntensity = template.filterIntensity,
            channelHandle = template.channelHandle.ifBlank { _uiState.value.channelHandle },
            includeExportWatermark = template.includeWatermark,
            lyricsVideo = LyricsVideoSettings(
                style = template.lyricAnimationStyle,
                font = template.font,
                visualizerStyle = template.visualizerStyle,
                gradientPreset = template.gradientPreset,
                bgMode = if (template.visualizerStyle != VisualizerStyle.NONE) {
                    LyricsBackgroundMode.GRADIENT
                } else {
                    LyricsBackgroundMode.TIMELINE_MEDIA
                },
            ),
            activeDraftId = newId,
            activeDraftTitle = "${template.name} Edit".take(36),
            selectedElement = defaultClips.firstOrNull()?.let { SelectedElement.Clip(it.id) },
            toastMessage = "Applied \"${template.name}\"",
        )
        syncAudio()
    }

    fun saveCurrentStyleAsTemplate(name: String) {
        val s = _uiState.value
        val cleanName = name.trim().take(28).ifBlank { "My Style Template" }
        val newTpl = BrandStyleTemplate(
            id = "custom_${UUID.randomUUID()}",
            name = cleanName,
            subtitle = "${s.aspectRatio.label} · ${s.filterPreset.label}${if (s.lyricsVideo.visualizerStyle != VisualizerStyle.NONE) " · EQ" else ""}",
            aspectRatio = s.aspectRatio,
            filterPreset = s.filterPreset,
            filterIntensity = s.filterIntensity,
            font = s.lyricsVideo.font,
            channelHandle = s.channelHandle,
            includeWatermark = s.includeExportWatermark,
            lyricAnimationStyle = s.lyricsVideo.style,
            visualizerStyle = s.lyricsVideo.visualizerStyle,
            gradientPreset = s.lyricsVideo.gradientPreset,
            accentArgb = 0xFF00E5FFL,
            isBuiltIn = false,
        )
        val updatedCustom = _templates.value.filterNot { it.isBuiltIn } + newTpl
        persistCustomTemplatesToPrefs(updatedCustom)
        _templates.value = HomeTemplateCatalog.builtInTemplates() + updatedCustom
        showToast("Saved template \"$cleanName\"")
    }

    fun deleteCustomTemplate(templateId: String) {
        val updatedCustom = _templates.value.filterNot { it.isBuiltIn || it.id == templateId }
        persistCustomTemplatesToPrefs(updatedCustom)
        _templates.value = HomeTemplateCatalog.builtInTemplates() + updatedCustom
        showToast("Template removed")
    }

    private fun loadCustomTemplatesFromPrefs(prefs: android.content.SharedPreferences): List<BrandStyleTemplate> {
        val raw = prefs.getString(KEY_SAVED_TEMPLATES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val o = arr.optJSONObject(i) ?: continue
                    add(
                        BrandStyleTemplate(
                            id = o.optString("id", UUID.randomUUID().toString()),
                            name = o.optString("name", "Custom Style"),
                            subtitle = o.optString("subtitle", "Custom preset"),
                            aspectRatio = runCatching { AspectRatioPreset.valueOf(o.optString("aspectRatio")) }.getOrDefault(AspectRatioPreset.RATIO_9_16),
                            filterPreset = runCatching { FilterPreset.valueOf(o.optString("filterPreset")) }.getOrDefault(FilterPreset.NONE),
                            filterIntensity = o.optDouble("filterIntensity", 0.8).toFloat(),
                            font = runCatching { EditorFontOption.valueOf(o.optString("font")) }.getOrDefault(EditorFontOption.POPPINS),
                            channelHandle = o.optString("channelHandle", ""),
                            includeWatermark = o.optBoolean("includeWatermark", false),
                            lyricAnimationStyle = runCatching { LyricAnimationStyle.valueOf(o.optString("lyricAnimationStyle")) }.getOrDefault(LyricAnimationStyle.KARAOKE_SWEEP),
                            visualizerStyle = runCatching { VisualizerStyle.valueOf(o.optString("visualizerStyle")) }.getOrDefault(VisualizerStyle.NONE),
                            gradientPreset = runCatching { LyricsGradientPreset.valueOf(o.optString("gradientPreset")) }.getOrDefault(LyricsGradientPreset.MIDNIGHT_NEON),
                            accentArgb = o.optLong("accentArgb", 0xFF00E5FFL),
                            isBuiltIn = false,
                        ),
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun persistCustomTemplatesToPrefs(items: List<BrandStyleTemplate>) {
        val arr = JSONArray()
        items.forEach { t ->
            arr.put(
                JSONObject().apply {
                    put("id", t.id)
                    put("name", t.name)
                    put("subtitle", t.subtitle)
                    put("aspectRatio", t.aspectRatio.name)
                    put("filterPreset", t.filterPreset.name)
                    put("filterIntensity", t.filterIntensity.toDouble())
                    put("font", t.font.name)
                    put("channelHandle", t.channelHandle)
                    put("includeWatermark", t.includeWatermark)
                    put("lyricAnimationStyle", t.lyricAnimationStyle.name)
                    put("visualizerStyle", t.visualizerStyle.name)
                    put("gradientPreset", t.gradientPreset.name)
                    put("accentArgb", t.accentArgb)
                },
            )
        }
        getApplication<Application>()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_SAVED_TEMPLATES, arr.toString())
            .apply()
    }

    // --- Vlog Kit (100% client-side, zero paid APIs or cloud media uploads) ---
    fun addVlogDateStamp() {
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 1000L).coerceAtLeast(0L))
        val end = (start + 3800L).coerceAtMost(s.totalDurationMs).coerceAtLeast(start + 600L)
        val item = OverlayItem.TextOverlay(
            text = VlogKitDefaults.formatDateStamp(dayNumber = 1),
            font = EditorFontOption.ROBOTO_MONO,
            fontSizeSp = 15f,
            colorArgb = 0xFFFFFFFFL,
            showBackground = true,
            bgColorArgb = 0xCC0B0D12L,
            alignment = OverlayTextAlign.LEFT,
            animation = TextEntranceAnimation.SLIDE,
            stylePreset = TextStylePreset.CINEMA_TAG,
            xNorm = 0.34f,
            yNorm = 0.12f,
            startMs = start,
            endMs = end,
        )
        commitChange { st ->
            st.copy(
                overlays = st.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
        showToast("Added Vlog date & timestamp")
    }

    fun addLocationPinTag(place: String) {
        val cleanPlace = place.trim().take(28).ifBlank { "My City" }
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 1000L).coerceAtLeast(0L))
        val end = (start + 3500L).coerceAtMost(s.totalDurationMs).coerceAtLeast(start + 600L)
        val item = OverlayItem.TextOverlay(
            text = "📍 $cleanPlace",
            font = EditorFontOption.POPPINS,
            fontSizeSp = 16f,
            colorArgb = 0xFFFFFFFFL,
            showBackground = true,
            bgColorArgb = 0xD9FF4D6DL,
            alignment = OverlayTextAlign.CENTER,
            animation = TextEntranceAnimation.SLIDE,
            stylePreset = TextStylePreset.BOLD_PILL,
            xNorm = 0.5f,
            yNorm = 0.20f,
            startMs = start,
            endMs = end,
        )
        commitChange { st ->
            st.copy(
                overlays = st.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
        showToast("Added location pin: $cleanPlace")
    }

    fun addChapterCard(title: String) {
        val clean = title.trim().uppercase().take(24).ifBlank { "UPDATE" }
        val s = _uiState.value
        val start = s.playheadMs.coerceIn(0L, (s.totalDurationMs - 800L).coerceAtLeast(0L))
        val end = (start + 2400L).coerceAtMost(s.totalDurationMs).coerceAtLeast(start + 600L)
        val item = OverlayItem.TextOverlay(
            text = clean,
            font = EditorFontOption.BEBAS_NEUE,
            fontSizeSp = 32f,
            colorArgb = 0xFFFFD60AL,
            showBackground = true,
            bgColorArgb = 0xD90B0D12L,
            alignment = OverlayTextAlign.CENTER,
            animation = TextEntranceAnimation.POP,
            stylePreset = TextStylePreset.BOLD_PILL,
            xNorm = 0.5f,
            yNorm = 0.48f,
            startMs = start,
            endMs = end,
        )
        commitChange { st ->
            st.copy(
                overlays = st.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
        showToast("Added chapter card: $clean")
    }

    fun addSubscribeEndBadge() {
        val s = _uiState.value
        val total = s.totalDurationMs
        val end = total
        val start = (total - 3000L).coerceAtLeast(0L)
        val item = OverlayItem.StickerOverlay(
            symbol = "🔔",
            caption = "LIKE & SUBSCRIBE",
            accentArgb = 0xFFFF4D6DL,
            category = StickerCategory.BADGES,
            isBadgeStyle = true,
            xNorm = 0.5f,
            yNorm = 0.78f,
            scale = 1.1f,
            startMs = start,
            endMs = end.coerceAtLeast(start + 600L),
        )
        commitChange { st ->
            st.copy(
                overlays = st.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
                playheadMs = start,
            )
        }
        showToast("Added Like & Subscribe end badge")
    }

    fun saveChannelHandle(rawHandle: String) {
        val cleaned = rawHandle.trim().take(30).let {
            when {
                it.isBlank() -> ""
                it.startsWith("@") -> it
                else -> "@$it"
            }
        }
        getApplication<Application>()
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_CHANNEL_HANDLE, cleaned)
            .apply()
        _uiState.update { it.copy(channelHandle = cleaned) }
        showToast(
            if (cleaned.isNotBlank()) "Saved $cleaned locally"
            else "Cleared channel handle",
        )
    }

    fun dropChannelWatermark() {
        val s = _uiState.value
        val handle = s.channelHandle.ifBlank { "@dailyvlogger" }
        val item = OverlayItem.TextOverlay(
            text = handle,
            font = EditorFontOption.MONTSERRAT,
            fontSizeSp = 14f,
            colorArgb = 0xFFFFFFFFL,
            showBackground = false,
            showShadow = true,
            alignment = OverlayTextAlign.RIGHT,
            animation = TextEntranceAnimation.NONE,
            stylePreset = TextStylePreset.CLEAN,
            xNorm = 0.78f,
            yNorm = 0.08f,
            opacity = 0.72f,
            startMs = 0L,
            endMs = s.totalDurationMs,
        )
        commitChange { st ->
            st.copy(
                overlays = st.overlays + item,
                selectedElement = SelectedElement.Overlay(item.id),
            )
        }
        showToast("Watermark $handle placed across video")
    }

    fun applyQuickVlogMontage() {
        val current = _uiState.value
        if (current.clips.isEmpty()) {
            showToast("Add clips first to build a Quick Vlog")
            return
        }
        commitChange { st ->
            val trimmedClips = st.clips.mapIndexed { idx, clip ->
                val targetMs = if (idx % 2 == 0) 2800L else 3400L
                val safeEnd = (clip.trimStartMs + targetMs).coerceAtMost(clip.sourceDurationMs)
                val finalEnd = safeEnd.coerceAtLeast((clip.trimStartMs + 600L).coerceAtMost(clip.sourceDurationMs))
                clip.copy(
                    trimEndMs = finalEnd,
                    speed = SpeedSettings(),
                )
            }
            st.copy(
                clips = trimmedClips,
                collage = st.collage.copy(layout = CollageLayout.NONE),
                filterPreset = FilterPreset.WARM,
                filterIntensity = 0.85f,
                effects = st.effects.copy(
                    fadeEnabled = true,
                    vignette = 0.22f,
                ),
                playheadMs = 0L,
            )
        }
        showToast("Quick Vlog ready: snappy trims & cozy warm filter")
    }

    fun triggerAndAddSfx(type: VlogSfxType) {
        VlogSfxSynthesizer.playPreview(type)
        val atMs = _uiState.value.playheadMs
        val placement = SfxPlacement(type = type, startMs = atMs)
        _uiState.update { st ->
            st.copy(sfxPlacements = st.sfxPlacements + placement)
        }
        showToast("${type.emoji} ${type.label} added at ${"%.1f".format(atMs / 1000f)}s")
    }

    fun clearSfxPlacements() {
        _uiState.update { it.copy(sfxPlacements = emptyList()) }
        showToast("Cleared SFX markers")
    }

    fun freezeFrameAtPlayhead() {
        val state = _uiState.value
        if (state.collage.isActive) {
            showToast("Exit Collage mode to freeze a video frame")
            return
        }
        val idx = state.activeClipIndex
        if (idx !in state.clips.indices) return
        val clip = state.clips[idx]
        val localMs = (state.playheadMs - state.activeClipStartMs).coerceIn(0L, clip.durationMs)
        val sourceMs = (clip.trimStartMs + (localMs * clip.speed.averageSpeed()).toLong())
            .coerceIn(clip.trimStartMs, clip.trimEndMs)
        val insertStartMs = state.playheadMs

        viewModelScope.launch {
            val freezeSource: ClipSource? = withContext(Dispatchers.IO) {
                when (val src = clip.source) {
                    is ClipSource.DeviceUri -> {
                        if (clip.kind == MediaKind.PHOTO) {
                            src
                        } else {
                            extractFreezeFrameToCache(src.uriString, sourceMs)
                        }
                    }
                    is ClipSource.SampleDrawable -> src
                }
            }
            if (freezeSource == null) {
                showToast("Could not capture frame from this clip")
                return@launch
            }
            val freezeClip = VideoClip(
                title = "Freeze 2s",
                source = freezeSource,
                kind = MediaKind.PHOTO,
                sourceDurationMs = 2000L,
                trimStartMs = 0L,
                trimEndMs = 2000L,
                crop = clip.crop,
                thumbnailResId = clip.thumbnailResId,
            )
            commitChange { st ->
                val list = st.clips.toMutableList()
                val currentIdx = list.indexOfFirst { it.id == clip.id }
                if (currentIdx < 0) return@commitChange st
                val targetClip = list[currentIdx]
                val splitPoint = sourceMs.coerceIn(targetClip.trimStartMs, targetClip.trimEndMs)
                val keepLeft = (splitPoint - targetClip.trimStartMs) >= 300L
                val keepRight = (targetClip.trimEndMs - splitPoint) >= 300L
                list.removeAt(currentIdx)
                var insertAt = currentIdx
                if (keepLeft) {
                    list.add(insertAt++, targetClip.copy(trimEndMs = splitPoint))
                }
                list.add(insertAt++, freezeClip)
                if (keepRight) {
                    list.add(
                        insertAt,
                        targetClip.copy(
                            id = UUID.randomUUID().toString(),
                            trimStartMs = splitPoint,
                        ),
                    )
                }
                st.copy(
                    clips = list,
                    selectedElement = SelectedElement.Clip(freezeClip.id),
                    playheadMs = insertStartMs,
                )
            }
            showToast("Inserted 2s Freeze Frame")
        }
    }

    private fun extractFreezeFrameToCache(uriString: String, timeMs: Long): ClipSource.DeviceUri? {
        val ctx = getApplication<Application>().applicationContext
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(ctx, Uri.parse(uriString))
            val bmp = retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST)
                ?: retriever.getFrameAtTime(timeMs * 1000L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            val outFile = File(ctx.cacheDir, "freeze_${System.currentTimeMillis()}.jpg")
            FileOutputStream(outFile).use { fos ->
                bmp.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            bmp.recycle()
            ClipSource.DeviceUri(Uri.fromFile(outFile).toString(), "Freeze")
        } catch (e: Exception) {
            Log.e("EditorViewModel", "Freeze frame capture failed", e)
            null
        } finally {
            try {
                retriever.release()
            } catch (_: Exception) {
            }
        }
    }

    // Export Presets & Encoding
    fun openExportPresetModal() {
        pause()
        val currentRatio = _uiState.value.aspectRatio
        val matchingPreset = PlatformExportPreset.entries.firstOrNull { it.aspectRatio == currentRatio }
            ?: PlatformExportPreset.REELS_SHORTS
        _uiState.update {
            it.copy(
                showExportSheet = true,
                selectedExportPreset = matchingPreset,
            )
        }
    }

    fun selectExportPreset(preset: PlatformExportPreset) {
        _uiState.update { it.copy(selectedExportPreset = preset) }
    }

    fun setIncludeExportWatermark(enabled: Boolean) {
        _uiState.update { it.copy(includeExportWatermark = enabled) }
    }

    /**
     * Captures the active playhead frame locally and saves it as a JPEG cover image
     * in Pictures/Duggi Video Editor (100% client-side, zero cloud uploads).
     */
    fun saveCurrentFrameAsCover() {
        val state = _uiState.value
        val clip = state.activeClip
        if (clip == null) {
            showToast("Add a clip before saving a cover frame")
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val app = getApplication<Application>()
                val bitmap: Bitmap? = when (val src = clip.source) {
                    is ClipSource.SampleDrawable -> {
                        android.graphics.BitmapFactory.decodeResource(app.resources, src.resId)
                    }
                    is ClipSource.DeviceUri -> {
                        val uri = Uri.parse(src.uriString)
                        if (clip.kind == MediaKind.VIDEO) {
                            val retriever = MediaMetadataRetriever()
                            try {
                                retriever.setDataSource(app, uri)
                                val localMs = (state.playheadMs - state.activeClipStartMs).coerceAtLeast(0L)
                                val sourceUs = (clip.trimStartMs + localMs) * 1000L
                                retriever.getFrameAtTime(sourceUs, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                            } finally {
                                try { retriever.release() } catch (_: Exception) {}
                            }
                        } else {
                            app.contentResolver.openInputStream(uri)?.use { stream ->
                                android.graphics.BitmapFactory.decodeStream(stream)
                            }
                        }
                    }
                }
                if (bitmap == null) {
                    showToast("Couldn't capture cover frame")
                    return@launch
                }
                val fileName = "duggi-cover-${System.currentTimeMillis()}.jpg"
                val values = android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
                        put(android.provider.MediaStore.Images.Media.RELATIVE_PATH, "Pictures/Duggi Video Editor")
                    }
                }
                val outUri = app.contentResolver.insert(
                    android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI,
                    values,
                )
                if (outUri != null) {
                    app.contentResolver.openOutputStream(outUri)?.use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
                    }
                    showToast("Cover saved: $fileName")
                } else {
                    showToast("Could not create cover image file")
                }
            } catch (e: Exception) {
                showToast("Cover save failed: ${e.message ?: "unknown error"}")
            }
        }
    }

    fun dismissExportPresetModal() {
        _uiState.update { it.copy(showExportSheet = false) }
    }

    fun confirmStartExport() {
        val preset = _uiState.value.selectedExportPreset
        _uiState.update {
            it.copy(
                showExportSheet = false,
                aspectRatio = preset.aspectRatio,
                customExportWidth = preset.width,
                customExportHeight = preset.height,
            )
        }
        startExport()
    }

    fun startExport() {
        pause()
        val snapshot = _uiState.value
        _uiState.update { it.copy(exportState = ExportState.Exporting(0.02f, "Initializing encoder...")) }
        exportJob?.cancel()
        exportJob = viewModelScope.launch {
            try {
                val result = exporter.export(snapshot) { progress, status ->
                    _uiState.update {
                        it.copy(exportState = ExportState.Exporting(progress, status))
                    }
                }
                val mb = result.sizeBytes / (1024.0 * 1024.0)
                val sizeLabel = if (mb >= 1.0) "%.1f MB".format(mb) else "${(result.sizeBytes / 1024L).coerceAtLeast(1L)} KB"
                _uiState.update {
                    it.copy(
                        exportState = ExportState.Completed(
                            uriString = result.uri.toString(),
                            fileName = result.fileName,
                            sizeLabel = sizeLabel,
                            resolution = result.resolution,
                            includedAudio = result.includedAudio,
                        ),
                    )
                }
            } catch (e: Exception) {
                _uiState.update {
                    it.copy(
                        exportState = ExportState.Error(
                            e.message ?: "Unable to encode video on this device.",
                        ),
                    )
                }
            }
        }
    }

    fun dismissExportDialog() {
        exportJob?.cancel()
        _uiState.update { it.copy(exportState = ExportState.Idle) }
    }

    // --- Lyrics Video Maker (Gemini Audio Decode + Local .lrc/.srt/Paste + Tap-to-Sync) ---
    fun setLyricsLanguage(language: LyricsLanguageOption) {
        _uiState.update { st ->
            st.copy(lyricsVideo = st.lyricsVideo.copy(language = language))
        }
    }

    fun autoDecodeLyrics() {
        val snap = _uiState.value
        val audio = snap.audioTrack
        val deviceVideoUri = snap.clips.firstOrNull {
            it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri
        }?.let { (it.source as ClipSource.DeviceUri).uriString }
        val targetUri = audio?.uriString ?: deviceVideoUri
        val targetMime = if (audio != null) "audio/mpeg" else "video/mp4"
        val hintText = snap.lyricsVideo.lines.joinToString("\n") { it.text }
        val decodeDuration = (audio?.durationMs ?: snap.totalDurationMs).coerceAtLeast(snap.totalDurationMs)

        _uiState.update {
            it.copy(lyricsDecodeState = LyricsDecodeUiState.Loading("Listening & syncing lyrics..."))
        }
        viewModelScope.launch {
            try {
                val res = lyricsService.decodeSongLyrics(
                    audioUriString = targetUri,
                    audioMimeFallback = targetMime,
                    totalDurationMs = decodeDuration,
                    language = snap.lyricsVideo.language,
                    hintText = hintText,
                )
                commitChange { st ->
                    val autoFont = when (st.lyricsVideo.language) {
                        LyricsLanguageOption.BENGALI -> EditorFontOption.HIND_SILIGURI
                        LyricsLanguageOption.HINDI -> EditorFontOption.NOTO_HINDI
                        else -> st.lyricsVideo.font
                    }
                    st.copy(
                        lyricsVideo = st.lyricsVideo.copy(
                            lines = res.lines,
                            font = autoFont,
                            enabledInExport = true,
                        ),
                        lyricsDecodeState = LyricsDecodeUiState.Success(res.lines.size, res.sourceLabel),
                    )
                }
                showToast("Decoded ${res.lines.size} lyric lines")
            } catch (e: TimeoutCancellationException) {
                _uiState.update {
                    it.copy(
                        lyricsDecodeState = LyricsDecodeUiState.Error(
                            "Decode timed out. Try Paste Lyrics, .lrc/.srt import, or Tap to Sync.",
                        ),
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e("EditorViewModel", "Lyrics decode failed", e)
                _uiState.update {
                    it.copy(
                        lyricsDecodeState = LyricsDecodeUiState.Error(
                            e.localizedMessage ?: "Could not decode lyrics. Use Paste or Tap to Sync.",
                        ),
                    )
                }
            }
        }
    }

    fun importLyricsFromUri(uri: Uri) {
        viewModelScope.launch {
            val rawText = withContext(Dispatchers.IO) {
                try {
                    getApplication<Application>().contentResolver.openInputStream(uri)
                        ?.bufferedReader()
                        ?.use { it.readText() }
                } catch (e: Exception) {
                    Log.e("EditorViewModel", "Failed reading lyric file", e)
                    null
                }
            }
            if (rawText.isNullOrBlank()) {
                _uiState.update {
                    it.copy(lyricsDecodeState = LyricsDecodeUiState.Error("Could not read lyric file."))
                }
                return@launch
            }
            importRawLyrics(rawText, sourceLabel = "Imported file")
        }
    }

    fun importRawLyrics(rawText: String, sourceLabel: String = "Manual paste") {
        val total = (_uiState.value.audioTrack?.durationMs ?: _uiState.value.totalDurationMs)
            .coerceAtLeast(_uiState.value.totalDurationMs)
        val parsed = LyricsImportParser.parseImportedText(rawText, total)
        if (parsed.isEmpty()) {
            _uiState.update {
                it.copy(lyricsDecodeState = LyricsDecodeUiState.Error("No lyric lines found to import."))
            }
            return
        }
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    lines = parsed,
                    enabledInExport = true,
                ),
                lyricsDecodeState = LyricsDecodeUiState.Success(parsed.size, sourceLabel),
                tapSyncActive = false,
                tapSyncIndex = 0,
            )
        }
        showToast("Loaded ${parsed.size} lines ($sourceLabel)")
    }

    fun startTapSync() {
        val lines = _uiState.value.lyricsVideo.lines
        if (lines.isEmpty()) {
            showToast("Paste or import lyrics first to use Tap to Sync")
            return
        }
        _uiState.update {
            it.copy(
                tapSyncActive = true,
                tapSyncIndex = 0,
                playheadMs = 0L,
            )
        }
        play()
        showToast("Tap to Sync active — press TAP or Spacebar at each line")
    }

    fun tapSyncCurrentLine() {
        val s = _uiState.value
        if (!s.tapSyncActive || s.lyricsVideo.lines.isEmpty()) return
        val idx = s.tapSyncIndex
        val lines = s.lyricsVideo.lines.toMutableList()
        if (idx !in lines.indices) {
            stopTapSync()
            return
        }
        val nowMs = s.playheadMs.coerceAtLeast(0L)
        if (idx > 0) {
            val prev = lines[idx - 1]
            lines[idx - 1] = prev.copy(endMs = (nowMs - 40L).coerceAtLeast(prev.startMs + 350L))
        }
        val cur = lines[idx]
        val defaultEnd = (nowMs + 3200L).coerceAtMost(s.totalDurationMs.coerceAtLeast(nowMs + 600L))
        lines[idx] = cur.copy(startMs = nowMs, endMs = defaultEnd)

        val nextIdx = idx + 1
        val finished = nextIdx >= lines.size
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(lines = lines),
                tapSyncIndex = nextIdx.coerceAtMost(lines.lastIndex),
                tapSyncActive = !finished,
            )
        }
        if (finished) {
            pause()
            showToast("All ${lines.size} lines synced!")
        }
    }

    fun stopTapSync() {
        pause()
        _uiState.update { it.copy(tapSyncActive = false) }
    }

    fun updateLyricLineText(lineId: String, newText: String) {
        val clean = newText.trim()
        if (clean.isEmpty()) return
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    lines = st.lyricsVideo.lines.map { if (it.id == lineId) it.copy(text = clean) else it },
                ),
            )
        }
    }

    fun splitLyricLine(lineId: String) {
        val list = _uiState.value.lyricsVideo.lines
        val idx = list.indexOfFirst { it.id == lineId }
        if (idx < 0) return
        val split = list[idx].splitInHalf()
        if (split == null) {
            showToast("Need at least 2 words and enough time to split")
            return
        }
        commitChange { st ->
            val next = st.lyricsVideo.lines.toMutableList()
            next.removeAt(idx)
            next.add(idx, split.first)
            next.add(idx + 1, split.second)
            st.copy(lyricsVideo = st.lyricsVideo.copy(lines = next))
        }
        showToast("Split lyric line in two")
    }

    fun deleteLyricLine(lineId: String) {
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    lines = st.lyricsVideo.lines.filterNot { it.id == lineId },
                ),
            )
        }
    }

    fun clearLyrics() {
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(lines = emptyList()),
                lyricsDecodeState = LyricsDecodeUiState.Idle,
                tapSyncActive = false,
                tapSyncIndex = 0,
            )
        }
    }

    fun trimLyricLine(lineId: String, newStartMs: Long, newEndMs: Long) {
        updateTransient { st ->
            val maxDur = st.totalDurationMs
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    lines = st.lyricsVideo.lines.map { line ->
                        if (line.id != lineId) return@map line
                        val safeStart = newStartMs.coerceIn(0L, (maxDur - 350L).coerceAtLeast(0L))
                        val safeEnd = newEndMs.coerceIn(safeStart + 350L, maxDur.coerceAtLeast(safeStart + 350L))
                        line.copy(startMs = safeStart, endMs = safeEnd)
                    },
                ),
            )
        }
    }

    fun moveLyricLine(lineId: String, deltaMs: Long) {
        updateTransient { st ->
            val maxDur = st.totalDurationMs
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    lines = st.lyricsVideo.lines.map { line ->
                        if (line.id != lineId) return@map line
                        val span = line.durationMs
                        val safeStart = (line.startMs + deltaMs).coerceIn(0L, (maxDur - span).coerceAtLeast(0L))
                        line.copy(startMs = safeStart, endMs = safeStart + span)
                    },
                ),
            )
        }
    }

    fun setLyricStyle(style: LyricAnimationStyle) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(style = style)) }
    }

    fun setLyricFont(font: EditorFontOption) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(font = font)) }
    }

    fun setLyricTextColor(argb: Long) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(textColorArgb = argb)) }
    }

    fun setLyricHighlightColor(argb: Long) {
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    highlightColorArgb = argb,
                    visualizerColorArgb = argb,
                ),
            )
        }
    }

    fun toggleLyricOutline() {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(showOutline = !st.lyricsVideo.showOutline)) }
    }

    fun toggleLyricShadow() {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(showShadow = !st.lyricsVideo.showShadow)) }
    }

    fun setLyricFontSize(sp: Float) {
        updateTransient { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(fontSizeSp = sp.coerceIn(16f, 38f))) }
    }

    fun setLyricYNorm(y: Float) {
        updateTransient { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(yNorm = y.coerceIn(0.16f, 0.84f))) }
    }

    fun setVisualizerStyle(vis: VisualizerStyle) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(visualizerStyle = vis)) }
    }

    fun setLyricBgMode(mode: LyricsBackgroundMode) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(bgMode = mode)) }
    }

    fun setLyricGradient(preset: LyricsGradientPreset) {
        commitChange { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(gradientPreset = preset)) }
    }

    fun setLyricBgPhotoUri(uri: Uri) {
        commitChange { st ->
            st.copy(
                lyricsVideo = st.lyricsVideo.copy(
                    bgMode = LyricsBackgroundMode.BLURRED_PHOTO,
                    bgPhotoUri = uri.toString(),
                ),
            )
        }
        showToast("Blurred background photo applied")
    }

    fun setLyricBgBlur(dp: Float) {
        updateTransient { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(bgBlurDp = dp.coerceIn(0f, 28f))) }
    }

    fun setLyricBgDimmer(dimmer: Float) {
        updateTransient { st -> st.copy(lyricsVideo = st.lyricsVideo.copy(bgDimmer = dimmer.coerceIn(0f, 0.85f))) }
    }

    fun toggleLyricExport() {
        commitChange { st ->
            st.copy(lyricsVideo = st.lyricsVideo.copy(enabledInExport = !st.lyricsVideo.enabledInExport))
        }
    }

    override fun onCleared() {
        super.onCleared()
        playbackJob?.cancel()
        exportJob?.cancel()
        audioEngine.release()
    }

    companion object {
        private const val PREFS_NAME = "cutflow_prefs"
        private const val KEY_CHANNEL_HANDLE = "channel_handle"
        private const val KEY_SAVED_TEMPLATES = "saved_style_templates_json"
    }
}
