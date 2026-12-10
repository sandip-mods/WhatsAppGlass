package io.github.sandip_mods.whatsappglass.pill

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

/**
 * The pill: a rounded frost fill living inside the bar's ViewOverlay so it
 * inherits every bar transformation (press, rubber-band, compact shrink).
 */
@SuppressLint("ViewConstructor")
internal class PillView(context: Context) : View(context) {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    var color: Int = 0
        set(value) {
            if (field == value) return
            field = value
            invalidate()
        }

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        if (w <= 0f || h <= 0f || color ushr 24 == 0) return
        val r = minOf(minOf(w, h) * 0.46f, w / 2f)
        paint.color = color
        canvas.drawRoundRect(0f, 0f, w, h, r, r, paint)
    }
}
