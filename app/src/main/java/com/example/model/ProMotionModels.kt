package com.example.model

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

enum class KeyframeEasing(val label: String) {
    LINEAR("Linear"),
    EASE_IN_OUT("Ease"),
}

data class KeyframePoint(
    val id: String = java.util.UUID.randomUUID().toString(),
    val timeMs: Long,
    val xNorm: Float = 0.5f,
    val yNorm: Float = 0.5f,
    val scale: Float = 1f,
    val rotationDeg: Float = 0f,
    val opacity: Float = 1f,
    val easing: KeyframeEasing = KeyframeEasing.EASE_IN_OUT,
)

data class ResolvedTransform(
    val xNorm: Float,
    val yNorm: Float,
    val scale: Float,
    val rotationDeg: Float,
    val opacity: Float,
)

/**
 * Smoothly interpolates Position (X/Y), Scale, Rotation, and Opacity across
 * a list of keyframes using Linear or cubic Ease-In-Out curves.
 */
fun interpolateKeyframes(
    keyframes: List<KeyframePoint>,
    localTimeMs: Long,
    fallback: ResolvedTransform,
): ResolvedTransform {
    if (keyframes.isEmpty()) return fallback
    val sorted = keyframes.sortedBy { it.timeMs }
    if (sorted.size == 1 || localTimeMs <= sorted.first().timeMs) {
        val k = sorted.first()
        return ResolvedTransform(k.xNorm, k.yNorm, k.scale, k.rotationDeg, k.opacity)
    }
    if (localTimeMs >= sorted.last().timeMs) {
        val k = sorted.last()
        return ResolvedTransform(k.xNorm, k.yNorm, k.scale, k.rotationDeg, k.opacity)
    }

    var a = sorted.first()
    var b = sorted.last()
    for (i in 0 until sorted.lastIndex) {
        if (localTimeMs in sorted[i].timeMs..sorted[i + 1].timeMs) {
            a = sorted[i]
            b = sorted[i + 1]
            break
        }
    }
    val span = (b.timeMs - a.timeMs).coerceAtLeast(1L).toFloat()
    val rawT = ((localTimeMs - a.timeMs).toFloat() / span).coerceIn(0f, 1f)
    val t = when (a.easing) {
        KeyframeEasing.LINEAR -> rawT
        KeyframeEasing.EASE_IN_OUT -> rawT * rawT * (3f - 2f * rawT)
    }
    return ResolvedTransform(
        xNorm = a.xNorm + (b.xNorm - a.xNorm) * t,
        yNorm = a.yNorm + (b.yNorm - a.yNorm) * t,
        scale = a.scale + (b.scale - a.scale) * t,
        rotationDeg = a.rotationDeg + (b.rotationDeg - a.rotationDeg) * t,
        opacity = (a.opacity + (b.opacity - a.opacity) * t).coerceIn(0f, 1f),
    )
}

enum class SpeedCurvePreset(
    val label: String,
    val description: String,
    val points: List<Pair<Float, Float>>, // (normalized timeline progress 0..1, speed multiplier)
) {
    NORMAL(
        label = "Normal",
        description = "Constant flat speed",
        points = listOf(0f to 1f, 0.5f to 1f, 1f to 1f),
    ),
    MONTAGE(
        label = "Montage",
        description = "Fast in, slow mid, fast out",
        points = listOf(0f to 1.2f, 0.25f to 2.8f, 0.55f to 0.55f, 0.85f to 2.4f, 1f to 1.1f),
    ),
    HERO(
        label = "Hero",
        description = "Dramatic slow-motion center",
        points = listOf(0f to 1.8f, 0.30f to 0.45f, 0.65f to 0.45f, 1f to 2.0f),
    ),
    BULLET(
        label = "Bullet",
        description = "Ramp up, freeze dip, burst",
        points = listOf(0f to 2.6f, 0.38f to 3.2f, 0.55f to 0.35f, 0.72f to 0.5f, 1f to 2.8f),
    ),
    JUMP_CUT(
        label = "Jump Cut",
        description = "Rhythmic fast/slow pulses",
        points = listOf(0f to 0.9f, 0.2f to 3.4f, 0.4f to 0.6f, 0.65f to 3.2f, 0.85f to 0.65f, 1f to 1.8f),
    ),
}

data class SpeedSettings(
    val flatSpeed: Float = 1f, // 0.25x .. 4.0x
    val preset: SpeedCurvePreset = SpeedCurvePreset.NORMAL,
) {
    fun speedAt(progressNorm: Float): Float {
        val p = progressNorm.coerceIn(0f, 1f)
        if (preset == SpeedCurvePreset.NORMAL) return flatSpeed.coerceIn(0.25f, 4f)
        val pts = preset.points
        if (p <= pts.first().first) return pts.first().second
        if (p >= pts.last().first) return pts.last().second
        for (i in 0 until pts.lastIndex) {
            val (t0, s0) = pts[i]
            val (t1, s1) = pts[i + 1]
            if (p in t0..t1) {
                val u = ((p - t0) / (t1 - t0).coerceAtLeast(0.0001f)).coerceIn(0f, 1f)
                val smooth = u * u * (3f - 2f * u)
                return (s0 + (s1 - s0) * smooth).coerceIn(0.25f, 4f)
            }
        }
        return flatSpeed
    }

    /** Average speed across the curve used to determine output clip duration. */
    fun averageSpeed(): Float {
        if (preset == SpeedCurvePreset.NORMAL) return flatSpeed.coerceIn(0.25f, 4f)
        val samples = 24
        var sum = 0f
        for (i in 0..samples) {
            sum += speedAt(i.toFloat() / samples.toFloat())
        }
        return (sum / (samples + 1)).coerceIn(0.25f, 4f)
    }

    /**
     * Maps normalized output clip progress (0..1) into source media time (ms)
     * by numerically integrating the speed curve.
     */
    fun mapProgressToSourceMs(
        progressNorm: Float,
        sourceTrimStartMs: Long,
        sourceTrimSpanMs: Long,
    ): Long {
        val targetP = progressNorm.coerceIn(0f, 1f)
        if (preset == SpeedCurvePreset.NORMAL) {
            return sourceTrimStartMs + (targetP * sourceTrimSpanMs).toLong()
        }
        val steps = 32
        var totalArea = 0f
        var partialArea = 0f
        for (i in 1..steps) {
            val mid = (i - 0.5f) / steps.toFloat()
            val v = speedAt(mid)
            totalArea += v
            if (mid <= targetP) partialArea += v
        }
        val mappedNorm = if (totalArea > 0f) (partialArea / totalArea).coerceIn(0f, 1f) else targetP
        return sourceTrimStartMs + (mappedNorm * sourceTrimSpanMs).toLong()
    }
}

enum class MaskShape(val label: String) {
    NONE("None"),
    LINEAR("Linear"),
    CIRCLE("Circle"),
    RECTANGLE("Rect"),
    HEART("Heart"),
}

data class MaskSettings(
    val shape: MaskShape = MaskShape.NONE,
    val centerX: Float = 0.5f,
    val centerY: Float = 0.5f,
    val size: Float = 0.65f,
    val rotationDeg: Float = 0f,
    val feather: Float = 0.08f, // 0..1 softness
    val invert: Boolean = false,
) {
    val isActive: Boolean get() = shape != MaskShape.NONE
}

/**
 * Generates an Android Graphics Path for a heart centered at (0,0) with radius `r`.
 */
fun buildHeartPath(radius: Float): android.graphics.Path {
    val path = android.graphics.Path()
    val w = radius * 1.1f
    val h = radius * 1.0f
    path.moveTo(0f, h * 0.78f)
    path.cubicTo(-w * 1.18f, h * 0.15f, -w * 1.12f, -h * 0.85f, 0f, -h * 0.30f)
    path.cubicTo(w * 1.12f, -h * 0.85f, w * 1.18f, h * 0.15f, 0f, h * 0.78f)
    path.close()
    return path
}

/**
 * Computes feathered mask drawing onto a native android.graphics.Canvas.
 * Used identically by both live Compose preview and VideoExporter MP4 encoding.
 */
fun drawMaskAlphaOnCanvas(
    canvas: android.graphics.Canvas,
    width: Float,
    height: Float,
    mask: MaskSettings,
    paint: android.graphics.Paint,
) {
    val minDim = kotlin.math.min(width, height)
    val cx = mask.centerX * width
    val cy = mask.centerY * height
    val radius = (mask.size * minDim * 0.5f).coerceAtLeast(16f)
    val featherPx = (mask.feather * minDim * 0.16f).coerceAtLeast(0f)

    paint.reset()
    paint.isAntiAlias = true
    paint.color = android.graphics.Color.WHITE
    paint.style = android.graphics.Paint.Style.FILL
    if (featherPx > 0.8f) {
        paint.maskFilter = android.graphics.BlurMaskFilter(featherPx, android.graphics.BlurMaskFilter.Blur.NORMAL)
    }

    canvas.save()
    canvas.translate(cx, cy)
    canvas.rotate(mask.rotationDeg)

    when (mask.shape) {
        MaskShape.NONE -> {
            canvas.drawRect(-width * 2f, -height * 2f, width * 2f, height * 2f, paint)
        }
        MaskShape.CIRCLE -> {
            canvas.drawCircle(0f, 0f, radius, paint)
        }
        MaskShape.RECTANGLE -> {
            val rect = android.graphics.RectF(-radius * 1.05f, -radius * 0.82f, radius * 1.05f, radius * 0.82f)
            canvas.drawRoundRect(rect, radius * 0.16f, radius * 0.16f, paint)
        }
        MaskShape.HEART -> {
            canvas.drawPath(buildHeartPath(radius), paint)
        }
        MaskShape.LINEAR -> {
            val span = hypot(width, height) * 1.5f
            if (featherPx > 1f) {
                paint.maskFilter = null
                paint.shader = android.graphics.LinearGradient(
                    0f, -featherPx,
                    0f, featherPx,
                    intArrayOf(android.graphics.Color.WHITE, android.graphics.Color.TRANSPARENT),
                    null,
                    android.graphics.Shader.TileMode.CLAMP,
                )
                canvas.drawRect(-span, -span, span, featherPx, paint)
                paint.shader = null
            } else {
                canvas.drawRect(-span, -span, span, 0f, paint)
            }
        }
    }
    canvas.restore()
    paint.maskFilter = null
}
