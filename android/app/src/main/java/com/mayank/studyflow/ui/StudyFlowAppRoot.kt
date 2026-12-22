package com.mayank.studyflow.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.components.FloatingBottomDock
import com.mayank.studyflow.ui.components.SharedTopHeader
import com.mayank.studyflow.ui.components.SplashScreen
import com.mayank.studyflow.ui.components.StudyBuddyOverlay
import com.mayank.studyflow.ui.screens.PlaceholderTabScreen
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.delay

/**
 * Root Compose shell for StudyFlow (100% pure Kotlin + Jetpack Compose, NO WebView).
 *
 * Vertical layout contract:
 *  - Top `Modifier.weight(1f)`: Aurora backdrop, SharedTopHeader, AnimatedContent 6 tabs,
 *    FloatingBottomDock, StudyBuddyOverlay (anchored bottom-right above dock).
 *  - Bottom `Modifier.fillMaxWidth().navigationBarsPadding()`: Native AdMob Adaptive Banner
 *    placed strictly BELOW the dock so it NEVER overlaps any button or navigation item.
 */
@Composable
fun StudyFlowAppRoot(
    state: StudyFlowUiState,
    showSplash: Boolean,
    onSplashFinished: () -> Unit,
    onSelectTab: (StudyTab) -> Unit,
    onToggleAlerts: () -> Unit,
    onToggleTheme: () -> Unit,
    onToggleBuddyCollapsed: () -> Unit,
    onSetBuddyBubbleOpen: (Boolean) -> Unit,
    onBuddyOffsetChange: (Float, Boolean) -> Unit,
    bannerContent: @Composable () -> Unit
) {
    StudyFlowTheme(isDarkTheme = state.isDarkTheme) {
        val colors = StudyFlowTheme.colors
        var shopOpen by remember { mutableStateOf(false) }
        var toastMessage by remember { mutableStateOf<String?>(null) }

        LaunchedEffect(toastMessage) {
            if (toastMessage != null) {
                delay(2_400L)
                toastMessage = null
            }
        }

        // Back-button priority: Splash (consume) -> Shop sheet -> Buddy bubble -> Non-Timer tab -> Exit
        BackHandler(enabled = showSplash || shopOpen || state.buddyBubbleOpen || state.activeTab != StudyTab.TIMER) {
            when {
                showSplash -> onSplashFinished()
                shopOpen -> shopOpen = false
                state.buddyBubbleOpen -> onSetBuddyBubbleOpen(false)
                state.activeTab != StudyTab.TIMER -> onSelectTab(StudyTab.TIMER)
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.bgPrimary)
        ) {
            // Strict vertical Column separating main UI/dock from bottom AdMob Adaptive Banner
            Column(modifier = Modifier.fillMaxSize()) {
                // Upper weighted area containing backdrop, header, active tab, floating dock, and Study Buddy
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    AuroraBackdrop(modifier = Modifier.fillMaxSize())

                    Column(modifier = Modifier.fillMaxSize()) {
                        SharedTopHeader(
                            state = state,
                            onToggleAlerts = onToggleAlerts,
                            onToggleTheme = onToggleTheme,
                            onOpenSettings = { onSelectTab(StudyTab.MORE) },
                            onOpenShop = { shopOpen = true }
                        )

                        AnimatedContent(
                            targetState = state.activeTab,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            transitionSpec = {
                                val tabs = StudyTab.entries
                                val forward = tabs.indexOf(targetState) >= tabs.indexOf(initialState)
                                val shift = if (forward) 1 else -1
                                (slideInHorizontally(
                                    animationSpec = tween(240, easing = FastOutSlowInEasing),
                                    initialOffsetX = { fullWidth -> shift * (fullWidth / 10) }
                                ) + fadeIn(tween(240, easing = FastOutSlowInEasing))) togetherWith
                                    (slideOutHorizontally(
                                        animationSpec = tween(200, easing = FastOutSlowInEasing),
                                        targetOffsetX = { fullWidth -> -shift * (fullWidth / 12) }
                                    ) + fadeOut(tween(180, easing = FastOutSlowInEasing)))
                            },
                            label = "tabTransition"
                        ) { targetTab ->
                            PlaceholderTabScreen(
                                tab = targetTab,
                                state = state,
                                onToggleTheme = onToggleTheme,
                                onToggleBuddyCollapsed = onToggleBuddyCollapsed,
                                onShowToast = { toastMessage = it }
                            )
                        }
                    }

                    // Collapsible Study Buddy anchored cleanly above the floating dock
                    StudyBuddyOverlay(
                        activeTab = state.activeTab,
                        isCollapsed = state.buddyCollapsed,
                        isBubbleOpen = state.buddyBubbleOpen,
                        verticalOffsetDp = state.buddyVerticalOffsetDp,
                        todayMinutes = state.todayMinutes,
                        streakDays = state.streakDays,
                        onToggleCollapsed = onToggleBuddyCollapsed,
                        onToggleBubble = onSetBuddyBubbleOpen,
                        onVerticalOffsetChange = onBuddyOffsetChange,
                        modifier = Modifier.align(Alignment.BottomEnd)
                    )

                    // Floating 6-tab pill dock inside the weighted area (never under AdMob banner)
                    FloatingBottomDock(
                        activeTab = state.activeTab,
                        onSelectTab = onSelectTab,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )

                    // Subtle inline toast pill above the dock
                    androidx.compose.animation.AnimatedVisibility(
                        visible = toastMessage != null,
                        enter = fadeIn(tween(160)),
                        exit = fadeOut(tween(180)),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = 86.dp, start = 24.dp, end = 24.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardSurfaceElevated,
                            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f)),
                            shadowElevation = 6.dp
                        ) {
                            Text(
                                text = toastMessage.orEmpty(),
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                            )
                        }
                    }

                    // Compact XP Shop preview modal sheet
                    androidx.compose.animation.AnimatedVisibility(
                        visible = shopOpen,
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(160)),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.55f))
                                .clickable { shopOpen = false },
                            contentAlignment = Alignment.Center
                        ) {
                            GlassCard(
                                modifier = Modifier
                                    .widthIn(max = 340.dp)
                                    .padding(horizontal = 20.dp)
                                    .clickable(enabled = false) {},
                                shape = RoundedCornerShape(24.dp),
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
                                        Icon(
                                            imageVector = Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(20.dp)
                                        )
                                        Text(
                                            text = "XP Shop",
                                            color = colors.textPrimary,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.pillBg)
                                            .clickable { shopOpen = false },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Close Shop",
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "Balance: ${state.spendableXp} XP",
                                    color = colors.warning,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Themes, clock styles, streak freezes, and Study Buddy skins connect to your live Rewarded Ad unit in the upcoming More & Shop step.",
                                    color = colors.textSecondary,
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                GradientPillButton(
                                    onClick = { shopOpen = false },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = "Got it",
                                        color = Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Bottom area strictly BELOW the dock hosting the native AdMob Adaptive Banner
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.bannerBg)
                        .navigationBarsPadding(),
                    contentAlignment = Alignment.Center
                ) {
                    bannerContent()
                }
            }

            // Full-screen video splash (or animated StudyFlow logo fallback) on cold launch
            SplashScreen(
                visible = showSplash,
                onFinished = onSplashFinished
            )
        }
    }
}
