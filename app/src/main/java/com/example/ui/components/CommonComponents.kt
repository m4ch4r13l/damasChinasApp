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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Schedule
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
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.BannerMessage
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dynamic themed tabletop background with subtle surface grain & faint star compass watermark.
 */
@Composable
fun Modifier.tabletopBackdrop(): Modifier {
    val ui = DamasTheme.palette
    return this.drawBehind {
        drawRect(
            brush = Brush.radialGradient(
                colors = listOf(ui.bgGlow, ui.bgApp),
                center = Offset(size.width * 0.5f, size.height * 0.18f),
                radius = size.maxDimension * 0.85f
            )
        )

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
            color = ui.accent.copy(alpha = 0.05f),
            style = Stroke(width = 1.5f)
        )
    }
}

/**
 * Handcrafted bevelled panel adapting dynamically to the active UI palette.
 */
@Composable
fun ArtisanalPanel(
    modifier: Modifier = Modifier,
    highlighted: Boolean = false,
    cornerRadius: Dp = 20.dp,
    contentPadding: Dp = 16.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(cornerRadius)
    val borderBrush = Brush.verticalGradient(
        colors = if (highlighted) {
            listOf(ui.accentBright.copy(alpha = 0.72f), ui.accent.copy(alpha = 0.24f))
        } else {
            listOf(ui.accent.copy(alpha = 0.28f), Color.Black.copy(alpha = 0.35f))
        }
    )
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    colors = if (highlighted) {
                        listOf(ui.bgHighlightTop, ui.bgHighlightBottom)
                    } else {
                        listOf(ui.bgCardTop.copy(alpha = 0.84f), ui.bgCardBottom.copy(alpha = 0.95f))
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
 * Ornamental hairline accent divider with tiny diamond centerpiece.
 */
@Composable
fun BrassRuleDivider(modifier: Modifier = Modifier) {
    val accent = DamasTheme.palette.accent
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
                colors = listOf(Color.Transparent, accent.copy(alpha = 0.48f)),
                startX = 0f,
                endX = cx - d * 2f
            ),
            start = Offset(0f, cy),
            end = Offset(cx - d * 2f, cy),
            strokeWidth = 1.dp.toPx()
        )
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(accent.copy(alpha = 0.48f), Color.Transparent),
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
        drawPath(diamond, color = accent.copy(alpha = 0.68f))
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
    val ui = DamasTheme.palette
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            shape = CircleShape,
            color = ui.bgCardElevated.copy(alpha = 0.88f),
            border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.30f)),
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
    val ui = DamasTheme.palette
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ui.bgCardDeep,
        border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.26f))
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
    val ui = DamasTheme.palette
    val bgBrush = if (selected) {
        Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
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
            color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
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
    onRemoveBotSlot: ((Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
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
                color = ui.accent.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.35f))
            ) {
                Text(
                    text = "${players.size} / $maxSeats",
                    style = MaterialTheme.typography.labelMedium,
                    color = ui.accentBright,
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
                                else ui.bgCardDeep
                            )
                            .border(
                                width = 1.dp,
                                color = if (isMe) accent.copy(alpha = 0.62f) else ui.accent.copy(alpha = 0.16f),
                                shape = RoundedCornerShape(14.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val presenceColor = when (player.isOnline) {
                            true -> ui.statusSuccess
                            false -> ui.textSecondary.copy(alpha = 0.6f)
                            null -> null
                        }
                        if (player.avatarId.isNotBlank() && !player.isBot) {
                            Box {
                                PlayerAvatarBadge(
                                    avatar = PlayerAvatar.fromId(player.avatarId),
                                    size = 30.dp,
                                    ringColor = accent
                                )
                                if (presenceColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(presenceColor)
                                            .border(1.5.dp, ui.bgCardDeep, CircleShape)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            MarbleDot(corner = player.corner, size = 20.dp)
                        } else {
                            Box {
                                MarbleDot(corner = player.corner, size = 22.dp)
                                if (presenceColor != null) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .size(9.dp)
                                            .clip(CircleShape)
                                            .background(presenceColor)
                                            .border(1.5.dp, ui.bgCardDeep, CircleShape)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = if (isMe) "${player.name} (Tú)" else player.name,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = "Canicas ${player.corner.labelEs}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = accent.copy(alpha = 0.9f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (player.isOnline != null) {
                                    Text(
                                        text = "·",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (player.isOnline) ui.statusSuccess else ui.textSecondary.copy(alpha = 0.6f))
                                    )
                                    Text(
                                        text = if (player.isOnline) "En línea" else "Sin conexión",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (player.isOnline) ui.statusSuccess else ui.textSecondary,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                        if (player.isHost) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = ui.accent.copy(alpha = 0.16f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = ui.accentBright,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "Anfitrión",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = ui.accentBright
                                    )
                                }
                            }
                        } else if (player.isBot) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = ui.accent.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.34f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SmartToy,
                                            contentDescription = "CPU",
                                            tint = ui.accentBright,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "CPU",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ui.accentBright
                                        )
                                    }
                                }
                                if (onRemoveBotSlot != null) {
                                    IconButton(
                                        onClick = { onRemoveBotSlot(player.slot) },
                                        modifier = Modifier
                                            .size(36.dp)
                                            .testTag("remove_bot_slot_${player.slot}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Quitar ${player.name}",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        } else if (player.isReady != null) {
                            val readyColor = if (player.isReady) ui.statusSuccess else ui.accent
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = readyColor.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, readyColor.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (player.isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = readyColor,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (player.isReady) "Listo" else "Esperando",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = readyColor
                                    )
                                }
                            }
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
    val ui = DamasTheme.palette
    AnimatedVisibility(
        visible = banner != null,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        if (banner != null) {
            val bg = if (banner.isError) ui.bgBannerError else ui.bgBannerInfo
            val accent = if (banner.isError) ui.statusError else ui.accentBright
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
