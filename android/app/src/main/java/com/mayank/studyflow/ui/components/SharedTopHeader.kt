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
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.ui.theme.StudyFlowTheme

@Composable
fun SharedTopHeader(
    state: StudyFlowUiState,
    onToggleAlerts: () -> Unit,
    onToggleTheme: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenShop: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val haptic = LocalHapticFeedback.current
    val rank = state.rankInfo
    val animatedXpProgressState = animateFloatAsState(
        targetValue = rank.progressFor(state.lifetimeXp),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "xpProgress"
    )

    // Subtle alive pulse on active flame streak icon (read only inside graphicsLayer)
    val flamePulseTransition = rememberInfiniteTransition(label = "flamePulse")
    val flameScaleState = flamePulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = if (state.streakDays > 0) 1.12f else 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "flameScale"
    )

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
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f, fill = false)
            ) {
                StudyFlowLogo(size = 36.dp)
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = colors.textPrimary, fontWeight = FontWeight.ExtraBold)) {
                                append("Study")
                            }
                            withStyle(SpanStyle(color = colors.accentStart, fontWeight = FontWeight.ExtraBold)) {
                                append("Flow")
                            }
                        },
                        fontSize = 18.sp,
                        letterSpacing = (-0.4).sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Today: ${state.formattedTodayShort}",
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = "Streak",
                            tint = if (streakActive) Color(0xFFFF7A18) else colors.textSecondary,
                            modifier = Modifier
                                .size(15.dp)
                                .graphicsLayer {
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
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Alerts toggle pill
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onToggleAlerts()
                        },
                    shape = RoundedCornerShape(50),
                    color = if (state.alertsEnabled) colors.success.copy(alpha = 0.18f) else colors.pillBg,
                    border = BorderStroke(
                        1.dp,
                        if (state.alertsEnabled) colors.success.copy(alpha = 0.45f) else colors.cardBorder
                    )
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                    ) {
                        Icon(
                            imageVector = if (state.alertsEnabled) {
                                Icons.Rounded.NotificationsActive
                            } else {
                                Icons.Rounded.NotificationsOff
                            },
                            contentDescription = if (state.alertsEnabled) "Alerts on" else "Alerts off",
                            tint = if (state.alertsEnabled) colors.success else colors.textSecondary,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "Alerts",
                            color = if (state.alertsEnabled) colors.success else colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }

                // Light/Dark Theme toggle button
                HeaderIconButton(
                    icon = if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                    contentDescription = if (state.isDarkTheme) "Switch to Light Mode" else "Switch to Dark Mode",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onToggleTheme()
                    }
                )

                // Settings gear button (navigates to More tab)
                HeaderIconButton(
                    icon = Icons.Rounded.Settings,
                    contentDescription = "Settings",
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    }
                )
            }
        }

        // Row 2: Compact XP Strip inside glass pill container
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = colors.cardSurface,
            border = BorderStroke(1.dp, colors.cardBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 9.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Lv ${rank.level} · ${rank.rankName}",
                            color = colors.textPrimary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${state.lifetimeXp} XP  ·  Daily ${state.dailyXp}/${state.dailyXpCap}",
                            color = colors.textSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            maxLines = 1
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
                                        brush = Brush.horizontalGradient(
                                            colors = listOf(colors.accentStart, colors.warning),
                                            endX = size.width * fill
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
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                            contentDescription = "XP Shop",
                            tint = colors.accentStart,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Shop",
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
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

@Composable
private fun HeaderIconButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    contentDescription: String,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(bounded = true, radius = 16.dp),
                onClick = onClick
            ),
        shape = CircleShape,
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = colors.textPrimary,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
