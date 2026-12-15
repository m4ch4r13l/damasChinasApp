package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.ArcanePower
import com.example.game.ArcanePowerEvent
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PieceStyle
import com.example.game.StarCorner
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * Returns board coordinates whose static marble should stay hidden during the in-flight
 * phase of a movement/teleport/swap Arcane power animation so pieces visibly animate
 * instead of snapping instantaneously.
 */
fun arcaneHiddenStaticCoords(
    event: ArcanePowerEvent?,
    progress: Float
): Set<HexCoord> {
    if (event == null || event.isPickup || event.blockedByShield || progress >= 1f) {
        return emptySet()
    }
    return when (event.power) {
        ArcanePower.GOAL_MAGNET -> {
            if (event.focusCoords.size >= 2 && progress < 0.72f) setOf(event.focusCoords[1])
            else emptySet()
        }
        ArcanePower.PUSHBACK -> {
            if (event.focusCoords.size >= 2 && progress < 0.65f) setOf(event.focusCoords[1])
            else emptySet()
        }
        ArcanePower.SHOVE_JUMP -> {
            if (event.focusCoords.size >= 2 && progress < 0.65f) {
                buildSet {
                    var i = 1
                    while (i < event.focusCoords.size) {
                        add(event.focusCoords[i])
                        i += 2
                    }
                }
            } else emptySet()
        }
        ArcanePower.CROSS_SWAP -> {
            if (event.focusCoords.size >= 2 && progress < 0.74f) {
                setOf(event.focusCoords[0], event.focusCoords[1])
            } else emptySet()
        }
        else -> emptySet()
    }
}

/**
 * Renders rich, signature Canvas visual effects for every Batalla Arcano power launch,
 * Magic Shield deflection, and rune absorption directly over the game board.
 */
fun DrawScope.drawArcanePowerVfx(
    event: ArcanePowerEvent,
    progress: Float,
    gameState: GameState,
    boardCenter: Offset,
    scale: Float,
    marbleRadius: Float,
    pieceStyle: PieceStyle,
    boardTheme: BoardVisualTheme,
    coordToPos: (HexCoord) -> Offset
) {
    val t = progress.coerceIn(0f, 1f)
    if (t >= 1f) return

    val power = event.power
    val accent = when {
        event.blockedByShield -> Color(0xFFFFD54F)
        power != null -> power.accentColor
        else -> ArcaneGlowViolet
    }

    // Subtle atmospheric radial flash across the board when a power is launched
    if (!event.isPickup) {
        val flashAlpha = sin(segmentProgress(t, 0f, 0.42f) * PI).toFloat() * 0.22f
        if (flashAlpha > 0.005f) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accent.copy(alpha = flashAlpha),
                        accent.copy(alpha = flashAlpha * 0.35f),
                        Color.Transparent
                    ),
                    center = boardCenter,
                    radius = scale * 12.2f
                ),
                radius = scale * 12.2f,
                center = boardCenter
            )
        }
    }

    val actorCorner = gameState.players.firstOrNull { it.slot == event.actorSlot }?.corner
    val actorPieceCoords = if (actorCorner != null) {
        gameState.board.entries.filter { it.value == actorCorner }.map { it.key }
    } else emptyList()

    // 1. Rune Pickup sparkle burst
    if (event.isPickup) {
        val pos = event.focusCoords.firstOrNull()?.let(coordToPos) ?: boardCenter
        drawRunePickupVfx(pos = pos, t = t, accent = accent, scale = scale, marbleRadius = marbleRadius)
        return
    }

    // 2. Magic Shield deflection VFX
    if (event.blockedByShield) {
        val targets = event.focusCoords.map(coordToPos).ifEmpty { listOf(boardCenter) }
        val casterOrigin = actorCorner?.let { coordToPos(it.tip) } ?: boardCenter
        drawShieldBlockVfx(
            casterOrigin = casterOrigin,
            targets = targets,
            incomingColor = power?.accentColor ?: Color(0xFFFF5252),
            t = t,
            scale = scale,
            marbleRadius = marbleRadius
        )
        return
    }

    // 3. Dedicated VFX per power (all 12 powers)
    when (power) {
        ArcanePower.PHANTOM_JUMP -> drawPhantomJumpVfx(
            piecePositions = actorPieceCoords.map(coordToPos),
            boardCenter = boardCenter,
            t = t,
            scale = scale,
            marbleRadius = marbleRadius
        )

        ArcanePower.DOUBLE_STEP -> {
            val goalPos = actorCorner?.let { coordToPos(it.opposite().tip) } ?: boardCenter
            drawDoubleStepVfx(
                piecePositions = actorPieceCoords.map(coordToPos),
                goalPos = goalPos,
                t = t,
                scale = scale,
                marbleRadius = marbleRadius
            )
        }

        ArcanePower.GOAL_MAGNET -> {
            val fromHex = event.focusCoords.getOrNull(0)
            val toHex = event.focusCoords.getOrNull(1)
            if (fromHex != null && toHex != null) {
                val movedCorner = gameState.board[toHex] ?: actorCorner ?: StarCorner.BOTTOM
                val goalPos = coordToPos(movedCorner.opposite().tip)
                drawGoalMagnetVfx(
                    fromPos = coordToPos(fromHex),
                    toPos = coordToPos(toHex),
                    goalPos = goalPos,
                    pieceCorner = movedCorner,
                    pieceStyle = pieceStyle,
                    boardTheme = boardTheme,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            }
        }

        ArcanePower.CROSS_SWAP -> {
            val ownOrigHex = event.focusCoords.getOrNull(0)
            val enemyOrigHex = event.focusCoords.getOrNull(1)
            if (ownOrigHex != null && enemyOrigHex != null) {
                // After swap, own marble now sits at enemyOrigHex and enemy marble sits at ownOrigHex
                val ownCorner = gameState.board[enemyOrigHex] ?: actorCorner ?: StarCorner.BOTTOM
                val enemyCorner = gameState.board[ownOrigHex] ?: StarCorner.TOP
                drawCrossSwapVfx(
                    posA = coordToPos(ownOrigHex),
                    posB = coordToPos(enemyOrigHex),
                    cornerA = ownCorner,
                    cornerB = enemyCorner,
                    pieceStyle = pieceStyle,
                    boardTheme = boardTheme,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            }
        }

        ArcanePower.FREEZE -> {
            val pos = event.focusCoords.firstOrNull()?.let(coordToPos) ?: boardCenter
            drawFreezeVfx(pos = pos, t = t, scale = scale, marbleRadius = marbleRadius)
        }

        ArcanePower.PUSHBACK -> {
            val fromHex = event.focusCoords.getOrNull(0)
            val toHex = event.focusCoords.getOrNull(1)
            if (fromHex != null && toHex != null) {
                val victimCorner = gameState.board[toHex] ?: StarCorner.TOP
                drawPushbackVfx(
                    fromPos = coordToPos(fromHex),
                    toPos = coordToPos(toHex),
                    victimCorner = victimCorner,
                    pieceStyle = pieceStyle,
                    boardTheme = boardTheme,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            }
        }

        ArcanePower.ARCANE_WALL -> {
            val pos = event.focusCoords.firstOrNull()?.let(coordToPos) ?: boardCenter
            drawArcaneWallEruptionVfx(pos = pos, t = t, scale = scale, marbleRadius = marbleRadius)
        }

        ArcanePower.STOLEN_TURN -> {
            val victimPos = event.focusCoords.firstOrNull()?.let(coordToPos) ?: boardCenter
            val casterPos = actorCorner?.let { coordToPos(it.tip) } ?: boardCenter
            drawStolenTurnVfx(
                victimPos = victimPos,
                casterPos = casterPos,
                t = t,
                scale = scale,
                marbleRadius = marbleRadius
            )
        }

        ArcanePower.DECOY_ANCHOR -> {
            val pos = event.focusCoords.firstOrNull()?.let(coordToPos) ?: boardCenter
            val decoyColor = (actorCorner ?: StarCorner.BOTTOM).marblePalette().highlight
            drawDecoyAnchorVfx(
                pos = pos,
                decoyAccent = decoyColor,
                t = t,
                scale = scale,
                marbleRadius = marbleRadius
            )
        }

        ArcanePower.MAGIC_SHIELD -> {
            val positions = actorPieceCoords.map(coordToPos)
            val origin = actorCorner?.let { coordToPos(it.tip) } ?: boardCenter
            drawMagicShieldCastVfx(
                piecePositions = positions,
                casterOrigin = origin,
                t = t,
                scale = scale,
                marbleRadius = marbleRadius
            )
        }

        ArcanePower.POWER_THEFT -> {
            val casterPos = actorCorner?.let { coordToPos(it.tip) } ?: boardCenter
            val victimPos = event.focusCoords.firstOrNull()?.let(coordToPos)
            if (victimPos != null) {
                drawPowerTheftVfx(
                    victimPos = victimPos,
                    casterPos = casterPos,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            } else {
                // Fallback into Paso Doble when no rival held powers
                val goalPos = actorCorner?.let { coordToPos(it.opposite().tip) } ?: boardCenter
                drawDoubleStepVfx(
                    piecePositions = actorPieceCoords.map(coordToPos),
                    goalPos = goalPos,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            }
        }

        ArcanePower.SHOVE_JUMP -> {
            if (event.focusCoords.size >= 2) {
                var i = 0
                while (i + 1 < event.focusCoords.size) {
                    val fromHex = event.focusCoords[i]
                    val toHex = event.focusCoords[i + 1]
                    val victimCorner = gameState.board[toHex] ?: StarCorner.TOP
                    drawPushbackVfx(
                        fromPos = coordToPos(fromHex),
                        toPos = coordToPos(toHex),
                        victimCorner = victimCorner,
                        pieceStyle = pieceStyle,
                        boardTheme = boardTheme,
                        t = t,
                        scale = scale,
                        marbleRadius = marbleRadius
                    )
                    i += 2
                }
            } else {
                val goalPos = actorCorner?.let { coordToPos(it.opposite().tip) } ?: boardCenter
                drawShoveJumpCastVfx(
                    piecePositions = actorPieceCoords.map(coordToPos),
                    goalPos = goalPos,
                    t = t,
                    scale = scale,
                    marbleRadius = marbleRadius
                )
            }
        }

        null -> Unit
    }
}

private fun DrawScope.drawRunePickupVfx(
    pos: Offset,
    t: Float,
    accent: Color,
    scale: Float,
    marbleRadius: Float
) {
    val expand = easeOutCubic(t)
    val fade = (1f - t).coerceIn(0f, 1f)

    // Radiant golden-accent halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = fade * 0.85f),
                accent.copy(alpha = fade * 0.55f),
                Color.Transparent
            ),
            center = pos,
            radius = marbleRadius * (1.2f + expand * 2.4f)
        ),
        radius = marbleRadius * (1.2f + expand * 2.4f),
        center = pos
    )

    // Expanding double rune rings
    drawCircle(
        color = accent.copy(alpha = fade * 0.92f),
        radius = marbleRadius * (0.9f + expand * 2.2f),
        center = pos,
        style = Stroke(width = scale * 0.16f * (1f - t * 0.5f))
    )
    drawCircle(
        color = Color(0xFFFFE082).copy(alpha = fade * 0.78f),
        radius = marbleRadius * (0.55f + expand * 1.45f),
        center = pos,
        style = Stroke(width = scale * 0.10f)
    )

    // 10 rising sparkling motes spiraling outward
    for (i in 0 until 10) {
        val baseAngle = (i / 10f) * (2f * PI.toFloat()) + t * 2.4f
        val dist = marbleRadius * (0.6f + expand * (1.6f + (i % 3) * 0.45f))
        val lift = expand * scale * (0.7f + (i % 2) * 0.5f)
        val sparkPos = Offset(
            pos.x + cos(baseAngle) * dist,
            pos.y + sin(baseAngle) * dist - lift
        )
        drawSparkStar(
            center = sparkPos,
            radius = scale * (0.24f - t * 0.12f).coerceAtLeast(0.06f),
            color = if (i % 2 == 0) accent else Color(0xFFFFF59D),
            alpha = fade
        )
    }
}

private fun DrawScope.drawShieldBlockVfx(
    casterOrigin: Offset,
    targets: List<Offset>,
    incomingColor: Color,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val gold = Color(0xFFFFD54F)
    val warmWhite = Color(0xFFFFF8E1)
    val boltT = segmentProgress(t, 0f, 0.34f)
    val shieldT = segmentProgress(t, 0.22f, 0.96f)
    val shatterT = segmentProgress(t, 0.30f, 1f)

    for (target in targets) {
        // Incoming sabotage bolt gets intercepted right before target
        if (boltT in 0.01f..0.99f) {
            val head = lerpOffset(casterOrigin, target, easeOutCubic(boltT))
            val tail = lerpOffset(casterOrigin, target, (easeOutCubic(boltT) - 0.26f).coerceAtLeast(0f))
            drawLine(
                color = incomingColor.copy(alpha = 0.85f * (1f - boltT * 0.4f)),
                start = tail,
                end = head,
                strokeWidth = scale * 0.24f,
                cap = StrokeCap.Round
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.9f),
                radius = scale * 0.26f,
                center = head
            )
        }

        // Golden hexagonal Aegis barrier flashes & deflects
        if (shieldT > 0f) {
            val shieldAlpha = sin(shieldT * PI).toFloat().coerceIn(0f, 1f)
            val hexRadius = marbleRadius * (1.35f + easeOutBack(shieldT.coerceAtMost(0.45f) / 0.45f) * 0.85f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        warmWhite.copy(alpha = shieldAlpha * 0.52f),
                        gold.copy(alpha = shieldAlpha * 0.34f),
                        Color.Transparent
                    ),
                    center = target,
                    radius = hexRadius * 1.55f
                ),
                radius = hexRadius * 1.55f,
                center = target
            )
            drawRegularPolygon(
                center = target,
                radius = hexRadius,
                sides = 6,
                rotationRad = -PI.toFloat() / 6f + shieldT * 0.4f,
                color = gold.copy(alpha = shieldAlpha * 0.95f),
                strokeWidth = scale * 0.20f
            )
            drawRegularPolygon(
                center = target,
                radius = hexRadius * 0.76f,
                sides = 6,
                rotationRad = PI.toFloat() / 6f - shieldT * 0.3f,
                color = warmWhite.copy(alpha = shieldAlpha * 0.72f),
                strokeWidth = scale * 0.10f
            )
        }

        // Golden shield shatter sparks
        if (shatterT > 0f) {
            val fade = (1f - shatterT).coerceIn(0f, 1f)
            val exp = easeOutCubic(shatterT)
            drawCircle(
                color = gold.copy(alpha = fade * 0.78f),
                radius = marbleRadius * (1.2f + exp * 2.5f),
                center = target,
                style = Stroke(width = scale * 0.14f * fade)
            )
            for (i in 0 until 8) {
                val angle = (i / 8f) * (2f * PI.toFloat()) + 0.3f
                val d = marbleRadius * (1.0f + exp * 2.3f)
                val shardPos = Offset(target.x + cos(angle) * d, target.y + sin(angle) * d)
                drawRegularPolygon(
                    center = shardPos,
                    radius = scale * (0.24f * fade).coerceAtLeast(0.05f),
                    sides = 6,
                    rotationRad = angle + exp * 2.5f,
                    color = if (i % 2 == 0) gold.copy(alpha = fade) else warmWhite.copy(alpha = fade),
                    strokeWidth = scale * 0.08f
                )
            }
        }
    }
}

private fun DrawScope.drawPhantomJumpVfx(
    piecePositions: List<Offset>,
    boardCenter: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val cyan = Color(0xFF81D4FA)
    val electric = Color(0xFFE1F5FE)
    val exp = easeOutCubic(t)
    val fade = (1f - t).coerceIn(0f, 1f)

    // Expanding spectral shockwave from center
    drawCircle(
        color = cyan.copy(alpha = fade * 0.42f),
        radius = scale * (1.8f + exp * 10.5f),
        center = boardCenter,
        style = Stroke(width = scale * 0.18f * fade)
    )

    // Ghostly aura & rising phantom echoes on every caster piece
    for ((idx, pos) in piecePositions.withIndex()) {
        val localT = segmentProgress(t, (idx % 4) * 0.05f, 0.85f)
        if (localT <= 0f) continue
        val localFade = (1f - localT).coerceIn(0f, 1f)
        val localExp = easeOutCubic(localT)
        val ghostLift = Offset(pos.x, pos.y - localExp * scale * 0.85f)

        drawCircle(
            color = cyan.copy(alpha = localFade * 0.78f),
            radius = marbleRadius * (0.95f + localExp * 0.95f),
            center = pos,
            style = Stroke(width = scale * 0.13f * localFade)
        )
        drawCircle(
            color = electric.copy(alpha = localFade * 0.55f),
            radius = marbleRadius * 0.72f,
            center = ghostLift,
            style = Stroke(width = scale * 0.10f)
        )
    }

    // Crackling lightning arcs connecting first several caster pieces
    val arcT = segmentProgress(t, 0.08f, 0.72f)
    if (arcT in 0.01f..0.99f && piecePositions.size >= 2) {
        val arcAlpha = sin(arcT * PI).toFloat()
        val count = (piecePositions.size - 1).coerceAtMost(5)
        for (i in 0 until count) {
            drawJaggedArc(
                start = piecePositions[i],
                end = piecePositions[i + 1],
                color = electric.copy(alpha = arcAlpha * 0.85f),
                glowColor = cyan.copy(alpha = arcAlpha * 0.45f),
                strokeWidth = scale * 0.11f,
                jitter = scale * 0.42f,
                seed = i * 31 + (t * 14f).toInt()
            )
        }
    }
}

private fun DrawScope.drawDoubleStepVfx(
    piecePositions: List<Offset>,
    goalPos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val aqua = Color(0xFF4DD0E1)
    val gold = Color(0xFFFFE082)
    val wave1 = segmentProgress(t, 0f, 0.65f)
    val wave2 = segmentProgress(t, 0.24f, 0.96f)

    for (pos in piecePositions) {
        if (wave1 in 0.01f..0.99f) {
            val f1 = 1f - wave1
            drawCircle(
                color = aqua.copy(alpha = f1 * 0.82f),
                radius = marbleRadius * (0.9f + easeOutCubic(wave1) * 1.15f),
                center = pos,
                style = Stroke(width = scale * 0.14f * f1)
            )
        }
        if (wave2 in 0.01f..0.99f) {
            val f2 = 1f - wave2
            drawCircle(
                color = gold.copy(alpha = f2 * 0.86f),
                radius = marbleRadius * (0.9f + easeOutCubic(wave2) * 1.35f),
                center = pos,
                style = Stroke(width = scale * 0.12f * f2)
            )
        }
        // Twin speed chevrons gliding forward toward goal
        val angle = atan2(goalPos.y - pos.y, goalPos.x - pos.x)
        val chevT = segmentProgress(t, 0.10f, 0.85f)
        if (chevT in 0.01f..0.99f) {
            val alpha = sin(chevT * PI).toFloat()
            val forward = Offset(cos(angle), sin(angle))
            val perp = Offset(-sin(angle), cos(angle))
            for (step in 0..1) {
                val dist = marbleRadius * (0.5f + easeOutCubic(chevT) * 1.1f + step * 0.42f)
                val tip = pos + forward * dist
                val left = tip - forward * (scale * 0.34f) + perp * (scale * 0.34f)
                val right = tip - forward * (scale * 0.34f) - perp * (scale * 0.34f)
                val chevron = Path().apply {
                    moveTo(left.x, left.y)
                    lineTo(tip.x, tip.y)
                    lineTo(right.x, right.y)
                }
                drawPath(
                    path = chevron,
                    color = (if (step == 0) aqua else gold).copy(alpha = alpha * 0.92f),
                    style = Stroke(width = scale * 0.12f, cap = StrokeCap.Round, join = StrokeJoin.Round)
                )
            }
        }
    }
}

private fun DrawScope.drawGoalMagnetVfx(
    fromPos: Offset,
    toPos: Offset,
    goalPos: Offset,
    pieceCorner: StarCorner,
    pieceStyle: PieceStyle,
    boardTheme: BoardVisualTheme,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val gold = Color(0xFFFFCA28)
    val amberGlow = Color(0xFFFFF59D)

    // Magnetic waves pulsing inward from goal corner
    val fieldT = segmentProgress(t, 0f, 0.75f)
    if (fieldT in 0.01f..0.99f) {
        val alpha = sin(fieldT * PI).toFloat()
        for (ring in 0..2) {
            val rPhase = ((fieldT * 1.4f + ring * 0.33f) % 1f)
            val radius = scale * (4.6f - rPhase * 3.8f)
            drawCircle(
                color = gold.copy(alpha = alpha * (1f - rPhase) * 0.65f),
                radius = radius,
                center = goalPos,
                style = Stroke(width = scale * 0.13f)
            )
        }
    }

    // Golden magnetic tractor beam curving from fromPos -> toPos -> goalPos
    val beamT = segmentProgress(t, 0.05f, 0.78f)
    if (beamT in 0.01f..0.99f) {
        val beamAlpha = sin(beamT * PI).toFloat()
        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(gold.copy(alpha = 0.25f * beamAlpha), amberGlow.copy(alpha = 0.85f * beamAlpha)),
                start = fromPos,
                end = toPos
            ),
            start = fromPos,
            end = toPos,
            strokeWidth = scale * 0.34f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color.White.copy(alpha = beamAlpha * 0.78f),
            start = fromPos,
            end = toPos,
            strokeWidth = scale * 0.11f,
            cap = StrokeCap.Round
        )
    }

    // In-flight piece pulled smoothly from fromPos to toPos
    val travelT = segmentProgress(t, 0.12f, 0.72f)
    if (t < 0.72f) {
        val eased = easeInOutCubic(travelT)
        val arcLift = sin(eased * PI).toFloat() * scale * 0.75f
        val ground = lerpOffset(fromPos, toPos, eased)
        val lifted = Offset(ground.x, ground.y - arcLift)

        // Glowing golden magnetic aura around pulled piece
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(amberGlow.copy(alpha = 0.75f), gold.copy(alpha = 0.35f), Color.Transparent),
                center = lifted,
                radius = marbleRadius * 1.9f
            ),
            radius = marbleRadius * 1.9f,
            center = lifted
        )
        drawStyledPiece(
            style = pieceStyle,
            center = lifted,
            shadowCenter = ground + Offset(scale * 0.16f, scale * 0.30f),
            radius = marbleRadius * (1.0f + sin(eased * PI).toFloat() * 0.14f),
            palette = pieceCorner.marblePalette(),
            isSelected = true,
            pulse = 1.05f,
            subtleTurnGlow = false,
            filigreeBright = boardTheme.filigreeBright
        )
    }

    // Golden landing burst at toPos
    val burstT = segmentProgress(t, 0.66f, 1f)
    if (burstT > 0f) {
        val fade = 1f - burstT
        val exp = easeOutCubic(burstT)
        drawCircle(
            color = gold.copy(alpha = fade * 0.92f),
            radius = marbleRadius * (1.0f + exp * 2.1f),
            center = toPos,
            style = Stroke(width = scale * 0.18f * fade)
        )
        for (i in 0 until 8) {
            val ang = (i / 8f) * (2f * PI.toFloat())
            val d = marbleRadius * (0.9f + exp * 2.0f)
            drawSparkStar(
                center = Offset(toPos.x + cos(ang) * d, toPos.y + sin(ang) * d),
                radius = scale * 0.24f * fade,
                color = if (i % 2 == 0) gold else amberGlow,
                alpha = fade
            )
        }
    }
}

private fun DrawScope.drawCrossSwapVfx(
    posA: Offset,
    posB: Offset,
    cornerA: StarCorner,
    cornerB: StarCorner,
    pieceStyle: PieceStyle,
    boardTheme: BoardVisualTheme,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val emerald = Color(0xFF69F0AE)
    val coral = Color(0xFFFF8A65)
    val mid = Offset((posA.x + posB.x) * 0.5f, (posA.y + posB.y) * 0.5f)
    val dx = posB.x - posA.x
    val dy = posB.y - posA.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val perp = Offset(-dy / dist, dx / dist)
    val bow = (dist * 0.34f).coerceIn(scale * 1.1f, scale * 3.4f)

    val ctrl1 = mid + perp * bow
    val ctrl2 = mid - perp * bow

    // Glowing twin opposing cross-swap ribbon arcs
    val ribbonT = segmentProgress(t, 0.04f, 0.84f)
    if (ribbonT in 0.01f..0.99f) {
        val alpha = sin(ribbonT * PI).toFloat()
        val p1 = Path().apply {
            moveTo(posA.x, posA.y)
            quadraticTo(ctrl1.x, ctrl1.y, posB.x, posB.y)
        }
        val p2 = Path().apply {
            moveTo(posB.x, posB.y)
            quadraticTo(ctrl2.x, ctrl2.y, posA.x, posA.y)
        }
        drawPath(p1, color = emerald.copy(alpha = alpha * 0.36f), style = Stroke(width = scale * 0.42f, cap = StrokeCap.Round))
        drawPath(p1, color = Color(0xFFB9F6CA).copy(alpha = alpha * 0.90f), style = Stroke(width = scale * 0.14f, cap = StrokeCap.Round))
        drawPath(p2, color = coral.copy(alpha = alpha * 0.36f), style = Stroke(width = scale * 0.42f, cap = StrokeCap.Round))
        drawPath(p2, color = Color(0xFFFFCCBC).copy(alpha = alpha * 0.90f), style = Stroke(width = scale * 0.14f, cap = StrokeCap.Round))
    }

    // Orbiting swapped pieces in flight (own marble A -> B, enemy marble B -> A)
    val orbitT = segmentProgress(t, 0.08f, 0.74f)
    if (t < 0.74f) {
        val e = easeInOutCubic(orbitT)
        val pA = quadBezier(posA, ctrl1, posB, e)
        val pB = quadBezier(posB, ctrl2, posA, e)
        val lift = sin(e * PI).toFloat() * scale * 0.62f

        for ((pt, corner, aura) in listOf(
            Triple(pA, cornerA, emerald),
            Triple(pB, cornerB, coral)
        )) {
            val lifted = Offset(pt.x, pt.y - lift)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.60f), aura.copy(alpha = 0.32f), Color.Transparent),
                    center = lifted,
                    radius = marbleRadius * 1.85f
                ),
                radius = marbleRadius * 1.85f,
                center = lifted
            )
            drawStyledPiece(
                style = pieceStyle,
                center = lifted,
                shadowCenter = pt + Offset(scale * 0.14f, scale * 0.28f),
                radius = marbleRadius * (1.0f + sin(e * PI).toFloat() * 0.14f),
                palette = corner.marblePalette(),
                isSelected = true,
                pulse = 1.04f,
                subtleTurnGlow = false,
                filigreeBright = boardTheme.filigreeBright
            )
        }
    }

    // Twin landing bursts at both hexes
    val landT = segmentProgress(t, 0.70f, 1f)
    if (landT > 0f) {
        val fade = 1f - landT
        val exp = easeOutCubic(landT)
        for ((anchor, ringCol) in listOf(posA to coral, posB to emerald)) {
            drawCircle(
                color = ringCol.copy(alpha = fade * 0.92f),
                radius = marbleRadius * (1.0f + exp * 2.0f),
                center = anchor,
                style = Stroke(width = scale * 0.16f * fade)
            )
            for (i in 0 until 6) {
                val ang = (i / 6f) * (2f * PI.toFloat()) + exp * 0.8f
                val d = marbleRadius * (0.8f + exp * 1.8f)
                drawSparkStar(
                    center = Offset(anchor.x + cos(ang) * d, anchor.y + sin(ang) * d),
                    radius = scale * 0.22f * fade,
                    color = if (i % 2 == 0) ringCol else Color.White,
                    alpha = fade
                )
            }
        }
    }
}

private fun DrawScope.drawFreezeVfx(
    pos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val iceCyan = Color(0xFF4FC3F7)
    val frostWhite = Color(0xFFE1F5FE)

    // 1. Six converging icicle spears snapping inward onto the marble
    val spearT = segmentProgress(t, 0f, 0.38f)
    if (spearT in 0.01f..0.99f) {
        val e = easeOutCubic(spearT)
        val alpha = sin(spearT * PI).toFloat().coerceIn(0f, 1f)
        for (i in 0 until 6) {
            val ang = (i / 6f) * (2f * PI.toFloat()) - PI.toFloat() / 6f
            val outerDist = marbleRadius * (4.0f - e * 2.9f)
            val innerDist = marbleRadius * (2.4f - e * 1.9f)
            val start = Offset(pos.x + cos(ang) * outerDist, pos.y + sin(ang) * outerDist)
            val tip = Offset(pos.x + cos(ang) * innerDist, pos.y + sin(ang) * innerDist)
            drawLine(
                color = iceCyan.copy(alpha = alpha * 0.90f),
                start = start,
                end = tip,
                strokeWidth = scale * 0.20f,
                cap = StrokeCap.Round
            )
            drawLine(
                color = frostWhite.copy(alpha = alpha * 0.95f),
                start = start,
                end = tip,
                strokeWidth = scale * 0.08f,
                cap = StrokeCap.Round
            )
        }
    }

    // 2. Freezing nova & rotating 6-pointed snowflake sigil
    val novaT = segmentProgress(t, 0.26f, 0.96f)
    if (novaT > 0f) {
        val fade = (1f - novaT).coerceIn(0f, 1f)
        val exp = easeOutCubic(novaT)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    frostWhite.copy(alpha = fade * 0.85f),
                    iceCyan.copy(alpha = fade * 0.48f),
                    Color.Transparent
                ),
                center = pos,
                radius = marbleRadius * (1.2f + exp * 2.5f)
            ),
            radius = marbleRadius * (1.2f + exp * 2.5f),
            center = pos
        )

        val flakeRadius = marbleRadius * (1.15f + exp * 1.35f)
        val rot = exp * 0.65f
        for (i in 0 until 6) {
            val ang = (i / 6f) * (2f * PI.toFloat()) + rot
            val tip = Offset(pos.x + cos(ang) * flakeRadius, pos.y + sin(ang) * flakeRadius)
            drawLine(
                color = frostWhite.copy(alpha = fade * 0.92f),
                start = pos,
                end = tip,
                strokeWidth = scale * 0.13f * fade,
                cap = StrokeCap.Round
            )
            // Snowflake side barbs
            val midPt = lerpOffset(pos, tip, 0.62f)
            for (side in listOf(-0.6f, 0.6f)) {
                val bAng = ang + side
                val barbEnd = Offset(
                    midPt.x + cos(bAng) * flakeRadius * 0.34f,
                    midPt.y + sin(bAng) * flakeRadius * 0.34f
                )
                drawLine(
                    color = iceCyan.copy(alpha = fade * 0.88f),
                    start = midPt,
                    end = barbEnd,
                    strokeWidth = scale * 0.09f * fade,
                    cap = StrokeCap.Round
                )
            }
        }

        // Frosty ice crystals bursting outward
        for (i in 0 until 10) {
            val ang = (i / 10f) * (2f * PI.toFloat()) + 0.2f
            val d = marbleRadius * (0.9f + exp * (2.0f + (i % 3) * 0.45f))
            val p = Offset(pos.x + cos(ang) * d, pos.y + sin(ang) * d)
            drawRegularPolygon(
                center = p,
                radius = scale * (0.20f * fade).coerceAtLeast(0.04f),
                sides = 4,
                rotationRad = ang + exp * 2.2f,
                color = if (i % 2 == 0) frostWhite.copy(alpha = fade) else iceCyan.copy(alpha = fade),
                strokeWidth = scale * 0.07f
            )
        }
    }
}

private fun DrawScope.drawPushbackVfx(
    fromPos: Offset,
    toPos: Offset,
    victimCorner: StarCorner,
    pieceStyle: PieceStyle,
    boardTheme: BoardVisualTheme,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val orange = Color(0xFFFF8A65)
    val flare = Color(0xFFFFE0B2)
    val dx = toPos.x - fromPos.x
    val dy = toPos.y - fromPos.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val dir = Offset(dx / dist, dy / dist)
    val perp = Offset(-dir.y, dir.x)

    // 1. Blazing shockwave blast behind fromPos
    val blastT = segmentProgress(t, 0f, 0.42f)
    if (blastT in 0.01f..0.99f) {
        val fade = 1f - blastT
        val exp = easeOutCubic(blastT)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(flare.copy(alpha = fade * 0.85f), orange.copy(alpha = fade * 0.45f), Color.Transparent),
                center = fromPos,
                radius = marbleRadius * (1.2f + exp * 2.1f)
            ),
            radius = marbleRadius * (1.2f + exp * 2.1f),
            center = fromPos
        )
        // Kinetic blast arc pushing toward toPos
        for (k in 0..2) {
            val offset = dir * (marbleRadius * (0.4f + exp * 1.4f + k * 0.45f))
            val c = fromPos + offset
            val spread = marbleRadius * (0.8f + k * 0.3f)
            val arcPath = Path().apply {
                val pStart = c + perp * spread - dir * (scale * 0.35f)
                val pEnd = c - perp * spread - dir * (scale * 0.35f)
                moveTo(pStart.x, pStart.y)
                quadraticTo(c.x + dir.x * scale * 0.35f, c.y + dir.y * scale * 0.35f, pEnd.x, pEnd.y)
            }
            drawPath(
                path = arcPath,
                color = (if (k == 0) flare else orange).copy(alpha = fade * (0.9f - k * 0.22f)),
                style = Stroke(width = scale * 0.14f, cap = StrokeCap.Round)
            )
        }
    }

    // 2. Victim piece pushed rapidly along fromPos -> toPos with speed streaks
    val slideT = segmentProgress(t, 0.12f, 0.65f)
    if (t < 0.65f) {
        val e = easeOutCubic(slideT)
        val current = lerpOffset(fromPos, toPos, e)
        for (lane in -2..2) {
            val trailStart = lerpOffset(fromPos, current, 0.2f) + perp * (lane * scale * 0.26f)
            val trailEnd = current - dir * (marbleRadius * 0.5f) + perp * (lane * scale * 0.22f)
            drawLine(
                color = orange.copy(alpha = (1f - e * 0.5f) * 0.65f),
                start = trailStart,
                end = trailEnd,
                strokeWidth = scale * 0.09f,
                cap = StrokeCap.Round
            )
        }
        drawStyledPiece(
            style = pieceStyle,
            center = current,
            shadowCenter = current + Offset(scale * 0.18f, scale * 0.26f),
            radius = marbleRadius * 1.04f,
            palette = victimCorner.marblePalette(),
            isSelected = false,
            pulse = 1f,
            subtleTurnGlow = false,
            filigreeBright = boardTheme.filigreeBright
        )
    }

    // 3. Fiery impact ring & sparks at toPos
    val impactT = segmentProgress(t, 0.58f, 1f)
    if (impactT > 0f) {
        val fade = 1f - impactT
        val exp = easeOutCubic(impactT)
        drawCircle(
            color = orange.copy(alpha = fade * 0.92f),
            radius = marbleRadius * (1.0f + exp * 2.2f),
            center = toPos,
            style = Stroke(width = scale * 0.18f * fade)
        )
        for (i in 0 until 8) {
            val ang = (i / 8f) * (2f * PI.toFloat())
            val d = marbleRadius * (0.9f + exp * 2.1f)
            drawSparkStar(
                center = Offset(toPos.x + cos(ang) * d, toPos.y + sin(ang) * d),
                radius = scale * 0.22f * fade,
                color = if (i % 2 == 0) orange else flare,
                alpha = fade
            )
        }
    }
}

private fun DrawScope.drawArcaneWallEruptionVfx(
    pos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val amethyst = Color(0xFFCE93D8)
    val brightPink = Color(0xFFF8BBD0)
    val deepViolet = Color(0xFF8E24AA)

    // 1. Spinning runic hexagon on the tile
    val runeT = segmentProgress(t, 0f, 0.72f)
    if (runeT > 0f) {
        val alpha = sin(runeT * PI).toFloat().coerceIn(0f, 1f)
        val r = marbleRadius * (1.15f + easeOutCubic(runeT) * 1.15f)
        drawRegularPolygon(
            center = pos,
            radius = r,
            sides = 6,
            rotationRad = runeT * 1.8f,
            color = amethyst.copy(alpha = alpha * 0.92f),
            strokeWidth = scale * 0.16f
        )
        drawRegularPolygon(
            center = pos,
            radius = r * 0.68f,
            sides = 6,
            rotationRad = -runeT * 2.4f,
            color = brightPink.copy(alpha = alpha * 0.78f),
            strokeWidth = scale * 0.09f
        )
    }

    // 2. Vertical crystalline light pillar erupting upward
    val pillarT = segmentProgress(t, 0.14f, 0.75f)
    if (pillarT in 0.01f..0.99f) {
        val alpha = sin(pillarT * PI).toFloat()
        val height = scale * (2.6f + easeOutCubic(pillarT) * 2.2f)
        val width = marbleRadius * (1.25f - pillarT * 0.45f)
        drawLine(
            brush = Brush.verticalGradient(
                colors = listOf(Color.Transparent, amethyst.copy(alpha = alpha * 0.55f), brightPink.copy(alpha = alpha * 0.90f)),
                startY = pos.y - height,
                endY = pos.y + marbleRadius * 0.4f
            ),
            start = Offset(pos.x, pos.y - height),
            end = Offset(pos.x, pos.y + marbleRadius * 0.3f),
            strokeWidth = width,
            cap = StrokeCap.Round
        )
    }

    // 3. Expanding diamond shockwave & crystal shards
    val burstT = segmentProgress(t, 0.30f, 1f)
    if (burstT > 0f) {
        val fade = 1f - burstT
        val exp = easeOutCubic(burstT)
        drawCircle(
            color = amethyst.copy(alpha = fade * 0.85f),
            radius = marbleRadius * (1.0f + exp * 2.3f),
            center = pos,
            style = Stroke(width = scale * 0.15f * fade)
        )
        for (i in 0 until 8) {
            val ang = (i / 8f) * (2f * PI.toFloat()) + 0.35f
            val d = marbleRadius * (0.9f + exp * 2.2f)
            val shard = Offset(pos.x + cos(ang) * d, pos.y + sin(ang) * d - exp * scale * 0.4f)
            drawRegularPolygon(
                center = shard,
                radius = scale * (0.22f * fade).coerceAtLeast(0.05f),
                sides = 4,
                rotationRad = ang + exp * 3f,
                color = if (i % 2 == 0) brightPink.copy(alpha = fade) else deepViolet.copy(alpha = fade),
                strokeWidth = scale * 0.09f
            )
        }
    }
}

private fun DrawScope.drawStolenTurnVfx(
    victimPos: Offset,
    casterPos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val crimson = Color(0xFFFF5252)
    val roseGlow = Color(0xFFFF8A80)
    val gold = Color(0xFFFFD54F)

    // 1. Rotating Arcane Hourglass / Clock sigil over victim's army
    val sigilT = segmentProgress(t, 0f, 0.78f)
    if (sigilT in 0.01f..0.99f) {
        val alpha = sin(sigilT * PI).toFloat()
        val r = marbleRadius * (1.9f + easeOutCubic(sigilT) * 0.9f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(crimson.copy(alpha = alpha * 0.42f), Color.Transparent),
                center = victimPos,
                radius = r * 1.55f
            ),
            radius = r * 1.55f,
            center = victimPos
        )
        drawCircle(
            color = crimson.copy(alpha = alpha * 0.92f),
            radius = r,
            center = victimPos,
            style = Stroke(width = scale * 0.16f)
        )
        // Spinning reversed clock hands + hourglass X
        val handAngle1 = -sigilT * 5.2f
        val handAngle2 = -sigilT * 2.1f + 1.2f
        drawLine(
            color = roseGlow.copy(alpha = alpha * 0.95f),
            start = victimPos,
            end = Offset(victimPos.x + cos(handAngle1) * r * 0.78f, victimPos.y + sin(handAngle1) * r * 0.78f),
            strokeWidth = scale * 0.14f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = gold.copy(alpha = alpha * 0.90f),
            start = victimPos,
            end = Offset(victimPos.x + cos(handAngle2) * r * 0.54f, victimPos.y + sin(handAngle2) * r * 0.54f),
            strokeWidth = scale * 0.11f,
            cap = StrokeCap.Round
        )
        // Diagonal slash ("turn cancelled")
        val slash = r * 0.72f
        drawLine(
            color = Color.White.copy(alpha = alpha * 0.82f),
            start = Offset(victimPos.x - slash, victimPos.y - slash),
            end = Offset(victimPos.x + slash, victimPos.y + slash),
            strokeWidth = scale * 0.12f,
            cap = StrokeCap.Round
        )
    }

    // 2. Draining crimson-gold time orbs streaming from victim -> caster
    val drainT = segmentProgress(t, 0.24f, 1f)
    if (drainT > 0f) {
        val mid = Offset((victimPos.x + casterPos.x) * 0.5f, (victimPos.y + casterPos.y) * 0.5f)
        val dx = casterPos.x - victimPos.x
        val dy = casterPos.y - victimPos.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val perp = Offset(-dy / dist, dx / dist)

        for (i in 0 until 8) {
            val orbT = segmentProgress(drainT, i * 0.055f, 0.62f + i * 0.055f)
            if (orbT <= 0f || orbT >= 1f) continue
            val bow = ((i % 2) * 2 - 1) * scale * (1.2f + (i % 3) * 0.55f)
            val ctrl = mid + perp * bow
            val pos = quadBezier(victimPos, ctrl, casterPos, easeInOutCubic(orbT))
            val alpha = sin(orbT * PI).toFloat()
            drawSparkStar(
                center = pos,
                radius = scale * 0.28f,
                color = if (i % 2 == 0) crimson else gold,
                alpha = alpha
            )
        }
    }
}

private fun DrawScope.drawDecoyAnchorVfx(
    pos: Offset,
    decoyAccent: Color,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val teal = Color(0xFF80CBC4)
    val exp = easeOutCubic(t)
    val fade = (1f - t).coerceIn(0f, 1f)

    // Summoning spectral vortex ring
    val vortexT = segmentProgress(t, 0f, 0.78f)
    if (vortexT in 0.01f..0.99f) {
        val alpha = sin(vortexT * PI).toFloat()
        drawPortalVortex(
            center = pos,
            baseRadius = marbleRadius * (1.15f + easeOutCubic(vortexT) * 0.95f),
            spin = vortexT * 9f,
            outerColor = teal,
            innerColor = decoyAccent,
            coreColor = Color.White,
            alpha = alpha,
            scale = scale
        )
    }

    // Expanding anchor ripples + floating spirit stars
    drawCircle(
        color = decoyAccent.copy(alpha = fade * 0.88f),
        radius = marbleRadius * (0.9f + exp * 2.4f),
        center = pos,
        style = Stroke(width = scale * 0.16f * fade)
    )
    for (i in 0 until 8) {
        val ang = (i / 8f) * (2f * PI.toFloat()) + t * 2.2f
        val d = marbleRadius * (0.7f + exp * 2.0f)
        drawSparkStar(
            center = Offset(pos.x + cos(ang) * d, pos.y + sin(ang) * d - exp * scale * 0.45f),
            radius = scale * 0.22f * fade,
            color = if (i % 2 == 0) decoyAccent else teal,
            alpha = fade
        )
    }
}

private fun DrawScope.drawMagicShieldCastVfx(
    piecePositions: List<Offset>,
    casterOrigin: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val gold = Color(0xFFFFD54F)
    val lightGold = Color(0xFFFFF9C4)
    val waveT = segmentProgress(t, 0f, 0.72f)

    // Sweeping golden protective wave radiating from caster's corner
    if (waveT in 0.01f..0.99f) {
        val fade = 1f - waveT
        drawCircle(
            color = gold.copy(alpha = fade * 0.65f),
            radius = scale * (1.5f + easeOutCubic(waveT) * 10.5f),
            center = casterOrigin,
            style = Stroke(width = scale * 0.22f * fade)
        )
    }

    // Golden hexagonal shields unfurling over every caster piece
    for ((idx, pos) in piecePositions.withIndex()) {
        val localT = segmentProgress(t, (idx % 5) * 0.04f, 0.92f)
        if (localT <= 0f) continue
        val alpha = sin(localT * PI).toFloat().coerceIn(0f, 1f)
        val hexR = marbleRadius * (1.05f + easeOutBack(localT.coerceAtMost(0.45f) / 0.45f) * 0.55f)
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(lightGold.copy(alpha = alpha * 0.45f), gold.copy(alpha = alpha * 0.22f), Color.Transparent),
                center = pos,
                radius = hexR * 1.45f
            ),
            radius = hexR * 1.45f,
            center = pos
        )
        drawRegularPolygon(
            center = pos,
            radius = hexR,
            sides = 6,
            rotationRad = -PI.toFloat() / 6f + localT * 0.6f,
            color = gold.copy(alpha = alpha * 0.94f),
            strokeWidth = scale * 0.14f
        )
    }
}

private fun DrawScope.drawPowerTheftVfx(
    victimPos: Offset,
    casterPos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val rose = Color(0xFFF48FB1)
    val magenta = Color(0xFFE040FB)
    val gold = Color(0xFFFFE082)

    // 1. Siphon ring opening over victim's territory
    val sigilT = segmentProgress(t, 0f, 0.70f)
    if (sigilT in 0.01f..0.99f) {
        val alpha = sin(sigilT * PI).toFloat()
        val r = marbleRadius * (1.5f + easeOutCubic(sigilT) * 1.1f)
        drawRegularPolygon(
            center = victimPos,
            radius = r,
            sides = 6,
            rotationRad = -sigilT * 2.2f,
            color = rose.copy(alpha = alpha * 0.92f),
            strokeWidth = scale * 0.16f
        )
        drawCircle(
            color = magenta.copy(alpha = alpha * 0.72f),
            radius = r * 0.72f,
            center = victimPos,
            style = Stroke(width = scale * 0.12f)
        )
    }

    // 2. Stolen luminous power orb arcing from victim -> caster with trailing sparks
    val arcT = segmentProgress(t, 0.18f, 0.92f)
    if (arcT in 0.01f..0.99f) {
        val e = easeInOutCubic(arcT)
        val mid = Offset((victimPos.x + casterPos.x) * 0.5f, (victimPos.y + casterPos.y) * 0.5f)
        val dx = casterPos.x - victimPos.x
        val dy = casterPos.y - victimPos.y
        val dist = hypot(dx, dy).coerceAtLeast(1f)
        val perp = Offset(-dy / dist, dx / dist)
        val ctrl = mid + perp * (scale * 2.1f)

        val orbPos = quadBezier(victimPos, ctrl, casterPos, e)
        val tailPos = quadBezier(victimPos, ctrl, casterPos, (e - 0.22f).coerceAtLeast(0f))
        val alpha = sin(arcT * PI).toFloat()

        drawLine(
            brush = Brush.linearGradient(
                colors = listOf(Color.Transparent, magenta.copy(alpha = alpha * 0.85f), rose.copy(alpha = alpha)),
                start = tailPos,
                end = orbPos
            ),
            start = tailPos,
            end = orbPos,
            strokeWidth = scale * 0.28f,
            cap = StrokeCap.Round
        )
        drawSparkStar(
            center = orbPos,
            radius = scale * 0.54f,
            color = gold,
            alpha = alpha
        )
        drawCircle(
            color = rose.copy(alpha = alpha * 0.55f),
            radius = marbleRadius * 1.15f,
            center = orbPos
        )
    }

    // 3. Absorption flash at caster corner
    val absorbT = segmentProgress(t, 0.70f, 1f)
    if (absorbT > 0f) {
        val fade = 1f - absorbT
        val exp = easeOutCubic(absorbT)
        drawCircle(
            color = rose.copy(alpha = fade * 0.90f),
            radius = marbleRadius * (1.0f + exp * 2.2f),
            center = casterPos,
            style = Stroke(width = scale * 0.16f * fade)
        )
    }
}

private fun DrawScope.drawShoveJumpCastVfx(
    piecePositions: List<Offset>,
    goalPos: Offset,
    t: Float,
    scale: Float,
    marbleRadius: Float
) {
    val amber = Color(0xFFFFB74D)
    val flare = Color(0xFFFFE0B2)
    val waveT = segmentProgress(t, 0f, 0.88f)
    if (waveT <= 0f) return

    for ((idx, pos) in piecePositions.withIndex()) {
        val localT = segmentProgress(waveT, (idx % 4) * 0.05f, 0.95f)
        if (localT <= 0f) continue
        val fade = 1f - localT
        val exp = easeOutCubic(localT)
        drawCircle(
            color = amber.copy(alpha = fade * 0.86f),
            radius = marbleRadius * (0.9f + exp * 1.45f),
            center = pos,
            style = Stroke(width = scale * 0.16f * fade)
        )
        val angle = atan2(goalPos.y - pos.y, goalPos.x - pos.x)
        val forward = Offset(cos(angle), sin(angle))
        val perp = Offset(-sin(angle), cos(angle))
        val c = pos + forward * (marbleRadius * (0.6f + exp * 1.2f))
        val spread = marbleRadius * 0.72f
        val pStart = c + perp * spread - forward * (scale * 0.28f)
        val pEnd = c - perp * spread - forward * (scale * 0.28f)
        val arc = Path().apply {
            moveTo(pStart.x, pStart.y)
            quadraticTo(c.x + forward.x * scale * 0.30f, c.y + forward.y * scale * 0.30f, pEnd.x, pEnd.y)
        }
        drawPath(
            path = arc,
            color = flare.copy(alpha = fade * 0.90f),
            style = Stroke(width = scale * 0.12f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawPortalVortex(
    center: Offset,
    baseRadius: Float,
    spin: Float,
    outerColor: Color,
    innerColor: Color,
    coreColor: Color,
    alpha: Float,
    scale: Float
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = alpha * 0.85f),
                coreColor.copy(alpha = alpha * 0.65f),
                innerColor.copy(alpha = alpha * 0.45f),
                Color.Transparent
            ),
            center = center,
            radius = baseRadius * 1.45f
        ),
        radius = baseRadius * 1.45f,
        center = center
    )
    drawCircle(
        color = outerColor.copy(alpha = alpha * 0.92f),
        radius = baseRadius,
        center = center,
        style = Stroke(width = scale * 0.15f)
    )
    for (arm in 0 until 3) {
        val armPath = Path()
        for (step in 0..12) {
            val frac = step / 12f
            val ang = spin + arm * (2f * PI.toFloat() / 3f) + frac * 3.1f
            val rad = baseRadius * (0.18f + frac * 0.88f)
            val px = center.x + cos(ang) * rad
            val py = center.y + sin(ang) * rad
            if (step == 0) armPath.moveTo(px, py) else armPath.lineTo(px, py)
        }
        drawPath(
            path = armPath,
            color = coreColor.copy(alpha = alpha * 0.82f),
            style = Stroke(width = scale * 0.10f, cap = StrokeCap.Round)
        )
    }
}

private fun DrawScope.drawJaggedArc(
    start: Offset,
    end: Offset,
    color: Color,
    glowColor: Color,
    strokeWidth: Float,
    jitter: Float,
    seed: Int
) {
    val dx = end.x - start.x
    val dy = end.y - start.y
    val dist = hypot(dx, dy).coerceAtLeast(1f)
    val perp = Offset(-dy / dist, dx / dist)
    val segments = 6
    val path = Path().apply {
        moveTo(start.x, start.y)
        for (i in 1 until segments) {
            val frac = i / segments.toFloat()
            val base = lerpOffset(start, end, frac)
            val wave = sin((i * 1.9f + seed * 1.3f).toDouble()).toFloat() * jitter
            val pt = base + perp * wave
            lineTo(pt.x, pt.y)
        }
        lineTo(end.x, end.y)
    }
    drawPath(
        path = path,
        color = glowColor,
        style = Stroke(width = strokeWidth * 2.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawRegularPolygon(
    center: Offset,
    radius: Float,
    sides: Int,
    rotationRad: Float,
    color: Color,
    strokeWidth: Float
) {
    val path = Path()
    for (i in 0 until sides) {
        val ang = rotationRad + (i / sides.toFloat()) * (2f * PI.toFloat())
        val px = center.x + cos(ang) * radius
        val py = center.y + sin(ang) * radius
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(
        path = path,
        color = color,
        style = Stroke(width = strokeWidth, join = StrokeJoin.Round)
    )
}

private fun DrawScope.drawSparkStar(
    center: Offset,
    radius: Float,
    color: Color,
    alpha: Float
) {
    val r = radius.coerceAtLeast(1f)
    val star = Path().apply {
        moveTo(center.x, center.y - r)
        lineTo(center.x + r * 0.28f, center.y - r * 0.28f)
        lineTo(center.x + r, center.y)
        lineTo(center.x + r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x, center.y + r)
        lineTo(center.x - r * 0.28f, center.y + r * 0.28f)
        lineTo(center.x - r, center.y)
        lineTo(center.x - r * 0.28f, center.y - r * 0.28f)
        close()
    }
    drawPath(path = star, color = color.copy(alpha = alpha.coerceIn(0f, 1f)))
    drawCircle(
        color = Color.White.copy(alpha = (alpha * 0.85f).coerceIn(0f, 1f)),
        radius = r * 0.28f,
        center = center
    )
}

private fun segmentProgress(t: Float, start: Float, end: Float): Float {
    if (end <= start) return 1f
    return ((t - start) / (end - start)).coerceIn(0f, 1f)
}

private fun easeOutCubic(x: Float): Float {
    val inv = 1f - x.coerceIn(0f, 1f)
    return 1f - inv * inv * inv
}

private fun easeInOutCubic(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    return if (c < 0.5f) 4f * c * c * c else 1f - (-2f * c + 2f) * (-2f * c + 2f) * (-2f * c + 2f) / 2f
}

private fun easeOutBack(x: Float): Float {
    val c = x.coerceIn(0f, 1f)
    val c1 = 1.70158f
    val c3 = c1 + 1f
    val m = c - 1f
    return 1f + c3 * m * m * m + c1 * m * m
}

private fun lerpOffset(a: Offset, b: Offset, t: Float): Offset =
    Offset(a.x + (b.x - a.x) * t, a.y + (b.y - a.y) * t)

private fun quadBezier(p0: Offset, p1: Offset, p2: Offset, t: Float): Offset {
    val inv = 1f - t
    val x = inv * inv * p0.x + 2f * inv * t * p1.x + t * t * p2.x
    val y = inv * inv * p0.y + 2f * inv * t * p1.y + t * t * p2.y
    return Offset(x, y)
}
