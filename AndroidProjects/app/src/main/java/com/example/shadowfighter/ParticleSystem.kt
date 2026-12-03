package com.example.shadowfighter

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import kotlin.random.Random

class ParticleSystem {
    private class Particle(
        var x: Float, var y: Float, var vx: Float, var vy: Float,
        var life: Float, var maxLife: Float, var color: Int, var size: Float
    )

    private val particles = ArrayList<Particle>(256)
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    fun emitHit(x: Float, y: Float, color: Int = Color.YELLOW, count: Int = 12) {
        repeat(count) {
            particles.add(Particle(
                x, y, Random.nextFloat() * 600f - 300f, Random.nextFloat() * -500f - 80f,
                0.45f, 0.45f, color, Random.nextFloat() * 8f + 3f
            ))
        }
    }

    fun emitSkill(x: Float, y: Float) {
        emitHit(x, y, Color.CYAN, 28)
        emitHit(x, y, Color.WHITE, 18)
    }

    fun update(dt: Float) {
        val it = particles.iterator()
        while (it.hasNext()) {
            val p = it.next()
            p.life -= dt
            if (p.life <= 0f) { it.remove(); continue }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 1500f * dt
        }
    }

    fun draw(canvas: Canvas) {
        for (p in particles) {
            paint.color = p.color
            paint.alpha = ((p.life / p.maxLife) * 255).toInt().coerceIn(0, 255)
            canvas.drawCircle(p.x, p.y, p.size, paint)
        }
    }
    fun clear() = particles.clear()
}