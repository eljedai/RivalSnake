package com.eljedai.rivalsnake.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.AppScreen
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.ui.components.DifficultyPicker
import com.eljedai.rivalsnake.ui.components.GradientButton
import com.eljedai.rivalsnake.ui.components.difficultyStyle
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.EmeraldLight
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Sage
import com.eljedai.rivalsnake.ui.theme.SageDim
import com.eljedai.rivalsnake.ui.openExternalUrl
import com.eljedai.rivalsnake.update.ReleaseInfo
import com.eljedai.rivalsnake.update.UpdateUiState

@Composable
fun HomeScreen(viewModel: RivalsViewModel) {
    val images = viewModel.images
    val selected = viewModel.selectedDifficulty
    val style = difficultyStyle(selected)
    val records = viewModel.records
    val context = LocalContext.current
    val availableUpdate = viewModel.updateUi as? UpdateUiState.Available
    val showUpdate = availableUpdate != null && viewModel.dismissedUpdateVersion != availableUpdate.release.version
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Ink),
    ) {
        Image(
            bitmap = images.hero,
            contentDescription = null,
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop,
        )

        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Ink.copy(alpha = 0.78f),
                        0.16f to Ink.copy(alpha = 0.22f),
                        0.42f to Color.Transparent,
                        0.58f to Ink.copy(alpha = 0.55f),
                        0.74f to Ink.copy(alpha = 0.95f),
                        1f to Ink,
                    )
                )
        )
        Box(
            Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Ink.copy(alpha = 0.50f), Color.Transparent, Ink.copy(alpha = 0.50f))
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        Modifier
                            .width(24.dp)
                            .height(1.dp)
                            .background(Emerald.copy(alpha = 0.85f))
                    )
                    Spacer(Modifier.width(9.dp))
                    Text(
                        text = "DUELO DE SERPIENTES",
                        style = RivalsText.label.copy(
                            color = Mist.copy(alpha = 0.92f),
                            fontSize = 12.5.sp,
                            letterSpacing = 2.1.sp,
                        ),
                    )
                }
                if (records.totalWins > 0) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x99081713))
                            .border(1.dp, Gold.copy(alpha = 0.35f), RoundedCornerShape(50))
                            .padding(horizontal = 11.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = Gold,
                            modifier = Modifier.size(15.dp),
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = "${records.totalWins} ${if (records.totalWins == 1) "VICTORIA" else "VICTORIAS"}",
                            style = RivalsText.label.copy(fontSize = 11.5.sp, color = Gold, letterSpacing = 1.1.sp),
                        )
                    }
                }
            }

            Spacer(Modifier.weight(1f))


            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "RIVALS",
                    style = RivalsText.display.copy(
                        fontSize = 74.sp,
                        lineHeight = 66.sp,
                        letterSpacing = 3.sp,
                        color = Mist,
                        shadow = Shadow(
                            color = Color.Black.copy(alpha = 0.7f),
                            offset = Offset(0f, 6f),
                            blurRadius = 24f,
                        ),
                    ),
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "SNAKE",
                        style = RivalsText.display.copy(
                            fontSize = 82.sp,
                            lineHeight = 74.sp,
                            letterSpacing = 5.sp,
                            color = EmeraldLight,
                            shadow = Shadow(
                                color = Emerald.copy(alpha = 0.55f),
                                offset = Offset(0f, 0f),
                                blurRadius = 26f,
                            ),
                        ),
                    )
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Box(
                            Modifier
                                .clip(RoundedCornerShape(50))
                                .background(Gold)
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text(
                                "1 VS 1",
                                style = RivalsText.label.copy(color = Ink, fontSize = 12.sp, letterSpacing = 1.2.sp),
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "TU COLA ES TU RED",
                            style = RivalsText.label.copy(color = Mist.copy(alpha = 0.75f), fontSize = 10.5.sp, letterSpacing = 1.5.sp),
                        )
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Encierra a tu rival. Su cola es tu trampa; la tuya, su sentencia.",
                    style = RivalsText.body.copy(color = Mist.copy(alpha = 0.9f), fontSize = 14.5.sp, lineHeight = 20.sp),
                    modifier = Modifier.padding(end = 10.dp),
                )
            }

            Spacer(Modifier.height(16.dp))


            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(28.dp))
                    .background(Color(0xE606130F))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(28.dp))
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(11.dp),
            ) {
                DifficultyPicker(
                    selected = selected,
                    onSelect = { viewModel.selectDifficulty(it) },
                    modifier = Modifier.fillMaxWidth(),
                )
                GradientButton(
                    text = "JUGAR",
                    onClick = { viewModel.onPlayRequested() },
                    icon = Icons.Rounded.PlayArrow,
                    modifier = Modifier.fillMaxWidth(),
                    height = 60.dp,
                    textSize = 24,
                    colors = style.gradient,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                ) {
                    HomeMiniAction(
                        icon = Icons.Rounded.EmojiEvents,
                        label = "RÉCORDS",
                        accent = Gold,
                        onClick = { viewModel.navigateTo(AppScreen.RECORDS) },
                        modifier = Modifier.weight(1f),
                    )
                    HomeMiniAction(
                        icon = Icons.Rounded.Settings,
                        label = "AJUSTES",
                        accent = Mist,
                        onClick = { viewModel.navigateTo(AppScreen.SETTINGS) },
                        modifier = Modifier.weight(1f),
                    )
                    HomeMiniAction(
                        icon = Icons.Rounded.MenuBook,
                        label = "CÓMO JUGAR",
                        accent = EmeraldLight,
                        onClick = { viewModel.navigateTo(AppScreen.HOW_TO) },
                        modifier = Modifier.weight(1f),
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
        }

        AnimatedVisibility(
            visible = showUpdate,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp)
                .padding(top = 48.dp),
            enter = slideInVertically(tween(260)) { -it } + fadeIn(tween(220)),
            exit = slideOutVertically(tween(200)) { -it } + fadeOut(tween(160)),
        ) {
            availableUpdate?.let { state ->
                UpdateBanner(
                    release = state.release,
                    onView = { openExternalUrl(context, state.release.releasePageUrl) },
                    onDismiss = { viewModel.dismissUpdateBanner() },
                )
            }
        }
    }
}

@Composable
private fun UpdateBanner(
    release: ReleaseInfo,
    onView: () -> Unit,
    onDismiss: () -> Unit,
) {
    val shape = RoundedCornerShape(20.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xF20A1D17))
            .border(1.dp, Emerald.copy(alpha = 0.45f), shape)
            .padding(horizontal = 14.dp, vertical = 11.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                Icons.Rounded.Refresh,
                contentDescription = null,
                tint = EmeraldLight,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(9.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    text = "NUEVA VERSIÓN ${release.tag}",
                    style = RivalsText.label.copy(fontSize = 12.sp, color = EmeraldLight, letterSpacing = 1.5.sp),
                )
                Text(
                    text = "Descárgala desde GitHub. Se abrirá tu navegador.",
                    style = RivalsText.body.copy(fontSize = 13.sp, color = Mist, lineHeight = 17.sp),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GradientButton(
                text = "VER EN GITHUB",
                onClick = onView,
                modifier = Modifier.weight(1f),
                height = 42.dp,
                textSize = 17,
                corner = 14.dp,
            )
            Text(
                text = "AHORA NO",
                style = RivalsText.label.copy(fontSize = 12.sp, color = Sage, letterSpacing = 1.0.sp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        role = Role.Button,
                        onClick = onDismiss,
                    )
                    .padding(horizontal = 12.dp, vertical = 12.dp),
            )
        }
    }
}

@Composable
private fun HomeMiniAction(
    icon: ImageVector,
    label: String,
    accent: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = RoundedCornerShape(16.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(Color(0x9910201A))
            .border(1.dp, Color(0x30FFFFFF), shape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = 10.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            style = RivalsText.label.copy(fontSize = 11.5.sp, color = Mist.copy(alpha = 0.92f), letterSpacing = 1.0.sp),
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}
