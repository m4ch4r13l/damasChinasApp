package com.example

import com.example.game.ArcaneDecoy
import com.example.game.ArcaneEngine
import com.example.game.ArcaneMatchState
import com.example.game.ArcanePower
import com.example.game.ArcanePowerTarget
import com.example.game.ArcaneRune
import com.example.game.ChineseCheckersBot
import com.example.game.ChineseCheckersEngine
import com.example.game.CpuDifficulty
import com.example.game.GameMode
import com.example.game.GameState
import com.example.game.HexCoord
import com.example.game.PlayerInfo
import com.example.game.StarCorner
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class ArcaneEngineTest {

    private fun twoPlayers(botFirst: Boolean = false): List<PlayerInfo> = listOf(
        PlayerInfo(slot = 0, name = "Ana", corner = StarCorner.BOTTOM, isHost = true, isBot = botFirst),
        PlayerInfo(slot = 1, name = "Luis", corner = StarCorner.TOP, isHost = false, isBot = false)
    )

    private fun runesOf(vararg coords: HexCoord, turns: Int = 8, maxTurns: Int = 8): List<ArcaneRune> =
        coords.map { ArcaneRune(coord = it, turnsRemaining = turns, maxTurns = maxTurns) }

    @Test
    fun initialArcaneStateSpawns5RunesStrictlyInsideCenterHexWith4RoundLifespan() {
        val state = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.ARCANE,
            random = Random(42)
        )
        val arcane = state.arcane
        assertNotNull(arcane)
        assertEquals(61, ArcaneEngine.CENTER_HEX_HOLES.size)
        assertEquals(5, arcane!!.runeEntries.size)
        for (entry in arcane.runeEntries) {
            assertTrue("Rune ${entry.coord} must be in center hex", entry.coord in ArcaneEngine.CENTER_HEX_HOLES)
            assertEquals("Rune ${entry.coord} must never be inside any corner triangle", null, ChineseCheckersEngine.holeHomeCorner(entry.coord))
            assertFalse("Rune ${entry.coord} must be unoccupied", entry.coord in state.board)
            assertEquals("2 players * 4 rounds = 8 turns", 8, entry.maxTurns)
            assertEquals(8, entry.turnsRemaining)
            assertEquals(4, entry.remainingSegments)
        }
    }

    @Test
    fun jumpingOverRuneDoesNotCollect_LandingOnRuneCollectsAndCapsAt2() {
        val players = twoPlayers()
        val runeCoord = HexCoord(0, -1)
        val landingPastRune = HexCoord(0, -2)
        val board = mapOf(
            HexCoord(0, 0) to StarCorner.BOTTOM,
            runeCoord to StarCorner.TOP,
            HexCoord(2, 0) to StarCorner.TOP
        )
        val startState = GameState(
            board = board,
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(runeEntries = runesOf(runeCoord, HexCoord(1, 0)))
        )

        // Jump OVER the rune (0,-1) to (0,-2): should NOT collect rune
        val afterJump = ChineseCheckersEngine.applyMove(startState, HexCoord(0, 0), landingPastRune)
        assertNotNull(afterJump)
        assertTrue(runeCoord in afterJump!!.arcane!!.runes)
        assertTrue(afterJump.arcane!!.inventoryFor(0).isEmpty())

        // Now land directly ON rune (1,0) when already holding 2 powers -> replaces oldest, keeps max 2
        val fullInvState = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                runeEntries = runesOf(HexCoord(1, 0)),
                inventories = mapOf(0 to listOf(ArcanePower.FREEZE, ArcanePower.MAGIC_SHIELD))
            )
        )
        val afterLand = ChineseCheckersEngine.applyMove(fullInvState, HexCoord(0, 0), HexCoord(1, 0))
        assertNotNull(afterLand)
        assertFalse(HexCoord(1, 0) in afterLand!!.arcane!!.runes)
        val inv = afterLand.arcane!!.inventoryFor(0)
        assertEquals(2, inv.size)
        assertEquals(ArcanePower.MAGIC_SHIELD, inv.first())
    }

    @Test
    fun runesDecayAcross4RoundsAndRelocateWhenExpired() {
        val players = twoPlayers()
        val originalCoord = HexCoord(2, 0)
        var state = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                runeEntries = listOf(ArcaneRune(coord = originalCoord, turnsRemaining = 8, maxTurns = 8))
            )
        )

        // Round 1 (2 turns): 8 -> 6 turns remaining => 3 segments
        state = ChineseCheckersEngine.applyMove(state, HexCoord(0, 0), HexCoord(-1, 0))!!
        state = ChineseCheckersEngine.applyMove(state, HexCoord(0, -3), HexCoord(1, -3))!!
        assertEquals(3, state.arcane!!.runeEntries.first { it.coord == originalCoord }.remainingSegments)

        // Round 2 (4 turns): 6 -> 4 turns remaining => 2 segments
        state = ChineseCheckersEngine.applyMove(state, HexCoord(-1, 0), HexCoord(0, 0))!!
        state = ChineseCheckersEngine.applyMove(state, HexCoord(1, -3), HexCoord(0, -3))!!
        assertEquals(2, state.arcane!!.runeEntries.first { it.coord == originalCoord }.remainingSegments)

        // Round 3 (6 turns): 4 -> 2 turns remaining => 1 segment (and 3-round respawn refills up to 5)
        state = ChineseCheckersEngine.applyMove(state, HexCoord(0, 0), HexCoord(-1, 0))!!
        state = ChineseCheckersEngine.applyMove(state, HexCoord(0, -3), HexCoord(1, -3))!!
        assertEquals(1, state.arcane!!.runeEntries.first { it.coord == originalCoord }.remainingSegments)
        assertEquals(5, state.arcane!!.runeEntries.size)

        // Round 4 (8 turns): originalCoord expires and relocates elsewhere in center hex
        state = ChineseCheckersEngine.applyMove(state, HexCoord(-1, 0), HexCoord(0, 0))!!
        state = ChineseCheckersEngine.applyMove(state, HexCoord(1, -3), HexCoord(0, -3))!!
        assertFalse("Expired rune should vanish from original tile", originalCoord in state.arcane!!.runes)
        assertEquals("Replacement rune keeps 5 active runes on board", 5, state.arcane!!.runeEntries.size)
        assertTrue(state.arcane!!.runeEntries.all { it.coord in ArcaneEngine.CENTER_HEX_HOLES })
    }

    @Test
    fun phantomJumpAllowsDoubleMarbleAndGapJumps() {
        val players = twoPlayers()
        val board = mapOf(
            HexCoord(0, 0) to StarCorner.BOTTOM,
            HexCoord(0, -1) to StarCorner.TOP,
            HexCoord(0, -2) to StarCorner.TOP,
            HexCoord(1, 0) to StarCorner.TOP
        )
        val base = GameState(
            board = board,
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.PHANTOM_JUMP)))
        )
        assertFalse(HexCoord(0, -3) in ChineseCheckersEngine.getValidMoves(base, HexCoord(0, 0)))

        val cast = ArcaneEngine.applyPower(base, ArcanePower.PHANTOM_JUMP)!!
        val phantomMoves = ChineseCheckersEngine.getValidMoves(cast.nextState, HexCoord(0, 0))
        assertTrue(HexCoord(0, -3) in phantomMoves)
        assertTrue(HexCoord(3, 0) in phantomMoves)
    }

    @Test
    fun doubleStepGrantsSecondSimpleMoveWithDifferentMarble() {
        val players = twoPlayers()
        val board = mapOf(
            HexCoord(0, 0) to StarCorner.BOTTOM,
            HexCoord(2, 0) to StarCorner.BOTTOM,
            HexCoord(0, -3) to StarCorner.TOP
        )
        val base = GameState(
            board = board,
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.DOUBLE_STEP)))
        )
        val cast = ArcaneEngine.applyPower(base, ArcanePower.DOUBLE_STEP)!!
        val afterFirst = ChineseCheckersEngine.applyMove(cast.nextState, HexCoord(0, 0), HexCoord(0, -1))!!
        assertEquals(0, afterFirst.currentTurnIndex)
        assertEquals(HexCoord(0, -1), afterFirst.arcane!!.doubleStepFirstMovedTo)
        assertTrue(ChineseCheckersEngine.getValidMoves(afterFirst, HexCoord(0, -1)).isEmpty())
        val afterSecond = ChineseCheckersEngine.applyMove(afterFirst, HexCoord(2, 0), HexCoord(2, -1))!!
        assertEquals(1, afterSecond.currentTurnIndex)
        assertFalse(afterSecond.arcane!!.doubleStepActive)
    }

    @Test
    fun crossSwapExchangesOwnAndEnemyNonGoalMarblesAndRespectsGoalAndShield() {
        val players = twoPlayers()
        val ownPos = HexCoord(0, 4)
        val enemyPos = HexCoord(0, -2)
        val ownInGoal = StarCorner.BOTTOM.opposite().tip // (0, -8) inside BOTTOM's goal triangle
        val state = GameState(
            board = mapOf(
                ownPos to StarCorner.BOTTOM,
                ownInGoal to StarCorner.BOTTOM,
                enemyPos to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.CROSS_SWAP)))
        )

        // Cannot select a marble already inside its goal triangle
        assertNull(
            ArcaneEngine.applyPower(
                state,
                ArcanePower.CROSS_SWAP,
                ArcanePowerTarget.CoordPair(ownInGoal, enemyPos)
            )
        )

        // Valid swap between ownPos and enemyPos
        val swapped = ArcaneEngine.applyPower(
            state,
            ArcanePower.CROSS_SWAP,
            ArcanePowerTarget.CoordPair(ownPos, enemyPos)
        )!!
        assertFalse(swapped.blockedByShield)
        assertEquals(StarCorner.TOP, swapped.nextState.board[ownPos])
        assertEquals(StarCorner.BOTTOM, swapped.nextState.board[enemyPos])

        // Shielded enemy blocks Cross Swap and consumes shield
        val shielded = state.copy(arcane = state.arcane!!.copy(shieldedSlots = setOf(1)))
        val blocked = ArcaneEngine.applyPower(
            shielded,
            ArcanePower.CROSS_SWAP,
            ArcanePowerTarget.CoordPair(ownPos, enemyPos)
        )!!
        assertTrue(blocked.blockedByShield)
        assertEquals(StarCorner.BOTTOM, blocked.nextState.board[ownPos])
        assertEquals(StarCorner.TOP, blocked.nextState.board[enemyPos])
        assertFalse(blocked.nextState.arcane!!.hasShield(1))
    }

    @Test
    fun decoyAnchorCreatesTemporaryJumpBridgeAndVanishesAtEndOfTurn() {
        val players = twoPlayers()
        val decoyTile = HexCoord(0, -1)
        val base = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(2, -2) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.DECOY_ANCHOR)))
        )
        // Before decoy, (0,0) cannot jump to (0,-2)
        assertFalse(HexCoord(0, -2) in ChineseCheckersEngine.getValidMoves(base, HexCoord(0, 0)))

        // Rejects placement outside center hex
        assertNull(
            ArcaneEngine.applyPower(
                base,
                ArcanePower.DECOY_ANCHOR,
                ArcanePowerTarget.SingleCoord(StarCorner.TOP.tip)
            )
        )

        // Place decoy at (0,-1)
        val withDecoy = ArcaneEngine.applyPower(
            base,
            ArcanePower.DECOY_ANCHOR,
            ArcanePowerTarget.SingleCoord(decoyTile)
        )!!.nextState
        assertEquals(decoyTile, withDecoy.arcane!!.decoy?.coord)

        // Now (0,0) CAN jump over the decoy to (0,-2), and cannot land directly on decoy
        val moves = ChineseCheckersEngine.getValidMoves(withDecoy, HexCoord(0, 0))
        assertTrue("Should jump over decoy to (0,-2)", HexCoord(0, -2) in moves)
        assertFalse("Cannot land on decoy tile", decoyTile in moves)

        // After completing the turn, decoy vanishes automatically
        val afterMove = ChineseCheckersEngine.applyMove(withDecoy, HexCoord(0, 0), HexCoord(0, -2))!!
        assertNull("Decoy must disappear when turn finishes", afterMove.arcane!!.decoy)
    }

    @Test
    fun shoveJumpPushesJumpedEnemyAwayFromItsGoal() {
        val players = twoPlayers()
        val enemyStart = HexCoord(0, -1) // TOP player's goal is BOTTOM tip (0, 8)
        val base = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                enemyStart to StarCorner.TOP,
                HexCoord(3, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.SHOVE_JUMP)))
        )

        val cast = ArcaneEngine.applyPower(base, ArcanePower.SHOVE_JUMP)!!.nextState
        assertTrue(cast.arcane!!.shoveJumpActive)

        // Jump over enemy at (0,-1) from (0,0) -> (0,-2)
        val afterJump = ChineseCheckersEngine.applyMove(cast, HexCoord(0, 0), HexCoord(0, -2))!!
        assertFalse(afterJump.arcane!!.shoveJumpActive)
        assertFalse("Enemy at (0,-1) should have been shoved", afterJump.board[enemyStart] == StarCorner.TOP)
        val movedEnemy = afterJump.board.entries.first { it.value == StarCorner.TOP && it.key != HexCoord(3, -3) }.key
        assertEquals("Shove pushes exactly 1 space", 1, enemyStart.hexDistance(movedEnemy))
        assertTrue(
            "Shoved enemy should be further from its goal (0,8)",
            movedEnemy.hexDistance(StarCorner.BOTTOM.tip) > enemyStart.hexDistance(StarCorner.BOTTOM.tip)
        )
    }

    @Test
    fun powerTheftStealsRandomRivalPowerOrConvertsToDoubleStepWhenNoRivalHasPowers() {
        val players = twoPlayers()

        // Case 1: Rival has a power -> steals it into caster's inventory
        val withRivalPower = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                inventories = mapOf(
                    0 to listOf(ArcanePower.POWER_THEFT),
                    1 to listOf(ArcanePower.FREEZE)
                )
            )
        )
        val stolen = ArcaneEngine.applyPower(
            withRivalPower,
            ArcanePower.POWER_THEFT,
            ArcanePowerTarget.RivalSlot(1),
            random = Random(5)
        )!!
        assertFalse(stolen.blockedByShield)
        assertEquals(listOf(ArcanePower.FREEZE), stolen.nextState.arcane!!.inventoryFor(0))
        assertTrue(stolen.nextState.arcane!!.inventoryFor(1).isEmpty())

        // Case 2: No rival has any powers -> auto-converts into active Paso Doble (DOUBLE_STEP)
        val noRivalPower = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                inventories = mapOf(0 to listOf(ArcanePower.POWER_THEFT))
            )
        )
        val converted = ArcaneEngine.applyPower(
            noRivalPower,
            ArcanePower.POWER_THEFT,
            ArcanePowerTarget.None
        )!!
        assertTrue("Fallback must activate Double Step", converted.nextState.arcane!!.doubleStepActive)
        assertTrue(converted.nextState.arcane!!.inventoryFor(0).isEmpty())
    }

    @Test
    fun pushbackMovesRivalExactly1SpaceBackwardAndShieldBlocksIt() {
        val players = twoPlayers()
        val enemyPos = HexCoord(0, 2)

        // Shield blocks Pushback
        val shielded = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                enemyPos to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                inventories = mapOf(0 to listOf(ArcanePower.PUSHBACK)),
                shieldedSlots = setOf(1)
            )
        )
        val blocked = ArcaneEngine.applyPower(
            shielded,
            ArcanePower.PUSHBACK,
            ArcanePowerTarget.SingleCoord(enemyPos)
        )!!
        assertTrue(blocked.blockedByShield)
        assertEquals(StarCorner.TOP, blocked.nextState.board[enemyPos])
        assertFalse(blocked.nextState.arcane!!.hasShield(1))

        // Unshielded Pushback moves enemy exactly 1 space further from its goal (0,8)
        val unshielded = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                enemyPos to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.PUSHBACK)))
        )
        val pushed = ArcaneEngine.applyPower(
            unshielded,
            ArcanePower.PUSHBACK,
            ArcanePowerTarget.SingleCoord(enemyPos)
        )!!.nextState
        assertFalse(enemyPos in pushed.board)
        val newEnemyPos = pushed.board.entries.first { it.value == StarCorner.TOP }.key
        assertEquals("Pushback must move exactly 1 space", 1, enemyPos.hexDistance(newEnemyPos))
        assertTrue(newEnemyPos.hexDistance(StarCorner.BOTTOM.tip) > enemyPos.hexDistance(StarCorner.BOTTOM.tip))
    }

    @Test
    fun freezeArcaneWallStolenTurnAndGoalMagnetWorkCorrectly() {
        val players = twoPlayers()
        val enemyCoord = HexCoord(0, -1)
        val state = GameState(
            board = mapOf(
                HexCoord(0, 6) to StarCorner.BOTTOM,
                HexCoord(0, 0) to StarCorner.BOTTOM,
                enemyCoord to StarCorner.TOP,
                HexCoord(2, -2) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(
                inventories = mapOf(0 to listOf(ArcanePower.FREEZE, ArcanePower.GOAL_MAGNET))
            )
        )
        val afterFreeze = ArcaneEngine.applyPower(
            state,
            ArcanePower.FREEZE,
            ArcanePowerTarget.SingleCoord(enemyCoord)
        )!!.nextState
        assertTrue(HexCoord(0, -2) in ChineseCheckersEngine.getValidMoves(afterFreeze, HexCoord(0, 0)))

        val afterMagnet = ArcaneEngine.applyPower(afterFreeze, ArcanePower.GOAL_MAGNET)!!.nextState
        assertFalse(HexCoord(0, 6) in afterMagnet.board)
        assertTrue(HexCoord(0, 4) in afterMagnet.board)

        val p1Turn = ChineseCheckersEngine.applyMove(afterMagnet, HexCoord(0, 0), HexCoord(1, 0))!!
        assertEquals(1, p1Turn.currentTurnIndex)
        assertTrue(ChineseCheckersEngine.getValidMoves(p1Turn, enemyCoord).isEmpty())

        // Arcane Wall blocks landing & jumping
        val wallState = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            arcane = ArcaneMatchState(inventories = mapOf(0 to listOf(ArcanePower.ARCANE_WALL, ArcanePower.STOLEN_TURN)))
        )
        val afterWall = ArcaneEngine.applyPower(
            wallState,
            ArcanePower.ARCANE_WALL,
            ArcanePowerTarget.SingleCoord(HexCoord(0, -1))
        )!!.nextState
        val wallMoves = ChineseCheckersEngine.getValidMoves(afterWall, HexCoord(0, 0))
        assertFalse(HexCoord(0, -1) in wallMoves)
        assertFalse(HexCoord(0, -2) in wallMoves)

        // Stolen Turn skips rival in 2-player game
        val stolen = ArcaneEngine.applyPower(afterWall, ArcanePower.STOLEN_TURN, ArcanePowerTarget.RivalSlot(1))!!.nextState
        val afterTurn = ChineseCheckersEngine.applyMove(stolen, HexCoord(0, 0), HexCoord(1, 0))!!
        assertEquals(0, afterTurn.currentTurnIndex)
    }

    @Test
    fun turnTimeoutSkipsActivePlayerClearsDecoyAndTicksRunes() {
        val players = twoPlayers()
        val runeCoord = HexCoord(2, 0)
        val state = GameState(
            board = mapOf(
                HexCoord(0, 0) to StarCorner.BOTTOM,
                HexCoord(0, -3) to StarCorner.TOP
            ),
            players = players,
            currentTurnIndex = 0,
            gameMode = GameMode.ARCANE,
            turnTimerSeconds = 60,
            arcane = ArcaneMatchState(
                runeEntries = listOf(ArcaneRune(coord = runeCoord, turnsRemaining = 8, maxTurns = 8)),
                shoveJumpActive = true,
                decoy = ArcaneDecoy(HexCoord(0, -1), 0, StarCorner.BOTTOM)
            )
        )
        val afterTimeout = ChineseCheckersEngine.applyTurnTimeout(state, Random(11))!!
        assertEquals(1, afterTimeout.currentTurnIndex)
        assertEquals(0, afterTimeout.moveCount)
        assertFalse(afterTimeout.arcane!!.shoveJumpActive)
        assertNull(afterTimeout.arcane!!.decoy)
        assertEquals(7, afterTimeout.arcane!!.runeEntries.first { it.coord == runeCoord }.turnsRemaining)
    }

    @Test
    fun firestoreRoundTripPreservesRunesDecoyAndShoveJump() {
        val original = ChineseCheckersEngine.createInitialState(
            players = twoPlayers(),
            gameMode = GameMode.ARCANE,
            random = Random(99)
        )
        val withExtras = original.copy(
            arcane = original.arcane!!.copy(
                inventories = mapOf(0 to listOf(ArcanePower.CROSS_SWAP, ArcanePower.POWER_THEFT)),
                shieldedSlots = setOf(1),
                skippedSlots = setOf(0),
                phantomJumpActive = true,
                shoveJumpActive = true,
                decoy = ArcaneDecoy(HexCoord(0, -1), 0, StarCorner.BOTTOM)
            )
        )
        val map = withExtras.arcane!!.toFirestoreMap()
        val decoded = ArcaneMatchState.fromFirestoreMap(map)
        assertNotNull(decoded)
        assertEquals(withExtras.arcane!!.runeEntries, decoded!!.runeEntries)
        assertEquals(withExtras.arcane!!.inventories, decoded.inventories)
        assertEquals(withExtras.arcane!!.shieldedSlots, decoded.shieldedSlots)
        assertEquals(withExtras.arcane!!.skippedSlots, decoded.skippedSlots)
        assertEquals(withExtras.arcane!!.phantomJumpActive, decoded.phantomJumpActive)
        assertEquals(withExtras.arcane!!.shoveJumpActive, decoded.shoveJumpActive)
        assertEquals(withExtras.arcane!!.decoy, decoded.decoy)
    }

    @Test
    fun cpuBotUsesNewArcanePowersIntelligentlyAndExecutesLegalMove() {
        val players = twoPlayers(botFirst = true)
        val base = ChineseCheckersEngine.createInitialState(
            players = players,
            gameMode = GameMode.ARCANE,
            random = Random(123)
        )
        val withCrossSwap = base.copy(
            arcane = base.arcane!!.copy(
                inventories = mapOf(0 to listOf(ArcanePower.CROSS_SWAP))
            )
        )
        val choice = ChineseCheckersBot.chooseArcanePowerAction(
            state = withCrossSwap,
            difficulty = CpuDifficulty.HARD,
            random = Random(123)
        )
        assertNotNull("Hard CPU should cast Cross Swap when beneficial", choice)
        assertEquals(ArcanePower.CROSS_SWAP, choice!!.power)
        val cast = ArcaneEngine.applyPower(withCrossSwap, choice.power, choice.target)
        assertNotNull(cast)
        assertNotEquals(withCrossSwap.board, cast!!.nextState.board)

        val move = ChineseCheckersBot.chooseBestMove(cast.nextState, CpuDifficulty.HARD)
        assertNotNull(move)
    }
}
