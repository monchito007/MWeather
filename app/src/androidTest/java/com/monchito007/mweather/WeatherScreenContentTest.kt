package com.monchito007.mweather

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.DailyForecast
import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.domain.model.LocationSearchResult
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.theme.MWeatherTheme
import com.monchito007.mweather.ui.weather.WEATHER_DETAILS_TAG
import com.monchito007.mweather.ui.weather.AppLanguage
import com.monchito007.mweather.ui.weather.ProvideAppLanguage
import com.monchito007.mweather.ui.weather.ThemeMode
import com.monchito007.mweather.ui.weather.WeatherScreenContent
import com.monchito007.mweather.ui.weather.WeatherUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * UI tests for the stateless screen content: each test renders a fixed [WeatherUiState]
 * and checks what the user sees and which callbacks fire. No network or GPS involved.
 */
@RunWith(AndroidJUnit4::class)
class WeatherScreenContentTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val calls = mutableListOf<String>()
    private var selectedLocation: LocationSearchResult? = null
    private var selectedTheme: ThemeMode? = null
    private var typedQuery: String? = null

    private var shownState by mutableStateOf(WeatherUiState())

    private fun setContent(initialState: WeatherUiState) {
        shownState = initialState
        composeRule.setContent {
            val state = shownState
            MWeatherTheme {
                ProvideAppLanguage(state.language) {
                    WeatherScreenContent(
                        uiState = state,
                        onSearchQueryChanged = { typedQuery = it },
                        onSearchActiveChanged = { calls += "searchActive:$it" },
                        onSelectLocation = { selectedLocation = it },
                        onToggleUnit = { calls += "toggleUnit" },
                        onSelectLanguage = { calls += "language:$it" },
                        onSelectThemeMode = { selectedTheme = it },
                        onToggleHappyMode = { calls += "happyMode" },
                        onRequestDeviceLocation = { calls += "deviceLocation" },
                        onRefresh = { calls += "refresh" },
                        onClearError = { calls += "clearError" },
                        onToggleRainAlerts = { calls += "rainAlerts" }
                    )
                }
            }
        }
    }

    @Test
    fun rainAlertsMenuItem_firesCallback() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNodeWithContentDescription("Ajustes").performClick()
        composeRule.onNodeWithText("Avisos de lluvia", substring = true).performScrollTo().performClick()

        assertTrue("rainAlerts" in calls)
    }

    // ---------- states ----------

    @Test
    fun loadingState_showsLoadingMessage() {
        setContent(WeatherUiState(isLoading = true))

        composeRule.onNodeWithText("Cargando clima…").assertExists()
    }

    @Test
    fun weatherLoaded_showsCurrentConditionsAndForecastSections() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNodeWithText("Madrid").assertExists()
        composeRule.onNodeWithText("14°").assertExists()
        composeRule.onNodeWithText("Máx 18° · Mín 7° · Sensación 12°").assertExists()
        composeRule.onNodeWithText("Parcialmente nublado").assertExists()
        composeRule.onNodeWithText("Pronóstico por horas").assertExists()
        composeRule.onNodeWithText("Próximos 7 días").assertExists()
        composeRule.onAllNodesWithText("Jue 19", substring = true).onFirst().assertExists() // 19/11/2026 is a Thursday

        scrollTo("Pronóstico de 7 días")
        composeRule.onNodeWithText("Hoy").assertExists()
        composeRule.onNodeWithText("Mañana").assertExists()
    }

    @Test
    fun englishLanguage_showsEnglishTexts() {
        setContent(WeatherUiState(weather = sampleWeather(), language = AppLanguage.ENGLISH))

        composeRule.onNodeWithText("High 18° · Low 7° · Feels like 12°").assertExists()
        composeRule.onNodeWithText("Partly cloudy").assertExists()
        composeRule.onNodeWithText("Hourly forecast").assertExists()
        composeRule.onNodeWithText("Next 7 days").assertExists()

        scrollTo("7-Day forecast")
        composeRule.onNodeWithText("Today").assertExists()
    }

    @Test
    fun missingValues_areShownAsDash_notAsZero() {
        val weather = sampleWeather().let {
            it.copy(current = it.current.copy(humidity = null, windSpeed = null, pressure = null))
        }
        setContent(WeatherUiState(weather = weather))

        assertTrue(composeRule.onAllNodesWithText("—").fetchSemanticsNodes().isNotEmpty())
        composeRule.onNodeWithText("0%").assertDoesNotExist()
        composeRule.onNodeWithText("0 km/h").assertDoesNotExist()
    }

    @Test
    fun windDirection_showsCompassPointDegreesAndArrow() {
        setContent(WeatherUiState(weather = sampleWeather())) // wind from 250° = west

        // Arrow next to the wind in the main card, at the top of the screen
        composeRule.onAllNodesWithContentDescription("Viento del oeste").onFirst().assertExists()

        // And the compass in the "Wind" metric card
        scrollTo("Del O (250°)")
        composeRule.onAllNodesWithContentDescription("Viento del oeste").onFirst().assertExists()
    }

    @Test
    fun hourlyWind_showsDirectionArrow() {
        val weather = sampleWeather().let { w ->
            w.copy(
                current = w.current.copy(windDirection = null),
                hourly = w.hourly.map { it.copy(windDirection = 0) } // from the north
            )
        }
        setContent(WeatherUiState(weather = weather))

        // Only in the wind view of the chart
        composeRule.onAllNodesWithContentDescription("Viento del norte").assertCountEquals(0)
        scrollTo("Pronóstico por horas")
        hourlyTab("Viento").performClick()
        composeRule.onAllNodesWithContentDescription("Viento del norte").onFirst().assertExists()
        hourlyTab("Temperatura").performClick()
        composeRule.onAllNodesWithContentDescription("Viento del norte").assertCountEquals(0)
    }

    private fun hourlyTab(text: String) =
        composeRule.onNode(hasText(text) and SemanticsMatcher.expectValue(SemanticsProperties.Role, Role.Tab))

    @Test
    fun tappingAnHour_showsItsValuesBelowTheChart() {
        val weather = sampleWeather().let { w ->
            w.copy(hourly = w.hourly.mapIndexed { i, hour ->
                if (i != 2) hour else hour.copy(
                    weatherCode = 63, precipitationProbability = 80, precipitation = 2.4,
                    windSpeed = 23.0, windDirection = 225, humidity = 91
                )
            })
        }
        setContent(WeatherUiState(weather = weather))
        scrollTo("Pronóstico por horas")
        composeRule.onNodeWithText("91%").assertDoesNotExist()

        composeRule.onNodeWithText("12:00").performClick()

        composeRule.onNodeWithText("Jue 19 · 12:00 · Lluvia moderada").assertExists()
        composeRule.onNodeWithText("80% · 2,4 mm", substring = true).assertExists()
        composeRule.onNodeWithText("23 km/h SO").assertExists()
        composeRule.onNodeWithText("91%").assertExists()
    }

    @Test
    fun rainViewWithoutRain_saysSo() {
        setContent(WeatherUiState(weather = sampleWeather()))
        scrollTo("Pronóstico por horas")

        hourlyTab("Lluvia").performClick()

        composeRule.onNodeWithText("No se espera lluvia en los próximos 7 días").assertExists()
    }

    @Test
    fun sunAndUvCards_showTodaysValues() {
        setContent(WeatherUiState(weather = sampleWeather()))

        scrollTo("Máx. de hoy: 2.0")
        composeRule.onNodeWithText("2.4").assertExists()
        scrollTo("Amanecer")
        composeRule.onNodeWithText("08:05").assertExists()
        composeRule.onNodeWithText("17:52").assertExists()
        composeRule.onNodeWithText("9 h 47 min de luz").assertExists()
    }

    @Test
    fun missingWindDirection_showsNoArrow() {
        val weather = sampleWeather().let { it.copy(current = it.current.copy(windDirection = null)) }
        setContent(WeatherUiState(weather = weather))

        composeRule.onAllNodesWithContentDescription("Viento del", substring = true).assertCountEquals(0)
    }

    @Test
    fun downloadTime_isShownAsUpdatedAgo() {
        val fiveMinutesAgo = System.currentTimeMillis() - 5 * 60_000L
        setContent(WeatherUiState(weather = sampleWeather().copy(fetchedAtMillis = fiveMinutesAgo)))

        composeRule.onNodeWithText("Actualizado hace 5 min").assertExists()
    }

    @Test
    fun unknownDownloadTime_showsNoUpdatedText() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNodeWithText("Actualizado", substring = true).assertDoesNotExist()
    }

    @Test
    fun searchedCity_showsItsRegionOnAnotherLine() {
        setContent(WeatherUiState(weather = sampleWeather().copy(locationName = "Los Ángeles, California, Estados Unidos")))

        composeRule.onNodeWithText("Los Ángeles").assertExists()
        composeRule.onNodeWithText("California, Estados Unidos").assertExists()
    }

    @Test
    fun changingCity_startsFromItsFirstHour() {
        fun hours(first: Int) = List(12) { i ->
            sampleWeather().hourly.first().copy(time = "2026-11-19T${(first + i).toString().padStart(2, '0')}:00")
        }
        setContent(WeatherUiState(weather = sampleWeather().copy(hourly = hours(first = 9))))
        composeRule.onAllNodesWithText("09:00", substring = true).onFirst().assertExists()

        // Another place, where it is still earlier in the day
        shownState = WeatherUiState(weather = sampleWeather().copy(latitude = 34.05, longitude = -118.24, hourly = hours(first = 2)))

        composeRule.onAllNodesWithText("02:00", substring = true).onFirst().assertExists()
    }

    @Test
    fun missingLocationName_showsLocalizedCurrentLocation() {
        setContent(WeatherUiState(weather = sampleWeather().copy(locationName = "")))

        composeRule.onNodeWithText("Ubicación actual").assertExists()
    }

    @Test
    fun errorWithoutData_showsMessageAndRetryCallsRefresh() {
        setContent(WeatherUiState(errorMessageRes = R.string.error_no_connection))

        composeRule.onAllNodesWithText("Sin conexión. Revisa tu red e inténtalo de nuevo.")
            .onFirst().assertExists()
        composeRule.onAllNodesWithText("Reintentar").onFirst().performClick()
        composeRule.waitForIdle()

        assertTrue("refresh" in calls)
    }

    @Test
    fun errorWithData_keepsWeatherVisible() {
        setContent(
            WeatherUiState(weather = sampleWeather(), errorMessageRes = R.string.error_load_weather)
        )

        composeRule.onNodeWithText("Madrid").assertExists()
        composeRule.onAllNodesWithText("No se pudo cargar el clima.").onFirst().assertExists()
    }

    // ---------- search ----------

    @Test
    fun typingInSearchField_reportsQuery() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNode(hasSetTextAction()).performTextInput("Lon")

        assertEquals("Lon", typedQuery)
    }

    @Test
    fun searchResults_areListedAndSelectable() {
        val london = LocationSearchResult(
            id = 1, name = "Londres", country = "Reino Unido", state = "Inglaterra",
            latitude = 51.5, longitude = -0.12
        )
        setContent(
            WeatherUiState(
                weather = sampleWeather(),
                isSearchActive = true,
                searchQuery = "Lon",
                searchResults = listOf(london)
            )
        )

        composeRule.onNodeWithText("Inglaterra, Reino Unido").assertExists()
        composeRule.onNodeWithText("Londres").performClick()

        assertEquals(london, selectedLocation)
    }

    @Test
    fun searchWithoutResults_showsEmptyMessage() {
        setContent(
            WeatherUiState(weather = sampleWeather(), isSearchActive = true, searchQuery = "zzzz")
        )

        composeRule.onNodeWithText("No se encontraron ubicaciones").assertExists()
    }

    // ---------- toolbar ----------

    @Test
    fun myLocationButton_requestsDeviceLocation() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNodeWithContentDescription("Ubicación actual").performClick()

        assertTrue("deviceLocation" in calls)
    }

    @Test
    fun settingsMenu_selectsThemeAndLanguage() {
        setContent(WeatherUiState(weather = sampleWeather()))

        composeRule.onNodeWithContentDescription("Ajustes").performClick()
        composeRule.onNodeWithText("Modo oscuro", substring = true).performClick()
        assertEquals(ThemeMode.DARK, selectedTheme)

        composeRule.onNodeWithContentDescription("Ajustes").performClick()
        composeRule.onNodeWithText("English", substring = true).performClick()
        assertTrue("language:ENGLISH" in calls)
    }

    // ---------- helpers ----------

    private fun scrollTo(text: String) {
        composeRule.onNodeWithTag(WEATHER_DETAILS_TAG).performScrollToNode(hasText(text))
        composeRule.onNodeWithText(text).assertExists()
    }

    private fun sampleWeather() = Weather(
        locationName = "Madrid",
        latitude = 40.42,
        longitude = -3.7,
        timezone = "Europe/Madrid",
        current = CurrentWeather(
            temperature = 14.0,
            apparentTemperature = 12.0,
            humidity = 61,
            windSpeed = 9.7,
            windDirection = 250,
            weatherCode = 2,
            weatherDescription = "Partly cloudy",
            isDay = true,
            precipitation = 0.0,
            pressure = 1019.4,
            cloudCover = 40,
            uvIndex = 2.4
        ),
        hourly = List(6) { hour ->
            HourlyForecast(
                time = "2026-11-19T1$hour:00",
                temperature = 1.0 + hour, // none equal to the current temperature
                weatherCode = 1,
                weatherDescription = "Mainly clear",
                precipitationProbability = 0,
                precipitation = 0.0,
                humidity = 60,
                windSpeed = 8.0,
                isDay = true
            )
        },
        daily = List(7) { day ->
            DailyForecast(
                date = "2026-11-${19 + day}",
                weatherCode = 3,
                weatherDescription = "Overcast",
                maxTemp = 18.0 - day * 0.5,
                minTemp = 7.0,
                precipitationSum = 0.0,
                precipitationProbabilityMax = 10,
                windSpeedMax = 15.0,
                uvIndexMax = 2.0,
                sunrise = "2026-11-19T08:05",
                sunset = "2026-11-19T17:52"
            )
        }
    )
}
