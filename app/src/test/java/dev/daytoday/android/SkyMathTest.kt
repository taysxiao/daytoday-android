package dev.daytoday.android

import dev.daytoday.android.engine.Rgb
import dev.daytoday.android.engine.SkyMath
import dev.daytoday.android.model.Weather
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.roundToInt

class SkyMathTest {
    private fun assertHex(expected: Int, actual: Rgb, tolerance: Int = 1) {
        val er = (expected shr 16) and 0xFF
        val eg = (expected shr 8) and 0xFF
        val eb = expected and 0xFF
        val ar = (actual.r * 255f).roundToInt()
        val ag = (actual.g * 255f).roundToInt()
        val ab = (actual.b * 255f).roundToInt()
        assertTrue("red $ar vs $er", abs(ar - er) <= tolerance)
        assertTrue("green $ag vs $eg", abs(ag - eg) <= tolerance)
        assertTrue("blue $ab vs $eb", abs(ab - eb) <= tolerance)
    }

    @Test fun publishedPalettesAreExact() {
        val sunny = SkyMath.palette(Weather.SUNNY)
        assertHex(0xFFD766, sunny.from)
        assertHex(0xFFAE7A, sunny.to)
        assertHex(0xFF9E6E, sunny.leftDeep)
        assertHex(0xFFC94D, sunny.rightDeep)
        assertHex(0xFFE596, sunny.glow)
        assertTrue(!sunny.isDark)

        val stormy = SkyMath.palette(Weather.STORMY)
        assertHex(0x3B3A8F, stormy.from)
        assertHex(0x7A4BE0, stormy.to)
        assertHex(0x6A45D0, stormy.rightDeep)
        assertTrue(stormy.isDark)

        assertHex(0x2F7A82, SkyMath.palette(Weather.RAINY).from)
        assertTrue(SkyMath.palette(Weather.RAINY).isDark)
    }

    @Test fun everyWeatherHasAPaletteAndBand() {
        for (weather in Weather.entries) {
            val p = SkyMath.palette(weather)
            assertEquals(7, listOf(p.from, p.to, p.left, p.leftDeep, p.right, p.rightDeep, p.glow).size)
            assertEquals(3, SkyMath.bandColors.getValue(weather).size)
            assertEquals(weather == Weather.RAINY || weather == Weather.STORMY, p.isDark)
        }
    }

    @Test fun oklabBlendKeepsEndpointsAndMovesThroughColourSpace() {
        val a = SkyMath.palette(Weather.SUNNY).from
        val b = SkyMath.palette(Weather.STORMY).to
        assertHex(0xFFD766, SkyMath.blend(a, b, 0f), tolerance = 2)
        assertHex(0x7A4BE0, SkyMath.blend(a, b, 1f), tolerance = 2)
        val mid = SkyMath.blend(a, b, 0.5f)
        assertNotEquals(a.toArgb(), mid.toArgb())
        assertNotEquals(b.toArgb(), mid.toArgb())
        for (c in listOf(mid.r, mid.g, mid.b)) assertTrue(c in 0f..1f)
    }

    @Test fun theMeshAlwaysHasTwelveColumnsRowMajor() {
        val single = SkyMath.meshColors(Weather.CLEAR)
        assertEquals(12, single.size)
        val mixed = SkyMath.meshColors(Weather.SUNNY, Weather.STORMY)
        assertEquals(12, mixed.size)
        assertNotEquals(single[3].toArgb(), mixed[3].toArgb())
    }

    @Test fun daylightToneKeysAndWrap() {
        val midnight = SkyMath.toneAt(0f)
        assertEquals(0.78f, midnight[0], 0.001f)
        assertEquals(-0.07f, midnight[1], 0.001f)
        assertEquals(4f, midnight[2], 0.001f)
        val noon = SkyMath.toneAt(12f)
        assertEquals(1.06f, noon[0], 0.001f)
        assertEquals(0f, noon[1], 0.001f)
        assertEquals(0f, noon[2], 0.001f)
        val wrapped = SkyMath.toneAt(24f)
        assertEquals(midnight[0], wrapped[0], 0.001f)
        assertEquals(midnight[2], wrapped[2], 0.001f)
        val evening = SkyMath.toneAt(20.5f)
        assertTrue(evening[0] in 0.82f..1.0f)
    }

    @Test fun swatchesHaveMonotoneStopsAndEightColoursWithAnEnding() {
        val single = SkyMath.swatch(Weather.SUNNY)
        assertEquals(7, single.colors.size)
        assertEquals(7, single.positions.size)
        assertEquals(0f, single.positions.first(), 0.0001f)
        assertEquals(1f, single.positions.last(), 0.0001f)
        assertEquals(single.positions, single.positions.sorted())

        val withEnding = SkyMath.swatch(Weather.SUNNY, Weather.STORMY)
        assertEquals(8, withEnding.colors.size)
        assertEquals(8, withEnding.positions.size)
        assertEquals(0.2f, withEnding.positions[1], 0.0001f)
        assertEquals(1f, withEnding.positions.last(), 0.0001f)
        assertEquals(single.colors, SkyMath.swatch(Weather.SUNNY, Weather.SUNNY).colors)
    }

    @Test fun gradientLineFollowsCssLength() {
        val length = SkyMath.gradientLength(100f, 100f, 155f)
        assertEquals(132.9f, length, 0.1f)
        val (start, end) = SkyMath.gradientLine(100f, 100f, 155f)
        assertEquals(50f, (start.first + end.first) / 2f, 0.001f)
        assertEquals(50f, (start.second + end.second) / 2f, 0.001f)
        assertTrue(end.second > start.second) // 155 degrees points downward
        assertTrue(end.first > start.first) // and to the right (90° = right, 180° = down)
    }
}
