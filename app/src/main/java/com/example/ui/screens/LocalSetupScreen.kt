package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.game.BoardColorConfig
import com.example.game.ColorAxis
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.StarCorner
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.GameModeSelectorCard
import com.example.ui.components.MarbleDot
import com.example.ui.components.ScreenTopHeader
import com.example.ui.components.StarColorSelectorPanel
import com.example.ui.components.TurnTimerSelectorCard
import com.example.ui.theme.DamasTheme

@Composable
fun LocalSetupScreen(
    playerName: String,
    colorConfig: BoardColorConfig,
    botCount: Int,
    cpuDifficulty: CpuDifficulty,
    gameMode: GameMode,
    onSelectGameMode: (GameMode) -> Unit,
    turnTimerSeconds: Int,
    onSelectTurnTimerSeconds: (Int) -> Unit,
    blitzSeconds: Int,
    onSelectBlitzSeconds: (Int) -> Unit,
    onSelectPlayerCount: (Int) -> Unit,
    onSelectBotCount: (Int) -> Unit,
    onSelectCpuDifficulty: (CpuDifficulty) -> Unit,
    onSelectAxis: (ColorAxis) -> Unit,
    onSelectTriangleFor3: (Boolean) -> Unit,
    onSelectCorner: (StarCorner) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ui = DamasTheme.palette

    val playerCount = colorConfig.playerCount
    val activeCorners = colorConfig.activeCornersClockwise()
    val orderedCorners = colorConfig.orderedCornersForPlayers()
    val myCorner = colorConfig.effectivePreferredCorner()
    val humanCount = playerCount - botCount
    val baseName = playerName.trim().ifBlank { "Jugador 1" }

    val seatLabels = orderedCorners.mapIndexed { index, corner ->
        val isBot = index >= humanCount
        val label = when {
            index == 0 -> baseName
            isBot -> "CPU ${index - humanCount + 1}"
            else -> "Jugador ${index + 1}"
        }
        corner to label
    }.toMap()

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            ScreenTopHeader(
                title = "Mesa Local",
                subtitle = "Elige jugadores, CPU y tu color",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                GameModeSelectorCard(
                    selectedMode = gameMode,
                    onSelectMode = onSelectGameMode
                )

                TurnTimerSelectorCard(
                    selectedSeconds = turnTimerSeconds,
                    onSelectSeconds = onSelectTurnTimerSeconds,
                    isBlitzMode = gameMode == GameMode.BLITZ,
                    blitzSeconds = blitzSeconds,
                    onSelectBlitzSeconds = onSelectBlitzSeconds
                )

                ArtisanalPanel(contentPadding = 16.dp) {
                    Text(
                        text = "Jugadores en la mesa",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(2, 3, 4, 6).forEach { count ->
                            val selected = playerCount == count
                            val shape = RoundedCornerShape(14.dp)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .heightIn(min = 48.dp)
                                    .clip(shape)
                                    .background(
                                        brush = if (selected) {
                                            Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                                        } else {
                                            Brush.horizontalGradient(listOf(ui.bgCardDeep, ui.bgCardDeep))
                                        }
                                    )
                                    .border(
                                        width = 1.dp,
                                        color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.25f),
                                        shape = shape
                                    )
                                    .clickable { onSelectPlayerCount(count) }
                                    .testTag("local_count_$count"),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "$count",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    BrassRuleDivider()
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(ui.accent.copy(alpha = 0.14f))
                                .border(1.dp, ui.accent.copy(alpha = 0.35f), RoundedCornerShape(11.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = null,
                                tint = ui.accentBright,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Rivales CPU",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                text = if (botCount == 0) "Todos pasan el celular"
                                else "$humanCount humano(s) · $botCount CPU",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { onSelectBotCount(botCount - 1) },
                            enabled = botCount > 0,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("local_bot_minus")
                        ) {
                            Icon(
                                Icons.Rounded.Remove,
                                contentDescription = "Menos bots",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            text = "$botCount",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ui.accentBright
                        )
                        IconButton(
                            onClick = { onSelectBotCount(botCount + 1) },
                            enabled = botCount < playerCount - 1,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("local_bot_plus")
                        ) {
                            Icon(
                                Icons.Rounded.Add,
                                contentDescription = "Más bots",
                                tint = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }

                    if (botCount > 0) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "Dificultad CPU · ${cpuDifficulty.descriptionEs}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            CpuDifficulty.entries.forEach { diff ->
                                val selected = cpuDifficulty == diff
                                val shape = RoundedCornerShape(12.dp)
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .heightIn(min = 44.dp)
                                        .clip(shape)
                                        .background(
                                            brush = if (selected) {
                                                Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                                            } else {
                                                Brush.horizontalGradient(listOf(ui.bgCardDeep, ui.bgCardDeep))
                                            }
                                        )
                                        .border(
                                            width = 1.dp,
                                            color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.25f),
                                            shape = shape
                                        )
                                        .clickable { onSelectCpuDifficulty(diff) }
                                        .testTag("local_cpu_${diff.wireValue}"),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = diff.labelEs,
                                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }

                StarColorSelectorPanel(
                    playerCount = playerCount,
                    activeCorners = activeCorners,
                    myCorner = myCorner,
                    seatLabels = seatLabels,
                    canChangeLines = true,
                    onSelectAxis = onSelectAxis,
                    onSelectTriangleFor3 = onSelectTriangleFor3,
                    onSelectCorner = onSelectCorner
                )

                ArtisanalPanel(contentPadding = 14.dp) {
                    Text(
                        text = "ORDEN DE TURNOS",
                        style = MaterialTheme.typography.labelSmall,
                        color = ui.accent
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        orderedCorners.forEachIndexed { index, corner ->
                            val label = seatLabels[corner].orEmpty()
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${index + 1}.",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = ui.accentBright,
                                    modifier = Modifier.width(22.dp)
                                )
                                MarbleDot(corner = corner, size = 18.dp)
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = corner.labelEs,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }

            Button(
                onClick = onStartMatch,
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ui.accent,
                    contentColor = ui.onAccent
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp)
                    .height(54.dp)
                    .testTag("start_local_match_button")
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Iniciar como ${myCorner.labelEs}",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
