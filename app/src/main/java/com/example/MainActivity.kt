package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.RulesDialog
import com.example.ui.components.tabletopBackdrop
import com.example.ui.screens.BluetoothLobbyScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalSetupScreen
import com.example.ui.screens.OnlineFeatureHost
import com.example.ui.screens.ProfileCustomizationDialog
import com.example.ui.screens.WifiLobbyScreen
import com.example.ui.theme.DamasChinasTheme
import com.example.viewmodel.AppScreen
import com.example.viewmodel.DamasViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            DamasChinasTheme {
                DamasChinasApp()
            }
        }
    }
}

@Composable
fun DamasChinasApp(viewModel: DamasViewModel = viewModel()) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .tabletopBackdrop()
                .padding(innerPadding)
        ) {
            when (state.screen) {
                AppScreen.HOME -> HomeScreen(
                    playerName = state.playerName,
                    playerAvatar = state.playerAvatar,
                    boardTheme = state.boardTheme,
                    pieceStyle = state.pieceStyle,
                    cpuDifficulty = state.cpuDifficulty,
                    onPlayerNameChange = viewModel::updatePlayerName,
                    onOpenProfile = { viewModel.setShowProfileDialog(true) },
                    onOpenOnlineMultiplayer = viewModel::openOnlineCloud,
                    onOpenWifiMultiplayer = viewModel::openWifiLobby,
                    onOpenBluetoothMultiplayer = viewModel::openBluetoothLobby,
                    onOpenLocalGame = viewModel::openLocalSetup,
                    onOpenRules = { viewModel.setShowRules(true) }
                )

                AppScreen.ONLINE_CLOUD -> OnlineFeatureHost(
                    preferredPlayerName = state.playerName,
                    playerAvatar = state.playerAvatar,
                    boardTheme = state.boardTheme,
                    pieceStyle = state.pieceStyle,
                    animationsEnabled = state.animationsEnabled,
                    animationSpeed = state.animationSpeed,
                    soundEnabled = state.soundEnabled,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onSelectPieceStyle = viewModel::selectPieceStyle,
                    onToggleSound = { viewModel.setSoundEnabled(!state.soundEnabled) },
                    onPlayMenuSound = viewModel::playMenuSound,
                    onPlayPieceSelectSound = viewModel::playPieceSelectSound,
                    onPlayPieceHopSound = viewModel::playPieceHopSound,
                    onPlayRoomConnectedSound = viewModel::playRoomConnectedSound,
                    onPlayVictorySound = viewModel::playVictorySound,
                    onPlayMatchEndSound = viewModel::playMatchEndSound,
                    onOpenProfile = { viewModel.setShowProfileDialog(true) },
                    onOpenRules = { viewModel.setShowRules(true) },
                    onBackHome = viewModel::navigateHome
                )

                AppScreen.LOCAL_SETUP -> LocalSetupScreen(
                    playerName = state.playerName,
                    colorConfig = state.localColorConfig,
                    botCount = state.localBotCount,
                    cpuDifficulty = state.cpuDifficulty,
                    onSelectPlayerCount = {
                        viewModel.playMenuSound()
                        viewModel.setLocalPlayerCount(it)
                    },
                    onSelectBotCount = {
                        viewModel.playMenuSound()
                        viewModel.setLocalBotCount(it)
                    },
                    onSelectCpuDifficulty = viewModel::selectCpuDifficulty,
                    onSelectAxis = {
                        viewModel.playMenuSound()
                        viewModel.selectLocalColorAxis(it)
                    },
                    onSelectTriangleFor3 = {
                        viewModel.playMenuSound()
                        viewModel.selectLocalTriangleFor3(it)
                    },
                    onSelectCorner = {
                        viewModel.playMenuSound()
                        viewModel.selectLocalPlayerCorner(it)
                    },
                    onStartMatch = viewModel::startLocalMatch,
                    onBack = viewModel::navigateHome
                )

                AppScreen.WIFI_LOBBY -> WifiLobbyScreen(
                    state = state,
                    onSelectTab = {
                        viewModel.playMenuSound()
                        viewModel.selectWifiTab(it)
                    },
                    onStartServer = viewModel::startWifiServer,
                    onStopServer = {
                        viewModel.playMenuSound()
                        viewModel.stopWifiServer()
                    },
                    onRefreshDiscovery = {
                        viewModel.playMenuSound()
                        viewModel.startWifiDiscovery()
                    },
                    onManualIpChange = viewModel::updateManualIp,
                    onManualPortChange = viewModel::updateManualPort,
                    onConnectToRoom = viewModel::connectToWifiRoom,
                    onSelectLobbyAxis = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyColorAxis(it)
                    },
                    onSelectLobbyTriangleFor3 = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyTriangleFor3(it)
                    },
                    onSelectLobbyCorner = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyCorner(it)
                    },
                    onStartMatch = viewModel::startMultiplayerMatch,
                    onBack = viewModel::navigateHome
                )

                AppScreen.BLUETOOTH_LOBBY -> BluetoothLobbyScreen(
                    state = state,
                    onRefreshBluetooth = {
                        viewModel.playMenuSound()
                        viewModel.refreshBluetoothState()
                    },
                    onSelectTab = {
                        viewModel.playMenuSound()
                        viewModel.selectBluetoothTab(it)
                    },
                    onStartHost = viewModel::startBluetoothHost,
                    onStopHost = {
                        viewModel.playMenuSound()
                        viewModel.stopBluetoothHost()
                    },
                    onStartScan = {
                        viewModel.playMenuSound()
                        viewModel.startBluetoothScan()
                    },
                    onConnectDevice = viewModel::connectToBluetoothDevice,
                    onSelectLobbyAxis = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyColorAxis(it)
                    },
                    onSelectLobbyTriangleFor3 = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyTriangleFor3(it)
                    },
                    onSelectLobbyCorner = {
                        viewModel.playMenuSound()
                        viewModel.selectLobbyCorner(it)
                    },
                    onStartMatch = viewModel::startMultiplayerMatch,
                    onBack = viewModel::navigateHome
                )

                AppScreen.GAME -> GameScreen(
                    state = state,
                    onHoleTapped = viewModel::onHoleTapped,
                    onRotateBoard = {
                        viewModel.playMenuSound()
                        viewModel.rotateBoardClockwise()
                    },
                    onUndoMove = {
                        viewModel.playMenuSound()
                        viewModel.undoLocalMove()
                    },
                    onOpenRules = { viewModel.setShowRules(true) },
                    onRematch = viewModel::requestRematch,
                    onExitToHome = viewModel::navigateHome,
                    onSurrenderMatch = viewModel::surrenderMatch,
                    onTerminateMatch = viewModel::terminateMatch,
                    boardTheme = state.boardTheme,
                    pieceStyle = state.pieceStyle,
                    animationsEnabled = state.animationsEnabled,
                    animationSpeed = state.animationSpeed,
                    soundEnabled = state.soundEnabled,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onSelectPieceStyle = viewModel::selectPieceStyle,
                    onToggleSound = { viewModel.setSoundEnabled(!state.soundEnabled) },
                    onOpenSettings = { viewModel.setShowProfileDialog(true) },
                    onHopLanded = viewModel::playPieceHopSound,
                    onAnimationFinished = viewModel::onBoardAnimationFinished
                )
            }

            FloatingStatusBanner(
                banner = state.banner,
                onDismiss = viewModel::dismissBanner,
                modifier = Modifier.align(Alignment.TopCenter)
            )
        }
    }

    if (state.showProfileDialog) {
        ProfileCustomizationDialog(
            playerName = state.playerName,
            selectedAvatar = state.playerAvatar,
            selectedBoardTheme = state.boardTheme,
            selectedPieceStyle = state.pieceStyle,
            selectedCpuDifficulty = state.cpuDifficulty,
            animationsEnabled = state.animationsEnabled,
            selectedAnimationSpeed = state.animationSpeed,
            soundEnabled = state.soundEnabled,
            soundVolume = state.soundVolume,
            isCloudProfileSynced = state.isCloudProfileSynced,
            onPlayerNameChange = viewModel::updatePlayerName,
            onSelectAvatar = viewModel::selectAvatar,
            onSelectBoardTheme = viewModel::selectBoardTheme,
            onSelectPieceStyle = viewModel::selectPieceStyle,
            onSelectCpuDifficulty = viewModel::selectCpuDifficulty,
            onAnimationsEnabledChange = viewModel::setAnimationsEnabled,
            onSelectAnimationSpeed = viewModel::selectAnimationSpeed,
            onSoundEnabledChange = viewModel::setSoundEnabled,
            onSoundVolumeChange = viewModel::setSoundVolume,
            onPreviewSound = viewModel::playVolumePreviewSound,
            onDismiss = { viewModel.setShowProfileDialog(false) }
        )
    }

    if (state.showRulesDialog) {
        RulesDialog(onDismiss = { viewModel.setShowRules(false) })
    }
}
