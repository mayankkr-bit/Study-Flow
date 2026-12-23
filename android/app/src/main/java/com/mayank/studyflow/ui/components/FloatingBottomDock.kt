package com.mayank.studyflow.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.theme.LiquidGlassDefaults
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.liquidGlassSurface
import com.mayank.studyflow.ui.theme.staticFrostedBlur

private fun StudyTab.icon(): ImageVector = when (this) {
    StudyTab.TIMER -> Icons.Rounded.Schedule
    StudyTab.INSIGHTS -> Icons.Rounded.Insights
    StudyTab.TASKS -> Icons.Rounded.CheckBox
    StudyTab.PLAN -> Icons.Rounded.EventNote
    StudyTab.CALENDAR -> Icons.Rounded.CalendarMonth
    StudyTab.MORE -> Icons.Rounded.GridView
}

/**
 * Floating 32dp Liquid Glass 6-tab pill dock:
 * - Static API 31+ RenderEffect frosted blur backing halo (never used on scrolling lists).
 * - Diagonal translucent glass sheen + top-edge gloss + specular rim border.
 * - Spring-animated sliding Liquid Glass active-pill indicator & icon bounce.
 */
@Composable
fun FloatingBottomDock(
    activeTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val tabs = StudyTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)
    val dockShape = remember { RoundedCornerShape(LiquidGlassDefaults.DockCornerRadius) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .height(64.dp)
    ) {
        // Static frosted ambient halo strictly behind the floating dock (API 31+ RenderEffect blur)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(dockShape)
                .staticFrostedBlur(14.dp)
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            colors.accentStart.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
                            colors.bgSecondary.copy(alpha = if (colors.isDark) 0.50f else 0.35f),
                            colors.accentEnd.copy(alpha = if (colors.isDark) 0.14f else 0.08f)
                        )
                    )
                )
        )

        // Foreground crisp Liquid Glass dock container
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .clip(dockShape)
                .liquidGlassSurface(
                    cornerRadius = LiquidGlassDefaults.DockCornerRadius,
                    elevated = true,
                    accentTint = colors.accentStart
                )
                .padding(horizontal = 6.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / tabs.size
            val slotWidthPx = with(LocalDensity.current) { slotWidth.toPx() }
            val indicatorXState = animateFloatAsState(
                targetValue = slotWidthPx * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dockIndicatorOffset"
            )

            // Smoothly sliding Liquid Glass active-pill indicator (GPU translationX only)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorXState.value }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 2.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.accentStart.copy(alpha = if (colors.isDark) 0.32f else 0.18f),
                                colors.accentEnd.copy(alpha = if (colors.isDark) 0.18f else 0.09f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.34f else 0.75f),
                                colors.accentStart.copy(alpha = if (colors.isDark) 0.25f else 0.22f)
                            )
                        ),
                        shape = RoundedCornerShape(24.dp)
                    )
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                tabs.forEach { tab ->
                    val isSelected = tab == activeTab
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colors.accentStart else colors.textSecondary,
                        animationSpec = tween(durationMillis = 190),
                        label = "dockTint_${tab.key}"
                    )
                    val iconScale by animateFloatAsState(
                        targetValue = if (isSelected) 1.08f else 0.96f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium
                        ),
                        label = "dockIconScale_${tab.key}"
                    )

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = androidx.compose.material3.ripple(
                                    bounded = true,
                                    color = colors.accentStart.copy(alpha = 0.22f)
                                )
                            ) {
                                if (!isSelected) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = tab.icon(),
                            contentDescription = strings.tabLabel(tab),
                            tint = tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = strings.tabLabel(tab),
                            color = if (isSelected) colors.textPrimary else colors.textSecondary,
                            fontSize = 9.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(top = 2.dp)
                        )
                    }
                }
            }
        }
    }
}
