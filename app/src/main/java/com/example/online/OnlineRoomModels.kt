package com.example.online

import androidx.annotation.Keep
import com.example.game.ChineseCheckersEngine
import com.example.game.GameMove
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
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

@Keep
@IgnoreExtraProperties
data class OnlinePlayerRecord(
    val uid: String = "",
    val name: String = "",
    val slot: Long = 0L,
    val cornerId: Long = 0L,
    val host: Boolean = false,
    val avatarId: String = ""
) {
    fun toPlayerInfo(): PlayerInfo = PlayerInfo(
        slot = slot.toInt(),
        name = name.ifBlank { "Jugador ${slot + 1}" },
        corner = StarCorner.fromId(cornerId.toInt()),
        isHost = host,
        isBot = false,
        avatarId = avatarId
    )

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put("uid", uid)
        put("name", name.take(18).ifBlank { "Jugador" })
        put("slot", slot)
        put("cornerId", cornerId)
        put("host", host)
        if (avatarId.isNotBlank()) put("avatarId", avatarId.take(24))
    }

    companion object {
        fun fromRawMap(map: Map<*, *>): OnlinePlayerRecord = OnlinePlayerRecord(
            uid = map["uid"] as? String ?: "",
            name = map["name"] as? String ?: "Jugador",
            slot = (map["slot"] as? Number)?.toLong() ?: 0L,
            cornerId = (map["cornerId"] as? Number)?.toLong() ?: 0L,
            host = map["host"] as? Boolean ?: false,
            avatarId = map["avatarId"] as? String ?: ""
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
    val maxPlayers: Long = 2L,
    val memberUids: List<String> = emptyList(),
    val players: List<Map<String, Any?>> = emptyList(),
    val activeCorners: List<Long> = emptyList(),
    val boardState: String = "",
    val currentTurnIndex: Long = 0L,
    val currentTurnUid: String = "",
    val moveCount: Long = 0L,
    val lastMove: Map<String, Any?>? = null,
    val winnerUid: String? = null,
    val winnerName: String? = null,
    val endReason: String? = null,
    val endedByUid: String? = null,
    val endedByName: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: OnlineRoomStatus
        get() = OnlineRoomStatus.fromWire(status)

    val isResigned: Boolean
        get() = parsedStatus == OnlineRoomStatus.FINISHED && endReason == "resign"

    val isTerminated: Boolean
        get() = parsedStatus == OnlineRoomStatus.FINISHED && (endReason == "terminated" || winnerUid.isNullOrBlank())

    val parsedPlayers: List<OnlinePlayerRecord>
        get() = players.map { OnlinePlayerRecord.fromRawMap(it) }

    val parsedActiveCorners: List<StarCorner>
        get() {
            val fromDoc = activeCorners.map { StarCorner.fromId(it.toInt()) }.distinct().sortedBy { it.id }
            return if (fromDoc.size >= 2) fromDoc else StarCorner.cornersForPlayerCount(maxPlayers.toInt())
        }

    fun toGameState(): GameState? {
        val records = parsedPlayers
        if (records.size < 2 || boardState.length != 121) return null
        val playerInfos = records.map { it.toPlayerInfo() }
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
            lastMove = parsedLastMove
        )
    }
}
