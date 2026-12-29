package com.monchito007.mweather.ui.weather.sky

import androidx.compose.ui.graphics.Color

/**
 * What the sky shader (res/raw/sky_fragment.glsl) draws for one scene. Every value but the colours
 * and the sun's position goes from 0 (none) to 1 (all of it).
 */
data class SkyLook(
    val palette: SkyPalette,
    val sunColor: Color,
    /** Middle of the sun or moon: x from the centre of the screen and y from the bottom, in screen heights. */
    val sunX: Float,
    val sunY: Float,
    val cover: Float,
    val sun: Float,
    val moon: Float,
    val stars: Float,
    val rain: Float,
    val snow: Float,
    val hail: Float,
    val fog: Float,
    val storm: Float,
    val frost: Float,
    val glassDrops: Float,
    val overcast: Float
) {
    /** Things that fall need every frame; clouds and stars are slow enough for half of them. */
    val isFast: Boolean get() = rain > 0f || snow > 0f || hail > 0f

    /** The uniforms in the order of [SkyUniforms]. */
    fun toUniforms(): FloatArray = floatArrayOf(
        palette.top.red, palette.top.green, palette.top.blue,
        palette.bottom.red, palette.bottom.green, palette.bottom.blue,
        palette.cloudLit.red, palette.cloudLit.green, palette.cloudLit.blue,
        palette.cloudShade.red, palette.cloudShade.green, palette.cloudShade.blue,
        sunColor.red, sunColor.green, sunColor.blue,
        sunX, sunY, SUN_RADIUS,
        cover, sun, moon, stars,
        rain, snow, hail, fog,
        storm, frost, glassDrops, overcast
    )
}

private const val SUN_RADIUS = 0.032f

/** Names in the shader and how many numbers each one takes, in the order of [SkyLook.toUniforms]. */
val SkyUniforms = listOf(
    "top" to 3, "hor" to 3, "lit" to 3, "sha" to 3, "sunC" to 3, "sunP" to 3, "A" to 4, "B" to 4, "C" to 4
)

fun skyLook(scene: SkyScene, darkTheme: Boolean): SkyLook {
    val kind = scene.kind
    val night = scene.phase == SkyPhase.NIGHT
    val twilight = scene.phase == SkyPhase.TWILIGHT
    val isOpen = kind == SkyKind.CLEAR || kind == SkyKind.PARTLY_CLOUDY
    val veiled = if (kind == SkyKind.FOG) 0.6f else 0f // a pale disc behind the fog
    val rain = when (kind) {
        SkyKind.DRIZZLE -> 0.2f
        SkyKind.RAIN -> when (scene.intensity) {
            1 -> 0.4f
            3 -> 1f
            else -> 0.68f
        }
        SkyKind.FREEZING_RAIN -> 0.5f
        SkyKind.STORM -> 0.75f
        SkyKind.HAIL -> 0.3f
        else -> 0f
    }
    fun only(condition: Boolean) = if (condition) 1f else 0f
    return SkyLook(
        palette = skyPalette(scene, darkTheme),
        sunColor = if (twilight) Color(0xFFFF9A4A) else Color(0xFFFFF0CC),
        sunX = if (twilight) 0.13f else 0.115f,
        sunY = if (twilight) 0.66f else 0.74f,
        cover = when (kind) {
            SkyKind.CLEAR -> 0.1f
            SkyKind.PARTLY_CLOUDY -> 0.65f
            SkyKind.FOG -> 0.6f
            SkyKind.CLOUDY, SkyKind.DRIZZLE, SkyKind.FREEZING_RAIN, SkyKind.SNOW -> 0.95f
            SkyKind.RAIN, SkyKind.STORM, SkyKind.HAIL -> 1f
        },
        sun = if (night) 0f else if (isOpen) 1f else veiled,
        moon = if (!night) 0f else if (isOpen) 1f else veiled,
        stars = if (!night) 0f else if (kind == SkyKind.CLEAR) 1f else if (isOpen) 0.7f else 0f,
        rain = rain,
        snow = only(kind == SkyKind.SNOW),
        hail = only(kind == SkyKind.HAIL),
        fog = if (kind == SkyKind.FOG) 0.9f else 0f,
        storm = only(kind == SkyKind.STORM),
        frost = only(kind == SkyKind.FREEZING_RAIN),
        glassDrops = only(rain > 0f && kind != SkyKind.HAIL),
        overcast = only(!isOpen)
    )
}
