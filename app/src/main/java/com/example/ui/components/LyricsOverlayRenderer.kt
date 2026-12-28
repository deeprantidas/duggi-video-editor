package com.example.ui.components

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.model.AudioTrack
import com.example.model.EditorFontOption
import com.example.model.LyricAnimationStyle
import com.example.model.LyricsBackgroundMode
import com.example.model.LyricsVideoSettings
import com.example.model.VisualizerStyle
import com.example.model.computeVisualizerFrame
import com.example.model.toColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

@Composable
fun LyricsBackgroundLayer(
    settings: LyricsVideoSettings,
    modifier: Modifier = Modifier,
) {
    when (settings.bgMode) {
        LyricsBackgroundMode.TIMELINE_MEDIA -> Unit
        LyricsBackgroundMode.GRADIENT -> {
            Box(
                modifier = modifier
                    .fillMaxSize()
                    .background(Brush.verticalGradient(settings.gradientPreset.toColors())),
            )
        }
        LyricsBackgroundMode.BLURRED_PHOTO -> {
            val uriStr = settings.bgPhotoUri
            if (!uriStr.isNullOrBlank()) {
                AsyncImage(
                    model = Uri.parse(uriStr),
                    contentDescription = "Lyrics blurred background",
                    contentScale = ContentScale.Crop,
                    modifier = modifier
                        .fillMaxSize()
                        .then(
                            if (settings.bgBlurDp > 0.5f) Modifier.blur(settings.bgBlurDp.dp) else Modifier,
                        ),
                )
            } else {
                Box(
                    modifier = modifier
                        .fillMaxSize()
                        .background(Brush.verticalGradient(settings.gradientPreset.toColors())),
                )
            }
        }
    }
    if (settings.bgDimmer > 0.01f && (settings.lines.isNotEmpty() || settings.bgMode != LyricsBackgroundMode.TIMELINE_MEDIA)) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = settings.bgDimmer.coerceIn(0f, 0.85f))),
        )
    }
}

@Composable
fun AudioVisualizerOverlay(
    settings: LyricsVideoSettings,
    playheadMs: Long,
    totalDurationMs: Long,
    audioTrack: AudioTrack?,
    beatMarkersMs: List<Long>,
    modifier: Modifier = Modifier,
) {
    if (settings.visualizerStyle == VisualizerStyle.NONE) return
    val accent = Color(settings.visualizerColorArgb)
    val secondary = Color(settings.highlightColorArgb)
    val frame = computeVisualizerFrame(
        playheadMs = playheadMs,
        totalDurationMs = totalDurationMs,
        audioTrack = audioTrack,
        beatMarkersMs = beatMarkersMs,
        barCount = 28,
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        when (settings.visualizerStyle) {
            VisualizerStyle.NONE -> Unit
            VisualizerStyle.BAR_EQUALIZER -> {
                val count = frame.bars.size
                val regionW = size.width * 0.82f
                val startX = (size.width - regionW) / 2f
                val step = regionW / count
                val barW = step * 0.58f
                val maxBarH = size.height * 0.16f
                val baseY = size.height * 0.89f
                for (i in 0 until count) {
                    val mag = frame.bars[i]
                    val bh = (mag * maxBarH).coerceAtLeast(4.dp.toPx())
                    val x = startX + i * step + (step - barW) / 2f
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(secondary.copy(alpha = 0.95f), accent.copy(alpha = 0.65f)),
                            startY = baseY - bh,
                            endY = baseY,
                        ),
                        topLeft = Offset(x, baseY - bh),
                        size = Size(barW, bh),
                        cornerRadius = CornerRadius(barW / 2f, barW / 2f),
                    )
                }
            }
            VisualizerStyle.CIRCULAR_WAVEFORM -> {
                val center = Offset(size.width * 0.5f, size.height * 0.44f)
                val baseR = min(size.width, size.height) * (0.21f + frame.beatPulse * 0.025f)
                val path = Path()
                val pts = 48
                for (i in 0..pts) {
                    val idx = i % frame.bars.size
                    val angle = (i.toDouble() / pts.toDouble()) * 2.0 * PI
                    val amp = frame.bars[idx] * min(size.width, size.height) * 0.085f
                    val r = baseR + amp
                    val px = center.x + (cos(angle) * r).toFloat()
                    val py = center.y + (sin(angle) * r).toFloat()
                    if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(accent.copy(alpha = 0.22f * frame.bassEnergy), Color.Transparent),
                        center = center,
                        radius = baseR * 1.65f,
                    ),
                    radius = baseR * 1.65f,
                    center = center,
                )
                drawPath(
                    path = path,
                    brush = Brush.sweepGradient(listOf(accent, secondary, accent), center = center),
                    style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round),
                )
            }
            VisualizerStyle.GLOW_PULSE -> {
                val center = Offset(size.width * 0.5f, size.height * 0.5f)
                val radius = max(size.width, size.height) * (0.48f + frame.bassEnergy * 0.2f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            secondary.copy(alpha = (0.26f * frame.bassEnergy).coerceIn(0.05f, 0.34f)),
                            accent.copy(alpha = (0.12f * frame.bassEnergy).coerceIn(0.02f, 0.18f)),
                            Color.Transparent,
                        ),
                        center = center,
                        radius = radius,
                    ),
                    radius = radius,
                    center = center,
                )
            }
        }
    }
}

@Composable
fun LyricsVideoStageOverlay(
    settings: LyricsVideoSettings,
    playheadMs: Long,
    beatMarkersMs: List<Long>,
    stageHeightPx: Float,
    modifier: Modifier = Modifier,
) {
    val active = settings.activeLineAt(playheadMs) ?: return
    val fontFamily = remember(settings.font) { settings.font.composeFontFamily }
    val localMs = (playheadMs - active.startMs).coerceAtLeast(0L)
    val progress = (localMs.toFloat() / active.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val textColor = Color(settings.textColorArgb)
    val highlightColor = Color(settings.highlightColorArgb)

    val nearestBeatDelta = beatMarkersMs.minOfOrNull { kotlin.math.abs(it - playheadMs) } ?: 9999L
    val beatPulse = if (nearestBeatDelta < 200L) (1f - nearestBeatDelta / 200f).coerceIn(0f, 1f) else 0f

    val fadeInAlpha = (localMs / 260f).coerceIn(0f, 1f)
    val fadeOutAlpha = ((active.endMs - playheadMs) / 260f).coerceIn(0f, 1f)
    val smoothAlpha = min(fadeInAlpha, fadeOutAlpha)

    val scaleVal = when (settings.style) {
        LyricAnimationStyle.KINETIC_POP -> 1f + beatPulse * 0.14f + (if (localMs < 180L) (1f - localMs / 180f) * -0.18f else 0f)
        LyricAnimationStyle.FADE_FLOAT -> 0.96f + 0.04f * fadeInAlpha
        else -> 1f
    }
    val floatOffsetY = when (settings.style) {
        LyricAnimationStyle.FADE_FLOAT -> (1f - fadeInAlpha) * 20f - progress * 8f
        else -> 0f
    }

    val displayAnnotated: AnnotatedString = when (settings.style) {
        LyricAnimationStyle.KARAOKE_SWEEP -> {
            val words = active.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            val activeWordFloat = progress * words.size
            buildAnnotatedString {
                words.forEachIndexed { idx, word ->
                    val filled = idx < activeWordFloat
                    withStyle(
                        SpanStyle(
                            color = if (filled) highlightColor else textColor.copy(alpha = 0.72f),
                            fontWeight = if (filled) FontWeight.ExtraBold else FontWeight.SemiBold,
                        ),
                    ) {
                        append(word)
                    }
                    if (idx < words.lastIndex) append(" ")
                }
            }
        }
        LyricAnimationStyle.TYPEWRITER_GLOW -> {
            val revealCount = (active.text.length * (progress * 1.18f).coerceIn(0f, 1f)).toInt()
                .coerceIn(1, active.text.length)
            buildAnnotatedString {
                withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                    append(active.text.take(revealCount))
                }
                if (revealCount < active.text.length) {
                    withStyle(SpanStyle(color = Color.Transparent)) {
                        append(active.text.drop(revealCount))
                    }
                }
            }
        }
        LyricAnimationStyle.KINETIC_POP -> {
            val words = active.text.split(Regex("\\s+")).filter { it.isNotBlank() }
            val activeIdx = (progress * words.size).toInt().coerceIn(0, (words.size - 1).coerceAtLeast(0))
            buildAnnotatedString {
                words.forEachIndexed { idx, word ->
                    val isNow = idx == activeIdx
                    withStyle(
                        SpanStyle(
                            color = if (isNow) highlightColor else textColor,
                            fontWeight = if (isNow) FontWeight.Black else FontWeight.Bold,
                            fontSize = if (isNow) (settings.fontSizeSp * 1.12f).sp else settings.fontSizeSp.sp,
                        ),
                    ) {
                        append(word)
                    }
                    if (idx < words.lastIndex) append(" ")
                }
            }
        }
        else -> buildAnnotatedString { append(active.text) }
    }

    val shadow = when {
        settings.style == LyricAnimationStyle.TYPEWRITER_GLOW ->
            Shadow(color = highlightColor, blurRadius = 22f)
        settings.showShadow ->
            Shadow(color = Color.Black.copy(alpha = 0.85f), offset = Offset(2f, 3f), blurRadius = 8f)
        else -> null
    }

    val cardBg = if (settings.style == LyricAnimationStyle.MINIMAL_CENTER_REEL) {
        Color.Black.copy(alpha = 0.56f)
    } else Color.Transparent

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationY = (settings.yNorm - 0.06f) * stageHeightPx + floatOffsetY
                    scaleX = scaleVal
                    scaleY = scaleVal
                    alpha = when (settings.style) {
                        LyricAnimationStyle.FADE_FLOAT -> smoothAlpha
                        LyricAnimationStyle.MINIMAL_CENTER_REEL -> smoothAlpha.coerceAtLeast(0.1f)
                        else -> 1f
                    }
                }
                .background(cardBg, RoundedCornerShape(14.dp))
                .padding(
                    horizontal = if (settings.style == LyricAnimationStyle.MINIMAL_CENTER_REEL) 16.dp else 6.dp,
                    vertical = if (settings.style == LyricAnimationStyle.MINIMAL_CENTER_REEL) 10.dp else 4.dp,
                ),
            contentAlignment = Alignment.Center,
        ) {
            val baseStyle = TextStyle(
                fontFamily = fontFamily,
                fontSize = settings.fontSizeSp.sp,
                lineHeight = (settings.fontSizeSp * 1.24f).sp,
                textAlign = TextAlign.Center,
                fontWeight = FontWeight.Bold,
            )
            if (settings.showOutline && settings.style != LyricAnimationStyle.TYPEWRITER_GLOW) {
                Text(
                    text = active.text,
                    style = baseStyle.copy(
                        drawStyle = Stroke(width = 6f, join = StrokeJoin.Round),
                    ),
                    color = Color.Black.copy(alpha = 0.85f),
                    maxLines = 3,
                )
            }
            Text(
                text = displayAnnotated,
                style = baseStyle.copy(shadow = shadow),
                color = textColor,
                maxLines = 3,
            )
        }
    }
}

// --- Android Canvas rendering helpers for MP4 Export ---

fun drawLyricsBackgroundOnCanvas(
    canvas: android.graphics.Canvas,
    width: Float,
    height: Float,
    settings: LyricsVideoSettings,
    bgPhotoBitmap: Bitmap?,
    mediaPaint: Paint,
    blurFn: (Bitmap, Float) -> Bitmap,
) {
    when (settings.bgMode) {
        LyricsBackgroundMode.TIMELINE_MEDIA -> Unit
        LyricsBackgroundMode.GRADIENT -> {
            val gp = settings.gradientPreset
            val p = Paint().apply {
                shader = LinearGradient(
                    0f, 0f, 0f, height,
                    intArrayOf(gp.startArgb.toInt(), gp.midArgb.toInt(), gp.endArgb.toInt()),
                    floatArrayOf(0f, 0.5f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawRect(0f, 0f, width, height, p)
        }
        LyricsBackgroundMode.BLURRED_PHOTO -> {
            if (bgPhotoBitmap != null) {
                val bmp = if (settings.bgBlurDp > 0.5f) blurFn(bgPhotoBitmap, settings.bgBlurDp) else bgPhotoBitmap
                val scale = max(width / bmp.width.toFloat(), height / bmp.height.toFloat())
                val dstW = bmp.width * scale
                val dstH = bmp.height * scale
                val left = (width - dstW) / 2f
                val top = (height - dstH) / 2f
                canvas.drawBitmap(bmp, null, RectF(left, top, left + dstW, top + dstH), mediaPaint)
                if (bmp !== bgPhotoBitmap && !bmp.isRecycled) bmp.recycle()
            } else {
                val gp = settings.gradientPreset
                val p = Paint().apply {
                    shader = LinearGradient(
                        0f, 0f, 0f, height,
                        intArrayOf(gp.startArgb.toInt(), gp.midArgb.toInt(), gp.endArgb.toInt()),
                        floatArrayOf(0f, 0.5f, 1f),
                        Shader.TileMode.CLAMP,
                    )
                }
                canvas.drawRect(0f, 0f, width, height, p)
            }
        }
    }
    if (settings.bgDimmer > 0.01f && (settings.lines.isNotEmpty() || settings.bgMode != LyricsBackgroundMode.TIMELINE_MEDIA)) {
        val scrim = Paint().apply {
            color = android.graphics.Color.argb((settings.bgDimmer.coerceIn(0f, 0.85f) * 255).toInt(), 0, 0, 0)
        }
        canvas.drawRect(0f, 0f, width, height, scrim)
    }
}

fun drawAudioVisualizerOnCanvas(
    canvas: android.graphics.Canvas,
    width: Float,
    height: Float,
    settings: LyricsVideoSettings,
    timeMs: Long,
    totalDurationMs: Long,
    audioTrack: AudioTrack?,
    beatMarkersMs: List<Long>,
) {
    if (settings.visualizerStyle == VisualizerStyle.NONE) return
    val frame = computeVisualizerFrame(
        playheadMs = timeMs,
        totalDurationMs = totalDurationMs,
        audioTrack = audioTrack,
        beatMarkersMs = beatMarkersMs,
        barCount = 28,
    )
    val accent = settings.visualizerColorArgb.toInt()
    val secondary = settings.highlightColorArgb.toInt()

    when (settings.visualizerStyle) {
        VisualizerStyle.NONE -> Unit
        VisualizerStyle.BAR_EQUALIZER -> {
            val count = frame.bars.size
            val regionW = width * 0.82f
            val startX = (width - regionW) / 2f
            val step = regionW / count
            val barW = step * 0.58f
            val maxBarH = height * 0.16f
            val baseY = height * 0.89f
            val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
            for (i in 0 until count) {
                val bh = (frame.bars[i] * maxBarH).coerceAtLeast(width * 0.01f)
                val x = startX + i * step + (step - barW) / 2f
                barPaint.shader = LinearGradient(
                    x, baseY - bh, x, baseY,
                    secondary, accent,
                    Shader.TileMode.CLAMP,
                )
                canvas.drawRoundRect(
                    RectF(x, baseY - bh, x + barW, baseY),
                    barW / 2f, barW / 2f,
                    barPaint,
                )
            }
        }
        VisualizerStyle.CIRCULAR_WAVEFORM -> {
            val cx = width * 0.5f
            val cy = height * 0.44f
            val baseR = min(width, height) * (0.21f + frame.beatPulse * 0.025f)
            val path = android.graphics.Path()
            val pts = 48
            for (i in 0..pts) {
                val idx = i % frame.bars.size
                val angle = (i.toDouble() / pts.toDouble()) * 2.0 * PI
                val r = baseR + frame.bars[idx] * min(width, height) * 0.085f
                val px = cx + (cos(angle) * r).toFloat()
                val py = cy + (sin(angle) * r).toFloat()
                if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
            }
            path.close()
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, baseR * 1.6f,
                    android.graphics.Color.argb(
                        (55 * frame.bassEnergy).toInt().coerceIn(8, 80),
                        android.graphics.Color.red(accent),
                        android.graphics.Color.green(accent),
                        android.graphics.Color.blue(accent),
                    ),
                    android.graphics.Color.TRANSPARENT,
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, baseR * 1.6f, glowPaint)
            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = (width / 360f) * 3f
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
                color = accent
            }
            canvas.drawPath(path, strokePaint)
        }
        VisualizerStyle.GLOW_PULSE -> {
            val cx = width * 0.5f
            val cy = height * 0.5f
            val r = max(width, height) * (0.48f + frame.bassEnergy * 0.2f)
            val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(
                    cx, cy, r,
                    intArrayOf(
                        android.graphics.Color.argb(
                            (68 * frame.bassEnergy).toInt().coerceIn(10, 90),
                            android.graphics.Color.red(secondary),
                            android.graphics.Color.green(secondary),
                            android.graphics.Color.blue(secondary),
                        ),
                        android.graphics.Color.TRANSPARENT,
                    ),
                    floatArrayOf(0f, 1f),
                    Shader.TileMode.CLAMP,
                )
            }
            canvas.drawCircle(cx, cy, r, glowPaint)
        }
    }
}

fun drawLyricsVideoOnCanvas(
    canvas: android.graphics.Canvas,
    width: Float,
    height: Float,
    settings: LyricsVideoSettings,
    timeMs: Long,
    beatMarkersMs: List<Long>,
    textPaint: Paint,
    strokePaint: Paint,
    pillPaint: Paint,
    getTypeface: (EditorFontOption) -> Typeface,
) {
    if (!settings.enabledInExport || settings.lines.isEmpty()) return
    val active = settings.activeLineAt(timeMs) ?: return
    val scaleBase = width / 360f
    val fontSize = settings.fontSizeSp * scaleBase * 0.9f
    val tf = getTypeface(settings.font)
    val localMs = (timeMs - active.startMs).coerceAtLeast(0L)
    val progress = (localMs.toFloat() / active.durationMs.coerceAtLeast(1L).toFloat()).coerceIn(0f, 1f)
    val fadeIn = (localMs / 260f).coerceIn(0f, 1f)
    val fadeOut = ((active.endMs - timeMs) / 260f).coerceIn(0f, 1f)
    val alphaFactor = if (settings.style == LyricAnimationStyle.FADE_FLOAT) min(fadeIn, fadeOut) else 1f
    val beatDelta = beatMarkersMs.minOfOrNull { kotlin.math.abs(it - timeMs) } ?: 9999L
    val beatPulse = if (beatDelta < 200L) (1f - beatDelta / 200f).coerceIn(0f, 1f) else 0f

    val cy = settings.yNorm * height +
        if (settings.style == LyricAnimationStyle.FADE_FLOAT) (1f - fadeIn) * 18f * scaleBase else 0f
    val scale = if (settings.style == LyricAnimationStyle.KINETIC_POP) 1f + beatPulse * 0.14f else 1f

    val textColor = settings.textColorArgb.toInt()
    val highlightColor = settings.highlightColorArgb.toInt()
    val displayText = if (settings.style == LyricAnimationStyle.TYPEWRITER_GLOW) {
        val count = (active.text.length * (progress * 1.18f).coerceIn(0f, 1f)).toInt()
            .coerceIn(1, active.text.length)
        active.text.take(count)
    } else active.text

    textPaint.typeface = tf
    textPaint.textSize = fontSize
    strokePaint.typeface = tf
    strokePaint.textSize = fontSize
    strokePaint.strokeWidth = 4.5f * scaleBase
    strokePaint.color = android.graphics.Color.argb((215 * alphaFactor).toInt(), 0, 0, 0)

    canvas.save()
    canvas.translate(width * 0.5f, cy)
    canvas.scale(scale, scale)

    val tw = textPaint.measureText(displayText)
    val fm = textPaint.fontMetrics
    val baseline = -(fm.ascent + fm.descent) / 2f

    if (settings.style == LyricAnimationStyle.MINIMAL_CENTER_REEL) {
        pillPaint.color = android.graphics.Color.argb((148 * alphaFactor).toInt(), 0, 0, 0)
        val rect = RectF(
            -tw / 2f - 16f * scaleBase,
            fm.ascent + baseline - 10f * scaleBase,
            tw / 2f + 16f * scaleBase,
            fm.descent + baseline + 10f * scaleBase,
        )
        canvas.drawRoundRect(rect, 14f * scaleBase, 14f * scaleBase, pillPaint)
    }

    if (settings.style == LyricAnimationStyle.KARAOKE_SWEEP || settings.style == LyricAnimationStyle.KINETIC_POP) {
        val words = active.text.split(Regex("\\s+")).filter { it.isNotBlank() }
        val spaceW = fontSize * 0.30f
        val fullW = words.sumOf { textPaint.measureText(it).toDouble() }.toFloat() + spaceW * (words.size - 1).coerceAtLeast(0)
        var x = -fullW / 2f
        val activeWordIdx = (progress * words.size).toInt().coerceIn(0, (words.size - 1).coerceAtLeast(0))
        textPaint.textAlign = Paint.Align.LEFT
        strokePaint.textAlign = Paint.Align.LEFT
        words.forEachIndexed { idx, w ->
            val ww = textPaint.measureText(w)
            val lit = if (settings.style == LyricAnimationStyle.KARAOKE_SWEEP) idx < progress * words.size else idx == activeWordIdx
            if (settings.showOutline) canvas.drawText(w, x, baseline, strokePaint)
            textPaint.color = if (lit) highlightColor else textColor
            if (settings.showShadow) {
                textPaint.setShadowLayer(4f * scaleBase, 2f * scaleBase, 2f * scaleBase, android.graphics.Color.argb(190, 0, 0, 0))
            }
            canvas.drawText(w, x, baseline, textPaint)
            textPaint.clearShadowLayer()
            x += ww + spaceW
        }
    } else {
        textPaint.textAlign = Paint.Align.CENTER
        strokePaint.textAlign = Paint.Align.CENTER
        if (settings.showOutline && settings.style != LyricAnimationStyle.TYPEWRITER_GLOW) {
            canvas.drawText(displayText, 0f, baseline, strokePaint)
        }
        val baseCol = if (settings.style == LyricAnimationStyle.TYPEWRITER_GLOW) highlightColor else textColor
        textPaint.color = android.graphics.Color.argb(
            (android.graphics.Color.alpha(baseCol) * alphaFactor).toInt().coerceIn(0, 255),
            android.graphics.Color.red(baseCol),
            android.graphics.Color.green(baseCol),
            android.graphics.Color.blue(baseCol),
        )
        if (settings.style == LyricAnimationStyle.TYPEWRITER_GLOW) {
            textPaint.setShadowLayer(14f * scaleBase, 0f, 0f, highlightColor)
        } else if (settings.showShadow) {
            textPaint.setShadowLayer(4f * scaleBase, 2f * scaleBase, 2f * scaleBase, android.graphics.Color.argb(200, 0, 0, 0))
        }
        canvas.drawText(displayText, 0f, baseline, textPaint)
        textPaint.clearShadowLayer()
    }

    canvas.restore()
}
