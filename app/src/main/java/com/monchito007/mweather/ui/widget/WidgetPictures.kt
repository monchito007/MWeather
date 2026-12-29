package com.monchito007.mweather.ui.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Build
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas as ComposeCanvas
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import com.monchito007.mweather.ui.weather.components.drawWeatherIcon
import com.monchito007.mweather.ui.weather.sky.SkyScene
import com.monchito007.mweather.ui.weather.sky.skyPicture

/** Pixels per dp of the pictures: sharp enough and small, as widgets have a memory limit. */
private const val SCALE = 2f

/** The sky behind the widget, darker towards the sides, where the texts are. */
fun widgetSky(context: Context, scene: SkyScene, width: Float, height: Float, layout: WidgetLayout, corner: Float): Bitmap? {
    val sky = skyPicture(context, scene, width, height, SCALE, layout.sunFromEnd, layout.sunFromTop) ?: return null
    val w = sky.width.toFloat()
    val h = sky.height.toFloat()
    val result = Bitmap.createBitmap(sky.width, sky.height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(result)
    // From Android 12 the system rounds the widget itself
    val radius = if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) corner * SCALE else 0f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.shader = BitmapShader(sky, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
    canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)
    paint.shader = LinearGradient(
        0f, 0f, w, 0f,
        intArrayOf(0x700A101A, 0x300A101A, 0x080A101A, 0x080A101A, 0x400A101A),
        floatArrayOf(0f, 0.42f, 0.58f, 0.76f, 1f),
        Shader.TileMode.CLAMP
    )
    canvas.drawRoundRect(0f, 0f, w, h, radius, radius, paint)
    return result
}

/** The app's own weather icon, [size] dp wide. */
fun widgetIcon(icon: WidgetIcon, size: Float): Bitmap {
    val pixels = (size * SCALE * 1.5f).toInt()
    val bitmap = Bitmap.createBitmap(pixels, pixels, Bitmap.Config.ARGB_8888)
    CanvasDrawScope().draw(
        Density(SCALE * 1.5f), LayoutDirection.Ltr, ComposeCanvas(Canvas(bitmap)), Size(pixels.toFloat(), pixels.toFloat())
    ) { drawWeatherIcon(icon.weatherCode, icon.isDay, icon.isHappy) }
    return bitmap
}

/** A bar from the lowest to the highest temperature of all the days, lit from [from] to [to] (0 to 1). */
fun widgetRangeBar(from: Float, to: Float, width: Float): Bitmap {
    val w = (width * SCALE).toInt().coerceAtLeast(1)
    val h = 5 * SCALE
    val bitmap = Bitmap.createBitmap(w, h.toInt(), Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    paint.color = 0x33FFFFFF
    canvas.drawRoundRect(0f, 0f, w.toFloat(), h, h / 2, h / 2, paint)
    paint.color = 0xFFFFFFFF.toInt()
    val start = w * from
    val end = maxOf(w * to, start + h)
    paint.shader = LinearGradient(start, 0f, end, 0f, 0xFF8CC7FF.toInt(), 0xFFFFC46B.toInt(), Shader.TileMode.CLAMP)
    canvas.drawRoundRect(start, 0f, end, h, h / 2, h / 2, paint)
    return bitmap
}
