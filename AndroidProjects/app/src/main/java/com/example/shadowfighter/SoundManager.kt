package com.example.shadowfighter

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool

class SoundManager(context: Context) {
    private var soundPool: SoundPool? = null
    private val sounds = mutableMapOf<Int, Int>()
    private var bgm: MediaPlayer? = null
    var sfxVolume = 1f
    var bgmVolume = 0.6f

    init {
        try {
            soundPool = SoundPool.Builder().setMaxStreams(8)
                .setAudioAttributes(AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_GAME).setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
                .build()
        } catch (_: Exception) { soundPool = null }
    }

    fun loadSfx(context: Context, id: Int, resId: Int) {
        try { sounds[id] = soundPool?.load(context, resId, 1) ?: 0 } catch (_: Exception) {}
    }

    fun play(id: Int) {
        try {
            val s = sounds[id] ?: return
            if (s != 0) soundPool?.play(s, sfxVolume, sfxVolume, 1, 0, 1f)
        } catch (_: Exception) {}
    }

    fun playBgm(context: Context, resId: Int, loop: Boolean = true) {
        try {
            stopBgm()
            bgm = MediaPlayer.create(context, resId)?.apply {
                isLooping = loop; setVolume(bgmVolume, bgmVolume); start()
            }
        } catch (_: Exception) {}
    }

    fun stopBgm() { try { bgm?.release() } catch (_: Exception) {}; bgm = null }
    fun pauseBgm() { try { bgm?.pause() } catch (_: Exception) {} }
    fun resumeBgm() { try { bgm?.start() } catch (_: Exception) {} }
    fun setVolumes(sfx: Float, music: Float) {
        sfxVolume = sfx.coerceIn(0f, 1f)
        bgmVolume = music.coerceIn(0f, 1f)
        try { bgm?.setVolume(bgmVolume, bgmVolume) } catch (_: Exception) {}
    }
    fun release() { stopBgm(); try { soundPool?.release() } catch (_: Exception) {} }

    companion object {
        const val SFX_HIT = 1
        const val SFX_HEAVY = 2
        const val SFX_SKILL = 3
        const val SFX_JUMP = 4
        const val SFX_KO = 5
    }
}