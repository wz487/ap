package com.example.shadowfighter

import android.content.Context

class SaveManager (context: Context){
    private val sp = context.getSharedPreferences("shadow_fighter", Context.MODE_PRIVATE)

    var bgmVolume: Float
        get() = sp.getFloat("bgm", 0.6f)
        set(v) { sp.edit().putFloat("bgm", v.coerceIn(0f, 1f)).apply() }

    var sfxVolume: Float
        get() = sp.getFloat("sfx", 1f)
        set(v) { sp.edit().putFloat("sfx", v.coerceIn(0f, 1f)).apply() }

    var highScore: Int
        get() = sp.getInt("high", 0)
        set(v) { sp.edit().putInt("high", v).apply() }

    var unlockedLevel: Int
        get() = sp.getInt("unlocked", 0)
        set(v) { sp.edit().putInt("unlocked", v).apply() }

    var selectedChar: Int
        get() = sp.getInt("char", 0)
        set(v) { sp.edit().putInt("char", v).apply() }

    var tutorialShown: Boolean
        get() = sp.getBoolean("tutorial", false)
        set(v) { sp.edit().putBoolean("tutorial", v).apply() }
}