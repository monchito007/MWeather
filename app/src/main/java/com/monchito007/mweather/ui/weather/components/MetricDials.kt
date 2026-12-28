package com.monchito007.mweather.ui.weather.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.R
import com.monchito007.mweather.domain.model.CurrentWeather
import com.monchito007.mweather.domain.model.DailyForecast
import com.monchito007.mweather.ui.weather.PhoneHeading
import com.monchito007.mweather.ui.weather.WeatherUtils
import com.monchito007.mweather.ui.weather.orNoData
import com.monchito007.mweather.ui.weather.sky.chartColors
import com.monchito007.mweather.ui.weather.sky.uvColors
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/** The dials are drawn on a square this many units wide and scaled to the card. */
private const val DIAL_UNITS = 140f

/** Point at [degrees] clockwise from the top, [radius] away from the middle. */
private fun DrawScope.onDial(degrees: Float, radius: Float): Offset {
    val angle = degrees * PI.toFloat() / 180f
    return center + Offset(sin(angle), -cos(angle)) * radius
}

/** Card with a round dial and two lines of text below. */
@Composable
private fun DialCard(
    icon: ImageVector,
    title: String,
    mainText: String,
    extraText: String?,
    modifier: Modifier = Modifier,
    dial: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            MetricTitle(icon, title)
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(vertical = 10.dp)
                    .widthIn(max = 150.dp)
                    .fillMaxWidth()
                    .aspectRatio(1f)
            ) { dial() }
            Text(text = mainText, style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium))
            if (extraText != null) Text(text = extraText, style = MaterialTheme.typography.bodySmall)
        }
    }
}

/** Text size inside a dial: follows the user's font size only as far as the dial has room. */
@Composable
private fun dialTextSize(size: Dp): TextUnit =
    with(LocalDensity.current) { (size * fontScale.coerceIn(0.85f, 1.2f)).toSp() }

/** The big figure in the middle of a dial, with a small text under it. */
@Composable
private fun DialValue(value: String, caption: String, size: Dp) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(text = value, fontSize = dialTextSize(size), lineHeight = dialTextSize(size), fontWeight = FontWeight.Bold)
        Text(text = caption, fontSize = dialTextSize(12.dp), lineHeight = dialTextSize(15.dp), fontWeight = FontWeight.Medium)
    }
}

/**
 * Compass with an arrow from where the wind comes to where it blows. With a [heading] it turns with
 * the phone, so its points are the real ones; the mark at the top is where the phone points.
 * Without it, north stays at the top.
 */
@Composable
fun WindCard(weather: CurrentWeather, icon: ImageVector, heading: PhoneHeading, modifier: Modifier = Modifier) {
    val content = LocalContentColor.current
    val points = stringArrayResource(R.array.compass_points_short)
    val direction = weather.windDirection
    val description = direction?.let {
        stringResource(R.string.wind_from, stringArrayResource(R.array.compass_points)[WeatherUtils.compassPointIndex(it)])
    }
    DialCard(
        icon = icon,
        title = stringResource(R.string.wind_speed),
        mainText = direction.orNoData {
            stringResource(R.string.wind_from_degrees, points[WeatherUtils.compassPointIndex(it)], it)
        },
        extraText = listOfNotNull(
            weather.windGusts?.let { stringResource(R.string.wind_gusts, "$it") },
            if (heading.needsCalibration) stringResource(R.string.compass_calibrate) else null
        ).joinToString("\n").ifEmpty { null },
        modifier = modifier
    ) {
        val onCard = MaterialTheme.colorScheme.onSurface
        val arrowColor = chartColors(content).wind
        val measurer = rememberTextMeasurer()
        val letterSize = dialTextSize(12.dp)
        val letters = remember(points, letterSize, onCard) {
            // N, E, S and O/W are every other compass point
            points.filterIndexed { i, _ -> i % 2 == 0 }.mapIndexed { i, letter ->
                measurer.measure(
                    letter,
                    TextStyle(
                        color = onCard,
                        fontSize = letterSize,
                        fontWeight = if (i == 0) FontWeight.ExtraBold else FontWeight.Medium
                    )
                )
            }
        }
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .semantics { if (description != null) contentDescription = description }
        ) {
            val unit = size.width / DIAL_UNITS
            val phone = heading.degrees
            val north = -(phone ?: 0f)
            val grid = onCard.copy(alpha = 0.34f)

            drawCircle(grid, 66 * unit, style = Stroke(1.5f * unit))
            for (angle in 0 until 360 step 15) {
                if (angle % 90 == 0) continue
                val inner = if (angle % 45 == 0) 54 else 57
                drawLine(grid, onDial(north + angle, 62 * unit), onDial(north + angle, inner * unit), 1.5f * unit)
            }
            letters.forEachIndexed { i, letter ->
                val middle = Offset(letter.size.width / 2f, letter.size.height / 2f)
                drawText(letter, topLeft = onDial(north + i * 90, 56 * unit) - middle)
            }
            if (phone != null) {
                drawLine(onCard, onDial(0f, 69 * unit), onDial(0f, 63 * unit), 3.5f * unit, StrokeCap.Round)
            }
            if (direction != null) drawWindArrow(north + direction, unit, arrowColor)
        }
        DialValue(value = weather.windSpeed.orNoData { "$it" }, caption = "km/h", size = 19.dp)
    }
}

/** Broken in the middle, where the speed is written. */
private fun DrawScope.drawWindArrow(from: Float, unit: Float, color: Color) {
    val to = from + 180
    drawCircle(color, 4 * unit, onDial(from, 45 * unit))
    drawLine(color, onDial(from, 45 * unit), onDial(from, 31 * unit), 4 * unit, StrokeCap.Round)
    drawLine(color, onDial(to, 31 * unit), onDial(to, 38 * unit), 4 * unit, StrokeCap.Round)
    val head = Path().apply {
        val tip = onDial(to, 48 * unit)
        val left = onDial(to - 13, 37 * unit)
        val right = onDial(to + 13, 37 * unit)
        moveTo(tip.x, tip.y)
        lineTo(left.x, left.y)
        lineTo(right.x, right.y)
        close()
    }
    drawPath(head, color, style = Fill)
    drawPath(head, color, style = Stroke(2 * unit, join = StrokeJoin.Round))
}

/** Where each UV level starts, as in [WeatherUtils.uvIndexDescriptionRes], and the end of the scale. */
private val UvLevels = listOf(0f, 3f, 6f, 8f, 11f, 12f)

/** The scale is open at the bottom: it goes from this angle on the left to the same on the right. */
private const val UV_HALF_ANGLE = 125f

private fun uvAngle(uv: Float): Float =
    -UV_HALF_ANGLE + 2 * UV_HALF_ANGLE * (uv / UvLevels.last()).coerceIn(0f, 1f)

/** Scale with the five UV levels: the circle is the current value and the short line today's maximum. */
@Composable
fun UvCard(uv: Double?, maxToday: Double?, icon: ImageVector, modifier: Modifier = Modifier) {
    DialCard(
        icon = icon,
        title = stringResource(R.string.uv_index),
        mainText = stringResource(R.string.uv_max_today, maxToday.orNoData { "$it" }),
        extraText = maxToday?.let { stringResource(WeatherUtils.uvIndexDescriptionRes(it)) },
        modifier = modifier
    ) {
        val content = LocalContentColor.current
        val colors = uvColors(content)
        val ring = MaterialTheme.colorScheme.background
        Canvas(modifier = Modifier.fillMaxSize()) {
            val unit = size.width / DIAL_UNITS
            val radius = 58 * unit
            colors.forEachIndexed { i, color ->
                val start = uvAngle(UvLevels[i]) + if (i > 0) 1.5f else 0f
                val end = uvAngle(UvLevels[i + 1]) - if (i < colors.lastIndex) 1.5f else 0f
                drawArc(
                    color = color,
                    startAngle = start - 90,
                    sweepAngle = end - start,
                    useCenter = false,
                    topLeft = center - Offset(radius, radius),
                    size = Size(radius * 2, radius * 2),
                    style = Stroke(12 * unit)
                )
            }
            if (maxToday != null) {
                val angle = uvAngle(maxToday.toFloat())
                drawLine(content, onDial(angle, 48 * unit), onDial(angle, 42 * unit), 2.5f * unit, StrokeCap.Round)
            }
            if (uv != null) {
                val level = UvLevels.drop(1).dropLast(1).count { uv >= it }
                val at = onDial(uvAngle(uv.toFloat()), radius)
                drawCircle(ring, 10.5f * unit, at)
                drawCircle(colors[level], 7.5f * unit, at)
            }
        }
        DialValue(
            value = uv.orNoData { "$it" },
            caption = uv?.let { stringResource(WeatherUtils.uvIndexDescriptionRes(it)) }.orEmpty(),
            size = 27.dp
        )
    }
}

/**
 * Height of the sun at [minute] of the day: 0 on the horizon, up to 1 at midday and down to -1 in
 * the middle of the night. [sunrise] and [sunset] are minutes of the same day.
 */
fun sunHeight(minute: Int, sunrise: Int, sunset: Int): Float {
    val day = sunset - sunrise
    if (minute in sunrise..sunset) return if (day == 0) 0f else sin(PI * (minute - sunrise) / day).toFloat()
    val sinceSunset = (minute - sunset + MINUTES_IN_DAY) % MINUTES_IN_DAY
    return -sin(PI * sinceSunset / (MINUTES_IN_DAY - day)).toFloat()
}

private const val MINUTES_IN_DAY = 24 * 60

/** The sun's way through today, above and below the horizon, with sunrise, sunset and hours of light. */
@Composable
fun SunCard(today: DailyForecast, tomorrow: DailyForecast?, nowLocal: String?, modifier: Modifier = Modifier) {
    val daylight = WeatherUtils.daylightMinutes(today.sunrise, today.sunset)
    Surface(
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                MetricTitle(Icons.Rounded.WbTwilight, stringResource(R.string.sun), Modifier.weight(1f))
                if (daylight != null) {
                    Text(
                        text = stringResource(R.string.daylight_duration, daylight / 60, daylight % 60),
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium)
                    )
                }
            }
            val sunrise = today.sunrise?.let { WeatherUtils.minuteOfDay(it) }
            val sunset = today.sunset?.let { WeatherUtils.minuteOfDay(it) }
            // Without daylight there is no arc: far north, the sun may set after midnight
            if (daylight != null && sunrise != null && sunset != null) {
                SunPath(sunrise, sunset, now = nowLocal?.let { WeatherUtils.minuteOfDay(it) })
            }
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom,
                modifier = Modifier.fillMaxWidth()
            ) {
                SunTime(stringResource(R.string.sunrise), today.sunrise, Alignment.Start)
                WeatherUtils.daylightChange(today, tomorrow)?.let {
                    Text(
                        text = stringResource(R.string.daylight_change, it),
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .padding(horizontal = 8.dp)
                    )
                }
                SunTime(stringResource(R.string.sunset), today.sunset, Alignment.End)
            }
        }
    }
}

@Composable
private fun SunTime(label: String, time: String?, alignment: Alignment.Horizontal) {
    Column(horizontalAlignment = alignment) {
        Text(text = label, style = MaterialTheme.typography.bodySmall)
        Text(
            text = time.orNoData { WeatherUtils.formatHourlyTime(it) },
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold)
        )
    }
}

@Composable
private fun SunPath(sunrise: Int, sunset: Int, now: Int?) {
    val content = LocalContentColor.current
    val color = chartColors(content).temperature
    val night = MaterialTheme.colorScheme.background
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(122.dp)
    ) {
        val horizon = 92.dp.toPx()
        fun point(minute: Int): Offset {
            val height = sunHeight(minute, sunrise, sunset)
            val reach = if (height > 0) 74.dp.toPx() else 24.dp.toPx()
            return Offset(size.width * minute / MINUTES_IN_DAY, horizon - height * reach)
        }
        fun way(from: Int, to: Int) = Path().apply {
            val start = point(from)
            moveTo(start.x, start.y)
            for (minute in (from + 10) until to step 10) point(minute).let { lineTo(it.x, it.y) }
            point(to).let { lineTo(it.x, it.y) }
        }

        drawPath(way(0, MINUTES_IN_DAY), content.copy(alpha = 0.34f), style = Stroke(2.dp.toPx()))
        if (now != null && now > sunrise) {
            val until = minOf(now, sunset)
            val past = way(sunrise, until)
            val shade = Path().apply {
                addPath(past)
                lineTo(point(until).x, horizon)
                lineTo(point(sunrise).x, horizon)
                close()
            }
            drawPath(shade, color.copy(alpha = 0.2f))
            drawPath(past, color, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
        drawLine(content.copy(alpha = 0.5f), Offset(0f, horizon), Offset(size.width, horizon), 1.dp.toPx())
        for (event in listOf(sunrise, sunset)) drawCircle(content, 3.5.dp.toPx(), point(event).copy(y = horizon))
        if (now != null) {
            val at = point(now)
            if (now in sunrise..sunset) {
                drawCircle(SunYellow.copy(alpha = 0.3f), 17.dp.toPx(), at)
                drawCircle(SunYellow, 10.dp.toPx(), at)
                drawCircle(color, 10.dp.toPx(), at, style = Stroke(1.5.dp.toPx()))
            } else {
                drawCircle(night, 8.dp.toPx(), at)
                drawCircle(content, 8.dp.toPx(), at, style = Stroke(2.dp.toPx()))
            }
        }
    }
}

private val SunYellow = Color(0xFFFFC928)
