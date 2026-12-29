package com.monchito007.mweather.ui.weather.sky

import android.annotation.SuppressLint
import android.content.Context
import android.opengl.GLES20
import android.opengl.GLSurfaceView
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.monchito007.mweather.R
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
        fragmentSource = context.resources.openRawResource(R.raw.sky_fragment).bufferedReader().use { it.readText() },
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
    private var program = 0
    private var sizeLocation = 0
    private var timeLocation = 0
    private var locations = IntArray(0)
    private var width = 1
    private var height = 1
    private val pace = FramePace()

    private val triangle = ByteBuffer.allocateDirect(6 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)); position(0) }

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
        program = buildProgram()
        if (program == 0) return onFailure()
        sizeLocation = GLES20.glGetUniformLocation(program, "R")
        timeLocation = GLES20.glGetUniformLocation(program, "T")
        locations = SkyUniforms.map { (name, _) -> GLES20.glGetUniformLocation(program, name) }.toIntArray()
    }

    override fun onSurfaceChanged(gl: GL10?, width: Int, height: Int) {
        this.width = width
        this.height = height
        pace.restart()
        GLES20.glViewport(0, 0, width, height)
    }

    override fun onDrawFrame(gl: GL10?) {
        val target = target
        if (program == 0 || target == null) return
        val now = time
        val values = blend(shown, target, if (fade) now - shownTime else null)
        shown = values
        shownTime = now

        GLES20.glUseProgram(program)
        GLES20.glUniform2f(sizeLocation, width.toFloat(), height.toFloat())
        GLES20.glUniform1f(timeLocation, now)
        var offset = 0
        SkyUniforms.forEachIndexed { i, (_, count) ->
            if (count == 3) GLES20.glUniform3fv(locations[i], 1, values, offset)
            else GLES20.glUniform4fv(locations[i], 1, values, offset)
            offset += count
        }
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, triangle)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)

        if (pace.isTooSlow(System.nanoTime(), isFast)) onTooSlow()
    }

    private fun buildProgram(): Int {
        val vertex = compile(GLES20.GL_VERTEX_SHADER, "attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}")
        val fragment = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
        if (vertex == 0 || fragment == 0) return 0
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vertex)
        GLES20.glAttachShader(program, fragment)
        GLES20.glBindAttribLocation(program, 0, "a")
        GLES20.glLinkProgram(program)
        val status = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, status, 0)
        if (status[0] != 0) return program
        Log.w(TAG, "Sky shader not linked: ${GLES20.glGetProgramInfoLog(program)}")
        return 0
    }

    private fun compile(type: Int, source: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, source)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] != 0) return shader
        Log.w(TAG, "Sky shader not compiled: ${GLES20.glGetShaderInfoLog(shader)}")
        return 0
    }

    private companion object {
        const val TAG = "RealisticSky"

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
