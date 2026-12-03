package com.example.shadowfighter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.hypot

class Joystick {
    var baseX = 0f
    var baseY = 0f
    var knobX = 0f
    var knobY = 0f
    var radius = 150f
    var dx = 0f
    var dy = 0f
    var active = false
    var baseSprite: Bitmap? = null
    var knobSprite: Bitmap? = null
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun setCenter(cx: Float, cy: Float) {
        baseX = cx; baseY = cy; knobX = cx; knobY = cy
    }

    fun onDown(x: Float, y: Float) {
        active = true
        knobX = x; knobY = y
        updateVector(x, y)
    }

    fun onMove(x: Float, y: Float) {
        if (!active) return
        updateVector(x, y)
    }

    private fun updateVector(x: Float, y: Float) {
        var ddx = x - baseX
        var ddy = y - baseY
        val dist = hypot(ddx.toDouble(), ddy.toDouble()).toFloat()
        if (dist > radius) {
            ddx = ddx / dist * radius
            ddy = ddy / dist * radius
        }
        knobX = baseX + ddx
        knobY = baseY + ddy
        dx = ddx / radius
        dy = ddy / radius
    }

    fun onUp() {
        active = false
        dx = 0f; dy = 0f
        knobX = baseX; knobY = baseY
    }

    fun draw(canvas: Canvas, basePaint: Paint, knobPaint: Paint) {
        val base = baseSprite
        if (base != null) {
            canvas.drawBitmap(base, null, RectF(baseX - radius, baseY - radius, baseX + radius, baseY + radius), spritePaint)
        } else {
            canvas.drawCircle(baseX, baseY, radius, basePaint)
        }
        val knobR = radius * 0.4f
        val knob = knobSprite
        if (knob != null) {
            canvas.drawBitmap(knob, null, RectF(knobX - knobR, knobY - knobR, knobX + knobR, knobY + knobR), spritePaint)
        } else {
            canvas.drawCircle(knobX, knobY, knobR, knobPaint)
        }
    }
}