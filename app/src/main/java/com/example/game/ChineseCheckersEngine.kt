package com.example.game

import kotlin.math.abs

object ChineseCheckersEngine {

    /**
     * Exact 121-hole 6-pointed Chinese Checkers star board.
     * Center hexagon (61 holes): |q| <= 4 && |r| <= 4 && |s| <= 4.
     * Six triangular points (10 holes each): exactly one axis has magnitude 5..8 while the other two are <= 4.
     */
    val ALL_HOLES: Set<HexCoord> by lazy {
        buildSet {
            for (q in -8..8) {
                for (r in -8..8) {
                    val coord = HexCoord(q, r)
                    if (isValidStarHole(coord)) {
                        add(coord)
                    }
                }
            }
        }
    }

    val CORNER_HOLES: Map<StarCorner, Set<HexCoord>> by lazy {
        StarCorner.entries.associateWith { corner ->
            ALL_HOLES.filterTo(linkedSetOf()) { holeHomeCorner(it) == corner }
        }
    }

    fun isValidStarHole(coord: HexCoord): Boolean {
        val aq = abs(coord.q)
        val ar = abs(coord.r)
        val asCoord = abs(coord.s)
        if (aq > 8 || ar > 8 || asCoord > 8) return false
        val withinCenterCount = (if (aq <= 4) 1 else 0) +
            (if (ar <= 4) 1 else 0) +
            (if (asCoord <= 4) 1 else 0)
        return withinCenterCount >= 2
    }

    fun holeHomeCorner(coord: HexCoord): StarCorner? {
        if (!isValidStarHole(coord)) return null
        return when {
            coord.r > 4 -> StarCorner.BOTTOM
            coord.q < -4 -> StarCorner.BOTTOM_LEFT
            coord.s > 4 -> StarCorner.TOP_LEFT
            coord.r < -4 -> StarCorner.TOP
            coord.q > 4 -> StarCorner.TOP_RIGHT
            coord.s < -4 -> StarCorner.BOTTOM_RIGHT
            else -> null
        }
    }

    fun isCenterHexHole(coord: HexCoord): Boolean =
        isValidStarHole(coord) && holeHomeCorner(coord) == null

    fun createInitialState(
        players: List<PlayerInfo>,
        gameMode: GameMode = GameMode.CLASSIC,
        turnTimerSeconds: Int = 0,
        blitzSeconds: Int = BlitzMatchState.INITIAL_CLOCK_SECONDS,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): GameState {
        require(players.size in 2..6) { "Se requieren entre 2 y 6 jugadores." }
        val board = mutableMapOf<HexCoord, StarCorner>()
        for (player in players) {
            val homeHoles = CORNER_HOLES[player.corner].orEmpty()
            for (hole in homeHoles) {
                board[hole] = player.corner
            }
        }
        val arcane = if (gameMode == GameMode.ARCANE) {
            ArcaneEngine.createInitialArcaneState(
                board = board,
                activePlayerCount = players.size,
                random = random
            )
        } else {
            null
        }
        val blitz = if (gameMode == GameMode.BLITZ) {
            BlitzMatchState.createInitial(players, initialSeconds = blitzSeconds)
        } else {
            null
        }
        val effectiveTurnTimer = if (gameMode == GameMode.BLITZ) 0 else turnTimerSeconds
        return GameState(
            board = board,
            players = players,
            currentTurnIndex = 0,
            winner = null,
            moveCount = 0,
            lastMove = null,
            gameMode = gameMode,
            arcane = arcane,
            turnTimerSeconds = effectiveTurnTimer,
            blitz = blitz
        )
    }

    /**
     * Computes all legal destinations for the marble at [from] during the active player's turn,
     * returning a map from destination coordinate to the hop path starting with [from] and ending at the destination.
     */
    fun getValidMoves(state: GameState, from: HexCoord): Map<HexCoord, List<HexCoord>> {
        if (state.winner != null) return emptyMap()
        if (state.currentPlayer.isEliminated) return emptyMap()
        val owner = state.board[from] ?: return emptyMap()
        if (owner != state.currentPlayer.corner) return emptyMap()
        val arcane = state.arcane
        if (arcane != null) {
            if (arcane.isFrozen(from)) return emptyMap()
            if (arcane.doubleStepActive && arcane.doubleStepFirstMovedTo == from) return emptyMap()
        }
        val wallCoords = arcane?.walls?.mapTo(hashSetOf()) { it.coord }.orEmpty()
        val phantomJump = arcane?.phantomJumpActive == true
        val simpleOnly = arcane?.doubleStepActive == true && arcane.doubleStepFirstMovedTo != null
        val decoyCoord = arcane?.decoy?.coord
        return computeMovesFromBoard(
            board = state.board,
            from = from,
            wallCoords = wallCoords,
            stoneObstacles = state.stoneObstacles,
            decoyCoord = decoyCoord,
            phantomJump = phantomJump,
            simpleOnly = simpleOnly
        )
    }

    /**
     * Computes preview destinations for a marble owned by [ownerCorner] even when it is not
     * currently their turn. Used strictly for read-only move planning on the board.
     */
    fun getPreviewMoves(
        state: GameState,
        from: HexCoord,
        ownerCorner: StarCorner
    ): Map<HexCoord, List<HexCoord>> {
        if (state.winner != null) return emptyMap()
        val owner = state.board[from] ?: return emptyMap()
        if (owner != ownerCorner) return emptyMap()
        val arcane = state.arcane
        if (arcane?.isFrozen(from) == true) return emptyMap()
        val wallCoords = arcane?.walls?.mapTo(hashSetOf()) { it.coord }.orEmpty()
        return computeMovesFromBoard(
            board = state.board,
            from = from,
            wallCoords = wallCoords,
            stoneObstacles = state.stoneObstacles,
            decoyCoord = arcane?.decoy?.coord,
            phantomJump = false,
            simpleOnly = false
        )
    }

    private fun computeMovesFromBoard(
        board: Map<HexCoord, StarCorner>,
        from: HexCoord,
        wallCoords: Set<HexCoord> = emptySet(),
        stoneObstacles: Set<HexCoord> = emptySet(),
        decoyCoord: HexCoord? = null,
        phantomJump: Boolean = false,
        simpleOnly: Boolean = false
    ): Map<HexCoord, List<HexCoord>> {
        val result = linkedMapOf<HexCoord, List<HexCoord>>()
        fun isJumpableStone(coord: HexCoord): Boolean =
            (coord in board || coord in stoneObstacles || coord == decoyCoord) && coord !in wallCoords

        fun isOpenLanding(coord: HexCoord): Boolean =
            coord in ALL_HOLES && coord !in board && coord !in stoneObstacles && coord != decoyCoord && coord !in wallCoords

        // 1. Single-step moves to adjacent empty non-walled holes
        for (dir in HexCoord.DIRECTIONS) {
            val adjacent = from + dir
            if (isOpenLanding(adjacent)) {
                result[adjacent] = listOf(from, adjacent)
            }
        }

        // 2. Jumps over adjacent occupied holes or active Decoy Anchor (frozen marbles CAN be jumped over; walls CANNOT)
        if (simpleOnly) {
            for (dir in HexCoord.DIRECTIONS) {
                val mid = from + dir
                if (!isJumpableStone(mid)) continue
                val landing = mid + dir
                if (isOpenLanding(landing)) {
                    result[landing] = listOf(from, landing)
                }
            }
            return result
        }

        val visited = hashSetOf(from)
        val queue = ArrayDeque<Pair<HexCoord, List<HexCoord>>>()
        queue.add(from to listOf(from))

        while (queue.isNotEmpty()) {
            val (current, path) = queue.removeFirst()
            for (dir in HexCoord.DIRECTIONS) {
                val m1 = current + dir
                val m2 = m1 + dir

                // Standard 1-marble (or decoy) jump: current -> m1 (occupied/decoy) -> m2 (empty)
                if (isJumpableStone(m1) && isOpenLanding(m2) && m2 !in visited) {
                    visited.add(m2)
                    val nextPath = path + m2
                    result[m2] = nextPath
                    queue.add(m2 to nextPath)
                }

                // Salto Fantasma: jump over 2 consecutive marbles/decoy OR across 1 marble/decoy + 1 empty space
                if (phantomJump && m1 in ALL_HOLES && m1 !in wallCoords && m2 in ALL_HOLES && m2 !in wallCoords) {
                    val m3 = m2 + dir
                    val hasAtLeastOneStone = isJumpableStone(m1) || isJumpableStone(m2)
                    if (hasAtLeastOneStone && isOpenLanding(m3) && m3 !in visited) {
                        visited.add(m3)
                        val nextPath = path + m3
                        result[m3] = nextPath
                        queue.add(m3 to nextPath)
                    }
                }
            }
        }

        return result
    }

    fun applyMove(
        state: GameState,
        from: HexCoord,
        to: HexCoord,
        providedPath: List<HexCoord>? = null,
        random: kotlin.random.Random = kotlin.random.Random.Default,
        activeRemainingSecondsBeforeMove: Int? = null
    ): GameState? {
        if (state.winner != null) return null
        val validMoves = getValidMoves(state, from)
        val canonicalPath = validMoves[to] ?: return null
        val activePlayer = state.currentPlayer

        val nextBoard = state.board.toMutableMap()
        nextBoard.remove(from)
        nextBoard[to] = activePlayer.corner

        val targetHoles = CORNER_HOLES[activePlayer.corner.opposite()].orEmpty()
        val hasWon = targetHoles.isNotEmpty() && targetHoles.all { nextBoard[it] == activePlayer.corner }

        val move = GameMove(
            from = from,
            to = to,
            path = if (providedPath != null && providedPath.firstOrNull() == from && providedPath.lastOrNull() == to) {
                providedPath
            } else {
                canonicalPath
            },
            playerSlot = activePlayer.slot
        )

        if (state.gameMode == GameMode.ARCANE) {
            val finalized = ArcaneEngine.finalizeMove(
                previousState = state,
                nextBoard = nextBoard,
                from = from,
                to = to,
                path = move.path,
                hasWon = hasWon,
                random = random
            )
            return state.copy(
                board = finalized.board,
                currentTurnIndex = finalized.nextTurnIndex,
                winner = if (hasWon) activePlayer else null,
                moveCount = state.moveCount + 1,
                lastMove = move,
                arcane = finalized.arcane
            )
        }

        val nextBlitz = if (state.gameMode == GameMode.BLITZ) {
            val baseBlitz = state.blitz ?: BlitzMatchState.createInitial(state.players)
            val (updatedBlitz, _) = BlitzEngine.finalizeMoveClock(
                previousBlitz = baseBlitz,
                activePlayer = activePlayer,
                path = move.path,
                remainingSecondsBeforeMove = activeRemainingSecondsBeforeMove
            )
            updatedBlitz
        } else {
            state.blitz
        }

        val nextTurnIndex = if (hasWon) {
            state.currentTurnIndex
        } else {
            nextActiveTurnIndex(state.players, state.currentTurnIndex)
        }

        return state.copy(
            board = nextBoard,
            currentTurnIndex = nextTurnIndex,
            winner = if (hasWon) activePlayer else null,
            moveCount = state.moveCount + 1,
            lastMove = move,
            blitz = nextBlitz
        )
    }

    /**
     * Skips the active player's turn when the optional 60-second turn timer expires.
     * Clears any single-turn arcane buffs/decoy, ticks active arcane durations, and advances to the next player.
     */
    fun applyTurnTimeout(
        state: GameState,
        random: kotlin.random.Random = kotlin.random.Random.Default
    ): GameState? {
        if (state.winner != null) return null
        if (state.players.size < 2) return null

        if (state.gameMode == GameMode.ARCANE) {
            val (nextTurnIndex, nextArcane) = ArcaneEngine.finalizeTurnTimeout(
                previousState = state,
                random = random
            )
            return state.copy(
                currentTurnIndex = nextTurnIndex,
                arcane = nextArcane
            )
        }

        val nextTurnIndex = nextActiveTurnIndex(state.players, state.currentTurnIndex)
        return state.copy(currentTurnIndex = nextTurnIndex)
    }

    fun applyBlitzTimeout(
        state: GameState,
        timedOutSlot: Int = state.currentPlayer.slot
    ): BlitzTimeoutResult? = BlitzEngine.applyBlitzClockTimeout(state, timedOutSlot)

    data class SurrenderResult(
        val nextState: GameState,
        val surrenderedPlayer: PlayerInfo,
        val matchEnded: Boolean,
        val winner: PlayerInfo?
    )

    fun nextActiveTurnIndex(players: List<PlayerInfo>, fromIndex: Int): Int {
        if (players.isEmpty()) return 0
        for (step in 1..players.size) {
            val idx = (fromIndex + step) % players.size
            if (!players[idx].isEliminated) return idx
        }
        return fromIndex.coerceIn(0, players.lastIndex)
    }

    /**
     * Marks [playerSlot] as surrendered, removes all of their marbles from the board,
     * and either continues the match with remaining active players or concludes it
     * when at most 1 active human remains (including 1 human vs CPU).
     */
    fun applySurrender(state: GameState, playerSlot: Int): SurrenderResult? {
        if (state.winner != null) return null
        val targetIndex = state.players.indexOfFirst { it.slot == playerSlot }
        if (targetIndex < 0) return null
        val target = state.players[targetIndex]
        if (target.isEliminated) return null

        val surrenderedPlayer = target.copy(isSurrendered = true)
        val nextPlayers = state.players.toMutableList().apply {
            this[targetIndex] = surrenderedPlayer
        }
        val nextBoard = state.board.filterValues { it != target.corner }

        val activeHumans = nextPlayers.filter { !it.isEliminated && !it.isBot }
        val activeBots = nextPlayers.filter { !it.isEliminated && it.isBot }

        val winner: PlayerInfo? = when {
            activeHumans.size == 1 -> activeHumans.first()
            activeHumans.isEmpty() -> activeBots.maxByOrNull { bot ->
                progressCount(state, bot.corner)
            } ?: activeBots.firstOrNull()
            else -> null
        }
        val matchEnded = winner != null || (activeHumans.isEmpty() && activeBots.isEmpty())

        val nextTurnIndex = if (matchEnded) {
            state.currentTurnIndex.coerceIn(0, nextPlayers.lastIndex)
        } else if (state.currentTurnIndex == targetIndex || nextPlayers[state.currentTurnIndex].isEliminated) {
            nextActiveTurnIndex(nextPlayers, targetIndex)
        } else {
            state.currentTurnIndex
        }

        val cleanedArcane = ArcaneEngine.cleanupSurrenderedPlayer(state.arcane, playerSlot)
        val nextState = state.copy(
            board = nextBoard,
            players = nextPlayers,
            currentTurnIndex = nextTurnIndex,
            winner = winner,
            arcane = cleanedArcane
        )
        return SurrenderResult(
            nextState = nextState,
            surrenderedPlayer = surrenderedPlayer,
            matchEnded = matchEnded,
            winner = winner
        )
    }

    fun progressCount(state: GameState, corner: StarCorner): Int {
        val targetHoles = CORNER_HOLES[corner.opposite()].orEmpty()
        return targetHoles.count { state.board[it] == corner }
    }

    val SORTED_HOLES: List<HexCoord> by lazy {
        ALL_HOLES.sortedWith(compareBy<HexCoord> { it.r }.thenBy { it.q })
    }

    /**
     * Encodes the 121-hole board into a canonical 121-character string ('.' for empty, '0'..'5' for StarCorner.id).
     */
    fun encodeBoardState(board: Map<HexCoord, StarCorner>): String {
        val chars = CharArray(SORTED_HOLES.size) { index ->
            val owner = board[SORTED_HOLES[index]]
            if (owner == null) '.' else ('0'.code + owner.id).toChar()
        }
        return String(chars)
    }

    /**
     * Decodes a canonical 121-character board string back into a board map.
     */
    fun decodeBoardState(encoded: String): Map<HexCoord, StarCorner> {
        if (encoded.length != SORTED_HOLES.size) return emptyMap()
        val result = mutableMapOf<HexCoord, StarCorner>()
        for (i in SORTED_HOLES.indices) {
            val ch = encoded[i]
            if (ch in '0'..'5') {
                result[SORTED_HOLES[i]] = StarCorner.fromId(ch - '0')
            }
        }
        return result
    }
}
