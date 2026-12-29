package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckBox
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.EventNote
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Verified
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudyTab
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.StudyFlowTheme

private fun StudyTab.heroIcon(): ImageVector = when (this) {
    StudyTab.TIMER -> Icons.Rounded.Schedule
    StudyTab.INSIGHTS -> Icons.Rounded.Insights
    StudyTab.TASKS -> Icons.Rounded.CheckBox
    StudyTab.PLAN -> Icons.Rounded.EventNote
    StudyTab.CALENDAR -> Icons.Rounded.CalendarMonth
    StudyTab.BLOCKER -> Icons.Rounded.Shield
    StudyTab.MORE -> Icons.Rounded.GridView
}

private fun StudyTab.plannedHighlights(): List<String> = when (this) {
    StudyTab.TIMER -> listOf("Focus, Timer Mode & Break switchers", "Custom subject chips & crisp dial ring", "Ambient sounds & fullscreen focus mode")
    StudyTab.INSIGHTS -> listOf("Daily, Weekly, Monthly & Yearly charts", "Streak freeze & best time of day", "Shareable weekly report cards")
    StudyTab.TASKS -> listOf("Priority & subject-tagged study tasks", "Estimated duration & quick-add modal", "One-tap load into the Focus Timer")
    StudyTab.PLAN -> listOf("Daily goals & structured time blocks", "Auto-Pomodoro switch (clear of Study Buddy)", "Flexible rest-day schedule chips")
    StudyTab.CALENDAR -> listOf("Live exam countdown cards", "Daily study schedule & history view", "AlarmManager smart daily reminders")
    StudyTab.BLOCKER -> listOf("App & Reels blocking during focus", "Calm Friction 3-second breath screen", "Unlock With Focus earned minutes bank")
    StudyTab.MORE -> listOf("Theme & wallpaper look presets", "Clock styles, XP Shop & Buddy skins", "JSON backup import/export & guide")
}

/**
 * Clean native glass placeholder screen for each of the 6 tabs in this foundation step.
 * Uses generous bottom/end padding so content never collides with the floating dock or Study Buddy.
 */
@Composable
fun PlaceholderTabScreen(
    tab: StudyTab,
    state: StudyFlowUiState,
    onToggleTheme: () -> Unit,
    onToggleBuddyCollapsed: () -> Unit,
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val scrollState = rememberScrollState()

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 156.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Primary tab foundation card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(colors.accentStart, colors.accentEnd)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = tab.heroIcon(),
                        contentDescription = tab.headline,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = tab.headline,
                        color = colors.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.3).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Native Foundation Ready",
                        color = colors.success,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = tab.subtitle,
                color = colors.textSecondary,
                fontSize = 13.5.sp,
                lineHeight = 19.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // Quick status row validating dark & light readability
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StatChip(
                    label = "Today",
                    value = state.formattedTodayShort,
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Streak",
                    value = "${state.streakDays}d",
                    modifier = Modifier.weight(1f)
                )
                StatChip(
                    label = "Level",
                    value = "Lv ${state.rankInfo.level}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Next-step highlights card
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "Planned for ${tab.label}",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                tab.plannedHighlights().forEach { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Verified,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = item,
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp
                        )
                    }
                }
            }
        }

        // Interactive shell verification card (theme & buddy controls + safe clearance)
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            contentPadding = PaddingValues(18.dp)
        ) {
            Text(
                text = "Shell & Theme Controls",
                color = colors.textPrimary,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Reminders preserved: ${state.reminderCount} active · Theme: ${if (state.isDarkTheme) "Midnight Aurora Dark" else "Clean Light Glass"}",
                color = colors.textSecondary,
                fontSize = 12.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                GradientPillButton(
                    onClick = {
                        onToggleTheme()
                        onShowToast(
                            if (state.isDarkTheme) "Switched to Clean Light Glass" else "Switched to Midnight Aurora Dark"
                        )
                    },
                    modifier = Modifier.weight(1f),
                    horizontalPadding = 12.dp,
                    verticalPadding = 10.dp
                ) {
                    Icon(
                        imageVector = if (state.isDarkTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                        contentDescription = null,
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.isDarkTheme) "Light Mode" else "Dark Mode",
                        color = androidx.compose.ui.graphics.Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }

                Surface(
                    onClick = onToggleBuddyCollapsed,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(50),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, colors.cardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SmartToy,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.size(6.dp))
                        Text(
                            text = if (state.buddyCollapsed) "Show Buddy" else "Collapse Buddy",
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (tab == StudyTab.CALENDAR && state.reminderCount > 0) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(22.dp)
                            .clip(CircleShape)
                            .background(colors.success.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.success,
                            modifier = Modifier.size(13.dp)
                        )
                    }
                    Text(
                        text = "Existing scheduled alarms kept intact in SharedPreferences.",
                        color = colors.success,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
    }
}

@Composable
private fun StatChip(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}
