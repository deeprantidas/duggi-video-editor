package com.example.model

import androidx.annotation.FontRes
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import com.example.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontSynthesis
import java.util.concurrent.ConcurrentHashMap

enum class OverlayTextAlign(val label: String) {
    LEFT("Left"),
    CENTER("Center"),
    RIGHT("Right"),
}

enum class TextEntranceAnimation(val label: String) {
    NONE("None"),
    FADE("Fade"),
    POP("Pop"),
    SLIDE("Slide"),
}

enum class FontStudioGroup(val label: String) {
    ALL("All"),
    LUXURY_SERIF("Serif"),
    VIRAL_DISPLAY("Display"),
    MODERN_SANS("Sans"),
    SCRIPT("Script"),
    BENGALI("বাংলা"),
}

object StudioFontCache {
    private val cache = ConcurrentHashMap<Int, FontFamily>()

    fun get(fontRes: Int): FontFamily = cache.getOrPut(fontRes) {
        FontFamily(Font(fontRes))
    }
}

fun isBengaliChar(ch: Char): Boolean = ch in '\u0980'..'\u09FF'

fun containsBengali(text: String): Boolean = text.any(::isBengaliChar)

enum class EditorFontOption(
    val displayName: String,
    val category: String,
    val group: FontStudioGroup,
    @FontRes val fontRes: Int,
    val isBengaliFont: Boolean = false,
) {
    // --- Luxury & Editorial (Serif) ---
    BODONI_MODA("Bodoni Moda", "Luxury Serif", FontStudioGroup.LUXURY_SERIF, R.font.bodoni_moda),
    CORMORANT_GARAMOND("Cormorant", "Editorial Serif", FontStudioGroup.LUXURY_SERIF, R.font.cormorant_garamond),
    CINZEL_DECORATIVE("Cinzel", "Royal Serif", FontStudioGroup.LUXURY_SERIF, R.font.cinzel_decorative),
    PLAYFAIR("Playfair", "Luxury Serif", FontStudioGroup.LUXURY_SERIF, R.font.playfair_display),
    ABRIL_FATFACE("Abril Fatface", "Bold Serif", FontStudioGroup.LUXURY_SERIF, R.font.abril_fatface),
    LIBRE_BASKERVILLE("Baskerville", "Classic Serif", FontStudioGroup.LUXURY_SERIF, R.font.libre_baskerville),

    // --- Viral Reels & Thumbnails (Heavy Display) ---
    SYNE("Syne", "Viral Display", FontStudioGroup.VIRAL_DISPLAY, R.font.syne),
    ANTON("Anton", "Thumbnail Bold", FontStudioGroup.VIRAL_DISPLAY, R.font.anton),
    BEBAS_NEUE("Bebas Neue", "Bold Display", FontStudioGroup.VIRAL_DISPLAY, R.font.bebas_neue),
    OSWALD("Oswald", "Condensed", FontStudioGroup.VIRAL_DISPLAY, R.font.oswald),
    ARCHIVO_BLACK("Archivo Black", "Heavy Display", FontStudioGroup.VIRAL_DISPLAY, R.font.archivo_black),
    UNBOUNDED("Unbounded", "Wide Display", FontStudioGroup.VIRAL_DISPLAY, R.font.unbounded),
    BRICOLAGE_GROTESQUE("Bricolage", "Trendy Display", FontStudioGroup.VIRAL_DISPLAY, R.font.bricolage_grotesque),
    BANGERS("Bangers", "Comic Bold", FontStudioGroup.VIRAL_DISPLAY, R.font.bangers),
    RIGHTEOUS("Righteous", "Futuristic", FontStudioGroup.VIRAL_DISPLAY, R.font.righteous),
    PERMANENT_MARKER("Marker", "Brush", FontStudioGroup.VIRAL_DISPLAY, R.font.permanent_marker),

    // --- Modern Minimalist (Clean Sans) ---
    PLUS_JAKARTA_SANS("Plus Jakarta", "Modern Sans", FontStudioGroup.MODERN_SANS, R.font.plus_jakarta_sans),
    OUTFIT("Outfit", "Minimal Sans", FontStudioGroup.MODERN_SANS, R.font.outfit),
    SPACE_GROTESK("Space Grotesk", "Tech Sans", FontStudioGroup.MODERN_SANS, R.font.space_grotesk),
    SORA("Sora", "Geometric Sans", FontStudioGroup.MODERN_SANS, R.font.sora),
    DM_SANS("DM Sans", "Clean Sans", FontStudioGroup.MODERN_SANS, R.font.dm_sans),
    INTER("Inter", "Clean Pairing", FontStudioGroup.MODERN_SANS, R.font.inter),
    POPPINS("Poppins", "Modern Sans", FontStudioGroup.MODERN_SANS, R.font.poppins),
    MONTSERRAT("Montserrat", "Clean Sans", FontStudioGroup.MODERN_SANS, R.font.montserrat),
    ROBOTO_MONO("Roboto Mono", "Mono", FontStudioGroup.MODERN_SANS, R.font.roboto_mono),

    // --- Stylish Script & Signature ---
    GREAT_VIBES("Great Vibes", "Signature", FontStudioGroup.SCRIPT, R.font.great_vibes),
    ALEX_BRUSH("Alex Brush", "Calligraphy", FontStudioGroup.SCRIPT, R.font.alex_brush),
    PINYON_SCRIPT("Pinyon Script", "Luxury Script", FontStudioGroup.SCRIPT, R.font.pinyon_script),
    ALLURA("Allura", "Soft Script", FontStudioGroup.SCRIPT, R.font.allura),
    CAVEAT("Caveat", "Handwritten", FontStudioGroup.SCRIPT, R.font.caveat),
    DANCING_SCRIPT("Dancing", "Handwritten", FontStudioGroup.SCRIPT, R.font.dancing_script),
    PACIFICO("Pacifico", "Script", FontStudioGroup.SCRIPT, R.font.pacifico),
    LOBSTER("Lobster", "Stylish", FontStudioGroup.SCRIPT, R.font.lobster),

    // --- Complete Premium Bengali Fonts (বাংলা) ---
    NOTO_BENGALI("Noto Sans বাংলা", "Clean Sans", FontStudioGroup.BENGALI, R.font.noto_sans_bengali, isBengaliFont = true),
    HIND_SILIGURI("Hind Siliguri", "Modern Sans", FontStudioGroup.BENGALI, R.font.hind_siliguri, isBengaliFont = true),
    ANEK_BANGLA("Anek Bangla", "Bold Headline", FontStudioGroup.BENGALI, R.font.anek_bangla, isBengaliFont = true),
    NOTO_SERIF_BENGALI("Noto Serif বাংলা", "Cinematic Serif", FontStudioGroup.BENGALI, R.font.noto_serif_bengali, isBengaliFont = true),
    TIRO_BANGLA("Tiro Bangla", "Literary Serif", FontStudioGroup.BENGALI, R.font.tiro_bangla, isBengaliFont = true),
    BALOO_DA_2("Baloo Da 2", "Rounded Bold", FontStudioGroup.BENGALI, R.font.baloo_da_2, isBengaliFont = true),
    GALADA("Galada", "Script বাংলা", FontStudioGroup.BENGALI, R.font.galada, isBengaliFont = true),
    ATMA("Atma", "Playful Display", FontStudioGroup.BENGALI, R.font.atma, isBengaliFont = true),
    MINA("Mina", "Geometric", FontStudioGroup.BENGALI, R.font.mina, isBengaliFont = true),
    ALKATRA("Alkatra", "Calligraphic", FontStudioGroup.BENGALI, R.font.alkatra, isBengaliFont = true),

    // --- Legacy Hindi Support ---
    NOTO_HINDI("हिन्दी", "Hindi", FontStudioGroup.ALL, R.font.noto_sans_devanagari);

    val composeFontFamily: FontFamily
        get() = StudioFontCache.get(fontRes)

    /**
     * Smart balanced pairing when mixing English + Bengali in one line.
     * Example: "ডিসেম্বরের শহরে • Dec 2026"
     */
    val preferredBengaliFallback: EditorFontOption
        get() = when {
            isBengaliFont -> this
            group == FontStudioGroup.LUXURY_SERIF -> NOTO_SERIF_BENGALI
            group == FontStudioGroup.VIRAL_DISPLAY -> ANEK_BANGLA
            group == FontStudioGroup.SCRIPT -> GALADA
            else -> HIND_SILIGURI
        }
}

/**
 * Splits text into contiguous Bengali vs non-Bengali runs and applies balanced font families
 * so English + Bangla lines (e.g. "ডিসেম্বরের শহরে • Dec 2026") look harmonious in height & weight.
 */
fun buildMixedLanguageAnnotatedText(
    text: String,
    primaryFont: EditorFontOption,
): AnnotatedString {
    if (text.isEmpty()) return AnnotatedString("")
    val hasBn = containsBengali(text)
    if (!hasBn || primaryFont.isBengaliFont) {
        return AnnotatedString(text)
    }
    val bnFamily = primaryFont.preferredBengaliFallback.composeFontFamily
    val latinFamily = primaryFont.composeFontFamily
    return buildAnnotatedString {
        var i = 0
        while (i < text.length) {
            val runIsBn = isBengaliChar(text[i])
            val start = i
            while (i < text.length && (isBengaliChar(text[i]) == runIsBn || text[i] == ' ')) {
                // Keep trailing space grouped smoothly with the current run
                if (text[i] == ' ' && i + 1 < text.length && isBengaliChar(text[i + 1]) != runIsBn) {
                    i++
                    break
                }
                i++
            }
            val chunk = text.substring(start, i)
            pushStyle(
                SpanStyle(
                    fontFamily = if (runIsBn) bnFamily else latinFamily,
                    fontSynthesis = if (runIsBn) FontSynthesis.None else FontSynthesis.All,
                ),
            )
            append(chunk)
            pop()
        }
    }
}

enum class DesignerTextStylePreset(
    val label: String,
    val badge: String,
    val accentHex: Long,
) {
    GOLD_CINEMATIC("Gold Cinematic", "Luxury", 0xFFFFD54FL),
    VIRAL_POP("Viral Pop", "Bold", 0xFFFFFFFFL),
    ROMANTIC_LYRIC("Romantic Lyric", "Soft", 0xFFF8BBD0L),
    NEON_NIGHT("Neon Night", "Glow", 0xFF00E5FFL),
    MINIMAL_VLOG("Minimal Vlog", "Clean", 0xFF90CAF9L);

    fun applyTo(overlay: OverlayItem.TextOverlay): OverlayItem.TextOverlay {
        val isBn = containsBengali(overlay.text)
        return when (this) {
            GOLD_CINEMATIC -> overlay.copy(
                font = if (isBn) EditorFontOption.NOTO_SERIF_BENGALI else EditorFontOption.CINZEL_DECORATIVE,
                colorArgb = 0xFFFFD54FL,
                showBackground = false,
                showOutline = false,
                showShadow = true,
                useGoldGradient = true,
                isNeonGradient = false,
                glowColorArgb = 0xCCFFB300L,
                glowRadiusDp = 12f,
                outlineWidthDp = 2f,
                stylePreset = TextStylePreset.CINEMA_TAG,
            )
            VIRAL_POP -> overlay.copy(
                font = if (isBn) EditorFontOption.ANEK_BANGLA else EditorFontOption.ANTON,
                colorArgb = 0xFFFFFFFFL,
                showBackground = false,
                showOutline = true,
                outlineColorArgb = 0xFF000000L,
                outlineWidthDp = 7.5f,
                showShadow = true,
                useGoldGradient = false,
                isNeonGradient = false,
                glowColorArgb = null,
                glowRadiusDp = 0f,
                stylePreset = TextStylePreset.CLEAN,
            )
            ROMANTIC_LYRIC -> overlay.copy(
                font = if (isBn) EditorFontOption.TIRO_BANGLA else EditorFontOption.GREAT_VIBES,
                colorArgb = 0xFFFFFFFFL,
                showBackground = false,
                showOutline = false,
                showShadow = true,
                useGoldGradient = false,
                isNeonGradient = false,
                glowColorArgb = 0xEEFFFFFFL,
                glowRadiusDp = 16f,
                outlineWidthDp = 2f,
                stylePreset = TextStylePreset.NEON_GLOW,
            )
            NEON_NIGHT -> overlay.copy(
                font = if (isBn) EditorFontOption.GALADA else EditorFontOption.SYNE,
                colorArgb = 0xFF00E5FFL,
                showBackground = false,
                showOutline = true,
                outlineColorArgb = 0xFFFF2EE6L,
                outlineWidthDp = 3f,
                showShadow = true,
                useGoldGradient = false,
                isNeonGradient = true,
                glowColorArgb = 0xEE00E5FFL,
                glowRadiusDp = 18f,
                stylePreset = TextStylePreset.NEON_GLOW,
            )
            MINIMAL_VLOG -> overlay.copy(
                font = if (isBn) EditorFontOption.HIND_SILIGURI else EditorFontOption.OUTFIT,
                colorArgb = 0xFFFFFFFFL,
                showBackground = true,
                bgColorArgb = 0xB80E1218L,
                showOutline = false,
                showShadow = false,
                useGoldGradient = false,
                isNeonGradient = false,
                glowColorArgb = null,
                glowRadiusDp = 0f,
                outlineWidthDp = 0f,
                stylePreset = TextStylePreset.BOLD_PILL,
            )
        }
    }
}

enum class StickerCategory(val label: String) {
    EMOJIS("Emojis"),
    REACTIONS("Reactions"),
    ARROWS("Arrows"),
    BADGES("Badges"),
    SPARKLES("Sparkles"),
}

data class EffectAdjustments(
    val brightness: Float = 0f,     // -0.5f .. +0.5f
    val contrast: Float = 1f,       // 0.4f .. 1.8f
    val saturation: Float = 1f,     // 0f .. 2f
    val blurDp: Float = 0f,         // 0f .. 14f
    val vignette: Float = 0f,       // 0f .. 1f
    val hueRotateDeg: Float = 0f,   // -180f .. +180f
    val fadeEnabled: Boolean = false,
    val zoomPulseEnabled: Boolean = false,
    val glitchTintEnabled: Boolean = false,
    val shakeEnabled: Boolean = false,
) {
    val hasAnyActive: Boolean
        get() = brightness != 0f || contrast != 1f || saturation != 1f ||
            blurDp > 0.1f || vignette > 0.01f || hueRotateDeg != 0f ||
            fadeEnabled || zoomPulseEnabled || glitchTintEnabled || shakeEnabled

    /**
     * Builds a combined 4x5 ColorMatrix merging the active FilterPreset +
     * Brightness, Contrast, Saturation, and Hue Rotate sliders.
     */
    fun buildColorMatrix(preset: FilterPreset, intensity: Float): FloatArray {
        val base = preset.blendedMatrix(intensity)
        val sat = buildSaturationMatrix(saturation)
        val briCon = buildBrightnessContrastMatrix(brightness, contrast)
        val hue = buildHueRotateMatrix(hueRotateDeg)
        return multiplyColorMatrices(
            hue,
            multiplyColorMatrices(
                sat,
                multiplyColorMatrices(briCon, base),
            ),
        )
    }

    private fun buildSaturationMatrix(s: Float): FloatArray {
        val inv = 1f - s
        val r = 0.213f * inv
        val g = 0.715f * inv
        val b = 0.072f * inv
        return floatArrayOf(
            r + s, g, b, 0f, 0f,
            r, g + s, b, 0f, 0f,
            r, g, b + s, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun buildBrightnessContrastMatrix(brightness: Float, contrast: Float): FloatArray {
        val translate = (-0.5f * contrast + 0.5f + brightness) * 255f
        return floatArrayOf(
            contrast, 0f, 0f, 0f, translate,
            0f, contrast, 0f, 0f, translate,
            0f, 0f, contrast, 0f, translate,
            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun buildHueRotateMatrix(deg: Float): FloatArray {
        if (deg == 0f) return IDENTITY_MATRIX.copyOf()
        val rad = deg * (PI / 180.0)
        val cosVal = cos(rad).toFloat()
        val sinVal = sin(rad).toFloat()
        val lumR = 0.213f
        val lumG = 0.715f
        val lumB = 0.072f
        return floatArrayOf(
            lumR + cosVal * (1f - lumR) + sinVal * (-lumR),
            lumG + cosVal * (-lumG) + sinVal * (-lumG),
            lumB + cosVal * (-lumB) + sinVal * (1f - lumB),
            0f, 0f,

            lumR + cosVal * (-lumR) + sinVal * 0.143f,
            lumG + cosVal * (1f - lumG) + sinVal * 0.140f,
            lumB + cosVal * (-lumB) + sinVal * (-0.283f),
            0f, 0f,

            lumR + cosVal * (-lumR) + sinVal * (-(1f - lumR)),
            lumG + cosVal * (-lumG) + sinVal * lumG,
            lumB + cosVal * (1f - lumB) + sinVal * lumB,
            0f, 0f,

            0f, 0f, 0f, 1f, 0f,
        )
    }

    private fun multiplyColorMatrices(a: FloatArray, b: FloatArray): FloatArray {
        val out = FloatArray(20)
        for (row in 0..3) {
            for (col in 0..4) {
                var sum = 0f
                for (k in 0..3) {
                    sum += a[row * 5 + k] * b[k * 5 + col]
                }
                if (col == 4) {
                    sum += a[row * 5 + 4]
                }
                out[row * 5 + col] = sum
            }
        }
        return out
    }

    companion object {
        private val IDENTITY_MATRIX = floatArrayOf(
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 1f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f,
        )
    }
}

data class AnimatedEffectTransform(
    val zoomFactor: Float = 1f,
    val offsetXFraction: Float = 0f,
    val offsetYFraction: Float = 0f,
    val blackFadeAlpha: Float = 0f,
    val glitchActive: Boolean = false,
    val glitchPhase: Float = 0f,
)

fun computeAnimatedEffects(
    effects: EffectAdjustments,
    playheadMs: Long,
    totalDurationMs: Long,
): AnimatedEffectTransform {
    val dur = totalDurationMs.coerceAtLeast(1000L)
    val tSec = playheadMs / 1000.0

    val zoom = if (effects.zoomPulseEnabled) {
        1f + (0.045f * (0.5f + 0.5f * sin(tSec * PI * 2.2).toFloat()))
    } else 1f

    val shakeX = if (effects.shakeEnabled) {
        (sin(tSec * 29.0) * 0.012 + cos(tSec * 47.0) * 0.006).toFloat()
    } else 0f
    val shakeY = if (effects.shakeEnabled) {
        (cos(tSec * 31.0) * 0.010 + sin(tSec * 41.0) * 0.005).toFloat()
    } else 0f

    val fadeWindow = (dur * 0.16f).coerceIn(300f, 1200f)
    val fadeAlpha = if (effects.fadeEnabled) {
        when {
            playheadMs < fadeWindow -> 1f - (playheadMs / fadeWindow).coerceIn(0f, 1f)
            playheadMs > dur - fadeWindow -> 1f - ((dur - playheadMs) / fadeWindow).coerceIn(0f, 1f)
            else -> 0f
        }
    } else 0f

    val glitchBucket = (playheadMs / 140L) % 6L
    val glitchOn = effects.glitchTintEnabled && (glitchBucket == 0L || glitchBucket == 3L)
    val glitchPhase = ((playheadMs % 500L) / 500f)

    return AnimatedEffectTransform(
        zoomFactor = zoom,
        offsetXFraction = shakeX,
        offsetYFraction = shakeY,
        blackFadeAlpha = fadeAlpha,
        glitchActive = glitchOn,
        glitchPhase = glitchPhase,
    )
}

data class OverlayAnimState(
    val alpha: Float = 1f,
    val scale: Float = 1f,
    val offsetYFraction: Float = 0f,
)

fun computeTextAnimation(
    animation: TextEntranceAnimation,
    localMs: Long,
    durationMs: Long,
): OverlayAnimState {
    if (animation == TextEntranceAnimation.NONE) return OverlayAnimState()
    val inWindow = (durationMs * 0.28f).coerceIn(220f, 650f)
    val p = (localMs / inWindow).coerceIn(0f, 1f)
    val eased = 1f - (1f - p) * (1f - p) * (1f - p)
    return when (animation) {
        TextEntranceAnimation.NONE -> OverlayAnimState()
        TextEntranceAnimation.FADE -> OverlayAnimState(alpha = eased)
        TextEntranceAnimation.POP -> {
            val overshoot = if (p < 0.7f) {
                0.2f + (p / 0.7f) * 0.96f
            } else {
                1.16f - ((p - 0.7f) / 0.3f) * 0.16f
            }
            OverlayAnimState(alpha = p.coerceIn(0f, 1f), scale = overshoot)
        }
        TextEntranceAnimation.SLIDE -> OverlayAnimState(
            alpha = eased,
            offsetYFraction = (1f - eased) * 0.10f,
        )
    }
}
