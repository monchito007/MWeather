package com.monchito007.mweather.ui.weather

import android.content.Context
import android.hardware.GeomagneticField
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.view.Surface
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.lifecycle.compose.LifecycleResumeEffect
import kotlin.math.abs
import kotlin.math.atan2

/**
 * Where the phone points: degrees clockwise from north to the top of the screen. [degrees] changes
 * many times a second, so read it only while drawing. It is null until the first reading and on
 * phones without a compass.
 */
@Stable
class PhoneHeading {
    var degrees: Float? by mutableStateOf(null)
        internal set

    /** True when the sensor says its readings can't be trusted. */
    var needsCalibration: Boolean by mutableStateOf(false)
        internal set
}

/**
 * Follows the phone's compass while this is on screen and the app is in use. Needs no permission.
 * [phonePosition] (latitude and longitude), if known, corrects magnetic north to true north.
 */
@Composable
fun rememberPhoneHeading(phonePosition: Pair<Double, Double>? = null): PhoneHeading {
    val heading = remember { PhoneHeading() }
    val view = LocalView.current
    LifecycleResumeEffect(view, phonePosition) {
        val stop = listenToCompass(view, phonePosition, heading)
        onPauseOrDispose { stop() }
    }
    return heading
}

private fun listenToCompass(view: View, position: Pair<Double, Double>?, heading: PhoneHeading): () -> Unit {
    val manager = view.context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager ?: return {}
    val sensor = manager.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
        ?: manager.getDefaultSensor(Sensor.TYPE_GEOMAGNETIC_ROTATION_VECTOR)
        ?: return {}
    val declination = position?.let { (latitude, longitude) ->
        GeomagneticField(latitude.toFloat(), longitude.toFloat(), 0f, System.currentTimeMillis()).declination
    } ?: 0f

    val listener = object : SensorEventListener {
        private val matrix = FloatArray(9)

        override fun onSensorChanged(event: SensorEvent) {
            // Some phones send more than the 4 values the matrix needs, and old ones reject them.
            SensorManager.getRotationMatrixFromVector(matrix, event.values.copyOf(4))
            val rotation = view.display?.rotation ?: Surface.ROTATION_0
            val target = headingFromRotationMatrix(matrix, rotation) + declination
            heading.degrees = smoothHeading(heading.degrees, target)
        }

        override fun onAccuracyChanged(sensor: Sensor, accuracy: Int) {
            heading.needsCalibration = accuracy == SensorManager.SENSOR_STATUS_UNRELIABLE ||
                accuracy == SensorManager.SENSOR_STATUS_ACCURACY_LOW
        }
    }
    manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
    return { manager.unregisterListener(listener) }
}

/**
 * Heading from a [SensorManager] rotation matrix (phone to world: x east, y north, z up), with the
 * screen turned [displayRotation]. It adds where the top of the screen points and where the back of
 * the phone looks, so it works the same lying flat, upright or anything in between.
 */
fun headingFromRotationMatrix(matrix: FloatArray, displayRotation: Int): Float {
    val (column, sign) = when (displayRotation) {
        Surface.ROTATION_90 -> 0 to 1f
        Surface.ROTATION_180 -> 1 to -1f
        Surface.ROTATION_270 -> 0 to -1f
        else -> 1 to 1f
    }
    val east = sign * matrix[column] - matrix[2]
    val north = sign * matrix[column + 3] - matrix[5]
    return normalizeDegrees(Math.toDegrees(atan2(east, north).toDouble()).toFloat())
}

/**
 * Moves part of the way to [target] by the shortest side, to hide the sensor's trembling. Turns too
 * small to be seen are ignored, so the compass isn't redrawn all the time with the phone at rest.
 */
fun smoothHeading(previous: Float?, target: Float): Float {
    if (previous == null) return normalizeDegrees(target)
    val turn = normalizeDegrees(target - previous + 180f) - 180f
    if (abs(turn) < 0.5f) return previous
    return normalizeDegrees(previous + turn * 0.15f)
}

private fun normalizeDegrees(degrees: Float): Float = ((degrees % 360f) + 360f) % 360f
