package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.game.BoardColorConfig
import com.example.game.ChineseCheckersEngine
import com.example.game.ColorAxis
import com.example.game.HexCoord
import com.example.game.StarCorner
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomRepository
import com.example.online.OnlineRoomStatus
import com.example.online.friendlyFirestoreErrorMessage
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface OnlineListUiState {
    data object Loading : OnlineListUiState
    data class Success(val rooms: List<OnlineRoom>) : OnlineListUiState
    data class Error(val message: String) : OnlineListUiState
}

data class OnlineFeatureUiState(
    val tabIsCreate: Boolean = true,
    val createColorConfig: BoardColorConfig = BoardColorConfig(playerCount = 2),
    val joinCodeInput: String = "",
    val activeRoomCode: String? = null,
    val activeRoom: OnlineRoom? = null,
    val isBusy: Boolean = false,
    val isSubmittingMove: Boolean = false,
    val selectedHole: HexCoord? = null,
    val validMoves: Map<HexCoord, List<HexCoord>> = emptyMap(),
    val boardRotationDegrees: Float = 0f,
    val hasAutoRotatedForRoom: String? = null,
    val animatingMarble: AnimatingMarble? = null,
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

    private val activeRoomCodeFlow = MutableStateFlow<String?>(null)
    private var bannerJob: Job? = null
    private var animJob: Job? = null
    private var lastObservedMoveCount: Long = -1L
    private var animSeq = 0

    val myRoomsState: StateFlow<OnlineListUiState> = repository.observeMyRooms(currentUserId)
        .map<List<OnlineRoom>, OnlineListUiState> { OnlineListUiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing online rooms", rootError)
            emit(
                OnlineListUiState.Error(
                    friendlyFirestoreErrorMessage(rootError, "No se pudieron cargar tus salas online.")
                )
            )
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = OnlineListUiState.Loading
        )

    init {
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
    }

    private fun handleRoomSnapshot(room: OnlineRoom?) {
        val currentCode = _uiState.value.activeRoomCode
        if (currentCode != null && room == null) {
            activeRoomCodeFlow.value = null
            lastObservedMoveCount = -1L
            _uiState.update {
                it.copy(
                    activeRoomCode = null,
                    activeRoom = null,
                    selectedHole = null,
                    validMoves = emptyMap(),
                    animatingMarble = null
                )
            }
            showBanner("El anfitrión cerró la sala.")
            return
        }

        if (room == null) {
            _uiState.update { it.copy(activeRoom = null) }
            return
        }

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

        _uiState.update { state ->
            val keepSelected = if (
                room.parsedStatus == OnlineRoomStatus.PLAYING &&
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
            val refreshedMoves = if (keepSelected != null && gameState != null && myCorner != null) {
                ChineseCheckersEngine.getPreviewMoves(gameState, keepSelected, myCorner)
            } else {
                emptyMap()
            }
            state.copy(
                activeRoom = room,
                boardRotationDegrees = nextRotation,
                hasAutoRotatedForRoom = rotatedRoom,
                animatingMarble = nextAnim,
                selectedHole = keepSelected,
                validMoves = refreshedMoves
            )
        }
    }

    fun selectTab(isCreate: Boolean) {
        _uiState.update { it.copy(tabIsCreate = isCreate) }
    }

    fun selectMaxPlayers(count: Int) {
        val valid = when (count) {
            2, 3, 4, 6 -> count
            else -> 2
        }
        _uiState.update { it.copy(createColorConfig = it.createColorConfig.withPlayerCount(valid)) }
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

    fun createRoom(preferredName: String, avatarId: String = "") {
        if (_uiState.value.isBusy) return
        val name = preferredName.trim().ifBlank { defaultDisplayName }
        val config = _uiState.value.createColorConfig
        _uiState.update { it.copy(isBusy = true) }
        viewModelScope.launch {
            val result = repository.createRoom(name, config, avatarId)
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
                    showBanner("Sala $code creada. Comparte el código con tus amigos.")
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

    fun leaveCurrentRoom() {
        val room = _uiState.value.activeRoom
        activeRoomCodeFlow.value = null
        lastObservedMoveCount = -1L
        _uiState.update {
            it.copy(
                activeRoomCode = null,
                activeRoom = null,
                selectedHole = null,
                validMoves = emptyMap(),
                animatingMarble = null,
                hasAutoRotatedForRoom = null
            )
        }
        if (room != null && room.parsedStatus == OnlineRoomStatus.WAITING) {
            viewModelScope.launch {
                repository.leaveWaitingRoom(room)
            }
        }
    }

    fun surrenderActiveMatch() {
        val room = _uiState.value.activeRoom ?: return
        if (_uiState.value.isBusy || room.parsedStatus != OnlineRoomStatus.PLAYING) return
        _uiState.update { it.copy(isBusy = true, selectedHole = null, validMoves = emptyMap()) }
        viewModelScope.launch {
            val result = repository.resignMatch(room)
            _uiState.update { it.copy(isBusy = false) }
            result.fold(
                onSuccess = {
                    showBanner("Te rendiste. La partida quedó finalizada.")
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

        val game = room.toGameState() ?: return
        if (game.winner != null) return

        val isMyTurn = room.currentTurnUid == currentUserId
        val selected = ui.selectedHole
        val destPath = ui.validMoves[coord]

        if (isMyTurn) {
            if (selected != null && destPath != null) {
                val nextState = ChineseCheckersEngine.applyMove(game, selected, coord, destPath) ?: return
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
    }
}
