package com.eljedai.rivalsnake.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.GameHudState
import com.eljedai.rivalsnake.MatchSummary
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.core.EnginePhase
import com.eljedai.rivalsnake.core.GameConfig
import com.eljedai.rivalsnake.core.RoundCause
import com.eljedai.rivalsnake.core.RoundOutcome
import com.eljedai.rivalsnake.core.RoundReport
import com.eljedai.rivalsnake.ui.components.GhostButton
import com.eljedai.rivalsnake.ui.components.GradientButton
import com.eljedai.rivalsnake.ui.components.RoundIconButton
import com.eljedai.rivalsnake.ui.components.TagChip
import com.eljedai.rivalsnake.ui.components.difficultyStyle
import com.eljedai.rivalsnake.ui.formatClock
import com.eljedai.rivalsnake.ui.formatDuration
import com.eljedai.rivalsnake.ui.render.drawRivalsGame
import com.eljedai.rivalsnake.ui.theme.CondensedFont
import com.eljedai.rivalsnake.ui.theme.DisplayFont
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.EmeraldDeep
import com.eljedai.rivalsnake.ui.theme.EmeraldLight
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.InkSoft
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Ruby
import com.eljedai.rivalsnake.ui.theme.Sage
import com.eljedai.rivalsnake.ui.theme.SageDim
import kotlinx.coroutines.isActive
import kotlin.math.atan2
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun GameScreen(viewModel: RivalsViewModel) {
    val hud = viewModel.hud


    LaunchedEffect(viewModel) {
        while (isActive) {
            withFrameNanos { now -> viewModel.onFrame(now) }
        }
    }

    BackHandler(enabled = true) {
        when {
            hud.paused -> viewModel.exitToHome()
            hud.matchSummary != null -> viewModel.exitToHome()
            hud.roundOverlay != null -> viewModel.exitToHome()
            else -> viewModel.pauseGame()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color(0xFF06130F), Color(0xFF020806), Color(0xFF010504))
                )
            ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            GameHud(viewModel, hud)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .padding(start = 10.dp, end = 10.dp, bottom = 10.dp),
            ) {
                Playfield(viewModel, hud, modifier = Modifier.fillMaxSize())
            }
        }


        if (hud.roundOverlay != null && hud.matchSummary == null) {
            RoundOverlay(
                viewModel = viewModel,
                report = hud.roundOverlay,
                onContinue = { viewModel.onContinueFromRound() },
            )
        }
        if (hud.matchSummary != null) {
            MatchSummaryOverlay(
                summary = hud.matchSummary,
                onRematch = { viewModel.onRematch() },
                onHome = { viewModel.exitToHome() },
            )
        }
        if (hud.paused) {
            PauseOverlay(viewModel, hud)
        }
    }
}


@Composable
private fun GameHud(viewModel: RivalsViewModel, hud: GameHudState) {
    val difficulty = viewModel.selectedDifficulty
    val style = difficultyStyle(difficulty)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp)
            .padding(top = 6.dp, bottom = 8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            RoundIconButton(
                icon = Icons.Rounded.Pause,
                contentDescription = "Pausar",
                onClick = { viewModel.pauseGame() },
                size = 42.dp,
                tint = Mist,
            )
            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .size(5.dp)
                            .clip(CircleShape)
                            .background(if (hud.speedTier > 0) Gold else Emerald)
                    )
                    Spacer(Modifier.width(7.dp))
                    Text(
                        text = "RONDA ${hud.roundNumber}",
                        style = RivalsText.label.copy(fontSize = 14.sp, color = Mist, letterSpacing = 1.8.sp),
                    )
                    Spacer(Modifier.width(10.dp))
                    Box(
                        Modifier
                            .width(1.dp)
                            .height(12.dp)
                            .background(Color(0x40FFFFFF))
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = formatClock(hud.roundSeconds),
                        style = RivalsText.label.copy(
                            fontFamily = CondensedFont,
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 15.sp,
                            color = if (hud.speedTier > 0) Gold else Sage,
                            letterSpacing = 1.4.sp,
                        ),
                    )
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "MEJOR DE 3 · 60 S",
                    style = RivalsText.label.copy(fontSize = 10.sp, color = SageDim, letterSpacing = 1.5.sp),
                )
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = difficulty.title.uppercase(),
                    style = RivalsText.label.copy(fontSize = 13.sp, color = style.color, letterSpacing = 1.3.sp),
                )
                Spacer(Modifier.height(1.dp))
                Text(
                    text = "RIVAL BOT",
                    style = RivalsText.label.copy(fontSize = 9.5.sp, color = SageDim, letterSpacing = 1.4.sp),
                )
            }
        }
        Spacer(Modifier.height(7.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            FighterCard(
                name = "ESMERALDA",
                role = "TÚ",
                score = hud.playerScore,
                cm = hud.playerCm,
                wins = hud.playerWins,
                accent = Emerald,
                accentLight = EmeraldLight,
                avatarLetter = "E",
                isPlayer = true,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF0E211B))
                    .border(1.dp, Color(0x40FFFFFF), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    "VS",
                    style = TextStyleVs,
                )
            }
            FighterCard(
                name = "RUBÍ",
                role = "BOT",
                score = hud.botScore,
                cm = hud.botCm,
                wins = hud.botWins,
                accent = Ruby,
                accentLight = Color(0xFFFF9B9B),
                avatarLetter = "R",
                isPlayer = false,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

private val TextStyleVs = androidx.compose.ui.text.TextStyle(
    fontFamily = DisplayFont,
    fontSize = 15.sp,
    letterSpacing = 1.2.sp,
    color = Gold,
)

@Composable
private fun FighterCard(
    name: String,
    role: String,
    score: Int,
    cm: Int,
    wins: Int,
    accent: Color,
    accentLight: Color,
    avatarLetter: String,
    isPlayer: Boolean,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(
                Brush.linearGradient(
                    if (isPlayer) listOf(accent.copy(alpha = 0.24f), Color(0xCC081914))
                    else listOf(Color(0xCC081914), accent.copy(alpha = 0.24f))
                )
            )
            .border(1.dp, accent.copy(alpha = 0.35f), shape)
            .padding(horizontal = 9.dp, vertical = 8.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(Brush.linearGradient(listOf(accentLight, accent, accent.copy(alpha = 0.7f))))
                    .border(1.dp, Color.White.copy(alpha = 0.35f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = avatarLetter,
                    style = androidx.compose.ui.text.TextStyle(
                        fontFamily = DisplayFont,
                        fontSize = 19.sp,
                        color = Ink,
                    ),
                )
            }
            Spacer(Modifier.width(5.dp))
            Text(
                text = name,
                style = RivalsText.label.copy(fontSize = 11.5.sp, color = accentLight, letterSpacing = 0.9.sp),
                maxLines = 1,
                softWrap = false,
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text = role,
                style = RivalsText.label.copy(fontSize = 8.5.sp, color = Ink, letterSpacing = 0.5.sp),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(accent.copy(alpha = 0.92f))
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$score",
                style = RivalsText.display.copy(fontSize = 25.sp, lineHeight = 25.sp, color = Mist),
            )
            Spacer(Modifier.width(3.dp))
            Text(
                text = "PTS",
                style = RivalsText.label.copy(fontSize = 9.sp, color = SageDim, letterSpacing = 0.8.sp),
                modifier = Modifier.padding(bottom = 3.dp),
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "$cm cm",
                style = RivalsText.label.copy(fontSize = 12.5.sp, color = Mist, letterSpacing = 0.4.sp),
                maxLines = 1,
                softWrap = false,
                modifier = Modifier.padding(bottom = 2.dp),
            )
            Spacer(Modifier.width(5.dp))
            Row(
                horizontalArrangement = Arrangement.spacedBy(3.dp),
                modifier = Modifier.padding(bottom = 3.dp),
            ) {
                repeat(2) { i ->
                    val won = i < wins
                    Box(
                        Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(if (won) accent else Color(0x33FFFFFF))
                            .border(1.dp, if (won) accentLight.copy(alpha = 0.8f) else Color(0x44FFFFFF), CircleShape)
                    )
                }
            }
        }
    }
}


@Composable
private fun Playfield(
    viewModel: RivalsViewModel,
    hud: GameHudState,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val textMeasurer = rememberTextMeasurer()
    val shape = RoundedCornerShape(24.dp)
    val borderBrush = Brush.linearGradient(
        listOf(
            Emerald.copy(alpha = 0.45f),
            Color(0x26FFFFFF),
            Ruby.copy(alpha = 0.42f),
        )
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(InkSoft)
            .border(1.25.dp, borderBrush, shape)
            .onSizeChanged { size ->
                viewModel.density = density.density
                viewModel.onArenaMeasured(size.width, size.height)
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {

            @Suppress("UNUSED_VARIABLE")
            val frame = viewModel.frameTick
            drawRivalsGame(viewModel, textMeasurer)
        }


        PlayfieldInput(viewModel, Modifier.fillMaxSize())


        if (hud.speedTier > 0 && hud.roundOverlay == null && hud.matchSummary == null && !hud.paused) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                TagChip("FRENESÍ ×${"%.2f".format((1f + hud.speedTier * 0.055f).coerceAtMost(GameConfig.MAX_SPEED_MULTIPLIER))}", Gold, filled = false)
                if (hud.goldenActive) {
                    TagChip("PRESA DORADA", Color(0xFFFFE08A), filled = false)
                }
            }
        }

        val countdownText: String? = when {
            hud.phase == EnginePhase.COUNTDOWN && hud.countdownValue > 0 -> hud.countdownValue.toString()
            hud.showGo -> "¡A CAZAR!"
            else -> null
        }
        AnimatedContent(
            targetState = countdownText,
            transitionSpec = {
                (scaleIn(initialScale = 0.55f, animationSpec = tween(170)) + fadeIn(tween(110))) togetherWith
                    (scaleOut(targetScale = 1.20f, animationSpec = tween(180)) + fadeOut(tween(180)))
            },
            contentAlignment = Alignment.Center,
            modifier = Modifier.align(Alignment.Center),
            label = "countdown",
        ) { text ->
            if (text != null) {
                val go = text == "¡A CAZAR!"
                Text(
                    text = text,
                    style = RivalsText.display.copy(
                        fontSize = if (go) 66.sp else 150.sp,
                        lineHeight = if (go) 68.sp else 150.sp,
                        letterSpacing = if (go) 2.5.sp else 0.sp,
                        color = if (go) EmeraldLight else Mist,
                        shadow = Shadow(
                            color = if (go) Emerald.copy(alpha = 0.8f) else Color.Black.copy(alpha = 0.75f),
                            offset = Offset(0f, 6f),
                            blurRadius = 30f,
                        ),
                    ),
                    textAlign = TextAlign.Center,
                )
            }
        }

        if (hud.phase == EnginePhase.COUNTDOWN && hud.roundNumber == 1 && hud.roundOverlay == null && !hud.paused) {
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "TOCA Y ARRASTRA PARA GIRAR",
                    style = RivalsText.label.copy(fontSize = 12.5.sp, color = Mist.copy(alpha = 0.82f), letterSpacing = 1.8.sp),
                )
                Spacer(Modifier.height(3.dp))
                Text(
                    text = "Tu cuerpo es mortal para Rubí · El suyo lo es para ti",
                    style = RivalsText.body.copy(fontSize = 12.5.sp, color = Sage.copy(alpha = 0.9f)),
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun PlayfieldInput(viewModel: RivalsViewModel, modifier: Modifier = Modifier) {
    val density = LocalDensity.current
    val maxRadius = with(density) { 58.dp.toPx() }
    val deadZone = with(density) { 9.dp.toPx() }
    val knobRadius = with(density) { 23.dp.toPx() }
    val ringRadius = with(density) { 50.dp.toPx() }
    var active by remember { mutableStateOf(false) }
    var base by remember { mutableStateOf(Offset.Zero) }
    var knob by remember { mutableStateOf(Offset.Zero) }

    Box(
        modifier = modifier.pointerInput(viewModel) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false)
                base = down.position
                knob = down.position
                active = true
                down.consume()
                try {
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        val delta = change.position - base
                        val len = delta.getDistance()
                        val clamped = if (len > maxRadius && len > 0f) delta * (maxRadius / len) else delta
                        knob = base + clamped
                        if (len > deadZone && len > 0.001f) {
                            viewModel.setPlayerAim(delta.x / len, delta.y / len)
                        } else {
                            viewModel.setPlayerAim(0f, 0f)
                        }
                        change.consume()
                    }
                } finally {
                    active = false
                    viewModel.releasePlayerAim()
                }
            }
        },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            if (!active) return@Canvas
            val b = base
            val k = knob

            drawCircle(
                brush = Brush.radialGradient(
                    listOf(Emerald.copy(alpha = 0.20f), Emerald.copy(alpha = 0.05f), Color.Transparent),
                    center = b,
                    radius = ringRadius * 1.55f,
                ),
                radius = ringRadius * 1.55f,
                center = b,
            )
            drawCircle(color = Color(0x99061511), radius = ringRadius, center = b)
            drawCircle(
                color = Color.White.copy(alpha = 0.42f),
                radius = ringRadius,
                center = b,
                style = Stroke(width = 1.6.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.14f),
                radius = ringRadius * 0.55f,
                center = b,
                style = Stroke(width = 1.dp.toPx()),
            )

            drawCircle(color = EmeraldLight.copy(alpha = 0.7f), radius = 2.dp.toPx(), center = Offset(b.x, b.y - ringRadius))

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFC9FFE8), EmeraldLight, Emerald, EmeraldDeep),
                    center = Offset(k.x - knobRadius * 0.35f, k.y - knobRadius * 0.40f),
                    radius = knobRadius * 1.9f,
                ),
                radius = knobRadius,
                center = k,
            )
            drawCircle(
                color = Color(0xFF04120E).copy(alpha = 0.65f),
                radius = knobRadius,
                center = k,
                style = Stroke(width = 2.dp.toPx()),
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.55f),
                radius = knobRadius * 0.22f,
                center = Offset(k.x - knobRadius * 0.28f, k.y - knobRadius * 0.30f),
            )
        }
    }
}


@Composable
private fun ModalScrim(content: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9020907))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {},
            ),
        contentAlignment = Alignment.Center,
    ) {
        content()
    }
}

@Composable
private fun PauseOverlay(viewModel: RivalsViewModel, hud: GameHudState) {
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(160)) + scaleIn(initialScale = 0.94f, animationSpec = tween(180)),
    ) {
        ModalScrim {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xF20A1B16))
                        .border(1.dp, Color(0x38FFFFFF), RoundedCornerShape(28.dp))
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TagChip("PAUSA", Gold)
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = "RESPIRA.",
                        style = RivalsText.display.copy(fontSize = 52.sp, lineHeight = 54.sp, letterSpacing = 2.sp, color = Mist),
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "Ronda ${hud.roundNumber} · Esmeralda ${hud.playerWins} — ${hud.botWins} Rubí",
                        style = RivalsText.body.copy(fontSize = 14.sp, color = Sage),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(20.dp))
                    GradientButton(
                        text = "CONTINUAR",
                        onClick = { viewModel.resumeGame() },
                        icon = Icons.Rounded.PlayArrow,
                        modifier = Modifier.fillMaxWidth(),
                        height = 56.dp,
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostButton(
                        text = "REINICIAR PARTIDA",
                        onClick = { viewModel.restartCurrentMatch() },
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Spacer(Modifier.height(8.dp))
                    GhostButton(
                        text = "SALIR AL INICIO",
                        onClick = { viewModel.exitToHome() },
                        icon = Icons.Rounded.Home,
                        modifier = Modifier.fillMaxWidth(),
                        contentColor = Sage,
                        borderColor = Color(0x24FFFFFF),
                        background = Color(0x3303100C),
                    )
                }
            }
        }
    }
}

@Composable
private fun RoundOverlay(
    viewModel: RivalsViewModel,
    report: RoundReport,
    onContinue: () -> Unit,
) {
    val won = report.outcome == RoundOutcome.PLAYER_WIN
    val draw = report.outcome == RoundOutcome.DRAW
    val accent = when {
        draw -> Gold
        won -> Emerald
        else -> Ruby
    }
    val title = when {
        draw -> "EMPATE"
        won -> "¡RONDA PARA TI!"
        else -> "RONDA PARA RUBÍ"
    }
    val subtitle = when (report.cause) {
        RoundCause.BOT_HIT_PLAYER -> "Rubí ha chocado contra tu cuerpo. ¡Cerco perfecto!"
        RoundCause.PLAYER_HIT_BOT -> "Tu cabeza ha tocado el cuerpo de Rubí. Cuidado con su cola."
        RoundCause.HEAD_ON -> "Las cabezas han chocado a la vez. La ronda se repite sin puntos."
        RoundCause.MUTUAL -> "Ambas serpientes han chocado en el mismo instante. Ronda repetida."
        RoundCause.TIME_PLAYER_LONGER -> "Se agotó el tiempo y tu serpiente era la más larga. ¡Buen crecimiento!"
        RoundCause.TIME_BOT_LONGER -> "Se agotó el tiempo y Rubí era más larga. Compite mejor por las presas."
        RoundCause.TIME_DRAW -> "Se agotó el tiempo con ambas serpientes igual de largas. Ronda repetida."
    }
    val buttonText = when {
        report.matchOver -> "VER RESULTADO"
        draw -> "REPETIR RONDA"
        else -> "SIGUIENTE RONDA"
    }
    val buttonIcon: ImageVector = if (draw) Icons.Rounded.Refresh else Icons.Rounded.PlayArrow

    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f, animationSpec = tween(260)),
    ) {
        ModalScrim {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xF20A1B16))
                        .border(1.dp, accent.copy(alpha = 0.4f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 18.dp, vertical = 22.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    TagChip(
                        text = if (draw) "RONDA ${report.roundNumber} · REPETIR" else "RONDA ${report.roundNumber}",
                        color = accent,
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = title,
                        style = RivalsText.display.copy(
                            fontSize = if (title.length > 16) 44.sp else 52.sp,
                            lineHeight = 52.sp,
                            letterSpacing = 1.5.sp,
                            color = accent,
                            shadow = Shadow(accent.copy(alpha = 0.35f), Offset(0f, 0f), 22f),
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = subtitle,
                        style = RivalsText.body.copy(fontSize = 14.5.sp, lineHeight = 20.sp, color = Sage),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(18.dp))
                    ScoreDuelStrip(playerWins = report.playerWins, botWins = report.botWins)
                    Spacer(Modifier.height(18.dp))
                    GradientButton(
                        text = buttonText,
                        onClick = onContinue,
                        icon = buttonIcon,
                        modifier = Modifier.fillMaxWidth(),
                        height = 58.dp,
                        colors = when {
                            draw -> listOf(Color(0xFFFFE39A), Gold, Color(0xFFE8A431))
                            won -> listOf(EmeraldLight, Emerald, Color(0xFF0BC58A))
                            else -> listOf(Color(0xFFFFC2B8), Color(0xFFFF7A84), Color(0xFFE1384D))
                        },
                        contentColor = Ink,
                    )
                    if (report.matchOver && won) {
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "¡Has conseguido la partida! Pulsa para ver tu resultado.",
                            style = RivalsText.body.copy(fontSize = 13.sp, color = Sage),
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScoreDuelStrip(playerWins: Int, botWins: Int) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(Color(0x6606130F))
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(18.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.Start) {
            Text(
                "ESMERALDA",
                style = RivalsText.label.copy(fontSize = 11.5.sp, color = EmeraldLight, letterSpacing = 1.2.sp),
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(2) { i ->
                    Box(
                        Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (i < playerWins) Emerald else Color(0x33FFFFFF))
                            .border(1.dp, if (i < playerWins) EmeraldLight else Color(0x44FFFFFF), CircleShape)
                    )
                }
            }
        }
        Text(
            text = "$playerWins  ·  $botWins",
            style = RivalsText.display.copy(fontSize = 38.sp, lineHeight = 38.sp, color = Mist, letterSpacing = 1.5.sp),
        )
        Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.End) {
            Text(
                "RUBÍ",
                style = RivalsText.label.copy(fontSize = 11.5.sp, color = Color(0xFFFF9B9B), letterSpacing = 1.2.sp),
            )
            Spacer(Modifier.height(2.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                repeat(2) { i ->
                    Box(
                        Modifier
                            .size(13.dp)
                            .clip(CircleShape)
                            .background(if (i < botWins) Ruby else Color(0x33FFFFFF))
                            .border(1.dp, if (i < botWins) Color(0xFFFF9B9B) else Color(0x44FFFFFF), CircleShape)
                    )
                }
            }
        }
    }
}

@Composable
private fun MatchSummaryOverlay(
    summary: MatchSummary,
    onRematch: () -> Unit,
    onHome: () -> Unit,
) {
    val won = summary.won
    val accent = if (won) Gold else Ruby
    val style = difficultyStyle(summary.difficulty)
    AnimatedVisibility(
        visible = true,
        enter = fadeIn(tween(220)) + scaleIn(initialScale = 0.9f, animationSpec = tween(260)),
    ) {
        ModalScrim {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 18.dp)
                    .verticalScroll(rememberScrollState()),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(28.dp))
                        .background(Color(0xF20A1B16))
                        .border(1.dp, accent.copy(alpha = 0.42f), RoundedCornerShape(28.dp))
                        .padding(horizontal = 16.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = if (won) Icons.Rounded.EmojiEvents else Icons.Rounded.Star,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (won) "VICTORIA" else "DERROTA",
                            style = RivalsText.label.copy(fontSize = 13.sp, color = accent, letterSpacing = 2.2.sp),
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (won) "¡HAS GANADO!" else "OTRA VEZ SERÁ",
                        style = RivalsText.display.copy(
                            fontSize = if (won) 58.sp else 50.sp,
                            lineHeight = 56.sp,
                            letterSpacing = 2.sp,
                            color = if (won) Gold else Mist,
                            shadow = Shadow(accent.copy(alpha = 0.45f), Offset(0f, 0f), 26f),
                            textAlign = TextAlign.Center,
                        ),
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = if (won) "Has encerrado a Rubí. La selva es tuya."
                        else "Rubí ha sabido cerrarte el paso. Ajusta tu estrategia y vuelve a intentarlo.",
                        style = RivalsText.body.copy(fontSize = 14.5.sp, lineHeight = 20.sp, color = Sage),
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(16.dp))
                    ScoreDuelStrip(playerWins = summary.playerWins, botWins = summary.botWins)
                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryStat("PUNTUACIÓN", "${summary.score}", Gold, Modifier.weight(1f))
                        SummaryStat("TAMAÑO MÁXIMO", "${summary.longestSnake.roundToInt()} cm", Emerald, Modifier.weight(1f))
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        SummaryStat("TIEMPO DE JUEGO", formatDuration(summary.durationSeconds), Mist, Modifier.weight(1f))
                        SummaryStat("PRESAS", "${summary.foods}", Mist, Modifier.weight(1f))
                    }

                    if (summary.outcome != null) {
                        val banners = buildList {
                            if (summary.outcome.newBestTime) add("NUEVO RÉCORD DE TIEMPO" to Gold)
                            if (summary.outcome.newLongest) add("SERPIENTE MÁS LARGA" to Emerald)
                            if (summary.outcome.newBestScore) add("MEJOR PUNTUACIÓN" to Gold)
                            if (summary.outcome.newBestStreak) add("MEJOR RACHA" to EmeraldLight)
                        }
                        if (banners.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0x33FFC857))
                                    .border(1.dp, Gold.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Icon(
                                    Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = Gold,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(8.dp))
                                Column {
                                    banners.forEach { (label, color) ->
                                        Text(
                                            text = "✦ $label",
                                            style = RivalsText.label.copy(fontSize = 12.sp, color = color, letterSpacing = 1.0.sp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(16.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TagChip(
                            text = summary.difficulty.title.uppercase(),
                            color = style.color,
                            modifier = Modifier.align(Alignment.CenterVertically),
                        )
                        Spacer(Modifier.weight(1f))
                        Text(
                            text = "Presas doradas: ${summary.goldenFoods}",
                            style = RivalsText.body.copy(fontSize = 12.5.sp, color = Sage),
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    GradientButton(
                        text = "REVANCHA",
                        onClick = onRematch,
                        icon = Icons.Rounded.Refresh,
                        modifier = Modifier.fillMaxWidth(),
                        height = 58.dp,
                        colors = style.gradient,
                    )
                    Spacer(Modifier.height(10.dp))
                    GhostButton(
                        text = "VOLVER AL INICIO",
                        onClick = onHome,
                        icon = Icons.Rounded.Home,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                Spacer(Modifier.height(16.dp))
            }
        }
    }
}

@Composable
private fun SummaryStat(label: String, value: String, accent: Color, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(15.dp))
            .background(Color(0x66071410))
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(15.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Text(
            text = label,
            style = RivalsText.label.copy(fontSize = 10.5.sp, color = SageDim, letterSpacing = 1.1.sp),
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = value,
            style = RivalsText.cardTitle.copy(fontSize = 21.sp, lineHeight = 23.sp, color = accent),
            maxLines = 1,
        )
    }
}
