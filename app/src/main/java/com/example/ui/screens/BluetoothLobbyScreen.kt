package com.example.ui.screens

import android.bluetooth.BluetoothAdapter
import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.BluetoothSearching
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.game.ColorAxis
import com.example.game.GameMode
import com.example.game.StarCorner
import com.example.network.BluetoothPeerDevice
import com.example.network.BluetoothPermissionHelper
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
fun BluetoothLobbyScreen(
    state: DamasUiState,
    onRefreshBluetooth: () -> Unit,
    onSelectTab: (isHost: Boolean) -> Unit,
    onStartHost: () -> Unit,
    onStopHost: () -> Unit,
    onStartScan: () -> Unit,
    onConnectDevice: (BluetoothPeerDevice) -> Unit,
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

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) {
        onRefreshBluetooth()
    }

    val enableBtLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshBluetooth()
    }

    val discoverableLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        onRefreshBluetooth()
    }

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
                title = "Bluetooth",
                subtitle = "Conexión directa sin internet (P2P)",
                onBack = onBack
            )

            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (!state.btSupported) {
                    ArtisanalPanel(contentPadding = 18.dp) {
                        Text(
                            text = "Bluetooth no disponible",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.error
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Este equipo no cuenta con adaptador Bluetooth. Puedes jugar Online, por Wi-Fi Local o en Mesa Local.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = ui.textSecondary
                        )
                    }
                    return@Column
                }

                if (!state.btHasPermissions) {
                    ArtisanalPanel(highlighted = false, contentPadding = 18.dp) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Security,
                                contentDescription = null,
                                tint = ui.accent
                            )
                            Text(
                                text = "Permisos de Bluetooth",
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                color = ui.textPrimary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Necesitamos permiso de dispositivos cercanos para descubrir y conectar teléfonos. No recopilamos tu ubicación.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ui.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                permissionLauncher.launch(BluetoothPermissionHelper.requiredPermissions())
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ui.accent,
                                contentColor = ui.onAccent
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("bt_grant_permissions_button")
                        ) {
                            Text(
                                "Conceder permisos",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    return@Column
                }

                if (!state.btEnabled) {
                    ArtisanalPanel(highlighted = false, contentPadding = 18.dp) {
                        Text(
                            text = "Bluetooth desactivado",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = ui.textPrimary
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Enciende el Bluetooth para crear o unirte a una partida cercana.",
                            style = MaterialTheme.typography.bodySmall,
                            color = ui.textSecondary
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                enableBtLauncher.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE))
                            },
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ui.accent,
                                contentColor = ui.onAccent
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp)
                                .testTag("bt_enable_button")
                        ) {
                            Icon(Icons.Rounded.Bluetooth, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                "Activar Bluetooth",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                    return@Column
                }

                SegmentedModeToggle(
                    leftLabel = "Crear sala",
                    rightLabel = "Buscar dispositivos",
                    isLeftSelected = state.btTabIsHost,
                    onSelectLeft = { onSelectTab(true) },
                    onSelectRight = { onSelectTab(false) }
                )

                if (state.btTabIsHost) {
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
                                    imageVector = Icons.Rounded.Bluetooth,
                                    contentDescription = null,
                                    tint = if (state.btHosting) ui.statusSuccess else ui.accent,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (state.btHosting) "Sala Bluetooth abierta"
                                    else "Dispositivo anfitrión",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = ui.textPrimary
                                )
                                Text(
                                    text = if (state.btHosting) "Búscame como \"${state.btHostDeviceName}\""
                                    else "Hasta 5 jugadores conectados por Bluetooth",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = ui.textSecondary
                                )
                            }
                        }

                        if (state.btHosting) {
                            Spacer(modifier = Modifier.height(14.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val intent = Intent(BluetoothAdapter.ACTION_REQUEST_DISCOVERABLE).apply {
                                            putExtra(BluetoothAdapter.EXTRA_DISCOVERABLE_DURATION, 300)
                                        }
                                        discoverableLauncher.launch(intent)
                                    },
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ui.borderSubtle),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ui.textPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bt_discoverable_button")
                                ) {
                                    Icon(Icons.Rounded.Visibility, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Visible", style = MaterialTheme.typography.labelLarge)
                                }
                                OutlinedButton(
                                    onClick = onStopHost,
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, ui.borderSubtle),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = ui.textPrimary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("bt_stop_host_button")
                                ) {
                                    Icon(Icons.Rounded.StopCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Cerrar", style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }

                    if (state.btHosting) {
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
                    if (state.btClientConnected) {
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
                        Button(
                            onClick = onStartScan,
                            enabled = !state.btScanning && !state.btConnecting,
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ui.accent,
                                contentColor = ui.onAccent
                            ),
                            elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp, 0.dp, 0.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("bt_scan_button")
                        ) {
                            if (state.btScanning || state.btConnecting) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    strokeWidth = 2.5.dp,
                                    color = ui.onAccent
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = if (state.btConnecting) "Conectando..." else "Buscando cercanos...",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold)
                                )
                            } else {
                                Icon(Icons.Rounded.BluetoothSearching, contentDescription = null)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    "Buscar celulares cercanos",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                                )
                            }
                        }

                        if (state.btNearbyDevices.isNotEmpty()) {
                            BluetoothDeviceListCard(
                                title = "Encontrados cerca",
                                devices = state.btNearbyDevices,
                                enabled = !state.btConnecting,
                                onSelect = onConnectDevice
                            )
                        }

                        BluetoothDeviceListCard(
                            title = "Dispositivos vinculados",
                            devices = state.btPairedDevices,
                            emptyHint = "Toca «Buscar celulares cercanos» y asegúrate de que el anfitrión tocó «Visible».",
                            enabled = !state.btConnecting,
                            onSelect = onConnectDevice
                        )
                    }
                }
            }

            if (state.btSupported && state.btHasPermissions && state.btEnabled && state.btTabIsHost) {
                if (state.btHosting) {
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
                            .testTag("bt_start_match_button")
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
                        onClick = onStartHost,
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
                            .testTag("bt_start_host_button")
                    ) {
                        Icon(Icons.Rounded.Bluetooth, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Crear sala Bluetooth aquí",
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BluetoothDeviceListCard(
    title: String,
    devices: List<BluetoothPeerDevice>,
    enabled: Boolean,
    onSelect: (BluetoothPeerDevice) -> Unit,
    emptyHint: String? = null
) {
    val ui = DamasTheme.palette
    ArtisanalPanel(contentPadding = 16.dp) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = ui.textPrimary
        )
        Spacer(modifier = Modifier.height(10.dp))
        if (devices.isEmpty()) {
            if (emptyHint != null) {
                Text(
                    text = emptyHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = ui.textSecondary
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                devices.forEach { device ->
                    val shape = RoundedCornerShape(14.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(shape)
                            .background(ui.bgCardDeep)
                            .border(1.dp, ui.borderSubtle, shape)
                            .clickable(enabled = enabled) { onSelect(device) }
                            .testTag("bt_device_${device.address}")
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Devices,
                            contentDescription = null,
                            tint = ui.accent
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = device.name,
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = ui.textPrimary
                            )
                            Text(
                                text = device.address,
                                style = MaterialTheme.typography.bodySmall,
                                color = ui.textSecondary
                            )
                        }
                        Text(
                            text = "Conectar",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = ui.accent
                        )
                    }
                }
            }
        }
    }
}
