package com.louzada.lingobot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

enum class RobotAction {
    PATROL,
    SPEAKING,
    PEEKING,
    LISTENING,
    THINKING,
    CELEBRATE,
    OOPS
}

@Composable
fun FuturisticWorldBackground(
    theme: StageTheme,
    modifier: Modifier = Modifier
) {
    val infinite = rememberInfiniteTransition(label = "bg_world")
    val worldCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(16000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "bg_cycle"
    )
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bg_sway"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        drawFuturisticWorld(
            theme = theme,
            worldCycle = worldCycle,
            sway = sway,
            isFullScreen = true
        )
    }
}

@Composable
fun InteractiveRobotStage(
    action: RobotAction,
    isSpeaking: Boolean,
    theme: StageTheme = StageTheme.CYBER_NEXUS,
    stageHeight: Dp = 180.dp,
    onRobotTapped: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()

    val posX = remember { Animatable(0f) }
    val posY = remember { Animatable(0f) }
    val robotScale = remember { Animatable(1f) }
    val spinAngle = remember { Animatable(0f) }
    val bodyLean = remember { Animatable(0f) }
    val confettiProgress = remember { Animatable(0f) }

    var tapSpot by remember { mutableStateOf<Offset?>(null) }
    val tapRipple = remember { Animatable(0f) }

    var lookX by remember { mutableFloatStateOf(0f) }
    var lookY by remember { mutableFloatStateOf(0f) }
    var userTapOverride by remember { mutableIntStateOf(0) }
    var isBlinking by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            delay((2200L..4400L).random())
            isBlinking = true
            delay(115L)
            isBlinking = false
        }
    }

    val eyeOpenScale by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1f,
        animationSpec = tween(durationMillis = 65),
        label = "stage_blink"
    )

    val effectiveAction = when {
        action == RobotAction.CELEBRATE -> RobotAction.CELEBRATE
        action == RobotAction.OOPS -> RobotAction.OOPS
        action == RobotAction.LISTENING -> RobotAction.LISTENING
        action == RobotAction.THINKING -> RobotAction.THINKING
        isSpeaking -> RobotAction.SPEAKING
        else -> action
    }

    LaunchedEffect(effectiveAction, userTapOverride) {
        when (effectiveAction) {
            RobotAction.CELEBRATE -> {
                lookX = 0f
                lookY = -0.2f
                launch { posX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                launch { robotScale.animateTo(1.16f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                launch { bodyLean.animateTo(0f, tween(150)) }
                launch {
                    confettiProgress.snapTo(0.01f)
                    confettiProgress.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
                    confettiProgress.snapTo(0f)
                }
                launch {
                    posY.animateTo(-32f, spring(stiffness = Spring.StiffnessMedium))
                    posY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow))
                }
                spinAngle.snapTo(0f)
                spinAngle.animateTo(360f, tween(680, easing = FastOutSlowInEasing))
                spinAngle.snapTo(0f)
            }

            RobotAction.OOPS -> {
                lookX = 0f
                lookY = 0.25f
                launch { posX.animateTo(0f, tween(250)) }
                launch { robotScale.animateTo(0.96f, tween(250)) }
                launch { posY.animateTo(10f, tween(200)) }
                bodyLean.animateTo(-14f, tween(110))
                bodyLean.animateTo(14f, tween(110))
                bodyLean.animateTo(-9f, tween(110))
                bodyLean.animateTo(6f, tween(110))
                bodyLean.animateTo(0f, tween(180))
                posY.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }

            RobotAction.LISTENING -> {
                lookX = 0f
                lookY = 0f
                launch { posX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                launch { posY.animateTo(-6f, spring(stiffness = Spring.StiffnessLow)) }
                launch { robotScale.animateTo(1.16f, spring(dampingRatio = Spring.DampingRatioMediumBouncy)) }
                launch { bodyLean.animateTo(4f, tween(250)) }
            }

            RobotAction.SPEAKING -> {
                lookX = 0f
                lookY = 0f
                launch { posX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                launch { posY.animateTo(-4f, spring(stiffness = Spring.StiffnessLow)) }
                launch { robotScale.animateTo(1.12f, spring(stiffness = Spring.StiffnessLow)) }
                launch { bodyLean.animateTo(0f, tween(250)) }
            }

            RobotAction.PEEKING -> {
                lookX = 0f
                lookY = 1f
                launch { posX.animateTo(0f, spring(stiffness = Spring.StiffnessLow)) }
                launch { posY.animateTo(16f, spring(stiffness = Spring.StiffnessLow)) }
                launch { robotScale.animateTo(1.06f, tween(300)) }
                launch { bodyLean.animateTo(3f, tween(300)) }
            }

            RobotAction.THINKING -> {
                lookY = -0.35f
                launch { robotScale.animateTo(0.98f, tween(250)) }
                while (true) {
                    lookX = 0.6f
                    launch { bodyLean.animateTo(9f, tween(450)) }
                    launch { posY.animateTo(-10f, tween(700)) }
                    posX.animateTo(0.45f, tween(900, easing = FastOutSlowInEasing))
                    delay(450L)

                    lookX = -0.6f
                    launch { bodyLean.animateTo(-9f, tween(450)) }
                    launch { posY.animateTo(4f, tween(700)) }
                    posX.animateTo(-0.35f, tween(950, easing = FastOutSlowInEasing))
                    delay(450L)
                }
            }

            RobotAction.PATROL -> {
                val spots = listOf(-0.52f, 0.08f, 0.52f, -0.18f)
                var idx = 0
                launch { robotScale.animateTo(1.0f, tween(350)) }
                delay(650L)
                while (true) {
                    val targetX = spots[idx % spots.size]
                    val targetY = if (idx % 2 == 0) -10f else 6f
                    val goingRight = targetX > posX.value

                    lookX = if (goingRight) 0.7f else -0.7f
                    lookY = 0f
                    launch { bodyLean.animateTo(if (goingRight) 12f else -12f, tween(320)) }
                    launch { posY.animateTo(targetY, tween(1100, easing = FastOutSlowInEasing)) }
                    posX.animateTo(targetX, tween(1300, easing = FastOutSlowInEasing))

                    lookX = 0f
                    bodyLean.animateTo(0f, tween(280))
                    delay(1600L)
                    idx++
                }
            }
        }
    }

    val infinite = rememberInfiniteTransition(label = "stage_life")
    val floatWave by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "float_wave"
    )
    val talkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(460, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "stage_talk"
    )
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "stage_sway"
    )
    val thrusterPulse by infinite.animateFloat(
        initialValue = 0.75f,
        targetValue = 1.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(190, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "thruster"
    )
    val worldCycle by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(12000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "world_cycle"
    )

    val moodForFace = when (effectiveAction) {
        RobotAction.CELEBRATE -> RobotMood.HAPPY
        RobotAction.OOPS -> RobotMood.CURIOUS
        RobotAction.LISTENING -> RobotMood.LISTENING
        RobotAction.THINKING -> RobotMood.THINKING
        RobotAction.SPEAKING -> RobotMood.ENCOURAGING
        else -> RobotMood.IDLE
    }

    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .height(stageHeight)
            .clip(RoundedCornerShape(24.dp))
            .border(1.5.dp, theme.accentColor.copy(alpha = 0.55f), RoundedCornerShape(24.dp))
            .pointerInput(Unit) {
                detectTapGestures { tapOffset ->
                    val targetNormX = (((tapOffset.x / size.width) - 0.5f) * 2f).coerceIn(-0.68f, 0.68f)
                    val targetOffsetY = ((tapOffset.y - size.height * 0.52f) * 0.35f).coerceIn(-24f, 18f)

                    tapSpot = tapOffset
                    onRobotTapped()
                    userTapOverride++
                    scope.launch {
                        launch {
                            tapRipple.snapTo(0.01f)
                            tapRipple.animateTo(1f, tween(650, easing = FastOutSlowInEasing))
                            tapRipple.snapTo(0f)
                        }
                        val goingRight = targetNormX > posX.value
                        lookX = if (goingRight) 0.8f else -0.8f
                        launch { bodyLean.animateTo(if (goingRight) 15f else -15f, tween(180)) }
                        launch { posY.animateTo(targetOffsetY - 14f, spring(stiffness = Spring.StiffnessMedium)) }
                        launch { posX.animateTo(targetNormX, spring(dampingRatio = Spring.DampingRatioLowBouncy, stiffness = Spring.StiffnessLow)) }
                        delay(260L)
                        lookX = 0f
                        launch { bodyLean.animateTo(0f, tween(220)) }
                        posY.animateTo(targetOffsetY, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                }
            }
    ) {
        val w = size.width
        val h = size.height

        drawFuturisticWorld(
            theme = theme,
            worldCycle = worldCycle,
            sway = sway,
            isFullScreen = false
        )

        val spot = tapSpot
        val rp = tapRipple.value
        if (spot != null && rp > 0.01f && rp < 0.99f) {
            val alpha = (1f - rp).coerceIn(0f, 1f)
            drawCircle(
                color = theme.accentColor.copy(alpha = alpha * 0.9f),
                radius = 12f + rp * 54f,
                center = spot,
                style = Stroke(width = 3.5f)
            )
            for (i in 0 until 6) {
                val ang = (2.0 * PI * i) / 6.0 + rp
                val dist = 10f + rp * 44f
                drawCircle(
                    color = Color.White.copy(alpha = alpha),
                    radius = 4f * alpha,
                    center = Offset(
                        spot.x + (cos(ang) * dist).toFloat(),
                        spot.y + (sin(ang) * dist).toFloat()
                    )
                )
            }
        }

        val robotCenterX = w * 0.5f + posX.value * (w * 0.34f)
        val robotCenterY = h * 0.50f + posY.value + floatWave
        val robotDrawSize = minOf(h * 0.78f, 148.dp.toPx())

        val shadowScale = (1f - (posY.value / -70f)).coerceIn(0.45f, 1.15f) * robotScale.value
        drawOval(
            color = theme.accentColor.copy(alpha = 0.25f),
            topLeft = Offset(robotCenterX - (robotDrawSize * 0.28f * shadowScale), h * 0.84f),
            size = Size(robotDrawSize * 0.56f * shadowScale, h * 0.08f)
        )
        drawOval(
            color = theme.accentColor.copy(alpha = 0.55f),
            topLeft = Offset(robotCenterX - (robotDrawSize * 0.20f * shadowScale), h * 0.86f),
            size = Size(robotDrawSize * 0.40f * shadowScale, h * 0.045f),
            style = Stroke(width = 2f)
        )

        val cp = confettiProgress.value
        if (cp > 0.01f && cp < 0.99f) {
            val confettiColors = listOf(
                Color(0xFF4ADE80),
                Color(0xFFFACC15),
                Color(0xFF38BDF8),
                Color(0xFFF472B6),
                Color(0xFFC084FC)
            )
            val count = 18
            for (i in 0 until count) {
                val angle = (2.0 * PI * i) / count
                val dist = cp * (robotDrawSize * 1.05f)
                val cx = robotCenterX + (cos(angle) * dist).toFloat()
                val cy = robotCenterY + (sin(angle) * dist).toFloat() + (cp * cp * 36f)
                val alpha = (1f - cp).coerceIn(0f, 1f)
                drawCircle(
                    color = confettiColors[i % confettiColors.size].copy(alpha = alpha),
                    radius = if (i % 2 == 0) 7f else 5f,
                    center = Offset(cx, cy)
                )
            }
        }

        withTransform({
            translate(
                left = robotCenterX - robotDrawSize / 2f,
                top = robotCenterY - robotDrawSize / 2f
            )
            scale(
                scaleX = robotScale.value,
                scaleY = robotScale.value,
                pivot = Offset(robotDrawSize / 2f, robotDrawSize / 2f)
            )
            rotate(
                degrees = bodyLean.value + spinAngle.value,
                pivot = Offset(robotDrawSize / 2f, robotDrawSize / 2f)
            )
        }) {
            drawBuddyRobot(
                boxSize = robotDrawSize,
                mood = moodForFace,
                action = effectiveAction,
                isSpeaking = isSpeaking,
                talkPhase = talkPhase,
                sway = sway,
                thrusterPulse = thrusterPulse,
                eyeOpenScale = eyeOpenScale,
                lookX = lookX,
                lookY = lookY,
                themeAccent = theme.accentColor
            )
        }
    }
}

private fun DrawScope.drawFuturisticWorld(
    theme: StageTheme,
    worldCycle: Float,
    sway: Float,
    isFullScreen: Boolean
) {
    val w = size.width
    val h = size.height

    drawRect(
        brush = Brush.verticalGradient(
            colors = listOf(theme.bgTop, theme.bgMid, theme.bgBottom)
        )
    )

    val glowAlpha = if (isFullScreen) 0.14f else 0.24f
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.accentColor.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(w * 0.20f, h * 0.22f),
            radius = minOf(w, h) * 0.65f
        ),
        radius = minOf(w, h) * 0.65f,
        center = Offset(w * 0.20f, h * 0.22f)
    )
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(theme.secondaryColor.copy(alpha = glowAlpha), Color.Transparent),
            center = Offset(w * 0.85f, h * 0.72f),
            radius = minOf(w, h) * 0.60f
        ),
        radius = minOf(w, h) * 0.60f,
        center = Offset(w * 0.85f, h * 0.72f)
    )

    when (theme) {
        StageTheme.CYBER_NEXUS -> {
            val hub = Offset(w * 0.80f, h * 0.24f)
            drawCircle(theme.accentColor.copy(alpha = 0.22f), radius = minOf(w, h) * 0.24f, center = hub, style = Stroke(width = 2.5f))
            drawCircle(theme.secondaryColor.copy(alpha = 0.25f), radius = minOf(w, h) * 0.16f, center = hub, style = Stroke(width = 2f))
            val orbAng = worldCycle * 2.0 * PI
            drawCircle(
                color = theme.accentColor,
                radius = 5f,
                center = Offset(hub.x + (cos(orbAng) * minOf(w, h) * 0.24f).toFloat(), hub.y + (sin(orbAng) * minOf(w, h) * 0.24f).toFloat())
            )
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = if (isFullScreen) 0.74f else 0.70f)
        }

        StageTheme.SOLAR_DOME -> {
            val sunCenter = Offset(w * 0.50f, if (isFullScreen) h * 0.30f else h * 0.45f)
            val sunR = minOf(w, h) * (if (isFullScreen) 0.22f else 0.26f)
            drawCircle(
                brush = Brush.verticalGradient(listOf(Color(0xFFFDE047), Color(0xFFFB923C), Color(0xFFF43F5E))),
                radius = sunR,
                center = sunCenter,
                alpha = if (isFullScreen) 0.35f else 0.75f
            )
            drawOval(
                color = Color(0x33FB923C),
                topLeft = Offset(w * 0.06f, h * 0.64f),
                size = Size(w * 0.32f, h * 0.24f),
                style = Stroke(width = 2.5f)
            )
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = if (isFullScreen) 0.76f else 0.72f)
        }

        StageTheme.EMERALD_LAB -> {
            val spores = listOf(
                0.12f to 0.22f, 0.28f to 0.48f, 0.45f to 0.18f, 0.66f to 0.34f,
                0.84f to 0.26f, 0.76f to 0.62f, 0.20f to 0.72f, 0.54f to 0.58f
            )
            spores.forEachIndexed { idx, (fx, fy) ->
                val dx = sin(worldCycle * 2.0 * PI * 2.0 + idx).toFloat() * 18f
                val dy = cos(worldCycle * 2.0 * PI * 2.0 + idx).toFloat() * 12f
                val glow = 0.40f + 0.60f * abs(sin(worldCycle * 2.0 * PI * 3.0 + idx).toFloat())
                val pos = Offset(w * fx + dx, h * fy + dy)
                drawCircle(theme.accentColor.copy(alpha = glow * 0.25f), radius = 14f, center = pos)
                drawCircle(Color(0xFFFEF08A).copy(alpha = glow * 0.9f), radius = 3.8f, center = pos)
            }
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = if (isFullScreen) 0.78f else 0.74f)
        }

        StageTheme.NEON_METROPOLIS -> {
            val baseY = h * 0.82f
            val towers = listOf(
                Triple(0.02f, 0.12f, 0.38f),
                Triple(0.16f, 0.13f, 0.28f),
                Triple(0.31f, 0.10f, 0.44f),
                Triple(0.66f, 0.12f, 0.34f),
                Triple(0.81f, 0.15f, 0.26f)
            )
            towers.forEachIndexed { idx, (bx, bw, topRatio) ->
                val left = w * bx
                val top = h * (if (isFullScreen) topRatio + 0.22f else topRatio)
                val tw = w * bw
                val th = (baseY - top).coerceAtLeast(24f)
                drawRoundRect(
                    color = Color(0xFF130B2E).copy(alpha = if (isFullScreen) 0.7f else 0.9f),
                    topLeft = Offset(left, top),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(6f, 6f)
                )
                drawRoundRect(
                    color = (if (idx % 2 == 0) theme.accentColor else theme.secondaryColor).copy(alpha = 0.45f),
                    topLeft = Offset(left, top),
                    size = Size(tw, th),
                    cornerRadius = CornerRadius(6f, 6f),
                    style = Stroke(width = 1.5f)
                )
                val winColor = if (idx % 2 == 0) theme.secondaryColor else theme.accentColor
                for (r in 0..3) {
                    val pulse = 0.45f + 0.55f * abs(sin(worldCycle * 2.0 * PI * 2.0 + r + idx).toFloat())
                    drawRect(
                        color = winColor.copy(alpha = pulse * 0.75f),
                        topLeft = Offset(left + tw * 0.22f, top + 12f + r * 16f),
                        size = Size(tw * 0.56f, 5f)
                    )
                }
            }
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = 0.80f)
        }

        StageTheme.QUANTUM_GALAXY -> {
            val stars = listOf(
                0.08f to 0.14f, 0.19f to 0.28f, 0.34f to 0.12f, 0.52f to 0.20f,
                0.68f to 0.16f, 0.86f to 0.24f, 0.92f to 0.48f, 0.14f to 0.62f,
                0.74f to 0.66f, 0.40f to 0.74f
            )
            stars.forEachIndexed { idx, (sx, sy) ->
                val tw = 0.35f + 0.65f * abs(sin(worldCycle * 2.0 * PI * 3.0 + idx).toFloat())
                drawCircle(Color.White.copy(alpha = tw), radius = if (idx % 3 == 0) 3.8f else 2.4f, center = Offset(w * sx, h * sy))
            }
            val planet = Offset(w * 0.82f, h * (if (isFullScreen) 0.24f else 0.30f) + sway * 5f)
            drawOval(
                color = theme.secondaryColor.copy(alpha = 0.65f),
                topLeft = Offset(planet.x - 42f, planet.y - 10f),
                size = Size(84f, 20f),
                style = Stroke(width = 3.5f)
            )
            drawCircle(theme.accentColor.copy(alpha = 0.85f), radius = 22f, center = planet)

            val shootP = (worldCycle * 2.5f) % 1f
            if (shootP < 0.35f) {
                val p = shootP / 0.35f
                val sx = w * (0.12f + p * 0.68f)
                val sy = h * (0.08f + p * 0.26f)
                drawLine(Color.White.copy(alpha = 0.8f), Offset(sx, sy), Offset(sx - 38f, sy - 14f), strokeWidth = 2.5f, cap = StrokeCap.Round)
            }
        }

        StageTheme.AQUA_COLONY -> {
            for (i in 0..2) {
                val bx = w * (0.20f + i * 0.30f)
                drawLine(
                    color = theme.accentColor.copy(alpha = 0.08f),
                    start = Offset(bx, 0f),
                    end = Offset(bx - 40f + sway * 16f, h),
                    strokeWidth = 38f
                )
            }
            val bubbles = listOf(0.14f, 0.28f, 0.48f, 0.68f, 0.84f, 0.91f)
            bubbles.forEachIndexed { idx, bx ->
                val yProg = 1f - ((worldCycle + idx * 0.17f) % 1f)
                val pos = Offset(w * bx + sin(worldCycle * 2.0 * PI * 2.0 + idx).toFloat() * 10f, h * yProg)
                drawCircle(theme.accentColor.copy(alpha = 0.45f), radius = 5f + (idx % 3) * 3f, center = pos, style = Stroke(width = 2f))
            }
            val sonarR = ((worldCycle * 2f) % 1f) * minOf(w, h) * 0.55f
            val sonarAlpha = (1f - ((worldCycle * 2f) % 1f)) * 0.30f
            drawCircle(theme.accentColor.copy(alpha = sonarAlpha), radius = sonarR, center = Offset(w * 0.5f, h * 0.5f), style = Stroke(width = 2.5f))
        }

        StageTheme.CRYSTAL_CORE -> {
            val crystals = listOf(
                Triple(0.14f, 0.34f, 26f),
                Triple(0.84f, 0.30f, 32f),
                Triple(0.22f, 0.72f, 22f),
                Triple(0.78f, 0.70f, 28f)
            )
            crystals.forEachIndexed { idx, (cx, cy, sizeC) ->
                val center = Offset(w * cx, h * cy + (if (idx % 2 == 0) sway * 8f else -sway * 8f))
                val diamond = Path().apply {
                    moveTo(center.x, center.y - sizeC)
                    lineTo(center.x + sizeC * 0.62f, center.y)
                    lineTo(center.x, center.y + sizeC)
                    lineTo(center.x - sizeC * 0.62f, center.y)
                    close()
                }
                val c = if (idx % 2 == 0) theme.accentColor else theme.secondaryColor
                drawPath(diamond, color = c.copy(alpha = 0.24f))
                drawPath(diamond, color = c.copy(alpha = 0.75f), style = Stroke(width = 2f))
            }
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = if (isFullScreen) 0.78f else 0.74f)
        }

        StageTheme.SUPERNOVA_HORIZON -> {
            val core = Offset(w * 0.50f, h * (if (isFullScreen) 0.34f else 0.48f))
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0x66FACC15), Color(0x33FB7185), Color.Transparent),
                    center = core,
                    radius = minOf(w, h) * 0.48f
                ),
                radius = minOf(w, h) * 0.48f,
                center = core
            )
            for (i in 0 until 12) {
                val ang = (2.0 * PI * i) / 12.0 + worldCycle * 0.6
                val r1 = minOf(w, h) * (0.14f + ((worldCycle * 2f + i * 0.1f) % 0.25f))
                val r2 = r1 + 36f
                drawLine(
                    color = theme.accentColor.copy(alpha = 0.45f),
                    start = Offset(core.x + (cos(ang) * r1).toFloat(), core.y + (sin(ang) * r1).toFloat()),
                    end = Offset(core.x + (cos(ang) * r2).toFloat(), core.y + (sin(ang) * r2).toFloat()),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }
            drawPerspectiveCyberGrid(theme.accentColor, worldCycle, horizonRatio = if (isFullScreen) 0.78f else 0.74f)
        }
    }
}

private fun DrawScope.drawPerspectiveCyberGrid(
    accent: Color,
    worldCycle: Float,
    horizonRatio: Float
) {
    val w = size.width
    val h = size.height
    val horizonY = h * horizonRatio

    drawLine(
        color = accent.copy(alpha = 0.42f),
        start = Offset(0f, horizonY),
        end = Offset(w, horizonY),
        strokeWidth = 2.2f
    )

    val numRows = 6
    val shift = (worldCycle * 4f) % 1f
    for (i in 0 until numRows) {
        val t = (i + shift) / numRows
        val y = horizonY + (h - horizonY) * (t * t)
        drawLine(
            color = accent.copy(alpha = 0.08f + t * 0.24f),
            start = Offset(0f, y),
            end = Offset(w, y),
            strokeWidth = 1.4f
        )
    }

    val vanish = Offset(w * 0.5f, horizonY)
    for (i in -4..4) {
        val bottomX = w * 0.5f + i * (w * 0.22f)
        drawLine(
            color = accent.copy(alpha = 0.16f),
            start = vanish,
            end = Offset(bottomX, h),
            strokeWidth = 1.4f
        )
    }
}

@Composable
fun RobotAvatar(
    mood: RobotMood,
    isSpeaking: Boolean = false,
    onTap: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val scope = rememberCoroutineScope()
    val interactionSource = remember { MutableInteractionSource() }
    var isExcited by remember { mutableStateOf(false) }
    val jumpOffset = remember { Animatable(0f) }

    var isBlinking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay((2400L..4600L).random())
            isBlinking = true
            delay(115L)
            isBlinking = false
        }
    }

    val eyeOpenScale by animateFloatAsState(
        targetValue = if (isBlinking) 0.08f else 1f,
        animationSpec = tween(durationMillis = 65),
        label = "compact_blink"
    )

    val infinite = rememberInfiniteTransition(label = "compact_life")
    val floatY by infinite.animateFloat(
        initialValue = -5f,
        targetValue = 5f,
        animationSpec = infiniteRepeatable(
            animation = tween(1400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compact_float"
    )
    val talkPhase by infinite.animateFloat(
        initialValue = 0f,
        targetValue = 6.2831855f,
        animationSpec = infiniteRepeatable(
            animation = tween(460, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "compact_talk"
    )
    val sway by infinite.animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compact_sway"
    )
    val thrusterPulse by infinite.animateFloat(
        initialValue = 0.8f,
        targetValue = 1.2f,
        animationSpec = infiniteRepeatable(
            animation = tween(200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "compact_thruster"
    )

    val action = when {
        isExcited -> RobotAction.CELEBRATE
        isSpeaking -> RobotAction.SPEAKING
        mood == RobotMood.LISTENING -> RobotAction.LISTENING
        mood == RobotMood.THINKING -> RobotAction.THINKING
        else -> RobotAction.PATROL
    }

    Canvas(
        modifier = modifier
            .size(width = 112.dp, height = 122.dp)
            .clickable(
                interactionSource = interactionSource,
                indication = null
            ) {
                onTap()
                scope.launch {
                    isExcited = true
                    jumpOffset.animateTo(-18f, spring(stiffness = Spring.StiffnessMedium))
                    jumpOffset.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    delay(650L)
                    isExcited = false
                }
            }
    ) {
        val box = minOf(size.width, size.height)
        val totalY = floatY + jumpOffset.value
        withTransform({
            translate(
                left = (size.width - box) / 2f,
                top = (size.height - box) / 2f + totalY
            )
        }) {
            drawBuddyRobot(
                boxSize = box,
                mood = if (isExcited) RobotMood.HAPPY else mood,
                action = action,
                isSpeaking = isSpeaking,
                talkPhase = talkPhase,
                sway = sway,
                thrusterPulse = thrusterPulse,
                eyeOpenScale = eyeOpenScale,
                lookX = 0f,
                lookY = 0f,
                themeAccent = Color(0xFF38BDF8)
            )
        }
    }
}

private fun DrawScope.drawBuddyRobot(
    boxSize: Float,
    mood: RobotMood,
    action: RobotAction,
    isSpeaking: Boolean,
    talkPhase: Float,
    sway: Float,
    thrusterPulse: Float,
    eyeOpenScale: Float,
    lookX: Float,
    lookY: Float,
    themeAccent: Color
) {
    val s = boxSize
    val cx = s * 0.5f

    val accentColor = when {
        action == RobotAction.CELEBRATE -> Color(0xFF4ADE80)
        action == RobotAction.LISTENING || mood == RobotMood.LISTENING -> Color(0xFF22C55E)
        action == RobotAction.THINKING || mood == RobotMood.THINKING -> Color(0xFFFBBF24)
        action == RobotAction.OOPS || mood == RobotMood.CURIOUS -> Color(0xFFC084FC)
        else -> themeAccent
    }

    val leftFootSwing = sin(talkPhase.toDouble()).toFloat() * (if (action == RobotAction.CELEBRATE) 16f else 6f)
    val rightFootSwing = -leftFootSwing

    val flameH = s * (if (action == RobotAction.CELEBRATE) 0.16f else 0.10f) * thrusterPulse
    drawOval(
        color = accentColor.copy(alpha = 0.65f),
        topLeft = Offset(cx - s * 0.11f, s * 0.82f),
        size = Size(s * 0.22f, flameH)
    )
    drawOval(
        color = Color(0xEEFFFFFF),
        topLeft = Offset(cx - s * 0.055f, s * 0.82f),
        size = Size(s * 0.11f, flameH * 0.65f)
    )

    withTransform({
        rotate(degrees = leftFootSwing, pivot = Offset(s * 0.39f, s * 0.78f))
    }) {
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(s * 0.34f, s * 0.77f),
            size = Size(s * 0.10f, s * 0.13f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }
    withTransform({
        rotate(degrees = rightFootSwing, pivot = Offset(s * 0.61f, s * 0.78f))
    }) {
        drawRoundRect(
            color = Color(0xFF334155),
            topLeft = Offset(s * 0.56f, s * 0.77f),
            size = Size(s * 0.10f, s * 0.13f),
            cornerRadius = CornerRadius(14f, 14f)
        )
    }

    val shoulderY = s * 0.60f
    val leftArmAngle = when (action) {
        RobotAction.CELEBRATE -> -140f + sin((talkPhase * 1.4f).toDouble()).toFloat() * 18f
        RobotAction.SPEAKING -> -25f + sin(talkPhase.toDouble()).toFloat() * 20f
        RobotAction.PEEKING -> -12f
        RobotAction.OOPS -> -10f + sway * 10f
        else -> -12f + sway * 10f
    }
    val rightArmAngle = when (action) {
        RobotAction.CELEBRATE -> 140f - sin((talkPhase * 1.4f).toDouble()).toFloat() * 18f
        RobotAction.THINKING -> -125f
        RobotAction.SPEAKING -> 25f - sin(talkPhase.toDouble()).toFloat() * 20f
        RobotAction.LISTENING -> 32f
        else -> 12f - sway * 10f
    }

    withTransform({
        rotate(degrees = leftArmAngle, pivot = Offset(s * 0.30f, shoulderY))
    }) {
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(s * 0.30f, shoulderY),
            end = Offset(s * 0.16f, s * 0.73f),
            strokeWidth = s * 0.068f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accentColor,
            radius = s * 0.046f,
            center = Offset(s * 0.15f, s * 0.74f)
        )
    }

    withTransform({
        rotate(degrees = rightArmAngle, pivot = Offset(s * 0.70f, shoulderY))
    }) {
        drawLine(
            color = Color(0xFFE2E8F0),
            start = Offset(s * 0.70f, shoulderY),
            end = Offset(s * 0.84f, s * 0.73f),
            strokeWidth = s * 0.068f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accentColor,
            radius = s * 0.046f,
            center = Offset(s * 0.85f, s * 0.74f)
        )
    }

    drawRoundRect(
        color = Color(0xFF64748B),
        topLeft = Offset(cx - s * 0.06f, s * 0.51f),
        size = Size(s * 0.12f, s * 0.08f),
        cornerRadius = CornerRadius(8f, 8f)
    )

    drawRoundRect(
        color = Color(0xFFF8FAFC),
        topLeft = Offset(s * 0.30f, s * 0.56f),
        size = Size(s * 0.40f, s * 0.25f),
        cornerRadius = CornerRadius(s * 0.12f, s * 0.12f)
    )
    drawRoundRect(
        color = accentColor.copy(alpha = 0.7f),
        topLeft = Offset(s * 0.30f, s * 0.56f),
        size = Size(s * 0.40f, s * 0.25f),
        cornerRadius = CornerRadius(s * 0.12f, s * 0.12f),
        style = Stroke(width = 3f)
    )
    drawRoundRect(
        color = Color(0xFF090F1E),
        topLeft = Offset(s * 0.36f, s * 0.61f),
        size = Size(s * 0.28f, s * 0.14f),
        cornerRadius = CornerRadius(s * 0.06f, s * 0.06f)
    )

    if (isSpeaking) {
        val baseY = s * 0.72f
        for (i in -1..1) {
            val factor = abs(sin((talkPhase + i * 0.9f).toDouble()).toFloat()).coerceIn(0.25f, 1f)
            val barH = s * 0.08f * factor
            drawLine(
                color = accentColor,
                start = Offset(cx + i * (s * 0.065f), baseY),
                end = Offset(cx + i * (s * 0.065f), baseY - barH),
                strokeWidth = s * 0.03f,
                cap = StrokeCap.Round
            )
        }
    } else {
        drawCircle(
            color = accentColor.copy(alpha = 0.35f),
            radius = s * 0.064f * thrusterPulse,
            center = Offset(cx, s * 0.68f)
        )
        drawCircle(
            color = accentColor,
            radius = s * 0.036f,
            center = Offset(cx, s * 0.68f)
        )
    }

    val headTilt = when (action) {
        RobotAction.THINKING -> -10f + sway * 3f
        RobotAction.OOPS -> 9f
        RobotAction.SPEAKING -> sin(talkPhase.toDouble()).toFloat() * 4.5f
        RobotAction.PEEKING -> 4f
        else -> sway * 3.5f
    }

    withTransform({
        rotate(degrees = headTilt, pivot = Offset(cx, s * 0.53f))
    }) {
        if (action == RobotAction.LISTENING) {
            drawCircle(
                color = accentColor.copy(alpha = 0.30f),
                radius = s * 0.35f * thrusterPulse,
                center = Offset(cx, s * 0.35f),
                style = Stroke(width = 4f)
            )
        }

        drawLine(
            color = Color(0xFF94A3B8),
            start = Offset(cx, s * 0.17f),
            end = Offset(cx, s * 0.065f),
            strokeWidth = s * 0.034f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = accentColor.copy(alpha = 0.42f),
            radius = s * 0.072f * thrusterPulse,
            center = Offset(cx, s * 0.065f)
        )
        drawCircle(
            color = accentColor,
            radius = s * 0.044f,
            center = Offset(cx, s * 0.065f)
        )

        drawRoundRect(
            color = accentColor,
            topLeft = Offset(s * 0.125f, s * 0.28f),
            size = Size(s * 0.075f, s * 0.16f),
            cornerRadius = CornerRadius(12f, 12f)
        )
        drawRoundRect(
            color = accentColor,
            topLeft = Offset(s * 0.80f, s * 0.28f),
            size = Size(s * 0.075f, s * 0.16f),
            cornerRadius = CornerRadius(12f, 12f)
        )

        drawRoundRect(
            color = Color(0xFFF8FAFC),
            topLeft = Offset(s * 0.18f, s * 0.16f),
            size = Size(s * 0.64f, s * 0.38f),
            cornerRadius = CornerRadius(s * 0.15f, s * 0.15f)
        )
        drawRoundRect(
            color = accentColor.copy(alpha = 0.7f),
            topLeft = Offset(s * 0.18f, s * 0.16f),
            size = Size(s * 0.64f, s * 0.38f),
            cornerRadius = CornerRadius(s * 0.15f, s * 0.15f),
            style = Stroke(width = 3f)
        )

        drawRoundRect(
            color = Color(0xFF090F1E),
            topLeft = Offset(s * 0.24f, s * 0.21f),
            size = Size(s * 0.52f, s * 0.29f),
            cornerRadius = CornerRadius(s * 0.10f, s * 0.10f)
        )

        val shiftX = lookX * (s * 0.045f)
        val shiftY = lookY * (s * 0.032f)
        val leftEyeX = s * 0.40f + shiftX
        val rightEyeX = s * 0.60f + shiftX
        val eyeY = s * 0.325f + shiftY

        if (action == RobotAction.CELEBRATE || mood == RobotMood.HAPPY) {
            drawOval(
                color = Color(0x66F472B6),
                topLeft = Offset(s * 0.28f, s * 0.38f),
                size = Size(s * 0.085f, s * 0.048f)
            )
            drawOval(
                color = Color(0x66F472B6),
                topLeft = Offset(s * 0.635f, s * 0.38f),
                size = Size(s * 0.085f, s * 0.048f)
            )
        }

        when {
            action == RobotAction.CELEBRATE -> {
                val arcW = s * 0.14f
                val arcH = s * 0.11f
                drawArc(
                    color = accentColor,
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(leftEyeX - arcW / 2f, eyeY - arcH / 2f),
                    size = Size(arcW, arcH),
                    style = Stroke(width = s * 0.036f, cap = StrokeCap.Round)
                )
                drawArc(
                    color = accentColor,
                    startAngle = 185f,
                    sweepAngle = 170f,
                    useCenter = false,
                    topLeft = Offset(rightEyeX - arcW / 2f, eyeY - arcH / 2f),
                    size = Size(arcW, arcH),
                    style = Stroke(width = s * 0.036f, cap = StrokeCap.Round)
                )
            }

            action == RobotAction.OOPS -> {
                val r1 = s * 0.062f
                val r2 = s * 0.046f
                drawOval(
                    color = accentColor,
                    topLeft = Offset(leftEyeX - r1, eyeY - r1 * eyeOpenScale),
                    size = Size(r1 * 2f, r1 * 2f * eyeOpenScale)
                )
                drawOval(
                    color = accentColor,
                    topLeft = Offset(rightEyeX - r2, eyeY - r2 * eyeOpenScale),
                    size = Size(r2 * 2f, r2 * 2f * eyeOpenScale)
                )
                drawLine(
                    color = accentColor,
                    start = Offset(leftEyeX - r1, eyeY - r1 * 1.4f),
                    end = Offset(leftEyeX + r1 * 0.8f, eyeY - r1 * 1.65f),
                    strokeWidth = s * 0.022f,
                    cap = StrokeCap.Round
                )
            }

            else -> {
                val eyeR = s * (if (action == RobotAction.LISTENING) 0.066f else 0.058f)
                val eyeH = eyeR * 2f * eyeOpenScale
                drawOval(
                    color = accentColor,
                    topLeft = Offset(leftEyeX - eyeR, eyeY - eyeH / 2f),
                    size = Size(eyeR * 2f, eyeH)
                )
                drawOval(
                    color = accentColor,
                    topLeft = Offset(rightEyeX - eyeR, eyeY - eyeH / 2f),
                    size = Size(eyeR * 2f, eyeH)
                )
                if (eyeOpenScale > 0.5f) {
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = eyeR * 0.30f,
                        center = Offset(leftEyeX - eyeR * 0.28f, eyeY - eyeR * 0.28f)
                    )
                    drawCircle(
                        color = Color.White.copy(alpha = 0.92f),
                        radius = eyeR * 0.30f,
                        center = Offset(rightEyeX - eyeR * 0.28f, eyeY - eyeR * 0.28f)
                    )
                }
            }
        }

        val mouthY = s * 0.43f + shiftY * 0.4f
        val mouthOpen = if (isSpeaking) {
            (abs(sin(talkPhase.toDouble()).toFloat()) * 0.65f +
                    abs(sin((talkPhase * 2.1f).toDouble()).toFloat()) * 0.35f).coerceIn(0.2f, 1f)
        } else {
            0f
        }

        when {
            isSpeaking -> {
                val mW = s * 0.16f
                val mH = s * (0.025f + 0.095f * mouthOpen)
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(cx + shiftX * 0.5f - mW / 2f, mouthY - mH / 2f),
                    size = Size(mW, mH),
                    cornerRadius = CornerRadius(12f, 12f)
                )
                if (mH > s * 0.055f) {
                    drawRoundRect(
                        color = Color(0xFF090F1E),
                        topLeft = Offset(cx + shiftX * 0.5f - mW * 0.34f, mouthY - mH * 0.26f),
                        size = Size(mW * 0.68f, mH * 0.52f),
                        cornerRadius = CornerRadius(8f, 8f)
                    )
                }
            }
            action == RobotAction.THINKING -> {
                drawLine(
                    color = accentColor,
                    start = Offset(cx - s * 0.06f, mouthY + 2f),
                    end = Offset(cx + s * 0.06f, mouthY - 2f),
                    strokeWidth = s * 0.028f,
                    cap = StrokeCap.Round
                )
            }
            action == RobotAction.LISTENING -> {
                drawOval(
                    color = accentColor,
                    topLeft = Offset(cx - s * 0.04f * thrusterPulse, mouthY - s * 0.028f * thrusterPulse),
                    size = Size(s * 0.08f * thrusterPulse, s * 0.056f * thrusterPulse)
                )
            }
            else -> {
                val mW = s * 0.18f
                val mH = s * 0.095f
                drawArc(
                    color = accentColor,
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(cx + shiftX * 0.4f - mW / 2f, mouthY - mH * 0.65f),
                    size = Size(mW, mH),
                    style = Stroke(width = s * 0.03f, cap = StrokeCap.Round)
                )
            }
        }
    }
}