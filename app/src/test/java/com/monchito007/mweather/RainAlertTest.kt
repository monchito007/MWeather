package com.monchito007.mweather

import com.monchito007.mweather.alerts.RainAlertChecker
import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.domain.model.RainAlert
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.domain.model.upcomingRain
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RainAlertTest {

    private val repository = FakeWeatherRepository()
    private val preferences = FakeUserPreferencesRepository()
    private var now = 1_000_000_000L
    private val checker = RainAlertChecker(repository, preferences, clock = { now })
    private val alerts = mutableListOf<RainAlert>()

    private suspend fun check() = checker.check { alert, _ -> alerts += alert }

    private fun hour(hour: Int, probability: Int? = 0, mm: Double? = 0.0, snow: Double? = 0.0) = HourlyForecast(
        time = "2026-12-17T$hour:00",
        temperature = 10.0,
        weatherCode = 0,
        weatherDescription = "",
        precipitationProbability = probability,
        precipitation = mm,
        humidity = 60,
        windSpeed = 10.0,
        isDay = true,
        snowfall = snow
    )

    private fun weather(vararg hours: HourlyForecast, rainingNow: Double? = 0.0): Weather =
        repository.weatherAt(40.4, -3.7, "Madrid").let {
            it.copy(hourly = hours.toList(), current = it.current.copy(precipitation = rainingNow))
        }

    private val rainAt12 = arrayOf(hour(10), hour(11), hour(12, 70, 1.2), hour(13, 90, 3.0))

    private fun rainIsComing() {
        repository.cachedWeather = weather()
        repository.transform = { it.copy(hourly = rainAt12.toList()) }
    }

    // ---------- when is rain coming ----------

    @Test
    fun firstRainyHourIsAnnounced() {
        assertEquals(RainAlert("Madrid", "2026-12-17T12:00", 70, 1.2), weather(*rainAt12).upcomingRain())
    }

    @Test
    fun nothingWhenItIsAlreadyRaining() {
        assertNull(weather(*rainAt12, rainingNow = 0.4).upcomingRain())
    }

    @Test
    fun currentHourAndHoursTooFarAwayAreIgnored() {
        val hours = arrayOf(hour(10, 90, 2.0), hour(11), hour(12), hour(13), hour(14, 90, 2.0))
        assertNull(weather(*hours).upcomingRain())
    }

    @Test
    fun unlikelyTinyMissingOrSnowyPrecipitationIsIgnored() {
        assertNull(weather(hour(10), hour(11, 49, 2.0)).upcomingRain())
        assertNull(weather(hour(10), hour(11, 90, 0.1)).upcomingRain())
        assertNull(weather(hour(10), hour(11, null, null)).upcomingRain())
        assertNull(weather(hour(10), hour(11, 90, 2.0, snow = 1.5)).upcomingRain())
        assertNull(weather().upcomingRain())
    }

    // ---------- when to notify ----------

    @Test
    fun disabledAlertsDownloadNothing() = runTest {
        rainIsComing()

        assertTrue(check())

        assertEquals(0, repository.weatherRequests)
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun sameCityIsAnnouncedOnceUntilSixHoursLater() = runTest {
        preferences.saveRainAlertsEnabled(true)
        rainIsComing()

        check()
        now += 60 * 60 * 1000L
        check()
        assertEquals(1, alerts.size)

        now += 5 * 60 * 60 * 1000L
        check()
        assertEquals(2, alerts.size)
    }

    @Test
    fun anotherCityIsAnnouncedRightAway() = runTest {
        preferences.saveRainAlertsEnabled(true)
        rainIsComing()
        check()

        repository.cachedWeather = repository.weatherAt(43.3, -8.4, "A Coruña")
        check()

        assertEquals(listOf("Madrid", "A Coruña"), alerts.map { it.locationName })
    }

    @Test
    fun failedDownloadIsReportedSoItCanBeRetried() = runTest {
        preferences.saveRainAlertsEnabled(true)
        rainIsComing()
        repository.shouldReturnError = true

        assertFalse(check())
        assertTrue(alerts.isEmpty())
    }

    @Test
    fun withoutAnyKnownCityNothingHappens() = runTest {
        preferences.saveRainAlertsEnabled(true)

        assertTrue(check())
        assertEquals(0, repository.weatherRequests)
    }
}
