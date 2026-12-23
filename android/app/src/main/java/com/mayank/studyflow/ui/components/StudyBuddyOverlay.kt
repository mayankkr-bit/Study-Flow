package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.liquidGlassSurface
import kotlinx.coroutines.delay
import kotlin.math.roundToInt

/**
 * Anchored bottom-right Study Buddy overlay sitting cleanly ABOVE the floating dock.
 * - Collapses smoothly into a compact 36dp pill so it never blocks controls.
 * - Supports vertical dragging along the right edge (clamped & persisted).
 * - Displays its speech bubble cleanly above the robot inside screen bounds with a dismiss × button.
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
    skinId: String = "classic"
) {
    val colors = StudyFlowTheme.colors
    val skin = remember(skinId) { PersonalizationCatalog.buddySkinById(skinId) }
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val latestOffsetDp by rememberUpdatedState(verticalOffsetDp)

    val tipMessage = remember(activeTab, todayMinutes, streakDays) {
        when (activeTab) {
            StudyTab.TIMER -> if (todayMinutes > 0) {
                "Nice momentum: ${todayMinutes}m logged today. Keep your rhythm steady."
            } else {
                "Ready when you are. Drag me along the edge or collapse me anytime."
            }
            StudyTab.INSIGHTS -> if (streakDays > 0) {
                "Your ${streakDays}-day streak is live. Check your Focus Score and report card."
            } else {
                "Log your first focus session to unlock heatmaps and weekly report cards."
            }
            StudyTab.TASKS -> "Keep tasks small and clear so each fits inside a single focus block."
            StudyTab.PLAN -> "I stay tucked at bottom-right so Auto-Pomodoro and rest days stay clear."
            StudyTab.CALENDAR -> "Exam countdowns and smart reminders stay fully visible above the dock."
            StudyTab.MORE -> "Try new Complete Looks, wallpapers, and Study Buddy skins in Appearance."
        }
    }

    val floatTransition = rememberInfiniteTransition(label = "buddyFloat")
    val idleFloatY = floatTransition.animateFloat(
        initialValue = -3f,
        targetValue = 3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "buddyFloatY"
    )

    // Auto-dismiss speech bubble cleanly after 6 seconds so it never stays stuck on screen
    LaunchedEffect(isBubbleOpen, activeTab) {
        if (isBubbleOpen) {
            delay(6_000L)
            onToggleBubble(false)
        }
    }

    val happyBounce by animateFloatAsState(
        targetValue = if (isBubbleOpen && !isCollapsed) 1.09f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "buddyHappyBounce"
    )

    val offsetPx = with(density) { verticalOffsetDp.dp.toPx() }.roundToInt()

    Column(
        modifier = modifier
            .padding(end = 14.dp, bottom = 92.dp, start = 16.dp)
            .offset { IntOffset(x = 0, y = offsetPx) }
            .graphicsLayer { translationY = idleFloatY.value.dp.toPx() },
        horizontalAlignment = Alignment.End
    ) {
        // Bounded speech bubble strictly above the buddy with smooth scale + fade animation
        AnimatedVisibility(
            visible = isBubbleOpen && !isCollapsed,
            enter = fadeIn(tween(180)) + scaleIn(
                initialScale = 0.82f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = tween(220, easing = FastOutSlowInEasing)
            ),
            exit = fadeOut(tween(140)) + scaleOut(
                targetScale = 0.86f,
                transformOrigin = TransformOrigin(0.92f, 1f),
                animationSpec = tween(160, easing = FastOutSlowInEasing)
            )
        ) {
            Box(
                modifier = Modifier
                    .padding(bottom = 8.dp)
                    .widthIn(min = 180.dp, max = 256.dp)
                    .clip(RoundedCornerShape(18.dp, 18.dp, 6.dp, 18.dp))
                    .liquidGlassSurface(
                        cornerRadius = 18.dp,
                        elevated = true,
                        accentTint = colors.accentStart
                    )
            ) {
                Column(
                    modifier = Modifier.padding(start = 14.dp, end = 10.dp, top = 10.dp, bottom = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Study Buddy",
                            color = colors.accentStart,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleBubble(false)
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Dismiss tip",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(13.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = tipMessage,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        lineHeight = 17.sp
                    )
                }
            }
        }

        // Draggable Buddy / Compact 36dp Collapsed Pill
        Box(
            modifier = Modifier.pointerInput(density) {
                var runningOffsetDp = 0f
                detectVerticalDragGestures(
                    onDragStart = {
                        runningOffsetDp = latestOffsetDp
                    },
                    onDragEnd = {
                        onVerticalOffsetChange(runningOffsetDp, true)
                    },
                    onDragCancel = {
                        onVerticalOffsetChange(runningOffsetDp, true)
                    },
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
                    (fadeIn(tween(180)) + scaleIn(initialScale = 0.85f, animationSpec = tween(200))) togetherWith
                        (fadeOut(tween(140)) + scaleOut(targetScale = 0.85f, animationSpec = tween(160)))
                },
                label = "buddyCollapse"
            ) { collapsed ->
                if (collapsed) {
                    // Compact 36dp pill when collapsed
                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .clickable {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleCollapsed()
                            },
                        shape = CircleShape,
                        color = colors.cardSurfaceElevated,
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f)),
                        shadowElevation = 6.dp
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.SmartToy,
                                contentDescription = "Expand Study Buddy",
                                tint = colors.accentStart,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                } else {
                    // Full Buddy chip with robot avatar + quick collapse button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                    contentDescription = "Collapse Study Buddy",
                                    tint = colors.textSecondary,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .size(48.dp)
                                .graphicsLayer {
                                    scaleX = happyBounce
                                    scaleY = happyBounce
                                }
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = androidx.compose.material3.ripple(bounded = true, radius = 24.dp)
                                ) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleBubble(!isBubbleOpen)
                                },
                            shape = CircleShape,
                            color = if (colors.isDark) Color(0xE8161E34) else Color(0xF5FFFFFF),
                            border = BorderStroke(1.5.dp, colors.accentStart.copy(alpha = 0.55f)),
                            shadowElevation = 8.dp
                        ) {
                            BuddyRobotAvatar(
                                skinId = skin.id,
                                isExcited = isBubbleOpen,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun BuddyRobotAvatar(
    skinId: String = "classic",
    modifier: Modifier = Modifier,
    isExcited: Boolean = false
) {
    val skin = remember(skinId) { PersonalizationCatalog.buddySkinById(skinId) }
    val skinAccent = Color(skin.accentHex)
    val skinEye = Color(skin.eyeHex)
    val skinSmile = Color(skin.smileHex)
    val skinTop = Color(skin.chassisTopHex)
    val skinBottom = Color(skin.chassisBottomHex)
    val blinkTransition = rememberInfiniteTransition(label = "buddyBlink")
    val eyeScaleYState = blinkTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 190, delayMillis = 2_800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "eyeBlink"
    )

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val cx = w / 2f

        // Antenna
        drawLine(
            color = skinAccent,
            start = Offset(cx, h * 0.24f),
            end = Offset(cx, h * 0.08f),
            strokeWidth = w * 0.07f,
            cap = StrokeCap.Round
        )
        drawCircle(
            color = skinAccent,
            radius = w * 0.08f,
            center = Offset(cx, h * 0.08f)
        )

        // Head rounded shell
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(skinTop, skinBottom)
            ),
            topLeft = Offset(w * 0.14f, h * 0.25f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.20f, w * 0.20f)
        )
        drawRoundRect(
            color = skinAccent.copy(alpha = 0.85f),
            topLeft = Offset(w * 0.14f, h * 0.25f),
            size = Size(w * 0.72f, h * 0.56f),
            cornerRadius = CornerRadius(w * 0.20f, w * 0.20f),
            style = Stroke(width = w * 0.05f)
        )

        // Glowing eyes (happy curved squint when bubble opens, smooth blink when idle)
        val eyeRadiusX = w * 0.09f
        val eyeY = h * 0.49f
        if (isExcited) {
            drawArc(
                color = skinEye,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.34f - eyeRadiusX, eyeY - eyeRadiusX * 0.7f),
                size = Size(eyeRadiusX * 2f, eyeRadiusX * 1.6f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
            )
            drawArc(
                color = skinEye,
                startAngle = 200f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.66f - eyeRadiusX, eyeY - eyeRadiusX * 0.7f),
                size = Size(eyeRadiusX * 2f, eyeRadiusX * 1.6f),
                style = Stroke(width = w * 0.06f, cap = StrokeCap.Round)
            )
        } else {
            val eyeRadiusY = (h * 0.09f * eyeScaleYState.value).coerceAtLeast(1.5f)
            drawOval(
                color = skinEye,
                topLeft = Offset(w * 0.34f - eyeRadiusX, eyeY - eyeRadiusY),
                size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
            )
            drawOval(
                color = skinEye,
                topLeft = Offset(w * 0.66f - eyeRadiusX, eyeY - eyeRadiusY),
                size = Size(eyeRadiusX * 2f, eyeRadiusY * 2f)
            )
        }

        // Smile bar / happy smile arc
        if (isExcited) {
            drawArc(
                color = skinSmile,
                startAngle = 15f,
                sweepAngle = 150f,
                useCenter = false,
                topLeft = Offset(w * 0.36f, h * 0.57f),
                size = Size(w * 0.28f, h * 0.14f),
                style = Stroke(width = w * 0.055f, cap = StrokeCap.Round)
            )
        } else {
            drawLine(
                color = skinSmile,
                start = Offset(w * 0.39f, h * 0.66f),
                end = Offset(w * 0.61f, h * 0.66f),
                strokeWidth = w * 0.055f,
                cap = StrokeCap.Round
            )
        }
    }
}
