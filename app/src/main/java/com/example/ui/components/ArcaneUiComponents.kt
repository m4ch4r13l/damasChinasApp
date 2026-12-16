package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AllInclusive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.AutoFixHigh
import androidx.compose.material.icons.rounded.BlurCircular
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DoubleArrow
import androidx.compose.material.icons.rounded.FastRewind
import androidx.compose.material.icons.rounded.FilterCenterFocus
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.HourglassDisabled
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.ViewInAr
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.ArcaneMatchState
import com.example.game.ArcanePower
import com.example.game.ArcanePowerEvent
import com.example.game.ArcaneTargetingKind
import com.example.game.BlitzMatchState
import com.example.game.GameMode
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.ui.theme.DamasTheme

val ArcaneGlowViolet = Color(0xFFC084FC)
val ArcaneGlowCyan = Color(0xFF38BDF8)
val BlitzGlowAmber = Color(0xFFFFC107)
val BlitzGlowOrange = Color(0xFFFF7043)

data class ArcaneTargetingUiState(
    val power: ArcanePower,
    val firstCoord: HexCoord? = null
)

fun ArcanePower.iconVector(): ImageVector = when (this) {
    ArcanePower.PHANTOM_JUMP -> Icons.Rounded.Bolt
    ArcanePower.DOUBLE_STEP -> Icons.Rounded.DoubleArrow
    ArcanePower.GOAL_MAGNET -> Icons.Rounded.FilterCenterFocus
    ArcanePower.CROSS_SWAP -> Icons.Rounded.SwapHoriz
    ArcanePower.FREEZE -> Icons.Rounded.AcUnit
    ArcanePower.PUSHBACK -> Icons.Rounded.FastRewind
    ArcanePower.ARCANE_WALL -> Icons.Rounded.ViewInAr
    ArcanePower.STOLEN_TURN -> Icons.Rounded.HourglassDisabled
    ArcanePower.DECOY_ANCHOR -> Icons.Rounded.BlurCircular
    ArcanePower.MAGIC_SHIELD -> Icons.Rounded.Shield
    ArcanePower.POWER_THEFT -> Icons.Rounded.AutoFixHigh
    ArcanePower.SHOVE_JUMP -> Icons.Rounded.RocketLaunch
}

/**
 * Three-option visual selector (Clásico, Batalla Arcano, Relámpago Blitz) used when creating Local, Bluetooth, or Online rooms.
 */
@Composable
fun GameModeSelectorCard(
    selectedMode: GameMode,
    onSelectMode: (GameMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val pulse = rememberInfiniteTransition(label = "mode_selector_pulse")
    val glowAlpha by pulse.animateFloat(
        initialValue = 0.48f,
        targetValue = 0.94f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "mode_glow"
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Modo de juego",
            style = MaterialTheme.typography.labelLarge,
            color = ui.accentBright
        )
        // Top row: Clásico & Batalla Arcano
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(GameMode.CLASSIC, GameMode.ARCANE).forEach { mode ->
                GameModeOptionTile(
                    mode = mode,
                    selected = mode == selectedMode,
                    glowAlpha = glowAlpha,
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        // Featured full-width row: Relámpago (Blitz)
        GameModeOptionTile(
            mode = GameMode.BLITZ,
            selected = selectedMode == GameMode.BLITZ,
            glowAlpha = glowAlpha,
            onClick = { onSelectMode(GameMode.BLITZ) },
            isFullWidth = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun GameModeOptionTile(
    mode: GameMode,
    selected: Boolean,
    glowAlpha: Float,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isFullWidth: Boolean = false
) {
    val ui = DamasTheme.palette
    val isArcane = mode == GameMode.ARCANE
    val isBlitz = mode == GameMode.BLITZ
    val cardShape = RoundedCornerShape(16.dp)

    val borderColor = when {
        selected && isArcane -> ArcaneGlowViolet.copy(alpha = glowAlpha)
        selected && isBlitz -> BlitzGlowAmber.copy(alpha = glowAlpha)
        selected -> ui.accentBright
        isArcane -> ArcaneGlowViolet.copy(alpha = 0.34f)
        isBlitz -> BlitzGlowAmber.copy(alpha = 0.36f)
        else -> ui.accent.copy(alpha = 0.24f)
    }
    val bgBrush = when {
        selected && isArcane -> Brush.verticalGradient(
            listOf(
                ArcaneGlowViolet.copy(alpha = 0.24f),
                ArcaneGlowCyan.copy(alpha = 0.14f),
                ui.bgCardDeep
            )
        )
        selected && isBlitz -> Brush.horizontalGradient(
            listOf(
                BlitzGlowAmber.copy(alpha = 0.24f),
                BlitzGlowOrange.copy(alpha = 0.15f),
                ui.bgCardDeep
            )
        )
        selected -> Brush.verticalGradient(
            listOf(ui.accent.copy(alpha = 0.24f), ui.bgCardDeep)
        )
        else -> Brush.verticalGradient(
            listOf(ui.bgCardTop.copy(alpha = 0.72f), ui.bgCardDeep.copy(alpha = 0.94f))
        )
    }
    val iconTint = when {
        isArcane -> ArcaneGlowViolet
        isBlitz -> BlitzGlowAmber
        else -> ui.accentBright
    }
    val iconVector = when (mode) {
        GameMode.CLASSIC -> Icons.Rounded.GridView
        GameMode.ARCANE -> Icons.Rounded.AutoAwesome
        GameMode.BLITZ -> Icons.Rounded.Bolt
    }

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(bgBrush)
            .border(if (selected) 1.6.dp else 1.dp, borderColor, cardShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 11.dp, vertical = 10.dp)
            .testTag("game_mode_option_${mode.wireValue}"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(iconTint.copy(alpha = if (selected) 0.28f else 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = iconVector,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = mode.titleEs,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = when {
                    selected && (isArcane || isBlitz) -> Color.White
                    selected -> ui.accentBright
                    else -> ui.textPrimary
                },
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f, fill = false)
            )
            if (isBlitz && isFullWidth) {
                Spacer(modifier = Modifier.weight(1f))
                Surface(
                    shape = CircleShape,
                    color = BlitzGlowAmber.copy(alpha = if (selected) 0.24f else 0.14f),
                    border = BorderStroke(1.dp, BlitzGlowAmber.copy(alpha = 0.65f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Timer,
                            contentDescription = null,
                            tint = BlitzGlowAmber,
                            modifier = Modifier.size(11.dp)
                        )
                        Text(
                            text = "10·20·30s · +5s",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            color = Color(0xFFFFF3CD)
                        )
                    }
                }
            }
        }
        Text(
            text = mode.shortDescriptionEs,
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
            color = ui.textSecondary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
    }
}

/**
 * Reusable mode badge pill shown on public room cards, waiting rooms, and top game bar.
 */
@Composable
fun GameModeBadgePill(
    gameMode: GameMode,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    blitzSeconds: Int? = null
) {
    val ui = DamasTheme.palette
    val isArcane = gameMode == GameMode.ARCANE
    val isBlitz = gameMode == GameMode.BLITZ
    val tint = when {
        isArcane -> ArcaneGlowViolet
        isBlitz -> BlitzGlowAmber
        else -> ui.textSecondary
    }
    val bgColor = when {
        isArcane -> ArcaneGlowViolet.copy(alpha = 0.18f)
        isBlitz -> BlitzGlowAmber.copy(alpha = 0.18f)
        else -> ui.bgCardTop.copy(alpha = 0.72f)
    }
    val borderColor = when {
        isArcane -> ArcaneGlowCyan.copy(alpha = 0.72f)
        isBlitz -> BlitzGlowAmber.copy(alpha = 0.84f)
        else -> ui.accent.copy(alpha = 0.28f)
    }
    val icon = when (gameMode) {
        GameMode.CLASSIC -> Icons.Rounded.GridView
        GameMode.ARCANE -> Icons.Rounded.AutoAwesome
        GameMode.BLITZ -> Icons.Rounded.Bolt
    }
    val label = when {
        compact && isArcane -> "Arcano"
        isBlitz && blitzSeconds != null -> "Relámpago · ${BlitzMatchState.normalizeInitialClockSeconds(blitzSeconds)}s"
        isBlitz -> "Relámpago"
        else -> gameMode.titleEs
    }

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (isArcane || isBlitz) 1.2.dp else 1.dp, borderColor),
        modifier = modifier.testTag("game_mode_badge_${gameMode.wireValue}")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.5.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = tint,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = when {
                    isArcane -> Color(0xFFF3E8FF)
                    isBlitz -> Color(0xFFFFF3CD)
                    else -> ui.textPrimary
                },
                maxLines = 1
            )
        }
    }
}

/**
 * Miniature power & shield indicators displayed inside each player's top progress card.
 */
@Composable
fun MiniArcaneInventoryRow(
    powers: List<ArcanePower>,
    hasShield: Boolean,
    isSkipped: Boolean,
    compactTier: Int,
    modifier: Modifier = Modifier
) {
    if (powers.isEmpty() && !hasShield && !isSkipped) return
    val iconSize = if (compactTier == 2) 11.dp else 13.dp
    val badgeSize = if (compactTier == 2) 17.dp else 20.dp

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        powers.forEachIndexed { idx, power ->
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(power.accentColor.copy(alpha = 0.22f))
                    .border(1.dp, power.accentColor.copy(alpha = 0.80f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = power.iconVector(),
                    contentDescription = power.titleEs,
                    tint = power.accentColor,
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        if (hasShield) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(Color(0xFFFFD54F).copy(alpha = 0.24f))
                    .border(1.dp, Color(0xFFFFD54F), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Shield,
                    contentDescription = "Escudo Mágico activo",
                    tint = Color(0xFFFFD54F),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
        if (isSkipped) {
            Box(
                modifier = Modifier
                    .size(badgeSize)
                    .clip(CircleShape)
                    .background(Color(0xFFFF5252).copy(alpha = 0.22f))
                    .border(1.dp, Color(0xFFFF5252), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.HourglassDisabled,
                    contentDescription = "Turno robado",
                    tint = Color(0xFFFF5252),
                    modifier = Modifier.size(iconSize)
                )
            }
        }
    }
}

/**
 * Stored powers dock row embedded inside the bottom turn card for the active/local player.
 */
@Composable
fun ArcanePowerDockRow(
    arcaneState: ArcaneMatchState,
    displayedSlot: Int,
    canCastNow: Boolean,
    targetingState: ArcaneTargetingUiState?,
    onPowerSlotTapped: (ArcanePower) -> Unit,
    onCancelTargeting: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val powers = arcaneState.inventoryFor(displayedSlot)
    val hasShield = arcaneState.hasShield(displayedSlot)

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        if (targetingState != null) {
            val prompt = when (targetingState.power.targetingKind) {
                ArcaneTargetingKind.SELECT_OWN_AND_ENEMY_MARBLE -> {
                    if (targetingState.firstCoord == null) "1/2 · Toca 1 ficha tuya iluminada (fuera de meta)"
                    else "2/2 · Toca 1 ficha rival iluminada para intercambiar"
                }
                ArcaneTargetingKind.SELECT_ENEMY_MARBLE -> {
                    if (targetingState.power == ArcanePower.FREEZE) "Toca una ficha rival iluminada para congelarla"
                    else "Toca una ficha rival iluminada para empujarla 1 casilla atrás"
                }
                ArcaneTargetingKind.SELECT_EMPTY_TILE -> "Toca una casilla iluminada para colocar el Muro Arcano"
                ArcaneTargetingKind.SELECT_EMPTY_CENTER_TILE -> "Toca una casilla iluminada del hexágono central para tu Señuelo"
                else -> "Selecciona objetivo en el tablero"
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = targetingState.power.accentColor.copy(alpha = 0.16f),
                border = BorderStroke(1.2.dp, targetingState.power.accentColor.copy(alpha = 0.80f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = targetingState.power.iconVector(),
                        contentDescription = null,
                        tint = targetingState.power.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = prompt,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = ui.textPrimary,
                        modifier = Modifier.weight(1f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(
                        shape = CircleShape,
                        color = ui.bgCardDeep,
                        border = BorderStroke(1.dp, ui.borderSubtle),
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable(onClick = onCancelTargeting)
                            .testTag("arcane_cancel_targeting_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Cancelar poder",
                                tint = ui.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = "Cancelar",
                                style = MaterialTheme.typography.labelSmall,
                                color = ui.textSecondary
                            )
                        }
                    }
                }
            }
        } else {
            // Active buff pills (Salto Fantasma / Paso Doble / Salto con Empuje / Señuelo / Escudo)
            if (arcaneState.phantomJumpActive ||
                arcaneState.doubleStepActive ||
                arcaneState.shoveJumpActive ||
                arcaneState.decoy != null ||
                hasShield
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (arcaneState.phantomJumpActive) {
                        ActiveArcaneBuffChip(
                            icon = ArcanePower.PHANTOM_JUMP.iconVector(),
                            label = "Salto Fantasma",
                            color = ArcanePower.PHANTOM_JUMP.accentColor
                        )
                    }
                    if (arcaneState.doubleStepActive) {
                        ActiveArcaneBuffChip(
                            icon = ArcanePower.DOUBLE_STEP.iconVector(),
                            label = if (arcaneState.doubleStepFirstMovedTo == null) "Paso Doble (1/2)" else "Paso Doble (2/2)",
                            color = ArcanePower.DOUBLE_STEP.accentColor
                        )
                    }
                    if (arcaneState.shoveJumpActive) {
                        ActiveArcaneBuffChip(
                            icon = ArcanePower.SHOVE_JUMP.iconVector(),
                            label = "Salto con Empuje",
                            color = ArcanePower.SHOVE_JUMP.accentColor
                        )
                    }
                    if (arcaneState.decoy != null) {
                        ActiveArcaneBuffChip(
                            icon = ArcanePower.DECOY_ANCHOR.iconVector(),
                            label = "Señuelo activo",
                            color = ArcanePower.DECOY_ANCHOR.accentColor
                        )
                    }
                    if (hasShield) {
                        ActiveArcaneBuffChip(
                            icon = Icons.Rounded.Shield,
                            label = "Escudo",
                            color = Color(0xFFFFD54F)
                        )
                    }
                }
            }

            // 2 Power Inventory Slots
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (slotIndex in 0 until ArcaneMatchState.MAX_INVENTORY_SIZE) {
                    val power = powers.getOrNull(slotIndex)
                    val slotShape = RoundedCornerShape(12.dp)
                    if (power != null) {
                        val isClickable = canCastNow && arcaneState.doubleStepFirstMovedTo == null
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(slotShape)
                                .background(
                                    Brush.horizontalGradient(
                                        listOf(
                                            power.accentColor.copy(alpha = if (isClickable) 0.24f else 0.12f),
                                            ui.bgCardDeep.copy(alpha = 0.92f)
                                        )
                                    )
                                )
                                .border(
                                    width = if (isClickable) 1.3.dp else 1.dp,
                                    color = power.accentColor.copy(alpha = if (isClickable) 0.85f else 0.35f),
                                    shape = slotShape
                                )
                                .clickable { onPowerSlotTapped(power) }
                                .padding(horizontal = 9.dp, vertical = 7.dp)
                                .testTag("arcane_power_slot_$slotIndex"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(power.accentColor.copy(alpha = 0.22f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = power.iconVector(),
                                    contentDescription = power.titleEs,
                                    tint = power.accentColor,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = power.titleEs,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = ui.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (isClickable) "Toca para usar" else "Guardado",
                                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.5.sp),
                                    color = if (isClickable) power.accentColor else ui.textSecondary,
                                    maxLines = 1
                                )
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(slotShape)
                                .background(ui.bgCardDeep.copy(alpha = 0.56f))
                                .border(1.dp, ArcaneGlowViolet.copy(alpha = 0.18f), slotShape)
                                .padding(horizontal = 9.dp, vertical = 9.dp)
                                .testTag("arcane_power_slot_empty_$slotIndex"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = ArcaneGlowViolet.copy(alpha = 0.36f),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = "Ranura ${slotIndex + 1} · Vacía",
                                style = MaterialTheme.typography.labelSmall,
                                color = ui.textSecondary.copy(alpha = 0.65f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ActiveArcaneBuffChip(
    icon: ImageVector,
    label: String,
    color: Color
) {
    Surface(
        shape = CircleShape,
        color = color.copy(alpha = 0.18f),
        border = BorderStroke(1.dp, color.copy(alpha = 0.72f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = color,
                modifier = Modifier.size(12.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                fontWeight = FontWeight.Bold,
                color = color,
                maxLines = 1
            )
        }
    }
}

/**
 * Modal shown when tapping a stored power in the inventory: shows name, description,
 * optional rival selector (in 3+ players for Turno Robado / Robo de Poder), and "Usar Poder".
 */
@Composable
fun ArcanePowerDetailModal(
    power: ArcanePower,
    canUseNow: Boolean,
    disabledReason: String?,
    selectableRivals: List<PlayerInfo>,
    onConfirmUse: (selectedRivalSlot: Int?) -> Unit,
    onDismiss: () -> Unit
) {
    val ui = DamasTheme.palette
    val needsRivalChoice = power.targetingKind == ArcaneTargetingKind.SELECT_RIVAL_PLAYER &&
        selectableRivals.size > 1
    val isTheftFallbackToDoubleStep = power == ArcanePower.POWER_THEFT && selectableRivals.isEmpty()

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ui.bgCardBottom,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(power.accentColor.copy(alpha = 0.22f))
                        .border(1.4.dp, power.accentColor, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = power.iconVector(),
                        contentDescription = null,
                        tint = power.accentColor,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Column {
                    Text(
                        text = power.titleEs,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = ui.textPrimary
                    )
                    Text(
                        text = power.category.labelEs,
                        style = MaterialTheme.typography.labelSmall,
                        color = power.accentColor
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = power.shortDescEs,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ui.textPrimary
                )
                if (!disabledReason.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ui.statusError.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ui.statusError.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = disabledReason,
                            style = MaterialTheme.typography.bodySmall,
                            color = ui.statusError,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                } else if (!canUseNow) {
                    Text(
                        text = "Espera a tu turno para activar este poder.",
                        style = MaterialTheme.typography.bodySmall,
                        color = ui.textSecondary
                    )
                } else if (isTheftFallbackToDoubleStep) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = ArcanePower.DOUBLE_STEP.accentColor.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, ArcanePower.DOUBLE_STEP.accentColor.copy(alpha = 0.45f))
                    ) {
                        Text(
                            text = "Ningún rival tiene poderes guardados ahora. Al usarlo se convertirá automáticamente en Paso Doble.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ArcanePower.DOUBLE_STEP.accentColor,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                } else if (needsRivalChoice) {
                    Text(
                        text = "Elige a qué rival aplicar ${power.titleEs}:",
                        style = MaterialTheme.typography.labelMedium,
                        color = ui.accentBright
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        selectableRivals.forEach { rival ->
                            val accent = rival.corner.marblePalette().primary
                            OutlinedButton(
                                onClick = { onConfirmUse(rival.slot) },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.2.dp, accent.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .testTag("arcane_pick_rival_${rival.slot}")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(12.dp)
                                        .clip(CircleShape)
                                        .background(accent)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${rival.name} (${rival.corner.labelEs})",
                                    color = ui.textPrimary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            if (canUseNow && disabledReason.isNullOrBlank() && !needsRivalChoice) {
                Button(
                    onClick = {
                        val autoRival = if (power.targetingKind == ArcaneTargetingKind.SELECT_RIVAL_PLAYER) {
                            selectableRivals.firstOrNull()?.slot
                        } else null
                        onConfirmUse(autoRival)
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isTheftFallbackToDoubleStep) ArcanePower.DOUBLE_STEP.accentColor else power.accentColor,
                        contentColor = Color(0xFF12101A)
                    ),
                    modifier = Modifier.testTag("arcane_confirm_use_power_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = when {
                            isTheftFallbackToDoubleStep -> "Usar como Paso Doble"
                            power.targetingKind == ArcaneTargetingKind.INSTANT ||
                                power.targetingKind == ArcaneTargetingKind.SELECT_RIVAL_PLAYER -> "Usar Poder"
                            else -> "Elegir en tablero"
                        },
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("arcane_dismiss_power_button")
            ) {
                Text("Cerrar", color = ui.textSecondary)
            }
        }
    )
}

/**
 * Floating luminous banner announcing any power cast or shield interception in real time.
 */
@Composable
fun ArcaneAnnouncementBanner(
    event: ArcanePowerEvent?,
    visible: Boolean,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val accent = when {
        event?.blockedByShield == true -> Color(0xFFFFD54F)
        event?.power != null -> event.power.accentColor
        else -> ArcaneGlowViolet
    }

    val badgeLabel = when {
        event?.blockedByShield == true -> "ESCUDO ACTIVADO"
        event?.isPickup == true -> "RUNA OBTENIDA"
        else -> "PODER LANZADO"
    }

    AnimatedVisibility(
        visible = visible && event != null,
        enter = slideInVertically(initialOffsetY = { -it / 2 }) +
            scaleIn(initialScale = 0.86f, animationSpec = tween(240, easing = FastOutSlowInEasing)) +
            fadeIn(tween(200)),
        exit = slideOutVertically(targetOffsetY = { -it / 2 }) +
            scaleOut(targetScale = 0.92f, animationSpec = tween(200)) +
            fadeOut(tween(200)),
        modifier = modifier
    ) {
        if (event != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ui.bgCardDeep.copy(alpha = 0.95f),
                border = BorderStroke(1.6.dp, accent.copy(alpha = 0.92f)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .testTag("arcane_announcement_banner")
            ) {
                Row(
                    modifier = Modifier
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    accent.copy(alpha = 0.22f),
                                    Color.Transparent
                                )
                            )
                        )
                        .padding(horizontal = 13.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(accent.copy(alpha = 0.22f))
                            .border(1.2.dp, accent.copy(alpha = 0.85f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (event.blockedByShield) Icons.Rounded.Shield
                            else (event.power?.iconVector() ?: Icons.Rounded.AutoAwesome),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 0.8.sp
                            ),
                            color = accent
                        )
                        Text(
                            text = event.summary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun BlitzClockDurationSelectorCard(
    selectedSeconds: Int,
    onSelectSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true
) {
    val ui = DamasTheme.palette
    val normalizedSelected = BlitzMatchState.normalizeInitialClockSeconds(selectedSeconds)
    val options = listOf(
        Triple(10, "10s", "Extremo"),
        Triple(20, "20s", "Rápido"),
        Triple(30, "30s", "Táctico")
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .testTag("blitz_duration_selector_card"),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = BlitzGlowAmber,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = "Reloj inicial Relámpago",
                style = MaterialTheme.typography.labelLarge,
                color = BlitzGlowAmber
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (seconds, label, subtitle) ->
                val selected = normalizedSelected == seconds
                val cardShape = RoundedCornerShape(15.dp)
                val borderColor = if (selected) BlitzGlowAmber else BlitzGlowAmber.copy(alpha = 0.30f)
                val bgBrush = if (selected) {
                    Brush.verticalGradient(
                        listOf(
                            BlitzGlowAmber.copy(alpha = 0.26f),
                            BlitzGlowOrange.copy(alpha = 0.14f),
                            ui.bgCardDeep
                        )
                    )
                } else {
                    Brush.verticalGradient(
                        listOf(ui.bgCardTop.copy(alpha = 0.72f), ui.bgCardDeep.copy(alpha = 0.94f))
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(cardShape)
                        .background(bgBrush)
                        .border(if (selected) 1.6.dp else 1.dp, borderColor, cardShape)
                        .clickable(enabled = enabled) { onSelectSeconds(seconds) }
                        .padding(horizontal = 10.dp, vertical = 10.dp)
                        .testTag("blitz_duration_option_$seconds"),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.ExtraBold),
                        color = if (selected) Color(0xFFFFF3CD) else ui.textPrimary
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.5.sp),
                        color = if (selected) BlitzGlowAmber else ui.textSecondary,
                        maxLines = 1
                    )
                }
            }
        }
        Text(
            text = "Banco global de ${normalizedSelected}s por jugador · +5s por salto hacia tu meta (máx. +15s por turno).",
            style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 13.5.sp),
            color = ui.textSecondary
        )
    }
}

/**
 * Two-option turn timer selector ("Sin límite" vs "1 Minuto (60s)") usable in Local and Online match creation.
 * Switches seamlessly to the Blitz 10s / 20s / 30s clock selector when Relámpago (Blitz) mode is selected.
 */
@Composable
fun TurnTimerSelectorCard(
    selectedSeconds: Int,
    onSelectSeconds: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isBlitzMode: Boolean = false,
    blitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS,
    onSelectBlitzSeconds: (Int) -> Unit = {},
    enabled: Boolean = true
) {
    val ui = DamasTheme.palette
    if (isBlitzMode) {
        BlitzClockDurationSelectorCard(
            selectedSeconds = blitzSeconds,
            onSelectSeconds = onSelectBlitzSeconds,
            enabled = enabled,
            modifier = modifier
        )
        return
    }

    val options = listOf(
        Triple(0, "Sin límite", "Juega a tu ritmo sin reloj"),
        Triple(60, "1 Minuto (60s)", "Salta turno si llega a 0:00")
    )

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "Límite de tiempo por turno",
            style = MaterialTheme.typography.labelLarge,
            color = ui.accentBright
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            options.forEach { (seconds, title, desc) ->
                val selected = selectedSeconds == seconds
                val isTimed = seconds > 0
                val cardShape = RoundedCornerShape(15.dp)
                val accentColor = if (isTimed) Color(0xFFFFB74D) else ui.accentBright
                val borderColor = when {
                    selected -> accentColor
                    isTimed -> Color(0xFFFFB74D).copy(alpha = 0.28f)
                    else -> ui.accent.copy(alpha = 0.22f)
                }
                val bgBrush = when {
                    selected && isTimed -> Brush.verticalGradient(
                        listOf(Color(0xFFFFB74D).copy(alpha = 0.20f), ui.bgCardDeep)
                    )
                    selected -> Brush.verticalGradient(
                        listOf(ui.accent.copy(alpha = 0.22f), ui.bgCardDeep)
                    )
                    else -> Brush.verticalGradient(
                        listOf(ui.bgCardTop.copy(alpha = 0.72f), ui.bgCardDeep.copy(alpha = 0.94f))
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(cardShape)
                        .background(bgBrush)
                        .border(if (selected) 1.5.dp else 1.dp, borderColor, cardShape)
                        .clickable { onSelectSeconds(seconds) }
                        .padding(horizontal = 11.dp, vertical = 9.dp)
                        .testTag("turn_timer_option_$seconds"),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = if (selected) 0.26f else 0.12f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (isTimed) Icons.Rounded.Timer else Icons.Rounded.AllInclusive,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        Text(
                            text = title,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (selected) accentColor else ui.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = desc,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 10.5.sp, lineHeight = 13.5.sp),
                        color = ui.textSecondary,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

/**
 * Compact badge pill ("⏱ 1 min") displayed on Online public room cards, active matches, and waiting rooms.
 */
@Composable
fun TurnTimerBadgePill(
    turnTimerSeconds: Int,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    if (turnTimerSeconds <= 0) return
    val timerAmber = Color(0xFFFFB74D)
    val label = if (turnTimerSeconds >= 60 && turnTimerSeconds % 60 == 0) {
        "${turnTimerSeconds / 60} min"
    } else {
        "${turnTimerSeconds}s"
    }

    Surface(
        shape = CircleShape,
        color = timerAmber.copy(alpha = 0.16f),
        border = BorderStroke(1.dp, timerAmber.copy(alpha = 0.72f)),
        modifier = modifier.testTag("turn_timer_badge_$turnTimerSeconds")
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 7.dp else 9.dp,
                vertical = if (compact) 2.5.dp else 4.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Timer,
                contentDescription = "Límite de tiempo por turno",
                tint = timerAmber,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.sp,
                    fontWeight = FontWeight.Bold
                ),
                color = Color(0xFFFFE0B2),
                maxLines = 1
            )
        }
    }
}
