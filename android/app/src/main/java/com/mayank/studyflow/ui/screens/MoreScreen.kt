package com.mayank.studyflow.ui.screens

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.mayank.studyflow.audio.SoundEngine
import com.mayank.studyflow.data.AccentTheme
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.AppLanguage
import com.mayank.studyflow.data.BadgeDef
import com.mayank.studyflow.data.BuddySkin
import com.mayank.studyflow.data.COMPLETE_LOOKS
import com.mayank.studyflow.data.ChimeSound
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.CompleteLook
import com.mayank.studyflow.data.MoreSubTab
import com.mayank.studyflow.data.QuestDef
import com.mayank.studyflow.data.StudyFlowRepository
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.StudyFont
import com.mayank.studyflow.data.SurfacePalette
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.WallpaperId
import com.mayank.studyflow.data.XpConfig
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.data.formatIsoDate
import com.mayank.studyflow.data.formatTimeDisplay
import com.mayank.studyflow.ui.components.ClockDial
import com.mayank.studyflow.ui.components.ReportCardExporter
import com.mayank.studyflow.ui.theme.CornerSpreadPill
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import com.mayank.studyflow.ui.theme.WallpaperPreviewThumb
import com.mayank.studyflow.ui.theme.fontFamilyFor
import java.util.Calendar
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: StudyFlowState,
    initialSubTab: MoreSubTab,
    navVersion: Long = 0L,
    notificationsGranted: Boolean,
    onScrollingChanged: (Boolean) -> Unit,
    onClaimDailyQuest: (QuestDef) -> Unit,
    onClaimWeeklyQuest: (QuestDef) -> Unit,
    onToggleDarkMode: (Boolean) -> Unit,
    onApplyLook: (CompleteLook) -> Unit,
    onSelectPalette: (SurfacePalette) -> Unit,
    onSelectAccent: (AccentTheme) -> Unit,
    onSelectFont: (StudyFont) -> Unit,
    onSelectClock: (ClockStyle) -> Unit,
    onSelectWallpaper: (WallpaperId) -> Unit,
    onSelectAmbient: (AmbientSound) -> Unit,
    onChangeVolume: (Float) -> Unit,
    onSelectBuddySkin: (BuddySkin) -> Unit,
    onToggleBuddy: (Boolean) -> Unit,
    onUnlockItem: (key: String, cost: Int) -> Boolean,
    onRedeemCode: (String) -> StudyFlowRepository.RedeemResult,
    onWatchAdForXp: () -> Unit,
    onAddReminder: (String, String) -> Unit,
    onToggleReminder: (String) -> Unit,
    onDeleteReminder: (String) -> Unit,
    onTestAlert: () -> Unit,
    onRequestAlerts: () -> Unit,
    onSelectLanguage: (AppLanguage) -> Unit,
    onToggle24Hour: (Boolean) -> Unit,
    onToggleNotifications: (Boolean) -> Unit,
    onToggleChime: (Boolean) -> Unit,
    onSelectChime: (ChimeSound) -> Unit,
    onToggleClockTilt: (Boolean) -> Unit,
    onToggleAutoPomodoro: (Boolean) -> Unit,
    onSetBreakMinutes: (Int) -> Unit,
    onSetDailyGoalMinutes: (Int) -> Unit,
    onExportJson: () -> String,
    onImportJson: (String) -> Boolean,
    onResetAllData: () -> Unit,
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val ctx = LocalContext.current
    val scroll = rememberScrollState()
    LaunchedEffect(scroll.isScrollInProgress) { onScrollingChanged(scroll.isScrollInProgress) }

    var subTab by remember(initialSubTab, navVersion) { mutableStateOf(initialSubTab) }
    var selectedBadge by remember { mutableStateOf<BadgeDef?>(null) }
    var showImportDialog by remember { mutableStateOf(false) }
    var showAddReminder by remember { mutableStateOf(false) }
    var confirmResetStep by remember { mutableStateOf(0) }
    var reportLastWeek by remember { mutableStateOf(false) }
    var redeemInput by remember { mutableStateOf("") }
    var redeemMsg by remember { mutableStateOf<String?>(null) }

    val lvl = state.levelInfo
    val next = state.nextLevelInfo
    val lvlProgress = if (next == null) 1f else {
        ((state.totalXp - lvl.minXp).toFloat() / (next.minXp - lvl.minXp).coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(scroll)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Profile Hero Card (matching original HTML #settings-hero with rounded-square badge & 2x2 stats grid)
        GlassCard(modifier = Modifier.fillMaxWidth(), cornerRadius = 24.dp, borderColor = p.accent.copy(alpha = 0.45f)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Brush.linearGradient(listOf(p.accent, p.accent2))),
                    contentAlignment = Alignment.Center
                ) {
                    Text("${lvl.level}", fontSize = 24.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(lvl.name, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold, color = p.textPrimary)
                            if (state.isPro) {
                                Box(modifier = Modifier.clip(RoundedCornerShape(6.dp)).background(Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEF4444)))).padding(horizontal = 6.dp, vertical = 2.dp)) {
                                    Text("PRO", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(p.accent.copy(alpha = 0.16f))
                                .border(1.dp, p.accent.copy(alpha = 0.35f), RoundedCornerShape(50))
                                .padding(horizontal = 9.dp, vertical = 3.dp)
                        ) {
                            Text("${state.spendableXp} XP", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.accent)
                        }
                    }
                    Box(modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(50)).background(p.textMuted.copy(alpha = 0.18f))) {
                        Box(modifier = Modifier.fillMaxWidth(lvlProgress.coerceAtLeast(0.03f)).height(6.dp).clip(RoundedCornerShape(50)).background(Brush.horizontalGradient(listOf(p.accent, p.accent2))))
                    }
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        val targetLabel = next?.minXp?.toString() ?: "MAX"
                        Text("${state.totalXp} / $targetLabel XP", fontSize = 10.5.sp, color = p.textMuted)
                        Text(
                            "Guide", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.accent,
                            modifier = Modifier.clickable { onOpenGuide() }
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            val totalHrsDec = String.format(Locale.US, "%.1f", state.totalMinutesAllTime / 60f)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat(totalHrsDec, "Total hours", p.accent, Modifier.weight(1f))
                    HeroStat("${maxOf(state.bestStreak, state.currentStreak)}d", "Best streak", Color(0xFFF97316), Modifier.weight(1f))
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    HeroStat("${state.totalSessionsAllTime}", "Sessions", p.accent2, Modifier.weight(1f))
                    HeroStat("Lv ${lvl.level}", "Level progress", p.textPrimary, Modifier.weight(1f))
                }
            }
        }

        // ALL 5 Sub-Tabs always visible together (zero horizontal clipping!)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(p.cardAlt)
                .border(BorderStroke(1.dp, p.border), RoundedCornerShape(16.dp))
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            MoreSubTab.entries.forEach { tab ->
                val sel = tab == subTab
                val (shortLabel, icon) = when (tab) {
                    MoreSubTab.REWARDS -> "Rewards" to Icons.Rounded.EmojiEvents
                    MoreSubTab.APPEARANCE -> "Themes" to Icons.Rounded.Palette
                    MoreSubTab.SHOP -> "Shop" to Icons.Rounded.ShoppingBag
                    MoreSubTab.REMINDERS -> "Alerts" to Icons.Rounded.NotificationsActive
                    MoreSubTab.GENERAL -> "Settings" to Icons.Rounded.Settings
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            if (sel) Brush.verticalGradient(listOf(p.accent, p.accent2))
                            else Brush.verticalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable { subTab = tab }
                        .padding(vertical = 7.dp, horizontal = 2.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = shortLabel,
                        tint = if (sel) Color.White else p.textMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = shortLabel,
                        fontSize = 9.5.sp,
                        fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                        color = if (sel) Color.White else p.textMuted,
                        maxLines = 1
                    )
                }
            }
        }

        when (subTab) {
            // ==================== 1. REWARDS ====================
            MoreSubTab.REWARDS -> {
                // Daily Quests (3/day from 8 pool, +20 bonus)
                val dailyQuests = remember(state.todayIso) { XpConfig.dailyQuestsForDate(state.todayIso) }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Daily Quests", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("+${XpConfig.DAILY_QUEST_BONUS} all-done bonus", fontSize = 10.5.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dailyQuests.forEach { q ->
                            val cur = when (q.kind) {
                                "minutes" -> state.todayMinutes
                                "sessions" -> state.todaySessionsCount
                                else -> state.todayCompletedTasksCount
                            }
                            val claimed = "${state.todayIso}|${q.id}" in state.claimedDailyQuests
                            QuestRow(q, cur, claimed, onClaim = { onClaimDailyQuest(q) })
                        }
                    }
                }

                // Weekly Quests (4/wk, +60 bonus)
                val weekDates = remember(state.todayIso) {
                    val cal = Calendar.getInstance().apply {
                        firstDayOfWeek = Calendar.MONDAY
                        val dow = get(Calendar.DAY_OF_WEEK)
                        add(Calendar.DAY_OF_YEAR, if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow)
                    }
                    (0 until 7).map { val iso = formatIsoDate(cal); cal.add(Calendar.DAY_OF_YEAR, 1); iso }.toSet()
                }
                val weekSessions = remember(state.sessions, weekDates) { state.sessions.filter { it.dateIso in weekDates && it.mode != TimerMode.BREAK } }
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Weekly Quests", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text("+${XpConfig.WEEKLY_QUEST_BONUS} all-done bonus", fontSize = 10.5.sp, color = p.accent2, fontWeight = FontWeight.SemiBold)
                    }
                    Spacer(Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        XpConfig.WEEKLY_QUESTS.forEach { q ->
                            val cur = when (q.kind) {
                                "minutes" -> weekSessions.sumOf { it.minutes }
                                "sessions" -> weekSessions.size
                                "days" -> weekSessions.map { it.dateIso }.toSet().size
                                else -> state.tasks.count { it.completed && it.dueDateIso in weekDates }
                            }
                            val claimed = "${state.currentWeekKey}|${q.id}" in state.claimedWeeklyQuests
                            QuestRow(q, cur, claimed, onClaim = { onClaimWeeklyQuest(q) })
                        }
                    }
                }

                // Weekly Report Card Shareable PNG
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Weekly Report Card (PNG)", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text("Generate a crisp 1080×1350 card to share or save.", fontSize = 11.5.sp, color = p.textMuted)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(false to "This Week", true to "Last Week").forEach { (isLast, lbl) ->
                            val sel = reportLastWeek == isLast
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(50))
                                    .background(if (sel) p.accent.copy(alpha = 0.22f) else p.cardAlt)
                                    .border(1.dp, if (sel) p.accent else p.border, RoundedCornerShape(50))
                                    .clickable { reportLastWeek = isLast }.padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) { Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textMuted) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerSpreadPill(
                            onClick = {
                                val ok = ReportCardExporter.shareReportPng(ctx, state, reportLastWeek)
                                if (!ok) Toast.makeText(ctx, "Could not share report PNG", Toast.LENGTH_SHORT).show()
                            },
                            modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 11.dp)
                        ) {
                            Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Share PNG", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                        Row(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(p.cardAlt).border(1.dp, p.border, RoundedCornerShape(50))
                                .clickable {
                                    val ok = ReportCardExporter.saveReportPng(ctx, state, reportLastWeek)
                                    Toast.makeText(ctx, if (ok) "Saved to Pictures/StudyFlow!" else "Save failed", Toast.LENGTH_SHORT).show()
                                }.padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Download, null, tint = p.textPrimary, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save Image", color = p.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // 18 Badges Scroller
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Badges (${state.unlockedBadges.size} / ${XpConfig.BADGES.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        XpConfig.BADGES.forEach { badge ->
                            val earned = badge.id in state.unlockedBadges
                            Column(
                                modifier = Modifier
                                    .width(92.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (earned) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                                    .border(1.dp, if (earned) p.accent else p.border, RoundedCornerShape(14.dp))
                                    .clickable { selectedBadge = badge }
                                    .padding(10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = if (earned) Color(0xFFFBBF24) else p.textMuted.copy(alpha = 0.45f), modifier = Modifier.size(26.dp))
                                Spacer(Modifier.height(4.dp))
                                Text(badge.title, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("+${badge.xp} XP", fontSize = 9.5.sp, color = if (earned) p.accent else p.textMuted)
                            }
                        }
                    }
                }

                // Invite a friend share sheet
                CornerSpreadPill(
                    onClick = {
                        val send = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_TEXT, "Join me on StudyFlow — focus timer, adaptive study planner, streaks & Study Buddy! https://mayankkr-bit.github.io/Study-Flow/")
                        }
                        ctx.startActivity(Intent.createChooser(send, "Invite a friend to StudyFlow"))
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Rounded.Share, null, tint = Color.White, modifier = Modifier.size(17.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Invite a Friend", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            // ==================== 2. APPEARANCE ====================
            MoreSubTab.APPEARANCE -> {
                // 2-col Dark / Light segmented pill + Study Buddy switch
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Display Mode", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(p.cardAlt)
                            .border(1.dp, p.border, RoundedCornerShape(14.dp))
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        listOf(true to "Dark Mode", false to "Light Mode").forEach { (dark, lbl) ->
                            val sel = state.isDarkMode == dark
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) Brush.horizontalGradient(listOf(p.accent, p.accent2)) else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent)))
                                    .clickable { onToggleDarkMode(dark) }
                                    .padding(vertical = 9.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(lbl, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = if (sel) Color.White else p.textMuted)
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Floating Study Buddy", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                        Switch(checked = state.buddyEnabled, onCheckedChange = onToggleBuddy, colors = SwitchDefaults.colors(checkedTrackColor = p.accent))
                    }
                }

                // 20 Complete Looks (horizontal visual preview cards)
                SectionCard("Theme Studio · 20 Complete Looks") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        COMPLETE_LOOKS.forEach { look ->
                            val unlocked = look.xpPrice == 0 || state.isUnlocked("look:${look.id}")
                            val sel = state.activeLookId == look.id
                            Column(
                                modifier = Modifier
                                    .width(106.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(look.palette.cardHex))
                                    .border(BorderStroke(if (sel) 2.dp else 1.dp, if (sel) Color(look.accent.primaryHex) else p.border), RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (unlocked) onApplyLook(look)
                                        else if (onUnlockItem("look:${look.id}", look.xpPrice)) onApplyLook(look)
                                        else Toast.makeText(ctx, "Need ${look.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(54.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(Color(look.palette.bgHex)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .border(3.dp, Color(look.accent.primaryHex), CircleShape)
                                            .padding(4.dp)
                                            .clip(CircleShape)
                                            .background(Color(look.accent.secondaryHex).copy(alpha = 0.25f))
                                    )
                                    if (!unlocked) {
                                        Row(
                                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp)
                                                .clip(RoundedCornerShape(6.dp)).background(Color(0xB8000000)).padding(horizontal = 4.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Lock, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(9.dp))
                                            Text("${look.xpPrice}", fontSize = 8.sp, color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                                Text(
                                    look.label, fontSize = 10.sp, fontWeight = FontWeight.Bold,
                                    color = Color(look.palette.textPrimaryHex), maxLines = 1, overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                // 11 Surface Palettes (swatch tiles)
                SectionCard("Surface Palettes (11)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SurfacePalette.entries.forEach { pal ->
                            val unlocked = pal.xpPrice == 0 || state.isUnlocked("palette:${pal.id}")
                            val sel = state.surfacePalette == pal
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(pal.cardHex))
                                    .border(BorderStroke(if (sel) 2.dp else 1.dp, if (sel) p.accent else Color(pal.borderHex)), RoundedCornerShape(12.dp))
                                    .clickable {
                                        if (unlocked) onSelectPalette(pal)
                                        else if (onUnlockItem("palette:${pal.id}", pal.xpPrice)) onSelectPalette(pal)
                                        else Toast.makeText(ctx, "Need ${pal.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(14.dp).clip(CircleShape).background(Color(pal.bgHex)).border(1.5.dp, Color(pal.textPrimaryHex).copy(alpha = 0.45f), CircleShape))
                                Text(pal.label, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(pal.textPrimaryHex))
                                if (!unlocked) {
                                    Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(10.dp))
                                    Text("${pal.xpPrice}", fontSize = 9.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }

                // 16 Accents (4-column circular accent dot grid matching HTML)
                SectionCard("Accent Colors (16)") {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        AccentTheme.entries.chunked(4).forEach { rowItems ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                rowItems.forEach { acc ->
                                    val unlocked = acc.xpPrice == 0 || state.isUnlocked("accent:${acc.id}")
                                    val sel = state.accentTheme == acc
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (sel) Color(acc.primaryHex).copy(alpha = 0.16f) else p.cardAlt)
                                            .border(BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) Color(acc.primaryHex) else p.border), RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (unlocked) onSelectAccent(acc)
                                                else if (onUnlockItem("accent:${acc.id}", acc.xpPrice)) onSelectAccent(acc)
                                                else Toast.makeText(ctx, "Need ${acc.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(vertical = 8.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(Brush.linearGradient(listOf(Color(acc.primaryHex), Color(acc.secondaryHex))))
                                                .border(if (sel) 2.5.dp else 1.dp, if (sel) Color.White else Color.Transparent, CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (sel) Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            else if (!unlocked) Icon(Icons.Rounded.Lock, null, tint = Color.White.copy(alpha = 0.9f), modifier = Modifier.size(11.dp))
                                        }
                                        Text(
                                            acc.label.substringBefore(" "),
                                            fontSize = 9.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary, maxLines = 1
                                        )
                                        if (!unlocked) Text("${acc.xpPrice}", fontSize = 8.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 6 Fonts (2-column font cards styled in each font family)
                SectionCard("Typography · 6 Fonts") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        StudyFont.entries.chunked(2).forEach { pair ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                pair.forEach { f ->
                                    val unlocked = f.xpPrice == 0 || state.isUnlocked("font:${f.id}")
                                    val sel = state.studyFont == f
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(if (sel) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                                            .border(BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) p.accent else p.border), RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (unlocked) onSelectFont(f)
                                                else if (onUnlockItem("font:${f.id}", f.xpPrice)) onSelectFont(f)
                                                else Toast.makeText(ctx, "Need ${f.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                            }
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column {
                                            Text("Aa 25:00", fontFamily = fontFamilyFor(f), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textPrimary)
                                            Text(f.label, fontSize = 10.sp, color = p.textMuted)
                                        }
                                        if (!unlocked) {
                                            Column(horizontalAlignment = Alignment.End) {
                                                Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
                                                Text("${f.xpPrice}", fontSize = 8.5.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // 9 Clock Styles (horizontal live mini-clock preview scroller!)
                SectionCard("Clock Styles (9 · Live Preview)") {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        ClockStyle.entries.forEach { c ->
                            val unlocked = c.xpPrice == 0 || state.isUnlocked("clock:${c.id}")
                            val sel = state.clockStyle == c
                            Column(
                                modifier = Modifier
                                    .width(96.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(if (sel) p.accent.copy(alpha = 0.20f) else p.cardAlt)
                                    .border(BorderStroke(if (sel) 2.dp else 1.dp, if (sel) p.accent else p.border), RoundedCornerShape(16.dp))
                                    .clickable {
                                        if (unlocked) onSelectClock(c)
                                        else if (onUnlockItem("clock:${c.id}", c.xpPrice)) onSelectClock(c)
                                        else Toast.makeText(ctx, "Need ${c.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp, horizontal = 6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                ClockDial(
                                    style = c,
                                    mode = TimerMode.FOCUS,
                                    progress = 0.68f,
                                    timeText = "25:00",
                                    subtitle = "",
                                    isRunning = false,
                                    dragEnabled = false,
                                    maxMinutes = 180,
                                    onMinutesDragged = {},
                                    dialSize = 62.dp,
                                    miniMode = true
                                )
                                Text(c.label, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = if (sel) p.accent else p.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                if (!unlocked) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(9.dp))
                                        Text("${c.xpPrice} XP", fontSize = 8.5.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // 27 Wallpapers (3-column portrait 3:4 visual thumbnail grid!)
                SectionCard("Wallpapers (27 · incl. Live Day & Night Sky)") {
                    Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                        WallpaperId.entries.chunked(3).forEach { triple ->
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                triple.forEach { w ->
                                    val unlocked = w.xpPrice == 0 || state.isUnlocked("wall:${w.id}")
                                    val sel = state.wallpaper == w
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.75f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .border(BorderStroke(if (sel) 2.5.dp else 1.dp, if (sel) p.accent else p.border), RoundedCornerShape(14.dp))
                                            .clickable {
                                                if (unlocked) onSelectWallpaper(w)
                                                else if (onUnlockItem("wall:${w.id}", w.xpPrice)) onSelectWallpaper(w)
                                                else Toast.makeText(ctx, "Need ${w.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                            }
                                    ) {
                                        WallpaperPreviewThumb(wallpaper = w, isDark = state.isDarkMode, modifier = Modifier.fillMaxSize())
                                        if (!unlocked) {
                                            Row(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(5.dp)
                                                    .clip(RoundedCornerShape(6.dp))
                                                    .background(Color(0xC0000000))
                                                    .padding(horizontal = 5.dp, vertical = 2.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.Lock, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(9.dp))
                                                Text("${w.xpPrice}", fontSize = 8.sp, color = Color(0xFFFBBF24), fontWeight = FontWeight.Bold)
                                            }
                                        } else if (sel) {
                                            Box(
                                                modifier = Modifier
                                                    .align(Alignment.TopEnd)
                                                    .padding(5.dp)
                                                    .size(18.dp)
                                                    .clip(CircleShape)
                                                    .background(p.accent),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                            }
                                        }
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomCenter)
                                                .fillMaxWidth()
                                                .background(Brush.verticalGradient(listOf(Color.Transparent, Color(0xCC020617))))
                                                .padding(horizontal = 5.dp, vertical = 6.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                w.label, fontSize = 9.sp, fontWeight = FontWeight.Bold,
                                                color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                                textAlign = TextAlign.Center
                                            )
                                        }
                                    }
                                }
                                repeat(3 - triple.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    }
                }

                // Focus Sounds (6 ambient + volume slider)
                SectionCard("Focus Sounds (6 Ambient + Volume)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        AmbientSound.entries.forEach { s ->
                            val unlocked = s.xpPrice == 0 || state.isUnlocked("sound:${s.id}")
                            ChipSelectable(
                                label = s.label, dotColor = null,
                                selected = state.ambientSound == s,
                                lockedPrice = if (unlocked) 0 else s.xpPrice,
                                onClick = {
                                    if (unlocked) onSelectAmbient(s)
                                    else if (onUnlockItem("sound:${s.id}", s.xpPrice)) onSelectAmbient(s)
                                    else Toast.makeText(ctx, "Need ${s.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Rounded.VolumeUp, null, tint = p.accent, modifier = Modifier.size(18.dp))
                        Slider(value = state.ambientVolume, onValueChange = onChangeVolume, modifier = Modifier.weight(1f), colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent))
                        Text("${(state.ambientVolume * 100).toInt()}%", fontSize = 11.sp, color = p.textMuted)
                    }
                }
            }

            // ==================== 3. SHOP & PRO ====================
            MoreSubTab.SHOP -> {
                // Watch Rewarded Ad for bonus XP
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = p.accent.copy(alpha = 0.5f)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Free XP Boost", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                            Text("Watch a quick rewarded ad for +50 spendable XP", fontSize = 11.5.sp, color = p.textMuted)
                        }
                        CornerSpreadPill(onClick = onWatchAdForXp, contentPadding = PaddingValues(horizontal = 14.dp, vertical = 9.dp)) {
                            Text("+50 XP", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // Study Buddy Skins
                SectionCard("Study Buddy Skins (4)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        BuddySkin.entries.forEach { sk ->
                            val unlocked = sk.xpPrice == 0 || state.isUnlocked("buddy:${sk.id}")
                            ChipSelectable(
                                label = sk.label, dotColor = null,
                                selected = state.buddySkin == sk,
                                lockedPrice = if (unlocked) 0 else sk.xpPrice,
                                onClick = {
                                    if (unlocked) onSelectBuddySkin(sk)
                                    else if (onUnlockItem("buddy:${sk.id}", sk.xpPrice)) onSelectBuddySkin(sk)
                                    else Toast.makeText(ctx, "Need ${sk.xpPrice} XP", Toast.LENGTH_SHORT).show()
                                }
                            )
                        }
                    }
                }

                // Premium Clocks, Sounds & Fonts Quick Grid
                SectionCard("Shop Highlights (Clocks · Sounds · Fonts)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        ClockStyle.entries.filter { it.xpPrice > 0 }.forEach { c ->
                            val ok = state.isUnlocked("clock:${c.id}")
                            ChipSelectable(c.label, null, state.clockStyle == c, if (ok) 0 else c.xpPrice) {
                                if (ok) onSelectClock(c) else onUnlockItem("clock:${c.id}", c.xpPrice)
                            }
                        }
                        AmbientSound.entries.filter { it.xpPrice > 0 }.forEach { s ->
                            val ok = state.isUnlocked("sound:${s.id}")
                            ChipSelectable(s.label, null, state.ambientSound == s, if (ok) 0 else s.xpPrice) {
                                if (ok) onSelectAmbient(s) else onUnlockItem("sound:${s.id}", s.xpPrice)
                            }
                        }
                        StudyFont.entries.filter { it.xpPrice > 0 }.forEach { f ->
                            val ok = state.isUnlocked("font:${f.id}")
                            ChipSelectable(f.label, null, state.studyFont == f, if (ok) 0 else f.xpPrice) {
                                if (ok) onSelectFont(f) else onUnlockItem("font:${f.id}", f.xpPrice)
                            }
                        }
                    }
                }

                // Redeem Pro Code (SHA-256 verified, 3-fail 30s lockout)
                GlassCard(modifier = Modifier.fillMaxWidth(), borderColor = Color(0xFFF59E0B).copy(alpha = 0.50f)) {
                    Text(if (state.isPro) "PRO Unlocked — All Cosmetics Active!" else "Redeem Pro Code", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24))
                    Spacer(Modifier.height(6.dp))
                    if (!state.isPro) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = redeemInput, onValueChange = { redeemInput = it },
                                label = { Text("Enter code") }, singleLine = true, modifier = Modifier.weight(1f)
                            )
                            CornerSpreadPill(
                                onClick = {
                                    redeemMsg = when (val res = onRedeemCode(redeemInput)) {
                                        StudyFlowRepository.RedeemResult.Success -> "PRO unlocked! Enjoy everything."
                                        StudyFlowRepository.RedeemResult.AlreadyPro -> "Already PRO."
                                        is StudyFlowRepository.RedeemResult.Locked -> "Locked for ${res.secondsLeft}s."
                                        is StudyFlowRepository.RedeemResult.Invalid -> "Invalid code (${res.remainingTries} tries left)."
                                    }
                                    if (state.isPro) redeemInput = ""
                                },
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
                            ) { Text("Redeem", color = Color.White, fontWeight = FontWeight.Bold) }
                        }
                        redeemMsg?.let {
                            Spacer(Modifier.height(6.dp))
                            Text(it, fontSize = 12.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }

            // ==================== 4. REMINDERS ====================
            MoreSubTab.REMINDERS -> {
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.NotificationsActive, null, tint = if (notificationsGranted) Color(0xFF10B981) else Color(0xFFF59E0B))
                            Text(if (notificationsGranted) "Alerts Active" else "Alerts Disabled", fontWeight = FontWeight.Bold, color = p.textPrimary)
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Box(
                                modifier = Modifier.clip(RoundedCornerShape(50)).background(p.accent.copy(alpha = 0.16f)).clickable { onTestAlert() }.padding(horizontal = 10.dp, vertical = 6.dp)
                            ) { Text("Test Alert", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = p.accent) }
                            if (!notificationsGranted) {
                                Box(
                                    modifier = Modifier.clip(RoundedCornerShape(50)).background(Color(0xFFF59E0B).copy(alpha = 0.22f)).clickable { onRequestAlerts() }.padding(horizontal = 10.dp, vertical = 6.dp)
                                ) { Text("Enable", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFFBBF24)) }
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Study Reminders", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    CornerSpreadPill(onClick = { showAddReminder = true }, contentPadding = PaddingValues(horizontal = 12.dp, vertical = 7.dp)) {
                        Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(15.dp))
                        Text("Add", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                if (state.reminders.isEmpty()) {
                    GlassCard(modifier = Modifier.fillMaxWidth()) { Text("No study reminders yet.", fontSize = 12.5.sp, color = p.textMuted) }
                } else {
                    state.reminders.forEach { rem ->
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(12.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(rem.title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                                    Text(formatTimeDisplay(rem.timeHhMm, state.use24HourTime), fontSize = 11.5.sp, color = p.accent, fontWeight = FontWeight.SemiBold)
                                }
                                Switch(checked = rem.enabled, onCheckedChange = { onToggleReminder(rem.id) }, colors = SwitchDefaults.colors(checkedTrackColor = p.accent))
                                IconButton(onClick = { onDeleteReminder(rem.id) }, modifier = Modifier.size(28.dp)) {
                                    Icon(Icons.Rounded.Delete, null, tint = Color(0xFFF43F5E), modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }
            }

            // ==================== 5. GENERAL ====================
            MoreSubTab.GENERAL -> {
                // 6 Languages
                SectionCard("Language (6)") {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(7.dp), verticalArrangement = Arrangement.spacedBy(7.dp)) {
                        AppLanguage.entries.forEach { lang ->
                            ChipSelectable(lang.nativeName, null, state.language == lang, 0) { onSelectLanguage(lang) }
                        }
                    }
                }

                // Toggles
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    SettingSwitchRow("24-Hour Time", state.use24HourTime, onToggle24Hour)
                    SettingSwitchRow("Notifications", state.notificationsEnabled, onToggleNotifications)
                    SettingSwitchRow("Session Chime", state.soundEnabled, onToggleChime)
                    SettingSwitchRow("Clock Tilt Parallax", state.clockTiltEnabled, onToggleClockTilt)
                    SettingSwitchRow("Auto-Pomodoro", state.autoPomodoro, onToggleAutoPomodoro)
                }

                // Chime Tone Picker (5 tones + Test)
                SectionCard("Chime Tone (5)") {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        ChimeSound.entries.forEach { ch ->
                            val sel = state.chimeSound == ch
                            Row(
                                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp))
                                    .background(if (sel) p.accent.copy(alpha = 0.18f) else p.cardAlt)
                                    .clickable { onSelectChime(ch); SoundEngine.playChime(ch) }
                                    .padding(horizontal = 12.dp, vertical = 9.dp),
                                horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ch.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
                                Icon(Icons.Rounded.PlayArrow, null, tint = p.accent, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Break length & Daily goal
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Default Break Length", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(5, 10, 15).forEach { b ->
                            ChipSelectable("${b}m", null, state.lastBreakMinutes == b, 0) { onSetBreakMinutes(b) }
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Daily Study Goal", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                        Text(formatHoursMins(state.dailyGoalMinutes), fontSize = 12.5.sp, color = p.accent, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = state.dailyGoalMinutes.toFloat(),
                        onValueChange = { onSetDailyGoalMinutes((it / 15f).toInt() * 15) },
                        valueRange = 30f..600f,
                        colors = SliderDefaults.colors(thumbColor = p.accent, activeTrackColor = p.accent)
                    )
                }

                // JSON Backup Export / Copy / Import
                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Text("Backup & Data", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Spacer(Modifier.height(8.dp))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        CornerSpreadPill(
                            onClick = {
                                val json = onExportJson()
                                val send = Intent(Intent.ACTION_SEND).apply { type = "text/plain"; putExtra(Intent.EXTRA_TEXT, json) }
                                ctx.startActivity(Intent.createChooser(send, "Export StudyFlow Backup"))
                            },
                            modifier = Modifier.weight(1f), contentPadding = PaddingValues(vertical = 10.dp)
                        ) { Text("Export", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(p.cardAlt).border(1.dp, p.border, RoundedCornerShape(50))
                                .clickable {
                                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                                    cm?.setPrimaryClip(ClipData.newPlainText("StudyFlow Backup", onExportJson()))
                                    Toast.makeText(ctx, "Backup copied to clipboard!", Toast.LENGTH_SHORT).show()
                                }.padding(vertical = 10.dp), contentAlignment = Alignment.Center
                        ) { Text("Copy JSON", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary) }
                        Box(
                            modifier = Modifier.weight(1f).clip(RoundedCornerShape(50)).background(p.cardAlt).border(1.dp, p.border, RoundedCornerShape(50))
                                .clickable { showImportDialog = true }.padding(vertical = 10.dp), contentAlignment = Alignment.Center
                        ) { Text("Import", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = p.textPrimary) }
                    }
                    Spacer(Modifier.height(10.dp))
                    // Two-tap confirm Reset All Data
                    Box(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(50))
                            .background(Color(0xFFEF4444).copy(alpha = if (confirmResetStep == 1) 0.34f else 0.16f))
                            .border(1.dp, Color(0xFFEF4444).copy(alpha = 0.55f), RoundedCornerShape(50))
                            .clickable {
                                if (confirmResetStep == 0) confirmResetStep = 1
                                else { confirmResetStep = 0; onResetAllData(); Toast.makeText(ctx, "All data reset.", Toast.LENGTH_SHORT).show() }
                            }.padding(vertical = 11.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            if (confirmResetStep == 1) "Tap again to permanently erase all data" else "Reset all data",
                            color = Color(0xFFFCA5A5), fontSize = 12.5.sp, fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Privacy Policy Link
                GlassCard(modifier = Modifier.fillMaxWidth().clickable {
                    runCatching { ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(XpConfig.PRIVACY_POLICY_URL))) }
                }, contentPadding = PaddingValues(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text("Privacy Policy", fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = p.accent)
                        Text("Open ↗", fontSize = 12.sp, color = p.textMuted)
                    }
                }
            }
        }

        Spacer(Modifier.height(20.dp))
    }

    // Badge Detail Dialog
    selectedBadge?.let { b ->
        val earned = b.id in state.unlockedBadges
        Dialog(onDismissRequest = { selectedBadge = null }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(20.dp)) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Rounded.EmojiEvents, null, tint = if (earned) Color(0xFFFBBF24) else p.textMuted, modifier = Modifier.size(42.dp))
                    Text(b.title, fontSize = 18.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                    Text(b.desc, fontSize = 13.sp, color = p.textMuted)
                    Text(if (earned) "Earned (+${b.xp} XP)" else "Reward: +${b.xp} XP", fontSize = 12.sp, color = p.accent, fontWeight = FontWeight.Bold)
                    CornerSpreadPill(onClick = { selectedBadge = null }, contentPadding = PaddingValues(horizontal = 24.dp, vertical = 10.dp)) {
                        Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showAddReminder) {
        var title by remember { mutableStateOf("") }
        var time by remember { mutableStateOf("08:00") }
        Dialog(onDismissRequest = { showAddReminder = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Add Study Reminder", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Reminder Title") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = time, onValueChange = { time = it }, label = { Text("Time (HH:mm)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Spacer(Modifier.height(14.dp))
                CornerSpreadPill(
                    onClick = { if (title.isNotBlank()) { onAddReminder(title, time); showAddReminder = false } },
                    modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 11.dp)
                ) { Text("Save Reminder", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }

    if (showImportDialog) {
        var raw by remember { mutableStateOf("") }
        Dialog(onDismissRequest = { showImportDialog = false }) {
            GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(18.dp)) {
                Text("Import Backup JSON", fontSize = 17.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
                Spacer(Modifier.height(8.dp))
                OutlinedTextField(value = raw, onValueChange = { raw = it }, label = { Text("Paste JSON") }, modifier = Modifier.fillMaxWidth().height(120.dp))
                Spacer(Modifier.height(12.dp))
                CornerSpreadPill(
                    onClick = {
                        val ok = onImportJson(raw)
                        Toast.makeText(ctx, if (ok) "Backup imported!" else "Invalid JSON backup", Toast.LENGTH_SHORT).show()
                        if (ok) showImportDialog = false
                    },
                    modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(vertical = 11.dp)
                ) { Text("Import Data", color = Color.White, fontWeight = FontWeight.Bold) }
            }
        }
    }
}

@Composable
private fun HeroStat(value: String, label: String, color: Color, modifier: Modifier = Modifier) {
    val p = LocalStudyPalette.current
    Column(modifier = modifier.clip(RoundedCornerShape(12.dp)).background(p.cardAlt).padding(vertical = 8.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, color = color)
        Text(label, fontSize = 10.sp, color = p.textMuted)
    }
}

@Composable
private fun QuestRow(q: QuestDef, current: Int, claimed: Boolean, onClaim: () -> Unit) {
    val p = LocalStudyPalette.current
    val ready = current >= q.target && !claimed
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(p.cardAlt).padding(11.dp),
        horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(q.title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
            Text("${q.desc} (${current.coerceAtMost(q.target)}/${q.target})", fontSize = 10.5.sp, color = p.textMuted)
        }
        if (claimed) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                Icon(Icons.Rounded.Check, null, tint = Color(0xFF10B981), modifier = Modifier.size(16.dp))
                Text("Done", fontSize = 11.sp, color = Color(0xFF10B981), fontWeight = FontWeight.Bold)
            }
        } else if (ready) {
            CornerSpreadPill(onClick = onClaim, contentPadding = PaddingValues(horizontal = 11.dp, vertical = 6.dp)) {
                Text("Claim +${q.xp}", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        } else {
            Text("+${q.xp} XP", fontSize = 11.sp, color = p.accent, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SectionCard(title: String, content: @Composable () -> Unit) {
    val p = LocalStudyPalette.current
    GlassCard(modifier = Modifier.fillMaxWidth()) {
        Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = p.textPrimary)
        Spacer(Modifier.height(8.dp))
        content()
    }
}

@Composable
private fun ChipSelectable(label: String, dotColor: Color?, selected: Boolean, lockedPrice: Int, onClick: () -> Unit) {
    val p = LocalStudyPalette.current
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (selected) p.accent.copy(alpha = 0.24f) else p.cardAlt)
            .border(BorderStroke(1.dp, if (selected) p.accent else p.border), RoundedCornerShape(50))
            .clickable { onClick() }
            .padding(horizontal = 11.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        if (dotColor != null) Box(modifier = Modifier.size(9.dp).clip(CircleShape).background(dotColor))
        Text(label, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = if (selected) p.accent else p.textPrimary)
        if (lockedPrice > 0) {
            Icon(Icons.Rounded.Lock, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(11.dp))
            Text("$lockedPrice", fontSize = 9.5.sp, color = Color(0xFFF59E0B), fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val p = LocalStudyPalette.current
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(label, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, color = p.textPrimary)
        Switch(checked = checked, onCheckedChange = onChange, colors = SwitchDefaults.colors(checkedTrackColor = p.accent))
    }
}
