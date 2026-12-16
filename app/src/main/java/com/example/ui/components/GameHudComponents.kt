package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Chat
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.ArcanePower
import com.example.game.BlitzBonusEvent
import com.example.game.BlitzEngine
import com.example.game.BlitzMatchState
import com.example.game.ChineseCheckersEngine
import com.example.game.GameMode
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.SessionMode

@Composable
fun GameTopActionBar(
    sessionMode: SessionMode,
    roomCodeBadge: String?,
    canUndo: Boolean,
    showEndMatchAction: Boolean,
    boardTheme: BoardVisualTheme,
    isThemePickerOpen: Boolean,
    onBackClick: () -> Unit,
    onToggleThemePicker: () -> Unit,
    onRotateClick: () -> Unit,
    onUndoClick: () -> Unit,
    onEndMatchClick: () -> Unit,
    onRulesClick: () -> Unit,
    modifier: Modifier = Modifier,
    gameMode: GameMode = GameMode.CLASSIC,
    blitzInitialSeconds: Int? = null,
    showChatAction: Boolean = false,
    isLocalArcaneHistory: Boolean = false,
    unreadChatCount: Int = 0,
    onChatClick: () -> Unit = {},
    onShareBoardClick: () -> Unit = {}
) {
    val ui = DamasTheme.palette
    val (modeLabel, modeIcon) = when (sessionMode) {
        SessionMode.LOCAL -> "Mesa Local" to Icons.Rounded.Groups
        SessionMode.ONLINE_CLOUD -> (if (!roomCodeBadge.isNullOrBlank()) "Sala $roomCodeBadge" else "Online") to Icons.Rounded.Public
        SessionMode.WIFI_HOST -> "Wi-Fi Host" to Icons.Rounded.Hub
        SessionMode.WIFI_CLIENT -> "Wi-Fi" to Icons.Rounded.Hub
        SessionMode.BT_HOST -> "BT Host" to Icons.Rounded.Bluetooth
        SessionMode.BT_CLIENT -> "Bluetooth" to Icons.Rounded.Bluetooth
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        // Row 1: Navigation + Room identity + Mode badge + Share & Always-Visible Surrender Flag
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            HudCircleAction(
                onClick = onBackClick,
                tag = "game_back_button",
                circleSize = 40.dp
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = ui.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            }

            Surface(
                shape = CircleShape,
                color = ui.bgCardBottom.copy(alpha = 0.90f),
                border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.36f)),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = ui.accentBright,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = modeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = ui.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (gameMode == GameMode.ARCANE || gameMode == GameMode.BLITZ) {
                GameModeBadgePill(
                    gameMode = gameMode,
                    compact = true,
                    blitzSeconds = if (gameMode == GameMode.BLITZ) blitzInitialSeconds else null
                )
            }

            Spacer(modifier = Modifier.weight(1f))

            HudCircleAction(
                onClick = onShareBoardClick,
                accentColor = ui.accentBright,
                tag = "game_share_board_button",
                circleSize = 40.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = stringResource(R.string.cd_share_board),
                    tint = ui.accentBright,
                    modifier = Modifier.size(18.dp)
                )
            }

            if (showEndMatchAction) {
                HudCircleAction(
                    onClick = onEndMatchClick,
                    highlighted = true,
                    accentColor = ui.statusError,
                    tag = "game_end_match_button",
                    circleSize = 40.dp
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Flag,
                        contentDescription = stringResource(R.string.cd_end_match),
                        tint = ui.statusError,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }

        // Row 2: Compact, evenly distributed utility strip (never overflows on any phone width)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = ui.bgCardBottom.copy(alpha = 0.86f),
            border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                if (sessionMode == SessionMode.LOCAL) {
                    HudUtilityChip(
                        label = "Deshacer",
                        enabled = canUndo,
                        onClick = onUndoClick,
                        tag = "game_undo_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.cd_undo),
                            tint = if (canUndo) ui.textPrimary else ui.textSecondary.copy(alpha = 0.35f),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                HudUtilityChip(
                    label = "Estilo",
                    highlighted = isThemePickerOpen,
                    accentColor = ui.accentBright,
                    onClick = onToggleThemePicker,
                    tag = "game_theme_button",
                    modifier = Modifier.weight(1f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = stringResource(R.string.cd_board_style),
                            tint = if (isThemePickerOpen) ui.accentBright else ui.textPrimary,
                            modifier = Modifier.size(16.dp)
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .size(6.5.dp)
                                .clip(CircleShape)
                                .background(boardTheme.previewSwatch)
                                .border(1.dp, ui.accentBright, CircleShape)
                        )
                    }
                }

                if (showChatAction) {
                    val chatAccent = when {
                        unreadChatCount > 0 -> ui.statusSuccess
                        isLocalArcaneHistory -> ArcaneGlowViolet
                        else -> ui.accentBright
                    }
                    val chatLabel = when {
                        isLocalArcaneHistory -> "Historial"
                        unreadChatCount > 0 -> "Chat (${if (unreadChatCount > 9) "9+" else unreadChatCount})"
                        else -> "Chat"
                    }
                    HudUtilityChip(
                        label = chatLabel,
                        highlighted = unreadChatCount > 0 || isLocalArcaneHistory,
                        accentColor = chatAccent,
                        onClick = onChatClick,
                        tag = "game_chat_button",
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = when {
                                isLocalArcaneHistory -> Icons.Rounded.AutoAwesome
                                unreadChatCount > 0 -> Icons.Rounded.Chat
                                else -> Icons.Rounded.ChatBubbleOutline
                            },
                            contentDescription = stringResource(
                                if (isLocalArcaneHistory) R.string.cd_arcane_history else R.string.cd_room_chat
                            ),
                            tint = when {
                                unreadChatCount > 0 -> ui.statusSuccess
                                isLocalArcaneHistory -> ArcaneGlowViolet
                                else -> ui.textPrimary
                            },
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                HudUtilityChip(
                    label = "Rotar",
                    onClick = onRotateClick,
                    tag = "game_rotate_button",
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                        contentDescription = stringResource(R.string.cd_rotate_board),
                        tint = ui.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }

                HudUtilityChip(
                    label = "Reglas",
                    onClick = onRulesClick,
                    tag = "game_rules_button",
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                        contentDescription = stringResource(R.string.cd_rules),
                        tint = ui.accentBright,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun HudUtilityChip(
    label: String,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    accentColor: Color = DamasTheme.palette.accentBright,
    icon: @Composable () -> Unit
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = modifier
            .clip(shape)
            .background(
                if (highlighted) accentColor.copy(alpha = 0.16f) else Color.Transparent
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 7.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
    ) {
        icon()
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.5.sp,
                fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium
            ),
            color = when {
                !enabled -> ui.textSecondary.copy(alpha = 0.40f)
                highlighted -> accentColor
                else -> ui.textPrimary.copy(alpha = 0.90f)
            },
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun BoardThemePickerBar(
    visible: Boolean,
    selectedTheme: BoardVisualTheme,
    selectedPieceStyle: PieceStyle,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    soundEnabled: Boolean,
    onOpenAppearanceModal: () -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = ui.bgCardBottom.copy(alpha = 0.96f),
            border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.44f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 10.dp, vertical = 9.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                // Single compact elegant Appearance launcher button
                val appearanceShape = RoundedCornerShape(13.dp)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(appearanceShape)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    ui.accent.copy(alpha = 0.16f),
                                    ui.bgCardElevated.copy(alpha = 0.92f)
                                )
                            )
                        )
                        .border(1.1.dp, ui.accentBright.copy(alpha = 0.55f), appearanceShape)
                        .clickable(onClick = onOpenAppearanceModal)
                        .padding(horizontal = 10.dp, vertical = 9.dp)
                        .testTag("game_open_appearance_modal_button"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    BoardThemeSwatchPreview(
                        theme = selectedTheme,
                        size = 24.dp
                    )
                    PieceStylePreview(
                        style = selectedPieceStyle,
                        corner = StarCorner.BOTTOM,
                        size = 20.dp
                    )
                    Text(
                        text = "Apariencia: ${selectedTheme.labelEs} · ${selectedPieceStyle.labelEs}",
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = ui.textPrimary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = CircleShape,
                        color = ui.accent,
                        border = BorderStroke(1.dp, ui.accentBright)
                    ) {
                        Text(
                            text = "Cambiar",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                            color = ui.onAccent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }

                // Compact utility row: Sound toggle + Full Settings shortcut
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val soundPillShape = RoundedCornerShape(11.dp)
                    Row(
                        modifier = Modifier
                            .clip(soundPillShape)
                            .background(
                                if (soundEnabled) ui.accent.copy(alpha = 0.18f)
                                else ui.bgCardDeep
                            )
                            .border(
                                width = 1.dp,
                                color = if (soundEnabled) ui.accentBright.copy(alpha = 0.65f)
                                else ui.borderSubtle,
                                shape = soundPillShape
                            )
                            .clickable(onClick = onToggleSound)
                            .padding(horizontal = 11.dp, vertical = 7.dp)
                            .testTag("game_quick_sound_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Silenciar sonidos" else "Activar sonidos",
                            tint = if (soundEnabled) ui.accentBright else ui.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (soundEnabled) "Sonido" else "Silencio",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (soundEnabled) ui.accentBright else ui.textSecondary
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(soundPillShape)
                            .background(ui.bgCardDeep)
                            .border(1.dp, ui.accent.copy(alpha = 0.30f), soundPillShape)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("game_open_settings_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = ui.accentBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (animationsEnabled) "Ajustes · Anim. ${animationSpeed.labelEs}"
                            else "Ajustes · Sin animación",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = ui.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HudCircleAction(
    onClick: () -> Unit,
    tag: String,
    enabled: Boolean = true,
    highlighted: Boolean = false,
    accentColor: Color = DamasTheme.palette.accentBright,
    circleSize: androidx.compose.ui.unit.Dp = 44.dp,
    content: @Composable () -> Unit
) {
    val ui = DamasTheme.palette
    Surface(
        shape = CircleShape,
        color = if (highlighted) accentColor.copy(alpha = 0.18f) else ui.bgCardBottom.copy(alpha = 0.90f),
        border = BorderStroke(
            width = if (highlighted) 1.4.dp else 1.dp,
            color = if (highlighted) accentColor else ui.accent.copy(alpha = if (enabled) 0.28f else 0.10f)
        ),
        modifier = Modifier.size(circleSize)
    ) {
        IconButton(
            onClick = onClick,
            enabled = enabled,
            modifier = Modifier
                .size(48.dp)
                .testTag(tag)
        ) {
            content()
        }
    }
}

/**
 * Auto-adapting player progress grid that displays ALL players simultaneously with zero scrolling:
 * - 2 players: 1 row x 2 rich cards (classic spacious layout)
 * - 3 players: 1 row x 3 balanced cards
 * - 4 players: 2 rows x 2 compact cards
 * - 5–6 players: 2 rows x 3 sleek mini cards
 */
@Composable
fun PlayersProgressStrip(
    game: GameState,
    localSlot: Int,
    isNetworked: Boolean,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    modifier: Modifier = Modifier,
    blitzClocksBySlot: Map<Int, Int> = emptyMap(),
    activeBlitzBonus: BlitzBonusEvent? = null
) {
    val pulse = rememberInfiniteTransition(label = "turn_pip_pulse")
    val pipScale by pulse.animateFloat(
        initialValue = 0.85f,
        targetValue = 1.22f,
        animationSpec = infiniteRepeatable(
            animation = tween(820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pip_scale"
    )

    val count = game.players.size
    val columns = when {
        count <= 2 -> 2
        count == 3 -> 3
        count == 4 -> 2
        else -> 3
    }
    val compactTier = when {
        count <= 2 -> 0
        count <= 4 -> 1
        else -> 2
    }

    val indexedPlayers = game.players.mapIndexed { idx, player -> idx to player }
    val rows = indexedPlayers.chunked(columns)
    val isBlitz = game.gameMode == GameMode.BLITZ

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp),
        verticalArrangement = Arrangement.spacedBy(if (compactTier == 0) 8.dp else 5.dp)
    ) {
        rows.forEach { rowItems ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(if (compactTier == 2) 5.dp else 7.dp)
            ) {
                rowItems.forEach { (idx, player) ->
                    val isTurn = idx == game.currentTurnIndex && game.winner == null
                    val progress = ChineseCheckersEngine.progressCount(game, player.corner)
                    val isMe = isNetworked && player.slot == localSlot
                    val arcane = game.arcane
                    val blitzUrgentSec = game.blitz?.urgentThresholdSeconds ?: BlitzMatchState.URGENT_THRESHOLD_SECONDS
                    val playerClockSec = if (isBlitz) {
                        blitzClocksBySlot[player.slot]
                            ?: game.blitz?.remainingFor(player.slot)
                            ?: (game.blitz?.initialClockSeconds ?: BlitzMatchState.INITIAL_CLOCK_SECONDS)
                    } else {
                        null
                    }
                    val bonusForThisPlayer = activeBlitzBonus?.takeIf { it.playerSlot == player.slot }
                    PlayerProgressCard(
                        player = player,
                        isTurn = isTurn,
                        isMe = isMe,
                        progress = progress,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        compactTier = compactTier,
                        pipScale = pipScale,
                        arcanePowers = arcane?.inventoryFor(player.slot).orEmpty(),
                        hasArcaneShield = arcane?.hasShield(player.slot) == true,
                        isArcaneSkipped = arcane?.isSkipped(player.slot) == true,
                        blitzClockSeconds = playerClockSec,
                        blitzUrgentThreshold = blitzUrgentSec,
                        blitzBonusSeconds = bonusForThisPlayer?.bonusSeconds,
                        modifier = Modifier.weight(1f)
                    )
                }
                repeat(columns - rowItems.size) {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun PlayerProgressCard(
    player: PlayerInfo,
    isTurn: Boolean,
    isMe: Boolean,
    progress: Int,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    compactTier: Int,
    pipScale: Float,
    arcanePowers: List<ArcanePower> = emptyList(),
    hasArcaneShield: Boolean = false,
    isArcaneSkipped: Boolean = false,
    blitzClockSeconds: Int? = null,
    blitzUrgentThreshold: Int = BlitzMatchState.URGENT_THRESHOLD_SECONDS,
    blitzBonusSeconds: Int? = null,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val palette = player.corner.marblePalette()
    val accent = palette.primary
    val isEliminated = player.isEliminated
    val isUrgentClock = blitzClockSeconds != null &&
        !isEliminated &&
        isTurn &&
        blitzClockSeconds < blitzUrgentThreshold
    val borderColor by animateColorAsState(
        targetValue = when {
            isUrgentClock -> Color(0xFFFF5252)
            isTurn -> ui.accentBright
            else -> ui.accent.copy(alpha = 0.20f)
        },
        animationSpec = tween(320),
        label = "player_card_border"
    )
    val cornerRadius = if (compactTier == 2) 12.dp else 14.dp
    val shape = RoundedCornerShape(cornerRadius)
    val horizPad = when (compactTier) {
        0 -> 10.dp
        1 -> 8.dp
        else -> 6.dp
    }
    val vertPad = when (compactTier) {
        0 -> 8.dp
        1 -> 5.5.dp
        else -> 4.5.dp
    }

    Column(
        modifier = modifier
            .alpha(if (isEliminated) 0.56f else 1f)
            .clip(shape)
            .background(
                if (isTurn && !isEliminated) Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.30f),
                        ui.bgCardBottom.copy(alpha = 0.94f)
                    )
                ) else Brush.verticalGradient(
                    listOf(
                        ui.bgCardTop.copy(alpha = 0.72f),
                        ui.bgCardDeep.copy(alpha = 0.92f)
                    )
                )
            )
            .border(
                width = if (isTurn && !isEliminated) 1.5.dp else 1.dp,
                color = if (isEliminated) ui.statusError.copy(alpha = 0.32f) else borderColor,
                shape = shape
            )
            .padding(horizontal = horizPad, vertical = vertPad)
            .testTag("player_progress_card_${player.slot}"),
        verticalArrangement = Arrangement.spacedBy(if (compactTier == 0) 6.dp else 4.dp)
    ) {
        val presenceColor = when (player.isOnline) {
            true -> ui.statusSuccess
            false -> ui.textSecondary.copy(alpha = 0.65f)
            null -> null
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactTier == 2) 4.dp else 6.dp)
        ) {
            Box {
                if (player.avatarId.isNotBlank() && !player.isBot) {
                    PlayerAvatarBadge(
                        avatar = PlayerAvatar.fromId(player.avatarId),
                        size = when (compactTier) {
                            0 -> 20.dp
                            1 -> 18.dp
                            else -> 16.dp
                        },
                        ringColor = accent
                    )
                } else {
                    PieceStylePreview(
                        style = pieceStyle,
                        corner = player.corner,
                        size = when (compactTier) {
                            0 -> 18.dp
                            1 -> 16.dp
                            else -> 14.dp
                        }
                    )
                }
                if (presenceColor != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .size(if (compactTier == 2) 6.5.dp else 7.5.dp)
                            .clip(CircleShape)
                            .background(presenceColor)
                            .border(1.2.dp, ui.bgCardDeep, CircleShape)
                            .testTag("player_presence_dot_${player.slot}")
                    )
                }
            }
            Text(
                text = if (isMe) "${player.name} (Tú)" else player.name,
                style = when (compactTier) {
                    0 -> MaterialTheme.typography.labelLarge
                    1 -> MaterialTheme.typography.labelMedium
                    else -> MaterialTheme.typography.labelSmall
                }.copy(
                    textDecoration = if (isEliminated) TextDecoration.LineThrough else TextDecoration.None
                ),
                fontWeight = if (isTurn && !isEliminated) FontWeight.Bold else FontWeight.Medium,
                color = if (isEliminated) ui.textSecondary else ui.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (compactTier == 0 && !isEliminated && player.isOnline != null && blitzClockSeconds == null) {
                Text(
                    text = if (player.isOnline) "En línea" else "Offline",
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 10.sp),
                    fontWeight = FontWeight.SemiBold,
                    color = if (player.isOnline) ui.statusSuccess else ui.textSecondary,
                    maxLines = 1
                )
            }
            if (isTurn && !isEliminated) {
                Box(
                    modifier = Modifier
                        .size(if (compactTier == 2) 6.dp else 7.dp)
                        .scale(pipScale)
                        .clip(CircleShape)
                        .background(if (isUrgentClock) Color(0xFFFF5252) else ui.accentBright)
                )
            }
        }

        if (isEliminated) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = if (player.isTimedOut) Icons.Rounded.TimerOff else Icons.Rounded.Flag,
                    contentDescription = null,
                    tint = ui.statusError,
                    modifier = Modifier.size(if (compactTier == 2) 11.dp else 13.dp)
                )
                Text(
                    text = when {
                        player.isTimedOut -> "Tiempo agotado"
                        compactTier == 2 -> "Retirado"
                        else -> "Se rindió · Retirado"
                    },
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactTier == 2) 9.5.sp else 10.5.sp
                    ),
                    fontWeight = FontWeight.SemiBold,
                    color = ui.statusError,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                if (compactTier <= 1) {
                    Row(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        for (slot in 1..10) {
                            val lit = slot <= progress
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(if (compactTier == 0) 6.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (lit) Brush.verticalGradient(
                                            listOf(palette.highlight, accent)
                                        ) else Brush.verticalGradient(
                                            listOf(Color.Black.copy(alpha = 0.55f), Color.White.copy(alpha = 0.06f))
                                        )
                                    )
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(5.dp)
                            .clip(CircleShape)
                            .background(Color.Black.copy(alpha = 0.52f))
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(fraction = (progress / 10f).coerceIn(0f, 1f))
                                .fillMaxHeight()
                                .clip(CircleShape)
                                .background(Brush.horizontalGradient(listOf(accent, palette.highlight)))
                        )
                    }
                }
                Text(
                    text = "$progress/10",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (compactTier == 2) 10.sp else 11.sp
                    ),
                    fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
                    color = if (isTurn) ui.accentBright else ui.textSecondary
                )
            }
            if (blitzClockSeconds != null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    BlitzClockPill(
                        seconds = blitzClockSeconds,
                        isActive = isTurn,
                        pulseScale = pipScale,
                        compact = compactTier >= 1,
                        urgentThresholdSeconds = blitzUrgentThreshold,
                        testTag = "blitz_player_clock_${player.slot}"
                    )
                    BlitzBonusFloatingTag(
                        bonusSeconds = blitzBonusSeconds,
                        compact = compactTier >= 1
                    )
                }
            }
            if (arcanePowers.isNotEmpty() || hasArcaneShield || isArcaneSkipped) {
                MiniArcaneInventoryRow(
                    powers = arcanePowers,
                    hasShield = hasArcaneShield,
                    isSkipped = isArcaneSkipped,
                    compactTier = compactTier
                )
            }
        }
    }
}

@Composable
fun BlitzClockPill(
    seconds: Int,
    isActive: Boolean,
    pulseScale: Float,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    urgentThresholdSeconds: Int = BlitzMatchState.URGENT_THRESHOLD_SECONDS,
    testTag: String = "blitz_clock_pill"
) {
    val ui = DamasTheme.palette
    val safeSec = seconds.coerceAtLeast(0)
    val isUrgent = safeSec < urgentThresholdSeconds
    val tint = when {
        isUrgent && isActive -> Color(0xFFFF5252)
        isUrgent -> Color(0xFFFF8A80)
        isActive -> BlitzGlowAmber
        else -> ui.textSecondary
    }
    val bgColor = when {
        isUrgent && isActive -> Color(0xFFFF5252).copy(alpha = 0.24f)
        isActive -> BlitzGlowAmber.copy(alpha = 0.16f)
        else -> ui.bgCardDeep.copy(alpha = 0.78f)
    }
    val borderColor = when {
        isUrgent && isActive -> Color(0xFFFF5252).copy(alpha = 0.95f)
        isUrgent -> Color(0xFFFF5252).copy(alpha = 0.50f)
        isActive -> BlitzGlowAmber.copy(alpha = 0.78f)
        else -> ui.accent.copy(alpha = 0.24f)
    }
    val scale = if (isUrgent && isActive) (0.95f + (pulseScale - 0.85f) * 0.26f) else 1f

    Surface(
        shape = CircleShape,
        color = bgColor,
        border = BorderStroke(if (isActive) 1.2.dp else 0.9.dp, borderColor),
        modifier = modifier
            .scale(scale)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 6.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.5.dp)
        ) {
            Icon(
                imageVector = if (isActive) Icons.Rounded.Bolt else Icons.Rounded.Timer,
                contentDescription = "Reloj Relámpago",
                tint = tint,
                modifier = Modifier.size(if (compact) 11.dp else 13.dp)
            )
            Text(
                text = BlitzEngine.formatClockMmSs(safeSec),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 10.sp else 11.5.sp,
                    fontWeight = if (isActive || isUrgent) FontWeight.ExtraBold else FontWeight.SemiBold,
                    letterSpacing = 0.5.sp
                ),
                color = when {
                    isUrgent -> Color(0xFFFFCDD2)
                    isActive -> Color(0xFFFFF3CD)
                    else -> ui.textPrimary.copy(alpha = 0.86f)
                },
                maxLines = 1
            )
        }
    }
}

@Composable
fun BlitzBonusFloatingTag(
    bonusSeconds: Int?,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val visible = bonusSeconds != null && bonusSeconds > 0
    val floatOffsetY by animateFloatAsState(
        targetValue = if (visible) -3f else 6f,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "blitz_bonus_float_y"
    )
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(340)),
        modifier = modifier
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF1B5E20).copy(alpha = 0.92f),
            border = BorderStroke(1.dp, Color(0xFF4ADE80)),
            modifier = Modifier
                .offset(y = floatOffsetY.dp)
                .testTag("blitz_bonus_popup")
        ) {
            Text(
                text = "+${bonusSeconds ?: 5}s",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (compact) 9.5.sp else 11.sp,
                    fontWeight = FontWeight.ExtraBold
                ),
                color = Color(0xFFB9F6CA),
                modifier = Modifier.padding(
                    horizontal = if (compact) 5.5.dp else 7.dp,
                    vertical = if (compact) 1.5.dp else 2.5.dp
                )
            )
        }
    }
}

@Composable
fun TurnStatusDock(
    game: GameState,
    isMyTurn: Boolean,
    matchEndedWithoutWinner: Boolean,
    selectedHole: HexCoord?,
    validMoves: Map<HexCoord, List<HexCoord>>,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    modifier: Modifier = Modifier,
    hasLocalSurrendered: Boolean = false,
    hasLocalTimedOut: Boolean = false,
    displayedArcaneSlot: Int = game.currentPlayer.slot,
    arcaneTargeting: ArcaneTargetingUiState? = null,
    onPowerSlotTapped: (ArcanePower) -> Unit = {},
    onCancelTargeting: () -> Unit = {},
    onShowResult: (() -> Unit)? = null,
    turnRemainingSeconds: Int? = null,
    blitzClocksBySlot: Map<Int, Int> = emptyMap(),
    activeBlitzBonus: BlitzBonusEvent? = null
) {
    val displayPlayer = game.winner ?: game.currentPlayer
    val active = game.currentPlayer
    val accent = displayPlayer.corner.marblePalette().primary
    val validCount = validMoves.size
    val isFinished = game.winner != null || matchEndedWithoutWinner
    val hasLocalEliminated = hasLocalSurrendered || hasLocalTimedOut
    val isPreviewing = !isFinished && !isMyTurn && !hasLocalEliminated && selectedHole != null
    val hasChainJump = !isFinished && selectedHole != null && validMoves.values.any { it.size > 2 }
    val isBlitzMode = game.gameMode == GameMode.BLITZ
    val blitzInitialSec = (game.blitz?.initialClockSeconds ?: BlitzMatchState.INITIAL_CLOCK_SECONDS).coerceAtLeast(1)
    val blitzUrgentSec = game.blitz?.urgentThresholdSeconds ?: BlitzMatchState.URGENT_THRESHOLD_SECONDS
    val activeBlitzSeconds = if (isBlitzMode) {
        (blitzClocksBySlot[active.slot]
            ?: game.blitz?.remainingFor(active.slot)
            ?: blitzInitialSec).coerceAtLeast(0)
    } else {
        null
    }
    val hasBlitzClock = isBlitzMode && !isFinished && activeBlitzSeconds != null
    val isBlitzUrgent = hasBlitzClock && (activeBlitzSeconds ?: 0) < blitzUrgentSec
    val hasTurnTimer = !isBlitzMode && game.turnTimerSeconds > 0 && !isFinished && turnRemainingSeconds != null
    val safeRemaining = (turnRemainingSeconds ?: game.turnTimerSeconds).coerceIn(0, game.turnTimerSeconds.coerceAtLeast(1))
    val isTimerUrgent = hasTurnTimer && safeRemaining <= 10

    val pulse = rememberInfiniteTransition(label = "dock_beacon_pulse")
    val beaconAlpha by pulse.animateFloat(
        initialValue = 0.22f,
        targetValue = 0.65f,
        animationSpec = infiniteRepeatable(
            animation = tween(950, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "beacon_alpha"
    )

    val headline = when {
        game.winner != null -> "¡${game.winner.name} ganó!"
        matchEndedWithoutWinner -> "Partida finalizada"
        active.isBot -> "${active.name} pensando..."
        isMyTurn -> "Turno de ${active.name}"
        else -> "Esperando a ${active.name}..."
    }
    val subline = when {
        isFinished -> "Jugada final marcada en el tablero · ${game.moveCount} jugadas"
        hasLocalTimedOut -> "Tiempo agotado · Observando la partida en curso"
        hasLocalSurrendered -> "Te rendiste · Observando la partida en curso"
        isPreviewing && validCount > 0 -> "Vista previa: $validCount movimiento(s) · Espera tu turno"
        isPreviewing -> "Vista previa: canica bloqueada por ahora"
        active.isBot -> "Calculando jugada · Toca tus fichas para ver movimientos"
        !isMyTurn && active.isOnline == true -> "En línea ahora · Toca tus fichas para ver movimientos"
        !isMyTurn && active.isOnline == false -> "Sin conexión por ahora · Toca tus fichas para ver movimientos"
        !isMyTurn -> "Puedes tocar tus fichas para ver tus movimientos"
        isBlitzMode && hasChainJump -> "$validCount destino(s) · Encadena saltos hacia tu meta (+5s c/u)"
        hasChainJump -> "$validCount destino(s) · Toca el halo dorado para encadenar saltos"
        selectedHole != null && validCount > 0 -> "$validCount destino(s) disponibles en el tablero"
        selectedHole != null -> "Canica bloqueada, elige otra"
        isBlitzMode -> "Relámpago · Salta hacia tu meta para ganar +5s (máx +15s)"
        else -> "Toca tus fichas ${active.corner.labelEs.lowercase()} para avanzar o saltar"
    }
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(20.dp)
    val showArcaneDock = game.gameMode == GameMode.ARCANE &&
        game.arcane != null &&
        !isFinished &&
        !hasLocalEliminated

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = if (isMyTurn || isFinished) 0.24f else 0.14f),
                        ui.bgCardBottom.copy(alpha = 0.94f),
                        ui.bgCardDeep.copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = if (isMyTurn || isFinished) 1.4.dp else 1.dp,
                color = if (isMyTurn || isFinished) ui.accentBright.copy(alpha = 0.72f)
                else ui.accent.copy(alpha = 0.24f),
                shape = shape
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(
                    if ((isMyTurn && !isFinished) || game.winner != null) {
                        Brush.radialGradient(
                            listOf(accent.copy(alpha = beaconAlpha), Color.Transparent)
                        )
                    } else {
                        Brush.radialGradient(listOf(Color.Transparent, Color.Transparent))
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            PieceStylePreview(
                style = pieceStyle,
                corner = displayPlayer.corner,
                size = 30.dp
            )
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = headline,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                if (isPreviewing) {
                    Surface(
                        shape = CircleShape,
                        color = boardTheme.filigreeAccent.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, boardTheme.filigreeBright.copy(alpha = 0.65f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Visibility,
                                contentDescription = null,
                                tint = boardTheme.filigreeBright,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Previa",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = boardTheme.filigreeBright
                            )
                        }
                    }
                } else if (!isFinished && !isMyTurn && active.isOnline != null) {
                    val onlineColor = if (active.isOnline) ui.statusSuccess else ui.textSecondary
                    Surface(
                        shape = CircleShape,
                        color = onlineColor.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, onlineColor.copy(alpha = 0.55f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .clip(CircleShape)
                                    .background(onlineColor)
                            )
                            Text(
                                text = if (active.isOnline) "En línea" else "Offline",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = onlineColor
                            )
                        }
                    }
                } else if (hasChainJump) {
                    Surface(
                        shape = CircleShape,
                        color = boardTheme.jumpHintColor.copy(alpha = 0.20f),
                        border = BorderStroke(1.dp, boardTheme.jumpHintColor.copy(alpha = 0.75f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Bolt,
                                contentDescription = null,
                                tint = boardTheme.jumpHintColor,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "Salto",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = boardTheme.jumpHintColor
                            )
                        }
                    }
                }
            }
            Text(
                text = subline,
                style = MaterialTheme.typography.bodySmall,
                color = ui.textSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isFinished && onShowResult != null) {
            Surface(
                shape = CircleShape,
                color = ui.accent,
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(CircleShape)
                    .clickable(onClick = onShowResult)
                    .testTag("inspect_show_result_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = ui.onAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Resultado",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = ui.onAccent
                    )
                }
            }
        } else if (hasBlitzClock) {
            val dockBlitzSec = activeBlitzSeconds ?: blitzInitialSec
            val dockPulseScale = 0.85f + ((beaconAlpha - 0.22f) / 0.43f) * 0.37f
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                BlitzClockPill(
                    seconds = dockBlitzSec,
                    isActive = true,
                    pulseScale = dockPulseScale,
                    compact = false,
                    urgentThresholdSeconds = blitzUrgentSec,
                    testTag = "blitz_dock_clock_badge"
                )
                BlitzBonusFloatingTag(
                    bonusSeconds = activeBlitzBonus?.bonusSeconds,
                    compact = true
                )
            }
        } else if (hasTurnTimer) {
            val mins = safeRemaining / 60
            val secs = safeRemaining % 60
            val formattedTime = "$mins:${secs.toString().padStart(2, '0')}"
            val timerTint = if (isTimerUrgent) Color(0xFFFF5252) else Color(0xFFFFCA28)
            val timerScale = if (isTimerUrgent) (0.96f + (beaconAlpha - 0.22f) * 0.22f) else 1f
            Surface(
                shape = CircleShape,
                color = timerTint.copy(alpha = if (isTimerUrgent) (0.20f + beaconAlpha * 0.20f) else 0.16f),
                border = BorderStroke(
                    width = if (isTimerUrgent) 1.5.dp else 1.1.dp,
                    color = timerTint.copy(alpha = if (isTimerUrgent) 0.95f else 0.65f)
                ),
                modifier = Modifier
                    .scale(timerScale)
                    .testTag("turn_timer_countdown_badge")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Timer,
                        contentDescription = "Tiempo restante del turno",
                        tint = timerTint,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = formattedTime,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = if (isTimerUrgent) Color(0xFFFFCDD2) else Color(0xFFFFF3E0)
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = ui.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.38f))
            ) {
                Text(
                    text = "#${game.moveCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = ui.accentBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
    if (hasBlitzClock) {
        val targetFraction = ((activeBlitzSeconds ?: 0).toFloat() / blitzInitialSec.toFloat()).coerceIn(0f, 1f)
        val animatedFraction by animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "blitz_clock_bar_fraction"
        )
        val barColors = if (isBlitzUrgent) {
            listOf(Color(0xFFFF5252), Color(0xFFFF8A65))
        } else {
            listOf(BlitzGlowOrange, BlitzGlowAmber)
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .testTag("blitz_clock_progress_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(barColors))
            )
        }
    } else if (hasTurnTimer) {
        val targetFraction = (safeRemaining.toFloat() / game.turnTimerSeconds.toFloat()).coerceIn(0f, 1f)
        val animatedFraction by animateFloatAsState(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
            label = "turn_timer_bar_fraction"
        )
        val barColors = if (isTimerUrgent) {
            listOf(Color(0xFFFF5252), Color(0xFFFFAB40))
        } else {
            listOf(ui.accent, Color(0xFFFFD54F))
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(4.5.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.45f))
                .testTag("turn_timer_progress_bar")
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = animatedFraction)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(Brush.horizontalGradient(barColors))
            )
        }
    }
    if (showArcaneDock && game.arcane != null) {
        ArcanePowerDockRow(
            arcaneState = game.arcane,
            displayedSlot = displayedArcaneSlot,
            canCastNow = isMyTurn && displayedArcaneSlot == game.currentPlayer.slot,
            targetingState = arcaneTargeting,
            onPowerSlotTapped = onPowerSlotTapped,
            onCancelTargeting = onCancelTargeting
        )
    }
    }
}
