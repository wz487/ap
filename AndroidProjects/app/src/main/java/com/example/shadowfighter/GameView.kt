package com.example.shadowfighter

import android.content.Context
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView

class GameView(context: Context) : SurfaceView(context), SurfaceHolder.Callback {
    private var thread: GameThread? = null
    private val game = Game(context)

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        if (thread == null) {
            thread = GameThread(holder, game)
            thread?.running = true
            thread?.start()
        }
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
        game.screenWidth = width
        game.screenHeight = height
        game.init()
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
        thread?.running = false
        try { thread?.join(1000) } catch (_: InterruptedException) {}
        thread = null
    }

    fun resume() {
        thread?.let {
            if (!it.running) {
                it.running = true
                it.start()
            }
        }
    }

    fun pause() {
        thread?.running = false
    }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        game.handleTouch(event)
        return true
    }
}