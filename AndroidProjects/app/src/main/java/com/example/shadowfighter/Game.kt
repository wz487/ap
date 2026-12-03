package com.example.shadowfighter

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.MotionEvent
import kotlin.math.hypot

enum class GameScreen { TITLE, CHARACTER_SELECT, TUTORIAL, PLAYING, PAUSED, SETTINGS, LEVEL_CLEAR, VICTORY, DEFEAT }

class Game(private val context: Context) {
    var screenWidth = 0; var screenHeight = 0; var screen = GameScreen.TITLE
    private var player: Fighter? = null
    private val enemies = mutableListOf<Fighter>()
    private var currentLevel = 0
    private val levels = LevelLoader.load(context)
    private val totalLevels get() = levels.size
    private var levelWidth = 3000f; private var cameraX = 0f; private var groundY = 0f
    private val joystick = Joystick(); private val buttons = mutableListOf<GameButton>()
    private var joystickPointerId = -1; private var lastTime = 0L

    val comboSystem = ComboSystem(); private val particles = ParticleSystem()
    private val sound = SoundManager(context); val save = SaveManager(context)
    var selectedChar = 0; var score = 0

    private val bgPaint = Paint().apply { color = Color.parseColor("#0f0f1e") }
    private val groundPaint = Paint().apply { color = Color.parseColor("#2a2a4a") }
    private val farPaint = Paint().apply { color = Color.parseColor("#1a1a35") }
    private val hpBgPaint = Paint().apply { color = Color.parseColor("#333333") }
    private val hpPaint = Paint().apply { color = Color.parseColor("#dc2626") }
    private val energyPaint = Paint().apply { color = Color.parseColor("#22d3ee") }
    private val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; style = Paint.Style.STROKE; strokeWidth = 4f }
    private val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 50f }
    private val joystickBase = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(120, 200, 200, 200) }
    private val joystickKnob = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.argb(200, 100, 150, 255) }
    private val overlayPaint = Paint().apply { color = Color.argb(180, 0, 0, 0) }
    private val menuBtnPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#2563eb"); alpha = 200 }
    private val bitmapPaint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
    private var bgFar: Bitmap? = null
    private var bgGround: Bitmap? = null

    private class PlayerSprites(val idle: Animation, val walk: Animation, val atkL: Animation, val atkH: Animation, val skill: Animation, val hit: Animation, val ko: Animation)
    private var playerSprites: PlayerSprites? = null

    fun init() {
        groundY = screenHeight * 0.75f
        val scale = minOf(screenWidth / 1920f, screenHeight / 1080f)
        joystick.radius = 150f * scale
        joystick.setCenter(screenWidth * 0.15f, screenHeight * 0.78f)
        setupButtons(scale)

        try {
            sound.loadSfx(context, SoundManager.SFX_HIT, R.raw.sfx_hit)
            sound.loadSfx(context, SoundManager.SFX_HEAVY, R.raw.sfx_heavy)
            sound.loadSfx(context, SoundManager.SFX_SKILL, R.raw.sfx_skill)
            sound.loadSfx(context, SoundManager.SFX_JUMP, R.raw.sfx_jump)
            sound.loadSfx(context, SoundManager.SFX_KO, R.raw.sfx_ko)
        } catch (_: Exception) {}
        sound.setVolumes(save.sfxVolume, save.bgmVolume)
        try { sound.playBgm(context, R.raw.bgm_main) } catch (_: Exception) {}

        loadPlayerSprites()
        loadBackgrounds()
        loadControlSprites()
        selectedChar = save.selectedChar
        loadLevel(0)
    }

    private fun setupButtons(scale: Float) {
        buttons.clear()
        val r = 75f * scale; val bx = screenWidth * 0.82f; val by = screenHeight * 0.76f
        buttons.add(GameButton("A", bx - 2f * r, by, r) {})
        buttons.add(GameButton("B", bx, by - r, r) {})
        buttons.add(GameButton("S", bx, by + r * 1.5f, r) {})
        buttons.add(GameButton("J", bx - 3.5f * r, by + r * 2f, r * 0.85f) {})
        buttons.add(GameButton("G", bx - 3.5f * r, by - r * 0.5f, r * 0.85f) {})
        buttons.add(GameButton("II", screenWidth - 70f * scale, 70f * scale, 45f * scale) {})
    }

    private fun loadPlayerSprites() {
        try {
            val idle = SpriteSheet(context, R.drawable.player_idle, 128, 128)
            val walk = SpriteSheet(context, R.drawable.player_walk, 128, 128)
            val atkL = SpriteSheet(context, R.drawable.player_attack_l, 128, 128)
            val atkH = SpriteSheet(context, R.drawable.player_attack_h, 128, 128)
            val skill = SpriteSheet(context, R.drawable.player_skill, 128, 128)
            val hit = SpriteSheet(context, R.drawable.player_hit, 128, 128)
            val ko = SpriteSheet(context, R.drawable.player_ko, 128, 128)

            playerSprites = PlayerSprites(
                Animation(idle.getAllFrames(), 0.12f, true), Animation(walk.getAllFrames(), 0.10f, true),
                Animation(atkL.getAllFrames(), 0.08f, false), Animation(atkH.getAllFrames(), 0.10f, false),
                Animation(skill.getAllFrames(), 0.10f, false), Animation(hit.getAllFrames(), 0.10f, false),
                Animation(ko.getAllFrames(), 0.15f, false)
            )
        } catch (_: Exception) { playerSprites = null }
    }

    private fun decodeRaw(resId: Int): Bitmap? = try {
        val opts = BitmapFactory.Options().apply { inScaled = false }
        BitmapFactory.decodeResource(context.resources, resId, opts)
    } catch (_: Exception) { null }

    private fun loadBackgrounds() {
        bgFar = decodeRaw(R.drawable.bg_far)
        bgGround = decodeRaw(R.drawable.bg_ground)
    }

    private fun loadControlSprites() {
        val icons = intArrayOf(R.drawable.btn_attack, R.drawable.btn_heavy, R.drawable.btn_skill, R.drawable.btn_jump, R.drawable.btn_guard)
        for (i in icons.indices) buttons.getOrNull(i)?.sprite = decodeRaw(icons[i])
        joystick.baseSprite = decodeRaw(R.drawable.joystick_base)
        joystick.knobSprite = decodeRaw(R.drawable.joystick_knob)
    }

    fun loadLevel(index: Int) {
        if (levels.isEmpty()) return
        val cfg = levels[index.coerceIn(0, levels.size - 1)]
        currentLevel = index; levelWidth = cfg.width; enemies.clear(); particles.clear(); comboSystem.reset(); cameraX = 0f
        player = Fighter(200f, groundY, true).apply {
            this.groundY = this@Game.groundY; hp = 120; maxHp = 120
            this.charId=selectedChar
        }
        playerSprites?.let { s ->
            player?.animIdle = s.idle; player?.animWalk = s.walk; player?.animAttackL = s.atkL
            player?.animAttackH = s.atkH; player?.animSkill = s.skill; player?.animHit = s.hit; player?.animKO = s.ko
        }
        for (e in cfg.enemies) {
            enemies.add(Fighter(e.x, groundY, false, e.name).apply {
                this.groundY = this@Game.groundY; maxHp = e.hp; hp = e.hp; isBoss = e.type != "grunt"
                moveSpeed = if (e.type == "boss") 340f else if (e.type == "midboss") 300f else 260f
                bodyColor = if (e.type == "boss") Color.parseColor("#f59e0b") else if (e.type == "midboss") Color.parseColor("#a855f7") else Color.parseColor("#ef4444")
            })
        }
        try { if (cfg.bgm == "bgm_boss") sound.playBgm(context, R.raw.bgm_boss) else sound.playBgm(context, R.raw.bgm_main) } catch (_: Exception) {}
        screen = GameScreen.PLAYING; lastTime = 0L
    }

    fun getPlayer() = player
    fun playSfx(id: Int) = sound.play(id)

    fun update() {
        val now = System.currentTimeMillis()
        if (lastTime == 0L) { lastTime = now; return }
        var dt = (now - lastTime) / 1000f; lastTime = now; if (dt > 0.05f) dt = 0.05f
        comboSystem.update(dt); particles.update(dt)
        if (screen != GameScreen.PLAYING) return
        val p = player ?: return

        p.inputLeft = joystick.dx < -0.25f; p.inputRight = joystick.dx > 0.25f
        p.inputJump = buttons.getOrNull(3)?.pressed ?: false; p.inputGuard = buttons.getOrNull(4)?.pressed ?: false
        p.inputAttackLight = buttons.getOrNull(0)?.pressed ?: false; p.inputAttackHeavy = buttons.getOrNull(1)?.pressed ?: false
        p.inputSkill = buttons.getOrNull(2)?.pressed ?: false

        if (buttons.getOrNull(5)?.pressed == true) { screen = GameScreen.PAUSED; sound.pauseBgm(); return }

        p.update(dt, this); p.x = p.x.coerceIn(40f, levelWidth - 40f)
        for (e in enemies) { if (e.state != State.KO) e.update(dt, this); e.x = e.x.coerceIn(40f, levelWidth - 40f) }

        if (!p.hasHitThisAttack) {
            p.getHitbox()?.let { hb ->
                for (e in enemies) {
                    if (e.state != State.KO && RectF.intersects(hb, e.getBody())) {
                        val dmg = e.takeDamage(p.getDamage(), p.x)
                        p.hasHitThisAttack = true
                        if (dmg > 0) {
                            comboSystem.onHit(); score += dmg; particles.emitHit(e.x, e.y - e.height / 2, Color.RED)
                            if (p.state == State.SKILL) particles.emitSkill(e.x, e.y - e.height / 2)
                            if (e.state == State.KO) sound.play(SoundManager.SFX_KO)
                        }
                        break
                    }
                }
            }
        }

        for (e in enemies) {
            if (e.state == State.KO || e.hasHitThisAttack) continue
            e.getHitbox()?.let { hb ->
                if (RectF.intersects(hb, p.getBody())) {
                    val dmg = p.takeDamage(e.getDamage(), e.x)
                    e.hasHitThisAttack = true
                    if (dmg > 0) { particles.emitHit(p.x, p.y - p.height / 2, Color.YELLOW); sound.play(SoundManager.SFX_HIT) }
                }
            }
        }

        if (enemies.all { it.state == State.KO }) {
            save.highScore = maxOf(save.highScore, score)
            if (currentLevel < totalLevels - 1) { save.unlockedLevel = maxOf(save.unlockedLevel, currentLevel + 1); screen = GameScreen.LEVEL_CLEAR }
            else screen = GameScreen.VICTORY
        }
        if (p.state == State.KO) { save.highScore = maxOf(save.highScore, score); screen = GameScreen.DEFEAT }

        val targetCam = (p.x - screenWidth / 2f).coerceIn(0f, (levelWidth - screenWidth).coerceAtLeast(0f))
        cameraX += (targetCam - cameraX) * 0.12f
    }

    fun draw(canvas: Canvas) {
        canvas.drawColor(bgPaint.color)
        when (screen) {
            GameScreen.TITLE -> drawTitle(canvas)
            GameScreen.CHARACTER_SELECT -> drawCharacterSelect(canvas)
            GameScreen.TUTORIAL -> drawTutorial(canvas)
            GameScreen.PLAYING -> { drawWorld(canvas); drawHUD(canvas); drawControls(canvas) }
            GameScreen.PAUSED -> { drawWorld(canvas); drawHUD(canvas); drawPauseMenu(canvas) }
            GameScreen.SETTINGS -> drawSettings(canvas)
            GameScreen.LEVEL_CLEAR -> { drawWorld(canvas); drawHUD(canvas); drawCenterOverlay(canvas, "LEVEL ${currentLevel + 1} CLEAR!", "TAP TO CONTINUE") }
            GameScreen.VICTORY -> { drawWorld(canvas); drawHUD(canvas); drawCenterOverlay(canvas, "VICTORY!", "SCORE: $score   TAP TO RESTART") }
            GameScreen.DEFEAT -> { drawWorld(canvas); drawHUD(canvas); drawCenterOverlay(canvas, "DEFEAT...", "SCORE: $score   TAP TO RETRY") }
        }
    }

    private fun drawTitle(canvas: Canvas) {
        textPaint.textSize = 110f; textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("섀도 파이터", screenWidth / 2f, screenHeight * 0.35f, textPaint)
        textPaint.textSize = 45f
        canvas.drawText("화면을 터치하여 시작", screenWidth / 2f, screenHeight * 0.60f, textPaint)
        canvas.drawText("최고 점수: ${save.highScore}", screenWidth / 2f, screenHeight * 0.68f, textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawCharacterSelect(canvas: Canvas) {
        textPaint.textSize = 70f; textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("캐릭터 선택", screenWidth / 2f, screenHeight * 0.15f, textPaint)
        val names = listOf("RYU", "KEN"); val colors = listOf(Color.parseColor("#4ade80"), Color.parseColor("#f87171"))
        for (i in names.indices) {
            val cx = screenWidth * (0.35f + i * 0.30f); val cy = screenHeight * 0.5f
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = colors[i]; alpha = if (selectedChar == i) 255 else 120 }
            canvas.drawCircle(cx, cy, 100f, paint)
            if (selectedChar == i) canvas.drawCircle(cx, cy, 120f, outlinePaint)
            textPaint.textSize = 45f; canvas.drawText(names[i], cx, cy + 180f, textPaint)
        }
        textPaint.textSize = 35f; canvas.drawText("화면을 터치하여 선택", screenWidth / 2f, screenHeight * 0.9f, textPaint); textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawTutorial(canvas: Canvas) {
        textPaint.textSize = 70f; textPaint.textAlign = Paint.Align.CENTER
        canvas.drawText("조작 방법", screenWidth / 2f, screenHeight * 0.12f, textPaint)
        textPaint.textSize = 38f
        val lines = listOf("왼쪽 화면: 가상 조이스틱 (좌우 이동)", "A: 약공격 (3회 연속 시 콤보)", "B: 강공격", "S: 필살기 (에너지 50 필요)", "J: 점프 G: 방어", "모든 적을 물리치고 스테이지를 클리어하세요", "화면을 터치하여 계속")
        for (i in lines.indices) canvas.drawText(lines[i], screenWidth / 2f, screenHeight * (0.25f + i * 0.09f), textPaint)
        textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawWorld(canvas: Canvas) {
        val far = bgFar
        if (far != null) drawCoverTiled(canvas, far, cameraX * 0.4f) else {
            canvas.save(); canvas.translate(-cameraX * 0.4f, 0f)
            for (i in 0 until 12) canvas.drawRect(i * 500f + 100f, groundY - 550f, i * 500f + 400f, groundY, farPaint)
            canvas.restore()
        }
        canvas.save(); canvas.translate(-cameraX, 0f)
        val ground = bgGround
        if (ground != null && screenHeight > 0) {
            val dw = ground.width * (screenHeight / ground.height.toFloat())
            var x = 0f
            while (x < levelWidth) {
                canvas.drawBitmap(ground, null, RectF(x, 0f, x + dw, screenHeight.toFloat()), bitmapPaint)
                x += dw
            }
        } else canvas.drawRect(0f, groundY, levelWidth, screenHeight.toFloat(), groundPaint)
        for (e in enemies) e.draw(canvas)
        player?.let { it.draw(canvas) }; particles.draw(canvas)
        canvas.restore()
    }

    private fun drawCoverTiled(canvas: Canvas, bmp: Bitmap, scroll: Float) {
        val dw = bmp.width * (screenHeight / bmp.height.toFloat())
        if (dw <= 0f) return
        var x = -(scroll % dw)
        if (x > 0f) x -= dw
        while (x < screenWidth) {
            canvas.drawBitmap(bmp, null, RectF(x, 0f, x + dw, screenHeight.toFloat()), bitmapPaint)
            x += dw
        }
    }

    private fun drawHUD(canvas: Canvas) {
        val p = player ?: return
        val barW = screenWidth * 0.38f; val barH = 34f; val x = 40f; val y = 50f
        canvas.drawRect(x, y, x + barW, y + barH, hpBgPaint); canvas.drawRect(x, y, x + barW * (p.hp.toFloat() / p.maxHp), y + barH, hpPaint); canvas.drawRect(x, y, x + barW, y + barH, outlinePaint)
        val eY = y + barH + 8f; canvas.drawRect(x, eY, x + barW, eY + 18f, hpBgPaint); canvas.drawRect(x, eY, x + barW * (p.energy / p.maxEnergy), eY + 18f, energyPaint); canvas.drawRect(x, eY, x + barW, eY + 18f, outlinePaint)
        textPaint.textSize = 38f; textPaint.textAlign = Paint.Align.RIGHT
        canvas.drawText("스테이지: ${currentLevel + 1}/$totalLevels", screenWidth - 130f, 80f, textPaint)
        canvas.drawText("점수: $score", screenWidth - 130f, 125f, textPaint); textPaint.textAlign = Paint.Align.LEFT
        canvas.save(); canvas.translate(-cameraX, 0f)
        for (e in enemies) {
            if (e.isBoss || e.state == State.KO) continue
            val w = 80f; val hx = e.x - w / 2; val hy = e.y - e.height - 25f
            canvas.drawRect(hx, hy, hx + w, hy + 10f, hpBgPaint); canvas.drawRect(hx, hy, hx + w * (e.hp.toFloat() / e.maxHp), hy + 10f, Color.RED.let { Paint().apply { color = it } })
        }
        canvas.restore()
        val boss = enemies.firstOrNull { it.isBoss && it.state != State.KO }
        if (boss != null) {
            val bw = screenWidth * 0.6f; val bx = (screenWidth - bw) / 2f; val by = 150f
            canvas.drawRect(bx, by, bx + bw, by + 26f, hpBgPaint); canvas.drawRect(bx, by, bx + bw * (boss.hp.toFloat() / boss.maxHp), by + 26f, hpPaint); canvas.drawRect(bx, by, bx + bw, by + 26f, outlinePaint)
            textPaint.textSize = 32f; textPaint.textAlign = Paint.Align.CENTER; canvas.drawText(boss.name, screenWidth / 2f, by - 10f, textPaint); textPaint.textAlign = Paint.Align.LEFT
        }
        if (comboSystem.displayCombo > 1) {
            textPaint.textSize = 65f; textPaint.textAlign = Paint.Align.CENTER; textPaint.color = Color.YELLOW
            canvas.drawText("${comboSystem.displayCombo} 콤보!", screenWidth * 0.5f, screenHeight * 0.3f, textPaint)
            textPaint.color = Color.WHITE; textPaint.textAlign = Paint.Align.LEFT
        }
    }

    private fun drawControls(canvas: Canvas) { joystick.draw(canvas, joystickBase, joystickKnob); for (b in buttons) b.draw(canvas) }

    private fun drawCenterOverlay(canvas: Canvas, title: String, sub: String) {
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), overlayPaint)
        textPaint.textSize = 90f; textPaint.textAlign = Paint.Align.CENTER; canvas.drawText(title, screenWidth / 2f, screenHeight * 0.42f, textPaint)
        textPaint.textSize = 45f; canvas.drawText(sub, screenWidth / 2f, screenHeight * 0.58f, textPaint); textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawPauseMenu(canvas: Canvas) {
        canvas.drawRect(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat(), overlayPaint)
        textPaint.textSize = 90f; textPaint.textAlign = Paint.Align.CENTER; canvas.drawText("일시정지", screenWidth / 2f, screenHeight * 0.25f, textPaint)
        drawMenuButton(canvas, "계속하기", screenHeight * 0.42f); drawMenuButton(canvas, "설정", screenHeight * 0.56f); drawMenuButton(canvas, "타이틀 화면", screenHeight * 0.70f); textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawMenuButton(canvas: Canvas, label: String, y: Float) {
        val w = screenWidth * 0.4f; val h = 110f; val rect = RectF((screenWidth - w) / 2f, y, (screenWidth + w) / 2f, y + h)
        canvas.drawRoundRect(rect, 20f, 20f, menuBtnPaint); canvas.drawRoundRect(rect, 20f, 20f, outlinePaint)
        textPaint.textSize = 50f; textPaint.textAlign = Paint.Align.CENTER
        val fm = textPaint.fontMetrics; canvas.drawText(label, screenWidth / 2f, y + h / 2f - (fm.descent - fm.ascent) / 2 - fm.descent, textPaint); textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawSettings(canvas: Canvas) {
        canvas.drawColor(bgPaint.color)
        textPaint.textSize = 80f; textPaint.textAlign = Paint.Align.CENTER; canvas.drawText("SETTINGS", screenWidth / 2f, screenHeight * 0.15f, textPaint)
        drawSlider(canvas, "BGM", save.bgmVolume, screenHeight * 0.35f); drawSlider(canvas, "SFX", save.sfxVolume, screenHeight * 0.55f)
        drawMenuButton(canvas, "BACK", screenHeight * 0.78f); textPaint.textAlign = Paint.Align.LEFT
    }

    private fun drawSlider(canvas: Canvas, label: String, value: Float, y: Float) {
        textPaint.textSize = 45f; textPaint.textAlign = Paint.Align.LEFT; canvas.drawText(label, screenWidth * 0.15f, y - 20f, textPaint)
        val barX = screenWidth * 0.15f; val barW = screenWidth * 0.7f; val barH = 30f
        val sliderBgPaint = Paint().apply { color = Color.parseColor("#333333") }
        val sliderFillPaint = Paint().apply { color = Color.parseColor("#22d3ee") }
        canvas.drawRect(barX, y, barX + barW, y + barH, sliderBgPaint); canvas.drawRect(barX, y, barX + barW * value, y + barH, sliderFillPaint); canvas.drawRect(barX, y, barX + barW, y + barH, outlinePaint)
        textPaint.textAlign = Paint.Align.RIGHT; canvas.drawText("${(value * 100).toInt()}%", barX + barW, y - 20f, textPaint); textPaint.textAlign = Paint.Align.LEFT
    }

    fun handleTouch(event: MotionEvent) {
        when (screen) {
            GameScreen.TITLE -> if (event.action == MotionEvent.ACTION_DOWN) screen = if (!save.tutorialShown) GameScreen.TUTORIAL else GameScreen.CHARACTER_SELECT
            GameScreen.CHARACTER_SELECT -> if (event.action == MotionEvent.ACTION_DOWN) {
                selectedChar = if (event.x < screenWidth / 2f) 0 else 1; save.selectedChar = selectedChar; score = 0; loadLevel(0)
            }
            GameScreen.TUTORIAL -> if (event.action == MotionEvent.ACTION_DOWN) { save.tutorialShown = true; screen = GameScreen.CHARACTER_SELECT }
            GameScreen.PLAYING -> onPlayingTouch(event)
            GameScreen.PAUSED -> onPausedTouch(event)
            GameScreen.SETTINGS -> onSettingsTouch(event)
            GameScreen.LEVEL_CLEAR -> if (event.action == MotionEvent.ACTION_DOWN) loadLevel(currentLevel + 1)
            GameScreen.VICTORY, GameScreen.DEFEAT -> if (event.action == MotionEvent.ACTION_DOWN) {
                score = 0; screen = GameScreen.TITLE; sound.stopBgm(); try { sound.playBgm(context, R.raw.bgm_main) } catch (_: Exception) {}
            }
        }
    }

    private fun onPlayingTouch(event: MotionEvent) {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN, MotionEvent.ACTION_POINTER_DOWN -> {
                val idx = event.actionIndex; val px = event.getX(idx); val py = event.getY(idx)
                if (px < screenWidth / 2f && joystickPointerId == -1) { joystickPointerId = event.getPointerId(idx); joystick.onDown(px, py) }
                else for (b in buttons) if (hypot((px - b.cx).toDouble(), (py - b.cy).toDouble()) < b.radius * 1.2f) { b.pressed = true; b.onPress() }
            }
            MotionEvent.ACTION_MOVE -> for (i in 0 until event.pointerCount) if (event.getPointerId(i) == joystickPointerId) joystick.onMove(event.getX(i), event.getY(i))
            MotionEvent.ACTION_UP, MotionEvent.ACTION_POINTER_UP -> {
                val id = event.getPointerId(event.actionIndex)
                if (id == joystickPointerId) { joystick.onUp(); joystickPointerId = -1 } else for (b in buttons) b.pressed = false
            }
            MotionEvent.ACTION_CANCEL -> { joystick.onUp(); joystickPointerId = -1; for (b in buttons) b.pressed = false }
        }
    }

    private fun onPausedTouch(event: MotionEvent) {
        if (event.action != MotionEvent.ACTION_DOWN) return
        val y = event.y; val h = 110f
        when {
            y in screenHeight * 0.42f..(screenHeight * 0.42f + h) -> { sound.resumeBgm(); screen = GameScreen.PLAYING; lastTime = 0L }
            y in screenHeight * 0.56f..(screenHeight * 0.56f + h) -> screen = GameScreen.SETTINGS
            y in screenHeight * 0.70f..(screenHeight * 0.70f + h) -> { sound.stopBgm(); try { sound.playBgm(context, R.raw.bgm_main) } catch (_: Exception) {}; score = 0; screen = GameScreen.TITLE }
        }
    }

    private fun onSettingsTouch(event: MotionEvent) {
        if (event.action != MotionEvent.ACTION_DOWN) return
        val y = event.y; val h = 110f
        if (y in screenHeight * 0.32f..screenHeight * 0.42f) { val v = (event.x / screenWidth).coerceIn(0f, 1f); save.bgmVolume = v; sound.setVolumes(save.sfxVolume, save.bgmVolume); return }
        if (y in screenHeight * 0.52f..screenHeight * 0.62f) { val v = (event.x / screenWidth).coerceIn(0f, 1f); save.sfxVolume = v; sound.setVolumes(save.sfxVolume, save.bgmVolume); return }
        if (y in screenHeight * 0.78f..(screenHeight * 0.78f + h)) screen = if (player?.state == State.KO) GameScreen.DEFEAT else GameScreen.PAUSED
    }

    fun release() = sound.release()
}