package com.monchito007.mweather.ui.weather.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.ui.theme.MWeatherTheme
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.orNoData
import kotlin.math.roundToInt

/**
 * Every hour the API gives from now on (up to the end of the 7 days), scrolling sideways.
 * Tapping the title or any hour shows or hides the wind and humidity of all of them.
 * [nowLocal] is the place's local time, used to mark the hour in progress as "Now".
 * [placeKey] identifies the place: a different one starts again from its first hour.
 */
@Composable
fun HourlyForecastSection(
    hourlyForecast: List<HourlyForecast>,
    unit: TemperatureUnit,
    modifier: Modifier = Modifier,
    isHappyMode: Boolean = false,
    nowLocal: String? = null,
    placeKey: String? = null
) {
    if (hourlyForecast.isEmpty()) return

    // Without the key the list would stay at the same hour of the previous place's day.
    val listState = rememberSaveable(placeKey, saver = LazyListState.Saver) { LazyListState() }
    var showDetails by rememberSaveable { mutableStateOf(false) }
    val toggleLabel = stringResource(if (showDetails) R.string.hourly_hide_details else R.string.hourly_show_details)
    val toggle = Modifier.clickable(onClickLabel = toggleLabel) { showDetails = !showDetails }
    // Keeps the same height for every hour, without an empty gap when no rain is expected at all.
    val anyRain = hourlyForecast.any { (it.precipitationProbability ?: 0) > 0 }

    SectionCard(
        icon = Icons.Rounded.Schedule,
        title = stringResource(R.string.hourly_forecast_title),
        headerModifier = toggle,
        trailing = {
            Text(text = stringResource(R.string.next_7_days), style = MaterialTheme.typography.bodySmall)
            Icon(
                imageVector = if (showDetails) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                contentDescription = null,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
            )
        },
        modifier = modifier
    ) {
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(start = 6.dp, end = 6.dp, bottom = 10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(hourlyForecast, key = { it.time }) { hour ->
                HourItem(
                    hourly = hour,
                    unit = unit,
                    isNow = nowLocal != null && hour.time.take(HOUR_LENGTH) == nowLocal.take(HOUR_LENGTH),
                    showDetails = showDetails,
                    keepRainLine = anyRain,
                    isHappyMode = isHappyMode,
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .then(toggle)
                )
            }
        }
    }
}

/** Length of "2026-11-24T16": date and hour, without the minutes. */
private const val HOUR_LENGTH = 13

@Composable
private fun HourItem(
    hourly: HourlyForecast,
    unit: TemperatureUnit,
    isNow: Boolean,
    showDetails: Boolean,
    keepRainLine: Boolean,
    isHappyMode: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
            .defaultMinSize(minWidth = if (showDetails) 78.dp else 66.dp)
            .padding(vertical = 4.dp, horizontal = 4.dp)
    ) {
        // Short weekday and day of month ("Lun 24") on every hour, so the day is always clear
        val weekday = WeatherUtils.dayOfWeekIndex(hourly.time)
            ?.let { stringArrayResource(R.array.days_of_week_short)[it] }
        Text(
            text = listOfNotNull(weekday, WeatherUtils.dayOfMonth(hourly.time)).joinToString(" ").ifEmpty { " " },
            style = MaterialTheme.typography.labelSmall
        )
        Text(
            text = if (isNow) stringResource(R.string.now) else WeatherUtils.formatHourlyTime(hourly.time),
            style = MaterialTheme.typography.labelLarge
        )
        Spacer(modifier = Modifier.height(6.dp))
        ColorfulWeatherIcon(
            weatherCode = hourly.weatherCode,
            isDay = hourly.isDay,
            isHappyMode = isHappyMode,
            modifier = Modifier.size(36.dp)
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = unit.formatTemperature(hourly.temperature),
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
        )

        if (keepRainLine) {
            val rainChance = hourly.precipitationProbability?.takeIf { it > 0 }
            Text(
                text = rainChance?.let { "$it%" } ?: " ",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.tertiary
            )
            PrecipitationAmount(
                rainMm = hourly.precipitation,
                snowCm = hourly.snowfall,
                keepLineWhenDry = true
            )
        }

        if (showDetails) {
            Spacer(modifier = Modifier.height(4.dp))
            HourDetail(
                icon = Icons.Rounded.Air,
                description = stringResource(R.string.wind),
                text = hourly.windSpeed.orNoData { "${it.roundToInt()} km/h" },
                windDirection = hourly.windDirection
            )
            HourDetail(
                icon = Icons.Rounded.Opacity,
                description = stringResource(R.string.humidity),
                text = hourly.humidity.orNoData { "$it%" }
            )
        }
    }
}

@Composable
private fun HourDetail(icon: ImageVector, description: String, text: String, windDirection: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(12.dp))
        Spacer(modifier = Modifier.width(2.dp))
        Text(text = text, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        if (windDirection != null) {
            Spacer(modifier = Modifier.width(2.dp))
            WindArrow(windDirection, size = 12.dp)
        }
    }
}

@Preview(showBackground = true)
@Composable
fun HourlyForecastSectionPreview() {
    val sampleHourly = List(12) { i ->
        HourlyForecast(
            // 18:00 to 05:00, crossing midnight to show the weekday label
            time = "2025-01-0${1 + (18 + i) / 24}T${((18 + i) % 24).toString().padStart(2, '0')}:00",
            temperature = 18.0 + i,
            weatherCode = if (i % 3 == 0) 61 else 0,
            weatherDescription = "Clear",
            precipitationProbability = if (i % 3 == 0) 40 else 0,
            precipitation = if (i % 3 == 0) 1.3 else 0.0,
            humidity = 60,
            windSpeed = 10.0,
            isDay = true,
            windDirection = i * 30
        )
    }

    MWeatherTheme {
        HourlyForecastSection(
            hourlyForecast = sampleHourly,
            unit = TemperatureUnit.CELSIUS,
            nowLocal = "2025-01-01T18:20",
            modifier = Modifier.padding(16.dp)
        )
    }
}
