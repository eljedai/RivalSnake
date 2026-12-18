package com.eljedai.rivalsnake.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.core.Difficulty
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.EmeraldDeep
import com.eljedai.rivalsnake.ui.theme.EmeraldLight
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.Line
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Ruby
import com.eljedai.rivalsnake.ui.theme.Sage
import com.eljedai.rivalsnake.ui.theme.SageDim
import com.eljedai.rivalsnake.ui.theme.Surface
import com.eljedai.rivalsnake.ui.theme.SurfaceHigh

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    corner: Dp = 22.dp,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable () -> Unit,
) {
    val shape = RoundedCornerShape(corner)
    val clickableModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else Modifier
    Box(
        modifier = modifier
            .clip(shape)
            .background(Color(0xB30A1B16))
            .border(1.dp, Color(0x30FFFFFF), shape)
            .then(clickableModifier)
            .padding(contentPadding)
    ) {
        content()
    }
}

@Composable
fun GradientButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 58.dp,
    textSize: Int = 21,
    enabled: Boolean = true,
    colors: List<Color> = listOf(EmeraldLight, Emerald, Color(0xFF0BC58A)),
    contentColor: Color = Ink,
    corner: Dp = 20.dp,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.972f else 1f, tween(90), label = "press")
    val shape = RoundedCornerShape(corner)
    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .shadow(
                elevation = if (enabled) 14.dp else 0.dp,
                shape = shape,
                clip = false,
                ambientColor = colors.last(),
                spotColor = colors.last(),
            )
            .clip(shape)
            .background(
                brush = if (enabled) Brush.linearGradient(
                    colors = colors,
                    start = androidx.compose.ui.geometry.Offset.Zero,
                    end = androidx.compose.ui.geometry.Offset(1600f, 300f),
                ) else Brush.linearGradient(listOf(Color(0xFF2B4038), Color(0xFF22332D))),
            )
            .border(1.dp, Color.White.copy(alpha = 0.30f), shape)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .height(height),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.padding(horizontal = 22.dp),
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = if (enabled) contentColor else SageDim,
                    modifier = Modifier.size((textSize + 7).dp),
                )
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text = text,
                style = RivalsText.button.copy(
                    fontSize = textSize.sp,
                    color = if (enabled) contentColor else SageDim,
                ),
                textAlign = TextAlign.Center,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun GhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    height: Dp = 54.dp,
    contentColor: Color = Mist,
    borderColor: Color = Color(0x38FFFFFF),
    corner: Dp = 18.dp,
    background: Color = Color(0x66071713),
) {
    val shape = RoundedCornerShape(corner)
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.975f else 1f, tween(90), label = "ghostPress")
    Row(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(shape)
            .background(background)
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .height(height)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        if (icon != null) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(22.dp))
            Spacer(Modifier.width(9.dp))
        }
        Text(
            text = text,
            style = RivalsText.button.copy(fontSize = 18.sp, color = contentColor, letterSpacing = 1.4.sp),
            maxLines = 1,
        )
    }
}

@Composable
fun RoundIconButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 46.dp,
    tint: Color = Mist,
    background: Color = Color(0x99081713),
    borderColor: Color = Color(0x38FFFFFF),
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) 0.92f else 1f, tween(90), label = "iconPress")
    Box(
        modifier = modifier
            .size(size)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(background)
            .border(1.dp, borderColor, CircleShape)
            .clickable(interactionSource = interaction, indication = null, role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = contentDescription, tint = tint, modifier = Modifier.size(size * 0.48f))
    }
}

@Composable
fun ScreenHeader(
    title: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    trailing: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RoundIconButton(
            icon = Icons.Rounded.ArrowBack,
            contentDescription = "Volver",
            onClick = onBack,
        )
        Spacer(Modifier.width(14.dp))
        Text(
            text = title,
            style = RivalsText.screenTitle,
            modifier = Modifier.weight(1f),
        )
        if (trailing != null) trailing()
    }
}

@Composable
fun TagChip(
    text: String,
    color: Color = Emerald,
    modifier: Modifier = Modifier,
    filled: Boolean = false,
) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .clip(shape)
            .background(if (filled) color else color.copy(alpha = 0.14f))
            .border(1.dp, color.copy(alpha = if (filled) 0f else 0.42f), shape)
            .padding(horizontal = 10.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = RivalsText.label.copy(
                fontSize = 12.sp,
                color = if (filled) Ink else color,
                letterSpacing = 1.1.sp,
            ),
            maxLines = 1,
        )
    }
}

@Composable
fun SectionLabel(text: String, modifier: Modifier = Modifier) {
    Text(
        text = text,
        style = RivalsText.label.copy(color = EmeraldLight.copy(alpha = 0.82f)),
        modifier = modifier,
    )
}

@Composable
fun NeonSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val trackColor by animateColorAsState(
        targetValue = if (checked) Emerald else Color(0xFF253A33),
        animationSpec = tween(180),
        label = "switchTrack",
    )
    val thumbOffset by animateFloatAsState(if (checked) 23f else 3f, tween(180), label = "switchThumb")
    Box(
        modifier = modifier
            .width(52.dp)
            .height(30.dp)
            .clip(RoundedCornerShape(50))
            .background(trackColor.copy(alpha = if (checked) 0.85f else 1f))
            .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(50))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) },
    ) {
        Box(
            modifier = Modifier
                .padding(top = 3.dp, start = thumbOffset.dp)
                .size(24.dp)
                .clip(CircleShape)
                .background(if (checked) Ink else Color(0xFFD6E8E0)),
        )
    }
}


data class DifficultyStyle(val color: Color, val gradient: List<Color>)

fun difficultyStyle(d: Difficulty): DifficultyStyle = when (d) {
    Difficulty.NOVATO -> DifficultyStyle(Emerald, listOf(Color(0xFFA8FFE0), Emerald))
    Difficulty.CAZADOR -> DifficultyStyle(Gold, listOf(Color(0xFFFFE39A), Gold))
    Difficulty.LEYENDA -> DifficultyStyle(Ruby, listOf(Color(0xFFFF9A8F), Ruby))
}

@Composable
fun DifficultyPicker(
    selected: Difficulty,
    onSelect: (Difficulty) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xA6071713))
                .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(18.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Difficulty.entries.forEach { d ->
                val active = d == selected
                val style = difficultyStyle(d)
                val shape = RoundedCornerShape(14.dp)
                val bg by animateColorAsState(
                    targetValue = if (active) style.color else Color.Transparent,
                    animationSpec = tween(180),
                    label = "diffBg",
                )
                val fg by animateColorAsState(
                    targetValue = if (active) Ink else Sage,
                    animationSpec = tween(180),
                    label = "diffFg",
                )
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(shape)
                        .background(bg)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Tab,
                        ) { onSelect(d) }
                        .padding(vertical = 9.dp, horizontal = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = d.title.uppercase(),
                        style = RivalsText.label.copy(
                            fontSize = 15.sp,
                            color = fg,
                            letterSpacing = 1.2.sp,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = d.badge,
                        style = TextStyleSmall.copy(
                            color = if (active) Ink.copy(alpha = 0.62f) else SageDim,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            text = selected.tagline,
            style = RivalsText.body.copy(fontSize = 13.5.sp, color = Sage),
            modifier = Modifier.padding(horizontal = 4.dp),
            minLines = 2,
        )
    }
}

private val TextStyleSmall = androidx.compose.ui.text.TextStyle(
    fontFamily = com.eljedai.rivalsnake.ui.theme.CondensedFont,
    fontWeight = FontWeight.Medium,
    fontSize = 10.5.sp,
    letterSpacing = 1.2.sp,
)

@Composable
fun HeroAtmosphere(overlayBottom: Color = Ink) {

}
