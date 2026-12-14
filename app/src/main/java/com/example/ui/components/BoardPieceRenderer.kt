package com.example.ui.components

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.game.PieceStyle
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Draws a playing piece on the board or preview canvas in the user's chosen [PieceStyle]:
 * - [PieceStyle.CAT_EYE]: Heirloom glass marble with internal cat's-eye ribbon & caustic glow.
 * - [PieceStyle.FACETED_GEM]: Cut hexagonal crystal jewel with alternating facets & metallic bevel.
 * - [PieceStyle.ROYAL_PAWN]: Lacquered wooden checker token with concentric gold rings & 6-point star.
 * - [PieceStyle.COSMIC_ORB]: Deep obsidian core orb ringed by a radiant neon plasma halo.
 */
fun DrawScope.drawStyledPiece(
    style: PieceStyle,
    center: Offset,
    shadowCenter: Offset,
    radius: Float,
    palette: MarblePalette,
    isSelected: Boolean,
    pulse: Float,
    subtleTurnGlow: Boolean,
    filigreeBright: Color
) {
    // Selection & active-turn aura
    if (isSelected) {
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(filigreeBright.copy(alpha = 0.58f), Color.Transparent),
                center = center,
                radius = radius * 1.75f * pulse
            ),
            radius = radius * 1.75f * pulse,
            center = center
        )
        drawCircle(
            color = filigreeBright,
            radius = radius * 1.24f,
            center = center,
            style = Stroke(width = (radius * 0.20f).coerceAtLeast(1.6f))
        )
    } else if (subtleTurnGlow) {
        drawCircle(
            color = filigreeBright.copy(alpha = 0.34f),
            radius = radius * 1.15f,
            center = center,
            style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.1f))
        )
    }

    // Grounded soft shadow + subtle colored caustic light bounce (softer for translucent Dewdrop)
    val shadowAlpha = if (style == PieceStyle.DEWDROP) 0.24f else 0.50f
    drawCircle(
        color = Color.Black.copy(alpha = shadowAlpha),
        radius = radius * 1.02f,
        center = shadowCenter
    )
    drawCircle(
        color = palette.primary.copy(alpha = if (style == PieceStyle.DEWDROP) 0.16f else 0.22f),
        radius = radius * 0.85f,
        center = shadowCenter + Offset(radius * 0.10f, radius * 0.12f)
    )

    when (style) {
        PieceStyle.CAT_EYE -> drawCatEyeMarbleBody(center, radius, palette)
        PieceStyle.FACETED_GEM -> drawFacetedGemBody(center, radius, palette, filigreeBright)
        PieceStyle.ROYAL_PAWN -> drawRoyalPawnBody(center, radius, palette, filigreeBright)
        PieceStyle.COSMIC_ORB -> drawCosmicOrbBody(center, radius, palette)
        PieceStyle.PEARL -> drawPearlBody(center, radius, palette)
        PieceStyle.MEDALLION -> drawMedallionBody(center, radius, palette, filigreeBright)
        PieceStyle.RUNE -> drawRuneBody(center, radius, palette)
        PieceStyle.PYRAMID -> drawPyramidBody(center, radius, palette)
        PieceStyle.PLANET -> drawPlanetBody(center, radius, palette)
        PieceStyle.DEWDROP -> drawDewdropBody(center, radius, palette)
        PieceStyle.GEAR -> drawGearBody(center, radius, palette)
        PieceStyle.FLOWER -> drawFlowerBody(center, radius, palette)
        PieceStyle.HEART -> drawHeartBody(center, radius, palette)
        PieceStyle.BUTTERFLY -> drawButterflyBody(center, radius, palette)
        PieceStyle.BOW -> drawBowBody(center, radius, palette)
    }
}

private fun DrawScope.drawCatEyeMarbleBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight, palette.primary, palette.deep),
            center = center - Offset(radius * 0.30f, radius * 0.32f),
            radius = radius * 1.38f
        ),
        radius = radius,
        center = center
    )

    drawArc(
        color = palette.highlight.copy(alpha = 0.40f),
        startAngle = 15f,
        sweepAngle = 130f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.62f, radius * 0.62f),
        size = Size(radius * 1.24f, radius * 1.24f),
        style = Stroke(width = (radius * 0.20f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
    )

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight.copy(alpha = 0.60f), Color.Transparent),
            center = center + Offset(radius * 0.26f, radius * 0.36f),
            radius = radius * 0.62f
        ),
        radius = radius * 0.92f,
        center = center
    )

    drawCircle(
        color = palette.deep.copy(alpha = 0.55f),
        radius = radius * 0.98f,
        center = center,
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f))
    )

    drawCircle(
        color = Color.White.copy(alpha = 0.90f),
        radius = radius * 0.24f,
        center = center - Offset(radius * 0.32f, radius * 0.34f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.52f),
        radius = radius * 0.10f,
        center = center - Offset(radius * 0.10f, radius * 0.52f)
    )
}

private fun DrawScope.drawFacetedGemBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette,
    filigreeBright: Color
) {
    val outerVerts = List(6) { i ->
        val angle = (-90.0 + i * 60.0) * PI / 180.0
        Offset(
            center.x + (radius * 1.03f * cos(angle)).toFloat(),
            center.y + (radius * 1.03f * sin(angle)).toFloat()
        )
    }
    val innerVerts = List(6) { i ->
        val angle = (-90.0 + i * 60.0) * PI / 180.0
        Offset(
            center.x + (radius * 0.56f * cos(angle)).toFloat(),
            center.y + (radius * 0.56f * sin(angle)).toFloat()
        )
    }

    // 6 alternating light/dark bevel crown facets
    val facetColors = listOf(
        palette.highlight,
        palette.primary,
        palette.deep,
        palette.deep.copy(alpha = 0.95f),
        palette.primary,
        palette.highlight.copy(alpha = 0.88f)
    )
    for (i in 0 until 6) {
        val next = (i + 1) % 6
        val facet = Path().apply {
            moveTo(outerVerts[i].x, outerVerts[i].y)
            lineTo(outerVerts[next].x, outerVerts[next].y)
            lineTo(innerVerts[next].x, innerVerts[next].y)
            lineTo(innerVerts[i].x, innerVerts[i].y)
            close()
        }
        drawPath(path = facet, color = facetColors[i])
    }

    // Inner hexagonal crystal table
    val tablePath = Path().apply {
        moveTo(innerVerts[0].x, innerVerts[0].y)
        for (i in 1 until 6) lineTo(innerVerts[i].x, innerVerts[i].y)
        close()
    }
    drawPath(
        path = tablePath,
        brush = Brush.linearGradient(
            colors = listOf(Color.White.copy(alpha = 0.65f), palette.highlight, palette.primary),
            start = innerVerts[5],
            end = innerVerts[2]
        )
    )

    // Crisp outer hex setting rim + inner facet ridges
    val outerHex = Path().apply {
        moveTo(outerVerts[0].x, outerVerts[0].y)
        for (i in 1 until 6) lineTo(outerVerts[i].x, outerVerts[i].y)
        close()
    }
    drawPath(
        path = outerHex,
        color = filigreeBright.copy(alpha = 0.78f),
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.0f))
    )
    drawPath(
        path = tablePath,
        color = Color.White.copy(alpha = 0.55f),
        style = Stroke(width = (radius * 0.06f).coerceAtLeast(0.7f))
    )
    // Specular diamond glint on top-left corner
    drawCircle(
        color = Color.White.copy(alpha = 0.92f),
        radius = radius * 0.16f,
        center = innerVerts[5]
    )
}

private fun DrawScope.drawRoyalPawnBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette,
    filigreeBright: Color
) {
    // Stepped metallic outer brass collar
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(filigreeBright, Color(0xFF8C6226), filigreeBright),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        ),
        radius = radius * 1.02f,
        center = center
    )

    // Satin lacquered inner disc
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight, palette.primary, palette.deep),
            center = center - Offset(radius * 0.22f, radius * 0.24f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.87f,
        center = center
    )

    // Lathe-turned recessed inner ring
    drawCircle(
        color = filigreeBright.copy(alpha = 0.65f),
        radius = radius * 0.64f,
        center = center,
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.9f))
    )

    // Inlaid 6-point golden star emblem in the center
    val starPath = Path()
    for (i in 0 until 12) {
        val r = if (i % 2 == 0) radius * 0.44f else radius * 0.20f
        val angle = (-90.0 + i * 30.0) * PI / 180.0
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) starPath.moveTo(x, y) else starPath.lineTo(x, y)
    }
    starPath.close()
    drawPath(path = starPath, color = filigreeBright)
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.11f,
        center = center - Offset(radius * 0.05f, radius * 0.05f)
    )
}

private fun DrawScope.drawCosmicOrbBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    // Luminous outer neon bloom
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight.copy(alpha = 0.65f), palette.primary.copy(alpha = 0.30f), Color.Transparent),
            center = center,
            radius = radius * 1.25f
        ),
        radius = radius * 1.25f,
        center = center
    )

    // Deep glossy obsidian core sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFF282B36), Color(0xFF10131A), Color(0xFF06070B)),
            center = center - Offset(radius * 0.22f, radius * 0.22f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.96f,
        center = center
    )

    // Radiant glowing neon plasma ring
    drawCircle(
        color = palette.primary,
        radius = radius * 0.80f,
        center = center,
        style = Stroke(width = (radius * 0.22f).coerceAtLeast(1.8f))
    )
    drawCircle(
        color = palette.highlight,
        radius = radius * 0.80f,
        center = center,
        style = Stroke(width = (radius * 0.09f).coerceAtLeast(0.9f))
    )

    // Glowing inner plasma core dot
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, palette.highlight, Color.Transparent),
            center = center,
            radius = radius * 0.42f
        ),
        radius = radius * 0.42f,
        center = center
    )
}
