package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.PanelBottomDeep
import com.example.ui.theme.PanelTopHighlight
import com.example.ui.theme.TabletopCenterGlow
import com.example.viewmodel.BannerMessage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Artisanal candlelit walnut tabletop background with subtle grain & faint brass star compass watermark.
 */
fun Modifier.tabletopBackdrop(): Modifier = this.drawBehind {
    // Deep warm vignette base
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(TabletopCenterGlow, EspressoDark),
            center = Offset(size.width * 0.5f, size.height * 0.18f),
            radius = size.maxDimension * 0.85f
        )
    )

    // Subtle fine wood/linen texture lines
    val step = 28f
    var y = -size.width * 0.25f
    while (y < size.height + size.width * 0.25f) {
        drawLine(
            color = Color.White.copy(alpha = 0.018f),
            start = Offset(0f, y),
            end = Offset(size.width, y + size.width * 0.06f),
            strokeWidth = 1.2f
        )
        y += step
    }

    // Subtle decorative brass 6-point star watermark near top-right
    val starCenter = Offset(size.width * 0.88f, size.height * 0.14f)
    val outerR = size.minDimension * 0.30f
    val innerR = outerR * 0.57f
    val path = Path()
    for (i in 0 until 12) {
        val angle = (90.0 + i * 30.0) * (PI / 180.0)
        val r = if (i % 2 == 0) outerR else innerR
        val px = starCenter.x + (r * cos(angle)).toFloat()
        val py = starCenter.y + (r * sin(angle)).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
    }
    path.close()
    drawPath(
        path = path,
        color = BrassGold.copy(alpha = 0.045f),
        style = Stroke(width = 1.5f)
    )
}

/**
 * Handcrafted bevelled wooden panel with subtle brass hairline edge (replaces flat generic cards).
 */
@Composable
fun ArtisanalPanel(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        colors = if (highlighted) {
            listOf(BrassGoldBright.copy(alpha = 0.72f), BrassGold.copy(alpha = 0.24f))
        } else {
            listOf(BrassGold.copy(alpha = 0.26f), Color.Black.copy(alpha = 0.35f))
        }
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (highlighted) {
                        listOf(Color(0xFF3A281E), Color(0xFF201510))
                    } else {
                        listOf(PanelTopHighlight.copy(alpha = 0.82f), PanelBottomDeep.copy(alpha = 0.94f))
                    }
                )
            )
            .border(
                width = if (highlighted) 1.3.dp else 1.dp,
                brush = borderBrush,
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Ornamental hairline brass divider with tiny diamond centerpiece.
 */
@Composable
fun BrassRuleDivider(modifier: Modifier = Modifier) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(10.dp)
    ) {
        val cy = size.height / 2f
        val cx = size.width / 2f
        val d = 4.dp.toPx()
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(Color.Transparent, BrassGold.copy(alpha = 0.45f)),
                startX = 0f,
                endX = cx - d * 2f
            ),
            start = Offset(0f, cy),
            end = Offset(cx - d * 2f, cy),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(BrassGold.copy(alpha = 0.45f), Color.Transparent),
                startX = cx + d * 2f,
                endX = size.width
            ),
            start = Offset(cx + d * 2f, cy),
            end = Offset(size.width, cy),
            strokeWidth = 1.dp.toPx()
        )
        val diamond = Path().apply {
            moveTo(cx, cy - d)
            lineTo(cx + d, cy)
            lineTo(cx, cy + d)
            lineTo(cx - d, cy)
            close()
        }
        drawPath(diamond, color = BrassGold.copy(alpha = 0.65f))
    }
}

@Composable
fun MarbleDot(
    corner: StarCorner,
    size: Dp = 22.dp,
    modifier: Modifier = Modifier
) {
    val palette = corner.marblePalette()
    Canvas(modifier = modifier.size(size)) {
        val r = this.size.minDimension / 2f
        val c = Offset(this.size.width / 2f, this.size.height / 2f)
        // Soft grounded shadow
        drawCircle(
            color = Color.Black.copy(alpha = 0.42f),
            radius = r * 0.96f,
            center = c + Offset(r * 0.08f, r * 0.12f)
        )
        // Glass sphere body
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.highlight, palette.primary, palette.deep),
                center = c - Offset(r * 0.28f, r * 0.30f),
                radius = r * 1.35f
            ),
            radius = r * 0.94f,
            center = c
        )
        // Lower internal glass caustic glow
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(palette.highlight.copy(alpha = 0.4f), Color.Transparent),
                center = c + Offset(r * 0.22f, r * 0.30f),
                radius = r * 0.6f
            ),
            radius = r * 0.85f,
            center = c
        )
        // Specular glint
        drawCircle(
            color = Color.White.copy(alpha = 0.82f),
            radius = r * 0.23f,
            center = c - Offset(r * 0.28f, r * 0.30f)
        )
    }
}

@Composable
fun ScreenTopHeader(
    title: String,
    subtitle: String? = null,
    onBack: () -> Unit,
    trailing: (@Composable () -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFF281B14).copy(alpha = 0.85f),
            border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.28f)),
            modifier = Modifier.size(44.dp)
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("top_back_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        trailing?.invoke()
    }
}

@Composable
fun SegmentedModeToggle(
    leftLabel: String,
    rightLabel: String,
    isLeftSelected: Boolean,
    onSelectLeft: () -> Unit,
    onSelectRight: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF19100C),
        border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            SegmentTabButton(
                label = leftLabel,
                selected = isLeftSelected,
                onClick = onSelectLeft,
                tag = "segment_left_tab",
                modifier = Modifier.weight(1f)
            )
            SegmentTabButton(
                label = rightLabel,
                selected = !isLeftSelected,
                onClick = onSelectRight,
                tag = "segment_right_tab",
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun SegmentTabButton(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    tag: String,
    modifier: Modifier = Modifier
) {
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(BrassGoldBright, BrassGold))
    } else {
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
    }
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(bgBrush)
            .clickable(onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) EspressoDark else MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LobbyPlayersCard(
    players: List<PlayerInfo>,
    localSlot: Int,
    maxSeats: Int = 6,
    modifier: Modifier = Modifier
) {
    ArtisanalPanel(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Mesa de juego",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Surface(
                shape = CircleShape,
                color = BrassGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${players.size} / $maxSeats",
                    style = MaterialTheme.typography.labelMedium,
                    color = BrassGoldBright,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (players.isEmpty()) {
            Text(
                text = "Esperando jugadores en la mesa...",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                players.forEach { player ->
                    val isMe = player.slot == localSlot
                    val accent = player.corner.marblePalette().primary
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(
                                if (isMe) accent.copy(alpha = 0.14f)
                                else Color(0xFF1A110D)
                            )
                            .border(
                                width = 1.dp,
                                color = if (isMe) accent.copy(alpha = 0.62f) else BrassGold.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (player.avatarId.isNotBlank() && !player.isBot) {
                            PlayerAvatarBadge(
                                avatar = PlayerAvatar.fromId(player.avatarId),
                                size = 30.dp,
                                ringColor = accent
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        MarbleDot(corner = player.corner, size = 20.dp)
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${player.name} (Tú)" else player.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Canicas ${player.corner.labelEs}",
                                style = MaterialTheme.typography.bodySmall,
                                color = accent.copy(alpha = 0.9f)
                            )
                        }
                        if (player.isHost) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = BrassGold.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = BrassGoldBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Anfitrión",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = BrassGoldBright
                                    )
                                }
                            }
                        } else if (player.isBot) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = "CPU",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingStatusBanner(
    banner: BannerMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val bg = if (banner.isError) Color(0xFF471F1D) else Color(0xFF2E2018)
            val accent = if (banner.isError) MaterialTheme.colorScheme.error else BrassGoldBright
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.dp, accent.copy(alpha = 0.60f)),
                tonalElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 12.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = if (banner.isError) Icons.Rounded.WarningAmber else Icons.Rounded.Info,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = banner.text,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(40.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar aviso",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
