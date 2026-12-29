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
 * Colours of one sky: from [top] to [bottom] (the horizon), the [content] (text and icons) on it,
 * the translucent [card] on top, the [accent] for rain and range bars, and the clouds where the
 * light reaches them and where it doesn't.
 */
data class SkyPalette(
    val top: Color,
    val bottom: Color,
    val card: Color,
    val accent: Color,
    val cloudLit: Color,
    val cloudShade: Color,
    val content: Color = Color.White
)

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

private val DayCard = Color(0xFF0E1420).copy(alpha = 0.64f)
private val TwilightCard = Color(0xFF2D1234).copy(alpha = 0.62f)
private val NightCard = Color.White.copy(alpha = 0.10f)

/** For the nights with pale clouds or fog, where a light card would leave its text too faint. */
private val DarkNightCard = Color(0xFF0A1428).copy(alpha = 0.42f)

private fun sky(top: Long, bottom: Long, lit: Long, shade: Long, accent: Long, card: Color = DayCard) =
    SkyPalette(Color(top), Color(bottom), card, Color(accent), Color(lit), Color(shade))

/** Colours for [scene]. In the app's dark mode ([darkTheme]) every sky is the same one, dimmer. */
fun skyPalette(scene: SkyScene, darkTheme: Boolean): SkyPalette {
    val palette = when (scene.phase) {
        SkyPhase.TWILIGHT -> twilightPalette(scene.kind)
        SkyPhase.NIGHT -> nightPalette(scene.kind)
        SkyPhase.DAY -> dayPalette(scene.kind)
    }
    if (!darkTheme) return palette
    return palette.copy(
        top = lerp(palette.top, Color.Black, 0.25f),
        bottom = lerp(palette.bottom, Color.Black, 0.25f),
        cloudLit = lerp(palette.cloudLit, Color.Black, 0.25f),
        cloudShade = lerp(palette.cloudShade, Color.Black, 0.25f)
    )
}

private fun dayPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> sky(0xFF1F63AD, 0xFF9CC8E8, 0xFFFFFFFF, 0xFFA9BCCD, 0xFFE0F1FF)
    SkyKind.PARTLY_CLOUDY -> sky(0xFF2467AD, 0xFFA3CAE5, 0xFFFFFFFF, 0xFF8EA4B8, 0xFFE0F1FF)
    SkyKind.CLOUDY -> sky(0xFF6F8291, 0xFFA9B6C0, 0xFFC3CCD3, 0xFF66747F, 0xFFE0F1FF)
    SkyKind.FOG -> sky(0xFF8B979D, 0xFFA9B1B4, 0xFFC6CCCD, 0xFF8A9599, 0xFFE0F1FF)
    SkyKind.DRIZZLE -> sky(0xFF5C6C78, 0xFF8B99A3, 0xFFA0ADB6, 0xFF53616C, 0xFFE0F1FF)
    SkyKind.RAIN -> sky(0xFF3F4C57, 0xFF6B7883, 0xFF87949E, 0xFF38444E, 0xFFE0F1FF)
    SkyKind.FREEZING_RAIN -> sky(0xFF476070, 0xFF7F97A5, 0xFFA3B8C4, 0xFF435967, 0xFFE0F1FF)
    SkyKind.SNOW -> sky(0xFF74879A, 0xFFB0BDC9, 0xFFC9D3DC, 0xFF75869A, 0xFFE0F1FF)
    SkyKind.STORM -> sky(0xFF20242F, 0xFF4D5260, 0xFF6A7080, 0xFF1B1E29, 0xFFFFDD7A)
    SkyKind.HAIL -> sky(0xFF35424C, 0xFF687680, 0xFF8B98A1, 0xFF303B44, 0xFFE0F1FF)
}

private fun nightPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> sky(0xFF040817, 0xFF1B2A4D, 0xFF46526E, 0xFF141B2E, 0xFFE0F1FF, NightCard)
    SkyKind.PARTLY_CLOUDY -> sky(0xFF050A19, 0xFF1C2946, 0xFF59657F, 0xFF10172A, 0xFFE0F1FF, DarkNightCard)
    SkyKind.CLOUDY -> sky(0xFF0A0F19, 0xFF232C3B, 0xFF3C4657, 0xFF0D121C, 0xFFE0F1FF, NightCard)
    SkyKind.FOG -> sky(0xFF141A22, 0xFF2F3842, 0xFF4C565F, 0xFF1B222A, 0xFFE0F1FF, DarkNightCard)
    SkyKind.DRIZZLE -> sky(0xFF0A1018, 0xFF222D3A, 0xFF38444F, 0xFF0C131B, 0xFFE0F1FF, NightCard)
    SkyKind.RAIN -> sky(0xFF070C13, 0xFF1B2632, 0xFF303C48, 0xFF090E15, 0xFFE0F1FF, NightCard)
    SkyKind.FREEZING_RAIN -> sky(0xFF09131C, 0xFF233644, 0xFF3B5160, 0xFF0C161E, 0xFFE0F1FF, NightCard)
    SkyKind.SNOW -> sky(0xFF101A2B, 0xFF36465C, 0xFF54637A, 0xFF172235, 0xFFE0F1FF, DarkNightCard)
    SkyKind.STORM -> sky(0xFF06060D, 0xFF1D1C2D, 0xFF312F45, 0xFF08080F, 0xFFFFDD7A, NightCard)
    SkyKind.HAIL -> sky(0xFF090E15, 0xFF212C37, 0xFF3A4652, 0xFF0B1118, 0xFFE0F1FF, NightCard)
}

/** Only the clear and the partly cloudy skies have a twilight (see [skyScene]). */
private fun twilightPalette(kind: SkyKind): SkyPalette = when (kind) {
    SkyKind.CLEAR -> sky(0xFF2B3D70, 0xFFF09A5B, 0xFFFFC08A, 0xFF7B4F6B, 0xFFFFD9AE, TwilightCard)
    else -> sky(0xFF2C3A69, 0xFFEE8F55, 0xFFFFB27A, 0xFF6A4564, 0xFFFFD9AE, TwilightCard)
}
