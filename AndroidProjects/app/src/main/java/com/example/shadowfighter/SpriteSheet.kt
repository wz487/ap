package com.example.shadowfighter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache

class SpriteSheet(context: Context, resID: Int, val frameW: Int, val frameH: Int) {
    val bitmap: Bitmap? = try {
        // drawable/ is treated as mdpi; keep the authored 128px frame grid.
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, resID, opts)
    } catch (_: Exception) { null }

    val cols: Int = if (bitmap != null) bitmap.width / frameW else 0
    val rows: Int = if (bitmap != null) bitmap.height / frameH else 0
    val totalFrames: Int = cols * rows
    private val cache = LruCache<Int, Bitmap>(128)

    fun getFrame(index: Int): Bitmap? {
        val bmp = bitmap ?: return null
        if (index < 0 || index >= totalFrames) return null
        cache.get(index)?.let { return it }
        val c = index % cols
        val r = index / cols
        return try {
            val b = Bitmap.createBitmap(bmp, c * frameW, r * frameH, frameW, frameH)
            cache.put(index, b)
            b
        } catch (_: Exception) { null }
    }

    fun getAllFrames(): List<Bitmap> {
        val list = mutableListOf<Bitmap>()
        for (i in 0 until totalFrames) {
            getFrame(i)?.let { list.add(it) }
        }
        return list
    }
}