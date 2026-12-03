package com.example.shadowfighter

import android.graphics.*
import kotlin.math.abs
import kotlin.random.Random

enum class State { IDLE, WALK, JUMP, ATTACK_LIGHT, ATTACK_HEAVY, GUARD, SKILL, HIT, KO }

class Fighter(var x: Float, var y: Float, val isPlayer: Boolean, var name: String = "Fighter") {
    var charId = 0
    var groundY = 0f
    var vx = 0f; var vy = 0f
    var facing = if (isPlayer) 1 else -1
    var maxHp = if (isPlayer) 120 else 60
    var hp = maxHp
    var energy = 0f; val maxEnergy = 100f
    var state = State.IDLE
    var stateTime = 0f; var attackCooldown = 0f; var hitStun = 0f; var invincibleTime = 0f
    var isBoss = false; var onGround = true; var hasHitThisAttack = false
    var moveSpeed = if (isPlayer) 400f else 280f
    var lightDamage = 8; var heavyDamage = 15; var skillDamage = 30

    var inputLeft = false; var inputRight = false; var inputJump = false
    var inputAttackLight = false; var inputAttackHeavy = false
    var inputGuard = false; var inputSkill = false

    val width = 80f; val height = 160f
    val jumpForce = -900f; val gravity = 2000f
    private val lightDur = 0.30f; private val heavyDur = 0.50f; private val skillDur = 0.70f

    var animIdle: Animation? = null; var animWalk: Animation? = null
    var animAttackL: Animation? = null; var animAttackH: Animation? = null
    var animSkill: Animation? = null; var animHit: Animation? = null; var animKO: Animation? = null
    private var lastAnimState = State.IDLE

    var bodyColor = if (isPlayer) Color.parseColor("#4ade80") else Color.parseColor("#ef4444")
    private val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
    private val eyePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val hitboxPaint = Paint().apply { color = Color.argb(60, 255, 255, 0) }
    private val koPaint = Paint().apply { color = Color.argb(150, 255, 0, 0) }
    private val spritePaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)

    fun update(dt: Float, game: Game) {
        // --- 这里就是修复的地方，加上了正确的闭合括号 ---
        if (isPlayer) {
            if (charId == 0) {
                moveSpeed = 350f
                lightDamage = 8
                heavyDamage = 20
                skillDamage = 35
                bodyColor = Color.parseColor("#4ade80")
            } else if (charId == 1) {
                moveSpeed = 480f
                lightDamage = 12
                heavyDamage = 14
                skillDamage = 25
                bodyColor = Color.parseColor("#f87171")
            }
        } // <--- 之前这里少了一个大括号，加上就好了！
        // ---------------------------------------------

        stateTime += dt
        attackCooldown = (attackCooldown - dt).coerceAtLeast(0f)
        invincibleTime = (invincibleTime - dt).coerceAtLeast(0f)

        if (lastAnimState != state) { currentAnim()?.reset(); lastAnimState = state }
        currentAnim()?.update(dt)

        if (state == State.KO) {
            vy += gravity * dt; y += vy * dt
            if (y > groundY) { y = groundY; vy = 0f }
            return
        }
        if (hitStun > 0f) { hitStun -= dt; vx *= 0.9f; applyPhysics(dt); return }

        when (state) {
            State.ATTACK_LIGHT -> if (stateTime > lightDur) state = State.IDLE
            State.ATTACK_HEAVY -> if (stateTime > heavyDur) state = State.IDLE
            State.SKILL -> if (stateTime > skillDur) state = State.IDLE
            State.HIT -> if (stateTime > 0.3f) state = State.IDLE
            State.GUARD -> if (!inputGuard) state = State.IDLE
            else -> {}
        }

        if (isPlayer) updatePlayer(game) else updateAI(game)
        applyPhysics(dt)
    }

    private fun currentAnim(): Animation? = when (state) {
        State.IDLE -> animIdle; State.WALK -> animWalk
        State.ATTACK_LIGHT -> animAttackL; State.ATTACK_HEAVY -> animAttackH
        State.SKILL -> animSkill; State.HIT -> animHit; State.KO -> animKO
        else -> animIdle
    }

    private fun updatePlayer(game: Game) {
        if (state == State.IDLE || state == State.WALK) {
            when {
                inputAttackLight && attackCooldown <= 0f -> {
                    val idx = game.comboSystem.onAttackPressed()
                    state = if (idx >= 2) State.ATTACK_HEAVY else State.ATTACK_LIGHT
                    stateTime = 0f; attackCooldown = if (state == State.ATTACK_HEAVY) 0.35f else 0.15f
                    hasHitThisAttack = false; game.playSfx(if (state == State.ATTACK_HEAVY) SoundManager.SFX_HEAVY else SoundManager.SFX_HIT)
                }
                inputAttackHeavy && attackCooldown <= 0f -> {
                    state = State.ATTACK_HEAVY; stateTime = 0f; attackCooldown = heavyDur + 0.2f
                    hasHitThisAttack = false; game.playSfx(SoundManager.SFX_HEAVY)
                }
                inputSkill && energy >= (if (charId == 1) 40f else 50f) && attackCooldown <= 0f -> {
                    state = State.SKILL; stateTime = 0f
                    attackCooldown = skillDur + 0.30f
                    energy -= (if (charId == 1) 40f else 50f)
                    hasHitThisAttack = false; game.playSfx(SoundManager.SFX_SKILL)
                }
                inputGuard -> state = State.GUARD
                inputJump && onGround -> { vy = jumpForce; onGround = false; state = State.JUMP; game.playSfx(SoundManager.SFX_JUMP) }
            }
        }

        if (state == State.IDLE || state == State.WALK || state == State.GUARD) {
            when {
                inputLeft -> { vx = -moveSpeed; facing = -1; if (state != State.GUARD) state = State.WALK }
                inputRight -> { vx = moveSpeed; facing = 1; if (state != State.GUARD) state = State.WALK }
                else -> { vx = 0f; if (state == State.WALK) state = State.IDLE }
            }
        } else vx = 0f
    }

    private fun updateAI(game: Game) {
        val target = game.getPlayer() ?: return
        val dx = target.x - x; val dist = abs(dx)
        facing = if (dx > 0) 1 else -1
        if (state == State.HIT || state == State.GUARD) {
            if (state == State.GUARD && stateTime > 0.4f) state = State.IDLE
            vx = 0f; return
        }
        if (isBoss && hp < maxHp / 2 && attackCooldown <= 0f && dist < 200f && Random.nextFloat() < 0.01f) {
            state = State.GUARD; stateTime = 0f; attackCooldown = 0.5f; vx = 0f; return
        }
        if (attackCooldown <= 0f && dist < 130f) {
            state = State.ATTACK_LIGHT; stateTime = 0f
            attackCooldown = lightDur + if (isBoss) 0.4f else 0.8f
            hasHitThisAttack = false; vx = 0f
        } else if (dist > 120f) {
            vx = if (dx > 0) moveSpeed * 0.7f else -moveSpeed * 0.7f; state = State.WALK
        } else { vx = 0f; state = State.IDLE }
    }

    private fun applyPhysics(dt: Float) {
        x += vx * dt; vy += gravity * dt; y += vy * dt
        if (y >= groundY) {
            y = groundY; vy = 0f; onGround = true
            if (state == State.JUMP) state = State.IDLE
        } else onGround = false
    }

    fun takeDamage(amount: Int, fromX: Float): Int {
        if (invincibleTime > 0f || state == State.KO) return 0
        var actual = amount
        if (state == State.GUARD) actual = amount / 4
        else { state = State.HIT; stateTime = 0f; hitStun = 0.3f; invincibleTime = 0.2f; vx = if (fromX < x) 220f else -220f }
        hp -= actual
        energy = (energy + actual * 0.6f).coerceAtMost(maxEnergy)
        if (hp <= 0) { hp = 0; state = State.KO; stateTime = 0f; vx = 0f; vy = -400f }
        return actual
    }

    fun isAttacking() = state == State.ATTACK_LIGHT || state == State.ATTACK_HEAVY || state == State.SKILL

    fun getHitbox(): RectF? {
        if (!isAttacking()) return null
        val reach = when (state) { State.ATTACK_LIGHT -> 90f; State.ATTACK_HEAVY -> 120f; State.SKILL -> 170f; else -> return null }
        val top = y - height * 0.85f; val bottom = y - height * 0.15f
        return if (facing > 0) RectF(x, top, x + reach, bottom) else RectF(x - reach, top, x, bottom)
    }
    fun getBody(): RectF = RectF(x - width / 2, y - height, x + width / 2, y)
    fun getDamage(): Int = when (state) { State.ATTACK_LIGHT -> lightDamage; State.ATTACK_HEAVY -> heavyDamage; State.SKILL -> skillDamage; else -> 0 }

    fun draw(canvas: Canvas) {
        val bmp = currentAnim()?.current()
        if (bmp != null) {
            val destH = height
            val destW = destH * bmp.width / bmp.height.toFloat()
            val dst = RectF(x - destW / 2f, y - destH, x + destW / 2f, y)
            if (facing < 0) { canvas.save(); canvas.scale(-1f, 1f, x, y - destH / 2f); canvas.drawBitmap(bmp, null, dst, spritePaint); canvas.restore() }
            else canvas.drawBitmap(bmp, null, dst, spritePaint)
        } else {
            bodyPaint.color = bodyColor
            val body = getBody()

            if (charId == 0) {
                // RYU 的特征：体型稍宽，头上画一条红头带
                bodyPaint.color = Color.parseColor("#4ade80")
                canvas.drawRect(body.left - 5f, body.top, body.right + 5f, body.bottom, bodyPaint)

                // 画头
                canvas.drawCircle(x, y - height + 25f, 22f, headPaint)
                // 画红头带
                val bandPaint = Paint().apply { color = Color.RED }
                canvas.drawRect(x - 22f, y - height + 20f, x + 22f, y - height + 28f, bandPaint)
                // 画眼睛
                canvas.drawCircle(x + facing * 8f, y - height + 18f, 4f, eyePaint)

            } else {
                // KEN 的特征：体型偏瘦，头顶画金色刺猬头
                bodyPaint.color = Color.parseColor("#f87171")
                canvas.drawRect(body.left + 5f, body.top - 10f, body.right - 5f, body.bottom, bodyPaint)

                // 画头
                canvas.drawCircle(x, y - height + 25f, 20f, headPaint)

                // 画刺猬头
                val hairPaint = Paint().apply { color = Color.YELLOW }
                canvas.drawCircle(x, y - height + 10f, 15f, hairPaint)
                canvas.drawCircle(x - 10f, y - height + 15f, 10f, hairPaint)
                canvas.drawCircle(x + 10f, y - height + 15f, 10f, hairPaint)
                // 画眼睛
                canvas.drawCircle(x + facing * 6f, y - height + 22f, 4f, eyePaint)
            }
        }
        if (isAttacking()) getHitbox()?.let { canvas.drawRect(it, hitboxPaint) }
        if (state == State.KO && bmp == null) canvas.drawRect(getBody(), koPaint)
    }
}