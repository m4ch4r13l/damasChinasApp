package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.example.game.AnimationSpeed
import com.example.game.ArcanePowerEvent
import com.example.game.ChineseCheckersEngine
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PieceStyle
import com.example.game.StarCorner
import kotlinx.coroutines.delay
import com.example.ui.theme.MarbleAmber
import com.example.ui.theme.MarbleAmberDeep
import com.example.ui.theme.MarbleAmberHighlight
import com.example.ui.theme.MarbleBlue
import com.example.ui.theme.MarbleBlueDeep
import com.example.ui.theme.MarbleBlueHighlight
import com.example.ui.theme.MarbleGreen
import com.example.ui.theme.MarbleGreenDeep
import com.example.ui.theme.MarbleGreenHighlight
import com.example.ui.theme.MarbleRed
import com.example.ui.theme.MarbleRedDeep
import com.example.ui.theme.MarbleRedHighlight
import com.example.ui.theme.MarbleTeal
import com.example.ui.theme.MarbleTealDeep
import com.example.ui.theme.MarbleTealHighlight
import com.example.ui.theme.MarbleViolet
import com.example.ui.theme.MarbleVioletDeep
import com.example.ui.theme.MarbleVioletHighlight
import com.example.viewmodel.AnimatingMarble
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

data class MarblePalette(
    val primary: Color,
    val highlight: Color,
    val deep: Color
)

fun StarCorner.marblePalette(): MarblePalette = when (this) {
    StarCorner.BOTTOM -> MarblePalette(MarbleRed, MarbleRedHighlight, MarbleRedDeep)
    StarCorner.BOTTOM_LEFT -> MarblePalette(MarbleViolet, MarbleVioletHighlight, MarbleVioletDeep)
    StarCorner.TOP_LEFT -> MarblePalette(MarbleGreen, MarbleGreenHighlight, MarbleGreenDeep)
    StarCorner.TOP -> MarblePalette(MarbleBlue, MarbleBlueHighlight, MarbleBlueDeep)
    StarCorner.TOP_RIGHT -> MarblePalette(MarbleAmber, MarbleAmberHighlight, MarbleAmberDeep)
    StarCorner.BOTTOM_RIGHT -> MarblePalette(MarbleTeal, MarbleTealHighlight, MarbleTealDeep)
}

@Composable
fun ChineseCheckersBoardCanvas(
    gameState: GameState,
    selectedHole: HexCoord?,
    validMoves: Map<HexCoord, List<HexCoord>>,
    rotationDegrees: Float,
    animatingMarble: AnimatingMarble?,
    onHoleTapped: (HexCoord) -> Unit,
    modifier: Modifier = Modifier,
    boardTheme: BoardVisualTheme = BoardVisualTheme.IMPERIAL_WALNUT,
    pieceStyle: PieceStyle = PieceStyle.CAT_EYE,
    animationsEnabled: Boolean = true,
    animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    isPreviewOnly: Boolean = false,
    arcaneTargetCoords: Set<HexCoord> = emptySet(),
    arcaneFirstSelectedCoord: HexCoord? = null,
    arcaneTargetColor: Color = ArcaneGlowViolet,
    onHopLanded: (hopIndex: Int) -> Unit = {},
    onAnimationFinished: (moveId: Int) -> Unit = {}
) {
    val allHoles = remember { ChineseCheckersEngine.ALL_HOLES.toList() }
    val activeCorners = remember(gameState.players) {
        gameState.players.flatMap { listOf(it.corner, it.corner.opposite()) }.toSet()
    }
    val holeNeighborPairs = remember {
        buildList {
            val seen = hashSetOf<Pair<HexCoord, HexCoord>>()
            for (h in allHoles) {
                for (d in HexCoord.DIRECTIONS) {
                    val n = h + d
                    if (n in ChineseCheckersEngine.ALL_HOLES) {
                        val key = if (h.q < n.q || (h.q == n.q && h.r < n.r)) h to n else n to h
                        if (seen.add(key)) add(key)
                    }
                }
            }
        }
    }

    // Smooth continuous turntable rotation (avoids 300 -> 0 backward spin)
    var cumulativeTargetRotation by remember { mutableFloatStateOf(rotationDegrees) }
    LaunchedEffect(rotationDegrees) {
        val currentMod = ((cumulativeTargetRotation % 360f) + 360f) % 360f
        val desiredMod = ((rotationDegrees % 360f) + 360f) % 360f
        var delta = desiredMod - currentMod
        if (delta > 180f) delta -= 360f
        if (delta < -180f) delta += 360f
        cumulativeTargetRotation += delta
    }
    val animatedRotation by animateFloatAsState(
        targetValue = cumulativeTargetRotation,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "board_turntable_rotation"
    )

    val pulseTransition = rememberInfiniteTransition(label = "selection_pulse")
    val pulse by pulseTransition.animateFloat(
        initialValue = 0.88f,
        targetValue = 1.14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 820, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )
    val beaconAlpha by pulseTransition.animateFloat(
        initialValue = 0.30f,
        targetValue = 0.80f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "turn_beacon_alpha"
    )
    val runeSpinDegrees by pulseTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "arcane_rune_spin"
    )

    // Hop-by-hop animation state (each hop animates individually so long chains stay natural and readable)
    val latestOnHoleTapped by rememberUpdatedState(onHoleTapped)
    val latestOnHopLanded by rememberUpdatedState(onHopLanded)
    val latestOnAnimationFinished by rememberUpdatedState(onAnimationFinished)
    val hopLocalT = remember { Animatable(0f) }
    val landingRipple = remember { Animatable(1f) }
    var activeAnimId by remember { mutableIntStateOf(-1) }
    var finishedAnimId by remember { mutableIntStateOf(-1) }
    var currentHopIndex by remember { mutableIntStateOf(0) }
    var rippleTargetHole by remember { mutableStateOf<HexCoord?>(null) }

    // Batalla Arcano power launch & rune pickup visual effects state
    val arcaneVfxProgress = remember { Animatable(1f) }
    var activeArcaneVfxEvent by remember { mutableStateOf<ArcanePowerEvent?>(null) }
    var lastPlayedArcaneVfxSeq by remember { mutableIntStateOf(gameState.arcane?.lastEvent?.seq ?: 0) }
    val latestArcaneEvent = gameState.arcane?.lastEvent

    // Smooth vanish / spawn transition when 4-round runes recycle on the board
    val runeTransitionProgress = remember { Animatable(1f) }
    var trackedRuneCoords by remember { mutableStateOf(gameState.arcane?.runes.orEmpty()) }
    var vanishingRuneCoords by remember { mutableStateOf<Set<HexCoord>>(emptySet()) }
    var spawningRuneCoords by remember { mutableStateOf<Set<HexCoord>>(emptySet()) }
    val currentRuneCoords = gameState.arcane?.runes.orEmpty()

    LaunchedEffect(currentRuneCoords, animationsEnabled) {
        val removed = trackedRuneCoords - currentRuneCoords
        val added = currentRuneCoords - trackedRuneCoords
        trackedRuneCoords = currentRuneCoords
        if (removed.isEmpty() && added.isEmpty()) return@LaunchedEffect
        if (!animationsEnabled) {
            vanishingRuneCoords = emptySet()
            spawningRuneCoords = emptySet()
            runeTransitionProgress.snapTo(1f)
            return@LaunchedEffect
        }
        vanishingRuneCoords = removed
        spawningRuneCoords = added
        runeTransitionProgress.snapTo(0f)
        runeTransitionProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing)
        )
        vanishingRuneCoords = emptySet()
        spawningRuneCoords = emptySet()
    }

    LaunchedEffect(latestArcaneEvent?.seq, animationsEnabled) {
        val event = latestArcaneEvent
        if (event == null) {
            lastPlayedArcaneVfxSeq = 0
            activeArcaneVfxEvent = null
            arcaneVfxProgress.snapTo(1f)
            return@LaunchedEffect
        }
        if (event.seq <= lastPlayedArcaneVfxSeq) return@LaunchedEffect
        lastPlayedArcaneVfxSeq = event.seq

        if (!animationsEnabled) {
            activeArcaneVfxEvent = null
            arcaneVfxProgress.snapTo(1f)
            return@LaunchedEffect
        }

        activeArcaneVfxEvent = event
        arcaneVfxProgress.snapTo(0f)
        val durationMs = if (event.isPickup) {
            when (animationSpeed) {
                AnimationSpeed.SLOW -> 920
                AnimationSpeed.NORMAL -> 740
                AnimationSpeed.FAST -> 520
            }
        } else {
            when (animationSpeed) {
                AnimationSpeed.SLOW -> 1480
                AnimationSpeed.NORMAL -> 1180
                AnimationSpeed.FAST -> 840
            }
        }
        arcaneVfxProgress.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
        )
        if (activeArcaneVfxEvent?.seq == event.seq) {
            activeArcaneVfxEvent = null
        }
    }

    LaunchedEffect(animatingMarble?.moveId, animationsEnabled) {
        val anim = animatingMarble
        if (anim == null || anim.path.size < 2) return@LaunchedEffect

        if (!animationsEnabled) {
            activeAnimId = anim.moveId
            finishedAnimId = anim.moveId
            rippleTargetHole = null
            landingRipple.snapTo(1f)
            latestOnHopLanded(0)
            latestOnAnimationFinished(anim.moveId)
            return@LaunchedEffect
        }

        activeAnimId = anim.moveId
        currentHopIndex = 0
        hopLocalT.snapTo(0f)
        landingRipple.snapTo(1f)
        rippleTargetHole = null

        val hopCount = anim.path.size - 1
        for (seg in 0 until hopCount) {
            currentHopIndex = seg
            hopLocalT.snapTo(0f)
            hopLocalT.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = animationSpeed.hopDurationMs,
                    easing = FastOutSlowInEasing
                )
            )
            latestOnHopLanded(seg)
            rippleTargetHole = anim.path[seg + 1]
            if (seg < hopCount - 1) {
                // Brief natural touch-down beat + soft intermediate ring
                landingRipple.snapTo(0.25f)
                if (animationSpeed.pauseBetweenHopsMs > 0) {
                    delay(animationSpeed.pauseBetweenHopsMs.toLong())
                }
            }
        }

        // Mark piece landed so static marble renders at destination while final ripple expands
        finishedAnimId = anim.moveId
        landingRipple.snapTo(0f)
        landingRipple.animateTo(
            targetValue = 1f,
            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
        )
        rippleTargetHole = null
        latestOnAnimationFinished(anim.moveId)
    }

    BoxWithConstraints(
        modifier = modifier.padding(2.dp),
        contentAlignment = Alignment.Center
    ) {
        val boardSizeModifier = if (maxWidth <= maxHeight) {
            Modifier.fillMaxSize().aspectRatio(1f, matchHeightConstraintsFirst = false)
        } else {
            Modifier.fillMaxSize().aspectRatio(1f, matchHeightConstraintsFirst = true)
        }

        Canvas(
            modifier = boardSizeModifier
                .testTag("chinese_checkers_board")
                .semantics { contentDescription = "Tablero de Damas Chinas de 121 casillas" }
                .pointerInput(rotationDegrees, allHoles) {
                    detectTapGestures { tapOffset ->
                        val minDim = min(size.width.toFloat(), size.height.toFloat())
                        val center = Offset(size.width / 2f, size.height / 2f)
                        val scale = (minDim * 0.435f) / 12.6f

                        var closestHole: HexCoord? = null
                        var bestDist = scale * 1.22f
                        for (hole in allHoles) {
                            val pos = hexToCanvasOffset(hole, center, scale, rotationDegrees)
                            val dist = hypot(tapOffset.x - pos.x, tapOffset.y - pos.y)
                            if (dist < bestDist) {
                                bestDist = dist
                                closestHole = hole
                            }
                        }
                        closestHole?.let { latestOnHoleTapped(it) }
                    }
                }
        ) {
            val minDim = min(size.width, size.height)
            val center = Offset(size.width / 2f, size.height / 2f)
            val scale = (minDim * 0.435f) / 12.6f
            val holeRadius = scale * 0.56f
            val marbleRadius = scale * 0.70f
            val rot = animatedRotation

            val currentTurnCorner = gameState.currentPlayer.corner
            val turnAccent = currentTurnCorner.marblePalette().primary

            // 0. Sculpted Circular Turntable Plinth with 3D extruded bevel, carved marble trench & brass rivets
            drawTurntablePlinth(
                center = center,
                scale = scale,
                rotationDegrees = rot,
                theme = boardTheme,
                turnAccent = turnAccent,
                beaconAlpha = beaconAlpha
            )

            // 1. Handcrafted 6-pointed star wooden/stone body, extruded edge, wood/marble grain & brass filigree
            drawStarBoardBody(center, scale, rot, boardTheme)

            // 2. Central hexagonal marquetry medallion + compass rose filigree
            drawCenterHexMedallion(center, scale, rot, boardTheme)

            // 3. Stained-wood / crystal corner inlays + luminous active-turn or victory goal beacon
            drawCornerInlaysAndBeacons(
                center = center,
                scale = scale,
                rotationDegrees = rot,
                activeCorners = activeCorners,
                currentTurnCorner = if (gameState.winner == null) currentTurnCorner else null,
                winnerGoalCorner = gameState.winner?.corner?.opposite(),
                beaconAlpha = beaconAlpha,
                theme = boardTheme
            )

            // 4. Carved hex lattice lines connecting holes (dashed for Parchment map style, luminous for Cyber PCB)
            val latticeDash = if (boardTheme.dashedLatticeLines) {
                PathEffect.dashPathEffect(floatArrayOf(scale * 0.30f, scale * 0.24f))
            } else {
                null
            }
            val isCyberBoard = boardTheme.patternStyle == BoardPatternStyle.CYBER_PCB
            for ((a, b) in holeNeighborPairs) {
                val pa = hexToCanvasOffset(a, center, scale, rot)
                val pb = hexToCanvasOffset(b, center, scale, rot)
                if (isCyberBoard) {
                    drawLine(
                        color = boardTheme.filigreeAccent.copy(alpha = 0.14f),
                        start = pa,
                        end = pb,
                        strokeWidth = (scale * 0.20f).coerceAtLeast(2.2f),
                        cap = StrokeCap.Round
                    )
                }
                drawLine(
                    color = boardTheme.grooveLine,
                    start = pa,
                    end = pb,
                    strokeWidth = (scale * 0.085f).coerceAtLeast(1.2f),
                    cap = StrokeCap.Round,
                    pathEffect = latticeDash
                )
            }

            // 5. Previous move shimmering golden hop trail
            val isPieceInFlight = animationsEnabled &&
                animatingMarble != null &&
                animatingMarble.path.size >= 2 &&
                finishedAnimId != animatingMarble.moveId
            val lastMove = gameState.lastMove
            if (lastMove != null && lastMove.path.size >= 2) {
                val dash = PathEffect.dashPathEffect(floatArrayOf(scale * 0.34f, scale * 0.24f))
                val maxSegToDraw = if (isPieceInFlight && animatingMarble?.moveId == activeAnimId) {
                    currentHopIndex.coerceIn(0, lastMove.path.lastIndex - 1)
                } else {
                    lastMove.path.lastIndex
                }
                for (i in 0 until maxSegToDraw) {
                    val p0 = hexToCanvasOffset(lastMove.path[i], center, scale, rot)
                    val p1 = hexToCanvasOffset(lastMove.path[i + 1], center, scale, rot)
                    drawLine(
                        color = boardTheme.filigreeBright.copy(alpha = 0.26f),
                        start = p0,
                        end = p1,
                        strokeWidth = scale * 0.42f,
                        cap = StrokeCap.Round
                    )
                    drawLine(
                        color = boardTheme.filigreeBright.copy(alpha = 0.85f),
                        start = p0,
                        end = p1,
                        strokeWidth = scale * 0.16f,
                        cap = StrokeCap.Round,
                        pathEffect = dash
                    )
                }
            }

            // 6. Recessed carved holes (121 holes)
            for (hole in allHoles) {
                val pos = hexToCanvasOffset(hole, center, scale, rot)
                val homeCorner = ChineseCheckersEngine.holeHomeCorner(hole)
                val cornerTint = homeCorner?.takeIf { it in activeCorners }?.marblePalette()?.primary
                drawRecessedHole(pos, holeRadius, cornerTint, boardTheme)
            }

            // 6b. Batalla Arcano pulsing runes (with 4-arc lifespan ring + smooth vanish/appear),
            // Arcane Wall crystals & temporary Ficha Señuelo decoy piece
            val arcaneState = gameState.arcane
            if (arcaneState != null) {
                val runeT = runeTransitionProgress.value.coerceIn(0f, 1f)
                if (runeT < 1f && vanishingRuneCoords.isNotEmpty()) {
                    for (vanishCoord in vanishingRuneCoords) {
                        if (vanishCoord !in gameState.board && !arcaneState.isWall(vanishCoord)) {
                            val pos = hexToCanvasOffset(vanishCoord, center, scale, rot)
                            drawArcaneRuneTile(
                                center = pos,
                                holeRadius = holeRadius,
                                pulse = pulse,
                                spinDegrees = runeSpinDegrees,
                                remainingSegments = 1,
                                alphaMultiplier = 1f - runeT
                            )
                        }
                    }
                }
                for (runeEntry in arcaneState.runeEntries) {
                    val runeHole = runeEntry.coord
                    if (runeHole !in gameState.board && !arcaneState.isWall(runeHole)) {
                        val pos = hexToCanvasOffset(runeHole, center, scale, rot)
                        val spawnAlpha = if (runeHole in spawningRuneCoords) runeT else 1f
                        drawArcaneRuneTile(
                            center = pos,
                            holeRadius = holeRadius,
                            pulse = pulse,
                            spinDegrees = runeSpinDegrees,
                            remainingSegments = runeEntry.remainingSegments,
                            alphaMultiplier = spawnAlpha
                        )
                    }
                }
                for (wall in arcaneState.walls) {
                    val pos = hexToCanvasOffset(wall.coord, center, scale, rot)
                    drawArcaneWallCrystal(pos, marbleRadius, pulse)
                }
                val decoy = arcaneState.decoy
                if (decoy != null && decoy.coord !in gameState.board) {
                    val pos = hexToCanvasOffset(decoy.coord, center, scale, rot)
                    drawArcaneDecoyPiece(
                        center = pos,
                        marbleRadius = marbleRadius,
                        palette = decoy.ownerCorner.marblePalette(),
                        pulse = pulse
                    )
                }
            }

            // 6c. Relámpago (Blitz) neutral gray stone obstacles (jump-chain bridges in center hexagon)
            if (gameState.stoneObstacles.isNotEmpty()) {
                for (stoneCoord in gameState.stoneObstacles) {
                    if (stoneCoord !in gameState.board) {
                        val pos = hexToCanvasOffset(stoneCoord, center, scale, rot)
                        drawBlitzStoneObstacle(
                            center = pos,
                            marbleRadius = marbleRadius
                        )
                    }
                }
            }

            // 7. Interactive constellation preview lines for multi-hop chain jumps when a marble is selected
            if (selectedHole != null && validMoves.isNotEmpty()) {
                val chainDash = PathEffect.dashPathEffect(floatArrayOf(scale * 0.22f, scale * 0.22f))
                val lineAlpha = if (isPreviewOnly) 0.28f else 0.38f
                for ((_, path) in validMoves) {
                    if (path.size > 2) {
                        for (i in 0 until path.lastIndex) {
                            val p0 = hexToCanvasOffset(path[i], center, scale, rot)
                            val p1 = hexToCanvasOffset(path[i + 1], center, scale, rot)
                            drawLine(
                                color = boardTheme.jumpHintColor.copy(alpha = lineAlpha),
                                start = p0,
                                end = p1,
                                strokeWidth = scale * 0.11f,
                                cap = StrokeCap.Round,
                                pathEffect = chainDash
                            )
                        }
                    }
                }
            }

            // 8. Valid destination luminous target rings (dashed & softer in off-turn preview mode)
            val previewDash = if (isPreviewOnly) {
                PathEffect.dashPathEffect(floatArrayOf(scale * 0.26f, scale * 0.20f))
            } else {
                null
            }
            for ((dest, path) in validMoves) {
                val pos = hexToCanvasOffset(dest, center, scale, rot)
                val isChainJump = path.size > 2
                val ringColor = if (isChainJump) boardTheme.jumpHintColor else boardTheme.stepHintColor

                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            ringColor.copy(alpha = if (isPreviewOnly) 0.20f else 0.36f),
                            Color.Transparent
                        ),
                        center = pos,
                        radius = marbleRadius * (if (isPreviewOnly) 1.24f else 1.38f * pulse)
                    ),
                    radius = marbleRadius * (if (isPreviewOnly) 1.24f else 1.38f * pulse),
                    center = pos
                )
                drawCircle(
                    color = ringColor.copy(alpha = if (isPreviewOnly) 0.78f else 1f),
                    radius = holeRadius * 0.92f,
                    center = pos,
                    style = Stroke(
                        width = scale * (if (isPreviewOnly) 0.12f else 0.15f),
                        pathEffect = previewDash
                    )
                )
                drawCircle(
                    color = if (isPreviewOnly) ringColor.copy(alpha = 0.55f) else Color.White.copy(alpha = 0.85f),
                    radius = holeRadius * (if (isPreviewOnly) 0.22f else 0.30f),
                    center = pos
                )
            }

            // 9. Static 3D styled pieces (hide destination piece cleanly while in-flight, preventing frame-0 flash)
            val hideDest = if (isPieceInFlight) animatingMarble?.path?.lastOrNull() else null
            val vfxEvent = activeArcaneVfxEvent
            val vfxProgress = arcaneVfxProgress.value
            val arcaneHiddenCoords = if (animationsEnabled && vfxEvent != null && vfxProgress < 1f) {
                arcaneHiddenStaticCoords(vfxEvent, vfxProgress)
            } else {
                emptySet()
            }
            val shieldedCorners = if (arcaneState != null && arcaneState.shieldedSlots.isNotEmpty()) {
                gameState.players
                    .filter { it.slot in arcaneState.shieldedSlots && !it.isEliminated }
                    .mapTo(hashSetOf()) { it.corner }
            } else {
                emptySet()
            }

            for ((hole, owner) in gameState.board) {
                if (hole == hideDest || hole in arcaneHiddenCoords) continue
                val pos = hexToCanvasOffset(hole, center, scale, rot)
                val isSelected = hole == selectedHole
                val isActivePlayerPiece = owner == gameState.currentPlayer.corner && gameState.winner == null
                val pieceCenter = if (isSelected) pos - Offset(0f, scale * 0.22f) else pos
                val pieceRadius = if (isSelected) marbleRadius * 1.14f else marbleRadius

                if (owner in shieldedCorners) {
                    drawMagicShieldAura(pieceCenter, pieceRadius, pulse)
                }

                drawStyledPiece(
                    style = pieceStyle,
                    center = pieceCenter,
                    shadowCenter = if (isSelected) pos + Offset(scale * 0.16f, scale * 0.36f) else pos + Offset(marbleRadius * 0.18f, marbleRadius * 0.26f),
                    radius = pieceRadius,
                    palette = owner.marblePalette(),
                    isSelected = isSelected,
                    pulse = pulse,
                    subtleTurnGlow = isActivePlayerPiece && selectedHole == null,
                    filigreeBright = boardTheme.filigreeBright
                )

                if (arcaneState?.isFrozen(hole) == true) {
                    drawFrozenChainsOverlay(pieceCenter, pieceRadius, pulse)
                }
            }

            // 9b. Interactive power targeting rings (Batalla Arcano)
            if (arcaneTargetCoords.isNotEmpty() || arcaneFirstSelectedCoord != null) {
                for (targetHex in arcaneTargetCoords) {
                    val pos = hexToCanvasOffset(targetHex, center, scale, rot)
                    drawArcaneTargetRing(
                        center = pos,
                        marbleRadius = marbleRadius,
                        accentColor = arcaneTargetColor,
                        isFirstSelected = false,
                        pulse = pulse
                    )
                }
                if (arcaneFirstSelectedCoord != null) {
                    val pos = hexToCanvasOffset(arcaneFirstSelectedCoord, center, scale, rot)
                    drawArcaneTargetRing(
                        center = pos,
                        marbleRadius = marbleRadius,
                        accentColor = arcaneTargetColor,
                        isFirstSelected = true,
                        pulse = pulse
                    )
                }
            }

            // 10. Landing shockwave ripple at each touched hole and final destination
            val rippleHole = rippleTargetHole
            if (animationsEnabled && animatingMarble != null && rippleHole != null && landingRipple.value < 1f) {
                val destPos = hexToCanvasOffset(rippleHole, center, scale, rot)
                val t = landingRipple.value
                val rippleColor = animatingMarble.corner.marblePalette().highlight
                drawCircle(
                    color = rippleColor.copy(alpha = (1f - t) * 0.72f),
                    radius = marbleRadius * (1.0f + t * 1.45f),
                    center = destPos,
                    style = Stroke(width = scale * 0.16f * (1f - t * 0.6f))
                )
            }

            // 11. Hop-by-hop piece animation overlay with natural parabolic arc & dynamic shadow
            if (isPieceInFlight && animatingMarble != null) {
                val segIndex = if (animatingMarble.moveId == activeAnimId) {
                    currentHopIndex.coerceIn(0, animatingMarble.path.lastIndex - 1)
                } else {
                    0
                }
                val localT = if (animatingMarble.moveId == activeAnimId) {
                    hopLocalT.value.coerceIn(0f, 1f)
                } else {
                    0f
                }
                val startHex = animatingMarble.path[segIndex]
                val endHex = animatingMarble.path[segIndex + 1]
                val startPos = hexToCanvasOffset(startHex, center, scale, rot)
                val endPos = hexToCanvasOffset(endHex, center, scale, rot)

                val isJumpHop = startHex.hexDistance(endHex) >= 2
                val liftFactor = sin(localT * PI).toFloat()
                val arcHeightMultiplier = if (isJumpHop) 1.32f else 0.52f
                val arcLift = liftFactor * (scale * arcHeightMultiplier)
                val groundPos = Offset(
                    x = startPos.x + (endPos.x - startPos.x) * localT,
                    y = startPos.y + (endPos.y - startPos.y) * localT
                )
                val liftedPos = groundPos - Offset(0f, arcLift)

                // Live trail leading from current hop origin up to marble's shadow position
                drawLine(
                    color = boardTheme.filigreeBright.copy(alpha = 0.45f),
                    start = startPos,
                    end = groundPos,
                    strokeWidth = scale * 0.16f,
                    cap = StrokeCap.Round
                )

                drawStyledPiece(
                    style = pieceStyle,
                    center = liftedPos,
                    shadowCenter = groundPos + Offset(scale * 0.18f, scale * 0.32f + arcLift * 0.28f),
                    radius = marbleRadius * (1f + (if (isJumpHop) 0.22f else 0.10f) * liftFactor),
                    palette = animatingMarble.corner.marblePalette(),
                    isSelected = false,
                    pulse = 1f,
                    subtleTurnGlow = false,
                    filigreeBright = boardTheme.filigreeBright
                )
            }

            // 12. Batalla Arcano bespoke power-cast, shield-deflection & rune-pickup visual effects
            if (animationsEnabled && vfxEvent != null && vfxProgress < 1f) {
                drawArcanePowerVfx(
                    event = vfxEvent,
                    progress = vfxProgress,
                    gameState = gameState,
                    boardCenter = center,
                    scale = scale,
                    marbleRadius = marbleRadius,
                    pieceStyle = pieceStyle,
                    boardTheme = boardTheme,
                    coordToPos = { hex -> hexToCanvasOffset(hex, center, scale, rot) }
                )
            }
        }
    }
}

private fun hexToCanvasOffset(
    coord: HexCoord,
    center: Offset,
    scale: Float,
    rotationDegrees: Float
): Offset {
    val (nx, ny) = coord.toNormalizedPoint()
    val rad = rotationDegrees * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val rx = nx * cosA - ny * sinA
    val ry = nx * sinA + ny * cosA
    return Offset(
        x = center.x + rx * scale,
        y = center.y + ry * scale
    )
}

/**
 * Draws a sculpted circular wooden/stone turntable platter beneath the 6-pointed star,
 * complete with 3D lower rim extrusion, recessed outer marble groove, and 6 decorative brass rivets.
 */
private fun DrawScope.drawTurntablePlinth(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme,
    turnAccent: Color,
    beaconAlpha: Float
) {
    val plinthR = scale * 14.35f

    // Subtle colored ambient glow radiating around the turntable matching current turn
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                turnAccent.copy(alpha = 0.20f * beaconAlpha),
                theme.filigreeAccent.copy(alpha = 0.10f),
                Color.Transparent
            ),
            center = center,
            radius = plinthR * 1.12f
        ),
        radius = plinthR * 1.12f,
        center = center
    )

    // Deep soft drop shadow under the whole board
    drawCircle(
        color = Color.Black.copy(alpha = 0.56f),
        radius = plinthR * 1.02f,
        center = center + Offset(0f, scale * 0.85f)
    )

    // 3D physical bottom lip (extrusion depth)
    drawCircle(
        color = theme.plinthExtrusion,
        radius = plinthR,
        center = center + Offset(0f, scale * 0.44f)
    )

    // Main turned platter rim with top-left specular bevel
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(theme.plinthTop, theme.plinthMid, theme.plinthBottom),
            start = center - Offset(plinthR * 0.8f, plinthR * 0.8f),
            end = center + Offset(plinthR * 0.8f, plinthR * 0.8f)
        ),
        radius = plinthR,
        center = center
    )

    // Fine outer metallic rim ring
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                theme.filigreeBright.copy(alpha = 0.65f),
                theme.filigreeAccent.copy(alpha = 0.22f),
                theme.filigreeBright.copy(alpha = 0.45f)
            ),
            start = center - Offset(plinthR, plinthR),
            end = center + Offset(plinthR, plinthR)
        ),
        radius = plinthR - (scale * 0.14f),
        center = center,
        style = Stroke(width = (scale * 0.14f).coerceAtLeast(1.4f))
    )

    // Carved circular groove trench running between star valleys (classic Chinese Checkers marble tray)
    drawCircle(
        color = theme.trenchColor,
        radius = scale * 12.1f,
        center = center,
        style = Stroke(width = scale * 1.05f)
    )
    drawCircle(
        color = theme.filigreeAccent.copy(alpha = 0.20f),
        radius = scale * 12.62f,
        center = center,
        style = Stroke(width = (scale * 0.08f).coerceAtLeast(1f))
    )
    drawCircle(
        color = Color.Black.copy(alpha = 0.35f),
        radius = scale * 11.58f,
        center = center,
        style = Stroke(width = (scale * 0.08f).coerceAtLeast(1f))
    )

    // Theme-specific outer rim studs, pearls, stars, sakura branches, or wildflowers
    drawBoardRimDecorations(
        center = center,
        scale = scale,
        rotationDegrees = rotationDegrees,
        theme = theme
    )
}

private fun DrawScope.drawStarBoardBody(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme
) {
    val outerPath = buildStarOutlinePath(center, outerRadius = scale * 13.65f, innerRadius = scale * 7.90f, rotationDegrees)
    val innerPath = buildStarOutlinePath(center, outerRadius = scale * 13.05f, innerRadius = scale * 7.50f, rotationDegrees)

    // Soft cast shadow of raised star onto the circular plinth
    drawPath(
        path = buildStarOutlinePath(
            center = center + Offset(0f, scale * 0.36f),
            outerRadius = scale * 13.75f,
            innerRadius = scale * 7.96f,
            rotationDegrees = rotationDegrees
        ),
        color = Color.Black.copy(alpha = 0.45f)
    )

    // Carved raised outer bevel rim
    drawPath(
        path = outerPath,
        brush = Brush.linearGradient(
            colors = listOf(theme.starRimLight, theme.starRimMid, theme.starRimDark),
            start = Offset(center.x - scale * 12f, center.y - scale * 12f),
            end = Offset(center.x + scale * 12f, center.y + scale * 12f)
        )
    )
    drawPath(
        path = outerPath,
        color = theme.filigreeBright.copy(alpha = 0.32f),
        style = Stroke(width = (scale * 0.09f).coerceAtLeast(1.1f))
    )

    // Playing surface material
    drawPath(
        path = innerPath,
        brush = Brush.radialGradient(
            colors = listOf(theme.surfaceLight, theme.surfaceMid, theme.surfaceDeep),
            center = center - Offset(scale * 2.4f, scale * 2.8f),
            radius = scale * 15.2f
        )
    )

    // Theme-specific procedural surface texture clipped inside the star
    clipPath(innerPath) {
        drawBoardSurfaceTexture(
            center = center,
            scale = scale,
            rotationDegrees = rotationDegrees,
            theme = theme
        )
    }

    // Crisp double metallic filigree inlay framing the star
    drawPath(
        path = innerPath,
        color = theme.filigreeBright.copy(alpha = 0.70f),
        style = Stroke(width = (scale * 0.14f).coerceAtLeast(1.5f))
    )
}

/**
 * Draws an inlaid central hexagon marquetry plate and subtle ornamental 6-point compass rose.
 */
private fun DrawScope.drawCenterHexMedallion(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme
) {
    val hexR = scale * 7.45f
    val hexPath = Path()
    for (i in 0 until 6) {
        val angle = (120.0 + i * 60.0 + rotationDegrees) * (PI / 180.0)
        val x = center.x + (hexR * cos(angle)).toFloat()
        val y = center.y + (hexR * sin(angle)).toFloat()
        if (i == 0) hexPath.moveTo(x, y) else hexPath.lineTo(x, y)
    }
    hexPath.close()

    drawPath(
        path = hexPath,
        color = theme.centerHexTint.copy(alpha = 0.22f)
    )
    drawPath(
        path = hexPath,
        color = theme.filigreeAccent.copy(alpha = 0.48f),
        style = Stroke(width = (scale * 0.11f).coerceAtLeast(1.2f))
    )

    // Ornamental concentric brass compass rings + subtle 6-spoke rosette around origin (0,0)
    drawCircle(
        color = theme.filigreeAccent.copy(alpha = 0.30f),
        radius = scale * 2.55f,
        center = center,
        style = Stroke(width = (scale * 0.08f).coerceAtLeast(1f))
    )
    drawCircle(
        color = theme.filigreeBright.copy(alpha = 0.36f),
        radius = scale * 1.15f,
        center = center,
        style = Stroke(width = (scale * 0.09f).coerceAtLeast(1f))
    )
    val miniStar = buildStarOutlinePath(center, outerRadius = scale * 2.45f, innerRadius = scale * 1.15f, rotationDegrees)
    drawPath(
        path = miniStar,
        color = theme.filigreeAccent.copy(alpha = 0.14f)
    )
    drawPath(
        path = miniStar,
        color = theme.filigreeBright.copy(alpha = 0.26f),
        style = Stroke(width = (scale * 0.07f).coerceAtLeast(0.9f))
    )
    drawThemeCenterOrnament(
        center = center,
        scale = scale,
        rotationDegrees = rotationDegrees,
        theme = theme
    )
}

private fun buildStarOutlinePath(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    rotationDegrees: Float
): Path {
    val path = Path()
    for (i in 0 until 12) {
        val baseAngleDeg = 90.0 + i * 30.0 + rotationDegrees
        val rad = baseAngleDeg * (PI / 180.0)
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val x = center.x + (r * cos(rad)).toFloat()
        val y = center.y + (r * sin(rad)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

private fun DrawScope.drawCornerInlaysAndBeacons(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    activeCorners: Set<StarCorner>,
    currentTurnCorner: StarCorner?,
    winnerGoalCorner: StarCorner?,
    beaconAlpha: Float,
    theme: BoardVisualTheme
) {
    val innerR = scale * 7.42f
    val outerR = scale * 12.92f
    for (corner in StarCorner.entries) {
        val isActive = corner in activeCorners
        val isCurrentTurnHome = corner == currentTurnCorner
        val isCurrentTurnGoal = currentTurnCorner != null && corner == currentTurnCorner.opposite()
        val isWinnerGoal = winnerGoalCorner != null && corner == winnerGoalCorner

        val tipAngleDeg = 90.0 + corner.id * 60.0 + rotationDegrees
        val leftAngleDeg = tipAngleDeg - 30.0
        val rightAngleDeg = tipAngleDeg + 30.0

        val tip = Offset(
            center.x + (outerR * cos(tipAngleDeg * PI / 180.0)).toFloat(),
            center.y + (outerR * sin(tipAngleDeg * PI / 180.0)).toFloat()
        )
        val left = Offset(
            center.x + (innerR * cos(leftAngleDeg * PI / 180.0)).toFloat(),
            center.y + (innerR * sin(leftAngleDeg * PI / 180.0)).toFloat()
        )
        val right = Offset(
            center.x + (innerR * cos(rightAngleDeg * PI / 180.0)).toFloat(),
            center.y + (innerR * sin(rightAngleDeg * PI / 180.0)).toFloat()
        )

        val triPath = Path().apply {
            moveTo(tip.x, tip.y)
            lineTo(left.x, left.y)
            lineTo(right.x, right.y)
            close()
        }

        val palette = corner.marblePalette()
        val baseAlpha = when {
            isWinnerGoal -> theme.cornerInlayAlphaActive + 0.16f * beaconAlpha
            isCurrentTurnHome -> theme.cornerInlayAlphaActive + 0.14f * beaconAlpha
            isCurrentTurnGoal -> theme.cornerInlayAlphaActive + 0.08f * beaconAlpha
            isActive -> theme.cornerInlayAlphaActive
            else -> theme.cornerInlayAlphaInactive
        }

        // Rich gradient jewel stain fading from tip toward center
        drawPath(
            path = triPath,
            brush = Brush.radialGradient(
                colors = listOf(
                    palette.primary.copy(alpha = baseAlpha * 1.25f),
                    palette.primary.copy(alpha = baseAlpha * 0.55f)
                ),
                center = tip,
                radius = scale * 7.5f
            )
        )

        // Crisp triangle border (illuminated when it's this corner's turn or winning goal)
        drawPath(
            path = triPath,
            color = if (isCurrentTurnHome || isWinnerGoal) {
                theme.filigreeBright.copy(alpha = 0.55f + 0.40f * beaconAlpha)
            } else {
                palette.primary.copy(alpha = if (isActive) 0.52f else 0.16f)
            },
            style = Stroke(
                width = (scale * if (isCurrentTurnHome || isWinnerGoal) 0.15f else 0.09f).coerceAtLeast(1.1f)
            )
        )

        // Small jewel tip gem embedded on the rim right outside active corners
        if (isActive) {
            val gemPos = Offset(
                center.x + (scale * 13.78f * cos(tipAngleDeg * PI / 180.0)).toFloat(),
                center.y + (scale * 13.78f * sin(tipAngleDeg * PI / 180.0)).toFloat()
            )
            val gemR = scale * if (isCurrentTurnHome) 0.42f else 0.30f
            if (isCurrentTurnHome) {
                drawCircle(
                    color = palette.highlight.copy(alpha = 0.45f * beaconAlpha),
                    radius = gemR * 2.1f,
                    center = gemPos
                )
            }
            drawCircle(
                color = theme.filigreeBright,
                radius = gemR * 1.25f,
                center = gemPos
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(palette.highlight, palette.primary, palette.deep),
                    center = gemPos - Offset(gemR * 0.25f, gemR * 0.25f),
                    radius = gemR * 1.3f
                ),
                radius = gemR,
                center = gemPos
            )
        }
    }
}

private fun DrawScope.drawRecessedHole(
    center: Offset,
    radius: Float,
    cornerTint: Color?,
    theme: BoardVisualTheme
) {
    // Beveled carved wood/stone lower lip catch-light
    drawCircle(
        color = theme.holeLipHighlight,
        radius = radius * 1.07f,
        center = center + Offset(radius * 0.09f, radius * 0.12f)
    )
    // Recessed concave socket
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.holeRecess, theme.holeInnerShadow),
            center = center + Offset(radius * 0.24f, radius * 0.26f),
            radius = radius * 1.20f
        ),
        radius = radius,
        center = center
    )
    if (cornerTint != null) {
        drawCircle(
            color = cornerTint.copy(alpha = 0.34f),
            radius = radius * 0.62f,
            center = center
        )
    }
}
