package com.monchito007.mweather.ui.weather.sky

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import javax.microedition.khronos.egl.EGLConfig
import javax.microedition.khronos.opengles.GL10
import kotlin.math.exp
import kotlin.math.roundToInt

/** The moving sky. If the phone can't run the shader nothing is drawn and the plain gradient stays. */
@Composable
fun RealisticSky(look: SkyLook, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    var failed by remember { mutableStateOf(false) }
    if (failed) return
    val view = remember(context) { SkySurfaceView(context, onFailure = { failed = true }) }
    AndroidView(factory = { view }, update = { it.show(look) }, modifier = modifier)
    LifecycleResumeEffect(view) {
        view.onResume()
        onPauseOrDispose { view.onPause() }
    }
    SkyClock(isFast = look.isFast) { view.advance(it) }
}

@SuppressLint("ViewConstructor") // only created from code
private class SkySurfaceView(context: Context, onFailure: () -> Unit) : GLSurfaceView(context) {

    private val renderer = SkyRenderer(
        fragmentSource = SkyProgram.source(context),
        onFailure = { post(onFailure) },
        onTooSlow = { post(::lowerDetail) }
    )

    /** Pixels of the short side. The sky is soft, so it is drawn small and the system enlarges it. */
    private var detail = DETAILS.first()

    init {
        setEGLContextClientVersion(2)
        setEGLConfigChooser(8, 8, 8, 0, 0, 0)
        preserveEGLContextOnPause = true
        setRenderer(renderer)
        renderMode = RENDERMODE_WHEN_DIRTY
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    fun show(look: SkyLook) {
        renderer.show(look, fade = context.allowsSkyMotion())
        requestRender()
    }

    fun advance(seconds: Float) {
        renderer.advance(seconds)
        requestRender()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        applyDetail(w, h)
    }

    private fun lowerDetail() {
        detail = DETAILS.firstOrNull { it < detail } ?: return
        applyDetail(width, height)
    }

    private fun applyDetail(w: Int, h: Int) {
        if (w == 0 || h == 0) return
        val scale = minOf(1f, detail.toFloat() / minOf(w, h))
        holder.setFixedSize((w * scale).roundToInt(), (h * scale).roundToInt())
    }

    private companion object {
        val DETAILS = listOf(540, 400, 280)
    }
}

private class SkyRenderer(
    private val fragmentSource: String,
    private val onFailure: () -> Unit,
    private val onTooSlow: () -> Unit
) : GLSurfaceView.Renderer {

    // Written by the main thread and read by the drawing one
    @Volatile private var target: FloatArray? = null
    @Volatile private var fade = true
    @Volatile private var isFast = false
    @Volatile private var time = START_TIME

    private var shown: FloatArray? = null
    private var shownTime = START_TIME
    private var program: SkyProgram? = null
    private var width = 1
    private var height = 1
    private val pace = FramePace()

    fun show(look: SkyLook, fade: Boolean) {
        this.fade = fade
        isFast = look.isFast
        target = look.toUniforms()
    }

    fun advance(seconds: Float) {
        // Not after a pause: nothing should jump on coming back
        time += seconds.coerceAtMost(0.1f)
    }

    override fun onSurfaceCreated(gl: GL10?, config: EGLConfig?) {
        program = SkyProgram.build(fragmentSource)
        if (program == null) onFailure()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width
        this.height = height
        pace.restart()
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val program = program ?: return
        val target = target ?: return
        val now = time
        val values = blend(shown, target, if (fade) now - shownTime else null)
        shown = values
        shownTime = now

        val screen = SkyFrame(width.toFloat(), height.toFloat(), 0f, 0f, width.toFloat(), height.toFloat())
        program.draw(values, now, screen, shade = 0.5f)

        if (pace.isTooSlow(System.nanoTime(), isFast)) onTooSlow()
    }

    private companion object {
        /** The still sky of phones without animations is this moment, with no lightning in it. */
        const val START_TIME = 20f
    }
}

/**
 * The way from the sky on screen ([from]) to the new one ([to]) after [seconds], so that changing
 * city or weather is a soft change; at once when there is nothing on screen or [seconds] is null.
 */
fun blend(from: FloatArray?, to: FloatArray, seconds: Float?): FloatArray {
    if (from == null || seconds == null) return to
    val step = 1f - exp(-4f * seconds)
    return FloatArray(to.size) { from[it] + (to[it] - from[it]) * step }
}

/** Finds out whether the phone can't keep up with the sky, looking at a couple of seconds at a time. */
class FramePace {
    private var start = 0L
    private var last = 0L
    private var frames = 0

    fun restart() {
        frames = 0
    }

    /** Call it on every frame; true when the last ones took clearly longer than they should. */
    fun isTooSlow(nowNanos: Long, isFast: Boolean): Boolean {
        val expected = if (isFast) 16_700_000L else 33_400_000L
        // Starting, or back from a pause
        if (frames == 0 || nowNanos - last > 500_000_000L) {
            start = nowNanos
            last = nowNanos
            frames = 1
            return false
        }
        last = nowNanos
        if (++frames <= FRAMES) return false
        val average = (nowNanos - start) / (frames - 1)
        frames = 0
        return average > expected * 3 / 2
    }

    private companion object {
        const val FRAMES = 90
    }
}
