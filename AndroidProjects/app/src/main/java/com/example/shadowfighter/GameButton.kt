package com.example.shadowfighter

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF

class GameButton(val label: String, var cx: Float, var cy: Float, var radius: Float, val onPress: () -> Unit) {
    var pressed = false
    var sprite: Bitmap? = null

    private val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textAlign = Paint.Align.CENTER; isFakeBoldText = true }
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun draw(canvas: Canvas) {
        val icon = sprite
        if (icon != null) {
            val rad = if (pressed) radius * 1.06f else radius
            spritePaint.alpha = if (pressed) 255 else 225
            canvas.drawBitmap(icon, null, RectF(cx - rad, cy - rad, cx + rad, cy + rad), spritePaint)
            return
        }
        bgPaint.color = if (pressed) Color.parseColor("#60a5fa") else Color.parseColor("#2563eb")
        bgPaint.alpha = if (pressed) 255 else 170
        canvas.drawCircle(cx, cy, radius, bgPaint)
        canvas.drawCircle(cx, cy, radius, ringPaint)
        if (label.isNotEmpty()) {
            textPaint.textSize = radius * 0.85f
            val fm = textPaint.fontMetrics
            canvas.drawText(label, cx, cy - (fm.descent - fm.ascent) / 2 - fm.descent, textPaint)
        }
    }
}