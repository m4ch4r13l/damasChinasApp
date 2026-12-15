package com.example.game

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.sqrt

data class HexCoord(val q: Int, val r: Int) {
    val s: Int get() = -q - r

    operator fun plus(other: HexCoord): HexCoord = HexCoord(q + other.q, r + other.r)
    operator fun minus(other: HexCoord): HexCoord = HexCoord(q - other.q, r - other.r)

    fun hexDistance(other: HexCoord): Int {
        val dq = abs(q - other.q)
        val dr = abs(r - other.r)
        val ds = abs(s - other.s)
        return max(dq, max(dr, ds))
    }

    /**
     * Converts axial hex coordinates to normalized 2D Cartesian coordinates where
     * all 6 star tips lie at exact radius 12.0 from the origin (0, 0).
     */
    fun toNormalizedPoint(): Pair<Float, Float> {
        val x = SQRT_3 * (q + r * 0.5f)
        val y = 1.5f * r
        return x to y
    }

    companion object {
        private val SQRT_3 = sqrt(3.0).toFloat()

        val DIRECTIONS: List<HexCoord> = listOf(
            HexCoord(1, 0),
            HexCoord(-1, 0),
            HexCoord(0, 1),
            HexCoord(0, -1),
            HexCoord(1, -1),
            HexCoord(-1, 1)
        )
    }
}

enum class StarCorner(
    val id: Int,
    val labelEs: String,
    val tip: HexCoord
) {
    BOTTOM(0, "Rojo", HexCoord(-4, 8)),
    BOTTOM_LEFT(1, "Violeta", HexCoord(-8, 4)),
    TOP_LEFT(2, "Verde", HexCoord(-4, -4)),
    TOP(3, "Azul", HexCoord(4, -8)),
    TOP_RIGHT(4, "Ámbar", HexCoord(8, -4)),
    BOTTOM_RIGHT(5, "Turquesa", HexCoord(4, 4));

    fun opposite(): StarCorner = entries[(id + 3) % 6]

    fun autoRotationDegrees(): Float = (-60f * id + 360f) % 360f

    companion object {
        fun fromId(id: Int): StarCorner = entries.firstOrNull { it.id == id } ?: BOTTOM

        fun cornersForPlayerCount(count: Int): List<StarCorner> = when (count.coerceIn(2, 6)) {
            2 -> listOf(BOTTOM, TOP)
            3 -> listOf(BOTTOM, TOP_LEFT, TOP_RIGHT)
            4 -> listOf(BOTTOM, BOTTOM_LEFT, TOP, TOP_RIGHT)
            5 -> listOf(BOTTOM, BOTTOM_LEFT, TOP_LEFT, TOP, TOP_RIGHT)
            else -> listOf(BOTTOM, BOTTOM_LEFT, TOP_LEFT, TOP, TOP_RIGHT, BOTTOM_RIGHT)
        }
    }
}

/**
 * The 3 opposing diagonal color lines ("líneas de colores") across the 6-pointed star.
 */
enum class ColorAxis(
    val id: Int,
    val primaryCorner: StarCorner,
    val oppositeCorner: StarCorner,
    val labelEs: String
) {
    RED_BLUE(0, StarCorner.BOTTOM, StarCorner.TOP, "Rojo · Azul"),
    VIOLET_AMBER(1, StarCorner.BOTTOM_LEFT, StarCorner.TOP_RIGHT, "Violeta · Ámbar"),
    GREEN_TEAL(2, StarCorner.TOP_LEFT, StarCorner.BOTTOM_RIGHT, "Verde · Turquesa");

    val corners: List<StarCorner>
        get() = listOf(primaryCorner, oppositeCorner)

    fun contains(corner: StarCorner): Boolean =
        corner == primaryCorner || corner == oppositeCorner

    companion object {
        fun fromId(id: Int): ColorAxis = entries.firstOrNull { it.id == id } ?: RED_BLUE

        fun forCorner(corner: StarCorner): ColorAxis =
            entries.first { it.contains(corner) }
    }
}

/**
 * Encapsulates which color line(s) are active on the star and which exact color
 * the player chooses to play on those active line(s).
 */
data class BoardColorConfig(
    val playerCount: Int = 2,
    val selectedAxes: List<ColorAxis> = listOf(ColorAxis.RED_BLUE),
    val useAlternateTriangleFor3: Boolean = false,
    val preferredCorner: StarCorner = StarCorner.BOTTOM
) {
    fun effectiveAxes(): List<ColorAxis> = when (playerCount.coerceIn(2, 6)) {
        2 -> listOf(selectedAxes.firstOrNull() ?: ColorAxis.RED_BLUE)
        4 -> {
            val distinct = selectedAxes.distinct().take(2).toMutableList()
            for (fallback in ColorAxis.entries) {
                if (distinct.size >= 2) break
                if (fallback !in distinct) distinct.add(fallback)
            }
            distinct
        }
        6 -> ColorAxis.entries
        else -> ColorAxis.entries
    }

    fun activeCornersClockwise(): List<StarCorner> = when (playerCount.coerceIn(2, 6)) {
        2 -> effectiveAxes().first().corners.sortedBy { it.id }
        3 -> if (!useAlternateTriangleFor3) {
            listOf(StarCorner.BOTTOM, StarCorner.TOP_LEFT, StarCorner.TOP_RIGHT)
        } else {
            listOf(StarCorner.BOTTOM_LEFT, StarCorner.TOP, StarCorner.BOTTOM_RIGHT)
        }
        4 -> effectiveAxes().flatMap { it.corners }.sortedBy { it.id }
        5 -> {
            val all = StarCorner.entries
            val start = preferredCorner.id
            (0 until 5).map { StarCorner.fromId((start + it) % 6) }.sortedBy { it.id }
        }
        else -> StarCorner.entries.toList()
    }

    fun effectivePreferredCorner(): StarCorner {
        val active = activeCornersClockwise()
        return if (preferredCorner in active) preferredCorner else active.first()
    }

    /**
     * Returns the active corners in clockwise order starting with the player's chosen corner.
     */
    fun orderedCornersForPlayers(): List<StarCorner> {
        val active = activeCornersClockwise()
        val chosen = effectivePreferredCorner()
        val startIdx = active.indexOf(chosen).coerceAtLeast(0)
        return active.drop(startIdx) + active.take(startIdx)
    }

    fun withPlayerCount(count: Int): BoardColorConfig {
        val safeCount = count.coerceIn(2, 6)
        val nextAxes = when (safeCount) {
            2 -> listOf(ColorAxis.forCorner(preferredCorner))
            4 -> {
                val base = selectedAxes.distinct().toMutableList()
                val prefAxis = ColorAxis.forCorner(preferredCorner)
                if (prefAxis !in base) base.add(0, prefAxis)
                for (candidate in ColorAxis.entries) {
                    if (base.size >= 2) break
                    if (candidate !in base) base.add(candidate)
                }
                base.take(2)
            }
            else -> ColorAxis.entries
        }
        val alt3 = if (safeCount == 3) preferredCorner.id % 2 == 1 else useAlternateTriangleFor3
        val draft = copy(
            playerCount = safeCount,
            selectedAxes = nextAxes,
            useAlternateTriangleFor3 = alt3
        )
        return draft.copy(preferredCorner = draft.effectivePreferredCorner())
    }

    fun selectAxis(axis: ColorAxis): BoardColorConfig {
        return when (playerCount.coerceIn(2, 6)) {
            2 -> {
                val nextCorner = if (axis.contains(preferredCorner)) preferredCorner else axis.primaryCorner
                copy(
                    selectedAxes = listOf(axis),
                    preferredCorner = nextCorner
                )
            }
            4 -> {
                val current = effectiveAxes()
                if (axis in current) {
                    // Promote tapped active axis to most-recent so tapping a 3rd axis keeps this one
                    copy(selectedAxes = current.filter { it != axis } + axis)
                } else {
                    // Keep the most recent axis + newly selected axis
                    val nextAxes = listOf(current.last(), axis)
                    val draft = copy(selectedAxes = nextAxes)
                    val nextCorner = if (preferredCorner in draft.activeCornersClockwise()) {
                        preferredCorner
                    } else {
                        axis.primaryCorner
                    }
                    draft.copy(preferredCorner = nextCorner)
                }
            }
            else -> this
        }
    }

    fun selectTriangleFor3(useAlternate: Boolean): BoardColorConfig {
        if (playerCount != 3) return this
        val draft = copy(useAlternateTriangleFor3 = useAlternate)
        return draft.copy(preferredCorner = draft.effectivePreferredCorner())
    }

    /**
     * Picks a specific corner for the local player. If that corner belongs to an inactive line
     * (in 2 or 4 player modes) or the other triangle (in 3 player mode), seamlessly activates it.
     */
    fun selectCorner(corner: StarCorner): BoardColorConfig {
        val active = activeCornersClockwise()
        if (corner in active) {
            return copy(preferredCorner = corner)
        }
        return when (playerCount.coerceIn(2, 6)) {
            2 -> copy(
                selectedAxes = listOf(ColorAxis.forCorner(corner)),
                preferredCorner = corner
            )
            3 -> copy(
                useAlternateTriangleFor3 = corner.id % 2 == 1,
                preferredCorner = corner
            )
            4 -> {
                val targetAxis = ColorAxis.forCorner(corner)
                val current = effectiveAxes()
                val nextAxes = if (targetAxis in current) current else listOf(current.last(), targetAxis)
                copy(
                    selectedAxes = nextAxes,
                    preferredCorner = corner
                )
            }
            else -> copy(preferredCorner = corner)
        }
    }

    companion object {
        fun fromActiveCorners(activeCorners: List<StarCorner>, preferred: StarCorner? = null): BoardColorConfig {
            val unique = activeCorners.distinct().sortedBy { it.id }
            val count = unique.size.coerceIn(2, 6)
            val axes = when (count) {
                2 -> listOf(ColorAxis.forCorner(unique.first()))
                4 -> unique.map { ColorAxis.forCorner(it) }.distinct().take(2)
                else -> ColorAxis.entries
            }
            val alt3 = count == 3 && unique.first().id % 2 == 1
            val chosen = if (preferred != null && preferred in unique) preferred else unique.firstOrNull() ?: StarCorner.BOTTOM
            return BoardColorConfig(
                playerCount = count,
                selectedAxes = axes,
                useAlternateTriangleFor3 = alt3,
                preferredCorner = chosen
            )
        }
    }
}

data class PlayerInfo(
    val slot: Int,
    val name: String,
    val corner: StarCorner,
    val isHost: Boolean = false,
    val isBot: Boolean = false,
    val avatarId: String = "",
    val isOnline: Boolean? = null,
    val isReady: Boolean? = null,
    val isSurrendered: Boolean = false,
    val isTimedOut: Boolean = false
) {
    val isEliminated: Boolean
        get() = isSurrendered || isTimedOut
}

data class GameMove(
    val from: HexCoord,
    val to: HexCoord,
    val path: List<HexCoord>,
    val playerSlot: Int
)

data class GameState(
    val board: Map<HexCoord, StarCorner>,
    val players: List<PlayerInfo>,
    val currentTurnIndex: Int = 0,
    val winner: PlayerInfo? = null,
    val moveCount: Int = 0,
    val lastMove: GameMove? = null,
    val gameMode: GameMode = GameMode.CLASSIC,
    val arcane: ArcaneMatchState? = null,
    val turnTimerSeconds: Int = 0,
    val blitz: BlitzMatchState? = null
) {
    val currentPlayer: PlayerInfo
        get() = players[currentTurnIndex.coerceIn(0, players.lastIndex)]

    val stoneObstacles: Set<HexCoord>
        get() = blitz?.stoneObstacles.orEmpty()
}
