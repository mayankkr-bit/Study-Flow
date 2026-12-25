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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.path
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.theme.LiquidGlassDefaults
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.liquidGlassSurface
import com.mayank.studyflow.ui.theme.staticFrostedBlur

/**
 * Custom rounded shield with a clean diagonal slash accent for Focus Blocking.
 */
val FocusBlockShieldIcon: ImageVector by lazy {
    ImageVector.Builder(
        name = "FocusBlockShield",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        // Rounded shield outline
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 2.8f)
            curveTo(14.8f, 4.5f, 17.5f, 5.2f, 19.6f, 5.6f)
            curveTo(19.9f, 5.7f, 20.1f, 5.9f, 20.1f, 6.2f)
            lineTo(20.1f, 11.4f)
            curveTo(20.1f, 16.0f, 16.9f, 19.5f, 12.4f, 21.1f)
            curveTo(12.1f, 21.2f, 11.9f, 21.2f, 11.6f, 21.1f)
            curveTo(7.1f, 19.5f, 3.9f, 16.0f, 3.9f, 11.4f)
            lineTo(3.9f, 6.2f)
            curveTo(3.9f, 5.9f, 4.1f, 5.7f, 4.4f, 5.6f)
            curveTo(6.5f, 5.2f, 9.2f, 4.5f, 12f, 2.8f)
            close()
        }
        // Subtle inner blocking circle
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.7f,
            strokeLineCap = StrokeCap.Round,
            strokeLineJoin = StrokeJoin.Round
        ) {
            moveTo(12f, 8.2f)
            arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 15.8f)
            arcTo(3.8f, 3.8f, 0f, isMoreThanHalf = true, isPositiveArc = true, 12f, 8.2f)
        }
        // Diagonal slash accent
        path(
            stroke = SolidColor(Color.Black),
            strokeLineWidth = 1.9f,
            strokeLineCap = StrokeCap.Round
        ) {
            moveTo(9.4f, 14.6f)
            lineTo(14.6f, 9.4f)
        }
    }.build()
}

private fun StudyTab.icon(): ImageVector = when (this) {
    StudyTab.TIMER -> Icons.Rounded.Schedule
    StudyTab.INSIGHTS -> Icons.Rounded.Insights
    StudyTab.TASKS -> Icons.Rounded.CheckBox
    StudyTab.PLAN -> Icons.Rounded.EventNote
    StudyTab.CALENDAR -> Icons.Rounded.CalendarMonth
    StudyTab.MORE -> Icons.Rounded.GridView
}

private sealed class DockSlot(val key: String) {
    data class Tab(val tab: StudyTab) : DockSlot(tab.key)
    data object Block : DockSlot("block")
}

/**
 * Floating 32dp Liquid Glass 7-slot pill dock (Timer, Insights, Tasks, Plan, Calendar, Block, More):
 * - Static API 31+ RenderEffect frosted blur backing halo (never used on scrolling lists).
 * - Diagonal translucent glass sheen + top-edge gloss + specular rim border.
 * - Spring-animated sliding Liquid Glass active-pill indicator & icon bounce.
 * - Balanced compact spacing so every label stays on a single line even on narrow phones.
 */
@Composable
fun FloatingBottomDock(
    activeTab: StudyTab,
    onSelectTab: (StudyTab) -> Unit,
    isBlockerActive: Boolean = false,
    onOpenBlocker: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val slots = remember {
        listOf(
            DockSlot.Tab(StudyTab.TIMER),
            DockSlot.Tab(StudyTab.INSIGHTS),
            DockSlot.Tab(StudyTab.TASKS),
            DockSlot.Tab(StudyTab.PLAN),
            DockSlot.Tab(StudyTab.CALENDAR),
            DockSlot.Block,
            DockSlot.Tab(StudyTab.MORE)
        )
    }
    val selectedIndex = remember(activeTab, isBlockerActive) {
        if (isBlockerActive) {
            slots.indexOf(DockSlot.Block)
        } else {
            slots.indexOfFirst { it is DockSlot.Tab && it.tab == activeTab }.coerceAtLeast(0)
        }
    }
    val dockShape = remember { RoundedCornerShape(LiquidGlassDefaults.DockCornerRadius) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp, vertical = 10.dp)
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
                .padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            val slotWidth = maxWidth / slots.size
            val indicatorOffsetDp by androidx.compose.animation.core.animateDpAsState(
                targetValue = slotWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.76f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "dockIndicatorOffsetDp"
            )

            // Smoothly gliding Liquid Glass active-pill indicator (spring animateDpAsState)
            Box(
                modifier = Modifier
                    .graphicsLayer { translationX = indicatorOffsetDp.toPx() }
                    .width(slotWidth)
                    .fillMaxHeight()
                    .padding(horizontal = 1.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                colors.accentStart.copy(alpha = if (colors.isDark) 0.36f else 0.22f),
                                colors.accentMid.copy(alpha = if (colors.isDark) 0.22f else 0.12f),
                                colors.accentEnd.copy(alpha = if (colors.isDark) 0.18f else 0.10f)
                            )
                        )
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (colors.isDark) 0.42f else 0.80f),
                                colors.accentStart.copy(alpha = if (colors.isDark) 0.34f else 0.26f)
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
                slots.forEach { slot ->
                    val isSelected = when (slot) {
                        is DockSlot.Tab -> !isBlockerActive && slot.tab == activeTab
                        DockSlot.Block -> isBlockerActive
                    }
                    val iconVector = when (slot) {
                        is DockSlot.Tab -> slot.tab.icon()
                        DockSlot.Block -> FocusBlockShieldIcon
                    }
                    val label = when (slot) {
                        is DockSlot.Tab -> strings.tabLabel(slot.tab)
                        DockSlot.Block -> strings.tabBlock
                    }
                    val tint by animateColorAsState(
                        targetValue = if (isSelected) colors.accentStart else colors.textSecondary,
                        animationSpec = tween(durationMillis = 190),
                        label = "dockTint_${slot.key}"
                    )
                    // Tactile pop bounce (1.0 -> 1.12 -> 1.0) on selection change
                    val iconPop = remember(slot.key) { androidx.compose.animation.core.Animatable(1f) }
                    androidx.compose.runtime.LaunchedEffect(isSelected) {
                        if (isSelected) {
                            iconPop.snapTo(1f)
                            iconPop.animateTo(
                                targetValue = 1.12f,
                                animationSpec = tween(durationMillis = 110)
                            )
                            iconPop.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessMedium
                                )
                            )
                        } else {
                            iconPop.animateTo(0.96f, tween(durationMillis = 140))
                        }
                    }
                    val iconScale = iconPop.value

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
                                when (slot) {
                                    is DockSlot.Tab -> {
                                        if (!isSelected) {
                                            haptics.tick()
                                            onSelectTab(slot.tab)
                                        }
                                    }
                                    DockSlot.Block -> {
                                        haptics.tick()
                                        onOpenBlocker()
                                    }
                                }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = iconVector,
                            contentDescription = label,
                            tint = tint,
                            modifier = Modifier
                                .size(20.dp)
                                .graphicsLayer {
                                    scaleX = iconScale
                                    scaleY = iconScale
                                }
                        )
                        Text(
                            text = label,
                            color = if (isSelected) colors.textPrimary else colors.textSecondary,
                            fontSize = 8.5.sp,
                            letterSpacing = (-0.2).sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Clip,
                            modifier = Modifier.padding(top = 2.dp, start = 1.dp, end = 1.dp)
                        )
                    }
                }
            }
        }
    }
}
