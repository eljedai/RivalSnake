package com.eljedai.rivalsnake.ui.render

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.RivalImages
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.core.Food
import com.eljedai.rivalsnake.core.FoodKind
import com.eljedai.rivalsnake.core.GameConfig
import com.eljedai.rivalsnake.core.GameEngine
import com.eljedai.rivalsnake.core.Snake
import com.eljedai.rivalsnake.core.Vec2
import com.eljedai.rivalsnake.ui.theme.DisplayFont
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.math.sqrt


object HeadSpriteConfig {
    const val WIDTH = 8.1f
    const val HEIGHT = 11.4f
    const val PIVOT_X = 0.5f
    const val PIVOT_Y = 0.385f
}

private class SnakePalette(
    val light: Color,
    val base: Color,
    val dark: Color,
    val outline: Color,
    val pattern: Color,
    val patternAlt: Color,
    val glow: Color,
    val banded: Boolean,
)

private val EmeraldPalette = SnakePalette(
    light = Color(0xFF70EC98),
    base = Color(0xFF1F9E61),
    dark = Color(0xFF0B5435),
    outline = Color(0xFF041B11),
    pattern = Color(0xFFD8FFB2),
    patternAlt = Color(0xFFFFE27A),
    glow = Color(0xFF2CFFA8),
    banded = false,
)

private val RubyPalette = SnakePalette(
    light = Color(0xFFFF9275),
    base = Color(0xFFC1242D),
    dark = Color(0xFF620A17),
    outline = Color(0xFF280508),
    pattern = Color(0xFF3D0710),
    patternAlt = Color(0xFFFFC66B),
    glow = Color(0xFFFF6A66),
    banded = true,
)

private class BodySample(
    val cx: Float,
    val cy: Float,
    val tx: Float,
    val ty: Float,
    val nx: Float,
    val ny: Float,
    val half: Float,
    val arc: Float,
)

private class BodyShape(
    val samples: List<BodySample>,
    val path: Path,
    val minX: Float,
    val minY: Float,
    val maxX: Float,
    val maxY: Float,
    val length: Float,
) {
    private val arcs = FloatArray(samples.size) { samples[it].arc }

    fun at(arc: Float): BodySample {
        val s = arc.coerceIn(0f, length)
        if (samples.size == 1) return samples[0]
        var lo = 0
        var hi = samples.size - 1
        while (lo + 1 < hi) {
            val mid = (lo + hi) shr 1
            if (arcs[mid] <= s) lo = mid else hi = mid
        }
        val a = samples[lo]
        val b = samples[hi]
        val span = (b.arc - a.arc).coerceAtLeast(0.0001f)
        val t = ((s - a.arc) / span).coerceIn(0f, 1f)
        return BodySample(
            cx = a.cx + (b.cx - a.cx) * t,
            cy = a.cy + (b.cy - a.cy) * t,
            tx = a.tx + (b.tx - a.tx) * t,
            ty = a.ty + (b.ty - a.ty) * t,
            nx = a.nx + (b.nx - a.nx) * t,
            ny = a.ny + (b.ny - a.ny) * t,
            half = a.half + (b.half - a.half) * t,
            arc = s,
        )
    }
}


fun DrawScope.drawRivalsGame(
    viewModel: RivalsViewModel,
    textMeasurer: TextMeasurer,
) {
    val engine = viewModel.engine ?: return
    val images = viewModel.images
    val fx = viewModel.fx
    val w = engine.worldWidth
    val h = engine.worldHeight
    val scale = size.height / h
    val density = this.density


    drawArenaBackdrop(images.arenaBg, scale, density)
    val t = engine.roundTime
    drawFireflies(w, h, scale, t)


    val shake = fx.shake
    val ox = if (shake > 0.001f) sin(t * 93f + 1.7f) * shake * 7.5f * scale else 0f
    val oy = if (shake > 0.001f) cos(t * 77f + 0.3f) * shake * 6.0f * scale else 0f


    for (food in engine.foods) {
        if (food.kind == FoodKind.NORMAL) drawFood(food, engine, scale, ox, oy, w, h, density)
    }
    for (food in engine.foods) {
        if (food.kind == FoodKind.GOLDEN) drawFood(food, engine, scale, ox, oy, w, h, density)
    }


    drawSnake(
        engine = engine,
        snake = engine.bot,
        palette = RubyPalette,
        head = images.headRuby,
        scale = scale,
        ox = ox,
        oy = oy,
        eatPulse = fx.botEatPulse,
        goldenPulse = false,
    )
    drawSnake(
        engine = engine,
        snake = engine.player,
        palette = EmeraldPalette,
        head = images.headEmerald,
        scale = scale,
        ox = ox,
        oy = oy,
        eatPulse = fx.playerEatPulse,
        goldenPulse = fx.playerEatPulse > 0.55f && fx.flashColor == Color(0xFFFFC857),
    )


    drawEffects(engine, viewModel, scale, ox, oy, w, h, density, textMeasurer)


    if (fx.roundFlash > 0.001f) {
        drawRect(color = fx.flashColor.copy(alpha = fx.roundFlash * 0.16f))
    }
}

private fun DrawScope.drawArenaBackdrop(bg: ImageBitmap, scale: Float, density: Float) {
    val iw = size.width.roundToInt().coerceAtLeast(1)
    val ih = size.height.roundToInt().coerceAtLeast(1)
    drawRect(Color(0xFF03100C))
    drawImage(
        image = bg,
        srcOffset = IntOffset.Zero,
        srcSize = IntSize(bg.width, bg.height),
        dstOffset = IntOffset.Zero,
        dstSize = IntSize(iw, ih),
        alpha = 0.82f,
        filterQuality = FilterQuality.Medium,
    )

    drawRect(
        brush = Brush.verticalGradient(
            0f to Color(0xC004120E),
            0.28f to Color(0x3D04120E),
            0.62f to Color(0x2E04120E),
            1f to Color(0xC704120E),
        )
    )
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x3332FFB7), Color(0x00000000)),
            center = Offset(size.width * 0.5f, size.height * 0.46f),
            radius = size.height * 0.62f,
        )
    )

    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(Color(0x00000000), Color(0x66000000)),
            center = Offset(size.width * 0.5f, size.height * 0.5f),
            radius = max(size.width, size.height) * 0.72f,
        )
    )
}

private fun DrawScope.drawFireflies(w: Float, h: Float, scale: Float, t: Float) {

    for (i in 0 until 16) {
        val fx = ((i * 0.6180339f + 0.13f) % 1f) * w
        val fy = ((i * 0.3819660f + 0.27f) % 1f) * h
        val x = (fx + sin(t * 0.35f + i * 1.9f) * 2.4f) * scale
        val y = (fy + cos(t * 0.28f + i * 2.7f) * 2.0f) * scale + sin(t * 0.8f + i) * 1.5f * scale
        val pulse = 0.35f + 0.65f * (0.5f + 0.5f * sin(t * (0.9f + (i % 4) * 0.2f) + i * 1.3f))
        val gold = i % 3 != 0
        val c = if (gold) Color(0xFFFFD36B) else Color(0xFF4CFFB9)
        val r = (3.2f + (i % 3)) * scale
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(c.copy(alpha = 0.55f * pulse), c.copy(alpha = 0.16f * pulse), Color.Transparent),
                center = Offset(x, y),
                radius = r * 2.4f,
            ),
            radius = r * 2.4f,
            center = Offset(x, y),
        )
        drawCircle(color = Color(0xFFFFF7D9).copy(alpha = 0.85f * pulse), radius = 0.7f * scale, center = Offset(x, y))
    }
}

private fun DrawScope.drawFood(
    food: Food,
    engine: GameEngine,
    scale: Float,
    ox: Float,
    oy: Float,
    w: Float,
    h: Float,
    density: Float,
) {
    val golden = food.kind == FoodKind.GOLDEN
    val margin = (if (golden) 12f else 8f) * scale
    val pulse = 1f + 0.075f * sin(engine.roundTime * 4.4f + food.id * 1.7f)
    val hover = sin(engine.roundTime * 2.3f + food.id) * 0.18f
    for (kx in -1..1) {
        for (ky in -1..1) {
            val wx = food.x + kx * w
            val wy = food.y + ky * h
            val cx = wx * scale + ox
            val cy = (wy + hover) * scale + oy
            if (cx < -margin || cx > size.width + margin || cy < -margin || cy > size.height + margin) continue
            val c = Offset(cx, cy)
            val r = (if (golden) 2.85f else 2.15f) * pulse * scale


            val glowRadius = (if (golden) 10.5f else 6.2f) * scale
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (golden) listOf(
                        Color(0x99FFD34D), Color(0x55FFB52E), Color(0x14FF9E1B), Color.Transparent,
                    ) else listOf(
                        Color(0x66FFB347), Color(0x33FF9A2E), Color.Transparent,
                    ),
                    center = c,
                    radius = glowRadius,
                ),
                radius = glowRadius,
                center = c,
            )

            if (golden) {

                rotate(degrees = engine.roundTime * 38f + food.id * 23f, pivot = c) {
                    val inner = r * 1.15f
                    val outer = r * 2.05f + sin(engine.roundTime * 5f) * 0.25f * scale
                    for (i in 0 until 8) {
                        val a = i * (PI / 4f).toFloat()
                        val long = i % 2 == 0
                        val ro = if (long) outer else inner + (outer - inner) * 0.55f
                        val dirX = cos(a)
                        val dirY = sin(a)
                        val nx = -dirY
                        val ny = dirX
                        val halfW = (if (long) 0.22f else 0.14f) * scale
                        val path = Path().apply {
                            moveTo(c.x + dirX * ro, c.y + dirY * ro)
                            lineTo(c.x + dirX * inner + nx * halfW, c.y + dirY * inner + ny * halfW)
                            lineTo(c.x + dirX * inner * 0.8f, c.y + dirY * inner * 0.8f)
                            lineTo(c.x + dirX * inner - nx * halfW, c.y + dirY * inner - ny * halfW)
                            close()
                        }
                        drawPath(path, Color(0xFFFFE9A3).copy(alpha = 0.8f))
                    }
                }

                val frac = ((food.expiresAt - engine.roundTime) / GameConfig.GOLDEN_LIFETIME).coerceIn(0f, 1f)
                val ringR = r * 1.75f
                drawArc(
                    color = Color(0x55FFE08A),
                    startAngle = 0f,
                    sweepAngle = 360f,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2, ringR * 2),
                    style = Stroke(width = 0.32f * scale),
                )
                drawArc(
                    color = Color(0xFFFFF0BE),
                    startAngle = -90f,
                    sweepAngle = 360f * frac,
                    useCenter = false,
                    topLeft = Offset(c.x - ringR, c.y - ringR),
                    size = Size(ringR * 2, ringR * 2),
                    style = Stroke(width = 0.55f * scale, cap = StrokeCap.Round),
                )
            } else {

                rotate(degrees = -32f + food.id * 19f, pivot = Offset(c.x, c.y - r * 0.78f)) {
                    drawOval(
                        brush = Brush.linearGradient(
                            listOf(Color(0xFFB4FFB0), Color(0xFF27A765), Color(0xFF0B5A39)),
                            start = Offset(c.x - r * 0.5f, c.y - r * 1.1f),
                            end = Offset(c.x + r * 0.5f, c.y - r * 0.5f),
                        ),
                        topLeft = Offset(c.x - r * 0.62f, c.y - r * 1.12f),
                        size = Size(r * 1.24f, r * 0.58f),
                    )
                }
            }


            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (golden) listOf(
                        Color(0xFFFFFFEA), Color(0xFFFFE27A), Color(0xFFFFB22E), Color(0xFFD96A0B),
                    ) else listOf(
                        Color(0xFFFFF5C7), Color(0xFFFFCE62), Color(0xFFFF9A2B), Color(0xFFB94D0A),
                    ),
                    center = Offset(c.x - r * 0.32f, c.y - r * 0.36f),
                    radius = r * 1.6f,
                ),
                radius = r,
                center = c,
            )
            drawCircle(
                color = Color(0xFF7A2B06).copy(alpha = 0.35f),
                radius = r,
                center = c,
                style = Stroke(width = 0.32f * scale),
            )
            drawOval(
                color = Color.White.copy(alpha = 0.72f),
                topLeft = Offset(c.x - r * 0.50f, c.y - r * 0.58f),
                size = Size(r * 0.54f, r * 0.30f),
            )

            drawCircle(
                color = Color(0xFFFFE7A0).copy(alpha = 0.35f),
                radius = r * 0.28f,
                center = Offset(c.x + r * 0.34f, c.y + r * 0.42f),
            )
        }
    }
}

private fun bodyHalfWidth(s: Float, length: Float): Float {
    val full = GameConfig.BODY_WIDTH * 0.5f
    val neck = if (s < 4.4f) {
        val t = (s / 4.4f).coerceIn(0f, 1f)
        val smooth = t * t * (3f - 2f * t)
        0.80f + 0.20f * smooth
    } else 1f
    val taperLen = min(12.5f, length * 0.34f)
    var taper = 1f
    if (s > length - taperLen && taperLen > 0.01f) {
        val t = ((s - (length - taperLen)) / taperLen).coerceIn(0f, 1f)

        taper = (1f - t * t * (3f - 2f * t) * 0.88f - 0.12f * t).coerceIn(0f, 1f)
    }
    return full * neck * taper
}

private fun resampleBody(chain: List<Vec2>, length: Float): List<Vec2> {
    if (chain.isEmpty()) return emptyList()
    val spacing = 0.72f
    val pts = ArrayList<Vec2>(128)
    pts.add(chain[0])

    val arcs = FloatArray(chain.size)
    for (i in 1 until chain.size) {
        val dx = chain[i].x - chain[i - 1].x
        val dy = chain[i].y - chain[i - 1].y
        arcs[i] = arcs[i - 1] + sqrt(dx * dx + dy * dy)
    }
    var next = spacing
    var seg = 1
    while (seg < chain.size && next < length - 0.05f) {
        while (seg < chain.size && arcs[seg] < next) seg++
        if (seg >= chain.size) break
        val a = chain[seg - 1]
        val b = chain[seg]
        val span = (arcs[seg] - arcs[seg - 1]).coerceAtLeast(0.0001f)
        val t = ((next - arcs[seg - 1]) / span).coerceIn(0f, 1f)
        pts.add(Vec2(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t))
        next += spacing
    }
    if (pts.size == 1 || pts.last() != chain.last()) pts.add(chain.last())
    return pts
}

private fun buildBodyShape(chain: List<Vec2>, length: Float): BodyShape {
    val pts = resampleBody(chain, length)
    val n = pts.size
    val arcs = FloatArray(n)
    for (i in 1 until n) {
        arcs[i] = arcs[i - 1] + kotlin.math.hypot((pts[i].x - pts[i - 1].x).toDouble(), (pts[i].y - pts[i - 1].y).toDouble()).toFloat()
    }
    val total = arcs[n - 1].coerceAtLeast(0.0001f)
    val samples = ArrayList<BodySample>(n)
    for (i in 0 until n) {
        val prev = pts[(i - 1).coerceAtLeast(0)]
        val next = pts[(i + 1).coerceAtMost(n - 1)]
        var tx = next.x - prev.x
        var ty = next.y - prev.y
        val len = sqrt(tx * tx + ty * ty).coerceAtLeast(0.0001f)
        tx /= len
        ty /= len
        val s = arcs[i] / total * length
        val half = bodyHalfWidth(s, length)
        samples.add(
            BodySample(
                cx = pts[i].x,
                cy = pts[i].y,
                tx = tx,
                ty = ty,
                nx = -ty,
                ny = tx,
                half = half,
                arc = s,
            )
        )
    }
    val path = Path()

    for (i in 0 until n) {
        val s = samples[i]
        val x = s.cx + s.nx * s.half
        val y = s.cy + s.ny * s.half
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }

    for (i in n - 1 downTo 0) {
        val s = samples[i]
        path.lineTo(s.cx - s.nx * s.half, s.cy - s.ny * s.half)
    }
    path.close()

    var minX = Float.MAX_VALUE
    var minY = Float.MAX_VALUE
    var maxX = Float.MIN_VALUE
    var maxY = Float.MIN_VALUE
    for (p in pts) {
        if (p.x < minX) minX = p.x
        if (p.x > maxX) maxX = p.x
        if (p.y < minY) minY = p.y
        if (p.y > maxY) maxY = p.y
    }
    return BodyShape(samples, path, minX, minY, maxX, maxY, length)
}

private fun shiftRange(minCoord: Float, maxCoord: Float, size: Float): IntRange {
    val kMin = ceil((-maxCoord) / size).toInt() - 1
    val kMax = floor((size - minCoord) / size).toInt() + 1
    return if (kMin > kMax) IntRange.EMPTY else kMin..kMax
}

private fun DrawScope.drawSnake(
    engine: GameEngine,
    snake: Snake,
    palette: SnakePalette,
    head: ImageBitmap,
    scale: Float,
    ox: Float,
    oy: Float,
    eatPulse: Float,
    goldenPulse: Boolean,
) {
    val w = engine.worldWidth
    val h = engine.worldHeight
    val chain = engine.bodyChain(snake)
    if (chain.isEmpty()) return
    val shape = buildBodyShape(chain, snake.length)
    val kxRange = shiftRange(shape.minX, shape.maxX, w)
    val kyRange = shiftRange(shape.minY, shape.maxY, h)

    val fillBrush = Brush.linearGradient(
        colors = listOf(
            palette.light.copy(alpha = 0.96f),
            palette.base,
            palette.base,
            palette.dark,
        ),
        start = Offset(shape.minX, shape.minY),
        end = Offset(shape.maxX, shape.maxY),
    )
    val shadowPath = Path().apply { addPath(shape.path, Offset(1.15f, 1.7f)) }

    for (kx in kxRange) {
        for (ky in kyRange) {

            withTransform({
                translate(ox + kx * w * scale, oy + ky * h * scale)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawPath(shadowPath, Color.Black.copy(alpha = 0.42f))
            }

            withTransform({
                translate(ox + kx * w * scale, oy + ky * h * scale)
                scale(scale, scale, pivot = Offset.Zero)
            }) {
                drawPath(shape.path, fillBrush)
                clipPath(shape.path) {

                    drawBodyRibbons(shape, palette)
                    if (palette.banded) drawRubyPattern(shape, palette) else drawEmeraldPattern(shape, palette)
                }

                drawPath(
                    path = shape.path,
                    color = palette.outline,
                    style = Stroke(width = 0.62f, join = StrokeJoin.Round, cap = StrokeCap.Round),
                )

                val middle = Path()
                var s = 1.8f
                var first = true
                while (s < shape.length - 1.2f) {
                    val smp = shape.at(s)
                    if (first) {
                        middle.moveTo(smp.cx, smp.cy)
                        first = false
                    } else {
                        middle.lineTo(smp.cx, smp.cy)
                    }
                    s += 1.1f
                }
                drawPath(
                    middle,
                    color = palette.dark.copy(alpha = 0.20f),
                    style = Stroke(width = 0.20f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(0.45f, 0.55f))),
                )
            }
        }
    }

    drawSnakeHead(engine, snake, palette, head, scale, ox, oy, eatPulse, goldenPulse)
}

private fun DrawScope.drawBodyRibbons(shape: BodyShape, palette: SnakePalette) {

    val sheen = Path()
    var s = 0.8f
    var first = true
    while (s < shape.length - 0.8f) {
        val smp = shape.at(s)
        val f = (0.34f + 0.20f * sin(s * 0.21f + 0.8f)).coerceIn(0.12f, 0.55f)
        val x = smp.cx + smp.nx * smp.half * f
        val y = smp.cy + smp.ny * smp.half * f
        if (first) {
            sheen.moveTo(x, y)
            first = false
        } else sheen.lineTo(x, y)
        s += 0.9f
    }
    drawPath(
        sheen,
        color = Color.White.copy(alpha = 0.11f),
        style = Stroke(width = GameConfig.BODY_WIDTH * 0.22f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )


    val shade = Path()
    s = 0.8f
    first = true
    while (s < shape.length - 0.8f) {
        val smp = shape.at(s)
        val x = smp.cx - smp.nx * smp.half * 0.68f
        val y = smp.cy - smp.ny * smp.half * 0.68f
        if (first) {
            shade.moveTo(x, y)
            first = false
        } else shade.lineTo(x, y)
        s += 0.9f
    }
    drawPath(
        shade,
        color = palette.dark.copy(alpha = 0.34f),
        style = Stroke(width = GameConfig.BODY_WIDTH * 0.14f, cap = StrokeCap.Round, join = StrokeJoin.Round),
    )
}

private fun DrawScope.drawEmeraldPattern(shape: BodyShape, palette: SnakePalette) {
    var s = 5.2f
    var k = 0
    while (s < shape.length - 2.2f) {
        val c = shape.at(s)
        val len = if (k % 2 == 0) 1.7f else 1.35f
        val wid = c.half * (if (k % 2 == 0) 0.68f else 0.55f)
        val diamond = Path().apply {
            moveTo(c.cx + c.tx * len, c.cy + c.ty * len)
            lineTo(c.cx + c.nx * wid, c.cy + c.ny * wid)
            lineTo(c.cx - c.tx * len, c.cy - c.ty * len)
            lineTo(c.cx - c.nx * wid, c.cy - c.ny * wid)
            close()
        }
        drawPath(diamond, palette.pattern.copy(alpha = 0.50f))
        drawPath(diamond, palette.dark.copy(alpha = 0.38f), style = Stroke(width = 0.16f, join = StrokeJoin.Round))

        drawCircle(palette.patternAlt.copy(alpha = 0.62f), radius = c.half * 0.15f, center = Offset(c.cx, c.cy))


        val sideS = s + 2.6f
        if (sideS < shape.length - 3f) {
            val side = shape.at(sideS)
            for (sign in intArrayOf(-1, 1)) {
                val spot = Offset(
                    side.cx + side.nx * sign * side.half * 0.62f,
                    side.cy + side.ny * sign * side.half * 0.62f,
                )
                drawCircle(palette.light.copy(alpha = 0.50f), radius = side.half * 0.19f, center = spot)
                drawCircle(palette.patternAlt.copy(alpha = 0.36f), radius = side.half * 0.09f, center = spot)
            }
        }
        s += 5.1f
        k++
    }

    s = 3.4f
    while (s < shape.length - 2.2f) {
        val c = shape.at(s)
        for (sign in intArrayOf(-1, 1)) {
            val spot = Offset(
                c.cx + c.nx * sign * c.half * 0.34f + c.tx * 0.5f,
                c.cy + c.ny * sign * c.half * 0.34f + c.ty * 0.5f,
            )
            drawCircle(palette.dark.copy(alpha = 0.26f), radius = c.half * 0.10f, center = spot)
            val spot2 = Offset(spot.x + c.tx * 1.15f, spot.y + c.ty * 1.15f)
            drawCircle(palette.light.copy(alpha = 0.24f), radius = c.half * 0.085f, center = spot2)
        }
        s += 1.35f
    }
}

private fun DrawScope.drawRubyPattern(shape: BodyShape, palette: SnakePalette) {
    var s = 5.0f
    var k = 0
    while (s < shape.length - 1.5f) {
        val c = shape.at(s)
        val bandHalf = if (k % 2 == 0) 1.35f else 0.9f
        val ext = c.half + 1.2f
        val p1 = Offset(c.cx - c.tx * bandHalf + c.nx * ext, c.cy - c.ty * bandHalf + c.ny * ext)
        val p2 = Offset(c.cx + c.tx * bandHalf + c.nx * ext, c.cy + c.ty * bandHalf + c.ny * ext)
        val p3 = Offset(c.cx + c.tx * bandHalf - c.nx * ext, c.cy + c.ty * bandHalf - c.ny * ext)
        val p4 = Offset(c.cx - c.tx * bandHalf - c.nx * ext, c.cy - c.ty * bandHalf - c.ny * ext)
        val band = Path().apply {
            moveTo(p1.x, p1.y); lineTo(p2.x, p2.y); lineTo(p3.x, p3.y); lineTo(p4.x, p4.y); close()
        }
        drawPath(band, palette.pattern.copy(alpha = 0.76f))

        drawTransverseEdge(c, -bandHalf, c.nx, c.ny, ext, palette.patternAlt.copy(alpha = 0.55f))
        drawTransverseEdge(c, bandHalf, c.nx, c.ny, ext, palette.patternAlt.copy(alpha = 0.46f))
        s += 5.6f
        k++
    }

    s = 2.8f
    k = 0
    while (s < shape.length - 2f) {
        val c = shape.at(s)
        val r = c.half * 0.22f
        val diamond = Path().apply {
            moveTo(c.cx + c.tx * r * 1.6f, c.cy + c.ty * r * 1.6f)
            lineTo(c.cx + c.nx * r * 0.7f, c.cy + c.ny * r * 0.7f)
            lineTo(c.cx - c.tx * r * 1.6f, c.cy - c.ty * r * 1.6f)
            lineTo(c.cx - c.nx * r * 0.7f, c.cy - c.ny * r * 0.7f)
            close()
        }
        drawPath(diamond, palette.patternAlt.copy(alpha = 0.62f))
        val side = shape.at(s + 1.5f)
        for (sign in intArrayOf(-1, 1)) {
            val spot = Offset(
                side.cx + side.nx * sign * side.half * 0.62f,
                side.cy + side.ny * sign * side.half * 0.62f,
            )
            drawCircle(palette.light.copy(alpha = 0.42f), radius = side.half * 0.13f, center = spot)
        }
        s += 5.6f
        k++
    }
}

private fun DrawScope.drawTransverseEdge(
    c: BodySample,
    offsetAlong: Float,
    nx: Float,
    ny: Float,
    ext: Float,
    color: Color,
) {
    val baseX = c.cx + c.tx * offsetAlong
    val baseY = c.cy + c.ty * offsetAlong
    drawLine(
        color = color,
        start = Offset(baseX + nx * ext, baseY + ny * ext),
        end = Offset(baseX - nx * ext, baseY - ny * ext),
        strokeWidth = 0.22f,
        cap = StrokeCap.Round,
    )
}

private fun DrawScope.drawSnakeHead(
    engine: GameEngine,
    snake: Snake,
    palette: SnakePalette,
    head: ImageBitmap,
    scale: Float,
    ox: Float,
    oy: Float,
    eatPulse: Float,
    goldenPulse: Boolean,
) {
    val w = engine.worldWidth
    val h = engine.worldHeight
    val drawW = HeadSpriteConfig.WIDTH * scale
    val drawH = HeadSpriteConfig.HEIGHT * scale
    val margin = max(drawW, drawH) * 1.05f
    val rotation = Math.toDegrees(snake.heading.toDouble()).toFloat() + 90f
    val pulseScale = 1f + 0.045f * eatPulse
    val wobble = 1f + 0.010f * sin(engine.roundTime * 5.2f + (if (snake.isPlayer) 0f else 1.7f))

    for (kx in -1..1) {
        for (ky in -1..1) {
            val wx = snake.x + kx * w
            val wy = snake.y + ky * h
            val px = wx * scale + ox
            val py = wy * scale + oy
            if (px < -margin || px > size.width + margin || py < -margin || py > size.height + margin) continue
            val pivot = Offset(px, py)


            if (eatPulse > 0.01f) {
                val glowColor = if (goldenPulse) Color(0xFFFFD36B) else palette.glow
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(glowColor.copy(alpha = 0.42f * eatPulse), glowColor.copy(alpha = 0.12f * eatPulse), Color.Transparent),
                        center = pivot,
                        radius = drawW * 1.15f,
                    ),
                    radius = drawW * 1.15f,
                    center = pivot,
                )
            }


            rotate(degrees = rotation, pivot = pivot) {
                drawOval(
                    color = Color.Black.copy(alpha = 0.42f),
                    topLeft = Offset(px - drawW * 0.40f + 1.4f * scale, py - drawH * 0.32f + 2.2f * scale),
                    size = Size(drawW * 0.80f, drawH * 0.80f),
                )
            }


            rotate(degrees = rotation, pivot = pivot) {
                val sw = (drawW * pulseScale * wobble).roundToInt().coerceAtLeast(1)
                val sh = (drawH * pulseScale * wobble).roundToInt().coerceAtLeast(1)
                val left = (px - sw * HeadSpriteConfig.PIVOT_X).roundToInt()
                val top = (py - sh * HeadSpriteConfig.PIVOT_Y).roundToInt()
                drawImage(
                    image = head,
                    srcOffset = IntOffset.Zero,
                    srcSize = IntSize(head.width, head.height),
                    dstOffset = IntOffset(left, top),
                    dstSize = IntSize(sw, sh),
                    filterQuality = FilterQuality.High,
                )
            }
        }
    }
}

private fun DrawScope.drawEffects(
    engine: GameEngine,
    viewModel: RivalsViewModel,
    scale: Float,
    ox: Float,
    oy: Float,
    w: Float,
    h: Float,
    density: Float,
    textMeasurer: TextMeasurer,
) {
    val fx = viewModel.fx

    for (ring in fx.rings) {
        val t = (ring.age / ring.duration).coerceIn(0f, 1f)
        val eased = 1f - (1f - t) * (1f - t) * (1f - t)
        val radius = (ring.startRadius + (ring.endRadius - ring.startRadius) * eased) * scale
        val alpha = (1f - t) * 0.85f
        for (kx in -1..1) for (ky in -1..1) {
            val cx = (ring.x + kx * w) * scale + ox
            val cy = (ring.y + ky * h) * scale + oy
            if (cx < -radius || cx > size.width + radius || cy < -radius || cy > size.height + radius) continue
            drawCircle(
                color = ring.color.copy(alpha = alpha),
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = (ring.width * (1f - t * 0.5f)).coerceAtLeast(0.12f) * scale),
            )
        }
    }

    for (p in fx.particles) {
        val lifeFrac = (p.life / p.maxLife).coerceIn(0f, 1f)
        val alpha = lifeFrac.pow(0.7f)
        val radius = p.size * scale * (0.55f + 0.45f * lifeFrac)
        val c = Color(p.color.red, p.color.green, p.color.blue, alpha)
        for (kx in -1..1) for (ky in -1..1) {
            val cx = (p.x + kx * w) * scale + ox
            val cy = (p.y + ky * h) * scale + oy
            if (cx < -radius * 4 || cx > size.width + radius * 4 || cy < -radius * 4 || cy > size.height + radius * 4) continue
            if (p.glow) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(c.copy(alpha = alpha * 0.55f), Color.Transparent),
                        center = Offset(cx, cy),
                        radius = radius * 3.2f,
                    ),
                    radius = radius * 3.2f,
                    center = Offset(cx, cy),
                )
            }
            drawCircle(color = c, radius = radius, center = Offset(cx, cy))
        }
    }

    for (f in fx.floaters) {
        val frac = (f.life / f.maxLife).coerceIn(0f, 1f)
        val alpha = (frac.coerceAtMost(0.85f) / 0.85f).coerceIn(0f, 1f)
        val px = f.x * scale + ox
        val py = f.y * scale + oy
        if (px < -80 || px > size.width + 80 || py < -60 || py > size.height + 60) continue
        val fontPx = f.size * scale
        val style = TextStyle(
            fontFamily = DisplayFont,
            fontWeight = FontWeight.Normal,
            fontSize = (fontPx / density).sp,
            letterSpacing = 0.6.sp,
            color = f.color.copy(alpha = alpha),
            shadow = androidx.compose.ui.graphics.Shadow(
                color = Color.Black.copy(alpha = 0.65f * alpha),
                offset = Offset(0f, 2.6f * density),
                blurRadius = 7f * density,
            ),
        )
        val layout = textMeasurer.measure(f.text, style)
        drawText(
            textLayoutResult = layout,
            topLeft = Offset(px - layout.size.width / 2f, py - layout.size.height / 2f),
        )
    }
}
