package com.example.ui.components

import androidx.compose.ui.graphics.Color
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.random.Random

enum class EasterEggPieceKind {
    MARBLE,
    HEX_GEM,
    HEART,
    FLOWER
}

data class EasterEggPalette(
    val core: Color,
    val highlight: Color,
    val deep: Color,
    val glow: Color
)

data class PhysicsPiece(
    val id: Int,
    val kind: EasterEggPieceKind,
    val palette: EasterEggPalette,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val radius: Float,
    var angle: Float,
    var angularVelocity: Float,
    var hasEnteredBounds: Boolean = false,
    var popped: Boolean = false
)

enum class BurstParticleKind {
    SPARKLE,
    PETAL,
    GOLD_DUST
}

data class BurstParticle(
    val kind: BurstParticleKind,
    val color: Color,
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    val size: Float,
    var angle: Float,
    val spin: Float,
    var life: Float,
    val maxLife: Float
)

data class BurstRing(
    val x: Float,
    val y: Float,
    val color: Color,
    val maxRadius: Float,
    var progress: Float = 0f
)

data class AmbientFloater(
    val isHeart: Boolean,
    val color: Color,
    val baseXNorm: Float,
    var yNorm: Float,
    val speed: Float,
    val sizeDp: Float,
    val swayAmpNorm: Float,
    val swayPhase: Float,
    val twinklePhase: Float,
    val baseAlpha: Float
)

object EasterEggPalettes {
    val RoseBlush = EasterEggPalette(
        core = Color(0xFFF492BA),
        highlight = Color(0xFFFFE5F1),
        deep = Color(0xFFAA3C6B),
        glow = Color(0xFFFFB2D4)
    )
    val ImperialGold = EasterEggPalette(
        core = Color(0xFFF2C864),
        highlight = Color(0xFFFFF5CE),
        deep = Color(0xFFA2721E),
        glow = Color(0xFFFFE08A)
    )
    val LavenderPrism = EasterEggPalette(
        core = Color(0xFFC39AF8),
        highlight = Color(0xFFF0E4FF),
        deep = Color(0xFF6B42B0),
        glow = Color(0xFFD9BEFF)
    )
    val LuminousCyan = EasterEggPalette(
        core = Color(0xFF7BE4F5),
        highlight = Color(0xFFE5FBFF),
        deep = Color(0xFF21839E),
        glow = Color(0xFFA9F2FF)
    )
    val RoseGold = EasterEggPalette(
        core = Color(0xFFF5B29A),
        highlight = Color(0xFFFFEDE6),
        deep = Color(0xFFB55F48),
        glow = Color(0xFFFFCBB8)
    )
    val SoftMint = EasterEggPalette(
        core = Color(0xFF8BE8C6),
        highlight = Color(0xFFE4FFF4),
        deep = Color(0xFF2D8F6E),
        glow = Color(0xFFB3F5DC)
    )

    val All: List<EasterEggPalette> = listOf(
        RoseBlush,
        ImperialGold,
        LavenderPrism,
        LuminousCyan,
        RoseGold,
        SoftMint
    )
}

/**
 * Lightweight 2D rigid-body physics simulation for the secret "Lluvia de Canicas y Gemas"
 * minigame with gravity/accelerometer vector, wall bounces, elastic piece-to-piece collisions,
 * and sparkle/petal burst particles.
 */
class EasterEggPhysicsEngine(
    val totalPieces: Int = 28,
    val targetPops: Int = 20,
    private val random: Random = Random.Default
) {
    val pieces: MutableList<PhysicsPiece> = mutableListOf()
    val particles: MutableList<BurstParticle> = mutableListOf()
    val rings: MutableList<BurstRing> = mutableListOf()

    var poppedCount: Int = 0
        private set

    var isInitialized: Boolean = false
        private set

    fun initialize(width: Float, height: Float, density: Float) {
        if (width <= 0f || height <= 0f) return
        pieces.clear()
        particles.clear()
        rings.clear()
        poppedCount = 0

        val kinds = EasterEggPieceKind.entries
        val palettes = EasterEggPalettes.All
        val minRadius = 22f * density
        val maxRadius = 31f * density
        val horizontalMargin = maxRadius + 8f * density
        val usableWidth = (width - horizontalMargin * 2f).coerceAtLeast(40f)

        for (i in 0 until totalPieces) {
            val radius = minRadius + random.nextFloat() * (maxRadius - minRadius)
            val kind = kinds[i % kinds.size]
            val palette = palettes[(i + random.nextInt(palettes.size)) % palettes.size]
            val colSlot = (i % 5) / 4f
            val jitter = (random.nextFloat() - 0.5f) * (usableWidth * 0.22f)
            val startX = (horizontalMargin + colSlot * usableWidth + jitter)
                .coerceIn(horizontalMargin, width - horizontalMargin)
            val rowBand = i / 5
            val startY = -(radius * 1.4f) - rowBand * (maxRadius * 2.5f) - random.nextFloat() * (maxRadius * 1.4f)

            pieces.add(
                PhysicsPiece(
                    id = i,
                    kind = kind,
                    palette = palette,
                    x = startX,
                    y = startY,
                    vx = (random.nextFloat() - 0.5f) * 90f * density,
                    vy = (40f + random.nextFloat() * 80f) * density,
                    radius = radius,
                    angle = random.nextFloat() * 360f,
                    angularVelocity = (random.nextFloat() - 0.5f) * 140f,
                    hasEnteredBounds = false,
                    popped = false
                )
            )
        }
        isInitialized = true
    }

    fun step(
        dtSec: Float,
        width: Float,
        height: Float,
        topBound: Float,
        density: Float,
        gravityX: Float,
        gravityY: Float
    ) {
        if (width <= 0f || height <= 0f) return
        val dt = dtSec.coerceIn(0.001f, 0.032f)
        val accelScale = 92f * density
        val ax = gravityX.coerceIn(-16f, 16f) * accelScale
        val ay = gravityY.coerceIn(-16f, 16f) * accelScale
        val maxSpeed = 980f * density
        val wallRestitution = 0.72f
        val damping = 0.996f

        // 1. Integrate active pieces and resolve wall bounces
        for (i in pieces.indices) {
            val p = pieces[i]
            if (p.popped) continue

            p.vx = (p.vx + ax * dt) * damping
            p.vy = (p.vy + ay * dt) * damping

            val speed = hypot(p.vx, p.vy)
            if (speed > maxSpeed) {
                val scale = maxSpeed / speed
                p.vx *= scale
                p.vy *= scale
            }

            p.x += p.vx * dt
            p.y += p.vy * dt
            p.angle = (p.angle + p.angularVelocity * dt) % 360f
            p.angularVelocity *= 0.992f

            if (!p.hasEnteredBounds && p.y >= topBound + p.radius) {
                p.hasEnteredBounds = true
            }

            // Left / Right bounds
            if (p.x - p.radius < 0f) {
                p.x = p.radius
                if (p.vx < 0f) {
                    p.vx = -p.vx * wallRestitution
                    p.angularVelocity = (p.vy / p.radius) * 18f
                }
            } else if (p.x + p.radius > width) {
                p.x = width - p.radius
                if (p.vx > 0f) {
                    p.vx = -p.vx * wallRestitution
                    p.angularVelocity = -(p.vy / p.radius) * 18f
                }
            }

            // Bottom bound
            if (p.y + p.radius > height) {
                p.y = height - p.radius
                if (p.vy > 0f) {
                    p.vy = -p.vy * wallRestitution
                    p.vx *= 0.97f
                    p.angularVelocity = (p.vx / p.radius) * 28f
                }
            }

            // Top bound (once inside the playable area)
            if (p.hasEnteredBounds && p.y - p.radius < topBound) {
                p.y = topBound + p.radius
                if (p.vy < 0f) {
                    p.vy = -p.vy * wallRestitution
                    p.angularVelocity = -(p.vx / p.radius) * 22f
                }
            }
        }

        // 2. Elastic circle-circle collisions
        val pieceRestitution = 0.78f
        val count = pieces.size
        for (i in 0 until count) {
            val a = pieces[i]
            if (a.popped) continue
            for (j in i + 1 until count) {
                val b = pieces[j]
                if (b.popped) continue

                val dx = b.x - a.x
                val dy = b.y - a.y
                val minDist = a.radius + b.radius
                val distSq = dx * dx + dy * dy
                if (distSq >= minDist * minDist) continue

                val dist = if (distSq > 0.0001f) kotlin.math.sqrt(distSq) else 0.01f
                val nx = if (distSq > 0.0001f) dx / dist else 1f
                val ny = if (distSq > 0.0001f) dy / dist else 0f

                val massA = a.radius * a.radius
                val massB = b.radius * b.radius
                val invMassA = 1f / massA
                val invMassB = 1f / massB
                val invMassSum = invMassA + invMassB

                // Separate overlapping pieces
                val overlap = (minDist - dist)
                val correction = overlap / invMassSum
                a.x -= nx * correction * invMassA
                a.y -= ny * correction * invMassA
                b.x += nx * correction * invMassB
                b.y += ny * correction * invMassB

                // Resolve relative velocity along collision normal
                val rvx = b.vx - a.vx
                val rvy = b.vy - a.vy
                val velAlongNormal = rvx * nx + rvy * ny
                if (velAlongNormal < 0f) {
                    val impulse = -(1f + pieceRestitution) * velAlongNormal / invMassSum
                    val ix = impulse * nx
                    val iy = impulse * ny
                    a.vx -= ix * invMassA
                    a.vy -= iy * invMassA
                    b.vx += ix * invMassB
                    b.vy += iy * invMassB

                    val tangentSpin = (rvx * -ny + rvy * nx) * 0.14f
                    a.angularVelocity += tangentSpin
                    b.angularVelocity -= tangentSpin
                }
            }
        }

        // Re-clamp against screen walls so stacked collisions never push pieces outside bounds
        for (i in pieces.indices) {
            val p = pieces[i]
            if (p.popped) continue
            if (p.x - p.radius < 0f) p.x = p.radius
            else if (p.x + p.radius > width) p.x = width - p.radius
            if (p.y + p.radius > height) p.y = height - p.radius
            if (p.hasEnteredBounds && p.y - p.radius < topBound) p.y = topBound + p.radius
        }

        // 3. Update burst particles
        val particleGravity = 220f * density
        val pIter = particles.iterator()
        while (pIter.hasNext()) {
            val pt = pIter.next()
            pt.life += dt
            if (pt.life >= pt.maxLife) {
                pIter.remove()
                continue
            }
            val drag = if (pt.kind == BurstParticleKind.PETAL) 0.965f else 0.978f
            pt.vx *= drag
            pt.vy = pt.vy * drag + particleGravity * dt * (if (pt.kind == BurstParticleKind.GOLD_DUST) 0.25f else 0.75f)
            pt.x += pt.vx * dt
            pt.y += pt.vy * dt
            pt.angle = (pt.angle + pt.spin * dt) % 360f
        }

        // 4. Update shockwave rings
        val rIter = rings.iterator()
        while (rIter.hasNext()) {
            val ring = rIter.next()
            ring.progress += dt * 2.85f
            if (ring.progress >= 1f) {
                rIter.remove()
            }
        }
    }

    fun handleTap(tapX: Float, tapY: Float, density: Float): Boolean {
        var bestIndex = -1
        var bestDist = Float.MAX_VALUE
        for (i in pieces.indices) {
            val p = pieces[i]
            if (p.popped) continue
            val dist = hypot(tapX - p.x, tapY - p.y)
            val hitRadius = p.radius * 1.48f
            if (dist <= hitRadius && dist < bestDist) {
                bestDist = dist
                bestIndex = i
            }
        }
        if (bestIndex < 0) return false

        val target = pieces[bestIndex]
        target.popped = true
        poppedCount++
        spawnBurst(
            x = target.x,
            y = target.y,
            palette = target.palette,
            baseRadius = target.radius,
            density = density,
            sparkleCount = 12,
            petalCount = 8
        )
        return true
    }

    fun isGoalReached(): Boolean {
        val remaining = pieces.count { !it.popped }
        return poppedCount >= targetPops || (isInitialized && remaining == 0)
    }

    fun triggerGoldenCelebrationWave(width: Float, height: Float, density: Float) {
        // Pop remaining marbles into golden shimmer
        for (p in pieces) {
            if (!p.popped) {
                p.popped = true
                spawnBurst(
                    x = p.x,
                    y = p.y,
                    palette = EasterEggPalettes.ImperialGold,
                    baseRadius = p.radius,
                    density = density,
                    sparkleCount = 7,
                    petalCount = 4
                )
            }
        }
        // Extra golden-rose shimmer sweep across the center
        val cx = width * 0.5f
        val cy = height * 0.45f
        val goldColors = listOf(
            Color(0xFFF5D287),
            Color(0xFFFFEAB0),
            Color(0xFFF7A8C4),
            Color(0xFFFFFFFF)
        )
        repeat(42) {
            val angleRad = random.nextDouble() * 2.0 * PI
            val speed = (80f + random.nextFloat() * 340f) * density
            val kind = if (random.nextFloat() < 0.35f) BurstParticleKind.PETAL else BurstParticleKind.GOLD_DUST
            particles.add(
                BurstParticle(
                    kind = kind,
                    color = goldColors[random.nextInt(goldColors.size)],
                    x = cx + (random.nextFloat() - 0.5f) * width * 0.45f,
                    y = cy + (random.nextFloat() - 0.5f) * height * 0.30f,
                    vx = (cos(angleRad) * speed).toFloat(),
                    vy = (sin(angleRad) * speed - 60f * density).toFloat(),
                    size = (3.5f + random.nextFloat() * 6.5f) * density,
                    angle = random.nextFloat() * 360f,
                    spin = (random.nextFloat() - 0.5f) * 320f,
                    life = 0f,
                    maxLife = 0.65f + random.nextFloat() * 0.55f
                )
            )
        }
    }

    private fun spawnBurst(
        x: Float,
        y: Float,
        palette: EasterEggPalette,
        baseRadius: Float,
        density: Float,
        sparkleCount: Int,
        petalCount: Int
    ) {
        rings.add(
            BurstRing(
                x = x,
                y = y,
                color = palette.glow,
                maxRadius = baseRadius * 2.35f
            )
        )
        val sparkleColors = listOf(palette.highlight, palette.glow, Color(0xFFFFE59D), Color.White)
        repeat(sparkleCount) {
            val theta = random.nextDouble() * 2.0 * PI
            val speed = (110f + random.nextFloat() * 290f) * density
            particles.add(
                BurstParticle(
                    kind = BurstParticleKind.SPARKLE,
                    color = sparkleColors[random.nextInt(sparkleColors.size)],
                    x = x,
                    y = y,
                    vx = (cos(theta) * speed).toFloat(),
                    vy = (sin(theta) * speed - 55f * density).toFloat(),
                    size = (3.2f + random.nextFloat() * 5.2f) * density,
                    angle = random.nextFloat() * 360f,
                    spin = (random.nextFloat() - 0.5f) * 420f,
                    life = 0f,
                    maxLife = 0.42f + random.nextFloat() * 0.36f
                )
            )
        }

        val petalColors = listOf(palette.core, palette.glow, Color(0xFFF7A8C4), Color(0xFFF5D287))
        repeat(petalCount) {
            val theta = random.nextDouble() * 2.0 * PI
            val speed = (70f + random.nextFloat() * 210f) * density
            particles.add(
                BurstParticle(
                    kind = BurstParticleKind.PETAL,
                    color = petalColors[random.nextInt(petalColors.size)],
                    x = x,
                    y = y,
                    vx = (cos(theta) * speed).toFloat(),
                    vy = (sin(theta) * speed - 90f * density).toFloat(),
                    size = (5.0f + random.nextFloat() * 5.5f) * density,
                    angle = random.nextFloat() * 360f,
                    spin = (random.nextFloat() - 0.5f) * 280f,
                    life = 0f,
                    maxLife = 0.58f + random.nextFloat() * 0.48f
                )
            )
        }
    }

    companion object {
        fun createAmbientFloaters(count: Int = 26, random: Random = Random.Default): List<AmbientFloater> {
            val heartColors = listOf(
                Color(0xFFF7A8C4),
                Color(0xFFFFBED8),
                Color(0xFFE97EA8),
                Color(0xFFF5B29A)
            )
            val starColors = listOf(
                Color(0xFFF5D287),
                Color(0xFFFFEAA7),
                Color(0xFFD6A85C),
                Color(0xFFFFFFFF)
            )
            return List(count) { idx ->
                val isHeart = idx % 2 == 0
                AmbientFloater(
                    isHeart = isHeart,
                    color = if (isHeart) heartColors[idx % heartColors.size] else starColors[idx % starColors.size],
                    baseXNorm = (0.06f + random.nextFloat() * 0.88f),
                    yNorm = random.nextFloat(),
                    speed = 0.045f + random.nextFloat() * 0.055f,
                    sizeDp = if (isHeart) (10f + random.nextFloat() * 12f) else (7f + random.nextFloat() * 10f),
                    swayAmpNorm = 0.015f + random.nextFloat() * 0.030f,
                    swayPhase = random.nextFloat() * (2f * PI.toFloat()),
                    twinklePhase = random.nextFloat() * (2f * PI.toFloat()),
                    baseAlpha = 0.28f + random.nextFloat() * 0.42f
                )
            }
        }
    }
}
