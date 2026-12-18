package com.eljedai.rivalsnake.core

import java.util.PriorityQueue
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random


class BotBrain(private val difficulty: Difficulty, seed: Long) {

    private val rng = Random(seed xor 0x5EED5EEDL)
    private var planTimer = 0f
    private var plannedHeading = 0f
    private var targetFoodId: Int? = null
    private val path = IntArray(1024)
    private var pathLength = 0
    private var grid: TorusGrid? = null
    private var hazardXs = FloatArray(0)
    private var hazardYs = FloatArray(0)
    private var hazardCount = 0

    fun reset(snake: Snake) {
        planTimer = 0f
        plannedHeading = snake.heading
        targetFoodId = null
        pathLength = 0
    }


    fun update(engine: GameEngine, dt: Float) {
        val bot = engine.bot
        planTimer -= dt
        if (planTimer <= 0f) {
            planTimer = difficulty.reactionInterval
            plannedHeading = plan(engine)
        }
        bot.desiredHeading = plannedHeading
    }

    private fun plan(engine: GameEngine): Float {
        val bot = engine.bot
        val player = engine.player
        val w = engine.worldWidth
        val h = engine.worldHeight

        prepareHazards(engine)
        val g = TorusGrid(w, h, hazardXs, hazardYs, hazardCount, player.x, player.y)
        grid = g

        val currentAim = TargetAim()
        val gx = bot.x
        val gy = bot.y
        val parentPath = path


        var bestFoodUtility = Float.NEGATIVE_INFINITY
        var bestFood: Food? = null
        var bestFoodAimX = gx
        var bestFoodAimY = gy
        var bestFoodPathCopy = IntArray(0)
        var bestFoodPathLen = 0

        for (food in engine.foods) {
            val found = g.findPath(gx, gy, food.x, food.y, parentPath)
            if (found <= 0) continue
            val pathCost = g.lastCost * g.cellW
            val value = if (food.isGolden) 44f else 24f
            var utility = value - pathCost * 0.72f
            if (targetFoodId == food.id) utility += 9f
            val dPlayerHead = torusDistance(food.x, food.y, player.x, player.y, w, h)
            if (dPlayerHead < 12f) utility -= 11f
            if (utility > bestFoodUtility) {
                bestFoodUtility = utility
                bestFood = food
                val copyLen = min(found, parentPath.size)
                bestFoodPathLen = copyLen
                bestFoodPathCopy = parentPath.copyOf(copyLen)
                val waypoint = g.waypointAhead(bestFoodPathCopy, bestFoodPathLen, food.x, food.y, 3)
                bestFoodAimX = waypoint.first
                bestFoodAimY = waypoint.second
            }
        }

        if (bestFood != null && bestFoodUtility > -100000f) {
            currentAim.x = bestFoodAimX
            currentAim.y = bestFoodAimY
            currentAim.utility = bestFoodUtility
            currentAim.foodId = bestFood.id
        } else {
            targetFoodId = null
            currentAim.x = gx + polarX(bot.heading, 18f)
            currentAim.y = gy + polarY(bot.heading, 18f)
            currentAim.utility = -2000f
        }


        val toBot = torusDelta(player.x, player.y, bot.x, bot.y, w, h)
        val playerDist = sqrt((toBot.dx * toBot.dx + toBot.dy * toBot.dy).coerceAtLeast(0f))
        var interceptX = 0f
        var interceptY = 0f
        var hasIntercept = false
        var interceptUtility = Float.NEGATIVE_INFINITY
        var interceptPath = IntArray(0)
        var interceptPathLen = 0
        if (playerDist in 7f..62f) {
            val lead = 14f + 11f * difficulty.aggression
            val lateral = if (difficulty.aggression > 0.35f) 6.5f else 0f
            val rightX = -sin(player.heading)
            val rightY = cos(player.heading)
            val side = if (toBot.dx * rightX + toBot.dy * rightY >= 0f) 1f else -1f
            interceptX = wrap(player.x + cos(player.heading) * lead + rightX * lateral * side, w)
            interceptY = wrap(player.y + sin(player.heading) * lead + rightY * lateral * side, h)
            val safeFromBody = minHazardDistance(interceptX, interceptY, w, h) > GameConfig.HIT_RADIUS + 3.2f
            val safeFromHead = torusDistance(interceptX, interceptY, player.x, player.y, w, h) > 11f
            if (safeFromBody && safeFromHead) {
                val buf = IntArray(1024)
                val found = g.findPath(gx, gy, interceptX, interceptY, buf)
                if (found > 0) {
                    val cost = g.lastCost * g.cellW
                    val util = 20f + 48f * difficulty.aggression - cost * 0.72f
                    interceptUtility = util
                    interceptPathLen = min(found, buf.size)
                    interceptPath = buf.copyOf(interceptPathLen)
                    hasIntercept = true
                }
            }
        }

        if (hasIntercept && interceptUtility > currentAim.utility) {
            val wp = g.waypointAhead(interceptPath, interceptPathLen, interceptX, interceptY, 3)
            currentAim.x = wp.first
            currentAim.y = wp.second
            currentAim.utility = interceptUtility
            currentAim.sticky = false
            targetFoodId = currentAim.foodId
        } else {
            targetFoodId = currentAim.foodId
        }


        val noiseRoll = rng.nextFloat()
        val mistakeRoll = rng.nextFloat()
        var noise = (noiseRoll + mistakeRoll - 1f) * difficulty.mistakeAngleRad
        if (rng.nextFloat() < 0.06f) noise *= 1.6f

        val botDx = torusDelta(bot.x, bot.y, currentAim.x, currentAim.y, w, h)
        val targetAngle = atan2(botDx.dy, botDx.dx) + noise

        val chosen = chooseSteering(engine, targetAngle)
        return wrapAngle(chosen)
    }

    private fun prepareHazards(engine: GameEngine) {
        val count = engine.playerHazardCount()
        if (hazardXs.size < count) {
            hazardXs = FloatArray(count + 32)
            hazardYs = FloatArray(count + 32)
        }
        hazardCount = engine.fillPlayerHazards(hazardXs, hazardYs)
    }

    private fun minHazardDistance(x: Float, y: Float, w: Float, h: Float): Float {
        var minD2 = Float.MAX_VALUE
        for (i in 0 until hazardCount) {
            val dx = shortestDelta(x, hazardXs[i], w)
            val dy = shortestDelta(y, hazardYs[i], h)
            val d2 = dx * dx + dy * dy
            if (d2 < minD2) minD2 = d2
        }
        return sqrt(minD2)
    }

    private fun chooseSteering(engine: GameEngine, targetAngle: Float): Float {
        val bot = engine.bot
        val player = engine.player
        val w = engine.worldWidth
        val h = engine.worldHeight
        val speed = engine.currentSpeed()
        val pad = difficulty.safetyPad
        val horizon = difficulty.horizon
        val steps = max(7, (horizon / 0.065f).roundToInt())
        val stepDt = horizon / steps
        val maxTurnStep = GameConfig.TURN_RATE * stepDt


        val predX = FloatArray(steps + 1)
        val predY = FloatArray(steps + 1)
        val pdx = cos(player.heading) * speed
        val pdy = sin(player.heading) * speed
        for (i in 0..steps) {
            val t = i * stepDt
            predX[i] = wrap(player.x + pdx * t, w)
            predY[i] = wrap(player.y + pdy * t, h)
        }

        val base = bot.heading
        var bestOffset = 0f
        var bestScore = Float.NEGATIVE_INFINITY
        val maxReach = GameConfig.TURN_RATE * horizon

        for (deg in -120..120 step 15) {
            val offset = degToRad(deg.toFloat())
            val candidate = wrapAngle(base + offset)
            var x = bot.x
            var y = bot.y
            var heading = base
            var minClearance = 99f
            var hitAt = -1f

            for (step in 1..steps) {
                val delta = angleDelta(heading, candidate).coerceIn(-maxTurnStep, maxTurnStep)
                heading = wrapAngle(heading + delta)
                x = wrap(x + cos(heading) * speed * stepDt, w)
                y = wrap(y + sin(heading) * speed * stepDt, h)
                val t = step * stepDt
                if (t < 0.07f) continue

                var closest = 99f

                for (i in 0 until hazardCount) {
                    val dx = shortestDelta(x, hazardXs[i], w)
                    val dy = shortestDelta(y, hazardYs[i], h)
                    val d = sqrt(dx * dx + dy * dy) - GameConfig.HIT_RADIUS
                    if (d < closest) closest = d
                }

                val pdxT = shortestDelta(x, predX[step], w)
                val pdyT = shortestDelta(y, predY[step], h)
                val dPred = sqrt(pdxT * pdxT + pdyT * pdyT) - GameConfig.HIT_RADIUS
                if (dPred < closest) closest = dPred

                if (closest < minClearance) minClearance = closest
                if (closest < pad) {
                    hitAt = t
                    break
                }
            }

            val align = cos(wrapAngle(candidate - targetAngle))
            val score = if (hitAt >= 0f) {
                -50f + hitAt * 18f + minClearance.coerceAtMost(6f) * 1.1f + align * 0.4f
            } else {
                align * 2.6f -
                    abs(offset) / maxReach * 0.10f +
                    minClearance.coerceIn(0f, 7f) / 7f * 0.45f
            }
            if (score > bestScore) {
                bestScore = score
                bestOffset = offset
            }
        }
        return wrapAngle(base + bestOffset)
    }

    private class TargetAim {
        var x = 0f
        var y = 0f
        var utility = 0f
        var foodId: Int? = null
        var sticky = false
    }


    private inner class TorusGrid(
        private val worldW: Float,
        private val worldH: Float,
        hazardsX: FloatArray,
        hazardsY: FloatArray,
        hazardCount: Int,
        headX: Float,
        headY: Float,
        requestedCell: Float = 4.1f,
    ) {
        val nx: Int = max(4, (worldW / requestedCell).roundToInt())
        val ny: Int = max(4, (worldH / requestedCell).roundToInt())
        val cellW = worldW / nx
        val cellH = worldH / ny
        val cellSize = (cellW + cellH) * 0.5f
        private val blocked = BooleanArray(nx * ny)
        var lastCost = 0f
            private set

        init {
            val stride = max(1, hazardCount / 120)
            val margin = (GameConfig.HIT_RADIUS + 1.25f)
            val margin2 = margin * margin
            val headMargin2 = (GameConfig.HIT_RADIUS + 1.9f).let { it * it }
            for (iy in 0 until ny) {
                for (ix in 0 until nx) {
                    val cx = (ix + 0.5f) * cellW
                    val cy = (iy + 0.5f) * cellH
                    var blockedCell = false
                    var i = 0
                    while (i < hazardCount) {
                        val dx = shortestDelta(cx, hazardsX[i], worldW)
                        val dy = shortestDelta(cy, hazardsY[i], worldH)
                        if (dx * dx + dy * dy < margin2) {
                            blockedCell = true
                            break
                        }
                        i += stride
                    }
                    if (!blockedCell) {
                        val dx = shortestDelta(cx, headX, worldW)
                        val dy = shortestDelta(cy, headY, worldH)
                        if (dx * dx + dy * dy < headMargin2) blockedCell = true
                    }
                    blocked[iy * nx + ix] = blockedCell
                }
            }
        }

        private fun cellIndex(x: Float, y: Float): Int {
            val ix = floor(wrap(x, worldW) / cellW).toInt().coerceIn(0, nx - 1)
            val iy = floor(wrap(y, worldH) / cellH).toInt().coerceIn(0, ny - 1)
            return iy * nx + ix
        }


        fun findPath(fromX: Float, fromY: Float, toX: Float, toY: Float, outPath: IntArray): Int {
            val start = cellIndex(fromX, fromY)
            val goal = cellIndex(toX, toY)
            if (start == goal) {
                if (outPath.isNotEmpty()) outPath[0] = start
                lastCost = 0f
                return 1
            }
            val n = nx * ny
            val gScore = FloatArray(n) { Float.MAX_VALUE }
            val fScore = FloatArray(n) { Float.MAX_VALUE }
            val cameFrom = IntArray(n) { -1 }
            val closed = BooleanArray(n)

            val gx = goal % nx
            val gy = goal / nx
            fun heuristic(idx: Int): Float {
                val x = idx % nx
                val y = idx / nx
                val dx = abs(x - gx).let { min(it, nx - it) }
                val dy = abs(y - gy).let { min(it, ny - it) }
                val mn = min(dx, dy)
                val mx = max(dx, dy)
                return mx + (SQRT2 - 1f) * mn
            }

            val heap = PriorityQueue<OpenNode>(compareBy { it.f })
            gScore[start] = 0f
            fScore[start] = heuristic(start)
            heap.add(OpenNode(start, fScore[start]))

            val neighborDx = intArrayOf(1, -1, 0, 0, 1, 1, -1, -1)
            val neighborDy = intArrayOf(0, 0, 1, -1, 1, -1, 1, -1)
            val neighborCost = floatArrayOf(1f, 1f, 1f, 1f, SQRT2, SQRT2, SQRT2, SQRT2)
            var found = false

            while (heap.isNotEmpty()) {
                val current = heap.poll()?.index ?: continue
                if (closed[current]) continue
                closed[current] = true
                if (current == goal) {
                    found = true
                    break
                }
                val cx = current % nx
                val cy = current / nx
                for (k in 0 until 8) {
                    val nxp = (cx + neighborDx[k] + nx) % nx
                    val nyp = (cy + neighborDy[k] + ny) % ny
                    val next = nyp * nx + nxp
                    if (closed[next]) continue
                    if (next != goal && blocked[next]) continue
                    val diagonal = k >= 4
                    if (diagonal) {
                        val sideA = cy * nx + nxp
                        val sideB = nyp * nx + cx
                        if (blocked[sideA] || blocked[sideB]) continue
                    }
                    val tentative = gScore[current] + neighborCost[k]
                    if (tentative < gScore[next]) {
                        gScore[next] = tentative
                        cameFrom[next] = current
                        fScore[next] = tentative + heuristic(next)
                        heap.add(OpenNode(next, fScore[next]))
                    }
                }
            }

            if (!found) {
                lastCost = 0f
                return 0
            }
            lastCost = gScore[goal]


            var len = 0
            var node = goal
            while (node != -1 && len < outPath.size) {
                outPath[len++] = node
                if (node == start) break
                node = cameFrom[node]
            }
            if (len == 0 || outPath[len - 1] != start) return 0
            var i = 0
            var j = len - 1
            while (i < j) {
                val tmp = outPath[i]
                outPath[i] = outPath[j]
                outPath[j] = tmp
                i++
                j--
            }
            return len
        }


        fun waypointAhead(pathIndices: IntArray, len: Int, targetX: Float, targetY: Float, ahead: Int): Pair<Float, Float> {
            if (len <= 1) return targetX to targetY
            val idx = min(ahead, len - 1)
            if (idx >= len - 1) return targetX to targetY
            val cell = pathIndices[idx]
            val ix = cell % nx
            val iy = cell / nx
            return ((ix + 0.5f) * cellW) to ((iy + 0.5f) * cellH)
        }

    }

    private companion object {
        const val SQRT2 = 1.4142135f
    }
}

private class OpenNode(val index: Int, val f: Float)
