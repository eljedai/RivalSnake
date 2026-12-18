package com.eljedai.rivalsnake.core

import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

data class Vec2(val x: Float, val y: Float) {
    operator fun plus(other: Vec2) = Vec2(x + other.x, y + other.y)
    operator fun minus(other: Vec2) = Vec2(x - other.x, y - other.y)
    operator fun times(scale: Float) = Vec2(x * scale, y * scale)
}

fun wrap(value: Float, size: Float): Float {
    val m = value % size
    return if (m < 0f) m + size else m
}


fun shortestDelta(from: Float, to: Float, size: Float): Float {
    var d = (to - from) % size
    if (d > size / 2f) d -= size
    if (d < -size / 2f) d += size
    return d
}

data class TorusDelta(val dx: Float, val dy: Float)

fun torusDelta(fromX: Float, fromY: Float, toX: Float, toY: Float, width: Float, height: Float): TorusDelta =
    TorusDelta(shortestDelta(fromX, toX, width), shortestDelta(fromY, toY, height))

fun torusDistSq(ax: Float, ay: Float, bx: Float, by: Float, width: Float, height: Float): Float {
    val dx = shortestDelta(ax, bx, width)
    val dy = shortestDelta(ay, by, height)
    return dx * dx + dy * dy
}

fun torusDistance(ax: Float, ay: Float, bx: Float, by: Float, width: Float, height: Float): Float =
    kotlin.math.sqrt(torusDistSq(ax, ay, bx, by, width, height))


fun wrapAngle(angle: Float): Float {
    var a = angle % TWO_PI
    if (a <= -PI) a += TWO_PI
    if (a > PI) a -= TWO_PI
    return a
}


fun angleDelta(from: Float, to: Float): Float = wrapAngle(to - from)

fun angleOf(dx: Float, dy: Float): Float = atan2(dy, dx)

fun polarX(angle: Float, radius: Float): Float = cos(angle) * radius
fun polarY(angle: Float, radius: Float): Float = sin(angle) * radius

fun distance(ax: Float, ay: Float, bx: Float, by: Float): Float = hypot(bx - ax, by - ay)

const val TWO_PI = (PI * 2.0).toFloat()
fun degToRad(degrees: Float): Float = (degrees * PI / 180.0).toFloat()
