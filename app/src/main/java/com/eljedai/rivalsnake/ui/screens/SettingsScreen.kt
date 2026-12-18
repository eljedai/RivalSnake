package com.eljedai.rivalsnake.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.AppScreen
import com.eljedai.rivalsnake.BuildConfig
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.ui.components.GhostButton
import com.eljedai.rivalsnake.ui.openExternalUrl
import com.eljedai.rivalsnake.ui.components.GlassCard
import com.eljedai.rivalsnake.ui.components.NeonSwitch
import com.eljedai.rivalsnake.ui.components.ScreenHeader
import com.eljedai.rivalsnake.ui.components.SectionLabel
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.EmeraldLight
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Sage
import com.eljedai.rivalsnake.ui.theme.SageDim
import com.eljedai.rivalsnake.update.UpdateUiState

@Composable
fun SettingsScreen(viewModel: RivalsViewModel) {
    val settings = viewModel.settings
    val update = viewModel.updateUi
    val context = LocalContext.current

    val openGitHub = {
        openExternalUrl(context, "https://github.com/eljedai/RivalSnake")
    }

    SubScreenBackdrop(viewModel.images.arenaBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            ScreenHeader(title = "AJUSTES", onBack = { viewModel.goBack() })
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {
                Spacer(Modifier.height(4.dp))
                SectionLabel("EXPERIENCIA")
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(0.dp),
                ) {
                    Column {
                        SettingToggleRow(
                            icon = Icons.Rounded.MusicNote,
                            iconTint = Gold,
                            title = "Música",
                            subtitle = "Lista chill rotativa: 4 temas en bucle",
                            checked = settings.music,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(music = it)) },
                        )
                        SettingDivider()
                        SettingToggleRow(
                            icon = Icons.Rounded.VolumeUp,
                            iconTint = Emerald,
                            title = "Efectos de sonido",
                            subtitle = "Mordiscos, impactos y avisos de ronda",
                            checked = settings.sound,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(sound = it)) },
                        )
                        SettingDivider()
                        SettingToggleRow(
                            icon = Icons.Rounded.Vibration,
                            iconTint = EmeraldLight,
                            title = "Vibración",
                            subtitle = "Avisos hápticos al comer, chocar y ganar",
                            checked = settings.haptics,
                            onCheckedChange = { viewModel.updateSettings(settings.copy(haptics = it)) },
                        )
                    }
                }

                Spacer(Modifier.height(18.dp))
                SectionLabel("CÓMO SE JUEGA")
                Spacer(Modifier.height(8.dp))
                GlassCard(
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { viewModel.navigateTo(AppScreen.HOW_TO) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(Emerald.copy(alpha = 0.14f))
                                .border(1.dp, Emerald.copy(alpha = 0.32f), RoundedCornerShape(13.dp)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(Icons.Rounded.Info, contentDescription = null, tint = Emerald, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Reglas y trucos", style = RivalsText.cardTitle.copy(fontSize = 19.sp))
                            Spacer(Modifier.height(2.dp))
                            Text("Repasa cómo encerrar a Rubí", style = RivalsText.body.copy(fontSize = 13.5.sp, color = Sage))
                        }
                        Text("›", style = RivalsText.screenTitle.copy(fontSize = 30.sp, color = EmeraldLight))
                    }
                }

                Spacer(Modifier.height(18.dp))
                SectionLabel("ACERCA DE")
                Spacer(Modifier.height(8.dp))
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Brush.linearGradient(listOf(Emerald, Color(0xFF0A6C4A)))),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    "R",
                                    style = RivalsText.display.copy(fontSize = 30.sp, lineHeight = 30.sp, color = Ink),
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "RIVALSNAKE",
                                    style = RivalsText.display.copy(fontSize = 26.sp, lineHeight = 27.sp, letterSpacing = 1.6.sp, color = Mist),
                                )
                                Text(
                                    "Versión ${BuildConfig.VERSION_NAME}",
                                    style = RivalsText.label.copy(fontSize = 12.sp, color = Gold),
                                )
                            }
                        }
                        Spacer(Modifier.height(16.dp))
                        AboutLine(label = "Desarrollador", value = "elJedAI")
                        Spacer(Modifier.height(9.dp))
                        AboutLine(label = "Betatester", value = "Brau tecno")
                        Spacer(Modifier.height(9.dp))
                        AboutLine(
                            label = "GitHub",
                            value = "github.com/eljedai/RivalSnake",
                            accent = EmeraldLight,
                            underlined = true,
                            onClick = openGitHub,
                        )

                        Spacer(Modifier.height(16.dp))
                        SettingDivider()
                        Spacer(Modifier.height(14.dp))

                        val status = updateStatusText(update)
                        if (status != null) {
                            Text(
                                text = status,
                                style = RivalsText.body.copy(fontSize = 13.sp, color = Sage, lineHeight = 18.sp),
                                modifier = Modifier.padding(horizontal = 2.dp),
                            )
                            Spacer(Modifier.height(10.dp))
                        }
                        val busy = update is UpdateUiState.Checking
                        val label = when (update) {
                            is UpdateUiState.Available -> "VER EN GITHUB"
                            is UpdateUiState.Checking -> "BUSCANDO ACTUALIZACIÓN…"
                            else -> "BUSCAR ACTUALIZACIÓN"
                        }
                        GhostButton(
                            text = label,
                            icon = Icons.Rounded.Refresh,
                            onClick = {
                                when (update) {
                                    is UpdateUiState.Available -> openExternalUrl(context, update.release.releasePageUrl)
                                    is UpdateUiState.Checking -> Unit
                                    else -> viewModel.checkForUpdates()
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                            height = 46.dp,
                            contentColor = if (busy) SageDim else Mist,
                            borderColor = if (busy) Color(0x1FFFFFFF) else Color(0x38FFFFFF),
                        )
                    }
                }
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

private fun updateStatusText(update: UpdateUiState): String? = when (update) {
    is UpdateUiState.Checking -> if (update.manual) "Buscando actualizaciones…" else null
    is UpdateUiState.UpToDate -> if (update.manual) "Estás en la última versión (${update.versionName})." else null
    is UpdateUiState.Error -> if (update.manual) update.message else null
    is UpdateUiState.Available -> "Nueva versión ${update.release.tag} disponible en GitHub."
    UpdateUiState.Idle -> null
}

@Composable
private fun AboutLine(
    label: String,
    value: String,
    accent: Color = Mist,
    underlined: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = onClick,
                        )
                        .padding(vertical = 3.dp)
                } else Modifier
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = "$label:",
            style = RivalsText.body.copy(fontSize = 14.sp, color = SageDim),
            modifier = Modifier.width(108.dp),
        )
        Text(
            text = value,
            style = RivalsText.body.copy(
                fontSize = 14.5.sp,
                color = accent,
                fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                textDecoration = if (underlined) TextDecoration.Underline else null,
            ),
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun SettingToggleRow(
    icon: ImageVector,
    iconTint: Color,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Switch,
            ) { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(iconTint.copy(alpha = 0.13f))
                .border(1.dp, iconTint.copy(alpha = 0.28f), RoundedCornerShape(13.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(icon, contentDescription = null, tint = iconTint, modifier = Modifier.size(22.dp))
        }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(text = title, style = RivalsText.cardTitle.copy(fontSize = 19.sp))
            Spacer(Modifier.height(2.dp))
            Text(text = subtitle, style = RivalsText.body.copy(fontSize = 13.sp, color = Sage, lineHeight = 17.sp))
        }
        Spacer(Modifier.width(10.dp))
        NeonSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun SettingDivider() {
    Box(
        Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(1.dp)
            .background(Color(0x1FFFFFFF)),
    )
}
