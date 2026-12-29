package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.liquidGlassSurface
import com.mayank.studyflow.ui.theme.liquidPressClickable
import java.util.Calendar

@Composable
fun SharedTopHeader(
    state: StudyFlowUiState,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenCompete: () -> Unit = {},
    onOpenBlocker: () -> Unit = {},
    onOpenBadges: () -> Unit = {},
    onOpenXpRules: () -> Unit = {},
    unlockedBadgesCount: Int = 0,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val rank = state.rankInfo
    val greeting = remember(strings.code) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        when (hour) {
            in 5..11 -> strings.greetMorning
            in 12..16 -> strings.greetAfternoon
            in 17..21 -> strings.greetEvening
            else -> strings.greetNight
        }
    }
    val dailyXpFraction = (state.dailyXp.toFloat() / state.dailyXpCap.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
    val animatedXpProgressState = animateFloatAsState(
        targetValue = dailyXpFraction,
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "xpProgress"
    )

    // Subtle alive pulse on active flame streak icon (paused in background / Power Saver / zero streak)
    val flameScaleState = if (LocalAnimationsActive.current && state.streakDays > 0) {
        val flamePulseTransition = rememberInfiniteTransition(label = "flamePulse")
        flamePulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 1.12f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse
            ),
            label = "flameScale"
        )
    } else {
        rememberUpdatedState(1f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Row 1: Brand + Today subtitle | Streak + Alerts + Theme + Settings
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StudyFlowLogo(size = 34.dp)
                Column {
                    StudyFlowWordmark(
                        fontSize = 17.sp,
                        studyColor = colors.textPrimary,
                        flowColor = colors.accentStart
                    )
                    Text(
                        text = "$greeting · ${state.formattedTodayShort}",
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        softWrap = false
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                // Realistic flame streak pill
                val streakActive = state.streakDays > 0
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (streakActive) Color(0x28F97316) else colors.pillBg,
                    border = BorderStroke(
                        1.dp,
                        if (streakActive) Color(0x66FB923C) else colors.cardBorder
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                    ) {
                        StreakFlameVector(
                            active = streakActive,
                            size = 14.dp,
                            inactiveTint = colors.textSecondary,
                            modifier = Modifier.graphicsLayer {
                                val s = flameScaleState.value
                                scaleX = s
                                scaleY = s
                            }
                        )
                        Text(
                            text = "${state.streakDays}d",
                            color = if (streakActive) {
                                if (colors.isDark) Color(0xFFFED7AA) else Color(0xFFC2410C)
                            } else {
                                colors.textSecondary
                            },
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }

                // Active Streak Shield badge next to flame (Duolingo-style, up to 2 held)
                val shieldCount = state.insights.streakFreezes.coerceIn(0, 2)
                if (shieldCount > 0) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.18f else 0.14f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.50f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                haptics.tick()
                                onOpenShop()
                            }
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = "Streak Shields: $shieldCount",
                                tint = if (colors.isDark) Color(0xFF7DD3FC) else Color(0xFF0284C7),
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "$shieldCount",
                                color = if (colors.isDark) Color(0xFFBAE6FD) else Color(0xFF0369A1),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                // Badges Showcase Trophy button with subtle unlocked count dot
                Box {
                    HeaderIconButton(
                        icon = Icons.Rounded.MilitaryTech,
                        contentDescription = strings.moreAllBadgesTitle,
                        onClick = {
                            haptics.tick()
                            onOpenBadges()
                        }
                    )
                    if (unlockedBadgesCount > 0) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(colors.accentStart)
                                .drawBehind {
                                    drawCircle(
                                        color = if (colors.isDark) Color(0xFF0B1220) else Color.White,
                                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.4.dp.toPx())
                                    )
                                }
                        )
                    }
                }

                // Study Rooms & Leaderboard quick icon button
                if (!state.personalization.examWeekMinimalMode) {
                    HeaderIconButton(
                        icon = Icons.Rounded.Groups,
                        contentDescription = "Study Rooms",
                        onClick = {
                            haptics.tick()
                            onOpenCompete()
                        }
                    )
                }

                // Light/Dark Theme toggle button
                HeaderIconButton(
                    icon = if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (state.isDarkTheme) strings.headerLightMode else strings.headerDarkMode,
                    onClick = {
                        haptics.tick()
                        onToggleTheme()
                    }
                )

                // Settings gear button (navigates to More tab)
                HeaderIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = strings.headerSettings,
                    onClick = {
                        haptics.tick()
                        onOpenSettings()
                    }
                )
            }
        }

        // Row 2: Compact Liquid Glass XP Strip (hidden during Exam-Week Minimal Mode)
        if (!state.personalization.examWeekMinimalMode) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .liquidGlassSurface(
                    cornerRadius = 18.dp,
                    elevated = false,
                    accentTint = colors.accentStart
                )
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(10.dp))
                        .clickable {
                            haptics.tap()
                            onOpenXpRules()
                        }
                        .padding(vertical = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${strings.headerLevelShort} ${rank.level} · ${rank.rankName}",
                            color = colors.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                        Text(
                            text = "${state.lifetimeXp} XP · ${strings.headerDaily} ${state.dailyXp}/${state.dailyXpCap}",
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    // Smooth animated XP progress track drawn strictly in draw phase
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                            .drawBehind {
                                val r = CornerRadius(size.height / 2f, size.height / 2f)
                                drawRoundRect(color = colors.pillBg, cornerRadius = r)
                                val fill = animatedXpProgressState.value.coerceIn(0f, 1f)
                                if (fill > 0.005f) {
                                    drawRoundRect(
                                        brush = Brush.linearGradient(
                                            colors = listOf(colors.accentStart, colors.accentEnd),
                                            start = androidx.compose.ui.geometry.Offset.Zero,
                                            end = androidx.compose.ui.geometry.Offset(size.width * fill, size.height)
                                        ),
                                        size = Size(size.width * fill, size.height),
                                        cornerRadius = r
                                    )
                                }
                            }
                    )
                }

                // Compact XP Shop pill button
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptics.tap()
                            onOpenShop()
                        },
                    shape = RoundedCornerShape(50),
                    color = colors.pillActiveBg,
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Storefront,
                            contentDescription = strings.xpShopTitle,
                            tint = colors.accentStart,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.headerShop,
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                        if (state.spendableXp > 0) {
                            Spacer(modifier = Modifier.width(1.dp))
                            Text(
                                text = "${state.spendableXp}",
                                color = colors.textPrimary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
        }
    }
}

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(colors.pillBg)
            .liquidPressClickable(scalePressed = 0.92f, onClick = onClick)
            .drawBehind {
                drawCircle(
                    color = colors.cardBorder,
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.dp.toPx())
                )
            },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = colors.textPrimary,
            modifier = Modifier.size(15.dp)
        )
    }
}
