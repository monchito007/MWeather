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

/** Whether the drawing of this sky has something that moves: clouds, fog, rain, snow or hail. */
val SkyScene.hasMotion: Boolean get() = kind != SkyKind.CLEAR || phase == SkyPhase.TWILIGHT

/**
 * Seconds the sky has been moving; read it only while drawing. It stays still while the app is not
 * in use, when [enabled] is false, and when the phone has animations removed or is saving battery.
 */
@Composable
fun rememberSkyTime(enabled: Boolean): FloatState {
    val time = remember { mutableFloatStateOf(0f) }
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(enabled, lifecycleOwner) {
        if (!enabled) {
            time.floatValue = 0f
            return@LaunchedEffect
        }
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

/** 1 in the middle of the fall and 0 at both ends, so nothing appears or disappears suddenly. */
fun fallAlpha(y: Float, top: Float, bottom: Float): Float =
    (minOf(y - top, bottom - y) / 10f).coerceIn(0f, 1f)
