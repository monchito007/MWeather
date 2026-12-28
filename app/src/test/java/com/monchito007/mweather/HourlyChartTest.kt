package com.monchito007.mweather

import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.ui.weather.components.curveControls
import com.monchito007.mweather.ui.weather.components.rainHeights
import com.monchito007.mweather.ui.weather.components.temperatureHeights
import com.monchito007.mweather.ui.weather.components.windHeights
import org.junit.Assert.assertEquals
import org.junit.Test

class HourlyChartTest {

    private fun hour(temperature: Double? = null, rain: Double? = null, wind: Double? = null) = HourlyForecast(
        time = "2026-12-28T16:00",
        temperature = temperature,
        weatherCode = 0,
        weatherDescription = "",
        precipitationProbability = null,
        precipitation = rain,
        humidity = null,
        windSpeed = wind,
        isDay = true
    )

    @Test
    fun temperatureUsesTheWholeHeightAndKeepsGaps() {
        val heights = temperatureHeights(listOf(hour(-5.0), hour(null), hour(0.0), hour(5.0)))
        assertEquals(listOf(0f, null, 0.5f, 1f), heights)
    }

    @Test
    fun nearlyFlatTemperatureStaysNearTheMiddle() {
        val heights = temperatureHeights(listOf(hour(10.0), hour(10.6)))
        assertEquals(0.45f, heights[0]!!, 0.001f)
        assertEquals(0.55f, heights[1]!!, 0.001f)
    }

    @Test
    fun noTemperatureAtAllGivesNoCurve() {
        assertEquals(listOf(null, null), temperatureHeights(listOf(hour(), hour())))
    }

    @Test
    fun rainAndWindStartAtZeroAndLightOnesStayLow() {
        assertEquals(listOf(0f, 0.25f), rainHeights(listOf(hour(rain = 0.0), hour(rain = 0.5))))
        assertEquals(listOf(0.5f, 1f), rainHeights(listOf(hour(rain = 4.0), hour(rain = 8.0))))
        assertEquals(listOf(0.25f, null), windHeights(listOf(hour(wind = 5.0), hour())))
    }

    @Test
    fun curveNeverGoesBeyondItsTwoValues() {
        // A peak at 1: without the limit the curve would rise above it
        assertEquals(1f, curveControls(before = 0f, from = 1f, to = 1f, after = 0f).first, 0f)
        val (first, second) = curveControls(before = 1f, from = 0.2f, to = 0.4f, after = 0f)
        assertEquals(0.2f, first, 0.001f)
        assertEquals(0.4f, second, 0.001f)
    }
}
