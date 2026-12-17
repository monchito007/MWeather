package com.monchito007.mweather

import android.app.Application
import com.monchito007.mweather.alerts.RainAlertWorker
import com.monchito007.mweather.di.AppContainer
import com.monchito007.mweather.di.DefaultAppContainer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class MWeatherApplication : Application() {

    /** Single dependency container for the whole process. */
    lateinit var container: AppContainer
        private set

    /** For work that must outlive any screen, such as refreshing the home-screen widget. */
    val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    override fun onCreate() {
        super.onCreate()
        container = DefaultAppContainer(this)

        // Follows the setting: turning it on or off (or restoring a backup) updates the schedule.
        applicationScope.launch {
            container.userPreferencesRepository.preferences
                .map { it.rainAlertsEnabled }
                .distinctUntilChanged()
                .collect { enabled -> RainAlertWorker.setScheduled(this@MWeatherApplication, enabled) }
        }
    }
}
