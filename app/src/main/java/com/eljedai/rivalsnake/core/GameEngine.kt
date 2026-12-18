package com.eljedai.rivalsnake.core

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random


class GameEngine(
    worldWidth: Float,
    worldHeight: Float,
) {
    var worldWidth: Float = worldWidth
        private set
    var worldHeight: Float = worldHeight
        private set

    val player = Snake(isPlayer = true)
    val bot = Snake(isPlayer = false)

    var difficulty: Difficulty = Difficulty.CAZADOR
        private set
    var phase: EnginePhase = EnginePhase.IDLE
        private set

    var countdown: Float = 0f
        private set
    var roundTime: Float = 0f
        private set

    var foods: MutableList<Food> = mutableListOf()
        private set

    var playerWins: Int = 0
        private set
    var botWins: Int = 0
        private set

    var lastReport: RoundReport? = null
        private set


    var playerAim: Vec2? = null

    private var rng = Random(0x52564653L)
    private var nextFoodId = 1
    private var brain: BotBrain = BotBrain(Difficulty.CAZADOR, 1L)
    private var goldenNextAt = GameConfig.GOLDEN_FIRST_TIME
    private var activeGoldenId = -1
    private var appliedSpeedTier = 0
    private val gameEvents = ArrayList<GameEvent>(8)
    private var lastSeed = 1L

    val currentRoundNumber: Int
        get() = (playerWins + botWins + 1)

    val isMatchOver: Boolean
        get() = phase == EnginePhase.MATCH_OVER

    val winnerIsPlayer: Boolean
        get() = playerWins >= GameConfig.ROUNDS_TO_WIN

    val playerMaxLength: Float
        get() = max(player.length, player.maxLength)

    fun resize(width: Float, height: Float) {
        worldWidth = width
        worldHeight = height
    }


    fun startMatch(difficulty: Difficulty = this.difficulty, seed: Long = System.nanoTime()) {
        this.difficulty = difficulty
        lastSeed = seed
        rng = Random(seed)
        brain = BotBrain(difficulty, seed)
        playerWins = 0
        botWins = 0
        player.score = 0
        player.foods = 0
        player.goldenFoods = 0
        player.maxLength = GameConfig.INITIAL_LENGTH
        bot.score = 0
        bot.foods = 0
        bot.goldenFoods = 0
        bot.maxLength = GameConfig.INITIAL_LENGTH
        lastReport = null
        startRound()
    }


    fun startRound() {
        gameEvents.clear()
        phase = EnginePhase.COUNTDOWN
        countdown = GameConfig.COUNTDOWN
        roundTime = 0f
        lastReport = null
        playerAim = null
        foods.clear()
        nextFoodId = 1
        activeGoldenId = -1
        goldenNextAt = GameConfig.GOLDEN_FIRST_TIME
        appliedSpeedTier = 0

        setupSnake(player, isPlayer = true)
        setupSnake(bot, isPlayer = false)
        ensureNormalFoods()
        brain.reset(bot)
    }


    fun nextRound(): Boolean {
        if (phase != EnginePhase.ROUND_OVER) return false
        startRound()
        return true
    }

    fun rematch(seed: Long = System.nanoTime()) {
        startMatch(difficulty, seed)
    }

    fun currentSpeed(): Float = GameConfig.BASE_SPEED * GameConfig.speedMultiplier(roundTime)


    fun drainEvents(): List<GameEvent> {
        if (gameEvents.isEmpty()) return emptyList()
        val copy = ArrayList<GameEvent>(gameEvents)
        gameEvents.clear()
        return copy
    }


    fun step(dt: Float) {
        val delta = dt.coerceIn(0f, 0.05f)
        if (delta <= 0f) return
        when (phase) {
            EnginePhase.COUNTDOWN -> {
                if (playerAim != null) applyAim()
                countdown -= delta
                if (countdown <= 0f) {
                    countdown = 0f
                    phase = EnginePhase.RUNNING
                    roundTime = 0f
                }
            }

            EnginePhase.RUNNING -> {
                roundTime += delta
                applyAim()
                brain.update(this, delta)
                val speed = currentSpeed()
                moveSnake(player, speed, delta)
                moveSnake(bot, speed, delta)
                updateSpeedTier()
                updateGoldenFood()
                eatAvailableFood()
                checkCollisions()
                if (phase == EnginePhase.RUNNING) checkTimeLimit()
            }

            EnginePhase.IDLE, EnginePhase.ROUND_OVER, EnginePhase.MATCH_OVER -> Unit
        }
    }


    private fun checkTimeLimit() {
        if (roundTime < GameConfig.ROUND_TIME_LIMIT) return
        val diff = player.length - bot.length
        when {
            diff > LENGTH_TIE_EPSILON -> finishRound(RoundOutcome.PLAYER_WIN, RoundCause.TIME_PLAYER_LONGER)
            diff < -LENGTH_TIE_EPSILON -> finishRound(RoundOutcome.BOT_WIN, RoundCause.TIME_BOT_LONGER)
            else -> finishRound(RoundOutcome.DRAW, RoundCause.TIME_DRAW)
        }
    }

    private fun applyAim() {
        val aim = playerAim ?: return
        val m2 = aim.x * aim.x + aim.y * aim.y
        if (m2 > 0.035f) {
            player.desiredHeading = kotlin.math.atan2(aim.y, aim.x)
        }
    }

    private fun setupSnake(snake: Snake, isPlayer: Boolean) {
        val center = worldWidth * 0.5f
        val offset = min(worldWidth * 0.21f, 16f)
        if (isPlayer) {
            snake.x = wrap(center - offset, worldWidth)
            snake.y = worldHeight * 0.66f
            snake.heading = (-PI / 2.0).toFloat()
        } else {
            snake.x = wrap(center + offset, worldWidth)
            snake.y = worldHeight * 0.34f
            snake.heading = (PI / 2.0).toFloat()
        }
        snake.desiredHeading = snake.heading
        snake.length = GameConfig.INITIAL_LENGTH
        snake.trail.clear()
        snake.trail.addFirst(TrailPoint(snake.x, snake.y))
        snake.trailLength = 0f
        val total = snake.length + GameConfig.TRAIL_RESERVE
        val backX = -cos(snake.heading)
        val backY = -sin(snake.heading)
        var d = INITIAL_TRAIL_SPACING
        while (d < total) {
            snake.trail.addLast(
                TrailPoint(
                    wrap(snake.x + backX * d, worldWidth),
                    wrap(snake.y + backY * d, worldHeight),
                )
            )
            d += INITIAL_TRAIL_SPACING
        }
        snake.trailLength = total
    }

    private fun moveSnake(snake: Snake, speed: Float, dt: Float) {
        val diff = angleDelta(snake.heading, snake.desiredHeading)
        val maxTurn = GameConfig.TURN_RATE * dt
        snake.heading = wrapAngle(snake.heading + diff.coerceIn(-maxTurn, maxTurn))
        val move = speed * dt
        snake.x = wrap(snake.x + cos(snake.heading) * move, worldWidth)
        snake.y = wrap(snake.y + sin(snake.heading) * move, worldHeight)
        val prev = snake.trail.first()
        snake.trail.addFirst(TrailPoint(snake.x, snake.y))
        snake.trailLength += min(move, torusDistance(prev.x, prev.y, snake.x, snake.y, worldWidth, worldHeight))
        trimTrail(snake)
    }

    private fun trimTrail(snake: Snake) {
        val maxTrail = snake.length + GameConfig.TRAIL_RESERVE
        val trail = snake.trail
        while (trail.size > 2 && snake.trailLength > maxTrail) {
            val last = trail[trail.size - 1]
            val beforeLast = trail[trail.size - 2]
            val seg = torusDistance(last.x, last.y, beforeLast.x, beforeLast.y, worldWidth, worldHeight)
            if (snake.trailLength - seg < maxTrail) break
            trail.removeLast()
            snake.trailLength -= seg
        }
    }


    private val targetNormalFoods: Int
        get() = if (difficulty == Difficulty.LEYENDA && activeGoldenId != -1) 0 else difficulty.normalFoodCount

    private fun ensureNormalFoods() {
        val current = foods.count { it.kind == FoodKind.NORMAL }
        var missing = targetNormalFoods - current
        while (missing-- > 0) {
            if (!spawnNormalFood()) break
        }
    }

    private fun spawnNormalFood(): Boolean {
        val spot = findSpawnSpot() ?: return false
        foods.add(Food(nextFoodId++, spot.x, spot.y, FoodKind.NORMAL))
        return true
    }

    private fun spawnGoldenFood(): Boolean {
        val spot = findSpawnSpot(golden = true) ?: return false
        val food = Food(nextFoodId++, spot.x, spot.y, FoodKind.GOLDEN, roundTime + GameConfig.GOLDEN_LIFETIME)
        foods.add(food)
        activeGoldenId = food.id
        gameEvents.add(GameEvent.GoldenSpawned(food.x, food.y))
        if (difficulty == Difficulty.LEYENDA) {
            foods.removeAll { it.kind == FoodKind.NORMAL }
        }
        return true
    }

    private fun updateGoldenFood() {
        if (activeGoldenId != -1) {
            val golden = foods.firstOrNull { it.id == activeGoldenId }
            if (golden == null) {
                activeGoldenId = -1
            } else if (roundTime >= golden.expiresAt) {
                foods.remove(golden)
                activeGoldenId = -1
            }
        }
        if (activeGoldenId == -1 && roundTime >= goldenNextAt) {
            if (spawnGoldenFood()) {
                goldenNextAt = roundTime + GameConfig.GOLDEN_INTERVAL
            }
        }
        ensureNormalFoods()
    }

    private fun findSpawnSpot(golden: Boolean = false): Vec2? {
        val headClearance = if (golden) 17f else 13f
        val bodyClearance = if (golden) 7.5f else 6f
        val foodClearance = if (golden) 11f else 8f
        repeat(160) {
            val x = rng.nextFloat() * worldWidth
            val y = rng.nextFloat() * worldHeight
            if (isSpotFree(x, y, headClearance, bodyClearance, foodClearance)) return Vec2(x, y)
        }

        var best: Vec2? = null
        var bestClearance = -1f
        val cols = 14
        val rows = 20
        for (iy in 0 until rows) {
            for (ix in 0 until cols) {
                val x = (ix + 0.5f) / cols * worldWidth
                val y = (iy + 0.5f) / rows * worldHeight
                if (isSpotFree(x, y, headClearance, bodyClearance, foodClearance)) return Vec2(x, y)
                val c = clearanceFromBodies(x, y)
                if (c > bestClearance) {
                    bestClearance = c
                    best = Vec2(x, y)
                }
            }
        }
        return best?.takeIf { clearanceFromBodies(it.x, it.y) > 3.3f }
    }

    private fun isSpotFree(x: Float, y: Float, headClearance: Float, bodyClearance: Float, foodClearance: Float): Boolean {
        val hc2 = headClearance * headClearance
        if (torusDistSq(x, y, player.x, player.y, worldWidth, worldHeight) < hc2) return false
        if (torusDistSq(x, y, bot.x, bot.y, worldWidth, worldHeight) < hc2) return false
        if (clearanceFromBodies(x, y) < bodyClearance) return false
        for (food in foods) {
            if (torusDistSq(x, y, food.x, food.y, worldWidth, worldHeight) < foodClearance * foodClearance) return false
        }
        return true
    }

    private fun clearanceFromBodies(x: Float, y: Float): Float {
        var minD2 = Float.MAX_VALUE
        for (snake in arrayOf(player, bot)) {
            val trail = snake.trail

            var acc = 0f
            var i = 0
            while (i < trail.size) {
                val p = trail[i]
                val d2 = torusDistSq(x, y, p.x, p.y, worldWidth, worldHeight)
                if (d2 < minD2) minD2 = d2
                if (i + 1 < trail.size) {
                    val q = trail[i + 1]
                    acc += torusDistance(p.x, p.y, q.x, q.y, worldWidth, worldHeight)
                    if (acc > snake.length) break
                }
                i++
            }
        }
        return sqrt(minD2)
    }

    private fun eatAvailableFood() {
        var i = 0
        while (i < foods.size) {
            val food = foods[i]
            val pDist = torusDistance(player.x, player.y, food.x, food.y, worldWidth, worldHeight)
            val bDist = torusDistance(bot.x, bot.y, food.x, food.y, worldWidth, worldHeight)
            val radius = if (food.isGolden) GameConfig.GOLDEN_EAT_RADIUS else GameConfig.NORMAL_EAT_RADIUS
            val pEats = pDist <= radius
            val bEats = bDist <= radius
            if (pEats || bEats) {
                val byPlayer = pEats && (!bEats || pDist <= bDist)
                consumeFood(if (byPlayer) player else bot, byPlayer, food)
                foods.removeAt(i)
                if (food.isGolden) {
                    activeGoldenId = -1
                }
            } else {
                i++
            }
        }
        ensureNormalFoods()
    }

    private fun consumeFood(snake: Snake, byPlayer: Boolean, food: Food) {
        val golden = food.isGolden
        val growth = if (golden) GameConfig.GOLDEN_GROWTH else GameConfig.FOOD_GROWTH
        val points = if (golden) GameConfig.GOLDEN_FOOD_SCORE else GameConfig.NORMAL_FOOD_SCORE
        snake.length = min(GameConfig.MAX_LENGTH, snake.length + growth)
        snake.score += points
        snake.foods++
        if (golden) snake.goldenFoods++
        if (snake.length > snake.maxLength) snake.maxLength = snake.length
        gameEvents.add(GameEvent.FoodEaten(byPlayer, golden, points, food.x, food.y))
    }

    private fun updateSpeedTier() {
        val tier = GameConfig.speedTier(roundTime)
        if (tier > appliedSpeedTier) {
            appliedSpeedTier = tier
            gameEvents.add(GameEvent.SpeedUp(tier))
        }
    }


    private fun checkCollisions() {
        val headOn = torusDistance(player.x, player.y, bot.x, bot.y, worldWidth, worldHeight) <= GameConfig.HEAD_HEAD_DIST
        val playerHitsBot = hitsBody(player, bot)
        val botHitsPlayer = hitsBody(bot, player)

        if (!headOn && !playerHitsBot && !botHitsPlayer) return

        when {
            headOn && (playerHitsBot || botHitsPlayer) -> finishRound(RoundOutcome.DRAW, RoundCause.HEAD_ON)
            headOn -> finishRound(RoundOutcome.DRAW, RoundCause.HEAD_ON)
            playerHitsBot && botHitsPlayer -> finishRound(RoundOutcome.DRAW, RoundCause.MUTUAL)
            botHitsPlayer -> finishRound(RoundOutcome.PLAYER_WIN, RoundCause.BOT_HIT_PLAYER)
            else -> finishRound(RoundOutcome.BOT_WIN, RoundCause.PLAYER_HIT_BOT)
        }
    }


    fun hitsBody(attacker: Snake, owner: Snake): Boolean {
        val hit2 = GameConfig.HIT_RADIUS * GameConfig.HIT_RADIUS
        val trail = owner.trail
        var acc = 0f
        var i = 1
        val count = trail.size
        while (i < count) {
            val prev = trail[i - 1]
            val cur = trail[i]
            acc += torusDistance(prev.x, prev.y, cur.x, cur.y, worldWidth, worldHeight)
            if (acc > owner.length + 0.35f) break
            if (acc >= GameConfig.HEAD_SKIP) {
                val d2 = torusDistSq(attacker.x, attacker.y, cur.x, cur.y, worldWidth, worldHeight)
                if (d2 <= hit2) return true
            }
            i++
        }
        return false
    }

    private fun finishRound(outcome: RoundOutcome, cause: RoundCause) {
        val roundNumber = playerWins + botWins + 1
        when (outcome) {
            RoundOutcome.PLAYER_WIN -> {
                playerWins++
                player.score += GameConfig.ROUND_WIN_BONUS
            }

            RoundOutcome.BOT_WIN -> {
                botWins++
                bot.score += GameConfig.ROUND_WIN_BONUS
            }

            RoundOutcome.DRAW -> Unit
        }
        val matchOver = playerWins >= GameConfig.ROUNDS_TO_WIN || botWins >= GameConfig.ROUNDS_TO_WIN
        val report = RoundReport(
            outcome = outcome,
            cause = cause,
            roundNumber = roundNumber,
            duration = roundTime,
            playerWins = playerWins,
            botWins = botWins,
            matchOver = matchOver,
            playerScore = player.score,
            botScore = bot.score,
            playerLength = player.length,
            botLength = bot.length,
            playerFoods = player.foods,
            botFoods = bot.foods,
            speedTier = appliedSpeedTier,
        )
        lastReport = report
        phase = if (matchOver) EnginePhase.MATCH_OVER else EnginePhase.ROUND_OVER
        gameEvents.add(GameEvent.RoundEnded(report))
    }


    fun playerHazardCount(): Int = player.trail.size * 2

    fun fillPlayerHazards(outX: FloatArray, outY: FloatArray): Int {
        val trail = player.trail
        var acc = 0f
        var count = 0
        var i = 1
        val cap = min(outX.size, outY.size)
        while (i < trail.size) {
            val prev = trail[i - 1]
            val cur = trail[i]
            acc += torusDistance(prev.x, prev.y, cur.x, cur.y, worldWidth, worldHeight)
            if (acc > player.length + 0.3f) break
            if (acc >= GameConfig.HEAD_SKIP) {
                if (count < cap) {
                    outX[count] = cur.x
                    outY[count] = cur.y
                    count++
                } else break
            }
            i++
        }
        return count
    }


    fun bodyChain(snake: Snake): List<Vec2> {
        val result = ArrayList<Vec2>(128)
        val trail = snake.trail
        if (trail.isEmpty()) return result
        var prevWrappedX = trail[0].x
        var prevWrappedY = trail[0].y
        var ux = trail[0].x
        var uy = trail[0].y
        result.add(Vec2(ux, uy))
        var acc = 0f
        var i = 1
        while (i < trail.size) {
            val p = trail[i]
            val dx = shortestDelta(prevWrappedX, p.x, worldWidth)
            val dy = shortestDelta(prevWrappedY, p.y, worldHeight)
            val seg = sqrt(dx * dx + dy * dy)
            if (seg > 0.0001f) {
                if (acc + seg >= snake.length) {
                    val t = (snake.length - acc) / seg
                    result.add(Vec2(ux + dx * t, uy + dy * t))
                    break
                }
                acc += seg
                ux += dx
                uy += dy
                result.add(Vec2(ux, uy))
            }
            prevWrappedX = p.x
            prevWrappedY = p.y
            i++
        }
        return result
    }

    companion object {
        const val INITIAL_TRAIL_SPACING = 0.5f
        const val WORLD_UNIT_LABEL = "cm"
        const val LENGTH_TIE_EPSILON = 0.25f
    }
}
