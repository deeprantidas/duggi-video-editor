package com.example.model

import android.graphics.Bitmap
import android.graphics.Color as AndroidColor
import java.io.BufferedReader
import java.io.InputStream
import java.io.InputStreamReader
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin

data class ColorWheelValue(
    val dx: Float = 0f,     // -1f..1f horizontal position inside circle
    val dy: Float = 0f,     // -1f..1f vertical position inside circle
    val luma: Float = 0f,   // -0.5f..0.5f brightness / luminance offset
) {
    val isNeutral: Boolean
        get() = abs(dx) < 0.01f && abs(dy) < 0.01f && abs(luma) < 0.005f

    /**
     * Converts wheel (dx, dy) into normalized signed RGB tint offset (-1..1 range).
     */
    fun toRgbOffset(): Triple<Float, Float, Float> {
        val mag = hypot(dx, dy).coerceIn(0f, 1f)
        if (mag < 0.005f) return Triple(0f, 0f, 0f)
        val angleRad = atan2(-dy, dx) // +Y up on screen = 90°
        val hueDeg = ((angleRad * 180.0 / PI) + 360.0) % 360.0
        val rgb = AndroidColor.HSVToColor(floatArrayOf(hueDeg.toFloat(), 1f, 1f))
        val r = AndroidColor.red(rgb) / 255f
        val g = AndroidColor.green(rgb) / 255f
        val b = AndroidColor.blue(rgb) / 255f
        val avg = (r + g + b) / 3f
        return Triple((r - avg) * mag, (g - avg) * mag, (b - avg) * mag)
    }
}

data class SavedLutPreset(
    val id: String,
    val name: String,
    val fileName: String? = null,
    val size: Int = 17,
    val isBuiltIn: Boolean = false,
    val accentStartArgb: Long = 0xFF00B4D8L,
    val accentEndArgb: Long = 0xFFFF8C42L,
    val addedAtMs: Long = System.currentTimeMillis(),
)

data class ColorGradingState(
    val lift: ColorWheelValue = ColorWheelValue(),   // Shadows
    val gamma: ColorWheelValue = ColorWheelValue(),  // Midtones
    val gain: ColorWheelValue = ColorWheelValue(),   // Highlights
    val activeLutId: String? = null,
    val lutIntensity: Float = 0.85f,
    val compareEnabled: Boolean = false,
    val compareSplitX: Float = 0.5f,
) {
    val hasWheelsAdjustment: Boolean
        get() = !lift.isNeutral || !gamma.isNeutral || !gain.isNeutral

    val hasAnyGrading: Boolean
        get() = hasWheelsAdjustment || (activeLutId != null && lutIntensity > 0.01f)

    /**
     * Fast 4x5 ColorMatrix approximation of Lift / Gamma / Gain wheels for real-time
     * video preview when per-pixel shader processing is not running.
     */
    fun buildWheelsColorMatrix(): FloatArray {
        val (lr, lg, lb) = lift.toRgbOffset()
        val (mr, mg, mb) = gamma.toRgbOffset()
        val (hr, hg, hb) = gain.toRgbOffset()

        val rGain = (1f + hr * 0.48f + mr * 0.22f + gain.luma * 0.55f + gamma.luma * 0.30f).coerceIn(0.35f, 1.85f)
        val gGain = (1f + hg * 0.48f + mg * 0.22f + gain.luma * 0.55f + gamma.luma * 0.30f).coerceIn(0.35f, 1.85f)
        val bGain = (1f + hb * 0.48f + mb * 0.22f + gain.luma * 0.55f + gamma.luma * 0.30f).coerceIn(0.35f, 1.85f)

        val rOff = (lr * 0.30f + mr * 0.14f + lift.luma * 0.42f + gamma.luma * 0.18f) * 255f
        val gOff = (lg * 0.30f + mg * 0.14f + lift.luma * 0.42f + gamma.luma * 0.18f) * 255f
        val bOff = (lb * 0.30f + mb * 0.14f + lift.luma * 0.42f + gamma.luma * 0.18f) * 255f

        return floatArrayOf(
            rGain, 0f, 0f, 0f, rOff,
            0f, gGain, 0f, 0f, gOff,
            0f, 0f, bGain, 0f, bOff,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    /**
     * Composes Effects matrix + Color Wheels matrix + optional LUT approximate matrix.
     */
    fun buildCombinedColorMatrix(
        effects: EffectAdjustments,
        filterPreset: FilterPreset,
        filterIntensity: Float,
        lut: CubeLut3D?,
    ): FloatArray {
        var mat = effects.buildColorMatrix(filterPreset, filterIntensity)
        if (hasWheelsAdjustment) {
            mat = multiply4x5(buildWheelsColorMatrix(), mat)
        }
        if (lut != null && lutIntensity > 0.01f) {
            mat = multiply4x5(lut.toApproxColorMatrix(lutIntensity), mat)
        }
        return mat
    }

    /**
     * True client-side per-pixel grading: applies tonal-band weighted Lift/Gamma/Gain
     * (shadows/midtones/highlights) plus exact trilinear 3D .cube LUT interpolation.
     */
    fun applyExactGradingToBitmap(
        src: Bitmap,
        lut: CubeLut3D?,
        recycleSource: Boolean = false,
    ): Bitmap {
        if (!hasAnyGrading) return src
        val w = src.width
        val h = src.height
        val total = w * h
        val pixels = IntArray(total)
        val working = if (src.config == Bitmap.Config.ARGB_8888) {
            src
        } else {
            src.copy(Bitmap.Config.ARGB_8888, false)
        }
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        val useWheels = hasWheelsAdjustment
        val (lr, lg, lb) = lift.toRgbOffset()
        val (mr, mg, mb) = gamma.toRgbOffset()
        val (hr, hg, hb) = gain.toRgbOffset()
        val liftL = lift.luma
        val gammaL = gamma.luma
        val gainL = gain.luma

        val useLut = lut != null && lutIntensity > 0.01f
        val lutBlend = lutIntensity.coerceIn(0f, 1f)
        val lutSize = lut?.size ?: 0
        val lutMax = (lutSize - 1).coerceAtLeast(1)
        val lutData = lut?.table

        for (i in 0 until total) {
            val c = pixels[i]
            val a = c and -0x1000000
            var r = ((c ushr 16) and 0xFF) / 255f
            var g = ((c ushr 8) and 0xFF) / 255f
            var b = (c and 0xFF) / 255f

            if (useWheels) {
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b).coerceIn(0f, 1f)
                val wShadow = (1f - lum) * (1f - lum)
                val wMid = 4f * lum * (1f - lum)
                val wHigh = lum * lum

                // Lift affects shadows multiplicatively + offset
                r += (lr * 0.42f + liftL * 0.45f) * wShadow
                g += (lg * 0.42f + liftL * 0.45f) * wShadow
                b += (lb * 0.42f + liftL * 0.45f) * wShadow

                // Gamma affects midtones smoothly
                r += (mr * 0.36f + gammaL * 0.38f) * wMid
                g += (mg * 0.36f + gammaL * 0.38f) * wMid
                b += (mb * 0.36f + gammaL * 0.38f) * wMid

                // Gain scales highlights cleanly
                r *= (1f + (hr * 0.55f + gainL * 0.55f) * wHigh).coerceAtLeast(0.2f)
                g *= (1f + (hg * 0.55f + gainL * 0.55f) * wHigh).coerceAtLeast(0.2f)
                b *= (1f + (hb * 0.55f + gainL * 0.55f) * wHigh).coerceAtLeast(0.2f)

                r = r.coerceIn(0f, 1f)
                g = g.coerceIn(0f, 1f)
                b = b.coerceIn(0f, 1f)
            }

            if (useLut && lutData != null) {
                val rf = r * lutMax
                val gf = g * lutMax
                val bf = b * lutMax

                val r0 = rf.toInt().coerceIn(0, lutMax)
                val g0 = gf.toInt().coerceIn(0, lutMax)
                val b0 = bf.toInt().coerceIn(0, lutMax)
                val r1 = (r0 + 1).coerceAtMost(lutMax)
                val g1 = (g0 + 1).coerceAtMost(lutMax)
                val b1 = (b0 + 1).coerceAtMost(lutMax)

                val dr = rf - r0
                val dg = gf - g0
                val db = bf - b0

                // Standard .cube order: R varies fastest, then G, then B
                val s2 = lutSize * lutSize
                val i000 = (b0 * s2 + g0 * lutSize + r0) * 3
                val i100 = (b0 * s2 + g0 * lutSize + r1) * 3
                val i010 = (b0 * s2 + g1 * lutSize + r0) * 3
                val i110 = (b0 * s2 + g1 * lutSize + r1) * 3
                val i001 = (b1 * s2 + g0 * lutSize + r0) * 3
                val i101 = (b1 * s2 + g0 * lutSize + r1) * 3
                val i011 = (b1 * s2 + g1 * lutSize + r0) * 3
                val i111 = (b1 * s2 + g1 * lutSize + r1) * 3

                fun interpChannel(ch: Int): Float {
                    val c00 = lutData[i000 + ch] + (lutData[i100 + ch] - lutData[i000 + ch]) * dr
                    val c10 = lutData[i010 + ch] + (lutData[i110 + ch] - lutData[i010 + ch]) * dr
                    val c01 = lutData[i001 + ch] + (lutData[i101 + ch] - lutData[i001 + ch]) * dr
                    val c11 = lutData[i011 + ch] + (lutData[i111 + ch] - lutData[i011 + ch]) * dr
                    val c0 = c00 + (c10 - c00) * dg
                    val c1 = c01 + (c11 - c01) * dg
                    return c0 + (c1 - c0) * db
                }

                val lrOut = interpChannel(0)
                val lgOut = interpChannel(1)
                val lbOut = interpChannel(2)

                r = (r + (lrOut - r) * lutBlend).coerceIn(0f, 1f)
                g = (g + (lgOut - g) * lutBlend).coerceIn(0f, 1f)
                b = (b + (lbOut - b) * lutBlend).coerceIn(0f, 1f)
            }

            val ri = (r * 255f).roundToInt().coerceIn(0, 255)
            val gi = (g * 255f).roundToInt().coerceIn(0, 255)
            val bi = (b * 255f).roundToInt().coerceIn(0, 255)
            pixels[i] = a or (ri shl 16) or (gi shl 8) or bi
        }

        if (working !== src && !working.isRecycled) working.recycle()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        out.setPixels(pixels, 0, w, 0, 0, w, h)
        if (recycleSource && out !== src && !src.isRecycled) src.recycle()
        return out
    }

    companion object {
        fun multiply4x5(a: FloatArray, b: FloatArray): FloatArray {
            val out = FloatArray(20)
            for (row in 0..3) {
                for (col in 0..4) {
                    var sum = 0f
                    for (k in 0..3) {
                        sum += a[row * 5 + k] * b[k * 5 + col]
                    }
                    if (col == 4) sum += a[row * 5 + 4]
                    out[row * 5 + col] = sum
                }
            }
            return out
        }
    }
}

class CubeLut3D(
    val title: String,
    val size: Int,
    val table: FloatArray, // length == size * size * size * 3 (R varies fastest, then G, then B)
) {
    /**
     * Derives a fast 4x5 ColorMatrix approximation of this 3D LUT by sampling shadow/mid/highlight
     * neutrals and primary corner hues, blended by [intensity].
     */
    fun toApproxColorMatrix(intensity: Float): FloatArray {
        val t = intensity.coerceIn(0f, 1f)
        if (t < 0.005f) {
            return floatArrayOf(
                1f, 0f, 0f, 0f, 0f,
                0f, 1f, 0f, 0f, 0f,
                0f, 0f, 1f, 0f, 0f,
                0f, 0f, 0f, 1f, 0f,
            )
        }
        val b0 = sample(0.08f, 0.08f, 0.08f)
        val w1 = sample(0.92f, 0.92f, 0.92f)
        val red = sample(0.9f, 0.2f, 0.2f)
        val grn = sample(0.2f, 0.9f, 0.2f)
        val blu = sample(0.2f, 0.2f, 0.9f)

        val rGain = ((w1[0] - b0[0]) / 0.84f).coerceIn(0.45f, 1.65f)
        val gGain = ((w1[1] - b0[1]) / 0.84f).coerceIn(0.45f, 1.65f)
        val bGain = ((w1[2] - b0[2]) / 0.84f).coerceIn(0.45f, 1.65f)

        val rOff = (b0[0] - 0.08f * rGain) * 255f
        val gOff = (b0[1] - 0.08f * gGain) * 255f
        val bOff = (b0[2] - 0.08f * bGain) * 255f

        val rgMix = ((red[1] - 0.2f) * 0.22f).coerceIn(-0.25f, 0.25f)
        val rbMix = ((red[2] - 0.2f) * 0.22f).coerceIn(-0.25f, 0.25f)
        val grMix = ((grn[0] - 0.2f) * 0.22f).coerceIn(-0.25f, 0.25f)
        val brMix = ((blu[0] - 0.2f) * 0.22f).coerceIn(-0.25f, 0.25f)

        val raw = floatArrayOf(
            rGain, grMix, brMix, 0f, rOff,
            rgMix, gGain, 0f, 0f, gOff,
            rbMix, 0f, bGain, 0f, bOff,
            0f, 0f, 0f, 1f, 0f,
        )
        val identity = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
        return FloatArray(20) { i -> identity[i] + (raw[i] - identity[i]) * t }
    }

    private fun sample(r: Float, g: Float, b: Float): FloatArray {
        val m = size - 1
        val ri = (r.coerceIn(0f, 1f) * m).roundToInt()
        val gi = (g.coerceIn(0f, 1f) * m).roundToInt()
        val bi = (b.coerceIn(0f, 1f) * m).roundToInt()
        val idx = (bi * size * size + gi * size + ri) * 3
        return floatArrayOf(table[idx], table[idx + 1], table[idx + 2])
    }
}

object CubeLutParser {
    sealed class ParseResult {
        data class Success(val lut: CubeLut3D) : ParseResult()
        data class Error(val message: String) : ParseResult()
    }

    fun parse(input: InputStream, fallbackTitle: String = "Custom LUT"): ParseResult {
        return try {
            var title = fallbackTitle
            var size = 0
            val domainMin = floatArrayOf(0f, 0f, 0f)
            val domainMax = floatArrayOf(1f, 1f, 1f)
            val values = ArrayList<Float>(17 * 17 * 17 * 3)

            BufferedReader(InputStreamReader(input)).use { reader ->
                reader.lineSequence().forEach { rawLine ->
                    val line = rawLine.trim()
                    if (line.isEmpty() || line.startsWith("#")) return@forEach
                    val upper = line.uppercase()
                    when {
                        upper.startsWith("TITLE") -> {
                            title = line.substringAfter(" ", "").trim().trim('"').ifBlank { fallbackTitle }
                        }
                        upper.startsWith("LUT_3D_SIZE") -> {
                            size = line.split(Regex("\\s+")).getOrNull(1)?.toIntOrNull() ?: 0
                        }
                        upper.startsWith("LUT_1D_SIZE") -> {
                            return ParseResult.Error("Only 3D .cube LUT files are supported (found 1D LUT).")
                        }
                        upper.startsWith("DOMAIN_MIN") -> {
                            val parts = line.split(Regex("\\s+"))
                            if (parts.size >= 4) {
                                domainMin[0] = parts[1].toFloatOrNull() ?: 0f
                                domainMin[1] = parts[2].toFloatOrNull() ?: 0f
                                domainMin[2] = parts[3].toFloatOrNull() ?: 0f
                            }
                        }
                        upper.startsWith("DOMAIN_MAX") -> {
                            val parts = line.split(Regex("\\s+"))
                            if (parts.size >= 4) {
                                domainMax[0] = parts[1].toFloatOrNull() ?: 1f
                                domainMax[1] = parts[2].toFloatOrNull() ?: 1f
                                domainMax[2] = parts[3].toFloatOrNull() ?: 1f
                            }
                        }
                        else -> {
                            val parts = line.split(Regex("\\s+"))
                            if (parts.size >= 3) {
                                val r = parts[0].toFloatOrNull()
                                val g = parts[1].toFloatOrNull()
                                val b = parts[2].toFloatOrNull()
                                if (r != null && g != null && b != null) {
                                    val spanR = (domainMax[0] - domainMin[0]).takeIf { abs(it) > 1e-4f } ?: 1f
                                    val spanG = (domainMax[1] - domainMin[1]).takeIf { abs(it) > 1e-4f } ?: 1f
                                    val spanB = (domainMax[2] - domainMin[2]).takeIf { abs(it) > 1e-4f } ?: 1f
                                    values.add(((r - domainMin[0]) / spanR).coerceIn(0f, 1f))
                                    values.add(((g - domainMin[1]) / spanG).coerceIn(0f, 1f))
                                    values.add(((b - domainMin[2]) / spanB).coerceIn(0f, 1f))
                                }
                            }
                        }
                    }
                }
            }

            if (size !in 2..65) {
                return ParseResult.Error("Missing or invalid LUT_3D_SIZE (expected 2–65).")
            }
            val expected = size * size * size * 3
            if (values.size < expected) {
                return ParseResult.Error("Incomplete .cube table: expected ${expected / 3} RGB rows, found ${values.size / 3}.")
            }
            val table = FloatArray(expected) { values[it] }
            ParseResult.Success(CubeLut3D(title = title, size = size, table = table))
        } catch (e: Exception) {
            ParseResult.Error("Could not parse .cube LUT file: ${e.message ?: "Invalid format"}")
        }
    }
}

object BuiltInLutPresets {
    const val ID_TEAL_ORANGE = "builtin_lut_teal_orange"
    const val ID_MOODY_FILM = "builtin_lut_moody_film"
    const val ID_GOLDEN_VLOG = "builtin_lut_golden_vlog"
    const val ID_SOFT_PASTEL = "builtin_lut_soft_pastel"

    val metadata: List<SavedLutPreset> = listOf(
        SavedLutPreset(
            id = ID_TEAL_ORANGE,
            name = "Teal & Orange",
            size = 17,
            isBuiltIn = true,
            accentStartArgb = 0xFF0A9396L,
            accentEndArgb = 0xFFEE9B00L,
        ),
        SavedLutPreset(
            id = ID_MOODY_FILM,
            name = "Moody Film",
            size = 17,
            isBuiltIn = true,
            accentStartArgb = 0xFF2B2D42L,
            accentEndArgb = 0xFF8D99AEL,
        ),
        SavedLutPreset(
            id = ID_GOLDEN_VLOG,
            name = "Golden Vlog",
            size = 17,
            isBuiltIn = true,
            accentStartArgb = 0xFFFFB703L,
            accentEndArgb = 0xFFFB8500L,
        ),
        SavedLutPreset(
            id = ID_SOFT_PASTEL,
            name = "Soft Pastel",
            size = 17,
            isBuiltIn = true,
            accentStartArgb = 0xFFCDB4DBL,
            accentEndArgb = 0xFFFFC8DDL,
        ),
    )

    private val cache = mutableMapOf<String, CubeLut3D>()

    fun getLut(id: String): CubeLut3D? {
        cache[id]?.let { return it }
        val created = when (id) {
            ID_TEAL_ORANGE -> buildLut("Teal & Orange") { r, g, b ->
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                val sh = (1f - lum).pow(1.4f)
                val hi = lum.pow(1.2f)
                val cr = sCurve(r) + hi * 0.14f - sh * 0.09f
                val cg = sCurve(g) + hi * 0.03f + sh * 0.04f
                val cb = sCurve(b) - hi * 0.14f + sh * 0.13f
                Triple(cr, cg, cb)
            }
            ID_MOODY_FILM -> buildLut("Moody Film") { r, g, b ->
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                val desatR = lum + (r - lum) * 0.68f
                val desatG = lum + (g - lum) * 0.72f
                val desatB = lum + (b - lum) * 0.78f
                val cr = 0.055f + desatR * 0.86f
                val cg = 0.062f + desatG * 0.86f
                val cb = 0.080f + desatB * 0.85f
                Triple(cr, cg, cb)
            }
            ID_GOLDEN_VLOG -> buildLut("Golden Vlog") { r, g, b ->
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                val cr = (r.pow(0.92f) + 0.05f + lum * 0.06f)
                val cg = (g.pow(0.96f) + 0.03f + lum * 0.02f)
                val cb = (b.pow(1.06f) - 0.03f)
                Triple(cr, cg, cb)
            }
            ID_SOFT_PASTEL -> buildLut("Soft Pastel") { r, g, b ->
                val lum = (0.2126f * r + 0.7152f * g + 0.0722f * b)
                val softR = lum + (r - lum) * 0.76f
                val softG = lum + (g - lum) * 0.78f
                val softB = lum + (b - lum) * 0.84f
                val cr = 0.09f + softR * 0.84f + 0.03f
                val cg = 0.08f + softG * 0.83f + 0.01f
                val cb = 0.10f + softB * 0.84f + 0.04f
                Triple(cr, cg, cb)
            }
            else -> null
        }
        if (created != null) cache[id] = created
        return created
    }

    private fun sCurve(x: Float): Float {
        val c = x.coerceIn(0f, 1f)
        return c * c * (3f - 2f * c) * 0.35f + c * 0.65f
    }

    private fun buildLut(
        title: String,
        size: Int = 17,
        transform: (Float, Float, Float) -> Triple<Float, Float, Float>,
    ): CubeLut3D {
        val out = FloatArray(size * size * size * 3)
        val denom = (size - 1).toFloat()
        var idx = 0
        for (bi in 0 until size) {
            val b = bi / denom
            for (gi in 0 until size) {
                val g = gi / denom
                for (ri in 0 until size) {
                    val r = ri / denom
                    val (nr, ng, nb) = transform(r, g, b)
                    out[idx++] = nr.coerceIn(0f, 1f)
                    out[idx++] = ng.coerceIn(0f, 1f)
                    out[idx++] = nb.coerceIn(0f, 1f)
                }
            }
        }
        return CubeLut3D(title = title, size = size, table = out)
    }
}
