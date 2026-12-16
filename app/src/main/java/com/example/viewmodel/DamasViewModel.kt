package com.example.viewmodel

import android.app.Application
import android.os.Build
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.GameSoundEngine
import com.example.data.UserPreferencesStore
import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.ArcaneEngine
import com.example.game.ArcanePower
import com.example.game.ArcanePowerTarget
import com.example.game.BlitzMatchState
import com.example.game.BoardColorConfig
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.ColorAxis
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.GameMove
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.MatchReplaySession
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.ReplayMoveEntry
import com.example.game.StarCorner
import com.example.game.UserPreferences
import com.example.network.BluetoothPeerDevice
import com.example.network.BluetoothPermissionHelper
import com.example.network.BluetoothTransport
import com.example.network.DiscoveredWifiRoom
import com.example.network.MultiplayerEvent
import com.example.network.RoomClientSession
import com.example.network.RoomHostHub
import com.example.network.WifiLanTransport
import com.example.online.RoomChatMessage
import com.example.online.UserProfileRepository
import com.example.online.authStateFlow
import com.example.ui.components.BoardVisualTheme
import com.example.update.AppUpdateChecker
import com.example.update.AppUpdateInfo
import com.example.update.UpdateCheckResult
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.auth
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

enum class AppScreen {
    HOME,
    APPEARANCE,
    PROFILE,
    ONLINE_CLOUD,
    LOCAL_SETUP,
    WIFI_LOBBY,
    BLUETOOTH_LOBBY,
    GAME,
    REPLAY
}

enum class SessionMode {
    LOCAL,
    ONLINE_CLOUD,
    WIFI_HOST,
    WIFI_CLIENT,
    BT_HOST,
    BT_CLIENT
}

data class BannerMessage(
    val text: String,
    val isError: Boolean = false
)

data class AnimatingMarble(
    val corner: StarCorner,
    val path: List<HexCoord>,
    val moveId: Int
)

data class DamasUiState(
    val screen: AppScreen = AppScreen.HOME,
    val sessionMode: SessionMode = SessionMode.LOCAL,
    val playerName: String = defaultDeviceName(),
    val playerAvatar: PlayerAvatar = PlayerAvatar.MOON,
    val uiTheme: AppUiTheme = AppUiTheme.OBSIDIAN_NEON,
    val boardTheme: BoardVisualTheme = BoardVisualTheme.GALAXY,
    val pieceStyle: PieceStyle = PieceStyle.CAT_EYE,
    val cpuDifficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
    val animationsEnabled: Boolean = true,
    val animationSpeed: AnimationSpeed = AnimationSpeed.NORMAL,
    val soundEnabled: Boolean = true,
    val soundVolume: Float = 0.80f,
    val vibrationEnabled: Boolean = true,
    val trophiesCount: Int = 0,
    val showProfileDialog: Boolean = false,
    val showAppearanceModal: Boolean = false,
    val isCloudProfileSynced: Boolean = false,
    val showRulesDialog: Boolean = false,
    val showEasterEgg: Boolean = false,
    val banner: BannerMessage? = null,
    val availableUpdate: AppUpdateInfo? = null,
    val updateCheckInProgress: Boolean = false,
    val updateStatusMessage: String? = null,

    // Local setup (includes opposing color lines, player color choice & game mode)
    val localColorConfig: BoardColorConfig = BoardColorConfig(playerCount = 2),
    val localBotCount: Int = 1,
    val localGameMode: GameMode = GameMode.CLASSIC,
    val localTurnTimerSeconds: Int = 0,
    val localBlitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS,

    // Wi-Fi server / client
    val wifiTabIsHost: Boolean = true,
    val wifiServerRunning: Boolean = false,
    val wifiServerIp: String = "",
    val wifiServerPort: Int = WifiLanTransport.DEFAULT_PORT,
    val wifiAllIps: List<String> = emptyList(),
    val wifiDiscoveredRooms: List<DiscoveredWifiRoom> = emptyList(),
    val wifiManualIp: String = "",
    val wifiManualPort: String = WifiLanTransport.DEFAULT_PORT.toString(),
    val wifiConnecting: Boolean = false,
    val wifiClientConnected: Boolean = false,

    // Bluetooth host / client
    val btTabIsHost: Boolean = true,
    val btSupported: Boolean = true,
    val btEnabled: Boolean = false,
    val btHasPermissions: Boolean = false,
    val btHosting: Boolean = false,
    val btHostDeviceName: String = "",
    val btScanning: Boolean = false,
    val btConnecting: Boolean = false,
    val btClientConnected: Boolean = false,
    val btPairedDevices: List<BluetoothPeerDevice> = emptyList(),
    val btNearbyDevices: List<BluetoothPeerDevice> = emptyList(),

    // Shared multiplayer lobby
    val lobbyPlayers: List<PlayerInfo> = emptyList(),
    val lobbyActiveCorners: List<StarCorner> = listOf(StarCorner.BOTTOM, StarCorner.TOP),
    val lobbyGameMode: GameMode = GameMode.CLASSIC,
    val lobbyBlitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS,
    val localSlot: Int = 0,
    val isHost: Boolean = true,

    // Active game
    val gameState: GameState? = null,
    val selectedHole: HexCoord? = null,
    val validMoves: Map<HexCoord, List<HexCoord>> = emptyMap(),
    val boardRotationDegrees: Float = 0f,
    val animatingMarble: AnimatingMarble? = null,
    val canUndo: Boolean = false,
    val matchEndedWithoutWinner: Boolean = false,
    val matchEndSummary: String? = null,
    val turnRemainingSeconds: Int? = null,
    val blitzClocksBySlot: Map<Int, Int> = emptyMap(),
    val timeoutNotice: String? = null,
    val roomChatMessages: List<RoomChatMessage> = emptyList(),
    val isChatOpen: Boolean = false,
    val unreadChatCount: Int = 0,
    val canOpenCurrentMatchReplay: Boolean = false,
    val activeReplay: MatchReplaySession? = null
) {
    val localPlayerCount: Int
        get() = localColorConfig.playerCount
}

private fun defaultDeviceName(): String {
    val model = Build.MODEL?.trim().orEmpty()
    return if (model.isNotBlank() && model.length <= 16) model else "Jugador 1"
}

class DamasViewModel(application: Application) : AndroidViewModel(application) {

    private val wifiTransport = WifiLanTransport(application.applicationContext)
    private val btTransport = BluetoothTransport(application.applicationContext)
    private val prefsStore = UserPreferencesStore(application.applicationContext)
    private val soundEngine = GameSoundEngine(application.applicationContext)
    private val profileRepo: UserProfileRepository? = runCatching {
        UserProfileRepository(application.applicationContext)
    }.getOrNull()

    private var hostHub: RoomHostHub? = null
    private var clientSession: RoomClientSession? = null
    private var botTurnJob: Job? = null
    private var turnTimerJob: Job? = null
    private var blitzClockJob: Job? = null
    private var timeoutNoticeJob: Job? = null
    private var bannerClearJob: Job? = null
    private var animationClearJob: Job? = null
    private var cloudProfileObserveJob: Job? = null
    private var namePersistJob: Job? = null
    private var volumePersistJob: Job? = null
    private var updateCheckJob: Job? = null
    private var lastLobbyPlayerCount: Int = 0
    private var networkMatchSeed: Long = 0L
    private val undoHistory = ArrayDeque<GameState>()
    private var animationSeq = 0
    private var localChatSeq = 0
    private var currentMatchId = 0L
    private val rewardedVictoryKeys = mutableSetOf<String>()
    private var localInitialBoardState: String = ""
    private val localMoveHistory = mutableListOf<ReplayMoveEntry>()
    private var replayReturnScreen: AppScreen = AppScreen.HOME

    private val _uiState = MutableStateFlow(
        DamasUiState(
            btSupported = btTransport.isSupported(),
            btEnabled = btTransport.isEnabled(),
            btHasPermissions = BluetoothPermissionHelper.hasAllPermissions(application.applicationContext)
        )
    )
    val uiState: StateFlow<DamasUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            prefsStore.preferencesFlow.collect { saved ->
                soundEngine.updateSettings(saved.soundEnabled, saved.clampedVolume)
                _uiState.update { state ->
                    state.copy(
                        playerName = saved.playerName.ifBlank { state.playerName },
                        playerAvatar = saved.avatar,
                        uiTheme = saved.uiTheme,
                        boardTheme = BoardVisualTheme.fromName(saved.boardThemeName),
                        pieceStyle = saved.pieceStyle,
                        cpuDifficulty = saved.cpuDifficulty,
                        animationsEnabled = saved.animationsEnabled,
                        animationSpeed = saved.animationSpeed,
                        soundEnabled = saved.soundEnabled,
                        soundVolume = saved.clampedVolume,
                        vibrationEnabled = saved.vibrationEnabled,
                        trophiesCount = saved.trophiesCount
                    )
                }
            }
        }
        observeAccountProfileSync()
        checkForAppUpdates(manual = false)
    }

    fun checkForAppUpdates(manual: Boolean = true) {
        if (updateCheckJob?.isActive == true) return
        updateCheckJob = viewModelScope.launch {
            if (manual) {
                _uiState.update {
                    it.copy(
                        updateCheckInProgress = true,
                        updateStatusMessage = null
                    )
                }
            }
            when (val result = AppUpdateChecker.checkForUpdate()) {
                is UpdateCheckResult.UpdateAvailable -> {
                    _uiState.update {
                        it.copy(
                            availableUpdate = result.info,
                            updateCheckInProgress = false,
                            updateStatusMessage = "Nueva versión v${result.info.latestVersion} disponible."
                        )
                    }
                }
                is UpdateCheckResult.UpToDate -> {
                    _uiState.update {
                        it.copy(
                            updateCheckInProgress = false,
                            updateStatusMessage = if (manual) {
                                "Ya tienes la versión más reciente (v${result.currentVersion})."
                            } else {
                                it.updateStatusMessage
                            }
                        )
                    }
                }
                UpdateCheckResult.NotConfigured -> {
                    _uiState.update {
                        it.copy(
                            updateCheckInProgress = false,
                            updateStatusMessage = if (manual) {
                                "Configura tu usuario y repositorio de GitHub en build.gradle.kts y version.json."
                            } else {
                                it.updateStatusMessage
                            }
                        )
                    }
                }
                is UpdateCheckResult.Error -> {
                    _uiState.update {
                        it.copy(
                            updateCheckInProgress = false,
                            updateStatusMessage = if (manual) result.message else it.updateStatusMessage
                        )
                    }
                }
            }
        }
    }

    fun dismissAvailableUpdate() {
        _uiState.update { it.copy(availableUpdate = null) }
    }

    fun downloadAvailableUpdate() {
        val update = _uiState.value.availableUpdate ?: return
        val opened = AppUpdateChecker.openUpdateDownloadInBrowser(getApplication(), update.apkUrl)
        if (opened) {
            _uiState.update { it.copy(availableUpdate = null) }
        } else {
            showBanner("No se pudo abrir el navegador para descargar la actualización.", isError = true)
        }
    }

    private fun observeAccountProfileSync() {
        val repo = profileRepo ?: return
        val auth = runCatching { Firebase.auth }.getOrNull() ?: return
        viewModelScope.launch {
            auth.authStateFlow().collect { user ->
                cloudProfileObserveJob?.cancel()
                if (user == null) {
                    _uiState.update { it.copy(isCloudProfileSynced = false) }
                } else {
                    cloudProfileObserveJob = viewModelScope.launch {
                        repo.observeProfile(user.uid)
                            .catch {
                                _uiState.update { it.copy(isCloudProfileSynced = false) }
                            }
                            .collect { cloudProfile ->
                                if (cloudProfile != null) {
                                    val cloudPrefs = cloudProfile.toUserPreferences()
                                    val mergedName = cloudPrefs.playerName.ifBlank {
                                        user.displayName?.take(18)?.ifBlank { _uiState.value.playerName }
                                            ?: _uiState.value.playerName
                                    }
                                    val normalized = cloudPrefs.copy(playerName = mergedName)
                                    prefsStore.saveAll(normalized)
                                    _uiState.update { it.copy(isCloudProfileSynced = true) }
                                } else {
                                    // First sign-in on this account: seed cloud profile from local settings
                                    val currentLocal = runCatching { prefsStore.preferencesFlow.first() }
                                        .getOrElse { currentPreferencesSnapshot() }
                                    val seedName = currentLocal.playerName.ifBlank {
                                        user.displayName?.take(18)?.ifBlank { _uiState.value.playerName }
                                            ?: _uiState.value.playerName
                                    }
                                    val seed = currentLocal.copy(playerName = seedName)
                                    prefsStore.saveAll(seed)
                                    repo.saveProfile(seed)
                                    _uiState.update { it.copy(isCloudProfileSynced = true) }
                                }
                            }
                    }
                }
            }
        }
    }

    private fun currentPreferencesSnapshot(): UserPreferences {
        val s = _uiState.value
        return UserPreferences(
            playerName = s.playerName.trim().take(18),
            avatarId = s.playerAvatar.id,
            uiThemeName = s.uiTheme.wireValue,
            boardThemeName = s.boardTheme.name,
            pieceStyleName = s.pieceStyle.wireValue,
            cpuDifficultyName = s.cpuDifficulty.wireValue,
            animationsEnabled = s.animationsEnabled,
            animationSpeedName = s.animationSpeed.wireValue,
            soundEnabled = s.soundEnabled,
            soundVolume = s.soundVolume.coerceIn(0f, 1f),
            vibrationEnabled = s.vibrationEnabled,
            trophiesCount = s.trophiesCount.coerceAtLeast(0)
        )
    }

    private fun pushCloudProfileSnapshot() {
        val repo = profileRepo ?: return
        val snapshot = currentPreferencesSnapshot()
        viewModelScope.launch {
            repo.saveProfile(snapshot)
        }
    }

    fun recordOnlineVictory(roomCode: String) {
        if (roomCode.isBlank()) return
        recordMatchVictory("online_${roomCode.trim().uppercase()}")
    }

    private fun recordMatchVictory(victoryKey: String) {
        if (!rewardedVictoryKeys.add(victoryKey)) return
        _uiState.update { it.copy(trophiesCount = (it.trophiesCount + 1).coerceAtLeast(1)) }
        val snapshot = currentPreferencesSnapshot()
        viewModelScope.launch {
            prefsStore.incrementTrophies()
            profileRepo?.incrementTrophies(snapshot)
        }
    }

    // --- Sound Helpers (also callable from Online screen) ---

    fun playMenuSound() = soundEngine.playMenuTap()
    fun playPieceSelectSound() = soundEngine.playPieceSelect()
    fun playPieceHopSound(hopIndex: Int) = soundEngine.playPieceHop(hopIndex)
    fun playRoomConnectedSound() = soundEngine.playRoomConnected()
    fun playVictorySound() = soundEngine.playVictory()
    fun playMatchEndSound() = soundEngine.playMatchEnd()
    fun playVolumePreviewSound() = soundEngine.playVolumePreview()
    fun playCrystalPopSound(comboIndex: Int) = soundEngine.playCrystalPop(comboIndex)

    fun setShowEasterEgg(show: Boolean) {
        if (show) {
            soundEngine.playRoomConnected()
        } else {
            soundEngine.playMenuTap()
        }
        _uiState.update { it.copy(showEasterEgg = show) }
    }

    // --- Navigation, Profile & General ---

    fun updatePlayerName(name: String) {
        val cleaned = name.take(18)
        _uiState.update { it.copy(playerName = cleaned) }
        namePersistJob?.cancel()
        namePersistJob = viewModelScope.launch {
            prefsStore.savePlayerName(cleaned)
            delay(550L)
            pushCloudProfileSnapshot()
        }
    }

    fun setShowProfileDialog(show: Boolean) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(showProfileDialog = show) }
    }

    fun setShowAppearanceModal(show: Boolean) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(showAppearanceModal = show) }
    }

    fun selectAvatar(avatar: PlayerAvatar) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(playerAvatar = avatar) }
        viewModelScope.launch {
            prefsStore.saveAvatar(avatar)
            pushCloudProfileSnapshot()
        }
    }

    fun selectUiTheme(theme: AppUiTheme) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(uiTheme = theme) }
        viewModelScope.launch {
            prefsStore.saveUiTheme(theme)
            pushCloudProfileSnapshot()
        }
    }

    fun selectBoardTheme(theme: BoardVisualTheme) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(boardTheme = theme) }
        viewModelScope.launch {
            prefsStore.saveBoardTheme(theme)
            pushCloudProfileSnapshot()
        }
    }

    fun selectPieceStyle(style: PieceStyle) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(pieceStyle = style) }
        viewModelScope.launch {
            prefsStore.savePieceStyle(style)
            pushCloudProfileSnapshot()
        }
    }

    fun selectCpuDifficulty(difficulty: CpuDifficulty) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(cpuDifficulty = difficulty) }
        viewModelScope.launch {
            prefsStore.saveCpuDifficulty(difficulty)
            pushCloudProfileSnapshot()
        }
    }

    fun setAnimationsEnabled(enabled: Boolean) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(animationsEnabled = enabled) }
        viewModelScope.launch {
            prefsStore.saveAnimationsEnabled(enabled)
            pushCloudProfileSnapshot()
        }
    }

    fun selectAnimationSpeed(speed: AnimationSpeed) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(animationSpeed = speed) }
        viewModelScope.launch {
            prefsStore.saveAnimationSpeed(speed)
            pushCloudProfileSnapshot()
        }
    }

    fun setSoundEnabled(enabled: Boolean) {
        val vol = _uiState.value.soundVolume
        soundEngine.updateSettings(enabled, vol)
        if (enabled) {
            soundEngine.playMenuTap()
        }
        _uiState.update { it.copy(soundEnabled = enabled) }
        viewModelScope.launch {
            prefsStore.saveSoundEnabled(enabled)
            pushCloudProfileSnapshot()
        }
    }

    fun setSoundVolume(volume: Float) {
        val clamped = volume.coerceIn(0f, 1f)
        soundEngine.updateSettings(_uiState.value.soundEnabled, clamped)
        _uiState.update { it.copy(soundVolume = clamped) }
        volumePersistJob?.cancel()
        volumePersistJob = viewModelScope.launch {
            prefsStore.saveSoundVolume(clamped)
            delay(450L)
            pushCloudProfileSnapshot()
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(vibrationEnabled = enabled) }
        viewModelScope.launch {
            prefsStore.saveVibrationEnabled(enabled)
            pushCloudProfileSnapshot()
        }
    }

    fun openReplaySession(session: MatchReplaySession, returnTo: AppScreen = _uiState.value.screen) {
        if (!session.canReplay) {
            showBanner("Esta partida no tiene historial suficiente para repetición.", isError = true)
            return
        }
        soundEngine.playMenuTap()
        replayReturnScreen = returnTo
        _uiState.update {
            it.copy(
                screen = AppScreen.REPLAY,
                activeReplay = session,
                banner = null
            )
        }
    }

    fun openCurrentMatchReplay() {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (localInitialBoardState.length != 121) {
            showBanner("No hay historial de repetición disponible para esta partida.", isError = true)
            return
        }
        val modeTitle = when (ui.sessionMode) {
            SessionMode.LOCAL -> "Repetición · Mesa Local"
            SessionMode.WIFI_HOST, SessionMode.WIFI_CLIENT -> "Repetición · Wi-Fi Local"
            SessionMode.BT_HOST, SessionMode.BT_CLIENT -> "Repetición · Bluetooth"
            SessionMode.ONLINE_CLOUD -> "Repetición · Online"
        }
        val subtitle = when {
            game.winner != null -> "Ganó ${game.winner.name} · ${localMoveHistory.size} jugadas"
            else -> "${localMoveHistory.size} jugadas registradas"
        }
        val session = MatchReplaySession(
            title = modeTitle,
            subtitle = subtitle,
            players = game.players,
            gameMode = game.gameMode,
            initialBoardState = localInitialBoardState,
            moves = localMoveHistory.toList(),
            winnerName = game.winner?.name,
            initialRotationDegrees = ui.boardRotationDegrees
        )
        openReplaySession(session, returnTo = AppScreen.GAME)
    }

    fun closeReplay() {
        soundEngine.playMenuTap()
        val target = replayReturnScreen
        _uiState.update {
            it.copy(
                screen = if (target == AppScreen.GAME && it.gameState == null) AppScreen.HOME else target,
                activeReplay = null
            )
        }
    }

    fun openAppearance() {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(screen = AppScreen.APPEARANCE, banner = null) }
    }

    fun openProfile() {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(screen = AppScreen.PROFILE, banner = null) }
    }

    fun setShowRules(show: Boolean) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(showRulesDialog = show) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(banner = null) }
    }

    fun openOnlineCloud() {
        soundEngine.playMenuTap()
        teardownNetworkSessions()
        _uiState.update {
            it.copy(
                screen = AppScreen.ONLINE_CLOUD,
                sessionMode = SessionMode.ONLINE_CLOUD,
                banner = null
            )
        }
    }

    fun openLocalSetup(vsCpu: Boolean? = null) {
        soundEngine.playMenuTap()
        teardownNetworkSessions()
        _uiState.update { state ->
            val maxBots = (state.localColorConfig.playerCount - 1).coerceAtLeast(1)
            val presetBots = when (vsCpu) {
                true -> state.localBotCount.coerceIn(1, maxBots)
                false -> 0
                null -> state.localBotCount.coerceIn(0, maxBots)
            }
            state.copy(
                screen = AppScreen.LOCAL_SETUP,
                sessionMode = SessionMode.LOCAL,
                localBotCount = presetBots,
                banner = null
            )
        }
    }

    fun openWifiLobby() {
        soundEngine.playMenuTap()
        teardownNetworkSessions()
        lastLobbyPlayerCount = 0
        val ips = wifiTransport.getLocalIpAddresses()
        _uiState.update {
            it.copy(
                screen = AppScreen.WIFI_LOBBY,
                wifiTabIsHost = true,
                wifiServerRunning = false,
                wifiClientConnected = false,
                wifiConnecting = false,
                wifiAllIps = ips,
                wifiServerIp = ips.firstOrNull().orEmpty(),
                wifiDiscoveredRooms = emptyList(),
                lobbyPlayers = emptyList(),
                lobbyActiveCorners = listOf(StarCorner.BOTTOM, StarCorner.TOP),
                banner = null
            )
        }
    }

    fun openBluetoothLobby() {
        soundEngine.playMenuTap()
        teardownNetworkSessions()
        lastLobbyPlayerCount = 0
        refreshBluetoothState()
        _uiState.update {
            it.copy(
                screen = AppScreen.BLUETOOTH_LOBBY,
                btTabIsHost = true,
                btHosting = false,
                btClientConnected = false,
                btConnecting = false,
                btScanning = false,
                btNearbyDevices = emptyList(),
                lobbyPlayers = emptyList(),
                lobbyActiveCorners = listOf(StarCorner.BOTTOM, StarCorner.TOP),
                banner = null
            )
        }
    }

    fun navigateHome() {
        soundEngine.playMenuTap()
        botTurnJob?.cancel()
        cancelLocalTurnTimer()
        cancelBlitzClockTimer()
        timeoutNoticeJob?.cancel()
        teardownNetworkSessions()
        lastLobbyPlayerCount = 0
        undoHistory.clear()
        localInitialBoardState = ""
        localMoveHistory.clear()
        _uiState.update {
            it.copy(
                screen = AppScreen.HOME,
                gameState = null,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                canUndo = false,
                matchEndedWithoutWinner = false,
                matchEndSummary = null,
                turnRemainingSeconds = null,
                blitzClocksBySlot = emptyMap(),
                timeoutNotice = null,
                roomChatMessages = emptyList(),
                isChatOpen = false,
                unreadChatCount = 0,
                canOpenCurrentMatchReplay = false,
                activeReplay = null,
                lobbyPlayers = emptyList(),
                lobbyActiveCorners = listOf(StarCorner.BOTTOM, StarCorner.TOP),
                wifiServerRunning = false,
                wifiClientConnected = false,
                btHosting = false,
                btClientConnected = false,
                banner = null
            )
        }
    }

    // --- Local Setup & Color Selection ---

    fun setLocalPlayerCount(count: Int) {
        val validCount = when (count) {
            2, 3, 4, 6 -> count
            else -> 2
        }
        _uiState.update { state ->
            state.copy(
                localColorConfig = state.localColorConfig.withPlayerCount(validCount),
                localBotCount = state.localBotCount.coerceIn(0, validCount - 1)
            )
        }
    }

    fun setLocalBotCount(botCount: Int) {
        _uiState.update { state ->
            state.copy(localBotCount = botCount.coerceIn(0, state.localPlayerCount - 1))
        }
    }

    fun selectLocalColorAxis(axis: ColorAxis) {
        _uiState.update { state ->
            state.copy(localColorConfig = state.localColorConfig.selectAxis(axis))
        }
    }

    fun selectLocalTriangleFor3(useAlternate: Boolean) {
        _uiState.update { state ->
            state.copy(localColorConfig = state.localColorConfig.selectTriangleFor3(useAlternate))
        }
    }

    fun selectLocalPlayerCorner(corner: StarCorner) {
        _uiState.update { state ->
            state.copy(localColorConfig = state.localColorConfig.selectCorner(corner))
        }
    }

    fun setLocalGameMode(mode: GameMode) {
        soundEngine.playMenuTap()
        _uiState.update { state ->
            state.copy(
                localGameMode = mode,
                localTurnTimerSeconds = if (mode == GameMode.BLITZ) 0 else state.localTurnTimerSeconds
            )
        }
    }

    fun setLocalTurnTimerSeconds(seconds: Int) {
        soundEngine.playMenuTap()
        val normalized = if (seconds == 60) 60 else 0
        _uiState.update { state ->
            if (state.localGameMode == GameMode.BLITZ) state.copy(localTurnTimerSeconds = 0)
            else state.copy(localTurnTimerSeconds = normalized)
        }
    }

    fun setLocalBlitzSeconds(seconds: Int) {
        soundEngine.playMenuTap()
        val normalized = BlitzMatchState.normalizeInitialClockSeconds(seconds)
        _uiState.update { it.copy(localBlitzSeconds = normalized) }
    }

    fun setLobbyGameMode(mode: GameMode) {
        soundEngine.playMenuTap()
        _uiState.update { it.copy(lobbyGameMode = mode) }
        if (_uiState.value.isHost) {
            hostHub?.setGameMode(mode)
        }
    }

    fun setLobbyBlitzSeconds(seconds: Int) {
        soundEngine.playMenuTap()
        val normalized = BlitzMatchState.normalizeInitialClockSeconds(seconds)
        _uiState.update { it.copy(lobbyBlitzSeconds = normalized) }
        if (_uiState.value.isHost) {
            hostHub?.setBlitzSeconds(normalized)
        }
    }

    fun startLocalMatch() {
        val state = _uiState.value
        val corners = state.localColorConfig.orderedCornersForPlayers()
        val humanCount = state.localPlayerCount - state.localBotCount
        val baseName = state.playerName.trim().ifBlank { "Jugador 1" }

        val players = corners.mapIndexed { index, corner ->
            val isBot = index >= humanCount
            val label = when {
                index == 0 -> baseName
                isBot -> "CPU ${index - humanCount + 1}"
                else -> "Jugador ${index + 1}"
            }
            PlayerInfo(
                slot = index,
                name = label,
                corner = corner,
                isHost = index == 0,
                isBot = isBot,
                avatarId = if (index == 0) state.playerAvatar.id else ""
            )
        }

        val effectiveTurnTimer = if (state.localGameMode == GameMode.BLITZ) 0 else state.localTurnTimerSeconds
        undoHistory.clear()
        currentMatchId++
        val initialGame = ChineseCheckersEngine.createInitialState(
            players = players,
            gameMode = state.localGameMode,
            turnTimerSeconds = effectiveTurnTimer,
            blitzSeconds = state.localBlitzSeconds
        )
        localInitialBoardState = ChineseCheckersEngine.encodeBoardState(initialGame.board)
        localMoveHistory.clear()
        val autoRotation = players.first().corner.autoRotationDegrees()
        soundEngine.playRoomConnected()
        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                sessionMode = SessionMode.LOCAL,
                gameState = initialGame,
                localSlot = 0,
                isHost = true,
                selectedHole = null,
                validMoves = emptyMap(),
                boardRotationDegrees = autoRotation,
                animatingMarble = null,
                canUndo = false,
                matchEndedWithoutWinner = false,
                matchEndSummary = null,
                turnRemainingSeconds = if (effectiveTurnTimer > 0) effectiveTurnTimer else null,
                blitzClocksBySlot = initialGame.blitz?.remainingSecondsBySlot.orEmpty(),
                timeoutNotice = null,
                roomChatMessages = emptyList(),
                isChatOpen = false,
                unreadChatCount = 0,
                canOpenCurrentMatchReplay = true
            )
        }
        restartLocalTurnTimer()
        restartBlitzClockTimer()
        maybeScheduleBotTurn()
    }

    // --- LAN / Bluetooth Lobby Color Selection ---

    fun selectLobbyColorAxis(axis: ColorAxis) {
        if (!_uiState.value.isHost) return
        hostHub?.selectHostAxis(axis)
    }

    fun selectLobbyTriangleFor3(useAlternate: Boolean) {
        if (!_uiState.value.isHost) return
        hostHub?.selectHostTriangleFor3(useAlternate)
    }

    fun selectLobbyCorner(corner: StarCorner) {
        val state = _uiState.value
        if (state.isHost) {
            hostHub?.selectCornerForSlot(slot = 0, targetCorner = corner, isHostRequest = true)
        } else {
            clientSession?.sendSelectCorner(corner)
        }
    }

    // --- Wi-Fi Server & Client ---

    fun selectWifiTab(isHost: Boolean) {
        if (_uiState.value.wifiTabIsHost == isHost) return
        teardownNetworkSessions()
        val ips = wifiTransport.getLocalIpAddresses()
        _uiState.update {
            it.copy(
                wifiTabIsHost = isHost,
                wifiServerRunning = false,
                wifiClientConnected = false,
                wifiConnecting = false,
                wifiAllIps = ips,
                wifiServerIp = ips.firstOrNull().orEmpty(),
                wifiDiscoveredRooms = emptyList(),
                lobbyPlayers = emptyList()
            )
        }
        if (!isHost) {
            startWifiDiscovery()
        }
    }

    fun updateManualIp(ip: String) {
        _uiState.update { it.copy(wifiManualIp = ip) }
    }

    fun updateManualPort(port: String) {
        _uiState.update { it.copy(wifiManualPort = port.filter { ch -> ch.isDigit() }.take(5)) }
    }

    fun startWifiServer() {
        teardownNetworkSessions()
        val hostName = _uiState.value.playerName.trim().ifBlank { "Anfitrión" }
        val hub = RoomHostHub(
            scope = viewModelScope,
            hostName = hostName,
            transportLabel = "Wi-Fi",
            onEvent = ::handleMultiplayerEvent,
            hostAvatarId = _uiState.value.playerAvatar.id,
            initialGameMode = _uiState.value.lobbyGameMode,
            initialBlitzSeconds = _uiState.value.lobbyBlitzSeconds
        )
        hostHub = hub

        _uiState.update {
            it.copy(
                sessionMode = SessionMode.WIFI_HOST,
                isHost = true,
                localSlot = 0
            )
        }

        wifiTransport.startServer(
            scope = viewModelScope,
            hostName = hostName,
            onClientConnected = { endpoint -> hub.attachClient(endpoint) },
            onServerStarted = { ip, port ->
                val allIps = wifiTransport.getLocalIpAddresses()
                _uiState.update {
                    it.copy(
                        wifiServerRunning = true,
                        wifiServerIp = ip,
                        wifiServerPort = port,
                        wifiAllIps = allIps
                    )
                }
                soundEngine.playRoomConnected()
                showBanner("Servidor activo en $ip:$port")
            },
            onError = { err ->
                _uiState.update { it.copy(wifiServerRunning = false) }
                showBanner(err, isError = true)
            }
        )
    }

    fun stopWifiServer() {
        teardownNetworkSessions()
        _uiState.update {
            it.copy(
                wifiServerRunning = false,
                lobbyPlayers = emptyList()
            )
        }
    }

    fun startWifiDiscovery() {
        wifiTransport.startDiscovery(
            onRoomsUpdated = { rooms ->
                _uiState.update { it.copy(wifiDiscoveredRooms = rooms) }
            },
            onError = { err ->
                showBanner(err, isError = true)
            }
        )
    }

    fun connectToWifiRoom(ip: String, port: Int) {
        val trimmedIp = ip.trim()
        if (trimmedIp.isBlank()) {
            showBanner("Ingresa la dirección IP del anfitrión.", isError = true)
            return
        }
        if (port !in 1024..65535) {
            showBanner("Puerto inválido (usa 1024 - 65535).", isError = true)
            return
        }
        teardownNetworkSessions()
        _uiState.update {
            it.copy(
                wifiConnecting = true,
                wifiClientConnected = false,
                sessionMode = SessionMode.WIFI_CLIENT,
                isHost = false
            )
        }
        val myName = _uiState.value.playerName.trim().ifBlank { "Jugador" }

        viewModelScope.launch {
            val result = wifiTransport.connectToServer(trimmedIp, port)
            result.fold(
                onSuccess = { endpoint ->
                    val session = RoomClientSession(
                        scope = viewModelScope,
                        endpoint = endpoint,
                        playerName = myName,
                        onEvent = ::handleMultiplayerEvent,
                        playerAvatarId = _uiState.value.playerAvatar.id
                    )
                    clientSession = session
                    session.start()
                    _uiState.update {
                        it.copy(
                            wifiConnecting = false,
                            wifiClientConnected = true
                        )
                    }
                    soundEngine.playRoomConnected()
                    showBanner("Conectado al servidor $trimmedIp:$port")
                },
                onFailure = { err ->
                    _uiState.update {
                        it.copy(
                            wifiConnecting = false,
                            wifiClientConnected = false
                        )
                    }
                    showBanner(
                        "No se pudo conectar a $trimmedIp:$port (${err.localizedMessage ?: "verifica la red"}).",
                        isError = true
                    )
                }
            )
        }
    }

    // --- Bluetooth Host & Client ---

    fun refreshBluetoothState() {
        val ctx = getApplication<Application>().applicationContext
        val hasPerms = BluetoothPermissionHelper.hasAllPermissions(ctx)
        val enabled = btTransport.isEnabled()
        val paired = if (hasPerms && enabled) btTransport.getPairedDevices() else emptyList()
        _uiState.update {
            it.copy(
                btSupported = btTransport.isSupported(),
                btEnabled = enabled,
                btHasPermissions = hasPerms,
                btPairedDevices = paired
            )
        }
    }

    fun selectBluetoothTab(isHost: Boolean) {
        if (_uiState.value.btTabIsHost == isHost) return
        teardownNetworkSessions()
        refreshBluetoothState()
        _uiState.update {
            it.copy(
                btTabIsHost = isHost,
                btHosting = false,
                btClientConnected = false,
                btConnecting = false,
                btScanning = false,
                btNearbyDevices = emptyList(),
                lobbyPlayers = emptyList()
            )
        }
    }

    fun startBluetoothHost() {
        refreshBluetoothState()
        if (!_uiState.value.btHasPermissions) {
            showBanner("Concede primero los permisos de Bluetooth.", isError = true)
            return
        }
        if (!_uiState.value.btEnabled) {
            showBanner("Activa el Bluetooth en tu dispositivo.", isError = true)
            return
        }
        teardownNetworkSessions()
        val hostName = _uiState.value.playerName.trim().ifBlank { "Anfitrión" }
        val hub = RoomHostHub(
            scope = viewModelScope,
            hostName = hostName,
            transportLabel = "Bluetooth",
            onEvent = ::handleMultiplayerEvent,
            hostAvatarId = _uiState.value.playerAvatar.id,
            initialGameMode = _uiState.value.lobbyGameMode,
            initialBlitzSeconds = _uiState.value.lobbyBlitzSeconds
        )
        hostHub = hub

        _uiState.update {
            it.copy(
                sessionMode = SessionMode.BT_HOST,
                isHost = true,
                localSlot = 0
            )
        }

        btTransport.startHostServer(
            scope = viewModelScope,
            onClientConnected = { endpoint -> hub.attachClient(endpoint) },
            onReady = { deviceName ->
                _uiState.update {
                    it.copy(
                        btHosting = true,
                        btHostDeviceName = deviceName
                    )
                }
                soundEngine.playRoomConnected()
                showBanner("Sala Bluetooth lista en \"$deviceName\"")
            },
            onError = { err ->
                _uiState.update { it.copy(btHosting = false) }
                showBanner(err, isError = true)
            }
        )
    }

    fun stopBluetoothHost() {
        teardownNetworkSessions()
        _uiState.update {
            it.copy(
                btHosting = false,
                lobbyPlayers = emptyList()
            )
        }
    }

    fun startBluetoothScan() {
        refreshBluetoothState()
        if (!_uiState.value.btHasPermissions || !_uiState.value.btEnabled) {
            showBanner("Verifica que el Bluetooth y sus permisos estén activos.", isError = true)
            return
        }
        _uiState.update { it.copy(btScanning = true, btNearbyDevices = emptyList()) }
        btTransport.startScan(
            onDeviceFound = { peer ->
                _uiState.update { state ->
                    if (state.btNearbyDevices.any { it.address == peer.address }) state
                    else state.copy(btNearbyDevices = state.btNearbyDevices + peer)
                }
            },
            onScanFinished = {
                _uiState.update { it.copy(btScanning = false) }
            },
            onError = { err ->
                _uiState.update { it.copy(btScanning = false) }
                showBanner(err, isError = true)
            }
        )
    }

    fun connectToBluetoothDevice(peer: BluetoothPeerDevice) {
        btTransport.stopScan()
        teardownNetworkSessions()
        _uiState.update {
            it.copy(
                btScanning = false,
                btConnecting = true,
                btClientConnected = false,
                sessionMode = SessionMode.BT_CLIENT,
                isHost = false
            )
        }
        val myName = _uiState.value.playerName.trim().ifBlank { "Jugador" }

        viewModelScope.launch {
            val result = btTransport.connectToDevice(peer.address)
            result.fold(
                onSuccess = { endpoint ->
                    val session = RoomClientSession(
                        scope = viewModelScope,
                        endpoint = endpoint,
                        playerName = myName,
                        onEvent = ::handleMultiplayerEvent,
                        playerAvatarId = _uiState.value.playerAvatar.id
                    )
                    clientSession = session
                    session.start()
                    _uiState.update {
                        it.copy(
                            btConnecting = false,
                            btClientConnected = true
                        )
                    }
                    soundEngine.playRoomConnected()
                    showBanner("Conectado por Bluetooth a ${peer.name}")
                },
                onFailure = {
                    _uiState.update {
                        it.copy(
                            btConnecting = false,
                            btClientConnected = false
                        )
                    }
                    showBanner(
                        "No se pudo conectar con ${peer.name}. Asegúrate de que abrió 'Crear sala Bluetooth'.",
                        isError = true
                    )
                }
            )
        }
    }

    // --- Multiplayer Lobby Start & Rematch ---

    fun startMultiplayerMatch() {
        hostHub?.startMatch(addBotIfSolo = false)
    }

    fun requestRematch() {
        val state = _uiState.value
        if (state.sessionMode == SessionMode.LOCAL) {
            startLocalMatch()
            return
        }
        if (state.isHost) {
            hostHub?.requestRematch()
        }
    }

    fun setChatOpen(open: Boolean) {
        _uiState.update {
            it.copy(
                isChatOpen = open,
                unreadChatCount = if (open) 0 else it.unreadChatCount
            )
        }
    }

    fun sendNetworkChatMessage(rawText: String) {
        val ui = _uiState.value
        if (ui.sessionMode == SessionMode.LOCAL) return
        val cleanText = rawText.trim().take(240)
        if (cleanText.isEmpty()) return
        val game = ui.gameState
        val me = game?.players?.firstOrNull { it.slot == ui.localSlot }
        val senderName = me?.name ?: ui.playerName.trim().ifBlank { "Jugador" }
        val senderCornerId = me?.corner?.id ?: StarCorner.BOTTOM.id
        val senderAvatarId = me?.avatarId ?: ui.playerAvatar.id

        appendLocalChatMessage(
            senderSlot = ui.localSlot,
            senderName = senderName,
            senderCornerId = senderCornerId,
            senderAvatarId = senderAvatarId,
            text = cleanText,
            countAsUnread = false
        )
        if (ui.isHost) {
            hostHub?.broadcastHostChat(senderCornerId, cleanText)
        } else {
            clientSession?.sendChatMessage(senderCornerId, cleanText)
        }
    }

    private fun appendLocalChatMessage(
        senderSlot: Int,
        senderName: String,
        senderCornerId: Int,
        senderAvatarId: String,
        text: String,
        countAsUnread: Boolean
    ) {
        val modeLabel = when (_uiState.value.sessionMode) {
            SessionMode.WIFI_HOST, SessionMode.WIFI_CLIENT -> "Wi-Fi"
            SessionMode.BT_HOST, SessionMode.BT_CLIENT -> "Bluetooth"
            else -> "Mesa"
        }
        val msg = RoomChatMessage(
            id = "local_${++localChatSeq}",
            roomCode = modeLabel,
            senderUid = "slot_$senderSlot",
            senderName = senderName.ifBlank { "Jugador" },
            senderCornerId = senderCornerId.toLong(),
            senderAvatarId = senderAvatarId,
            text = text,
            createdAt = Timestamp.now()
        )
        _uiState.update { state ->
            val updated = (state.roomChatMessages + msg).takeLast(80)
            val nextUnread = if (countAsUnread && !state.isChatOpen) state.unreadChatCount + 1 else state.unreadChatCount
            state.copy(
                roomChatMessages = updated,
                unreadChatCount = nextUnread
            )
        }
    }

    fun surrenderMatch() {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.winner != null || ui.matchEndedWithoutWinner) return
        val mySlot = if (ui.sessionMode == SessionMode.LOCAL) game.currentPlayer.slot else ui.localSlot
        val me = game.players.firstOrNull { it.slot == mySlot } ?: game.currentPlayer
        if (me.isEliminated) return
        applyMatchEnd(actorSlot = me.slot, actorName = me.name, isResign = true)

        if (ui.sessionMode != SessionMode.LOCAL) {
            if (ui.isHost) {
                hostHub?.broadcastHostEndMatch(isResign = true)
            } else {
                clientSession?.sendEndMatch(isResign = true)
            }
        }
    }

    fun terminateMatch() {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.winner != null || ui.matchEndedWithoutWinner) return
        if (ui.sessionMode != SessionMode.LOCAL && !ui.isHost) return
        val me = game.players.firstOrNull { it.slot == ui.localSlot } ?: game.players.first()
        applyMatchEnd(actorSlot = me.slot, actorName = me.name, isResign = false)

        if (ui.sessionMode != SessionMode.LOCAL && ui.isHost) {
            hostHub?.broadcastHostEndMatch(isResign = false)
        }
    }

    private fun applyMatchEnd(actorSlot: Int, actorName: String, isResign: Boolean) {
        botTurnJob?.cancel()
        val uiBefore = _uiState.value
        val game = uiBefore.gameState ?: return
        if (game.winner != null || uiBefore.matchEndedWithoutWinner) return

        if (isResign) {
            val surrenderResult = ChineseCheckersEngine.applySurrender(game, actorSlot) ?: return
            val quitter = surrenderResult.surrenderedPlayer
            val quitterName = actorName.ifBlank { quitter.name }

            if (uiBefore.sessionMode != SessionMode.LOCAL) {
                appendLocalChatMessage(
                    senderSlot = quitter.slot,
                    senderName = quitterName,
                    senderCornerId = quitter.corner.id,
                    senderAvatarId = quitter.avatarId,
                    text = "🏳️ $quitterName se rindió y se retiró de la partida.",
                    countAsUnread = true
                )
            }

            if (!surrenderResult.matchEnded) {
                val nextGame = surrenderResult.nextState
                val isLocalQuitter = uiBefore.sessionMode != SessionMode.LOCAL && quitter.slot == uiBefore.localSlot
                val keepSelected = if (!isLocalQuitter && uiBefore.selectedHole != null) {
                    val owner = nextGame.board[uiBefore.selectedHole]
                    if (owner != null && owner != quitter.corner) uiBefore.selectedHole else null
                } else {
                    null
                }
                val refreshedMoves = if (keepSelected != null) {
                    val owner = nextGame.board[keepSelected]
                    if (owner != null) ChineseCheckersEngine.getPreviewMoves(nextGame, keepSelected, owner)
                    else emptyMap()
                } else {
                    emptyMap()
                }
                _uiState.update {
                    it.copy(
                        gameState = nextGame,
                        selectedHole = keepSelected,
                        validMoves = refreshedMoves,
                        animatingMarble = null,
                        blitzClocksBySlot = nextGame.blitz?.remainingSecondsBySlot ?: it.blitzClocksBySlot
                    )
                }
                soundEngine.playMatchEnd()
                showBanner(
                    if (isLocalQuitter) {
                        "Te rendiste y te retiraste. La partida continúa con los demás jugadores."
                    } else {
                        "$quitterName se rindió y se retiró de la partida."
                    }
                )
                if (nextGame.currentTurnIndex != game.currentTurnIndex) {
                    if (uiBefore.sessionMode == SessionMode.LOCAL) {
                        restartLocalTurnTimer()
                    }
                    restartBlitzClockTimer()
                }
                maybeScheduleBotTurn()
                return
            }

            cancelLocalTurnTimer()
            cancelBlitzClockTimer()
            val winner = surrenderResult.winner
            _uiState.update {
                it.copy(
                    gameState = surrenderResult.nextState,
                    selectedHole = null,
                    validMoves = emptyMap(),
                    animatingMarble = null,
                    matchEndedWithoutWinner = winner == null,
                    matchEndSummary = "$quitterName se rindió tras ${game.moveCount} jugadas.",
                    turnRemainingSeconds = null
                )
            }
            val uiNow = _uiState.value
            val iWonByResign = winner != null && (
                (uiNow.sessionMode != SessionMode.LOCAL && winner.slot == uiNow.localSlot) ||
                    (uiNow.sessionMode == SessionMode.LOCAL && !winner.isBot)
                )
            if (iWonByResign) {
                recordMatchVictory("match_$currentMatchId")
                soundEngine.playVictory()
            } else {
                soundEngine.playMatchEnd()
            }
            showBanner("$quitterName se rindió.")
        } else {
            cancelLocalTurnTimer()
            cancelBlitzClockTimer()
            _uiState.update {
                it.copy(
                    selectedHole = null,
                    validMoves = emptyMap(),
                    matchEndedWithoutWinner = true,
                    matchEndSummary = "Partida finalizada por $actorName tras ${game.moveCount} jugadas.",
                    turnRemainingSeconds = null
                )
            }
            soundEngine.playMatchEnd()
            showBanner("Partida finalizada por $actorName.")
        }
    }

    // --- Game Interaction ---

    fun onHoleTapped(coord: HexCoord) {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.winner != null || ui.matchEndedWithoutWinner) return
        if (ui.sessionMode != SessionMode.LOCAL) {
            val localPlayer = game.players.firstOrNull { it.slot == ui.localSlot }
            if (localPlayer?.isEliminated == true) return
        }

        val activePlayer = game.currentPlayer
        val isPlayableTurn = when {
            activePlayer.isBot || activePlayer.isEliminated -> false
            ui.sessionMode == SessionMode.LOCAL -> true
            else -> activePlayer.slot == ui.localSlot
        }

        val selected = ui.selectedHole
        val destinationPath = ui.validMoves[coord]

        if (isPlayableTurn) {
            if (selected != null && destinationPath != null) {
                executeMove(
                    from = selected,
                    to = coord,
                    path = destinationPath,
                    broadcastToNetwork = ui.sessionMode != SessionMode.LOCAL
                )
                return
            }

            val tappedOwner = game.board[coord]
            if (tappedOwner == activePlayer.corner) {
                if (game.arcane?.isFrozen(coord) == true) {
                    showBanner("Esta ficha está congelada durante esta ronda.")
                    return
                }
                if (game.arcane?.doubleStepActive == true && game.arcane.doubleStepFirstMovedTo == coord) {
                    showBanner("En Paso Doble debes mover una ficha distinta.")
                    return
                }
                if (coord == selected) {
                    soundEngine.playMenuTap()
                    _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
                } else {
                    soundEngine.playPieceSelect()
                    val moves = ChineseCheckersEngine.getValidMoves(game, coord)
                    _uiState.update {
                        it.copy(
                            selectedHole = coord,
                            validMoves = moves
                        )
                    }
                }
                return
            }

            if (selected != null) {
                _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
            }
            return
        }

        // Off-turn read-only move preview: allow selecting the local player's own marbles to inspect moves
        val tappedOwner = game.board[coord]
        val canPreviewOwner = if (tappedOwner != null) {
            if (ui.sessionMode == SessionMode.LOCAL) {
                game.players.any { !it.isBot && !it.isEliminated && it.corner == tappedOwner }
            } else {
                game.players.firstOrNull { it.slot == ui.localSlot && !it.isEliminated }?.corner == tappedOwner
            }
        } else {
            false
        }

        if (canPreviewOwner && tappedOwner != null) {
            if (coord == selected) {
                soundEngine.playMenuTap()
                _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
            } else {
                soundEngine.playPieceSelect()
                val previewMoves = ChineseCheckersEngine.getPreviewMoves(game, coord, tappedOwner)
                _uiState.update {
                    it.copy(
                        selectedHole = coord,
                        validMoves = previewMoves
                    )
                }
            }
            return
        }

        if (selected != null && destinationPath != null) {
            showBanner("Es el turno de ${activePlayer.name}. Solo vista previa.")
            return
        }

        if (selected != null) {
            _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
        }
    }

    fun rotateBoardClockwise() {
        _uiState.update { state ->
            state.copy(boardRotationDegrees = (state.boardRotationDegrees + 60f) % 360f)
        }
    }

    fun castLocalArcanePower(power: ArcanePower, target: ArcanePowerTarget) {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.winner != null || ui.matchEndedWithoutWinner) return
        if (game.gameMode != GameMode.ARCANE) return
        if (game.currentPlayer.isBot || game.currentPlayer.isEliminated) return
        if (ui.sessionMode != SessionMode.LOCAL && game.currentPlayer.slot != ui.localSlot) {
            showBanner("Solo puedes usar poderes en tu turno.", isError = true)
            return
        }

        val preconditionError = ArcaneEngine.validatePowerPrecondition(game, power)
        val deterministicRandom = if (ui.sessionMode != SessionMode.LOCAL) {
            val actionIdx = (game.arcane?.actionSeq ?: 0) + 1
            kotlin.random.Random(networkMatchSeed xor (game.moveCount.toLong() * 31L + actionIdx * 997L))
        } else {
            kotlin.random.Random.Default
        }
        val castResult = ArcaneEngine.applyPower(game, power, target, random = deterministicRandom)
        if (castResult == null) {
            showBanner(preconditionError ?: "No se pudo usar este poder.", isError = true)
            return
        }
        val next = castResult.nextState

        if (ui.sessionMode == SessionMode.LOCAL) {
            undoHistory.addLast(game)
            if (undoHistory.size > 25) undoHistory.removeFirst()
        }

        _uiState.update {
            it.copy(
                gameState = next,
                selectedHole = null,
                validMoves = emptyMap(),
                canUndo = ui.sessionMode == SessionMode.LOCAL && undoHistory.isNotEmpty()
            )
        }
        logArcaneEventToChat(previous = game, next = next)
        if (ui.sessionMode != SessionMode.LOCAL) {
            if (ui.isHost) {
                hostHub?.broadcastHostArcaneCast(power, target, game.currentPlayer.slot)
            } else {
                clientSession?.sendArcaneCast(power, target)
            }
        }
        val winner = next.winner
        if (winner != null) {
            cancelLocalTurnTimer()
            cancelBlitzClockTimer()
            _uiState.update { it.copy(turnRemainingSeconds = null) }
            val iWon = if (ui.sessionMode == SessionMode.LOCAL) !winner.isBot else winner.slot == ui.localSlot
            if (iWon) {
                recordMatchVictory("match_$currentMatchId")
                soundEngine.playVictory()
            } else {
                soundEngine.playMatchEnd()
            }
        } else {
            soundEngine.playCrystalPop(2)
        }
    }

    private fun applyRemoteArcaneCast(actorSlot: Int, power: ArcanePower, target: ArcanePowerTarget) {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.winner != null || ui.matchEndedWithoutWinner) return
        if (game.gameMode != GameMode.ARCANE) return
        if (game.currentPlayer.slot != actorSlot) return

        val actionIdx = (game.arcane?.actionSeq ?: 0) + 1
        val deterministicRandom = kotlin.random.Random(
            networkMatchSeed xor (game.moveCount.toLong() * 31L + actionIdx * 997L)
        )
        val castResult = ArcaneEngine.applyPower(game, power, target, random = deterministicRandom) ?: return
        val next = castResult.nextState
        _uiState.update {
            it.copy(
                gameState = next,
                selectedHole = null,
                validMoves = emptyMap()
            )
        }
        logArcaneEventToChat(previous = game, next = next)
        val winner = next.winner
        if (winner != null) {
            val iWon = winner.slot == ui.localSlot
            if (iWon) {
                recordMatchVictory("match_$currentMatchId")
                soundEngine.playVictory()
            } else {
                soundEngine.playMatchEnd()
            }
        } else {
            soundEngine.playCrystalPop(2)
        }
    }

    private fun logArcaneEventToChat(previous: GameState?, next: GameState) {
        if (next.gameMode != GameMode.ARCANE) return
        val prevSeq = previous?.arcane?.lastEvent?.seq ?: 0
        val ev = next.arcane?.lastEvent ?: return
        if (ev.seq <= prevSeq) return
        val actor = next.players.firstOrNull { it.slot == ev.actorSlot } ?: next.currentPlayer
        appendLocalChatMessage(
            senderSlot = actor.slot,
            senderName = actor.name,
            senderCornerId = actor.corner.id,
            senderAvatarId = actor.avatarId,
            text = ev.toChatHistoryText(),
            countAsUnread = false
        )
    }

    fun undoLocalMove() {
        val ui = _uiState.value
        if (ui.sessionMode != SessionMode.LOCAL || undoHistory.isEmpty()) return
        botTurnJob?.cancel()
        val previous = undoHistory.removeLast()
        while (localMoveHistory.size > previous.moveCount && localMoveHistory.isNotEmpty()) {
            localMoveHistory.removeAt(localMoveHistory.lastIndex)
        }
        _uiState.update {
            it.copy(
                gameState = previous,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                canUndo = undoHistory.isNotEmpty(),
                blitzClocksBySlot = previous.blitz?.remainingSecondsBySlot.orEmpty()
            )
        }
        restartLocalTurnTimer()
        restartBlitzClockTimer()
    }

    private fun executeMove(
        from: HexCoord,
        to: HexCoord,
        path: List<HexCoord>?,
        broadcastToNetwork: Boolean,
        remoteRemainingClockSeconds: Int? = null
    ) {
        val ui = _uiState.value
        val current = ui.gameState ?: return
        val movingCorner = current.board[from] ?: return
        val activeSlot = current.currentPlayer.slot
        val activeRemainingBeforeMove: Int? = if (current.gameMode == GameMode.BLITZ) {
            remoteRemainingClockSeconds
                ?: ui.blitzClocksBySlot[activeSlot]
                ?: current.blitz?.remainingFor(activeSlot)
        } else {
            null
        }
        val deterministicRandom = if (ui.sessionMode != SessionMode.LOCAL) {
            kotlin.random.Random(networkMatchSeed xor ((current.moveCount.toLong() + 1L) * 1_000_003L))
        } else {
            kotlin.random.Random.Default
        }
        val next = ChineseCheckersEngine.applyMove(
            state = current,
            from = from,
            to = to,
            providedPath = path,
            random = deterministicRandom,
            activeRemainingSecondsBeforeMove = activeRemainingBeforeMove
        ) ?: return
        val appliedPath = next.lastMove?.path ?: listOf(from, to)
        val recordedMove = next.lastMove ?: GameMove(
            from = from,
            to = to,
            path = appliedPath,
            playerSlot = current.currentPlayer.slot
        )
        ReplayMoveEntry.fromGameMove(current.currentTurnIndex, recordedMove)?.let { entry ->
            if (localMoveHistory.size < 500) {
                localMoveHistory.add(entry)
            }
        }

        val wasOtherPlayerMove = current.currentPlayer.isBot ||
            (ui.sessionMode != SessionMode.LOCAL && current.currentPlayer.slot != ui.localSlot)

        if (ui.sessionMode == SessionMode.LOCAL && !current.currentPlayer.isBot) {
            undoHistory.addLast(current)
            if (undoHistory.size > 25) undoHistory.removeFirst()
        }

        val moveAnimId = ++animationSeq
        val hopCount = (appliedPath.size - 1).coerceAtLeast(1)
        val shouldAnimate = ui.animationsEnabled && appliedPath.size >= 2
        val effectiveAnimSpeed = if (current.gameMode == GameMode.BLITZ && current.currentPlayer.isBot) {
            AnimationSpeed.FAST
        } else {
            ui.animationSpeed
        }
        val estimatedAnimMs = if (shouldAnimate) effectiveAnimSpeed.totalDurationMs(hopCount) else 0L

        // Preserve and dynamically refresh any off-turn preview selection when another player moves
        val preservedSelected = if (wasOtherPlayerMove && next.winner == null) ui.selectedHole else null
        val preservedOwner = preservedSelected?.let { next.board[it] }
        val refreshedMoves = if (preservedSelected != null && preservedOwner != null) {
            ChineseCheckersEngine.getPreviewMoves(next, preservedSelected, preservedOwner)
        } else {
            emptyMap()
        }

        _uiState.update {
            it.copy(
                gameState = next,
                selectedHole = if (preservedOwner != null) preservedSelected else null,
                validMoves = refreshedMoves,
                animatingMarble = AnimatingMarble(
                    corner = movingCorner,
                    path = appliedPath,
                    moveId = moveAnimId
                ),
                canUndo = ui.sessionMode == SessionMode.LOCAL && undoHistory.isNotEmpty(),
                blitzClocksBySlot = next.blitz?.remainingSecondsBySlot ?: it.blitzClocksBySlot
            )
        }

        scheduleAnimationCleanup(moveAnimId, estimatedAnimMs)

        if (broadcastToNetwork) {
            if (ui.isHost) {
                hostHub?.broadcastHostMove(
                    from = from,
                    to = to,
                    path = appliedPath,
                    playerSlot = current.currentPlayer.slot,
                    remainingClockSeconds = activeRemainingBeforeMove
                )
            } else {
                clientSession?.sendMove(
                    from = from,
                    to = to,
                    path = appliedPath,
                    remainingClockSeconds = activeRemainingBeforeMove
                )
            }
        }

        logArcaneEventToChat(previous = current, next = next)

        if (next.winner != null) {
            cancelLocalTurnTimer()
            cancelBlitzClockTimer()
            _uiState.update { it.copy(turnRemainingSeconds = null) }
            val winner = next.winner
            val isLocalVictory = when {
                ui.sessionMode == SessionMode.LOCAL -> !winner.isBot
                else -> winner.slot == ui.localSlot
            }
            if (isLocalVictory) {
                recordMatchVictory("match_$currentMatchId")
            }
            viewModelScope.launch {
                if (estimatedAnimMs > 0L) delay((estimatedAnimMs - 140L).coerceAtLeast(120L))
                if (isLocalVictory) soundEngine.playVictory() else soundEngine.playMatchEnd()
            }
        } else {
            if (next.currentTurnIndex != current.currentTurnIndex) {
                if (ui.sessionMode == SessionMode.LOCAL) {
                    restartLocalTurnTimer()
                }
                if (next.gameMode == GameMode.BLITZ) {
                    restartBlitzClockTimer()
                }
            }
            maybeScheduleBotTurn(extraDelayMs = estimatedAnimMs)
        }
    }

    fun onBoardAnimationFinished(moveId: Int) {
        animationClearJob?.cancel()
        _uiState.update { state ->
            if (state.animatingMarble?.moveId == moveId) {
                state.copy(animatingMarble = null)
            } else state
        }
    }

    private fun scheduleAnimationCleanup(moveAnimId: Int, estimatedAnimMs: Long) {
        animationClearJob?.cancel()
        // Generous fallback timeout so the Canvas always finishes all hops cleanly on its own
        val fallbackMs = estimatedAnimMs + 950L
        animationClearJob = viewModelScope.launch {
            delay(fallbackMs)
            _uiState.update { state ->
                if (state.animatingMarble?.moveId == moveAnimId) {
                    state.copy(animatingMarble = null)
                } else state
            }
        }
    }

    private fun maybeScheduleBotTurn(extraDelayMs: Long = 0L) {
        botTurnJob?.cancel()
        val state = _uiState.value
        val game = state.gameState ?: return
        if (game.winner != null) return
        if (!game.currentPlayer.isBot || game.currentPlayer.isEliminated) return

        // In Relámpago (Blitz), bots react briskly (< 0.8s total) to keep the fast pace
        val thinkDelayMs = if (game.gameMode == GameMode.BLITZ) {
            (extraDelayMs.coerceAtMost(320L) + 260L).coerceAtMost(620L)
        } else {
            extraDelayMs + 340L
        }

        botTurnJob = viewModelScope.launch(Dispatchers.Default) {
            delay(thinkDelayMs)
            var workingState = _uiState.value.gameState ?: return@launch
            if (workingState.winner != null || !workingState.currentPlayer.isBot) return@launch

            val botPowerChoice = ChineseCheckersBot.chooseArcanePowerAction(
                state = workingState,
                difficulty = _uiState.value.cpuDifficulty
            )
            if (botPowerChoice != null) {
                val castResult = ArcaneEngine.applyPower(
                    state = workingState,
                    power = botPowerChoice.power,
                    target = botPowerChoice.target
                )
                if (castResult != null) {
                    val prevBeforeBotCast = workingState
                    val postCast = castResult.nextState
                    workingState = postCast
                    withContext(Dispatchers.Main) {
                        _uiState.update {
                            it.copy(
                                gameState = postCast,
                                selectedHole = null,
                                validMoves = emptyMap()
                            )
                        }
                        logArcaneEventToChat(previous = prevBeforeBotCast, next = postCast)
                        if (postCast.winner != null) {
                            soundEngine.playMatchEnd()
                        } else {
                            soundEngine.playCrystalPop(2)
                        }
                    }
                    if (postCast.winner != null) return@launch
                    delay(950L)
                    val refreshed = _uiState.value.gameState ?: return@launch
                    if (refreshed.winner != null || !refreshed.currentPlayer.isBot) return@launch
                    workingState = refreshed
                }
            }

            val chosen: GameMove = ChineseCheckersBot.chooseBestMove(
                state = workingState,
                difficulty = _uiState.value.cpuDifficulty
            ) ?: return@launch
            launch(Dispatchers.Main) {
                executeMove(
                    from = chosen.from,
                    to = chosen.to,
                    path = chosen.path,
                    broadcastToNetwork = false
                )
            }
        }
    }

    // --- Network Event Handler ---

    private fun handleMultiplayerEvent(event: MultiplayerEvent) {
        viewModelScope.launch(Dispatchers.Main) {
            when (event) {
                is MultiplayerEvent.LobbyChanged -> {
                    if (event.players.size > lastLobbyPlayerCount && event.players.size >= 2) {
                        soundEngine.playRoomConnected()
                    }
                    lastLobbyPlayerCount = event.players.size
                    _uiState.update {
                        it.copy(
                            lobbyPlayers = event.players,
                            lobbyActiveCorners = event.activeCorners,
                            lobbyGameMode = event.gameMode,
                            lobbyBlitzSeconds = event.blitzSeconds,
                            localSlot = event.localSlot,
                            isHost = event.isHost
                        )
                    }
                }
                is MultiplayerEvent.MatchStarted -> {
                    soundEngine.playRoomConnected()
                    startNetworkedBoard(event.players, event.gameMode, event.seed, event.blitzSeconds)
                }
                is MultiplayerEvent.MatchRematch -> {
                    soundEngine.playRoomConnected()
                    startNetworkedBoard(event.players, event.gameMode, event.seed, event.blitzSeconds)
                    showBanner("¡Nueva partida iniciada!")
                }
                is MultiplayerEvent.RemoteMoveReceived -> {
                    executeMove(
                        from = event.move.from,
                        to = event.move.to,
                        path = event.move.path.takeIf { it.size >= 2 },
                        broadcastToNetwork = false,
                        remoteRemainingClockSeconds = event.move.remainingClockSeconds
                    )
                }
                is MultiplayerEvent.BlitzTimeoutReceived -> {
                    applyBlitzClockTimeout(
                        expectedMoveCount = null,
                        expectedTurnIndex = null,
                        timedOutSlot = event.timedOutSlot,
                        broadcastToNetwork = false
                    )
                }
                is MultiplayerEvent.ArcaneCastReceived -> {
                    applyRemoteArcaneCast(
                        actorSlot = event.actorSlot,
                        power = event.power,
                        target = event.target
                    )
                }
                is MultiplayerEvent.MatchEnded -> {
                    applyMatchEnd(
                        actorSlot = event.actorSlot,
                        actorName = event.actorName,
                        isResign = event.isResign
                    )
                }
                is MultiplayerEvent.ChatMessageReceived -> {
                    appendLocalChatMessage(
                        senderSlot = event.senderSlot,
                        senderName = event.senderName,
                        senderCornerId = event.senderCornerId,
                        senderAvatarId = event.senderAvatarId,
                        text = event.text,
                        countAsUnread = true
                    )
                }
                is MultiplayerEvent.StatusBanner -> {
                    showBanner(event.message, isError = event.isError)
                }
                is MultiplayerEvent.Disconnected -> {
                    cancelBlitzClockTimer()
                    teardownNetworkSessions()
                    _uiState.update { state ->
                        val fallbackScreen = when (state.sessionMode) {
                            SessionMode.WIFI_CLIENT, SessionMode.WIFI_HOST -> AppScreen.WIFI_LOBBY
                            SessionMode.BT_CLIENT, SessionMode.BT_HOST -> AppScreen.BLUETOOTH_LOBBY
                            SessionMode.ONLINE_CLOUD -> AppScreen.ONLINE_CLOUD
                            SessionMode.LOCAL -> AppScreen.HOME
                        }
                        state.copy(
                            screen = fallbackScreen,
                            gameState = null,
                            blitzClocksBySlot = emptyMap(),
                            roomChatMessages = emptyList(),
                            isChatOpen = false,
                            unreadChatCount = 0,
                            wifiClientConnected = false,
                            wifiServerRunning = false,
                            btClientConnected = false,
                            btHosting = false,
                            lobbyPlayers = emptyList(),
                            lobbyActiveCorners = listOf(StarCorner.BOTTOM, StarCorner.TOP)
                        )
                    }
                    showBanner(event.reason, isError = true)
                }
            }
        }
    }

    private fun startNetworkedBoard(
        players: List<PlayerInfo>,
        gameMode: GameMode = GameMode.CLASSIC,
        seed: Long = 0L,
        blitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS
    ) {
        if (players.size < 2) return
        networkMatchSeed = seed
        currentMatchId++
        val localSlot = _uiState.value.localSlot
        val myPlayer = players.firstOrNull { it.slot == localSlot } ?: players.first()
        val autoRotation = myPlayer.corner.autoRotationDegrees()
        val initialGame = ChineseCheckersEngine.createInitialState(
            players = players,
            gameMode = gameMode,
            turnTimerSeconds = 0,
            blitzSeconds = blitzSeconds,
            random = kotlin.random.Random(seed)
        )
        localInitialBoardState = ChineseCheckersEngine.encodeBoardState(initialGame.board)
        localMoveHistory.clear()

        _uiState.update {
            it.copy(
                screen = AppScreen.GAME,
                gameState = initialGame,
                selectedHole = null,
                validMoves = emptyMap(),
                boardRotationDegrees = autoRotation,
                animatingMarble = null,
                canUndo = false,
                matchEndedWithoutWinner = false,
                matchEndSummary = null,
                turnRemainingSeconds = null,
                blitzClocksBySlot = initialGame.blitz?.remainingSecondsBySlot.orEmpty(),
                timeoutNotice = null,
                roomChatMessages = emptyList(),
                isChatOpen = false,
                unreadChatCount = 0,
                canOpenCurrentMatchReplay = true
            )
        }
        restartBlitzClockTimer()
    }

    private fun restartLocalTurnTimer() {
        cancelLocalTurnTimer()
        val ui = _uiState.value
        val game = ui.gameState
        if (
            ui.sessionMode != SessionMode.LOCAL ||
            game == null ||
            game.gameMode == GameMode.BLITZ ||
            game.winner != null ||
            ui.matchEndedWithoutWinner ||
            game.turnTimerSeconds <= 0
        ) {
            _uiState.update { if (it.turnRemainingSeconds != null) it.copy(turnRemainingSeconds = null) else it }
            return
        }

        val totalSec = game.turnTimerSeconds
        val expectedMoveCount = game.moveCount
        val expectedTurnIndex = game.currentTurnIndex
        _uiState.update { it.copy(turnRemainingSeconds = totalSec) }

        turnTimerJob = viewModelScope.launch {
            val deadlineMs = System.currentTimeMillis() + totalSec * 1000L
            while (true) {
                val remMs = deadlineMs - System.currentTimeMillis()
                val remSec = kotlin.math.ceil(remMs / 1000.0).toInt().coerceIn(0, totalSec)
                _uiState.update { state ->
                    if (state.turnRemainingSeconds != remSec) state.copy(turnRemainingSeconds = remSec) else state
                }
                if (remMs <= 0L) {
                    handleLocalTurnTimeout(expectedMoveCount, expectedTurnIndex)
                    break
                }
                delay(200L)
            }
        }
    }

    private fun handleLocalTurnTimeout(expectedMoveCount: Int, expectedTurnIndex: Int) {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (ui.sessionMode != SessionMode.LOCAL || game.winner != null || ui.matchEndedWithoutWinner) return
        if (game.moveCount != expectedMoveCount || game.currentTurnIndex != expectedTurnIndex) return

        val timedOutName = game.currentPlayer.name
        val nextGame = ChineseCheckersEngine.applyTurnTimeout(game) ?: return
        botTurnJob?.cancel()
        _uiState.update {
            it.copy(
                gameState = nextGame,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null
            )
        }
        soundEngine.playMatchEnd()
        showTimeoutNotice("Tiempo agotado · Turno de $timedOutName saltado")
        restartLocalTurnTimer()
        maybeScheduleBotTurn()
    }

    private fun cancelLocalTurnTimer() {
        turnTimerJob?.cancel()
        turnTimerJob = null
    }

    private fun restartBlitzClockTimer() {
        cancelBlitzClockTimer()
        val ui = _uiState.value
        val game = ui.gameState
        if (
            game == null ||
            game.gameMode != GameMode.BLITZ ||
            game.winner != null ||
            ui.matchEndedWithoutWinner
        ) {
            return
        }
        val blitz = game.blitz ?: BlitzMatchState.createInitial(game.players)
        val activeSlot = game.currentPlayer.slot
        val startSec = blitz.remainingFor(activeSlot)
        val expectedMoveCount = game.moveCount
        val expectedTurnIndex = game.currentTurnIndex

        _uiState.update { state ->
            state.copy(blitzClocksBySlot = blitz.remainingSecondsBySlot)
        }

        if (startSec <= 0) {
            val shouldAct = ui.sessionMode == SessionMode.LOCAL ||
                activeSlot == ui.localSlot ||
                ui.isHost
            if (shouldAct) {
                applyBlitzClockTimeout(
                    expectedMoveCount = expectedMoveCount,
                    expectedTurnIndex = expectedTurnIndex,
                    timedOutSlot = activeSlot,
                    broadcastToNetwork = ui.sessionMode != SessionMode.LOCAL
                )
            }
            return
        }

        blitzClockJob = viewModelScope.launch {
            val deadlineMs = System.currentTimeMillis() + startSec * 1000L
            while (true) {
                val remMs = deadlineMs - System.currentTimeMillis()
                val remSec = kotlin.math.ceil(remMs / 1000.0).toInt().coerceIn(0, startSec)
                _uiState.update { state ->
                    if (state.blitzClocksBySlot[activeSlot] != remSec) {
                        state.copy(blitzClocksBySlot = state.blitzClocksBySlot + (activeSlot to remSec))
                    } else {
                        state
                    }
                }
                if (remMs <= 0L) {
                    val currentUi = _uiState.value
                    when {
                        currentUi.sessionMode == SessionMode.LOCAL -> {
                            applyBlitzClockTimeout(
                                expectedMoveCount = expectedMoveCount,
                                expectedTurnIndex = expectedTurnIndex,
                                timedOutSlot = activeSlot,
                                broadcastToNetwork = false
                            )
                        }
                        activeSlot == currentUi.localSlot -> {
                            applyBlitzClockTimeout(
                                expectedMoveCount = expectedMoveCount,
                                expectedTurnIndex = expectedTurnIndex,
                                timedOutSlot = activeSlot,
                                broadcastToNetwork = true
                            )
                        }
                        currentUi.isHost -> {
                            // Host failover if a remote peer froze at 00:00
                            delay(1_500L)
                            applyBlitzClockTimeout(
                                expectedMoveCount = expectedMoveCount,
                                expectedTurnIndex = expectedTurnIndex,
                                timedOutSlot = activeSlot,
                                broadcastToNetwork = true
                            )
                        }
                    }
                    break
                }
                delay(200L)
            }
        }
    }

    private fun applyBlitzClockTimeout(
        expectedMoveCount: Int?,
        expectedTurnIndex: Int?,
        timedOutSlot: Int,
        broadcastToNetwork: Boolean
    ) {
        val ui = _uiState.value
        val game = ui.gameState ?: return
        if (game.gameMode != GameMode.BLITZ || game.winner != null || ui.matchEndedWithoutWinner) return
        if (expectedMoveCount != null && game.moveCount != expectedMoveCount) return
        if (expectedTurnIndex != null && game.currentTurnIndex != expectedTurnIndex) return

        val res = ChineseCheckersEngine.applyBlitzTimeout(game, timedOutSlot) ?: return
        botTurnJob?.cancel()

        if (broadcastToNetwork && ui.sessionMode != SessionMode.LOCAL) {
            if (ui.isHost) {
                hostHub?.broadcastHostBlitzTimeout(timedOutSlot, res.timedOutPlayer.name)
            } else {
                clientSession?.sendBlitzTimeout(timedOutSlot, res.timedOutPlayer.name)
            }
        }

        if (ui.sessionMode != SessionMode.LOCAL) {
            val chatText = if (res.matchEnded) {
                "⏱️ ${res.timedOutPlayer.name} se quedó sin tiempo. ¡${res.winner?.name ?: "Rival"} gana por tiempo!"
            } else {
                val stoneMsg = if (res.convertedStoneCount > 0) {
                    " (${res.convertedStoneCount} piedra(s) neutrales en el centro)"
                } else {
                    ""
                }
                "⏱️ ${res.timedOutPlayer.name} se quedó sin tiempo y fue eliminado$stoneMsg."
            }
            appendLocalChatMessage(
                senderSlot = res.timedOutPlayer.slot,
                senderName = res.timedOutPlayer.name,
                senderCornerId = res.timedOutPlayer.corner.id,
                senderAvatarId = res.timedOutPlayer.avatarId,
                text = chatText,
                countAsUnread = true
            )
        }

        val nextGame = res.nextState
        if (res.matchEnded) {
            cancelBlitzClockTimer()
            val winner = res.winner
            _uiState.update {
                it.copy(
                    gameState = nextGame,
                    selectedHole = null,
                    validMoves = emptyMap(),
                    animatingMarble = null,
                    blitzClocksBySlot = nextGame.blitz?.remainingSecondsBySlot.orEmpty(),
                    matchEndedWithoutWinner = winner == null,
                    matchEndSummary = "${res.timedOutPlayer.name} agotó su reloj · ¡Victoria por tiempo!"
                )
            }
            val iWon = winner != null && (
                (ui.sessionMode == SessionMode.LOCAL && !winner.isBot) ||
                    (ui.sessionMode != SessionMode.LOCAL && winner.slot == ui.localSlot)
                )
            if (iWon) {
                recordMatchVictory("match_$currentMatchId")
                soundEngine.playVictory()
            } else {
                soundEngine.playMatchEnd()
            }
            showTimeoutNotice("⏱️ ${res.timedOutPlayer.name} se quedó sin tiempo")
            return
        }

        _uiState.update {
            it.copy(
                gameState = nextGame,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                blitzClocksBySlot = nextGame.blitz?.remainingSecondsBySlot.orEmpty()
            )
        }
        soundEngine.playMatchEnd()
        val stoneDetail = if (res.convertedStoneCount > 0) {
            " · ${res.convertedStoneCount} piedra(s) en el centro"
        } else {
            ""
        }
        showTimeoutNotice("⏱️ Tiempo agotado · ${res.timedOutPlayer.name} eliminado$stoneDetail")
        restartBlitzClockTimer()
        maybeScheduleBotTurn()
    }

    private fun cancelBlitzClockTimer() {
        blitzClockJob?.cancel()
        blitzClockJob = null
    }

    private fun showTimeoutNotice(text: String) {
        timeoutNoticeJob?.cancel()
        _uiState.update { it.copy(timeoutNotice = text) }
        timeoutNoticeJob = viewModelScope.launch {
            delay(3_200L)
            _uiState.update { state ->
                if (state.timeoutNotice == text) state.copy(timeoutNotice = null) else state
            }
        }
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        bannerClearJob?.cancel()
        _uiState.update { it.copy(banner = BannerMessage(message, isError)) }
        bannerClearJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { state ->
                if (state.banner?.text == message) state.copy(banner = null) else state
            }
        }
    }

    private fun teardownNetworkSessions() {
        hostHub?.closeAll()
        hostHub = null
        clientSession?.close()
        clientSession = null
        wifiTransport.stopServer()
        wifiTransport.stopDiscovery()
        btTransport.stopHostServer()
        btTransport.stopScan()
    }

    override fun onCleared() {
        super.onCleared()
        botTurnJob?.cancel()
        cancelLocalTurnTimer()
        cancelBlitzClockTimer()
        timeoutNoticeJob?.cancel()
        teardownNetworkSessions()
        soundEngine.release()
    }
}
