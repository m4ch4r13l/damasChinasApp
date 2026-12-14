package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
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
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Public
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AnimationSpeed
import com.example.game.ChineseCheckersEngine
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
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
    modifier: Modifier = Modifier
) {
    val (modeLabel, modeIcon) = when (sessionMode) {
        SessionMode.LOCAL -> "Mesa Local" to Icons.Rounded.Groups
        SessionMode.ONLINE_CLOUD -> (if (!roomCodeBadge.isNullOrBlank()) "Online · $roomCodeBadge" else "Online") to Icons.Rounded.Public
        SessionMode.WIFI_HOST -> "Servidor Wi-Fi" to Icons.Rounded.Hub
        SessionMode.WIFI_CLIENT -> "Wi-Fi" to Icons.Rounded.Hub
        SessionMode.BT_HOST -> "Sala Bluetooth" to Icons.Rounded.Bluetooth
        SessionMode.BT_CLIENT -> "Bluetooth" to Icons.Rounded.Bluetooth
    }

    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        HudCircleAction(
            onClick = onBackClick,
            tag = "game_back_button"
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.cd_back),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp)
            )
        }

        Surface(
            shape = CircleShape,
            color = Color(0xFF221712).copy(alpha = 0.88f),
            border = BorderStroke(1.dp, boardTheme.filigreeAccent.copy(alpha = 0.36f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = modeIcon,
                    contentDescription = null,
                    tint = boardTheme.filigreeBright,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = modeLabel,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(modifier = Modifier.weight(1f))

        if (sessionMode == SessionMode.LOCAL) {
            HudCircleAction(
                onClick = onUndoClick,
                enabled = canUndo,
                tag = "game_undo_button"
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.Undo,
                    contentDescription = stringResource(R.string.cd_undo),
                    tint = if (canUndo) MaterialTheme.colorScheme.onBackground
                    else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.35f),
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        HudCircleAction(
            onClick = onToggleThemePicker,
            highlighted = isThemePickerOpen,
            accentColor = boardTheme.filigreeBright,
            tag = "game_theme_button"
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Rounded.Palette,
                    contentDescription = stringResource(R.string.cd_board_style),
                    tint = if (isThemePickerOpen) boardTheme.filigreeBright else MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.size(20.dp)
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(boardTheme.previewSwatch)
                        .border(1.dp, boardTheme.filigreeBright, CircleShape)
                )
            }
        }

        if (showEndMatchAction) {
            HudCircleAction(
                onClick = onEndMatchClick,
                accentColor = MaterialTheme.colorScheme.error,
                tag = "game_end_match_button"
            ) {
                Icon(
                    imageVector = Icons.Rounded.Flag,
                    contentDescription = stringResource(R.string.cd_end_match),
                    tint = Color(0xFFFF8A80),
                    modifier = Modifier.size(19.dp)
                )
            }
        }

        HudCircleAction(
            onClick = onRotateClick,
            tag = "game_rotate_button"
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                contentDescription = stringResource(R.string.cd_rotate_board),
                tint = MaterialTheme.colorScheme.onBackground,
                modifier = Modifier.size(20.dp)
            )
        }

        HudCircleAction(
            onClick = onRulesClick,
            tag = "game_rules_button"
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                contentDescription = stringResource(R.string.cd_rules),
                tint = boardTheme.filigreeBright,
                modifier = Modifier.size(20.dp)
            )
        }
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
    onSelectTheme: (BoardVisualTheme) -> Unit,
    onSelectPieceStyle: (PieceStyle) -> Unit,
    onToggleSound: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = expandVertically(animationSpec = tween(220)) + fadeIn(animationSpec = tween(180)),
        exit = shrinkVertically(animationSpec = tween(180)) + fadeOut(animationSpec = tween(140)),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = Color(0xFF1D1410).copy(alpha = 0.96f),
            border = BorderStroke(1.dp, selectedTheme.filigreeAccent.copy(alpha = 0.45f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 9.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                // Row 1: Board Material
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BoardVisualTheme.entries.forEach { theme ->
                        val isSelected = theme == selectedTheme
                        val pillShape = RoundedCornerShape(12.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(
                                    if (isSelected) Brush.horizontalGradient(
                                        listOf(
                                            theme.filigreeAccent.copy(alpha = 0.24f),
                                            theme.plinthMid.copy(alpha = 0.85f)
                                        )
                                    ) else Brush.horizontalGradient(
                                        listOf(Color(0xFF281C16), Color(0xFF201611))
                                    )
                                )
                                .border(
                                    width = if (isSelected) 1.3.dp else 1.dp,
                                    color = if (isSelected) theme.filigreeBright else Color.White.copy(alpha = 0.10f),
                                    shape = pillShape
                                )
                                .clickable { onSelectTheme(theme) }
                                .padding(horizontal = 7.dp, vertical = 7.dp)
                                .testTag("board_theme_${theme.name.lowercase()}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(14.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            listOf(theme.surfaceLight, theme.previewSwatch, theme.plinthBottom)
                                        )
                                    )
                                    .border(1.1.dp, theme.filigreeBright, CircleShape)
                            )
                            Text(
                                text = theme.labelEs,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) theme.filigreeBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Row 2: Piece Style
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    PieceStyle.entries.forEach { style ->
                        val isSelected = style == selectedPieceStyle
                        val pillShape = RoundedCornerShape(11.dp)
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .clip(pillShape)
                                .background(
                                    if (isSelected) selectedTheme.filigreeAccent.copy(alpha = 0.22f)
                                    else Color(0xFF241914)
                                )
                                .border(
                                    width = if (isSelected) 1.2.dp else 1.dp,
                                    color = if (isSelected) selectedTheme.filigreeBright else Color.White.copy(alpha = 0.08f),
                                    shape = pillShape
                                )
                                .clickable { onSelectPieceStyle(style) }
                                .padding(horizontal = 4.dp, vertical = 6.dp)
                                .testTag("piece_style_${style.wireValue}"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally)
                        ) {
                            PieceStylePreview(
                                style = style,
                                corner = StarCorner.BOTTOM,
                                size = 16.dp
                            )
                            Text(
                                text = style.labelEs,
                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.sp),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) selectedTheme.filigreeBright else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Row 3: Quick Sound Toggle + Animation/Audio Game Settings shortcut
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
                                if (soundEnabled) selectedTheme.filigreeAccent.copy(alpha = 0.18f)
                                else Color(0xFF241914)
                            )
                            .border(
                                width = 1.dp,
                                color = if (soundEnabled) selectedTheme.filigreeBright.copy(alpha = 0.7f)
                                else Color.White.copy(alpha = 0.10f),
                                shape = soundPillShape
                            )
                            .clickable(onClick = onToggleSound)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("game_quick_sound_toggle"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) Icons.AutoMirrored.Rounded.VolumeUp else Icons.AutoMirrored.Rounded.VolumeOff,
                            contentDescription = if (soundEnabled) "Silenciar sonidos" else "Activar sonidos",
                            tint = if (soundEnabled) selectedTheme.filigreeBright else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = if (soundEnabled) "Sonido" else "Silencio",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = if (soundEnabled) selectedTheme.filigreeBright else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .clip(soundPillShape)
                            .background(Color(0xFF281C16))
                            .border(1.dp, selectedTheme.filigreeAccent.copy(alpha = 0.35f), soundPillShape)
                            .clickable(onClick = onOpenSettings)
                            .padding(horizontal = 10.dp, vertical = 7.dp)
                            .testTag("game_open_settings_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = selectedTheme.filigreeBright,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = if (animationsEnabled) "Ajustes · Anim. ${animationSpeed.labelEs}"
                            else "Ajustes · Sin animación",
                            style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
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
    accentColor: Color = BrassGoldBright,
    content: @Composable () -> Unit
) {
    Surface(
        shape = CircleShape,
        color = if (highlighted) accentColor.copy(alpha = 0.18f) else Color(0xFF221712).copy(alpha = 0.88f),
        border = BorderStroke(
            width = if (highlighted) 1.4.dp else 1.dp,
            color = if (highlighted) accentColor else BrassGold.copy(alpha = if (enabled) 0.28f else 0.10f)
        ),
        modifier = Modifier.size(44.dp)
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
    modifier: Modifier = Modifier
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
                    PlayerProgressCard(
                        player = player,
                        isTurn = isTurn,
                        isMe = isMe,
                        progress = progress,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        compactTier = compactTier,
                        pipScale = pipScale,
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
    modifier: Modifier = Modifier
) {
    val palette = player.corner.marblePalette()
    val accent = palette.primary
    val borderColor by animateColorAsState(
        targetValue = if (isTurn) boardTheme.filigreeBright else BrassGold.copy(alpha = 0.18f),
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
            .clip(shape)
            .background(
                if (isTurn) Brush.verticalGradient(
                    listOf(
                        accent.copy(alpha = 0.30f),
                        Color(0xFF231711).copy(alpha = 0.94f)
                    )
                ) else Brush.verticalGradient(
                    listOf(
                        Color(0xFF211611).copy(alpha = 0.86f),
                        Color(0xFF170F0B).copy(alpha = 0.90f)
                    )
                )
            )
            .border(
                width = if (isTurn) 1.5.dp else 1.dp,
                color = borderColor,
                shape = shape
            )
            .padding(horizontal = horizPad, vertical = vertPad)
            .testTag("player_progress_card_${player.slot}"),
        verticalArrangement = Arrangement.spacedBy(if (compactTier == 0) 6.dp else 4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(if (compactTier == 2) 4.dp else 6.dp)
        ) {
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
            Text(
                text = if (isMe) "${player.name} (Tú)" else player.name,
                style = when (compactTier) {
                    0 -> MaterialTheme.typography.labelLarge
                    1 -> MaterialTheme.typography.labelMedium
                    else -> MaterialTheme.typography.labelSmall
                },
                fontWeight = if (isTurn) FontWeight.Bold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (isTurn) {
                Box(
                    modifier = Modifier
                        .size(if (compactTier == 2) 6.dp else 7.dp)
                        .scale(pipScale)
                        .clip(CircleShape)
                        .background(boardTheme.filigreeBright)
                )
            }
        }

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
                color = if (isTurn) boardTheme.filigreeBright else MaterialTheme.colorScheme.onSurfaceVariant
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
    onShowResult: (() -> Unit)? = null
) {
    val displayPlayer = game.winner ?: game.currentPlayer
    val active = game.currentPlayer
    val accent = displayPlayer.corner.marblePalette().primary
    val validCount = validMoves.size
    val isFinished = game.winner != null || matchEndedWithoutWinner
    val isPreviewing = !isFinished && !isMyTurn && selectedHole != null
    val hasChainJump = !isFinished && selectedHole != null && validMoves.values.any { it.size > 2 }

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
        isPreviewing && validCount > 0 -> "Vista previa: $validCount movimiento(s) · Espera tu turno"
        isPreviewing -> "Vista previa: canica bloqueada por ahora"
        active.isBot -> "Calculando jugada · Toca tus fichas para ver movimientos"
        !isMyTurn -> "Puedes tocar tus fichas para ver tus movimientos"
        hasChainJump -> "$validCount destino(s) · Toca el halo dorado para encadenar saltos"
        selectedHole != null && validCount > 0 -> "$validCount destino(s) disponibles en el tablero"
        selectedHole != null -> "Canica bloqueada, elige otra"
        else -> "Toca tus fichas ${active.corner.labelEs.lowercase()} para avanzar o saltar"
    }
    val shape = RoundedCornerShape(20.dp)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(
                        accent.copy(alpha = if (isMyTurn || isFinished) 0.24f else 0.14f),
                        Color(0xFF211610).copy(alpha = 0.94f),
                        Color(0xFF170F0B).copy(alpha = 0.96f)
                    )
                )
            )
            .border(
                width = if (isMyTurn || isFinished) 1.4.dp else 1.dp,
                color = if (isMyTurn || isFinished) boardTheme.filigreeBright.copy(alpha = 0.72f)
                else boardTheme.filigreeAccent.copy(alpha = 0.22f),
                shape = shape
            )
            .padding(horizontal = 13.dp, vertical = 10.dp),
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
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isFinished && onShowResult != null) {
            Surface(
                shape = CircleShape,
                color = BrassGold,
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
                        tint = EspressoDark,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "Resultado",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = EspressoDark
                    )
                }
            }
        } else {
            Surface(
                shape = CircleShape,
                color = boardTheme.filigreeAccent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, boardTheme.filigreeAccent.copy(alpha = 0.38f))
            ) {
                Text(
                    text = "#${game.moveCount}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = boardTheme.filigreeBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                )
            }
        }
    }
}
