package com.monchito007.mweather.ui.weather.sky

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlin.math.PI
import kotlin.math.sin

/**
 * Seconds the sky has been moving; read it only while drawing. It stays still while the app is not
 * in use, and when the phone has animations removed or is saving battery.
 */
@Composable
fun rememberSkyTime(): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Checked on every return to the app, as both settings are changed outside it
            if (!context.allowsSkyMotion()) {
                time.floatValue = 0f
                return@repeatOnLifecycle
            }
            var last = withInfiniteAnimationFrameNanos { it }
            while (true) {
                withInfiniteAnimationFrameNanos { now ->
                    // 60 times a second is plenty for a slow movement on 120 Hz screens
                    if (now - last >= MIN_FRAME_NANOS) {
                        time.floatValue += (now - last) / 1_000_000_000f
                        last = now
                    }
                }
            }
        }
    }
    return time
}

private const val MIN_FRAME_NANOS = 14_000_000L

private fun Context.allowsSkyMotion(): Boolean {
    val scale = Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    val power = getSystemService(Context.POWER_SERVICE) as? PowerManager
    return scale > 0f && power?.isPowerSaveMode != true
}

/** Slow swing of up to [reach] to each side, starting in the middle at [time] 0. */
fun drift(time: Float, reach: Float, period: Float): Float = reach * sin(2 * PI * time / period).toFloat()

/**
 * Height of something that started at [start] and falls at [speed] per second: past [bottom] it
 * comes out again at [top].
 */
fun fall(start: Float, time: Float, speed: Float, top: Float, bottom: Float): Float =
    top + (start - top + speed * time).mod(bottom - top)

/**
 * How far something that lasts [length] seconds and happens once every [every] has got, from 0 to 1,
 * or null while it isn't happening. It happens at the end of each round, never at [time] 0.
 */
fun occasional(time: Float, every: Float, length: Float): Float? =
    ((time.mod(every) - (every - length)) / length).takeIf { it >= 0f }

/**
 * Brightness of the lightning bolt: lit most of the time, every few seconds it fades out and lights
 * up again. Slow and only the bolt on purpose, as flashing screens can be harmful.
 */
fun boltAlpha(time: Float): Float {
    val progress = occasional(time, every = 7f, length = 2f) ?: return 1f
    return when {
        progress < 0.5f -> 1f - progress * 2f
        progress < 0.8f -> 0f
        else -> (progress - 0.8f) / 0.2f
    }
}

/** 1 in the middle of the fall and 0 at both ends, so nothing appears or disappears suddenly. */
fun fallAlpha(y: Float, top: Float, bottom: Float): Float =
    (minOf(y - top, bottom - y) / 10f).coerceIn(0f, 1f)
