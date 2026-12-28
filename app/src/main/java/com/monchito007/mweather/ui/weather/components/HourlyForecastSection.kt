package com.monchito007.mweather.ui.weather.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.HourlyForecast
import com.monchito007.mweather.ui.theme.MWeatherTheme
import com.monchito007.mweather.ui.weather.TemperatureUnit
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.orNoData
import com.monchito007.mweather.ui.weather.sky.ChartColors
import com.monchito007.mweather.ui.weather.sky.chartColors
import kotlin.math.roundToInt

/** Height of the drawing of each hour: curve and rain bars. */
private val ChartHeight = 150.dp

/** Part of [ChartHeight] for the rain bars under the temperature curve. */
private val SmallBarsHeight = 36.dp

/** Space between the temperature curve and the tallest rain bar. */
private val BarsGap = 12.dp

/** Length of "2026-11-24T16": date and hour, without the minutes. */
private const val HOUR_LENGTH = 13

/**
 * Chart with every hour the API gives from now on (up to the end of the 7 days), scrolling
 * sideways. The buttons switch between temperature, rain and wind, and tapping an hour shows all
 * its values below. [nowLocal] is the place's local time, used to mark the hour in progress as
 * "Now". [placeKey] identifies the place: a different one starts again from its first hour.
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
    var view by rememberSaveable { mutableStateOf(HourlyView.TEMPERATURE) }
    var tappedTime by rememberSaveable(placeKey) { mutableStateOf<String?>(null) }

    fun isNow(hour: HourlyForecast) = nowLocal != null && hour.time.take(HOUR_LENGTH) == nowLocal.take(HOUR_LENGTH)
    // The tapped hour disappears from the list once it is over: back to the current one.
    val selected = hourlyForecast.find { it.time == tappedTime }
        ?: hourlyForecast.find { isNow(it) }
        ?: hourlyForecast.first()

    val anyRain = remember(hourlyForecast) {
        hourlyForecast.any { (it.precipitation ?: 0.0) > 0.0 || (it.snowfall ?: 0.0) > 0.0 }
    }
    val rain = remember(hourlyForecast) { rainHeights(hourlyForecast) }
    val curve = remember(hourlyForecast, view) {
        when (view) {
            HourlyView.TEMPERATURE -> temperatureHeights(hourlyForecast)
            HourlyView.WIND -> windHeights(hourlyForecast)
            HourlyView.RAIN -> null
        }
    }

    SectionCard(
        icon = Icons.Rounded.Schedule,
        title = stringResource(R.string.hourly_forecast_title),
        trailing = {
            Text(text = stringResource(R.string.next_7_days), style = MaterialTheme.typography.bodySmall)
        },
        modifier = modifier
    ) {
        val colors = chartColors(LocalContentColor.current)
        ViewSelector(view, onSelect = { view = it }, modifier = Modifier.padding(horizontal = 16.dp))
        Legend(view, unit, colors, anyRain, modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp))
        LazyRow(
            state = listState,
            contentPadding = PaddingValues(horizontal = 6.dp),
            modifier = Modifier
                .fillMaxWidth()
                .selectableGroup()
        ) {
            itemsIndexed(hourlyForecast, key = { _, hour -> hour.time }) { index, hour ->
                HourItem(
                    hour = hour,
                    index = index,
                    view = view,
                    curve = curve,
                    rainHeight = rain[index] ?: 0f,
                    anyRain = anyRain,
                    colors = colors,
                    unit = unit,
                    isNow = isNow(hour),
                    isSelected = hour === selected,
                    isHappyMode = isHappyMode,
                    onSelect = { tappedTime = hour.time }
                )
            }
        }
        HorizontalDivider(
            color = MaterialTheme.colorScheme.outlineVariant,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp)
        )
        SelectedHour(
            hour = selected,
            isNow = isNow(selected),
            unit = unit,
            modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 10.dp, bottom = 14.dp)
        )
    }
}

@Composable
private fun ViewSelector(selected: HourlyView, onSelect: (HourlyView) -> Unit, modifier: Modifier = Modifier) {
    val content = LocalContentColor.current
    // Text on the chosen button, which is filled with the content colour.
    val inverse = if (content.luminance() > 0.5f) Color(0xFF10263D) else Color.White
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.secondaryContainer)
            .selectableGroup()
    ) {
        HourlyView.entries.forEach { view ->
            val isSelected = view == selected
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .clip(CircleShape)
                    .background(if (isSelected) content else Color.Transparent)
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(view) })
                    .heightIn(min = 48.dp)
            ) {
                Text(
                    text = stringResource(
                        when (view) {
                            HourlyView.TEMPERATURE -> R.string.hourly_temperature
                            HourlyView.RAIN -> R.string.rain
                            HourlyView.WIND -> R.string.wind
                        }
                    ),
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isSelected) inverse else content,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun Legend(
    view: HourlyView,
    unit: TemperatureUnit,
    colors: ChartColors,
    anyRain: Boolean,
    modifier: Modifier = Modifier
) {
    Row(horizontalArrangement = Arrangement.spacedBy(14.dp), modifier = modifier) {
        when (view) {
            HourlyView.TEMPERATURE -> {
                LegendItem(stringResource(R.string.hourly_legend_temperature, unit.symbol), colors.temperature, isLine = true)
                if (anyRain) LegendItem(stringResource(R.string.hourly_legend_rain), colors.rain, isLine = false)
            }
            HourlyView.RAIN ->
                if (anyRain) {
                    LegendItem(stringResource(R.string.hourly_legend_rain_chance), colors.rain, isLine = false)
                } else {
                    Text(text = stringResource(R.string.hourly_no_rain), style = MaterialTheme.typography.bodySmall)
                }
            HourlyView.WIND -> LegendItem(stringResource(R.string.hourly_legend_wind), colors.wind, isLine = true)
        }
    }
}

@Composable
private fun LegendItem(text: String, color: Color, isLine: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(width = if (isLine) 14.dp else 8.dp, height = if (isLine) 3.dp else 12.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(color)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(text = text, style = MaterialTheme.typography.bodySmall)
    }
}

/** Short weekday and day of month ("Lun 24"). */
@Composable
private fun dayLabel(time: String): String {
    val weekday = WeatherUtils.dayOfWeekIndex(time)?.let { stringArrayResource(R.array.days_of_week_short)[it] }
    return listOfNotNull(weekday, WeatherUtils.dayOfMonth(time)).joinToString(" ")
}

@Composable
private fun hourLabel(time: String, isNow: Boolean): String =
    if (isNow) stringResource(R.string.now) else WeatherUtils.formatHourlyTime(time)

@Composable
private fun HourItem(
    hour: HourlyForecast,
    index: Int,
    view: HourlyView,
    curve: List<Float?>?,
    rainHeight: Float,
    anyRain: Boolean,
    colors: ChartColors,
    unit: TemperatureUnit,
    isNow: Boolean,
    isSelected: Boolean,
    isHappyMode: Boolean,
    onSelect: () -> Unit
) {
    val gridColor = LocalContentColor.current.copy(alpha = 0.22f)
    val startsDay = index > 0 && hour.time.substringAfter("T").startsWith("00")
    // Wider with a large font, so "Mié 24" and "10.5 mm" still fit.
    val width = 56.dp * LocalDensity.current.fontScale.coerceIn(1f, 1.6f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(width)
            .drawBehind {
                if (startsDay) drawLine(gridColor, Offset.Zero, Offset(0f, size.height), strokeWidth = 1.dp.toPx())
            }
            .clip(RoundedCornerShape(16.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.secondaryContainer else Color.Transparent)
            .selectable(selected = isSelected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 5.dp)
    ) {
        // On every hour, so the day is always clear
        Text(text = dayLabel(hour.time).ifEmpty { " " }, style = MaterialTheme.typography.labelSmall, maxLines = 1)
        Text(text = hourLabel(hour.time, isNow), style = MaterialTheme.typography.labelLarge, maxLines = 1)
        Spacer(modifier = Modifier.height(4.dp))
        ColorfulWeatherIcon(
            weatherCode = hour.weatherCode,
            isDay = hour.isDay,
            isHappyMode = isHappyMode,
            modifier = Modifier.size(32.dp)
        )
        when (view) {
            HourlyView.TEMPERATURE -> CurveChart(
                heights = curve.orEmpty(),
                index = index,
                label = unit.formatTemperature(hour.temperature),
                color = colors.temperature,
                gridColor = gridColor,
                showDot = isSelected,
                barHeight = rainHeight.takeIf { anyRain },
                barColor = colors.rain
            )
            HourlyView.WIND -> CurveChart(
                heights = curve.orEmpty(),
                index = index,
                label = hour.windSpeed.orNoData { "${it.roundToInt()}" },
                color = colors.wind,
                gridColor = gridColor,
                showDot = isSelected
            )
            HourlyView.RAIN -> RainChart(hour, rainHeight, colors.rain, gridColor)
        }
        Spacer(modifier = Modifier.height(4.dp))
        HourFooter(hour, view, anyRain, colors)
    }
}

/** What goes under the drawing: rain amount, chance of rain or wind direction. */
@Composable
private fun HourFooter(hour: HourlyForecast, view: HourlyView, anyRain: Boolean, colors: ChartColors) {
    val style = MaterialTheme.typography.labelSmall
    when (view) {
        HourlyView.TEMPERATURE -> PrecipitationAmount(
            rainMm = hour.precipitation.takeIf { anyRain },
            snowCm = hour.snowfall.takeIf { anyRain },
            keepLineWhenDry = true,
            style = style,
            color = LocalContentColor.current
        )
        HourlyView.RAIN -> Text(text = hour.precipitationProbability.orNoData { "$it%" }, style = style)
        HourlyView.WIND -> Row(verticalAlignment = Alignment.CenterVertically) {
            val degrees = hour.windDirection
            if (degrees != null) {
                WindArrow(degrees, size = 13.dp, tint = colors.wind)
                Spacer(modifier = Modifier.width(3.dp))
            }
            Text(text = compassPoint(degrees) ?: " ", style = style)
        }
    }
}

@Composable
private fun compassPoint(degrees: Int?): String? =
    degrees?.let { stringArrayResource(R.array.compass_points_short)[WeatherUtils.compassPointIndex(it)] }

/** Room above a curve or bar for its value, which grows with the font size. */
@Composable
private fun valueSpace(): Dp = with(LocalDensity.current) { 20.sp.toDp() } + 8.dp

/** The hour's piece of the curve with its value on top and, if [barHeight] is given, a rain bar below. */
@Composable
private fun CurveChart(
    heights: List<Float?>,
    index: Int,
    label: String,
    color: Color,
    gridColor: Color,
    showDot: Boolean,
    barHeight: Float? = null,
    barColor: Color = Color.Unspecified
) {
    val height = heights.getOrNull(index)
    val top = valueSpace()
    val floor = if (barHeight == null) ChartHeight else ChartHeight - SmallBarsHeight - BarsGap
    val bottom = floor - 12.dp
    val pointY = bottom - (bottom - top) * (height ?: 0.5f)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChartHeight)
            .drawBehind {
                drawCurve(heights, index, top.toPx(), bottom.toPx(), floor.toPx(), color)
                if (barHeight != null && barHeight > 0f) {
                    drawBar(maxOf(barHeight * SmallBarsHeight.toPx(), 2.dp.toPx()), size.height, barColor)
                }
                drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
                if (showDot && height != null) drawCircle(color, 5.dp.toPx(), Offset(size.width / 2, pointY.toPx()))
            }
    ) {
        ValueAbove(label, pointY - 7.dp)
    }
}

@Composable
private fun RainChart(hour: HourlyForecast, height: Float, color: Color, gridColor: Color) {
    val barHeight = if (height > 0f) maxOf((ChartHeight - valueSpace()) * height, 2.dp) else 0.dp
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(ChartHeight)
            .drawBehind {
                if (height > 0f) drawBar(barHeight.toPx(), size.height, color)
                drawLine(gridColor, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = 1.dp.toPx())
            }
    ) {
        Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.bottomAt(ChartHeight - barHeight - 4.dp)) {
            PrecipitationAmount(
                rainMm = hour.precipitation,
                snowCm = hour.snowfall,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                color = LocalContentColor.current
            )
        }
    }
}

@Composable
private fun ValueAbove(text: String, bottom: Dp) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = Modifier.bottomAt(bottom)
    )
}

/** Full width, with its bottom edge [bottom] below the top of the parent. */
private fun Modifier.bottomAt(bottom: Dp): Modifier = this
    .fillMaxWidth()
    .layout { measurable, constraints ->
        val placeable = measurable.measure(constraints.copy(minHeight = 0))
        layout(placeable.width, placeable.height) {
            placeable.place(0, (bottom.roundToPx() - placeable.height).coerceAtLeast(0))
        }
    }

/** Every value of the chosen hour. */
@Composable
private fun SelectedHour(hour: HourlyForecast, isNow: Boolean, unit: TemperatureUnit, modifier: Modifier = Modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.fillMaxWidth()) {
        Text(
            text = listOf(
                dayLabel(hour.time),
                hourLabel(hour.time, isNow),
                stringResource(WeatherUtils.weatherDescriptionRes(hour.weatherCode))
            ).filter { it.isNotEmpty() }.joinToString(" · "),
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
        )
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            HourValue(
                label = stringResource(R.string.hourly_temperature_short),
                value = unit.formatTemperature(hour.temperature),
                modifier = Modifier.weight(0.7f)
            )
            HourValue(
                label = stringResource(R.string.rain),
                value = rainSummary(hour),
                modifier = Modifier.weight(1.45f)
            )
            HourValue(
                label = stringResource(R.string.wind),
                value = listOfNotNull(
                    hour.windSpeed.orNoData { "${it.roundToInt()} km/h" },
                    compassPoint(hour.windDirection)
                ).joinToString(" "),
                modifier = Modifier.weight(1.3f)
            )
            HourValue(
                label = stringResource(R.string.humidity),
                value = hour.humidity.orNoData { "$it%" },
                modifier = Modifier.weight(1f)
            )
        }
    }
}

/** "65% · 1.2 mm" (or cm of snow), "65%" when the amount is too small, or "No rain". */
@Composable
private fun rainSummary(hour: HourlyForecast): String {
    val locale = LocalConfiguration.current.locales[0]
    val snow = WeatherUtils.formatPrecipitationMm(hour.snowfall, locale)
    val rain = WeatherUtils.formatPrecipitationMm(hour.precipitation, locale)
    val amount = when {
        snow != null -> stringResource(R.string.snowfall_cm, snow)
        rain != null -> stringResource(R.string.precipitation_mm, rain)
        else -> null
    }
    val chance = hour.precipitationProbability
    if (chance == 0 && amount == null) return stringResource(R.string.no_rain)
    return listOfNotNull(chance?.let { "$it%" }, amount).joinToString(" · ").ifEmpty { WeatherUtils.NO_DATA }
}

@Composable
private fun HourValue(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(text = value, style = MaterialTheme.typography.labelLarge)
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
