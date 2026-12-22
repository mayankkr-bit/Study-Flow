package com.mayank.studyflow.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.BuddySkin
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.ThemePalette
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: AppState,
    onSelectTheme: (ThemePalette) -> Unit,
    onToggleLightMode: (Boolean) -> Unit,
    onSelectClock: (ClockStyle) -> Unit,
    onSelectSkin: (BuddySkin) -> Unit,
    onToggleBuddy: (Boolean) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onBuyStreakFreeze: () -> Unit,
    onWatchRewardedXp: () -> Unit,
    onReplayGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Personalize & Shop", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        // XP Wallet & Rewarded Ad Boost
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("XP Wallet • Level ${state.level}", color = colors.textMuted, fontSize = 11.sp)
                Text("${state.xp} XP", color = colors.accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            Button(
                onClick = onWatchRewardedXp,
                shape = RoundedCornerShape(999.dp),
                colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
            ) {
                Icon(Icons.Rounded.OndemandVideo, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("+100 XP", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Daily Goal Slider
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(18.dp))
                .padding(14.dp)
        ) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Daily Study Goal", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                Text("${state.dailyGoalMinutes} min", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = state.dailyGoalMinutes.toFloat(),
                onValueChange = { onChangeDailyGoal((it.toInt() / 15) * 15) },
                valueRange = 30f..480f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Light Mode (high-contrast)", color = colors.textPrimary, fontSize = 13.sp)
                Switch(checked = state.lightMode, onCheckedChange = onToggleLightMode, colors = SwitchDefaults.colors(checkedTrackColor = colors.accent))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Floating Study Buddy", color = colors.textPrimary, fontSize = 13.sp)
                Switch(checked = state.buddyVisible, onCheckedChange = onToggleBuddy, colors = SwitchDefaults.colors(checkedTrackColor = colors.accent))
            }
        }

        // Clock Styles (all 6 styles)
        SectionCard("Clock Styles") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClockStyle.entries.forEach { style ->
                    val unlocked = state.hasUnlocked("clock_${style.id}", style.xpCost)
                    val active = state.clockStyle == style
                    Column(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(if (active) colors.accent.copy(alpha = 0.22f) else colors.surfaceVariant)
                            .border(1.dp, if (active) colors.accent else colors.border, RoundedCornerShape(14.dp))
                            .clickable { onSelectClock(style) }
                            .padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(style.label, color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = colors.textMuted, modifier = Modifier.size(12.dp))
                        }
                        Text(
                            if (unlocked) style.subtitle else "${style.xpCost} XP",
                            color = if (unlocked) colors.textMuted else colors.accent,
                            fontSize = 10.sp
                        )
                    }
                }
            }
        }

        // Themes (Midnight Aurora default)
        SectionCard("Themes") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePalette.entries.forEach { theme ->
                    val unlocked = state.hasUnlocked("theme_${theme.id}", theme.xpCost)
                    val active = state.themePalette == theme
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) theme.accent.copy(alpha = 0.25f) else colors.surfaceVariant)
                            .border(1.dp, if (active) theme.accent else colors.border, RoundedCornerShape(999.dp))
                            .clickable { onSelectTheme(theme) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(theme.accent))
                        Text(
                            if (unlocked) theme.label else "${theme.label} (${theme.xpCost})",
                            color = colors.textPrimary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }

        // Study Buddy Skins & Streak Freeze
        SectionCard("Study Buddy Skins & Items") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                BuddySkin.entries.forEach { skin ->
                    val unlocked = state.hasUnlocked("skin_${skin.id}", skin.xpCost)
                    val active = state.buddySkin == skin
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (active) skin.bodyColor.copy(alpha = 0.25f) else colors.surfaceVariant)
                            .border(1.dp, if (active) skin.bodyColor else colors.border, RoundedCornerShape(999.dp))
                            .clickable { onSelectSkin(skin) }
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Box(Modifier.size(12.dp).clip(CircleShape).background(skin.bodyColor))
                        Text(
                            if (unlocked) skin.label else "${skin.label} (${skin.xpCost})",
                            color = colors.textPrimary,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(colors.surfaceVariant)
                    .clickable { onBuyStreakFreeze() }
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.Shield, null, tint = colors.accentSecondary)
                    Column {
                        Text("Streak Freeze (Owned: ${state.streakFreezes})", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                        Text("Protects your streak on a rest day", color = colors.textMuted, fontSize = 11.sp)
                    }
                }
                Text("200 XP", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Study Buddy Guide Replay
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(colors.surface)
                .border(1.dp, colors.border, RoundedCornerShape(16.dp))
                .clickable { onReplayGuide() }
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = colors.accent)
                Text("Study Buddy All-Features Guide", color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
            }
            Text("Open", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }

        Text(
            text = "StudyFlow Native • v2.0.0 • com.mayank.studyflow",
            color = colors.textMuted,
            fontSize = 11.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(top = 4.dp)
        )

        Spacer(Modifier.height(100.dp))
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val colors = LocalStudyFlowColors.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(colors.surface)
            .border(1.dp, colors.border, RoundedCornerShape(18.dp))
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(title, color = colors.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
        content()
    }
}
