package com.example.ar

import android.opengl.GLES20
import android.opengl.Matrix
import com.google.ar.core.Plane
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.nio.FloatBuffer

/**
 * Renders subtle precision cyan outlines & translucent fills for detected ARCore planes.
 */
class ARPlaneRenderer {

    private var program: Int = 0
    private var mvpUniform: Int = 0
    private var colorUniform: Int = 0
    private var positionAttrib: Int = 0

    private val modelMatrix = FloatArray(16)
    private val mvpMatrix = FloatArray(16)
    private val vpMatrix = FloatArray(16)

    fun createOnGlThread() {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, VERTEX_SHADER)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, FRAGMENT_SHADER)
        program = GLES20.glCreateProgram().also {
            GLES20.glAttachShader(it, vs)
            GLES20.glAttachShader(it, fs)
            GLES20.glLinkProgram(it)
        }
        mvpUniform = GLES20.glGetUniformLocation(program, "u_Mvp")
        colorUniform = GLES20.glGetUniformLocation(program, "u_Color")
        positionAttrib = GLES20.glGetAttribLocation(program, "a_Position")
    }

    fun drawPlanes(planes: List<Plane>, viewMatrix: FloatArray, projectionMatrix: FloatArray) {
        if (planes.isEmpty() || program == 0) return

        Matrix.multiplyMM(vpMatrix, 0, projectionMatrix, 0, viewMatrix, 0)

        GLES20.glEnable(GLES20.GL_BLEND)
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA)
        GLES20.glDepthMask(false)
        GLES20.glUseProgram(program)
        GLES20.glEnableVertexAttribArray(positionAttrib)

        for (plane in planes) {
            val polygon = plane.polygon ?: continue
            val vertexCount = polygon.limit() / 2
            if (vertexCount < 3) continue

            plane.centerPose.toMatrix(modelMatrix, 0)
            Matrix.multiplyMM(mvpMatrix, 0, vpMatrix, 0, modelMatrix, 0)

            val fillCoords = FloatArray((vertexCount + 2) * 3)
            // Fan center at plane origin
            fillCoords[0] = 0f
            fillCoords[1] = 0f
            fillCoords[2] = 0f

            for (i in 0 until vertexCount) {
                val x = polygon.get(i * 2)
                val z = polygon.get(i * 2 + 1)
                val offset = (i + 1) * 3
                fillCoords[offset] = x
                fillCoords[offset + 1] = 0f
                fillCoords[offset + 2] = z
            }
            // Close fan
            val closeOffset = (vertexCount + 1) * 3
            fillCoords[closeOffset] = polygon.get(0)
            fillCoords[closeOffset + 1] = 0f
            fillCoords[closeOffset + 2] = polygon.get(1)

            val buffer = toFloatBuffer(fillCoords)
            GLES20.glUniformMatrix4fv(mvpUniform, 1, false, mvpMatrix, 0)
            GLES20.glVertexAttribPointer(positionAttrib, 3, GLES20.GL_FLOAT, false, 0, buffer)

            // Soft cyan fill
            if (plane.type == Plane.Type.VERTICAL) {
                GLES20.glUniform4f(colorUniform, 0.24f, 0.91f, 0.81f, 0.10f)
            } else {
                GLES20.glUniform4f(colorUniform, 0.0f, 0.82f, 0.70f, 0.12f)
            }
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, vertexCount + 2)

            // Crisp perimeter border
            buffer.position(3)
            GLES20.glLineWidth(2.5f)
            GLES20.glUniform4f(colorUniform, 0.0f, 0.82f, 0.70f, 0.45f)
            GLES20.glVertexAttribPointer(positionAttrib, 3, GLES20.GL_FLOAT, false, 0, buffer)
            GLES20.glDrawArrays(GLES20.GL_LINE_LOOP, 0, vertexCount)
        }

        GLES20.glDisableVertexAttribArray(positionAttrib)
        GLES20.glDepthMask(true)
        GLES20.glDisable(GLES20.GL_BLEND)
    }

    private fun compileShader(type: Int, source: String): Int {
        return GLES20.glCreateShader(type).also {
            GLES20.glShaderSource(it, source)
            GLES20.glCompileShader(it)
        }
    }

    private fun toFloatBuffer(values: FloatArray): FloatBuffer =
        ByteBuffer.allocateDirect(values.size * 4)
            .order(ByteOrder.nativeOrder())
            .asFloatBuffer()
            .apply {
                put(values)
                position(0)
            }

    companion object {
        private const val VERTEX_SHADER = """
            uniform mat4 u_Mvp;
            attribute vec4 a_Position;
            void main() {
                gl_Position = u_Mvp * a_Position;
            }
        """

        private const val FRAGMENT_SHADER = """
            precision mediump float;
            uniform vec4 u_Color;
            void main() {
                gl_FragColor = u_Color;
            }
        """
    }
}
