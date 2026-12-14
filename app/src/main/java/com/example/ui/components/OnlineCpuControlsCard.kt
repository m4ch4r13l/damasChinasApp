package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.CpuDifficulty
import com.example.ui.theme.DamasTheme

/**
 * Admin-only panel for optionally adding/removing CPU bots in an online room,
 * dynamically adapting to the room capacity and seated human players.
 */
@Composable
fun OnlineCpuControlsCard(
    botCount: Int,
    maxBotsAllowed: Int,
    maxPlayers: Int,
    humanCount: Int,
    cpuDifficulty: CpuDifficulty,
    isInWaitingRoom: Boolean,
    enabled: Boolean = true,
    onSelectBotCount: (Int) -> Unit,
    onSelectCpuDifficulty: (CpuDifficulty) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(
        highlighted = botCount > 0,
        contentPadding = 16.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                Icon(
                    imageVector = Icons.Rounded.SmartToy,
                    contentDescription = null,
                    tint = if (botCount > 0) ui.accentBright else ui.accent.copy(alpha = 0.78f),
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = if (isInWaitingRoom) "CPU en la sala (Admin)" else "Agregar CPU (opcional)",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = CircleShape,
                color = if (botCount > 0) ui.statusSuccess.copy(alpha = 0.18f) else ui.accent.copy(alpha = 0.14f),
                border = BorderStroke(
                    1.dp,
                    if (botCount > 0) ui.statusSuccess.copy(alpha = 0.45f) else ui.accent.copy(alpha = 0.30f)
                )
            ) {
                Text(
                    text = if (botCount == 0) "Sin CPU" else "$botCount CPU",
                    style = MaterialTheme.typography.labelMedium,
                    color = if (botCount > 0) ui.statusSuccess else ui.accentBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        val subtitle = when {
            maxBotsAllowed <= 0 -> "Todos los cupos ($maxPlayers/$maxPlayers) están ocupados por jugadores humanos."
            isInWaitingRoom -> "Elige cuántas CPU ocupan los lugares libres ($humanCount ${if (humanCount == 1) "humano" else "humanos"} · máx. $maxBotsAllowed CPU)."
            else -> "Puedes agregar de 0 a $maxBotsAllowed CPU para esta sala de $maxPlayers jugadores."
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        if (maxBotsAllowed > 0) {
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                (0..maxBotsAllowed).forEach { count ->
                    val selected = botCount == count
                    val shape = RoundedCornerShape(12.dp)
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
                            .clickable(enabled = enabled) { onSelectBotCount(count) }
                            .testTag("online_cpu_count_$count"),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "$count",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                            color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        AnimatedVisibility(visible = botCount > 0) {
            Column {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "Nivel de la CPU",
                    style = MaterialTheme.typography.labelMedium,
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
                                    if (selected) ui.accent.copy(alpha = 0.22f)
                                    else ui.bgCardDeep
                                )
                                .border(
                                    width = if (selected) 1.4.dp else 1.dp,
                                    color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.22f),
                                    shape = shape
                                )
                                .clickable(enabled = enabled) { onSelectCpuDifficulty(diff) }
                                .testTag("online_cpu_diff_${diff.wireValue}"),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = diff.labelEs,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                ),
                                color = if (selected) ui.accentBright else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}
