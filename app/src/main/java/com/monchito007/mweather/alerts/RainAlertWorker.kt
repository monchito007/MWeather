package com.monchito007.mweather.alerts

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.monchito007.mweather.MWeatherApplication
import java.util.concurrent.TimeUnit

/** Checks the forecast about once an hour while rain alerts are on. */
class RainAlertWorker(
    context: Context,
    parameters: WorkerParameters
) : CoroutineWorker(context, parameters) {

    override suspend fun doWork(): Result {
        val notifier = RainAlertNotifier(applicationContext)
        // Notifications turned off in the system settings: don't waste data.
        if (!notifier.canNotify()) return Result.success()

        val container = (applicationContext as MWeatherApplication).container
        val checker = RainAlertChecker(container.weatherRepository, container.userPreferencesRepository)
        return when {
            checker.check(notifier::notify) -> Result.success()
            runAttemptCount < MAX_RETRIES -> Result.retry()
            else -> Result.success() // give up until the next hourly check
        }
    }

    companion object {
        private const val WORK_NAME = "rain_alerts"
        private const val MAX_RETRIES = 2

        /** Starts or stops the hourly check. Safe to call again: a running schedule is kept. */
        fun setScheduled(context: Context, enabled: Boolean) {
            val workManager = WorkManager.getInstance(context)
            if (enabled) {
                val request = PeriodicWorkRequestBuilder<RainAlertWorker>(1, TimeUnit.HOURS)
                    .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
                    .build()
                workManager.enqueueUniquePeriodicWork(WORK_NAME, ExistingPeriodicWorkPolicy.KEEP, request)
            } else {
                workManager.cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
