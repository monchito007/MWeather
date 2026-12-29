package com.monchito007.mweather.ui.widget

import android.content.Context
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.glance.GlanceId
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import com.monchito007.mweather.MWeatherApplication
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.weather.localized
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update

/**
 * Home-screen widget with the current weather on a still picture of its sky. Wide it adds the next
 * hours, and tall the next days too (see [WidgetLayout]).
 *
 * It shows the forecast cached by the app, so it works offline. When that forecast is older
 * than [REFRESH_AFTER_MILLIS] it first downloads a new one for the same place; the system
 * asks for an update every 30 minutes (see res/xml/weather_widget_info.xml).
 */
class WeatherWidget : GlanceAppWidget() {

    override val sizeMode = SizeMode.Exact // the sky is drawn for the size it really has

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val firstRequest = refreshRequests.value
        val firstContent = loadContent(context)

        provideContent {
            // Glance keeps this session alive for a while after drawing. An update requested
            // meanwhile only recomposes, it doesn't call provideGlance again, so new data
            // must be loaded from here: every refresh request reloads it.
            val request by refreshRequests.collectAsState()
            val content by produceState(firstContent, request) {
                if (request != firstRequest) value = loadContent(context)
            }
            WidgetContent(content.model, content.noDataText)
        }
    }

    private class Content(val model: WidgetUiModel?, val noDataText: String)

    /**
     * Reads the cached forecast and the display settings. When the forecast is older than
     * [REFRESH_AFTER_MILLIS] it downloads a new one for the same place first; offline, the
     * cached forecast is shown as it is, with its age.
     */
    private suspend fun loadContent(context: Context): Content {
        val container = (context.applicationContext as MWeatherApplication).container
        val preferences = container.userPreferencesRepository.preferences.first()
        val repository = container.weatherRepository

        var weather = repository.getCachedWeather()
        val cached = weather
        if (cached != null && needsRefresh(cached, System.currentTimeMillis())) {
            repository.getWeather(cached.latitude, cached.longitude, cached.locationName)
                .onSuccess { weather = it }
        }

        val localized = context.localized(preferences.language)
        return Content(
            model = weather?.toWidgetUiModel(localized, preferences.unit, System.currentTimeMillis(), preferences.isHappyMode),
            noDataText = localized.getString(R.string.widget_no_data)
        )
    }

    companion object {
        const val REFRESH_AFTER_MILLIS = 30 * 60 * 1000L

        /** Bumped on every refresh request, so a still-open session reloads its data. */
        private val refreshRequests = MutableStateFlow(0)

        /** Marks the data as changed; open widget sessions reload it. */
        fun requestRefresh() {
            refreshRequests.update { it + 1 }
        }

        fun needsRefresh(weather: Weather, nowMillis: Long): Boolean {
            val fetchedAt = weather.fetchedAtMillis ?: return true
            return nowMillis - fetchedAt >= REFRESH_AFTER_MILLIS
        }

        /** Redraws every placed widget, e.g. after new data or a settings change in the app. */
        suspend fun updateAll(context: Context) {
            requestRefresh()
            val manager = GlanceAppWidgetManager(context)
            if (manager.getGlanceIds(WeatherWidget::class.java).isNotEmpty()) {
                WeatherWidget().updateAll(context)
            }
        }
    }
}
