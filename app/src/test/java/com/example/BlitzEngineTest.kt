package com.example

import com.example.game.BlitzBonusEvent
import com.example.game.BlitzEngine
import com.example.game.BlitzMatchState
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class BlitzEngineTest {

    private fun twoPlayers(): List<PlayerInfo> = listOf(
        PlayerInfo(slot = 0, name = "Ana", corner = StarCorner.BOTTOM),
        PlayerInfo(slot = 1, name = "Luis", corner = StarCorner.TOP)
    )

    private fun threePlayers(): List<PlayerInfo> = listOf(
        PlayerInfo(slot = 0, name = "Ana", corner = StarCorner.BOTTOM),
        PlayerInfo(slot = 1, name = "Luis", corner = StarCorner.TOP_LEFT),
        PlayerInfo(slot = 2, name = "Sofía", corner = StarCorner.TOP_RIGHT)
    )

    @Test
    fun createInitialState_blitzInitializes20sClocksAndDisablesTurnTimer() {
        val state = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ,
            turnTimerSeconds = 60 // must be forced to 0 in Blitz
        )
        assertEquals(GameMode.BLITZ, state.gameMode)
        assertEquals(0, state.turnTimerSeconds)
        assertNotNull(state.blitz)
        assertEquals(20, state.blitz!!.remainingFor(0))
        assertEquals(20, state.blitz!!.remainingFor(1))
        assertTrue(state.stoneObstacles.isEmpty())
        assertEquals("00:20", BlitzEngine.formatClockMmSs(20))
        assertEquals("00:07", BlitzEngine.formatClockMmSs(7))
        assertEquals("00:00", BlitzEngine.formatClockMmSs(-5))
    }

    @Test
    fun computeForwardJumpBonusSeconds_countsOnlyForwardJumpsAndCapsAt15s() {
        // BOTTOM corner's goal tip is TOP tip = HexCoord(4, -8)
        val corner = StarCorner.BOTTOM

        // Simple adjacent step (distance 1): 0s
        assertEquals(
            0,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(HexCoord(0, 4), HexCoord(0, 3))
            )
        )

        // Backward jump (moving away from TOP tip (4, -8)): 0s
        assertEquals(
            0,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(HexCoord(0, 0), HexCoord(0, 2))
            )
        )

        // Single forward jump: +5s
        assertEquals(
            5,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(HexCoord(0, 4), HexCoord(0, 2))
            )
        )

        // Double forward jump: +10s
        assertEquals(
            10,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(HexCoord(0, 4), HexCoord(0, 2), HexCoord(0, 0))
            )
        )

        // Triple forward jump: +15s
        assertEquals(
            15,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(HexCoord(0, 4), HexCoord(0, 2), HexCoord(0, 0), HexCoord(2, -2))
            )
        )

        // Quadruple forward jump: still capped at +15s
        assertEquals(
            15,
            BlitzEngine.computeForwardJumpBonusSeconds(
                corner,
                listOf(
                    HexCoord(0, 4),
                    HexCoord(0, 2),
                    HexCoord(0, 0),
                    HexCoord(2, -2),
                    HexCoord(2, -4)
                )
            )
        )
    }

    @Test
    fun applyMove_blitzAddsForwardJumpBonusAndEmitsBonusEvent() {
        val base = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ
        )
        // Custom board with a clean forward double-jump for BOTTOM (slot 0)
        val customBoard = mutableMapOf(
            HexCoord(0, 4) to StarCorner.BOTTOM,
            HexCoord(0, 3) to StarCorner.TOP, // bridge 1
            HexCoord(0, 1) to StarCorner.TOP, // bridge 2
            HexCoord(4, -8) to StarCorner.TOP
        )
        val state = base.copy(board = customBoard)
        val moves = ChineseCheckersEngine.getValidMoves(state, HexCoord(0, 4))
        val target = HexCoord(0, 0)
        assertTrue("Expected double jump to (0,0) to be legal", target in moves)

        val next = ChineseCheckersEngine.applyMove(
            state = state,
            from = HexCoord(0, 4),
            to = target,
            activeRemainingSecondsBeforeMove = 12
        )
        assertNotNull(next)
        assertEquals(22, next!!.blitz!!.remainingFor(0))
        assertEquals(20, next.blitz!!.remainingFor(1))
        val event = next.blitz!!.lastBonusEvent
        assertNotNull(event)
        assertEquals(0, event!!.playerSlot)
        assertEquals(10, event.bonusSeconds)
        assertEquals(1, event.seq)
    }

    @Test
    fun applyBlitzTimeout_twoPlayerMatchEndsImmediatelyWithOpponentWinner() {
        val state = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ
        )
        val result = ChineseCheckersEngine.applyBlitzTimeout(state, timedOutSlot = 0)
        assertNotNull(result)
        assertTrue(result!!.matchEnded)
        assertEquals(1, result.winner?.slot)
        assertEquals(0, result.convertedStoneCount)
        assertEquals(0, result.removedOuterCount)
        assertTrue(result.nextState.players[0].isTimedOut)
        assertTrue(result.nextState.players[0].isEliminated)
        assertEquals(0, result.nextState.blitz!!.remainingFor(0))
        assertTrue(result.nextState.stoneObstacles.isEmpty())
    }

    @Test
    fun applyBlitzTimeout_threePlayerMatchPetrifiesCenterHexMarblesIntoJumpableStonesAndRemovesOuterMarbles() {
        val base = ChineseCheckersEngine.createInitialState(
            players = threePlayers(),
            gameMode = GameMode.BLITZ
        )
        // Place slot 1 (TOP_LEFT) with 2 marbles in center hexagon and 2 marbles in outer triangles
        val centerA = HexCoord(0, 0)
        val centerB = HexCoord(1, -1)
        val outerHome = StarCorner.TOP_LEFT.tip
        val outerGoal = StarCorner.TOP_LEFT.opposite().tip
        assertTrue(ChineseCheckersEngine.isCenterHexHole(centerA))
        assertTrue(ChineseCheckersEngine.isCenterHexHole(centerB))
        assertFalse(ChineseCheckersEngine.isCenterHexHole(outerHome))
        assertFalse(ChineseCheckersEngine.isCenterHexHole(outerGoal))

        val board = mapOf(
            HexCoord(0, 1) to StarCorner.BOTTOM,
            centerA to StarCorner.TOP_LEFT,
            centerB to StarCorner.TOP_LEFT,
            outerHome to StarCorner.TOP_LEFT,
            outerGoal to StarCorner.TOP_LEFT,
            StarCorner.TOP_RIGHT.tip to StarCorner.TOP_RIGHT
        )
        val state = base.copy(board = board, currentTurnIndex = 1)

        val result = ChineseCheckersEngine.applyBlitzTimeout(state, timedOutSlot = 1)
        assertNotNull(result)
        assertFalse("3-player match should continue with 2 active players", result!!.matchEnded)
        assertNull(result.winner)
        assertEquals(2, result.convertedStoneCount)
        assertEquals(2, result.removedOuterCount)
        assertEquals(2, result.nextState.currentTurnIndex) // advanced to Sofía
        assertEquals(setOf(centerA, centerB), result.nextState.stoneObstacles)
        assertFalse(centerA in result.nextState.board)
        assertFalse(outerHome in result.nextState.board)
        assertFalse(outerGoal in result.nextState.board)

        // Verify BOTTOM marble at (0, 1) CANNOT land on stone at (0, 0),
        // but CAN jump over stone at (0, 0) to land at (0, -1)!
        val anaTurnState = result.nextState.copy(currentTurnIndex = 0)
        val anaMoves = ChineseCheckersEngine.getValidMoves(anaTurnState, HexCoord(0, 1))
        assertFalse("Cannot land on a neutral stone obstacle", centerA in anaMoves)
        assertTrue("Can jump over a neutral stone obstacle as a bridge", HexCoord(0, -1) in anaMoves)
    }

    @Test
    fun blitzMatchState_firestoreMapRoundTripPreservesClocksStonesAndBonus() {
        val original = BlitzMatchState(
            remainingSecondsBySlot = mapOf(0 to 145, 1 to 0, 2 to 182),
            stoneObstacles = setOf(HexCoord(0, 0), HexCoord(-1, 2)),
            lastBonusEvent = BlitzBonusEvent(seq = 3, playerSlot = 2, bonusSeconds = 10),
            lastTimeoutSlot = 1,
            lastTimeoutName = "Luis"
        )
        val serialized = original.toFirestoreMap()
        val parsed = BlitzMatchState.fromFirestoreMap(serialized)
        assertNotNull(parsed)
        assertEquals(original, parsed)
    }

    @Test
    fun bot_choosesLegalMoveInBlitzWithStoneObstacles() {
        val base = ChineseCheckersEngine.createInitialState(
            players = listOf(
                PlayerInfo(slot = 0, name = "CPU", corner = StarCorner.BOTTOM, isBot = true),
                PlayerInfo(slot = 1, name = "Rival", corner = StarCorner.TOP, isBot = false)
            ),
            gameMode = GameMode.BLITZ
        )
        val stateWithStone = base.copy(
            blitz = base.blitz!!.copy(stoneObstacles = setOf(HexCoord(0, 0), HexCoord(1, 0)))
        )
        val best = ChineseCheckersBot.chooseBestMove(stateWithStone, CpuDifficulty.HARD)
        assertNotNull(best)
        assertFalse(best!!.to in stateWithStone.stoneObstacles)
        val applied = ChineseCheckersEngine.applyMove(
            state = stateWithStone,
            from = best.from,
            to = best.to,
            providedPath = best.path,
            activeRemainingSecondsBeforeMove = 179
        )
        assertNotNull(applied)
    }

    @Test
    fun createInitialState_blitzSupports10s20s30sAndUrgentThresholds() {
        val state10 = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ,
            blitzSeconds = 10
        )
        assertEquals(10, state10.blitz!!.initialClockSeconds)
        assertEquals(10, state10.blitz!!.remainingFor(0))
        assertEquals(5, state10.blitz!!.urgentThresholdSeconds)

        val state20 = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ,
            blitzSeconds = 20
        )
        assertEquals(20, state20.blitz!!.initialClockSeconds)
        assertEquals(7, state20.blitz!!.urgentThresholdSeconds)

        val state30 = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ,
            blitzSeconds = 30
        )
        assertEquals(30, state30.blitz!!.initialClockSeconds)
        assertEquals(30, state30.blitz!!.remainingFor(1))
        assertEquals(8, state30.blitz!!.urgentThresholdSeconds)

        // Unsupported duration falls back safely to 20s
        val fallback = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.BLITZ,
            blitzSeconds = 45
        )
        assertEquals(20, fallback.blitz!!.initialClockSeconds)
        assertEquals(20, fallback.blitz!!.remainingFor(0))

        // Firestore round-trip preserves initSec
        val serialized = state30.blitz!!.toFirestoreMap()
        val restored = BlitzMatchState.fromFirestoreMap(serialized)
        assertNotNull(restored)
        assertEquals(30, restored!!.initialClockSeconds)
    }
}
