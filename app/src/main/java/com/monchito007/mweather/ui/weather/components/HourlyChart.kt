package com.monchito007.mweather.ui.weather.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.unit.dp
import com.monchito007.mweather.domain.model.HourlyForecast

/** What the hourly chart shows. */
enum class HourlyView { TEMPERATURE, RAIN, WIND }

/** Below these, a nearly flat day or a drizzle would look like a big change or a downpour. */
private const val MIN_TEMPERATURE_SPAN = 6.0
private const val MIN_WIND_TOP = 20.0
private const val MIN_RAIN_TOP = 2.0

/** Height of each hour in the chart, from 0 (bottom) to 1 (top), or null when it has no value. */
fun temperatureHeights(hours: List<HourlyForecast>): List<Float?> {
    val values = hours.mapNotNull { it.temperature }
    if (values.isEmpty()) return hours.map { null }
    val low = values.min()
    val high = values.max()
    val span = maxOf(high - low, MIN_TEMPERATURE_SPAN)
    val bottom = (low + high - span) / 2
    return hours.map { hour -> hour.temperature?.let { ((it - bottom) / span).toFloat() } }
}

fun windHeights(hours: List<HourlyForecast>): List<Float?> = heightsFromZero(hours.map { it.windSpeed }, MIN_WIND_TOP)

fun rainHeights(hours: List<HourlyForecast>): List<Float?> =
    heightsFromZero(hours.map { it.precipitation }, MIN_RAIN_TOP)

private fun heightsFromZero(values: List<Double?>, minTop: Double): List<Float?> {
    val top = maxOf(values.filterNotNull().maxOrNull() ?: 0.0, minTop)
    return values.map { value -> value?.let { (it / top).toFloat().coerceIn(0f, 1f) } }
}

/**
 * Heights of the two control points of the curve from [from] to [to]. They follow the hours around
 * ([before] and [after]) but never leave the two values, so the curve shows no false highs or lows.
 */
fun curveControls(before: Float?, from: Float, to: Float, after: Float?): Pair<Float, Float> {
    val range = minOf(from, to)..maxOf(from, to)
    val first = from + (to - (before ?: from)) / 6
    val second = to - ((after ?: to) - from) / 6
    return first.coerceIn(range) to second.coerceIn(range)
}

/**
 * The part of the curve that crosses the hour at [index], from its left edge to its right one:
 * put side by side, the hours form the whole curve. Hours without a value leave a gap.
 * The curve goes between [top] and [bottom] px, and its shade reaches [floor].
 */
fun DrawScope.drawCurve(heights: List<Float?>, index: Int, top: Float, bottom: Float, floor: Float, color: Color) {
    fun x(i: Int) = (i - index + 0.5f) * size.width
    fun y(height: Float) = bottom - height * (bottom - top)

    clipRect {
        for (start in index - 1..index) {
            val from = heights.getOrNull(start) ?: continue
            val to = heights.getOrNull(start + 1) ?: continue
            val (first, second) = curveControls(heights.getOrNull(start - 1), from, to, heights.getOrNull(start + 2))
            val third = size.width / 3
            val curve = Path().apply {
                moveTo(x(start), y(from))
                cubicTo(x(start) + third, y(first), x(start + 1) - third, y(second), x(start + 1), y(to))
            }
            val shade = Path().apply {
                addPath(curve)
                lineTo(x(start + 1), floor)
                lineTo(x(start), floor)
                close()
            }
            drawPath(shade, color.copy(alpha = 0.12f))
            drawPath(curve, color, style = Stroke(2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
        }
    }
}

/** A bar [height] px tall standing on [baseline], rounded only at the top. */
fun DrawScope.drawBar(height: Float, baseline: Float, color: Color) {
    val width = 22.dp.toPx()
    val radius = CornerRadius(minOf(4.dp.toPx(), height))
    val left = (size.width - width) / 2
    val bar = Path().apply {
        addRoundRect(
            RoundRect(
                rect = Rect(Offset(left, baseline - height), Size(width, height)),
                topLeft = radius,
                topRight = radius
            )
        )
    }
    drawPath(bar, color)
}
