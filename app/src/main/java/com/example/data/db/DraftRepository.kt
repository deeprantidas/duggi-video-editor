package com.example.data.db

import com.example.model.AspectRatioPreset
import com.example.model.AudioPolishSettings
import com.example.model.AudioTrack
import com.example.model.CaptionLanguageOption
import com.example.model.CaptionSettings
import com.example.model.CaptionStylePreset
import com.example.model.CaptionWord
import com.example.model.ClipSource
import com.example.model.CollageLayout
import com.example.model.CollageSettings
import com.example.model.CollageSlot
import com.example.model.CropSettings
import com.example.model.EditorFontOption
import com.example.model.EditorUiState
import com.example.model.EffectAdjustments
import com.example.model.FilterPreset
import com.example.model.KeyframeEasing
import com.example.model.KeyframePoint
import com.example.model.MaskSettings
import com.example.model.MaskShape
import com.example.model.MediaKind
import com.example.model.OverlayItem
import com.example.model.OverlayTextAlign
import com.example.model.SpeedCurvePreset
import com.example.model.SpeedSettings
import com.example.model.StickerCategory
import com.example.model.TextEntranceAnimation
import com.example.model.TextStylePreset
import com.example.model.VideoClip
import com.example.model.VoiceOverTrack
import com.example.model.VoiceTexturePreset
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

class DraftRepository(private val dao: ProjectDraftDao) {
    val allDrafts: Flow<List<ProjectDraftEntity>> = dao.observeAllDrafts()

    suspend fun saveDraft(
        draftId: String,
        title: String,
        state: EditorUiState,
    ): ProjectDraftEntity = withContext(Dispatchers.IO) {
        val firstClip = state.clips.firstOrNull()
        val thumbResId = firstClip?.thumbnailResId
            ?: (firstClip?.source as? ClipSource.SampleDrawable)?.resId
        val thumbUri = (firstClip?.source as? ClipSource.DeviceUri)?.uriString
        val entity = ProjectDraftEntity(
            id = draftId,
            title = title.ifBlank { "Untitled Project" },
            lastEditedMs = System.currentTimeMillis(),
            durationMs = state.totalDurationMs,
            aspectRatioLabel = state.aspectRatio.label,
            clipCount = state.clips.size,
            thumbnailResId = thumbResId,
            thumbnailUri = thumbUri,
            payloadJson = encodeStateToJson(state),
        )
        dao.upsertDraft(entity)
        entity
    }

    suspend fun duplicateDraft(draftId: String): ProjectDraftEntity? = withContext(Dispatchers.IO) {
        val source = dao.getDraftById(draftId) ?: return@withContext null
        val copy = source.copy(
            id = UUID.randomUUID().toString(),
            title = "${source.title} (Copy)",
            lastEditedMs = System.currentTimeMillis(),
        )
        dao.upsertDraft(copy)
        copy
    }

    suspend fun deleteDraft(draftId: String) = withContext(Dispatchers.IO) {
        dao.deleteDraftById(draftId)
    }

    suspend fun renameDraft(draftId: String, newTitle: String): ProjectDraftEntity? = withContext(Dispatchers.IO) {
        val source = dao.getDraftById(draftId) ?: return@withContext null
        val cleanTitle = newTitle.trim().take(36).ifBlank { source.title }
        val updated = source.copy(
            title = cleanTitle,
            lastEditedMs = System.currentTimeMillis(),
        )
        dao.upsertDraft(updated)
        updated
    }

    suspend fun loadDraft(draftId: String): Pair<ProjectDraftEntity, EditorUiState>? = withContext(Dispatchers.IO) {
        val entity = dao.getDraftById(draftId) ?: return@withContext null
        val decoded = decodeStateFromJson(entity.payloadJson) ?: return@withContext null
        Pair(entity, decoded)
    }

    private fun encodeStateToJson(s: EditorUiState): String {
        val root = JSONObject()
        root.put("aspectRatio", s.aspectRatio.name)
        root.put("originalVolume", s.originalVolume.toDouble())
        root.put("isMuted", s.isMuted)
        root.put("filterPreset", s.filterPreset.name)
        root.put("filterIntensity", s.filterIntensity.toDouble())
        root.put("snapToBeat", s.snapToBeat)
        root.put("estimatedBpm", s.estimatedBpm)

        root.put("effects", JSONObject().apply {
            put("brightness", s.effects.brightness.toDouble())
            put("contrast", s.effects.contrast.toDouble())
            put("saturation", s.effects.saturation.toDouble())
            put("blurDp", s.effects.blurDp.toDouble())
            put("vignette", s.effects.vignette.toDouble())
            put("hueRotateDeg", s.effects.hueRotateDeg.toDouble())
            put("fadeEnabled", s.effects.fadeEnabled)
            put("zoomPulseEnabled", s.effects.zoomPulseEnabled)
            put("glitchTintEnabled", s.effects.glitchTintEnabled)
            put("shakeEnabled", s.effects.shakeEnabled)
        })

        root.put("audioPolish", JSONObject().apply {
            put("autoDuckEnabled", s.audioPolish.autoDuckEnabled)
            put("duckLevel", s.audioPolish.duckLevel.toDouble())
            put("videoDenoiseEnabled", s.audioPolish.videoDenoiseEnabled)
            put("voiceOverDenoiseEnabled", s.audioPolish.voiceOverDenoiseEnabled)
            put("voiceTexture", s.audioPolish.voiceTexture.name)
        })

        root.put("clips", JSONArray().apply {
            s.clips.forEach { clip ->
                put(JSONObject().apply {
                    put("id", clip.id)
                    put("title", clip.title)
                    put("source", encodeClipSource(clip.source))
                    put("kind", clip.kind.name)
                    put("sourceDurationMs", clip.sourceDurationMs)
                    put("trimStartMs", clip.trimStartMs)
                    put("trimEndMs", clip.trimEndMs)
                    put("opacity", clip.opacity.toDouble())
                    if (clip.thumbnailResId != null) put("thumbnailResId", clip.thumbnailResId)
                    put("crop", encodeCrop(clip.crop))
                    put("speed", JSONObject().apply {
                        put("flatSpeed", clip.speed.flatSpeed.toDouble())
                        put("preset", clip.speed.preset.name)
                    })
                    put("mask", encodeMask(clip.mask))
                    put("keyframes", encodeKeyframes(clip.keyframes))
                })
            }
        })

        root.put("collage", JSONObject().apply {
            put("layout", s.collage.layout.name)
            put("borderThicknessDp", s.collage.borderThicknessDp.toDouble())
            put("borderColorArgb", s.collage.borderColorArgb)
            put("cornerRadiusDp", s.collage.cornerRadiusDp.toDouble())
            put("durationMs", s.collage.durationMs)
            put("slots", JSONArray().apply {
                s.collage.slots.forEach { slot ->
                    put(JSONObject().apply {
                        put("index", slot.index)
                        put("kind", slot.kind.name)
                        put("videoDurationMs", slot.videoDurationMs)
                        if (slot.source != null) put("source", encodeClipSource(slot.source))
                        put("crop", encodeCrop(slot.crop))
                    })
                }
            })
        })

        s.audioTrack?.let { a ->
            root.put("audioTrack", JSONObject().apply {
                put("id", a.id)
                put("title", a.title)
                put("uriString", a.uriString)
                put("sourceDurationMs", a.sourceDurationMs)
                put("trimStartMs", a.trimStartMs)
                put("trimEndMs", a.trimEndMs)
                put("startOnTimelineMs", a.startOnTimelineMs)
                put("volume", a.volume.toDouble())
                put("fadeIn", a.fadeIn)
                put("fadeOut", a.fadeOut)
                put("waveformPeaks", JSONArray(a.waveformPeaks.map { it.toDouble() }))
            })
        }

        s.voiceOverTrack?.let { v ->
            root.put("voiceOverTrack", JSONObject().apply {
                put("id", v.id)
                put("title", v.title)
                put("uriString", v.uriString)
                put("sourceDurationMs", v.sourceDurationMs)
                put("startOnTimelineMs", v.startOnTimelineMs)
                put("volume", v.volume.toDouble())
                put("waveformPeaks", JSONArray(v.waveformPeaks.map { it.toDouble() }))
            })
        }

        root.put("overlays", JSONArray().apply {
            s.overlays.forEach { ov ->
                put(JSONObject().apply {
                    put("id", ov.id)
                    put("xNorm", ov.xNorm.toDouble())
                    put("yNorm", ov.yNorm.toDouble())
                    put("scale", ov.scale.toDouble())
                    put("rotationDeg", ov.rotationDeg.toDouble())
                    put("opacity", ov.opacity.toDouble())
                    put("startMs", ov.startMs)
                    put("endMs", ov.endMs)
                    put("keyframes", encodeKeyframes(ov.keyframes))
                    put("mask", encodeMask(ov.mask))
                    when (ov) {
                        is OverlayItem.TextOverlay -> {
                            put("type", "text")
                            put("text", ov.text)
                            put("font", ov.font.name)
                            put("fontSizeSp", ov.fontSizeSp.toDouble())
                            put("colorArgb", ov.colorArgb)
                            put("showBackground", ov.showBackground)
                            put("bgColorArgb", ov.bgColorArgb)
                            put("showOutline", ov.showOutline)
                            put("outlineColorArgb", ov.outlineColorArgb)
                            put("outlineWidthDp", ov.outlineWidthDp.toDouble())
                            put("showShadow", ov.showShadow)
                            put("useGoldGradient", ov.useGoldGradient)
                            put("isNeonGradient", ov.isNeonGradient)
                            if (ov.glowColorArgb != null) put("glowColorArgb", ov.glowColorArgb)
                            put("glowRadiusDp", ov.glowRadiusDp.toDouble())
                            put("alignment", ov.alignment.name)
                            put("animation", ov.animation.name)
                            put("stylePreset", ov.stylePreset.name)
                        }
                        is OverlayItem.StickerOverlay -> {
                            put("type", "sticker")
                            put("symbol", ov.symbol)
                            put("caption", ov.caption)
                            put("accentArgb", ov.accentArgb)
                            put("category", ov.category.name)
                            put("isBadgeStyle", ov.isBadgeStyle)
                            if (ov.customImageUri != null) put("customImageUri", ov.customImageUri)
                        }
                    }
                })
            }
        })

        root.put("beatMarkersMs", JSONArray(s.beatMarkersMs))

        root.put("captions", JSONObject().apply {
            put("style", s.captions.style.name)
            put("font", s.captions.font.name)
            put("fontSizeSp", s.captions.fontSizeSp.toDouble())
            put("yNorm", s.captions.yNorm.toDouble())
            put("highlightColorArgb", s.captions.highlightColorArgb)
            put("baseColorArgb", s.captions.baseColorArgb)
            put("enabledInExport", s.captions.enabledInExport)
            put("language", s.captions.language.name)
            put("words", JSONArray().apply {
                s.captions.words.forEach { w ->
                    put(JSONObject().apply {
                        put("id", w.id)
                        put("text", w.text)
                        put("startMs", w.startMs)
                        put("endMs", w.endMs)
                    })
                }
            })
        })

        return root.toString()
    }

    private fun decodeStateFromJson(raw: String): EditorUiState? {
        return try {
            val root = JSONObject(raw)
            val aspect = safeEnum(root.optString("aspectRatio"), AspectRatioPreset.RATIO_9_16)
            val filter = safeEnum(root.optString("filterPreset"), FilterPreset.NONE)

            val fxObj = root.optJSONObject("effects")
            val effects = if (fxObj != null) {
                EffectAdjustments(
                    brightness = fxObj.optDouble("brightness", 0.0).toFloat(),
                    contrast = fxObj.optDouble("contrast", 1.0).toFloat(),
                    saturation = fxObj.optDouble("saturation", 1.0).toFloat(),
                    blurDp = fxObj.optDouble("blurDp", 0.0).toFloat(),
                    vignette = fxObj.optDouble("vignette", 0.0).toFloat(),
                    hueRotateDeg = fxObj.optDouble("hueRotateDeg", 0.0).toFloat(),
                    fadeEnabled = fxObj.optBoolean("fadeEnabled", false),
                    zoomPulseEnabled = fxObj.optBoolean("zoomPulseEnabled", false),
                    glitchTintEnabled = fxObj.optBoolean("glitchTintEnabled", false),
                    shakeEnabled = fxObj.optBoolean("shakeEnabled", false),
                )
            } else EffectAdjustments()

            val polishObj = root.optJSONObject("audioPolish")
            val polish = if (polishObj != null) {
                AudioPolishSettings(
                    autoDuckEnabled = polishObj.optBoolean("autoDuckEnabled", false),
                    duckLevel = polishObj.optDouble("duckLevel", 0.22).toFloat(),
                    videoDenoiseEnabled = polishObj.optBoolean("videoDenoiseEnabled", false),
                    voiceOverDenoiseEnabled = polishObj.optBoolean("voiceOverDenoiseEnabled", false),
                    voiceTexture = safeEnum(polishObj.optString("voiceTexture"), VoiceTexturePreset.NATURAL),
                )
            } else AudioPolishSettings()

            val clipsArr = root.optJSONArray("clips") ?: JSONArray()
            val clips = (0 until clipsArr.length()).mapNotNull { i ->
                val obj = clipsArr.optJSONObject(i) ?: return@mapNotNull null
                val src = obj.optJSONObject("source")?.let(::decodeClipSource) ?: return@mapNotNull null
                val speedObj = obj.optJSONObject("speed")
                VideoClip(
                    id = obj.optString("id", UUID.randomUUID().toString()),
                    title = obj.optString("title", "Clip"),
                    source = src,
                    kind = safeEnum(obj.optString("kind"), MediaKind.PHOTO),
                    sourceDurationMs = obj.optLong("sourceDurationMs", 4000L),
                    trimStartMs = obj.optLong("trimStartMs", 0L),
                    trimEndMs = obj.optLong("trimEndMs", 4000L),
                    crop = obj.optJSONObject("crop")?.let(::decodeCrop) ?: CropSettings(),
                    speed = if (speedObj != null) {
                        SpeedSettings(
                            flatSpeed = speedObj.optDouble("flatSpeed", 1.0).toFloat(),
                            preset = safeEnum(speedObj.optString("preset"), SpeedCurvePreset.NORMAL),
                        )
                    } else SpeedSettings(),
                    mask = obj.optJSONObject("mask")?.let(::decodeMask) ?: MaskSettings(),
                    opacity = obj.optDouble("opacity", 1.0).toFloat(),
                    keyframes = decodeKeyframes(obj.optJSONArray("keyframes")),
                    thumbnailResId = if (obj.has("thumbnailResId")) obj.optInt("thumbnailResId") else null,
                )
            }

            val colObj = root.optJSONObject("collage")
            val collage = if (colObj != null) {
                val slotsArr = colObj.optJSONArray("slots") ?: JSONArray()
                val slots = (0 until slotsArr.length()).mapNotNull { i ->
                    val so = slotsArr.optJSONObject(i) ?: return@mapNotNull null
                    CollageSlot(
                        index = so.optInt("index", i),
                        source = so.optJSONObject("source")?.let(::decodeClipSource),
                        kind = safeEnum(so.optString("kind"), MediaKind.PHOTO),
                        videoDurationMs = so.optLong("videoDurationMs", 6000L),
                        crop = so.optJSONObject("crop")?.let(::decodeCrop) ?: CropSettings(),
                    )
                }
                CollageSettings(
                    layout = safeEnum(colObj.optString("layout"), CollageLayout.NONE),
                    borderThicknessDp = colObj.optDouble("borderThicknessDp", 4.0).toFloat(),
                    borderColorArgb = colObj.optLong("borderColorArgb", 0xFF0B0D12L),
                    cornerRadiusDp = colObj.optDouble("cornerRadiusDp", 14.0).toFloat(),
                    durationMs = colObj.optLong("durationMs", 8000L),
                    slots = if (slots.isEmpty()) List(4) { CollageSlot(index = it) } else slots,
                )
            } else CollageSettings()

            val audioObj = root.optJSONObject("audioTrack")
            val audioTrack = audioObj?.let { a ->
                val peaks = a.optJSONArray("waveformPeaks")?.let { arr ->
                    (0 until arr.length()).map { arr.optDouble(it, 0.3).toFloat() }
                } ?: emptyList()
                AudioTrack(
                    id = a.optString("id", UUID.randomUUID().toString()),
                    title = a.optString("title", "Audio"),
                    uriString = a.optString("uriString"),
                    sourceDurationMs = a.optLong("sourceDurationMs", 6000L),
                    trimStartMs = a.optLong("trimStartMs", 0L),
                    trimEndMs = a.optLong("trimEndMs", 6000L),
                    startOnTimelineMs = a.optLong("startOnTimelineMs", 0L),
                    volume = a.optDouble("volume", 0.85).toFloat(),
                    fadeIn = a.optBoolean("fadeIn", false),
                    fadeOut = a.optBoolean("fadeOut", true),
                    waveformPeaks = peaks,
                )
            }

            val voObj = root.optJSONObject("voiceOverTrack")
            val voTrack = voObj?.let { v ->
                val peaks = v.optJSONArray("waveformPeaks")?.let { arr ->
                    (0 until arr.length()).map { arr.optDouble(it, 0.3).toFloat() }
                } ?: emptyList()
                VoiceOverTrack(
                    id = v.optString("id", UUID.randomUUID().toString()),
                    title = v.optString("title", "Voice Over"),
                    uriString = v.optString("uriString"),
                    sourceDurationMs = v.optLong("sourceDurationMs", 4000L),
                    startOnTimelineMs = v.optLong("startOnTimelineMs", 0L),
                    volume = v.optDouble("volume", 1.0).toFloat(),
                    waveformPeaks = peaks,
                )
            }

            val ovArr = root.optJSONArray("overlays") ?: JSONArray()
            val overlays = (0 until ovArr.length()).mapNotNull { i ->
                val o = ovArr.optJSONObject(i) ?: return@mapNotNull null
                val kfs = decodeKeyframes(o.optJSONArray("keyframes"))
                val mask = o.optJSONObject("mask")?.let(::decodeMask) ?: MaskSettings()
                when (o.optString("type")) {
                    "text" -> OverlayItem.TextOverlay(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        text = o.optString("text", "Text"),
                        font = safeEnum(o.optString("font"), EditorFontOption.BEBAS_NEUE),
                        fontSizeSp = o.optDouble("fontSizeSp", 24.0).toFloat(),
                        colorArgb = o.optLong("colorArgb", 0xFFFFFFFFL),
                        showBackground = o.optBoolean("showBackground", true),
                        bgColorArgb = o.optLong("bgColorArgb", 0xCC0B0D12L),
                        showOutline = o.optBoolean("showOutline", false),
                        outlineColorArgb = o.optLong("outlineColorArgb", 0xFF000000L),
                        outlineWidthDp = o.optDouble("outlineWidthDp", 3.5).toFloat(),
                        showShadow = o.optBoolean("showShadow", true),
                        useGoldGradient = o.optBoolean("useGoldGradient", false),
                        isNeonGradient = o.optBoolean("isNeonGradient", false),
                        glowColorArgb = if (o.has("glowColorArgb")) o.optLong("glowColorArgb") else null,
                        glowRadiusDp = o.optDouble("glowRadiusDp", 0.0).toFloat(),
                        alignment = safeEnum(o.optString("alignment"), OverlayTextAlign.CENTER),
                        animation = safeEnum(o.optString("animation"), TextEntranceAnimation.POP),
                        stylePreset = safeEnum(o.optString("stylePreset"), TextStylePreset.BOLD_PILL),
                        xNorm = o.optDouble("xNorm", 0.5).toFloat(),
                        yNorm = o.optDouble("yNorm", 0.72).toFloat(),
                        scale = o.optDouble("scale", 1.0).toFloat(),
                        rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat(),
                        opacity = o.optDouble("opacity", 1.0).toFloat(),
                        startMs = o.optLong("startMs", 0L),
                        endMs = o.optLong("endMs", 4000L),
                        keyframes = kfs,
                        mask = mask,
                    )
                    "sticker" -> OverlayItem.StickerOverlay(
                        id = o.optString("id", UUID.randomUUID().toString()),
                        symbol = o.optString("symbol", "✨"),
                        caption = o.optString("caption", ""),
                        accentArgb = o.optLong("accentArgb", 0xFF00E5FFL),
                        category = safeEnum(o.optString("category"), StickerCategory.EMOJIS),
                        isBadgeStyle = o.optBoolean("isBadgeStyle", false),
                        customImageUri = if (o.has("customImageUri")) o.optString("customImageUri") else null,
                        xNorm = o.optDouble("xNorm", 0.5).toFloat(),
                        yNorm = o.optDouble("yNorm", 0.35).toFloat(),
                        scale = o.optDouble("scale", 1.0).toFloat(),
                        rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat(),
                        opacity = o.optDouble("opacity", 1.0).toFloat(),
                        startMs = o.optLong("startMs", 0L),
                        endMs = o.optLong("endMs", 4000L),
                        keyframes = kfs,
                        mask = mask,
                    )
                    else -> null
                }
            }

            val beatArr = root.optJSONArray("beatMarkersMs") ?: JSONArray()
            val beats = (0 until beatArr.length()).map { beatArr.optLong(it, 0L) }

            val capObj = root.optJSONObject("captions")
            val captions = if (capObj != null) {
                val wArr = capObj.optJSONArray("words") ?: JSONArray()
                val words = (0 until wArr.length()).mapNotNull { i ->
                    val w = wArr.optJSONObject(i) ?: return@mapNotNull null
                    CaptionWord(
                        id = w.optString("id", UUID.randomUUID().toString()),
                        text = w.optString("text"),
                        startMs = w.optLong("startMs", 0L),
                        endMs = w.optLong("endMs", 300L),
                    )
                }
                CaptionSettings(
                    words = words,
                    style = safeEnum(capObj.optString("style"), CaptionStylePreset.BOLD_VIRAL_POP),
                    font = safeEnum(capObj.optString("font"), EditorFontOption.BEBAS_NEUE),
                    fontSizeSp = capObj.optDouble("fontSizeSp", 24.0).toFloat(),
                    yNorm = capObj.optDouble("yNorm", 0.78).toFloat(),
                    highlightColorArgb = capObj.optLong("highlightColorArgb", 0xFFFFD60AL),
                    baseColorArgb = capObj.optLong("baseColorArgb", 0xFFFFFFFFL),
                    enabledInExport = capObj.optBoolean("enabledInExport", true),
                    language = safeEnum(capObj.optString("language"), CaptionLanguageOption.AUTO),
                )
            } else CaptionSettings()

            EditorUiState(
                aspectRatio = aspect,
                clips = clips,
                collage = collage,
                audioTrack = audioTrack,
                voiceOverTrack = voTrack,
                audioPolish = polish,
                originalVolume = root.optDouble("originalVolume", 0.85).toFloat(),
                isMuted = root.optBoolean("isMuted", false),
                filterPreset = filter,
                filterIntensity = root.optDouble("filterIntensity", 1.0).toFloat(),
                effects = effects,
                overlays = overlays,
                beatMarkersMs = beats,
                estimatedBpm = root.optInt("estimatedBpm", 0),
                snapToBeat = root.optBoolean("snapToBeat", true),
                captions = captions,
            )
        } catch (_: Exception) {
            null
        }
    }

    private fun encodeClipSource(source: ClipSource): JSONObject = JSONObject().apply {
        when (source) {
            is ClipSource.DeviceUri -> {
                put("kind", "uri")
                put("uriString", source.uriString)
                put("displayName", source.displayName)
            }
            is ClipSource.SampleDrawable -> {
                put("kind", "res")
                put("resId", source.resId)
                put("displayName", source.displayName)
            }
        }
    }

    private fun decodeClipSource(obj: JSONObject): ClipSource? = when (obj.optString("kind")) {
        "uri" -> ClipSource.DeviceUri(obj.optString("uriString"), obj.optString("displayName", "Clip"))
        "res" -> ClipSource.SampleDrawable(obj.optInt("resId"), obj.optString("displayName", "Sample"))
        else -> null
    }

    private fun encodeCrop(c: CropSettings): JSONObject = JSONObject().apply {
        put("left", c.left.toDouble())
        put("top", c.top.toDouble())
        put("right", c.right.toDouble())
        put("bottom", c.bottom.toDouble())
        put("rotationDeg", c.rotationDeg)
        put("flipH", c.flipH)
        put("flipV", c.flipV)
    }

    private fun decodeCrop(obj: JSONObject): CropSettings = CropSettings(
        left = obj.optDouble("left", 0.0).toFloat(),
        top = obj.optDouble("top", 0.0).toFloat(),
        right = obj.optDouble("right", 1.0).toFloat(),
        bottom = obj.optDouble("bottom", 1.0).toFloat(),
        rotationDeg = obj.optInt("rotationDeg", 0),
        flipH = obj.optBoolean("flipH", false),
        flipV = obj.optBoolean("flipV", false),
    )

    private fun encodeMask(m: MaskSettings): JSONObject = JSONObject().apply {
        put("shape", m.shape.name)
        put("centerX", m.centerX.toDouble())
        put("centerY", m.centerY.toDouble())
        put("size", m.size.toDouble())
        put("rotationDeg", m.rotationDeg.toDouble())
        put("feather", m.feather.toDouble())
        put("invert", m.invert)
    }

    private fun decodeMask(obj: JSONObject): MaskSettings = MaskSettings(
        shape = safeEnum(obj.optString("shape"), MaskShape.NONE),
        centerX = obj.optDouble("centerX", 0.5).toFloat(),
        centerY = obj.optDouble("centerY", 0.5).toFloat(),
        size = obj.optDouble("size", 0.65).toFloat(),
        rotationDeg = obj.optDouble("rotationDeg", 0.0).toFloat(),
        feather = obj.optDouble("feather", 0.08).toFloat(),
        invert = obj.optBoolean("invert", false),
    )

    private fun encodeKeyframes(kfs: List<KeyframePoint>): JSONArray = JSONArray().apply {
        kfs.forEach { kf ->
            put(JSONObject().apply {
                put("id", kf.id)
                put("timeMs", kf.timeMs)
                put("xNorm", kf.xNorm.toDouble())
                put("yNorm", kf.yNorm.toDouble())
                put("scale", kf.scale.toDouble())
                put("rotationDeg", kf.rotationDeg.toDouble())
                put("opacity", kf.opacity.toDouble())
                put("easing", kf.easing.name)
            })
        }
    }

    private fun decodeKeyframes(arr: JSONArray?): List<KeyframePoint> {
        if (arr == null) return emptyList()
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            KeyframePoint(
                id = o.optString("id", UUID.randomUUID().toString()),
                timeMs = o.optLong("timeMs", 0L),
                xNorm = o.optDouble("xNorm", 0.5).toFloat(),
                yNorm = o.optDouble("yNorm", 0.5).toFloat(),
                scale = o.optDouble("scale", 1.0).toFloat(),
                rotationDeg = o.optDouble("rotationDeg", 0.0).toFloat(),
                opacity = o.optDouble("opacity", 1.0).toFloat(),
                easing = safeEnum(o.optString("easing"), KeyframeEasing.EASE_IN_OUT),
            )
        }
    }

    private inline fun <reified T : Enum<T>> safeEnum(name: String, fallback: T): T {
        return try {
            enumValueOf<T>(name)
        } catch (_: Exception) {
            fallback
        }
    }
}
