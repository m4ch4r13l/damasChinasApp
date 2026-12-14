package com.example.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.view.Surface
import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private enum class EasterEggPhase {
    MINIGAME,
    DEDICATION
}

private val EggNightTop = Color(0xFF140B1A)
private val EggNightMid = Color(0xFF1C1020)
private val EggNightDeep = Color(0xFF0A060E)
private val EggGold = Color(0xFFE5B869)
private val EggGoldBright = Color(0xFFFFE29A)
private val EggRose = Color(0xFFF69EC2)
private val EggRoseBright = Color(0xFFFFCFE4)
private val EggCardTop = Color(0xFF241628)
private val EggCardBottom = Color(0xFF150D19)
private val EggTextPrimary = Color(0xFFFCF4EA)
private val EggTextSecondary = Color(0xFFD8C4D0)

@Composable
fun EasterEggOverlay(
    onPlayCrystalPop: (Int) -> Unit,
    onPlayCelebration: () -> Unit,
    onDismiss: () -> Unit
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false
        )
    ) {
        BackHandler(onBack = onDismiss)

        var phase by remember { mutableStateOf(EasterEggPhase.MINIGAME) }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(EggNightTop, EggNightMid, EggNightDeep)
                    )
                )
        ) {
            AnimatedContent(
                targetState = phase,
                transitionSpec = {
                    (fadeIn(tween(620)) + scaleIn(initialScale = 0.94f, animationSpec = tween(620)))
                        .togetherWith(fadeOut(tween(420)))
                },
                label = "easter_egg_phase_transition"
            ) { currentPhase ->
                when (currentPhase) {
                    EasterEggPhase.MINIGAME -> {
                        MarbleRainMinigame(
                            onPlayCrystalPop = onPlayCrystalPop,
                            onPlayCelebration = onPlayCelebration,
                            onCompleted = { phase = EasterEggPhase.DEDICATION },
                            onClose = onDismiss
                        )
                    }
                    EasterEggPhase.DEDICATION -> {
                        DedicationFinaleScreen(
                            onReturnToGame = onDismiss
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MarbleRainMinigame(
    onPlayCrystalPop: (Int) -> Unit,
    onPlayCelebration: () -> Unit,
    onCompleted: () -> Unit,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val density = LocalDensity.current.density
    val haptic = LocalHapticFeedback.current

    val engine = remember { EasterEggPhysicsEngine(totalPieces = 28, targetPops = 20) }
    var canvasSize by remember { mutableStateOf(IntSize.Zero) }
    var poppedCount by remember { mutableIntStateOf(0) }
    var isCelebrating by remember { mutableStateOf(false) }
    var frameTick by remember { mutableLongStateOf(0L) }
    var hasAccelerometer by remember { mutableStateOf(false) }

    // Smoothed gravity vector in screen coordinates (fallback: standard downward gravity)
    val gravityRef = remember { floatArrayOf(0f, 9.81f) }

    DisposableEffect(context) {
        val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val accelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        if (sensorManager != null && accelerometer != null) {
            hasAccelerometer = true
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawX = event.values[0]
                    val rawY = event.values[1]
                    val displayRotation = runCatching {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                            context.display?.rotation ?: Surface.ROTATION_0
                        } else {
                            @Suppress("DEPRECATION")
                            val wm = context.getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                            @Suppress("DEPRECATION")
                            wm?.defaultDisplay?.rotation ?: Surface.ROTATION_0
                        }
                    }.getOrDefault(Surface.ROTATION_0)

                    val (targetGx, targetGy) = when (displayRotation) {
                        Surface.ROTATION_90 -> rawY to rawX
                        Surface.ROTATION_180 -> rawX to -rawY
                        Surface.ROTATION_270 -> -rawY to -rawX
                        else -> -rawX to rawY
                    }
                    // Low-pass filter for buttery-smooth rolling physics
                    val alpha = 0.22f
                    gravityRef[0] = gravityRef[0] + (targetGx - gravityRef[0]) * alpha
                    gravityRef[1] = gravityRef[1] + (targetGy - gravityRef[1]) * alpha
                }

                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            sensorManager.registerListener(listener, accelerometer, SensorManager.SENSOR_DELAY_GAME)
            onDispose {
                sensorManager.unregisterListener(listener)
            }
        } else {
            hasAccelerometer = false
            onDispose {}
        }
    }

    LaunchedEffect(canvasSize) {
        if (canvasSize.width > 0 && canvasSize.height > 0 && !engine.isInitialized) {
            engine.initialize(
                width = canvasSize.width.toFloat(),
                height = canvasSize.height.toFloat(),
                density = density
            )
            frameTick++
        }
    }

    // 60fps physics frame loop
    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L && canvasSize.width > 0 && canvasSize.height > 0) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                    val topHudClearance = 108f * density
                    engine.step(
                        dtSec = dt,
                        width = canvasSize.width.toFloat(),
                        height = canvasSize.height.toFloat(),
                        topBound = topHudClearance,
                        density = density,
                        gravityX = gravityRef[0],
                        gravityY = gravityRef[1]
                    )
                    frameTick = now
                }
                lastNanos = now
            }
        }
    }

    // Golden wave transition once goal is reached
    LaunchedEffect(isCelebrating) {
        if (isCelebrating) {
            if (canvasSize.width > 0 && canvasSize.height > 0) {
                engine.triggerGoldenCelebrationWave(
                    width = canvasSize.width.toFloat(),
                    height = canvasSize.height.toFloat(),
                    density = density
                )
            }
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onPlayCelebration()
            delay(760L)
            onCompleted()
        }
    }

    val animatedProgress by animateFloatAsState(
        targetValue = (poppedCount.toFloat() / engine.targetPops.toFloat()).coerceIn(0f, 1f),
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "easter_egg_energy_bar"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { canvasSize = it }
            .pointerInput(isCelebrating, density) {
                if (isCelebrating) return@pointerInput
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val hit = engine.handleTap(down.position.x, down.position.y, density)
                    if (hit) {
                        poppedCount = engine.poppedCount
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPlayCrystalPop(poppedCount - 1)
                        if (engine.isGoalReached() && !isCelebrating) {
                            isCelebrating = true
                        }
                    }
                }
            }
            .testTag("easter_egg_minigame_canvas")
    ) {
        // Ambient glow + Physics Canvas
        Canvas(modifier = Modifier.fillMaxSize()) {
            // Read frameTick so Canvas invalidates every physics frame
            @Suppress("UNUSED_VARIABLE")
            val tick = frameTick

            // Soft golden-rose atmospheric nebula
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EggRose.copy(alpha = 0.14f),
                        EggGold.copy(alpha = 0.08f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.42f),
                    radius = size.maxDimension * 0.72f
                )
            )

            // Draw active physics pieces
            for (i in engine.pieces.indices) {
                val piece = engine.pieces[i]
                if (!piece.popped) {
                    drawEasterEggPiece(piece)
                }
            }

            // Draw expanding pop shockwave rings
            for (i in engine.rings.indices) {
                val ring = engine.rings[i]
                val alpha = (1f - ring.progress).coerceIn(0f, 1f) * 0.72f
                val r = ring.maxRadius * (0.30f + 0.70f * ring.progress)
                drawCircle(
                    color = ring.color.copy(alpha = alpha),
                    radius = r,
                    center = Offset(ring.x, ring.y),
                    style = Stroke(width = (3.2f * (1f - ring.progress) + 0.8f) * density)
                )
            }

            // Draw burst sparkles & petals
            for (i in engine.particles.indices) {
                drawBurstParticle(engine.particles[i])
            }
        }

        // Top HUD bar with energy bar and discrete close button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = EggCardBottom.copy(alpha = 0.82f),
                    border = BorderStroke(1.dp, EggGold.copy(alpha = 0.42f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = EggGoldBright,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Lluvia de Canicas y Gemas",
                                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                    color = EggTextPrimary
                                )
                            }
                            Text(
                                text = "${poppedCount.coerceAtMost(engine.targetPops)}/${engine.targetPops}",
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                color = EggGoldBright
                            )
                        }

                        // Glowing energy bar
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.10f))
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(fraction = animatedProgress)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(
                                        Brush.horizontalGradient(
                                            listOf(EggRose, EggGold, EggGoldBright)
                                        )
                                    )
                            )
                        }

                        Text(
                            text = if (hasAccelerometer) {
                                "Inclina el teléfono y toca las fichas para reventarlas"
                            } else {
                                "Toca las fichas brillantes para reventarlas"
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = EggTextSecondary
                        )
                    }
                }

                Surface(
                    shape = CircleShape,
                    color = EggCardBottom.copy(alpha = 0.84f),
                    border = BorderStroke(1.dp, EggGold.copy(alpha = 0.36f)),
                    modifier = Modifier.size(48.dp)
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("easter_egg_close_button")
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Cerrar minijuego secreto",
                            tint = EggTextPrimary,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DedicationFinaleScreen(
    onReturnToGame: () -> Unit
) {
    val density = LocalDensity.current.density
    val floaters = remember { EasterEggPhysicsEngine.createAmbientFloaters(count = 28) }
    var elapsedSec by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(Unit) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { now ->
                if (lastNanos != 0L) {
                    val dt = ((now - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                    elapsedSec += dt
                    for (f in floaters) {
                        f.yNorm -= f.speed * dt
                        if (f.yNorm < -0.08f) {
                            f.yNorm = 1.08f
                        }
                    }
                }
                lastNanos = now
            }
        }
    }

    val pulse = rememberInfiniteTransition(label = "dedication_heart_pulse")
    val crestScale by pulse.animateFloat(
        initialValue = 0.94f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(1350, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "crest_scale"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding(),
        contentAlignment = Alignment.Center
    ) {
        // Ambient floating hearts and twinkling golden stars
        Canvas(modifier = Modifier.fillMaxSize()) {
            val t = elapsedSec
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(
                        EggRose.copy(alpha = 0.22f),
                        EggGold.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.5f, size.height * 0.48f),
                    radius = size.maxDimension * 0.68f
                )
            )

            for (f in floaters) {
                val swayX = sin(t * 1.35f + f.swayPhase) * f.swayAmpNorm
                val cx = (f.baseXNorm + swayX).coerceIn(0.03f, 0.97f) * size.width
                val cy = f.yNorm * size.height
                val twinkle = 0.55f + 0.45f * sin(t * 2.6f + f.twinklePhase)
                val alpha = (f.baseAlpha * twinkle).coerceIn(0.08f, 0.85f)
                val pxSize = f.sizeDp * density

                if (f.isHeart) {
                    drawHeartShape(
                        center = Offset(cx, cy),
                        radius = pxSize * 0.55f,
                        brush = Brush.radialGradient(
                            colors = listOf(EggRoseBright.copy(alpha = alpha), f.color.copy(alpha = alpha * 0.72f)),
                            center = Offset(cx - pxSize * 0.14f, cy - pxSize * 0.14f),
                            radius = pxSize
                        )
                    )
                } else {
                    drawFourPointStar(
                        center = Offset(cx, cy),
                        outerRadius = pxSize * 0.62f,
                        innerRadius = pxSize * 0.20f,
                        color = f.color.copy(alpha = alpha)
                    )
                }
            }
        }

        // Central Dedication Card
        val cardShape = RoundedCornerShape(30.dp)
        Box(
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(max = 400.dp)
                .clip(cardShape)
                .background(
                    Brush.verticalGradient(
                        listOf(
                            EggCardTop.copy(alpha = 0.94f),
                            EggCardBottom.copy(alpha = 0.96f)
                        )
                    )
                )
                .border(
                    width = 1.6.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            EggGoldBright.copy(alpha = 0.88f),
                            EggRose.copy(alpha = 0.78f),
                            EggGold.copy(alpha = 0.85f)
                        )
                    ),
                    shape = cardShape
                )
                .padding(horizontal = 26.dp, vertical = 28.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Radiant heart crest
                Box(
                    modifier = Modifier
                        .size((74f * crestScale).dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                listOf(
                                    EggRose.copy(alpha = 0.42f),
                                    EggGold.copy(alpha = 0.18f),
                                    Color.Transparent
                                )
                            )
                        )
                        .border(1.5.dp, EggGoldBright.copy(alpha = 0.75f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Favorite,
                        contentDescription = null,
                        tint = EggRoseBright,
                        modifier = Modifier.size(34.dp)
                    )
                }

                // Radiant gold header
                Text(
                    text = "¡Gracias por jugar!",
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.4.sp
                    ),
                    color = EggGoldBright,
                    textAlign = TextAlign.Center
                )

                // Delicate rose-gold divider
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.55f)
                        .height(1.5.dp)
                        .background(
                            Brush.horizontalGradient(
                                listOf(
                                    Color.Transparent,
                                    EggRose.copy(alpha = 0.85f),
                                    EggGoldBright,
                                    EggRose.copy(alpha = 0.85f),
                                    Color.Transparent
                                )
                            )
                        )
                )

                // Highlighted dedication box
                val quoteShape = RoundedCornerShape(20.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(quoteShape)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    EggRose.copy(alpha = 0.12f),
                                    EggGold.copy(alpha = 0.06f)
                                )
                            )
                        )
                        .border(1.dp, EggRose.copy(alpha = 0.34f), quoteShape)
                        .padding(horizontal = 18.dp, vertical = 18.dp)
                ) {
                    val dedicationText = buildAnnotatedString {
                        append("Dedicado especialmente a mi betatester favorita, ")
                        withStyle(
                            SpanStyle(
                                color = EggRoseBright,
                                fontWeight = FontWeight.ExtraBold,
                                fontStyle = FontStyle.Normal
                            )
                        ) {
                            append("Sonrisa 🩷")
                        }
                        append(", por probar cada versión, darme las mejores ideas y ser mi inspiración en cada detalle de este juego.")
                    }
                    Text(
                        text = dedicationText,
                        style = MaterialTheme.typography.bodyLarge.copy(
                            lineHeight = 25.sp,
                            fontStyle = FontStyle.Italic
                        ),
                        color = EggTextPrimary,
                        textAlign = TextAlign.Center
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))

                // Golden Return Button
                Button(
                    onClick = onReturnToGame,
                    shape = RoundedCornerShape(18.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = EggGold,
                        contentColor = Color(0xFF1A1008)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("easter_egg_back_to_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AutoAwesome,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.size(8.dp))
                    Text(
                        text = "Volver al juego",
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawEasterEggPiece(piece: PhysicsPiece) {
    val center = Offset(piece.x, piece.y)
    val r = piece.radius
    val pal = piece.palette

    // Soft outer luminescence halo
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(pal.glow.copy(alpha = 0.32f), Color.Transparent),
            center = center,
            radius = r * 1.48f
        ),
        radius = r * 1.48f,
        center = center
    )

    rotate(degrees = piece.angle, pivot = center) {
        when (piece.kind) {
            EasterEggPieceKind.MARBLE -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(pal.highlight, pal.core, pal.deep),
                        center = Offset(center.x - r * 0.28f, center.y - r * 0.28f),
                        radius = r * 1.30f
                    ),
                    radius = r,
                    center = center
                )
                // Inner cat-eye swirl ribbon
                val swirl = Path().apply {
                    moveTo(center.x - r * 0.56f, center.y + r * 0.14f)
                    cubicTo(
                        center.x - r * 0.15f, center.y - r * 0.45f,
                        center.x + r * 0.18f, center.y + r * 0.42f,
                        center.x + r * 0.56f, center.y - r * 0.16f
                    )
                }
                drawPath(
                    path = swirl,
                    color = pal.highlight.copy(alpha = 0.65f),
                    style = Stroke(width = r * 0.22f, cap = StrokeCap.Round)
                )
                // Glossy specular dot
                drawCircle(
                    color = Color.White.copy(alpha = 0.78f),
                    radius = r * 0.22f,
                    center = Offset(center.x - r * 0.32f, center.y - r * 0.32f)
                )
                drawCircle(
                    color = pal.highlight.copy(alpha = 0.55f),
                    radius = r,
                    center = center,
                    style = Stroke(width = 1.4f)
                )
            }

            EasterEggPieceKind.HEX_GEM -> {
                val outerHex = buildHexPath(center, r)
                val innerHex = buildHexPath(center, r * 0.54f)
                drawPath(
                    path = outerHex,
                    brush = Brush.linearGradient(
                        colors = listOf(pal.highlight, pal.core, pal.deep),
                        start = Offset(center.x - r, center.y - r),
                        end = Offset(center.x + r, center.y + r)
                    )
                )
                drawPath(
                    path = innerHex,
                    color = pal.highlight.copy(alpha = 0.45f)
                )
                for (k in 0 until 6) {
                    val rad = (k * 60.0 - 30.0) * PI / 180.0
                    val ox = center.x + (r * cos(rad)).toFloat()
                    val oy = center.y + (r * sin(rad)).toFloat()
                    val ix = center.x + (r * 0.54f * cos(rad)).toFloat()
                    val iy = center.y + (r * 0.54f * sin(rad)).toFloat()
                    drawLine(
                        color = Color.White.copy(alpha = 0.42f),
                        start = Offset(ix, iy),
                        end = Offset(ox, oy),
                        strokeWidth = 1.3f
                    )
                }
                drawPath(
                    path = outerHex,
                    color = pal.highlight.copy(alpha = 0.80f),
                    style = Stroke(width = 1.6f)
                )
            }

            EasterEggPieceKind.HEART -> {
                drawHeartShape(
                    center = center,
                    radius = r * 0.96f,
                    brush = Brush.radialGradient(
                        colors = listOf(pal.highlight, pal.core, pal.deep),
                        center = Offset(center.x - r * 0.24f, center.y - r * 0.26f),
                        radius = r * 1.35f
                    )
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.72f),
                    radius = r * 0.16f,
                    center = Offset(center.x - r * 0.30f, center.y - r * 0.24f)
                )
            }

            EasterEggPieceKind.FLOWER -> {
                val petalDist = r * 0.44f
                val petalRadius = r * 0.46f
                for (k in 0 until 5) {
                    val theta = (k * 72.0 - 90.0) * PI / 180.0
                    val pc = Offset(
                        center.x + (petalDist * cos(theta)).toFloat(),
                        center.y + (petalDist * sin(theta)).toFloat()
                    )
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(pal.highlight, pal.core, pal.deep.copy(alpha = 0.85f)),
                            center = pc,
                            radius = petalRadius * 1.15f
                        ),
                        radius = petalRadius,
                        center = pc
                    )
                }
                // Warm golden pollen center
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFFFFF6CE), EggGoldBright, EggGold),
                        center = center,
                        radius = r * 0.34f
                    ),
                    radius = r * 0.30f,
                    center = center
                )
            }
        }
    }
}

private fun DrawScope.drawBurstParticle(p: BurstParticle) {
    val progress = (p.life / p.maxLife).coerceIn(0f, 1f)
    val alpha = (1f - progress) * (1f - progress * 0.45f)
    if (alpha <= 0.02f) return

    val center = Offset(p.x, p.y)
    rotate(degrees = p.angle, pivot = center) {
        when (p.kind) {
            BurstParticleKind.SPARKLE -> {
                drawFourPointStar(
                    center = center,
                    outerRadius = p.size * (1f - progress * 0.35f),
                    innerRadius = p.size * 0.28f * (1f - progress * 0.35f),
                    color = p.color.copy(alpha = alpha)
                )
            }
            BurstParticleKind.PETAL -> {
                val w = p.size * 1.45f
                val h = p.size * 0.85f
                drawOval(
                    color = p.color.copy(alpha = alpha * 0.92f),
                    topLeft = Offset(center.x - w * 0.5f, center.y - h * 0.5f),
                    size = Size(w, h)
                )
            }
            BurstParticleKind.GOLD_DUST -> {
                drawCircle(
                    color = p.color.copy(alpha = alpha),
                    radius = p.size * 0.55f,
                    center = center
                )
            }
        }
    }
}

private fun buildHexPath(center: Offset, radius: Float): Path = Path().apply {
    for (k in 0 until 6) {
        val rad = (k * 60.0 - 30.0) * PI / 180.0
        val px = center.x + (radius * cos(rad)).toFloat()
        val py = center.y + (radius * sin(rad)).toFloat()
        if (k == 0) moveTo(px, py) else lineTo(px, py)
    }
    close()
}

private fun DrawScope.drawHeartShape(
    center: Offset,
    radius: Float,
    brush: Brush
) {
    val path = Path().apply {
        val topDip = Offset(center.x, center.y - radius * 0.28f)
        val bottomTip = Offset(center.x, center.y + radius * 0.88f)
        moveTo(bottomTip.x, bottomTip.y)
        cubicTo(
            center.x - radius * 1.15f, center.y + radius * 0.24f,
            center.x - radius * 1.02f, center.y - radius * 0.86f,
            topDip.x, topDip.y
        )
        cubicTo(
            center.x + radius * 1.02f, center.y - radius * 0.86f,
            center.x + radius * 1.15f, center.y + radius * 0.24f,
            bottomTip.x, bottomTip.y
        )
        close()
    }
    drawPath(path = path, brush = brush)
}

private fun DrawScope.drawFourPointStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path().apply {
        for (i in 0 until 8) {
            val r = if (i % 2 == 0) outerRadius else innerRadius
            val rad = (i * 45.0 - 90.0) * PI / 180.0
            val px = center.x + (r * cos(rad)).toFloat()
            val py = center.y + (r * sin(rad)).toFloat()
            if (i == 0) moveTo(px, py) else lineTo(px, py)
        }
        close()
    }
    drawPath(path = path, color = color)
}
