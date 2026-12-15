package com.example.game

import kotlin.math.abs
import kotlin.random.Random

object ArcaneEngine {

    /**
     * Exact 61 holes of the central hexagon (never inside any of the 6 start/goal triangles).
     */
    val CENTER_HEX_HOLES: List<HexCoord> by lazy {
        ChineseCheckersEngine.ALL_HOLES
            .filter { ChineseCheckersEngine.holeHomeCorner(it) == null }
            .sortedWith(compareBy<HexCoord> { it.r }.thenBy { it.q })
    }

    val CENTER_HEX_SET: Set<HexCoord> by lazy {
        CENTER_HEX_HOLES.toHashSet()
    }

    data class FinalizeMoveResult(
        val board: Map<HexCoord, StarCorner>,
        val nextTurnIndex: Int,
        val arcane: ArcaneMatchState
    )

    fun createInitialArcaneState(
        board: Map<HexCoord, StarCorner>,
        activePlayerCount: Int = 2,
        random: Random = Random.Default
    ): ArcaneMatchState {
        val safePlayers = activePlayerCount.coerceAtLeast(2)
        val runeMaxTurns = safePlayers * ArcaneMatchState.RUNE_LIFESPAN_ROUNDS
        val runes = spawnRunes(
            existingRunes = emptyList(),
            board = board,
            walls = emptyList(),
            decoyCoord = null,
            runeMaxTurns = runeMaxTurns,
            random = random
        )
        return ArcaneMatchState(runeEntries = runes)
    }

    fun spawnRunes(
        existingRunes: List<ArcaneRune>,
        board: Map<HexCoord, StarCorner>,
        walls: List<ArcaneWall>,
        decoyCoord: HexCoord? = null,
        excludedCoords: Set<HexCoord> = emptySet(),
        maxRunes: Int = ArcaneMatchState.MAX_ACTIVE_RUNES,
        runeMaxTurns: Int = 8,
        random: Random = Random.Default
    ): List<ArcaneRune> {
        val needed = (maxRunes - existingRunes.size).coerceAtLeast(0)
        if (needed == 0) return existingRunes
        val existingCoords = existingRunes.mapTo(hashSetOf()) { it.coord }
        val wallCoords = walls.mapTo(hashSetOf()) { it.coord }
        val primaryCandidates = CENTER_HEX_HOLES.filter { hole ->
            hole !in existingCoords &&
                hole !in board &&
                hole !in wallCoords &&
                hole != decoyCoord &&
                hole !in excludedCoords
        }.shuffled(random)

        val picked = primaryCandidates.take(needed).toMutableList()
        if (picked.size < needed && excludedCoords.isNotEmpty()) {
            val fallback = CENTER_HEX_HOLES.filter { hole ->
                hole !in existingCoords &&
                    hole !in board &&
                    hole !in wallCoords &&
                    hole != decoyCoord &&
                    hole !in picked
            }.shuffled(random)
            picked.addAll(fallback.take(needed - picked.size))
        }
        val safeMax = runeMaxTurns.coerceAtLeast(4)
        return existingRunes + picked.map { coord ->
            ArcaneRune(coord = coord, turnsRemaining = safeMax, maxTurns = safeMax)
        }
    }

    /**
     * Returns all valid target coordinates for the current targeting step of [power].
     */
    fun getSelectableBoardTargets(
        state: GameState,
        power: ArcanePower,
        firstSelectedCoord: HexCoord? = null
    ): Set<HexCoord> {
        val arcane = state.arcane ?: return emptySet()
        val activePlayer = state.currentPlayer
        val wallCoords = arcane.walls.mapTo(hashSetOf()) { it.coord }
        val decoyCoord = arcane.decoy?.coord

        return when (power) {
            ArcanePower.CROSS_SWAP -> {
                val ownGoalHoles = ChineseCheckersEngine.CORNER_HOLES[activePlayer.corner.opposite()].orEmpty()
                if (firstSelectedCoord == null) {
                    // Step 1: pick 1 own marble NOT already inside own goal triangle
                    state.board.entries
                        .filter { (coord, corner) ->
                            corner == activePlayer.corner && coord !in ownGoalHoles
                        }
                        .mapTo(linkedSetOf()) { it.key }
                } else {
                    // Step 2: pick 1 active enemy marble NOT already inside that enemy's goal triangle
                    state.board.entries
                        .filter { (coord, corner) ->
                            if (corner == activePlayer.corner) return@filter false
                            val owner = state.players.firstOrNull { it.corner == corner }
                            if (owner == null || owner.isSurrendered) return@filter false
                            val enemyGoal = ChineseCheckersEngine.CORNER_HOLES[corner.opposite()].orEmpty()
                            coord !in enemyGoal
                        }
                        .mapTo(linkedSetOf()) { it.key }
                }
            }

            ArcanePower.FREEZE, ArcanePower.PUSHBACK -> {
                state.board.entries
                    .filter { (coord, corner) ->
                        if (corner == activePlayer.corner) return@filter false
                        val owner = state.players.firstOrNull { it.corner == corner }
                        if (owner == null || owner.isSurrendered) return@filter false
                        if (power == ArcanePower.FREEZE) {
                            !arcane.isFrozen(coord)
                        } else {
                            findBestPushbackDestination(state.board, wallCoords, decoyCoord, coord, corner) != null
                        }
                    }
                    .mapTo(linkedSetOf()) { it.key }
            }

            ArcanePower.ARCANE_WALL -> {
                ChineseCheckersEngine.ALL_HOLES.filterTo(linkedSetOf()) { hole ->
                    hole !in state.board &&
                        hole !in wallCoords &&
                        hole != decoyCoord &&
                        hole !in arcane.runes
                }
            }

            ArcanePower.DECOY_ANCHOR -> {
                CENTER_HEX_HOLES.filterTo(linkedSetOf()) { hole ->
                    hole !in state.board &&
                        hole !in wallCoords &&
                        hole != decoyCoord
                }
            }

            else -> emptySet()
        }
    }

    /**
     * Returns active rivals that can be targeted by rival-based powers (Turno Robado / Robo de Poder).
     */
    fun getSelectableRivals(state: GameState, power: ArcanePower): List<PlayerInfo> {
        val activePlayer = state.currentPlayer
        val arcane = state.arcane
        return state.players.filter { candidate ->
            candidate.slot != activePlayer.slot &&
                !candidate.isSurrendered &&
                when (power) {
                    ArcanePower.STOLEN_TURN -> {
                        arcane?.isSkipped(candidate.slot) != true
                    }
                    ArcanePower.POWER_THEFT -> {
                        arcane?.inventoryFor(candidate.slot)?.isNotEmpty() == true
                    }
                    else -> true
                }
        }
    }

    /**
     * Checks if [power] can be cast right now, returning null if valid or a concise Spanish hint if not.
     */
    fun validatePowerPrecondition(state: GameState, power: ArcanePower): String? {
        if (state.winner != null) return "La partida ya terminó."
        if (state.gameMode != GameMode.ARCANE) return "Solo disponible en Batalla Arcano."
        val arcane = state.arcane ?: return "Estado arcano no disponible."
        val activePlayer = state.currentPlayer
        if (arcane.doubleStepFirstMovedTo != null) {
            return "Completa tu segundo paso antes de usar otro poder."
        }
        val inv = arcane.inventoryFor(activePlayer.slot)
        if (power !in inv) return "No tienes ese poder en tu inventario."

        return when (power) {
            ArcanePower.PHANTOM_JUMP -> {
                if (arcane.phantomJumpActive) "Salto Fantasma ya está activo este turno." else null
            }
            ArcanePower.DOUBLE_STEP -> {
                if (arcane.doubleStepActive) "Paso Doble ya está activo este turno." else null
            }
            ArcanePower.GOAL_MAGNET -> {
                if (findGoalMagnetMove(state, activePlayer.corner) == null) {
                    "No hay espacio libre para atraer tu ficha más atrasada."
                } else null
            }
            ArcanePower.CROSS_SWAP -> {
                val ownEligible = getSelectableBoardTargets(state, power, firstSelectedCoord = null)
                if (ownEligible.isEmpty()) {
                    "Todas tus fichas ya están en tu triángulo meta."
                } else {
                    val enemyEligible = getSelectableBoardTargets(state, power, firstSelectedCoord = ownEligible.first())
                    if (enemyEligible.isEmpty()) "No hay fichas rivales fuera de su triángulo meta."
                    else null
                }
            }
            ArcanePower.FREEZE -> {
                if (getSelectableBoardTargets(state, power).isEmpty()) {
                    "No hay fichas rivales disponibles para congelar."
                } else null
            }
            ArcanePower.PUSHBACK -> {
                if (getSelectableBoardTargets(state, power).isEmpty()) {
                    "Ninguna ficha rival tiene espacio libre atrás para retroceder."
                } else null
            }
            ArcanePower.ARCANE_WALL -> {
                if (getSelectableBoardTargets(state, power).isEmpty()) {
                    "No hay casillas vacías disponibles para el muro."
                } else null
            }
            ArcanePower.STOLEN_TURN -> {
                if (getSelectableRivals(state, power).isEmpty()) {
                    "No hay rivales disponibles para robar turno."
                } else null
            }
            ArcanePower.DECOY_ANCHOR -> {
                if (arcane.decoy != null) {
                    "Ya colocaste una Ficha Señuelo en este turno."
                } else if (getSelectableBoardTargets(state, power).isEmpty()) {
                    "No hay casillas vacías en el hexágono central."
                } else null
            }
            ArcanePower.MAGIC_SHIELD -> {
                if (arcane.hasShield(activePlayer.slot)) "Ya tienes un Escudo Mágico activo." else null
            }
            ArcanePower.POWER_THEFT -> {
                // Never a dead card: if no rival has powers, automatically converts into Paso Doble!
                val rivalsWithPowers = getSelectableRivals(state, power)
                if (rivalsWithPowers.isEmpty() && arcane.doubleStepActive) {
                    "Ningún rival tiene poderes y Paso Doble ya está activo este turno."
                } else null
            }
            ArcanePower.SHOVE_JUMP -> {
                if (arcane.shoveJumpActive) "Salto con Empuje ya está activo este turno." else null
            }
        }
    }

    /**
     * Executes [power] cast by the active player with the given [target].
     * Returns null if invalid.
     */
    fun applyPower(
        state: GameState,
        power: ArcanePower,
        target: ArcanePowerTarget = ArcanePowerTarget.None,
        random: Random = Random.Default
    ): ArcanePowerCastResult? {
        if (validatePowerPrecondition(state, power) != null) return null
        val arcane = state.arcane ?: return null
        val actor = state.currentPlayer
        val activePlayerCount = state.players.count { !it.isSurrendered }.coerceAtLeast(2)

        val currentInv = arcane.inventoryFor(actor.slot).toMutableList()
        val idx = currentInv.indexOf(power)
        if (idx < 0) return null
        currentInv.removeAt(idx)

        val nextInventories = arcane.inventories.toMutableMap()
        if (currentInv.isEmpty()) nextInventories.remove(actor.slot) else nextInventories[actor.slot] = currentInv

        val nextSeq = arcane.actionSeq + 1
        val wallCoords = arcane.walls.mapTo(hashSetOf()) { it.coord }
        val decoyCoord = arcane.decoy?.coord

        val nextBoard = state.board.toMutableMap()
        var nextFrozen = arcane.frozenPieces.toMutableList()
        val nextWalls = arcane.walls.toMutableList()
        val nextShields = arcane.shieldedSlots.toMutableSet()
        val nextSkipped = arcane.skippedSlots.toMutableSet()
        var nextPhantom = arcane.phantomJumpActive
        var nextDoubleStep = arcane.doubleStepActive
        var nextShoveJump = arcane.shoveJumpActive
        var nextDecoy = arcane.decoy
        var blockedByShield = false
        var targetName: String? = null
        var focusCoords: List<HexCoord> = emptyList()
        var summary = "${actor.name} usó ${power.titleEs}"

        when (power) {
            ArcanePower.PHANTOM_JUMP -> {
                nextPhantom = true
                summary = "${actor.name} activó Salto Fantasma"
            }

            ArcanePower.DOUBLE_STEP -> {
                nextDoubleStep = true
                summary = "${actor.name} activó Paso Doble"
            }

            ArcanePower.SHOVE_JUMP -> {
                nextShoveJump = true
                summary = "${actor.name} activó Salto con Empuje"
            }

            ArcanePower.GOAL_MAGNET -> {
                val (from, to) = findGoalMagnetMove(state, actor.corner) ?: return null
                nextBoard.remove(from)
                nextBoard[to] = actor.corner
                focusCoords = listOf(from, to)
                summary = "${actor.name} usó Imán de Meta"
            }

            ArcanePower.CROSS_SWAP -> {
                val pair = target as? ArcanePowerTarget.CoordPair ?: return null
                val ownCoord = pair.first
                val enemyCoord = pair.second
                if (ownCoord == enemyCoord) return null
                if (nextBoard[ownCoord] != actor.corner) return null
                val enemyCorner = nextBoard[enemyCoord] ?: return null
                if (enemyCorner == actor.corner) return null

                val ownGoal = ChineseCheckersEngine.CORNER_HOLES[actor.corner.opposite()].orEmpty()
                val enemyGoal = ChineseCheckersEngine.CORNER_HOLES[enemyCorner.opposite()].orEmpty()
                if (ownCoord in ownGoal || enemyCoord in enemyGoal) return null

                val victim = state.players.firstOrNull { it.corner == enemyCorner && !it.isSurrendered }
                    ?: return null
                targetName = victim.name

                if (victim.slot in nextShields) {
                    nextShields.remove(victim.slot)
                    blockedByShield = true
                    focusCoords = listOf(enemyCoord)
                    summary = "¡Escudo Mágico de ${victim.name} bloqueó Intercambio Cruzado!"
                } else {
                    nextBoard[ownCoord] = enemyCorner
                    nextBoard[enemyCoord] = actor.corner
                    nextFrozen = nextFrozen.mapTo(mutableListOf()) { fp ->
                        when (fp.coord) {
                            ownCoord -> fp.copy(coord = enemyCoord)
                            enemyCoord -> fp.copy(coord = ownCoord)
                            else -> fp
                        }
                    }
                    focusCoords = listOf(ownCoord, enemyCoord)
                    summary = "${actor.name} usó Intercambio Cruzado con ${victim.name}"
                }
            }

            ArcanePower.FREEZE -> {
                val coord = (target as? ArcanePowerTarget.SingleCoord)?.coord ?: return null
                val victimCorner = nextBoard[coord] ?: return null
                if (victimCorner == actor.corner) return null
                val victim = state.players.firstOrNull { it.corner == victimCorner && !it.isSurrendered }
                    ?: return null
                if (arcane.isFrozen(coord)) return null
                targetName = victim.name
                focusCoords = listOf(coord)

                if (victim.slot in nextShields) {
                    nextShields.remove(victim.slot)
                    blockedByShield = true
                    summary = "¡Escudo Mágico de ${victim.name} bloqueó Congelar!"
                } else {
                    nextFrozen.add(
                        FrozenPiece(
                            coord = coord,
                            ownerSlot = victim.slot,
                            ownerCorner = victim.corner,
                            turnsRemaining = activePlayerCount
                        )
                    )
                    summary = "${actor.name} congeló una ficha de ${victim.name}"
                }
            }

            ArcanePower.PUSHBACK -> {
                val coord = (target as? ArcanePowerTarget.SingleCoord)?.coord ?: return null
                val victimCorner = nextBoard[coord] ?: return null
                if (victimCorner == actor.corner) return null
                val victim = state.players.firstOrNull { it.corner == victimCorner && !it.isSurrendered }
                    ?: return null
                val dest = findBestPushbackDestination(nextBoard, wallCoords, decoyCoord, coord, victimCorner)
                    ?: return null
                targetName = victim.name

                if (victim.slot in nextShields) {
                    nextShields.remove(victim.slot)
                    blockedByShield = true
                    focusCoords = listOf(coord)
                    summary = "¡Escudo Mágico de ${victim.name} bloqueó Retroceso!"
                } else {
                    nextBoard.remove(coord)
                    nextBoard[dest] = victimCorner
                    nextFrozen = nextFrozen.mapTo(mutableListOf()) { fp ->
                        if (fp.coord == coord) fp.copy(coord = dest) else fp
                    }
                    focusCoords = listOf(coord, dest)
                    summary = "${actor.name} usó Retroceso contra ${victim.name}"
                }
            }

            ArcanePower.ARCANE_WALL -> {
                val coord = (target as? ArcanePowerTarget.SingleCoord)?.coord ?: return null
                if (coord !in ChineseCheckersEngine.ALL_HOLES) return null
                if (coord in nextBoard || coord in wallCoords || coord == decoyCoord || coord in arcane.runes) return null
                nextWalls.add(ArcaneWall(coord = coord, turnsRemaining = activePlayerCount * 2))
                focusCoords = listOf(coord)
                summary = "${actor.name} levantó un Muro Arcano"
            }

            ArcanePower.DECOY_ANCHOR -> {
                val coord = (target as? ArcanePowerTarget.SingleCoord)?.coord ?: return null
                if (coord !in CENTER_HEX_SET) return null
                if (coord in nextBoard || coord in wallCoords || coord == decoyCoord) return null
                nextDecoy = ArcaneDecoy(coord = coord, ownerSlot = actor.slot, ownerCorner = actor.corner)
                focusCoords = listOf(coord)
                summary = "${actor.name} invocó una Ficha Señuelo"
            }

            ArcanePower.STOLEN_TURN -> {
                val eligibleRivals = getSelectableRivals(state, power)
                val victim = when (target) {
                    is ArcanePowerTarget.RivalSlot -> eligibleRivals.firstOrNull { it.slot == target.slot }
                    ArcanePowerTarget.None -> if (eligibleRivals.size == 1) eligibleRivals.first() else null
                    else -> null
                } ?: return null
                targetName = victim.name
                val victimAnchor = nextBoard.entries
                    .filter { it.value == victim.corner }
                    .minByOrNull { it.key.hexDistance(victim.corner.opposite().tip) }
                    ?.key ?: victim.corner.tip
                focusCoords = listOf(victimAnchor)

                if (victim.slot in nextShields) {
                    nextShields.remove(victim.slot)
                    blockedByShield = true
                    summary = "¡Escudo Mágico de ${victim.name} bloqueó Turno Robado!"
                } else {
                    nextSkipped.add(victim.slot)
                    summary = "${actor.name} robó el siguiente turno de ${victim.name}"
                }
            }

            ArcanePower.MAGIC_SHIELD -> {
                nextShields.add(actor.slot)
                summary = "${actor.name} activó Escudo Mágico"
            }

            ArcanePower.POWER_THEFT -> {
                val rivalsWithPowers = getSelectableRivals(state, power)
                if (rivalsWithPowers.isEmpty()) {
                    // Fallback: automatically becomes Paso Doble so it is never a dead card!
                    if (nextDoubleStep) return null
                    nextDoubleStep = true
                    summary = "${actor.name} usó Robo de Poder (convertido en Paso Doble)"
                } else {
                    val victim = when (target) {
                        is ArcanePowerTarget.RivalSlot -> rivalsWithPowers.firstOrNull { it.slot == target.slot }
                        ArcanePowerTarget.None -> if (rivalsWithPowers.size == 1) rivalsWithPowers.first() else null
                        else -> null
                    } ?: return null
                    targetName = victim.name
                    val victimAnchor = nextBoard.entries
                        .filter { it.value == victim.corner }
                        .minByOrNull { it.key.hexDistance(victim.corner.opposite().tip) }
                        ?.key ?: victim.corner.tip
                    focusCoords = listOf(victimAnchor)

                    if (victim.slot in nextShields) {
                        nextShields.remove(victim.slot)
                        blockedByShield = true
                        summary = "¡Escudo Mágico de ${victim.name} bloqueó Robo de Poder!"
                    } else {
                        val victimInv = nextInventories[victim.slot].orEmpty().toMutableList()
                        if (victimInv.isEmpty()) return null
                        val stolenIdx = random.nextInt(victimInv.size)
                        val stolenPower = victimInv.removeAt(stolenIdx)
                        if (victimInv.isEmpty()) nextInventories.remove(victim.slot)
                        else nextInventories[victim.slot] = victimInv

                        currentInv.add(stolenPower)
                        nextInventories[actor.slot] = currentInv.takeLast(ArcaneMatchState.MAX_INVENTORY_SIZE)
                        summary = "${actor.name} robó ${stolenPower.titleEs} a ${victim.name}"
                    }
                }
            }
        }

        // Check if a movement/swap power completed any player's goal triangle (actor checked first)
        val actorTargetHoles = ChineseCheckersEngine.CORNER_HOLES[actor.corner.opposite()].orEmpty()
        val winner: PlayerInfo? = if (actorTargetHoles.isNotEmpty() && actorTargetHoles.all { nextBoard[it] == actor.corner }) {
            actor
        } else {
            state.winner
        }

        val event = ArcanePowerEvent(
            seq = nextSeq,
            actorSlot = actor.slot,
            actorName = actor.name,
            power = power,
            targetName = targetName,
            blockedByShield = blockedByShield,
            summary = summary,
            focusCoords = focusCoords
        )

        val nextArcane = arcane.copy(
            inventories = nextInventories,
            frozenPieces = nextFrozen,
            walls = nextWalls,
            shieldedSlots = nextShields,
            skippedSlots = nextSkipped,
            phantomJumpActive = nextPhantom,
            doubleStepActive = nextDoubleStep,
            shoveJumpActive = nextShoveJump,
            decoy = nextDecoy,
            lastEvent = event,
            actionSeq = nextSeq
        )

        val nextState = state.copy(
            board = nextBoard,
            winner = winner,
            arcane = nextArcane
        )
        return ArcanePowerCastResult(
            nextState = nextState,
            event = event,
            blockedByShield = blockedByShield
        )
    }

    /**
     * Called by [ChineseCheckersEngine.applyMove] after the marble moves from [from] to [to] along [path].
     * Applies Salto con Empuje shoves, Paso Doble continuation, rune pickup on turn-end landing,
     * 4-round rune lifespan decay & relocation, duration tick-down, decoy cleanup, and turn-skipping.
     */
    fun finalizeMove(
        previousState: GameState,
        nextBoard: Map<HexCoord, StarCorner>,
        from: HexCoord,
        to: HexCoord,
        path: List<HexCoord> = listOf(from, to),
        hasWon: Boolean,
        random: Random = Random.Default
    ): FinalizeMoveResult {
        val activePlayerCount = previousState.players.count { !it.isSurrendered }.coerceAtLeast(2)
        val arcane = previousState.arcane ?: createInitialArcaneState(nextBoard, activePlayerCount, random)
        val actor = previousState.currentPlayer

        val workingBoard = nextBoard.toMutableMap()
        var nextFrozen = arcane.frozenPieces.toMutableList()
        val nextShields = arcane.shieldedSlots.toMutableSet()
        var nextSeq = arcane.actionSeq
        var nextEvent = arcane.lastEvent

        // 0. Salto con Empuje: push every enemy marble jumped over 1 space backward!
        if (arcane.shoveJumpActive && path.size >= 2) {
            val wallCoords = arcane.walls.mapTo(hashSetOf()) { it.coord }
            val decoyCoord = arcane.decoy?.coord
            val jumpedEnemies = collectJumpedEnemyCoords(path, previousState.board, actor.corner)
            val pushedPairs = mutableListOf<HexCoord>()
            var pushedCount = 0

            for (enemyCoord in jumpedEnemies) {
                val enemyCorner = workingBoard[enemyCoord] ?: continue
                if (enemyCorner == actor.corner) continue
                val victim = previousState.players.firstOrNull { it.corner == enemyCorner && !it.isSurrendered }
                    ?: continue

                if (victim.slot in nextShields) {
                    nextShields.remove(victim.slot)
                    nextSeq += 1
                    nextEvent = ArcanePowerEvent(
                        seq = nextSeq,
                        actorSlot = actor.slot,
                        actorName = actor.name,
                        power = ArcanePower.SHOVE_JUMP,
                        targetName = victim.name,
                        blockedByShield = true,
                        summary = "¡Escudo Mágico de ${victim.name} bloqueó Salto con Empuje!",
                        focusCoords = listOf(enemyCoord)
                    )
                    continue
                }

                val dest = findBestPushbackDestination(
                    board = workingBoard,
                    wallCoords = wallCoords,
                    decoyCoord = decoyCoord,
                    enemyCoord = enemyCoord,
                    enemyCorner = enemyCorner
                )
                if (dest != null) {
                    workingBoard.remove(enemyCoord)
                    workingBoard[dest] = enemyCorner
                    nextFrozen = nextFrozen.mapTo(mutableListOf()) { fp ->
                        if (fp.coord == enemyCoord) fp.copy(coord = dest) else fp
                    }
                    pushedPairs.add(enemyCoord)
                    pushedPairs.add(dest)
                    pushedCount += 1
                }
            }

            if (pushedCount > 0) {
                nextSeq += 1
                val msg = if (pushedCount == 1) {
                    "${actor.name} empujó 1 ficha rival con Salto con Empuje"
                } else {
                    "${actor.name} empujó $pushedCount fichas rivales con Salto con Empuje"
                }
                nextEvent = ArcanePowerEvent(
                    seq = nextSeq,
                    actorSlot = actor.slot,
                    actorName = actor.name,
                    power = ArcanePower.SHOVE_JUMP,
                    summary = msg,
                    focusCoords = pushedPairs
                )
            }
        }

        // If winner decided, clear active turn buffs & decoy and return
        if (hasWon) {
            return FinalizeMoveResult(
                board = workingBoard,
                nextTurnIndex = previousState.currentTurnIndex,
                arcane = arcane.copy(
                    frozenPieces = nextFrozen,
                    shieldedSlots = nextShields,
                    phantomJumpActive = false,
                    doubleStepActive = false,
                    doubleStepFirstMovedTo = null,
                    shoveJumpActive = false,
                    decoy = null,
                    lastEvent = nextEvent,
                    actionSeq = nextSeq
                )
            )
        }

        // Check Paso Doble: if active and this was the 1st move, verify if another marble can make a simple 2nd move
        if (arcane.doubleStepActive && arcane.doubleStepFirstMovedTo == null) {
            val midArcane = arcane.copy(
                frozenPieces = nextFrozen,
                shieldedSlots = nextShields,
                phantomJumpActive = false,
                doubleStepActive = true,
                doubleStepFirstMovedTo = to,
                lastEvent = nextEvent,
                actionSeq = nextSeq
            )
            val probeState = previousState.copy(
                board = workingBoard,
                arcane = midArcane
            )
            val hasSecondMove = workingBoard.entries.any { (coord, corner) ->
                corner == actor.corner &&
                    coord != to &&
                    ChineseCheckersEngine.getValidMoves(probeState, coord).isNotEmpty()
            }
            if (hasSecondMove) {
                return FinalizeMoveResult(
                    board = workingBoard,
                    nextTurnIndex = previousState.currentTurnIndex,
                    arcane = midArcane
                )
            }
        }

        // Turn is ending! Decoy vanishes automatically at the end of the turn.
        var nextRunes = arcane.runeEntries
        val nextInventories = arcane.inventories.toMutableMap()

        // 1. Rune pickup ONLY when ending turn landing directly on a rune tile
        if (nextRunes.any { it.coord == to }) {
            nextRunes = nextRunes.filterNot { it.coord == to }
            val granted = ArcanePower.entries[random.nextInt(ArcanePower.entries.size)]
            val currentInv = nextInventories[actor.slot].orEmpty().toMutableList()
            val replacedOldest = currentInv.size >= ArcaneMatchState.MAX_INVENTORY_SIZE
            if (replacedOldest) {
                currentInv.removeAt(0)
            }
            currentInv.add(granted)
            nextInventories[actor.slot] = currentInv
            nextSeq += 1
            val pickupSummary = if (replacedOldest) {
                "${actor.name} obtuvo ${granted.titleEs} (reemplazó el poder más antiguo)"
            } else {
                "${actor.name} recogió ${granted.titleEs}"
            }
            nextEvent = ArcanePowerEvent(
                seq = nextSeq,
                actorSlot = actor.slot,
                actorName = actor.name,
                power = granted,
                summary = pickupSummary,
                focusCoords = listOf(to),
                isPickup = true
            )
        }

        // 2. Tick down frozen pieces, arcane walls, and 4-round rune lifespans
        var tickedFrozen = tickFrozen(nextFrozen)
        var nextWalls = tickWalls(arcane.walls)
        val runeMaxTurns = activePlayerCount * ArcaneMatchState.RUNE_LIFESPAN_ROUNDS
        nextRunes = tickAndRecycleRunes(
            runes = nextRunes,
            board = workingBoard,
            walls = nextWalls,
            runeMaxTurns = runeMaxTurns,
            random = random
        )

        val nextSkipped = arcane.skippedSlots.toMutableSet()
        var nextSpawnTurns = arcane.turnsSinceLastSpawn + 1

        // 3. Advance turn index, skipping any player with a stolen turn
        var nextTurnIndex = ChineseCheckersEngine.nextActiveTurnIndex(
            previousState.players,
            previousState.currentTurnIndex
        )
        var guard = 0
        while (guard < previousState.players.size) {
            val candidate = previousState.players[nextTurnIndex]
            if (candidate.slot in nextSkipped) {
                nextSkipped.remove(candidate.slot)
                tickedFrozen = tickFrozen(tickedFrozen)
                nextWalls = tickWalls(nextWalls)
                nextRunes = tickAndRecycleRunes(
                    runes = nextRunes,
                    board = workingBoard,
                    walls = nextWalls,
                    runeMaxTurns = runeMaxTurns,
                    random = random
                )
                nextSpawnTurns += 1
                nextSeq += 1
                nextEvent = ArcanePowerEvent(
                    seq = nextSeq,
                    actorSlot = candidate.slot,
                    actorName = candidate.name,
                    power = ArcanePower.STOLEN_TURN,
                    summary = "${candidate.name} perdió su turno (Turno Robado)",
                    focusCoords = listOf(candidate.corner.tip)
                )
                nextTurnIndex = ChineseCheckersEngine.nextActiveTurnIndex(
                    previousState.players,
                    nextTurnIndex
                )
                guard += 1
            } else {
                break
            }
        }

        // 4. Regenerate picked-up runes every 3 full rounds up to max 5 active runes
        val turnsPerRespawn = activePlayerCount * ArcaneMatchState.ROUNDS_PER_RESPAWN
        if (nextSpawnTurns >= turnsPerRespawn) {
            nextSpawnTurns %= turnsPerRespawn
            nextRunes = spawnRunes(
                existingRunes = nextRunes,
                board = workingBoard,
                walls = nextWalls,
                decoyCoord = null,
                runeMaxTurns = runeMaxTurns,
                random = random
            )
        }

        return FinalizeMoveResult(
            board = workingBoard,
            nextTurnIndex = nextTurnIndex,
            arcane = arcane.copy(
                runeEntries = nextRunes,
                inventories = nextInventories,
                frozenPieces = tickedFrozen,
                walls = nextWalls,
                shieldedSlots = nextShields,
                skippedSlots = nextSkipped,
                phantomJumpActive = false,
                doubleStepActive = false,
                doubleStepFirstMovedTo = null,
                shoveJumpActive = false,
                decoy = null,
                turnsSinceLastSpawn = nextSpawnTurns,
                lastEvent = nextEvent,
                actionSeq = nextSeq
            )
        )
    }

    /**
     * Handles a skipped turn caused by the optional 60-second turn timer expiring in Batalla Arcano.
     */
    fun finalizeTurnTimeout(
        previousState: GameState,
        random: Random = Random.Default
    ): Pair<Int, ArcaneMatchState> {
        val activePlayerCount = previousState.players.count { !it.isSurrendered }.coerceAtLeast(2)
        val arcane = previousState.arcane ?: createInitialArcaneState(previousState.board, activePlayerCount, random)
        val runeMaxTurns = activePlayerCount * ArcaneMatchState.RUNE_LIFESPAN_ROUNDS

        var tickedFrozen = tickFrozen(arcane.frozenPieces)
        var nextWalls = tickWalls(arcane.walls)
        var nextRunes = tickAndRecycleRunes(
            runes = arcane.runeEntries,
            board = previousState.board,
            walls = nextWalls,
            runeMaxTurns = runeMaxTurns,
            random = random
        )
        val nextSkipped = arcane.skippedSlots.toMutableSet()
        var nextSpawnTurns = arcane.turnsSinceLastSpawn + 1
        var nextSeq = arcane.actionSeq
        var nextEvent = arcane.lastEvent

        var nextTurnIndex = ChineseCheckersEngine.nextActiveTurnIndex(
            previousState.players,
            previousState.currentTurnIndex
        )
        var guard = 0
        while (guard < previousState.players.size) {
            val candidate = previousState.players[nextTurnIndex]
            if (candidate.slot in nextSkipped) {
                nextSkipped.remove(candidate.slot)
                tickedFrozen = tickFrozen(tickedFrozen)
                nextWalls = tickWalls(nextWalls)
                nextRunes = tickAndRecycleRunes(
                    runes = nextRunes,
                    board = previousState.board,
                    walls = nextWalls,
                    runeMaxTurns = runeMaxTurns,
                    random = random
                )
                nextSpawnTurns += 1
                nextSeq += 1
                nextEvent = ArcanePowerEvent(
                    seq = nextSeq,
                    actorSlot = candidate.slot,
                    actorName = candidate.name,
                    power = ArcanePower.STOLEN_TURN,
                    summary = "${candidate.name} perdió su turno (Turno Robado)",
                    focusCoords = listOf(candidate.corner.tip)
                )
                nextTurnIndex = ChineseCheckersEngine.nextActiveTurnIndex(
                    previousState.players,
                    nextTurnIndex
                )
                guard += 1
            } else {
                break
            }
        }

        val turnsPerRespawn = activePlayerCount * ArcaneMatchState.ROUNDS_PER_RESPAWN
        if (nextSpawnTurns >= turnsPerRespawn) {
            nextSpawnTurns %= turnsPerRespawn
            nextRunes = spawnRunes(
                existingRunes = nextRunes,
                board = previousState.board,
                walls = nextWalls,
                decoyCoord = null,
                runeMaxTurns = runeMaxTurns,
                random = random
            )
        }

        return nextTurnIndex to arcane.copy(
            runeEntries = nextRunes,
            frozenPieces = tickedFrozen,
            walls = nextWalls,
            skippedSlots = nextSkipped,
            phantomJumpActive = false,
            doubleStepActive = false,
            doubleStepFirstMovedTo = null,
            shoveJumpActive = false,
            decoy = null,
            turnsSinceLastSpawn = nextSpawnTurns,
            lastEvent = nextEvent,
            actionSeq = nextSeq
        )
    }

    /**
     * Collects all distinct enemy marble coordinates jumped over along [path].
     */
    fun collectJumpedEnemyCoords(
        path: List<HexCoord>,
        boardBeforeMove: Map<HexCoord, StarCorner>,
        actorCorner: StarCorner
    ): List<HexCoord> {
        val result = linkedSetOf<HexCoord>()
        for (i in 0 until path.lastIndex) {
            val a = path[i]
            val b = path[i + 1]
            val dist = a.hexDistance(b)
            if (dist < 2) continue
            val dq = b.q - a.q
            val dr = b.r - a.r
            if (dq % dist != 0 || dr % dist != 0) continue
            val step = HexCoord(dq / dist, dr / dist)
            for (k in 1 until dist) {
                val mid = HexCoord(a.q + step.q * k, a.r + step.r * k)
                val owner = boardBeforeMove[mid]
                if (owner != null && owner != actorCorner) {
                    result.add(mid)
                }
            }
        }
        return result.toList()
    }

    fun cleanupSurrenderedPlayer(arcane: ArcaneMatchState?, surrenderedSlot: Int): ArcaneMatchState? {
        if (arcane == null) return null
        return arcane.copy(
            inventories = arcane.inventories - surrenderedSlot,
            frozenPieces = arcane.frozenPieces.filterNot { it.ownerSlot == surrenderedSlot },
            shieldedSlots = arcane.shieldedSlots - surrenderedSlot,
            skippedSlots = arcane.skippedSlots - surrenderedSlot,
            phantomJumpActive = false,
            doubleStepActive = false,
            doubleStepFirstMovedTo = null,
            shoveJumpActive = false,
            decoy = if (arcane.decoy?.ownerSlot == surrenderedSlot) null else arcane.decoy
        )
    }

    fun findGoalMagnetMove(state: GameState, corner: StarCorner): Pair<HexCoord, HexCoord>? {
        val arcane = state.arcane ?: return null
        val wallCoords = arcane.walls.mapTo(hashSetOf()) { it.coord }
        val decoyCoord = arcane.decoy?.coord
        val targetTip = corner.opposite().tip

        val eligibleMarbles = state.board.entries
            .filter { (coord, owner) -> owner == corner && !arcane.isFrozen(coord) }
            .map { it.key }
            .sortedByDescending { it.hexDistance(targetTip) }

        for (marble in eligibleMarbles) {
            val currentDist = marble.hexDistance(targetTip)
            if (currentDist <= 0) continue

            // Prefer empty non-walled hole within distance 1..2 that makes the greatest progress toward target tip
            val bestDest = ChineseCheckersEngine.ALL_HOLES
                .filter { hole ->
                    val stepDist = marble.hexDistance(hole)
                    stepDist in 1..2 &&
                        hole !in state.board &&
                        hole !in wallCoords &&
                        hole != decoyCoord &&
                        hole.hexDistance(targetTip) < currentDist
                }
                .maxWithOrNull(
                    compareBy<HexCoord> { currentDist - it.hexDistance(targetTip) }
                        .thenBy { marble.hexDistance(it) }
                )

            if (bestDest != null) {
                return marble to bestDest
            }
        }
        return null
    }

    /**
     * Finds the best adjacent (exact distance 1) empty non-walled hole pushing [enemyCoord]
     * strictly farther away from [enemyCorner]'s goal triangle.
     * Used by both Retroceso (balanced to 1 tile) and Salto con Empuje.
     */
    fun findBestPushbackDestination(
        board: Map<HexCoord, StarCorner>,
        wallCoords: Set<HexCoord>,
        decoyCoord: HexCoord? = null,
        enemyCoord: HexCoord,
        enemyCorner: StarCorner
    ): HexCoord? {
        val enemyTargetTip = enemyCorner.opposite().tip
        val currentDist = enemyCoord.hexDistance(enemyTargetTip)

        return HexCoord.DIRECTIONS
            .map { enemyCoord + it }
            .filter { hole ->
                hole in ChineseCheckersEngine.ALL_HOLES &&
                    hole !in board &&
                    hole !in wallCoords &&
                    hole != decoyCoord &&
                    hole.hexDistance(enemyTargetTip) > currentDist
            }
            .maxWithOrNull(
                compareBy<HexCoord> { it.hexDistance(enemyTargetTip) - currentDist }
                    .thenBy { -abs(it.q) - abs(it.r) }
            )
    }

    private fun tickAndRecycleRunes(
        runes: List<ArcaneRune>,
        board: Map<HexCoord, StarCorner>,
        walls: List<ArcaneWall>,
        runeMaxTurns: Int,
        random: Random
    ): List<ArcaneRune> {
        val surviving = mutableListOf<ArcaneRune>()
        val expiredCoords = hashSetOf<HexCoord>()
        var expiredCount = 0

        for (rune in runes) {
            val rem = rune.turnsRemaining - 1
            if (rem > 0) {
                surviving.add(rune.copy(turnsRemaining = rem))
            } else {
                expiredCoords.add(rune.coord)
                expiredCount += 1
            }
        }

        if (expiredCount <= 0) return surviving

        // Relocate each expired rune immediately to another empty center-hex tile with fresh 4-round life
        val targetTotal = (surviving.size + expiredCount).coerceAtMost(ArcaneMatchState.MAX_ACTIVE_RUNES)
        return spawnRunes(
            existingRunes = surviving,
            board = board,
            walls = walls,
            decoyCoord = null,
            excludedCoords = expiredCoords,
            maxRunes = targetTotal,
            runeMaxTurns = runeMaxTurns,
            random = random
        )
    }

    private fun tickFrozen(list: List<FrozenPiece>): List<FrozenPiece> =
        list.mapNotNull { fp ->
            val rem = fp.turnsRemaining - 1
            if (rem > 0) fp.copy(turnsRemaining = rem) else null
        }

    private fun tickWalls(list: List<ArcaneWall>): List<ArcaneWall> =
        list.mapNotNull { w ->
            val rem = w.turnsRemaining - 1
            if (rem > 0) w.copy(turnsRemaining = rem) else null
        }
}
