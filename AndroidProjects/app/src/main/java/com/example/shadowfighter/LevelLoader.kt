package com.example.shadowfighter

import android.content.Context
import org.json.JSONObject

object LevelLoader {
    fun load(context: Context): List<LevelConfig> {
        val result = mutableListOf<LevelConfig>()
        try {
            val json = context.assets.open("levels.json")
                .bufferedReader().use { it.readText() }
            val root = JSONObject(json)
            val arr = root.getJSONArray("levels")
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val eArr = o.getJSONArray("enemies")
                val enemies = mutableListOf<EnemyConfig>()
                for (j in 0 until eArr.length()) {
                    val e = eArr.getJSONObject(j)
                    enemies.add(
                        EnemyConfig(
                            x = e.getDouble("x").toFloat(),
                            hp = e.getInt("hp"),
                            type = e.getString("type"),
                            name = e.optString("name", "Enemy")
                        )
                    )
                }
                result.add(
                    LevelConfig(
                        name = o.getString("name"),
                        width = o.getDouble("width").toFloat(),
                        bgm = o.optString("bgm", "bgm_main"),
                        enemies = enemies
                    )
                )
            }
        } catch (_: Exception) {
            result.add(
                LevelConfig(
                    "Stage 1", 3000f, "bgm_main", listOf(
                        EnemyConfig(800f, 50, "grunt", "Grunt"),
                        EnemyConfig(1300f, 50, "grunt", "Grunt"),
                        EnemyConfig(2200f, 150, "midboss", "MID BOSS")
                    )
                )
            )
            result.add(
                LevelConfig(
                    "Stage 2", 3500f, "bgm_main", listOf(
                        EnemyConfig(700f, 60, "grunt"),
                        EnemyConfig(1200f, 60, "grunt"),
                        EnemyConfig(1700f, 60, "grunt"),
                        EnemyConfig(2800f, 180, "midboss", "MID BOSS")
                    )
                )
            )
            result.add(
                LevelConfig(
                    "Stage 3", 2500f, "bgm_boss", listOf(
                        EnemyConfig(1000f, 300, "boss", "FINAL BOSS")
                    )
                )
            )
        }
        return result
    }

}