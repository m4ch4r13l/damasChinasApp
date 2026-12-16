package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.material.icons.rounded.AddCircleOutline
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.VpnKey
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.GameMode
import com.example.online.OnlineRoom
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.OnlineListUiState
import com.example.viewmodel.OnlineLobbyTab

@Composable
fun OnlineLobbyModeBar(
    selectedTab: OnlineLobbyTab,
    openPublicCount: Int,
    onSelectTab: (OnlineLobbyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val containerShape = RoundedCornerShape(16.dp)
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(containerShape)
            .background(ui.bgCardDeep)
            .border(1.dp, ui.accent.copy(alpha = 0.28f), containerShape)
            .padding(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        LobbyTabPill(
            label = if (openPublicCount > 0) "Públicas ($openPublicCount)" else "Públicas",
            icon = Icons.Rounded.Public,
            selected = selectedTab == OnlineLobbyTab.PUBLIC_ROOMS,
            onClick = { onSelectTab(OnlineLobbyTab.PUBLIC_ROOMS) },
            modifier = Modifier
                .weight(1.15f)
                .testTag("online_tab_public")
        )
        LobbyTabPill(
            label = "Crear",
            icon = Icons.Rounded.AddCircleOutline,
            selected = selectedTab == OnlineLobbyTab.CREATE,
            onClick = { onSelectTab(OnlineLobbyTab.CREATE) },
            modifier = Modifier
                .weight(0.92f)
                .testTag("online_tab_create")
        )
        LobbyTabPill(
            label = "Código",
            icon = Icons.Rounded.VpnKey,
            selected = selectedTab == OnlineLobbyTab.JOIN_CODE,
            onClick = { onSelectTab(OnlineLobbyTab.JOIN_CODE) },
            modifier = Modifier
                .weight(0.93f)
                .testTag("online_tab_code")
        )
    }
}

@Composable
private fun LobbyTabPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(
                brush = if (selected) {
                    Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                } else {
                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                }
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ui.onAccent else ui.accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                ),
                color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

/**
 * Among Us–style Public / Private room visibility selector.
 * Interactive for the room host (both while creating and inside the waiting room),
 * and displays a clear read-only status badge for guests.
 */
@Composable
fun RoomVisibilityToggleCard(
    isPublic: Boolean,
    canToggle: Boolean,
    enabled: Boolean = true,
    onSelectPublic: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(
        highlighted = isPublic,
        contentPadding = 14.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(
                        if (isPublic) ui.statusSuccess.copy(alpha = 0.20f) else ui.accent.copy(alpha = 0.16f)
                    )
                    .border(
                        width = 1.dp,
                        color = if (isPublic) ui.statusSuccess.copy(alpha = 0.65f) else ui.accent.copy(alpha = 0.45f),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = if (isPublic) Icons.Rounded.Public else Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (isPublic) ui.statusSuccess else ui.accentBright,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = if (isPublic) "Sala Pública" else "Sala Privada",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = if (isPublic) ui.statusSuccess else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = if (isPublic) {
                        "Aparece en la lista pública y también pueden unirse con el código."
                    } else {
                        "Solo pueden entrar amigos que tengan el código de 6 letras."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (canToggle) {
            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                VisibilityOptionPill(
                    label = "Privada",
                    icon = Icons.Rounded.Lock,
                    selected = !isPublic,
                    accent = ui.accent,
                    enabled = enabled,
                    onClick = { onSelectPublic(false) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_visibility_private")
                )
                VisibilityOptionPill(
                    label = "Pública",
                    icon = Icons.Rounded.Public,
                    selected = isPublic,
                    accent = ui.statusSuccess,
                    enabled = enabled,
                    onClick = { onSelectPublic(true) },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("room_visibility_public")
                )
            }
        }
    }
}

@Composable
private fun VisibilityOptionPill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    accent: Color,
    enabled: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    val shape = RoundedCornerShape(12.dp)
    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(shape)
            .background(if (selected) accent else ui.bgCardDeep)
            .border(
                width = 1.dp,
                color = if (selected) accent else ui.accent.copy(alpha = 0.28f),
                shape = shape
            )
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) ui.onAccent else accent,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
fun PublicRoomsBrowserSection(
    publicRoomsState: OnlineListUiState,
    currentUserId: String,
    presenceNowMs: Long,
    selectedFilterPlayers: Int?,
    selectedFilterGameMode: GameMode?,
    isBusy: Boolean,
    onSelectFilterPlayers: (Int?) -> Unit,
    onSelectFilterGameMode: (GameMode?) -> Unit,
    onJoinPublicRoom: (OnlineRoom) -> Unit,
    onCreatePublicRoomShortcut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(
        highlighted = true,
        contentPadding = 16.dp,
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                tint = ui.statusSuccess,
                modifier = Modifier.size(20.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Salas públicas abiertas",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Toca una mesa para unirte al instante o invita amigos con su código.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Game mode filter bar: Todas | Clásico | Arcano | Relámpago
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            val modeFilters: List<Triple<GameMode?, String, ImageVector?>> = listOf(
                Triple(null, "Todas", null),
                Triple(GameMode.CLASSIC, "Clásico", Icons.Rounded.GridView),
                Triple(GameMode.ARCANE, "Arcano", Icons.Rounded.AutoAwesome),
                Triple(GameMode.BLITZ, "Relámpago", Icons.Rounded.Bolt)
            )
            modeFilters.forEach { (mode, label, icon) ->
                val selected = selectedFilterGameMode == mode
                val isArcane = mode == GameMode.ARCANE
                val isBlitz = mode == GameMode.BLITZ
                val shape = RoundedCornerShape(11.dp)
                val bgBrush = when {
                    selected && isArcane -> Brush.horizontalGradient(
                        listOf(Color(0xFF8C52FF), Color(0xFF00B8D4))
                    )
                    selected && isBlitz -> Brush.horizontalGradient(
                        listOf(BlitzGlowAmber, BlitzGlowOrange)
                    )
                    selected -> Brush.horizontalGradient(listOf(ui.accentBright, ui.accent))
                    else -> Brush.horizontalGradient(listOf(ui.bgCardDeep, ui.bgCardDeep))
                }
                val borderColor = when {
                    selected && isArcane -> Color(0xFF80DEEA)
                    selected && isBlitz -> BlitzGlowAmber
                    selected -> ui.accentBright
                    isArcane -> Color(0xFF9E6BFF).copy(alpha = 0.45f)
                    isBlitz -> BlitzGlowAmber.copy(alpha = 0.50f)
                    else -> ui.accent.copy(alpha = 0.24f)
                }
                Box(
                    modifier = Modifier
                        .weight(if (isBlitz) 1.24f else if (isArcane) 1.02f else 0.90f)
                        .heightIn(min = 44.dp)
                        .clip(shape)
                        .background(bgBrush)
                        .border(1.dp, borderColor, shape)
                        .clickable { onSelectFilterGameMode(mode) }
                        .padding(horizontal = 4.dp)
                        .testTag("public_mode_filter_${mode?.wireValue ?: "all"}"),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        if (icon != null) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = when {
                                    selected && isArcane -> Color.White
                                    selected && isBlitz -> Color(0xFF1F1300)
                                    selected -> ui.onAccent
                                    isArcane -> Color(0xFFB388FF)
                                    isBlitz -> BlitzGlowAmber
                                    else -> ui.accent
                                },
                                modifier = Modifier.size(13.dp)
                            )
                        }
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                            ),
                            color = when {
                                selected && isArcane -> Color.White
                                selected && isBlitz -> Color(0xFF1F1300)
                                selected -> ui.onAccent
                                else -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            val filters: List<Pair<Int?, String>> = listOf(
                null to "Todas",
                2 to "2 J",
                3 to "3 J",
                4 to "4 J",
                6 to "6 J"
            )
            filters.forEach { (count, label) ->
                val selected = selectedFilterPlayers == count
                val shape = RoundedCornerShape(10.dp)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 40.dp)
                        .clip(shape)
                        .background(if (selected) ui.accent else ui.bgCardDeep)
                        .border(
                            width = 1.dp,
                            color = if (selected) ui.accentBright else ui.accent.copy(alpha = 0.24f),
                            shape = shape
                        )
                        .clickable { onSelectFilterPlayers(count) }
                        .testTag("public_filter_${count ?: "all"}"),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                        ),
                        color = if (selected) ui.onAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        when (publicRoomsState) {
            is OnlineListUiState.Loading -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(18.dp),
                        strokeWidth = 2.dp,
                        color = ui.accentBright
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Buscando salas públicas...",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            is OnlineListUiState.Error -> {
                Text(
                    text = publicRoomsState.message,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error
                )
            }

            is OnlineListUiState.Success -> {
                val filteredRooms = publicRoomsState.rooms.filter { room ->
                    val hasRoomOrIsMine = room.openSeatCount > 0 || currentUserId in room.memberUids
                    val matchesCount = selectedFilterPlayers == null || room.maxPlayers.toInt() == selectedFilterPlayers
                    val matchesMode = selectedFilterGameMode == null || room.parsedGameMode == selectedFilterGameMode
                    hasRoomOrIsMine && matchesCount && matchesMode
                }

                if (filteredRooms.isEmpty()) {
                    val emptyLabel = buildString {
                        append("No hay salas públicas")
                        if (selectedFilterGameMode != null) {
                            append(" de ${selectedFilterGameMode.titleEs}")
                        }
                        if (selectedFilterPlayers != null) {
                            append(" de $selectedFilterPlayers jugadores")
                        }
                        append(" esperando ahora.")
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(ui.bgCardDeep)
                            .border(1.dp, ui.accent.copy(alpha = 0.20f), RoundedCornerShape(14.dp))
                            .padding(16.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = emptyLabel,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Button(
                            onClick = onCreatePublicRoomShortcut,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ui.statusSuccess,
                                contentColor = ui.onAccent
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .testTag("create_public_room_shortcut_button")
                        ) {
                            Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Crear sala pública",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        filteredRooms.forEach { room ->
                            PublicRoomCardItem(
                                room = room,
                                isMember = currentUserId in room.memberUids,
                                hostOnline = room.isMemberOnline(
                                    uid = room.hostUid,
                                    nowMs = presenceNowMs,
                                    selfActiveUid = currentUserId
                                ),
                                enabled = !isBusy,
                                onJoin = { onJoinPublicRoom(room) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PublicRoomCardItem(
    room: OnlineRoom,
    isMember: Boolean,
    hostOnline: Boolean,
    enabled: Boolean,
    onJoin: () -> Unit
) {
    val ui = DamasTheme.palette
    val hostName = room.parsedPlayers
        .firstOrNull { it.uid == room.hostUid }
        ?.name
        ?.ifBlank { "Anfitrión" }
        ?: "Anfitrión"
    val shape = RoundedCornerShape(14.dp)
    val isArcane = room.parsedGameMode == GameMode.ARCANE
    val isBlitz = room.parsedGameMode == GameMode.BLITZ

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(ui.bgCardDeep)
            .border(
                width = if (isArcane || isBlitz) 1.3.dp else 1.dp,
                color = when {
                    isArcane -> Color(0xFF9E6BFF).copy(alpha = 0.68f)
                    isBlitz -> BlitzGlowAmber.copy(alpha = 0.74f)
                    isMember -> ui.accent.copy(alpha = 0.55f)
                    else -> ui.statusSuccess.copy(alpha = 0.35f)
                },
                shape = shape
            )
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Mesa de $hostName",
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(if (hostOnline) ui.statusSuccess else ui.textSecondary.copy(alpha = 0.6f))
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = ui.bgCardElevated,
                    border = BorderStroke(1.dp, ui.accent.copy(alpha = 0.32f))
                ) {
                    Text(
                        text = room.roomCode,
                        style = MaterialTheme.typography.labelSmall.copy(
                            letterSpacing = 1.2.sp,
                            fontWeight = FontWeight.Bold
                        ),
                        color = ui.accentBright,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                Text(
                    text = "${room.totalPlayerCount}/${room.maxPlayers} jug.",
                    style = MaterialTheme.typography.labelSmall,
                    color = ui.statusSuccess
                )

                if (room.botCount > 0) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = null,
                            tint = ui.accent,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "${room.botCount} CPU",
                            style = MaterialTheme.typography.labelSmall,
                            color = ui.accent
                        )
                    }
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                GameModeBadgePill(
                    gameMode = room.parsedGameMode,
                    compact = true,
                    blitzSeconds = if (isBlitz) room.parsedBlitzSeconds else null
                )
                if (!isBlitz) {
                    TurnTimerBadgePill(turnTimerSeconds = room.turnTimer.toInt(), compact = true)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    room.parsedActiveCorners.forEach { corner ->
                        MarbleDot(corner = corner, size = 10.dp)
                    }
                }
            }
        }

        Button(
            onClick = onJoin,
            enabled = enabled,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isMember) ui.accent else ui.statusSuccess,
                contentColor = ui.onAccent
            ),
            modifier = Modifier
                .height(48.dp)
                .testTag("join_public_room_${room.roomCode}")
        ) {
            Text(
                text = if (isMember) "Abrir" else "Entrar",
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold)
            )
        }
    }
}
