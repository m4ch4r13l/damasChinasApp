package com.example.game

/**
 * Floating green bonus notification event triggered when a player chains one or more
 * forward jumps toward their goal triangle in Relámpago (Blitz) mode.
 */
data class BlitzBonusEvent(
    val seq: Int,
    val playerSlot: Int,
    val bonusSeconds: Int
)

/**
 * Complete synchronized state for a "Relámpago (Blitz)" match:
 * - Chess-clock personal banks (20s initial per player slot)
 * - Neutral gray stone obstacles left in the 61-hole center hexagon by timed-out players in 3+ player matches
 * - Latest forward-jump bonus event (+5s / +10s / +15s) for HUD floating animation
 */
data class BlitzMatchState(
    val remainingSecondsBySlot: Map<Int, Int> = emptyMap(),
    val stoneObstacles: Set<HexCoord> = emptySet(),
    val lastBonusEvent: BlitzBonusEvent? = null,
    val lastTimeoutSlot: Int? = null,
    val lastTimeoutName: String? = null,
    val initialClockSeconds: Int = INITIAL_CLOCK_SECONDS
) {
    val urgentThresholdSeconds: Int
        get() = urgentThresholdFor(initialClockSeconds)

    fun remainingFor(slot: Int): Int = remainingSecondsBySlot[slot] ?: initialClockSeconds

    fun withClockFor(slot: Int, seconds: Int): BlitzMatchState = copy(
        remainingSecondsBySlot = remainingSecondsBySlot + (slot to seconds.coerceIn(0, MAX_CLOCK_SECONDS))
    )

    fun toFirestoreMap(): Map<String, Any> = buildMap {
        put(
            "clocks",
            remainingSecondsBySlot.entries.associate { (slot, sec) ->
                slot.toString() to sec.coerceIn(0, MAX_CLOCK_SECONDS).toLong()
            }
        )
        put(
            "stones",
            stoneObstacles
                .sortedWith(compareBy<HexCoord> { it.r }.thenBy { it.q })
                .map { "${it.q},${it.r}" }
        )
        put("initSec", normalizeInitialClockSeconds(initialClockSeconds).toLong())
        lastBonusEvent?.let { ev ->
            put("bSeq", ev.seq.toLong())
            put("bSlot", ev.playerSlot.toLong())
            put("bSec", ev.bonusSeconds.toLong())
        }
        lastTimeoutSlot?.let { put("toSlot", it.toLong()) }
        lastTimeoutName?.take(30)?.takeIf { it.isNotBlank() }?.let { put("toName", it) }
    }

    companion object {
        val ALLOWED_INITIAL_CLOCK_SECONDS = listOf(10, 20, 30)
        const val INITIAL_CLOCK_SECONDS = 20
        const val JUMP_BONUS_SECONDS = 5
        const val MAX_TURN_BONUS_SECONDS = 15
        const val URGENT_THRESHOLD_SECONDS = 8
        const val MAX_CLOCK_SECONDS = 3600

        fun normalizeInitialClockSeconds(seconds: Int): Int =
            if (seconds in ALLOWED_INITIAL_CLOCK_SECONDS) seconds else INITIAL_CLOCK_SECONDS

        fun urgentThresholdFor(initialSeconds: Int): Int = when {
            initialSeconds <= 10 -> 5
            initialSeconds <= 20 -> 7
            else -> 8
        }

        fun createInitial(
            players: List<PlayerInfo>,
            initialSeconds: Int = INITIAL_CLOCK_SECONDS
        ): BlitzMatchState {
            val safeInit = normalizeInitialClockSeconds(initialSeconds)
            return BlitzMatchState(
                remainingSecondsBySlot = players.associate { it.slot to safeInit },
                stoneObstacles = emptySet(),
                initialClockSeconds = safeInit
            )
        }

        fun fromFirestoreMap(raw: Map<String, Any?>?): BlitzMatchState? {
            if (raw == null) return null
            val clocksMap = buildMap<Int, Int> {
                val rawClocks = raw["clocks"] as? Map<*, *>
                rawClocks?.forEach { (k, v) ->
                    val slot = k?.toString()?.toIntOrNull() ?: return@forEach
                    val sec = (v as? Number)?.toInt() ?: return@forEach
                    put(slot, sec.coerceIn(0, MAX_CLOCK_SECONDS))
                }
            }
            val stones = (raw["stones"] as? List<*>)
                ?.mapNotNull { entry -> parseCoordString(entry as? String) }
                ?.filterTo(linkedSetOf()) { ChineseCheckersEngine.isCenterHexHole(it) }
                .orEmpty()

            val bSeq = (raw["bSeq"] as? Number)?.toInt()
            val bSlot = (raw["bSlot"] as? Number)?.toInt()
            val bSec = (raw["bSec"] as? Number)?.toInt()
            val bonusEvent = if (bSeq != null && bSlot != null && bSec != null && bSeq > 0 && bSec > 0) {
                BlitzBonusEvent(
                    seq = bSeq,
                    playerSlot = bSlot,
                    bonusSeconds = bSec.coerceIn(JUMP_BONUS_SECONDS, MAX_TURN_BONUS_SECONDS)
                )
            } else {
                null
            }

            val toSlot = (raw["toSlot"] as? Number)?.toInt()
            val toName = (raw["toName"] as? String)?.trim()?.take(30)?.takeIf { it.isNotBlank() }
            val initSec = (raw["initSec"] as? Number)?.toInt()
                ?.let { normalizeInitialClockSeconds(it) }
                ?: INITIAL_CLOCK_SECONDS

            return BlitzMatchState(
                remainingSecondsBySlot = clocksMap,
                stoneObstacles = stones,
                lastBonusEvent = bonusEvent,
                lastTimeoutSlot = toSlot,
                lastTimeoutName = toName,
                initialClockSeconds = initSec
            )
        }

        private fun parseCoordString(raw: String?): HexCoord? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(',')
            if (parts.size != 2) return null
            val q = parts[0].toIntOrNull() ?: return null
            val r = parts[1].toIntOrNull() ?: return null
            return HexCoord(q, r)
        }
    }
}

data class BlitzTimeoutResult(
    val nextState: GameState,
    val timedOutPlayer: PlayerInfo,
    val matchEnded: Boolean,
    val winner: PlayerInfo?,
    val convertedStoneCount: Int,
    val removedOuterCount: Int
)

/**
 * Pure deterministic rules engine for "Relámpago (Blitz)" mode:
 * - Forward jump bonus (+5s per jump strictly reducing distance to goal triangle tip, max +15s/turn)
 * - 00:00 clock expiration:
 *   - 2-player (1v1): instant defeat by time, opponent wins immediately.
 *   - 3+ players: timed-out player is eliminated, outer-triangle marbles disappear,
 *     center-hexagon marbles petrify into neutral gray stone jump-bridges, and turn advances.
 */
object BlitzEngine {

    /**
     * Formats seconds as MM:SS (e.g. 20 -> "00:20", 7 -> "00:07").
     */
    fun formatClockMmSs(seconds: Int): String {
        val safe = seconds.coerceAtLeast(0)
        val mins = safe / 60
        val secs = safe % 60
        return "${mins.toString().padStart(2, '0')}:${secs.toString().padStart(2, '0')}"
    }

    /**
     * Counts qualifying forward jumps along [path] toward [corner]'s deepest goal tip
     * and returns the time bonus in seconds (+5s each, capped at +15s per turn).
     * Simple adjacent steps (distance 1), lateral jumps (same distance), and backward jumps yield 0.
     */
    fun computeForwardJumpBonusSeconds(corner: StarCorner, path: List<HexCoord>): Int {
        if (path.size < 2) return 0
        val goalTip = corner.opposite().tip
        var forwardJumps = 0
        for (i in 0 until path.lastIndex) {
            val from = path[i]
            val to = path[i + 1]
            // Only jumps (crossing an intermediate hole -> hexDistance >= 2) qualify
            if (from.hexDistance(to) >= 2 && to.hexDistance(goalTip) < from.hexDistance(goalTip)) {
                forwardJumps++
            }
        }
        return (forwardJumps * BlitzMatchState.JUMP_BONUS_SECONDS)
            .coerceAtMost(BlitzMatchState.MAX_TURN_BONUS_SECONDS)
    }

    /**
     * Updates the mover's Blitz clock with their post-turn remaining seconds plus any earned
     * forward-jump bonus (+5s..+15s).
     */
    fun finalizeMoveClock(
        previousBlitz: BlitzMatchState,
        activePlayer: PlayerInfo,
        path: List<HexCoord>,
        remainingSecondsBeforeMove: Int?
    ): Pair<BlitzMatchState, Int> {
        val baseSec = (remainingSecondsBeforeMove ?: previousBlitz.remainingFor(activePlayer.slot))
            .coerceIn(0, BlitzMatchState.MAX_CLOCK_SECONDS)
        val bonusSec = computeForwardJumpBonusSeconds(activePlayer.corner, path)
        val updatedSec = (baseSec + bonusSec).coerceIn(0, BlitzMatchState.MAX_CLOCK_SECONDS)
        val nextEvent = if (bonusSec > 0) {
            BlitzBonusEvent(
                seq = (previousBlitz.lastBonusEvent?.seq ?: 0) + 1,
                playerSlot = activePlayer.slot,
                bonusSeconds = bonusSec
            )
        } else {
            previousBlitz.lastBonusEvent
        }
        val updated = previousBlitz.copy(
            remainingSecondsBySlot = previousBlitz.remainingSecondsBySlot + (activePlayer.slot to updatedSec),
            lastBonusEvent = nextEvent
        )
        return updated to bonusSec
    }

    /**
     * Resolves a player's Blitz clock reaching 00:00.
     */
    fun applyBlitzClockTimeout(
        state: GameState,
        timedOutSlot: Int = state.currentPlayer.slot
    ): BlitzTimeoutResult? {
        if (state.winner != null || state.gameMode != GameMode.BLITZ) return null
        val targetIndex = state.players.indexOfFirst { it.slot == timedOutSlot }
        if (targetIndex < 0) return null
        val target = state.players[targetIndex]
        if (target.isEliminated) return null

        val currentBlitz = state.blitz ?: BlitzMatchState.createInitial(state.players)
        val timedOutPlayer = target.copy(isTimedOut = true)
        val nextPlayers = state.players.toMutableList().apply {
            this[targetIndex] = timedOutPlayer
        }

        // 1 vs 1 (2-player match): instant loss by time, opponent wins immediately
        if (state.players.size == 2) {
            val opponent = nextPlayers.firstOrNull { it.slot != target.slot }
            val nextBlitz = currentBlitz.copy(
                remainingSecondsBySlot = currentBlitz.remainingSecondsBySlot + (target.slot to 0),
                lastTimeoutSlot = target.slot,
                lastTimeoutName = target.name
            )
            val nextState = state.copy(
                players = nextPlayers,
                winner = opponent,
                blitz = nextBlitz
            )
            return BlitzTimeoutResult(
                nextState = nextState,
                timedOutPlayer = timedOutPlayer,
                matchEnded = true,
                winner = opponent,
                convertedStoneCount = 0,
                removedOuterCount = 0
            )
        }

        // 3+ player match:
        // - Marbles in any outer triangle (home or goal or any star point) disappear
        // - Marbles inside the 61-hole center hexagon become neutral gray stone jump-bridges
        val nextBoard = state.board.toMutableMap()
        val newStones = currentBlitz.stoneObstacles.toMutableSet()
        var convertedStoneCount = 0
        var removedOuterCount = 0

        val targetCoords = state.board.entries
            .filter { it.value == target.corner }
            .map { it.key }

        for (coord in targetCoords) {
            nextBoard.remove(coord)
            if (ChineseCheckersEngine.isCenterHexHole(coord)) {
                newStones.add(coord)
                convertedStoneCount++
            } else {
                removedOuterCount++
            }
        }

        val activePlayers = nextPlayers.filter { !it.isEliminated }
        val activeHumans = activePlayers.filter { !it.isBot }

        val winner: PlayerInfo? = when {
            activePlayers.size == 1 -> activePlayers.first()
            activeHumans.isEmpty() -> activePlayers.maxByOrNull { p ->
                ChineseCheckersEngine.progressCount(state, p.corner)
            } ?: activePlayers.firstOrNull()
            else -> null
        }
        val matchEnded = winner != null || activePlayers.isEmpty()

        val nextTurnIndex = if (matchEnded) {
            state.currentTurnIndex.coerceIn(0, nextPlayers.lastIndex)
        } else if (state.currentTurnIndex == targetIndex || nextPlayers[state.currentTurnIndex].isEliminated) {
            ChineseCheckersEngine.nextActiveTurnIndex(nextPlayers, targetIndex)
        } else {
            state.currentTurnIndex
        }

        val nextBlitz = currentBlitz.copy(
            remainingSecondsBySlot = currentBlitz.remainingSecondsBySlot + (target.slot to 0),
            stoneObstacles = newStones,
            lastTimeoutSlot = target.slot,
            lastTimeoutName = target.name
        )

        val nextState = state.copy(
            board = nextBoard,
            players = nextPlayers,
            currentTurnIndex = nextTurnIndex,
            winner = winner,
            blitz = nextBlitz
        )

        return BlitzTimeoutResult(
            nextState = nextState,
            timedOutPlayer = timedOutPlayer,
            matchEnded = matchEnded,
            winner = winner,
            convertedStoneCount = convertedStoneCount,
            removedOuterCount = removedOuterCount
        )
    }
}
