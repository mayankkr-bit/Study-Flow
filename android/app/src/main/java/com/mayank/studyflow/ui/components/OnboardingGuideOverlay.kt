package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LiquidModalBackdrop
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.launch

private data class GuideSlide(
    val icon: ImageVector,
    val title: String,
    val subtitle: String,
    val accentHex: Long
)

private val GUIDE_SLIDES = listOf(
    GuideSlide(
        icon = Icons.Rounded.Timer,
        title = "Focus Without Friction",
        subtitle = "Drag the dial ring smoothly from 1 to 180 minutes, pick 9 clock styles, 6 fonts, and offline ambient sounds.",
        accentHex = 0xFFF43F5EL
    ),
    GuideSlide(
        icon = Icons.Rounded.Insights,
        title = "Track Momentum & Plan",
        subtitle = "See Focus Score, 90-day heatmaps, exam countdowns, adaptive daily blocks, and share 1080×1350 PNG report cards.",
        accentHex = 0xFF38BDF8L
    ),
    GuideSlide(
        icon = Icons.Rounded.AutoAwesome,
        title = "Customize & Level Up",
        subtitle = "Earn XP from focus sessions, tasks & quests. Unlock 18 badges, Study Buddy skins, streak freezes, and 20 looks.",
        accentHex = 0xFF34D399L
    )
)

/**
 * Sleek 3-frame animated onboarding carousel shown once on first launch
 * and replayable anytime via "All-Features Guide" in the More tab.
 */
@Composable
fun OnboardingGuideOverlay(
    visible: Boolean,
    onDismiss: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            slideInVertically(
                initialOffsetY = { it / 12 },
                animationSpec = spring(
                    dampingRatio = 0.82f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            slideOutVertically(
                targetOffsetY = { it / 14 },
                animationSpec = tween(180)
            )
    ) {
        val colors = StudyFlowTheme.colors
        val pagerState = rememberPagerState(pageCount = { GUIDE_SLIDES.size })
        val scope = rememberCoroutineScope()
        val isLast = pagerState.currentPage == GUIDE_SLIDES.lastIndex

        LiquidModalBackdrop(
            onDismiss = {},
            modifier = Modifier.fillMaxSize()
        ) {
            GlassCard(
                modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = 22.dp)
                    .widthIn(max = 380.dp),
                shape = RoundedCornerShape(28.dp),
                elevated = true
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudyFlowLogo(size = 26.dp)
                        StudyFlowWordmark(
                            fontSize = 15.sp,
                            studyColor = colors.textPrimary,
                            flowColor = colors.accentStart
                        )
                    }
                    Text(
                        text = "Skip",
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable { onDismiss() }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val slide = GUIDE_SLIDES[page]
                    val accent = Color(slide.accentHex)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(76.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.25f), accent.copy(alpha = 0.08f))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = accent.copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                            ) {
                                Box(modifier = Modifier.size(54.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = slide.icon,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(28.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(18.dp))
                        Text(
                            text = slide.title,
                            color = colors.textPrimary,
                            fontSize = 19.sp,
                            fontWeight = FontWeight.ExtraBold,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = slide.subtitle,
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 19.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Page indicator dots
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(GUIDE_SLIDES.size) { idx ->
                        val active = idx == pagerState.currentPage
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 3.dp)
                                .height(7.dp)
                                .width(if (active) 22.dp else 7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(if (active) colors.accentStart else colors.pillBg)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                GradientPillButton(
                    onClick = {
                        if (isLast) {
                            onDismiss()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (isLast) "Start Focusing" else "Next",
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
