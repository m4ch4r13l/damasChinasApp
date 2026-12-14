package com.example.game

import kotlin.math.abs
import kotlin.random.Random

object ChineseCheckersBot {

    private data class ScoredMove(
        val move: GameMove,
        val score: Double
    )

    /**
     * Selects a move for the current bot player tailored to [difficulty]:
     * - EASY: relaxed casual opponent that samples among top candidates with looser scoring.
     * - MEDIUM: balanced single-ply tactical evaluator.
     * - HARD: 2-ply lookahead master that plans follow-up jump chains and clears stragglers.
     */
    fun chooseBestMove(
        state: GameState,
        difficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
        random: Random = Random.Default
    ): GameMove? {
        if (state.winner != null) return null
        val player = state.currentPlayer
        val candidates = evaluateSinglePly(
            board = state.board,
            myCorner = player.corner,
            playerSlot = player.slot,
            difficulty = difficulty,
            random = random
        )
        if (candidates.isEmpty()) return null

        // Immediate winning move always wins regardless of difficulty
        val immediateWin = candidates.firstOrNull { it.score >= 9_000.0 }
        if (immediateWin != null) return immediateWin.move

        return when (difficulty) {
            CpuDifficulty.EASY -> {
                val sorted = candidates.sortedByDescending { it.score }
                val poolSize = sorted.size.coerceAtMost(5)
                val pool = sorted.take(poolSize)
                // Gentle weighted pick among top 5 so the bot plays reasonably yet makes beatable slips
                val weights = doubleArrayOf(0.34, 0.26, 0.18, 0.13, 0.09)
                val totalWeight = (0 until pool.size).sumOf { weights[it] }
                var roll = random.nextDouble(0.0, totalWeight)
                var chosen = pool.first()
                for (i in pool.indices) {
                    roll -= weights[i]
                    if (roll <= 0.0) {
                        chosen = pool[i]
                        break
                    }
                }
                chosen.move
            }

            CpuDifficulty.MEDIUM -> {
                candidates.maxByOrNull { it.score }?.move
            }

            CpuDifficulty.HARD -> {
                val topCandidates = candidates.sortedByDescending { it.score }.take(10)
                var bestMove = topCandidates.first().move
                var bestCombined = Double.NEGATIVE_INFINITY

                for (cand in topCandidates) {
                    val simulatedBoard = state.board.toMutableMap()
                    simulatedBoard.remove(cand.move.from)
                    simulatedBoard[cand.move.to] = player.corner

                    // Evaluate the best follow-up move available on our next turn (2-ply chain/setup lookahead)
                    val followUps = evaluateSinglePly(
                        board = simulatedBoard,
                        myCorner = player.corner,
                        playerSlot = player.slot,
                        difficulty = CpuDifficulty.HARD,
                        random = random,
                        jitterScale = 0.0
                    )
                    val bestFollowUp = followUps.maxOfOrNull { it.score } ?: 0.0
                    val clampedFollowUp = bestFollowUp.coerceAtMost(28.0)

                    // Bonus if this move opens a stepping stone for a rear straggler
                    val combined = cand.score + (clampedFollowUp * 0.42) + random.nextDouble(0.0, 0.04)
                    if (combined > bestCombined) {
                        bestCombined = combined
                        bestMove = cand.move
                    }
                }
                bestMove
            }
        }
    }

    private fun evaluateSinglePly(
        board: Map<HexCoord, StarCorner>,
        myCorner: StarCorner,
        playerSlot: Int,
        difficulty: CpuDifficulty,
        random: Random,
        jitterScale: Double? = null
    ): List<ScoredMove> {
        val targetCorner = myCorner.opposite()
        val targetHoles = ChineseCheckersEngine.CORNER_HOLES[targetCorner].orEmpty()
        val targetTip = targetCorner.tip

        val emptyTargetHoles = targetHoles.filter { board[it] != myCorner }
        val anchorTarget = emptyTargetHoles.minByOrNull { it.hexDistance(targetTip) } ?: targetTip

        val myMarbles = board.entries
            .filter { it.value == myCorner }
            .map { it.key }
        val maxStragglerDist = myMarbles.maxOfOrNull { it.hexDistance(targetTip) } ?: 0

        val tempState = GameState(
            board = board,
            players = listOf(PlayerInfo(slot = playerSlot, name = "CPU", corner = myCorner, isBot = true))
        )

        val jitterMax = jitterScale ?: when (difficulty) {
            CpuDifficulty.EASY -> 2.8
            CpuDifficulty.MEDIUM -> 0.26
            CpuDifficulty.HARD -> 0.05
        }
        val stragglerWeight = when (difficulty) {
            CpuDifficulty.EASY -> 0.08
            CpuDifficulty.MEDIUM -> 0.18
            CpuDifficulty.HARD -> 0.30
        }
        val jumpWeight = when (difficulty) {
            CpuDifficulty.EASY -> 0.25
            CpuDifficulty.MEDIUM -> 0.65
            CpuDifficulty.HARD -> 1.15
        }

        val scored = mutableListOf<ScoredMove>()
        for (from in myMarbles) {
            val validMoves = ChineseCheckersEngine.getValidMoves(tempState, from)
            if (validMoves.isEmpty()) continue

            val distFromTip = from.hexDistance(targetTip)
            val distFromAnchor = from.hexDistance(anchorTarget)
            val wasInTarget = from in targetHoles
            val fromCenterLine = lateralDeviation(from, myCorner.tip, targetTip)
            val isBackStraggler = !wasInTarget && distFromTip >= (maxStragglerDist - 1) && maxStragglerDist >= 7

            for ((to, path) in validMoves) {
                val distToTip = to.hexDistance(targetTip)
                val distToAnchor = to.hexDistance(anchorTarget)
                val nowInTarget = to in targetHoles
                val toCenterLine = lateralDeviation(to, myCorner.tip, targetTip)

                val progressGain = (distFromTip - distToTip) * 3.85
                val anchorGain = (distFromAnchor - distToAnchor) * 2.5
                val stragglerBonus = if (distFromTip > distToTip) {
                    (distFromTip * stragglerWeight) + if (isBackStraggler && difficulty == CpuDifficulty.HARD) 2.2 else 0.0
                } else {
                    0.0
                }
                val centerAlignment = (fromCenterLine - toCenterLine) * if (difficulty == CpuDifficulty.HARD) 0.52 else 0.32

                val enterTargetBonus = when {
                    !wasInTarget && nowInTarget -> 7.8 + (4 - distToTip).coerceAtLeast(0) * 1.4
                    wasInTarget && !nowInTarget -> -13.5
                    wasInTarget && nowInTarget -> (distFromTip - distToTip) * 4.4
                    else -> 0.0
                }

                val jumpBonus = (path.size - 2).coerceAtLeast(0) * jumpWeight
                val winBonus = if (
                    emptyTargetHoles.size == 1 &&
                    to in emptyTargetHoles &&
                    !wasInTarget
                ) {
                    10_000.0
                } else {
                    0.0
                }

                val jitter = if (jitterMax > 0.0) random.nextDouble(0.0, jitterMax) else 0.0
                val score = progressGain + anchorGain + stragglerBonus +
                    centerAlignment + enterTargetBonus + jumpBonus + winBonus + jitter

                scored.add(
                    ScoredMove(
                        move = GameMove(
                            from = from,
                            to = to,
                            path = path,
                            playerSlot = playerSlot
                        ),
                        score = score
                    )
                )
            }
        }
        return scored
    }

    private fun lateralDeviation(coord: HexCoord, startTip: HexCoord, targetTip: HexCoord): Double {
        val (x, y) = coord.toNormalizedPoint()
        val (sx, sy) = startTip.toNormalizedPoint()
        val (tx, ty) = targetTip.toNormalizedPoint()
        val dx = (tx - sx).toDouble()
        val dy = (ty - sy).toDouble()
        val length = kotlin.math.hypot(dx, dy).coerceAtLeast(1.0)
        return abs((x - sx) * dy - (y - sy) * dx) / length
    }
}
