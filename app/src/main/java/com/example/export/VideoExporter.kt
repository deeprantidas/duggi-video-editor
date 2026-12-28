package com.example.export

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaExtractor
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.media.MediaMuxer
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.view.Surface
import androidx.core.content.res.ResourcesCompat
import com.example.data.CubeLutStore
import com.example.model.AspectRatioPreset
import com.example.model.CaptionSettings
import com.example.model.CaptionStylePreset
import com.example.model.ClipSource
import com.example.model.CollageLayout
import com.example.model.CropSettings
import com.example.model.CubeLut3D
import com.example.model.EditorFontOption
import com.example.model.EditorUiState
import com.example.model.MaskSettings
import com.example.model.MediaKind
import com.example.model.OverlayItem
import com.example.model.OverlayTextAlign
import com.example.model.ResolvedTransform
import com.example.model.TextStylePreset
import com.example.model.computeAnimatedEffects
import com.example.model.computeTextAnimation
import com.example.model.LyricsBackgroundMode
import com.example.model.VisualizerStyle
import com.example.model.drawInstaFilterOverlayOnCanvas
import com.example.model.drawMaskAlphaOnCanvas
import com.example.model.interpolateKeyframes
import com.example.ui.components.drawAudioVisualizerOnCanvas
import com.example.ui.components.drawLyricsBackgroundOnCanvas
import com.example.ui.components.drawLyricsVideoOnCanvas
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.nio.ByteBuffer
import kotlin.math.max
import kotlin.math.min

data class ExportResult(
    val uri: Uri,
    val fileName: String,
    val sizeBytes: Long,
    val resolution: String,
    val includedAudio: Boolean,
)

/**
 * Encodes the live Duggi Video Editor timeline (single clips or multi-slot Collage, crop/rotate/flip,
 * composed ColorMatrix effects, Blur, Vignette, Fade/Zoom Pulse/Glitch/Shake animations,
 * custom PNG/WebP stickers, Google Fonts with stroke/shadow/box/alignment/entrance animations,
 * keyframe interpolation (X/Y, scale, rotation, opacity), speed-ramp timing, and feathered shape masks)
 * into a real H.264 MP4 file saved to Movies/Duggi Video Editor.
 */
class VideoExporter(private val context: Context) {

    suspend fun export(
        state: EditorUiState,
        onProgress: (Float, String) -> Unit,
    ): ExportResult = withContext(Dispatchers.IO) {
        val width = state.customExportWidth ?: state.aspectRatio.exportWidth
        val height = state.customExportHeight ?: state.aspectRatio.exportHeight
        val fps = 24
        val totalDurationMs = state.totalDurationMs.coerceIn(1000L, 60_000L)
        val totalFrames = ((totalDurationMs / 1000.0) * fps).toInt().coerceAtLeast(fps)

        val presetSlug = when (state.aspectRatio) {
            AspectRatioPreset.RATIO_9_16 -> "reel"
            AspectRatioPreset.RATIO_16_9 -> "1080p"
            AspectRatioPreset.RATIO_4_5 -> "feed"
            AspectRatioPreset.RATIO_1_1 -> "square"
        }
        val shortStamp = (System.currentTimeMillis() % 1_000_000L).toString().padStart(6, '0')
        val fileName = "duggi-edit-${presetSlug}-${shortStamp}.mp4"
        val tempFile = File(context.cacheDir, fileName)
        if (tempFile.exists()) tempFile.delete()

        onProgress(0.05f, "Preparing media & fonts...")

        val bitmapCache = mutableMapOf<String, Bitmap>()
        val typefaceCache = mutableMapOf<EditorFontOption, Typeface>()
        val retrieverCache = mutableMapOf<String, MediaMetadataRetriever>()

        fun getTypeface(font: EditorFontOption): Typeface {
            typefaceCache[font]?.let { return it }
            val loaded = try {
                ResourcesCompat.getFont(context, font.fontRes) ?: Typeface.DEFAULT_BOLD
            } catch (_: Exception) {
                Typeface.DEFAULT_BOLD
            }
            typefaceCache[font] = loaded
            return loaded
        }

        fun getPhotoBitmap(source: ClipSource): Bitmap? {
            val key = source.cacheKey()
            bitmapCache[key]?.let { return it }
            val loaded = decodeSampledBitmap(source, max(width, height))
            if (loaded != null) bitmapCache[key] = loaded
            return loaded
        }

        fun getStickerBitmap(uriString: String): Bitmap? {
            val key = "stk:$uriString"
            bitmapCache[key]?.let { return it }
            val loaded = decodeSampledBitmap(ClipSource.DeviceUri(uriString, "sticker"), 512)
            if (loaded != null) bitmapCache[key] = loaded
            return loaded
        }

        fun getVideoFrame(source: ClipSource, timeMs: Long): Bitmap? {
            if (source !is ClipSource.DeviceUri) return null
            val retriever = retrieverCache.getOrPut(source.uriString) {
                MediaMetadataRetriever().apply {
                    try {
                        setDataSource(context, Uri.parse(source.uriString))
                    } catch (_: Exception) {}
                }
            }
            return try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        timeMs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                        width,
                        height,
                    )
                } else {
                    retriever.getFrameAtTime(
                        timeMs * 1000L,
                        MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    )
                }
            } catch (_: Exception) {
                null
            }
        }

        val mime = MediaFormat.MIMETYPE_VIDEO_AVC
        val format = MediaFormat.createVideoFormat(mime, width, height).apply {
            setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatSurface)
            setInteger(MediaFormat.KEY_BIT_RATE, 3_800_000)
            setInteger(MediaFormat.KEY_FRAME_RATE, fps)
            setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
        }

        var encoder: MediaCodec? = null
        var inputSurface: Surface? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var videoTrackIndex = -1
        var includedAudio = false

        try {
            encoder = MediaCodec.createEncoderByType(mime).apply {
                configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            }
            inputSurface = encoder.createInputSurface()
            encoder.start()

            muxer = MediaMuxer(tempFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val activeEncoder = encoder
            val activeMuxer = muxer
            val bufferInfo = MediaCodec.BufferInfo()

            val activeLut = CubeLutStore(context).getLutById(state.colorGrading.activeLutId)
            val usePixelGrading = state.colorGrading.hasAnyGrading
            val composedMatrix = ColorMatrix(
                if (usePixelGrading) {
                    // Lift/Gamma/Gain + 3D LUT are baked per-pixel with tonal-band weighting;
                    // apply only basic Effects matrix on Canvas paint to avoid double-grading.
                    state.effects.buildColorMatrix(state.filterPreset, state.filterIntensity)
                } else {
                    state.effects.buildColorMatrix(state.filterPreset, state.filterIntensity)
                },
            )
            val mediaPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
                colorFilter = ColorMatrixColorFilter(composedMatrix)
            }
            val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                color = state.collage.borderColorArgb.toInt()
            }
            val bgPaint = Paint().apply { color = Color.parseColor("#0B0D12") }
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeJoin = Paint.Join.ROUND
            }
            val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val fadePaint = Paint()
            val glitchPaint = Paint()
            val maskPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            val vignetteAlpha = (state.effects.vignette * 220f).toInt().coerceIn(0, 230)
            val vignettePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    width / 2f,
                    height / 2f,
                    max(width, height) * 0.65f,
                    intArrayOf(Color.TRANSPARENT, Color.argb(vignetteAlpha, 0, 0, 0)),
                    floatArrayOf(0.42f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }

            fun drainEncoder(endOfStream: Boolean) {
                if (endOfStream) activeEncoder.signalEndOfInputStream()
                while (true) {
                    val outputIndex = activeEncoder.dequeueOutputBuffer(bufferInfo, 10_000L)
                    if (outputIndex == MediaCodec.INFO_TRY_AGAIN_LATER) {
                        if (!endOfStream) break
                    } else if (outputIndex == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED) {
                        if (!muxerStarted) {
                            videoTrackIndex = activeMuxer.addTrack(activeEncoder.outputFormat)
                            activeMuxer.start()
                            muxerStarted = true
                        }
                    } else if (outputIndex >= 0) {
                        val encodedData = activeEncoder.getOutputBuffer(outputIndex)
                        if (encodedData != null && bufferInfo.size > 0 && muxerStarted) {
                            if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0) {
                                encodedData.position(bufferInfo.offset)
                                encodedData.limit(bufferInfo.offset + bufferInfo.size)
                                activeMuxer.writeSampleData(videoTrackIndex, encodedData, bufferInfo)
                            }
                        }
                        activeEncoder.releaseOutputBuffer(outputIndex, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) break
                    }
                }
            }

            for (frameIndex in 0 until totalFrames) {
                val timeMs = ((frameIndex * 1000.0) / fps).toLong()
                if (frameIndex % 6 == 0) {
                    val progress = 0.08f + (frameIndex.toFloat() / totalFrames.toFloat()) * 0.78f
                    onProgress(progress, "Encoding frame ${frameIndex + 1} / $totalFrames")
                }

                val animFx = computeAnimatedEffects(state.effects, timeMs, totalDurationMs)
                val canvas: Canvas = inputSurface.lockCanvas(null)
                try {
                    canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), bgPaint)

                    // Base media with zoom pulse & shake offset
                    canvas.save()
                    canvas.translate(
                        width * 0.5f + animFx.offsetXFraction * width,
                        height * 0.5f + animFx.offsetYFraction * height,
                    )
                    canvas.scale(animFx.zoomFactor, animFx.zoomFactor)
                    canvas.translate(-width * 0.5f, -height * 0.5f)

                    if (state.collage.isActive) {
                        drawCollageFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            state = state,
                            timeMs = timeMs,
                            blurDp = state.effects.blurDp,
                            activeLut = activeLut,
                            mediaPaint = mediaPaint,
                            borderPaint = borderPaint,
                            getPhotoBitmap = ::getPhotoBitmap,
                            getVideoFrame = ::getVideoFrame,
                        )
                    } else {
                        drawSingleClipFrame(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            state = state,
                            timeMs = timeMs,
                            blurDp = state.effects.blurDp,
                            activeLut = activeLut,
                            mediaPaint = mediaPaint,
                            maskPaint = maskPaint,
                            getPhotoBitmap = ::getPhotoBitmap,
                            getVideoFrame = ::getVideoFrame,
                        )
                    }
                    canvas.restore()

                    // Lyrics Video background (Gradient / Blurred Photo) + dark dimmer
                    if (state.lyricsVideo.bgMode != LyricsBackgroundMode.TIMELINE_MEDIA ||
                        (state.lyricsVideo.lines.isNotEmpty() && state.lyricsVideo.bgDimmer > 0.01f)
                    ) {
                        val bgBmp = state.lyricsVideo.bgPhotoUri?.let { uriStr ->
                            getPhotoBitmap(ClipSource.DeviceUri(uriStr, "lyrics_bg"))
                        }
                        drawLyricsBackgroundOnCanvas(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            settings = state.lyricsVideo,
                            bgPhotoBitmap = bgBmp,
                            mediaPaint = mediaPaint,
                            blurFn = ::fastDownscaleBlur,
                        )
                    }

                    // Audio-reactive visualizer overlay
                    if (state.lyricsVideo.visualizerStyle != VisualizerStyle.NONE) {
                        drawAudioVisualizerOnCanvas(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            settings = state.lyricsVideo,
                            timeMs = timeMs,
                            totalDurationMs = totalDurationMs,
                            audioTrack = state.audioTrack,
                            beatMarkersMs = state.beatMarkersMs,
                        )
                    }

                    // Insta Filter tint wash, warm radial glow & vignette overlay (matches live preview)
                    if (state.filterPreset != com.example.model.FilterPreset.NONE && state.filterIntensity > 0.01f) {
                        drawInstaFilterOverlayOnCanvas(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            preset = state.filterPreset,
                            intensity = state.filterIntensity,
                        )
                    }

                    if (vignetteAlpha > 4) {
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), vignettePaint)
                    }

                    if (animFx.glitchActive) {
                        glitchPaint.color = Color.argb(46, 0, 229, 255)
                        val y1 = height * (0.18f + animFx.glitchPhase * 0.4f)
                        canvas.drawRect(0f, y1, width.toFloat(), y1 + height * 0.07f, glitchPaint)
                        glitchPaint.color = Color.argb(50, 255, 77, 109)
                        val y2 = height * (0.58f - animFx.glitchPhase * 0.3f)
                        canvas.drawRect(0f, y2, width.toFloat(), y2 + height * 0.055f, glitchPaint)
                    }

                    drawOverlays(
                        canvas = canvas,
                        width = width.toFloat(),
                        height = height.toFloat(),
                        overlays = state.overlays,
                        timeMs = timeMs,
                        textPaint = textPaint,
                        strokePaint = strokePaint,
                        pillPaint = pillPaint,
                        maskPaint = maskPaint,
                        getTypeface = ::getTypeface,
                        getStickerBitmap = ::getStickerBitmap,
                    )

                    if (state.captions.enabledInExport && state.captions.words.isNotEmpty()) {
                        drawKineticCaptions(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            captions = state.captions,
                            timeMs = timeMs,
                            textPaint = textPaint,
                            pillPaint = pillPaint,
                            getTypeface = ::getTypeface,
                        )
                    }

                    if (state.lyricsVideo.enabledInExport && state.lyricsVideo.lines.isNotEmpty()) {
                        drawLyricsVideoOnCanvas(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            settings = state.lyricsVideo,
                            timeMs = timeMs,
                            beatMarkersMs = state.beatMarkersMs,
                            textPaint = textPaint,
                            strokePaint = strokePaint,
                            pillPaint = pillPaint,
                            getTypeface = ::getTypeface,
                        )
                    }

                    if (animFx.blackFadeAlpha > 0.01f) {
                        fadePaint.color = Color.argb((animFx.blackFadeAlpha * 255).toInt().coerceIn(0, 255), 0, 0, 0)
                        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), fadePaint)
                    }

                    if (state.includeExportWatermark) {
                        drawDuggiWatermark(
                            canvas = canvas,
                            width = width.toFloat(),
                            height = height.toFloat(),
                            pillPaint = pillPaint,
                            textPaint = textPaint,
                        )
                    }
                } finally {
                    inputSurface.unlockCanvasAndPost(canvas)
                }
                drainEncoder(false)
            }

            onProgress(0.88f, "Finalizing MP4 container...")
            drainEncoder(true)

            activeEncoder.stop()
            activeEncoder.release()
            encoder = null
            inputSurface.release()
            inputSurface = null

            if (muxerStarted) activeMuxer.stop()
            activeMuxer.release()
            muxer = null

            val audioTrack = state.audioTrack
            val hasAnyExportAudio = !state.isMuted && (
                (audioTrack != null && audioTrack.volume > 0.01f) ||
                    (state.voiceOverTrack != null && state.voiceOverTrack.volume > 0.01f) ||
                    state.sfxPlacements.isNotEmpty() ||
                    (state.originalVolume > 0.01f && state.clips.any { it.kind == MediaKind.VIDEO && it.source is ClipSource.DeviceUri })
                )
            var finalFile = tempFile
            if (hasAnyExportAudio) {
                onProgress(0.92f, "Mastering audio (DSP / Ducking / SFX)...")
                val muxedWithAudio = File(context.cacheDir, "mux_$fileName")
                val needsDspOrMix = state.audioPolish.autoDuckEnabled ||
                    state.audioPolish.videoDenoiseEnabled ||
                    state.audioPolish.voiceOverDenoiseEnabled ||
                    state.voiceOverTrack != null ||
                    state.sfxPlacements.isNotEmpty() ||
                    (audioTrack != null && (audioTrack.fadeIn || audioTrack.fadeOut || audioTrack.volume < 0.98f))
                val ok = if (needsDspOrMix) {
                    AudioExportProcessor.mixPolishAndMux(
                        context = context,
                        videoFile = tempFile,
                        state = state,
                        totalDurationMs = totalDurationMs,
                        outFile = muxedWithAudio,
                    )
                } else false

                val finalOk = if (ok && muxedWithAudio.exists() && muxedWithAudio.length() > 0L) {
                    true
                } else if (audioTrack != null) {
                    tryMuxAudioPassthrough(
                        videoFile = tempFile,
                        audioUri = Uri.parse(audioTrack.uriString),
                        trimStartMs = audioTrack.trimStartMs,
                        maxDurationMs = totalDurationMs,
                        outFile = muxedWithAudio,
                    )
                } else {
                    false
                }
                if (finalOk && muxedWithAudio.exists() && muxedWithAudio.length() > 0L) {
                    finalFile = muxedWithAudio
                    includedAudio = true
                }
            }

            onProgress(0.96f, "Saving to Movies/Duggi Video Editor...")
            val savedUri = publishToMediaStore(finalFile, fileName)
            val sizeBytes = finalFile.length()
            if (finalFile != tempFile) tempFile.delete()

            onProgress(1f, "Done!")
            ExportResult(
                uri = savedUri,
                fileName = fileName,
                sizeBytes = sizeBytes,
                resolution = "${width}x${height}",
                includedAudio = includedAudio,
            )
        } finally {
            bitmapCache.values.forEach { if (!it.isRecycled) it.recycle() }
            retrieverCache.values.forEach { try { it.release() } catch (_: Exception) {} }
            try { encoder?.stop() } catch (_: Exception) {}
            try { encoder?.release() } catch (_: Exception) {}
            try { inputSurface?.release() } catch (_: Exception) {}
            try { if (muxerStarted) muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun drawWithOptionalMask(
        canvas: Canvas,
        bounds: RectF,
        mask: MaskSettings,
        alphaInt: Int,
        maskPaint: Paint,
        drawContent: () -> Unit,
    ) {
        if (alphaInt <= 0) return
        if (!mask.isActive) {
            if (alphaInt < 255) {
                val layer = canvas.saveLayerAlpha(bounds, alphaInt)
                drawContent()
                canvas.restoreToCount(layer)
            } else {
                drawContent()
            }
            return
        }

        val outerLayer = canvas.saveLayerAlpha(bounds, alphaInt)
        drawContent()

        val xferPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            xfermode = PorterDuffXfermode(
                if (mask.invert) PorterDuff.Mode.DST_OUT else PorterDuff.Mode.DST_IN,
            )
        }
        val maskLayer = canvas.saveLayer(bounds, xferPaint)
        canvas.translate(bounds.left, bounds.top)
        drawMaskAlphaOnCanvas(
            canvas = canvas,
            width = bounds.width().coerceAtLeast(1f),
            height = bounds.height().coerceAtLeast(1f),
            mask = mask,
            paint = maskPaint,
        )
        canvas.restoreToCount(maskLayer)
        canvas.restoreToCount(outerLayer)
    }

    private fun drawSingleClipFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        state: EditorUiState,
        timeMs: Long,
        blurDp: Float,
        activeLut: CubeLut3D?,
        mediaPaint: Paint,
        maskPaint: Paint,
        getPhotoBitmap: (ClipSource) -> Bitmap?,
        getVideoFrame: (ClipSource, Long) -> Bitmap?,
    ) {
        if (state.clips.isEmpty()) return
        var acc = 0L
        var active = state.clips.last()
        var localMs = 0L
        for (clip in state.clips) {
            val end = acc + clip.durationMs
            if (timeMs < end) {
                active = clip
                localMs = (timeMs - acc).coerceAtLeast(0L)
                break
            }
            acc = end
        }
        val progress = (localMs.toFloat() / active.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
        val sourceMs = active.speed.mapProgressToSourceMs(
            progressNorm = progress,
            sourceTrimStartMs = active.trimStartMs,
            sourceTrimSpanMs = active.rawTrimDurationMs,
        )
        val raw = if (active.kind == MediaKind.VIDEO) {
            getVideoFrame(active.source, sourceMs)
        } else {
            getPhotoBitmap(active.source)
        } ?: return

        val blurred = if (blurDp > 0.5f) fastDownscaleBlur(raw, blurDp) else raw
        val bitmap = if (state.colorGrading.hasAnyGrading) {
            state.colorGrading.applyExactGradingToBitmap(blurred, activeLut, recycleSource = (blurred !== raw))
        } else blurred
        val srcFrac = ((sourceMs - active.trimStartMs).toFloat() / active.rawTrimDurationMs.coerceAtLeast(1L).toFloat())
            .coerceIn(0f, 1f)
        val kenBurnsScale = if (active.kind == MediaKind.PHOTO) 1.0f + 0.08f * srcFrac else 1.0f

        val clipKf = interpolateKeyframes(
            keyframes = active.keyframes,
            localTimeMs = localMs,
            fallback = ResolvedTransform(0.5f, 0.5f, 1f, 0f, active.opacity),
        )
        val alphaInt = (clipKf.opacity * 255f).toInt().coerceIn(0, 255)
        val frameBounds = RectF(0f, 0f, width, height)

        drawWithOptionalMask(
            canvas = canvas,
            bounds = frameBounds,
            mask = active.mask,
            alphaInt = alphaInt,
            maskPaint = maskPaint,
        ) {
            canvas.save()
            canvas.translate(
                width * 0.5f + (clipKf.xNorm - 0.5f) * width,
                height * 0.5f + (clipKf.yNorm - 0.5f) * height,
            )
            canvas.rotate(clipKf.rotationDeg)
            canvas.scale(clipKf.scale, clipKf.scale)
            canvas.translate(-width * 0.5f, -height * 0.5f)
            drawBitmapTransformed(canvas, bitmap, frameBounds, active.crop, kenBurnsScale, mediaPaint)
            canvas.restore()
        }

        if (bitmap !== raw && !bitmap.isRecycled) bitmap.recycle()
        if (active.kind == MediaKind.VIDEO && !raw.isRecycled) raw.recycle()
    }

    private fun drawCollageFrame(
        canvas: Canvas,
        width: Float,
        height: Float,
        state: EditorUiState,
        timeMs: Long,
        blurDp: Float,
        activeLut: CubeLut3D?,
        mediaPaint: Paint,
        borderPaint: Paint,
        getPhotoBitmap: (ClipSource) -> Bitmap?,
        getVideoFrame: (ClipSource, Long) -> Bitmap?,
    ) {
        val collage = state.collage
        val scaleFactor = width / 360f
        val gap = collage.borderThicknessDp * scaleFactor
        val radius = collage.cornerRadiusDp * scaleFactor
        canvas.drawColor(collage.borderColorArgb.toInt())

        val rects = computeCollageRects(collage.layout, width, height, gap)
        val progress = (timeMs.toFloat() / collage.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)

        rects.forEachIndexed { idx, rect ->
            val slot = collage.slots.getOrNull(idx) ?: return@forEachIndexed
            val path = Path().apply { addRoundRect(rect, radius, radius, Path.Direction.CW) }
            canvas.save()
            canvas.clipPath(path)

            val source = slot.source
            if (source != null) {
                val raw = if (slot.kind == MediaKind.VIDEO) {
                    getVideoFrame(source, timeMs % slot.videoDurationMs.coerceAtLeast(1000L))
                } else {
                    getPhotoBitmap(source)
                }
                if (raw != null) {
                    val blurred = if (blurDp > 0.5f) fastDownscaleBlur(raw, blurDp) else raw
                    val bitmap = if (state.colorGrading.hasAnyGrading) {
                        state.colorGrading.applyExactGradingToBitmap(blurred, activeLut, recycleSource = (blurred !== raw))
                    } else blurred
                    val zoom = if (slot.kind == MediaKind.PHOTO) 1.0f + 0.04f * progress else 1.0f
                    drawBitmapTransformed(canvas, bitmap, rect, slot.crop, zoom, mediaPaint)
                    if (bitmap !== raw && !bitmap.isRecycled) bitmap.recycle()
                    if (slot.kind == MediaKind.VIDEO && !raw.isRecycled) raw.recycle()
                }
            }
            canvas.restore()
            if (gap > 0.5f) {
                borderPaint.strokeWidth = gap * 0.5f
                canvas.drawPath(path, borderPaint)
            }
        }
    }

    private fun fastDownscaleBlur(src: Bitmap, blurDp: Float): Bitmap {
        val factor = (1f + blurDp * 1.4f).coerceIn(2f, 16f)
        val w = (src.width / factor).toInt().coerceAtLeast(8)
        val h = (src.height / factor).toInt().coerceAtLeast(8)
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val result = Bitmap.createScaledBitmap(small, src.width, src.height, true)
        if (small !== result && !small.isRecycled) small.recycle()
        return result
    }

    private fun computeCollageRects(layout: CollageLayout, w: Float, h: Float, gap: Float): List<RectF> =
        when (layout) {
            CollageLayout.NONE -> listOf(RectF(0f, 0f, w, h))
            CollageLayout.SPLIT_SIDE_BY_SIDE -> listOf(
                RectF(gap, gap, w / 2f - gap / 2f, h - gap),
                RectF(w / 2f + gap / 2f, gap, w - gap, h - gap),
            )
            CollageLayout.SPLIT_TOP_BOTTOM -> listOf(
                RectF(gap, gap, w - gap, h / 2f - gap / 2f),
                RectF(gap, h / 2f + gap / 2f, w - gap, h - gap),
            )
            CollageLayout.GRID_3 -> listOf(
                RectF(gap, gap, w - gap, h / 2f - gap / 2f),
                RectF(gap, h / 2f + gap / 2f, w / 2f - gap / 2f, h - gap),
                RectF(w / 2f + gap / 2f, h / 2f + gap / 2f, w - gap, h - gap),
            )
            CollageLayout.GRID_4 -> listOf(
                RectF(gap, gap, w / 2f - gap / 2f, h / 2f - gap / 2f),
                RectF(w / 2f + gap / 2f, gap, w - gap, h / 2f - gap / 2f),
                RectF(gap, h / 2f + gap / 2f, w / 2f - gap / 2f, h - gap),
                RectF(w / 2f + gap / 2f, h / 2f + gap / 2f, w - gap, h - gap),
            )
        }

    private fun drawBitmapTransformed(
        canvas: Canvas,
        bitmap: Bitmap,
        destRect: RectF,
        crop: CropSettings,
        extraZoom: Float,
        paint: Paint,
    ) {
        val c = crop.normalized()
        val srcLeft = (c.left * bitmap.width).toInt().coerceIn(0, bitmap.width - 1)
        val srcTop = (c.top * bitmap.height).toInt().coerceIn(0, bitmap.height - 1)
        val srcRight = (c.right * bitmap.width).toInt().coerceIn(srcLeft + 1, bitmap.width)
        val srcBottom = (c.bottom * bitmap.height).toInt().coerceIn(srcTop + 1, bitmap.height)
        val srcRect = Rect(srcLeft, srcTop, srcRight, srcBottom)
        val srcW = srcRect.width().toFloat()
        val srcH = srcRect.height().toFloat()
        val rotated = c.rotationDeg == 90 || c.rotationDeg == 270
        val effW = if (rotated) srcH else srcW
        val effH = if (rotated) srcW else srcH
        val baseScale = max(destRect.width() / effW, destRect.height() / effH) * extraZoom

        canvas.save()
        canvas.clipRect(destRect)
        canvas.translate(destRect.centerX(), destRect.centerY())
        canvas.scale(if (c.flipH) -baseScale else baseScale, if (c.flipV) -baseScale else baseScale)
        canvas.rotate(c.rotationDeg.toFloat())
        canvas.drawBitmap(bitmap, srcRect, RectF(-srcW / 2f, -srcH / 2f, srcW / 2f, srcH / 2f), paint)
        canvas.restore()
    }

    private fun drawOverlays(
        canvas: Canvas,
        width: Float,
        height: Float,
        overlays: List<OverlayItem>,
        timeMs: Long,
        textPaint: Paint,
        strokePaint: Paint,
        pillPaint: Paint,
        maskPaint: Paint,
        getTypeface: (EditorFontOption) -> Typeface,
        getStickerBitmap: (String) -> Bitmap?,
    ) {
        val scaleBase = width / 360f
        overlays.forEach { item ->
            if (timeMs !in item.startMs..item.endMs) return@forEach
            val localMs = (timeMs - item.startMs).coerceAtLeast(0L)
            val resolvedKf = interpolateKeyframes(
                keyframes = item.keyframes,
                localTimeMs = localMs,
                fallback = ResolvedTransform(item.xNorm, item.yNorm, item.scale, item.rotationDeg, item.opacity),
            )
            val anim = if (item is OverlayItem.TextOverlay) {
                computeTextAnimation(
                    animation = item.animation,
                    localMs = localMs,
                    durationMs = (item.endMs - item.startMs).coerceAtLeast(400L),
                )
            } else com.example.model.OverlayAnimState()

            val cx = resolvedKf.xNorm * width
            val cy = (resolvedKf.yNorm + anim.offsetYFraction) * height
            val combinedAlpha = (resolvedKf.opacity * anim.alpha).coerceIn(0f, 1f)
            val alphaInt = (combinedAlpha * 255f).toInt().coerceIn(0, 255)
            if (alphaInt <= 0) return@forEach

            canvas.save()
            canvas.translate(cx, cy)
            canvas.rotate(resolvedKf.rotationDeg)
            val s = resolvedKf.scale * anim.scale
            canvas.scale(s, s)

            when (item) {
                is OverlayItem.TextOverlay -> {
                    val hasBn = com.example.model.containsBengali(item.text)
                    val primaryTf = getTypeface(item.font)
                    val bnTf = getTypeface(item.font.preferredBengaliFallback)
                    val fontSize = item.fontSizeSp * scaleBase * 0.9f
                    textPaint.typeface = primaryTf
                    textPaint.textSize = fontSize
                    textPaint.isFakeBoldText = false
                    textPaint.letterSpacing = if (hasBn) 0f else 0.01f
                    strokePaint.typeface = primaryTf
                    strokePaint.textSize = fontSize
                    strokePaint.isFakeBoldText = false
                    strokePaint.letterSpacing = if (hasBn) 0f else 0.01f

                    // Build contiguous mixed-language runs so English + Bengali pair cleanly
                    val runs = mutableListOf<Pair<String, Typeface>>()
                    if (hasBn && !item.font.isBengaliFont) {
                        var idx = 0
                        while (idx < item.text.length) {
                            val runIsBn = com.example.model.isBengaliChar(item.text[idx])
                            val start = idx
                            while (idx < item.text.length && (com.example.model.isBengaliChar(item.text[idx]) == runIsBn || item.text[idx] == ' ')) {
                                if (item.text[idx] == ' ' && idx + 1 < item.text.length && com.example.model.isBengaliChar(item.text[idx + 1]) != runIsBn) {
                                    idx++
                                    break
                                }
                                idx++
                            }
                            runs.add(item.text.substring(start, idx) to if (runIsBn) bnTf else primaryTf)
                        }
                    } else {
                        runs.add(item.text to if (hasBn) bnTf else primaryTf)
                    }

                    // Total measured width across runs
                    var tw = 0f
                    runs.forEach { (chunk, tf) ->
                        textPaint.typeface = tf
                        tw += textPaint.measureText(chunk)
                    }
                    textPaint.typeface = if (hasBn && item.font.isBengaliFont) bnTf else primaryTf

                    val fm = textPaint.fontMetrics
                    val baseTh = fm.descent - fm.ascent
                    val th = if (hasBn) baseTh * 1.35f else baseTh
                    val padX = 12f * scaleBase
                    val padY = (if (hasBn) 9f else 7f) * scaleBase
                    val leftBox = -tw / 2f - padX
                    val boxRect = RectF(leftBox, -th / 2f - padY, tw / 2f + padX, th / 2f + padY)
                    val layerBounds = RectF(
                        boxRect.left - 24f * scaleBase,
                        boxRect.top - 24f * scaleBase,
                        boxRect.right + 24f * scaleBase,
                        boxRect.bottom + 24f * scaleBase,
                    )

                    drawWithOptionalMask(
                        canvas = canvas,
                        bounds = if (item.mask.isActive) boxRect else layerBounds,
                        mask = item.mask,
                        alphaInt = alphaInt,
                        maskPaint = maskPaint,
                    ) {
                        if (item.showBackground) {
                            pillPaint.color = item.bgColorArgb.toInt()
                            canvas.drawRoundRect(boxRect, 10f * scaleBase, 10f * scaleBase, pillPaint)
                        }

                        val baseline = -(fm.ascent + fm.descent) / 2f
                        textPaint.textAlign = Paint.Align.LEFT
                        strokePaint.textAlign = Paint.Align.LEFT

                        if (item.showOutline) {
                            strokePaint.color = item.outlineColorArgb.toInt()
                            strokePaint.strokeWidth = (item.outlineWidthDp.coerceAtLeast(1.5f) * scaleBase * 1.1f)
                            var curX = -tw / 2f
                            runs.forEach { (chunk, tf) ->
                                strokePaint.typeface = tf
                                canvas.drawText(chunk, curX, baseline, strokePaint)
                                curX += strokePaint.measureText(chunk)
                            }
                        }

                        val glowArgb = item.glowColorArgb
                        when {
                            glowArgb != null && item.glowRadiusDp > 0f -> {
                                textPaint.setShadowLayer(item.glowRadiusDp * scaleBase, 0f, 0f, glowArgb.toInt())
                            }
                            item.stylePreset == TextStylePreset.NEON_GLOW -> {
                                textPaint.setShadowLayer(12f * scaleBase, 0f, 0f, item.colorArgb.toInt())
                            }
                            item.showShadow -> {
                                textPaint.setShadowLayer(4f * scaleBase, 2f * scaleBase, 2f * scaleBase, Color.argb(180, 0, 0, 0))
                            }
                            else -> textPaint.clearShadowLayer()
                        }

                        textPaint.shader = when {
                            item.useGoldGradient -> android.graphics.LinearGradient(
                                0f,
                                boxRect.top,
                                0f,
                                boxRect.bottom,
                                intArrayOf(0xFFFFF3B0.toInt(), 0xFFFFD54F.toInt(), 0xFFD99018.toInt()),
                                null,
                                Shader.TileMode.CLAMP,
                            )
                            item.isNeonGradient -> android.graphics.LinearGradient(
                                boxRect.left,
                                0f,
                                boxRect.right,
                                0f,
                                intArrayOf(0xFF00E5FF.toInt(), 0xFFB388FF.toInt(), 0xFFFF2EE6.toInt()),
                                null,
                                Shader.TileMode.CLAMP,
                            )
                            else -> null
                        }
                        textPaint.color = item.colorArgb.toInt()
                        var curX = -tw / 2f
                        runs.forEach { (chunk, tf) ->
                            textPaint.typeface = tf
                            canvas.drawText(chunk, curX, baseline, textPaint)
                            curX += textPaint.measureText(chunk)
                        }
                        textPaint.shader = null
                        textPaint.clearShadowLayer()
                    }
                }

                is OverlayItem.StickerOverlay -> {
                    val uriStr = item.customImageUri
                    if (uriStr != null) {
                        val bmp = getStickerBitmap(uriStr)
                        if (bmp != null) {
                            val half = 46f * scaleBase
                            val ratio = bmp.width.toFloat() / bmp.height.coerceAtLeast(1).toFloat()
                            val dstW = if (ratio >= 1f) half else half * ratio
                            val dstH = if (ratio >= 1f) half / ratio else half
                            val dstRect = RectF(-dstW, -dstH, dstW, dstH)
                            drawWithOptionalMask(
                                canvas = canvas,
                                bounds = dstRect,
                                mask = item.mask,
                                alphaInt = alphaInt,
                                maskPaint = maskPaint,
                            ) {
                                canvas.drawBitmap(bmp, null, dstRect, null)
                            }
                        }
                    } else if (item.isBadgeStyle) {
                        val txt = "${item.symbol} ${item.caption}".trim()
                        textPaint.typeface = Typeface.DEFAULT_BOLD
                        textPaint.textAlign = Paint.Align.CENTER
                        textPaint.textSize = 15f * scaleBase
                        val tw = textPaint.measureText(txt)
                        val rect = RectF(-tw / 2f - 14f * scaleBase, -16f * scaleBase, tw / 2f + 14f * scaleBase, 16f * scaleBase)
                        val padRect = RectF(rect.left - 4f * scaleBase, rect.top - 4f * scaleBase, rect.right + 4f * scaleBase, rect.bottom + 4f * scaleBase)
                        drawWithOptionalMask(
                            canvas = canvas,
                            bounds = if (item.mask.isActive) rect else padRect,
                            mask = item.mask,
                            alphaInt = alphaInt,
                            maskPaint = maskPaint,
                        ) {
                            pillPaint.color = Color.argb(230, 26, 30, 43)
                            canvas.drawRoundRect(rect, 12f * scaleBase, 12f * scaleBase, pillPaint)
                            strokePaint.color = item.accentArgb.toInt()
                            strokePaint.strokeWidth = 2f * scaleBase
                            canvas.drawRoundRect(rect, 12f * scaleBase, 12f * scaleBase, strokePaint)
                            textPaint.color = item.accentArgb.toInt()
                            val fm = textPaint.fontMetrics
                            canvas.drawText(txt, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
                        }
                    } else {
                        textPaint.typeface = Typeface.DEFAULT
                        textPaint.textAlign = Paint.Align.CENTER
                        textPaint.textSize = 40f * scaleBase
                        textPaint.color = item.accentArgb.toInt()
                        val fm = textPaint.fontMetrics
                        val half = 30f * scaleBase
                        val bounds = RectF(-half, -half, half, half)
                        drawWithOptionalMask(
                            canvas = canvas,
                            bounds = bounds,
                            mask = item.mask,
                            alphaInt = alphaInt,
                            maskPaint = maskPaint,
                        ) {
                            canvas.drawText(item.symbol, 0f, -(fm.ascent + fm.descent) / 2f, textPaint)
                        }
                    }
                }
            }
            canvas.restore()
        }
    }

    private fun drawKineticCaptions(
        canvas: Canvas,
        width: Float,
        height: Float,
        captions: CaptionSettings,
        timeMs: Long,
        textPaint: Paint,
        pillPaint: Paint,
        getTypeface: (EditorFontOption) -> Typeface,
    ) {
        val chunk = captions.visibleChunkAt(timeMs) ?: return
        val scaleBase = width / 360f
        val baseSize = captions.fontSizeSp * scaleBase * 0.9f
        val tf = getTypeface(captions.font)
        val highlightColor = captions.highlightColorArgb.toInt()
        val baseColor = captions.baseColorArgb.toInt()

        textPaint.typeface = tf
        textPaint.textAlign = Paint.Align.LEFT
        val spaceW = baseSize * 0.34f
        val rendered = chunk.words.map { w ->
            val label = if (captions.style == CaptionStylePreset.BOLD_VIRAL_POP) w.text.uppercase() else w.text
            val isActive = w.id == chunk.activeWordId
            val wordScale = when {
                !isActive -> 1f
                captions.style == CaptionStylePreset.BOLD_VIRAL_POP -> 1.22f
                captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT -> 1.08f
                captions.style == CaptionStylePreset.NEON_GLOW -> 1.14f
                else -> 1.03f
            }
            textPaint.textSize = baseSize * wordScale
            val widthPx = textPaint.measureText(label)
            Triple(label, isActive, Pair(wordScale, widthPx))
        }
        val totalW = rendered.sumOf { it.third.second.toDouble() }.toFloat() + spaceW * (rendered.size - 1).coerceAtLeast(0)
        val centerY = captions.yNorm * height

        if (captions.style == CaptionStylePreset.MINIMAL_CLEAN || captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT) {
            pillPaint.color = if (captions.style == CaptionStylePreset.MINIMAL_CLEAN) Color.argb(145, 0, 0, 0) else Color.argb(100, 0, 0, 0)
            val bgRect = RectF(
                width * 0.5f - totalW / 2f - 14f * scaleBase,
                centerY - baseSize * 0.85f,
                width * 0.5f + totalW / 2f + 14f * scaleBase,
                centerY + baseSize * 0.65f,
            )
            canvas.drawRoundRect(bgRect, 12f * scaleBase, 12f * scaleBase, pillPaint)
        }

        var cursorX = width * 0.5f - totalW / 2f
        rendered.forEach { (label, isActive, meta) ->
            val (wordScale, wordW) = meta
            textPaint.textSize = baseSize * wordScale
            val fm = textPaint.fontMetrics
            val baseline = centerY - (fm.ascent + fm.descent) / 2f

            if (isActive && captions.style == CaptionStylePreset.KARAOKE_HIGHLIGHT) {
                pillPaint.color = highlightColor
                val padX = 6f * scaleBase
                val padY = 4f * scaleBase
                val pillRect = RectF(cursorX - padX, baseline + fm.ascent - padY, cursorX + wordW + padX, baseline + fm.descent + padY)
                canvas.drawRoundRect(pillRect, 7f * scaleBase, 7f * scaleBase, pillPaint)
                textPaint.color = Color.parseColor("#0B0D12")
                textPaint.clearShadowLayer()
            } else {
                textPaint.color = if (isActive) highlightColor else baseColor
                if (isActive && captions.style == CaptionStylePreset.NEON_GLOW) {
                    textPaint.setShadowLayer(16f * scaleBase, 0f, 0f, highlightColor)
                } else {
                    textPaint.setShadowLayer(4f * scaleBase, 2f * scaleBase, 2f * scaleBase, Color.argb(210, 0, 0, 0))
                }
            }
            canvas.drawText(label, cursorX, baseline, textPaint)
            textPaint.clearShadowLayer()
            cursorX += wordW + spaceW
        }
    }

    private fun decodeSampledBitmap(source: ClipSource, maxDim: Int): Bitmap? {
        return try {
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            when (source) {
                is ClipSource.SampleDrawable -> {
                    BitmapFactory.decodeResource(context.resources, source.resId, opts)
                    opts.inSampleSize = calcSampleSize(opts.outWidth, opts.outHeight, maxDim)
                    opts.inJustDecodeBounds = false
                    BitmapFactory.decodeResource(context.resources, source.resId, opts)
                }
                is ClipSource.DeviceUri -> {
                    val uri = Uri.parse(source.uriString)
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                    opts.inSampleSize = calcSampleSize(opts.outWidth, opts.outHeight, maxDim)
                    opts.inJustDecodeBounds = false
                    context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                }
            }
        } catch (_: Exception) {
            null
        }
    }

    private fun calcSampleSize(w: Int, h: Int, target: Int): Int {
        var sample = 1
        while (max(w / sample, h / sample) > target * 2) sample *= 2
        return sample
    }

    private fun tryMuxAudioPassthrough(
        videoFile: File,
        audioUri: Uri,
        trimStartMs: Long,
        maxDurationMs: Long,
        outFile: File,
    ): Boolean {
        val videoExtractor = MediaExtractor()
        val audioExtractor = MediaExtractor()
        var muxer: MediaMuxer? = null
        return try {
            videoExtractor.setDataSource(videoFile.absolutePath)
            val vTrack = findTrackByPrefix(videoExtractor, "video/") ?: return false
            videoExtractor.selectTrack(vTrack)
            val vFormat = videoExtractor.getTrackFormat(vTrack)

            audioExtractor.setDataSource(context, audioUri, null)
            val aTrack = findTrackByPrefix(audioExtractor, "audio/mp4a") ?: return false
            audioExtractor.selectTrack(aTrack)
            val aFormat = audioExtractor.getTrackFormat(aTrack)

            muxer = MediaMuxer(outFile.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
            val outV = muxer.addTrack(vFormat)
            val outA = muxer.addTrack(aFormat)
            muxer.start()

            val buffer = ByteBuffer.allocate(512 * 1024)
            val info = MediaCodec.BufferInfo()
            while (true) {
                val size = videoExtractor.readSampleData(buffer, 0)
                if (size < 0) break
                info.offset = 0; info.size = size
                info.presentationTimeUs = videoExtractor.sampleTime
                info.flags = videoExtractor.sampleFlags
                muxer.writeSampleData(outV, buffer, info)
                videoExtractor.advance()
            }
            val startUs = trimStartMs * 1000L
            val endUs = (trimStartMs + maxDurationMs) * 1000L
            audioExtractor.seekTo(startUs, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            var baseUs = -1L
            while (true) {
                val size = audioExtractor.readSampleData(buffer, 0)
                if (size < 0) break
                val sampleUs = audioExtractor.sampleTime
                if (sampleUs > endUs) break
                if (baseUs < 0L) baseUs = sampleUs
                info.offset = 0; info.size = size
                info.presentationTimeUs = (sampleUs - baseUs).coerceAtLeast(0L)
                info.flags = audioExtractor.sampleFlags
                muxer.writeSampleData(outA, buffer, info)
                audioExtractor.advance()
            }
            true
        } catch (_: Exception) {
            outFile.delete()
            false
        } finally {
            try { videoExtractor.release() } catch (_: Exception) {}
            try { audioExtractor.release() } catch (_: Exception) {}
            try { muxer?.stop() } catch (_: Exception) {}
            try { muxer?.release() } catch (_: Exception) {}
        }
    }

    private fun findTrackByPrefix(extractor: MediaExtractor, prefix: String): Int? {
        for (i in 0 until extractor.trackCount) {
            val mime = extractor.getTrackFormat(i).getString(MediaFormat.KEY_MIME).orEmpty()
            if (mime.startsWith(prefix)) return i
        }
        return null
    }

    private fun publishToMediaStore(file: File, fileName: String): Uri {
        val values = ContentValues().apply {
            put(MediaStore.Video.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Video.Media.MIME_TYPE, "video/mp4")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Duggi Video Editor")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values)
            ?: return Uri.fromFile(file)
        context.contentResolver.openOutputStream(uri)?.use { out ->
            file.inputStream().use { inp -> inp.copyTo(out) }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            values.clear()
            values.put(MediaStore.Video.Media.IS_PENDING, 0)
            context.contentResolver.update(uri, values, null, null)
        }
        return uri
    }

    private fun drawDuggiWatermark(
        canvas: Canvas,
        width: Float,
        height: Float,
        pillPaint: Paint,
        textPaint: Paint,
    ) {
        val label = "Made with Duggi Video Editor"
        val margin = min(width, height) * 0.032f
        val fontSize = (min(width, height) * 0.026f).coerceIn(16f, 34f)
        val padH = fontSize * 0.72f
        val padV = fontSize * 0.42f

        textPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textPaint.textSize = fontSize
        textPaint.color = Color.argb(228, 255, 255, 255)
        textPaint.clearShadowLayer()
        textPaint.textAlign = Paint.Align.LEFT

        val textW = textPaint.measureText(label)
        val iconSize = fontSize * 0.9f
        val gap = fontSize * 0.45f
        val boxW = padH * 2f + iconSize + gap + textW
        val boxH = fontSize + padV * 2f

        val right = width - margin
        val bottom = height - margin
        val left = right - boxW
        val top = bottom - boxH
        val radius = boxH * 0.34f

        pillPaint.color = Color.argb(115, 11, 16, 20)
        canvas.drawRoundRect(left, top, right, bottom, radius, radius, pillPaint)

        // Minimal play badge dot matching Duggi logo
        val iconLeft = left + padH
        val iconTop = top + (boxH - iconSize) / 2f
        pillPaint.color = Color.argb(235, 0, 229, 255)
        canvas.drawRoundRect(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize, iconSize * 0.28f, iconSize * 0.28f, pillPaint)

        val triPath = Path().apply {
            moveTo(iconLeft + iconSize * 0.38f, iconTop + iconSize * 0.26f)
            lineTo(iconLeft + iconSize * 0.74f, iconTop + iconSize * 0.50f)
            lineTo(iconLeft + iconSize * 0.38f, iconTop + iconSize * 0.74f)
            close()
        }
        pillPaint.color = Color.argb(255, 11, 16, 20)
        canvas.drawPath(triPath, pillPaint)

        val baseline = top + boxH / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
        canvas.drawText(label, iconLeft + iconSize + gap, baseline, textPaint)
    }

    private fun ClipSource.cacheKey(): String = when (this) {
        is ClipSource.DeviceUri -> "uri:$uriString"
        is ClipSource.SampleDrawable -> "res:$resId"
    }
}
