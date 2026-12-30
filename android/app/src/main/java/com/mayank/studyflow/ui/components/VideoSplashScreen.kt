package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pure Jetpack Compose + Canvas theme-aware launch splash (~2.6s).
 * Adapts automatically to all 6 flagship themes (Light & Dark), zero video/Lottie bloat.
 */
@Composable
fun SplashScreen(
    visible: Boolean,
    canDismiss: Boolean = true,
    onFinished: () -> Unit
) {
    var minDelayElapsed by remember { mutableStateOf(false) }
    var finishTriggered by remember { mutableStateOf(false) }

    LaunchedEffect(visible) {
        if (!visible) return@LaunchedEffect
        delay(1850L)
        minDelayElapsed = true
    }

    LaunchedEffect(visible, minDelayElapsed, canDismiss) {
        if (visible && minDelayElapsed && canDismiss && !finishTriggered) {
            finishTriggered = true
            onFinished()
        }
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(420, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 1.04f, animationSpec = tween(420, easing = FastOutSlowInEasing))
    ) {
        ThemeAwareCanvasSplash()
    }
}

@Composable
private fun ThemeAwareCanvasSplash() {
    val c = StudyFlowTheme.colors
    val strings = LocalAppStrings.current

    val ringProgress = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val haloPulse = remember { Animatable(0f) }
    val wordmarkAlpha = remember { Animatable(0f) }
    val wordmarkShift = remember { Animatable(18f) }
    val shimmerSweep = remember { Animatable(-0.35f) }
    val taglineAlpha = remember { Animatable(0f) }
    val ambientDrift = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        launch {
            ambientDrift.animateTo(1f, tween(2500, easing = LinearEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = 0.62f,
                    stiffness = Spring.StiffnessLow
                )
            )
        }
        launch {
            ringProgress.animateTo(1f, tween(1350, easing = FastOutSlowInEasing))
            haloPulse.animateTo(1f, tween(700, easing = FastOutSlowInEasing))
        }
        launch {
            delay(480L)
            launch { wordmarkAlpha.animateTo(1f, tween(520, easing = FastOutSlowInEasing)) }
            launch { wordmarkShift.animateTo(0f, tween(520, easing = FastOutSlowInEasing)) }
            delay(360L)
            shimmerSweep.animateTo(1.35f, tween(820, easing = FastOutSlowInEasing))
        }
        launch {
            delay(980L)
            taglineAlpha.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
        }
    }

    val bgBase = c.bgPrimary
    val bgSecondary = c.bgSecondary
    val accentA = c.accentStart
    val accentB = c.accentMid
    val accentC = c.accentEnd
    val textColor = c.textPrimary
    val subColor = c.textMuted
    val isLight = c.isLight

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgBase, bgSecondary, bgBase)
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        // Flowing ambient arcs and radial glow synced to the active theme
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val cx = w * 0.5f
            val cy = h * 0.44f
            val drift = ambientDrift.value
            val glowAlpha = if (isLight) 0.14f else 0.24f

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentA.copy(alpha = glowAlpha),
                        accentB.copy(alpha = glowAlpha * 0.4f),
                        Color.Transparent
                    ),
                    center = Offset(cx + sin(drift * PI.toFloat()) * w * 0.08f, cy - cos(drift * PI.toFloat()) * h * 0.04f),
                    radius = maxOf(w, h) * 0.58f
                ),
                radius = maxOf(w, h) * 0.58f,
                center = Offset(cx, cy)
            )

            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        accentC.copy(alpha = if (isLight) 0.09f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(w * 0.82f, h * 0.72f),
                    radius = w * 0.62f
                ),
                radius = w * 0.62f,
                center = Offset(w * 0.82f, h * 0.72f)
            )

            // Whisper-thin flowing architectural arcs
            val arcColor = accentA.copy(alpha = if (isLight) 0.10f else 0.16f)
            rotate(degrees = drift * 18f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = arcColor,
                    startAngle = 210f,
                    sweepAngle = 140f * ringProgress.value,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.46f, cy - w * 0.46f),
                    size = Size(w * 0.92f, w * 0.92f),
                    style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                )
            }
            rotate(degrees = -drift * 14f, pivot = Offset(cx, cy)) {
                drawArc(
                    color = accentB.copy(alpha = if (isLight) 0.08f else 0.13f),
                    startAngle = 25f,
                    sweepAngle = 120f * ringProgress.value,
                    useCenter = false,
                    topLeft = Offset(cx - w * 0.36f, cy - w * 0.36f),
                    size = Size(w * 0.72f, w * 0.72f),
                    style = Stroke(width = 1.2.dp.toPx(), cap = StrokeCap.Round)
                )
            }
        }

        Column(
            modifier = Modifier.padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            // Stopwatch / Flow Orb mark with 0% -> 100% progress ring & halo pulse
            Box(
                modifier = Modifier
                    .size(136.dp)
                    .graphicsLayer {
                        scaleX = logoScale.value
                        scaleY = logoScale.value
                    },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseRadius = size.minDimension * 0.40f
                    val progress = ringProgress.value
                    val pulse = haloPulse.value

                    // Outer halo expansion once ring completes
                    if (pulse > 0.01f) {
                        drawCircle(
                            color = accentA.copy(alpha = (1f - pulse) * (if (isLight) 0.28f else 0.42f)),
                            radius = baseRadius + pulse * 24.dp.toPx(),
                            center = center,
                            style = Stroke(width = (3.dp * (1f - pulse * 0.6f)).toPx())
                        )
                    }

                    // Soft core orb fill
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                accentA.copy(alpha = if (isLight) 0.12f else 0.20f),
                                Color.Transparent
                            ),
                            center = center,
                            radius = baseRadius * 1.15f
                        ),
                        radius = baseRadius * 1.15f,
                        center = center
                    )

                    // Subtle track circle
                    val strokePx = 6.dp.toPx()
                    drawCircle(
                        color = textColor.copy(alpha = if (isLight) 0.08f else 0.12f),
                        radius = baseRadius,
                        center = center,
                        style = Stroke(width = strokePx)
                    )

                    // Animated progress sweep arc
                    if (progress > 0.005f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(accentA, accentB, accentC, accentA),
                                center = center
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * progress,
                            useCenter = false,
                            topLeft = Offset(center.x - baseRadius, center.y - baseRadius),
                            size = Size(baseRadius * 2f, baseRadius * 2f),
                            style = Stroke(width = strokePx, cap = StrokeCap.Round)
                        )

                        // Glowing tip spark riding the ring
                        val tipAngle = (-90.0 + 360.0 * progress) * PI / 180.0
                        val tipX = center.x + baseRadius * cos(tipAngle).toFloat()
                        val tipY = center.y + baseRadius * sin(tipAngle).toFloat()
                        drawCircle(
                            color = accentB.copy(alpha = 0.42f),
                            radius = 9.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                        drawCircle(
                            color = Color.White,
                            radius = 3.5.dp.toPx(),
                            center = Offset(tipX, tipY)
                        )
                    }

                    // Minimalist stopwatch crown tick at top
                    drawLine(
                        color = accentA.copy(alpha = 0.7f * progress.coerceAtLeast(0.3f)),
                        start = Offset(center.x - 8.dp.toPx(), center.y - baseRadius - 10.dp.toPx()),
                        end = Offset(center.x + 8.dp.toPx(), center.y - baseRadius - 10.dp.toPx()),
                        strokeWidth = 3.dp.toPx(),
                        cap = StrokeCap.Round
                    )

                    // Stylized geometric "S / Flow Wave" inner vector emblem
                    val waveScale = size.minDimension * 0.16f
                    val path = Path().apply {
                        moveTo(center.x + waveScale * 0.55f, center.y - waveScale * 0.85f)
                        cubicTo(
                            center.x - waveScale * 0.95f, center.y - waveScale * 0.85f,
                            center.x - waveScale * 0.95f, center.y - waveScale * 0.05f,
                            center.x, center.y
                        )
                        cubicTo(
                            center.x + waveScale * 0.95f, center.y + waveScale * 0.05f,
                            center.x + waveScale * 0.95f, center.y + waveScale * 0.85f,
                            center.x - waveScale * 0.55f, center.y + waveScale * 0.85f
                        )
                    }
                    drawPath(
                        path = path,
                        brush = Brush.linearGradient(
                            colors = listOf(accentA, accentB, accentC),
                            start = Offset(center.x - waveScale, center.y - waveScale),
                            end = Offset(center.x + waveScale, center.y + waveScale)
                        ),
                        style = Stroke(width = 5.dp.toPx(), cap = StrokeCap.Round)
                    )
                }
            }

            Spacer(modifier = Modifier.height(26.dp))

            // Wordmark reveal with a single crisp diagonal metallic shimmer sweep
            Box(
                modifier = Modifier
                    .graphicsLayer {
                        alpha = wordmarkAlpha.value
                        translationY = wordmarkShift.value.dp.toPx()
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .drawWithContent {
                        drawContent()
                        val sweep = shimmerSweep.value
                        if (sweep in -0.3f..1.3f) {
                            val startX = size.width * sweep
                            val band = size.width * 0.28f
                            drawRect(
                                brush = Brush.linearGradient(
                                    colors = listOf(
                                        Color.Transparent,
                                        Color.White.copy(alpha = if (isLight) 0.55f else 0.72f),
                                        Color.Transparent
                                    ),
                                    start = Offset(startX - band, 0f),
                                    end = Offset(startX + band, size.height)
                                ),
                                blendMode = BlendMode.SrcAtop
                            )
                        }
                    }
            ) {
                Text(
                    text = "StudyFlow",
                    color = textColor,
                    fontSize = 36.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = (-1.1).sp,
                    maxLines = 1
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = strings.splashTagline,
                color = subColor,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                letterSpacing = 0.2.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.graphicsLayer { alpha = taglineAlpha.value }
            )
        }
    }
}
