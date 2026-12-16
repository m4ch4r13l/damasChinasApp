package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RotateRight
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.AnimationSpeed
import com.example.game.MatchReplayEngine
import com.example.game.MatchReplaySession
import com.example.game.PieceStyle
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.ChineseCheckersBoardCanvas
import com.example.ui.components.MarbleDot
import com.example.ui.components.ScreenTopHeader
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.AnimatingMarble
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Chess.com-style Flat Design Match Replay Player (Modo Repetición).
 * Reconstructs board states locally from `initialBoardState` + `moveHistory` with zero network reads.
 */
@Composable
fun ReplayScreen(
    session: MatchReplaySession,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    animationsEnabled: Boolean,
    animationSpeed: AnimationSpeed,
    onHopLanded: (Int) -> Unit = {},
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ui = DamasTheme.palette
    val totalSteps = session.totalSteps

    var currentStep by remember(session) { mutableIntStateOf(0) }
    var isPlaying by remember(session) { mutableStateOf(false) }
    var rotationDegrees by remember(session) { mutableFloatStateOf(session.initialRotationDegrees) }
    var animSeq by remember(session) { mutableIntStateOf(0) }
    var animatingMarble by remember(session) { mutableStateOf<AnimatingMarble?>(null) }

    val displayedState = remember(session, currentStep) {
        MatchReplayEngine.buildGameStateAtStep(session, currentStep)
    }

    val stepForwardWithAnimation: (Int) -> Unit = { targetStep ->
        val clamped = targetStep.coerceIn(0, totalSteps)
        if (clamped > currentStep && clamped == currentStep + 1) {
            val moveEntry = session.moves.getOrNull(clamped - 1)
            val path = moveEntry?.pathCoords.orEmpty()
            val movingCorner = MatchReplayEngine.movingCornerForStep(session, clamped)
            if (animationsEnabled && movingCorner != null && path.size >= 2) {
                val id = ++animSeq
                animatingMarble = AnimatingMarble(
                    corner = movingCorner,
                    path = path,
                    moveId = id
                )
            } else {
                animatingMarble = null
            }
        } else {
            animatingMarble = null
        }
        currentStep = clamped
    }

    // Auto-play every 0.8s (waiting gracefully if a multi-hop chain needs extra animation time)
    LaunchedEffect(isPlaying, currentStep, totalSteps) {
        if (!isPlaying) return@LaunchedEffect
        if (currentStep >= totalSteps) {
            isPlaying = false
            return@LaunchedEffect
        }
        val activeHops = (animatingMarble?.path?.size?.minus(1) ?: 0).coerceAtLeast(0)
        val waitMs = if (animationsEnabled && activeHops > 1) {
            maxOf(800L, animationSpeed.totalDurationMs(activeHops))
        } else {
            800L
        }
        delay(waitMs)
        if (isPlaying && currentStep < totalSteps) {
            stepForwardWithAnimation(currentStep + 1)
        } else {
            isPlaying = false
        }
    }

    val currentMoveEntry = remember(session, currentStep) {
        if (currentStep in 1..totalSteps) session.moves[currentStep - 1] else null
    }
    val activeMover = remember(session, currentMoveEntry) {
        currentMoveEntry?.let { entry -> session.players.getOrNull(entry.playerIndex) }
    }
    val hopCount = remember(currentMoveEntry) {
        ((currentMoveEntry?.pathIndices?.size ?: 0) - 1).coerceAtLeast(0)
    }

    val controlsPanel: @Composable (Modifier) -> Unit = { panelMod ->
        ReplayBottomControlsBar(
            currentStep = currentStep,
            totalSteps = totalSteps,
            isPlaying = isPlaying,
            moverName = activeMover?.name,
            moverCorner = activeMover?.corner,
            hopCount = hopCount,
            onSeek = { target ->
                isPlaying = false
                animatingMarble = null
                currentStep = target.coerceIn(0, totalSteps)
            },
            onGoStart = {
                isPlaying = false
                animatingMarble = null
                currentStep = 0
            },
            onStepBack = {
                isPlaying = false
                animatingMarble = null
                currentStep = (currentStep - 1).coerceAtLeast(0)
            },
            onTogglePlay = {
                if (totalSteps == 0) return@ReplayBottomControlsBar
                if (isPlaying) {
                    isPlaying = false
                } else {
                    if (currentStep >= totalSteps) {
                        animatingMarble = null
                        currentStep = 0
                    }
                    isPlaying = true
                }
            },
            onStepForward = {
                isPlaying = false
                if (currentStep < totalSteps) {
                    stepForwardWithAnimation(currentStep + 1)
                }
            },
            onGoEnd = {
                isPlaying = false
                animatingMarble = null
                currentStep = totalSteps
            },
            modifier = panelMod
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(ui.bgApp)
    ) {
        ScreenTopHeader(
            title = session.title,
            subtitle = session.subtitle,
            onBack = onBack,
            trailing = {
                IconButton(
                    onClick = { rotationDegrees = (rotationDegrees + 60f) % 360f },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("replay_rotate_board_button")
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(ui.bgCardBottom)
                            .border(1.dp, ui.borderSubtle, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RotateRight,
                            contentDescription = "Girar tablero",
                            tint = ui.textPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        )

        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            val isWideLandscape = maxWidth > maxHeight && maxWidth >= 680.dp
            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ChineseCheckersBoardCanvas(
                        gameState = displayedState,
                        selectedHole = null,
                        validMoves = emptyMap(),
                        rotationDegrees = rotationDegrees,
                        animatingMarble = animatingMarble,
                        onHoleTapped = {},
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        animationsEnabled = animationsEnabled,
                        animationSpeed = animationSpeed,
                        onHopLanded = onHopLanded,
                        onAnimationFinished = { finishedId ->
                            if (animatingMarble?.moveId == finishedId) {
                                animatingMarble = null
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    )
                    controlsPanel(
                        Modifier
                            .width(320.dp)
                            .padding(vertical = 8.dp)
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    ChineseCheckersBoardCanvas(
                        gameState = displayedState,
                        selectedHole = null,
                        validMoves = emptyMap(),
                        rotationDegrees = rotationDegrees,
                        animatingMarble = animatingMarble,
                        onHoleTapped = {},
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        animationsEnabled = animationsEnabled,
                        animationSpeed = animationSpeed,
                        onHopLanded = onHopLanded,
                        onAnimationFinished = { finishedId ->
                            if (animatingMarble?.moveId == finishedId) {
                                animatingMarble = null
                            }
                        },
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    controlsPanel(
                        Modifier
                            .widthIn(max = 600.dp)
                            .fillMaxWidth()
                    )
                }
            }
        }
    }
}

@Composable
private fun ReplayBottomControlsBar(
    currentStep: Int,
    totalSteps: Int,
    isPlaying: Boolean,
    moverName: String?,
    moverCorner: com.example.game.StarCorner?,
    hopCount: Int,
    onSeek: (Int) -> Unit,
    onGoStart: () -> Unit,
    onStepBack: () -> Unit,
    onTogglePlay: () -> Unit,
    onStepForward: () -> Unit,
    onGoEnd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(22.dp)

    Surface(
        modifier = modifier.testTag("replay_controls_bar"),
        shape = shape,
        color = ui.bgCardBottom,
        border = BorderStroke(1.dp, ui.borderSubtle),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Jugada $currentStep / $totalSteps",
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                    color = ui.textPrimary,
                    modifier = Modifier.testTag("replay_step_counter")
                )
                if (moverName != null && moverCorner != null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(ui.bgCardDeep)
                            .border(1.dp, ui.borderSubtle, RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        MarbleDot(corner = moverCorner, size = 12.dp)
                        Text(
                            text = if (hopCount >= 2) "$moverName · x$hopCount" else moverName,
                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = ui.textSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                } else {
                    Text(
                        text = if (totalSteps == 0) "Sin jugadas" else "Posición inicial",
                        style = MaterialTheme.typography.labelMedium,
                        color = ui.textSecondary
                    )
                }
            }

            Slider(
                value = currentStep.toFloat(),
                onValueChange = { raw -> onSeek(raw.roundToInt()) },
                valueRange = 0f..totalSteps.coerceAtLeast(1).toFloat(),
                enabled = totalSteps > 0,
                colors = SliderDefaults.colors(
                    thumbColor = ui.accent,
                    activeTrackColor = ui.accent,
                    inactiveTrackColor = ui.borderSubtle,
                    disabledThumbColor = ui.textMuted,
                    disabledActiveTrackColor = ui.borderSubtle,
                    disabledInactiveTrackColor = ui.borderSubtle
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("replay_slider")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                ReplayFlatControlButton(
                    icon = Icons.Rounded.SkipPrevious,
                    contentDescription = "Ir al inicio",
                    enabled = currentStep > 0,
                    isPrimary = false,
                    onClick = onGoStart,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("replay_start_button")
                )
                ReplayFlatControlButton(
                    icon = Icons.Rounded.ChevronLeft,
                    contentDescription = "Jugada anterior",
                    enabled = currentStep > 0,
                    isPrimary = false,
                    onClick = onStepBack,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("replay_prev_button")
                )
                ReplayFlatControlButton(
                    icon = if (isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                    contentDescription = if (isPlaying) "Pausar repetición" else "Reproducir automáticamente",
                    enabled = totalSteps > 0,
                    isPrimary = true,
                    onClick = onTogglePlay,
                    modifier = Modifier
                        .weight(1.25f)
                        .testTag("replay_play_pause_button")
                )
                ReplayFlatControlButton(
                    icon = Icons.Rounded.ChevronRight,
                    contentDescription = "Siguiente jugada",
                    enabled = currentStep < totalSteps,
                    isPrimary = false,
                    onClick = onStepForward,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("replay_next_button")
                )
                ReplayFlatControlButton(
                    icon = Icons.Rounded.SkipNext,
                    contentDescription = "Ir al final",
                    enabled = currentStep < totalSteps,
                    isPrimary = false,
                    onClick = onGoEnd,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("replay_end_button")
                )
            }
        }
    }
}

@Composable
private fun ReplayFlatControlButton(
    icon: ImageVector,
    contentDescription: String,
    enabled: Boolean,
    isPrimary: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(14.dp)
    val bgColor = when {
        isPrimary && enabled -> ui.accent
        isPrimary -> ui.bgCardDeep
        else -> ui.bgCardDeep
    }
    val borderColor = when {
        isPrimary && enabled -> ui.accent
        else -> ui.borderSubtle
    }
    val iconTint = when {
        !enabled -> ui.textMuted
        isPrimary -> ui.onAccent
        else -> ui.textPrimary
    }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(shape)
            .background(bgColor)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = iconTint,
            modifier = Modifier.size(if (isPrimary) 26.dp else 22.dp)
        )
    }
}
