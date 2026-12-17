package com.monchito007.mweather.ui.weather.sky

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat

/** Whether the app's theme in use is the dark one (chosen in Settings or by the system). */
@Composable
fun isAppInDarkTheme(): Boolean = MaterialTheme.colorScheme.background.luminance() < 0.5f

/**
 * Material colours that follow [palette], so every section shown on the sky gets readable text
 * and translucent cards without knowing about it.
 */
@Composable
fun SkyTheme(palette: SkyPalette, content: @Composable () -> Unit) {
    val colors = MaterialTheme.colorScheme.copy(
        primary = palette.accent,
        tertiary = palette.accent,
        background = palette.bottom,
        onBackground = palette.content,
        surface = palette.bottom,
        onSurface = palette.content,
        onSurfaceVariant = palette.content,
        surfaceContainer = palette.card,
        surfaceContainerHighest = palette.content.copy(alpha = 0.16f),
        outlineVariant = palette.content.copy(alpha = 0.16f),
        secondaryContainer = palette.content.copy(alpha = 0.12f),
        onSecondaryContainer = palette.content
    )
    MaterialTheme(colorScheme = colors, shapes = MaterialTheme.shapes, typography = MaterialTheme.typography) {
        CompositionLocalProvider(LocalContentColor provides palette.content, content = content)
    }
}

/** The sky's gradient, or the plain theme background while there is no weather to show. */
@Composable
fun Modifier.skyBackground(palette: SkyPalette?): Modifier {
    val plain = MaterialTheme.colorScheme.background
    val top by animateColorAsState(palette?.top ?: plain, tween(500), label = "skyTop")
    val bottom by animateColorAsState(palette?.bottom ?: plain, tween(500), label = "skyBottom")
    return background(Brush.verticalGradient(listOf(top, bottom)))
}

/** Makes the system bar icons dark on light skies and light on dark ones. */
@Composable
fun SystemBarsForSky(lightBackground: Boolean) {
    val view = LocalView.current
    DisposableEffect(view, lightBackground) {
        view.context.findActivity()?.window?.let { window ->
            WindowCompat.getInsetsController(window, view).apply {
                isAppearanceLightStatusBars = lightBackground
                isAppearanceLightNavigationBars = lightBackground
            }
        }
        onDispose { }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
