package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme

private data class TourStep(
    val tab: StudyTab,
    val badge: String,
    val title: String,
    val description: String
)

/**
 * Automatic full-page guided feature tour hosted by the redesigned Study Buddy mascot.
 * Automatically navigates tab-by-tab: Timer -> Insights -> Tasks -> Plan -> Calendar -> More.
 * Smooth ~4s progress bar with pause-on-touch and manual Back / Next / Start Studying buttons.
 */
@Composable
fun StudyBuddyTourOverlay(
    visible: Boolean,
    skinId: String,
    userLevel: Int,
    onSelectTab: (StudyTab) -> Unit,
    onFinished: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)) + slideInVertically(
            initialOffsetY = { it / 6 },
            animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow)
        ),
        exit = fadeOut(tween(220)) + slideOutVertically(targetOffsetY = { it / 6 })
    ) {
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        val steps = remember(strings) {
            listOf(
                TourStep(StudyTab.TIMER, "1 / 6 · Focus", strings.tourTimerTitle, strings.tourTimerDesc),
                TourStep(StudyTab.INSIGHTS, "2 / 6 · Growth", strings.tourInsightsTitle, strings.tourInsightsDesc),
                TourStep(StudyTab.TASKS, "3 / 6 · Tasks", strings.tourTasksTitle, strings.tourTasksDesc),
                TourStep(StudyTab.PLAN, "4 / 6 · Plan", strings.tourPlanTitle, strings.tourPlanDesc),
                TourStep(StudyTab.CALENDAR, "5 / 6 · Exams", strings.tourCalendarTitle, strings.tourCalendarDesc),
                TourStep(StudyTab.MORE, "6 / 6 · Studio", strings.tourMoreTitle, strings.tourMoreDesc)
            )
        }

        var stepIndex by remember(visible) { mutableIntStateOf(0) }
        var isPaused by remember { mutableStateOf(false) }
        val progress = remember { Animatable(0f) }

        val currentStep = steps[stepIndex.coerceIn(0, steps.lastIndex)]
        val isLast = stepIndex >= steps.lastIndex

        LaunchedEffect(visible, stepIndex) {
            if (visible) {
                onSelectTab(currentStep.tab)
                progress.snapTo(0f)
            }
        }

        LaunchedEffect(visible, stepIndex, isPaused) {
            if (!visible || isPaused) return@LaunchedEffect
            val remainingMs = ((1f - progress.value) * 4_000f).toInt().coerceAtLeast(100)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = remainingMs, easing = LinearEasing)
            )
            if (stepIndex < steps.lastIndex) {
                stepIndex += 1
            } else {
                onSelectTab(StudyTab.TIMER)
                onFinished()
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color(0x2804070E), Color(0x6604070E))
                    )
                )
                .pointerInput(Unit) {
                    detectTapGestures(
                        onPress = {
                            isPaused = true
                            tryAwaitRelease()
                            isPaused = false
                        }
                    )
                }
        ) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .widthIn(max = 460.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 18.dp),
                shape = RoundedCornerShape(26.dp),
                color = if (colors.isDark) Color(0xF2121B30) else Color(0xFAFFFFFF),
                border = BorderStroke(1.3.dp, colors.accentStart.copy(alpha = 0.42f)),
                shadowElevation = 14.dp
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    // Auto-advance progress bar (~4s per step, pauses while touching screen)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        steps.indices.forEach { idx ->
                            val fill = when {
                                idx < stepIndex -> 1f
                                idx == stepIndex -> progress.value
                                else -> 0f
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(4.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.pillBg)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(fill.coerceIn(0f, 1f))
                                        .height(4.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(colors.accentStart, colors.accentMid, colors.accentEnd)
                                            )
                                        )
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(modifier = Modifier.size(62.dp), contentAlignment = Alignment.Center) {
                            BuddyRobotAvatar(
                                skinId = skinId,
                                level = userLevel,
                                mood = if (isLast) BuddyMood.HAPPY else BuddyMood.IDLE,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = currentStep.badge,
                                color = colors.accentStart,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = currentStep.title,
                                color = colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = currentStep.description,
                                color = colors.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 17.5.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (stepIndex > 0) {
                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        stepIndex -= 1
                                    },
                                shape = RoundedCornerShape(50),
                                color = colors.pillBg,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Text(
                                    text = strings.tourBack,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.width(4.dp))
                        }

                        GradientPillButton(
                            onClick = {
                                haptics.tap()
                                if (isLast) {
                                    onSelectTab(StudyTab.TIMER)
                                    onFinished()
                                } else {
                                    stepIndex += 1
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = if (isLast) strings.tourStartStudying else strings.commonNext,
                                color = Color.White,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
