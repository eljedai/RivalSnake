package com.eljedai.rivalsnake.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Restaurant
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.ui.components.GhostButton
import com.eljedai.rivalsnake.ui.components.GradientButton
import com.eljedai.rivalsnake.ui.components.ScreenHeader
import com.eljedai.rivalsnake.ui.components.SectionLabel
import com.eljedai.rivalsnake.ui.components.TagChip
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.EmeraldDeep
import com.eljedai.rivalsnake.ui.theme.EmeraldLight
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Ruby
import com.eljedai.rivalsnake.ui.theme.Sage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin


@Composable
fun SubScreenBackdrop(
    image: ImageBitmap,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        Image(
            bitmap = image,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
            alpha = 0.55f,
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Ink.copy(alpha = 0.88f),
                        0.4f to Ink.copy(alpha = 0.78f),
                        1f to Ink.copy(alpha = 0.98f),
                    )
                )
        )
        content()
    }
}

@Composable
fun HowToScreen(viewModel: RivalsViewModel) {
    SubScreenBackdrop(viewModel.images.arenaBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            ScreenHeader(
                title = "CÓMO JUGAR",
                onBack = { viewModel.goBack() },
            )
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Text(
                    text = "NO GANES POR TAMAÑO.\nGANA POR ASTUCIA.",
                    style = RivalsText.display.copy(fontSize = 34.sp, lineHeight = 34.sp, letterSpacing = 1.5.sp, color = Mist),
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Eres Esmeralda. Tu rival es Rubí. Las dos crecéis, pero solo una puede salir ilesa del duelo.",
                    style = RivalsText.body.copy(color = Sage, fontSize = 15.sp, lineHeight = 21.sp),
                )
                Spacer(Modifier.height(16.dp))


                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(196.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(Color(0xE6081814))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(24.dp)),
                ) {
                    DuelDiagram(modifier = Modifier.fillMaxSize())
                    Row(
                        modifier = Modifier
                            .align(Alignment.BottomStart)
                            .padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        TagChip("TU CUERPO = RED", Emerald, filled = true)
                        TagChip("SU CUERPO = PELIGRO", Ruby)
                    }
                }

                Spacer(Modifier.height(18.dp))
                SectionLabel("REGLAS DE ORO")
                Spacer(Modifier.height(10.dp))

                RuleCard(
                    number = "01",
                    icon = Icons.Rounded.Restaurant,
                    accent = Gold,
                    title = "Come y crece",
                    text = "Engulle las presas luminosas para alargar tu cuerpo. Hay más o menos comida según la dificultad: 4 en Novato, 3 en Cazador y solo 1 en Leyenda. La presa dorada da más puntos y crecimiento; en Leyenda sustituye temporalmente a la única presa.",
                )
                RuleCard(
                    number = "02",
                    icon = Icons.Rounded.Shield,
                    accent = Emerald,
                    title = "Tu cola es tu red",
                    text = "Tu propio cuerpo no te hace daño: puedes atravesarlo y cruzar tu cola. Para Rubí es mortal. Si su cabeza toca cualquier parte de tu cuerpo, ganas la ronda.",
                )
                RuleCard(
                    number = "03",
                    icon = Icons.Rounded.Bolt,
                    accent = Ruby,
                    title = "La cola de Rubí es letal",
                    text = "Si tu cabeza toca su cuerpo (incluida la cola), pierdes la ronda. Observa cómo se enrosca y no le sigas el ritmo de frente.",
                )
                RuleCard(
                    number = "04",
                    icon = Icons.Rounded.Star,
                    accent = EmeraldLight,
                    title = "Cierra el cerco",
                    text = "Dibuja bucles con tu cuerpo alrededor de Rubí. Cuanto más larga seas, más fácil será acorralarla y obligarla a chocar contra ti.",
                )
                RuleCard(
                    number = "05",
                    icon = Icons.Rounded.Timer,
                    accent = Gold,
                    title = "Sin paredes",
                    text = "El campo es un toro: si cruzas un borde apareces por el lado contrario. Úsalo para escapar, rodearte de ventaja o sorprender a tu rival.",
                )

                Spacer(Modifier.height(4.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0x990E201A))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(20.dp))
                        .padding(16.dp),
                    verticalAlignment = Alignment.Top,
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        contentDescription = null,
                        tint = Gold,
                        modifier = Modifier.size(22.dp),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            "Al mejor de 3 rondas",
                            style = RivalsText.cardTitle.copy(fontSize = 19.sp, color = Mist),
                        )
                        Spacer(Modifier.height(3.dp))
                        Text(
                            "Gana la primera serpiente que sume 2 rondas. Si las cabezas chocan entre sí (o ambas chocan a la vez), es empate: la ronda se repite y no suma. Si nadie choca en 60 segundos, gana la serpiente más larga.",
                            style = RivalsText.body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = Sage),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                GradientButton(
                    text = "JUGAR AHORA",
                    onClick = { viewModel.onPlayRequested() },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    height = 60.dp,
                    textSize = 23,
                )
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    text = "VOLVER AL INICIO",
                    onClick = { viewModel.goBack() },
                    modifier = Modifier.fillMaxWidth(),
                )
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

@Composable
private fun RuleCard(
    number: String,
    icon: ImageVector,
    accent: Color,
    title: String,
    text: String,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 10.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(Color(0xA60B1C17))
            .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(20.dp))
            .padding(14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(accent.copy(alpha = 0.15f))
                .border(1.dp, accent.copy(alpha = 0.35f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = number,
                    style = RivalsText.label.copy(color = accent, fontSize = 12.sp, letterSpacing = 1.4.sp),
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = title,
                    style = RivalsText.cardTitle.copy(fontSize = 19.sp, color = Mist),
                )
            }
            Spacer(Modifier.height(3.dp))
            Text(
                text = text,
                style = RivalsText.body.copy(fontSize = 14.sp, lineHeight = 20.sp, color = Sage),
            )
        }
    }
}


@Composable
private fun DuelDiagram(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        val gridColor = Color(0x10FFFFFF)
        var gx = 0f
        while (gx < w) {
            drawLine(gridColor, Offset(gx, 0f), Offset(gx, h), strokeWidth = 1f)
            gx += 26.dp.toPx()
        }
        var gy = 0f
        while (gy < h) {
            drawLine(gridColor, Offset(0f, gy), Offset(w, gy), strokeWidth = 1f)
            gy += 26.dp.toPx()
        }

        val cx = w * 0.55f
        val cy = h * 0.46f
        val unit = minOf(w, h) / 196f


        val ruby = Path().apply {
            moveTo(cx + 30f * unit, cy - 6f * unit)
            cubicTo(cx + 46f * unit, cy + 10f * unit, cx + 30f * unit, cy + 42f * unit, cx + 2f * unit, cy + 42f * unit)
            cubicTo(cx - 20f * unit, cy + 42f * unit, cx - 28f * unit, cy + 22f * unit, cx - 8f * unit, cy + 14f * unit)
            cubicTo(cx + 8f * unit, cy + 8f * unit, cx + 16f * unit, cy + 20f * unit, cx + 4f * unit, cy + 26f * unit)
        }
        drawPath(
            ruby,
            color = Color(0x55FF5466),
            style = Stroke(width = 19f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            ruby,
            color = Color(0xFFFFC66B),
            style = Stroke(width = 2.4f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            ruby,
            color = Color(0xFFC1242D),
            style = Stroke(width = 12.5f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        val rh = Offset(cx + 32f * unit, cy - 6f * unit)
        rotate(degrees = -7f, pivot = rh) {
            drawOval(
                brush = Brush.linearGradient(listOf(Color(0xFFFF8E76), Color(0xFFC1242D), Color(0xFF6B0B18))),
                topLeft = Offset(rh.x - 9f * unit, rh.y - 15f * unit),
                size = Size(24f * unit, 27f * unit),
            )
            drawCircle(Color(0xFFFFC857), radius = 2.6f * unit, center = Offset(rh.x + 6f * unit, rh.y - 5f * unit))
            drawCircle(Ink, radius = 1.1f * unit, center = Offset(rh.x + 7f * unit, rh.y - 5f * unit))
            drawLine(
                color = Color(0xFF1A0B0D),
                start = Offset(rh.x + 11f * unit, rh.y - 12f * unit),
                end = Offset(rh.x + 22f * unit, rh.y - 19f * unit),
                strokeWidth = 1.7f * unit,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF1A0B0D),
                start = Offset(rh.x + 11f * unit, rh.y - 12f * unit),
                end = Offset(rh.x + 22f * unit, rh.y - 8f * unit),
                strokeWidth = 1.7f * unit,
                cap = StrokeCap.Round,
            )
        }


        val emerald = Path().apply {
            moveTo(w * 0.10f, h * 0.70f)
            cubicTo(w * 0.03f, h * 0.40f, w * 0.24f, h * 0.08f, w * 0.56f, h * 0.12f)
            cubicTo(w * 0.84f, h * 0.16f, w * 0.94f, h * 0.50f, w * 0.82f, h * 0.78f)
            cubicTo(w * 0.74f, h * 0.94f, w * 0.50f, h * 0.93f, w * 0.39f, h * 0.82f)
            cubicTo(w * 0.33f, h * 0.76f, w * 0.37f, h * 0.67f, w * 0.45f, h * 0.65f)
        }
        drawPath(
            emerald,
            color = Color(0x552CFFB5),
            style = Stroke(width = 20f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )
        drawPath(
            emerald,
            color = Color(0xFF14A36A),
            style = Stroke(width = 13f * unit, cap = StrokeCap.Round, join = StrokeJoin.Round),
        )

        drawCircle(Color(0xFFD3FFB5), radius = 2.1f * unit, center = Offset(w * 0.22f, h * 0.26f))
        drawCircle(Color(0xFFD3FFB5), radius = 1.6f * unit, center = Offset(w * 0.66f, h * 0.15f))
        drawCircle(Color(0xFFFFE584), radius = 1.8f * unit, center = Offset(w * 0.86f, h * 0.47f))
        drawCircle(Color(0xFFD3FFB5), radius = 2.0f * unit, center = Offset(w * 0.56f, h * 0.89f))


        val eh = Offset(w * 0.10f, h * 0.72f)
        rotate(degrees = 114f, pivot = eh) {
            drawOval(
                brush = Brush.linearGradient(listOf(Color(0xFF9CFFB9), Color(0xFF14A36A), Color(0xFF075238))),
                topLeft = Offset(eh.x - 14f * unit, eh.y - 10f * unit),
                size = Size(29f * unit, 21f * unit),
            )
            drawCircle(Color(0xFFFFC857), radius = 2.6f * unit, center = Offset(eh.x + 5f * unit, eh.y - 5f * unit))
            drawCircle(Ink, radius = 1.1f * unit, center = Offset(eh.x + 6f * unit, eh.y - 5f * unit))
            drawLine(
                color = Color(0xFF0A1410),
                start = Offset(eh.x + 13f * unit, eh.y - 2f * unit),
                end = Offset(eh.x + 25f * unit, eh.y - 8f * unit),
                strokeWidth = 1.7f * unit,
                cap = StrokeCap.Round,
            )
            drawLine(
                color = Color(0xFF0A1410),
                start = Offset(eh.x + 13f * unit, eh.y - 2f * unit),
                end = Offset(eh.x + 25f * unit, eh.y + 4f * unit),
                strokeWidth = 1.7f * unit,
                cap = StrokeCap.Round,
            )
        }


        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE6A0), Color(0xFFFFB12E), Color.Transparent), center = Offset(w * 0.71f, h * 0.37f), radius = 9f * unit),
            radius = 9f * unit,
            center = Offset(w * 0.71f, h * 0.37f),
        )
        drawCircle(
            brush = Brush.radialGradient(listOf(Color(0xFFFFE6A0), Color(0xFFFFB12E), Color.Transparent), center = Offset(w * 0.28f, h * 0.44f), radius = 8f * unit),
            radius = 8f * unit,
            center = Offset(w * 0.28f, h * 0.44f),
        )


        val ax = w * 0.78f
        val ay = h * 0.38f
        drawLine(
            color = Gold.copy(alpha = 0.8f),
            start = Offset(ax, ay),
            end = Offset(ax + 18f * unit, ay + 16f * unit),
            strokeWidth = 2f * unit,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Gold.copy(alpha = 0.8f),
            start = Offset(ax + 18f * unit, ay + 16f * unit),
            end = Offset(ax + 9f * unit, ay + 13f * unit),
            strokeWidth = 2f * unit,
            cap = StrokeCap.Round,
        )
        drawLine(
            color = Gold.copy(alpha = 0.8f),
            start = Offset(ax + 18f * unit, ay + 16f * unit),
            end = Offset(ax + 12f * unit, ay + 24f * unit),
            strokeWidth = 2f * unit,
            cap = StrokeCap.Round,
        )
    }
}
