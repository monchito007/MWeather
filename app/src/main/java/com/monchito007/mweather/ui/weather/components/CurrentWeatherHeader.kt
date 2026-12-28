package com.monchito007.mweather.ui.weather.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material.icons.rounded.Grain
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.DailyForecast
import com.monchito007.mweather.ui.theme.MWeatherTheme
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.currentMinuteMillis
import com.monchito007.mweather.ui.weather.orNoData
import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyPalette
import com.monchito007.mweather.ui.weather.sky.SkyPhase
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.SkyTheme
import com.monchito007.mweather.ui.weather.sky.drawSkyArt
import com.monchito007.mweather.ui.weather.sky.drawSnowMound
import com.monchito007.mweather.ui.weather.sky.hasMotion
import com.monchito007.mweather.ui.weather.sky.rememberSkyTime
import com.monchito007.mweather.ui.weather.sky.skyPalette
import kotlin.math.roundToInt

/** Side padding of the list this header is in; the sky drawing reaches over it to the edge. */
private val ScreenPadding = 16.dp

/** City, temperature and conditions written straight on the sky, plus a card of quick figures. */
@Composable
fun CurrentWeatherHeader(
    locationName: String,
    currentWeather: CurrentWeather,
    unit: TemperatureUnit,
    onToggleUnit: () -> Unit,
    maxTemp: Double?,
    minTemp: Double?,
    scene: SkyScene,
    palette: SkyPalette,
    modifier: Modifier = Modifier,
    precipitationProbability: Int? = null,
    isHappyMode: Boolean = false,
    fetchedAtMillis: Long? = null,
    timezone: String? = null,
    daily: List<DailyForecast> = emptyList(),
    /** Null hides the star (nothing that could be saved is shown). */
    isFavorite: Boolean? = null,
    onToggleFavorite: () -> Unit = {}
) {
    // "Los Angeles, California, United States": the city stands out, the rest goes below.
    val city = locationName.substringBefore(", ")
    val region = locationName.substringAfter(", ", missingDelimiterValue = "")

    Column(modifier = modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(start = 4.dp)) {
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, modifier = Modifier.size(24.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = city.ifBlank { stringResource(R.string.current_location) },
                        style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold)
                    )
                }
                if (region.isNotBlank()) {
                    Text(
                        text = region,
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(start = 4.dp)
                    )
                }
                if (fetchedAtMillis != null) UpdatedAgoText(fetchedAtMillis)
            }

            if (isFavorite != null) {
                IconButton(onClick = onToggleFavorite) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                        contentDescription = stringResource(
                            if (isFavorite) R.string.remove_favorite else R.string.add_favorite
                        )
                    )
                }
            }
            IconButton(onClick = onToggleUnit) {
                Text(
                    text = unit.symbol,
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(-1f) // the drawing must stay behind the star and unit buttons above
        ) {
            if (!isHappyMode) {
                val skyTime = rememberSkyTime(enabled = scene.hasMotion)
                Spacer(
                    modifier = Modifier
                        .matchParentSize()
                        .graphicsLayer() // so that only the drawing is redrawn when it moves
                        .drawBehind { drawSkyArt(scene, palette, ScreenPadding.toPx(), skyTime.floatValue) }
                )
            } else {
                // The faces of the fun mode live in the icons, so there the big icon stays.
                ColorfulWeatherIcon(
                    weatherCode = currentWeather.weatherCode,
                    isDay = currentWeather.isDay,
                    isHappyMode = true,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .size(150.dp)
                )
            }
            Column(modifier = Modifier.padding(start = 4.dp)) {
                val temperature = unit.formatTemperature(currentWeather.temperature)
                Text(
                    text = temperature,
                    style = MaterialTheme.typography.displayLarge.copy(
                        fontWeight = FontWeight.Light,
                        // "-12°" and "104°" are smaller so they don't run into the drawing.
                        fontSize = if (temperature.length > 3) 88.sp else 112.sp,
                        // The same height for both sizes, as the drawing is placed relative to it.
                        lineHeight = 128.sp,
                        lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None),
                        letterSpacing = (-4).sp
                    )
                )
                Text(
                    text = stringResource(WeatherUtils.weatherDescriptionRes(currentWeather.weatherCode)),
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Medium)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = listOfNotNull(
                        maxTemp?.let { "${stringResource(R.string.temp_max)} ${unit.formatTemperature(it)}" },
                        minTemp?.let { "${stringResource(R.string.temp_min)} ${unit.formatTemperature(it)}" },
                        "${stringResource(R.string.feels_like)} ${unit.formatTemperature(currentWeather.apparentTemperature)}"
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 15.sp, letterSpacing = 0.sp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        val isSnowing = scene.kind == SkyKind.SNOW && !isHappyMode
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            contentColor = LocalContentColor.current,
            modifier = Modifier
                .fillMaxWidth()
                .drawBehind { if (isSnowing) drawSnowMound() }
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                    QuickMetric(
                        icon = Icons.Rounded.WaterDrop,
                        label = stringResource(R.string.humidity),
                        value = currentWeather.humidity.orNoData { "$it%" }
                    )
                    QuickMetric(
                        icon = Icons.Rounded.Air,
                        label = stringResource(R.string.wind),
                        value = currentWeather.windSpeed.orNoData { "${it.roundToInt()} km/h" },
                        windDirection = currentWeather.windDirection
                    )
                    QuickMetric(
                        icon = Icons.Rounded.Grain,
                        label = stringResource(R.string.rain),
                        value = precipitationProbability.orNoData { "$it%" }
                    )
                }
                if (timezone != null) LocalTimeAndSunRow(timezone, daily)
            }
        }
    }
}

@Composable
private fun QuickMetric(icon: ImageVector, label: String, value: String, windDirection: Int? = null) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = label, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = value, style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold))
        if (windDirection != null) {
            Spacer(modifier = Modifier.width(4.dp))
            WindArrow(windDirection, size = 16.dp, tint = LocalContentColor.current)
        }
    }
}

/**
 * Current time at the location (not the phone's) and how long until the next sunrise or
 * sunset. Ticks at the start of every minute while on screen.
 */
@Composable
private fun LocalTimeAndSunRow(timezone: String, daily: List<DailyForecast>) {
    val nowLocal = WeatherUtils.localDateTime(currentMinuteMillis(), timezone)
    val sunEvent = WeatherUtils.nextSunEvent(nowLocal, daily)

    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
        IconAndText(
            icon = Icons.Rounded.Schedule,
            description = stringResource(R.string.local_time),
            text = WeatherUtils.formatHourlyTime(nowLocal)
        )
        if (sunEvent != null) {
            val hours = sunEvent.minutesUntil / 60
            val minutes = sunEvent.minutesUntil % 60
            val duration = if (hours > 0) stringResource(R.string.duration_h_min, hours, minutes)
            else stringResource(R.string.duration_min, minutes)
            IconAndText(
                icon = if (sunEvent.isSunrise) Icons.Rounded.WbTwilight else Icons.Rounded.NightsStay,
                description = null,
                text = stringResource(if (sunEvent.isSunrise) R.string.sunrise_in else R.string.sunset_in, duration)
            )
        }
    }
}

@Composable
private fun IconAndText(icon: ImageVector, description: String?, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(imageVector = icon, contentDescription = description, modifier = Modifier.size(18.dp))
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.bodyMedium)
    }
}

/** "Updated 5 min ago". */
@Composable
private fun UpdatedAgoText(fetchedAtMillis: Long) {
    val (textRes, amount) = WeatherUtils.updatedAgo(fetchedAtMillis, currentMinuteMillis())
    Text(
        text = stringResource(textRes, amount),
        style = MaterialTheme.typography.bodySmall,
        modifier = Modifier.padding(start = 4.dp, top = 2.dp)
    )
}

@Preview(showBackground = true, backgroundColor = 0xFF6DB8F2)
@Composable
fun CurrentWeatherHeaderPreview() {
    val scene = SkyScene(SkyKind.CLEAR, SkyPhase.DAY)
    val palette = skyPalette(scene, darkTheme = false)
    MWeatherTheme {
        SkyTheme(palette) {
            CurrentWeatherHeader(
                locationName = "San José, Costa Rica",
                currentWeather = CurrentWeather(
                    temperature = 22.5,
                    apparentTemperature = 21.0,
                    humidity = 65,
                    windSpeed = 12.3,
                    windDirection = 180,
                    weatherCode = 1,
                    weatherDescription = "Mainly clear",
                    isDay = true,
                    precipitation = 0.0,
                    pressure = 1013.25,
                    cloudCover = 20,
                    uvIndex = 6.0
                ),
                unit = TemperatureUnit.CELSIUS,
                onToggleUnit = {},
                maxTemp = 25.0,
                minTemp = 17.0,
                scene = scene,
                palette = palette,
                precipitationProbability = 20,
                isFavorite = false,
                modifier = Modifier.padding(16.dp)
            )
        }
    }
}
