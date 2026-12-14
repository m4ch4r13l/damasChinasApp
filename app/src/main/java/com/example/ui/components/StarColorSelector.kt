package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SwapHoriz
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.game.ColorAxis
import com.example.game.StarCorner
import com.example.ui.theme.BoardMapleDeep
import com.example.ui.theme.BoardMapleLight
import com.example.ui.theme.BoardMapleMid
import com.example.ui.theme.BoardOuterRim
import com.example.ui.theme.BoardRimHighlight
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.sin

/**
 * Interactive artisanal 6-pointed star color-line and player-color selector.
 *
 * Lets players:
 * - For 2 players: pick 1 of the 3 opposing color lines (Rojo-Azul, Violeta-Ámbar, Verde-Turquesa)
 *   AND pick which color on that line to play (e.g. Rojo OR Azul).
 * - For 4 players: pick any 2 of the 3 opposing color lines AND pick which of those 4 colors to be.
 * - For 3 players: pick either symmetric triangle AND pick which of the 3 colors to be.
 * - For 6 players: pick any of the 6 colors on the full star.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StarColorSelectorPanel(
    playerCount: Int,
    activeCorners: List<StarCorner>,
    myCorner: StarCorner,
    seatLabels: Map<StarCorner, String> = emptyMap(),
    canChangeLines: Boolean = true,
    onSelectAxis: (ColorAxis) -> Unit = {},
    onSelectTriangleFor3: (useAlternate: Boolean) -> Unit = {},
    onSelectCorner: (StarCorner) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeSet = activeCorners.toSet()
    val activeAxes = ColorAxis.entries.filter { it.primaryCorner in activeSet && it.oppositeCorner in activeSet }
    val isAltTriangle3 = playerCount == 3 && activeCorners.firstOrNull()?.id?.rem(2) == 1

    ArtisanalPanel(
        modifier = modifier,
        highlighted = false,
        contentPadding = 16.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Líneas y tu color",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = when {
                        !canChangeLines -> "Toca un color activo en la estrella para elegirlo"
                        playerCount == 2 -> "Elige una línea de colores y qué extremo serás"
                        playerCount == 4 -> "Elige 2 líneas opuestas y tu color en ellas"
                        playerCount == 3 -> "Elige un trío simétrico y tu color"
                        else -> "Toca cualquier punta de la estrella para ser ese color"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            // Active color badge
            Surface(
                shape = CircleShape,
                color = myCorner.marblePalette().primary.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, myCorner.marblePalette().primary.copy(alpha = 0.75f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    MarbleDot(corner = myCorner, size = 14.dp)
                    Text(
                        text = myCorner.labelEs,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interactive miniature 6-pointed star canvas
        Box(
            modifier = Modifier.fillMaxWidth(),
            contentAlignment = Alignment.Center
        ) {
            InteractiveStarCanvas(
                activeCorners = activeSet,
                activeAxes = activeAxes,
                myCorner = myCorner,
                canTapInactiveCorners = canChangeLines,
                onCornerTapped = onSelectCorner,
                modifier = Modifier
                    .size(220.dp)
                    .testTag("interactive_star_color_picker")
            )
        }

        // Line selector chips (for 2, 3, or 4 players when host/local can pick lines)
        if (canChangeLines && (playerCount == 2 || playerCount == 4)) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = if (playerCount == 2) "Línea de colores (1 activa)" else "Líneas de colores (2 activas)",
                style = MaterialTheme.typography.labelMedium,
                color = BrassGoldBright
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ColorAxis.entries.forEach { axis ->
                    val isSelected = axis in activeAxes
                    AxisLineChip(
                        axis = axis,
                        selected = isSelected,
                        onClick = { onSelectAxis(axis) },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("color_axis_${axis.id}")
                    )
                }
            }
        } else if (canChangeLines && playerCount == 3) {
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Trío simétrico en la estrella",
                style = MaterialTheme.typography.labelMedium,
                color = BrassGoldBright
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                TrianglePresetChip(
                    corners = listOf(StarCorner.BOTTOM, StarCorner.TOP_LEFT, StarCorner.TOP_RIGHT),
                    label = "Rojo · Verde · Ámbar",
                    selected = !isAltTriangle3,
                    onClick = { onSelectTriangleFor3(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("triangle_preset_a")
                )
                TrianglePresetChip(
                    corners = listOf(StarCorner.BOTTOM_LEFT, StarCorner.TOP, StarCorner.BOTTOM_RIGHT),
                    label = "Violeta · Azul · Turq.",
                    selected = isAltTriangle3,
                    onClick = { onSelectTriangleFor3(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("triangle_preset_b")
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))
        BrassRuleDivider()
        Spacer(modifier = Modifier.height(10.dp))

        // Direct player-color selector pills for every active corner on the chosen line(s)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "¿Qué color quieres ser?",
                style = MaterialTheme.typography.labelMedium,
                color = BrassGoldBright
            )
            if (playerCount == 2 && activeCorners.size == 2) {
                val other = activeCorners.firstOrNull { it != myCorner }
                if (other != null) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .clickable { onSelectCorner(other) }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                            .testTag("swap_color_side_button"),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwapHoriz,
                            contentDescription = "Cambiar al color opuesto",
                            tint = BrassGold,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Invertir",
                            style = MaterialTheme.typography.labelSmall,
                            color = BrassGold
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            activeCorners.forEach { corner ->
                val isMine = corner == myCorner
                val occupantLabel = seatLabels[corner]
                PlayerColorChoicePill(
                    corner = corner,
                    selected = isMine,
                    occupantLabel = if (isMine) "Tú" else occupantLabel,
                    onClick = { onSelectCorner(corner) },
                    modifier = Modifier.testTag("pick_color_${corner.id}")
                )
            }
        }
    }
}

@Composable
private fun InteractiveStarCanvas(
    activeCorners: Set<StarCorner>,
    activeAxes: List<ColorAxis>,
    myCorner: StarCorner,
    canTapInactiveCorners: Boolean,
    onCornerTapped: (StarCorner) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .semantics { contentDescription = "Estrella interactiva para elegir líneas y color de canicas" }
            .pointerInput(activeCorners, canTapInactiveCorners) {
                detectTapGestures { tap ->
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val tipOrbit = min(size.width, size.height) * 0.37f
                    var bestCorner: StarCorner? = null
                    var bestDist = min(size.width, size.height) * 0.22f
                    for (corner in StarCorner.entries) {
                        val pos = cornerTipOffset(corner, center, tipOrbit)
                        val dist = hypot(tap.x - pos.x, tap.y - pos.y)
                        if (dist < bestDist) {
                            bestDist = dist
                            bestCorner = corner
                        }
                    }
                    if (bestCorner != null && (bestCorner in activeCorners || canTapInactiveCorners)) {
                        onCornerTapped(bestCorner)
                    }
                }
            }
    ) {
        val minDim = min(size.width, size.height)
        val center = Offset(size.width / 2f, size.height / 2f)
        val outerR = minDim * 0.46f
        val innerR = minDim * 0.265f
        val tipOrbit = minDim * 0.355f

        // Ambient warm spotlight under star
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(BrassGold.copy(alpha = 0.16f), Color.Transparent),
                center = center,
                radius = minDim * 0.50f
            ),
            radius = minDim * 0.50f,
            center = center
        )

        // Outer wooden walnut star frame
        val outerStar = buildMiniStarPath(center, outerR, innerR)
        val innerStar = buildMiniStarPath(center, outerR * 0.93f, innerR * 0.92f)
        drawPath(
            path = outerStar,
            brush = Brush.linearGradient(
                colors = listOf(BoardRimHighlight, BoardOuterRim, Color(0xFF23150D)),
                start = Offset(0f, 0f),
                end = Offset(size.width, size.height)
            )
        )
        drawPath(
            path = innerStar,
            brush = Brush.radialGradient(
                colors = listOf(BoardMapleLight.copy(alpha = 0.92f), BoardMapleMid.copy(alpha = 0.88f), BoardMapleDeep),
                center = center - Offset(minDim * 0.06f, minDim * 0.06f),
                radius = outerR * 1.1f
            )
        )
        drawPath(
            path = innerStar,
            color = BrassGold.copy(alpha = 0.50f),
            style = Stroke(width = 1.6.dp.toPx())
        )

        // Draw colored corner triangles (bright for active, faint for inactive)
        for (corner in StarCorner.entries) {
            val isActive = corner in activeCorners
            val tipAngle = 90.0 + corner.id * 60.0
            val pTip = polarOffset(center, outerR * 0.91f, tipAngle)
            val pLeft = polarOffset(center, innerR * 0.90f, tipAngle - 30.0)
            val pRight = polarOffset(center, innerR * 0.90f, tipAngle + 30.0)
            val tri = Path().apply {
                moveTo(pTip.x, pTip.y)
                lineTo(pLeft.x, pLeft.y)
                lineTo(pRight.x, pRight.y)
                close()
            }
            val c = corner.marblePalette().primary
            drawPath(
                path = tri,
                color = c.copy(alpha = if (isActive) 0.30f else 0.07f)
            )
            if (isActive) {
                drawPath(
                    path = tri,
                    color = c.copy(alpha = 0.55f),
                    style = Stroke(width = 1.2.dp.toPx())
                )
            }
        }

        // Draw glowing opposing axis lines connecting each active color pair
        for (axis in ColorAxis.entries) {
            val isAxisActive = axis in activeAxes
            val p1 = cornerTipOffset(axis.primaryCorner, center, tipOrbit)
            val p2 = cornerTipOffset(axis.oppositeCorner, center, tipOrbit)
            if (isAxisActive) {
                val grad = Brush.linearGradient(
                    colors = listOf(
                        axis.primaryCorner.marblePalette().primary,
                        BrassGoldBright,
                        axis.oppositeCorner.marblePalette().primary
                    ),
                    start = p1,
                    end = p2
                )
                drawLine(
                    brush = grad,
                    start = p1,
                    end = p2,
                    strokeWidth = 3.2.dp.toPx(),
                    cap = StrokeCap.Round
                )
            } else {
                drawLine(
                    color = Color(0xFF4A3120).copy(alpha = 0.25f),
                    start = p1,
                    end = p2,
                    strokeWidth = 1.dp.toPx(),
                    cap = StrokeCap.Round
                )
            }
        }

        // Center brass compass medallion
        drawCircle(
            color = EspressoDark.copy(alpha = 0.80f),
            radius = minDim * 0.055f,
            center = center
        )
        drawCircle(
            color = BrassGoldBright.copy(alpha = 0.85f),
            radius = minDim * 0.055f,
            center = center,
            style = Stroke(width = 1.4.dp.toPx())
        )
        drawCircle(
            color = BrassGoldBright,
            radius = minDim * 0.018f,
            center = center
        )

        // Draw the 6 interactive jewel marble nodes at each star tip
        for (corner in StarCorner.entries) {
            val pos = cornerTipOffset(corner, center, tipOrbit)
            val isActive = corner in activeCorners
            val isMine = corner == myCorner
            val palette = corner.marblePalette()
            val nodeR = when {
                isMine -> minDim * 0.088f
                isActive -> minDim * 0.072f
                else -> minDim * 0.054f
            }

            if (isMine) {
                // Luminous golden selection halo
                drawCircle(
                    color = BrassGoldBright.copy(alpha = 0.32f),
                    radius = nodeR * 1.52f,
                    center = pos
                )
                drawCircle(
                    color = BrassGoldBright,
                    radius = nodeR * 1.24f,
                    center = pos,
                    style = Stroke(width = 2.4.dp.toPx())
                )
            } else if (isActive) {
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = nodeR * 1.18f,
                    center = pos,
                    style = Stroke(width = 1.4.dp.toPx())
                )
            }

            // Grounded shadow
            drawCircle(
                color = Color.Black.copy(alpha = if (isActive) 0.48f else 0.24f),
                radius = nodeR,
                center = pos + Offset(1.5.dp.toPx(), 2.dp.toPx())
            )

            // Jewel sphere
            drawCircle(
                brush = Brush.radialGradient(
                    colors = if (isActive) {
                        listOf(palette.highlight, palette.primary, palette.deep)
                    } else {
                        listOf(
                            palette.primary.copy(alpha = 0.40f),
                            palette.deep.copy(alpha = 0.45f),
                            Color(0xFF2B1C13).copy(alpha = 0.72f)
                        )
                    },
                    center = pos - Offset(nodeR * 0.3f, nodeR * 0.3f),
                    radius = nodeR * 1.35f
                ),
                radius = nodeR,
                center = pos
            )

            // Specular highlight
            drawCircle(
                color = Color.White.copy(alpha = if (isActive) 0.82f else 0.25f),
                radius = nodeR * 0.24f,
                center = pos - Offset(nodeR * 0.28f, nodeR * 0.30f)
            )
        }
    }
}

private fun cornerTipOffset(corner: StarCorner, center: Offset, radius: Float): Offset {
    val angle = 90.0 + corner.id * 60.0
    return polarOffset(center, radius, angle)
}

private fun polarOffset(center: Offset, radius: Float, angleDeg: Double): Offset {
    val rad = angleDeg * (PI / 180.0)
    return Offset(
        x = center.x + (radius * cos(rad)).toFloat(),
        y = center.y + (radius * sin(rad)).toFloat()
    )
}

private fun buildMiniStarPath(center: Offset, outerR: Float, innerR: Float): Path {
    val path = Path()
    for (i in 0 until 12) {
        val angle = (90.0 + i * 30.0) * (PI / 180.0)
        val r = if (i % 2 == 0) outerR else innerR
        val x = center.x + (r * cos(angle)).toFloat()
        val y = center.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    path.close()
    return path
}

@Composable
private fun AxisLineChip(
    axis: ColorAxis,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    val c1 = axis.primaryCorner.marblePalette().primary
    val c2 = axis.oppositeCorner.marblePalette().primary

    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(
                if (selected) Brush.horizontalGradient(
                    listOf(c1.copy(alpha = 0.24f), BrassGold.copy(alpha = 0.20f), c2.copy(alpha = 0.24f))
                ) else Brush.horizontalGradient(
                    listOf(Color(0xFF1A110C), Color(0xFF1A110C))
                )
            )
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.18f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            MarbleDot(corner = axis.primaryCorner, size = 14.dp)
            Box(
                modifier = Modifier
                    .width(12.dp)
                    .height(2.dp)
                    .background(
                        Brush.horizontalGradient(listOf(c1, c2)),
                        shape = CircleShape
                    )
            )
            MarbleDot(corner = axis.oppositeCorner, size = 14.dp)
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = axis.labelEs,
            style = MaterialTheme.typography.labelSmall.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun TrianglePresetChip(
    corners: List<StarCorner>,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .heightIn(min = 56.dp)
            .clip(shape)
            .background(if (selected) BrassGold.copy(alpha = 0.18f) else Color(0xFF1A110C))
            .border(
                width = if (selected) 1.5.dp else 1.dp,
                color = if (selected) BrassGoldBright else BrassGold.copy(alpha = 0.18f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            corners.forEach { MarbleDot(corner = it, size = 14.dp) }
        }
        Spacer(modifier = Modifier.height(5.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
private fun PlayerColorChoicePill(
    corner: StarCorner,
    selected: Boolean,
    occupantLabel: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = corner.marblePalette().primary
    val shape = RoundedCornerShape(14.dp)

    Row(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                if (selected) accent.copy(alpha = 0.28f) else Color(0xFF1A110C)
            )
            .border(
                width = if (selected) 1.6.dp else 1.dp,
                color = if (selected) BrassGoldBright else accent.copy(alpha = 0.42f),
                shape = shape
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        MarbleDot(corner = corner, size = 20.dp)
        Column {
            Text(
                text = corner.labelEs,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            if (!occupantLabel.isNullOrBlank()) {
                Text(
                    text = occupantLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = if (selected) BrassGoldBright else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        if (selected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = "Color seleccionado",
                tint = BrassGoldBright,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
