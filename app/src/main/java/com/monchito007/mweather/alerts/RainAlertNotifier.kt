package com.monchito007.mweather.alerts

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.RainAlert
import com.monchito007.mweather.ui.weather.AppLanguage
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.localized

/** Shows rain alerts as system notifications, in the in-app language. */
class RainAlertNotifier(private val context: Context) {

    private val manager = NotificationManagerCompat.from(context)

    fun canNotify(): Boolean = manager.areNotificationsEnabled()

    @SuppressLint("MissingPermission") // canNotify() covers it, on every Android version
    fun notify(alert: RainAlert, language: AppLanguage) {
        if (!canNotify()) return
        val texts = context.localized(language)
        manager.createNotificationChannel(
            NotificationChannelCompat.Builder(CHANNEL_ID, NotificationManagerCompat.IMPORTANCE_DEFAULT)
                .setName(texts.getString(R.string.rain_alerts_channel))
                .setDescription(texts.getString(R.string.rain_alerts_description))
                .build()
        )

        val title = if (alert.locationName.isBlank()) {
            texts.getString(R.string.rain_alert_title_unknown_place)
        } else {
            texts.getString(R.string.rain_alert_title, alert.locationName)
        }
        val locale = texts.resources.configuration.locales[0]
        val text = texts.getString(
            R.string.rain_alert_text,
            WeatherUtils.formatHourlyTime(alert.time),
            alert.probability,
            String.format(locale, "%.1f", alert.millimetres)
        )
        val openApp = context.packageManager.getLaunchIntentForPackage(context.packageName)?.let {
            PendingIntent.getActivity(context, 0, it, PendingIntent.FLAG_IMMUTABLE)
        }
        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_rain_alert)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(openApp)
            .setAutoCancel(true)
            .build()
        manager.notify(NOTIFICATION_ID, notification)
    }

    companion object {
        const val CHANNEL_ID = "rain_alerts"
        const val NOTIFICATION_ID = 1
    }
}
