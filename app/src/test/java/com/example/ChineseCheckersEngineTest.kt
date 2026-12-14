package com.example

import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class ChineseCheckersEngineTest {

    @Test
    fun boardHasExact121HolesAndSix10HoleCorners() {
        assertEquals(121, ChineseCheckersEngine.ALL_HOLES.size)
        for (corner in StarCorner.entries) {
            val holes = ChineseCheckersEngine.CORNER_HOLES[corner].orEmpty()
            assertEquals("Corner ${corner.name} must have 10 holes", 10, holes.size)
            assertTrue("Tip must belong to corner ${corner.name}", corner.tip in holes)
            val (tx, ty) = corner.tip.toNormalizedPoint()
            assertEquals(12.0, hypot(tx.toDouble(), ty.toDouble()), 0.01)
        }
    }

    @Test
    fun supportsSingleStepAndMultiHopChainJumps() {
        val players = listOf(
            PlayerInfo(0, "Ana", StarCorner.BOTTOM, isHost = true),
            PlayerInfo(1, "Luis", StarCorner.TOP, isHost = false)
        )
        // Custom board with a clean 2-jump chain: (0,0) jumps over (0,-1) to (0,-2), then over (1,-2) to (2,-2)
        val board = mapOf(
            HexCoord(0, 0) to StarCorner.BOTTOM,
            HexCoord(0, -1) to StarCorner.TOP,
            HexCoord(1, -2) to StarCorner.BOTTOM
        )
        val state = com.example.game.GameState(board = board, players = players, currentTurnIndex = 0)
        val moves = ChineseCheckersEngine.getValidMoves(state, HexCoord(0, 0))

        // Adjacent step
        assertTrue(HexCoord(1, 0) in moves)
        // First jump
        assertEquals(listOf(HexCoord(0, 0), HexCoord(0, -2)), moves[HexCoord(0, -2)])
        // Chained second jump
        assertEquals(
            listOf(HexCoord(0, 0), HexCoord(0, -2), HexCoord(2, -2)),
            moves[HexCoord(2, -2)]
        )
    }

    @Test
    fun detectsVictoryWhenAll10MarblesReachOppositeTriangle() {
        val players = listOf(
            PlayerInfo(0, "Ana", StarCorner.BOTTOM, isHost = true),
            PlayerInfo(1, "Luis", StarCorner.TOP, isHost = false)
        )
        val topHoles = ChineseCheckersEngine.CORNER_HOLES[StarCorner.TOP]!!.toList()
        // Place 9 of Ana's marbles already in TOP, and the 10th marble 1 step outside the last TOP hole
        val missingGoalHole = topHoles.first { hole ->
            HexCoord.DIRECTIONS.any { d ->
                val n = hole + d
                n in ChineseCheckersEngine.ALL_HOLES && n !in topHoles
            }
        }
        val approachHole = HexCoord.DIRECTIONS
            .map { missingGoalHole + it }
            .first { it in ChineseCheckersEngine.ALL_HOLES && it !in topHoles }

        val board = mutableMapOf<HexCoord, StarCorner>()
        for (h in topHoles) {
            if (h != missingGoalHole) board[h] = StarCorner.BOTTOM
        }
        board[approachHole] = StarCorner.BOTTOM
        board[StarCorner.BOTTOM.tip] = StarCorner.TOP

        val state = com.example.game.GameState(board = board, players = players, currentTurnIndex = 0)
        assertNull(state.winner)

        val winningState = ChineseCheckersEngine.applyMove(state, approachHole, missingGoalHole)
        assertNotNull(winningState)
        assertEquals(players[0], winningState!!.winner)
        assertEquals(10, ChineseCheckersEngine.progressCount(winningState, StarCorner.BOTTOM))
    }

    @Test
    fun botChoosesLegalOpeningMove() {
        val players = listOf(
            PlayerInfo(0, "CPU", StarCorner.BOTTOM, isBot = true),
            PlayerInfo(1, "Rival", StarCorner.TOP)
        )
        val state = ChineseCheckersEngine.createInitialState(players)
        val move = ChineseCheckersBot.chooseBestMove(state)
        assertNotNull(move)
        val next = ChineseCheckersEngine.applyMove(state, move!!.from, move.to)
        assertNotNull(next)
        assertEquals(1, next!!.moveCount)
    }

    @Test
    fun canonicalBoardStateEncodesAndDecodes121HolesExactly() {
        val players = StarCorner.cornersForPlayerCount(6).mapIndexed { index, corner ->
            PlayerInfo(index, "P$index", corner)
        }
        val state = ChineseCheckersEngine.createInitialState(players)
        val encoded = ChineseCheckersEngine.encodeBoardState(state.board)
        assertEquals(121, encoded.length)
        assertTrue(encoded.matches(Regex("^[.0-5]{121}$")))
        val decoded = ChineseCheckersEngine.decodeBoardState(encoded)
        assertEquals(state.board, decoded)
    }

    @Test
    fun colorConfigSupports2PlayerLineAndSideChoice() {
        val base = com.example.game.BoardColorConfig(playerCount = 2)
        // Default line is Red-Blue (BOTTOM, TOP), preferred BOTTOM (Rojo)
        assertEquals(listOf(StarCorner.BOTTOM, StarCorner.TOP), base.orderedCornersForPlayers())

        // User chooses Azul (TOP) on the Red-Blue line -> player 1 is Azul, opponent is Rojo
        val pickBlue = base.selectCorner(StarCorner.TOP)
        assertEquals(listOf(StarCorner.TOP, StarCorner.BOTTOM), pickBlue.orderedCornersForPlayers())

        // User switches to Green-Teal line and picks Turquesa (BOTTOM_RIGHT)
        val pickTeal = base.selectAxis(com.example.game.ColorAxis.GREEN_TEAL)
            .selectCorner(StarCorner.BOTTOM_RIGHT)
        assertEquals(listOf(StarCorner.BOTTOM_RIGHT, StarCorner.TOP_LEFT), pickTeal.orderedCornersForPlayers())
    }

    @Test
    fun colorConfigSupports4PlayerDualLineAndSeatChoice() {
        val four = com.example.game.BoardColorConfig(playerCount = 2)
            .withPlayerCount(4)
            .selectAxis(com.example.game.ColorAxis.RED_BLUE)
            .selectAxis(com.example.game.ColorAxis.GREEN_TEAL)
            .selectCorner(StarCorner.TOP_LEFT) // Verde

        val ordered = four.orderedCornersForPlayers()
        assertEquals(4, ordered.size)
        assertEquals(StarCorner.TOP_LEFT, ordered.first())
        assertEquals(
            setOf(StarCorner.BOTTOM, StarCorner.TOP, StarCorner.TOP_LEFT, StarCorner.BOTTOM_RIGHT),
            ordered.toSet()
        )
    }
}

