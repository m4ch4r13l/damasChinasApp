package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Tune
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.StarCorner
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.BrassRuleDivider
import com.example.ui.components.MarbleDot
import com.example.ui.components.PieceStylePreview
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.components.marblePalette
import com.example.ui.theme.BrassGold
import com.example.ui.theme.BrassGoldBright
import com.example.ui.theme.EspressoDark
import com.example.ui.theme.PanelBottomDeep
import com.example.ui.theme.PanelTopHighlight

@Composable
fun HomeScreen(
    playerName: String,
    playerAvatar: PlayerAvatar,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    cpuDifficulty: CpuDifficulty,
    onPlayerNameChange: (String) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenOnlineMultiplayer: () -> Unit,
    onOpenWifiMultiplayer: () -> Unit,
    onOpenBluetoothMultiplayer: () -> Unit,
    onOpenLocalGame: () -> Unit,
    onOpenRules: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(248.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_hero_board_1797109491462),
                    contentDescription = stringResource(R.string.cd_hero_board),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colorStops = arrayOf(
                                    0.0f to Color.Black.copy(alpha = 0.25f),
                                    0.45f to Color(0xFF17100C).copy(alpha = 0.45f),
                                    0.82f to EspressoDark.copy(alpha = 0.90f),
                                    1.0f to EspressoDark
                                )
                            )
                        )
                )

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF160F0B).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f)),
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp)
                ) {
                    IconButton(
                        onClick = onOpenRules,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("home_rules_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                            contentDescription = stringResource(R.string.cd_rules),
                            tint = BrassGoldBright
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .fillMaxWidth()
                        .padding(horizontal = 22.dp, vertical = 14.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        StarCorner.entries.forEach { corner ->
                            MarbleDot(corner = corner, size = 11.dp)
                        }
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = "EDICIÓN DE MESA",
                            style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.8.sp),
                            color = BrassGoldBright
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.displaySmall.copy(fontSize = 36.sp),
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                EngravedNameplate(
                    playerName = playerName,
                    playerAvatar = playerAvatar,
                    boardTheme = boardTheme,
                    pieceStyle = pieceStyle,
                    cpuDifficulty = cpuDifficulty,
                    onPlayerNameChange = onPlayerNameChange,
                    onOpenProfile = onOpenProfile
                )

                BrassRuleDivider()

                FeaturedOnlineTile(
                    onClick = onOpenOnlineMultiplayer
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    CompactTableTile(
                        title = "Servidor Wi-Fi",
                        subtitle = "Red local o Hotspot\n2–6 jugadores",
                        icon = Icons.Rounded.Hub,
                        accentColor = StarCorner.TOP.marblePalette().primary,
                        tag = "mode_wifi_card",
                        onClick = onOpenWifiMultiplayer,
                        modifier = Modifier.weight(1f)
                    )
                    CompactTableTile(
                        title = "Bluetooth",
                        subtitle = "Directo sin Wi-Fi\n2–6 jugadores",
                        icon = Icons.Rounded.Bluetooth,
                        accentColor = StarCorner.BOTTOM_RIGHT.marblePalette().primary,
                        tag = "mode_bluetooth_card",
                        onClick = onOpenBluetoothMultiplayer,
                        modifier = Modifier.weight(1f)
                    )
                }

                LocalPracticeStrip(
                    onClick = onOpenLocalGame
                )

                Spacer(modifier = Modifier.height(18.dp))
            }
        }
    }
}

@Composable
private fun EngravedNameplate(
    playerName: String,
    playerAvatar: PlayerAvatar,
    boardTheme: BoardVisualTheme,
    pieceStyle: PieceStyle,
    cpuDifficulty: CpuDifficulty,
    onPlayerNameChange: (String) -> Unit,
    onOpenProfile: () -> Unit
) {
    val shape = RoundedCornerShape(18.dp)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(Color(0xFF1C130E))
            .border(1.dp, BrassGold.copy(alpha = 0.30f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onOpenProfile)
                    .testTag("home_avatar_button"),
                contentAlignment = Alignment.Center
            ) {
                PlayerAvatarBadge(
                    avatar = playerAvatar,
                    size = 44.dp,
                    ringColor = BrassGoldBright
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "JUGADOR · ${playerAvatar.labelEs.uppercase()}",
                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 1.2.sp),
                    color = BrassGold
                )
                Box(modifier = Modifier.fillMaxWidth()) {
                    if (playerName.isEmpty()) {
                        Text(
                            text = "Tu apodo en la mesa",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                        )
                    }
                    BasicTextField(
                        value = playerName,
                        onValueChange = onPlayerNameChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.titleMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        cursorBrush = SolidColor(BrassGoldBright),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("player_name_input")
                    )
                }
            }
            Icon(
                imageVector = Icons.Rounded.Edit,
                contentDescription = null,
                tint = BrassGold.copy(alpha = 0.65f),
                modifier = Modifier.size(16.dp)
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF261A13))
                .border(1.dp, BrassGold.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenProfile)
                .testTag("home_customize_button")
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PieceStylePreview(
                style = pieceStyle,
                corner = StarCorner.BOTTOM,
                size = 22.dp
            )
            Text(
                text = "${boardTheme.labelEs} · ${pieceStyle.labelEs} · CPU ${cpuDifficulty.labelEs}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = CircleShape,
                color = BrassGold.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.40f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Tune,
                        contentDescription = null,
                        tint = BrassGoldBright,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = "Personalizar",
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Bold),
                        color = BrassGoldBright
                    )
                }
            }
        }
    }
}

@Composable
private fun FeaturedOnlineTile(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF3E291D), Color(0xFF231610), Color(0xFF19100C))
                )
            )
            .border(
                width = 1.4.dp,
                brush = Brush.linearGradient(
                    listOf(BrassGoldBright.copy(alpha = 0.80f), BrassGold.copy(alpha = 0.22f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag("mode_online_card")
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(BrassGold.copy(alpha = 0.16f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.15f),
                    radius = size.width * 0.52f
                ),
                radius = size.width * 0.52f,
                center = Offset(size.width * 0.90f, size.height * 0.15f)
            )
            drawCircle(
                color = BrassGold.copy(alpha = 0.12f),
                radius = size.height * 0.72f,
                center = Offset(size.width * 0.94f, size.height * 0.18f),
                style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(BrassGoldBright, BrassGold))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Public,
                            contentDescription = null,
                            tint = EspressoDark,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Text(
                        text = "ONLINE · OTRA RED",
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.4.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = BrassGoldBright
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = BrassGold.copy(alpha = 0.18f),
                    border = BorderStroke(1.dp, BrassGold.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Entrar",
                            style = MaterialTheme.typography.labelMedium,
                            color = BrassGoldBright
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = BrassGoldBright,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }
            }

            Text(
                text = "Sala por Código en Vivo",
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Invita amigos desde cualquier Wi-Fi o datos móviles, elige líneas de colores y juega en tiempo real.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun CompactTableTile(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val shape = RoundedCornerShape(20.dp)
    Box(
        modifier = modifier
            .heightIn(min = 148.dp)
            .clip(shape)
            .background(
                Brush.verticalGradient(
                    listOf(PanelTopHighlight.copy(alpha = 0.90f), PanelBottomDeep)
                )
            )
            .border(
                width = 1.dp,
                brush = Brush.verticalGradient(
                    listOf(accentColor.copy(alpha = 0.55f), BrassGold.copy(alpha = 0.14f))
                ),
                shape = shape
            )
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(16.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(accentColor.copy(alpha = 0.18f))
                    .border(1.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(22.dp)
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2
                )
            }
        }
    }
}

@Composable
private fun LocalPracticeStrip(
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(20.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 76.dp)
            .clip(shape)
            .background(
                Brush.horizontalGradient(
                    listOf(Color(0xFF281B14), Color(0xFF1D130E))
                )
            )
            .border(1.dp, BrassGold.copy(alpha = 0.30f), shape)
            .clickable(onClick = onClick)
            .testTag("mode_local_card")
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(BrassGold.copy(alpha = 0.14f))
                .border(1.dp, BrassGold.copy(alpha = 0.35f), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Rounded.Groups,
                contentDescription = null,
                tint = BrassGoldBright,
                modifier = Modifier.size(24.dp)
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Mesa Local o vs CPU",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Elige líneas, colores y juega en 1 celular",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = BrassGold
        )
    }
}
