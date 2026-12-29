package com.monchito007.mweather.ui.weather.sky

import android.content.Context
import android.opengl.GLES20
import android.util.Log
import com.monchito007.mweather.R
import java.nio.ByteBuffer
import java.nio.ByteOrder

/** The part of the sky to draw, in pixels: a window of [width] x [height] onto a whole screen. */
data class SkyFrame(
    val screenWidth: Float,
    val screenHeight: Float,
    val left: Float,
    /** From the bottom of the screen, like everything in the shader. */
    val bottom: Float,
    val width: Float,
    val height: Float
)

/** The sky shader, ready to draw. To be used only on the thread of the OpenGL context it was built in. */
class SkyProgram private constructor(private val id: Int) {

    private val screen = GLES20.glGetUniformLocation(id, "R")
    private val origin = GLES20.glGetUniformLocation(id, "O")
    private val window = GLES20.glGetUniformLocation(id, "W")
    private val time = GLES20.glGetUniformLocation(id, "T")
    private val textShade = GLES20.glGetUniformLocation(id, "S")
    private val locations = SkyUniforms.map { (name, _) -> GLES20.glGetUniformLocation(id, name) }

    private val triangle = ByteBuffer.allocateDirect(6 * 4).order(ByteOrder.nativeOrder()).asFloatBuffer()
        .apply { put(floatArrayOf(-1f, -1f, 3f, -1f, -1f, 3f)); position(0) }

    /** [values] as in [SkyLook.toUniforms]. [shade] darkens the sky where the app has its texts. */
    fun draw(values: FloatArray, seconds: Float, frame: SkyFrame, shade: Float) {
        GLES20.glUseProgram(id)
        GLES20.glUniform2f(screen, frame.screenWidth, frame.screenHeight)
        GLES20.glUniform2f(origin, frame.left, frame.bottom)
        GLES20.glUniform2f(window, frame.width, frame.height)
        GLES20.glUniform1f(time, seconds)
        GLES20.glUniform1f(textShade, shade)
        var offset = 0
        SkyUniforms.forEachIndexed { i, (_, count) ->
            if (count == 3) GLES20.glUniform3fv(locations[i], 1, values, offset)
            else GLES20.glUniform4fv(locations[i], 1, values, offset)
            offset += count
        }
        GLES20.glEnableVertexAttribArray(0)
        GLES20.glVertexAttribPointer(0, 2, GLES20.GL_FLOAT, false, 0, triangle)
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3)
    }

    companion object {
        private const val TAG = "SkyProgram"

        fun source(context: Context): String =
            context.resources.openRawResource(R.raw.sky_fragment).bufferedReader().use { it.readText() }

        /** Null if the phone can't run it. */
        fun build(fragmentSource: String): SkyProgram? {
            val vertex = compile(GLES20.GL_VERTEX_SHADER, "attribute vec2 a;void main(){gl_Position=vec4(a,0.,1.);}")
            val fragment = compile(GLES20.GL_FRAGMENT_SHADER, fragmentSource)
            if (vertex == 0 || fragment == 0) return null
            val id = GLES20.glCreateProgram()
            GLES20.glAttachShader(id, vertex)
            GLES20.glAttachShader(id, fragment)
            GLES20.glBindAttribLocation(id, 0, "a")
            GLES20.glLinkProgram(id)
            val status = IntArray(1)
            GLES20.glGetProgramiv(id, GLES20.GL_LINK_STATUS, status, 0)
            if (status[0] != 0) return SkyProgram(id)
            Log.w(TAG, "Sky shader not linked: ${GLES20.glGetProgramInfoLog(id)}")
            return null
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
    }
}
