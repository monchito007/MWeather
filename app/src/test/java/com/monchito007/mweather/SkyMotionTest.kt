package com.monchito007.mweather

import com.monchito007.mweather.ui.weather.sky.boltAlpha
import com.monchito007.mweather.ui.weather.sky.drift
import com.monchito007.mweather.ui.weather.sky.fall
import com.monchito007.mweather.ui.weather.sky.fallAlpha
import com.monchito007.mweather.ui.weather.sky.occasional
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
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
    fun occasionalThingsHappenAtTheEndOfEachRound() {
        assertNull(occasional(time = 0f, every = 15f, length = 1f))
        assertNull(occasional(time = 13.9f, every = 15f, length = 1f))
        assertEquals(0.5f, occasional(time = 14.5f, every = 15f, length = 1f)!!, 0.001f)
        assertNull(occasional(time = 15f, every = 15f, length = 1f))
        assertEquals(0.5f, occasional(time = 29.5f, every = 15f, length = 1f)!!, 0.001f)
    }

    @Test
    fun theBoltIsLitMostOfTheTimeAndGoesOutOncePerRound() {
        val round = (0 until 700).map { boltAlpha(it / 100f) }
        assertTrue(round.all { it in 0f..1f })
        assertTrue(round.count { it == 1f } >= 500)
        assertEquals(1, round.zipWithNext().count { (a, b) -> a > 0f && b == 0f })
    }
}
