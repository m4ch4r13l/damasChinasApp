package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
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
import com.example.game.HexCoord
import com.example.game.StarCorner
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomRepository
import com.example.online.OnlineRoomStatus
import com.example.online.RoomChatMessage
import com.example.online.friendlyFirestoreErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

sealed interface OnlineListUiState {
    data object Loading : OnlineListUiState
    data class Success(val rooms: List<OnlineRoom>) : OnlineListUiState
    data class Error(val message: String) : OnlineListUiState
}

sealed interface HostRoomAlert {
    data class PlayerJoined(
        val roomCode: String,
        val playerName: String,
        val playerCount: Int,
        val maxPlayers: Int,
        val isRoomFull: Boolean
    ) : HostRoomAlert

    data class PlayerReady(
        val roomCode: String,
        val playerName: String,
        val readyGuests: Int,
        val totalGuests: Int,
        val allReady: Boolean
    ) : HostRoomAlert

    data class NewChatMessage(
        val roomCode: String,
        val senderName: String,
        val text: String,
        val inForeground: Boolean
    ) : HostRoomAlert

    data class YourTurn(
        val roomCode: String,
        val previousPlayerName: String?,
        val moveCount: Long
    ) : HostRoomAlert
}

enum class OnlineLobbyTab {
    PUBLIC_ROOMS,
    CREATE,
    JOIN_CODE
}

data class OnlineFeatureUiState(
    val lobbyTab: OnlineLobbyTab = OnlineLobbyTab.PUBLIC_ROOMS,
    val createIsPublic: Boolean = false,
    val createGameMode: GameMode = GameMode.CLASSIC,
    val createTurnTimerSeconds: Int = 0,
    val createBlitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS,
    val publicFilterPlayers: Int? = null,
    val publicFilterGameMode: GameMode? = null,
    val createColorConfig: BoardColorConfig = BoardColorConfig(playerCount = 2),
    val createBotCount: Int = 0,
    val createCpuDifficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
    val joinCodeInput: String = "",
    val activeRoomCode: String? = null,
    val activeRoom: OnlineRoom? = null,
    val isBusy: Boolean = false,
    val isRefreshingMyRooms: Boolean = false,
    val isRefreshingPublicRooms: Boolean = false,
    val isSubmittingMove: Boolean = false,
    val selectedHole: HexCoord? = null,
    val validMoves: Map<HexCoord, List<HexCoord>> = emptyMap(),
    val boardRotationDegrees: Float = 0f,
    val hasAutoRotatedForRoom: String? = null,
    val animatingMarble: AnimatingMarble? = null,
    val turnRemainingSeconds: Int? = null,
    val blitzClocksBySlot: Map<Int, Int> = emptyMap(),
    val timeoutNotice: String? = null,
    val chatMessages: List<RoomChatMessage> = emptyList(),
    val isChatOpen: Boolean = false,
    val isSendingChat: Boolean = false,
    val unreadChatCount: Int = 0,
    val banner: BannerMessage? = null
) {
    val selectedMaxPlayers: Int
        get() = createColorConfig.playerCount
}

@OptIn(ExperimentalCoroutinesApi::class)
class OnlineRoomViewModel(
    private val repository: OnlineRoomRepository,
    val currentUserId: String,
    private val defaultDisplayName: String
) : ViewModel() {

    private val _uiState = MutableStateFlow(OnlineFeatureUiState())
    val uiState: StateFlow<OnlineFeatureUiState> = _uiState.asStateFlow()

    private val _hostAlerts = MutableSharedFlow<HostRoomAlert>(extraBufferCapacity = 16)
    val hostAlerts: SharedFlow<HostRoomAlert> = _hostAlerts.asSharedFlow()

    private data class HostedRoomBaseline(
        val memberUids: Set<String>,
        val readyUids: Set<String>
    )

    private data class TurnBaseline(
        val status: OnlineRoomStatus,
        val moveCount: Long,
        val currentTurnUid: String
    )

    private val activeRoomCodeFlow = MutableStateFlow<String?>(null)
    private var bannerJob: Job? = null
    private var animJob: Job? = null
    private var presenceHeartbeatJob: Job? = null
    private var onlineBotTurnJob: Job? = null
    private var scheduledBotTurnKey: String? = null
    private var failedBotTurnKey: String? = null
    private var failedBotTurnAttempts: Int = 0
    private val backgroundBotJobs = mutableMapOf<String, Job>()
    private var hasUserChangedCreateDifficulty: Boolean = false
    private var isAppInForeground: Boolean = true
    private var heartbeatRoomCode: String? = null
    private var lastObservedMoveCount: Long = -1L
    private var animSeq = 0
    private val hostedRoomBaselines = mutableMapOf<String, HostedRoomBaseline>()
    private val turnBaselines = mutableMapOf<String, TurnBaseline>()
    private var chatBaselineRoomCode: String? = null
    private val knownChatMessageIds = mutableSetOf<String>()
    private var surrenderedBaselineRoomCode: String? = null
    private val knownSurrenderedUids = mutableSetOf<String>()
    private var onlineTurnTimerJob: Job? = null
    private var timeoutNoticeJob: Job? = null
    private var timeoutBaselineRoomCode: String? = null
    private var lastObservedTimeoutCount: Long = 0L
    private var submittedTimeoutKey: String? = null
    private var localTurnFallbackKey: String? = null
    private var localTurnStartedFallbackMs: Long = 0L

    private val _myRoomsState = MutableStateFlow<OnlineListUiState>(OnlineListUiState.Loading)
    val myRoomsState: StateFlow<OnlineListUiState> = _myRoomsState.asStateFlow()

    private val _publicRoomsState = MutableStateFlow<OnlineListUiState>(OnlineListUiState.Loading)
    val publicRoomsState: StateFlow<OnlineListUiState> = _publicRoomsState.asStateFlow()

    private var refreshMyRoomsJob: Job? = null
    private var refreshPublicRoomsJob: Job? = null
    private var expiredCleanupJob: Job? = null

    init {
        refreshMyRooms(showLoadingIfEmpty = true)
        refreshPublicRooms(showLoadingIfEmpty = true)
        runSilentExpiredRoomsCleanup()

        viewModelScope.launch {
            activeRoomCodeFlow
                .flatMapLatest { code ->
                    if (code.isNullOrBlank()) {
                        flowOf(Result.success<OnlineRoom?>(null))
                    } else {
                        repository.observeRoom(code)
                            .map { Result.success(it) }
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                val rootError = firestoreError ?: error
                                Log.w(TAG, "Error observing room $code", rootError)
                                emit(Result.failure(rootError))
                            }
                    }
                }
                .collect { result ->
                    result.fold(
                        onSuccess = { room -> handleRoomSnapshot(room) },
                        onFailure = { error ->
                            showBanner(
                                friendlyFirestoreErrorMessage(error, "Se perdió la sincronización de la sala."),
                                isError = true
                            )
                        }
                    )
                }
        }

        viewModelScope.launch {
            activeRoomCodeFlow
                .flatMapLatest { code ->
                    if (code.isNullOrBlank()) {
                        flowOf<Pair<String?, List<RoomChatMessage>>>(null to emptyList())
                    } else {
                        repository.observeChatMessages(code)
                            .map<List<RoomChatMessage>, Pair<String?, List<RoomChatMessage>>> { code to it }
                            .catch { error ->
                                val firestoreError = generateSequence(error) { it.cause }
                                    .filterIsInstance<FirebaseFirestoreException>()
                                    .firstOrNull()
                                if (firestoreError == null && error is CancellationException) throw error
                                Log.w(TAG, "Error observing chat messages for $code", firestoreError ?: error)
                                emit(code to emptyList())
                            }
                    }
                }
                .collect { (code, messages) ->
                    handleChatSnapshot(code, messages)
                }
        }
    }

    fun refreshMyRooms(showLoadingIfEmpty: Boolean = false) {
        if (refreshMyRoomsJob?.isActive == true) return
        if (showLoadingIfEmpty && _myRoomsState.value !is OnlineListUiState.Success) {
            _myRoomsState.value = OnlineListUiState.Loading
        }
        _uiState.update { it.copy(isRefreshingMyRooms = true) }
        refreshMyRoomsJob = viewModelScope.launch {
            val result = repository.fetchMyRoomsOnce(currentUserId)
            _uiState.update { it.copy(isRefreshingMyRooms = false) }
            result.fold(
                onSuccess = { rooms ->
                    inspectRoomsForAlertsAndBots(rooms)
                    _myRoomsState.value = OnlineListUiState.Success(rooms)
                },
                onFailure = { error ->
                    Log.w(TAG, "Error fetching my online rooms", error)
                    _myRoomsState.value = OnlineListUiState.Error(
                        friendlyFirestoreErrorMessage(error, "No se pudieron cargar tus salas online.")
                    )
                }
            )
        }
    }

    fun refreshPublicRooms(showLoadingIfEmpty: Boolean = false) {
        if (refreshPublicRoomsJob?.isActive == true) return
        if (showLoadingIfEmpty && _publicRoomsState.value !is OnlineListUiState.Success) {
            _publicRoomsState.value = OnlineListUiState.Loading
        }
        _uiState.update { it.copy(isRefreshingPublicRooms = true) }
        refreshPublicRoomsJob = viewModelScope.launch {
            val result = repository.fetchPublicWaitingRooms()
            _uiState.update { it.copy(isRefreshingPublicRooms = false) }
            result.fold(
                onSuccess = { rooms ->
                    _publicRoomsState.value = OnlineListUiState.Success(rooms)
                },
                onFailure = { error ->
                    Log.w(TAG, "Error fetching public online rooms", error)
                    _publicRoomsState.value = OnlineListUiState.Error(
                        friendlyFirestoreErrorMessage(error, "No se pudieron cargar las salas públicas.")
                    )
                }
            )
        }
    }

    /**
     * Runs a silent background cleanup of expired rooms hosted by the signed-in user
     * (Spark Plan TTL replacement). Refreshes lobby lists only if any rooms were removed.
     */
    fun runSilentExpiredRoomsCleanup() {
        if (expiredCleanupJob?.isActive == true) return
        expiredCleanupJob = viewModelScope.launch(Dispatchers.IO) {
            val result = repository.cleanupExpiredHostedRooms(currentUserId)
            val deletedCount = result.getOrDefault(0)
            if (deletedCount > 0) {
                Log.d(TAG, "Silently cleaned up $deletedCount expired hosted room(s).")
                withContext(Dispatchers.Main) {
                    refreshMyRooms(showLoadingIfEmpty = false)
                    refreshPublicRooms(showLoadingIfEmpty = false)
                }
            }
        }
    }

    private fun inspectRoomsForAlertsAndBots(rooms: List<OnlineRoom>) {
        val activeWaitingCodes = mutableSetOf<String>()
        val activePlayingCodes = mutableSetOf<String>()
        val currentActiveCode = _uiState.value.activeRoomCode

        rooms.forEach { room ->
            evaluateTurnAlert(room)
            if (room.hostUid == currentUserId && room.parsedStatus == OnlineRoomStatus.WAITING) {
                activeWaitingCodes.add(room.roomCode)
                evaluateHostedWaitingRoom(room)
            }
            if (room.parsedStatus == OnlineRoomStatus.PLAYING) {
                activePlayingCodes.add(room.roomCode)
                if (room.roomCode != currentActiveCode && room.isCurrentTurnBot) {
                    maybeScheduleBackgroundBotTurn(room)
                } else if (!room.isCurrentTurnBot || room.roomCode == currentActiveCode) {
                    backgroundBotJobs.remove(room.roomCode)?.cancel()
                }
            }
        }
        hostedRoomBaselines.keys.retainAll(activeWaitingCodes)
        turnBaselines.keys.retainAll(activeWaitingCodes + activePlayingCodes)
        val staleBgCodes = backgroundBotJobs.keys.filter { it !in activePlayingCodes }
        staleBgCodes.forEach { code -> backgroundBotJobs.remove(code)?.cancel() }
    }

    private fun evaluateTurnAlert(room: OnlineRoom) {
        val status = room.parsedStatus
        val prev = turnBaselines[room.roomCode]
        turnBaselines[room.roomCode] = TurnBaseline(status, room.moveCount, room.currentTurnUid)

        if (status != OnlineRoomStatus.PLAYING) return
        if (room.currentTurnUid != currentUserId) return

        // Avoid firing on the initial cold load of an already-existing room,
        // UNLESS the match just transitioned from WAITING -> PLAYING or moveCount increased.
        val isNewTurnForMe = when {
            prev == null -> false
            prev.status == OnlineRoomStatus.WAITING -> true
            prev.moveCount != room.moveCount -> true
            prev.currentTurnUid != currentUserId -> true
            else -> false
        }
        if (!isNewTurnForMe) return

        val viewingThisRoomInForeground = isAppInForeground && _uiState.value.activeRoomCode == room.roomCode
        if (viewingThisRoomInForeground) return

        val prevSlot = (room.lastMove?.get("playerSlot") as? Number)?.toInt()
        val prevName = prevSlot?.let { slot ->
            room.parsedPlayers.firstOrNull { it.slot.toInt() == slot }?.name
        }
        _hostAlerts.tryEmit(
            HostRoomAlert.YourTurn(
                roomCode = room.roomCode,
                previousPlayerName = prevName,
                moveCount = room.moveCount
            )
        )
        if (isAppInForeground) {
            showBanner("¡Es tu turno en la sala ${room.roomCode}!")
        }
    }

    private fun maybeScheduleBackgroundBotTurn(room: OnlineRoom) {
        if (currentUserId !in room.memberUids || room.isMemberEliminated(currentUserId) || !room.isCurrentTurnBot) return
        val key = "${room.roomCode}:${room.moveCount}:${room.currentTurnUid}"
        if (backgroundBotJobs[room.roomCode]?.isActive == true) return
        val delayMs = computeBotFailoverDelayMs(room, isInsideActiveRoom = false)
        backgroundBotJobs[room.roomCode] = viewModelScope.launch {
            delay(delayMs)
            val currentRooms = (myRoomsState.value as? OnlineListUiState.Success)?.rooms.orEmpty()
            val latest = currentRooms.firstOrNull { it.roomCode == room.roomCode } ?: return@launch
            if (
                latest.parsedStatus != OnlineRoomStatus.PLAYING ||
                latest.moveCount != room.moveCount ||
                latest.currentTurnUid != room.currentTurnUid ||
                latest.isMemberEliminated(currentUserId) ||
                !latest.isCurrentTurnBot
            ) {
                return@launch
            }
            withContext(Dispatchers.Default) {
                repository.tryAdvanceSingleBotTurn(latest)
            }
            backgroundBotJobs.remove(room.roomCode)
            Log.d(TAG, "Background bot failover executed for $key")
        }
    }

    private fun computeBotFailoverDelayMs(room: OnlineRoom, isInsideActiveRoom: Boolean): Long {
        val baseOffset = if (isInsideActiveRoom) 0L else 1_200L
        val thinkBase = if (room.parsedGameMode == GameMode.BLITZ) 320L else ONLINE_BOT_THINK_DELAY_MS
        if (room.hostUid == currentUserId) {
            return thinkBase + baseOffset
        }
        val hostOnline = room.isMemberOnline(room.hostUid)
        val guestOrder = room.guestUids.indexOf(currentUserId).coerceAtLeast(0)
        return if (!hostOnline) {
            // Host is offline or closed the app -> guest takes over promptly!
            (if (room.parsedGameMode == GameMode.BLITZ) 550L else 900L) + (guestOrder * 450L) + baseOffset
        } else {
            // Host appears online -> give host a short lead window, then fail over automatically if host closed the app.
            (if (room.parsedGameMode == GameMode.BLITZ) 1_600L else 2_400L) + (guestOrder * 500L) + baseOffset
        }
    }

    private fun evaluateHostedWaitingRoom(room: OnlineRoom) {
        if (room.hostUid != currentUserId || room.parsedStatus != OnlineRoomStatus.WAITING) return
        val currentMembers = room.memberUids.toSet()
        val currentReady = room.guestUids.filter { room.isMemberReady(it) }.toSet()
        val previous = hostedRoomBaselines[room.roomCode]
        hostedRoomBaselines[room.roomCode] = HostedRoomBaseline(currentMembers, currentReady)

        if (previous == null) return

        val joinedUids = currentMembers - previous.memberUids - currentUserId
        if (joinedUids.isNotEmpty()) {
            val playersByUid = room.parsedPlayers.associateBy { it.uid }
            joinedUids.forEach { joinedUid ->
                val name = playersByUid[joinedUid]?.name?.ifBlank { "Un jugador" } ?: "Un jugador"
                val count = room.totalPlayerCount
                val max = room.maxPlayers.toInt()
                val full = room.isRoomFull
                _hostAlerts.tryEmit(
                    HostRoomAlert.PlayerJoined(
                        roomCode = room.roomCode,
                        playerName = name,
                        playerCount = count,
                        maxPlayers = max,
                        isRoomFull = full
                    )
                )
                val msg = if (full) {
                    "¡$name se unió! Sala ${room.roomCode} llena ($count/$max) y lista."
                } else {
                    "¡$name se unió a la sala ${room.roomCode} ($count/$max)!"
                }
                showBanner(msg)
            }
        }

        val newlyReadyUids = currentReady - previous.readyUids
        if (newlyReadyUids.isNotEmpty()) {
            val playersByUid = room.parsedPlayers.associateBy { it.uid }
            val lastUid = newlyReadyUids.last()
            val name = playersByUid[lastUid]?.name?.ifBlank { "Un jugador" } ?: "Un jugador"
            val readyGuests = room.readyGuestCount
            val totalGuests = room.guestUids.size
            val allReady = room.isReadyToStart
            _hostAlerts.tryEmit(
                HostRoomAlert.PlayerReady(
                    roomCode = room.roomCode,
                    playerName = name,
                    readyGuests = readyGuests,
                    totalGuests = totalGuests,
                    allReady = allReady
                )
            )
            val msg = if (allReady) {
                "¡Sala ${room.roomCode} lista para jugar! Todos los jugadores están listos."
            } else {
                "$name marcó Listo para jugar ($readyGuests/$totalGuests)."
            }
            showBanner(msg)
        }
    }

    private fun handleChatSnapshot(code: String?, messages: List<RoomChatMessage>) {
        if (code.isNullOrBlank()) {
            chatBaselineRoomCode = null
            knownChatMessageIds.clear()
            _uiState.update {
                it.copy(
                    chatMessages = emptyList(),
                    isChatOpen = false,
                    unreadChatCount = 0
                )
            }
            return
        }

        val isInitialForRoom = chatBaselineRoomCode != code
        if (isInitialForRoom) {
            chatBaselineRoomCode = code
            knownChatMessageIds.clear()
            messages.forEach { msg -> if (msg.id.isNotBlank()) knownChatMessageIds.add(msg.id) }
            _uiState.update { it.copy(chatMessages = messages, unreadChatCount = 0) }
            return
        }

        val incomingNew = messages.filter { msg ->
            msg.id.isNotBlank() && knownChatMessageIds.add(msg.id)
        }
        val incomingFromOthers = incomingNew.filter { msg ->
            msg.senderUid != currentUserId && !isArcaneLogText(msg.text)
        }

        val chatOpen = _uiState.value.isChatOpen
        _uiState.update { state ->
            state.copy(
                chatMessages = messages,
                unreadChatCount = if (chatOpen) 0 else state.unreadChatCount + incomingFromOthers.size
            )
        }

        val newest = incomingFromOthers.lastOrNull()
        if (newest != null && (!chatOpen || !isAppInForeground)) {
            _hostAlerts.tryEmit(
                HostRoomAlert.NewChatMessage(
                    roomCode = code,
                    senderName = newest.senderName.ifBlank { "Jugador" },
                    text = newest.text,
                    inForeground = isAppInForeground
                )
            )
        }
    }

    private fun isArcaneLogText(text: String): Boolean {
        return text.startsWith("✨ ") || text.startsWith("🔮 ") || text.startsWith("🛡️ ")
    }

    private fun handleRoomSnapshot(room: OnlineRoom?) {
        val currentCode = _uiState.value.activeRoomCode
        if (currentCode != null && room == null) {
            stopPresenceHeartbeat()
            cancelOnlineBotTurn()
            cancelOnlineTurnTimer()
            activeRoomCodeFlow.value = null
            lastObservedMoveCount = -1L
            surrenderedBaselineRoomCode = null
            knownSurrenderedUids.clear()
            timeoutBaselineRoomCode = null
            lastObservedTimeoutCount = 0L
            submittedTimeoutKey = null
            _uiState.update {
                it.copy(
                    activeRoomCode = null,
                    activeRoom = null,
                    selectedHole = null,
                    validMoves = emptyMap(),
                    animatingMarble = null,
                    turnRemainingSeconds = null,
                    blitzClocksBySlot = emptyMap()
                )
            }
            showBanner("El anfitrión cerró la sala.")
            refreshMyRooms()
            refreshPublicRooms()
            return
        }

        if (room == null) {
            stopPresenceHeartbeat()
            cancelOnlineBotTurn()
            cancelOnlineTurnTimer()
            surrenderedBaselineRoomCode = null
            knownSurrenderedUids.clear()
            timeoutBaselineRoomCode = null
            lastObservedTimeoutCount = 0L
            submittedTimeoutKey = null
            _uiState.update { it.copy(activeRoom = null, turnRemainingSeconds = null, blitzClocksBySlot = emptyMap()) }
            return
        }

        if (timeoutBaselineRoomCode != room.roomCode) {
            timeoutBaselineRoomCode = room.roomCode
            lastObservedTimeoutCount = room.timeoutCount
        } else if (room.timeoutCount > lastObservedTimeoutCount) {
            lastObservedTimeoutCount = room.timeoutCount
            val who = room.lastTimeoutName?.takeIf { it.isNotBlank() }
            val notice = if (room.parsedGameMode == GameMode.BLITZ) {
                if (who != null) "⏱️ Tiempo agotado · $who eliminado"
                else "⏱️ Tiempo agotado"
            } else {
                if (who != null) "Tiempo agotado · Turno de $who saltado"
                else "Tiempo agotado · Turno saltado"
            }
            showTimeoutNotice(notice)
        }

        if (surrenderedBaselineRoomCode != room.roomCode) {
            surrenderedBaselineRoomCode = room.roomCode
            knownSurrenderedUids.clear()
            knownSurrenderedUids.addAll(room.surrenderedUids)
        } else {
            val newlySurrendered = room.surrenderedUids.filter { knownSurrenderedUids.add(it) }
            if (room.parsedStatus == OnlineRoomStatus.PLAYING && newlySurrendered.isNotEmpty()) {
                val otherUid = newlySurrendered.lastOrNull { it != currentUserId }
                if (otherUid != null) {
                    val quitterName = room.parsedPlayers
                        .firstOrNull { it.uid == otherUid }
                        ?.name
                        ?.ifBlank { "Un jugador" }
                        ?: "Un jugador"
                    showBanner("$quitterName se rindió y se retiró de la partida.")
                }
            }
        }

        evaluateHostedWaitingRoom(room)
        evaluateTurnAlert(room)

        var nextRotation = _uiState.value.boardRotationDegrees
        var rotatedRoom = _uiState.value.hasAutoRotatedForRoom
        if (room.parsedStatus != OnlineRoomStatus.WAITING && rotatedRoom != room.roomCode) {
            val myPlayer = room.parsedPlayers.firstOrNull { it.uid == currentUserId }
            if (myPlayer != null) {
                nextRotation = StarCorner.fromId(myPlayer.cornerId.toInt()).autoRotationDegrees()
                rotatedRoom = room.roomCode
            }
        }

        var nextAnim = _uiState.value.animatingMarble
        val gameState = room.toGameState()
        if (gameState != null && room.moveCount > lastObservedMoveCount && lastObservedMoveCount >= 0L) {
            val move = gameState.lastMove
            val movedCorner = move?.let { gameState.board[it.to] }
            if (move != null && movedCorner != null && move.path.size >= 2) {
                val id = ++animSeq
                nextAnim = AnimatingMarble(movedCorner, move.path, id)
                scheduleAnimClear(id, move.path.size)
            }
        }
        lastObservedMoveCount = room.moveCount

        val myPlayerRecord = room.parsedPlayers.firstOrNull { it.uid == currentUserId }
        val myCorner = myPlayerRecord?.let { StarCorner.fromId(it.cornerId.toInt()) }
        val isLocalEliminated = room.isMemberEliminated(currentUserId)

        _uiState.update { state ->
            val keepSelected = if (
                room.parsedStatus == OnlineRoomStatus.PLAYING &&
                !isLocalEliminated &&
                gameState != null &&
                gameState.winner == null &&
                myCorner != null &&
                state.selectedHole != null &&
                gameState.board[state.selectedHole] == myCorner
            ) {
                state.selectedHole
            } else {
                null
            }
            val isMyTurn = room.currentTurnUid == currentUserId
            val refreshedMoves = if (keepSelected != null && gameState != null && myCorner != null) {
                if (isMyTurn) {
                    ChineseCheckersEngine.getValidMoves(gameState, keepSelected)
                } else {
                    ChineseCheckersEngine.getPreviewMoves(gameState, keepSelected, myCorner)
                }
            } else {
                emptyMap()
            }
            val initialBlitzClocks = if (room.parsedGameMode == GameMode.BLITZ) {
                gameState?.blitz?.remainingSecondsBySlot.orEmpty()
            } else {
                emptyMap()
            }
            state.copy(
                activeRoom = room,
                boardRotationDegrees = nextRotation,
                hasAutoRotatedForRoom = rotatedRoom,
                animatingMarble = nextAnim,
                selectedHole = keepSelected,
                validMoves = refreshedMoves,
                blitzClocksBySlot = if (room.parsedGameMode == GameMode.BLITZ) initialBlitzClocks else emptyMap()
            )
        }
        syncPresenceHeartbeat()
        syncOnlineTurnTimer(room)
        maybeScheduleOnlineBotTurn(room)
    }

    fun selectLobbyTab(tab: OnlineLobbyTab) {
        _uiState.update { it.copy(lobbyTab = tab) }
        if (tab == OnlineLobbyTab.PUBLIC_ROOMS) {
            refreshPublicRooms()
        }
    }

    fun selectCreateVisibility(isPublic: Boolean) {
        _uiState.update { it.copy(createIsPublic = isPublic) }
    }

    fun selectCreateGameMode(mode: GameMode) {
        _uiState.update { state ->
            state.copy(
                createGameMode = mode,
                createTurnTimerSeconds = if (mode == GameMode.BLITZ) 0 else state.createTurnTimerSeconds
            )
        }
    }

    fun selectCreateTurnTimerSeconds(seconds: Int) {
        _uiState.update { state ->
            if (state.createGameMode == GameMode.BLITZ) state.copy(createTurnTimerSeconds = 0)
            else state.copy(createTurnTimerSeconds = if (seconds == 60) 60 else 0)
        }
    }

    fun selectCreateBlitzSeconds(seconds: Int) {
        val normalized = BlitzMatchState.normalizeInitialClockSeconds(seconds)
        _uiState.update { it.copy(createBlitzSeconds = normalized) }
    }

    fun selectPublicFilterPlayers(playerCount: Int?) {
        _uiState.update { it.copy(publicFilterPlayers = playerCount) }
    }

    fun selectPublicFilterGameMode(mode: GameMode?) {
        _uiState.update { it.copy(publicFilterGameMode = mode) }
    }

    fun setWaitingRoomVisibility(isPublic: Boolean) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || room.parsedStatus != OnlineRoomStatus.WAITING || _uiState.value.isBusy) return
        if (room.isPublic == isPublic) return
        viewModelScope.launch {
            val result = repository.updateRoomVisibility(room, isPublic)
            result.fold(
                onSuccess = {
                    val msg = if (isPublic) {
                        "Sala ${room.roomCode} ahora es PÚBLICA (visible y accesible por código)."
                    } else {
                        "Sala ${room.roomCode} ahora es PRIVADA (solo accesible con código)."
                    }
                    showBanner(msg)
                },
                onFailure = { error ->
                    showBanner(
                        friendlyFirestoreErrorMessage(error, "No se pudo cambiar la visibilidad de la sala."),
                        isError = true
                    )
                }
            )
        }
    }

    fun syncDefaultCpuDifficulty(difficulty: CpuDifficulty) {
        if (!hasUserChangedCreateDifficulty) {
            _uiState.update { it.copy(createCpuDifficulty = difficulty) }
        }
    }

    fun selectMaxPlayers(count: Int) {
        val valid = when (count) {
            2, 3, 4, 6 -> count
            else -> 2
        }
        _uiState.update {
            it.copy(
                createColorConfig = it.createColorConfig.withPlayerCount(valid),
                createBotCount = it.createBotCount.coerceIn(0, (valid - 1).coerceAtLeast(0))
            )
        }
    }

    fun selectCreateBotCount(count: Int) {
        _uiState.update { state ->
            val maxBots = (state.selectedMaxPlayers - 1).coerceAtLeast(0)
            state.copy(createBotCount = count.coerceIn(0, maxBots))
        }
    }

    fun selectCreateCpuDifficulty(difficulty: CpuDifficulty) {
        hasUserChangedCreateDifficulty = true
        _uiState.update { it.copy(createCpuDifficulty = difficulty) }
    }

    fun setWaitingRoomBotCount(targetBotCount: Int) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || room.parsedStatus != OnlineRoomStatus.WAITING || _uiState.value.isBusy) return
        val clamped = targetBotCount.coerceIn(0, room.maxBotsAllowedNow)
        if (clamped == room.botCount) return
        viewModelScope.launch {
            val result = repository.updateWaitingBots(room, clamped, room.parsedCpuDifficulty)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudieron actualizar los jugadores CPU."),
                    isError = true
                )
            }
        }
    }

    fun removeWaitingRoomBot(botUid: String) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || room.parsedStatus != OnlineRoomStatus.WAITING || _uiState.value.isBusy) return
        viewModelScope.launch {
            val result = repository.removeWaitingBot(room, botUid)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo quitar la CPU de la sala."),
                    isError = true
                )
            }
        }
    }

    fun setWaitingRoomCpuDifficulty(difficulty: CpuDifficulty) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || room.parsedStatus != OnlineRoomStatus.WAITING || _uiState.value.isBusy) return
        if (room.parsedCpuDifficulty == difficulty) return
        viewModelScope.launch {
            val result = repository.updateWaitingBots(room, room.botCount, difficulty)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo cambiar la dificultad de la CPU."),
                    isError = true
                )
            }
        }
    }

    fun selectCreateAxis(axis: ColorAxis) {
        _uiState.update { it.copy(createColorConfig = it.createColorConfig.selectAxis(axis)) }
    }

    fun selectCreateTriangleFor3(useAlternate: Boolean) {
        _uiState.update { it.copy(createColorConfig = it.createColorConfig.selectTriangleFor3(useAlternate)) }
    }

    fun selectCreateCorner(corner: StarCorner) {
        _uiState.update { it.copy(createColorConfig = it.createColorConfig.selectCorner(corner)) }
    }

    fun selectWaitingRoomAxis(axis: ColorAxis) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || _uiState.value.isBusy) return
        val hostCorner = StarCorner.fromId(
            room.parsedPlayers.firstOrNull { it.uid == currentUserId }?.cornerId?.toInt() ?: 0
        )
        val currentConfig = BoardColorConfig.fromActiveCorners(room.parsedActiveCorners, hostCorner)
            .withPlayerCount(room.maxPlayers.toInt())
        val nextConfig = currentConfig.selectAxis(axis)
        viewModelScope.launch {
            val result = repository.updateWaitingColorLines(room, nextConfig)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudieron cambiar las líneas de colores."),
                    isError = true
                )
            }
        }
    }

    fun selectWaitingRoomTriangleFor3(useAlternate: Boolean) {
        val room = _uiState.value.activeRoom ?: return
        if (room.hostUid != currentUserId || _uiState.value.isBusy) return
        val hostCorner = StarCorner.fromId(
            room.parsedPlayers.firstOrNull { it.uid == currentUserId }?.cornerId?.toInt() ?: 0
        )
        val currentConfig = BoardColorConfig.fromActiveCorners(room.parsedActiveCorners, hostCorner)
            .withPlayerCount(3)
        val nextConfig = currentConfig.selectTriangleFor3(useAlternate)
        viewModelScope.launch {
            val result = repository.updateWaitingColorLines(room, nextConfig)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo cambiar el trío de colores."),
                    isError = true
                )
            }
        }
    }

    fun selectWaitingRoomCorner(corner: StarCorner) {
        val room = _uiState.value.activeRoom ?: return
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            val result = repository.selectWaitingCorner(room, corner)
            result.onFailure { error ->
                showBanner(
                    error.message?.takeIf { error is IllegalStateException }
                        ?: friendlyFirestoreErrorMessage(error, "No se pudo cambiar tu color."),
                    isError = true
                )
            }
        }
    }

    fun updateJoinCode(raw: String) {
        val cleaned = raw.uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
        _uiState.update { it.copy(joinCodeInput = cleaned) }
    }

    fun dismissBanner() {
        _uiState.update { it.copy(banner = null) }
    }

    fun setChatOpen(open: Boolean) {
        _uiState.update { state ->
            state.copy(
                isChatOpen = open,
                unreadChatCount = if (open) 0 else state.unreadChatCount
            )
        }
    }

    fun sendChatMessage(rawText: String, preferredName: String, avatarId: String = "") {
        val room = _uiState.value.activeRoom ?: return
        val cleanText = rawText.trim().take(240)
        if (cleanText.isEmpty() || _uiState.value.isSendingChat) return

        val myRecord = room.parsedPlayers.firstOrNull { it.uid == currentUserId }
        val senderName = myRecord?.name?.ifBlank { preferredName } ?: preferredName.ifBlank { defaultDisplayName }
        val senderCornerId = myRecord?.cornerId?.toInt() ?: 0
        val senderAvatar = myRecord?.avatarId?.ifBlank { avatarId } ?: avatarId

        _uiState.update { it.copy(isSendingChat = true) }
        viewModelScope.launch {
            val result = repository.sendChatMessage(
                roomCode = room.roomCode,
                text = cleanText,
                senderName = senderName,
                senderCornerId = senderCornerId,
                senderAvatarId = senderAvatar
            )
            _uiState.update { it.copy(isSendingChat = false) }
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo enviar el mensaje."),
                    isError = true
                )
            }
        }
    }

    fun toggleMyReadyStatus() {
        val room = _uiState.value.activeRoom ?: return
        if (room.parsedStatus != OnlineRoomStatus.WAITING || _uiState.value.isBusy) return
        val currentlyReady = room.parsedReadyMap[currentUserId] == true
        val nextReady = !currentlyReady
        viewModelScope.launch {
            val result = repository.setPlayerReady(room.roomCode, nextReady)
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo actualizar tu estado de listo."),
                    isError = true
                )
            }
        }
    }

    fun createRoom(preferredName: String, avatarId: String = "") {
        if (_uiState.value.isBusy) return
        val name = preferredName.trim().ifBlank { defaultDisplayName }
        val config = _uiState.value.createColorConfig
        val botCount = _uiState.value.createBotCount
        val cpuDifficulty = _uiState.value.createCpuDifficulty
        val isPublic = _uiState.value.createIsPublic
        val gameMode = _uiState.value.createGameMode
        val turnTimerSeconds = _uiState.value.createTurnTimerSeconds
        val blitzSeconds = _uiState.value.createBlitzSeconds
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = repository.createRoom(
                playerName = name,
                colorConfig = config,
                avatarId = avatarId,
                botCount = botCount,
                cpuDifficulty = cpuDifficulty,
                isPublic = isPublic,
                gameMode = gameMode,
                turnTimerSeconds = turnTimerSeconds,
                blitzSeconds = blitzSeconds
            )
            result.fold(
                onSuccess = { code ->
                    lastObservedMoveCount = -1L
                    activeRoomCodeFlow.value = code
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            activeRoomCode = code,
                            hasAutoRotatedForRoom = null,
                            selectedHole = null,
                            validMoves = emptyMap()
                        )
                    }
                    syncPresenceHeartbeat()
                    refreshMyRooms()
                    if (isPublic) refreshPublicRooms()
                    val msg = if (isPublic) {
                        "Sala pública $code creada. Visible para todos y también accesible por código."
                    } else {
                        "Sala privada $code creada. Comparte el código con tus amigos."
                    }
                    showBanner(msg)
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isBusy = false) }
                    showBanner(
                        friendlyFirestoreErrorMessage(error, "No se pudo crear la sala online."),
                        isError = true
                    )
                }
            )
        }
    }

    fun joinRoomByCode(codeInput: String, preferredName: String, avatarId: String = "") {
        if (_uiState.value.isBusy) return
        val cleanCode = codeInput.trim().uppercase().filter { it in 'A'..'Z' || it in '0'..'9' }.take(6)
        if (cleanCode.length != 6) {
            showBanner("Escribe un código de sala válido de 6 caracteres.", isError = true)
            return
        }
        val name = preferredName.trim().ifBlank { defaultDisplayName }
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = repository.joinRoom(cleanCode, name, avatarId)
            result.fold(
                onSuccess = { code ->
                    lastObservedMoveCount = -1L
                    activeRoomCodeFlow.value = code
                    _uiState.update {
                        it.copy(
                            isBusy = false,
                            activeRoomCode = code,
                            hasAutoRotatedForRoom = null,
                            selectedHole = null,
                            validMoves = emptyMap()
                        )
                    }
                    syncPresenceHeartbeat()
                    refreshMyRooms()
                    showBanner("Entraste a la sala $code")
                },
                onFailure = { error ->
                    _uiState.update { it.copy(isBusy = false) }
                    showBanner(
                        error.message?.takeIf { error is IllegalArgumentException || error is IllegalStateException }
                            ?: friendlyFirestoreErrorMessage(error, "No se pudo entrar a la sala $cleanCode."),
                        isError = true
                    )
                }
            )
        }
    }

    fun openExistingRoom(roomCode: String) {
        lastObservedMoveCount = -1L
        activeRoomCodeFlow.value = roomCode
        _uiState.update {
            it.copy(
                activeRoomCode = roomCode,
                hasAutoRotatedForRoom = null,
                selectedHole = null,
                validMoves = emptyMap()
            )
        }
        syncPresenceHeartbeat()
    }

    fun startActiveMatch() {
        val room = _uiState.value.activeRoom ?: return
        if (_uiState.value.isBusy) return
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = repository.startMatch(room)
            _uiState.update { it.copy(isBusy = false) }
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo iniciar la partida online."),
                    isError = true
                )
            }
        }
    }

    fun setForegroundPresence(inForeground: Boolean) {
        val prevRoom = _uiState.value.activeRoom
        val prevCode = prevRoom?.roomCode ?: _uiState.value.activeRoomCode
        isAppInForeground = inForeground
        if (inForeground) {
            syncPresenceHeartbeat()
            maybeScheduleOnlineBotTurn(prevRoom)
            if (prevCode.isNullOrBlank()) {
                refreshMyRooms()
            }
        } else {
            stopPresenceHeartbeat()
            if (!prevCode.isNullOrBlank() && (prevRoom == null || prevRoom.parsedStatus != OnlineRoomStatus.FINISHED)) {
                viewModelScope.launch {
                    withContext(NonCancellable) {
                        repository.updatePresence(prevCode, active = false)
                    }
                }
            }
        }
    }

    suspend fun prepareForSignOut() {
        val room = _uiState.value.activeRoom
        val code = room?.roomCode ?: _uiState.value.activeRoomCode
        stopPresenceHeartbeat()
        cancelOnlineBotTurn()
        cancelOnlineTurnTimer()
        timeoutNoticeJob?.cancel()
        activeRoomCodeFlow.value = null
        lastObservedMoveCount = -1L
        timeoutBaselineRoomCode = null
        lastObservedTimeoutCount = 0L
        submittedTimeoutKey = null
        _uiState.update {
            it.copy(
                activeRoomCode = null,
                activeRoom = null,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                hasAutoRotatedForRoom = null,
                turnRemainingSeconds = null,
                blitzClocksBySlot = emptyMap(),
                timeoutNotice = null
            )
        }
        withContext(NonCancellable) {
            if (room != null && room.parsedStatus == OnlineRoomStatus.WAITING) {
                repository.leaveWaitingRoom(room)
            } else if (!code.isNullOrBlank() && (room == null || room.parsedStatus == OnlineRoomStatus.PLAYING)) {
                repository.updatePresence(code, active = false)
            }
        }
    }

    fun leaveCurrentRoom() {
        val room = _uiState.value.activeRoom
        val code = room?.roomCode ?: _uiState.value.activeRoomCode
        stopPresenceHeartbeat()
        cancelOnlineBotTurn()
        cancelOnlineTurnTimer()
        timeoutNoticeJob?.cancel()
        activeRoomCodeFlow.value = null
        lastObservedMoveCount = -1L
        timeoutBaselineRoomCode = null
        lastObservedTimeoutCount = 0L
        submittedTimeoutKey = null
        _uiState.update {
            it.copy(
                activeRoomCode = null,
                activeRoom = null,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                hasAutoRotatedForRoom = null,
                turnRemainingSeconds = null,
                blitzClocksBySlot = emptyMap(),
                timeoutNotice = null
            )
        }
        if (room != null && room.parsedStatus == OnlineRoomStatus.WAITING) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    repository.leaveWaitingRoom(room)
                }
                refreshMyRooms()
                refreshPublicRooms()
            }
        } else if (!code.isNullOrBlank() && (room == null || room.parsedStatus == OnlineRoomStatus.PLAYING)) {
            viewModelScope.launch {
                withContext(NonCancellable) {
                    repository.updatePresence(code, active = false)
                }
                refreshMyRooms()
            }
        } else {
            refreshMyRooms()
        }
    }

    private fun syncPresenceHeartbeat() {
        val room = _uiState.value.activeRoom
        val code = room?.roomCode ?: _uiState.value.activeRoomCode
        val shouldPulse = isAppInForeground &&
            !code.isNullOrBlank() &&
            (room == null || room.parsedStatus != OnlineRoomStatus.FINISHED)

        if (!shouldPulse) {
            stopPresenceHeartbeat()
            return
        }

        if (presenceHeartbeatJob?.isActive == true && heartbeatRoomCode == code) {
            return
        }

        stopPresenceHeartbeat()
        val targetCode = code ?: return
        heartbeatRoomCode = targetCode
        presenceHeartbeatJob = viewModelScope.launch {
            while (isActive) {
                repository.updatePresence(targetCode, active = true)
                delay(PRESENCE_HEARTBEAT_INTERVAL_MS)
            }
        }
    }

    private fun stopPresenceHeartbeat() {
        presenceHeartbeatJob?.cancel()
        presenceHeartbeatJob = null
        heartbeatRoomCode = null
    }

    private fun maybeScheduleOnlineBotTurn(room: OnlineRoom?) {
        if (
            room == null ||
            room.parsedStatus != OnlineRoomStatus.PLAYING ||
            currentUserId !in room.memberUids ||
            room.isMemberEliminated(currentUserId) ||
            !room.isCurrentTurnBot
        ) {
            cancelOnlineBotTurn()
            failedBotTurnKey = null
            failedBotTurnAttempts = 0
            return
        }

        val arcaneSeq = room.parsedArcaneState?.actionSeq ?: 0
        val turnKey = "${room.roomCode}:${room.moveCount}:${room.currentTurnUid}:$arcaneSeq"
        if (failedBotTurnKey != turnKey) {
            failedBotTurnKey = null
            failedBotTurnAttempts = 0
        }
        if (failedBotTurnAttempts >= MAX_BOT_SUBMIT_RETRIES) return
        if (scheduledBotTurnKey == turnKey && onlineBotTurnJob?.isActive == true) return

        cancelOnlineBotTurn()
        scheduledBotTurnKey = turnKey
        val retryBackoffMs = if (failedBotTurnAttempts > 0) 1_500L * (1L shl (failedBotTurnAttempts - 1)) else 0L
        val delayMs = computeBotFailoverDelayMs(room, isInsideActiveRoom = true) + retryBackoffMs
        onlineBotTurnJob = viewModelScope.launch {
            delay(delayMs)
            val latestRoom = _uiState.value.activeRoom
            if (
                latestRoom == null ||
                latestRoom.roomCode != room.roomCode ||
                latestRoom.moveCount != room.moveCount ||
                latestRoom.currentTurnUid != room.currentTurnUid ||
                (latestRoom.parsedArcaneState?.actionSeq ?: 0) != arcaneSeq ||
                latestRoom.parsedStatus != OnlineRoomStatus.PLAYING ||
                latestRoom.isMemberEliminated(currentUserId) ||
                !latestRoom.isCurrentTurnBot
            ) {
                return@launch
            }

            val gameState = latestRoom.toGameState() ?: return@launch
            if (gameState.winner != null || !gameState.currentPlayer.isBot) return@launch

            val botPowerChoice = withContext(Dispatchers.Default) {
                ChineseCheckersBot.chooseArcanePowerAction(
                    state = gameState,
                    difficulty = latestRoom.parsedCpuDifficulty
                )
            }
            if (botPowerChoice != null) {
                val castResult = ArcaneEngine.applyPower(
                    state = gameState,
                    power = botPowerChoice.power,
                    target = botPowerChoice.target
                )
                if (castResult != null) {
                    val powerResult = repository.submitArcanePower(latestRoom, castResult.nextState)
                    powerResult.fold(
                        onSuccess = {
                            failedBotTurnKey = null
                            failedBotTurnAttempts = 0
                        },
                        onFailure = { error ->
                            scheduledBotTurnKey = null
                            failedBotTurnKey = turnKey
                            failedBotTurnAttempts++
                            Log.w(
                                TAG,
                                "Online CPU arcane power submit failed (attempt $failedBotTurnAttempts) for ${latestRoom.roomCode}",
                                error
                            )
                            if (failedBotTurnAttempts < MAX_BOT_SUBMIT_RETRIES) {
                                maybeScheduleOnlineBotTurn(_uiState.value.activeRoom)
                            }
                        }
                    )
                    return@launch
                }
            }

            val bestMove = withContext(Dispatchers.Default) {
                ChineseCheckersBot.chooseBestMove(
                    state = gameState,
                    difficulty = latestRoom.parsedCpuDifficulty
                )
            } ?: return@launch

            val botBlitzRemaining = if (gameState.gameMode == GameMode.BLITZ) {
                val activeSlot = gameState.currentPlayer.slot
                (_uiState.value.blitzClocksBySlot[activeSlot] ?: gameState.blitz?.remainingFor(activeSlot) ?: BlitzMatchState.INITIAL_CLOCK_SECONDS)
                    .coerceAtLeast(1)
            } else {
                null
            }

            val nextState = ChineseCheckersEngine.applyMove(
                state = gameState,
                from = bestMove.from,
                to = bestMove.to,
                providedPath = bestMove.path,
                activeRemainingSecondsBeforeMove = botBlitzRemaining
            ) ?: return@launch
            val appliedMove = nextState.lastMove ?: return@launch

            val result = repository.submitMove(latestRoom, nextState, appliedMove)
            result.fold(
                onSuccess = {
                    failedBotTurnKey = null
                    failedBotTurnAttempts = 0
                },
                onFailure = { error ->
                    scheduledBotTurnKey = null
                    failedBotTurnKey = turnKey
                    failedBotTurnAttempts++
                    Log.w(
                        TAG,
                        "Online CPU move submit failed (attempt $failedBotTurnAttempts) for ${latestRoom.roomCode}",
                        error
                    )
                    if (failedBotTurnAttempts < MAX_BOT_SUBMIT_RETRIES) {
                        maybeScheduleOnlineBotTurn(_uiState.value.activeRoom)
                    } else {
                        showBanner(
                            friendlyFirestoreErrorMessage(error, "No se pudo registrar la jugada de la CPU."),
                            isError = true
                        )
                    }
                }
            )
        }
    }

    private fun syncOnlineTurnTimer(room: OnlineRoom?) {
        if (room == null || room.parsedStatus != OnlineRoomStatus.PLAYING) {
            cancelOnlineTurnTimer()
            _uiState.update { state ->
                if (state.turnRemainingSeconds != null) state.copy(turnRemainingSeconds = null) else state
            }
            return
        }

        // Mode 1: Relámpago (Blitz) global chess clock per player
        if (room.parsedGameMode == GameMode.BLITZ) {
            val game = room.toGameState() ?: return
            val blitz = game.blitz ?: BlitzMatchState.createInitial(game.players, initialSeconds = room.parsedBlitzSeconds)
            val activeSlot = game.currentPlayer.slot
            val storedActiveSec = blitz.remainingFor(activeSlot)
            val turnKey = "blitz:${room.roomCode}:${room.moveCount}:${room.currentTurnIndex}:${room.timeoutCount}"
            if (localTurnFallbackKey != turnKey) {
                localTurnFallbackKey = turnKey
                localTurnStartedFallbackMs = System.currentTimeMillis()
            }
            val rawStartMs = (room.turnStartedAt ?: room.updatedAt)?.toDate()?.time ?: localTurnStartedFallbackMs
            val nowMs = System.currentTimeMillis()
            val startedAtMs = if (rawStartMs > nowMs + 5_000L) nowMs else rawStartMs
            val totalMs = storedActiveSec * 1000L

            cancelOnlineTurnTimer()
            _uiState.update { state ->
                state.copy(
                    turnRemainingSeconds = null,
                    blitzClocksBySlot = blitz.remainingSecondsBySlot
                )
            }

            onlineTurnTimerJob = viewModelScope.launch {
                while (isActive) {
                    val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
                    val remMs = (totalMs - elapsedMs).coerceAtLeast(0L)
                    val remSec = kotlin.math.ceil(remMs / 1000.0).toInt().coerceIn(0, storedActiveSec)
                    _uiState.update { state ->
                        if (state.blitzClocksBySlot[activeSlot] != remSec) {
                            state.copy(blitzClocksBySlot = blitz.remainingSecondsBySlot + (activeSlot to remSec))
                        } else {
                            state
                        }
                    }

                    val isMyTurn = room.currentTurnUid == currentUserId
                    val canSubmitTimeout = currentUserId in room.memberUids && !room.isMemberEliminated(currentUserId)
                    val triggerThresholdMs = if (isMyTurn) totalMs else totalMs + 3_000L
                    if (elapsedMs >= triggerThresholdMs && canSubmitTimeout && submittedTimeoutKey != turnKey) {
                        submittedTimeoutKey = turnKey
                        if (isMyTurn) {
                            _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
                        }
                        val latest = _uiState.value.activeRoom
                        if (
                            latest != null &&
                            latest.roomCode == room.roomCode &&
                            latest.parsedStatus == OnlineRoomStatus.PLAYING &&
                            latest.parsedGameMode == GameMode.BLITZ &&
                            latest.moveCount == room.moveCount &&
                            latest.currentTurnIndex == room.currentTurnIndex &&
                            latest.timeoutCount == room.timeoutCount
                        ) {
                            val res = repository.submitBlitzTimeout(latest)
                            if (res.isFailure) {
                                delay(2_000L)
                                if (submittedTimeoutKey == turnKey) {
                                    submittedTimeoutKey = null
                                }
                            }
                        }
                    }
                    delay(250L)
                }
            }
            return
        }

        // Mode 2: Optional 60-second turn timer (Clásico / Batalla Arcano)
        if (room.turnTimer <= 0L) {
            cancelOnlineTurnTimer()
            _uiState.update { if (it.turnRemainingSeconds != null) it.copy(turnRemainingSeconds = null) else it }
            return
        }

        val turnKey = "${room.roomCode}:${room.moveCount}:${room.currentTurnIndex}:${room.timeoutCount}"
        if (localTurnFallbackKey != turnKey) {
            localTurnFallbackKey = turnKey
            localTurnStartedFallbackMs = System.currentTimeMillis()
        }

        val rawStartMs = (room.turnStartedAt ?: room.updatedAt)?.toDate()?.time ?: localTurnStartedFallbackMs
        val nowMs = System.currentTimeMillis()
        val startedAtMs = if (rawStartMs > nowMs + 5_000L) nowMs else rawStartMs
        val totalSec = room.turnTimer.toInt().coerceAtLeast(1)
        val totalMs = totalSec * 1000L

        cancelOnlineTurnTimer()
        onlineTurnTimerJob = viewModelScope.launch {
            while (isActive) {
                val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
                val remMs = (totalMs - elapsedMs).coerceAtLeast(0L)
                val remSec = kotlin.math.ceil(remMs / 1000.0).toInt().coerceIn(0, totalSec)
                _uiState.update { state ->
                    if (state.turnRemainingSeconds != remSec) state.copy(turnRemainingSeconds = remSec) else state
                }

                val isMyTurn = room.currentTurnUid == currentUserId
                val canSubmitTimeout = currentUserId in room.memberUids && !room.isMemberEliminated(currentUserId)
                val triggerThresholdMs = if (isMyTurn) totalMs else totalMs + 3_000L
                if (elapsedMs >= triggerThresholdMs && canSubmitTimeout && submittedTimeoutKey != turnKey) {
                    submittedTimeoutKey = turnKey
                    if (isMyTurn) {
                        _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
                    }
                    val latest = _uiState.value.activeRoom
                    if (
                        latest != null &&
                        latest.roomCode == room.roomCode &&
                        latest.parsedStatus == OnlineRoomStatus.PLAYING &&
                        latest.moveCount == room.moveCount &&
                        latest.currentTurnIndex == room.currentTurnIndex &&
                        latest.timeoutCount == room.timeoutCount
                    ) {
                        val res = repository.submitTurnTimeout(latest)
                        if (res.isFailure) {
                            delay(2_000L)
                            if (submittedTimeoutKey == turnKey) {
                                submittedTimeoutKey = null
                            }
                        }
                    }
                }
                delay(250L)
            }
        }
    }

    private fun cancelOnlineTurnTimer() {
        onlineTurnTimerJob?.cancel()
        onlineTurnTimerJob = null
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

    private fun cancelOnlineBotTurn() {
        onlineBotTurnJob?.cancel()
        onlineBotTurnJob = null
        scheduledBotTurnKey = null
    }

    override fun onCleared() {
        stopPresenceHeartbeat()
        cancelOnlineBotTurn()
        cancelOnlineTurnTimer()
        timeoutNoticeJob?.cancel()
        backgroundBotJobs.values.forEach { it.cancel() }
        backgroundBotJobs.clear()
        super.onCleared()
    }

    fun surrenderActiveMatch() {
        val room = _uiState.value.activeRoom ?: return
        if (_uiState.value.isBusy || room.parsedStatus != OnlineRoomStatus.PLAYING) return
        if (room.isMemberEliminated(currentUserId)) return
        _uiState.update { it.copy(isBusy = true, selectedHole = null, validMoves = emptyMap()) }
        viewModelScope.launch {
            val result = repository.resignMatch(room)
            _uiState.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = { outcome ->
                    if (outcome.matchEnded) {
                        showBanner("Te rendiste. La partida quedó finalizada.")
                    } else {
                        showBanner("Te rendiste y te retiraste. La partida continúa con los demás jugadores.")
                    }
                },
                onFailure = { error ->
                    showBanner(
                        friendlyFirestoreErrorMessage(error, "No se pudo registrar la rendición."),
                        isError = true
                    )
                }
            )
        }
    }

    fun terminateActiveMatch() {
        val room = _uiState.value.activeRoom ?: return
        if (_uiState.value.isBusy || room.parsedStatus != OnlineRoomStatus.PLAYING) return
        _uiState.update { it.copy(isBusy = true, selectedHole = null, validMoves = emptyMap()) }
        viewModelScope.launch {
            val result = repository.terminateMatch(room)
            _uiState.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = {
                    showBanner("Partida finalizada y sala cerrada.")
                },
                onFailure = { error ->
                    showBanner(
                        friendlyFirestoreErrorMessage(error, "No se pudo finalizar la partida."),
                        isError = true
                    )
                }
            )
        }
    }

    fun deleteRoomFromList(room: OnlineRoom) {
        if (_uiState.value.isBusy) return
        viewModelScope.launch {
            val result = repository.deleteRoom(room)
            result.fold(
                onSuccess = {
                    if (_uiState.value.activeRoomCode == room.roomCode) {
                        leaveCurrentRoom()
                    }
                    val currentList = (_myRoomsState.value as? OnlineListUiState.Success)?.rooms
                    if (currentList != null) {
                        _myRoomsState.value = OnlineListUiState.Success(
                            currentList.filterNot { it.roomCode == room.roomCode }
                        )
                    }
                    refreshMyRooms()
                    refreshPublicRooms()
                    showBanner("Sala ${room.roomCode} eliminada.")
                },
                onFailure = { error ->
                    showBanner(
                        friendlyFirestoreErrorMessage(error, "No se pudo eliminar la sala."),
                        isError = true
                    )
                }
            )
        }
    }

    fun rotateBoardClockwise() {
        _uiState.update { state ->
            state.copy(boardRotationDegrees = (state.boardRotationDegrees + 60f) % 360f)
        }
    }

    fun onHoleTapped(coord: HexCoord) {
        val ui = _uiState.value
        val room = ui.activeRoom ?: return
        if (ui.isSubmittingMove) return
        if (room.parsedStatus != OnlineRoomStatus.PLAYING) return
        if (room.isMemberEliminated(currentUserId)) return

        val game = room.toGameState() ?: return
        if (game.winner != null) return

        val isMyTurn = room.currentTurnUid == currentUserId
        val selected = ui.selectedHole
        val destPath = ui.validMoves[coord]

        if (isMyTurn) {
            if (selected != null && destPath != null) {
                val activeBlitzRemaining = if (game.gameMode == GameMode.BLITZ) {
                    val slot = game.currentPlayer.slot
                    ui.blitzClocksBySlot[slot] ?: game.blitz?.remainingFor(slot)
                } else {
                    null
                }
                val nextState = ChineseCheckersEngine.applyMove(
                    state = game,
                    from = selected,
                    to = coord,
                    providedPath = destPath,
                    activeRemainingSecondsBeforeMove = activeBlitzRemaining
                ) ?: return
                val appliedMove = nextState.lastMove ?: return

                _uiState.update {
                    it.copy(
                        isSubmittingMove = true,
                        selectedHole = null,
                        validMoves = emptyMap()
                    )
                }

                viewModelScope.launch {
                    val result = repository.submitMove(room, nextState, appliedMove)
                    _uiState.update { it.copy(isSubmittingMove = false) }
                    result.onFailure { error ->
                        showBanner(
                            friendlyFirestoreErrorMessage(error, "No se pudo enviar tu jugada."),
                            isError = true
                        )
                    }
                }
                return
            }

            val tappedOwner = game.board[coord]
            if (tappedOwner == game.currentPlayer.corner) {
                if (game.arcane?.isFrozen(coord) == true) {
                    showBanner("Esta ficha está congelada durante esta ronda.")
                    return
                }
                if (game.arcane?.doubleStepActive == true && game.arcane.doubleStepFirstMovedTo == coord) {
                    showBanner("En Paso Doble debes mover una ficha distinta.")
                    return
                }
                if (coord == selected) {
                    _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
                } else {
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

        // Off-turn read-only move preview for the signed-in player's own pieces
        val myCorner = room.parsedPlayers
            .firstOrNull { it.uid == currentUserId }
            ?.let { StarCorner.fromId(it.cornerId.toInt()) }
        val tappedOwner = game.board[coord]
        if (myCorner != null && tappedOwner == myCorner) {
            if (coord == selected) {
                _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
            } else {
                val previewMoves = ChineseCheckersEngine.getPreviewMoves(game, coord, myCorner)
                _uiState.update {
                    it.copy(
                        selectedHole = coord,
                        validMoves = previewMoves
                    )
                }
            }
            return
        }

        if (selected != null && destPath != null) {
            showBanner("Es el turno de ${game.currentPlayer.name}. Solo vista previa.")
            return
        }

        if (selected != null) {
            _uiState.update { it.copy(selectedHole = null, validMoves = emptyMap()) }
        }
    }

    fun castArcanePower(power: ArcanePower, target: ArcanePowerTarget) {
        val ui = _uiState.value
        val room = ui.activeRoom ?: return
        if (ui.isSubmittingMove) return
        if (room.parsedStatus != OnlineRoomStatus.PLAYING) return
        if (room.parsedGameMode != GameMode.ARCANE) return
        if (room.isMemberEliminated(currentUserId)) return
        if (room.currentTurnUid != currentUserId) {
            showBanner("Solo puedes usar poderes en tu turno.", isError = true)
            return
        }

        val game = room.toGameState() ?: return
        if (game.winner != null) return

        val preconditionError = ArcaneEngine.validatePowerPrecondition(game, power)
        val castResult = ArcaneEngine.applyPower(game, power, target)
        if (castResult == null) {
            showBanner(preconditionError ?: "No se pudo usar este poder.", isError = true)
            return
        }
        val nextState = castResult.nextState

        _uiState.update {
            it.copy(
                isSubmittingMove = true,
                selectedHole = null,
                validMoves = emptyMap()
            )
        }
        viewModelScope.launch {
            val result = repository.submitArcanePower(room, nextState)
            _uiState.update { it.copy(isSubmittingMove = false) }
            result.onFailure { error ->
                showBanner(
                    friendlyFirestoreErrorMessage(error, "No se pudo sincronizar el poder arcano."),
                    isError = true
                )
            }
        }
    }

    fun onBoardAnimationFinished(moveId: Int) {
        animJob?.cancel()
        _uiState.update { s ->
            if (s.animatingMarble?.moveId == moveId) s.copy(animatingMarble = null) else s
        }
    }

    private fun scheduleAnimClear(id: Int, pathSize: Int) {
        animJob?.cancel()
        // Generous fallback timeout covering even Slow animation speed on long multi-hop chains
        val ms = ((pathSize - 1).coerceAtLeast(1) * 420L) + 1200L
        animJob = viewModelScope.launch {
            delay(ms)
            _uiState.update { s ->
                if (s.animatingMarble?.moveId == id) s.copy(animatingMarble = null) else s
            }
        }
    }

    private fun showBanner(message: String, isError: Boolean = false) {
        bannerJob?.cancel()
        _uiState.update { it.copy(banner = BannerMessage(message, isError)) }
        bannerJob = viewModelScope.launch {
            delay(4500L)
            _uiState.update { s ->
                if (s.banner?.text == message) s.copy(banner = null) else s
            }
        }
    }

    private companion object {
        const val TAG = "OnlineRoomVM"
        const val PRESENCE_HEARTBEAT_INTERVAL_MS = 18_000L
        const val ONLINE_BOT_THINK_DELAY_MS = 650L
        const val MAX_BOT_SUBMIT_RETRIES = 3
    }
}
