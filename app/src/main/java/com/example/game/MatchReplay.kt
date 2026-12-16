package com.example.game

/**
 * Compact, index-based representation of a single move (indices 0..120 matching
 * [ChineseCheckersEngine.SORTED_HOLES]) stored in Firestore `moveHistory` and in-memory
 * local match buffers for Chess.com-style step-by-step replay.
 */
data class ReplayMoveEntry(
    val playerIndex: Int,
    val fromIndex: Int,
    val toIndex: Int,
    val pathIndices: List<Int>
) {
    val fromCoord: HexCoord?
        get() = ChineseCheckersEngine.SORTED_HOLES.getOrNull(fromIndex)

    val toCoord: HexCoord?
        get() = ChineseCheckersEngine.SORTED_HOLES.getOrNull(toIndex)

    val pathCoords: List<HexCoord>
        get() {
            val coords = pathIndices.mapNotNull { ChineseCheckersEngine.SORTED_HOLES.getOrNull(it) }
            if (coords.size >= 2) return coords
            val f = fromCoord
            val t = toCoord
            return if (f != null && t != null) listOf(f, t) else emptyList()
        }

    fun toFirestoreMap(): Map<String, Any> {
        val normalizedPath = if (pathIndices.size >= 2) {
            pathIndices.take(30)
        } else {
            listOf(fromIndex, toIndex)
        }
        return mapOf(
            "p" to playerIndex.coerceIn(0, 5).toLong(),
            "from" to fromIndex.coerceIn(0, 120).toLong(),
            "to" to toIndex.coerceIn(0, 120).toLong(),
            "path" to normalizedPath.map { it.coerceIn(0, 120).toLong() }
        )
    }

    companion object {
        private val holeToIndexMap: Map<HexCoord, Int> by lazy {
            ChineseCheckersEngine.SORTED_HOLES.withIndex().associate { (index, coord) -> coord to index }
        }

        fun indexOf(coord: HexCoord): Int? = holeToIndexMap[coord]

        fun fromGameMove(playerIndex: Int, move: GameMove): ReplayMoveEntry? {
            val fromIdx = indexOf(move.from) ?: return null
            val toIdx = indexOf(move.to) ?: return null
            val rawPath = move.path.mapNotNull { indexOf(it) }
            val safePath = if (rawPath.size >= 2) rawPath.take(30) else listOf(fromIdx, toIdx)
            return ReplayMoveEntry(
                playerIndex = playerIndex.coerceIn(0, 5),
                fromIndex = fromIdx,
                toIndex = toIdx,
                pathIndices = safePath
            )
        }

        fun fromRawMap(map: Map<*, *>): ReplayMoveEntry? {
            val p = (map["p"] as? Number)?.toInt() ?: return null
            val from = (map["from"] as? Number)?.toInt() ?: return null
            val to = (map["to"] as? Number)?.toInt() ?: return null
            if (p !in 0..5 || from !in 0..120 || to !in 0..120) return null
            val rawPath = (map["path"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt()?.takeIf { idx -> idx in 0..120 } }
                .orEmpty()
            val safePath = if (rawPath.size >= 2) rawPath.take(30) else listOf(from, to)
            return ReplayMoveEntry(
                playerIndex = p,
                fromIndex = from,
                toIndex = to,
                pathIndices = safePath
            )
        }
    }
}

/**
 * Self-contained replay bundle allowing zero-network playback of any finished match
 * (Online, Local/CPU, Wi-Fi, or Bluetooth).
 */
data class MatchReplaySession(
    val title: String,
    val subtitle: String,
    val players: List<PlayerInfo>,
    val gameMode: GameMode,
    val initialBoardState: String,
    val moves: List<ReplayMoveEntry>,
    val winnerName: String? = null,
    val initialRotationDegrees: Float = 0f
) {
    val totalSteps: Int
        get() = moves.size

    val canReplay: Boolean
        get() = initialBoardState.length == ChineseCheckersEngine.SORTED_HOLES.size && players.size >= 2
}

object MatchReplayEngine {

    /**
     * Reconstructs the exact 121-hole board [GameState] after applying [stepIndex] moves
     * (`0..session.moves.size`) starting from [MatchReplaySession.initialBoardState].
     */
    fun buildGameStateAtStep(session: MatchReplaySession, stepIndex: Int): GameState {
        val clampedStep = stepIndex.coerceIn(0, session.moves.size)
        val board = ChineseCheckersEngine.decodeBoardState(session.initialBoardState).toMutableMap()

        for (i in 0 until clampedStep) {
            val entry = session.moves[i]
            val from = entry.fromCoord ?: continue
            val to = entry.toCoord ?: continue
            val movedPiece = board.remove(from)
                ?: session.players.getOrNull(entry.playerIndex)?.corner
                ?: continue
            board[to] = movedPiece
        }

        val lastEntry = if (clampedStep > 0) session.moves[clampedStep - 1] else null
        val lastMove = lastEntry?.let { entry ->
            val f = entry.fromCoord
            val t = entry.toCoord
            if (f != null && t != null) {
                GameMove(
                    from = f,
                    to = t,
                    path = entry.pathCoords.ifEmpty { listOf(f, t) },
                    playerSlot = session.players.getOrNull(entry.playerIndex)?.slot ?: entry.playerIndex
                )
            } else {
                null
            }
        }

        val activeTurnIdx = when {
            session.players.isEmpty() -> 0
            clampedStep == 0 -> 0
            else -> lastEntry?.playerIndex?.coerceIn(0, session.players.lastIndex) ?: 0
        }

        val winner = if (clampedStep == session.moves.size && !session.winnerName.isNullOrBlank()) {
            session.players.firstOrNull { it.name == session.winnerName }
        } else {
            null
        }

        return GameState(
            board = board,
            players = session.players,
            currentTurnIndex = activeTurnIdx,
            winner = winner,
            moveCount = clampedStep,
            lastMove = lastMove,
            gameMode = session.gameMode
        )
    }

    /**
     * Returns the corner color of the piece that moved on [stepIndex] (1-based),
     * computed right before applying that move so multi-hop animations display the right marble.
     */
    fun movingCornerForStep(session: MatchReplaySession, stepIndex: Int): StarCorner? {
        if (stepIndex !in 1..session.moves.size) return null
        val entry = session.moves[stepIndex - 1]
        val stateBefore = buildGameStateAtStep(session, stepIndex - 1)
        val from = entry.fromCoord ?: return session.players.getOrNull(entry.playerIndex)?.corner
        return stateBefore.board[from] ?: session.players.getOrNull(entry.playerIndex)?.corner
    }
}
