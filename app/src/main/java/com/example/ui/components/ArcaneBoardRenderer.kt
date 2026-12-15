package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val RuneCyan = Color(0xFF4DD0E1)
private val RuneViolet = Color(0xFFCE93D8)
private val RuneGold = Color(0xFFFFE082)
private val RuneExpiringAmber = Color(0xFFFFAB40)
private val FrostLight = Color(0xFFE1F5FE)
private val FrostMid = Color(0xFF4FC3F7)
private val FrostDeep = Color(0xFF0288D1)
private val WallCrystalTop = Color(0xFFF3E5F5)
private val WallCrystalMid = Color(0xFFAB47BC)
private val WallCrystalDeep = Color(0xFF4A148C)
private val ShieldGold = Color(0xFFFFD54F)
private val ShieldCyan = Color(0xFF80DEEA)

/**
 * Draws a pulsing luminous arcane rune glyph on an empty center-hexagon board hole,
 * surrounded by a 4-arc segmented ring showing remaining rounds (4 -> 3 -> 2 -> 1).
 */
fun DrawScope.drawArcaneRuneTile(
    center: Offset,
    holeRadius: Float,
    pulse: Float,
    spinDegrees: Float,
    remainingSegments: Int = 4,
    alphaMultiplier: Float = 1f
) {
    val a = alphaMultiplier.coerceIn(0f, 1f)
    if (a <= 0.01f) return
    val litCount = remainingSegments.coerceIn(1, 4)
    val isLastRound = litCount == 1
    val primaryArcColor = if (isLastRound) RuneExpiringAmber else RuneCyan
    val glowRadius = holeRadius * 2.05f * (0.94f + (pulse - 0.88f) * 0.45f)

    // Soft outer mystic glow
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                primaryArcColor.copy(alpha = 0.42f * a),
                RuneViolet.copy(alpha = 0.22f * a),
                Color.Transparent
            ),
            center = center,
            radius = glowRadius
        ),
        radius = glowRadius,
        center = center
    )

    // 4-arc segmented luminous ring (1 arc extinguishes each completed round)
    val ringR = holeRadius * 1.12f
    val arcTopLeft = Offset(center.x - ringR, center.y - ringR)
    val arcSize = Size(ringR * 2f, ringR * 2f)
    val arcStroke = (holeRadius * 0.21f).coerceAtLeast(1.7f)
    val gapDeg = 20f
    val sweepDeg = 90f - gapDeg
    val startOffset = -90f + gapDeg / 2f

    for (seg in 0 until 4) {
        val isLit = seg < litCount
        val segStart = startOffset + seg * 90f
        if (isLit) {
            // Soft outer bloom on lit segments
            drawArc(
                color = primaryArcColor.copy(alpha = 0.34f * a),
                startAngle = segStart,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke * 2.1f, cap = StrokeCap.Round)
            )
            drawArc(
                color = (if (isLastRound) RuneExpiringAmber else RuneGold).copy(alpha = 0.94f * a),
                startAngle = segStart,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke, cap = StrokeCap.Round)
            )
        } else {
            // Dim extinguished track so player sees how many rounds have elapsed
            drawArc(
                color = Color.White.copy(alpha = 0.16f * a),
                startAngle = segStart,
                sweepAngle = sweepDeg,
                useCenter = false,
                topLeft = arcTopLeft,
                size = arcSize,
                style = Stroke(width = arcStroke * 0.72f, cap = StrokeCap.Round)
            )
        }
    }

    // Geometric 4-point arcane glyph diamond rotating gently
    val glyphPath = Path()
    val outerR = holeRadius * 0.80f * (0.85f + 0.15f * a)
    val innerR = holeRadius * 0.31f * (0.85f + 0.15f * a)
    for (i in 0 until 8) {
        val angle = (spinDegrees + i * 45f) * (PI / 180.0)
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) glyphPath.moveTo(x, y) else glyphPath.lineTo(x, y)
    }
    glyphPath.close()

    drawPath(
        path = glyphPath,
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = a),
                (if (isLastRound) RuneExpiringAmber else RuneGold).copy(alpha = a),
                RuneViolet.copy(alpha = a)
            ),
            center = center,
            radius = outerR.coerceAtLeast(1f)
        )
    )
    drawPath(
        path = glyphPath,
        color = RuneGold.copy(alpha = 0.92f * a),
        style = Stroke(width = (holeRadius * 0.09f).coerceAtLeast(1f))
    )

    // Luminous center star pip
    drawCircle(
        color = Color.White.copy(alpha = a),
        radius = holeRadius * 0.19f,
        center = center
    )
}

/**
 * Draws a faceted amethyst/gold Arcane Wall crystal barrier blocking a tile.
 */
fun DrawScope.drawArcaneWallCrystal(
    center: Offset,
    marbleRadius: Float,
    pulse: Float
) {
    val r = marbleRadius * 1.06f

    // Mystic barrier aura
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                WallCrystalMid.copy(alpha = 0.45f),
                RuneGold.copy(alpha = 0.18f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.48f * (0.95f + (pulse - 0.88f) * 0.25f)
        ),
        radius = r * 1.48f,
        center = center
    )

    // Drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.48f),
        radius = r * 0.94f,
        center = center + Offset(r * 0.14f, r * 0.24f)
    )

    // Faceted hexagonal crystal body
    val hex = Path()
    for (i in 0 until 6) {
        val angle = (30.0 + i * 60.0) * (PI / 180.0)
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) hex.moveTo(x, y) else hex.lineTo(x, y)
    }
    hex.close()

    drawPath(
        path = hex,
        brush = Brush.linearGradient(
            colors = listOf(WallCrystalTop, WallCrystalMid, WallCrystalDeep),
            start = center - Offset(r, r),
            end = center + Offset(r, r)
        )
    )

    // Internal prism facet lines
    for (i in 0 until 6) {
        val angle = (30.0 + i * 60.0) * (PI / 180.0)
        val vx = center.x + (r * cos(angle)).toFloat()
        val vy = center.y + (r * sin(angle)).toFloat()
        drawLine(
            color = Color.White.copy(alpha = 0.40f),
            start = center,
            end = Offset(vx, vy),
            strokeWidth = (r * 0.09f).coerceAtLeast(1f)
        )
    }

    // Crisp outer crystal rim
    drawPath(
        path = hex,
        color = RuneGold.copy(alpha = 0.90f),
        style = Stroke(width = (r * 0.16f).coerceAtLeast(1.5f))
    )

    // Specular highlight diamond in center
    drawCircle(
        color = Color.White.copy(alpha = 0.85f),
        radius = r * 0.22f,
        center = center - Offset(r * 0.18f, r * 0.18f)
    )
}

/**
 * Draws icy crystalline frost chains over a frozen marble (cannot move, can be jumped over).
 */
fun DrawScope.drawFrozenChainsOverlay(
    center: Offset,
    marbleRadius: Float,
    pulse: Float
) {
    val r = marbleRadius * 1.12f

    // Icy halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                FrostLight.copy(alpha = 0.34f),
                FrostMid.copy(alpha = 0.26f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.38f * (0.96f + (pulse - 0.88f) * 0.2f)
        ),
        radius = r * 1.38f,
        center = center
    )

    // Frosted outer ring
    drawCircle(
        color = FrostLight.copy(alpha = 0.92f),
        radius = r,
        center = center,
        style = Stroke(width = (marbleRadius * 0.22f).coerceAtLeast(1.8f))
    )
    drawCircle(
        color = FrostDeep.copy(alpha = 0.72f),
        radius = r * 0.92f,
        center = center,
        style = Stroke(width = (marbleRadius * 0.10f).coerceAtLeast(1f))
    )

    // Crossed ice-chain bars across the marble
    val d = marbleRadius * 0.68f
    val strokeW = (marbleRadius * 0.20f).coerceAtLeast(1.7f)
    drawLine(
        color = FrostLight.copy(alpha = 0.92f),
        start = center + Offset(-d, -d),
        end = center + Offset(d, d),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawLine(
        color = FrostLight.copy(alpha = 0.92f),
        start = center + Offset(d, -d),
        end = center + Offset(-d, d),
        strokeWidth = strokeW,
        cap = StrokeCap.Round
    )
    drawCircle(
        color = FrostMid,
        radius = marbleRadius * 0.24f,
        center = center
    )
    drawCircle(
        color = Color.White,
        radius = marbleRadius * 0.12f,
        center = center
    )
}

/**
 * Draws a subtle golden-cyan Magic Shield aura ring around marbles of a shielded player.
 */
fun DrawScope.drawMagicShieldAura(
    center: Offset,
    marbleRadius: Float,
    pulse: Float
) {
    val r = marbleRadius * (1.20f + (pulse - 0.88f) * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.Transparent,
                ShieldGold.copy(alpha = 0.22f),
                ShieldCyan.copy(alpha = 0.34f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.25f
        ),
        radius = r * 1.25f,
        center = center
    )
    drawCircle(
        color = ShieldGold.copy(alpha = 0.82f),
        radius = r,
        center = center,
        style = Stroke(width = (marbleRadius * 0.14f).coerceAtLeast(1.3f))
    )
}

/**
 * Draws an interactive pulsing luminous targeting ring on valid clickable board targets
 * while casting a Batalla Arcano power.
 */
fun DrawScope.drawArcaneTargetRing(
    center: Offset,
    marbleRadius: Float,
    accentColor: Color,
    isFirstSelected: Boolean,
    pulse: Float
) {
    val normPulse = ((pulse - 0.88f) / 0.26f).coerceIn(0f, 1f)
    val ringR = marbleRadius * (if (isFirstSelected) 1.34f else 1.14f + normPulse * 0.20f)
    val outerEchoR = ringR * (1.26f + normPulse * 0.22f)
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                accentColor.copy(alpha = if (isFirstSelected) 0.56f else 0.24f + normPulse * 0.24f),
                Color.Transparent
            ),
            center = center,
            radius = outerEchoR * 1.25f
        ),
        radius = outerEchoR * 1.25f,
        center = center
    )
    // Secondary outer pulsing halo ring
    drawCircle(
        color = accentColor.copy(alpha = if (isFirstSelected) 0.72f else (0.28f + (1f - normPulse) * 0.48f)),
        radius = outerEchoR,
        center = center,
        style = Stroke(width = (marbleRadius * 0.12f).coerceAtLeast(1.2f))
    )
    drawCircle(
        color = if (isFirstSelected) Color.White else accentColor.copy(alpha = 0.82f + normPulse * 0.18f),
        radius = ringR,
        center = center,
        style = Stroke(width = (marbleRadius * (if (isFirstSelected) 0.28f else 0.21f)).coerceAtLeast(2.0f))
    )
}

/**
 * Draws a translucent spectral decoy/anchor marble (Ficha Señuelo) placed temporarily
 * on a center-hex tile during the current player's turn to enable multi-jump chains.
 */
fun DrawScope.drawArcaneDecoyPiece(
    center: Offset,
    marbleRadius: Float,
    palette: MarblePalette,
    pulse: Float
) {
    val normPulse = ((pulse - 0.88f) / 0.26f).coerceIn(0f, 1f)
    val r = marbleRadius * (0.96f + normPulse * 0.06f)

    // Spectral anchor glow beneath the phantom piece
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.highlight.copy(alpha = 0.42f),
                palette.primary.copy(alpha = 0.24f),
                Color.Transparent
            ),
            center = center,
            radius = r * 1.65f
        ),
        radius = r * 1.65f,
        center = center
    )

    // Dashed ghostly orbit ring marking it as a temporary anchor
    drawCircle(
        color = palette.highlight.copy(alpha = 0.85f),
        radius = r * 1.18f,
        center = center,
        style = Stroke(
            width = (r * 0.15f).coerceAtLeast(1.4f),
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(r * 0.50f, r * 0.34f))
        )
    )

    // Translucent phantom marble body in the player's color
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                palette.highlight.copy(alpha = 0.66f),
                palette.primary.copy(alpha = 0.46f),
                palette.deep.copy(alpha = 0.36f)
            ),
            center = center - Offset(r * 0.28f, r * 0.28f),
            radius = r * 1.25f
        ),
        radius = r,
        center = center
    )

    // Crisp luminous rim
    drawCircle(
        color = Color.White.copy(alpha = 0.78f),
        radius = r * 0.96f,
        center = center,
        style = Stroke(width = (r * 0.13f).coerceAtLeast(1.2f))
    )

    // Soft pearl specular catch-light + center diamond anchor pip
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = r * 0.26f,
        center = center - Offset(r * 0.26f, r * 0.26f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.55f),
        radius = r * 0.16f,
        center = center
    )
}

/**
 * Draws a neutral sculpted gray granite stone obstacle left in the 61-hole center hexagon
 * when a player runs out of time in a 3+ player Relámpago (Blitz) match.
 * Belongs to no player, cannot be moved, and serves as a jump-chain bridge.
 */
fun DrawScope.drawBlitzStoneObstacle(
    center: Offset,
    marbleRadius: Float
) {
    val r = marbleRadius * 0.96f
    // Grounded dark drop shadow
    drawCircle(
        color = Color.Black.copy(alpha = 0.50f),
        radius = r * 0.96f,
        center = center + Offset(r * 0.14f, r * 0.22f)
    )

    // Chiseled matte granite spherical body
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color(0xFFB0BEC5),
                Color(0xFF78909C),
                Color(0xFF455A64),
                Color(0xFF263238)
            ),
            center = center - Offset(r * 0.28f, r * 0.30f),
            radius = r * 1.30f
        ),
        radius = r,
        center = center
    )

    // Subtle carved hexagonal rock facet inset
    val rockFacet = Path()
    for (i in 0 until 6) {
        val angle = (15.0 + i * 60.0) * (PI / 180.0)
        val x = center.x + (r * 0.56f * cos(angle)).toFloat()
        val y = center.y + (r * 0.56f * sin(angle)).toFloat()
        if (i == 0) rockFacet.moveTo(x, y) else rockFacet.lineTo(x, y)
    }
    rockFacet.close()
    drawPath(
        path = rockFacet,
        color = Color(0xFFCFD8DC).copy(alpha = 0.22f),
        style = Stroke(width = (r * 0.10f).coerceAtLeast(1f))
    )

    // Subtle mineral fissure line so stone reads clearly as rock rather than a metallic marble
    drawLine(
        color = Color(0xFF1C262B).copy(alpha = 0.55f),
        start = center + Offset(-r * 0.34f, -r * 0.08f),
        end = center + Offset(r * 0.06f, r * 0.18f),
        strokeWidth = (r * 0.09f).coerceAtLeast(1f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = Color(0xFF1C262B).copy(alpha = 0.50f),
        start = center + Offset(r * 0.06f, r * 0.18f),
        end = center + Offset(r * 0.38f, -r * 0.12f),
        strokeWidth = (r * 0.08f).coerceAtLeast(0.9f),
        cap = StrokeCap.Round
    )

    // Muted pewter outer rim
    drawCircle(
        color = Color(0xFFCFD8DC).copy(alpha = 0.58f),
        radius = r * 0.96f,
        center = center,
        style = Stroke(width = (r * 0.11f).coerceAtLeast(1.1f))
    )

    // Soft matte mineral highlight
    drawCircle(
        color = Color.White.copy(alpha = 0.30f),
        radius = r * 0.22f,
        center = center - Offset(r * 0.28f, r * 0.28f)
    )
}

