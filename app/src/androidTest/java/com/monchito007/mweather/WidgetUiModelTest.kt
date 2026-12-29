package com.monchito007.mweather

import android.content.Context
import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.DailyForecast
import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyPhase
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.skyPicture
import com.monchito007.mweather.ui.widget.toWidgetUiModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale

@RunWith(AndroidJUnit4::class)
class WidgetUiModelTest {

    /** 2026-11-23, 16:30 in Madrid. */
    private val now = 1_795_447_800_000L

    private fun context(languageTag: String): Context {
        val base = InstrumentationRegistry.getInstrumentation().targetContext
        val configuration = Configuration(base.resources.configuration).apply {
            setLocale(Locale.forLanguageTag(languageTag))
        }
        return base.createConfigurationContext(configuration)
    }

    @Test
    fun spanishModelHasLocalizedTextsAndNextDays() {
        val model = weather().toWidgetUiModel(context("es"), TemperatureUnit.CELSIUS, now, phoneTimezone = "Europe/Madrid")

        assertEquals("Madrid", model.locationName)
        assertEquals("12°", model.temperature)
        assertEquals(SkyKind.CLEAR, model.scene.kind)
        assertEquals("Cielo despejado", model.description)
        assertEquals("18° / 7°", model.highLow)
        assertEquals("Act. 16:25", model.updated)
        // Today (the 23rd) is left out: the remaining 6 days, from Tuesday
        assertEquals(listOf("Mar", "Mié", "Jue", "Vie", "Sáb", "Dom"), model.days.map { it.label })
        assertEquals("19°", model.days.first().maxTemp)
        assertEquals("8°", model.days.first().minTemp)
        assertEquals(63, model.days.first().icon.weatherCode)
        // From 8° (Tuesday's low) to 24° (Sunday's high)
        assertEquals(0f, model.days.first().from!!, 0.001f)
        assertEquals(1f, model.days.last().to!!, 0.001f)
    }

    @Test
    fun hoursStartAtTheOneInProgress() {
        val model = weather().toWidgetUiModel(context("es"), TemperatureUnit.CELSIUS, now)

        // The forecast starts at 14:00, but it is already 16:30
        assertEquals(listOf("Ahora", "17:00", "18:00", "19:00", "20:00", "21:00"), model.hours.map { it.label })
        assertEquals("10°", model.hours.first().temperature)
        assertEquals("Lluvia 0 %", model.rainChance)
    }

    @Test
    fun oldDataSaysHowOldItIs() {
        val model = weather().toWidgetUiModel(context("es"), TemperatureUnit.CELSIUS, now + 24 * 3_600_000L)

        assertEquals("Actualizado hace 1 d", model.updated)
    }

    @Test
    fun theSkyIsDrawnWithoutAScreen() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        for (kind in SkyKind.entries) {
            val sky = skyPicture(context, SkyScene(kind, SkyPhase.DAY), 340f, 160f, 2f, 134f, 42f)
            assertEquals(680 to 320, sky?.let { it.width to it.height })
            // Not a plain colour
            assertNotEquals(sky!!.getPixel(5, 5), sky.getPixel(410, 84))
        }
    }

    @Test
    fun englishFahrenheitAndUnknownPlace() {
        val model = weather(name = "").toWidgetUiModel(context("en"), TemperatureUnit.FAHRENHEIT, now, phoneTimezone = "UTC")

        assertEquals("Current Location", model.locationName)
        assertEquals("54°", model.temperature) // 12 °C
        assertEquals("Upd. 15:25", model.updated)
    }

    private fun weather(name: String = "Madrid") = Weather(
        locationName = name,
        latitude = 40.4,
        longitude = -3.7,
        timezone = "Europe/Madrid",
        current = CurrentWeather(
            temperature = 12.0,
            apparentTemperature = 11.0,
            humidity = 60,
            windSpeed = 8.0,
            windDirection = 250,
            weatherCode = 0,
            weatherDescription = "Clear sky",
            isDay = true,
            precipitation = 0.0,
            pressure = 1019.0,
            cloudCover = 0
        ),
        hourly = List(8) { i ->
            HourlyForecast(
                time = "2026-11-23T${14 + i}:00",
                temperature = 12.0 - i,
                weatherCode = 1,
                weatherDescription = "Mainly clear",
                precipitationProbability = 0,
                precipitation = 0.0,
                humidity = 60,
                windSpeed = 8.0,
                isDay = true
            )
        },
        daily = List(7) { i ->
            DailyForecast(
                date = "2026-11-${23 + i}", // Monday 23rd to Sunday 29th
                weatherCode = if (i == 0) 0 else 63,
                weatherDescription = if (i == 0) "Clear sky" else "Moderate rain",
                maxTemp = 18.0 + i,
                minTemp = 7.0 + i,
                precipitationSum = 0.0,
                precipitationProbabilityMax = 0,
                windSpeedMax = 10.0,
                uvIndexMax = 2.0,
                sunrise = null,
                sunset = null
            )
        },
        fetchedAtMillis = now - 5 * 60_000L
    )
}
