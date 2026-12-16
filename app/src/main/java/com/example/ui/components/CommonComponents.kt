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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import com.example.R
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.BannerMessage

/**
 * Pure solid flat themed app canvas background (zero gradients, zero watermarks).
 */
@Composable
fun Modifier.tabletopBackdrop(): Modifier {
    val ui = DamasTheme.palette
    return this.background(ui.bgApp)
}

/**
 * Flat Design themed card panel — solid surface color with crisp 1dp solid border,
 * zero gradients and zero neon glow.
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
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (highlighted) ui.bgHighlightBottom else ui.bgCardBottom)
            .border(
                width = 1.dp,
                color = ui.borderSubtle,
                shape = shape
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Clean flat 1dp solid separator line (replaces ornate diamond divider).
 */
@Composable
fun BrassRuleDivider(modifier: Modifier = Modifier) {
    val ui = DamasTheme.palette
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(ui.borderSubtle)
    )
}

/**
 * Clean solid flat marble dot for player color identification.
 */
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
        drawCircle(
            color = palette.primary,
            radius = r * 0.94f,
            center = c
        )
        drawCircle(
            color = Color.White.copy(alpha = 0.28f),
            radius = r * 0.26f,
            center = c - Offset(r * 0.28f, r * 0.28f)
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
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(
            onClick = onBack,
            modifier = Modifier.testTag("top_back_button")
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(ui.bgCardBottom)
                    .border(1.dp, ui.borderSubtle, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = stringResource(R.string.cd_back),
                    tint = ui.textPrimary,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
        Spacer(modifier = Modifier.width(8.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em
                ),
                color = ui.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = ui.textSecondary,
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
        color = ui.bgCardBottom,
        border = BorderStroke(1.dp, ui.borderSubtle)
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
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (selected) ui.accent else Color.Transparent)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp)
            .testTag(tag),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
            ),
            color = if (selected) ui.onAccent else ui.textSecondary,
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
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                color = ui.textPrimary
            )
            Surface(
                shape = CircleShape,
                color = ui.bgCardDeep,
                border = BorderStroke(1.dp, ui.borderSubtle)
            ) {
                Text(
                    text = "${players.size} / $maxSeats",
                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = ui.textPrimary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        if (players.isEmpty()) {
            Text(
                text = "Esperando jugadores en la mesa...",
                style = MaterialTheme.typography.bodySmall,
                color = ui.textSecondary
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
                            .background(ui.bgCardDeep)
                            .border(
                                width = 1.dp,
                                color = if (isMe) ui.accent else ui.borderSubtle,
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
                            MarbleDot(corner = player.corner, size = 18.dp)
                        } else {
                            Box {
                                MarbleDot(corner = player.corner, size = 20.dp)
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
                                color = ui.textPrimary,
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
                                    color = ui.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (player.isOnline != null) {
                                    Text(
                                        text = "·",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = ui.textSecondary
                                    )
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(if (player.isOnline) ui.statusSuccess else ui.textSecondary)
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
                                color = ui.accent
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = null,
                                        tint = ui.onAccent,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = "Anfitrión",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = ui.onAccent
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
                                    color = ui.bgCardBottom,
                                    border = BorderStroke(1.dp, ui.borderSubtle)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.SmartToy,
                                            contentDescription = "CPU",
                                            tint = ui.accentSecondary,
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = "CPU",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = ui.textPrimary
                                        )
                                    }
                                }
                                if (onRemoveBotSlot != null) {
                                    IconButton(
                                        onClick = { onRemoveBotSlot(player.slot) },
                                        modifier = Modifier.testTag("remove_bot_slot_${player.slot}")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Quitar ${player.name}",
                                            tint = ui.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        } else if (player.isReady != null) {
                            val readyColor = if (player.isReady) ui.statusSuccess else ui.accent
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = readyColor
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (player.isReady) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = if (player.isReady) "Listo" else "Esperando",
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White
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
            val accent = if (banner.isError) ui.statusError else ui.accent
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                shape = RoundedCornerShape(14.dp),
                color = bg,
                border = BorderStroke(1.dp, ui.borderSubtle),
                tonalElevation = 0.dp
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
                        color = ui.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar aviso",
                            tint = ui.textSecondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
