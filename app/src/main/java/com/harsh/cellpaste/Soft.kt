package com.harsh.cellpaste

import android.content.Context
import android.graphics.*
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.animation.OvershootInterpolator
import android.widget.Button

/** Neumorphic surface: light shadow top-left, dark shadow bottom-right. */
class Soft(private val fill: Int, private val d: Float) : Drawable() {
    private val p = Paint(Paint.ANTI_ALIAS_FLAG)
    override fun draw(c: Canvas) {
        val r = RectF(bounds).apply { inset(8 * d, 8 * d) }
        p.color = fill
        p.setShadowLayer(6 * d, -3 * d, -3 * d, Color.WHITE)
        c.drawRoundRect(r, 20 * d, 20 * d, p)
        p.setShadowLayer(6 * d, 3 * d, 4 * d, 0x33000000)
        c.drawRoundRect(r, 20 * d, 20 * d, p)
    }
    override fun setAlpha(a: Int) {}
    override fun setColorFilter(f: ColorFilter?) {}
    @Deprecated("Deprecated in Java")
    override fun getOpacity() = PixelFormat.TRANSLUCENT
}

const val BG = 0xFFF0F0F3.toInt()
const val CORAL = 0xFFFF4D67.toInt()
const val ORANGE = 0xFFFFA63D.toInt()
const val NAVY = 0xFF1F2235.toInt()

fun Context.softButton(label: String, color: Int = NAVY, onTap: (Button) -> Unit) = Button(this).apply {
    text = label
    isAllCaps = false
    textSize = 13f
    setTextColor(color)
    stateListAnimator = null
    background = Soft(BG, resources.displayMetrics.density)
    setOnTouchListener { v, e ->
        val down = e.action == MotionEvent.ACTION_DOWN
        if (down || e.action == MotionEvent.ACTION_UP || e.action == MotionEvent.ACTION_CANCEL)
            v.animate().scaleX(if (down) .92f else 1f).scaleY(if (down) .92f else 1f)
                .setInterpolator(OvershootInterpolator(3f)).setDuration(180).start()
        false
    }
    setOnClickListener { onTap(this) }
}
