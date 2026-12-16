package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Hub
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material.icons.rounded.WifiTethering
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.ColorAxis
import com.example.game.GameMode
import com.example.game.StarCorner
import com.example.ui.components.ArtisanalPanel
import com.example.ui.components.BlitzClockDurationSelectorCard
import com.example.ui.components.GameModeBadgePill
import com.example.ui.components.GameModeSelectorCard
import com.example.ui.components.LobbyPlayersCard
import com.example.ui.components.ScreenTopHeader
import com.example.ui.components.SegmentedModeToggle
import com.example.ui.components.StarColorSelectorPanel
import com.example.ui.theme.DamasTheme
import com.example.viewmodel.DamasUiState

@Composable
fun WifiLobbyScreen(
    state: DamasUiState,
    onSelectTab: (isHost: Boolean) -> Unit,
    onStartServer: () -> Unit,
    onStopServer: () -> Unit,
    onRefreshDiscovery: () -> Unit,
    onManualIpChange: (String) -> Unit,
    onManualPortChange: (String) -> Unit,
    onConnectToRoom: (ip: String, port: Int) -> Unit,
    onSelectLobbyAxis: (ColorAxis) -> Unit,
    onSelectLobbyTriangleFor3: (Boolean) -> Unit,
    onSelectLobbyCorner: (StarCorner) -> Unit,
    onSelectGameMode: (GameMode) -> Unit,
    onSelectBlitzSeconds: (Int) -> Unit,
    onStartMatch: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler(onBack = onBack)
    val ui = DamasTheme.palette
    val clipboard = LocalClipboardManager.current

    val myCorner = state.lobbyPlayers.firstOrNull { it.slot == state.localSlot }?.corner
        ?: state.lobbyActiveCorners.firstOrNull()
        ?: StarCorner.BOTTOM
    val seatLabels = state.lobbyPlayers.associate { it.corner to it.name }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ui.bgApp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize()
        ) {
            ScreenTopHeader(
                title = "Wi-Fi Local",
                subtitle = "Misma red o Zona Wi-Fi (Hotspot)",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                SegmentedModeToggle(
                    leftLabel = "Crear servidor",
                    rightLabel = "Unirse",
                    isLeftSelected = state.wifiTabIsHost,
                    onSelectLeft = { onSelectTab(true) },
                    onSelectRight = { onSelectTab(false) }
                )

                if (state.wifiTabIsHost) {
                    GameModeSelectorCard(
                        selectedMode = state.lobbyGameMode,
                        onSelectMode = onSelectGameMode
                    )

                    if (state.lobbyGameMode == GameMode.BLITZ) {
                        BlitzClockDurationSelectorCard(
                            selectedSeconds = state.lobbyBlitzSeconds,
                            onSelectSeconds = onSelectBlitzSeconds
                        )
                    }

                    ArtisanalPanel(highlighted = false, contentPadding = 18.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(ui.bgCardDeep)
                                    .border(1.dp, ui.borderSubtle, RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WifiTethering,
                                    contentDescription = null,
                                    tint = if (state.wifiServerRunning) ui.statusSuccess else ui.accentSecondary,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.wifiServerRunning) "Servidor activo"
                                    else "Servidor en tu celular",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ui.textPrimary
                                )
                                Text(
                                    text = if (state.wifiServerRunning) "Visible en la red local"
                                    else "Hasta 5 jugadores por Wi-Fi o Hotspot",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ui.textSecondary
                                )
                            }
                        }

                        if (state.wifiServerRunning) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = ui.bgCardDeep,
                                border = BorderStroke(1.dp, ui.borderSubtle)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "DIRECCIÓN IP Y PUERTO",
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.Bold,
                                                letterSpacing = 0.8.sp
                                            ),
                                            color = ui.accentSecondary
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = "${state.wifiServerIp} : ${state.wifiServerPort}",
                                            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                                            color = ui.textPrimary
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            clipboard.setText(AnnotatedString(state.wifiServerIp))
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .testTag("copy_ip_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.ContentCopy,
                                            contentDescription = stringResource(R.string.cd_copy_ip),
                                            tint = ui.accentSecondary
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedButton(
                                onClick = onStopServer,
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, ui.borderSubtle),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = ui.textPrimary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("stop_wifi_server_button")
                            ) {
                                Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Detener servidor", style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }

                    if (state.wifiServerRunning) {
                        StarColorSelectorPanel(
                            playerCount = state.lobbyPlayers.size.coerceAtLeast(2),
                            activeCorners = state.lobbyActiveCorners,
                            myCorner = myCorner,
                            seatLabels = seatLabels,
                            canChangeLines = true,
                            onSelectAxis = onSelectLobbyAxis,
                            onSelectTriangleFor3 = onSelectLobbyTriangleFor3,
                            onSelectCorner = onSelectLobbyCorner
                        )
                        LobbyPlayersCard(
                            players = state.lobbyPlayers,
                            localSlot = state.localSlot
                        )
                    }
                } else {
                    if (state.wifiClientConnected) {
                        StarColorSelectorPanel(
                            playerCount = state.lobbyPlayers.size.coerceAtLeast(2),
                            activeCorners = state.lobbyActiveCorners,
                            myCorner = myCorner,
                            seatLabels = seatLabels,
                            canChangeLines = false,
                            onSelectCorner = onSelectLobbyCorner
                        )
                        LobbyPlayersCard(
                            players = state.lobbyPlayers,
                            localSlot = state.localSlot
                        )
                        ArtisanalPanel(contentPadding = 14.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = ui.accent
                                )
                                Text(
                                    text = "Conectado. Esperando al anfitrión...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = ui.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                GameModeBadgePill(
                                    gameMode = state.lobbyGameMode,
                                    compact = true,
                                    blitzSeconds = if (state.lobbyGameMode == GameMode.BLITZ) state.lobbyBlitzSeconds else null
                                )
                            }
                        }
                    } else {
                        ArtisanalPanel(contentPadding = 16.dp) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Salas cercanas",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ui.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = onRefreshDiscovery,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .testTag("refresh_wifi_rooms_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Refresh,
                                        contentDescription = "Buscar salas",
                                        tint = ui.accentSecondary
                                    )
                                }
                            }

                            if (state.wifiDiscoveredRooms.isEmpty()) {
                                Text(
                                    text = "Buscando servidores en tu Wi-Fi... Si usas Hotspot, escribe la IP abajo.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ui.textSecondary
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    state.wifiDiscoveredRooms.forEach { room ->
                                        val shape = RoundedCornerShape(14.dp)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(shape)
                                                .background(ui.bgCardDeep)
                                                .border(1.dp, ui.borderSubtle, shape)
                                                .clickable(enabled = !state.wifiConnecting) {
                                                    onConnectToRoom(room.hostAddress, room.port)
                                                }
                                                .testTag("discovered_room_${room.hostAddress}")
                                                .padding(14.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Wifi,
                                                contentDescription = null,
                                                tint = ui.accentSecondary
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    text = "Mesa de ${room.serviceName}",
                                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                                    color = ui.textPrimary
                                                )
                                                Text(
                                                    text = "${room.hostAddress}:${room.port}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = ui.textSecondary
                                                )
                                            }
                                            Text(
                                                text = "Unirse",
                                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                                color = ui.accent
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        ArtisanalPanel(contentPadding = 16.dp) {
                            Text(
                                text = "Conexión directa por IP",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ui.textPrimary
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            val textFieldColors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = ui.accent,
                                unfocusedBorderColor = ui.borderSubtle,
                                focusedContainerColor = ui.bgCardDeep,
                                unfocusedContainerColor = ui.bgCardDeep,
                                focusedTextColor = ui.textPrimary,
                                unfocusedTextColor = ui.textPrimary,
                                focusedLabelColor = ui.accent,
                                unfocusedLabelColor = ui.textSecondary,
                                cursorColor = ui.accent
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedTextField(
                                    value = state.wifiManualIp,
                                    onValueChange = onManualIpChange,
                                    label = { Text("IP del anfitrión") },
                                    placeholder = { Text("192.168.43.1") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .weight(2f)
                                        .testTag("wifi_manual_ip_input")
                                )
                                OutlinedTextField(
                                    value = state.wifiManualPort,
                                    onValueChange = onManualPortChange,
                                    label = { Text("Puerto") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = textFieldColors,
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("wifi_manual_port_input")
                                )
                            }
                            Spacer(modifier = Modifier.height(14.dp))
                            Button(
                                onClick = {
                                    val p = state.wifiManualPort.toIntOrNull() ?: 45678
                                    onConnectToRoom(state.wifiManualIp, p)
                                },
                                enabled = !state.wifiConnecting && state.wifiManualIp.isNotBlank(),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = ui.accent,
                                    contentColor = ui.onAccent
                                ),
                                elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp)
                                    .testTag("wifi_connect_button")
                            ) {
                                if (state.wifiConnecting) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        strokeWidth = 2.5.dp,
                                        color = ui.onAccent
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Conectando...", style = MaterialTheme.typography.titleMedium)
                                } else {
                                    Text(
                                        text = "Conectar al servidor",
                                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (state.wifiTabIsHost) {
                if (state.wifiServerRunning) {
                    Button(
                        onClick = onStartMatch,
                        enabled = state.lobbyPlayers.size >= 2,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ui.accent,
                            contentColor = ui.onAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(54.dp)
                            .testTag("wifi_start_match_button")
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = if (state.lobbyPlayers.size >= 2)
                                "Iniciar partida (${state.lobbyPlayers.size} jugadores)"
                            else "Esperando al menos 1 jugador...",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                } else {
                    Button(
                        onClick = onStartServer,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = ui.accent,
                            contentColor = ui.onAccent
                        ),
                        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 14.dp)
                            .height(54.dp)
                            .testTag("start_wifi_server_button")
                    ) {
                        Icon(Icons.Rounded.Hub, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.btn_host_wifi),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}
