package com.monchito007.mweather

import android.view.Surface
import com.monchito007.mweather.ui.weather.components.sunHeight
import com.monchito007.mweather.ui.weather.headingFromRotationMatrix
import com.monchito007.mweather.ui.weather.smoothHeading
import org.junit.Assert.assertEquals
import org.junit.Test

class VisualMetricsTest {

    // Each row is east, north and up; each column, the phone's right, top and screen side.
    private val flatToNorth = floatArrayOf(1f, 0f, 0f, 0f, 1f, 0f, 0f, 0f, 1f)
    private val flatToEast = floatArrayOf(0f, 1f, 0f, -1f, 0f, 0f, 0f, 0f, 1f)
    private val uprightToNorth = floatArrayOf(1f, 0f, 0f, 0f, 0f, -1f, 0f, 1f, 0f)

    @Test
    fun headingIsTheSameFlatAndUpright() {
        assertEquals(0f, headingFromRotationMatrix(flatToNorth, Surface.ROTATION_0), 0.01f)
        assertEquals(90f, headingFromRotationMatrix(flatToEast, Surface.ROTATION_0), 0.01f)
        assertEquals(0f, headingFromRotationMatrix(uprightToNorth, Surface.ROTATION_0), 0.01f)
    }

    @Test
    fun headingFollowsTheTopOfATurnedScreen() {
        // The phone's right side points east, and it is the top of the screen when turned 90°
        assertEquals(90f, headingFromRotationMatrix(flatToNorth, Surface.ROTATION_90), 0.01f)
        assertEquals(180f, headingFromRotationMatrix(flatToNorth, Surface.ROTATION_180), 0.01f)
        assertEquals(270f, headingFromRotationMatrix(flatToNorth, Surface.ROTATION_270), 0.01f)
    }

    @Test
    fun smoothingCrossesNorthByTheShortestSide() {
        assertEquals(42f, smoothHeading(null, 42f), 0f)
        assertEquals(353f, smoothHeading(350f, 10f), 0.01f)
        assertEquals(7f, smoothHeading(10f, 350f), 0.01f)
    }

    @Test
    fun tremblingAtRestDoesNotMoveTheCompass() {
        assertEquals(10f, smoothHeading(10f, 10.4f), 0f)
        assertEquals(0.1f, smoothHeading(0.1f, 359.8f), 0f)
    }

    @Test
    fun sunIsOnTheHorizonAtSunriseAndSunset() {
        val sunrise = 8 * 60
        val sunset = 18 * 60
        assertEquals(0f, sunHeight(sunrise, sunrise, sunset), 0.001f)
        assertEquals(1f, sunHeight(13 * 60, sunrise, sunset), 0.001f)
        assertEquals(0f, sunHeight(sunset, sunrise, sunset), 0.001f)
        assertEquals(-1f, sunHeight(1 * 60, sunrise, sunset), 0.001f)
        // The night goes on across midnight without a jump
        assertEquals(sunHeight(0, sunrise, sunset), sunHeight(24 * 60, sunrise, sunset), 0.001f)
    }
}
