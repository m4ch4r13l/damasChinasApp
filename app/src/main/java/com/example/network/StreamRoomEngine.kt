package com.example.network

import com.example.game.ArcanePower
import com.example.game.ArcanePowerTarget
import com.example.game.BoardColorConfig
import com.example.game.ColorAxis
import com.example.game.GameMode
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import kotlin.random.Random
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.BufferedReader
import java.io.BufferedWriter
import java.io.InputStream
import java.io.InputStreamReader
import java.io.OutputStream
import java.io.OutputStreamWriter
import java.nio.charset.StandardCharsets

interface StreamEndpoint {
    val label: String
    val inputStream: InputStream
    val outputStream: OutputStream
    fun close()
}

sealed interface MultiplayerEvent {
    data class LobbyChanged(
        val players: List<PlayerInfo>,
        val activeCorners: List<StarCorner>,
        val localSlot: Int,
        val isHost: Boolean,
        val gameMode: GameMode = GameMode.CLASSIC,
        val blitzSeconds: Int = com.example.game.BlitzMatchState.INITIAL_CLOCK_SECONDS
    ) : MultiplayerEvent

    data class MatchStarted(
        val players: List<PlayerInfo>,
        val gameMode: GameMode = GameMode.CLASSIC,
        val seed: Long = 0L,
        val blitzSeconds: Int = com.example.game.BlitzMatchState.INITIAL_CLOCK_SECONDS
    ) : MultiplayerEvent
    data class MatchRematch(
        val players: List<PlayerInfo>,
        val gameMode: GameMode = GameMode.CLASSIC,
        val seed: Long = 0L,
        val blitzSeconds: Int = com.example.game.BlitzMatchState.INITIAL_CLOCK_SECONDS
    ) : MultiplayerEvent
    data class RemoteMoveReceived(val move: ProtocolMessage.MoveAction) : MultiplayerEvent
    data class BlitzTimeoutReceived(
        val timedOutSlot: Int,
        val timedOutName: String
    ) : MultiplayerEvent
    data class ArcaneCastReceived(
        val actorSlot: Int,
        val power: ArcanePower,
        val target: ArcanePowerTarget
    ) : MultiplayerEvent
    data class MatchEnded(
        val actorSlot: Int,
        val actorName: String,
        val isResign: Boolean
    ) : MultiplayerEvent
    data class ChatMessageReceived(
        val senderSlot: Int,
        val senderName: String,
        val senderCornerId: Int,
        val senderAvatarId: String,
        val text: String
    ) : MultiplayerEvent
    data class StatusBanner(val message: String, val isError: Boolean = false) : MultiplayerEvent
    data class Disconnected(val reason: String) : MultiplayerEvent
}

/**
 * Coordinates a live multiplayer room on the Host phone (works over both Wi-Fi ServerSocket
 * and Bluetooth RFCOMM server sockets). Supports 2 to 6 players with customizable opposing
 * color lines and per-player corner selection.
 */
class RoomHostHub(
    private val scope: CoroutineScope,
    private val hostName: String,
    private val transportLabel: String,
    private val onEvent: (MultiplayerEvent) -> Unit,
    private val hostAvatarId: String = "",
    initialGameMode: GameMode = GameMode.CLASSIC,
    initialBlitzSeconds: Int = com.example.game.BlitzMatchState.INITIAL_CLOCK_SECONDS
) {
    private data class RemoteClient(
        val slot: Int,
        var name: String,
        var avatarId: String = "",
        val endpoint: StreamEndpoint,
        val writer: BufferedWriter,
        val writeMutex: Mutex = Mutex(),
        var readJob: Job? = null
    )

    private val stateMutex = Mutex()
    private val remoteClients = mutableListOf<RemoteClient>()
    private var nextSlotId = 1
    private var matchInProgress = false
    private var activePlayersSnapshot: List<PlayerInfo> = emptyList()
    private var gameMode: GameMode = initialGameMode
    private var blitzSeconds: Int = com.example.game.BlitzMatchState.normalizeInitialClockSeconds(initialBlitzSeconds)

    // Customizable color line configuration and per-slot corner assignments
    private var colorConfig = BoardColorConfig(playerCount = 2)
    private val assignedCorners = linkedMapOf<Int, StarCorner>(0 to StarCorner.BOTTOM)

    init {
        scope.launch(Dispatchers.Default) {
            stateMutex.withLock {
                reconcileSeatAssignmentsLocked()
                emitLobbyUpdateLocked()
            }
        }
    }

    fun setGameMode(mode: GameMode) {
        scope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                if (matchInProgress || gameMode == mode) return@withLock
                gameMode = mode
                emitLobbyUpdateLocked()
            }
        }
    }

    fun setBlitzSeconds(seconds: Int) {
        val safe = com.example.game.BlitzMatchState.normalizeInitialClockSeconds(seconds)
        scope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                if (matchInProgress || blitzSeconds == safe) return@withLock
                blitzSeconds = safe
                emitLobbyUpdateLocked()
            }
        }
    }

    fun selectHostAxis(axis: ColorAxis) {
        scope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                if (matchInProgress) return@withLock
                val total = (1 + remoteClients.size).coerceAtLeast(2)
                colorConfig = colorConfig.withPlayerCount(total).selectAxis(axis)
                reconcileSeatAssignmentsLocked()
                emitLobbyUpdateLocked()
            }
        }
    }

    fun selectHostTriangleFor3(useAlternate: Boolean) {
        scope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                if (matchInProgress) return@withLock
                val total = (1 + remoteClients.size).coerceAtLeast(2)
                if (total != 3) return@withLock
                colorConfig = colorConfig.withPlayerCount(3).selectTriangleFor3(useAlternate)
                reconcileSeatAssignmentsLocked()
                emitLobbyUpdateLocked()
            }
        }
    }

    fun selectCornerForSlot(slot: Int, targetCorner: StarCorner, isHostRequest: Boolean) {
        scope.launch(Dispatchers.IO) {
            stateMutex.withLock {
                if (matchInProgress) return@withLock
                val total = (1 + remoteClients.size).coerceAtLeast(2)
                colorConfig = colorConfig.withPlayerCount(total)
                var active = colorConfig.activeCornersClockwise()

                // If host tapped a corner outside the current line(s), activate that line seamlessly
                if (targetCorner !in active) {
                    if (isHostRequest) {
                        colorConfig = colorConfig.selectCorner(targetCorner)
                        active = colorConfig.activeCornersClockwise()
                    } else {
                        return@withLock
                    }
                }

                reconcileSeatAssignmentsLocked()
                val currentCorner = assignedCorners[slot]
                if (currentCorner == targetCorner) return@withLock

                val occupantSlot = assignedCorners.entries.firstOrNull { it.value == targetCorner }?.key
                if (occupantSlot == null) {
                    assignedCorners[slot] = targetCorner
                } else if (isHostRequest || total == 2) {
                    // Host can swap seats freely; in 2-player lobby either player can swap sides cleanly
                    if (currentCorner != null) {
                        assignedCorners[occupantSlot] = currentCorner
                    }
                    assignedCorners[slot] = targetCorner
                } else {
                    return@withLock
                }

                if (slot == 0) {
                    colorConfig = colorConfig.copy(preferredCorner = targetCorner)
                }
                emitLobbyUpdateLocked()
            }
        }
    }

    fun attachClient(endpoint: StreamEndpoint) {
        scope.launch(Dispatchers.IO) {
            val writer = BufferedWriter(OutputStreamWriter(endpoint.outputStream, StandardCharsets.UTF_8))
            val reader = BufferedReader(InputStreamReader(endpoint.inputStream, StandardCharsets.UTF_8))

            val client: RemoteClient? = stateMutex.withLock {
                if (matchInProgress) {
                    sendLineRaw(
                        writer,
                        GameProtocol.encode(
                            ProtocolMessage.SystemNotice("La partida ya comenzó.", isFatal = true)
                        )
                    )
                    endpoint.close()
                    return@withLock null
                }
                if (remoteClients.size >= 5) {
                    sendLineRaw(
                        writer,
                        GameProtocol.encode(
                            ProtocolMessage.SystemNotice("La sala está llena (máximo 6 jugadores).", isFatal = true)
                        )
                    )
                    endpoint.close()
                    return@withLock null
                }
                val assignedSlot = nextSlotId++
                val newClient = RemoteClient(
                    slot = assignedSlot,
                    name = "Jugador ${remoteClients.size + 2}",
                    endpoint = endpoint,
                    writer = writer
                )
                remoteClients.add(newClient)
                reconcileSeatAssignmentsLocked()
                newClient
            }

            if (client == null) return@launch

            stateMutex.withLock {
                emitLobbyUpdateLocked()
            }

            client.readJob = scope.launch(Dispatchers.IO) {
                try {
                    while (true) {
                        val line = reader.readLine() ?: break
                        val message = GameProtocol.decode(line) ?: continue
                        handleClientMessage(client, message)
                    }
                } catch (_: Exception) {
                    // Socket closed or dropped
                } finally {
                    handleClientDisconnected(client)
                }
            }
        }
    }

    private suspend fun handleClientMessage(client: RemoteClient, message: ProtocolMessage) {
        when (message) {
            is ProtocolMessage.Join -> {
                stateMutex.withLock {
                    client.name = message.playerName.take(18)
                    client.avatarId = message.avatarId.take(24)
                    reconcileSeatAssignmentsLocked()
                    emitLobbyUpdateLocked()
                }
                onEvent(MultiplayerEvent.StatusBanner("${client.name} se unió a la sala"))
            }
            is ProtocolMessage.SelectCorner -> {
                selectCornerForSlot(
                    slot = client.slot,
                    targetCorner = StarCorner.fromId(message.cornerId),
                    isHostRequest = false
                )
            }
            is ProtocolMessage.MoveAction -> {
                val trustedMove = message.copy(playerSlot = client.slot)
                broadcastToAllExcept(trustedMove, excludeSlot = client.slot)
                onEvent(MultiplayerEvent.RemoteMoveReceived(trustedMove))
            }
            is ProtocolMessage.BlitzTimeout -> {
                val trusted = ProtocolMessage.BlitzTimeout(
                    timedOutSlot = message.timedOutSlot,
                    timedOutName = message.timedOutName
                )
                broadcastToAllExcept(trusted, excludeSlot = client.slot)
                onEvent(
                    MultiplayerEvent.BlitzTimeoutReceived(
                        timedOutSlot = trusted.timedOutSlot,
                        timedOutName = trusted.timedOutName
                    )
                )
            }
            is ProtocolMessage.ArcaneCast -> {
                val trustedCast = message.copy(actorSlot = client.slot)
                broadcastToAllExcept(trustedCast, excludeSlot = client.slot)
                onEvent(
                    MultiplayerEvent.ArcaneCastReceived(
                        actorSlot = trustedCast.actorSlot,
                        power = trustedCast.power,
                        target = trustedCast.target
                    )
                )
            }
            is ProtocolMessage.EndMatch -> {
                // Guests can resign cleanly; host-only termination is enforced here
                if (message.isResign) {
                    val trustedEnd = ProtocolMessage.EndMatch(
                        actorSlot = client.slot,
                        actorName = client.name,
                        isResign = true
                    )
                    broadcastToAllExcept(trustedEnd, excludeSlot = client.slot)
                    onEvent(
                        MultiplayerEvent.MatchEnded(
                            actorSlot = trustedEnd.actorSlot,
                            actorName = trustedEnd.actorName,
                            isResign = true
                        )
                    )
                }
            }
            is ProtocolMessage.ChatMessage -> {
                val cleanText = message.text.trim().take(240)
                if (cleanText.isNotEmpty()) {
                    val cornerId = stateMutex.withLock {
                        assignedCorners[client.slot]?.id
                            ?: activePlayersSnapshot.firstOrNull { it.slot == client.slot }?.corner?.id
                            ?: message.senderCornerId.coerceIn(0, 5)
                    }
                    val trustedChat = ProtocolMessage.ChatMessage(
                        senderSlot = client.slot,
                        senderName = client.name,
                        senderCornerId = cornerId,
                        senderAvatarId = client.avatarId,
                        text = cleanText
                    )
                    broadcastToAllExcept(trustedChat, excludeSlot = client.slot)
                    onEvent(
                        MultiplayerEvent.ChatMessageReceived(
                            senderSlot = trustedChat.senderSlot,
                            senderName = trustedChat.senderName,
                            senderCornerId = trustedChat.senderCornerId,
                            senderAvatarId = trustedChat.senderAvatarId,
                            text = trustedChat.text
                        )
                    )
                }
            }
            else -> Unit
        }
    }

    private suspend fun handleClientDisconnected(client: RemoteClient) {
        val removedName: String?
        val wasInMatch: Boolean
        stateMutex.withLock {
            val removed = remoteClients.removeAll { it.slot == client.slot }
            assignedCorners.remove(client.slot)
            removedName = if (removed) client.name else null
            wasInMatch = matchInProgress
            runCatching { client.endpoint.close() }
            if (removed && !wasInMatch) {
                reconcileSeatAssignmentsLocked()
                emitLobbyUpdateLocked()
            }
        }
        if (removedName != null) {
            if (wasInMatch) {
                val withdrawMsg = ProtocolMessage.EndMatch(
                    actorSlot = client.slot,
                    actorName = removedName,
                    isResign = true
                )
                broadcastToAllExcept(withdrawMsg, excludeSlot = -1)
                onEvent(
                    MultiplayerEvent.MatchEnded(
                        actorSlot = client.slot,
                        actorName = removedName,
                        isResign = true
                    )
                )
            } else {
                onEvent(MultiplayerEvent.StatusBanner("$removedName salió de la sala"))
            }
        }
    }

    fun startMatch(addBotIfSolo: Boolean = false) {
        scope.launch(Dispatchers.IO) {
            val (players, mode, blitzSec) = stateMutex.withLock {
                reconcileSeatAssignmentsLocked()
                val built = buildCurrentPlayersLocked(includeBotWhenAlone = addBotIfSolo)
                if (built.size < 2) return@withLock Triple(emptyList<PlayerInfo>(), gameMode, blitzSeconds)
                matchInProgress = true
                activePlayersSnapshot = built
                Triple(built, gameMode, blitzSeconds)
            }
            if (players.size < 2) {
                onEvent(MultiplayerEvent.StatusBanner("Espera al menos a 1 jugador más para comenzar.", isError = true))
                return@launch
            }
            val seed = Random.nextLong()
            broadcastToAllExcept(ProtocolMessage.StartGame(players, mode, seed, blitzSec), excludeSlot = -1)
            onEvent(MultiplayerEvent.MatchStarted(players, mode, seed, blitzSec))
        }
    }

    fun requestRematch() {
        scope.launch(Dispatchers.IO) {
            val (players, mode, blitzSec) = stateMutex.withLock {
                val list = if (activePlayersSnapshot.size < 2) buildCurrentPlayersLocked(false)
                else activePlayersSnapshot
                Triple(list, gameMode, blitzSeconds)
            }
            if (players.size < 2) return@launch
            val seed = Random.nextLong()
            broadcastToAllExcept(ProtocolMessage.Rematch(players, mode, seed, blitzSec), excludeSlot = -1)
            onEvent(MultiplayerEvent.MatchRematch(players, mode, seed, blitzSec))
        }
    }

    fun broadcastHostMove(
        from: HexCoord,
        to: HexCoord,
        path: List<HexCoord>,
        playerSlot: Int = 0,
        remainingClockSeconds: Int? = null
    ) {
        scope.launch(Dispatchers.IO) {
            val action = ProtocolMessage.MoveAction(
                playerSlot = playerSlot,
                from = from,
                to = to,
                path = path,
                remainingClockSeconds = remainingClockSeconds
            )
            broadcastToAllExcept(action, excludeSlot = -1)
        }
    }

    fun broadcastHostBlitzTimeout(timedOutSlot: Int, timedOutName: String) {
        scope.launch(Dispatchers.IO) {
            val msg = ProtocolMessage.BlitzTimeout(
                timedOutSlot = timedOutSlot,
                timedOutName = timedOutName
            )
            broadcastToAllExcept(msg, excludeSlot = -1)
        }
    }

    fun broadcastHostArcaneCast(power: ArcanePower, target: ArcanePowerTarget, actorSlot: Int = 0) {
        scope.launch(Dispatchers.IO) {
            val msg = ProtocolMessage.ArcaneCast(
                actorSlot = actorSlot,
                power = power,
                target = target
            )
            broadcastToAllExcept(msg, excludeSlot = -1)
        }
    }

    fun broadcastHostEndMatch(isResign: Boolean) {
        scope.launch(Dispatchers.IO) {
            val msg = ProtocolMessage.EndMatch(
                actorSlot = 0,
                actorName = hostName,
                isResign = isResign
            )
            broadcastToAllExcept(msg, excludeSlot = -1)
        }
    }

    fun broadcastHostChat(cornerId: Int, text: String) {
        val cleanText = text.trim().take(240)
        if (cleanText.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            val msg = ProtocolMessage.ChatMessage(
                senderSlot = 0,
                senderName = hostName,
                senderCornerId = cornerId.coerceIn(0, 5),
                senderAvatarId = hostAvatarId,
                text = cleanText
            )
            broadcastToAllExcept(msg, excludeSlot = -1)
        }
    }

    fun closeAll() {
        scope.launch(Dispatchers.IO) {
            val clientsCopy = stateMutex.withLock {
                val copy = remoteClients.toList()
                remoteClients.clear()
                assignedCorners.clear()
                matchInProgress = false
                copy
            }
            for (c in clientsCopy) {
                c.readJob?.cancel()
                runCatching { c.endpoint.close() }
            }
        }
    }

    private fun reconcileSeatAssignmentsLocked() {
        val slots = buildList {
            add(0)
            remoteClients.forEach { add(it.slot) }
        }
        val total = slots.size.coerceAtLeast(2)
        colorConfig = colorConfig.withPlayerCount(total)
        val active = colorConfig.activeCornersClockwise()

        // Drop slots no longer connected or sitting on inactive corners
        assignedCorners.keys.retainAll(slots.toSet())
        val used = mutableSetOf<StarCorner>()
        for (slot in slots) {
            val existing = assignedCorners[slot]
            if (existing != null && existing in active && used.add(existing)) {
                continue
            }
            assignedCorners.remove(slot)
        }
        // Assign remaining free active corners in clockwise order
        val freeCorners = active.filter { it !in used }.toMutableList()
        for (slot in slots) {
            if (slot !in assignedCorners && freeCorners.isNotEmpty()) {
                assignedCorners[slot] = freeCorners.removeAt(0)
            }
        }
        assignedCorners[0]?.let { hostCorner ->
            colorConfig = colorConfig.copy(preferredCorner = hostCorner)
        }
    }

    private suspend fun emitLobbyUpdateLocked() {
        val players = buildCurrentPlayersLocked(includeBotWhenAlone = false)
        val activeCorners = colorConfig.activeCornersClockwise()
        val mode = gameMode
        val blitzSec = blitzSeconds
        onEvent(
            MultiplayerEvent.LobbyChanged(
                players = players,
                activeCorners = activeCorners,
                localSlot = 0,
                isHost = true,
                gameMode = mode,
                blitzSeconds = blitzSec
            )
        )
        val clientsSnapshot = remoteClients.toList()
        for (client in clientsSnapshot) {
            val payload = GameProtocol.encode(
                ProtocolMessage.LobbyUpdate(
                    hostName = hostName,
                    yourSlot = client.slot,
                    players = players,
                    activeCorners = activeCorners,
                    transportLabel = transportLabel,
                    gameMode = mode,
                    blitzSeconds = blitzSec
                )
            )
            sendToClient(client, payload)
        }
    }

    private fun buildCurrentPlayersLocked(includeBotWhenAlone: Boolean): List<PlayerInfo> {
        val active = colorConfig.activeCornersClockwise()
        val result = mutableListOf<PlayerInfo>()
        val hostCorner = assignedCorners[0] ?: active.first()
        result.add(
            PlayerInfo(
                slot = 0,
                name = hostName,
                corner = hostCorner,
                isHost = true,
                isBot = false,
                avatarId = hostAvatarId
            )
        )
        for (client in remoteClients) {
            val corner = assignedCorners[client.slot]
                ?: active.firstOrNull { candidate -> result.none { it.corner == candidate } }
                ?: StarCorner.TOP
            result.add(
                PlayerInfo(
                    slot = client.slot,
                    name = client.name,
                    corner = corner,
                    isHost = false,
                    isBot = false,
                    avatarId = client.avatarId
                )
            )
        }
        if (includeBotWhenAlone && result.size == 1) {
            val botCorner = active.firstOrNull { it != hostCorner } ?: hostCorner.opposite()
            result.add(
                PlayerInfo(
                    slot = 99,
                    name = "CPU Maestro",
                    corner = botCorner,
                    isHost = false,
                    isBot = true
                )
            )
        }
        // Order turns clockwise around the star starting with Host
        val hostId = hostCorner.id
        return result.sortedBy { (it.corner.id - hostId + 6) % 6 }
    }

    private suspend fun broadcastToAllExcept(message: ProtocolMessage, excludeSlot: Int) {
        val encoded = GameProtocol.encode(message)
        val clientsSnapshot = stateMutex.withLock { remoteClients.toList() }
        for (client in clientsSnapshot) {
            if (client.slot == excludeSlot) continue
            sendToClient(client, encoded)
        }
    }

    private suspend fun sendToClient(client: RemoteClient, encodedLine: String) {
        client.writeMutex.withLock {
            runCatching {
                sendLineRaw(client.writer, encodedLine)
            }
        }
    }

    private fun sendLineRaw(writer: BufferedWriter, line: String) {
        writer.write(line)
        writer.newLine()
        writer.flush()
    }
}

/**
 * Coordinates a live multiplayer session on a Client phone connected to a Host over
 * either Wi-Fi TCP or Bluetooth RFCOMM.
 */
class RoomClientSession(
    private val scope: CoroutineScope,
    private val endpoint: StreamEndpoint,
    private val playerName: String,
    private val onEvent: (MultiplayerEvent) -> Unit,
    private val playerAvatarId: String = ""
) {
    private val writer = BufferedWriter(OutputStreamWriter(endpoint.outputStream, StandardCharsets.UTF_8))
    private val writeMutex = Mutex()
    private var readJob: Job? = null
    @Volatile
    private var localSlot: Int = -1
    @Volatile
    private var closedByUser = false

    fun start() {
        readJob = scope.launch(Dispatchers.IO) {
            try {
                sendMessage(ProtocolMessage.Join(playerName, playerAvatarId))
                val reader = BufferedReader(InputStreamReader(endpoint.inputStream, StandardCharsets.UTF_8))
                while (true) {
                    val line = reader.readLine() ?: break
                    val msg = GameProtocol.decode(line) ?: continue
                    when (msg) {
                        is ProtocolMessage.LobbyUpdate -> {
                            localSlot = msg.yourSlot
                            onEvent(
                                MultiplayerEvent.LobbyChanged(
                                    players = msg.players,
                                    activeCorners = msg.activeCorners,
                                    localSlot = msg.yourSlot,
                                    isHost = false,
                                    gameMode = msg.gameMode,
                                    blitzSeconds = msg.blitzSeconds
                                )
                            )
                        }
                        is ProtocolMessage.StartGame -> {
                            onEvent(MultiplayerEvent.MatchStarted(msg.players, msg.gameMode, msg.seed, msg.blitzSeconds))
                        }
                        is ProtocolMessage.Rematch -> {
                            onEvent(MultiplayerEvent.MatchRematch(msg.players, msg.gameMode, msg.seed, msg.blitzSeconds))
                        }
                        is ProtocolMessage.MoveAction -> {
                            onEvent(MultiplayerEvent.RemoteMoveReceived(msg))
                        }
                        is ProtocolMessage.BlitzTimeout -> {
                            onEvent(
                                MultiplayerEvent.BlitzTimeoutReceived(
                                    timedOutSlot = msg.timedOutSlot,
                                    timedOutName = msg.timedOutName
                                )
                            )
                        }
                        is ProtocolMessage.ArcaneCast -> {
                            onEvent(
                                MultiplayerEvent.ArcaneCastReceived(
                                    actorSlot = msg.actorSlot,
                                    power = msg.power,
                                    target = msg.target
                                )
                            )
                        }
                        is ProtocolMessage.EndMatch -> {
                            onEvent(
                                MultiplayerEvent.MatchEnded(
                                    actorSlot = msg.actorSlot,
                                    actorName = msg.actorName,
                                    isResign = msg.isResign
                                )
                            )
                        }
                        is ProtocolMessage.ChatMessage -> {
                            onEvent(
                                MultiplayerEvent.ChatMessageReceived(
                                    senderSlot = msg.senderSlot,
                                    senderName = msg.senderName,
                                    senderCornerId = msg.senderCornerId,
                                    senderAvatarId = msg.senderAvatarId,
                                    text = msg.text
                                )
                            )
                        }
                        is ProtocolMessage.SystemNotice -> {
                            if (msg.isFatal) {
                                onEvent(MultiplayerEvent.Disconnected(msg.message))
                                break
                            } else {
                                onEvent(MultiplayerEvent.StatusBanner(msg.message, isError = true))
                            }
                        }
                        is ProtocolMessage.Join, is ProtocolMessage.SelectCorner -> Unit
                    }
                }
            } catch (_: Exception) {
                // Connection closed
            } finally {
                runCatching { endpoint.close() }
                if (!closedByUser) {
                    onEvent(MultiplayerEvent.Disconnected("Se perdió la conexión con el servidor anfitrión."))
                }
            }
        }
    }

    fun sendSelectCorner(corner: StarCorner) {
        scope.launch(Dispatchers.IO) {
            sendMessage(ProtocolMessage.SelectCorner(corner.id))
        }
    }

    fun sendMove(
        from: HexCoord,
        to: HexCoord,
        path: List<HexCoord>,
        remainingClockSeconds: Int? = null
    ) {
        scope.launch(Dispatchers.IO) {
            sendMessage(
                ProtocolMessage.MoveAction(
                    playerSlot = localSlot,
                    from = from,
                    to = to,
                    path = path,
                    remainingClockSeconds = remainingClockSeconds
                )
            )
        }
    }

    fun sendBlitzTimeout(timedOutSlot: Int, timedOutName: String) {
        scope.launch(Dispatchers.IO) {
            sendMessage(
                ProtocolMessage.BlitzTimeout(
                    timedOutSlot = timedOutSlot,
                    timedOutName = timedOutName
                )
            )
        }
    }

    fun sendArcaneCast(power: ArcanePower, target: ArcanePowerTarget) {
        scope.launch(Dispatchers.IO) {
            sendMessage(
                ProtocolMessage.ArcaneCast(
                    actorSlot = localSlot,
                    power = power,
                    target = target
                )
            )
        }
    }

    fun sendEndMatch(isResign: Boolean) {
        scope.launch(Dispatchers.IO) {
            sendMessage(
                ProtocolMessage.EndMatch(
                    actorSlot = localSlot,
                    actorName = playerName,
                    isResign = isResign
                )
            )
        }
    }

    fun sendChatMessage(cornerId: Int, text: String) {
        val cleanText = text.trim().take(240)
        if (cleanText.isEmpty()) return
        scope.launch(Dispatchers.IO) {
            sendMessage(
                ProtocolMessage.ChatMessage(
                    senderSlot = localSlot,
                    senderName = playerName,
                    senderCornerId = cornerId.coerceIn(0, 5),
                    senderAvatarId = playerAvatarId,
                    text = cleanText
                )
            )
        }
    }

    private suspend fun sendMessage(message: ProtocolMessage) {
        val line = GameProtocol.encode(message)
        writeMutex.withLock {
            runCatching {
                writer.write(line)
                writer.newLine()
                writer.flush()
            }
        }
    }

    fun close() {
        closedByUser = true
        readJob?.cancel()
        scope.launch(Dispatchers.IO) {
            runCatching { endpoint.close() }
        }
    }
}
