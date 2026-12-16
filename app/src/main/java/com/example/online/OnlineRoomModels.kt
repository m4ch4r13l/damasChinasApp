package com.example.online

import androidx.annotation.Keep
import com.example.game.ArcaneMatchState
import com.example.game.BlitzMatchState
import com.example.game.ChineseCheckersEngine
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.GameMove
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.MatchReplaySession
import com.example.game.PlayerInfo
import com.example.game.ReplayMoveEntry
import com.example.game.StarCorner
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.PropertyName
import com.google.firebase.firestore.ServerTimestamp

enum class OnlineRoomStatus(val wireValue: String) {
    WAITING("waiting"),
    PLAYING("playing"),
    FINISHED("finished");

    companion object {
        fun fromWire(raw: String?): OnlineRoomStatus =
            entries.firstOrNull { it.wireValue == raw } ?: WAITING
    }
}

data class OnlinePresenceEntry(
    val active: Boolean = false,
    val seenAtMillis: Long = 0L
)

@Keep
@IgnoreExtraProperties
data class RoomChatMessage(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val senderUid: String = "",
    val senderName: String = "",
    val senderCornerId: Long = 0L,
    val senderAvatarId: String = "",
    val text: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null
) {
    val senderCorner: StarCorner
        get() = StarCorner.fromId(senderCornerId.toInt())
}

@Keep
@IgnoreExtraProperties
data class OnlinePlayerRecord(
    val uid: String = "",
    val name: String = "",
    val slot: Long = 0L,
    val cornerId: Long = 0L,
    val host: Boolean = false,
    val avatarId: String = "",
    val bot: Boolean = false,
    val surrendered: Boolean = false,
    val timedOut: Boolean = false
) {
    fun toPlayerInfo(
        isOnline: Boolean? = null,
        isReady: Boolean? = null,
        surrenderedOverride: Boolean = surrendered,
        timedOutOverride: Boolean = timedOut
    ): PlayerInfo = PlayerInfo(
        slot = slot.toInt(),
        name = name.ifBlank { if (bot) "CPU ${slot + 1}" else "Jugador ${slot + 1}" },
        corner = StarCorner.fromId(cornerId.toInt()),
        isHost = host,
        isBot = bot,
        avatarId = if (bot) "" else avatarId,
        isOnline = if (bot || surrenderedOverride || timedOutOverride) null else isOnline,
        isReady = if (bot) null else isReady,
        isSurrendered = surrenderedOverride,
        isTimedOut = timedOutOverride
    )

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("uid", uid)
        put("name", name.take(18).ifBlank { if (bot) "CPU" else "Jugador" })
        put("slot", slot)
        put("cornerId", cornerId)
        put("host", host)
        if (!bot && avatarId.isNotBlank()) put("avatarId", avatarId.take(24))
        if (bot) put("bot", true)
        if (surrendered) put("surrendered", true)
        if (timedOut) put("timedOut", true)
    }

    companion object {
        fun fromRawMap(map: Map<*, *>): OnlinePlayerRecord = OnlinePlayerRecord(
            uid = map["uid"] as? String ?: "",
            name = map["name"] as? String ?: "Jugador",
            slot = (map["slot"] as? Number)?.toLong() ?: 0L,
            cornerId = (map["cornerId"] as? Number)?.toLong() ?: 0L,
            host = map["host"] as? Boolean ?: false,
            avatarId = map["avatarId"] as? String ?: "",
            bot = map["bot"] as? Boolean ?: false,
            surrendered = map["surrendered"] as? Boolean ?: false,
            timedOut = map["timedOut"] as? Boolean ?: false
        )
    }
}

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
    @DocumentId val id: String = "",
    val roomCode: String = "",
    val hostUid: String = "",
    val status: String = OnlineRoomStatus.WAITING.wireValue,
    val gameMode: String = GameMode.CLASSIC.wireValue,
    @get:PropertyName("isPublic")
    @field:PropertyName("isPublic")
    val isPublic: Boolean = false,
    val maxPlayers: Long = 2L,
    val memberUids: List<String> = emptyList(),
    val players: List<Map<String, Any?>> = emptyList(),
    val surrenderedUids: List<String> = emptyList(),
    val timedOutUids: List<String> = emptyList(),
    val cpuDifficulty: String = CpuDifficulty.MEDIUM.wireValue,
    val activeCorners: List<Long> = emptyList(),
    val boardState: String = "",
    val initialBoardState: String = "",
    val moveHistory: List<Map<String, Any?>> = emptyList(),
    val arcaneState: Map<String, Any?>? = null,
    val blitzState: Map<String, Any?>? = null,
    val currentTurnIndex: Long = 0L,
    val currentTurnUid: String = "",
    val moveCount: Long = 0L,
    val lastMove: Map<String, Any?>? = null,
    val winnerUid: String? = null,
    val winnerName: String? = null,
    val endReason: String? = null,
    val endedByUid: String? = null,
    val endedByName: String? = null,
    val presence: Map<String, Any?> = emptyMap(),
    val readyMap: Map<String, Any?> = emptyMap(),
    val turnTimer: Long = 0L,
    val blitzSeconds: Long = 0L,
    @ServerTimestamp val turnStartedAt: Timestamp? = null,
    val timeoutCount: Long = 0L,
    val lastTimeoutName: String? = null,
    val expiresAt: Timestamp? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OnlineRoomStatus
        get() = OnlineRoomStatus.fromWire(status)

    fun isExpired(nowMs: Long = System.currentTimeMillis()): Boolean {
        val exp = expiresAt ?: return false
        return exp.toDate().time <= nowMs
    }

    val parsedGameMode: GameMode
        get() = GameMode.fromWire(gameMode)

    val parsedBlitzSeconds: Int
        get() = BlitzMatchState.normalizeInitialClockSeconds(blitzSeconds.toInt())

    val parsedArcaneState: ArcaneMatchState?
        get() = ArcaneMatchState.fromFirestoreMap(arcaneState)

    val parsedBlitzState: BlitzMatchState?
        get() = BlitzMatchState.fromFirestoreMap(blitzState)

    val isResigned: Boolean
        get() = parsedStatus == OnlineRoomStatus.FINISHED && endReason == "resign"

    val isTimedOutEnd: Boolean
        get() = parsedStatus == OnlineRoomStatus.FINISHED && endReason == "timeout"

    val isTerminated: Boolean
        get() = parsedStatus == OnlineRoomStatus.FINISHED && (endReason == "terminated" || winnerUid.isNullOrBlank())

    val parsedPlayers: List<OnlinePlayerRecord>
        get() = players.map { OnlinePlayerRecord.fromRawMap(it) }

    val parsedMoveHistory: List<ReplayMoveEntry>
        get() = moveHistory.mapNotNull { ReplayMoveEntry.fromRawMap(it) }

    val hasReplayData: Boolean
        get() = initialBoardState.length == 121 && parsedPlayers.size >= 2

    fun toReplaySession(currentUserId: String? = null): MatchReplaySession? {
        if (!hasReplayData) return null
        val playerInfos = parsedPlayers.map { it.toPlayerInfo() }
        val myPlayer = currentUserId?.let { uid -> parsedPlayers.firstOrNull { it.uid == uid } }
        val rotation = myPlayer?.let { StarCorner.fromId(it.cornerId.toInt()).autoRotationDegrees() } ?: 0f
        val subtitle = when {
            !winnerName.isNullOrBlank() -> "Ganó $winnerName · ${parsedMoveHistory.size} jugadas"
            isTerminated -> "Partida cerrada · ${parsedMoveHistory.size} jugadas"
            else -> "${parsedMoveHistory.size} jugadas registradas"
        }
        return MatchReplaySession(
            title = "Repetición · Sala $roomCode",
            subtitle = subtitle,
            players = playerInfos,
            gameMode = parsedGameMode,
            initialBoardState = initialBoardState,
            moves = parsedMoveHistory,
            winnerName = winnerName,
            initialRotationDegrees = rotation
        )
    }

    val parsedActiveCorners: List<StarCorner>
        get() {
            val fromDoc = activeCorners.map { StarCorner.fromId(it.toInt()) }.distinct().sortedBy { it.id }
            return if (fromDoc.size >= 2) fromDoc else StarCorner.cornersForPlayerCount(maxPlayers.toInt())
        }

    val parsedPresence: Map<String, OnlinePresenceEntry>
        get() = buildMap {
            presence.forEach { (uid, raw) ->
                val map = raw as? Map<*, *> ?: return@forEach
                val active = map["active"] as? Boolean ?: false
                val seenAtMillis = when (val ts = map["seenAt"]) {
                    is Timestamp -> ts.toDate().time
                    is Number -> ts.toLong()
                    else -> 0L
                }
                put(uid, OnlinePresenceEntry(active = active, seenAtMillis = seenAtMillis))
            }
        }

    fun isMemberOnline(
        uid: String,
        nowMs: Long = System.currentTimeMillis(),
        selfActiveUid: String? = null
    ): Boolean {
        if (parsedStatus == OnlineRoomStatus.FINISHED) return false
        if (selfActiveUid != null && uid == selfActiveUid) return true
        val entry = parsedPresence[uid] ?: return false
        if (!entry.active || entry.seenAtMillis <= 0L) return false
        return (nowMs - entry.seenAtMillis) <= ONLINE_GRACE_WINDOW_MS
    }

    val parsedCpuDifficulty: CpuDifficulty
        get() = CpuDifficulty.fromWire(cpuDifficulty)

    val botPlayers: List<OnlinePlayerRecord>
        get() = parsedPlayers.filter { it.bot }

    val humanPlayers: List<OnlinePlayerRecord>
        get() = parsedPlayers.filter { !it.bot }

    fun isMemberSurrendered(uid: String): Boolean =
        uid in surrenderedUids || parsedPlayers.any { it.uid == uid && it.surrendered }

    fun isMemberTimedOut(uid: String): Boolean =
        uid in timedOutUids || parsedPlayers.any { it.uid == uid && it.timedOut }

    fun isMemberEliminated(uid: String): Boolean =
        isMemberSurrendered(uid) || isMemberTimedOut(uid)

    val activeHumanCount: Int
        get() = parsedPlayers.count {
            !it.bot && !it.surrendered && !it.timedOut && it.uid !in surrenderedUids && it.uid !in timedOutUids
        }

    val botCount: Int
        get() = botPlayers.size

    val totalPlayerCount: Int
        get() = maxOf(parsedPlayers.size, memberUids.size)

    val openSeatCount: Int
        get() = (maxPlayers.toInt() - totalPlayerCount).coerceAtLeast(0)

    val maxBotsAllowedNow: Int
        get() = (maxPlayers.toInt() - memberUids.size).coerceAtLeast(0)

    val isCurrentTurnBot: Boolean
        get() = parsedStatus == OnlineRoomStatus.PLAYING && (
            isBotUid(currentTurnUid) ||
                parsedPlayers.getOrNull(currentTurnIndex.toInt())?.bot == true
            )

    val parsedReadyMap: Map<String, Boolean>
        get() = buildMap {
            readyMap.forEach { (uid, raw) ->
                put(uid, raw as? Boolean ?: false)
            }
        }

    val guestUids: List<String>
        get() = memberUids.filter { it != hostUid }

    val readyGuestCount: Int
        get() = guestUids.count { isMemberReady(it) }

    val isRoomFull: Boolean
        get() = totalPlayerCount >= maxPlayers.toInt()

    val isReadyToStart: Boolean
        get() = parsedStatus == OnlineRoomStatus.WAITING &&
            totalPlayerCount >= 2 &&
            (guestUids.isNotEmpty() || botCount > 0) &&
            guestUids.all { isMemberReady(it) }

    fun isMemberReady(uid: String): Boolean {
        if (uid == hostUid || isBotUid(uid)) return true
        return parsedReadyMap[uid] == true
    }

    fun onlineOtherCount(
        currentUserId: String,
        nowMs: Long = System.currentTimeMillis()
    ): Int {
        if (parsedStatus == OnlineRoomStatus.FINISHED) return 0
        return memberUids.count { uid -> uid != currentUserId && isMemberOnline(uid, nowMs) }
    }

    fun toGameState(
        nowMs: Long = System.currentTimeMillis(),
        selfActiveUid: String? = null
    ): GameState? {
        val records = parsedPlayers
        if (records.size < 2 || boardState.length != 121) return null
        val trackPresence = parsedStatus != OnlineRoomStatus.FINISHED
        val playerInfos = records.map { rec ->
            val hasSurrendered = rec.surrendered || rec.uid in surrenderedUids
            val hasTimedOut = rec.timedOut || rec.uid in timedOutUids
            rec.toPlayerInfo(
                isOnline = if (trackPresence && !rec.bot && !hasSurrendered && !hasTimedOut) {
                    isMemberOnline(rec.uid, nowMs, selfActiveUid)
                } else {
                    null
                },
                surrenderedOverride = hasSurrendered,
                timedOutOverride = hasTimedOut
            )
        }
        val board = ChineseCheckersEngine.decodeBoardState(boardState)
        val winner = if (parsedStatus == OnlineRoomStatus.FINISHED && !winnerUid.isNullOrBlank()) {
            records.firstOrNull { it.uid == winnerUid }?.toPlayerInfo()
        } else {
            null
        }

        val parsedLastMove = lastMove?.let { m ->
            val fromQ = (m["fromQ"] as? Number)?.toInt() ?: return@let null
            val fromR = (m["fromR"] as? Number)?.toInt() ?: return@let null
            val toQ = (m["toQ"] as? Number)?.toInt() ?: return@let null
            val toR = (m["toR"] as? Number)?.toInt() ?: return@let null
            val slot = (m["playerSlot"] as? Number)?.toInt() ?: 0
            val rawPath = (m["path"] as? List<*>)?.mapNotNull { entry ->
                val parts = (entry as? String)?.split(",") ?: return@mapNotNull null
                if (parts.size != 2) return@mapNotNull null
                val q = parts[0].toIntOrNull() ?: return@mapNotNull null
                val r = parts[1].toIntOrNull() ?: return@mapNotNull null
                HexCoord(q, r)
            }.orEmpty()
            GameMove(
                from = HexCoord(fromQ, fromR),
                to = HexCoord(toQ, toR),
                path = if (rawPath.size >= 2) rawPath else listOf(HexCoord(fromQ, fromR), HexCoord(toQ, toR)),
                playerSlot = slot
            )
        }

        return GameState(
            board = board,
            players = playerInfos,
            currentTurnIndex = currentTurnIndex.toInt().coerceIn(0, playerInfos.lastIndex),
            winner = winner,
            moveCount = moveCount.toInt(),
            lastMove = parsedLastMove,
            gameMode = parsedGameMode,
            arcane = if (parsedGameMode == GameMode.ARCANE) parsedArcaneState else null,
            turnTimerSeconds = if (parsedGameMode == GameMode.BLITZ) 0 else turnTimer.toInt().coerceAtLeast(0),
            blitz = if (parsedGameMode == GameMode.BLITZ) {
                parsedBlitzState ?: BlitzMatchState.createInitial(playerInfos, initialSeconds = parsedBlitzSeconds)
            } else {
                null
            }
        )
    }

    companion object {
        const val ONLINE_GRACE_WINDOW_MS = 45_000L
        const val BOT_UID_PREFIX = "cpu_"
        private val BOT_UID_REGEX = Regex("^cpu_[1-5]$")

        fun isBotUid(uid: String): Boolean = BOT_UID_REGEX.matches(uid)
    }
}
