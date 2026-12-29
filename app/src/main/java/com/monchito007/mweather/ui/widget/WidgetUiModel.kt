package com.monchito007.mweather.ui.widget

import android.content.Context
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.skyScene
import java.util.TimeZone

/** Everything the widget shows, already formatted, so the Glance layout only draws it. */
data class WidgetUiModel(
    val scene: SkyScene,
    val locationName: String,
    val temperature: String,
    val description: String,
    val highLow: String,
    /** Highest chance of rain or snow in the hours shown; empty if unknown. */
    val rainChance: String,
    /** When the data is from. A time and not "5 min ago", which would be wrong until the next redraw. */
    val updated: String,
    val hours: List<WidgetHour>,
    val days: List<WidgetDay>
)

data class WidgetIcon(val weatherCode: Int, val isDay: Boolean, val isHappy: Boolean, val description: String)

data class WidgetHour(val label: String, val icon: WidgetIcon, val temperature: String)

/** [from] and [to] place its temperatures between the lowest (0) and the highest (1) of all the days. */
data class WidgetDay(
    val label: String,
    val icon: WidgetIcon,
    val maxTemp: String,
    val minTemp: String,
    val from: Float?,
    val to: Float?
)

/** Hours shown at most, counting the one in progress. */
private const val WIDGET_HOURS = 6

/** Number of days after today shown at most. */
private const val WIDGET_DAYS = 6

/** Length of "2026-11-24T16": date and hour, without the minutes. */
private const val HOUR_LENGTH = 13

/** From this age on, a time alone would be misleading: it says how long ago instead. */
private const val OLD_DATA_MILLIS = 12 * 60 * 60 * 1000L

/** [context] must already be localized to the in-app language (see [WeatherWidget]). */
fun Weather.toWidgetUiModel(
    context: Context,
    unit: TemperatureUnit,
    nowMillis: Long,
    isHappyMode: Boolean = false,
    phoneTimezone: String = TimeZone.getDefault().id
): WidgetUiModel {
    val nowLocal = WeatherUtils.localDateTime(nowMillis, timezone)
    val scene = skyScene(nowLocal)
    fun icon(code: Int, isDay: Boolean) =
        WidgetIcon(code, isDay, isHappyMode, context.getString(WeatherUtils.weatherDescriptionRes(code)))

    // The cached forecast may have been downloaded hours ago: the ones already over are left out.
    val nextHours = hourly.filter { it.time.take(HOUR_LENGTH) >= nowLocal.take(HOUR_LENGTH) }.take(WIDGET_HOURS)
    val chance = nextHours.mapNotNull { it.precipitationProbability }.maxOrNull()
    // The first daily entry is today, already summarised by the high/low.
    val nextDays = daily.drop(1).take(WIDGET_DAYS)
    val lowest = nextDays.mapNotNull { it.minTemp }.minOrNull()
    val highest = nextDays.mapNotNull { it.maxTemp }.maxOrNull()
    fun position(temperature: Double?): Float? =
        if (temperature == null || lowest == null || highest == null || highest <= lowest) null
        else ((temperature - lowest) / (highest - lowest)).toFloat()

    val today = daily.firstOrNull()
    return WidgetUiModel(
        scene = scene,
        locationName = locationName.substringBefore(", ").ifBlank { context.getString(R.string.current_location) },
        temperature = unit.formatTemperature(current.temperature),
        description = context.getString(WeatherUtils.weatherDescriptionRes(current.weatherCode)),
        highLow = "${unit.formatTemperature(today?.maxTemp)} / ${unit.formatTemperature(today?.minTemp)}",
        rainChance = chance?.let {
            context.getString(if (scene.kind == SkyKind.SNOW) R.string.widget_snow_chance else R.string.widget_rain_chance, it)
        }.orEmpty(),
        updated = fetchedAtMillis?.let { fetchedAt ->
            if (nowMillis - fetchedAt < OLD_DATA_MILLIS) {
                context.getString(R.string.widget_updated_at, WeatherUtils.localDateTime(fetchedAt, phoneTimezone).takeLast(5))
            } else {
                val (textRes, amount) = WeatherUtils.updatedAgo(fetchedAt, nowMillis)
                context.getString(textRes, amount)
            }
        }.orEmpty(),
        hours = nextHours.map { hour ->
            val isNow = hour.time.take(HOUR_LENGTH) == nowLocal.take(HOUR_LENGTH)
            WidgetHour(
                label = if (isNow) context.getString(R.string.now) else WeatherUtils.formatHourlyTime(hour.time),
                icon = icon(hour.weatherCode, hour.isDay),
                temperature = unit.formatTemperature(hour.temperature)
            )
        },
        days = nextDays.map { day ->
            WidgetDay(
                label = WeatherUtils.dayOfWeekIndex(day.date)
                    ?.let { context.resources.getStringArray(R.array.days_of_week_short)[it] }
                    ?: day.date,
                icon = icon(day.weatherCode, isDay = true),
                maxTemp = unit.formatTemperature(day.maxTemp),
                minTemp = unit.formatTemperature(day.minTemp),
                from = position(day.minTemp),
                to = position(day.maxTemp)
            )
        }
    )
}
