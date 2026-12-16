package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.animation.fadeOut
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.TimerOff
import androidx.compose.material.icons.rounded.Visibility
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import android.os.Build
import androidx.compose.ui.draw.blur
import androidx.compose.runtime.LaunchedEffect
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.ArcaneEngine
import com.example.game.ArcanePower
import com.example.game.ArcanePowerTarget
import com.example.game.ArcaneTargetingKind
import com.example.game.BlitzBonusEvent
import com.example.game.BlitzMatchState
import com.example.game.GameMode
import com.example.game.HexCoord
import com.example.game.PieceStyle
import com.example.ui.components.AppearanceCustomizerModal
import com.example.ui.components.ArcaneAnnouncementBanner
import com.example.ui.components.ArcaneGlowViolet
import com.example.ui.components.ArcanePowerDetailModal
import com.example.ui.components.ArcaneTargetingUiState
import com.example.ui.components.BoardShareHelper
import com.example.ui.components.BoardThemePickerBar
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.ChineseCheckersBoardCanvas
import com.example.ui.components.GameTopActionBar
import com.example.ui.components.PieceStylePreview
import com.example.ui.components.PlayersProgressStrip
import com.example.ui.components.TurnStatusDock
import com.example.ui.components.marblePalette
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.DamasUiState
import com.example.viewmodel.SessionMode
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun GameScreen(
    state: DamasUiState,
    onHoleTapped: (HexCoord) -> Unit,
    onRotateBoard: () -> Unit,
    onUndoMove: () -> Unit,
    onOpenRules: () -> Unit,
    onRematch: () -> Unit,
    onExitToHome: () -> Unit,
    modifier: Modifier = Modifier,
    roomCodeBadge: String? = null,
    onSurrenderMatch: () -> Unit = {},
    onTerminateMatch: () -> Unit = {},
    onCastArcanePower: (ArcanePower, ArcanePowerTarget) -> Unit = { _, _ -> },
    onPlayArcaneEventSound: () -> Unit = {},
    uiTheme: AppUiTheme = state.uiTheme,
    boardTheme: BoardVisualTheme = state.boardTheme,
    pieceStyle: PieceStyle = state.pieceStyle,
    animationsEnabled: Boolean = state.animationsEnabled,
    animationSpeed: AnimationSpeed = state.animationSpeed,
    soundEnabled: Boolean = state.soundEnabled,
    onSelectUiTheme: (AppUiTheme) -> Unit = {},
    onSelectBoardTheme: (BoardVisualTheme) -> Unit = {},
    onSelectPieceStyle: (PieceStyle) -> Unit = {},
    onToggleSound: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onHopLanded: (Int) -> Unit = {},
    onAnimationFinished: (Int) -> Unit = {},
    showChatAction: Boolean = false,
    unreadChatCount: Int = 0,
    onOpenChat: () -> Unit = {},
    turnRemainingSeconds: Int? = null,
    timeoutNotice: String? = null,
    blitzClocksBySlot: Map<Int, Int> = emptyMap(),
    onOpenReplay: (() -> Unit)? = null
) {
    val game = state.gameState ?: return
    val ui = DamasTheme.palette
    val isMatchOver = game.winner != null || state.matchEndedWithoutWinner
    val isMultiplayer = state.sessionMode != SessionMode.LOCAL

    var showMatchOptionsDialog by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAppearanceModal by remember { mutableStateOf(false) }
    var isInspectingFinalBoard by remember(isMatchOver) { mutableStateOf(false) }
    var inspectedArcanePower by remember { mutableStateOf<ArcanePower?>(null) }
    var arcaneTargeting by remember { mutableStateOf<ArcaneTargetingUiState?>(null) }
    var showArcaneBanner by remember { mutableStateOf(false) }
    var lastShownArcaneSeq by remember { mutableStateOf(game.arcane?.lastEvent?.seq ?: 0) }

    val activeAccent by animateColorAsState(
        targetValue = (game.winner ?: game.currentPlayer).corner.marblePalette().primary,
        animationSpec = tween(durationMillis = 650),
        label = "ambient_turn_glow"
    )
    val ambientWashColor by animateColorAsState(
        targetValue = boardTheme.plinthBottom,
        animationSpec = tween(durationMillis = 450),
        label = "ambient_theme_wash"
    )

    BackHandler {
        when {
            arcaneTargeting != null -> arcaneTargeting = null
            isMatchOver && isInspectingFinalBoard -> isInspectingFinalBoard = false
            isMatchOver -> onExitToHome()
            else -> showMatchOptionsDialog = true
        }
    }

    val localPlayer = game.players.firstOrNull { it.slot == state.localSlot }
    val hasLocalSurrendered = isMultiplayer && (localPlayer?.isSurrendered == true)
    val hasLocalTimedOut = isMultiplayer && (localPlayer?.isTimedOut == true)
    val hasLocalEliminated = hasLocalSurrendered || hasLocalTimedOut
    val activeHumanCount = game.players.count { !it.isBot && !it.isEliminated }
    val willContinueOnSurrender = activeHumanCount >= 3

    val isMyTurn = when {
        isMatchOver -> false
        hasLocalEliminated -> false
        game.currentPlayer.isBot || game.currentPlayer.isEliminated -> false
        state.sessionMode == SessionMode.LOCAL -> true
        else -> game.currentPlayer.slot == state.localSlot
    }
    val isPreviewOnly = !isMyTurn && state.selectedHole != null
    val showVictoryOverlay = isMatchOver && !isInspectingFinalBoard && state.animatingMarble == null

    val displayedArcaneSlot = remember(state.sessionMode, state.localSlot, game.currentPlayer.slot, game.players) {
        if (state.sessionMode == SessionMode.LOCAL) {
            if (!game.currentPlayer.isBot) game.currentPlayer.slot
            else game.players.firstOrNull { !it.isBot && !it.isEliminated }?.slot ?: game.currentPlayer.slot
        } else {
            state.localSlot
        }
    }

    // Floating green +5s/+10s/+15s Blitz bonus indicator
    var visibleBlitzBonus by remember { mutableStateOf<BlitzBonusEvent?>(null) }
    var lastShownBlitzBonusSeq by remember { mutableStateOf(game.blitz?.lastBonusEvent?.seq ?: 0) }
    val latestBlitzBonus = game.blitz?.lastBonusEvent
    LaunchedEffect(latestBlitzBonus?.seq) {
        val ev = latestBlitzBonus ?: return@LaunchedEffect
        if (ev.seq > lastShownBlitzBonusSeq) {
            lastShownBlitzBonusSeq = ev.seq
            visibleBlitzBonus = ev
            delay(1_850L)
            if (visibleBlitzBonus?.seq == ev.seq) {
                visibleBlitzBonus = null
            }
        }
    }

    // Subtle haptic alert when active player's Blitz clock enters the urgent zone
    val haptic = LocalHapticFeedback.current
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val boardGraphicsLayer = rememberGraphicsLayer()
    var isSharingBoard by remember { mutableStateOf(false) }

    val triggerShareBoard: () -> Unit = {
        if (!isSharingBoard) {
            isSharingBoard = true
            coroutineScope.launch {
                try {
                    val capturedBitmap = boardGraphicsLayer.toImageBitmap().asAndroidBitmap()
                    BoardShareHelper.shareBoardBitmap(
                        context = context,
                        boardBitmap = capturedBitmap,
                        game = game,
                        roomCodeBadge = roomCodeBadge
                    )
                } finally {
                    isSharingBoard = false
                }
            }
        }
    }

    val activeBlitzSec = if (game.gameMode == GameMode.BLITZ) {
        blitzClocksBySlot[game.currentPlayer.slot] ?: game.blitz?.remainingFor(game.currentPlayer.slot)
    } else {
        null
    }
    val blitzUrgentSec = game.blitz?.urgentThresholdSeconds ?: BlitzMatchState.URGENT_THRESHOLD_SECONDS
    LaunchedEffect(activeBlitzSec, isMyTurn, isMatchOver, blitzUrgentSec) {
        val sec = activeBlitzSec ?: return@LaunchedEffect
        if (isMyTurn && !isMatchOver && sec in 1 until blitzUrgentSec) {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    LaunchedEffect(game.currentTurnIndex, isMatchOver, game.arcane?.actionSeq, timeoutNotice) {
        arcaneTargeting = null
    }

    val latestArcaneEvent = game.arcane?.lastEvent
    LaunchedEffect(latestArcaneEvent?.seq) {
        val seq = latestArcaneEvent?.seq ?: return@LaunchedEffect
        if (seq > lastShownArcaneSeq) {
            lastShownArcaneSeq = seq
            showArcaneBanner = true
            onPlayArcaneEventSound()
            delay(3200L)
            showArcaneBanner = false
        }
    }

    val arcaneTargetCoords = remember(game, arcaneTargeting) {
        val targeting = arcaneTargeting ?: return@remember emptySet()
        ArcaneEngine.getSelectableBoardTargets(game, targeting.power, targeting.firstCoord)
    }

    val effectiveHoleTapHandler: (HexCoord) -> Unit = { tapped ->
        val targeting = arcaneTargeting
        if (targeting != null) {
            when (targeting.power.targetingKind) {
                ArcaneTargetingKind.SELECT_ENEMY_MARBLE,
                ArcaneTargetingKind.SELECT_EMPTY_TILE,
                ArcaneTargetingKind.SELECT_EMPTY_CENTER_TILE -> {
                    if (tapped in arcaneTargetCoords) {
                        arcaneTargeting = null
                        onCastArcanePower(targeting.power, ArcanePowerTarget.SingleCoord(tapped))
                    }
                }
                ArcaneTargetingKind.SELECT_OWN_AND_ENEMY_MARBLE -> {
                    val first = targeting.firstCoord
                    if (first == null) {
                        if (tapped in arcaneTargetCoords) {
                            arcaneTargeting = targeting.copy(firstCoord = tapped)
                        }
                    } else if (tapped == first) {
                        arcaneTargeting = targeting.copy(firstCoord = null)
                    } else if (tapped in arcaneTargetCoords) {
                        arcaneTargeting = null
                        onCastArcanePower(targeting.power, ArcanePowerTarget.CoordPair(first, tapped))
                    }
                }
                else -> {
                    arcaneTargeting = null
                    onHoleTapped(tapped)
                }
            }
        } else {
            onHoleTapped(tapped)
        }
    }

    val blurModifier = if (showAppearanceModal && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        Modifier.blur(5.dp)
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .then(blurModifier)
            .drawBehind {
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            activeAccent.copy(alpha = 0.22f),
                            ambientWashColor.copy(alpha = 0.50f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, size.height * 0.52f),
                        radius = size.maxDimension * 0.68f
                    )
                )
                drawRect(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ui.accentBright.copy(alpha = 0.08f),
                            Color.Transparent
                        ),
                        center = Offset(size.width * 0.5f, 0f),
                        radius = size.width * 0.85f
                    )
                )
            }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val isWideLandscape = maxWidth > maxHeight && maxWidth >= 680.dp

            if (isWideLandscape) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .width(305.dp)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            GameTopActionBar(
                                sessionMode = state.sessionMode,
                                roomCodeBadge = roomCodeBadge,
                                canUndo = state.canUndo,
                                showEndMatchAction = isMultiplayer && !isMatchOver,
                                boardTheme = boardTheme,
                                isThemePickerOpen = showThemePicker,
                                onBackClick = {
                                    if (isMatchOver) onExitToHome() else showMatchOptionsDialog = true
                                },
                                onToggleThemePicker = { showThemePicker = !showThemePicker },
                                onRotateClick = onRotateBoard,
                                onUndoClick = onUndoMove,
                                onEndMatchClick = { showMatchOptionsDialog = true },
                                onRulesClick = onOpenRules,
                                gameMode = game.gameMode,
                                blitzInitialSeconds = game.blitz?.initialClockSeconds,
                                showChatAction = showChatAction,
                                isLocalArcaneHistory = state.sessionMode == SessionMode.LOCAL && game.gameMode == GameMode.ARCANE,
                                unreadChatCount = unreadChatCount,
                                onChatClick = onOpenChat,
                                onShareBoardClick = triggerShareBoard
                            )
                            BoardThemePickerBar(
                                visible = showThemePicker,
                                selectedTheme = boardTheme,
                                selectedPieceStyle = pieceStyle,
                                animationsEnabled = animationsEnabled,
                                animationSpeed = animationSpeed,
                                soundEnabled = soundEnabled,
                                onOpenAppearanceModal = {
                                    showThemePicker = false
                                    showAppearanceModal = true
                                },
                                onToggleSound = onToggleSound,
                                onOpenSettings = {
                                    showThemePicker = false
                                    onOpenSettings()
                                }
                            )
                            TurnStatusDock(
                                game = game,
                                isMyTurn = isMyTurn,
                                matchEndedWithoutWinner = state.matchEndedWithoutWinner,
                                selectedHole = state.selectedHole,
                                validMoves = state.validMoves,
                                boardTheme = boardTheme,
                                pieceStyle = pieceStyle,
                                hasLocalSurrendered = hasLocalSurrendered,
                                hasLocalTimedOut = hasLocalTimedOut,
                                displayedArcaneSlot = displayedArcaneSlot,
                                arcaneTargeting = arcaneTargeting,
                                onPowerSlotTapped = { inspectedArcanePower = it },
                                onCancelTargeting = { arcaneTargeting = null },
                                onShowResult = if (isMatchOver && isInspectingFinalBoard) {
                                    { isInspectingFinalBoard = false }
                                } else null,
                                turnRemainingSeconds = turnRemainingSeconds,
                                blitzClocksBySlot = blitzClocksBySlot,
                                activeBlitzBonus = visibleBlitzBonus
                            )
                            PlayersProgressStrip(
                                game = game,
                                localSlot = state.localSlot,
                                isNetworked = isMultiplayer,
                                boardTheme = boardTheme,
                                pieceStyle = pieceStyle,
                                blitzClocksBySlot = blitzClocksBySlot,
                                activeBlitzBonus = visibleBlitzBonus
                            )
                        }
                        MoveCounterFooter(
                            moveCount = game.moveCount,
                            boardTheme = boardTheme,
                            pieceStyle = pieceStyle
                        )
                    }

                    ChineseCheckersBoardCanvas(
                        gameState = game,
                        selectedHole = if (arcaneTargeting != null) null else state.selectedHole,
                        validMoves = if (arcaneTargeting != null) emptyMap() else state.validMoves,
                        rotationDegrees = state.boardRotationDegrees,
                        animatingMarble = state.animatingMarble,
                        onHoleTapped = effectiveHoleTapHandler,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        animationsEnabled = animationsEnabled,
                        animationSpeed = animationSpeed,
                        isPreviewOnly = isPreviewOnly,
                        arcaneTargetCoords = arcaneTargetCoords,
                        arcaneFirstSelectedCoord = arcaneTargeting?.firstCoord,
                        arcaneTargetColor = arcaneTargeting?.power?.accentColor ?: ArcaneGlowViolet,
                        onHopLanded = onHopLanded,
                        onAnimationFinished = onAnimationFinished,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .drawWithContent {
                                boardGraphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(boardGraphicsLayer)
                            }
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    GameTopActionBar(
                        sessionMode = state.sessionMode,
                        roomCodeBadge = roomCodeBadge,
                        canUndo = state.canUndo,
                        showEndMatchAction = isMultiplayer && !isMatchOver,
                        boardTheme = boardTheme,
                        isThemePickerOpen = showThemePicker,
                        onBackClick = {
                            if (isMatchOver) onExitToHome() else showMatchOptionsDialog = true
                        },
                        onToggleThemePicker = { showThemePicker = !showThemePicker },
                        onRotateClick = onRotateBoard,
                        onUndoClick = onUndoMove,
                        onEndMatchClick = { showMatchOptionsDialog = true },
                        onRulesClick = onOpenRules,
                        gameMode = game.gameMode,
                        blitzInitialSeconds = game.blitz?.initialClockSeconds,
                        showChatAction = showChatAction,
                        isLocalArcaneHistory = state.sessionMode == SessionMode.LOCAL && game.gameMode == GameMode.ARCANE,
                        unreadChatCount = unreadChatCount,
                        onChatClick = onOpenChat,
                        onShareBoardClick = triggerShareBoard,
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    BoardThemePickerBar(
                        visible = showThemePicker,
                        selectedTheme = boardTheme,
                        selectedPieceStyle = pieceStyle,
                        animationsEnabled = animationsEnabled,
                        animationSpeed = animationSpeed,
                        soundEnabled = soundEnabled,
                        onOpenAppearanceModal = {
                            showThemePicker = false
                            showAppearanceModal = true
                        },
                        onToggleSound = onToggleSound,
                        onOpenSettings = {
                            showThemePicker = false
                            onOpenSettings()
                        },
                        modifier = Modifier.widthIn(max = 600.dp)
                    )

                    PlayersProgressStrip(
                        game = game,
                        localSlot = state.localSlot,
                        isNetworked = isMultiplayer,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        blitzClocksBySlot = blitzClocksBySlot,
                        activeBlitzBonus = visibleBlitzBonus,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .padding(vertical = 5.dp)
                    )

                    ChineseCheckersBoardCanvas(
                        gameState = game,
                        selectedHole = if (arcaneTargeting != null) null else state.selectedHole,
                        validMoves = if (arcaneTargeting != null) emptyMap() else state.validMoves,
                        rotationDegrees = state.boardRotationDegrees,
                        animatingMarble = state.animatingMarble,
                        onHoleTapped = effectiveHoleTapHandler,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        animationsEnabled = animationsEnabled,
                        animationSpeed = animationSpeed,
                        isPreviewOnly = isPreviewOnly,
                        arcaneTargetCoords = arcaneTargetCoords,
                        arcaneFirstSelectedCoord = arcaneTargeting?.firstCoord,
                        arcaneTargetColor = arcaneTargeting?.power?.accentColor ?: ArcaneGlowViolet,
                        onHopLanded = onHopLanded,
                        onAnimationFinished = onAnimationFinished,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .drawWithContent {
                                boardGraphicsLayer.record {
                                    this@drawWithContent.drawContent()
                                }
                                drawLayer(boardGraphicsLayer)
                            }
                    )

                    TurnStatusDock(
                        game = game,
                        isMyTurn = isMyTurn,
                        matchEndedWithoutWinner = state.matchEndedWithoutWinner,
                        selectedHole = state.selectedHole,
                        validMoves = state.validMoves,
                        boardTheme = boardTheme,
                        pieceStyle = pieceStyle,
                        hasLocalSurrendered = hasLocalSurrendered,
                        hasLocalTimedOut = hasLocalTimedOut,
                        displayedArcaneSlot = displayedArcaneSlot,
                        arcaneTargeting = arcaneTargeting,
                        onPowerSlotTapped = { inspectedArcanePower = it },
                        onCancelTargeting = { arcaneTargeting = null },
                        onShowResult = if (isMatchOver && isInspectingFinalBoard) {
                            { isInspectingFinalBoard = false }
                        } else null,
                        turnRemainingSeconds = turnRemainingSeconds,
                        blitzClocksBySlot = blitzClocksBySlot,
                        activeBlitzBonus = visibleBlitzBonus,
                        modifier = Modifier
                            .widthIn(max = 600.dp)
                            .padding(horizontal = 4.dp, vertical = 6.dp)
                    )
                }
            }
        }

        if (game.gameMode == GameMode.ARCANE) {
            ArcaneAnnouncementBanner(
                event = latestArcaneEvent,
                visible = showArcaneBanner && !showVictoryOverlay && timeoutNotice.isNullOrBlank(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp, start = 16.dp, end = 16.dp)
            )
        }

        AnimatedVisibility(
            visible = !timeoutNotice.isNullOrBlank() && !showVictoryOverlay,
            enter = fadeIn(tween(200)) + scaleIn(initialScale = 0.90f),
            exit = fadeOut(tween(220)),
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 64.dp, start = 16.dp, end = 16.dp)
        ) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = ui.bgCardDeep.copy(alpha = 0.96f),
                border = BorderStroke(1.5.dp, Color(0xFFFF6E6E)),
                shadowElevation = 10.dp,
                modifier = Modifier
                    .widthIn(max = 350.dp)
                    .testTag("turn_timeout_banner")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(9.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.TimerOff,
                        contentDescription = null,
                        tint = Color(0xFFFF6E6E),
                        modifier = Modifier.size(19.dp)
                    )
                    Text(
                        text = timeoutNotice.orEmpty(),
                        style = MaterialTheme.typography.labelLarge,
                        color = Color(0xFFFFEBEE),
                        maxLines = 2
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = showVictoryOverlay,
            enter = fadeIn() + scaleIn(initialScale = 0.92f),
            exit = fadeOut(animationSpec = tween(180)),
            modifier = Modifier.align(Alignment.Center)
        ) {
            val winner = game.winner
            val haloColor = winner?.corner?.marblePalette()?.primary ?: ui.accent
            val titleText = when {
                winner == null -> "Partida finalizada"
                game.gameMode == GameMode.BLITZ && state.matchEndSummary?.contains("tiempo", ignoreCase = true) == true -> "¡Victoria por tiempo!"
                !state.matchEndSummary.isNullOrBlank() -> "¡Victoria por rendición!"
                else -> "¡Victoria!"
            }
            val detailText = state.matchEndSummary
                ?: if (winner != null) "Completó la estrella opuesta en ${game.moveCount} jugadas."
                else "La sala quedó cerrada tras ${game.moveCount} jugadas."

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            listOf(
                                haloColor.copy(alpha = 0.28f),
                                Color.Black.copy(alpha = 0.78f)
                            )
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    modifier = Modifier
                        .widthIn(max = 385.dp)
                        .padding(24.dp),
                    shape = RoundedCornerShape(28.dp),
                    color = ui.bgCardBottom,
                    border = BorderStroke(1.5.dp, ui.accentBright)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.radialGradient(
                                        listOf(
                                            haloColor.copy(alpha = 0.42f),
                                            ui.accent.copy(alpha = 0.16f)
                                        )
                                    )
                                )
                                .border(1.8.dp, ui.accentBright, CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (winner != null) Icons.Rounded.EmojiEvents else Icons.Rounded.Flag,
                                contentDescription = null,
                                tint = ui.accentBright,
                                modifier = Modifier.size(38.dp)
                            )
                        }
                        Text(
                            text = titleText,
                            style = if (winner != null && state.matchEndSummary.isNullOrBlank())
                                MaterialTheme.typography.displaySmall
                            else MaterialTheme.typography.headlineSmall,
                            color = ui.accentBright,
                            textAlign = TextAlign.Center
                        )
                        if (winner != null) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PieceStylePreview(
                                    style = pieceStyle,
                                    corner = winner.corner,
                                    size = 26.dp
                                )
                                Text(
                                    text = "${winner.name} ganó la partida",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = ui.textPrimary
                                )
                            }
                        }
                        Text(
                            text = detailText,
                            style = MaterialTheme.typography.bodyMedium,
                            color = ui.textSecondary,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        if (state.sessionMode == SessionMode.LOCAL || state.sessionMode == SessionMode.ONLINE_CLOUD || state.isHost) {
                            Button(
                                onClick = onRematch,
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ui.accent,
                                    contentColor = ui.onAccent
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("victory_rematch_button")
                            ) {
                                Icon(Icons.Rounded.Replay, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    if (state.sessionMode == SessionMode.ONLINE_CLOUD) "Crear nueva sala"
                                    else "Jugar revancha"
                                )
                            }
                        } else {
                            Text(
                                text = "El anfitrión puede iniciar la revancha.",
                                style = MaterialTheme.typography.bodySmall,
                                color = ui.textSecondary
                            )
                        }
                        if (onOpenReplay != null) {
                            OutlinedButton(
                                onClick = onOpenReplay,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, ui.accent),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = ui.bgCardDeep,
                                    contentColor = ui.textPrimary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("victory_replay_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.History,
                                    contentDescription = null,
                                    tint = ui.accent,
                                    modifier = Modifier.size(19.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Ver repetición",
                                    color = ui.textPrimary
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { isInspectingFinalBoard = true },
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, ui.accentBright.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("victory_view_board_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Visibility,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Ver tablero",
                                    color = ui.accentBright,
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(
                                onClick = triggerShareBoard,
                                shape = RoundedCornerShape(16.dp),
                                border = BorderStroke(1.2.dp, ui.accentBright.copy(alpha = 0.72f)),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(50.dp)
                                    .testTag("victory_share_board_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    tint = ui.accentBright,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = "Compartir",
                                    color = ui.accentBright,
                                    maxLines = 1
                                )
                            }
                        }
                        OutlinedButton(
                            onClick = onExitToHome,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("victory_home_button")
                        ) {
                            Text(
                                if (state.sessionMode == SessionMode.ONLINE_CLOUD) "Volver al lobby online"
                                else "Volver al inicio"
                            )
                        }
                    }
                }
            }
        }
    }

    if (showAppearanceModal) {
        AppearanceCustomizerModal(
            selectedUiTheme = uiTheme,
            selectedBoardTheme = boardTheme,
            selectedPieceStyle = pieceStyle,
            onSelectUiTheme = onSelectUiTheme,
            onSelectBoardTheme = onSelectBoardTheme,
            onSelectPieceStyle = onSelectPieceStyle,
            onDismiss = { showAppearanceModal = false }
        )
    }

    val powerToInspect = inspectedArcanePower
    if (powerToInspect != null && game.gameMode == GameMode.ARCANE) {
        val canUseNow = isMyTurn && displayedArcaneSlot == game.currentPlayer.slot
        val disabledReason = if (canUseNow) {
            ArcaneEngine.validatePowerPrecondition(game, powerToInspect)
        } else null
        val rivals = if (powerToInspect.targetingKind == ArcaneTargetingKind.SELECT_RIVAL_PLAYER) {
            ArcaneEngine.getSelectableRivals(game, powerToInspect)
        } else emptyList()

        ArcanePowerDetailModal(
            power = powerToInspect,
            canUseNow = canUseNow,
            disabledReason = disabledReason,
            selectableRivals = rivals,
            onConfirmUse = { chosenRivalSlot ->
                inspectedArcanePower = null
                when (powerToInspect.targetingKind) {
                    ArcaneTargetingKind.INSTANT -> {
                        onCastArcanePower(powerToInspect, ArcanePowerTarget.None)
                    }
                    ArcaneTargetingKind.SELECT_RIVAL_PLAYER -> {
                        val target = if (chosenRivalSlot != null) {
                            ArcanePowerTarget.RivalSlot(chosenRivalSlot)
                        } else {
                            ArcanePowerTarget.None
                        }
                        onCastArcanePower(powerToInspect, target)
                    }
                    else -> {
                        arcaneTargeting = ArcaneTargetingUiState(power = powerToInspect)
                    }
                }
            },
            onDismiss = { inspectedArcanePower = null }
        )
    }

    if (showMatchOptionsDialog && !isMatchOver) {
        if (isMultiplayer) {
            MultiplayerMatchOptionsDialog(
                sessionMode = state.sessionMode,
                isHost = state.isHost,
                hasLocalSurrendered = hasLocalSurrendered,
                willContinueOnSurrender = willContinueOnSurrender,
                onDismiss = { showMatchOptionsDialog = false },
                onLeaveTemporarily = {
                    showMatchOptionsDialog = false
                    onExitToHome()
                },
                onSurrender = {
                    showMatchOptionsDialog = false
                    onSurrenderMatch()
                },
                onTerminateMatch = {
                    showMatchOptionsDialog = false
                    onTerminateMatch()
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { showMatchOptionsDialog = false },
                containerColor = MaterialTheme.colorScheme.surface,
                title = { Text("¿Salir de la partida?") },
                text = { Text("Se perderá el progreso actual del tablero.") },
                confirmButton = {
                    TextButton(
                        onClick = {
                            showMatchOptionsDialog = false
                            onExitToHome()
                        },
                        modifier = Modifier.testTag("confirm_exit_match_button")
                    ) {
                        Text("Salir", color = MaterialTheme.colorScheme.error)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showMatchOptionsDialog = false }) {
                        Text("Continuar jugando")
                    }
                }
            )
        }
    }
}

@Composable
private fun MultiplayerMatchOptionsDialog(
    sessionMode: SessionMode,
    isHost: Boolean,
    hasLocalSurrendered: Boolean,
    willContinueOnSurrender: Boolean,
    onDismiss: () -> Unit,
    onLeaveTemporarily: () -> Unit,
    onSurrender: () -> Unit,
    onTerminateMatch: () -> Unit
) {
    val isOnline = sessionMode == SessionMode.ONLINE_CLOUD
    val ui = DamasTheme.palette

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = ui.bgCardBottom,
        titleContentColor = ui.accentBright,
        title = { Text("Opciones de la partida") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = when {
                        hasLocalSurrendered -> "Ya te rendiste y tus fichas fueron retiradas. Puedes seguir viendo la partida o salir de la mesa."
                        isOnline && willContinueOnSurrender -> "Puedes salir temporalmente o rendirte: tus fichas desaparecerán y la partida continuará con los demás jugadores."
                        isOnline -> "Puedes salir temporalmente y volver desde «Tus partidas online», o rendirte / finalizar para cerrar la sala."
                        willContinueOnSurrender -> "Si te rindes, tus fichas desaparecerán, se avisará en el chat y la partida continuará con los demás jugadores."
                        else -> "Puedes rendirte para ceder la victoria, finalizar la partida o desconectarte de la mesa."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = ui.textSecondary
                )

                if (isOnline) {
                    OutlinedButton(
                        onClick = onLeaveTemporarily,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("confirm_exit_match_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            tint = ui.accentBright,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (hasLocalSurrendered) "Volver al lobby online" else "Salir sin terminar (volver luego)",
                            color = ui.accentBright
                        )
                    }
                }

                if (!hasLocalSurrendered) {
                    Button(
                        onClick = onSurrender,
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFFC6473B),
                            contentColor = Color.White
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_surrender_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Flag,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            if (willContinueOnSurrender) "Rendirse y retirarse"
                            else "Rendirse (gana el rival)"
                        )
                    }
                }

                if (isHost) {
                    OutlinedButton(
                        onClick = onTerminateMatch,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, ui.statusError.copy(alpha = 0.70f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("dialog_terminate_match_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.StopCircle,
                            contentDescription = null,
                            tint = ui.statusError,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (isOnline) "Finalizar y cerrar sala" else "Finalizar partida",
                            color = ui.statusError
                        )
                    }
                }

                if (!isOnline) {
                    OutlinedButton(
                        onClick = onLeaveTemporarily,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .testTag("confirm_exit_match_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Desconectar y salir")
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Continuar jugando", color = ui.accentBright)
            }
        }
    )
}

@Composable
private fun MoveCounterFooter(
    moveCount: Int,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle
) {
    Text(
        text = "${boardTheme.labelEs} · ${pieceStyle.labelEs} · Jugadas: $moveCount",
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
    )
}
