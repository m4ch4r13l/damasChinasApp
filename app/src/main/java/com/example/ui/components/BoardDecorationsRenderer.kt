package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Procedural vector surface textures clipped inside the 6-pointed star playing surface.
 */
fun DrawScope.drawBoardSurfaceTexture(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme
) {
    when (theme.patternStyle) {
        BoardPatternStyle.WOOD_GRAIN -> {
            val grainStep = (scale * 1.05f).coerceAtLeast(9f)
            var gy = center.y - scale * 14f
            var idx = 0
            while (gy < center.y + scale * 14f) {
                drawLine(
                    color = if (idx % 2 == 0) theme.grainDark else theme.grainLight,
                    start = Offset(center.x - scale * 14f, gy),
                    end = Offset(center.x + scale * 14f, gy + scale * 1.8f),
                    strokeWidth = grainStep * 0.44f
                )
                gy += grainStep
                idx++
            }
        }

        BoardPatternStyle.JADE_VEINS, BoardPatternStyle.ROSE_QUARTZ_VEINS -> {
            val isQuartz = theme.patternStyle == BoardPatternStyle.ROSE_QUARTZ_VEINS
            val veinLight = if (isQuartz) Color.White.copy(alpha = 0.34f) else Color(0xFFA7F3D0).copy(alpha = 0.22f)
            val veinMid = if (isQuartz) Color(0xFFFFF0F5).copy(alpha = 0.24f) else Color(0xFF6EE7B7).copy(alpha = 0.14f)
            val rotRad = rotationDegrees * PI / 180.0
            for (i in 0 until 7) {
                val offsetY = (i - 3) * scale * 3.1f
                val path = Path()
                for (step in 0..8) {
                    val t = (step / 8f) * 2f - 1f
                    val lx = t * scale * 13.5f
                    val ly = offsetY + sin(step * 1.15 + i * 1.4).toFloat() * scale * 1.4f
                    val rx = (lx * cos(rotRad) - ly * sin(rotRad)).toFloat()
                    val ry = (lx * sin(rotRad) + ly * cos(rotRad)).toFloat()
                    if (step == 0) path.moveTo(center.x + rx, center.y + ry)
                    else path.lineTo(center.x + rx, center.y + ry)
                }
                drawPath(
                    path = path,
                    color = if (i % 2 == 0) veinLight else veinMid,
                    style = Stroke(width = (scale * if (i % 2 == 0) 0.28f else 0.16f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                )
            }
            // Translucent stone luminosity sheen
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = if (isQuartz) 0.28f else 0.14f), Color.Transparent),
                    center = center - Offset(scale * 3.2f, scale * 3.8f),
                    radius = scale * 9.5f
                ),
                radius = scale * 9.5f,
                center = center - Offset(scale * 3.2f, scale * 3.8f)
            )
        }

        BoardPatternStyle.LAPIS_PYRITE -> {
            // Deep stone mineral swirls + deterministic golden pyrite speckles
            for (i in 0 until 5) {
                val swirlCenter = center + Offset(
                    (cos(i * 1.3) * scale * 5.2f).toFloat(),
                    (sin(i * 1.7) * scale * 4.8f).toFloat()
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF4273D6).copy(alpha = 0.22f), Color.Transparent),
                        center = swirlCenter,
                        radius = scale * 5.5f
                    ),
                    radius = scale * 5.5f,
                    center = swirlCenter
                )
            }
            for (i in 0 until 46) {
                val angle = (i * 137.508 + rotationDegrees) * (PI / 180.0)
                val dist = scale * (1.2f + ((i * 29) % 108) / 10.0f)
                val px = center.x + (dist * cos(angle)).toFloat()
                val py = center.y + (dist * sin(angle)).toFloat()
                val r = scale * (0.09f + (i % 3) * 0.055f)
                drawCircle(
                    color = if (i % 3 == 0) Color(0xFFFFE58F).copy(alpha = 0.72f) else Color(0xFFD6AE4D).copy(alpha = 0.45f),
                    radius = r.coerceAtLeast(1.0f),
                    center = Offset(px, py)
                )
            }
        }

        BoardPatternStyle.TERRACOTTA_MATTE -> {
            // Subtle artisan pottery rings + warm matte clay grain
            for (i in 1..6) {
                drawCircle(
                    color = if (i % 2 == 0) theme.grainDark else theme.grainLight,
                    radius = scale * (i * 2.15f),
                    center = center,
                    style = Stroke(width = scale * 0.45f)
                )
            }
            for (i in 0 until 32) {
                val angle = (i * 113.0 + rotationDegrees) * (PI / 180.0)
                val dist = scale * (1.5f + ((i * 37) % 105) / 10.0f)
                drawCircle(
                    color = if (i % 2 == 0) Color(0xFF4A190C).copy(alpha = 0.14f) else Color(0xFFF7E2C6).copy(alpha = 0.12f),
                    radius = (scale * 0.16f).coerceAtLeast(1.2f),
                    center = Offset(
                        center.x + (dist * cos(angle)).toFloat(),
                        center.y + (dist * sin(angle)).toFloat()
                    )
                )
            }
        }

        BoardPatternStyle.AMBER_GLOW -> {
            // Warm glowing honey depth + bright golden resin rim aura
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color(0xFFFFE49E).copy(alpha = 0.34f),
                        Color(0xFFFFA938).copy(alpha = 0.14f),
                        Color(0xFF521F03).copy(alpha = 0.25f)
                    ),
                    center = center,
                    radius = scale * 13.0f
                ),
                radius = scale * 13.0f,
                center = center
            )
            // Tiny trapped amber light bubbles
            for (i in 0 until 18) {
                val angle = (i * 149.0 + rotationDegrees) * (PI / 180.0)
                val dist = scale * (2.2f + ((i * 41) % 92) / 10.0f)
                val p = Offset(
                    center.x + (dist * cos(angle)).toFloat(),
                    center.y + (dist * sin(angle)).toFloat()
                )
                drawCircle(
                    color = Color(0xFFFFF2C2).copy(alpha = 0.28f),
                    radius = scale * (0.14f + (i % 3) * 0.06f),
                    center = p
                )
            }
        }

        BoardPatternStyle.CYBER_PCB -> {
            // Subtle neon cyan/green circuit board traces & solder pads
            val traceCyan = Color(0xFF22D3EE).copy(alpha = 0.16f)
            val traceGreen = Color(0xFF39FF88).copy(alpha = 0.13f)
            for (i in 0 until 6) {
                val a1 = (i * 60.0 + rotationDegrees) * (PI / 180.0)
                val a2 = ((i * 60.0) + 30.0 + rotationDegrees) * (PI / 180.0)
                val pStart = Offset(center.x + (scale * 3.0f * cos(a1)).toFloat(), center.y + (scale * 3.0f * sin(a1)).toFloat())
                val pMid = Offset(center.x + (scale * 6.8f * cos(a1)).toFloat(), center.y + (scale * 6.8f * sin(a1)).toFloat())
                val pEnd = Offset(center.x + (scale * 9.8f * cos(a2)).toFloat(), center.y + (scale * 9.8f * sin(a2)).toFloat())
                val traceColor = if (i % 2 == 0) traceCyan else traceGreen
                drawLine(traceColor, pStart, pMid, strokeWidth = (scale * 0.11f).coerceAtLeast(1.1f))
                drawLine(traceColor, pMid, pEnd, strokeWidth = (scale * 0.11f).coerceAtLeast(1.1f))
                drawCircle(traceColor.copy(alpha = 0.34f), radius = scale * 0.24f, center = pMid, style = Stroke(width = 1.2f))
                drawCircle(traceColor.copy(alpha = 0.30f), radius = scale * 0.18f, center = pEnd)
            }
        }

        BoardPatternStyle.GALAXY_NEBULA -> {
            // Violet & soft magenta cosmic nebula clouds + micro stars
            val nebula1 = center + Offset(-scale * 3.6f, -scale * 2.4f)
            val nebula2 = center + Offset(scale * 4.2f, scale * 2.6f)
            val nebula3 = center + Offset(scale * 1.4f, -scale * 4.6f)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFA855F7).copy(alpha = 0.36f), Color.Transparent),
                    center = nebula1,
                    radius = scale * 8.4f
                ),
                radius = scale * 8.4f,
                center = nebula1
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFFEC4899).copy(alpha = 0.28f), Color.Transparent),
                    center = nebula2,
                    radius = scale * 7.8f
                ),
                radius = scale * 7.8f,
                center = nebula2
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.20f), Color.Transparent),
                    center = nebula3,
                    radius = scale * 6.0f
                ),
                radius = scale * 6.0f,
                center = nebula3
            )
            for (i in 0 until 34) {
                val angle = (i * 137.5 + rotationDegrees) * (PI / 180.0)
                val dist = scale * (1.4f + ((i * 31) % 108) / 10.0f)
                val p = Offset(center.x + (dist * cos(angle)).toFloat(), center.y + (dist * sin(angle)).toFloat())
                drawCircle(
                    color = Color.White.copy(alpha = 0.30f + (i % 4) * 0.14f),
                    radius = (scale * (0.07f + (i % 3) * 0.04f)).coerceAtLeast(0.9f),
                    center = p
                )
            }
        }

        BoardPatternStyle.PARCHMENT_VIGNETTE -> {
            // Aged darkened edges + subtle antique paper fibers
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        Color.Transparent,
                        Color(0xFF8C6233).copy(alpha = 0.12f),
                        Color(0xFF543618).copy(alpha = 0.34f)
                    ),
                    center = center,
                    radius = scale * 13.4f
                ),
                radius = scale * 13.4f,
                center = center
            )
            val step = (scale * 1.4f).coerceAtLeast(11f)
            var y = center.y - scale * 13f
            while (y < center.y + scale * 13f) {
                drawLine(
                    color = Color(0xFF6B4C2A).copy(alpha = 0.06f),
                    start = Offset(center.x - scale * 13f, y),
                    end = Offset(center.x + scale * 13f, y),
                    strokeWidth = 1f
                )
                y += step
            }
        }

        BoardPatternStyle.GLACIER_CRYSTAL -> {
            // Diagonal crystalline ice facets & frost sheen
            for (i in 0 until 6) {
                val a = (30.0 + i * 60.0 + rotationDegrees) * (PI / 180.0)
                val p1 = Offset(center.x + (scale * 13.5f * cos(a)).toFloat(), center.y + (scale * 13.5f * sin(a)).toFloat())
                drawLine(
                    color = Color.White.copy(alpha = 0.36f),
                    start = center,
                    end = p1,
                    strokeWidth = (scale * 0.24f).coerceAtLeast(1.4f)
                )
            }
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(Color.White.copy(alpha = 0.42f), Color.Transparent, Color(0xFF7DD3FC).copy(alpha = 0.18f)),
                    start = center - Offset(scale * 10f, scale * 10f),
                    end = center + Offset(scale * 10f, scale * 10f)
                ),
                radius = scale * 13.0f,
                center = center
            )
        }

        BoardPatternStyle.SAKURA_BLOSSOM -> {
            // Delicate floating sakura petals scattered softly near the corners
            for (i in 0 until 6) {
                val a = (90.0 + i * 60.0 + rotationDegrees) * (PI / 180.0)
                val petalCenter = Offset(
                    center.x + (scale * 9.8f * cos(a)).toFloat(),
                    center.y + (scale * 9.8f * sin(a)).toFloat()
                )
                drawMiniBlossom(
                    center = petalCenter,
                    radius = scale * 0.72f,
                    petalColor = Color(0xFFF49AB5).copy(alpha = 0.34f),
                    centerColor = Color(0xFFFFE599).copy(alpha = 0.45f)
                )
            }
        }

        BoardPatternStyle.LAVENDER_LACE -> {
            // Pastel lilac / baby-pink / pearl-white radial blend
            drawCircle(
                brush = Brush.linearGradient(
                    colors = listOf(
                        Color(0xFFFFFFFF).copy(alpha = 0.35f),
                        Color(0xFFE9D5FF).copy(alpha = 0.22f),
                        Color(0xFFFBCFE8).copy(alpha = 0.28f)
                    ),
                    start = center - Offset(scale * 11f, scale * 11f),
                    end = center + Offset(scale * 11f, scale * 11f)
                ),
                radius = scale * 13.0f,
                center = center
            )
        }

        BoardPatternStyle.GARDEN_MEADOW -> {
            // Soft sunlit mint glow in center
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color.White.copy(alpha = 0.36f), Color(0xFFA7F3D0).copy(alpha = 0.16f), Color.Transparent),
                    center = center,
                    radius = scale * 10.5f
                ),
                radius = scale * 10.5f,
                center = center
            )
        }
    }
}

/**
 * Draws theme-specific center filigree inside the central hexagon (e.g., Lavender lace mandala,
 * Cyberpunk circuit core, Sakura blossom medallion).
 */
fun DrawScope.drawThemeCenterOrnament(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme
) {
    when (theme.patternStyle) {
        BoardPatternStyle.LAVENDER_LACE -> {
            // Delicate 12-petal lace / mandala geometric rosette
            val laceColor = Color(0xFF936BB8).copy(alpha = 0.24f)
            val laceWhite = Color.White.copy(alpha = 0.48f)
            for (i in 0 until 12) {
                val a = (i * 30.0 + rotationDegrees) * (PI / 180.0)
                val loopCenter = Offset(
                    center.x + (scale * 3.15f * cos(a)).toFloat(),
                    center.y + (scale * 3.15f * sin(a)).toFloat()
                )
                drawCircle(
                    color = if (i % 2 == 0) laceColor else laceWhite,
                    radius = scale * 1.45f,
                    center = loopCenter,
                    style = Stroke(width = (scale * 0.08f).coerceAtLeast(0.9f))
                )
            }
            drawCircle(
                color = laceColor,
                radius = scale * 4.6f,
                center = center,
                style = Stroke(width = (scale * 0.09f).coerceAtLeast(1.0f))
            )
        }

        BoardPatternStyle.CYBER_PCB -> {
            // Digital octagonal cyber reticle in the center
            drawCircle(
                color = Color(0xFF22D3EE).copy(alpha = 0.34f),
                radius = scale * 3.6f,
                center = center,
                style = Stroke(width = (scale * 0.09f).coerceAtLeast(1.0f))
            )
            for (i in 0 until 6) {
                val a = (i * 60.0 + rotationDegrees) * (PI / 180.0)
                val p1 = Offset(center.x + (scale * 1.6f * cos(a)).toFloat(), center.y + (scale * 1.6f * sin(a)).toFloat())
                val p2 = Offset(center.x + (scale * 3.6f * cos(a)).toFloat(), center.y + (scale * 3.6f * sin(a)).toFloat())
                drawLine(Color(0xFF39FF88).copy(alpha = 0.32f), p1, p2, strokeWidth = (scale * 0.09f).coerceAtLeast(1f))
            }
        }

        BoardPatternStyle.SAKURA_BLOSSOM -> {
            drawMiniBlossom(
                center = center,
                radius = scale * 2.15f,
                petalColor = Color(0xFFF397B4).copy(alpha = 0.24f),
                centerColor = Color(0xFFFCD34D).copy(alpha = 0.38f)
            )
        }

        else -> Unit
    }
}

/**
 * Draws the decorative elements along the circular outer platter rim (rivets, pearls, stars,
 * cherry blossom branches, or enchanted wildflower daisies & leaves).
 */
fun DrawScope.drawBoardRimDecorations(
    center: Offset,
    scale: Float,
    rotationDegrees: Float,
    theme: BoardVisualTheme
) {
    when (theme.rimDecorStyle) {
        BoardRimDecorStyle.BRASS_RIVETS,
        BoardRimDecorStyle.BRONZE_RIVETS,
        BoardRimDecorStyle.SILVER_RIVETS,
        BoardRimDecorStyle.PEARL_RIVETS -> {
            val studColors = when (theme.rimDecorStyle) {
                BoardRimDecorStyle.BRASS_RIVETS -> listOf(theme.filigreeBright, theme.filigreeAccent, Color(0xFF5A3D17))
                BoardRimDecorStyle.BRONZE_RIVETS -> listOf(Color(0xFFEBD0A0), Color(0xFF9E7742), Color(0xFF473118))
                BoardRimDecorStyle.SILVER_RIVETS -> listOf(Color(0xFFFFFFFF), Color(0xFFB8C4D4), Color(0xFF475569))
                BoardRimDecorStyle.PEARL_RIVETS -> listOf(Color(0xFFFFFFFF), Color(0xFFFFF0F5), Color(0xFFD6B4C2))
                else -> listOf(theme.filigreeBright, theme.filigreeAccent, Color(0xFF5A3D17))
            }
            for (i in 0 until 6) {
                val valleyAngle = (120.0 + i * 60.0 + rotationDegrees) * (PI / 180.0)
                val studPos = Offset(
                    x = center.x + (scale * 13.45f * cos(valleyAngle)).toFloat(),
                    y = center.y + (scale * 13.45f * sin(valleyAngle)).toFloat()
                )
                val studR = scale * 0.34f
                drawCircle(
                    color = Color.Black.copy(alpha = 0.42f),
                    radius = studR * 1.15f,
                    center = studPos + Offset(0f, scale * 0.08f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = studColors,
                        center = studPos - Offset(studR * 0.3f, studR * 0.3f),
                        radius = studR * 1.4f
                    ),
                    radius = studR,
                    center = studPos
                )
            }
        }

        BoardRimDecorStyle.GALAXY_STARS -> {
            // Glowing 4-point stars + twinkling starlight specks around the circular outer rim
            for (i in 0 until 18) {
                val a = (i * 20.0 + rotationDegrees) * (PI / 180.0)
                val rDist = scale * (13.15f + (i % 3) * 0.32f)
                val pos = Offset(center.x + (rDist * cos(a)).toFloat(), center.y + (rDist * sin(a)).toFloat())
                if (i % 3 == 0) {
                    drawFourPointStar(pos, scale * 0.44f, Color(0xFFFDF4FF))
                } else {
                    drawCircle(
                        color = if (i % 2 == 0) Color(0xFFBAE6FD).copy(alpha = 0.85f) else Color(0xFFF5D0FE).copy(alpha = 0.78f),
                        radius = (scale * 0.16f).coerceAtLeast(1.2f),
                        center = pos
                    )
                }
            }
        }

        BoardRimDecorStyle.SAKURA_BRANCHES -> {
            // Delicate bamboo-rim cherry blossom twigs + pink sakura flowers in the 6 valleys
            for (i in 0 until 6) {
                val valleyDeg = 120.0 + i * 60.0 + rotationDegrees
                val aCenter = valleyDeg * (PI / 180.0)
                val aLeft = (valleyDeg - 11.0) * (PI / 180.0)
                val aRight = (valleyDeg + 11.0) * (PI / 180.0)
                val pLeft = Offset(center.x + (scale * 13.45f * cos(aLeft)).toFloat(), center.y + (scale * 13.45f * sin(aLeft)).toFloat())
                val pMid = Offset(center.x + (scale * 13.55f * cos(aCenter)).toFloat(), center.y + (scale * 13.55f * sin(aCenter)).toFloat())
                val pRight = Offset(center.x + (scale * 13.30f * cos(aRight)).toFloat(), center.y + (scale * 13.30f * sin(aRight)).toFloat())
                drawLine(Color(0xFF704832), pLeft, pMid, strokeWidth = (scale * 0.16f).coerceAtLeast(1.4f), cap = StrokeCap.Round)
                drawLine(Color(0xFF704832), pMid, pRight, strokeWidth = (scale * 0.12f).coerceAtLeast(1.1f), cap = StrokeCap.Round)
                drawMiniBlossom(pMid, scale * 0.48f, Color(0xFFFFC1D6), Color(0xFFFFE082))
                drawMiniBlossom(pRight, scale * 0.30f, Color(0xFFFFDCE8), Color(0xFFFFE599))
            }
        }

        BoardRimDecorStyle.GARDEN_DAISIES -> {
            // Wildflower daisies and tiny sage leaves decorating the circular frame
            for (i in 0 until 6) {
                val valleyDeg = 120.0 + i * 60.0 + rotationDegrees
                val aCenter = valleyDeg * (PI / 180.0)
                val aLeft = (valleyDeg - 8.5) * (PI / 180.0)
                val aRight = (valleyDeg + 8.5) * (PI / 180.0)
                val pCenter = Offset(center.x + (scale * 13.45f * cos(aCenter)).toFloat(), center.y + (scale * 13.45f * sin(aCenter)).toFloat())
                val pLeft = Offset(center.x + (scale * 13.45f * cos(aLeft)).toFloat(), center.y + (scale * 13.45f * sin(aLeft)).toFloat())
                val pRight = Offset(center.x + (scale * 13.45f * cos(aRight)).toFloat(), center.y + (scale * 13.45f * sin(aRight)).toFloat())

                // Tiny sage leaves flanking each daisy
                drawTinyLeaf(pLeft, scale * 0.34f, (valleyDeg - 40.0), Color(0xFF86C596))
                drawTinyLeaf(pRight, scale * 0.34f, (valleyDeg + 40.0), Color(0xFF86C596))
                // White wildflower daisy with sunny yellow center
                drawMiniBlossom(pCenter, scale * 0.46f, Color(0xFFFFFFFF), Color(0xFFFACC15))
            }
        }
    }
}

private fun DrawScope.drawMiniBlossom(
    center: Offset,
    radius: Float,
    petalColor: Color,
    centerColor: Color
) {
    val petalR = radius * 0.54f
    val offsetDist = radius * 0.50f
    for (p in 0 until 5) {
        val a = (-90.0 + p * 72.0) * (PI / 180.0)
        val pc = Offset(
            center.x + (offsetDist * cos(a)).toFloat(),
            center.y + (offsetDist * sin(a)).toFloat()
        )
        drawCircle(color = petalColor, radius = petalR, center = pc)
    }
    drawCircle(color = centerColor, radius = radius * 0.30f, center = center)
}

private fun DrawScope.drawTinyLeaf(
    center: Offset,
    size: Float,
    angleDeg: Double,
    color: Color
) {
    val rad = angleDeg * (PI / 180.0)
    val cosA = cos(rad).toFloat()
    val sinA = sin(rad).toFloat()
    val tip = Offset(center.x + size * cosA, center.y + size * sinA)
    val base = Offset(center.x - size * 0.7f * cosA, center.y - size * 0.7f * sinA)
    val perpX = -sinA * size * 0.55f
    val perpY = cosA * size * 0.55f
    val path = Path().apply {
        moveTo(base.x, base.y)
        quadraticTo(center.x + perpX, center.y + perpY, tip.x, tip.y)
        quadraticTo(center.x - perpX, center.y - perpY, base.x, base.y)
        close()
    }
    drawPath(path = path, color = color)
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    radius: Float,
    color: Color
) {
    val path = Path()
    for (i in 0 until 8) {
        val a = (-90.0 + i * 45.0) * (PI / 180.0)
        val r = if (i % 2 == 0) radius else radius * 0.28f
        val x = center.x + (r * cos(a)).toFloat()
        val y = center.y + (r * sin(a)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    drawPath(path = path, color = color)
}

/**
 * Compact miniature procedural vector preview of a [BoardVisualTheme] showing its circular plinth,
 * star surface gradient, filigree trim, and signature decor hint.
 */
@Composable
fun BoardThemeSwatchPreview(
    theme: BoardVisualTheme,
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)

        // Outer circular plinth
        drawCircle(
            brush = Brush.linearGradient(
                listOf(theme.plinthTop, theme.plinthMid, theme.plinthBottom)
            ),
            radius = r * 0.96f,
            center = c
        )
        drawCircle(
            color = theme.filigreeBright.copy(alpha = 0.75f),
            radius = r * 0.92f,
            center = c,
            style = Stroke(width = (r * 0.08f).coerceAtLeast(1.0f))
        )

        // Inner 6-point miniature star
        val star = Path()
        for (i in 0 until 12) {
            val a = (90.0 + i * 30.0) * (PI / 180.0)
            val rad = if (i % 2 == 0) r * 0.76f else r * 0.44f
            val x = c.x + (rad * cos(a)).toFloat()
            val y = c.y + (rad * sin(a)).toFloat()
            if (i == 0) star.moveTo(x, y) else star.lineTo(x, y)
        }
        star.close()

        drawPath(
            path = star,
            brush = Brush.radialGradient(
                colors = listOf(theme.surfaceLight, theme.surfaceMid, theme.surfaceDeep),
                center = c - Offset(r * 0.14f, r * 0.14f),
                radius = r * 0.9f
            )
        )
        drawPath(
            path = star,
            color = theme.filigreeBright.copy(alpha = 0.85f),
            style = Stroke(width = (r * 0.06f).coerceAtLeast(0.8f))
        )

        // Tiny center dot/hint matching the theme
        drawCircle(
            color = theme.filigreeAccent.copy(alpha = 0.75f),
            radius = r * 0.15f,
            center = c
        )
    }
}
