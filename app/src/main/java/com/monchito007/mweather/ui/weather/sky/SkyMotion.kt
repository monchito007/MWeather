package com.monchito007.mweather.ui.weather.sky

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.withInfiniteAnimationFrameNanos
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle

/**
 * Calls [onFrame] with the seconds passed since the last call, every time the sky must be drawn
 * again. It stays still while the app is not in use, and when the phone has animations removed.
 * Battery saver doesn't stop it, on purpose: it looked broken to people who always have it on.
 */
@Composable
fun SkyClock(isFast: Boolean, onFrame: (Float) -> Unit) {
    val currentOnFrame by rememberUpdatedState(onFrame)
    val minFrameNanos by rememberUpdatedState(if (isFast) FAST_FRAME_NANOS else SLOW_FRAME_NANOS)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            // Checked on every return to the app, as the setting is changed outside it
            if (!context.allowsSkyMotion()) return@repeatOnLifecycle
            var last = withInfiniteAnimationFrameNanos { it }
            while (true) {
                withInfiniteAnimationFrameNanos { now ->
                    if (now - last >= minFrameNanos) {
                        currentOnFrame((now - last) / 1_000_000_000f)
                        last = now
                    }
                }
            }
        }
    }
}

// A bit under 1/60 and 1/30 of a second, so that a frame that comes slightly early still counts
private const val FAST_FRAME_NANOS = 14_000_000L
private const val SLOW_FRAME_NANOS = 30_000_000L

fun Context.allowsSkyMotion(): Boolean =
    Settings.Global.getFloat(contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
