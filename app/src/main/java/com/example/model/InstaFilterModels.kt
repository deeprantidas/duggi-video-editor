package com.example.model

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * Pure client-side overlay descriptor paired with each [FilterPreset]'s 4x5 ColorMatrix.
 * Renders tint washes, warm radial center glows, and soft/dark vignettes identically
 * in Compose live previews, filter thumbnails, and Android Canvas MP4 exports.
 */
data class FilterOverlayStyle(
    val tintColorArgb: Long = 0x00000000L,
    val tintAlpha: Float = 0f,
    val radialGlowColorArgb: Long = 0x00000000L,
    val radialGlowAlpha: Float = 0f,
    val vignetteColorArgb: Long = 0xFF000000L,
    val vignetteAlpha: Float = 0f,
) {
    val hasOverlay: Boolean
        get() = tintAlpha > 0.005f || radialGlowAlpha > 0.005f || vignetteAlpha > 0.005f

    fun scaled(intensity: Float): FilterOverlayStyle {
        val t = intensity.coerceIn(0f, 1f)
        if (t <= 0.001f) return NONE
        return FilterOverlayStyle(
            tintColorArgb = tintColorArgb,
            tintAlpha = (tintAlpha * t).coerceIn(0f, 1f),
            radialGlowColorArgb = radialGlowColorArgb,
            radialGlowAlpha = (radialGlowAlpha * t).coerceIn(0f, 1f),
            vignetteColorArgb = vignetteColorArgb,
            vignetteAlpha = (vignetteAlpha * t).coerceIn(0f, 1f),
        )
    }

    companion object {
        val NONE = FilterOverlayStyle()
    }
}

/**
 * Curated 12 classic Instagram-style filter presets shown in the Insta Filters strip.
 */
val INSTA_FILTER_PRESETS: List<FilterPreset> = listOf(
    FilterPreset.NONE,
    FilterPreset.CLARENDON,
    FilterPreset.JUNO,
    FilterPreset.LARK,
    FilterPreset.GINGHAM,
    FilterPreset.VALENCIA,
    FilterPreset.REYES,
    FilterPreset.MOON,
    FilterPreset.ADEN,
    FilterPreset.LO_FI,
    FilterPreset.X_PRO_II,
    FilterPreset.SLUMBER,
)

fun FilterPreset.overlayStyle(): FilterOverlayStyle = when (this) {
    FilterPreset.CLARENDON -> FilterOverlayStyle(
        tintColorArgb = 0xFF7AD7F0L,
        tintAlpha = 0.08f,
        radialGlowColorArgb = 0xFFEAF7FFL,
        radialGlowAlpha = 0.09f,
    )
    FilterPreset.JUNO -> FilterOverlayStyle(
        tintColorArgb = 0xFFFFB56BL,
        tintAlpha = 0.06f,
        radialGlowColorArgb = 0xFFFFEAB3L,
        radialGlowAlpha = 0.14f,
    )
    FilterPreset.LARK -> FilterOverlayStyle(
        tintColorArgb = 0xFFD4F5F2L,
        tintAlpha = 0.07f,
        radialGlowColorArgb = 0xFFF4FFFCL,
        radialGlowAlpha = 0.08f,
    )
    FilterPreset.GINGHAM -> FilterOverlayStyle(
        tintColorArgb = 0xFFE6DFD3L,
        tintAlpha = 0.15f,
    )
    FilterPreset.VALENCIA -> FilterOverlayStyle(
        tintColorArgb = 0xFFF4B961L,
        tintAlpha = 0.13f,
        radialGlowColorArgb = 0xFFFFF0C9L,
        radialGlowAlpha = 0.10f,
    )
    FilterPreset.REYES -> FilterOverlayStyle(
        tintColorArgb = 0xFFECD8C6L,
        tintAlpha = 0.17f,
    )
    FilterPreset.MOON -> FilterOverlayStyle(
        vignetteColorArgb = 0xFF000000L,
        vignetteAlpha = 0.22f,
    )
    FilterPreset.ADEN -> FilterOverlayStyle(
        tintColorArgb = 0xFFF4C9C0L,
        tintAlpha = 0.13f,
        radialGlowColorArgb = 0xFFFFF2E8L,
        radialGlowAlpha = 0.08f,
    )
    FilterPreset.LO_FI -> FilterOverlayStyle(
        vignetteColorArgb = 0xFF000000L,
        vignetteAlpha = 0.38f,
    )
    FilterPreset.X_PRO_II -> FilterOverlayStyle(
        radialGlowColorArgb = 0xFFFFCF75L,
        radialGlowAlpha = 0.20f,
        vignetteColorArgb = 0xFF090605L,
        vignetteAlpha = 0.56f,
    )
    FilterPreset.SLUMBER -> FilterOverlayStyle(
        tintColorArgb = 0xFFE3C29FL,
        tintAlpha = 0.16f,
        vignetteColorArgb = 0xFF36271EL,
        vignetteAlpha = 0.26f,
    )
    else -> FilterOverlayStyle.NONE
}

/**
 * Compose layer rendering the active Insta Filter's tint wash, warm center glow,
 * and vignette overlay. Scales smoothly with [intensity] (0f..1f).
 */
@Composable
fun InstaFilterOverlayLayer(
    preset: FilterPreset,
    intensity: Float,
    modifier: Modifier = Modifier,
) {
    val style = preset.overlayStyle().scaled(intensity)
    if (!style.hasOverlay) return

    Box(modifier = modifier.fillMaxSize()) {
        if (style.tintAlpha > 0.005f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(style.tintColorArgb).copy(alpha = style.tintAlpha)),
            )
        }
        if (style.radialGlowAlpha > 0.005f) {
            val glowColor = Color(style.radialGlowColorArgb)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.0f to glowColor.copy(alpha = style.radialGlowAlpha),
                            0.55f to glowColor.copy(alpha = style.radialGlowAlpha * 0.35f),
                            1.0f to Color.Transparent,
                        ),
                    ),
            )
        }
        if (style.vignetteAlpha > 0.005f) {
            val vigColor = Color(style.vignetteColorArgb)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            0.38f to Color.Transparent,
                            1.0f to vigColor.copy(alpha = style.vignetteAlpha),
                        ),
                    ),
            )
        }
    }
}

/**
 * Android Canvas renderer for [VideoExporter] so exported MP4 videos match
 * the live Compose preview tint washes, radial glow, and vignette identically.
 */
fun drawInstaFilterOverlayOnCanvas(
    canvas: Canvas,
    width: Float,
    height: Float,
    preset: FilterPreset,
    intensity: Float,
) {
    val style = preset.overlayStyle().scaled(intensity)
    if (!style.hasOverlay) return

    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    val cx = width * 0.5f
    val cy = height * 0.5f
    val radius = max(width, height) * 0.68f

    if (style.tintAlpha > 0.005f) {
        val base = style.tintColorArgb.toInt()
        paint.shader = null
        paint.color = android.graphics.Color.argb(
            (style.tintAlpha * 255f).toInt().coerceIn(0, 255),
            android.graphics.Color.red(base),
            android.graphics.Color.green(base),
            android.graphics.Color.blue(base),
        )
        canvas.drawRect(0f, 0f, width, height, paint)
    }

    if (style.radialGlowAlpha > 0.005f) {
        val base = style.radialGlowColorArgb.toInt()
        val r = android.graphics.Color.red(base)
        val g = android.graphics.Color.green(base)
        val b = android.graphics.Color.blue(base)
        val a0 = (style.radialGlowAlpha * 255f).toInt().coerceIn(0, 255)
        val a1 = (style.radialGlowAlpha * 0.35f * 255f).toInt().coerceIn(0, 255)
        paint.shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                android.graphics.Color.argb(a0, r, g, b),
                android.graphics.Color.argb(a1, r, g, b),
                android.graphics.Color.TRANSPARENT,
            ),
            floatArrayOf(0f, 0.55f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, paint)
    }

    if (style.vignetteAlpha > 0.005f) {
        val base = style.vignetteColorArgb.toInt()
        val r = android.graphics.Color.red(base)
        val g = android.graphics.Color.green(base)
        val b = android.graphics.Color.blue(base)
        val aEdge = (style.vignetteAlpha * 255f).toInt().coerceIn(0, 255)
        paint.shader = RadialGradient(
            cx,
            cy,
            radius,
            intArrayOf(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.argb(aEdge, r, g, b),
            ),
            floatArrayOf(0.38f, 1f),
            Shader.TileMode.CLAMP,
        )
        canvas.drawRect(0f, 0f, width, height, paint)
    }
}

/**
 * Composes a CSS-style 4x5 ColorMatrix matching contrast, brightness, saturation,
 * sepia, hue-rotate, grayscale, and optional RGB channel multipliers/offsets.
 */
internal fun composeInstaMatrix(
    brightness: Float = 0f,
    contrast: Float = 1f,
    saturation: Float = 1f,
    sepia: Float = 0f,
    hueRotateDeg: Float = 0f,
    grayscale: Float = 0f,
    rScale: Float = 1f,
    gScale: Float = 1f,
    bScale: Float = 1f,
    rBias: Float = 0f,
    gBias: Float = 0f,
    bBias: Float = 0f,
): FloatArray {
    var mat = floatArrayOf(
        rScale, 0f, 0f, 0f, rBias,
        0f, gScale, 0f, 0f, gBias,
        0f, 0f, bScale, 0f, bBias,
        0f, 0f, 0f, 1f, 0f,
    )

    if (sepia > 0.001f) {
        val s = sepia.coerceIn(0f, 1f)
        val inv = 1f - s
        val sep = floatArrayOf(
            inv + 0.393f * s, 0.769f * s, 0.189f * s, 0f, 0f,
            0.349f * s, inv + 0.686f * s, 0.168f * s, 0f, 0f,
            0.272f * s, 0.534f * s, inv + 0.131f * s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        mat = mul4x5(sep, mat)
    }

    if (grayscale > 0.001f) {
        val g = grayscale.coerceIn(0f, 1f)
        val inv = 1f - g
        val gray = floatArrayOf(
            0.2126f * g + inv, 0.7152f * g, 0.0722f * g, 0f, 0f,
            0.2126f * g, 0.7152f * g + inv, 0.0722f * g, 0f, 0f,
            0.2126f * g, 0.7152f * g, 0.0722f * g + inv, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        mat = mul4x5(gray, mat)
    }

    if (saturation != 1f) {
        val inv = 1f - saturation
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv
        val sat = floatArrayOf(
            r + saturation, g, b, 0f, 0f,
            r, g + saturation, b, 0f, 0f,
            r, g, b + saturation, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        mat = mul4x5(sat, mat)
    }

    if (hueRotateDeg != 0f) {
        val rad = hueRotateDeg * (PI / 180.0)
        val c = cos(rad).toFloat()
        val s = sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        val hue = floatArrayOf(
            lumR + c * (1f - lumR) + s * (-lumR), lumG + c * (-lumG) + s * (-lumG), lumB + c * (-lumB) + s * (1f - lumB), 0f, 0f,
            lumR + c * (-lumR) + s * 0.143f, lumG + c * (1f - lumG) + s * 0.140f, lumB + c * (-lumB) + s * (-0.283f), 0f, 0f,
            lumR + c * (-lumR) + s * (-(1f - lumR)), lumG + c * (-lumG) + s * lumG, lumB + c * (1f - lumB) + s * lumB, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        mat = mul4x5(hue, mat)
    }

    if (contrast != 1f || brightness != 0f) {
        val translate = (-0.5f * contrast + 0.5f + brightness) * 255f
        val bc = floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
        mat = mul4x5(bc, mat)
    }

    return mat
}

private fun mul4x5(a: FloatArray, b: FloatArray): FloatArray {
    val out = FloatArray(20)
    for (row in 0..3) {
        val rOff = row * 5
        for (col in 0..3) {
            out[rOff + col] =
                a[rOff + 0] * b[0 + col] +
                a[rOff + 1] * b[5 + col] +
                a[rOff + 2] * b[10 + col] +
                a[rOff + 3] * b[15 + col]
        }
        out[rOff + 4] =
            a[rOff + 0] * b[4] +
            a[rOff + 1] * b[9] +
            a[rOff + 2] * b[14] +
            a[rOff + 3] * b[19] +
            a[rOff + 4]
    }
    return out
}
