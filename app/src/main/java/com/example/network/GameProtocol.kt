package com.example.network

import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import org.json.JSONArray
import org.json.JSONObject

sealed interface ProtocolMessage {
    data class Join(val playerName: String, val avatarId: String = "") : ProtocolMessage
    data class SelectCorner(val cornerId: Int) : ProtocolMessage
    data class LobbyUpdate(
        val hostName: String,
        val yourSlot: Int,
        val players: List<PlayerInfo>,
        val activeCorners: List<StarCorner>,
        val transportLabel: String
    ) : ProtocolMessage
    data class StartGame(val players: List<PlayerInfo>) : ProtocolMessage
    data class MoveAction(
        val playerSlot: Int,
        val from: HexCoord,
        val to: HexCoord,
        val path: List<HexCoord>
    ) : ProtocolMessage
    data class Rematch(val players: List<PlayerInfo>) : ProtocolMessage
    data class EndMatch(
        val actorSlot: Int,
        val actorName: String,
        val isResign: Boolean
    ) : ProtocolMessage
    data class ChatMessage(
        val senderSlot: Int,
        val senderName: String,
        val senderCornerId: Int,
        val senderAvatarId: String = "",
        val text: String
    ) : ProtocolMessage
    data class SystemNotice(val message: String, val isFatal: Boolean = false) : ProtocolMessage
}

object GameProtocol {

    fun encode(message: ProtocolMessage): String {
        val json = JSONObject()
        when (message) {
            is ProtocolMessage.Join -> {
                json.put("type", "JOIN")
                json.put("name", message.playerName)
                if (message.avatarId.isNotBlank()) json.put("avatar", message.avatarId)
            }
            is ProtocolMessage.SelectCorner -> {
                json.put("type", "SELECT_CORNER")
                json.put("corner", message.cornerId)
            }
            is ProtocolMessage.LobbyUpdate -> {
                json.put("type", "LOBBY")
                json.put("hostName", message.hostName)
                json.put("yourSlot", message.yourSlot)
                json.put("transport", message.transportLabel)
                json.put("players", encodePlayers(message.players))
                val cornersArr = JSONArray()
                for (c in message.activeCorners) cornersArr.put(c.id)
                json.put("activeCorners", cornersArr)
            }
            is ProtocolMessage.StartGame -> {
                json.put("type", "START")
                json.put("players", encodePlayers(message.players))
            }
            is ProtocolMessage.MoveAction -> {
                json.put("type", "MOVE")
                json.put("slot", message.playerSlot)
                json.put("fromQ", message.from.q)
                json.put("fromR", message.from.r)
                json.put("toQ", message.to.q)
                json.put("toR", message.to.r)
                val pathArray = JSONArray()
                for (step in message.path) {
                    val item = JSONArray()
                    item.put(step.q)
                    item.put(step.r)
                    pathArray.put(item)
                }
                json.put("path", pathArray)
            }
            is ProtocolMessage.Rematch -> {
                json.put("type", "REMATCH")
                json.put("players", encodePlayers(message.players))
            }
            is ProtocolMessage.EndMatch -> {
                json.put("type", "END_MATCH")
                json.put("slot", message.actorSlot)
                json.put("name", message.actorName)
                json.put("resign", message.isResign)
            }
            is ProtocolMessage.ChatMessage -> {
                json.put("type", "CHAT")
                json.put("slot", message.senderSlot)
                json.put("name", message.senderName)
                json.put("corner", message.senderCornerId)
                if (message.senderAvatarId.isNotBlank()) json.put("avatar", message.senderAvatarId)
                json.put("text", message.text)
            }
            is ProtocolMessage.SystemNotice -> {
                json.put("type", "NOTICE")
                json.put("message", message.message)
                json.put("fatal", message.isFatal)
            }
        }
        return json.toString()
    }

    fun decode(rawLine: String): ProtocolMessage? {
        return runCatching {
            val json = JSONObject(rawLine)
            when (json.optString("type")) {
                "JOIN" -> ProtocolMessage.Join(
                    playerName = json.optString("name", "Jugador").trim().ifBlank { "Jugador" },
                    avatarId = json.optString("avatar", "")
                )
                "SELECT_CORNER" -> ProtocolMessage.SelectCorner(
                    cornerId = json.optInt("corner", 0).coerceIn(0, 5)
                )
                "LOBBY" -> {
                    val players = decodePlayers(json.optJSONArray("players"))
                    val rawCorners = json.optJSONArray("activeCorners")
                    val activeCorners = if (rawCorners != null && rawCorners.length() >= 2) {
                        buildList {
                            for (i in 0 until rawCorners.length()) {
                                add(StarCorner.fromId(rawCorners.optInt(i, 0)))
                            }
                        }
                    } else {
                        StarCorner.cornersForPlayerCount(players.size.coerceAtLeast(2))
                    }
                    ProtocolMessage.LobbyUpdate(
                        hostName = json.optString("hostName", "Anfitrión"),
                        yourSlot = json.optInt("yourSlot", 0),
                        players = players,
                        activeCorners = activeCorners,
                        transportLabel = json.optString("transport", "Multijugador")
                    )
                }
                "START" -> ProtocolMessage.StartGame(
                    players = decodePlayers(json.optJSONArray("players"))
                )
                "MOVE" -> {
                    val from = HexCoord(json.getInt("fromQ"), json.getInt("fromR"))
                    val to = HexCoord(json.getInt("toQ"), json.getInt("toR"))
                    val pathArray = json.optJSONArray("path")
                    val path = buildList {
                        if (pathArray != null) {
                            for (i in 0 until pathArray.length()) {
                                val pair = pathArray.optJSONArray(i)
                                if (pair != null && pair.length() >= 2) {
                                    add(HexCoord(pair.getInt(0), pair.getInt(1)))
                                }
                            }
                        }
                    }
                    ProtocolMessage.MoveAction(
                        playerSlot = json.optInt("slot", 0),
                        from = from,
                        to = to,
                        path = path
                    )
                }
                "REMATCH" -> ProtocolMessage.Rematch(
                    players = decodePlayers(json.optJSONArray("players"))
                )
                "END_MATCH" -> ProtocolMessage.EndMatch(
                    actorSlot = json.optInt("slot", 0),
                    actorName = json.optString("name", "Jugador").trim().ifBlank { "Jugador" },
                    isResign = json.optBoolean("resign", true)
                )
                "CHAT" -> {
                    val cleanText = json.optString("text", "").trim().take(240)
                    if (cleanText.isEmpty()) null
                    else ProtocolMessage.ChatMessage(
                        senderSlot = json.optInt("slot", 0),
                        senderName = json.optString("name", "Jugador").trim().ifBlank { "Jugador" }.take(18),
                        senderCornerId = json.optInt("corner", 0).coerceIn(0, 5),
                        senderAvatarId = json.optString("avatar", "").take(24),
                        text = cleanText
                    )
                }
                "NOTICE" -> ProtocolMessage.SystemNotice(
                    message = json.optString("message", ""),
                    isFatal = json.optBoolean("fatal", false)
                )
                else -> null
            }
        }.getOrNull()
    }

    private fun encodePlayers(players: List<PlayerInfo>): JSONArray {
        val array = JSONArray()
        for (p in players) {
            val obj = JSONObject()
            obj.put("slot", p.slot)
            obj.put("name", p.name)
            obj.put("corner", p.corner.id)
            obj.put("isHost", p.isHost)
            obj.put("isBot", p.isBot)
            if (p.avatarId.isNotBlank()) obj.put("avatar", p.avatarId)
            array.put(obj)
        }
        return array
    }

    private fun decodePlayers(array: JSONArray?): List<PlayerInfo> {
        if (array == null) return emptyList()
        return buildList {
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                add(
                    PlayerInfo(
                        slot = obj.optInt("slot", i),
                        name = obj.optString("name", "Jugador ${i + 1}"),
                        corner = StarCorner.fromId(obj.optInt("corner", 0)),
                        isHost = obj.optBoolean("isHost", false),
                        isBot = obj.optBoolean("isBot", false),
                        avatarId = obj.optString("avatar", "")
                    )
                )
            }
        }
    }
}
