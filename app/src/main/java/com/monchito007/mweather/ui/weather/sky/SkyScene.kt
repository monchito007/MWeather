package com.monchito007.mweather.ui.weather.sky

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import com.monchito007.mweather.domain.model.Weather
import com.monchito007.mweather.ui.weather.WeatherUtils

enum class SkyKind { CLEAR, PARTLY_CLOUDY, CLOUDY, FOG, DRIZZLE, RAIN, FREEZING_RAIN, SNOW, STORM, HAIL }

enum class SkyPhase { DAY, TWILIGHT, NIGHT }

/** What the background shows. [intensity] goes from 1 (light) to 3 (heavy) and only matters for rain. */
data class SkyScene(val kind: SkyKind, val phase: SkyPhase, val intensity: Int = 2)

/**
 * Colours of one sky: a vertical gradient from [top] to [bottom], the [content] (text and icons)
 * that reads well on it, the translucent [card] on top, the [accent] for rain and range bars, and
 * the two clouds of the drawing.
 */
data class SkyPalette(
    val top: Color,
    val bottom: Color,
    val content: Color,
    val card: Color,
    val accent: Color,
    val cloudBack: Color,
    val cloudFront: Color
) {
    /** True when dark text is used, so the status bar icons must be dark too. */
    val isLight: Boolean get() = content != Color.White
}

/** Colours of the hourly chart. Only for lines and bars: its texts use the sky's content colour. */
data class ChartColors(val temperature: Color, val rain: Color, val wind: Color)

private val ChartOnLight = ChartColors(Color(0xFFB4500B), Color(0xFF0B5CAD), Color(0xFF0E6B5A))
private val ChartOnDark = ChartColors(Color(0xFFF0A04B), Color(0xFF6DB8F0), Color(0xFF8FE3CF))

/** The chart colours that stand out where text is drawn in [content]. */
fun chartColors(content: Color): ChartColors = if (content.luminance() > 0.5f) ChartOnDark else ChartOnLight

private val UvOnLight = listOf(0xFF3E9A2F, 0xFFD9A400, 0xFFE06A00, 0xFFC9252D, 0xFF7A4FD0).map { Color(it) }
private val UvOnDark = listOf(0xFF5DBB4A, 0xFFF2C81B, 0xFFF58A1F, 0xFFEC5A52, 0xFFB08CF5).map { Color(it) }

/** Colours of the five UV levels, from low to extreme, where text is drawn in [content]. */
fun uvColors(content: Color): List<Color> = if (content.luminance() > 0.5f) UvOnDark else UvOnLight

/** Sunrise and sunset colours last from this long before to this long after the event. */
private const val TWILIGHT_MINUTES = 40

/** The sky of this weather at [nowLocal], the place's local time ("2026-11-24T16:05"). */
fun Weather.skyScene(nowLocal: String): SkyScene {
    val code = current.weatherCode
    val kind = when (code) {
        0, 1 -> SkyKind.CLEAR
        2 -> SkyKind.PARTLY_CLOUDY
        45, 48 -> SkyKind.FOG
        51, 53, 55 -> SkyKind.DRIZZLE
        56, 57, 66, 67 -> SkyKind.FREEZING_RAIN
        61, 63, 65, 80, 81, 82 -> SkyKind.RAIN
        71, 73, 75, 77, 85, 86 -> SkyKind.SNOW
        95 -> SkyKind.STORM
        96, 99 -> SkyKind.HAIL
        else -> SkyKind.CLOUDY // also unknown codes: neutral, like the icons
    }
    val intensity = when (code) {
        61, 80 -> 1
        65, 82 -> 3
        else -> 2
    }
    // Only a mostly clear sky takes on the colours of the sunrise or sunset.
    val sunIsLow = (kind == SkyKind.CLEAR || kind == SkyKind.PARTLY_CLOUDY) && daily.any { day ->
        listOfNotNull(day.sunrise, day.sunset).any { event ->
            val minutes = WeatherUtils.minutesBetween(nowLocal, event)
            minutes != null && minutes in -TWILIGHT_MINUTES..TWILIGHT_MINUTES
        }
    }
    val phase = when {
        sunIsLow -> SkyPhase.TWILIGHT
        current.isDay -> SkyPhase.DAY
        else -> SkyPhase.NIGHT
    }
    return SkyScene(kind, phase, intensity)
}

private val Ink = Color(0xFF10263D)
private val LightCard = Color.White.copy(alpha = 0.64f)
private val DarkCard = Color(0xFF0E1420).copy(alpha = 0.50f)
private val NightCard = Color.White.copy(alpha = 0.10f)

private fun lightSky(top: Long, bottom: Long, accent: Long, back: Long, front: Long) =
    SkyPalette(Color(top), Color(bottom), Ink, LightCard, Color(accent), Color(back), Color(front))

private fun darkSky(top: Long, bottom: Long, accent: Long, back: Long, front: Long, card: Color = DarkCard) =
    SkyPalette(Color(top), Color(bottom), Color.White, card, Color(accent), Color(back), Color(front))

/**
 * Colours for [scene]. In the app's dark mode ([darkTheme]) every sky keeps its character but is
 * dimmer, and the ones that are light by day switch to white text.
 */
fun skyPalette(scene: SkyScene, darkTheme: Boolean): SkyPalette {
    val palette = when (scene.phase) {
        SkyPhase.TWILIGHT -> darkSky(
            0xFF3B2A63, 0xFFB0523F, 0xFFFFD3A1, 0xFF8A4F7D, 0xFF7C3F6B,
            card = Color(0xFF2D1234).copy(alpha = 0.58f)
        )
        SkyPhase.NIGHT -> nightPalette(scene.kind)
        SkyPhase.DAY -> if (darkTheme) dimDayPalette(scene.kind) else dayPalette(scene.kind)
    }
    if (!darkTheme) return palette
    return palette.copy(
        top = lerp(palette.top, Color.Black, 0.25f),
        bottom = lerp(palette.bottom, Color.Black, 0.25f),
        cloudBack = lerp(palette.cloudBack, Color.Black, 0.25f),
        cloudFront = lerp(palette.cloudFront, Color.Black, 0.25f)
    )
}

private fun dayPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> lightSky(0xFF6DB8F2, 0xFFD8EEFB, 0xFF0B4F95, 0xFFFFFFFF, 0xFFFFFFFF)
    SkyKind.PARTLY_CLOUDY -> lightSky(0xFF7DBBE8, 0xFFD3E8F6, 0xFF0B4F95, 0xFFFFFFFF, 0xFFFFFFFF)
    SkyKind.CLOUDY -> lightSky(0xFF9DB0C0, 0xFFD2DDE6, 0xFF0B4F8F, 0xFF7F95A8, 0xFFE4EBF1)
    SkyKind.FOG -> lightSky(0xFFA7B0B5, 0xFFDADFE1, 0xFF0B4F8F, 0xFFFFFFFF, 0xFFFFFFFF)
    SkyKind.SNOW -> lightSky(0xFF9AB3C9, 0xFFDCE7F0, 0xFF0B4F8F, 0xFF7890A6, 0xFFD5E0EA)
    SkyKind.DRIZZLE -> darkSky(0xFF465C6C, 0xFF5E7384, 0xFFB5E0FF, 0xFF7A90A1, 0xFFA9BAC7)
    SkyKind.RAIN -> darkSky(0xFF36434F, 0xFF566878, 0xFFA9DBFF, 0xFF5C6E80, 0xFF8497A8)
    SkyKind.FREEZING_RAIN -> darkSky(0xFF2E4859, 0xFF4B6C82, 0xFFC2ECFF, 0xFF55788E, 0xFF8FB0C3)
    SkyKind.STORM -> darkSky(0xFF1D2033, 0xFF46476A, 0xFFFFDD7A, 0xFF3A3D5A, 0xFF5C6080)
    SkyKind.HAIL -> darkSky(0xFF25333D, 0xFF4B6070, 0xFFBFE8FF, 0xFF42535F, 0xFF6B7F8D)
}

/** Dark-mode version of the day skies that are light; the others are already dark. */
private fun dimDayPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> darkSky(0xFF1F5688, 0xFF3A78A8, 0xFFBFE0FF, 0xFFC5D5E2, 0xFFC5D5E2)
    SkyKind.PARTLY_CLOUDY -> darkSky(0xFF28557C, 0xFF45759A, 0xFFBFE0FF, 0xFFC5D5E2, 0xFFC5D5E2)
    SkyKind.CLOUDY -> darkSky(0xFF43525F, 0xFF647685, 0xFFC4E0FA, 0xFF5C6E7D, 0xFF93A4B2)
    SkyKind.FOG -> darkSky(0xFF4B5459, 0xFF6C767B, 0xFFD3E6F2, 0xFFC9D0D4, 0xFFC9D0D4)
    SkyKind.SNOW -> darkSky(0xFF3E566F, 0xFF5E7A94, 0xFFCFE6FF, 0xFF58718A, 0xFF91A8BD)
    else -> dayPalette(kind)
}

private fun nightPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> darkSky(0xFF0A1029, 0xFF2A3768, 0xFFC9D6FF, 0xFF36415A, 0xFF46526A, NightCard)
    SkyKind.PARTLY_CLOUDY, SkyKind.CLOUDY, SkyKind.FOG ->
        darkSky(0xFF10151F, 0xFF303A4D, 0xFFC9D6FF, 0xFF36415A, 0xFF46526A, NightCard)
    SkyKind.DRIZZLE, SkyKind.RAIN, SkyKind.FREEZING_RAIN ->
        darkSky(0xFF0A131F, 0xFF263D54, 0xFFA9DBFF, 0xFF22344A, 0xFF3B5069, NightCard)
    SkyKind.STORM, SkyKind.HAIL ->
        darkSky(0xFF0D0A1B, 0xFF352D55, 0xFFFFDD7A, 0xFF241F40, 0xFF433C66, NightCard)
    SkyKind.SNOW -> darkSky(
        0xFF16223A, 0xFF435A7A, 0xFFCFE6FF, 0xFF33476A, 0xFF5D7396,
        card = Color(0xFF0A1428).copy(alpha = 0.42f)
    )
}
