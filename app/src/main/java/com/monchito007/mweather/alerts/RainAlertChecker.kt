package com.monchito007.mweather.alerts

import com.monchito007.mweather.data.preferences.LastRainAlert
import com.monchito007.mweather.data.preferences.SavedLocation
import com.monchito007.mweather.data.preferences.UserPreferencesRepository
import com.monchito007.mweather.domain.model.RainAlert
import com.monchito007.mweather.domain.model.upcomingRain
import com.monchito007.mweather.domain.repository.WeatherRepository
import com.monchito007.mweather.ui.weather.AppLanguage
import kotlinx.coroutines.flow.first

/**
 * Decides whether to warn about rain. It looks at the city of the cached forecast (the last main
 * city shown, same as the widget), so it never needs the location in the background.
 */
class RainAlertChecker(
    private val weatherRepository: WeatherRepository,
    private val preferencesRepository: UserPreferencesRepository,
    private val clock: () -> Long = System::currentTimeMillis
) {

    /** Calls [notify] if rain is coming. Returns false when the forecast couldn't be downloaded. */
    suspend fun check(notify: (RainAlert, AppLanguage) -> Unit): Boolean {
        val preferences = preferencesRepository.preferences.first()
        if (!preferences.rainAlertsEnabled) return true
        val cached = weatherRepository.getCachedWeather() ?: return true

        // Saved to the cache too: otherwise it would expire if the app isn't opened for days,
        // and the alerts would silently stop. The widget benefits as well.
        val weather = weatherRepository.getWeather(cached.latitude, cached.longitude, cached.locationName)
            .getOrElse { return false }
        val alert = weather.upcomingRain() ?: return true

        val place = SavedLocation(weather.latitude, weather.longitude, weather.locationName)
        val now = clock()
        val last = preferences.lastRainAlert
        if (last != null && last.placeKey == place.key && now - last.atMillis < QUIET_MILLIS) return true

        notify(alert, preferences.language)
        preferencesRepository.saveLastRainAlert(LastRainAlert(place.key, now))
        return true
    }

    private companion object {
        /** After an alert, the same city stays quiet this long, so one rainy spell warns once. */
        const val QUIET_MILLIS = 6 * 60 * 60 * 1000L
    }
}
