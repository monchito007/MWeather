package com.monchito007.mweather

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.widget.WeatherWidget
import com.monchito007.mweather.ui.widget.WidgetLayout
import com.monchito007.mweather.ui.widget.daysThatFit
import com.monchito007.mweather.ui.widget.hoursThatFit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WeatherWidgetTest {

    @Test
    fun eachSizeHasItsLayout() {
        fun layout(width: Int, height: Int) = WidgetLayout.forSize(DpSize(width.dp, height.dp))
        assertEquals(WidgetLayout.TINY, layout(150, 70))
        assertEquals(WidgetLayout.SQUARE, layout(160, 180))
        assertEquals(WidgetLayout.LINE, layout(340, 80))
        assertEquals(WidgetLayout.HOURS, layout(340, 170))
        assertEquals(WidgetLayout.FULL, layout(340, 380))
    }

    @Test
    fun onlyTheHoursAndDaysThatFitAreShown() {
        assertEquals(6, hoursThatFit(340.dp))
        assertEquals(4, hoursThatFit(230.dp))
        assertEquals(2, daysThatFit(300.dp))
        assertEquals(6, daysThatFit(800.dp))
    }

    @Test
    fun forecastIsRefreshedOnlyWhenOlderThanHalfAnHour() {
        val now = 10_000_000_000L
        val minute = 60_000L

        assertFalse(WeatherWidget.needsRefresh(weather(fetchedAt = now - 29 * minute), now))
        assertTrue(WeatherWidget.needsRefresh(weather(fetchedAt = now - 30 * minute), now))
        assertTrue(WeatherWidget.needsRefresh(weather(fetchedAt = null), now)) // unknown age
    }

    private fun weather(fetchedAt: Long?) = Weather(
        locationName = "Madrid",
        latitude = 40.4,
        longitude = -3.7,
        timezone = "Europe/Madrid",
        current = CurrentWeather(
            temperature = 12.0,
            apparentTemperature = null,
            humidity = null,
            windSpeed = null,
            windDirection = null,
            weatherCode = 0,
            weatherDescription = "Clear sky",
            isDay = true,
            precipitation = null,
            pressure = null,
            cloudCover = null
        ),
        hourly = emptyList(),
        daily = emptyList(),
        fetchedAtMillis = fetchedAt
    )
}
