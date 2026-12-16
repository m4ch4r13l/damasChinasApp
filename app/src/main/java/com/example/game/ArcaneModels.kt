package com.example.game

import androidx.compose.ui.graphics.Color
import kotlin.math.ceil

enum class GameMode(
    val wireValue: String,
    val titleEs: String,
    val shortDescriptionEs: String
) {
    CLASSIC(
        wireValue = "classic",
        titleEs = "Clásico",
        shortDescriptionEs = "Reglas tradicionales de Damas Chinas sin poderes."
    ),
    ARCANE(
        wireValue = "arcane",
        titleEs = "Batalla Arcano",
        shortDescriptionEs = "Casillas con runas mágicas y 12 poderes tácticos."
    ),
    BLITZ(
        wireValue = "blitz",
        titleEs = "Relámpago (Blitz)",
        shortDescriptionEs = "Reloj global de 10s, 20s o 30s · +5s por salto hacia tu meta."
    );

    companion object {
        fun fromWire(value: String?): GameMode = when (value?.lowercase()) {
            "arcane" -> ARCANE
            "blitz" -> BLITZ
            else -> CLASSIC
        }
    }
}

enum class ArcanePowerCategory(val labelEs: String) {
    MOBILITY("Movilidad y Avance"),
    SABOTAGE("Sabotaje y Control"),
    UTILITY("Defensa y Utilidad")
}

enum class ArcaneTargetingKind {
    INSTANT,
    SELECT_OWN_AND_ENEMY_MARBLE,
    SELECT_ENEMY_MARBLE,
    SELECT_EMPTY_TILE,
    SELECT_EMPTY_CENTER_TILE,
    SELECT_RIVAL_PLAYER
}

enum class ArcanePower(
    val wireValue: String,
    val titleEs: String,
    val shortDescEs: String,
    val category: ArcanePowerCategory,
    val targetingKind: ArcaneTargetingKind,
    val accentColor: Color,
    val isSabotage: Boolean = false
) {
    PHANTOM_JUMP(
        wireValue = "phantom_jump",
        titleEs = "Salto Fantasma",
        shortDescEs = "Este turno una ficha puede saltar sobre 2 fichas seguidas o cruzar un hueco extra.",
        category = ArcanePowerCategory.MOBILITY,
        targetingKind = ArcaneTargetingKind.INSTANT,
        accentColor = Color(0xFF81D4FA)
    ),
    DOUBLE_STEP(
        wireValue = "double_step",
        titleEs = "Paso Doble",
        shortDescEs = "Realiza un segundo movimiento simple (paso o salto sencillo) con otra ficha en este turno.",
        category = ArcanePowerCategory.MOBILITY,
        targetingKind = ArcaneTargetingKind.INSTANT,
        accentColor = Color(0xFF4DD0E1)
    ),
    GOAL_MAGNET(
        wireValue = "goal_magnet",
        titleEs = "Imán de Meta",
        shortDescEs = "Atrae automáticamente tu ficha más atrasada 2 casillas hacia tu triángulo meta.",
        category = ArcanePowerCategory.MOBILITY,
        targetingKind = ArcaneTargetingKind.INSTANT,
        accentColor = Color(0xFFFFCA28)
    ),
    CROSS_SWAP(
        wireValue = "cross_swap",
        titleEs = "Intercambio Cruzado",
        shortDescEs = "Elige 1 ficha propia y 1 ficha rival (fuera de su triángulo meta) e intercambia sus posiciones al instante.",
        category = ArcanePowerCategory.MOBILITY,
        targetingKind = ArcaneTargetingKind.SELECT_OWN_AND_ENEMY_MARBLE,
        accentColor = Color(0xFF69F0AE),
        isSabotage = true
    ),
    FREEZE(
        wireValue = "freeze",
        titleEs = "Congelar",
        shortDescEs = "Congela una ficha enemiga por 1 ronda completa (no puede moverse, sí saltar sobre ella).",
        category = ArcanePowerCategory.SABOTAGE,
        targetingKind = ArcaneTargetingKind.SELECT_ENEMY_MARBLE,
        accentColor = Color(0xFF4FC3F7),
        isSabotage = true
    ),
    PUSHBACK(
        wireValue = "pushback",
        titleEs = "Retroceso",
        shortDescEs = "Empuja una ficha rival seleccionada 1 casilla hacia atrás lejos de su meta.",
        category = ArcanePowerCategory.SABOTAGE,
        targetingKind = ArcaneTargetingKind.SELECT_ENEMY_MARBLE,
        accentColor = Color(0xFFFF8A65),
        isSabotage = true
    ),
    ARCANE_WALL(
        wireValue = "arcane_wall",
        titleEs = "Muro Arcano",
        shortDescEs = "Coloca un cristal bloqueador en una casilla vacía durante 2 rondas completas.",
        category = ArcanePowerCategory.SABOTAGE,
        targetingKind = ArcaneTargetingKind.SELECT_EMPTY_TILE,
        accentColor = Color(0xFFCE93D8)
    ),
    STOLEN_TURN(
        wireValue = "stolen_turn",
        titleEs = "Turno Robado",
        shortDescEs = "Cancela el siguiente turno del rival elegido (en 2 jugadores obtienes doble turno).",
        category = ArcanePowerCategory.SABOTAGE,
        targetingKind = ArcaneTargetingKind.SELECT_RIVAL_PLAYER,
        accentColor = Color(0xFFFF5252),
        isSabotage = true
    ),
    DECOY_ANCHOR(
        wireValue = "decoy_anchor",
        titleEs = "Ficha Señuelo",
        shortDescEs = "Coloca una ficha fantasma temporal en una casilla vacía del hexágono central para usarla como puente de saltos este turno.",
        category = ArcanePowerCategory.UTILITY,
        targetingKind = ArcaneTargetingKind.SELECT_EMPTY_CENTER_TILE,
        accentColor = Color(0xFFBA68C8)
    ),
    MAGIC_SHIELD(
        wireValue = "magic_shield",
        titleEs = "Escudo Mágico",
        shortDescEs = "Activa un aura protectora que bloquea y anula el próximo poder enemigo contra ti.",
        category = ArcanePowerCategory.UTILITY,
        targetingKind = ArcaneTargetingKind.INSTANT,
        accentColor = Color(0xFFFFD54F)
    ),
    POWER_THEFT(
        wireValue = "power_theft",
        titleEs = "Robo de Poder",
        shortDescEs = "Roba un poder al azar del inventario de un rival. Si ningún rival tiene poderes, se convierte automáticamente en Paso Doble.",
        category = ArcanePowerCategory.UTILITY,
        targetingKind = ArcaneTargetingKind.SELECT_RIVAL_PLAYER,
        accentColor = Color(0xFFF48FB1),
        isSabotage = true
    ),
    SHOVE_JUMP(
        wireValue = "shove_jump",
        titleEs = "Salto con Empuje",
        shortDescEs = "Este turno, cada vez que saltes sobre una ficha enemiga la empujas 1 casilla hacia atrás lejos de su meta.",
        category = ArcanePowerCategory.MOBILITY,
        targetingKind = ArcaneTargetingKind.INSTANT,
        accentColor = Color(0xFF9575CD)
    );

    companion object {
        fun fromWire(value: String?): ArcanePower? =
            entries.firstOrNull { it.wireValue == value }
    }
}

data class ArcaneRune(
    val coord: HexCoord,
    val turnsRemaining: Int,
    val maxTurns: Int
) {
    /**
     * Number of lit arc segments (1..4) around the rune tile; one arc extinguishes per completed round.
     */
    val remainingSegments: Int
        get() {
            val safeMax = maxTurns.coerceAtLeast(1)
            val safeRem = turnsRemaining.coerceIn(1, safeMax)
            return ceil((safeRem * 4.0) / safeMax).toInt().coerceIn(1, 4)
        }
}

data class ArcaneDecoy(
    val coord: HexCoord,
    val ownerSlot: Int,
    val ownerCorner: StarCorner
)

data class FrozenPiece(
    val coord: HexCoord,
    val ownerSlot: Int,
    val ownerCorner: StarCorner,
    val turnsRemaining: Int
)

data class ArcaneWall(
    val coord: HexCoord,
    val turnsRemaining: Int
)

data class ArcanePowerEvent(
    val seq: Int,
    val actorSlot: Int,
    val actorName: String,
    val power: ArcanePower? = null,
    val targetName: String? = null,
    val blockedByShield: Boolean = false,
    val summary: String,
    val focusCoords: List<HexCoord> = emptyList(),
    val isPickup: Boolean = false
) {
    fun toChatHistoryText(): String = when {
        isPickup -> "🔮 $summary"
        blockedByShield -> "🛡️ $summary"
        else -> "✨ $summary"
    }
}

data class ArcaneMatchState(
    val runeEntries: List<ArcaneRune> = emptyList(),
    val inventories: Map<Int, List<ArcanePower>> = emptyMap(),
    val frozenPieces: List<FrozenPiece> = emptyList(),
    val walls: List<ArcaneWall> = emptyList(),
    val shieldedSlots: Set<Int> = emptySet(),
    val skippedSlots: Set<Int> = emptySet(),
    val phantomJumpActive: Boolean = false,
    val doubleStepActive: Boolean = false,
    val doubleStepFirstMovedTo: HexCoord? = null,
    val shoveJumpActive: Boolean = false,
    val decoy: ArcaneDecoy? = null,
    val turnsSinceLastSpawn: Int = 0,
    val lastEvent: ArcanePowerEvent? = null,
    val actionSeq: Int = 0
) {
    val runes: Set<HexCoord>
        get() = runeEntries.mapTo(linkedSetOf()) { it.coord }

    fun runeAt(coord: HexCoord): ArcaneRune? = runeEntries.firstOrNull { it.coord == coord }

    fun inventoryFor(slot: Int): List<ArcanePower> = inventories[slot].orEmpty()

    fun isFrozen(coord: HexCoord): Boolean = frozenPieces.any { it.coord == coord }

    fun isWall(coord: HexCoord): Boolean = walls.any { it.coord == coord }

    fun hasShield(slot: Int): Boolean = slot in shieldedSlots

    fun isSkipped(slot: Int): Boolean = slot in skippedSlots

    fun toFirestoreMap(): Map<String, Any> {
        val invMap = inventories.entries.associate { (slot, powers) ->
            slot.toString() to powers.map { it.wireValue }
        }
        val map = linkedMapOf<String, Any>(
            "runes" to runeEntries.map { encodeRune(it) },
            "inventories" to invMap,
            "frozen" to frozenPieces.map { fp ->
                mapOf(
                    "c" to encodeCoord(fp.coord),
                    "s" to fp.ownerSlot,
                    "k" to fp.ownerCorner.id,
                    "t" to fp.turnsRemaining
                )
            },
            "walls" to walls.map { w ->
                mapOf(
                    "c" to encodeCoord(w.coord),
                    "t" to w.turnsRemaining
                )
            },
            "shields" to shieldedSlots.toList().sorted(),
            "skipped" to skippedSlots.toList().sorted(),
            "phantom" to phantomJumpActive,
            "doubleStep" to doubleStepActive,
            "doubleFirst" to (doubleStepFirstMovedTo?.let { encodeCoord(it) } ?: ""),
            "shoveJump" to shoveJumpActive,
            "spawnTurns" to turnsSinceLastSpawn,
            "seq" to actionSeq
        )
        decoy?.let { d ->
            map["decoy"] = mapOf(
                "c" to encodeCoord(d.coord),
                "s" to d.ownerSlot,
                "k" to d.ownerCorner.id
            )
        }
        lastEvent?.let { ev ->
            map["lastEvent"] = mapOf(
                "seq" to ev.seq,
                "actorSlot" to ev.actorSlot,
                "actorName" to ev.actorName,
                "power" to (ev.power?.wireValue ?: ""),
                "targetName" to (ev.targetName ?: ""),
                "blocked" to ev.blockedByShield,
                "summary" to ev.summary,
                "coords" to ev.focusCoords.map { encodeCoord(it) },
                "pickup" to ev.isPickup
            )
        }
        return map
    }

    companion object {
        const val MAX_INVENTORY_SIZE = 2
        const val MAX_ACTIVE_RUNES = 5
        const val ROUNDS_PER_RESPAWN = 3
        const val RUNE_LIFESPAN_ROUNDS = 4

        fun encodeCoord(coord: HexCoord): String = "${coord.q},${coord.r}"

        fun decodeCoord(raw: String?): HexCoord? {
            if (raw.isNullOrBlank()) return null
            val parts = raw.split(',')
            if (parts.size != 2) return null
            val q = parts[0].trim().toIntOrNull() ?: return null
            val r = parts[1].trim().toIntOrNull() ?: return null
            return HexCoord(q, r)
        }

        fun encodeRune(rune: ArcaneRune): String =
            "${rune.coord.q},${rune.coord.r}:${rune.turnsRemaining}:${rune.maxTurns}"

        fun decodeRune(raw: String?, defaultMaxTurns: Int = 8): ArcaneRune? {
            if (raw.isNullOrBlank()) return null
            val sections = raw.split(':')
            val coord = decodeCoord(sections.firstOrNull()) ?: return null
            val maxT = sections.getOrNull(2)?.toIntOrNull()?.coerceAtLeast(1) ?: defaultMaxTurns
            val remT = sections.getOrNull(1)?.toIntOrNull()?.coerceIn(1, maxT) ?: maxT
            return ArcaneRune(coord = coord, turnsRemaining = remT, maxTurns = maxT)
        }

        @Suppress("UNCHECKED_CAST")
        fun fromFirestoreMap(raw: Map<String, Any?>?): ArcaneMatchState? {
            if (raw == null) return null

            val runeEntries = (raw["runes"] as? List<*>)
                ?.mapNotNull { decodeRune(it as? String) }
                ?.distinctBy { it.coord }
                ?.take(MAX_ACTIVE_RUNES)
                .orEmpty()

            val inventories = buildMap<Int, List<ArcanePower>> {
                val invRaw = raw["inventories"] as? Map<*, *> ?: return@buildMap
                for ((k, v) in invRaw) {
                    val slot = k?.toString()?.toIntOrNull() ?: continue
                    val list = (v as? List<*>)
                        ?.mapNotNull { ArcanePower.fromWire(it as? String) }
                        ?.take(MAX_INVENTORY_SIZE)
                        .orEmpty()
                    if (list.isNotEmpty()) put(slot, list)
                }
            }

            val frozen = (raw["frozen"] as? List<*>)?.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                val coord = decodeCoord(m["c"] as? String) ?: return@mapNotNull null
                val slot = (m["s"] as? Number)?.toInt() ?: return@mapNotNull null
                val cornerId = (m["k"] as? Number)?.toInt() ?: 0
                val turns = (m["t"] as? Number)?.toInt() ?: 1
                if (turns <= 0) return@mapNotNull null
                FrozenPiece(
                    coord = coord,
                    ownerSlot = slot,
                    ownerCorner = StarCorner.fromId(cornerId),
                    turnsRemaining = turns
                )
            }.orEmpty()

            val walls = (raw["walls"] as? List<*>)?.mapNotNull { item ->
                val m = item as? Map<*, *> ?: return@mapNotNull null
                val coord = decodeCoord(m["c"] as? String) ?: return@mapNotNull null
                val turns = (m["t"] as? Number)?.toInt() ?: 1
                if (turns <= 0) return@mapNotNull null
                ArcaneWall(coord = coord, turnsRemaining = turns)
            }.orEmpty()

            val shields = (raw["shields"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?.toSet()
                .orEmpty()

            val skipped = (raw["skipped"] as? List<*>)
                ?.mapNotNull { (it as? Number)?.toInt() }
                ?.toSet()
                .orEmpty()

            val phantom = raw["phantom"] as? Boolean ?: false
            val doubleStep = raw["doubleStep"] as? Boolean ?: false
            val doubleFirst = decodeCoord(raw["doubleFirst"] as? String)
            val shoveJump = raw["shoveJump"] as? Boolean ?: false
            val decoyMap = raw["decoy"] as? Map<*, *>
            val decoy = decoyMap?.let { d ->
                val coord = decodeCoord(d["c"] as? String) ?: return@let null
                val slot = (d["s"] as? Number)?.toInt() ?: 0
                val cornerId = (d["k"] as? Number)?.toInt() ?: 0
                ArcaneDecoy(coord = coord, ownerSlot = slot, ownerCorner = StarCorner.fromId(cornerId))
            }
            val spawnTurns = (raw["spawnTurns"] as? Number)?.toInt() ?: 0
            val actionSeq = (raw["seq"] as? Number)?.toInt() ?: 0

            val eventMap = raw["lastEvent"] as? Map<*, *>
            val lastEvent = eventMap?.let { ev ->
                val summary = ev["summary"] as? String ?: return@let null
                ArcanePowerEvent(
                    seq = (ev["seq"] as? Number)?.toInt() ?: actionSeq,
                    actorSlot = (ev["actorSlot"] as? Number)?.toInt() ?: 0,
                    actorName = ev["actorName"] as? String ?: "",
                    power = ArcanePower.fromWire(ev["power"] as? String),
                    targetName = (ev["targetName"] as? String)?.takeIf { it.isNotBlank() },
                    blockedByShield = ev["blocked"] as? Boolean ?: false,
                    summary = summary,
                    focusCoords = (ev["coords"] as? List<*>)
                        ?.mapNotNull { decodeCoord(it as? String) }
                        .orEmpty(),
                    isPickup = ev["pickup"] as? Boolean ?: false
                )
            }

            return ArcaneMatchState(
                runeEntries = runeEntries,
                inventories = inventories,
                frozenPieces = frozen,
                walls = walls,
                shieldedSlots = shields,
                skippedSlots = skipped,
                phantomJumpActive = phantom,
                doubleStepActive = doubleStep,
                doubleStepFirstMovedTo = doubleFirst,
                shoveJumpActive = shoveJump,
                decoy = decoy,
                turnsSinceLastSpawn = spawnTurns,
                lastEvent = lastEvent,
                actionSeq = actionSeq
            )
        }
    }
}

sealed interface ArcanePowerTarget {
    data object None : ArcanePowerTarget
    data class SingleCoord(val coord: HexCoord) : ArcanePowerTarget
    data class CoordPair(val first: HexCoord, val second: HexCoord) : ArcanePowerTarget
    data class RivalSlot(val slot: Int) : ArcanePowerTarget
}

data class ArcanePowerCastResult(
    val nextState: GameState,
    val event: ArcanePowerEvent,
    val blockedByShield: Boolean = false
)
