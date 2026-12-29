package com.monchito007.mweather.ui.weather.sky

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Matrix
import android.opengl.EGL14
import android.opengl.EGLConfig
import android.opengl.EGLContext
import android.opengl.EGLDisplay
import android.opengl.EGLSurface
import android.opengl.GLES20
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** Seconds at which each sky looks best standing still; in a storm, a moment with lightning. */
private fun stillMoment(kind: SkyKind): Float = when (kind) {
    SkyKind.STORM -> 58.3f
    SkyKind.PARTLY_CLOUDY -> 24f
    else -> 20f
}

/** Size, in dp, of the screen the picture is a piece of: smaller than a phone, so that more sky fits. */
private const val SCREEN_WIDTH = 390f
private const val SCREEN_HEIGHT = 560f

/**
 * A still picture of the sky of [scene], [width] x [height] dp with [scale] pixels per dp, for
 * places that can't show the moving one. The sun or the moon is [sunFromEnd] dp from the right edge
 * and [sunFromTop] dp from the top. Null if the phone can't draw it. Slow: not for the main thread.
 */
fun skyPicture(
    context: Context,
    scene: SkyScene,
    width: Float,
    height: Float,
    scale: Float,
    sunFromEnd: Float,
    sunFromTop: Float
): Bitmap? {
    val w = (width * scale).toInt()
    val h = (height * scale).toInt()
    if (w <= 0 || h <= 0) return null
    val look = skyLook(scene, darkTheme = false)
    val screenWidth = SCREEN_WIDTH * scale
    val screenHeight = SCREEN_HEIGHT * scale
    val frame = SkyFrame(
        screenWidth = screenWidth,
        screenHeight = screenHeight,
        left = screenWidth / 2 + look.sunX * screenHeight - (w - sunFromEnd * scale),
        bottom = look.sunY * screenHeight - (h - sunFromTop * scale),
        width = w.toFloat(),
        height = h.toFloat()
    )
    return drawOffscreen(w, h) {
        val program = SkyProgram.build(SkyProgram.source(context)) ?: return@drawOffscreen false
        program.draw(look.toUniforms(), stillMoment(scene.kind), frame, shade = 0f)
        true
    }
}

/** Runs [draw] on an OpenGL ES 2 surface that isn't on screen and returns what it drew. */
private fun drawOffscreen(width: Int, height: Int, draw: () -> Boolean): Bitmap? {
    val display: EGLDisplay = EGL14.eglGetDisplay(EGL14.EGL_DEFAULT_DISPLAY)
    if (display == EGL14.EGL_NO_DISPLAY || !EGL14.eglInitialize(display, IntArray(1), 0, IntArray(1), 0)) return null
    var context: EGLContext = EGL14.EGL_NO_CONTEXT
    var surface: EGLSurface = EGL14.EGL_NO_SURFACE
    try {
        val configs = arrayOfNulls<EGLConfig>(1)
        val wanted = intArrayOf(
            EGL14.EGL_SURFACE_TYPE, EGL14.EGL_PBUFFER_BIT, EGL14.EGL_RENDERABLE_TYPE, EGL14.EGL_OPENGL_ES2_BIT,
            EGL14.EGL_RED_SIZE, 8, EGL14.EGL_GREEN_SIZE, 8, EGL14.EGL_BLUE_SIZE, 8, EGL14.EGL_ALPHA_SIZE, 8, EGL14.EGL_NONE
        )
        EGL14.eglChooseConfig(display, wanted, 0, configs, 0, 1, IntArray(1), 0)
        val config = configs[0] ?: return null
        context = EGL14.eglCreateContext(
            display, config, EGL14.EGL_NO_CONTEXT, intArrayOf(EGL14.EGL_CONTEXT_CLIENT_VERSION, 2, EGL14.EGL_NONE), 0
        )
        surface = EGL14.eglCreatePbufferSurface(
            display, config, intArrayOf(EGL14.EGL_WIDTH, width, EGL14.EGL_HEIGHT, height, EGL14.EGL_NONE), 0
        )
        if (!EGL14.eglMakeCurrent(display, surface, surface, context)) return null
        GLES20.glViewport(0, 0, width, height)
        if (!draw()) return null
        val pixels = ByteBuffer.allocateDirect(width * height * 4).order(ByteOrder.nativeOrder())
        GLES20.glReadPixels(0, 0, width, height, GLES20.GL_RGBA, GLES20.GL_UNSIGNED_BYTE, pixels)
        pixels.rewind()
        val upsideDown = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        upsideDown.copyPixelsFromBuffer(pixels)
        return Bitmap.createBitmap(upsideDown, 0, 0, width, height, Matrix().apply { setScale(1f, -1f) }, false)
    } finally {
        // The display itself is shared with the rest of the app, so it isn't terminated
        EGL14.eglMakeCurrent(display, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_SURFACE, EGL14.EGL_NO_CONTEXT)
        if (surface != EGL14.EGL_NO_SURFACE) EGL14.eglDestroySurface(display, surface)
        if (context != EGL14.EGL_NO_CONTEXT) EGL14.eglDestroyContext(display, context)
        EGL14.eglReleaseThread()
    }
}
