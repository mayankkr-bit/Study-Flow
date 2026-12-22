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
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.OndemandVideo
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.AppLanguage
import com.mayank.studyflow.data.AppState
import com.mayank.studyflow.data.BuddyAccessory
import com.mayank.studyflow.data.BuddySkin
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.ThemePalette
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.LocalStudyFlowColors
import com.mayank.studyflow.ui.theme.toFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: AppState,
    onSelectTheme: (ThemePalette) -> Unit,
    onToggleLightMode: (Boolean) -> Unit,
    onSelectClock: (ClockStyle) -> Unit,
    onSelectClockFont: (ClockFont) -> Unit,
    onSelectSkin: (BuddySkin) -> Unit,
    onSelectAccessory: (BuddyAccessory) -> Unit,
    onToggleBuddy: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onPickAmbient: (AmbientSound) -> Unit,
    onPickChime: (ChimeSound) -> Unit,
    onChangeDailyGoal: (Int) -> Unit,
    onBuyStreakFreeze: () -> Unit,
    onWatchRewardedXp: () -> Unit,
    onExportBackup: () -> String,
    onImportBackup: (String) -> Boolean,
    onNotify: (String) -> Unit,
    onReplayGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalStudyFlowColors.current
    val clipboard = LocalClipboardManager.current
    var showImportDialog by remember { mutableStateOf(false) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("More & Settings", color = colors.textPrimary, fontSize = 22.sp, fontWeight = FontWeight.Bold)

        // XP Wallet & Rewarded Ad Boost
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(colors.surface)
                .border(1.dp, colors.accent.copy(alpha = 0.42f), RoundedCornerShape(18.dp))
                .padding(14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("XP Wallet • Level ${state.level}", color = colors.textMuted, fontSize = 11.sp)
                Text("${state.xp} XP", color = colors.accent, fontSize = 24.sp, fontWeight = FontWeight.Bold)
            }
            CornerSpreadPill(
                isPrimary = true,
                onClick = onWatchRewardedXp,
                modifier = Modifier.height(40.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.OndemandVideo, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("+100 XP", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        // Themes & Background Gradients
        SectionCard("Themes & Background Gradients") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePalette.entries.forEach { theme ->
                    val unlocked = state.hasUnlocked("theme_${theme.id}", theme.xpCost)
                    val active = state.themePalette == theme
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { onSelectTheme(theme) },
                        modifier = Modifier.height(36.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(12.dp).clip(CircleShape).background(theme.accent))
                            Text(
                                if (unlocked) theme.label else "${theme.label} (${theme.xpCost} XP)",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                            if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = colors.textMuted, modifier = Modifier.size(12.dp))
                        }
                    }
                }
            }
            Spacer(Modifier.height(4.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Light Mode (high-contrast)", color = colors.textPrimary, fontSize = 13.sp)
                Switch(checked = state.lightMode, onCheckedChange = onToggleLightMode, colors = SwitchDefaults.colors(checkedTrackColor = colors.accent))
            }
        }

        // Clock Styles (all 6)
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

        // Clock Fonts (all 5)
        SectionCard("Clock Fonts") {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ClockFont.entries.forEach { font ->
                    val active = state.clockFont == font
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { onSelectClockFont(font) },
                        modifier = Modifier.height(42.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                "25:00",
                                fontFamily = font.toFontFamily(),
                                fontWeight = FontWeight.Bold,
                                color = colors.accent,
                                fontSize = 13.sp
                            )
                            Text(
                                font.label,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium
                            )
                        }
                    }
                }
            }
        }

        // XP Shop: Study Buddy Skins, Accessories & Streak Freeze
        SectionCard("XP Shop — Study Buddy") {
            Text("Robot Skins", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BuddySkin.entries.forEach { skin ->
                    val unlocked = state.hasUnlocked("skin_${skin.id}", skin.xpCost)
                    val active = state.buddySkin == skin
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { onSelectSkin(skin) },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(skin.bodyColor))
                            Text(
                                if (unlocked) skin.label else "${skin.label} (${skin.xpCost})",
                                color = colors.textPrimary,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Text("Buddy Accessories", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                BuddyAccessory.entries.forEach { acc ->
                    val unlocked = state.hasUnlocked("acc_${acc.id}", acc.xpCost)
                    val active = state.buddyAccessory == acc
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { onSelectAccessory(acc) },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 11.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Text(acc.emoji, fontSize = 13.sp)
                            Text(
                                if (unlocked) acc.label else "${acc.label} (${acc.xpCost})",
                                color = colors.textPrimary,
                                fontSize = 12.sp
                            )
                            if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = colors.textMuted, modifier = Modifier.size(11.dp))
                        }
                    }
                }
            }

            Spacer(Modifier.height(6.dp))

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

        // General Settings (Daily Goal, Buddy, Notifications, Language, Chimes & Ambient preview)
        SectionCard("General & Audio Settings") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("Daily Study Goal", color = colors.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                Text("${state.dailyGoalMinutes} min", color = colors.accent, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
            Slider(
                value = state.dailyGoalMinutes.toFloat(),
                onValueChange = { onChangeDailyGoal((it.toInt() / 15) * 15) },
                valueRange = 30f..480f,
                colors = SliderDefaults.colors(thumbColor = colors.accent, activeTrackColor = colors.accent)
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Floating Study Buddy", color = colors.textPrimary, fontSize = 13.sp)
                Switch(checked = state.buddyVisible, onCheckedChange = onToggleBuddy, colors = SwitchDefaults.colors(checkedTrackColor = colors.accent))
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("Session Notifications", color = colors.textPrimary, fontSize = 13.sp)
                Switch(checked = state.notificationsEnabled, onCheckedChange = onToggleNotifications, colors = SwitchDefaults.colors(checkedTrackColor = colors.accent))
            }

            Text("Session-End Chimes (tap to preview)", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ChimeSound.entries.forEach { chime ->
                    val active = state.chimeSound == chime
                    CornerSpreadPill(
                        isPrimary = active,
                        onClick = {
                            onPickChime(chime)
                            SoundEngine.playChime(chime)
                        },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            "${chime.emoji} ${chime.label}",
                            color = if (active) Color.White else colors.textPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
            }

            Text("Ambient Sounds (tap to preview)", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AmbientSound.entries.forEach { sound ->
                    val active = state.ambientSound == sound
                    CornerSpreadPill(
                        isPrimary = active,
                        onClick = {
                            onPickAmbient(sound)
                            if (state.soundEnabled && sound != AmbientSound.OFF) SoundEngine.startAmbient(sound)
                            else SoundEngine.stopAmbient()
                        },
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(
                            "${sound.emoji} ${sound.label}",
                            color = if (active) Color.White else colors.textPrimary,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
            }

            Text("Language", color = colors.textMuted, fontSize = 11.sp, fontWeight = FontWeight.Medium, modifier = Modifier.padding(top = 8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                AppLanguage.entries.forEach { lang ->
                    val active = state.language == lang
                    CornerSpreadPill(
                        isSelected = active,
                        onClick = { onSelectLanguage(lang) },
                        modifier = Modifier.height(32.dp)
                    ) {
                        Text(
                            lang.label,
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                    }
                }
            }
        }

        // JSON Backup & Restore
        SectionCard("Backup & Restore (JSON)") {
            Text(
                "Export all your subjects, tasks, exams, sessions, XP, and settings as JSON, or paste a backup to restore.",
                color = colors.textMuted,
                fontSize = 11.sp
            )
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CornerSpreadPill(
                    isPrimary = true,
                    onClick = {
                        val json = onExportBackup()
                        clipboard.setText(AnnotatedString(json))
                        onNotify("Backup JSON copied to clipboard!")
                    },
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.ContentCopy, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Text("Copy Backup", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
                CornerSpreadPill(
                    onClick = { showImportDialog = true },
                    modifier = Modifier.weight(1f).height(40.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Restore, null, tint = colors.accent, modifier = Modifier.size(16.dp))
                        Text("Restore JSON", color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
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

        Spacer(Modifier.height(104.dp))
    }

    if (showImportDialog) {
        var rawJson by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showImportDialog = false },
            containerColor = colors.surface,
            title = { Text("Restore JSON Backup", color = colors.textPrimary, fontWeight = FontWeight.Bold) },
            text = {
                OutlinedTextField(
                    value = rawJson,
                    onValueChange = { rawJson = it },
                    placeholder = { Text("Paste StudyFlow backup JSON here...", color = colors.textMuted) },
                    minLines = 4,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth(),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = colors.accent,
                        unfocusedBorderColor = colors.border,
                        focusedTextColor = colors.textPrimary,
                        unfocusedTextColor = colors.textPrimary
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val ok = onImportBackup(rawJson.trim())
                    if (ok) {
                        showImportDialog = false
                        onNotify("Backup restored successfully!")
                    } else {
                        onNotify("Invalid backup JSON — please check and try again.")
                    }
                }) {
                    Text("Restore", color = colors.accent, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportDialog = false }) {
                    Text("Cancel", color = colors.textMuted)
                }
            }
        )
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
