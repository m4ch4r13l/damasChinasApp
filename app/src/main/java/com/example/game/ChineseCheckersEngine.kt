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

    fun createInitialState(players: List<PlayerInfo>): GameState {
        require(players.size in 2..6) { "Se requieren entre 2 y 6 jugadores." }
        val board = mutableMapOf<HexCoord, StarCorner>()
        for (player in players) {
            val homeHoles = CORNER_HOLES[player.corner].orEmpty()
            for (hole in homeHoles) {
                board[hole] = player.corner
            }
        }
        return GameState(
            board = board,
            players = players,
            currentTurnIndex = 0,
            winner = null,
            moveCount = 0,
            lastMove = null
        )
    }

    /**
     * Computes all legal destinations for the marble at [from] during the active player's turn,
     * returning a map from destination coordinate to the hop path starting with [from] and ending at the destination.
     */
    fun getValidMoves(state: GameState, from: HexCoord): Map<HexCoord, List<HexCoord>> {
        if (state.winner != null) return emptyMap()
        if (state.currentPlayer.isSurrendered) return emptyMap()
        val owner = state.board[from] ?: return emptyMap()
        if (owner != state.currentPlayer.corner) return emptyMap()
        return computeMovesFromBoard(state.board, from)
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
        return computeMovesFromBoard(state.board, from)
    }

    private fun computeMovesFromBoard(
        board: Map<HexCoord, StarCorner>,
        from: HexCoord
    ): Map<HexCoord, List<HexCoord>> {
        val result = linkedMapOf<HexCoord, List<HexCoord>>()

        // 1. Single-step moves to adjacent empty holes
        for (dir in HexCoord.DIRECTIONS) {
            val adjacent = from + dir
            if (adjacent in ALL_HOLES && adjacent !in board) {
                result[adjacent] = listOf(from, adjacent)
            }
        }

        // 2. Chain jumps (BFS) over any adjacent occupied hole into the empty hole directly beyond
        val visited = hashSetOf(from)
        val queue = ArrayDeque<Pair<HexCoord, List<HexCoord>>>()
        queue.add(from to listOf(from))

        while (queue.isNotEmpty()) {
            val (current, path) = queue.removeFirst()
            for (dir in HexCoord.DIRECTIONS) {
                val mid = current + dir
                if (mid !in board) continue
                val landing = mid + dir
                if (landing in ALL_HOLES && landing !in board && landing !in visited) {
                    visited.add(landing)
                    val nextPath = path + landing
                    result[landing] = nextPath
                    queue.add(landing to nextPath)
                }
            }
        }

        return result
    }

    fun applyMove(
        state: GameState,
        from: HexCoord,
        to: HexCoord,
        providedPath: List<HexCoord>? = null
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
            lastMove = move
        )
    }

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
            if (!players[idx].isSurrendered) return idx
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
        if (target.isSurrendered) return null

        val surrenderedPlayer = target.copy(isSurrendered = true)
        val nextPlayers = state.players.toMutableList().apply {
            this[targetIndex] = surrenderedPlayer
        }
        val nextBoard = state.board.filterValues { it != target.corner }

        val activeHumans = nextPlayers.filter { !it.isSurrendered && !it.isBot }
        val activeBots = nextPlayers.filter { !it.isSurrendered && it.isBot }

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
        } else if (state.currentTurnIndex == targetIndex || nextPlayers[state.currentTurnIndex].isSurrendered) {
            nextActiveTurnIndex(nextPlayers, targetIndex)
        } else {
            state.currentTurnIndex
        }

        val nextState = state.copy(
            board = nextBoard,
            players = nextPlayers,
            currentTurnIndex = nextTurnIndex,
            winner = winner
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
