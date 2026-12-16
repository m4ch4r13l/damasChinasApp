package com.example

import android.content.Intent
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
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.online.OnlineTurnWorkScheduler
import com.example.online.RoomNotificationHelper
import com.example.ui.components.AppUpdateDialog
import com.example.ui.components.AppearanceCustomizerModal
import com.example.ui.components.AppearanceModalTab
import com.example.ui.components.EasterEggOverlay
import com.example.ui.components.FloatingStatusBanner
import com.example.ui.components.RoomChatBottomSheet
import com.example.ui.components.RulesDialog
import com.example.ui.components.tabletopBackdrop
import com.example.ui.screens.AppearanceScreen
import com.example.ui.screens.BluetoothLobbyScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LocalSetupScreen
import com.example.ui.screens.OnlineFeatureHost
import com.example.ui.screens.ProfileCustomizationDialog
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.ReplayScreen
import com.example.ui.screens.WifiLobbyScreen
import com.example.ui.theme.DamasChinasTheme
import com.example.ui.theme.toUiPalette
import com.example.viewmodel.AppScreen
import com.example.viewmodel.DamasViewModel
import com.example.viewmodel.SessionMode
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
    private var pendingOnlineRoomCode by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        handleNotificationIntent(intent)
        if (Firebase.auth.currentUser != null) {
            OnlineTurnWorkScheduler.ensurePeriodicTurnSync(applicationContext)
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
        )
        setContent {
            DamasChinasApp(
                pendingOnlineRoomCode = pendingOnlineRoomCode,
                onConsumePendingOnlineRoomCode = { pendingOnlineRoomCode = null },
                onLightThemeChanged = { isLight ->
                    if (isLight) {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                        )
                    } else {
                        enableEdgeToEdge(
                            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT)
                        )
                    }
                }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNotificationIntent(intent)
    }

    override fun onStop() {
        super.onStop()
        if (Firebase.auth.currentUser != null) {
            OnlineTurnWorkScheduler.ensurePeriodicTurnSync(applicationContext)
            OnlineTurnWorkScheduler.scheduleQuickBackgroundCheck(applicationContext)
        }
    }

    private fun handleNotificationIntent(intent: Intent?) {
        val code = intent?.getStringExtra(RoomNotificationHelper.EXTRA_OPEN_ROOM_CODE)
            ?.trim()
            ?.uppercase()
            ?.takeIf { it.length == 6 }
        if (code != null) {
            pendingOnlineRoomCode = code
            intent.removeExtra(RoomNotificationHelper.EXTRA_OPEN_ROOM_CODE)
        }
    }
}

@Composable
fun DamasChinasApp(
    viewModel: DamasViewModel = viewModel(),
    pendingOnlineRoomCode: String? = null,
    onConsumePendingOnlineRoomCode: () -> Unit = {},
    onLightThemeChanged: (Boolean) -> Unit = {}
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(pendingOnlineRoomCode) {
        if (!pendingOnlineRoomCode.isNullOrBlank()) {
            viewModel.openOnlineCloud()
        }
    }

    LaunchedEffect(state.uiTheme) {
        onLightThemeChanged(state.uiTheme.toUiPalette().isLight)
    }

    DamasChinasTheme(uiTheme = state.uiTheme) {
        val isDockScreen = state.screen == AppScreen.HOME ||
            state.screen == AppScreen.APPEARANCE ||
            state.screen == AppScreen.PROFILE
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = if (isDockScreen) WindowInsets(0, 0, 0, 0) else WindowInsets.safeDrawing
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isDockScreen) Modifier
                        else Modifier
                            .tabletopBackdrop()
                            .padding(innerPadding)
                    )
            ) {
                when (state.screen) {
                    AppScreen.HOME -> HomeScreen(
                        playerName = state.playerName,
                        playerAvatar = state.playerAvatar,
                        uiTheme = state.uiTheme,
                        boardTheme = state.boardTheme,
                        trophiesCount = state.trophiesCount,
                        onOpenProfile = viewModel::openProfile,
                        onOpenAppearance = viewModel::openAppearance,
                        onOpenRulesOrNotifications = { viewModel.setShowRules(true) },
                        onOpenOnlineMultiplayer = viewModel::openOnlineCloud,
                        onOpenLocalGame = { viewModel.openLocalSetup() },
                        onOpenWifiMultiplayer = viewModel::openWifiLobby,
                        onOpenBluetoothMultiplayer = viewModel::openBluetoothLobby
                    )

                    AppScreen.APPEARANCE -> AppearanceScreen(
                        selectedUiTheme = state.uiTheme,
                        selectedBoardTheme = state.boardTheme,
                        selectedPieceStyle = state.pieceStyle,
                        onSelectUiTheme = viewModel::selectUiTheme,
                        onSelectBoardTheme = viewModel::selectBoardTheme,
                        onSelectPieceStyle = viewModel::selectPieceStyle,
                        onOpenHome = viewModel::navigateHome,
                        onOpenProfile = viewModel::openProfile
                    )

                    AppScreen.PROFILE -> ProfileScreen(
                        playerName = state.playerName,
                        selectedAvatar = state.playerAvatar,
                        selectedCpuDifficulty = state.cpuDifficulty,
                        animationsEnabled = state.animationsEnabled,
                        selectedAnimationSpeed = state.animationSpeed,
                        soundEnabled = state.soundEnabled,
                        soundVolume = state.soundVolume,
                        vibrationEnabled = state.vibrationEnabled,
                        updateCheckInProgress = state.updateCheckInProgress,
                        updateStatusMessage = state.updateStatusMessage,
                        onPlayerNameChange = viewModel::updatePlayerName,
                        onSelectAvatar = viewModel::selectAvatar,
                        onSelectCpuDifficulty = viewModel::selectCpuDifficulty,
                        onAnimationsEnabledChange = viewModel::setAnimationsEnabled,
                        onSelectAnimationSpeed = viewModel::selectAnimationSpeed,
                        onSoundEnabledChange = viewModel::setSoundEnabled,
                        onSoundVolumeChange = viewModel::setSoundVolume,
                        onPreviewSound = viewModel::playVolumePreviewSound,
                        onVibrationEnabledChange = viewModel::setVibrationEnabled,
                        onCheckForUpdates = { viewModel.checkForAppUpdates(manual = true) },
                        onOpenRules = { viewModel.setShowRules(true) },
                        onUnlockEasterEgg = { viewModel.setShowEasterEgg(true) },
                        onOpenHome = viewModel::navigateHome,
                        onOpenAppearance = viewModel::openAppearance
                    )

                    AppScreen.ONLINE_CLOUD -> OnlineFeatureHost(
                        preferredPlayerName = state.playerName,
                        playerAvatar = state.playerAvatar,
                        uiTheme = state.uiTheme,
                        boardTheme = state.boardTheme,
                        pieceStyle = state.pieceStyle,
                        defaultCpuDifficulty = state.cpuDifficulty,
                        animationsEnabled = state.animationsEnabled,
                        animationSpeed = state.animationSpeed,
                        soundEnabled = state.soundEnabled,
                        pendingRoomCodeToOpen = pendingOnlineRoomCode,
                        onConsumedPendingRoomCode = onConsumePendingOnlineRoomCode,
                        onSelectUiTheme = viewModel::selectUiTheme,
                        onSelectBoardTheme = viewModel::selectBoardTheme,
                        onSelectPieceStyle = viewModel::selectPieceStyle,
                        onToggleSound = { viewModel.setSoundEnabled(!state.soundEnabled) },
                        onPlayMenuSound = viewModel::playMenuSound,
                        onPlayPieceSelectSound = viewModel::playPieceSelectSound,
                        onPlayPieceHopSound = viewModel::playPieceHopSound,
                        onPlayRoomConnectedSound = viewModel::playRoomConnectedSound,
                        onPlayVictorySound = viewModel::playVictorySound,
                        onPlayMatchEndSound = viewModel::playMatchEndSound,
                        onPlayArcaneEventSound = { viewModel.playCrystalPopSound(2) },
                        onLocalPlayerWonOnline = viewModel::recordOnlineVictory,
                        onOpenReplay = { session ->
                            viewModel.openReplaySession(session, returnTo = AppScreen.ONLINE_CLOUD)
                        },
                        onOpenProfile = { viewModel.setShowProfileDialog(true) },
                        onOpenRules = { viewModel.setShowRules(true) },
                        onBackHome = viewModel::navigateHome
                    )

                AppScreen.LOCAL_SETUP -> LocalSetupScreen(
                    playerName = state.playerName,
                    colorConfig = state.localColorConfig,
                    botCount = state.localBotCount,
                    cpuDifficulty = state.cpuDifficulty,
                    gameMode = state.localGameMode,
                    onSelectGameMode = viewModel::setLocalGameMode,
                    turnTimerSeconds = state.localTurnTimerSeconds,
                    onSelectTurnTimerSeconds = viewModel::setLocalTurnTimerSeconds,
                    blitzSeconds = state.localBlitzSeconds,
                    onSelectBlitzSeconds = viewModel::setLocalBlitzSeconds,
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
                    onSelectGameMode = viewModel::setLobbyGameMode,
                    onSelectBlitzSeconds = viewModel::setLobbyBlitzSeconds,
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
                    onSelectGameMode = viewModel::setLobbyGameMode,
                    onSelectBlitzSeconds = viewModel::setLobbyBlitzSeconds,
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
                    uiTheme = state.uiTheme,
                    boardTheme = state.boardTheme,
                    pieceStyle = state.pieceStyle,
                    animationsEnabled = state.animationsEnabled,
                    animationSpeed = state.animationSpeed,
                    soundEnabled = state.soundEnabled,
                    onSelectUiTheme = viewModel::selectUiTheme,
                    onSelectBoardTheme = viewModel::selectBoardTheme,
                    onSelectPieceStyle = viewModel::selectPieceStyle,
                    onToggleSound = { viewModel.setSoundEnabled(!state.soundEnabled) },
                    onOpenSettings = { viewModel.setShowProfileDialog(true) },
                    onHopLanded = viewModel::playPieceHopSound,
                    onAnimationFinished = viewModel::onBoardAnimationFinished,
                    onCastArcanePower = viewModel::castLocalArcanePower,
                    onPlayArcaneEventSound = { viewModel.playCrystalPopSound(2) },
                    turnRemainingSeconds = state.turnRemainingSeconds,
                    blitzClocksBySlot = state.blitzClocksBySlot,
                    timeoutNotice = state.timeoutNotice,
                    showChatAction = state.sessionMode != SessionMode.LOCAL ||
                        state.gameState?.gameMode == com.example.game.GameMode.ARCANE,
                    unreadChatCount = state.unreadChatCount,
                    onOpenChat = {
                        viewModel.playMenuSound()
                        viewModel.setChatOpen(true)
                    },
                    onOpenReplay = if (state.canOpenCurrentMatchReplay) {
                        {
                            viewModel.playMenuSound()
                            viewModel.openCurrentMatchReplay()
                        }
                    } else null
                )

                AppScreen.REPLAY -> {
                    val replaySession = state.activeReplay
                    if (replaySession != null) {
                        ReplayScreen(
                            session = replaySession,
                            boardTheme = state.boardTheme,
                            pieceStyle = state.pieceStyle,
                            animationsEnabled = state.animationsEnabled,
                            animationSpeed = state.animationSpeed,
                            onHopLanded = viewModel::playPieceHopSound,
                            onBack = {
                                viewModel.playMenuSound()
                                viewModel.closeReplay()
                            }
                        )
                    } else {
                        LaunchedEffect(Unit) {
                            viewModel.closeReplay()
                        }
                    }
                }
            }

            FloatingStatusBanner(
                banner = state.banner,
                onDismiss = viewModel::dismissBanner,
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .then(if (isDockScreen) Modifier.statusBarsPadding() else Modifier)
            )
        }
    }

    if (state.showProfileDialog) {
        ProfileCustomizationDialog(
            playerName = state.playerName,
            selectedAvatar = state.playerAvatar,
            selectedUiTheme = state.uiTheme,
            selectedBoardTheme = state.boardTheme,
            selectedPieceStyle = state.pieceStyle,
            selectedCpuDifficulty = state.cpuDifficulty,
            animationsEnabled = state.animationsEnabled,
            selectedAnimationSpeed = state.animationSpeed,
            soundEnabled = state.soundEnabled,
            soundVolume = state.soundVolume,
            isCloudProfileSynced = state.isCloudProfileSynced,
            updateCheckInProgress = state.updateCheckInProgress,
            updateStatusMessage = state.updateStatusMessage,
            onPlayerNameChange = viewModel::updatePlayerName,
            onSelectAvatar = viewModel::selectAvatar,
            onSelectUiTheme = viewModel::selectUiTheme,
            onSelectBoardTheme = viewModel::selectBoardTheme,
            onSelectPieceStyle = viewModel::selectPieceStyle,
            onSelectCpuDifficulty = viewModel::selectCpuDifficulty,
            onAnimationsEnabledChange = viewModel::setAnimationsEnabled,
            onSelectAnimationSpeed = viewModel::selectAnimationSpeed,
            onSoundEnabledChange = viewModel::setSoundEnabled,
            onSoundVolumeChange = viewModel::setSoundVolume,
            onPreviewSound = viewModel::playVolumePreviewSound,
            onCheckForUpdates = { viewModel.checkForAppUpdates(manual = true) },
            onUnlockEasterEgg = { viewModel.setShowEasterEgg(true) },
            onDismiss = { viewModel.setShowProfileDialog(false) }
        )
    }

    if (state.showAppearanceModal) {
        AppearanceCustomizerModal(
            selectedUiTheme = state.uiTheme,
            selectedBoardTheme = state.boardTheme,
            selectedPieceStyle = state.pieceStyle,
            onSelectUiTheme = viewModel::selectUiTheme,
            onSelectBoardTheme = viewModel::selectBoardTheme,
            onSelectPieceStyle = viewModel::selectPieceStyle,
            onDismiss = { viewModel.setShowAppearanceModal(false) },
            initialTab = AppearanceModalTab.UI_THEME
        )
    }

    if (state.showEasterEgg) {
        EasterEggOverlay(
            onPlayCrystalPop = viewModel::playCrystalPopSound,
            onPlayCelebration = viewModel::playVictorySound,
            onDismiss = { viewModel.setShowEasterEgg(false) }
        )
    }

    if (state.showRulesDialog) {
        RulesDialog(onDismiss = { viewModel.setShowRules(false) })
    }

    val activeGameForSheet = state.gameState
    if (
        state.screen == AppScreen.GAME &&
        state.isChatOpen &&
        activeGameForSheet != null &&
        (state.sessionMode != SessionMode.LOCAL || activeGameForSheet.gameMode == com.example.game.GameMode.ARCANE)
    ) {
        val isLocalHistoryOnly = state.sessionMode == SessionMode.LOCAL
        val transportLabel = when (state.sessionMode) {
            SessionMode.WIFI_HOST, SessionMode.WIFI_CLIENT -> "Wi-Fi"
            SessionMode.BT_HOST, SessionMode.BT_CLIENT -> "Bluetooth"
            SessionMode.LOCAL -> "Local"
            else -> "Sala"
        }
        val activeHumans = activeGameForSheet.players.count { !it.isBot && !it.isEliminated }
        RoomChatBottomSheet(
            roomCode = transportLabel,
            currentUserId = "slot_${state.localSlot}",
            messages = state.roomChatMessages,
            isSending = false,
            onlineCount = activeHumans,
            isArcaneMode = activeGameForSheet.gameMode == com.example.game.GameMode.ARCANE,
            readOnlyHistory = isLocalHistoryOnly,
            onSendMessage = viewModel::sendNetworkChatMessage,
            onDismiss = { viewModel.setChatOpen(false) }
        )
    }

    state.availableUpdate?.let { updateInfo ->
        AppUpdateDialog(
            updateInfo = updateInfo,
            onDownloadClick = viewModel::downloadAvailableUpdate,
            onDismiss = viewModel::dismissAvailableUpdate
        )
    }
    }
}
