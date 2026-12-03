package com.example.shadowfighter

data class EnemyConfig (
    val x: Float,
    val hp: Int,
    val type: String,
    val name: String = "Enemy"
)

data class LevelConfig(
    val name: String,
    val width: Float,
    val bgm: String,
    val enemies: List<EnemyConfig>
)