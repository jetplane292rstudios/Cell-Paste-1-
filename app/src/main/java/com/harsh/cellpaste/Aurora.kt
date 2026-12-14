package com.harsh.cellpaste

import android.content.Context
import android.graphics.*
import android.os.SystemClock
import android.widget.FrameLayout
import kotlin.math.cos
import kotlin.math.sin

/** Drifting colour orbs and rising sparks. With glow = true, also draws a rotating neon border. */
class Aurora(c: Context, private val glow: Boolean = false) : FrameLayout(c) {
    init { setWillNotDraw(false) }

    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    private val colors = intArrayOf(CORAL, ORANGE, 0xFF6C7BFF.toInt(), 0xFF35D0BA.toInt())
    private val turn = Matrix()

    override fun onDraw(c: Canvas) {
        val t = SystemClock.uptimeMillis() / 1000f
        val w = width.toFloat()
        val h = height.toFloat()
        val d = resources.displayMetrics.density
        colors.forEachIndexed { i, color ->
            val x = w * (.5f + .45f * sin(t * (.5f + i * .13f) + i * 2))
            val y = h * (.5f + .45f * cos(t * (.4f + i * .11f) + i))
            val r = w * .55f
            p.shader = RadialGradient(x, y, r, color and 0x00FFFFFF or 0x55000000, color and 0x00FFFFFF, Shader.TileMode.CLAMP)
            c.drawCircle(x, y, r, p)
        }
        p.shader = null
        for (i in 0 until 24) {
            val y = h - ((t * (20 + i % 7 * 9) * d + i * 137 * d) % (h + 1))
            val x = (i * .618f % 1f) * w + sin(t * 2 + i) * 8 * d
            p.color = colors[i % 4] and 0x00FFFFFF or 0x88000000.toInt()
            c.drawCircle(x, y, (1.5f + i % 3) * d, p)
        }
        if (glow) {
            val sweep = SweepGradient(w / 2, h / 2, colors + colors[0], null)
            turn.setRotate(t * 90 % 360, w / 2, h / 2)
            sweep.setLocalMatrix(turn)
            p.shader = sweep
            p.style = Paint.Style.STROKE
            p.strokeWidth = (3 + sin(t * 4)) * d
            c.drawRoundRect(10 * d, 10 * d, w - 10 * d, h - 10 * d, 20 * d, 20 * d, p)
            p.style = Paint.Style.FILL
            p.shader = null
        }
        postInvalidateOnAnimation()
    }
}
