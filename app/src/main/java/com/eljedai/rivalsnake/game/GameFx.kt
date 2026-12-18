package com.eljedai.rivalsnake.game

import androidx.compose.ui.graphics.Color
import com.eljedai.rivalsnake.core.wrap
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var life: Float,
    val maxLife: Float,
    val size: Float,
    val color: Color,
    val glow: Boolean,
)

data class RingFx(
    var x: Float,
    var y: Float,
    var age: Float = 0f,
    val duration: Float,
    val startRadius: Float,
    val endRadius: Float,
    val color: Color,
    val width: Float = 0.55f,
)

data class FloaterFx(
    var x: Float,
    var y: Float,
    val text: String,
    val color: Color,
    var life: Float,
    val maxLife: Float,
    val size: Float = 3.2f,
)


class GameFx {
    val particles = ArrayList<Particle>(96)
    val rings = ArrayList<RingFx>(12)
    val floaters = ArrayList<FloaterFx>(8)
    var shake: Float = 0f
        private set
    var roundFlash: Float = 0f
        private set
    var flashColor: Color = Color.Transparent
        private set
    var playerEatPulse: Float = 0f
        private set
    var botEatPulse: Float = 0f
        private set

    private val rng = Random(0xBADC0FFEL)

    fun clear() {
        particles.clear()
        rings.clear()
        floaters.clear()
        shake = 0f
        roundFlash = 0f
        playerEatPulse = 0f
        botEatPulse = 0f
    }

    fun spawnEat(byPlayer: Boolean, golden: Boolean, x: Float, y: Float, points: Int) {
        val palette = when {
            golden -> listOf(Color(0xFFFFE08A), Color(0xFFFFC857), Color(0xFFFFF6D5), Color(0xFFFFA63D))
            byPlayer -> listOf(Color(0xFF5CFFBA), Color(0xFF19E6A0), Color(0xFFD5FFE9), Color(0xFF9BF7FF))
            else -> listOf(Color(0xFFFF7A85), Color(0xFFFF5466), Color(0xFFFFD2C2), Color(0xFFFFB04D))
        }
        val count = if (golden) 26 else 13
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * 6.28318f + rng.nextFloat() * 0.7f
            val speed = (if (golden) 14f else 9f) + rng.nextFloat() * (if (golden) 30f else 19f)
            particles.add(
                Particle(
                    x = x,
                    y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = 0.38f + rng.nextFloat() * 0.45f,
                    maxLife = 0.83f,
                    size = 0.38f + rng.nextFloat() * 0.62f,
                    color = palette[i % palette.size],
                    glow = golden || i % 3 == 0,
                )
            )
        }
        rings.add(
            RingFx(
                x = x,
                y = y,
                duration = if (golden) 0.55f else 0.34f,
                startRadius = if (golden) 2.4f else 1.6f,
                endRadius = if (golden) 11.5f else 6.8f,
                color = if (golden) Color(0xFFFFD36B) else if (byPlayer) Color(0xFF66FFC6) else Color(0xFFFF7888),
                width = if (golden) 0.8f else 0.5f,
            )
        )
        floaters.add(
            FloaterFx(
                x = x,
                y = y - 2.6f,
                text = "+$points",
                color = if (golden) Color(0xFFFFE19A) else if (byPlayer) Color(0xFFC9FFEA) else Color(0xFFFFD4D8),
                life = 0.8f,
                maxLife = 0.8f,
                size = if (golden) 4.2f else 3.1f,
            )
        )
        if (byPlayer) playerEatPulse = 1f else botEatPulse = 1f
    }

    fun spawnGoldenSpawn(x: Float, y: Float) {
        rings.add(RingFx(x, y, duration = 0.85f, startRadius = 1f, endRadius = 13f, color = Color(0xFFFFD36B), width = 0.9f))
        rings.add(RingFx(x, y, duration = 0.55f, startRadius = 1f, endRadius = 7f, color = Color(0xFFFFF2C4), width = 0.5f))
        repeat(10) { i ->
            val a = i / 10f * 6.28318f
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(a) * 10f, vy = sin(a) * 10f,
                    life = 0.6f, maxLife = 0.6f, size = 0.48f,
                    color = Color(0xFFFFE08A), glow = true,
                )
            )
        }
    }

    fun spawnImpact(x: Float, y: Float, primary: Color, secondary: Color, big: Boolean) {
        val count = if (big) 42 else 24
        repeat(count) { i ->
            val angle = (i.toFloat() / count) * 6.28318f + rng.nextFloat() * 0.35f
            val speed = (if (big) 16f else 9f) + rng.nextFloat() * (if (big) 46f else 26f)
            particles.add(
                Particle(
                    x = x, y = y,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed,
                    life = 0.42f + rng.nextFloat() * 0.75f,
                    maxLife = 1.17f,
                    size = 0.45f + rng.nextFloat() * (if (big) 1.05f else 0.7f),
                    color = if (i % 3 == 0) Color(0xFFFFF1C9) else if (i % 2 == 0) primary else secondary,
                    glow = true,
                )
            )
        }
        rings.add(RingFx(x, y, duration = if (big) 0.7f else 0.5f, startRadius = 2.5f, endRadius = if (big) 20f else 12f, color = primary, width = if (big) 1.1f else 0.7f))
        shake = maxOf(shake, if (big) 1f else 0.55f)
    }

    fun setFlash(color: Color, strength: Float = 1f) {
        flashColor = color
        roundFlash = strength
    }

    fun update(dt: Float, worldWidth: Float, worldHeight: Float) {
        val drag = exp(-2.3f * dt)
        var i = particles.size - 1
        while (i >= 0) {
            val p = particles[i]
            p.life -= dt
            if (p.life <= 0f) {
                particles.removeAt(i)
            } else {
                p.x = wrap(p.x + p.vx * dt, worldWidth)
                p.y = wrap(p.y + p.vy * dt, worldHeight)
                p.vx *= drag
                p.vy *= drag
            }
            i--
        }
        i = rings.size - 1
        while (i >= 0) {
            val r = rings[i]
            r.age += dt
            if (r.age >= r.duration || r.endRadius <= 0f) rings.removeAt(i)
            i--
        }
        i = floaters.size - 1
        while (i >= 0) {
            val f = floaters[i]
            f.life -= dt
            if (f.life <= 0f) {
                floaters.removeAt(i)
            } else {
                f.y += -5.2f * dt
            }
            i--
        }
        shake = (shake - dt * 3.6f).coerceAtLeast(0f)
        roundFlash = (roundFlash - dt * 3.2f).coerceAtLeast(0f)
        playerEatPulse = (playerEatPulse - dt * 3.8f).coerceAtLeast(0f)
        botEatPulse = (botEatPulse - dt * 3.8f).coerceAtLeast(0f)
    }
}
