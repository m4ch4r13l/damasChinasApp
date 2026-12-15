package com.example.game

import kotlin.math.abs
import kotlin.random.Random

object ChineseCheckersBot {

    private data class ScoredMove(
        val move: GameMove,
        val score: Double
    )

    data class BotPowerDecision(
        val power: ArcanePower,
        val target: ArcanePowerTarget
    )

    /**
     * Evaluates whether the active CPU bot should cast one of its stored Batalla Arcano powers
     * before moving. Supports all 12 powers with tactical target selection.
     */
    fun chooseArcanePowerAction(
        state: GameState,
        difficulty: CpuDifficulty = CpuDifficulty.MEDIUM,
        random: Random = Random.Default
    ): BotPowerDecision? {
        if (state.winner != null || state.gameMode != GameMode.ARCANE) return null
        val arcane = state.arcane ?: return null
        if (arcane.doubleStepFirstMovedTo != null) return null
        val bot = state.currentPlayer
        val inventory = arcane.inventoryFor(bot.slot)
        if (inventory.isEmpty()) return null

        val castChance = when (difficulty) {
            CpuDifficulty.EASY -> 0.55
            CpuDifficulty.MEDIUM -> 0.85
            CpuDifficulty.HARD -> 0.98
        }
        if (inventory.size < ArcaneMatchState.MAX_INVENTORY_SIZE && random.nextDouble() > castChance) {
            return null
        }

        val rivals = state.players.filter { it.slot != bot.slot && !it.isSurrendered }
        val leadingRival = rivals.maxByOrNull { rival ->
            val tip = rival.corner.opposite().tip
            val distSum = state.board.entries
                .filter { it.value == rival.corner }
                .sumOf { it.key.hexDistance(tip) }
            -distSum
        }

        for (power in inventory) {
            if (ArcaneEngine.validatePowerPrecondition(state, power) != null) continue
            when (power) {
                ArcanePower.MAGIC_SHIELD -> {
                    return BotPowerDecision(power, ArcanePowerTarget.None)
                }

                ArcanePower.POWER_THEFT -> {
                    val eligible = ArcaneEngine.getSelectableRivals(state, power)
                    val target = eligible.firstOrNull { it.slot == leadingRival?.slot }
                        ?: eligible.maxByOrNull { arcane.inventoryFor(it.slot).size }
                    if (target != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.RivalSlot(target.slot))
                    } else if (!arcane.doubleStepActive) {
                        // Automatic fallback to Paso Doble so Robo de Poder is never a dead card
                        return BotPowerDecision(power, ArcanePowerTarget.None)
                    }
                }

                ArcanePower.GOAL_MAGNET -> {
                    val move = ArcaneEngine.findGoalMagnetMove(state, bot.corner)
                    if (move != null) {
                        val tip = bot.corner.opposite().tip
                        if (move.first.hexDistance(tip) - move.second.hexDistance(tip) >= 1) {
                            return BotPowerDecision(power, ArcanePowerTarget.None)
                        }
                    }
                }

                ArcanePower.PHANTOM_JUMP -> {
                    return BotPowerDecision(power, ArcanePowerTarget.None)
                }

                ArcanePower.DOUBLE_STEP -> {
                    return BotPowerDecision(power, ArcanePowerTarget.None)
                }

                ArcanePower.SHOVE_JUMP -> {
                    // Activate when at least one valid move this turn jumps over an enemy marble
                    val canJumpEnemy = botCanJumpOverEnemy(state, bot.corner, arcane)
                    if (canJumpEnemy || inventory.size >= ArcaneMatchState.MAX_INVENTORY_SIZE) {
                        return BotPowerDecision(power, ArcanePowerTarget.None)
                    }
                }

                ArcanePower.STOLEN_TURN -> {
                    val eligible = ArcaneEngine.getSelectableRivals(state, power)
                    val target = eligible.firstOrNull { it.slot == leadingRival?.slot }
                        ?: eligible.firstOrNull()
                    if (target != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.RivalSlot(target.slot))
                    }
                }

                ArcanePower.FREEZE -> {
                    val targets = ArcaneEngine.getSelectableBoardTargets(state, power)
                    val best = targets.minByOrNull { coord ->
                        val ownerCorner = state.board[coord] ?: bot.corner
                        val distToGoal = coord.hexDistance(ownerCorner.opposite().tip)
                        val leaderBias = if (ownerCorner == leadingRival?.corner) -3 else 0
                        distToGoal + leaderBias
                    }
                    if (best != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.SingleCoord(best))
                    }
                }

                ArcanePower.PUSHBACK -> {
                    val targets = ArcaneEngine.getSelectableBoardTargets(state, power)
                    val best = targets.minByOrNull { coord ->
                        val ownerCorner = state.board[coord] ?: bot.corner
                        val distToGoal = coord.hexDistance(ownerCorner.opposite().tip)
                        val leaderBias = if (ownerCorner == leadingRival?.corner) -3 else 0
                        distToGoal + leaderBias
                    }
                    if (best != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.SingleCoord(best))
                    }
                }

                ArcanePower.ARCANE_WALL -> {
                    val emptyHoles = ArcaneEngine.getSelectableBoardTargets(state, power)
                    val rivalCorner = leadingRival?.corner
                    val bestHole = if (rivalCorner != null) {
                        val rivalGoalTip = rivalCorner.opposite().tip
                        val rivalFront = state.board.entries
                            .filter { it.value == rivalCorner }
                            .minByOrNull { it.key.hexDistance(rivalGoalTip) }
                            ?.key
                        if (rivalFront != null) {
                            emptyHoles.minByOrNull { hole ->
                                hole.hexDistance(rivalFront) * 3 + hole.hexDistance(rivalGoalTip)
                            }
                        } else {
                            emptyHoles.randomOrNull(random)
                        }
                    } else {
                        emptyHoles.randomOrNull(random)
                    }
                    if (bestHole != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.SingleCoord(bestHole))
                    }
                }

                ArcanePower.CROSS_SWAP -> {
                    // Swap our most lagging marble with a leading rival's most advanced non-goal marble
                    val myTargetTip = bot.corner.opposite().tip
                    val ownCandidates = ArcaneEngine.getSelectableBoardTargets(state, power)
                    val laggingOwn = ownCandidates.maxByOrNull { it.hexDistance(myTargetTip) }
                    val enemyCandidates = if (laggingOwn != null) {
                        ArcaneEngine.getSelectableBoardTargets(state, power, laggingOwn)
                    } else {
                        emptySet()
                    }
                    if (laggingOwn != null && enemyCandidates.isNotEmpty()) {
                        val ownDistToMyGoal = laggingOwn.hexDistance(myTargetTip)
                        var bestEnemy: HexCoord? = null
                        var bestSwing = 2 // require meaningful tactical gain
                        for (enemyCoord in enemyCandidates) {
                            val enemyCorner = state.board[enemyCoord] ?: continue
                            val enemyGoalTip = enemyCorner.opposite().tip
                            val myGain = ownDistToMyGoal - enemyCoord.hexDistance(myTargetTip)
                            val rivalSetback = laggingOwn.hexDistance(enemyGoalTip) - enemyCoord.hexDistance(enemyGoalTip)
                            val leaderBonus = if (enemyCorner == leadingRival?.corner) 2 else 0
                            val swing = myGain * 2 + rivalSetback + leaderBonus
                            if (myGain >= 1 && swing > bestSwing) {
                                bestSwing = swing
                                bestEnemy = enemyCoord
                            }
                        }
                        if (bestEnemy != null) {
                            return BotPowerDecision(
                                power,
                                ArcanePowerTarget.CoordPair(laggingOwn, bestEnemy)
                            )
                        }
                    }
                }

                ArcanePower.DECOY_ANCHOR -> {
                    // Place decoy on an empty center-hex tile that unlocks a double/triple jump chain
                    val bestAnchor = chooseBestDecoyCoord(state, bot, difficulty)
                    if (bestAnchor != null) {
                        return BotPowerDecision(power, ArcanePowerTarget.SingleCoord(bestAnchor))
                    }
                }
            }
        }
        return null
    }

    private fun botCanJumpOverEnemy(
        state: GameState,
        botCorner: StarCorner,
        arcane: ArcaneMatchState
    ): Boolean {
        val myMarbles = state.board.entries
            .filter { it.value == botCorner && !arcane.isFrozen(it.key) }
            .map { it.key }
        for (from in myMarbles) {
            val moves = ChineseCheckersEngine.getValidMoves(state, from)
            for ((_, path) in moves) {
                if (countJumpedUnshieldedEnemies(state, botCorner, path) > 0) {
                    return true
                }
            }
        }
        return false
    }

    private fun chooseBestDecoyCoord(
        state: GameState,
        bot: PlayerInfo,
        difficulty: CpuDifficulty
    ): HexCoord? {
        val arcane = state.arcane ?: return null
        val centerHoles = ArcaneEngine.getSelectableBoardTargets(state, ArcanePower.DECOY_ANCHOR)
        if (centerHoles.isEmpty()) return null

        val myTargetTip = bot.corner.opposite().tip
        val myMarbles = state.board.entries
            .filter { it.value == bot.corner && !arcane.isFrozen(it.key) }
            .map { it.key }
        if (myMarbles.isEmpty()) return null

        // Baseline best forward jump progress without decoy
        var baselineBestProgress = 0
        for (from in myMarbles) {
            val fromDist = from.hexDistance(myTargetTip)
            val moves = ChineseCheckersEngine.getValidMoves(state, from)
            for ((to, _) in moves) {
                val gain = fromDist - to.hexDistance(myTargetTip)
                if (gain > baselineBestProgress) baselineBestProgress = gain
            }
        }

        // Only consider center tiles that sit near our marbles or existing pieces to form bridges
        val candidateHoles = centerHoles.filter { hole ->
            myMarbles.any { it.hexDistance(hole) <= 3 }
        }.take(if (difficulty == CpuDifficulty.HARD) 28 else 18)

        var bestCoord: HexCoord? = null
        var bestScore = 0.0

        for (hole in candidateHoles) {
            val simArcane = arcane.copy(
                decoy = ArcaneDecoy(coord = hole, ownerSlot = bot.slot, ownerCorner = bot.corner)
            )
            val simState = state.copy(arcane = simArcane)
            var holeBestGain = 0
            var holeBestHops = 0

            val nearbyMarbles = myMarbles.filter { it.hexDistance(hole) <= 5 }
            for (from in nearbyMarbles) {
                val fromDist = from.hexDistance(myTargetTip)
                val moves = ChineseCheckersEngine.getValidMoves(simState, from)
                for ((to, path) in moves) {
                    val hops = (path.size - 1).coerceAtLeast(0)
                    val gain = fromDist - to.hexDistance(myTargetTip)
                    if (hops >= 2 && gain > holeBestGain) {
                        holeBestGain = gain
                        holeBestHops = hops
                    }
                }
            }

            // Prefer tiles that unlock a multi-jump chain (double/triple) beating our baseline
            val improvement = holeBestGain - baselineBestProgress
            if (holeBestHops >= 2 && (improvement >= 1 || holeBestGain >= 4)) {
                val candidateScore = improvement * 3.0 + holeBestGain * 1.4 + holeBestHops * 1.6
                if (candidateScore > bestScore) {
                    bestScore = candidateScore
                    bestCoord = hole
                }
            }
        }
        return bestCoord
    }

    private fun countJumpedUnshieldedEnemies(
        state: GameState,
        myCorner: StarCorner,
        path: List<HexCoord>
    ): Int {
        if (path.size < 2) return 0
        val arcane = state.arcane
        var count = 0
        val counted = mutableSetOf<HexCoord>()
        for (i in 0 until path.size - 1) {
            val a = path[i]
            val b = path[i + 1]
            val dq = b.q - a.q
            val dr = b.r - a.r
            val steps = maxOf(abs(dq), abs(dr), abs(-dq - dr))
            if (steps < 2) continue
            val stepQ = dq / steps
            val stepR = dr / steps
            for (s in 1 until steps) {
                val mid = HexCoord(a.q + stepQ * s, a.r + stepR * s)
                val ownerCorner = state.board[mid] ?: continue
                if (ownerCorner == myCorner || mid in counted) continue
                val ownerSlot = state.players.firstOrNull { it.corner == ownerCorner }?.slot
                if (ownerSlot != null && arcane?.hasShield(ownerSlot) == true) continue
                counted.add(mid)
                count++
            }
        }
        return count
    }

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
            state = state,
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
                val lookaheadWidth = if (state.gameMode == GameMode.BLITZ) 6 else 10
                val topCandidates = candidates.sortedByDescending { it.score }.take(lookaheadWidth)
                var bestMove = topCandidates.first().move
                var bestCombined = Double.NEGATIVE_INFINITY

                for (cand in topCandidates) {
                    val simulatedBoard = state.board.toMutableMap()
                    simulatedBoard.remove(cand.move.from)
                    simulatedBoard[cand.move.to] = player.corner
                    val simulatedState = state.copy(
                        board = simulatedBoard,
                        arcane = state.arcane?.copy(
                            phantomJumpActive = false,
                            doubleStepActive = false,
                            doubleStepFirstMovedTo = null,
                            shoveJumpActive = false,
                            decoy = null
                        )
                    )

                    // Evaluate the best follow-up move available on our next turn (2-ply chain/setup lookahead)
                    val followUps = evaluateSinglePly(
                        state = simulatedState,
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
        state: GameState,
        myCorner: StarCorner,
        playerSlot: Int,
        difficulty: CpuDifficulty,
        random: Random,
        jitterScale: Double? = null
    ): List<ScoredMove> {
        val board = state.board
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
            players = listOf(PlayerInfo(slot = playerSlot, name = "CPU", corner = myCorner, isBot = true)),
            gameMode = state.gameMode,
            arcane = state.arcane,
            blitz = state.blitz
        )

        val runes = state.arcane?.runes.orEmpty()
        val wantsRune = state.gameMode == GameMode.ARCANE &&
            (state.arcane?.inventoryFor(playerSlot)?.size ?: 0) < ArcaneMatchState.MAX_INVENTORY_SIZE &&
            !(state.arcane?.doubleStepActive == true && state.arcane.doubleStepFirstMovedTo == null)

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
                val blitzChainBonus = if (state.gameMode == GameMode.BLITZ) {
                    val earnedSec = BlitzEngine.computeForwardJumpBonusSeconds(myCorner, path)
                    if (earnedSec > 0) {
                        val clockRemaining = state.blitz?.remainingFor(playerSlot)
                            ?: BlitzMatchState.INITIAL_CLOCK_SECONDS
                        val urgencyMult = if (clockRemaining <= 45) 1.35 else 1.0
                        val diffWeight = when (difficulty) {
                            CpuDifficulty.EASY -> 0.45
                            CpuDifficulty.MEDIUM -> 0.80
                            CpuDifficulty.HARD -> 1.05
                        }
                        earnedSec * diffWeight * urgencyMult
                    } else {
                        0.0
                    }
                } else {
                    0.0
                }
                val shoveBonus = if (state.arcane?.shoveJumpActive == true) {
                    countJumpedUnshieldedEnemies(state, myCorner, path) * 4.2
                } else {
                    0.0
                }
                val runeBonus = if (wantsRune && to in runes && distToTip <= distFromTip + 1) {
                    when (difficulty) {
                        CpuDifficulty.EASY -> 3.0
                        CpuDifficulty.MEDIUM -> 5.2
                        CpuDifficulty.HARD -> 6.5
                    }
                } else {
                    0.0
                }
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
                    centerAlignment + enterTargetBonus + jumpBonus + blitzChainBonus +
                    shoveBonus + runeBonus + winBonus + jitter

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
