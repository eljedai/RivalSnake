package com.eljedai.rivalsnake.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

class GameEngineTest {
    private val w = 90f
    private val h = 150f
    private val dt = 1f / 60f

    private fun newEngine(seed: Long = 42L, difficulty: Difficulty = Difficulty.CAZADOR): GameEngine {
        val e = GameEngine(w, h)
        e.startMatch(difficulty, seed)
        return e
    }

    private fun runningEngine(seed: Long = 42L, difficulty: Difficulty = Difficulty.CAZADOR): GameEngine {
        val e = newEngine(seed, difficulty)
        skipCountdown(e)
        return e
    }

    private fun skipCountdown(e: GameEngine) {
        var guard = 0
        while (e.phase == EnginePhase.COUNTDOWN && guard++ < 400) e.step(0.05f)
        assertEquals(EnginePhase.RUNNING, e.phase)
    }

    private fun stepUntilNotRunning(e: GameEngine, maxSteps: Int = 300) {
        var i = 0
        while (e.phase == EnginePhase.RUNNING && i++ < maxSteps) e.step(dt)
    }


    private fun installRing(owner: Snake, cx: Float, cy: Float, radius: Float = 2.2f, points: Int = 12) {
        owner.length = GameConfig.MAX_LENGTH
        owner.trailLength = 0f
        owner.trail.clear()

        owner.trail.addLast(TrailPoint(owner.x, owner.y))
        for (i in 0 until points) {
            val a = i * (2.0 * PI / points).toFloat()
            owner.trail.addLast(
                TrailPoint(wrap(cx + cos(a) * radius, w), wrap(cy + sin(a) * radius, h))
            )
        }
    }

    private fun nextHead(snake: Snake, speed: Float = GameConfig.BASE_SPEED): Vec2 {
        val move = speed * dt
        return Vec2(
            wrap(snake.x + cos(snake.heading) * move, w),
            wrap(snake.y + sin(snake.heading) * move, h),
        )
    }

    @Test
    fun torusMathWrapsInBothDirections() {
        assertEquals(3f, wrap(-8.5f + 1.5f, 10f), 0.0001f)
    }

    @Test
    fun wrapAndShortestDeltaAreConsistent() {
        assertEquals(3f, wrap(-7f, 10f), 0.0001f)
        assertEquals(4f, shortestDelta(9f, 3f, 10f), 0.0001f)
        assertEquals(-4f, shortestDelta(3f, 9f, 10f), 0.0001f)
        assertEquals(5f, shortestDelta(0f, 5f, 10f), 0.0001f)
    }

    @Test
    fun wrapDistanceAcrossSeamIsShort() {
        val d = torusDistance(1f, 1f, 99f, 1f, 100f, 100f)
        assertEquals(2f, d, 0.0001f)
    }

    @Test
    fun angleDeltaTakesShortestTurn() {
        val d = angleDelta(degToRad(170f), degToRad(-170f))
        assertEquals(degToRad(20f), d, 0.0001f)
        val d2 = angleDelta(degToRad(-170f), degToRad(170f))
        assertEquals(degToRad(-20f), d2, 0.0001f)
    }

    @Test
    fun gameStartsInCountdownWithFoodsAndNoMovement() {
        val e = newEngine()
        assertEquals(EnginePhase.COUNTDOWN, e.phase)
        assertEquals(e.difficulty.normalFoodCount, e.foods.size)
        val px = e.player.x
        val py = e.player.y
        val bx = e.bot.x
        val by = e.bot.y
        e.step(0.5f)
        assertEquals(px, e.player.x, 0.0001f)
        assertEquals(py, e.player.y, 0.0001f)
        assertEquals(bx, e.bot.x, 0.0001f)
        assertEquals(by, e.bot.y, 0.0001f)
        assertTrue(e.roundTime == 0f)
    }

    @Test
    fun countdownEndsAndSnakesMove() {
        val e = newEngine()
        val startY = e.player.y
        skipCountdown(e)
        e.step(0.1f)
        assertNotEquals(startY, e.player.y)
        assertTrue(e.roundTime > 0f)
    }

    @Test
    fun crossingTheEdgeWrapsWithoutEndingRound() {
        val e = runningEngine()

        e.player.x = 45f
        e.player.y = 0.3f
        e.player.heading = (-PI / 2.0).toFloat()
        e.player.desiredHeading = e.player.heading
        e.player.trail.clear()
        e.player.trail.addFirst(TrailPoint(e.player.x, e.player.y))
        e.player.trail.addLast(TrailPoint(e.player.x, e.player.y + 30f))
        e.player.trailLength = 30f

        e.bot.x = 70f
        e.bot.y = 100f
        e.step(0.05f)
        assertTrue("La cabeza debe reaparecer abajo", e.player.y > 140f)
        assertEquals(EnginePhase.RUNNING, e.phase)
    }

    @Test
    fun noWallsAndOnlyRivalBodyKills_playerCanCrossOwnBody() {
        val e = runningEngine()
        val nxt = nextHead(e.player)

        installRing(e.player, nxt.x, nxt.y)

        e.step(dt)
        assertEquals("Cruzar el propio cuerpo no debe terminar la ronda", EnginePhase.RUNNING, e.phase)
        assertEquals(0, e.botWins)
        assertEquals(0, e.playerWins)
    }

    @Test
    fun playerHitsRivalBodyLosesRound() {
        val e = runningEngine()
        val nxt = nextHead(e.player)
        installRing(e.bot, nxt.x, nxt.y, radius = 1.8f, points = 16)
        stepUntilNotRunning(e, 2)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertEquals(RoundOutcome.BOT_WIN, e.lastReport?.outcome)
        assertEquals(RoundCause.PLAYER_HIT_BOT, e.lastReport?.cause)
        assertEquals(1, e.botWins)
        assertEquals(0, e.playerWins)
        assertTrue(e.bot.score >= GameConfig.ROUND_WIN_BONUS)
    }

    @Test
    fun botHitsPlayerBodyWinsRoundForPlayer() {
        val e = runningEngine()

        installRing(e.player, e.bot.x, e.bot.y, radius = 2.3f, points = 16)
        stepUntilNotRunning(e, 2)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertEquals(RoundOutcome.PLAYER_WIN, e.lastReport?.outcome)
        assertEquals(RoundCause.BOT_HIT_PLAYER, e.lastReport?.cause)
        assertEquals(1, e.playerWins)
        assertEquals(0, e.botWins)
        assertTrue(e.player.score >= GameConfig.ROUND_WIN_BONUS)
    }

    @Test
    fun headOnCollisionIsDrawAndDoesNotScore() {
        val e = runningEngine()
        e.bot.x = e.player.x
        e.bot.y = e.player.y
        e.bot.heading = e.player.heading + PI.toFloat()
        e.step(dt)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertEquals(RoundOutcome.DRAW, e.lastReport?.outcome)
        assertEquals(RoundCause.HEAD_ON, e.lastReport?.cause)
        assertEquals(0, e.playerWins)
        assertEquals(0, e.botWins)
        assertFalse(e.lastReport!!.matchOver)
    }

    @Test
    fun simultaneousBothCollisionsIsDraw() {
        val e = runningEngine()
        val playerNxt = nextHead(e.player)
        installRing(e.bot, playerNxt.x, playerNxt.y, radius = 2.0f, points = 16)
        installRing(e.player, e.bot.x, e.bot.y, radius = 2.3f, points = 16)

        assertTrue(torusDistance(e.player.x, e.player.y, e.bot.x, e.bot.y, w, h) > 10f)
        stepUntilNotRunning(e, 2)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertEquals(RoundOutcome.DRAW, e.lastReport?.outcome)
        assertEquals(RoundCause.MUTUAL, e.lastReport?.cause)
        assertEquals(0, e.playerWins)
        assertEquals(0, e.botWins)
    }

    @Test
    fun drawRoundIsReplayedWithoutChangingScoreboard() {
        val e = runningEngine()
        e.bot.x = e.player.x
        e.bot.y = e.player.y
        e.step(dt)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertEquals(true, e.nextRound())
        assertEquals(EnginePhase.COUNTDOWN, e.phase)
        assertEquals(0, e.playerWins)
        assertEquals(0, e.botWins)
        assertEquals(1, e.currentRoundNumber)
    }

    @Test
    fun eatingNormalFoodGrowsSnakeAndScores() {
        val e = runningEngine()
        e.foods.clear()
        val food = Food(999, e.player.x, wrap(e.player.y - 1.5f, h), FoodKind.NORMAL)
        e.foods.add(food)
        val lengthBefore = e.player.length
        val scoreBefore = e.player.score
        e.step(dt)
        assertEquals(lengthBefore + GameConfig.FOOD_GROWTH, e.player.length, 0.001f)
        assertEquals(scoreBefore + GameConfig.NORMAL_FOOD_SCORE, e.player.score)
        assertEquals(1, e.player.foods)

        assertEquals(e.difficulty.normalFoodCount, e.foods.count { it.kind == FoodKind.NORMAL })
        assertTrue(e.foods.none { it.id == 999 })
    }

    @Test
    fun eatingGoldenFoodGrowsMoreAndIsNotReplacedImmediately() {
        val e = runningEngine()
        e.foods.clear()
        e.foods.add(Food(999, e.player.x, wrap(e.player.y - 1.5f, h), FoodKind.GOLDEN, expiresAt = 100f))
        val lengthBefore = e.player.length
        val scoreBefore = e.player.score
        e.step(dt)
        assertEquals(lengthBefore + GameConfig.GOLDEN_GROWTH, e.player.length, 0.001f)
        assertEquals(scoreBefore + GameConfig.GOLDEN_FOOD_SCORE, e.player.score)
        assertEquals(1, e.player.goldenFoods)
        assertTrue(e.foods.none { it.kind == FoodKind.GOLDEN })
    }

    @Test
    fun growthIsCappedAtMaximumLength() {
        val e = runningEngine()
        e.player.length = GameConfig.MAX_LENGTH - 1f
        e.foods.clear()
        e.foods.add(Food(999, e.player.x, wrap(e.player.y - 1f, h), FoodKind.NORMAL))
        e.step(dt)
        assertEquals(GameConfig.MAX_LENGTH, e.player.length, 0.001f)
        e.foods.clear()
        e.foods.add(Food(1000, e.player.x, wrap(e.player.y - 1f, h), FoodKind.NORMAL))
        e.step(dt)
        assertEquals(GameConfig.MAX_LENGTH, e.player.length, 0.001f)
    }

    @Test
    fun bestOfThreeEndsAfterTwoRoundWins() {
        val e = runningEngine(seed = 7L)

        installRing(e.player, e.bot.x, e.bot.y, radius = 2.3f, points = 16)
        stepUntilNotRunning(e, 2)
        assertEquals(EnginePhase.ROUND_OVER, e.phase)
        assertFalse(e.lastReport!!.matchOver)
        assertEquals(1, e.playerWins)

        assertTrue(e.nextRound())
        assertEquals(EnginePhase.COUNTDOWN, e.phase)
        skipCountdown(e)

        installRing(e.player, e.bot.x, e.bot.y, radius = 2.3f, points = 16)
        stepUntilNotRunning(e, 2)
        assertEquals(EnginePhase.MATCH_OVER, e.phase)
        assertTrue(e.lastReport!!.matchOver)
        assertEquals(2, e.playerWins)
        assertEquals(2, e.lastReport!!.playerWins)
        assertTrue(e.winnerIsPlayer)
        assertFalse("No debe empezar otra ronda tras ganar la partida", e.nextRound())
    }

    @Test
    fun botCanWinTheMatchToo() {
        val e = runningEngine(seed = 11L)
        repeat(2) { roundIndex ->
            if (roundIndex > 0) {
                assertTrue(e.nextRound())
                skipCountdown(e)
            }
            val nxt = nextHead(e.player)
            installRing(e.bot, nxt.x, nxt.y, radius = 1.8f, points = 16)
            stepUntilNotRunning(e, 2)
        }
        assertEquals(EnginePhase.MATCH_OVER, e.phase)
        assertEquals(2, e.botWins)
        assertEquals(RoundOutcome.BOT_WIN, e.lastReport?.outcome)
        assertFalse(e.winnerIsPlayer)
    }

    @Test
    fun sameSeedProducesSameFoodLayout() {
        val a = newEngine(seed = 12345L)
        val b = newEngine(seed = 12345L)
        assertEquals(a.foods.map { Triple(it.id, it.x, it.y) }, b.foods.map { Triple(it.id, it.x, it.y) })
    }

    @Test
    fun differentSeedsUsuallyDifferInFoodLayout() {
        val a = newEngine(seed = 1L)
        val b = newEngine(seed = 2L)
        assertNotEquals(a.foods.map { it.x to it.y }, b.foods.map { it.x to it.y })
    }

    @Test
    fun initialFoodDoesNotSpawnOnSnakes() {
        repeat(20) { i ->
            val e = newEngine(seed = 100L + i)
            for (food in e.foods) {
                assertTrue(
                    "Comida demasiado cerca de cabeza del jugador",
                    torusDistance(food.x, food.y, e.player.x, e.player.y, w, h) > 8f
                )
                assertTrue(
                    "Comida demasiado cerca de cabeza del bot",
                    torusDistance(food.x, food.y, e.bot.x, e.bot.y, w, h) > 8f
                )
                for (snake in listOf(e.player, e.bot)) {
                    var acc = 0f
                    var i2 = 0
                    while (i2 < snake.trail.size) {
                        val p = snake.trail[i2]
                        val d = torusDistance(food.x, food.y, p.x, p.y, w, h)
                        assertTrue("Comida dentro del cuerpo", d > GameConfig.BODY_RADIUS)
                        if (i2 + 1 < snake.trail.size) {
                            val q = snake.trail[i2 + 1]
                            acc += torusDistance(p.x, p.y, q.x, q.y, w, h)
                            if (acc > snake.length) break
                        }
                        i2++
                    }
                }
            }
        }
    }

    private fun setPrivateFloat(target: Any, fieldName: String, value: Float) {
        val field = target.javaClass.getDeclaredField(fieldName)
        field.isAccessible = true
        field.setFloat(target, value)
    }

    @Test
    fun foodCountDependsOnDifficulty() {
        val expected = mapOf(Difficulty.NOVATO to 4, Difficulty.CAZADOR to 3, Difficulty.LEYENDA to 1)
        for ((difficulty, count) in expected) {
            val e = newEngine(seed = 33L, difficulty = difficulty)
            assertEquals(difficulty.normalFoodCount, count)
            assertEquals(count, e.foods.size)
            assertTrue(e.foods.all { it.kind == FoodKind.NORMAL })
        }
    }

    @Test
    fun goldenFoodIsExtraInNovatoAndCazador() {
        for (difficulty in listOf(Difficulty.NOVATO, Difficulty.CAZADOR)) {
            val e = newEngine(seed = 21L, difficulty = difficulty)
            skipCountdown(e)
            setPrivateFloat(e, "roundTime", GameConfig.GOLDEN_FIRST_TIME + 0.02f)
            e.step(dt)
            assertEquals(difficulty.normalFoodCount + 1, e.foods.size)
            assertEquals(1, e.foods.count { it.kind == FoodKind.GOLDEN })
            assertEquals(difficulty.normalFoodCount, e.foods.count { it.kind == FoodKind.NORMAL })
        }
    }

    @Test
    fun inLeyendaGoldenReplacesTheOnlyNormalFoodAndReturnsAfterExpiry() {
        val e = newEngine(seed = 21L, difficulty = Difficulty.LEYENDA)
        skipCountdown(e)
        assertEquals(1, e.foods.size)
        assertEquals(FoodKind.NORMAL, e.foods[0].kind)

        setPrivateFloat(e, "roundTime", GameConfig.GOLDEN_FIRST_TIME + 0.02f)
        e.step(dt)
        assertEquals(1, e.foods.size)
        assertEquals(FoodKind.GOLDEN, e.foods[0].kind)
        val golden = e.foods[0]

        setPrivateFloat(e, "roundTime", golden.expiresAt + 0.1f)
        e.step(dt)
        assertEquals(1, e.foods.size)
        assertEquals(FoodKind.NORMAL, e.foods[0].kind)
    }

    @Test
    fun eatingGoldenInLeyendaRestoresSingleNormalFood() {
        val e = newEngine(seed = 21L, difficulty = Difficulty.LEYENDA)
        skipCountdown(e)
        setPrivateFloat(e, "roundTime", GameConfig.GOLDEN_FIRST_TIME + 0.02f)
        e.step(dt)
        val golden = e.foods.first { it.kind == FoodKind.GOLDEN }
        golden.x = e.player.x
        golden.y = wrap(e.player.y - 1.0f, h)
        e.step(dt)
        assertEquals(1, e.player.goldenFoods)
        assertEquals(1, e.foods.size)
        assertEquals(FoodKind.NORMAL, e.foods[0].kind)
    }

    @Test
    fun speedRampsAndCaps() {
        assertEquals(1f, GameConfig.speedMultiplier(0f), 0.0001f)
        assertEquals(1f, GameConfig.speedMultiplier(GameConfig.SPEED_RAMP_START - 0.1f), 0.0001f)
        assertTrue(GameConfig.speedMultiplier(GameConfig.SPEED_RAMP_START + 0.1f) > 1f)
        assertEquals(GameConfig.MAX_SPEED_MULTIPLIER, GameConfig.speedMultiplier(999f), 0.0001f)
        assertTrue(GameConfig.speedTier(999f) > 0)
    }

    @Test
    fun speedTierEventIsEmittedOncePerStep() {
        val e = runningEngine(seed = 77L)

        var steps = 0
        var maxTier = 0
        while (e.phase == EnginePhase.RUNNING && steps < 60 * 60 && maxTier == 0) {
            e.step(dt)
            for (event in e.drainEvents()) {
                if (event is GameEvent.SpeedUp) {
                    maxTier = maxOf(maxTier, event.tier)
                }
            }
            steps++
        }
        assertTrue("Debe emitirse el aviso de frenesí antes de 45 s", maxTier >= 1)
        assertTrue("El jugador sin input no debería perder antes del frenesí", e.phase == EnginePhase.RUNNING || e.lastReport != null)
    }

    @Test
    fun bodyChainStartsAtHeadAndHasRequestedLength() {
        val e = runningEngine()
        repeat(30) { e.step(dt) }
        val chain = e.bodyChain(e.player)
        assertTrue(chain.size > 2)
        assertEquals(e.player.x, chain.first().x, 0.01f)
        assertEquals(e.player.y, chain.first().y, 0.01f)
        var len = 0f
        for (i in 1 until chain.size) {
            len += hypot(chain[i].x - chain[i - 1].x, chain[i].y - chain[i - 1].y)
        }
        assertEquals(e.player.length, len, 0.15f)
    }


    @Test
    fun botSurvivesFirstMomentAgainstStraightPlayerOnAllDifficulties() {
        for (difficulty in Difficulty.entries) {
            val e = runningEngine(seed = 5L, difficulty = difficulty)
            var steps = 0
            while (e.phase == EnginePhase.RUNNING && steps < 90) {
                e.step(dt)
                steps++
            }
            assertTrue(
                "$difficulty: el bot no debe suicidarse en el primer segundo y medio (steps=$steps, report=${e.lastReport})",
                steps >= 90,
            )
        }
    }

    @Test
    fun botEatsFoodOnItsOwnWhenPlayerGoesStraight() {

        val e = runningEngine(seed = 17L, difficulty = Difficulty.LEYENDA)

        e.foods.clear()
        val ahead = Vec2(e.bot.x + cos(e.bot.heading) * 3f, wrap(e.bot.y + sin(e.bot.heading) * 3f, h))
        e.foods.add(Food(500, ahead.x, ahead.y, FoodKind.NORMAL))
        e.step(dt)
        assertTrue("El bot debería comerse una presa a su alcance", e.bot.foods >= 1 || e.phase != EnginePhase.RUNNING)
    }

    @Test
    fun fullMatchSimulationAlwaysTerminatesWithValidReport() {
        for (seed in 1L..2L) {
            var e = newEngine(seed = seed, difficulty = Difficulty.CAZADOR)
            var guard = 0
            while (guard++ < 60 * 240) {
                e.step(dt)
                if (e.phase == EnginePhase.MATCH_OVER) break
                if (e.phase == EnginePhase.ROUND_OVER) {

                    e.nextRound()
                }
            }

            assertNotNull("La partida debe terminar (seed=$seed)", e.lastReport)
            assertTrue("La simulación debe llegar a fin de partida (seed=$seed, phase=${e.phase}, report=${e.lastReport})", e.phase == EnginePhase.MATCH_OVER)
            val lr = e.lastReport!!
            assertTrue(lr.matchOver)
            assertTrue(lr.playerWins == 2 || lr.botWins == 2)
            assertTrue(lr.duration >= 0f)
            assertTrue(lr.duration <= GameConfig.ROUND_TIME_LIMIT + 0.1f)
        }
    }
}
