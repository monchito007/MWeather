package com.monchito007.mweather.ui.weather.sky

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import kotlin.random.Random

/*
 * The still drawing of each sky (sun, moon, clouds, rain…). Coordinates are dp on a 390 dp wide
 * screen, the size the screens were designed at; drawSkyArt anchors them to the right edge.
 */

private const val DESIGN_WIDTH = 390f

/** Height on the design where the temperature starts: the drawing is placed relative to it. */
private const val DESIGN_TOP = 160f

private fun path(data: String): Path = PathParser().parsePathString(data).toPath()

private val CloudPath by lazy { path("M9 25a6 6 0 0 1-.6-12A9 9 0 0 1 25.5 12 6.5 6.5 0 0 1 25 25z") }
private val MoonPath by lazy { path("M345 247A52 52 0 1 1 290 168a42 42 0 0 0 55 79z") }
private val SmallMoonPath by lazy { path("M353 223A40 40 0 1 1 311 162a32 32 0 0 0 42 61z") }
private val BoltPath by lazy { path("M300 262l-34 48h24l-12 40 44-54h-25l17-34z") }

private val SunYellow = Color(0xFFFFC928)
private val SunGlow = Color(0xFFFFE78F)
private val MoonYellow = Color(0xFFFFEDB3)
private val BoltYellow = Color(0xFFFFD24A)
private val RainBlue = Color(0xFFBFE3FF)

/** [count] points kept at least [gap] apart, always the same ones so nothing jumps on redraw. */
private fun scatter(count: Int, left: Int, right: Int, top: Int, bottom: Int, gap: Int): List<Offset> {
    val random = Random(7)
    val points = mutableListOf<Offset>()
    repeat(5000) {
        if (points.size == count) return points
        val point = Offset(random.nextInt(left, right).toFloat(), random.nextInt(top, bottom).toFloat())
        if (points.all { (it - point).getDistance() >= gap }) points += point
    }
    return points
}

private val Stars by lazy { scatter(30, 205, 384, 100, 345, 18) }
private val DrizzleDrops by lazy { scatter(13, 266, 384, 290, 341, 14) }
private val RainDrops by lazy { scatter(23, 262, 386, 290, 328, 10) }
private val Flakes by lazy { scatter(18, 262, 382, 292, 340, 15) }
private val Hailstones by lazy { scatter(8, 266, 378, 294, 340, 24) }

/**
 * Draws [scene] behind the temperature. The receiver is the temperature block, [endPadding] px
 * away from the right edge of the screen; the drawing overflows it on purpose.
 */
fun DrawScope.drawSkyArt(scene: SkyScene, palette: SkyPalette, endPadding: Float) {
    val dp = density
    withTransform({
        translate(left = size.width + endPadding - DESIGN_WIDTH * dp, top = -DESIGN_TOP * dp)
        scale(dp, dp, pivot = Offset.Zero)
    }) {
        // From here on one unit is one dp of the design.
        if (scene.phase == SkyPhase.TWILIGHT) drawLowSun(palette) else drawDayOrNight(scene, palette)
    }
}

private fun DrawScope.drawDayOrNight(scene: SkyScene, palette: SkyPalette) {
    val night = scene.phase == SkyPhase.NIGHT
    when (scene.kind) {
        SkyKind.CLEAR -> if (night) drawStarryNight() else drawSun(Offset(306f, 226f), 52f, 80f, halo = 112f)
        SkyKind.PARTLY_CLOUDY -> if (night) {
            drawStars(Stars.filter { it.y < 160f })
            drawPath(SmallMoonPath, MoonYellow)
            cloud(180f, 165f, 5f, palette.cloudFront)
            cloud(285f, 235f, 3.6f, palette.cloudBack)
        } else {
            drawSun(Offset(322f, 190f), 50f, 78f, halo = 0f)
            cloud(200f, 150f, 5f, palette.cloudFront)
            cloud(300f, 250f, 2.8f, palette.cloudBack.copy(alpha = 0.7f))
        }
        SkyKind.CLOUDY -> {
            twoClouds(palette)
            cloud(285f, 235f, 3.6f, palette.cloudBack.copy(alpha = 0.6f))
        }
        SkyKind.FOG -> drawFog(palette, night)
        SkyKind.DRIZZLE -> {
            twoClouds(palette)
            drawDrops(DrizzleDrops, length = 9f, alpha = 0.8f)
        }
        SkyKind.RAIN -> {
            twoClouds(palette)
            drawDrops(RainDrops.take(2 + 7 * scene.intensity), length = 20f, alpha = 0.6f)
        }
        SkyKind.FREEZING_RAIN -> {
            twoClouds(palette)
            drawDrops(RainDrops.take(10), length = 20f, alpha = 0.7f)
            listOf(Offset(282f, 312f), Offset(318f, 298f), Offset(352f, 322f)).forEach { drawIceStar(it) }
        }
        SkyKind.SNOW -> {
            twoClouds(palette)
            Flakes.forEachIndexed { i, at -> drawCircle(Color.White, radius = 2f + i % 3, center = at) }
        }
        SkyKind.STORM -> {
            twoClouds(palette)
            drawDrops(RainDrops.take(12), length = 22f, alpha = 0.4f)
            drawPath(BoltPath, BoltYellow)
        }
        SkyKind.HAIL -> {
            twoClouds(palette)
            drawDrops(RainDrops.take(8), length = 20f, alpha = 0.45f)
            Hailstones.forEachIndexed { i, at ->
                drawCircle(Color(0xFFEAF6FF), radius = 4f + i % 2 * 2f, center = at)
            }
        }
    }
}

private fun DrawScope.cloud(x: Float, y: Float, scale: Float, color: Color) = withTransform({
    translate(x, y)
    scale(scale, scale, pivot = Offset.Zero)
}) { drawPath(CloudPath, color) }

private fun DrawScope.twoClouds(palette: SkyPalette) {
    cloud(205f, 105f, 6.2f, palette.cloudBack)
    cloud(160f, 160f, 5f, palette.cloudFront)
}

private fun DrawScope.drawSun(center: Offset, radius: Float, glow: Float, halo: Float) {
    if (halo > 0f) drawCircle(Color(0xFFFFF3C4).copy(alpha = 0.35f), halo, center)
    drawCircle(SunGlow.copy(alpha = 0.5f), glow, center)
    drawCircle(SunYellow, radius, center)
}

/** The sun near the horizon, for sunrise and sunset. */
private fun DrawScope.drawLowSun(palette: SkyPalette) {
    val center = Offset(338f, 290f)
    val glow = Color(0xFFFFB36B)
    drawCircle(glow.copy(alpha = 0.18f), 108f, center)
    drawCircle(glow.copy(alpha = 0.30f), 80f, center)
    drawCircle(Color(0xFFFFC27A), 54f, center)
    cloud(262f, 290f, 4f, palette.cloudFront.copy(alpha = 0.9f))
    cloud(190f, 130f, 3f, palette.cloudBack.copy(alpha = 0.6f))
}

private fun DrawScope.drawStarryNight() {
    drawStars(Stars)
    drawCircle(Color(0xFFFFF1C2).copy(alpha = 0.08f), 92f, Offset(300f, 222f))
    drawPath(MoonPath, MoonYellow)
}

private fun DrawScope.drawStars(points: List<Offset>) = points.forEachIndexed { i, at ->
    drawCircle(Color.White.copy(alpha = 0.45f + i % 4 * 0.15f), radius = 1f + i % 3 * 0.5f, center = at)
}

private fun DrawScope.drawFog(palette: SkyPalette, night: Boolean) {
    val disc = if (night) MoonYellow.copy(alpha = 0.5f) else Color(0xFFFFF8E1).copy(alpha = 0.75f)
    drawCircle(disc, 46f, Offset(310f, 205f))
    val bands = listOf(
        Triple(250f, 170f, 0.55f), Triple(215f, 200f, 0.8f), Triple(285f, 230f, 0.7f),
        Triple(225f, 260f, 0.85f), Triple(270f, 290f, 0.6f)
    )
    bands.forEachIndexed { i, (x, y, alpha) ->
        drawRoundRect(
            color = palette.cloudFront.copy(alpha = alpha),
            topLeft = Offset(x, y),
            size = Size(if (i == 1) 130f else 190f, 16f),
            cornerRadius = CornerRadius(8f)
        )
    }
}

private fun DrawScope.drawDrops(points: List<Offset>, length: Float, alpha: Float) = points.forEach { at ->
    drawLine(
        color = RainBlue.copy(alpha = alpha),
        start = at,
        end = at + Offset(-length * 0.3f, length),
        strokeWidth = 2f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawIceStar(at: Offset) {
    listOf(Offset(0f, 7f), Offset(6f, 3.5f), Offset(6f, -3.5f)).forEach { arm ->
        drawLine(Color.White, at - arm, at + arm, strokeWidth = 2f, cap = StrokeCap.Round)
    }
}

/** Snow piled up on the top edge of a card; the receiver is the card. */
fun DrawScope.drawSnowMound() {
    val dp = density
    val width = size.width
    val mound = Path().apply {
        moveTo(18 * dp, 0f)
        cubicTo(18 * dp, -12 * dp, width * 0.15f, -14 * dp, width * 0.25f, -9 * dp)
        cubicTo(width * 0.4f, -4 * dp, width * 0.5f, -14 * dp, width * 0.65f, -9 * dp)
        cubicTo(width * 0.8f, -4 * dp, width - 30 * dp, -14 * dp, width - 18 * dp, 0f)
        close()
    }
    drawPath(mound, Color.White)
}
