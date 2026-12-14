package com.example.ui.components

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.lerp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * 1. Perlas ("Brillo satinado con reflejo nacarado"):
 * Milky satin sphere tinted with player color and an iridescent nacre rim sheen.
 */
internal fun DrawScope.drawPearlBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val milkyCenter = lerp(Color.White, palette.highlight, 0.30f)
    val satinMid = lerp(palette.highlight, palette.primary, 0.45f)
    val nacreShadow = lerp(palette.primary, palette.deep, 0.60f)

    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White, milkyCenter, satinMid, nacreShadow),
            center = center - Offset(radius * 0.28f, radius * 0.30f),
            radius = radius * 1.38f
        ),
        radius = radius * 0.99f,
        center = center
    )

    // Subtle iridescent nacre crescent along lower-right edge
    drawArc(
        brush = Brush.sweepGradient(
            colors = listOf(
                Color(0xFFFFD6EC).copy(alpha = 0.65f),
                Color(0xFFC4F5FF).copy(alpha = 0.65f),
                Color(0xFFFFF3C4).copy(alpha = 0.55f),
                palette.highlight.copy(alpha = 0.70f)
            ),
            center = center
        ),
        startAngle = 10f,
        sweepAngle = 155f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.84f, radius * 0.84f),
        size = Size(radius * 1.68f, radius * 1.68f),
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
    )

    // Distinct tinted rim so player color stays crystal clear
    drawCircle(
        color = palette.primary.copy(alpha = 0.75f),
        radius = radius * 0.97f,
        center = center,
        style = Stroke(width = (radius * 0.10f).coerceAtLeast(0.9f))
    )

    // Soft satin pearl bloom specular
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.95f), Color.White.copy(alpha = 0.30f), Color.Transparent),
            center = center - Offset(radius * 0.28f, radius * 0.30f),
            radius = radius * 0.44f
        ),
        radius = radius * 0.44f,
        center = center - Offset(radius * 0.28f, radius * 0.30f)
    )
}

/**
 * 2. Medallones ("Disco metálico con símbolo grabado"):
 * Beveled metallic coin disc with player-colored inner face and engraved sun/rhombus emblem.
 */
internal fun DrawScope.drawMedallionBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette,
    filigreeBright: Color
) {
    // Beveled metallic outer rim
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(
                lerp(palette.highlight, Color.White, 0.45f),
                palette.primary,
                palette.deep
            ),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        ),
        radius = radius * 1.01f,
        center = center
    )

    // Recessed inner coin plate
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary, palette.deep),
            center = center + Offset(radius * 0.14f, radius * 0.14f),
            radius = radius * 1.05f
        ),
        radius = radius * 0.80f,
        center = center
    )

    // Crisp beveled ring groove
    drawCircle(
        color = filigreeBright.copy(alpha = 0.72f),
        radius = radius * 0.80f,
        center = center,
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f))
    )

    // Engraved minimalist sun/rhombus emblem
    val emblemColor = lerp(palette.highlight, Color.White, 0.55f)
    val diamond = Path().apply {
        moveTo(center.x, center.y - radius * 0.48f)
        lineTo(center.x + radius * 0.36f, center.y)
        lineTo(center.x, center.y + radius * 0.48f)
        lineTo(center.x - radius * 0.36f, center.y)
        close()
    }
    drawPath(
        path = diamond,
        color = emblemColor,
        style = Stroke(width = (radius * 0.10f).coerceAtLeast(0.95f), join = StrokeJoin.Miter)
    )
    // 4 short cardinal sun rays
    for (i in 0 until 4) {
        val a = (45.0 + i * 90.0) * (PI / 180.0)
        val p1 = Offset(center.x + (radius * 0.30f * cos(a)).toFloat(), center.y + (radius * 0.30f * sin(a)).toFloat())
        val p2 = Offset(center.x + (radius * 0.56f * cos(a)).toFloat(), center.y + (radius * 0.56f * sin(a)).toFloat())
        drawLine(emblemColor.copy(alpha = 0.85f), p1, p2, strokeWidth = (radius * 0.08f).coerceAtLeast(0.8f), cap = StrokeCap.Round)
    }
    drawCircle(color = Color.White.copy(alpha = 0.90f), radius = radius * 0.12f, center = center)
}

/**
 * 3. Runas ("Piedra mística con glifo luminoso"):
 * Dark carved mystic oval stone with a glowing rune glyph in the player's color.
 */
internal fun DrawScope.drawRuneBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val w = radius * 1.76f
    val h = radius * 2.02f
    val topLeft = Offset(center.x - w / 2f, center.y - h / 2f)

    // Subtle colored aura around the stone so player color reads immediately
    drawOval(
        brush = Brush.radialGradient(
            colors = listOf(palette.primary.copy(alpha = 0.55f), Color.Transparent),
            center = center,
            radius = radius * 1.24f
        ),
        topLeft = Offset(center.x - radius * 1.15f, center.y - radius * 1.15f),
        size = Size(radius * 2.30f, radius * 2.30f)
    )

    // Carved dark obsidian/slate rune pebble
    drawOval(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFF3A3F4B), Color(0xFF1E222B), Color(0xFF0E1016)),
            start = topLeft,
            end = topLeft + Offset(w, h)
        ),
        topLeft = topLeft,
        size = Size(w, h)
    )

    // Colored carved bevel rim
    drawOval(
        color = palette.primary.copy(alpha = 0.88f),
        topLeft = topLeft + Offset(radius * 0.06f, radius * 0.06f),
        size = Size(w - radius * 0.12f, h - radius * 0.12f),
        style = Stroke(width = (radius * 0.12f).coerceAtLeast(1.1f))
    )

    // Luminous engraved mystic rune glyph
    val glyphPath = Path().apply {
        moveTo(center.x, center.y - radius * 0.62f)
        lineTo(center.x, center.y + radius * 0.62f)
        moveTo(center.x, center.y - radius * 0.52f)
        lineTo(center.x + radius * 0.38f, center.y - radius * 0.14f)
        lineTo(center.x, center.y + radius * 0.14f)
        moveTo(center.x, center.y - radius * 0.18f)
        lineTo(center.x - radius * 0.36f, center.y + radius * 0.18f)
        lineTo(center.x, center.y + radius * 0.46f)
    }
    // Outer glow pass
    drawPath(
        path = glyphPath,
        color = palette.primary.copy(alpha = 0.65f),
        style = Stroke(width = (radius * 0.24f).coerceAtLeast(2.0f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Bright neon core pass
    drawPath(
        path = glyphPath,
        color = lerp(palette.highlight, Color.White, 0.45f),
        style = Stroke(width = (radius * 0.11f).coerceAtLeast(1.0f), cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
}

/**
 * 4. Pirámides ("Cristal tallado de cuatro caras"):
 * Top-down 4-faceted diamond crystal pyramid with diagonal lights, deep shadows, and gleaming apex.
 */
internal fun DrawScope.drawPyramidBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val r = radius * 1.04f
    val top = Offset(center.x, center.y - r)
    val right = Offset(center.x + r, center.y)
    val bottom = Offset(center.x, center.y + r)
    val left = Offset(center.x - r, center.y)
    val apex = center - Offset(radius * 0.08f, radius * 0.08f)

    // 4 triangular crystal faces with sharp light/shadow contrast
    val faces = listOf(
        Triple(left, top, lerp(palette.highlight, Color.White, 0.35f)),
        Triple(top, right, palette.highlight),
        Triple(right, bottom, palette.deep),
        Triple(bottom, left, palette.primary)
    )
    for ((a, b, faceColor) in faces) {
        val tri = Path().apply {
            moveTo(apex.x, apex.y)
            lineTo(a.x, a.y)
            lineTo(b.x, b.y)
            close()
        }
        drawPath(path = tri, color = faceColor)
    }

    // Crisp outer diamond outline & inner diagonal crystal ridges
    val outline = Path().apply {
        moveTo(top.x, top.y)
        lineTo(right.x, right.y)
        lineTo(bottom.x, bottom.y)
        lineTo(left.x, left.y)
        close()
    }
    drawPath(
        path = outline,
        color = palette.deep.copy(alpha = 0.72f),
        style = Stroke(width = (radius * 0.09f).coerceAtLeast(0.9f), join = StrokeJoin.Miter)
    )
    val ridgeColor = Color.White.copy(alpha = 0.62f)
    val ridgeStroke = (radius * 0.07f).coerceAtLeast(0.7f)
    drawLine(ridgeColor, apex, top, strokeWidth = ridgeStroke)
    drawLine(ridgeColor, apex, left, strokeWidth = ridgeStroke)
    drawLine(palette.highlight.copy(alpha = 0.55f), apex, right, strokeWidth = ridgeStroke)
    drawLine(palette.deep.copy(alpha = 0.55f), apex, bottom, strokeWidth = ridgeStroke)

    // Brilliant crystal apex glint
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = radius * 0.16f,
        center = apex
    )
}

/**
 * 5. Planetas ("Orbe cósmico con anillo orbital"):
 * Cosmic banded sphere encircled by a tilted luminous orbital ring.
 */
internal fun DrawScope.drawPlanetBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val planetR = radius * 0.78f
    val ringW = radius * 2.26f
    val ringH = radius * 0.76f
    val ringTopLeft = Offset(center.x - ringW / 2f, center.y - ringH / 2f)

    // Back half of tilted orbital ring
    rotate(degrees = -24f, pivot = center) {
        drawArc(
            color = palette.highlight.copy(alpha = 0.58f),
            startAngle = 180f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = Size(ringW, ringH),
            style = Stroke(width = (radius * 0.17f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
        )
    }

    // Main planet sphere
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(palette.highlight, palette.primary, palette.deep),
            center = center - Offset(planetR * 0.30f, planetR * 0.30f),
            radius = planetR * 1.40f
        ),
        radius = planetR,
        center = center
    )

    // Soft atmospheric bands across planet surface
    rotate(degrees = -24f, pivot = center) {
        drawLine(
            color = Color.White.copy(alpha = 0.28f),
            start = center + Offset(-planetR * 0.76f, -planetR * 0.24f),
            end = center + Offset(planetR * 0.76f, -planetR * 0.24f),
            strokeWidth = (radius * 0.12f).coerceAtLeast(1.0f),
            cap = StrokeCap.Round
        )
        drawLine(
            color = palette.deep.copy(alpha = 0.38f),
            start = center + Offset(-planetR * 0.78f, planetR * 0.26f),
            end = center + Offset(planetR * 0.78f, planetR * 0.26f),
            strokeWidth = (radius * 0.14f).coerceAtLeast(1.1f),
            cap = StrokeCap.Round
        )

        // Front half of tilted orbital ring passing in front of the sphere
        drawArc(
            brush = Brush.horizontalGradient(
                colors = listOf(palette.primary, Color.White, palette.highlight),
                startX = ringTopLeft.x,
                endX = ringTopLeft.x + ringW
            ),
            startAngle = 0f,
            sweepAngle = 180f,
            useCenter = false,
            topLeft = ringTopLeft,
            size = Size(ringW, ringH),
            style = Stroke(width = (radius * 0.18f).coerceAtLeast(1.5f), cap = StrokeCap.Round)
        )
    }

    // Specular starlight dot on upper-left of planet
    drawCircle(
        color = Color.White.copy(alpha = 0.88f),
        radius = planetR * 0.20f,
        center = center - Offset(planetR * 0.32f, planetR * 0.34f)
    )
}

/**
 * 6. Gotas ("Rocío translúcido con brillo puro"):
 * Semi-transparent dewdrop letting the board subtly peek through, with crisp contour and pure glint.
 */
internal fun DrawScope.drawDewdropBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    // Semi-transparent glass-water body so the underlying hole/board faintly peeks through
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.26f),
                palette.primary.copy(alpha = 0.42f),
                palette.deep.copy(alpha = 0.68f)
            ),
            center = center - Offset(radius * 0.15f, radius * 0.15f),
            radius = radius * 1.15f
        ),
        radius = radius * 0.98f,
        center = center
    )

    // Luminous internal refracted light crescent at the bottom edge
    drawArc(
        color = palette.highlight.copy(alpha = 0.88f),
        startAngle = 22f,
        sweepAngle = 136f,
        useCenter = false,
        topLeft = center - Offset(radius * 0.72f, radius * 0.72f),
        size = Size(radius * 1.44f, radius * 1.44f),
        style = Stroke(width = (radius * 0.18f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
    )

    // Crisp colored liquid meniscus contour
    drawCircle(
        color = palette.primary.copy(alpha = 0.95f),
        radius = radius * 0.96f,
        center = center,
        style = Stroke(width = (radius * 0.14f).coerceAtLeast(1.2f))
    )
    drawCircle(
        color = palette.highlight.copy(alpha = 0.75f),
        radius = radius * 0.90f,
        center = center,
        style = Stroke(width = (radius * 0.05f).coerceAtLeast(0.6f))
    )

    // Pure sharp dewdrop specular highlight + micro sparkle
    drawCircle(
        color = Color.White.copy(alpha = 0.96f),
        radius = radius * 0.24f,
        center = center - Offset(radius * 0.34f, radius * 0.34f)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.75f),
        radius = radius * 0.10f,
        center = center - Offset(radius * 0.12f, radius * 0.54f)
    )
}

/**
 * 7. Engranajes ("Pieza mecánica con núcleo metálico"):
 * Precision 8-tooth cogwheel with metallic brushed core & axle ring.
 */
internal fun DrawScope.drawGearBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val teeth = 8
    val outerR = radius * 1.05f
    val innerR = radius * 0.80f
    val gearPath = Path()
    val stepDeg = 360.0 / teeth
    for (i in 0 until teeth) {
        val base = i * stepDeg
        val a0 = (base - stepDeg * 0.22) * (PI / 180.0)
        val a1 = (base - stepDeg * 0.14) * (PI / 180.0)
        val a2 = (base + stepDeg * 0.14) * (PI / 180.0)
        val a3 = (base + stepDeg * 0.22) * (PI / 180.0)
        val p0 = Offset(center.x + (innerR * cos(a0)).toFloat(), center.y + (innerR * sin(a0)).toFloat())
        val p1 = Offset(center.x + (outerR * cos(a1)).toFloat(), center.y + (outerR * sin(a1)).toFloat())
        val p2 = Offset(center.x + (outerR * cos(a2)).toFloat(), center.y + (outerR * sin(a2)).toFloat())
        val p3 = Offset(center.x + (innerR * cos(a3)).toFloat(), center.y + (innerR * sin(a3)).toFloat())
        if (i == 0) gearPath.moveTo(p0.x, p0.y) else gearPath.lineTo(p0.x, p0.y)
        gearPath.lineTo(p1.x, p1.y)
        gearPath.lineTo(p2.x, p2.y)
        gearPath.lineTo(p3.x, p3.y)
    }
    gearPath.close()

    drawPath(
        path = gearPath,
        brush = Brush.linearGradient(
            colors = listOf(palette.highlight, palette.primary, palette.deep),
            start = center - Offset(radius, radius),
            end = center + Offset(radius, radius)
        )
    )
    drawPath(
        path = gearPath,
        color = palette.deep.copy(alpha = 0.72f),
        style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
    )

    // Recessed gear channel
    drawCircle(
        color = palette.deep.copy(alpha = 0.55f),
        radius = radius * 0.56f,
        center = center
    )

    // Brushed metallic central hub
    drawCircle(
        brush = Brush.linearGradient(
            colors = listOf(Color(0xFFF8FAFC), Color(0xFFB4C0D0), Color(0xFF475569)),
            start = center - Offset(radius * 0.4f, radius * 0.4f),
            end = center + Offset(radius * 0.4f, radius * 0.4f)
        ),
        radius = radius * 0.42f,
        center = center
    )
    drawCircle(
        color = Color(0xFF1E293B),
        radius = radius * 0.16f,
        center = center
    )
}

/**
 * 8. Flores ("Flor de cinco pétalos con centro dorado"):
 * Rounded 5-petal blossom with soft 3D volume and a gleaming golden-pearl center.
 */
internal fun DrawScope.drawFlowerBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val petalDist = radius * 0.48f
    val petalR = radius * 0.52f

    // 5 rounded overlapping petals with soft radial volume
    for (i in 0 until 5) {
        val a = (-90.0 + i * 72.0) * (PI / 180.0)
        val pc = Offset(
            center.x + (petalDist * cos(a)).toFloat(),
            center.y + (petalDist * sin(a)).toFloat()
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(palette.highlight, Color.White, 0.35f),
                    palette.primary,
                    palette.deep
                ),
                center = pc - Offset(petalR * 0.25f, petalR * 0.25f),
                radius = petalR * 1.35f
            ),
            radius = petalR,
            center = pc
        )
        drawCircle(
            color = palette.deep.copy(alpha = 0.40f),
            radius = petalR,
            center = pc,
            style = Stroke(width = (radius * 0.06f).coerceAtLeast(0.6f))
        )
    }

    // Golden-pearl center bead
    drawCircle(
        color = Color(0xFF9A6B16),
        radius = radius * 0.34f,
        center = center
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color(0xFFFFFBEB), Color(0xFFFFE082), Color(0xFFD99B26)),
            center = center - Offset(radius * 0.10f, radius * 0.10f),
            radius = radius * 0.40f
        ),
        radius = radius * 0.30f,
        center = center
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.90f),
        radius = radius * 0.09f,
        center = center - Offset(radius * 0.09f, radius * 0.09f)
    )
}

/**
 * 9. Corazones ("Cristal dulce con brillo especular"):
 * Plump 3D candy-crystal heart with crisp contour and glossy specular curve highlight.
 */
internal fun DrawScope.drawHeartBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val r = radius * 1.04f
    val topDip = Offset(center.x, center.y - r * 0.32f)
    val bottomTip = Offset(center.x, center.y + r * 0.94f)

    val heartPath = Path().apply {
        moveTo(bottomTip.x, bottomTip.y)
        cubicTo(
            center.x - r * 1.18f, center.y + r * 0.26f,
            center.x - r * 1.06f, center.y - r * 0.98f,
            topDip.x, topDip.y
        )
        cubicTo(
            center.x + r * 1.06f, center.y - r * 0.98f,
            center.x + r * 1.18f, center.y + r * 0.26f,
            bottomTip.x, bottomTip.y
        )
        close()
    }

    drawPath(
        path = heartPath,
        brush = Brush.radialGradient(
            colors = listOf(
                lerp(palette.highlight, Color.White, 0.30f),
                palette.primary,
                palette.deep
            ),
            center = center - Offset(r * 0.28f, r * 0.36f),
            radius = r * 1.50f
        )
    )
    drawPath(
        path = heartPath,
        color = palette.deep.copy(alpha = 0.65f),
        style = Stroke(width = (radius * 0.09f).coerceAtLeast(0.9f), join = StrokeJoin.Round)
    )

    // Glossy candy specular highlight on upper-left lobe
    drawArc(
        color = Color.White.copy(alpha = 0.88f),
        startAngle = 205f,
        sweepAngle = 78f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.72f, center.y - r * 0.62f),
        size = Size(r * 0.62f, r * 0.56f),
        style = Stroke(width = (radius * 0.16f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.72f),
        radius = radius * 0.10f,
        center = center + Offset(r * 0.34f, -r * 0.36f)
    )
}

/**
 * 10. Mariposas ("Alas extendidas con borde luminoso"):
 * Top-down symmetrical butterfly with vibrant gradient wings, luminous outline, and delicate accents.
 */
internal fun DrawScope.drawButterflyBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val r = radius * 1.06f
    val wingBrush = Brush.radialGradient(
        colors = listOf(
            lerp(palette.highlight, Color.White, 0.28f),
            palette.primary,
            palette.deep
        ),
        center = center,
        radius = r * 1.15f
    )
    val wingBorder = lerp(palette.highlight, Color.White, 0.55f)

    // Upper left & right wings
    for (dir in listOf(-1f, 1f)) {
        val upperWing = Path().apply {
            moveTo(center.x, center.y - r * 0.10f)
            cubicTo(
                center.x + dir * r * 0.45f, center.y - r * 1.05f,
                center.x + dir * r * 1.18f, center.y - r * 0.68f,
                center.x + dir * r * 0.86f, center.y + r * 0.04f
            )
            cubicTo(
                center.x + dir * r * 0.52f, center.y + r * 0.16f,
                center.x + dir * r * 0.22f, center.y + r * 0.08f,
                center.x, center.y + r * 0.05f
            )
            close()
        }
        drawPath(path = upperWing, brush = wingBrush)
        drawPath(
            path = upperWing,
            color = wingBorder.copy(alpha = 0.90f),
            style = Stroke(width = (radius * 0.09f).coerceAtLeast(0.85f), join = StrokeJoin.Round)
        )

        // Lower rounded wing
        val lowerWing = Path().apply {
            moveTo(center.x, center.y + r * 0.06f)
            cubicTo(
                center.x + dir * r * 0.84f, center.y + r * 0.08f,
                center.x + dir * r * 0.78f, center.y + r * 0.95f,
                center.x + dir * r * 0.24f, center.y + r * 0.82f
            )
            cubicTo(
                center.x + dir * r * 0.08f, center.y + r * 0.62f,
                center.x + dir * r * 0.04f, center.y + r * 0.34f,
                center.x, center.y + r * 0.06f
            )
            close()
        }
        drawPath(path = lowerWing, brush = wingBrush)
        drawPath(
            path = lowerWing,
            color = wingBorder.copy(alpha = 0.82f),
            style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
        )

        // Delicate luminous wing spot
        drawCircle(
            color = Color.White.copy(alpha = 0.78f),
            radius = radius * 0.14f,
            center = Offset(center.x + dir * r * 0.56f, center.y - r * 0.32f)
        )
    }

    // Slender dark butterfly body + delicate antennae
    drawRoundRect(
        color = Color(0xFF1F1721),
        topLeft = Offset(center.x - radius * 0.11f, center.y - radius * 0.44f),
        size = Size(radius * 0.22f, radius * 1.02f),
        cornerRadius = CornerRadius(radius * 0.11f, radius * 0.11f)
    )
    drawLine(
        color = wingBorder.copy(alpha = 0.85f),
        start = Offset(center.x - radius * 0.04f, center.y - radius * 0.42f),
        end = Offset(center.x - radius * 0.24f, center.y - radius * 0.76f),
        strokeWidth = (radius * 0.07f).coerceAtLeast(0.7f),
        cap = StrokeCap.Round
    )
    drawLine(
        color = wingBorder.copy(alpha = 0.85f),
        start = Offset(center.x + radius * 0.04f, center.y - radius * 0.42f),
        end = Offset(center.x + radius * 0.24f, center.y - radius * 0.76f),
        strokeWidth = (radius * 0.07f).coerceAtLeast(0.7f),
        cap = StrokeCap.Round
    )
}

/**
 * 11. Moños ("Lazo coquette con nudo brillante"):
 * Symmetrical coquette ribbon bow with 3D loops, graceful lower tails, and luminous center knot.
 */
internal fun DrawScope.drawBowBody(
    center: Offset,
    radius: Float,
    palette: MarblePalette
) {
    val r = radius * 1.04f
    val knotCenter = center - Offset(0f, r * 0.10f)

    // Two graceful lower ribbon tails
    for (dir in listOf(-1f, 1f)) {
        val tail = Path().apply {
            moveTo(knotCenter.x + dir * r * 0.12f, knotCenter.y + r * 0.14f)
            lineTo(knotCenter.x + dir * r * 0.58f, knotCenter.y + r * 0.88f)
            lineTo(knotCenter.x + dir * r * 0.26f, knotCenter.y + r * 0.74f)
            lineTo(knotCenter.x + dir * r * 0.10f, knotCenter.y + r * 0.96f)
            lineTo(knotCenter.x, knotCenter.y + r * 0.22f)
            close()
        }
        drawPath(
            path = tail,
            brush = Brush.verticalGradient(
                colors = listOf(palette.primary, palette.deep),
                startY = knotCenter.y,
                endY = knotCenter.y + r
            )
        )
        drawPath(
            path = tail,
            color = palette.deep.copy(alpha = 0.60f),
            style = Stroke(width = (radius * 0.07f).coerceAtLeast(0.7f), join = StrokeJoin.Round)
        )
    }

    // Symmetrical puffed left & right bow loops
    for (dir in listOf(-1f, 1f)) {
        val loop = Path().apply {
            moveTo(knotCenter.x, knotCenter.y)
            cubicTo(
                knotCenter.x + dir * r * 0.62f, knotCenter.y - r * 0.88f,
                knotCenter.x + dir * r * 1.18f, knotCenter.y - r * 0.42f,
                knotCenter.x + dir * r * 0.96f, knotCenter.y + r * 0.16f
            )
            cubicTo(
                knotCenter.x + dir * r * 0.78f, knotCenter.y + r * 0.54f,
                knotCenter.x + dir * r * 0.30f, knotCenter.y + r * 0.28f,
                knotCenter.x, knotCenter.y + r * 0.10f
            )
            close()
        }
        drawPath(
            path = loop,
            brush = Brush.radialGradient(
                colors = listOf(
                    lerp(palette.highlight, Color.White, 0.32f),
                    palette.primary,
                    palette.deep
                ),
                center = Offset(knotCenter.x + dir * r * 0.50f, knotCenter.y - r * 0.18f),
                radius = r * 0.85f
            )
        )
        drawPath(
            path = loop,
            color = palette.deep.copy(alpha = 0.58f),
            style = Stroke(width = (radius * 0.08f).coerceAtLeast(0.8f), join = StrokeJoin.Round)
        )
        // Inner ribbon crease
        drawLine(
            color = palette.deep.copy(alpha = 0.42f),
            start = Offset(knotCenter.x + dir * r * 0.18f, knotCenter.y + r * 0.02f),
            end = Offset(knotCenter.x + dir * r * 0.62f, knotCenter.y - r * 0.02f),
            strokeWidth = (radius * 0.08f).coerceAtLeast(0.8f),
            cap = StrokeCap.Round
        )
    }

    // Sculpted rounded center knot with bright specular point
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(Color.White.copy(alpha = 0.85f), palette.highlight, palette.primary, palette.deep),
            center = knotCenter - Offset(radius * 0.10f, radius * 0.10f),
            radius = radius * 0.42f
        ),
        radius = radius * 0.32f,
        center = knotCenter + Offset(0f, r * 0.04f)
    )
    drawCircle(
        color = palette.deep.copy(alpha = 0.65f),
        radius = radius * 0.32f,
        center = knotCenter + Offset(0f, r * 0.04f),
        style = Stroke(width = (radius * 0.07f).coerceAtLeast(0.75f))
    )
    drawCircle(
        color = Color.White.copy(alpha = 0.94f),
        radius = radius * 0.10f,
        center = knotCenter - Offset(radius * 0.08f, radius * 0.06f)
    )
}
