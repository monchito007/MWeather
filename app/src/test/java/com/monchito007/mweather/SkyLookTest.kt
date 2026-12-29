package com.monchito007.mweather

import com.monchito007.mweather.ui.weather.sky.FramePace
import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyPhase
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.SkyUniforms
import com.monchito007.mweather.ui.weather.sky.blend
import com.monchito007.mweather.ui.weather.sky.skyLook
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class SkyLookTest {

    private fun look(kind: SkyKind, phase: SkyPhase = SkyPhase.DAY, intensity: Int = 2) =
        skyLook(SkyScene(kind, phase, intensity), darkTheme = false)

    @Test
    fun everyUniformExistsInTheShaderAndGetsItsNumbers() {
        val declared = File("src/main/res/raw/sky_fragment.glsl").readLines()
            .mapNotNull { Regex("""^uniform vec([34]) ([^;]+);""").find(it) }
            .flatMap { match -> match.groupValues[2].split(",").map { it.trim() to match.groupValues[1].toInt() } }
        assertEquals(declared, SkyUniforms)
        assertEquals(SkyUniforms.sumOf { it.second }, look(SkyKind.CLEAR).toUniforms().size)
    }

    @Test
    fun eachWeatherHasItsOwnThingsInTheSky() {
        assertEquals(listOf(SkyKind.SNOW), SkyKind.entries.filter { look(it).snow > 0f })
        assertEquals(listOf(SkyKind.HAIL), SkyKind.entries.filter { look(it).hail > 0f })
        assertEquals(listOf(SkyKind.STORM), SkyKind.entries.filter { look(it).storm > 0f })
        assertEquals(listOf(SkyKind.FOG), SkyKind.entries.filter { look(it).fog > 0f })
        val withDrops = listOf(SkyKind.DRIZZLE, SkyKind.RAIN, SkyKind.FREEZING_RAIN, SkyKind.STORM)
        assertEquals(withDrops, SkyKind.entries.filter { look(it).glassDrops > 0f })
    }

    @Test
    fun sunByDayAndMoonByNight() {
        for (kind in SkyKind.entries) {
            assertEquals(0f, look(kind, SkyPhase.DAY).moon, 0f)
            assertEquals(0f, look(kind, SkyPhase.DAY).stars, 0f)
            assertEquals(0f, look(kind, SkyPhase.NIGHT).sun, 0f)
        }
        assertEquals(1f, look(SkyKind.CLEAR, SkyPhase.TWILIGHT).sun, 0f)
        assertEquals(1f, look(SkyKind.CLEAR, SkyPhase.NIGHT).moon, 0f)
    }

    @Test
    fun heavierRainShowsMoreRain() {
        val rain = listOf(1, 2, 3).map { look(SkyKind.RAIN, intensity = it).rain }
        assertEquals(rain.sorted(), rain)
        assertTrue(look(SkyKind.DRIZZLE).rain < rain.first())
    }

    @Test
    fun skiesChangeSoftly() {
        val from = floatArrayOf(0f, 1f)
        val to = floatArrayOf(1f, 0f)
        assertArrayEquals(to, blend(null, to, 0.1f), 0f)
        assertArrayEquals(to, blend(from, to, null), 0f)
        assertArrayEquals(from, blend(from, to, 0f), 0f)
        val half = blend(from, to, 0.1f)
        assertTrue(half[0] in 0.1f..0.9f && half[1] in 0.1f..0.9f)
        assertArrayEquals(to, blend(from, to, 5f), 0.001f)
    }

    @Test
    fun onlySlowPhonesLowerTheDetail() {
        fun slow(frameMillis: Long, isFast: Boolean): Boolean {
            val pace = FramePace()
            return (1L..200L).any { pace.isTooSlow(it * frameMillis * 1_000_000, isFast) }
        }
        assertFalse(slow(17, isFast = true))
        assertTrue(slow(40, isFast = true))
        assertFalse(slow(34, isFast = false))
        assertTrue(slow(70, isFast = false))
        // A stop is not slowness
        val pace = FramePace()
        assertFalse((1L..200L).any { pace.isTooSlow((it * 17 + if (it > 50) 60_000 else 0) * 1_000_000, isFast = true) })
    }
}
