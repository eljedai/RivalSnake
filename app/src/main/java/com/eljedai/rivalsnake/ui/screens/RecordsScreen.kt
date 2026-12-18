package com.eljedai.rivalsnake.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.eljedai.rivalsnake.RivalsViewModel
import com.eljedai.rivalsnake.core.Difficulty
import com.eljedai.rivalsnake.data.DifficultyRecord
import com.eljedai.rivalsnake.ui.components.GlassCard
import com.eljedai.rivalsnake.ui.components.ScreenHeader
import com.eljedai.rivalsnake.ui.components.SectionLabel
import com.eljedai.rivalsnake.ui.components.TagChip
import com.eljedai.rivalsnake.ui.components.difficultyStyle
import com.eljedai.rivalsnake.ui.formatCentimeters
import com.eljedai.rivalsnake.ui.formatDuration
import com.eljedai.rivalsnake.ui.theme.Emerald
import com.eljedai.rivalsnake.ui.theme.Gold
import com.eljedai.rivalsnake.ui.theme.Ink
import com.eljedai.rivalsnake.ui.theme.Mist
import com.eljedai.rivalsnake.ui.theme.RivalsText
import com.eljedai.rivalsnake.ui.theme.Sage
import com.eljedai.rivalsnake.ui.theme.SageDim

@Composable
fun RecordsScreen(viewModel: RivalsViewModel) {
    val records = viewModel.records
    SubScreenBackdrop(viewModel.images.arenaBg) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            ScreenHeader(title = "RÉCORDS", onBack = { viewModel.goBack() })
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp),
            ) {

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(64.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .background(
                                    Brush.linearGradient(listOf(Color(0xFFFFE39A), Gold, Color(0xFFE3921F)))
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = Ink,
                                modifier = Modifier.size(34.dp),
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(Modifier.weight(1f)) {
                            Text(
                                "TU LEGADO",
                                style = RivalsText.label.copy(color = Gold, fontSize = 12.5.sp, letterSpacing = 1.8.sp),
                            )
                            Text(
                                text = "${records.totalWins}",
                                style = RivalsText.display.copy(fontSize = 54.sp, lineHeight = 54.sp, color = Mist),
                            )
                            Text(
                                text = if (records.totalWins == 1) "victoria en total" else "victorias en total",
                                style = RivalsText.body.copy(fontSize = 13.5.sp, color = Sage),
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            SummaryMiniStat(
                                value = "${records.totalMatches}",
                                label = "PARTIDAS",
                            )
                            Spacer(Modifier.height(10.dp))
                            val rate = if (records.totalMatches > 0) {
                                (records.totalWins * 100f / records.totalMatches).toInt()
                            } else 0
                            SummaryMiniStat(value = "$rate%", label = "ÉXITO")
                        }
                    }
                    if (records.totalMatches == 0) {
                        Spacer(Modifier.height(12.dp))
                        Text(
                            "Aún no has disputado ningún duelo. Gana tu primera partida para estrenar tu legado.",
                            style = RivalsText.body.copy(fontSize = 13.5.sp, color = Sage, lineHeight = 19.sp),
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))
                SectionLabel("POR DIFICULTAD")
                Spacer(Modifier.height(10.dp))

                Difficulty.entries.forEach { d ->
                    DifficultyRecordCard(d, records.of(d))
                    Spacer(Modifier.height(12.dp))
                }

                Spacer(Modifier.height(8.dp))
                Text(
                    "Los récords se guardan solo en este dispositivo. El tiempo de victoria cuenta únicamente los segundos de juego activo.",
                    style = RivalsText.body.copy(fontSize = 12.5.sp, color = SageDim, lineHeight = 18.sp),
                    modifier = Modifier.padding(horizontal = 4.dp),
                )
                Spacer(Modifier.height(28.dp))
            }
        }
    }
}

@Composable
private fun SummaryMiniStat(value: String, label: String) {
    Column(horizontalAlignment = Alignment.End) {
        Text(
            text = value,
            style = RivalsText.sectionTitle.copy(fontSize = 26.sp, lineHeight = 27.sp, color = Mist),
            textAlign = TextAlign.End,
        )
        Text(
            text = label,
            style = RivalsText.label.copy(fontSize = 10.5.sp, color = SageDim, letterSpacing = 1.2.sp),
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun DifficultyRecordCard(d: Difficulty, r: DifficultyRecord) {
    val style = difficultyStyle(d)
    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)) {
        Column {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(style.color),
                )
                Spacer(Modifier.width(9.dp))
                Text(
                    text = d.title.uppercase(),
                    style = RivalsText.sectionTitle.copy(fontSize = 26.sp, lineHeight = 28.sp, color = style.color, letterSpacing = 1.6.sp),
                    modifier = Modifier.weight(1f),
                )
                TagChip(d.badge, style.color)
            }
            Spacer(Modifier.height(10.dp))
            RecordStatRow(
                left = RecordStat("VICTORIAS", if (r.matchesPlayed == 0) "—" else "${r.wins}", style.color),
                right = RecordStat("PARTIDAS", if (r.matchesPlayed == 0) "—" else "${r.matchesPlayed}"),
            )
            Spacer(Modifier.height(8.dp))
            RecordStatRow(
                left = RecordStat("MEJOR RACHA", if (r.bestStreak == 0) "—" else "${r.bestStreak} seguidas"),
                right = RecordStat("MEJOR TIEMPO", if (r.bestVictoryTime > 0f) formatDuration(r.bestVictoryTime) else "—", Gold),
            )
            Spacer(Modifier.height(8.dp))
            RecordStatRow(
                left = RecordStat("SERPIENTE MÁS LARGA", formatCentimeters(r.longestSnake)),
                right = RecordStat("MEJOR PUNTUACIÓN", if (r.bestScore > 0) "${r.bestScore}" else "—", Emerald),
            )
        }
    }
}

private data class RecordStat(
    val label: String,
    val value: String,
    val accent: Color = Mist,
)

@Composable
private fun RecordStatRow(left: RecordStat, right: RecordStat) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        RecordStatTile(left, Modifier.weight(1f))
        RecordStatTile(right, Modifier.weight(1f))
    }
}

@Composable
private fun RecordStatTile(stat: RecordStat, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0x66071410))
            .border(1.dp, Color(0x1FFFFFFF), RoundedCornerShape(14.dp))
            .padding(horizontal = 11.dp, vertical = 9.dp),
    ) {
        Text(
            text = stat.label,
            style = RivalsText.label.copy(fontSize = 10.5.sp, color = SageDim, letterSpacing = 1.1.sp),
            maxLines = 1,
        )
        Spacer(Modifier.height(3.dp))
        Text(
            text = stat.value,
            style = RivalsText.cardTitle.copy(fontSize = 20.sp, lineHeight = 22.sp, color = stat.accent),
            maxLines = 1,
        )
    }
}
