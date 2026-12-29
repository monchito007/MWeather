package com.monchito007.mweather

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyPhase
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.chartColors
import com.monchito007.mweather.ui.weather.sky.skyPalette
import com.monchito007.mweather.ui.weather.sky.skyScene
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SkySceneTest {

    private fun weather(code: Int, isDay: Boolean = true): Weather {
        val sample = FakeWeatherRepository().weatherAt(40.4, -3.7, "Madrid")
        return sample.copy(
            current = sample.current.copy(weatherCode = code, isDay = isDay),
            daily = listOf(sample.daily.first().copy(sunrise = "2026-12-17T08:33", sunset = "2026-12-17T17:50"))
        )
    }

    private fun scene(code: Int, time: String = "12:00", isDay: Boolean = true): SkyScene =
        weather(code, isDay).skyScene("2026-12-17T$time")

    @Test
    fun everyWeatherCodeOfTheApiHasItsSky() {
        val expected = mapOf(
            0 to SkyKind.CLEAR, 1 to SkyKind.CLEAR, 2 to SkyKind.PARTLY_CLOUDY, 3 to SkyKind.CLOUDY,
            45 to SkyKind.FOG, 48 to SkyKind.FOG, 53 to SkyKind.DRIZZLE, 56 to SkyKind.FREEZING_RAIN,
            63 to SkyKind.RAIN, 67 to SkyKind.FREEZING_RAIN, 75 to SkyKind.SNOW, 81 to SkyKind.RAIN,
            86 to SkyKind.SNOW, 95 to SkyKind.STORM, 99 to SkyKind.HAIL, 1234 to SkyKind.CLOUDY
        )
        expected.forEach { (code, kind) -> assertEquals("code $code", kind, scene(code).kind) }
    }

    @Test
    fun heavierRainHasMoreIntensity() {
        assertEquals(listOf(1, 2, 3), listOf(61, 63, 65).map { scene(it).intensity })
    }

    @Test
    fun clearSkyTurnsToTwilightAroundSunriseAndSunset() {
        assertEquals(SkyPhase.DAY, scene(0, "17:09").phase)
        assertEquals(SkyPhase.TWILIGHT, scene(0, "17:10").phase)
        assertEquals(SkyPhase.TWILIGHT, scene(2, "18:30", isDay = false).phase)
        assertEquals(SkyPhase.NIGHT, scene(0, "18:31", isDay = false).phase)
        assertEquals(SkyPhase.TWILIGHT, scene(1, "08:00", isDay = false).phase)
    }

    @Test
    fun coveredSkyHasNoTwilight() {
        assertEquals(SkyPhase.DAY, scene(63, "17:40").phase)
        assertEquals(SkyPhase.NIGHT, scene(3, "18:00", isDay = false).phase)
    }

    /**
     * WCAG AA asks for 4.5:1. The only text outside the cards is at the top, on the darker part of
     * the sky; cards can also be over the brightest clouds. The shader adds a shade behind the text.
     */
    @Test
    fun textIsReadableOnEverySky() {
        val problems = mutableListOf<String>()
        for (kind in SkyKind.entries) for (phase in SkyPhase.entries) for (dark in listOf(false, true)) {
            val palette = skyPalette(SkyScene(kind, phase), dark)
            for (sky in listOf(palette.top, palette.bottom, palette.cloudLit, palette.cloudShade)) {
                val card = palette.card.compositeOver(sky)
                mapOf(
                    "text on card" to contrast(palette.content, card),
                    "accent on card" to contrast(palette.accent, card)
                ).forEach { (what, ratio) ->
                    if (ratio < 4.5f) problems += "$kind $phase dark=$dark $what: $ratio"
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    /** WCAG asks for 3:1 for lines and bars. */
    @Test
    fun chartIsVisibleOnEverySky() {
        val problems = mutableListOf<String>()
        for (kind in SkyKind.entries) for (phase in SkyPhase.entries) for (dark in listOf(false, true)) {
            val palette = skyPalette(SkyScene(kind, phase), dark)
            val colors = chartColors(palette.content)
            for (sky in listOf(palette.top, palette.bottom)) {
                val card = palette.card.compositeOver(sky)
                mapOf("temperature" to colors.temperature, "rain" to colors.rain, "wind" to colors.wind).forEach { (what, color) ->
                    val ratio = contrast(color, card)
                    if (ratio < 3f) problems += "$kind $phase dark=$dark $what: $ratio"
                }
            }
        }
        assertTrue(problems.joinToString("\n"), problems.isEmpty())
    }

    private fun contrast(a: Color, b: Color): Float {
        val (dark, light) = listOf(a.luminance(), b.luminance()).sorted()
        return (light + 0.05f) / (dark + 0.05f)
    }
}
