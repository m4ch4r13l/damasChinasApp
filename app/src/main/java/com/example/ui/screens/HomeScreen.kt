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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AppUiTheme
import com.example.game.PlayerAvatar
import com.example.ui.components.BoardVisualTheme
import com.example.ui.components.FloatingNavDock
import com.example.ui.components.HomeDockTab
import com.example.ui.components.PlayerAvatarBadge
import com.example.ui.theme.DamasTheme

@Composable
fun HomeScreen(
    playerName: String,
    playerAvatar: PlayerAvatar,
    uiTheme: AppUiTheme,
    boardTheme: BoardVisualTheme,
    trophiesCount: Int,
    onOpenProfile: () -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenRulesOrNotifications: () -> Unit,
    onOpenOnlineMultiplayer: () -> Unit,
    onOpenLocalGame: () -> Unit,
    onOpenWifiMultiplayer: () -> Unit,
    onOpenBluetoothMultiplayer: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val scrollState = rememberScrollState()
    val displayPlayerName = playerName.trim().ifBlank { "Jugador" }
    val activeThemeSubtitle = "${uiTheme.labelEs} · ${boardTheme.labelEs}"

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ui.bgApp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(scrollState)
                .statusBarsPadding()
                .padding(bottom = 104.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Compact Header Bar
            HomeCompactHeader(
                playerName = displayPlayerName,
                playerAvatar = playerAvatar,
                activeThemeSubtitle = activeThemeSubtitle,
                trophiesCount = trophiesCount,
                onOpenProfile = onOpenProfile,
                onBellClick = onOpenRulesOrNotifications,
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            )

            // 2. Clean Straight-Cut Hero Banner (Zero Gradients) + Centered Solid Title
            Image(
                painter = painterResource(R.drawable.img_hero_board_1797109491462),
                contentDescription = stringResource(R.string.cd_hero_board),
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(172.dp)
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(ui.borderSubtle)
            )

            Text(
                text = stringResource(R.string.app_name),
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 31.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.02).em
                ),
                color = ui.textPrimary,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
                    .testTag("home_hero_title")
            )

            // 3. Three Clean Unified Mode Blocks
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Block 1: Sala Online (Full Width Flat Card)
                FlatOnlineModeCard(
                    onClick = onOpenOnlineMultiplayer
                )

                // Block 2: Mesa Local / vs CPU (Full Width Flat Card with Flat 2D Illustration)
                FlatLocalCpuModeCard(
                    onClick = onOpenLocalGame
                )

                // Block 3: Symmetric 2-Column Row (Servidor Wi-Fi + Bluetooth)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    FlatSquareModeCard(
                        title = "Servidor Wi-Fi",
                        subtitle = "Red local · 2–6 jug.",
                        icon = Icons.Rounded.Wifi,
                        iconTint = ui.accentSecondary,
                        onClick = onOpenWifiMultiplayer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_wifi_card")
                    )
                    FlatSquareModeCard(
                        title = "Bluetooth",
                        subtitle = "Sin internet · 2–6 jug.",
                        icon = Icons.Rounded.Bluetooth,
                        iconTint = ui.accent,
                        onClick = onOpenBluetoothMultiplayer,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("mode_bluetooth_card")
                    )
                }
            }
        }

        // 4. Floating 3-Option Capsule Navigation Dock (Jugar | Apariencia | Perfil)
        FloatingNavDock(
            selectedTab = HomeDockTab.PLAY,
            onSelectTab = { tab ->
                when (tab) {
                    HomeDockTab.PLAY -> Unit
                    HomeDockTab.APPEARANCE -> onOpenAppearance()
                    HomeDockTab.PROFILE -> onOpenProfile()
                }
            },
            modifier = Modifier.align(Alignment.BottomCenter)
        )
    }
}

@Composable
private fun HomeCompactHeader(
    playerName: String,
    playerAvatar: PlayerAvatar,
    activeThemeSubtitle: String,
    trophiesCount: Int,
    onOpenProfile: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        // Left: Avatar with solid accent ring + Name + Active Theme · Board
        Row(
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(24.dp))
                .clickable(
                    role = Role.Button,
                    onClickLabel = stringResource(R.string.cd_open_profile),
                    onClick = onOpenProfile
                )
                .padding(end = 8.dp)
                .testTag("home_profile_button"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(11.dp)
        ) {
            PlayerAvatarBadge(
                avatar = playerAvatar,
                size = 42.dp,
                ringColor = ui.accent
            )
            Column(verticalArrangement = Arrangement.Center) {
                Text(
                    text = playerName,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.01).em
                    ),
                    color = ui.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = activeThemeSubtitle,
                    style = MaterialTheme.typography.labelSmall.copy(fontSize = 11.5.sp),
                    color = ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Right: Solid Accent Bell button + Solid Trophy Counter Pill
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            IconButton(
                onClick = onBellClick,
                modifier = Modifier.testTag("home_notifications_button")
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ui.accent),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Notifications,
                        contentDescription = "Avisos y reglas",
                        tint = ui.onAccent,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }

            Surface(
                onClick = onOpenProfile,
                shape = RoundedCornerShape(999.dp),
                color = ui.bgCardElevated,
                border = BorderStroke(1.dp, ui.borderSubtle),
                modifier = Modifier
                    .heightIn(min = 40.dp)
                    .testTag("home_trophy_pill")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = "Trofeos",
                        tint = ui.accent,
                        modifier = Modifier.size(17.dp)
                    )
                    Text(
                        text = "$trophiesCount",
                        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                        color = ui.textPrimary
                    )
                }
            }
        }
    }
}

@Composable
private fun FlatOnlineModeCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = ui.bgCardBottom,
        border = BorderStroke(1.dp, ui.borderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mode_online_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Flat bicolor globe/network icon inside solid dark circle
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(ui.bgCardDeep),
                contentAlignment = Alignment.Center
            ) {
                FlatBicolorGlobeIcon(
                    primaryColor = ui.accent,
                    secondaryColor = ui.accentSecondary,
                    modifier = Modifier.size(26.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Sala Online",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em
                    ),
                    color = ui.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Juega por código en vivo · 2–6 jug.",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Button(
                onClick = onClick,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = ui.accent,
                    contentColor = ui.onAccent
                ),
                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                contentPadding = PaddingValues(horizontal = 15.dp, vertical = 10.dp),
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .testTag("mode_online_enter_button")
            ) {
                Text(
                    text = "Entrar →",
                    style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun FlatLocalCpuModeCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = ui.bgCardBottom,
        border = BorderStroke(1.dp, ui.borderSubtle),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mode_local_card")
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Flat 2D Vector Illustration (Player & Bot playing across tabletop board)
            Box(
                modifier = Modifier
                    .size(width = 62.dp, height = 52.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ui.bgCardDeep),
                contentAlignment = Alignment.Center
            ) {
                FlatPlayerVsBotIllustration(
                    primaryColor = ui.accent,
                    secondaryColor = ui.accentSecondary,
                    surfaceColor = ui.bgCardBottom,
                    modifier = Modifier.size(width = 54.dp, height = 42.dp)
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = "Mesa Local / vs CPU",
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em
                    ),
                    color = ui.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Juega con amigos o contra bots en el celular",
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ui.textSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = ui.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun FlatSquareModeCard(
    title: String,
    subtitle: String,
    icon: ImageVector,
    iconTint: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(22.dp),
        color = ui.bgCardBottom,
        border = BorderStroke(1.dp, ui.borderSubtle),
        modifier = modifier.height(144.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(ui.bgCardDeep),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = iconTint,
                    modifier = Modifier.size(22.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.02).em
                    ),
                    color = ui.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontSize = 12.sp),
                    color = ui.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

/**
 * Pure Flat 2D bicolor globe / network vector icon (primary + secondary accent, zero gradients).
 */
@Composable
private fun FlatBicolorGlobeIcon(
    primaryColor: Color,
    secondaryColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val r = size.minDimension * 0.42f
        val c = Offset(w / 2f, h / 2f)
        val strokePx = size.minDimension * 0.085f

        // Outer globe circle in primary solid accent
        drawCircle(
            color = primaryColor,
            radius = r,
            center = c,
            style = Stroke(width = strokePx)
        )
        // Meridian oval in secondary solid accent
        drawOval(
            color = secondaryColor,
            topLeft = Offset(c.x - r * 0.46f, c.y - r),
            size = Size(r * 0.92f, r * 2f),
            style = Stroke(width = strokePx * 0.9f)
        )
        // Equator in primary solid accent
        drawLine(
            color = primaryColor,
            start = Offset(c.x - r, c.y),
            end = Offset(c.x + r, c.y),
            strokeWidth = strokePx * 0.9f,
            cap = StrokeCap.Round
        )
        // Network live nodes in secondary solid accent
        drawCircle(color = secondaryColor, radius = strokePx * 0.95f, center = Offset(c.x + r * 0.65f, c.y - r * 0.55f))
        drawCircle(color = primaryColor, radius = strokePx * 0.85f, center = Offset(c.x - r * 0.65f, c.y + r * 0.55f))
    }
}

/**
 * Flat 2D geometric illustration of a player and a robot facing a tabletop board.
 */
@Composable
private fun FlatPlayerVsBotIllustration(
    primaryColor: Color,
    secondaryColor: Color,
    surfaceColor: Color,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Left: Flat human player silhouette in primary accent
        val humanX = w * 0.22f
        drawCircle(
            color = primaryColor,
            radius = h * 0.14f,
            center = Offset(humanX, h * 0.28f)
        )
        val humanBody = Path().apply {
            moveTo(humanX - w * 0.15f, h * 0.72f)
            quadraticTo(humanX - w * 0.15f, h * 0.46f, humanX, h * 0.46f)
            quadraticTo(humanX + w * 0.15f, h * 0.46f, humanX + w * 0.15f, h * 0.72f)
            close()
        }
        drawPath(humanBody, color = primaryColor)

        // Right: Flat robot head & torso in secondary accent
        val botX = w * 0.78f
        // Antenna
        drawLine(
            color = secondaryColor,
            start = Offset(botX, h * 0.08f),
            end = Offset(botX, h * 0.19f),
            strokeWidth = 2.dp.toPx(),
            cap = StrokeCap.Round
        )
        drawCircle(color = secondaryColor, radius = h * 0.045f, center = Offset(botX, h * 0.08f))
        // Robot head rounded rect
        drawRoundRect(
            color = secondaryColor,
            topLeft = Offset(botX - w * 0.13f, h * 0.18f),
            size = Size(w * 0.26f, h * 0.24f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        // Robot eyes
        drawCircle(color = surfaceColor, radius = h * 0.032f, center = Offset(botX - w * 0.05f, h * 0.30f))
        drawCircle(color = surfaceColor, radius = h * 0.032f, center = Offset(botX + w * 0.05f, h * 0.30f))
        // Robot shoulders
        drawRoundRect(
            color = secondaryColor,
            topLeft = Offset(botX - w * 0.14f, h * 0.46f),
            size = Size(w * 0.28f, h * 0.26f),
            cornerRadius = CornerRadius(5.dp.toPx(), 5.dp.toPx())
        )

        // Center bottom: Flat isometric tabletop board with two flat game tokens
        val tableTop = h * 0.70f
        drawRoundRect(
            color = surfaceColor,
            topLeft = Offset(w * 0.10f, tableTop),
            size = Size(w * 0.80f, h * 0.18f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
        )
        drawRoundRect(
            color = primaryColor,
            topLeft = Offset(w * 0.10f, tableTop),
            size = Size(w * 0.80f, h * 0.18f),
            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
            style = Stroke(width = 1.4.dp.toPx())
        )
        // Two flat tokens on the board
        drawCircle(color = primaryColor, radius = h * 0.065f, center = Offset(w * 0.41f, tableTop - h * 0.05f))
        drawCircle(color = secondaryColor, radius = h * 0.065f, center = Offset(w * 0.59f, tableTop - h * 0.05f))
    }
}
