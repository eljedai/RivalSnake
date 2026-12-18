package com.eljedai.rivalsnake.core

enum class Difficulty(
    val key: String,
    val title: String,
    val tagline: String,
    val reactionInterval: Float,
    val horizon: Float,
    val safetyPad: Float,
    val mistakeAngleRad: Float,
    val aggression: Float,
    val badge: String,
    val normalFoodCount: Int,
) {
    NOVATO(
        key = "novato",
        title = "Novato",
        tagline = "4 presas en el tablero y un bot despistado. Ideal para calentar.",
        reactionInterval = 0.19f,
        horizon = 0.55f,
        safetyPad = 0.55f,
        mistakeAngleRad = degToRad(28f),
        aggression = 0.15f,
        badge = "FÁCIL",
        normalFoodCount = 4,
    ),
    CAZADOR(
        key = "cazador",
        title = "Cazador",
        tagline = "3 presas a la vez. Compite por la comida y empieza a cortarte el paso.",
        reactionInterval = 0.105f,
        horizon = 0.9f,
        safetyPad = 0.95f,
        mistakeAngleRad = degToRad(12f),
        aggression = 0.55f,
        badge = "MEDIO",
        normalFoodCount = 3,
    ),
    LEYENDA(
        key = "leyenda",
        title = "Leyenda",
        tagline = "Solo 1 presa a la vez. El bot anticipa tus giros y no perdona.",
        reactionInterval = 0.065f,
        horizon = 1.3f,
        safetyPad = 1.35f,
        mistakeAngleRad = degToRad(4.5f),
        aggression = 0.95f,
        badge = "EXPERTO",
        normalFoodCount = 1,
    );

    companion object {
        fun fromKey(key: String?): Difficulty = entries.firstOrNull { it.key == key } ?: CAZADOR
    }
}
