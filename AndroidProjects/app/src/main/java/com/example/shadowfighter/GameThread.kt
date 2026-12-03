package com.example.shadowfighter

import android.graphics.Canvas
import android.view.SurfaceHolder

class GameThread(
    private val holder: SurfaceHolder,
    private val game: Game
) : Thread() {
    @Volatile var running = false
    private val targetFPS = 60L
    private val frameTime = 1000L / targetFPS

    override fun run() {
        while (running) {
            val start = System.nanoTime()
            var canvas: Canvas? = null
            try {
                canvas = holder.lockCanvas()
                if (canvas != null) {
                    synchronized(holder) {
                        game.update()
                        game.draw(canvas)
                    }
                }
            } catch (_: Exception) {
            } finally {
                if (canvas != null) {
                    try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
                }
            }
            val elapsed = (System.nanoTime() - start) / 1_000_000
            val wait = frameTime - elapsed
            if (wait > 0) {
                try { sleep(wait) } catch (_: InterruptedException) {}
            }
        }
    }
}