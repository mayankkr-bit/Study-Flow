package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.FocusTaskOption
import com.mayank.studyflow.data.PlannerTarget
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.data.TaskPriority
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LiquidModalBackdrop
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class BuddyMood {
    IDLE,
    FOCUSED,
    HAPPY,
    SLEEPY
}

/**
 * Anchored bottom-right expressive Study Buddy mascot sitting cleanly ABOVE the floating dock.
 * - Tapping opens the sleek Liquid Glass Smart Coach Hub sheet (NOT a tiny disappearing bubble).
 * - Supports vertical dragging along the right edge & collapsing to a compact 38dp orb.
 * - Visually evolves by level: Lv 1 Starter -> Lv 2+ Glow Antenna -> Lv 4+ Halo -> Lv 6+ Radiant Orbit.
 */
@Composable
fun StudyBuddyOverlay(
    activeTab: StudyTab,
    isCollapsed: Boolean,
    isBubbleOpen: Boolean,
    verticalOffsetDp: Float,
    todayMinutes: Int,
    streakDays: Int,
    onToggleCollapsed: () -> Unit,
    onToggleBubble: (Boolean) -> Unit,
    onVerticalOffsetChange: (Float, Boolean) -> Unit,
    modifier: Modifier = Modifier,
    skinId: String = "classic",
    designId: String = "classic_bot",
    userLevel: Int = 1,
    isTimerRunning: Boolean = false,
    justCompletedSession: Boolean = false,
    focusProgress: Float = 0f
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val skin = remember(skinId) { PersonalizationCatalog.buddySkinById(skinId) }
    val density = LocalDensity.current
    val haptics = LocalHapticsHelper.current
    val latestOffsetDp by rememberUpdatedState(verticalOffsetDp)

    val currentHour = remember(activeTab, todayMinutes) { Calendar.getInstance().get(Calendar.HOUR_OF_DAY) }
    val mood = remember(isTimerRunning, justCompletedSession, isBubbleOpen, currentHour) {
        when {
            justCompletedSession || isBubbleOpen -> BuddyMood.HAPPY
            isTimerRunning -> BuddyMood.FOCUSED
            currentHour >= 22 || currentHour < 6 -> BuddyMood.SLEEPY
            else -> BuddyMood.IDLE
        }
    }

    val idleFloatY: androidx.compose.runtime.State<Float>
    val auraPulse: androidx.compose.runtime.State<Float>
    if (LocalAnimationsActive.current) {
        val floatTransition = rememberInfiniteTransition(label = "buddyFloat")
        idleFloatY = floatTransition.animateFloat(
            initialValue = -3.8f,
            targetValue = 3.8f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "buddyFloatY"
        )
        auraPulse = floatTransition.animateFloat(
            initialValue = 0.25f,
            targetValue = 0.72f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "buddyAuraPulse"
        )
    } else {
        idleFloatY = rememberUpdatedState(0f)
        auraPulse = rememberUpdatedState(0.45f)
    }

    val happyBounce by animateFloatAsState(
        targetValue = if (isBubbleOpen && !isCollapsed) 1.12f else 1f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMediumLow),
        label = "buddyHappyBounce"
    )

    val offsetPx = with(density) { verticalOffsetDp.dp.toPx() }.roundToInt()

    Box(
        modifier = modifier
            .padding(end = 14.dp, bottom = 94.dp)
            .offset { IntOffset(x = 0, y = offsetPx) }
            .graphicsLayer { translationY = idleFloatY.value.dp.toPx() }
            .pointerInput(density) {
                var runningOffsetDp = 0f
                detectVerticalDragGestures(
                    onDragStart = { runningOffsetDp = latestOffsetDp },
                    onDragEnd = { onVerticalOffsetChange(runningOffsetDp, true) },
                    onDragCancel = { onVerticalOffsetChange(runningOffsetDp, true) },
                    onVerticalDrag = { change, dragAmount ->
                        change.consume()
                        val deltaDp = with(density) { dragAmount.toDp().value }
                        runningOffsetDp = (runningOffsetDp + deltaDp).coerceIn(
                            StudyFlowStateStore.MIN_BUDDY_OFFSET_DP,
                            StudyFlowStateStore.MAX_BUDDY_OFFSET_DP
                        )
                        onVerticalOffsetChange(runningOffsetDp, false)
                    }
                )
            }
    ) {
        AnimatedContent(
            targetState = isCollapsed,
            transitionSpec = {
                (fadeIn(tween(180)) + scaleIn(initialScale = 0.80f, animationSpec = spring(dampingRatio = 0.70f))) togetherWith
                    (fadeOut(tween(140)) + scaleOut(targetScale = 0.80f))
            },
            label = "buddyCollapse"
        ) { collapsed ->
            if (collapsed) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.tick()
                            onToggleCollapsed()
                        },
                    shape = CircleShape,
                    color = if (colors.isDark) Color(0xEC162038) else Color(0xFAFFFFFF),
                    border = BorderStroke(1.3.dp, Color(skin.accentHex).copy(alpha = 0.58f)),
                    shadowElevation = 8.dp
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        BuddyRobotAvatar(
                            skinId = skin.id,
                            designId = designId,
                            level = userLevel,
                            mood = mood,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptics.tick()
                                onToggleCollapsed()
                            },
                        shape = CircleShape,
                        color = colors.cardSurfaceElevated,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        shadowElevation = 4.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.KeyboardArrowRight,
                                contentDescription = strings.buddyTitle,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }

                    Box(
                        modifier = Modifier
                            .size(58.dp)
                            .graphicsLayer {
                                scaleX = happyBounce
                                scaleY = happyBounce
                            }
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(bounded = false, radius = 30.dp)
                            ) {
                                haptics.tap()
                                onToggleBubble(!isBubbleOpen)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        // Subtle radial soft glow behind mascot (no bulky outer circle border)
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val auraColor = Color(skin.auraHex)
                            drawCircle(
                                brush = Brush.radialGradient(
                                    colors = listOf(auraColor.copy(alpha = 0.24f * auraPulse.value), Color.Transparent)
                                ),
                                radius = size.minDimension * 0.50f
                            )
                        }
                        BuddyRobotAvatar(
                            skinId = skin.id,
                            designId = designId,
                            level = userLevel,
                            mood = mood,
                            focusProgress = if (isTimerRunning) focusProgress else 0f,
                            modifier = Modifier.size(54.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Minimalist glowing Flow Companion orb redesigned natively in Compose Canvas.
 * - Idle: soft slow breathing pulse with expressive blinking vector eyes.
 * - Focusing: calm steady ring + live progress arc wrapping the companion.
 * - Session Complete (HAPPY): subtle celebration ripple + joyful crescent eyes.
 */
@Composable
fun BuddyRobotAvatar(
    skinId: String = "classic",
    modifier: Modifier = Modifier,
    isExcited: Boolean = false,
    level: Int = 1,
    mood: BuddyMood = if (isExcited) BuddyMood.HAPPY else BuddyMood.IDLE,
    focusProgress: Float = 0f,
    designId: String = "classic_bot"
) {
    val skin = remember(skinId) { PersonalizationCatalog.buddySkinById(skinId) }
    val skinTop = Color(skin.chassisTopHex)
    val skinBottom = Color(skin.chassisBottomHex)
    val visorColor = Color(skin.visorHex)
    val eyeColor = Color(skin.eyeHex)
    val accentColor = Color(skin.accentHex)
    val smileColor = Color(skin.smileHex)
    val auraColor = Color(skin.auraHex)

    val blinkScaleY: Float
    val breathPulse: Float
    val ripplePhase: Float
    val glowPulse: Float
    if (LocalAnimationsActive.current) {
        val transition = rememberInfiniteTransition(label = "flowCompanionAnim")
        blinkScaleY = transition.animateFloat(
            initialValue = 1f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 160, delayMillis = 3_200, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companionBlink"
        ).value
        breathPulse = transition.animateFloat(
            initialValue = 0.96f,
            targetValue = 1.04f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companionBreath"
        ).value
        ripplePhase = transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_600, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "companionRipple"
        ).value
        glowPulse = transition.animateFloat(
            initialValue = 0.50f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "companionGlow"
        ).value
    } else {
        blinkScaleY = 1f
        breathPulse = 1f
        ripplePhase = 0.35f
        glowPulse = 0.72f
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f
        val cy = h * 0.52f
        val baseRadius = size.minDimension * 0.36f
        val scale = if (mood == BuddyMood.IDLE) breathPulse else 1f
        val orbR = baseRadius * scale

        // Subtle celebration ripple on Session Complete / HAPPY
        if (mood == BuddyMood.HAPPY) {
            val rExpand = orbR * (1.05f + 0.42f * ripplePhase)
            drawCircle(
                color = accentColor.copy(alpha = (1f - ripplePhase) * 0.42f),
                radius = rExpand,
                center = Offset(cx, cy),
                style = Stroke(width = (w * 0.036f).coerceAtLeast(1.4f))
            )
        }

        // Soft ambient breathing glow behind orb
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(auraColor.copy(alpha = 0.34f * glowPulse), Color.Transparent),
                center = Offset(cx, cy),
                radius = baseRadius * 1.45f
            ),
            radius = baseRadius * 1.45f,
            center = Offset(cx, cy)
        )

        // Focusing state: calm steady outer track + live progress arc wrapping companion
        if (mood == BuddyMood.FOCUSED || focusProgress > 0f) {
            val ringR = baseRadius * 1.24f
            val ringTopLeft = Offset(cx - ringR, cy - ringR)
            val ringSize = Size(ringR * 2f, ringR * 2f)
            val ringStroke = (w * 0.056f).coerceAtLeast(2.2f)
            drawCircle(
                color = accentColor.copy(alpha = 0.22f),
                radius = ringR,
                center = Offset(cx, cy),
                style = Stroke(width = ringStroke)
            )
            val sweep = if (focusProgress > 0f) (focusProgress.coerceIn(0.04f, 1f) * 360f) else 255f
            drawArc(
                brush = Brush.sweepGradient(listOf(accentColor, eyeColor, accentColor), Offset(cx, cy)),
                startAngle = -90f,
                sweepAngle = sweep,
                useCenter = false,
                topLeft = ringTopLeft,
                size = ringSize,
                style = Stroke(width = ringStroke, cap = StrokeCap.Round)
            )
        }

        // Soft floating shadow underneath orb
        drawOval(
            color = auraColor.copy(alpha = 0.16f),
            topLeft = Offset(cx - orbR * 0.65f, cy + orbR * 1.08f),
            size = Size(orbR * 1.30f, h * 0.09f)
        )

        // New mascot companion: Scholar Owl (lavender-and-white owl, dark purple graduation cap, gold tassel)
        if (designId == PersonalizationCatalog.SCHOLAR_OWL_DESIGN_ID) {
            val owlVioletAura = Color(0xFF8B5CF6)
            val lavenderLight = Color(0xFFDCD3FF)
            val lavender = Color(0xFFC4B5FD)
            val lavenderDeep = Color(0xFF9F8CE8)
            val eyeRing = Color(0xFF5B3F9E)
            val irisDark = Color(0xFF1E1240)
            val irisMid = Color(0xFF3D2468)
            val capDark = Color(0xFF281854)
            val capTop = Color(0xFF5A498F)
            val capEdge = Color(0xFF3C2B70)
            val gold = Color(0xFFFBBF24)
            val goldDeep = Color(0xFFD97706)

            // Signature Royal Violet ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        owlVioletAura.copy(alpha = (if (mood == BuddyMood.HAPPY) 0.42f else 0.28f) * glowPulse),
                        Color.Transparent
                    ),
                    center = Offset(cx, cy),
                    radius = baseRadius * 1.48f
                ),
                radius = baseRadius * 1.48f,
                center = Offset(cx, cy)
            )

            // Lavender head, fluffy ear tufts & tapered body
            val owlHead = Path().apply {
                moveTo(cx - orbR * 0.56f, cy - orbR * 0.42f)
                quadraticTo(cx - orbR * 0.94f, cy - orbR * 0.66f, cx - orbR * 1.02f, cy - orbR * 0.90f)
                quadraticTo(cx - orbR * 1.12f, cy - orbR * 0.58f, cx - orbR * 0.92f, cy - orbR * 0.26f)
                quadraticTo(cx - orbR * 1.06f, cy + orbR * 0.08f, cx - orbR * 1.06f, cy + orbR * 0.22f)
                quadraticTo(cx - orbR * 0.92f, cy + orbR * 0.28f, cx - orbR * 0.86f, cy + orbR * 0.44f)
                quadraticTo(cx - orbR * 0.66f, cy + orbR * 0.82f, cx - orbR * 0.30f, cy + orbR * 0.98f)
                quadraticTo(cx - orbR * 0.10f, cy + orbR * 1.12f, cx, cy + orbR * 1.14f)
                quadraticTo(cx + orbR * 0.10f, cy + orbR * 1.12f, cx + orbR * 0.30f, cy + orbR * 0.98f)
                quadraticTo(cx + orbR * 0.66f, cy + orbR * 0.82f, cx + orbR * 0.86f, cy + orbR * 0.44f)
                quadraticTo(cx + orbR * 0.92f, cy + orbR * 0.28f, cx + orbR * 1.06f, cy + orbR * 0.22f)
                quadraticTo(cx + orbR * 1.06f, cy + orbR * 0.08f, cx + orbR * 0.92f, cy - orbR * 0.26f)
                quadraticTo(cx + orbR * 1.12f, cy - orbR * 0.58f, cx + orbR * 1.02f, cy - orbR * 0.90f)
                quadraticTo(cx + orbR * 0.94f, cy - orbR * 0.66f, cx + orbR * 0.56f, cy - orbR * 0.42f)
                quadraticTo(cx, cy - orbR * 0.58f, cx - orbR * 0.56f, cy - orbR * 0.42f)
                close()
            }
            drawPath(
                path = owlHead,
                brush = Brush.verticalGradient(
                    colors = listOf(lavenderLight, lavender, lavenderDeep),
                    startY = cy - orbR * 0.90f,
                    endY = cy + orbR * 1.14f
                )
            )
            drawPath(
                path = owlHead,
                color = Color(0xFF7C3AED).copy(alpha = 0.28f),
                style = Stroke(width = (w * 0.018f).coerceAtLeast(0.8f))
            )

            // Crisp white heart-shaped facial disc
            val faceDisc = Path().apply {
                moveTo(cx, cy - orbR * 0.14f)
                cubicTo(cx - orbR * 0.26f, cy - orbR * 0.42f, cx - orbR * 0.86f, cy - orbR * 0.36f, cx - orbR * 0.82f, cy + orbR * 0.12f)
                quadraticTo(cx - orbR * 0.78f, cy + orbR * 0.54f, cx - orbR * 0.32f, cy + orbR * 0.62f)
                quadraticTo(cx, cy + orbR * 0.68f, cx, cy + orbR * 0.68f)
                quadraticTo(cx, cy + orbR * 0.68f, cx + orbR * 0.32f, cy + orbR * 0.62f)
                quadraticTo(cx + orbR * 0.78f, cy + orbR * 0.54f, cx + orbR * 0.82f, cy + orbR * 0.12f)
                cubicTo(cx + orbR * 0.86f, cy - orbR * 0.36f, cx + orbR * 0.26f, cy - orbR * 0.42f, cx, cy - orbR * 0.14f)
                close()
            }
            drawPath(path = faceDisc, color = Color.White)

            // Layered white chest plumage
            val chest = Path().apply {
                moveTo(cx - orbR * 0.56f, cy + orbR * 0.58f)
                quadraticTo(cx - orbR * 0.44f, cy + orbR * 0.88f, cx - orbR * 0.22f, cy + orbR * 0.96f)
                quadraticTo(cx, cy + orbR * 1.13f, cx + orbR * 0.22f, cy + orbR * 0.96f)
                quadraticTo(cx + orbR * 0.44f, cy + orbR * 0.88f, cx + orbR * 0.56f, cy + orbR * 0.58f)
                quadraticTo(cx, cy + orbR * 0.76f, cx - orbR * 0.56f, cy + orbR * 0.58f)
                close()
            }
            drawPath(
                path = chest,
                brush = Brush.verticalGradient(
                    colors = listOf(Color.White, Color(0xFFEDE9FE)),
                    startY = cy + orbR * 0.58f,
                    endY = cy + orbR * 1.13f
                )
            )

            // Expressive Owl Eyes reacting to BuddyMood
            val owlEyeY = cy + orbR * 0.08f
            val owlEyeOx = orbR * 0.44f
            val owlOuterR = orbR * 0.32f
            val owlInnerR = orbR * 0.24f
            val ringStrokeW = (w * 0.022f).coerceAtLeast(1f)

            listOf(-1f, 1f).forEach { dir ->
                val ex = cx + dir * owlEyeOx
                drawCircle(
                    color = eyeRing,
                    radius = owlOuterR,
                    center = Offset(ex, owlEyeY),
                    style = Stroke(width = ringStrokeW)
                )
                when (mood) {
                    BuddyMood.HAPPY -> {
                        // Joyful curved ^ ^ eyes
                        drawArc(
                            color = irisDark,
                            startAngle = 200f,
                            sweepAngle = 140f,
                            useCenter = false,
                            topLeft = Offset(ex - owlInnerR * 0.92f, owlEyeY - owlInnerR * 0.35f),
                            size = Size(owlInnerR * 1.84f, owlInnerR * 1.35f),
                            style = Stroke(width = (w * 0.046f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                        )
                    }
                    BuddyMood.SLEEPY -> {
                        // Calm sleepy half-lids
                        drawArc(
                            color = irisDark.copy(alpha = 0.85f),
                            startAngle = 15f,
                            sweepAngle = 150f,
                            useCenter = false,
                            topLeft = Offset(ex - owlInnerR * 0.9f, owlEyeY - owlInnerR * 0.32f),
                            size = Size(owlInnerR * 1.8f, owlInnerR * 1.1f),
                            style = Stroke(width = (w * 0.042f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
                        )
                    }
                    BuddyMood.FOCUSED -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(irisMid, irisDark),
                                center = Offset(ex, owlEyeY + owlInnerR * 0.14f),
                                radius = owlInnerR
                            ),
                            radius = owlInnerR,
                            center = Offset(ex, owlEyeY)
                        )
                        // Sharp violet focus glint
                        drawCircle(
                            color = Color.White,
                            radius = owlInnerR * 0.30f,
                            center = Offset(ex - owlInnerR * 0.26f, owlEyeY - owlInnerR * 0.28f)
                        )
                        drawCircle(
                            color = Color(0xFFC4B5FD).copy(alpha = 0.80f),
                            radius = owlInnerR * 0.16f,
                            center = Offset(ex + owlInnerR * 0.30f, owlEyeY + owlInnerR * 0.30f)
                        )
                    }
                    BuddyMood.IDLE -> {
                        val hScale = (owlInnerR * blinkScaleY).coerceAtLeast(1.4f)
                        drawOval(
                            brush = Brush.radialGradient(
                                colors = listOf(irisMid, irisDark),
                                center = Offset(ex, owlEyeY + hScale * 0.16f),
                                radius = owlInnerR
                            ),
                            topLeft = Offset(ex - owlInnerR, owlEyeY - hScale),
                            size = Size(owlInnerR * 2f, hScale * 2f)
                        )
                        if (blinkScaleY > 0.42f) {
                            drawCircle(
                                color = Color.White,
                                radius = owlInnerR * 0.30f,
                                center = Offset(ex - owlInnerR * 0.28f, owlEyeY - hScale * 0.28f)
                            )
                            drawCircle(
                                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                                radius = owlInnerR * 0.13f,
                                center = Offset(ex + owlInnerR * 0.32f, owlEyeY + hScale * 0.34f)
                            )
                        }
                    }
                }
            }

            // Sculpted golden beak
            val beak = Path().apply {
                moveTo(cx, cy + orbR * 0.11f)
                cubicTo(cx + orbR * 0.16f, cy + orbR * 0.11f, cx + orbR * 0.16f, cy + orbR * 0.34f, cx, cy + orbR * 0.52f)
                cubicTo(cx - orbR * 0.16f, cy + orbR * 0.34f, cx - orbR * 0.16f, cy + orbR * 0.11f, cx, cy + orbR * 0.11f)
                close()
            }
            drawPath(
                path = beak,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFDE047), gold, goldDeep),
                    startY = cy + orbR * 0.11f,
                    endY = cy + orbR * 0.52f
                )
            )

            // Dark purple graduation cap & diamond mortarboard
            val capBand = Path().apply {
                moveTo(cx - orbR * 0.44f, cy - orbR * 0.88f)
                lineTo(cx + orbR * 0.44f, cy - orbR * 0.88f)
                lineTo(cx + orbR * 0.50f, cy - orbR * 0.58f)
                quadraticTo(cx, cy - orbR * 0.44f, cx - orbR * 0.50f, cy - orbR * 0.58f)
                close()
            }
            drawPath(path = capBand, color = capDark)

            val capBoard = Path().apply {
                moveTo(cx, cy - orbR * 1.24f)
                lineTo(cx + orbR * 0.78f, cy - orbR * 0.96f)
                lineTo(cx, cy - orbR * 0.68f)
                lineTo(cx - orbR * 0.78f, cy - orbR * 0.96f)
                close()
            }
            drawPath(
                path = capBoard,
                brush = Brush.linearGradient(
                    colors = listOf(capTop, capEdge, capDark),
                    start = Offset(cx - orbR * 0.60f, cy - orbR * 1.22f),
                    end = Offset(cx + orbR * 0.60f, cy - orbR * 0.68f)
                )
            )
            drawPath(
                path = capBoard,
                color = Color(0xFFA78BFA).copy(alpha = 0.30f),
                style = Stroke(width = (w * 0.012f).coerceAtLeast(0.6f))
            )

            // Tassel gold button, cord, and animated bouncing tassel on HAPPY/complete
            val tasselBounce = if (mood == BuddyMood.HAPPY) kotlin.math.sin(ripplePhase * kotlin.math.PI.toFloat() * 2f) * orbR * 0.07f else 0f
            drawCircle(
                color = gold,
                radius = (orbR * 0.075f).coerceAtLeast(1.4f),
                center = Offset(cx, cy - orbR * 0.96f)
            )
            val cordPath = Path().apply {
                moveTo(cx, cy - orbR * 0.96f)
                lineTo(cx + orbR * 0.56f, cy - orbR * 0.90f)
                quadraticTo(cx + orbR * 0.62f, cy - orbR * 0.88f, cx + orbR * 0.62f + tasselBounce * 0.6f, cy - orbR * 0.70f)
                lineTo(cx + orbR * 0.62f + tasselBounce, cy - orbR * 0.58f)
            }
            drawPath(
                path = cordPath,
                color = gold,
                style = Stroke(width = (w * 0.022f).coerceAtLeast(1f), cap = StrokeCap.Round)
            )
            val tx = cx + orbR * 0.62f + tasselBounce
            val tasselDrop = Path().apply {
                moveTo(tx, cy - orbR * 0.60f)
                lineTo(tx + orbR * 0.085f, cy - orbR * 0.39f)
                lineTo(tx - orbR * 0.085f, cy - orbR * 0.39f)
                close()
            }
            drawPath(
                path = tasselDrop,
                brush = Brush.verticalGradient(
                    colors = listOf(Color(0xFFFDE047), gold, goldDeep),
                    startY = cy - orbR * 0.60f,
                    endY = cy - orbR * 0.39f
                )
            )

            // Joyful Tassel Gold 4-point sparkle burst when session completes / HAPPY
            if (mood == BuddyMood.HAPPY) {
                val sparkScale = 0.75f + 0.40f * kotlin.math.abs(kotlin.math.sin(ripplePhase * kotlin.math.PI.toFloat() * 2f))
                val sparks = listOf(
                    Triple(cx - orbR * 0.98f, cy - orbR * 1.05f, orbR * 0.16f * sparkScale),
                    Triple(cx + orbR * 1.02f, cy - orbR * 0.16f, orbR * 0.12f * sparkScale)
                )
                sparks.forEach { (sx, sy, sr) ->
                    val star = Path().apply {
                        moveTo(sx, sy - sr)
                        quadraticTo(sx, sy, sx + sr, sy)
                        quadraticTo(sx, sy, sx, sy + sr)
                        quadraticTo(sx, sy, sx - sr, sy)
                        quadraticTo(sx, sy, sx, sy - sr)
                        close()
                    }
                    drawPath(path = star, color = gold)
                }
            }
            return@Canvas
        }

        // Design silhouette accents drawn around/over the chassis (independent of color skin)
        when (designId) {
            "academic_owl" -> {
                // Pointed wise scholar ear tufts
                val leftTuft = Path().apply {
                    moveTo(cx - orbR * 0.72f, cy - orbR * 0.52f)
                    lineTo(cx - orbR * 0.94f, cy - orbR * 1.12f)
                    lineTo(cx - orbR * 0.28f, cy - orbR * 0.80f)
                    close()
                }
                val rightTuft = Path().apply {
                    moveTo(cx + orbR * 0.72f, cy - orbR * 0.52f)
                    lineTo(cx + orbR * 0.94f, cy - orbR * 1.12f)
                    lineTo(cx + orbR * 0.28f, cy - orbR * 0.80f)
                    close()
                }
                drawPath(leftTuft, brush = Brush.verticalGradient(listOf(accentColor, skinBottom)))
                drawPath(rightTuft, brush = Brush.verticalGradient(listOf(accentColor, skinBottom)))
            }
            "cat_ears" -> {
                // Sleek pointed neko ears with tinted inner ear triangles
                val leftEar = Path().apply {
                    moveTo(cx - orbR * 0.84f, cy - orbR * 0.36f)
                    lineTo(cx - orbR * 0.86f, cy - orbR * 1.18f)
                    lineTo(cx - orbR * 0.24f, cy - orbR * 0.74f)
                    close()
                }
                val rightEar = Path().apply {
                    moveTo(cx + orbR * 0.84f, cy - orbR * 0.36f)
                    lineTo(cx + orbR * 0.86f, cy - orbR * 1.18f)
                    lineTo(cx + orbR * 0.24f, cy - orbR * 0.74f)
                    close()
                }
                drawPath(leftEar, brush = Brush.verticalGradient(listOf(skinTop, skinBottom)))
                drawPath(rightEar, brush = Brush.verticalGradient(listOf(skinTop, skinBottom)))
                val earStroke = Stroke(width = (w * 0.028f).coerceAtLeast(1.1f))
                drawPath(leftEar, color = accentColor.copy(alpha = 0.80f), style = earStroke)
                drawPath(rightEar, color = accentColor.copy(alpha = 0.80f), style = earStroke)
                val leftInner = Path().apply {
                    moveTo(cx - orbR * 0.72f, cy - orbR * 0.50f)
                    lineTo(cx - orbR * 0.75f, cy - orbR * 0.98f)
                    lineTo(cx - orbR * 0.38f, cy - orbR * 0.70f)
                    close()
                }
                val rightInner = Path().apply {
                    moveTo(cx + orbR * 0.72f, cy - orbR * 0.50f)
                    lineTo(cx + orbR * 0.75f, cy - orbR * 0.98f)
                    lineTo(cx + orbR * 0.38f, cy - orbR * 0.70f)
                    close()
                }
                drawPath(leftInner, color = eyeColor.copy(alpha = 0.55f))
                drawPath(rightInner, color = eyeColor.copy(alpha = 0.55f))
            }
            "samurai_helm" -> {
                // Wide kabuto flared side neck-guards behind head
                val leftFlare = Path().apply {
                    moveTo(cx - orbR * 0.90f, cy - orbR * 0.22f)
                    lineTo(cx - orbR * 1.32f, cy + orbR * 0.42f)
                    lineTo(cx - orbR * 1.12f, cy + orbR * 0.68f)
                    lineTo(cx - orbR * 0.76f, cy + orbR * 0.36f)
                    close()
                }
                val rightFlare = Path().apply {
                    moveTo(cx + orbR * 0.90f, cy - orbR * 0.22f)
                    lineTo(cx + orbR * 1.32f, cy + orbR * 0.42f)
                    lineTo(cx + orbR * 1.12f, cy + orbR * 0.68f)
                    lineTo(cx + orbR * 0.76f, cy + orbR * 0.36f)
                    close()
                }
                drawPath(leftFlare, color = visorColor)
                drawPath(rightFlare, color = visorColor)
                drawPath(leftFlare, color = Color(0xFFF59E0B).copy(alpha = 0.75f), style = Stroke(width = (w * 0.024f).coerceAtLeast(1f)))
                drawPath(rightFlare, color = Color(0xFFF59E0B).copy(alpha = 0.75f), style = Stroke(width = (w * 0.024f).coerceAtLeast(1f)))
            }
            "astronaut_helm" -> {
                // Side ear-comm pods & sleek angled comms antenna with glowing beacon
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.88f),
                    topLeft = Offset(cx - orbR * 1.24f, cy - orbR * 0.26f),
                    size = Size(orbR * 0.28f, orbR * 0.56f),
                    cornerRadius = CornerRadius(orbR * 0.14f, orbR * 0.14f)
                )
                drawRoundRect(
                    color = accentColor.copy(alpha = 0.88f),
                    topLeft = Offset(cx + orbR * 0.96f, cy - orbR * 0.26f),
                    size = Size(orbR * 0.28f, orbR * 0.56f),
                    cornerRadius = CornerRadius(orbR * 0.14f, orbR * 0.14f)
                )
                drawLine(
                    color = accentColor,
                    start = Offset(cx + orbR * 0.72f, cy - orbR * 0.66f),
                    end = Offset(cx + orbR * 0.98f, cy - orbR * 1.26f),
                    strokeWidth = (w * 0.032f).coerceAtLeast(1.3f),
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = eyeColor.copy(alpha = 0.35f * glowPulse),
                    radius = (w * 0.09f).coerceAtLeast(3f),
                    center = Offset(cx + orbR * 0.98f, cy - orbR * 1.26f)
                )
                drawCircle(
                    color = eyeColor,
                    radius = (w * 0.048f).coerceAtLeast(1.8f),
                    center = Offset(cx + orbR * 0.98f, cy - orbR * 1.26f)
                )
            }
        }

        val isMinimalOrb = designId == "minimal_orb"
        val headLeft = if (isMinimalOrb) cx - orbR * 0.94f else cx - orbR * 1.02f
        val headTop = if (isMinimalOrb) cy - orbR * 0.94f else cy - orbR * 0.90f
        val headW = if (isMinimalOrb) orbR * 1.88f else orbR * 2.04f
        val headH = if (isMinimalOrb) orbR * 1.88f else orbR * 1.80f
        val headRadius = if (isMinimalOrb) CornerRadius(orbR, orbR) else CornerRadius(orbR * 0.92f, orbR * 0.92f)
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(skinTop, skinBottom)),
            topLeft = Offset(headLeft, headTop),
            size = Size(headW, headH),
            cornerRadius = headRadius
        )
        // Top dome glossy reflection crescent
        drawRoundRect(
            brush = Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.55f), Color.Transparent)),
            topLeft = Offset(headLeft + headW * 0.12f, headTop + headH * 0.05f),
            size = Size(headW * 0.76f, headH * 0.22f),
            cornerRadius = CornerRadius(w * 0.18f, w * 0.18f)
        )
        // Crisp specular rim border
        drawRoundRect(
            brush = Brush.linearGradient(listOf(accentColor.copy(alpha = 0.85f), accentColor.copy(alpha = 0.30f))),
            topLeft = Offset(headLeft, headTop),
            size = Size(headW, headH),
            cornerRadius = headRadius,
            style = Stroke(width = (w * 0.036f).coerceAtLeast(1.4f))
        )

        if (isMinimalOrb) {
            // Sleek meridian orbit halo for Minimal Orb design
            drawOval(
                color = accentColor.copy(alpha = 0.45f),
                topLeft = Offset(cx - orbR * 1.18f, cy - orbR * 0.28f),
                size = Size(orbR * 2.36f, orbR * 0.56f),
                style = Stroke(width = (w * 0.025f).coerceAtLeast(1.1f))
            )
        } else if (designId == "winter_scarf") {
            // Cozy frost beanie cap with warm gold pom-pom
            val capW = headW * 0.78f
            val capH = headH * 0.30f
            val capLeft = cx - capW / 2f
            val capTop = headTop - capH * 0.52f
            drawRoundRect(
                color = Color(0xFF0EA5E9),
                topLeft = Offset(capLeft, capTop),
                size = Size(capW, capH),
                cornerRadius = CornerRadius(capH * 0.55f, capH * 0.55f)
            )
            drawRoundRect(
                color = Color(0xFFE0F2FE),
                topLeft = Offset(capLeft - headW * 0.03f, capTop + capH * 0.62f),
                size = Size(capW + headW * 0.06f, capH * 0.36f),
                cornerRadius = CornerRadius(capH * 0.25f, capH * 0.25f)
            )
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = (w * 0.062f).coerceAtLeast(2.2f),
                center = Offset(cx, capTop - (w * 0.02f))
            )
        } else if (designId == "samurai_helm") {
            // Iconic golden crescent horn crest (kuwagata) + crown jewel
            val crownY = headTop + headH * 0.04f
            val crestLeft = Path().apply {
                moveTo(cx, crownY)
                quadraticTo(cx - headW * 0.24f, crownY - headH * 0.42f, cx - headW * 0.54f, crownY - headH * 0.28f)
                quadraticTo(cx - headW * 0.26f, crownY - headH * 0.16f, cx - headW * 0.06f, crownY + headH * 0.06f)
                close()
            }
            val crestRight = Path().apply {
                moveTo(cx, crownY)
                quadraticTo(cx + headW * 0.24f, crownY - headH * 0.42f, cx + headW * 0.54f, crownY - headH * 0.28f)
                quadraticTo(cx + headW * 0.26f, crownY - headH * 0.16f, cx + headW * 0.06f, crownY + headH * 0.06f)
                close()
            }
            val goldBrush = Brush.linearGradient(listOf(Color(0xFFFDE68A), Color(0xFFF59E0B), Color(0xFFB45309)))
            drawPath(crestLeft, brush = goldBrush)
            drawPath(crestRight, brush = goldBrush)
            drawCircle(
                color = accentColor,
                radius = (w * 0.060f).coerceAtLeast(2f),
                center = Offset(cx, crownY - headH * 0.04f)
            )
            drawCircle(
                color = Color(0xFFFDE68A),
                radius = (w * 0.060f).coerceAtLeast(2f),
                center = Offset(cx, crownY - headH * 0.04f),
                style = Stroke(width = (w * 0.018f).coerceAtLeast(0.8f))
            )
        } else if (designId == "wizard_hat") {
            // Pointed starry scholar mage hat with wide brim & gold ribbon
            val brimY = headTop + headH * 0.10f
            val hatCone = Path().apply {
                moveTo(cx - headW * 0.44f, brimY)
                quadraticTo(cx - headW * 0.06f, headTop - headH * 0.62f, cx + headW * 0.24f, headTop - headH * 0.58f)
                quadraticTo(cx + headW * 0.18f, headTop - headH * 0.26f, cx + headW * 0.44f, brimY)
                close()
            }
            drawPath(
                hatCone,
                brush = Brush.verticalGradient(listOf(Color(0xFF4338CA), Color(0xFF1E1B4B)))
            )
            drawOval(
                color = Color(0xFF312E81),
                topLeft = Offset(cx - headW * 0.62f, brimY - headH * 0.10f),
                size = Size(headW * 1.24f, headH * 0.20f)
            )
            drawOval(
                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                topLeft = Offset(cx - headW * 0.62f, brimY - headH * 0.10f),
                size = Size(headW * 1.24f, headH * 0.20f),
                style = Stroke(width = (w * 0.020f).coerceAtLeast(0.9f))
            )
            drawRoundRect(
                color = Color(0xFFF59E0B),
                topLeft = Offset(cx - headW * 0.34f, brimY - headH * 0.13f),
                size = Size(headW * 0.68f, headH * 0.09f),
                cornerRadius = CornerRadius(4f, 4f)
            )
            // Tiny 4-point star emblem on hat
            val sx = cx - headW * 0.02f
            val sy = headTop - headH * 0.24f
            val sr = (w * 0.068f).coerceAtLeast(2.2f)
            val star = Path().apply {
                moveTo(sx, sy - sr)
                lineTo(sx + sr * 0.28f, sy - sr * 0.28f)
                lineTo(sx + sr, sy)
                lineTo(sx + sr * 0.28f, sy + sr * 0.28f)
                lineTo(sx, sy + sr)
                lineTo(sx - sr * 0.28f, sy + sr * 0.28f)
                lineTo(sx - sr, sy)
                lineTo(sx - sr * 0.28f, sy - sr * 0.28f)
                close()
            }
            drawPath(star, color = Color(0xFFFDE68A))
        }

        // Sleek dark curved visor window centered on breathing orb
        val visorLeft = headLeft + headW * 0.11f
        val visorTop = headTop + headH * 0.22f
        val visorW = headW * 0.78f
        val visorH = headH * 0.56f
        val visorCorner = CornerRadius(visorH * 0.48f, visorH * 0.48f)
        drawRoundRect(
            color = visorColor,
            topLeft = Offset(visorLeft, visorTop),
            size = Size(visorW, visorH),
            cornerRadius = visorCorner
        )
        // Diagonal glass reflection inside visor
        val sheenPath = Path().apply {
            moveTo(visorLeft + visorW * 0.14f, visorTop)
            lineTo(visorLeft + visorW * 0.36f, visorTop)
            lineTo(visorLeft + visorW * 0.12f, visorTop + visorH)
            lineTo(visorLeft + visorW * 0.02f, visorTop + visorH)
            close()
        }
        drawPath(sheenPath, color = Color.White.copy(alpha = 0.09f))

        // Reactive glowing eyes centered inside visor
        val lx = visorLeft + visorW * 0.30f
        val rx = visorLeft + visorW * 0.70f
        val ey = visorTop + visorH * 0.50f
        val exR = w * 0.068f
        val eyR = h * 0.072f

        when (mood) {
            BuddyMood.HAPPY -> {
                // Happy crescent eyes
                val arcStroke = Stroke(width = (w * 0.048f).coerceAtLeast(1.8f), cap = StrokeCap.Round)
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(lx - exR, ey - eyR * 0.55f),
                    size = Size(exR * 2f, eyR * 1.4f),
                    style = arcStroke
                )
                drawArc(
                    color = eyeColor,
                    startAngle = 195f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(rx - exR, ey - eyR * 0.55f),
                    size = Size(exR * 2f, eyR * 1.4f),
                    style = arcStroke
                )
            }
            BuddyMood.FOCUSED -> {
                // Determined glowing visor eyes
                drawCircle(color = eyeColor.copy(alpha = 0.30f * glowPulse), radius = exR * 1.55f, center = Offset(lx, ey))
                drawCircle(color = eyeColor.copy(alpha = 0.30f * glowPulse), radius = exR * 1.55f, center = Offset(rx, ey))
                drawRoundRect(
                    color = eyeColor,
                    topLeft = Offset(lx - exR * 1.15f, ey - eyR * 0.48f),
                    size = Size(exR * 2.3f, eyR * 0.96f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
                drawRoundRect(
                    color = eyeColor,
                    topLeft = Offset(rx - exR * 1.15f, ey - eyR * 0.48f),
                    size = Size(exR * 2.3f, eyR * 0.96f),
                    cornerRadius = CornerRadius(w * 0.04f, w * 0.04f)
                )
            }
            BuddyMood.SLEEPY -> {
                // Calm sleepy half-lid arcs
                val lidStroke = Stroke(width = (w * 0.042f).coerceAtLeast(1.6f), cap = StrokeCap.Round)
                drawArc(
                    color = eyeColor.copy(alpha = 0.80f),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(lx - exR, ey - eyR * 0.40f),
                    size = Size(exR * 2f, eyR * 0.95f),
                    style = lidStroke
                )
                drawArc(
                    color = eyeColor.copy(alpha = 0.80f),
                    startAngle = 15f,
                    sweepAngle = 150f,
                    useCenter = false,
                    topLeft = Offset(rx - exR, ey - eyR * 0.40f),
                    size = Size(exR * 2f, eyR * 0.95f),
                    style = lidStroke
                )
            }
            BuddyMood.IDLE -> {
                // Natural blinking glowing rounded eyes
                val hScaled = (eyR * blinkScaleY).coerceAtLeast(1.2f)
                drawCircle(color = eyeColor.copy(alpha = 0.28f * glowPulse), radius = exR * 1.55f, center = Offset(lx, ey))
                drawCircle(color = eyeColor.copy(alpha = 0.28f * glowPulse), radius = exR * 1.55f, center = Offset(rx, ey))
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(lx - exR, ey - hScaled),
                    size = Size(exR * 2f, hScaled * 2f)
                )
                drawOval(
                    color = eyeColor,
                    topLeft = Offset(rx - exR, ey - hScaled),
                    size = Size(exR * 2f, hScaled * 2f)
                )
                if (blinkScaleY > 0.4f) {
                    drawCircle(color = Color.White, radius = w * 0.020f, center = Offset(lx - exR * 0.3f, ey - hScaled * 0.35f))
                    drawCircle(color = Color.White, radius = w * 0.020f, center = Offset(rx - exR * 0.3f, ey - hScaled * 0.35f))
                }
            }
        }

        // Subtle expressive smile beneath eyes
        if (mood == BuddyMood.HAPPY) {
            drawArc(
                color = smileColor,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.41f, h * 0.59f),
                size = Size(w * 0.18f, h * 0.09f),
                style = Stroke(width = (w * 0.036f).coerceAtLeast(1.3f), cap = StrokeCap.Round)
            )
        } else {
            drawLine(
                color = smileColor.copy(alpha = 0.85f),
                start = Offset(w * 0.44f, h * 0.64f),
                end = Offset(w * 0.56f, h * 0.64f),
                strokeWidth = (w * 0.032f).coerceAtLeast(1.2f),
                cap = StrokeCap.Round
            )
        }

        // Foreground design accents: winter scarf, owl spectacles, astronaut glass dome, or neko whiskers + bell
        when (designId) {
            "winter_scarf" -> {
                val scarfY = headTop + headH * 0.82f
                drawRoundRect(
                    color = Color(0xFF0284C7),
                    topLeft = Offset(headLeft + headW * 0.08f, scarfY),
                    size = Size(headW * 0.84f, headH * 0.20f),
                    cornerRadius = CornerRadius(headH * 0.12f, headH * 0.12f)
                )
                drawRoundRect(
                    color = Color(0xFF0EA5E9),
                    topLeft = Offset(cx + headW * 0.12f, scarfY + headH * 0.08f),
                    size = Size(headW * 0.18f, headH * 0.30f),
                    cornerRadius = CornerRadius(headH * 0.07f, headH * 0.07f)
                )
                drawLine(
                    color = Color(0xFFFDE68A),
                    start = Offset(cx + headW * 0.12f, scarfY + headH * 0.28f),
                    end = Offset(cx + headW * 0.30f, scarfY + headH * 0.28f),
                    strokeWidth = (w * 0.025f).coerceAtLeast(1.1f)
                )
            }
            "academic_owl" -> {
                val gR = exR * 1.65f
                val gStroke = Stroke(width = (w * 0.026f).coerceAtLeast(1.1f))
                drawCircle(color = Color(0xFFFDE68A).copy(alpha = 0.85f), radius = gR, center = Offset(lx, ey), style = gStroke)
                drawCircle(color = Color(0xFFFDE68A).copy(alpha = 0.85f), radius = gR, center = Offset(rx, ey), style = gStroke)
                drawLine(
                    color = Color(0xFFFDE68A).copy(alpha = 0.85f),
                    start = Offset(lx + gR, ey),
                    end = Offset(rx - gR, ey),
                    strokeWidth = (w * 0.024f).coerceAtLeast(1.1f)
                )
            }
            "astronaut_helm" -> {
                // Curved outer transparent helmet bubble & suit collar ring
                drawCircle(
                    color = Color(0xFFBAE6FD).copy(alpha = 0.62f),
                    radius = orbR * 1.12f,
                    center = Offset(cx, cy),
                    style = Stroke(width = (w * 0.030f).coerceAtLeast(1.3f))
                )
                drawArc(
                    color = Color.White.copy(alpha = 0.72f),
                    startAngle = 205f,
                    sweepAngle = 62f,
                    useCenter = false,
                    topLeft = Offset(cx - orbR * 1.02f, cy - orbR * 1.02f),
                    size = Size(orbR * 2.04f, orbR * 2.04f),
                    style = Stroke(width = (w * 0.032f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
                )
                drawRoundRect(
                    color = Color(0xFFE2E8F0),
                    topLeft = Offset(cx - headW * 0.42f, headTop + headH * 0.90f),
                    size = Size(headW * 0.84f, headH * 0.16f),
                    cornerRadius = CornerRadius(headH * 0.08f, headH * 0.08f)
                )
            }
            "cat_ears" -> {
                // Sleek whiskers + golden collar bell beneath chin
                val wsStroke = (w * 0.020f).coerceAtLeast(0.9f)
                val wsColor = accentColor.copy(alpha = 0.75f)
                drawLine(wsColor, Offset(headLeft - w * 0.06f, ey + h * 0.03f), Offset(headLeft + w * 0.08f, ey + h * 0.05f), strokeWidth = wsStroke, cap = StrokeCap.Round)
                drawLine(wsColor, Offset(headLeft - w * 0.05f, ey + h * 0.11f), Offset(headLeft + w * 0.08f, ey + h * 0.09f), strokeWidth = wsStroke, cap = StrokeCap.Round)
                drawLine(wsColor, Offset(headLeft + headW + w * 0.06f, ey + h * 0.03f), Offset(headLeft + headW - w * 0.08f, ey + h * 0.05f), strokeWidth = wsStroke, cap = StrokeCap.Round)
                drawLine(wsColor, Offset(headLeft + headW + w * 0.05f, ey + h * 0.11f), Offset(headLeft + headW - w * 0.08f, ey + h * 0.09f), strokeWidth = wsStroke, cap = StrokeCap.Round)
                // Collar + gold bell
                val collarY = headTop + headH * 0.89f
                drawRoundRect(
                    color = accentColor,
                    topLeft = Offset(cx - headW * 0.34f, collarY),
                    size = Size(headW * 0.68f, headH * 0.12f),
                    cornerRadius = CornerRadius(headH * 0.06f, headH * 0.06f)
                )
                drawCircle(
                    color = Color(0xFFFDE68A),
                    radius = (w * 0.068f).coerceAtLeast(2.2f),
                    center = Offset(cx, collarY + headH * 0.13f)
                )
                drawCircle(
                    color = Color(0xFFB45309),
                    radius = (w * 0.022f).coerceAtLeast(1f),
                    center = Offset(cx, collarY + headH * 0.14f)
                )
            }
        }
    }
}

/**
 * Compact floating chat-style speech bubble anchored right above Study Buddy.
 * Replaces the heavy bottom-sheet drawer with a crisp, friendly original StudyFlow bubble.
 */
@Composable
fun StudyBuddyChatBubble(
    visible: Boolean,
    verticalOffsetDp: Float,
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    streakDays: Int,
    tasks: List<FocusTaskOption>,
    onStartNextTask: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val density = LocalDensity.current
    val offsetPx = with(density) { verticalOffsetDp.dp.toPx() }.roundToInt()

    var tipIndex by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val nextTask = remember(tasks) { tasks.firstOrNull { !it.completed } }
    val remainingMins = (dailyGoalMinutes - todayMinutes).coerceAtLeast(0)

    val tips = remember(streakDays, remainingMins, nextTask?.title, strings.code) {
        buildList {
            if (nextTask != null) {
                add(String.format(strings.buddyBubbleNextTaskFmt, nextTask.title))
            }
            if (streakDays > 0) {
                add(String.format(strings.buddyBubbleStreakFmt, streakDays))
            }
            if (remainingMins > 0) {
                add(String.format(strings.buddyBubbleGoalLeftFmt, remainingMins))
            } else {
                add(strings.buddyBubbleGoalDone)
            }
            add(strings.buddyQuote1)
            add(strings.buddyQuote2)
            add(strings.buddyQuote3)
        }
    }
    val currentTip = tips[tipIndex % tips.size.coerceAtLeast(1)]

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(170)) +
            scaleIn(
                initialScale = 0.84f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.9f, 1f),
                animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMedium)
            ) +
            slideInVertically(initialOffsetY = { it / 4 }),
        exit = fadeOut(tween(120)) +
            scaleOut(
                targetScale = 0.88f,
                transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.9f, 1f)
            ),
        modifier = modifier
            .padding(end = 16.dp, bottom = 160.dp)
            .offset { IntOffset(x = 0, y = offsetPx) }
    ) {
        Column(horizontalAlignment = Alignment.End) {
            Surface(
                shape = RoundedCornerShape(
                    topStart = 18.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 6.dp
                ),
                color = if (colors.isDark) Color(0xF2151F33) else Color(0xFAFFFFFF),
                border = BorderStroke(
                    1.2.dp,
                    if (colors.isDark) colors.accentStart.copy(alpha = 0.45f) else colors.accentStart.copy(alpha = 0.30f)
                ),
                shadowElevation = if (colors.isDark) 10.dp else 14.dp,
                modifier = Modifier.widthIn(min = 210.dp, max = 264.dp)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 11.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = strings.buddyTitle,
                                color = colors.accentStart,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable {
                                    haptics.tick()
                                    onDismiss()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.commonCancel,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }

                    AnimatedContent(
                        targetState = currentTip,
                        transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                        label = "buddyTipText"
                    ) { tip ->
                        Text(
                            text = tip,
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            lineHeight = 16.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.accentStart,
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tap()
                                    onDismiss()
                                    onStartNextTask()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.buddyStudyNextChip,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }

                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.pillBg,
                            border = BorderStroke(1.dp, colors.cardBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.tick()
                                    tipIndex = (tipIndex + 1) % tips.size.coerceAtLeast(1)
                                }
                        ) {
                            Text(
                                text = strings.buddyNextTipChip,
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            // Small speech-bubble tail pointing down-right toward Study Buddy
            Canvas(
                modifier = Modifier
                    .padding(end = 22.dp)
                    .size(width = 14.dp, height = 7.dp)
            ) {
                val p = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(size.width, 0f)
                    lineTo(size.width * 0.72f, size.height)
                    close()
                }
                drawPath(
                    path = p,
                    color = if (colors.isDark) Color(0xF2151F33) else Color(0xFAFFFFFF)
                )
            }
        }
    }
}

/**
 * Sleek Liquid Glass Smart Coach Hub bottom sheet opened when tapping Study Buddy.
 */
@Composable
fun StudyBuddyCoachSheet(
    visible: Boolean,
    skinId: String,
    userLevel: Int,
    rankName: String,
    todayMinutes: Int,
    dailyGoalMinutes: Int,
    streakDays: Int,
    isTimerRunning: Boolean,
    tasks: List<FocusTaskOption>,
    targets: List<PlannerTarget>,
    onStart25mSprint: () -> Unit,
    onReplayTour: () -> Unit,
    onOpenCompete: () -> Unit = {},
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(200)) + slideInVertically(
            initialOffsetY = { it / 2 },
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut(tween(160)) + slideOutVertically(targetOffsetY = { it / 2 })
    ) {
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        val nearestExam = remember(targets) {
            val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val today = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }.timeInMillis
            targets.mapNotNull { t ->
                val ms = runCatching { fmt.parse(t.examDateKey)?.time }.getOrNull() ?: return@mapNotNull null
                val days = ((ms - today) / 86_400_000L).toInt()
                if (days >= 0) t to days else null
            }.minByOrNull { it.second }
        }

        val urgentTask = remember(tasks) {
            tasks.filter { !it.completed }
                .sortedByDescending {
                    when (it.priority) {
                        TaskPriority.HIGH -> 3
                        TaskPriority.MEDIUM -> 2
                        TaskPriority.LOW -> 1
                        TaskPriority.NONE -> 0
                    }
                }
                .firstOrNull()
        }

        val goalProgress = (todayMinutes.toFloat() / dailyGoalMinutes.coerceAtLeast(15).toFloat()).coerceIn(0f, 1f)
        val coachTip = remember(todayMinutes) {
            val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            when {
                todayMinutes >= 120 -> "Strong deep-work block logged. Sip water, relax your shoulders, and take a 5-minute eye break."
                todayMinutes >= 45 -> "Great rhythm so far. Roll your shoulders and follow the 20-20-20 rule on your next break."
                hour >= 22 || hour < 6 -> "Late-night study detected. Keep sessions crisp and protect your sleep for better recall."
                else -> "Hydrate and pick one clear task. A focused 25-minute sprint builds effortless momentum."
            }
        }
        val evolutionLabel = when {
            userLevel >= 6 -> "Radiant Orbit"
            userLevel >= 4 -> "Halo Ring"
            userLevel >= 2 -> "Glow Antenna"
            else -> "Starter Form"
        }

        LiquidModalBackdrop(
            onDismiss = onDismiss,
            modifier = Modifier.fillMaxSize()
        ) {
            GlassCard(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .padding(horizontal = 14.dp, vertical = 14.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(28.dp),
                elevated = true
            ) {
                // Header: Evolved Study Buddy + Level + Close
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(58.dp), contentAlignment = Alignment.Center) {
                            BuddyRobotAvatar(
                                skinId = skinId,
                                level = userLevel,
                                mood = if (isTimerRunning) BuddyMood.FOCUSED else BuddyMood.HAPPY,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column {
                            Text(
                                text = strings.coachHubTitle,
                                color = colors.textPrimary,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Text(
                                text = "Lv $userLevel · $rankName · $evolutionLabel",
                                color = colors.accentStart,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(colors.pillBg)
                            .clickable {
                                haptics.tick()
                                onDismiss()
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = strings.commonClose,
                            tint = colors.textSecondary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Daily Focus Goal Ring + Live Exam Alert Badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        color = colors.pillBg,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(modifier = Modifier.size(46.dp), contentAlignment = Alignment.Center) {
                                Canvas(modifier = Modifier.fillMaxSize()) {
                                    val stroke = 5.dp.toPx()
                                    drawArc(
                                        color = colors.textSecondary.copy(alpha = 0.22f),
                                        startAngle = -90f,
                                        sweepAngle = 360f,
                                        useCenter = false,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                    drawArc(
                                        brush = Brush.sweepGradient(listOf(colors.accentStart, colors.accentMid, colors.accentEnd)),
                                        startAngle = -90f,
                                        sweepAngle = goalProgress * 360f,
                                        useCenter = false,
                                        style = Stroke(stroke, cap = StrokeCap.Round)
                                    )
                                }
                                Text(
                                    text = "${(goalProgress * 100).roundToInt()}%",
                                    color = colors.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                            Column {
                                Text(
                                    text = strings.coachDailyGoal,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = "${todayMinutes}m / ${dailyGoalMinutes}m",
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                if (streakDays > 0) {
                                    Text(
                                        text = "$streakDays-day streak",
                                        color = colors.accentStart,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }

                    // Live Exam Alert Countdown Badge
                    Surface(
                        modifier = Modifier.weight(0.95f),
                        shape = RoundedCornerShape(20.dp),
                        color = if (nearestExam != null) colors.accentStart.copy(alpha = 0.12f) else colors.pillBg,
                        border = BorderStroke(
                            1.dp,
                            if (nearestExam != null) colors.accentStart.copy(alpha = 0.35f) else colors.cardBorder
                        )
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Event,
                                    contentDescription = null,
                                    tint = colors.accentStart,
                                    modifier = Modifier.size(14.dp)
                                )
                                Text(
                                    text = strings.coachExamAlert,
                                    color = colors.accentStart,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            if (nearestExam != null) {
                                Text(
                                    text = nearestExam.first.name,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = if (nearestExam.second == 0) "Today" else "In ${nearestExam.second}d",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            } else {
                                Text(
                                    text = "No exam set",
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Add one in Calendar",
                                    color = colors.textSecondary,
                                    fontSize = 10.5.sp
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Smart Study Next Suggestion
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(11.dp))
                                .background(colors.accentStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (urgentTask != null) Icons.Rounded.TaskAlt else Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.coachStudyNext,
                                color = colors.accentStart,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = urgentTask?.title
                                    ?: nearestExam?.first?.name
                                    ?: "Free 25-minute deep focus session",
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Break & Balance Coach Tip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.success.copy(alpha = if (colors.isDark) 0.14f else 0.09f),
                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.28f))
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SelfImprovement,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(18.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.coachBalanceTip,
                                color = colors.success,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = coachTip,
                                color = colors.textPrimary,
                                fontSize = 11.5.sp,
                                lineHeight = 16.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // 1-Tap "Start 25m Sprint" + Quick "Replay App Tour"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    GradientPillButton(
                        onClick = {
                            haptics.confirm()
                            onDismiss()
                            onStart25mSprint()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PlayArrow,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.coachStartSprint,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.tap()
                                onDismiss()
                                onReplayTour()
                            },
                        shape = RoundedCornerShape(50),
                        color = colors.pillBg,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 13.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Explore,
                                contentDescription = null,
                                tint = colors.textPrimary,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.coachReplayTour,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Quick launcher for Compete / Global Leaderboard & Study Circles
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tap()
                            onDismiss()
                            onOpenCompete()
                        },
                    shape = RoundedCornerShape(50),
                    color = colors.accentStart.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = strings.socialSheetTitle,
                            color = colors.accentStart,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
