package dev.daytoday.android.engine

import dev.daytoday.android.model.Weather
import kotlin.math.abs
import kotlin.math.cbrt
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Colour maths for skies, swatches, and the daylight tone.
 *
 * This is a Kotlin port of the presentation layer published on
 * daytoday.muhraufan.com (Sky.swift's palettes, OKLab mixing, the 4 x 3 mesh
 * recipe, and Daylight.tone). Keeping it free of Android imports lets the unit
 * tests verify the numbers on a plain JVM.
 */
data class Rgb(val r: Float, val g: Float, val b: Float) {
    fun toArgb(): Int {
        val rr = (r.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        val gg = (g.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        val bb = (b.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
    }

    fun withAlpha(alpha: Float): Int {
        val a = (alpha.coerceIn(0f, 1f) * 255f + 0.5f).toInt()
        return (a shl 24) or (toArgb() and 0x00FFFFFF)
    }
}

data class SkyPalette(
    val from: Rgb,
    val to: Rgb,
    val left: Rgb,
    val leftDeep: Rgb,
    val right: Rgb,
    val rightDeep: Rgb,
    val glow: Rgb,
    val isDark: Boolean,
)

data class GradientSpec(
    val colors: List<Rgb>,
    val positions: List<Float>,
)

object SkyMath {
    private fun rgb(hex: Int) = Rgb(
        ((hex shr 16) and 0xFF) / 255f,
        ((hex shr 8) and 0xFF) / 255f,
        (hex and 0xFF) / 255f,
    )

    /** from, to, left, leftDeep, right, rightDeep, glow, isDark */
    private val raw: Map<Weather, List<Int>> = mapOf(
        Weather.SUNNY to listOf(0xFFD766, 0xFFAE7A, 0xFFAE7A, 0xFF9E6E, 0xFFD766, 0xFFC94D, 0xFFE596),
        Weather.CLEAR to listOf(0xBFE2F6, 0xBCEBD4, 0xBFE2F6, 0x9FD8F5, 0xBCEBD4, 0xA2E6C6, 0xDDF3F5),
        Weather.CLOUDY to listOf(0xD9DAE2, 0xCBC2E4, 0xD9DAE2, 0xC9CBD6, 0xCBC2E4, 0xBDB0E0, 0xECEAF1),
        Weather.HAZY to listOf(0xEEDFCB, 0xDDB1AD, 0xDDB1AD, 0xD9A6A4, 0xEEDFCB, 0xE8D3B8, 0xF5EBDD),
        Weather.SNOWY to listOf(0xE4EEFA, 0xC6D2F2, 0xD3E3F6, 0xADC7EC, 0xDCE2F7, 0xB7C2EC, 0xF3F7FD),
        Weather.RAINY to listOf(0x2F7A82, 0x53719C, 0x3A848C, 0x2A727B, 0x5A78A2, 0x4C6B98, 0x9CC2CA),
        Weather.STORMY to listOf(0x3B3A8F, 0x7A4BE0, 0x46449C, 0x36348A, 0x7D52DE, 0x6A45D0, 0x9F97E4),
    )

    val palettes: Map<Weather, SkyPalette> = raw.mapValues { (weather, p) ->
        SkyPalette(
            from = rgb(p[0]), to = rgb(p[1]), left = rgb(p[2]), leftDeep = rgb(p[3]),
            right = rgb(p[4]), rightDeep = rgb(p[5]), glow = rgb(p[6]),
            isDark = weather == Weather.RAINY || weather == Weather.STORMY,
        )
    }

    private val bandRaw: Map<Weather, List<Int>> = mapOf(
        Weather.SUNNY to listOf(0xFFCC33, 0xFF9A4D, 0xFF6F91),
        Weather.CLEAR to listOf(0x33C8EC, 0x4FD98A, 0x5AA8FF),
        Weather.CLOUDY to listOf(0xA9B4F0, 0xC9A8F0, 0x9CC6E8),
        Weather.HAZY to listOf(0xFFB38A, 0xF59AB5, 0xFFD28A),
        Weather.SNOWY to listOf(0x8FD3FF, 0x8AA6FF, 0xC9B5FF),
        Weather.RAINY to listOf(0x2FA8E0, 0x34C2B4, 0x6F86F0),
        Weather.STORMY to listOf(0x00C0E8, 0x7A6CF7, 0xD24FE6),
    )

    val bandColors: Map<Weather, List<Rgb>> = bandRaw.mapValues { (_, c) -> c.map(::rgb) }

    fun palette(weather: Weather): SkyPalette = palettes.getValue(weather)

    // --- OKLab ------------------------------------------------------------

    private fun linearize(c: Float): Float =
        if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)

    private fun gamma(c: Float): Float {
        val v = if (c <= 0.0031308f) c * 12.92f else 1.055f * c.toDouble().pow(1.0 / 2.4).toFloat() - 0.055f
        return v.coerceIn(0f, 1f)
    }

    private fun toLab(c: Rgb): FloatArray {
        val lr = linearize(c.r)
        val lg = linearize(c.g)
        val lb = linearize(c.b)
        val l = cbrt((0.4122214708f * lr + 0.5363325363f * lg + 0.0514459929f * lb).toDouble()).toFloat()
        val m = cbrt((0.2119034982f * lr + 0.6806995451f * lg + 0.1073969566f * lb).toDouble()).toFloat()
        val s = cbrt((0.0883024619f * lr + 0.2817188376f * lg + 0.6299787005f * lb).toDouble()).toFloat()
        return floatArrayOf(
            0.2104542553f * l + 0.793617785f * m - 0.0040720468f * s,
            1.9779984951f * l - 2.428592205f * m + 0.4505937099f * s,
            0.0259040371f * l + 0.7827717662f * m - 0.808675766f * s,
        )
    }

    private fun fromLab(lab: FloatArray): Rgb {
        val l = (lab[0] + 0.3963377774f * lab[1] + 0.2158037573f * lab[2]).toDouble().pow(3.0).toFloat()
        val m = (lab[0] - 0.1055613458f * lab[1] - 0.0638541728f * lab[2]).toDouble().pow(3.0).toFloat()
        val s = (lab[0] - 0.0894841775f * lab[1] - 1.291485548f * lab[2]).toDouble().pow(3.0).toFloat()
        return Rgb(
            gamma(4.0767416621f * l - 3.3077115913f * m + 0.2309699292f * s),
            gamma(-1.2684380046f * l + 2.6097574011f * m - 0.3413193965f * s),
            gamma(-0.0041960863f * l - 0.7034186147f * m + 1.707614701f * s),
        )
    }

    fun blend(a: Rgb, b: Rgb, t: Float): Rgb {
        val x = toLab(a)
        val y = toLab(b)
        return fromLab(
            floatArrayOf(
                x[0] + (y[0] - x[0]) * t,
                x[1] + (y[1] - x[1]) * t,
                x[2] + (y[2] - x[2]) * t,
            ),
        )
    }

    // --- The live sky's 4 x 3 mesh ----------------------------------------

    private fun profile(p: SkyPalette): Array<Array<Rgb>> {
        fun col(l: Rgb, ld: Rgb, r: Rgb, rd: Rgb): Array<Rgb> = arrayOf(
            l,
            blend(l, ld, 0.55f),
            ld,
        )
        return arrayOf(
            col(p.left, p.leftDeep, p.right, p.rightDeep),
            arrayOf(
                blend(p.left, p.right, 0.33f),
                p.glow,
                blend(blend(p.leftDeep, p.rightDeep, 0.33f), p.glow, 0.3f),
            ),
            arrayOf(
                blend(p.left, p.right, 0.66f),
                p.glow,
                blend(blend(p.leftDeep, p.rightDeep, 0.66f), p.glow, 0.3f),
            ),
            col(p.right, p.rightDeep, p.right, p.rightDeep),
        )
    }

    /** Twelve colours, row by row (top, middle, bottom), each row four columns. */
    fun meshColors(leading: Weather, trailing: Weather = leading): List<Rgb> {
        val a = profile(palette(leading))
        var cols: Array<Array<Rgb>> = a
        if (trailing != leading) {
            val b = profile(palette(trailing))
            val weights = floatArrayOf(0f, 0.3f, 0.7f, 1f)
            cols = Array(4) { i -> Array(3) { r -> blend(a[i][r], b[i][r], weights[i]) } }
        }
        val out = ArrayList<Rgb>(12)
        for (r in 0..2) for (c in 0..3) out.add(cols[c][r])
        return out
    }

    // --- Daylight tone -----------------------------------------------------

    private val toneKeys = arrayOf(
        floatArrayOf(0f, 0.78f, -0.07f, 4f),
        floatArrayOf(5f, 0.84f, -0.03f, 6f),
        floatArrayOf(8f, 0.96f, 0.01f, 2f),
        floatArrayOf(12f, 1.06f, 0f, 0f),
        floatArrayOf(16f, 1.04f, 0f, -2f),
        floatArrayOf(19f, 1.0f, -0.02f, -7f),
        floatArrayOf(22f, 0.82f, -0.06f, 0f),
        floatArrayOf(24f, 0.78f, -0.07f, 4f),
    )

    /** Returns saturation, brightness, and hue shift for a local hour. */
    fun toneAt(hour: Float): FloatArray {
        val h = ((hour % 24f) + 24f) % 24f
        var index = 1
        for (i in toneKeys.indices) {
            if (toneKeys[i][0] >= h) {
                index = maxOf(1, i)
                break
            }
        }
        val lo = toneKeys[index - 1]
        val hi = toneKeys[index]
        val t = (h - lo[0]) / (hi[0] - lo[0])
        return floatArrayOf(
            lo[1] + (hi[1] - lo[1]) * t,
            lo[2] + (hi[2] - lo[2]) * t,
            lo[3] + (hi[3] - lo[3]) * t,
        )
    }

    fun toned(color: Rgb, tone: FloatArray): Rgb {
        val luma = 0.2126f * color.r + 0.7152f * color.g + 0.0722f * color.b
        val rr = luma + (color.r - luma) * tone[0] + tone[1]
        val gg = luma + (color.g - luma) * tone[0] + tone[1]
        val bb = luma + (color.b - luma) * tone[0] + tone[1]
        val a = tone[2] * Math.PI.toFloat() / 180f
        val c = cos(a)
        val s = sin(a)
        return Rgb(
            ((0.213f + c * 0.787f - s * 0.213f) * rr + (0.715f - c * 0.715f - s * 0.715f) * gg + (0.072f - c * 0.072f + s * 0.928f) * bb).coerceIn(0f, 1f),
            ((0.213f - c * 0.213f + s * 0.143f) * rr + (0.715f + c * 0.285f + s * 0.14f) * gg + (0.072f - c * 0.072f - s * 0.283f) * bb).coerceIn(0f, 1f),
            ((0.213f - c * 0.213f - s * 0.787f) * rr + (0.715f - c * 0.715f + s * 0.715f) * gg + (0.072f + c * 0.928f + s * 0.072f) * bb).coerceIn(0f, 1f),
        )
    }

    fun tonedPalette(weather: Weather, hour: Float): SkyPalette {
        val tone = toneAt(hour)
        val p = palette(weather)
        return p.copy(
            from = toned(p.from, tone), to = toned(p.to, tone),
            left = toned(p.left, tone), leftDeep = toned(p.leftDeep, tone),
            right = toned(p.right, tone), rightDeep = toned(p.rightDeep, tone),
            glow = toned(p.glow, tone),
        )
    }

    // --- Calendar swatches (Day.swatch) -----------------------------------

    private fun stops(from: Rgb, to: Rgb, start: Float, end: Float): List<Pair<Rgb, Float>> =
        (0..6).map { i ->
            val t = i / 6f
            val e = t * t * (3f - 2f * t)
            blend(from, to, e) to (start + (end - start) * t)
        }

    /** A 155 degree gradient used for a day's small sky and tile. */
    fun swatch(morning: Weather, evening: Weather? = null): GradientSpec {
        val m = palette(morning)
        if (evening != null && evening != morning) {
            val e = palette(evening)
            val from = blend(m.from, m.to, 0.35f)
            val to = blend(e.to, e.from, 0.2f)
            val tail = stops(from, to, 0.2f, 1f)
            return GradientSpec(
                colors = listOf(m.from) + tail.map { it.first },
                positions = listOf(0f) + tail.map { it.second },
            )
        }
        val list = stops(m.from, m.to, 0f, 1f)
        return GradientSpec(list.map { it.first }, list.map { it.second })
    }

    /** Linear-gradient line endpoints for an arbitrary CSS-style angle. */
    fun gradientLine(width: Float, height: Float, degrees: Float): Pair<Pair<Float, Float>, Pair<Float, Float>> {
        val a = degrees * Math.PI.toFloat() / 180f
        val dx = sin(a)
        val dy = -cos(a)
        val length = abs(width * dx) + abs(height * dy)
        val cx = width / 2f
        val cy = height / 2f
        val hx = dx * length / 2f
        val hy = dy * length / 2f
        return (cx - hx to cy - hy) to (cx + hx to cy + hy)
    }

    /** Visible for tests: the CSS length formula, isolated from float rounding. */
    fun gradientLength(width: Float, height: Float, degrees: Float): Float {
        val a = degrees * Math.PI.toFloat() / 180f
        return abs(width * sin(a)) + abs(height * cos(a))
    }

    // A small numeric helper kept here so the port stays self-contained.
    private fun sqrtSafe(value: Float): Float = sqrt(value.coerceAtLeast(0f))
}
