package com.monchito007.mweather

import com.monchito007.mweather.ui.weather.sky.SkyKind
import com.monchito007.mweather.ui.weather.sky.SkyPhase
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.drift
import com.monchito007.mweather.ui.weather.sky.fall
import com.monchito007.mweather.ui.weather.sky.fallAlpha
import com.monchito007.mweather.ui.weather.sky.hasMotion
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SkyMotionTest {

    @Test
    fun atTheStartEverythingIsWhereTheStillDrawingHasIt() {
        assertEquals(0f, drift(time = 0f, reach = 12f, period = 38f), 0f)
        assertEquals(310f, fall(start = 310f, time = 0f, speed = 60f, top = 278f, bottom = 346f), 0.001f)
    }

    @Test
    fun fallingComesOutAgainAtTheTop() {
        assertEquals(330f, fall(start = 310f, time = 1f, speed = 20f, top = 278f, bottom = 346f), 0.001f)
        // 40 below 310 is 4 past the bottom, so 4 from the top
        assertEquals(282f, fall(start = 310f, time = 2f, speed = 20f, top = 278f, bottom = 346f), 0.001f)
        // And always inside, even after hours
        assertTrue(fall(start = 310f, time = 20_000f, speed = 95f, top = 278f, bottom = 346f) in 278f..346f)
    }

    @Test
    fun fallingFadesAtBothEnds() {
        assertEquals(0f, fallAlpha(278f, 278f, 346f), 0f)
        assertEquals(1f, fallAlpha(310f, 278f, 346f), 0f)
        assertEquals(0f, fallAlpha(346f, 278f, 346f), 0f)
    }

    @Test
    fun cloudsNeverGoFurtherThanTheirReach() {
        for (second in 0..200) assertTrue(drift(second.toFloat(), 12f, 38f) in -12f..12f)
    }

    @Test
    fun onlyAClearSkyStaysStill() {
        assertFalse(SkyScene(SkyKind.CLEAR, SkyPhase.DAY).hasMotion)
        assertFalse(SkyScene(SkyKind.CLEAR, SkyPhase.NIGHT).hasMotion)
        assertTrue(SkyScene(SkyKind.CLEAR, SkyPhase.TWILIGHT).hasMotion) // it has clouds
        assertTrue(SkyScene(SkyKind.RAIN, SkyPhase.DAY).hasMotion)
    }
}
