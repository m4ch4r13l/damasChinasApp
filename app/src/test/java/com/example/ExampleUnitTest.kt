package com.example

import com.example.game.AnimationSpeed
import com.example.game.AppUiTheme
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.online.OnlineRoom
import com.example.online.OnlineRoomStatus
import com.example.online.RoomChatMessage
import com.example.ui.components.BoardVisualTheme
import com.example.update.AppUpdateChecker
import com.google.firebase.Timestamp
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Date
import kotlin.random.Random

class ExampleUnitTest {

    @Test
    fun cpuDifficulties_allReturnLegalOpeningMoves() {
        val players = listOf(
            PlayerInfo(slot = 0, name = "CPU", corner = StarCorner.BOTTOM, isHost = true, isBot = true),
            PlayerInfo(slot = 1, name = "Jugador", corner = StarCorner.TOP, isHost = false, isBot = false)
        )
        val state = ChineseCheckersEngine.createInitialState(players)

        for (difficulty in CpuDifficulty.entries) {
            val move = ChineseCheckersBot.chooseBestMove(state, difficulty = difficulty, random = Random(42))
            assertNotNull("Expected legal move for $difficulty", move)
            val applied = ChineseCheckersEngine.applyMove(state, move!!.from, move.to, move.path)
            assertNotNull("Expected move to apply cleanly for $difficulty", applied)
        }
    }

    @Test
    fun customizationEnums_roundTripSafely() {
        PlayerAvatar.entries.forEach { avatar ->
            assertEquals(avatar, PlayerAvatar.fromId(avatar.id))
        }
        assertEquals(PlayerAvatar.CROWN, PlayerAvatar.fromId("unknown_id"))

        PieceStyle.entries.forEach { style ->
            assertEquals(style, PieceStyle.fromWire(style.wireValue))
        }
        assertEquals(PieceStyle.CAT_EYE, PieceStyle.fromWire("bad_style"))

        CpuDifficulty.entries.forEach { diff ->
            assertEquals(diff, CpuDifficulty.fromWire(diff.wireValue))
        }
        assertEquals(CpuDifficulty.MEDIUM, CpuDifficulty.fromWire(null))

        AnimationSpeed.entries.forEach { speed ->
            assertEquals(speed, AnimationSpeed.fromWire(speed.wireValue))
        }
        assertEquals(AnimationSpeed.NORMAL, AnimationSpeed.fromWire("ludicrous"))
        assertTrue(AnimationSpeed.SLOW.totalDurationMs(4) > AnimationSpeed.NORMAL.totalDurationMs(4))
        assertTrue(AnimationSpeed.NORMAL.totalDurationMs(4) > AnimationSpeed.FAST.totalDurationMs(4))
        assertTrue(AnimationSpeed.NORMAL.totalDurationMs(4) > AnimationSpeed.NORMAL.totalDurationMs(1))
        assertTrue(AnimationSpeed.NORMAL.totalDurationMs(1) >= AnimationSpeed.NORMAL.hopDurationMs.toLong())

        BoardVisualTheme.entries.forEach { theme ->
            assertEquals(theme, BoardVisualTheme.fromName(theme.name))
        }
        assertEquals(BoardVisualTheme.IMPERIAL_WALNUT, BoardVisualTheme.fromName("invalid"))

        AppUiTheme.entries.forEach { uiTheme ->
            assertEquals(uiTheme, AppUiTheme.fromWire(uiTheme.wireValue))
        }
        assertEquals(AppUiTheme.CLASSIC_GOLD, AppUiTheme.fromWire("unknown_theme"))
    }

    @Test
    fun playerInfo_carriesAvatarId() {
        val player = PlayerInfo(
            slot = 0,
            name = "Ana",
            corner = StarCorner.BOTTOM,
            isHost = true,
            avatarId = PlayerAvatar.LOTUS.id
        )
        assertEquals(PlayerAvatar.LOTUS, PlayerAvatar.fromId(player.avatarId))
        assertEquals(10, PlayerAvatar.entries.size)
        assertEquals(5, AppUiTheme.entries.size)
        assertEquals(15, BoardVisualTheme.entries.size)
        assertEquals(15, PieceStyle.entries.size)
        assertEquals(3, CpuDifficulty.entries.size)
        assertEquals(3, AnimationSpeed.entries.size)
    }

    @Test
    fun offTurnPreviewMoves_returnsLegalDestinationsWithoutAllowingExecution() {
        val players = listOf(
            PlayerInfo(slot = 0, name = "Ana", corner = StarCorner.BOTTOM, isHost = true, isBot = false),
            PlayerInfo(slot = 1, name = "Luis", corner = StarCorner.TOP, isHost = false, isBot = false)
        )
        val state = ChineseCheckersEngine.createInitialState(players)
        // Currently it is Ana's (BOTTOM) turn. Pick a front-row marble belonging to Luis (TOP).
        val luisPieces = state.board.filterValues { it == StarCorner.TOP }.keys
        val luisMovablePiece = luisPieces.first { hole ->
            ChineseCheckersEngine.getPreviewMoves(state, hole, StarCorner.TOP).isNotEmpty()
        }

        val previewMoves = ChineseCheckersEngine.getPreviewMoves(state, luisMovablePiece, StarCorner.TOP)
        assertTrue("Off-turn player should be able to preview moves for their own marble", previewMoves.isNotEmpty())

        // Strict turn enforcement remains intact: getValidMoves and applyMove reject Luis's off-turn piece
        assertTrue(ChineseCheckersEngine.getValidMoves(state, luisMovablePiece).isEmpty())
        val firstDest = previewMoves.keys.first()
        val appliedOffTurn = ChineseCheckersEngine.applyMove(state, luisMovablePiece, firstDest, previewMoves[firstDest])
        assertEquals(null, appliedOffTurn)
    }

    @Test
    fun onlineRoomPresence_respectsFreshnessAndOfflineFlag() {
        val nowMs = 1_700_000_000_000L
        val freshTs = Timestamp(Date(nowMs - 10_000L))
        val staleTs = Timestamp(Date(nowMs - OnlineRoom.ONLINE_GRACE_WINDOW_MS - 5_000L))

        val room = OnlineRoom(
            roomCode = "K7M9P2",
            hostUid = "u1",
            status = OnlineRoomStatus.PLAYING.wireValue,
            memberUids = listOf("u1", "u2", "u3", "u4"),
            presence = mapOf(
                "u1" to mapOf("active" to true, "seenAt" to freshTs),
                "u2" to mapOf("active" to true, "seenAt" to staleTs),
                "u3" to mapOf("active" to false, "seenAt" to freshTs)
            )
        )

        assertTrue(room.isMemberOnline("u1", nowMs))
        assertFalse(room.isMemberOnline("u2", nowMs))
        assertFalse(room.isMemberOnline("u3", nowMs))
        assertFalse(room.isMemberOnline("u4", nowMs))
        assertEquals(0, room.onlineOtherCount("u1", nowMs))
        assertEquals(1, room.onlineOtherCount("u2", nowMs))

        val finishedRoom = room.copy(status = OnlineRoomStatus.FINISHED.wireValue)
        assertFalse(finishedRoom.isMemberOnline("u1", nowMs))
        assertEquals(0, finishedRoom.onlineOtherCount("u2", nowMs))
    }

    @Test
    fun onlineRoomReadiness_andChatCorner_behaveCorrectly() {
        val soloRoom = OnlineRoom(
            roomCode = "R4T8W2",
            hostUid = "host",
            status = OnlineRoomStatus.WAITING.wireValue,
            maxPlayers = 3L,
            memberUids = listOf("host")
        )
        assertTrue(soloRoom.isMemberReady("host"))
        assertFalse(soloRoom.isRoomFull)
        assertFalse(soloRoom.isReadyToStart)
        assertEquals(0, soloRoom.readyGuestCount)

        val partialReadyRoom = soloRoom.copy(
            memberUids = listOf("host", "guest1", "guest2"),
            readyMap = mapOf("guest1" to true, "guest2" to false)
        )
        assertTrue(partialReadyRoom.isRoomFull)
        assertTrue(partialReadyRoom.isMemberReady("guest1"))
        assertFalse(partialReadyRoom.isMemberReady("guest2"))
        assertEquals(1, partialReadyRoom.readyGuestCount)
        assertFalse(partialReadyRoom.isReadyToStart)

        val allReadyRoom = partialReadyRoom.copy(
            readyMap = mapOf("guest1" to true, "guest2" to true)
        )
        assertEquals(2, allReadyRoom.readyGuestCount)
        assertTrue(allReadyRoom.isReadyToStart)

        val playingRoom = allReadyRoom.copy(status = OnlineRoomStatus.PLAYING.wireValue)
        assertFalse(playingRoom.isReadyToStart)

        val msg = RoomChatMessage(
            id = "m1",
            roomCode = "R4T8W2",
            senderUid = "guest1",
            senderName = "Sofía",
            senderCornerId = StarCorner.TOP.id.toLong(),
            text = "¡Listo para jugar!"
        )
        assertEquals(StarCorner.TOP, msg.senderCorner)
    }

    @Test
    fun onlineRoomCpuBots_capacityReadinessAndTurnDetection() {
        val roomWithBots = OnlineRoom(
            roomCode = "B7C4D9",
            hostUid = "host",
            status = OnlineRoomStatus.WAITING.wireValue,
            maxPlayers = 4L,
            cpuDifficulty = CpuDifficulty.HARD.wireValue,
            memberUids = listOf("host", "guest1"),
            players = listOf(
                mapOf("uid" to "host", "name" to "Ana", "slot" to 0L, "cornerId" to 0L, "host" to true),
                mapOf("uid" to "guest1", "name" to "Luis", "slot" to 1L, "cornerId" to 3L, "host" to false),
                mapOf("uid" to "cpu_1", "name" to "CPU 1", "slot" to 2L, "cornerId" to 2L, "host" to false, "bot" to true),
                mapOf("uid" to "cpu_2", "name" to "CPU 2", "slot" to 3L, "cornerId" to 5L, "host" to false, "bot" to true)
            )
        )

        assertEquals(2, roomWithBots.botCount)
        assertEquals(2, roomWithBots.maxBotsAllowedNow)
        assertEquals(4, roomWithBots.totalPlayerCount)
        assertEquals(0, roomWithBots.openSeatCount)
        assertTrue(roomWithBots.isRoomFull)
        assertEquals(CpuDifficulty.HARD, roomWithBots.parsedCpuDifficulty)
        assertTrue(OnlineRoom.isBotUid("cpu_1"))
        assertFalse(OnlineRoom.isBotUid("host"))
        assertTrue(roomWithBots.isMemberReady("cpu_1"))
        // Guest1 has not marked ready yet
        assertFalse(roomWithBots.isReadyToStart)

        val allReadyWithBots = roomWithBots.copy(readyMap = mapOf("guest1" to true))
        assertTrue(allReadyWithBots.isReadyToStart)

        val playingBotTurn = allReadyWithBots.copy(
            status = OnlineRoomStatus.PLAYING.wireValue,
            currentTurnIndex = 2L,
            currentTurnUid = "cpu_1"
        )
        assertTrue(playingBotTurn.isCurrentTurnBot)

        val playingHumanTurn = playingBotTurn.copy(
            currentTurnIndex = 1L,
            currentTurnUid = "guest1"
        )
        assertFalse(playingHumanTurn.isCurrentTurnBot)
    }

    @Test
    fun appUpdateChecker_comparesSemanticVersionsAndValidatesGithubUrls() {
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.0", "1.1.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.1.0", "1.1.1"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.9.0", "1.10.0"))
        assertTrue(AppUpdateChecker.isRemoteVersionNewer("1.1.0", "v2.0.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.1.0", "1.1.0"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.2.0", "1.1.9"))
        assertFalse(AppUpdateChecker.isRemoteVersionNewer("1.1.0", "invalid"))

        assertTrue(
            AppUpdateChecker.isAllowedUpdateUrl(
                "https://raw.githubusercontent.com/user/damas-chinas/main/DamasChinas.apk"
            )
        )
        assertFalse(
            AppUpdateChecker.isAllowedUpdateUrl(
                "http://raw.githubusercontent.com/user/damas-chinas/main/DamasChinas.apk"
            )
        )
        assertFalse(AppUpdateChecker.isAllowedUpdateUrl("https://evil.example.com/DamasChinas.apk"))
        assertFalse(AppUpdateChecker.isAllowedUpdateUrl("javascript:alert(1)"))
    }
}
