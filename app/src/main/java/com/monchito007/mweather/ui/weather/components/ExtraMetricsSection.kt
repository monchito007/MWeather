package com.monchito007.mweather.ui.weather.components

import kotlin.math.roundToInt
import com.monchito007.mweather.ui.weather.orNoData
import com.monchito007.mweather.R
import androidx.compose.ui.res.stringResource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Air
import androidx.compose.material.icons.rounded.Cloud
import androidx.compose.material.icons.rounded.Compress
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.DailyForecast
import com.monchito007.mweather.ui.theme.MWeatherTheme
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.rememberPhoneHeading
import androidx.compose.material3.Surface

/**
 * [nowLocal] is the place's local time, for the position of the sun, and [phonePosition] where the
 * phone is, if known, for the compass (see [rememberPhoneHeading]).
 */
@Composable
fun ExtraMetricsSection(
    currentWeather: CurrentWeather,
    modifier: Modifier = Modifier,
    precipitationProbability: Int? = null,
    today: DailyForecast? = null,
    tomorrow: DailyForecast? = null,
    unit: TemperatureUnit = TemperatureUnit.CELSIUS,
    nowLocal: String? = null,
    phonePosition: Pair<Double, Double>? = null
) {
    Column(
        modifier = modifier.fillMaxWidth()
    ) {
        SectionTitle(
            icon = Icons.Rounded.GridView,
            title = stringResource(R.string.detailed_metrics_title),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 12.dp)
        )

        // Grid Rows
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            // Row 1: Wind and UV Index, each with its dial
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                WindCard(
                    weather = currentWeather,
                    icon = Icons.Rounded.Air,
                    heading = rememberPhoneHeading(phonePosition),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                UvCard(
                    uv = currentWeather.uvIndex,
                    maxToday = today?.uvIndexMax,
                    icon = Icons.Rounded.WbSunny,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Sunrise, sunset and the sun's position (nothing during polar day or night)
            if (today?.sunrise != null || today?.sunset != null) {
                SunCard(today = today, tomorrow = tomorrow, nowLocal = nowLocal)
            }

            // Row 2: Humidity and Pressure
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                MetricCard(
                    icon = Icons.Rounded.WaterDrop,
                    title = stringResource(R.string.humidity),
                    value = currentWeather.humidity.orNoData { "$it%" },
                    supportingText = currentWeather.dewPoint
                        ?.let { stringResource(R.string.dew_point, unit.formatTemperature(it)) }
                        ?: stringResource(R.string.humidity_level),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    icon = Icons.Rounded.Compress,
                    title = stringResource(R.string.pressure),
                    value = currentWeather.pressure.orNoData { "${it.roundToInt()} hPa" },
                    supportingText = stringResource(R.string.atmospheric_pressure),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Row 3: Precipitation Chance and Cloud Cover (same height: the first title may wrap)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                MetricCard(
                    icon = Icons.Rounded.Grain,
                    title = stringResource(R.string.precipitation_chance),
                    value = precipitationProbability.orNoData { "$it%" },
                    supportingText = currentWeather.precipitation?.let { stringResource(R.string.precipitation_amount, it.toString()) }
                        ?: WeatherUtils.NO_DATA,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    icon = Icons.Rounded.Cloud,
                    title = stringResource(R.string.cloud_cover),
                    value = currentWeather.cloudCover.orNoData { "$it%" },
                    supportingText = stringResource(R.string.cloud_coverage),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }

            // Row 4: Visibility and today's sunshine (with hours of rain)
            Row(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Min)
            ) {
                MetricCard(
                    icon = Icons.Rounded.Visibility,
                    title = stringResource(R.string.visibility),
                    value = currentWeather.visibility.orNoData { WeatherUtils.formatVisibility(it) },
                    supportingText = currentWeather.visibility
                        ?.let { stringResource(WeatherUtils.visibilityLevelRes(it)) }
                        ?: WeatherUtils.NO_DATA,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
                MetricCard(
                    icon = Icons.Rounded.LightMode,
                    title = stringResource(R.string.sunshine),
                    value = today?.sunshineDuration.orNoData {
                        val (h, m) = WeatherUtils.hoursAndMinutes(it)
                        stringResource(R.string.duration_h_min, h, m)
                    },
                    supportingText = today?.precipitationHours?.let { hours ->
                        if (hours > 0) stringResource(R.string.rain_hours, "${hours.roundToInt()}")
                        else stringResource(R.string.no_rain)
                    } ?: WeatherUtils.NO_DATA,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                )
            }
        }
    }
}

@Composable
internal fun MetricTitle(icon: ImageVector, title: String, modifier: Modifier = Modifier) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = modifier) {
        Icon(
            imageVector = icon,
            contentDescription = null, // the title next to it says the same
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun MetricCard(
    icon: ImageVector,
    title: String,
    value: String,
    supportingText: String,
    modifier: Modifier = Modifier
) {
    // Flat: a shadow would show through the translucent card.
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            MetricTitle(icon, title)

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.ExtraBold
                ),
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))

            Text(
                text = supportingText,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun ExtraMetricsSectionPreview() {
    val sampleCurrent = CurrentWeather(
        temperature = 22.0,
        apparentTemperature = 21.0,
        humidity = 70,
        windSpeed = 15.4,
        windDirection = 210,
        windGusts = 32.4,
        weatherCode = 3,
        weatherDescription = "Overcast",
        isDay = true,
        precipitation = 1.2,
        pressure = 1012.0,
        cloudCover = 85,
        uvIndex = 4.5,
        visibility = 24000.0,
        dewPoint = 12.3
    )

    MWeatherTheme {
        ExtraMetricsSection(
            currentWeather = sampleCurrent,
            precipitationProbability = 45,
            modifier = Modifier.padding(16.dp)
        )
    }
}
