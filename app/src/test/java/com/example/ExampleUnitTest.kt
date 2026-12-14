package com.example

import com.example.game.AnimationSpeed
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.CpuDifficulty
import com.example.game.PieceStyle
import com.example.game.PlayerAvatar
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import com.example.ui.components.BoardVisualTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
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
        assertTrue(PlayerAvatar.entries.size == 10)
        assertTrue(PieceStyle.entries.size == 4)
        assertTrue(CpuDifficulty.entries.size == 3)
        assertTrue(AnimationSpeed.entries.size == 3)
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
}
