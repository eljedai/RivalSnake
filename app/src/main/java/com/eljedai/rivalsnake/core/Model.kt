package com.eljedai.rivalsnake.core

object GameConfig {
    const val BODY_WIDTH = 5.2f
    const val BODY_RADIUS = 2.5f
    const val HEAD_RADIUS = 2.3f


    const val HIT_RADIUS = 4.55f


    const val HEAD_HEAD_DIST = 4.8f


    const val HEAD_SKIP = 3.6f

    const val BASE_SPEED = 27f
    const val TURN_RATE = 3.45f

    const val INITIAL_LENGTH = 38f
    const val MAX_LENGTH = 118f
    const val FOOD_GROWTH = 7f
    const val GOLDEN_GROWTH = 13f
    const val TRAIL_RESERVE = 18f
    const val WORLD_HEIGHT = 150f

    const val GOLDEN_FIRST_TIME = 9f
    const val GOLDEN_INTERVAL = 17f
    const val GOLDEN_LIFETIME = 8.5f

    const val COUNTDOWN = 3.0f
    const val ROUNDS_TO_WIN = 2
    const val ROUND_WIN_BONUS = 50

    const val ROUND_TIME_LIMIT = 60f

    const val SPEED_RAMP_START = 32f
    const val SPEED_RAMP_STEP = 10f
    const val SPEED_RAMP_PER_STEP = 0.055f
    const val MAX_SPEED_MULTIPLIER = 1.32f

    const val NORMAL_FOOD_SCORE = 10
    const val GOLDEN_FOOD_SCORE = 25

    const val NORMAL_EAT_RADIUS = 3.35f
    const val GOLDEN_EAT_RADIUS = 4.05f

    const val PLAYER_LABEL = "Esmeralda"
    const val RIVAL_LABEL = "Rubí"

    fun speedMultiplier(roundTime: Float): Float {
        if (roundTime < SPEED_RAMP_START) return 1f
        val tier = (((roundTime - SPEED_RAMP_START) / SPEED_RAMP_STEP).toInt() + 1)
        return (1f + tier * SPEED_RAMP_PER_STEP).coerceAtMost(MAX_SPEED_MULTIPLIER)
    }

    fun speedTier(roundTime: Float): Int {
        if (roundTime < SPEED_RAMP_START) return 0
        return (((roundTime - SPEED_RAMP_START) / SPEED_RAMP_STEP).toInt() + 1)
    }
}

class TrailPoint(val x: Float, val y: Float)

class Snake(val isPlayer: Boolean) {
    var x: Float = 0f
    var y: Float = 0f
    var heading: Float = 0f
    var desiredHeading: Float = 0f
    var length: Float = GameConfig.INITIAL_LENGTH
    var score: Int = 0
    var foods: Int = 0
    var goldenFoods: Int = 0
    var maxLength: Float = GameConfig.INITIAL_LENGTH

    var trailLength: Float = 0f


    val trail: ArrayDeque<TrailPoint> = ArrayDeque()
}

enum class FoodKind { NORMAL, GOLDEN }

data class Food(
    val id: Int,
    var x: Float,
    var y: Float,
    val kind: FoodKind,
    val expiresAt: Float = Float.POSITIVE_INFINITY,
) {
    val isGolden: Boolean get() = kind == FoodKind.GOLDEN
}

enum class EnginePhase { IDLE, COUNTDOWN, RUNNING, ROUND_OVER, MATCH_OVER }

enum class RoundOutcome { PLAYER_WIN, BOT_WIN, DRAW }

enum class RoundCause {

    BOT_HIT_PLAYER,

    PLAYER_HIT_BOT,
    HEAD_ON,
    MUTUAL,

    TIME_PLAYER_LONGER,

    TIME_BOT_LONGER,

    TIME_DRAW,
}

data class RoundReport(
    val outcome: RoundOutcome,
    val cause: RoundCause,
    val roundNumber: Int,
    val duration: Float,
    val playerWins: Int,
    val botWins: Int,
    val matchOver: Boolean,
    val playerScore: Int,
    val botScore: Int,
    val playerLength: Float,
    val botLength: Float,
    val playerFoods: Int,
    val botFoods: Int,
    val speedTier: Int,
)

sealed interface GameEvent {
    data class FoodEaten(
        val byPlayer: Boolean,
        val golden: Boolean,
        val points: Int,
        val foodX: Float,
        val foodY: Float,
    ) : GameEvent

    data class GoldenSpawned(val x: Float, val y: Float) : GameEvent
    data class RoundEnded(val report: RoundReport) : GameEvent
    data class SpeedUp(val tier: Int) : GameEvent
}
