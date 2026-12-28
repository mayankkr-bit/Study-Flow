package com.mayank.studyflow.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyRow
import com.mayank.studyflow.ui.components.AnimatedRollUpText
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mayank.studyflow.PermissionsHelper
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.DailyTaskCount
import com.mayank.studyflow.data.HeatmapDayCell
import com.mayank.studyflow.data.InsightsUiState
import com.mayank.studyflow.data.PeakHourBucket
import com.mayank.studyflow.data.ScreenTimeSummary
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySessionLog
import com.mayank.studyflow.data.SubjectTimeSlice
import com.mayank.studyflow.data.WeeklyDayComparison
import com.mayank.studyflow.data.WeeklyReportData
import com.mayank.studyflow.ui.components.StudyFlowIntelligenceCard
import com.mayank.studyflow.ui.components.StudyFlowLogo
import com.mayank.studyflow.ui.insights.DailyMomentumCardGenerator
import com.mayank.studyflow.ui.insights.WeeklyReportCardGenerator
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin + Jetpack Compose Insights screen for StudyFlow (zero WebView, zero Modifier.blur).
 * All charts read animation state strictly inside Canvas draw lambdas for smooth 60-120fps rendering.
 */
@Composable
fun InsightsScreen(
    state: StudyFlowUiState,
    onApplyStreakFreeze: () -> Boolean,
    onWatchFreezeAd: () -> Unit = {},
    onReportSaved: () -> Unit = {},
    onOpenShop: () -> Unit,
    onOpenCompete: () -> Unit = {},
    onOpenCalendar: () -> Unit = {},
    onOpenPlan: () -> Unit = {},
    onApplySmartSchedule: (Int, List<com.mayank.studyflow.data.StudyBlock>) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val insights = state.insights
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Screen Title Strip
        item(key = "insights_header") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp)
            ) {
                Text(
                    text = strings.insightsTitle,
                    color = colors.textPrimary,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.4).sp
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = strings.insightsSubtitle,
                    color = colors.textSecondary,
                    fontSize = 12.5.sp
                )
            }
        }

        // 0a. On-Device StudyFlow Intelligence Daily Study Brief & 1-Tap Smart Schedule Builder
        item(key = "studyflow_intelligence_brief") {
            StudyFlowIntelligenceCard(
                state = state,
                onBuildTodayPlan = { hrs, blocks ->
                    onApplySmartSchedule(hrs, blocks)
                    onShowToast("Added ${blocks.size} smart blocks (${hrs}h) to Plan & Calendar")
                },
                onOpenPlanTab = onOpenPlan,
                initiallyExpanded = true
            )
        }

        // 0. Swipeable "Weekly Story" Highlight Cards with Animated Roll-Up stats
        item(key = "weekly_story_cards") {
            val totalHoursWhole = (insights.totalMinutesAllTime / 60).coerceAtLeast(0)
            val bestDayLabel = remember(insights.weeklyComparison) {
                val top = insights.weeklyComparison.maxByOrNull { it.thisWeekMinutes }
                if (top != null && top.thisWeekMinutes > 0) "${top.dayLabel} · ${top.thisWeekMinutes / 60}h ${top.thisWeekMinutes % 60}m" else "—"
            }
            val peakHourText = remember(state.sessionHistory) {
                if (state.sessionHistory.isEmpty()) "—"
                else {
                    val bucket = state.sessionHistory.groupBy { it.hourOfDay.coerceIn(0, 23) }
                        .maxByOrNull { it.value.sumOf { s -> s.durationMinutes } }?.key ?: 7
                    val next = (bucket + 2) % 24
                    "%02d:00–%02d:00".format(bucket, next)
                }
            }
            val vsLastWeekText = remember(insights.thisWeekReport.totalMinutes, insights.lastWeekReport.totalMinutes) {
                val cur = insights.thisWeekReport.totalMinutes
                val prev = insights.lastWeekReport.totalMinutes
                when {
                    prev <= 0 && cur > 0 -> "+100%"
                    prev <= 0 -> "0%"
                    else -> {
                        val pct = (((cur - prev) * 100f) / prev.toFloat()).toInt()
                        if (pct >= 0) "+$pct%" else "$pct%"
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.insightsWeeklyStoryTitle,
                    color = colors.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = 2.dp)
                )
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(150.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.insightsStoryPeakHour, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(peakHourText, color = colors.accentStart, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(158.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.insightsStoryBestDay, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(bestDayLabel, color = colors.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.ExtraBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(136.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.insightsStoryVsLastWeek, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(
                                    text = vsLastWeekText,
                                    color = if (vsLastWeekText.startsWith("-")) colors.textMuted else Color(0xFF10B981),
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(126.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.commonHours, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                AnimatedRollUpText(
                                    targetValue = totalHoursWhole,
                                    formatter = { "${it}h" },
                                    color = colors.accentStart,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(126.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("XP", color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                AnimatedRollUpText(
                                    targetValue = state.lifetimeXp,
                                    formatter = { "$it" },
                                    color = colors.textPrimary,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                    item {
                        GlassCard(
                            shape = RoundedCornerShape(18.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.width(126.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(strings.commonDays, color = colors.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, maxLines = 1)
                                AnimatedRollUpText(
                                    targetValue = state.streakDays,
                                    formatter = { "${it}d" },
                                    color = colors.accentStart,
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                }
            }
        }

        // 0b. 24-Hour Focus Rhythm Spectrum
        item(key = "rhythm_24h_spectrum") {
            val hourBuckets = remember(state.sessionHistory) {
                val arr = IntArray(24)
                state.sessionHistory.forEach { s ->
                    val h = s.hourOfDay.coerceIn(0, 23)
                    arr[h] += s.durationMinutes
                }
                arr
            }
            val maxMin = remember(hourBuckets) { (hourBuckets.maxOrNull() ?: 0).coerceAtLeast(1) }
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = strings.insightsRhythm24hTitle,
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(54.dp),
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        for (h in 0..23) {
                            val frac = (hourBuckets[h].toFloat() / maxMin.toFloat()).coerceIn(0.08f, 1f)
                            val active = hourBuckets[h] > 0
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxHeight(frac)
                                    .clip(RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp))
                                    .background(
                                        if (active) colors.accentStart.copy(alpha = 0.45f + 0.55f * frac)
                                        else colors.textPrimary.copy(alpha = 0.08f)
                                    )
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("00", color = colors.textSubtle, fontSize = 9.5.sp)
                        Text("06", color = colors.textSubtle, fontSize = 9.5.sp)
                        Text("12", color = colors.textSubtle, fontSize = 9.5.sp)
                        Text("18", color = colors.textSubtle, fontSize = 9.5.sp)
                        Text("23", color = colors.textSubtle, fontSize = 9.5.sp)
                    }
                }
            }
        }

        // Optional sleek Exam Countdown header card (reads planner targets)
        item(key = "exam_countdown_header") {
            ExamCountdownHeaderCard(
                targets = state.planner.targets,
                dailyHoursLimit = state.planner.dailyHoursLimit,
                onClick = onOpenCalendar
            )
        }

        // 1. Focus Score Card
        item(key = "focus_score") {
            FocusScoreCard(insights = insights)
        }

        // 1a. Today's Screen Time Summary Card (UsageStatsManager)
        item(key = "screen_time_summary") {
            TodayScreenTimeCard()
        }

        // 1b. Compete / Global Leaderboard & Study Circles card
        item(key = "compete_launcher") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenCompete),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.accentStart.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                text = strings.socialSheetTitle,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.socialCardSub,
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accentStart.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = strings.socialOpenBtn,
                            color = colors.accentStart,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        // 1c. Best Energy Insight Card (real stats comparing avg duration by energy & time of day)
        item(key = "energy_insight") {
            val ei = insights.energyInsight
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SectionHeaderRow(
                    icon = Icons.Rounded.Bolt,
                    title = strings.energyInsightTitle,
                    badgeText = if (ei.hasEnoughData) "${ei.totalTaggedSessions} logged" else null
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (!ei.hasEnoughData) {
                    Text(
                        text = strings.energyInsightEmpty,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                } else {
                    val bestName = when (ei.bestEnergy) {
                        com.mayank.studyflow.data.EnergyLevel.FRESH -> strings.energyFresh
                        com.mayank.studyflow.data.EnergyLevel.NORMAL -> strings.energyNormal
                        com.mayank.studyflow.data.EnergyLevel.LOW -> strings.energyLow
                        null -> strings.energyNormal
                    }
                    val windowName = when (ei.bestWindow) {
                        "morning" -> strings.energyWindowMorning
                        "afternoon" -> strings.energyWindowAfternoon
                        "evening" -> strings.energyWindowEvening
                        else -> strings.energyWindowNight
                    }
                    val sharpestHourWindow = remember(state.sessionHistory) {
                        val sharpSessions = state.sessionHistory.filter { it.energyLevel == com.mayank.studyflow.data.EnergyLevel.FRESH.key }
                        if (sharpSessions.isEmpty()) {
                            null
                        } else {
                            val counts = sharpSessions.groupingBy { s ->
                                when (s.hourOfDay) {
                                    in 5..8 -> "5 AM – 9 AM"
                                    in 9..11 -> "9 AM – 12 PM"
                                    in 12..16 -> "12 PM – 5 PM"
                                    in 17..20 -> "5 PM – 9 PM"
                                    else -> "9 PM – 12 AM"
                                }
                            }.eachCount()
                            counts.maxByOrNull { it.value }?.key
                        }
                    }
                    val headline = if (sharpestHourWindow != null) {
                        String.format(strings.insightsSharpestWindowFmt, sharpestHourWindow)
                    } else if (ei.percentLonger > 0) {
                        strings.energyInsightHeadlineFmt.format(ei.percentLonger, bestName, windowName)
                    } else {
                        strings.energyInsightSteadyFmt.format(bestName, windowName)
                    }
                    Text(
                        text = headline,
                        color = colors.textPrimary,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        lineHeight = 18.sp
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf(
                            strings.energyFresh to ei.freshAvgMin,
                            strings.energyNormal to ei.normalAvgMin,
                            strings.energyLow to ei.lowAvgMin
                        ).forEach { (label, avg) ->
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = colors.pillBg,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        text = if (avg > 0) "${avg}m" else "—",
                                        color = colors.accentStart,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                    Text(
                                        text = label,
                                        color = colors.textSecondary,
                                        fontSize = 10.sp,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Interactive Day · Week · Month · Year Focus Bar Chart
        item(key = "weekly_comparison") {
            WeeklyComparisonChartCard(
                sessions = state.sessionHistory,
                weeklyComparison = insights.weeklyComparison,
                dailyMinutesByDate = insights.dailyMinutesByDate
            )
        }

        // 3. 90-Day Activity Heatmap
        item(key = "heatmap_90d") {
            ActivityHeatmapCard(heatmapDays = insights.heatmapDays)
        }

        // 4. Time by Subject Donut Chart
        item(key = "subject_donut") {
            SubjectDonutCard(slices = insights.subjectSlices)
        }

        // 5. Peak Study Hours & 7-Day Tasks Completed
        item(key = "peak_hours") {
            PeakHoursCard(
                buckets = insights.peakHourBuckets,
                peakIndex = insights.peakHourIndex,
                sessions = state.sessionHistory
            )
        }
        item(key = "weekly_tasks") {
            WeeklyTasksCard(days = insights.weeklyTasksCompleted)
        }

        // 6. Streak Status & Streak Rescue Card
        item(key = "streak_rescue") {
            StreakRescueCard(
                currentStreak = state.streakDays,
                longestStreak = insights.longestStreakDays,
                streakFreezes = insights.streakFreezes,
                isTodayFrozen = insights.isTodayFrozen,
                onApplyStreakFreeze = onApplyStreakFreeze,
                freezeAdWatchedToday = state.freezeAdWatchedToday,
                onWatchFreezeAd = onWatchFreezeAd,
                onOpenShop = onOpenShop,
                onShowToast = onShowToast
            )
        }

        // 7. Weekly Report Card (PNG) Generator
        item(key = "weekly_report_png") {
            WeeklyReportCardSection(
                thisWeekReport = insights.thisWeekReport,
                lastWeekReport = insights.lastWeekReport,
                onReportSaved = onReportSaved,
                onShowToast = onShowToast
            )
        }

        // 7b. Today's Focus Card (1080×1080 square quick-share card)
        item(key = "daily_momentum_card") {
            TodayFocusCardSection(
                state = state,
                onShowToast = onShowToast
            )
        }

        // 8. Recent Sessions History Header
        item(key = "recent_sessions_header") {
            GlassCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
            ) {
                SectionHeaderRow(
                    icon = Icons.Rounded.History,
                    title = strings.insightsRecentSessions,
                    badgeText = "${insights.recentSessions.size} ${strings.insightsLogged}"
                )
                if (insights.recentSessions.isEmpty()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.insightsRecentEmpty,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }

        if (insights.recentSessions.isNotEmpty()) {
            items(
                items = insights.recentSessions,
                key = { it.id }
            ) { session ->
                SessionHistoryRow(session = session)
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: ImageVector,
    title: String,
    badgeText: String? = null,
    badgeColor: Color? = null
) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.pillActiveBg),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(16.dp)
                )
            }
            Text(
                text = title,
                color = colors.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold
            )
        }
        if (!badgeText.isNullOrBlank()) {
            val tint = badgeColor ?: colors.textSecondary
            Surface(
                shape = RoundedCornerShape(50),
                color = tint.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.30f))
            ) {
                Text(
                    text = badgeText,
                    color = tint,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ExamCountdownHeaderCard(
    targets: List<com.mayank.studyflow.data.PlannerTarget>,
    dailyHoursLimit: Float,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val nearestExam = remember(targets) {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val todayMs = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis
        targets.mapNotNull { t ->
            val targetMs = runCatching { fmt.parse(t.examDateKey)?.time }.getOrNull() ?: return@mapNotNull null
            val days = ((targetMs - todayMs) / 86_400_000L).toInt()
            if (days >= 0) t to days else null
        }.minByOrNull { it.second }
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 13.dp)
    ) {
        if (nearestExam == null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.examCountdownAddTitle,
                        color = colors.textPrimary,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.examCountdownAddSub,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accentStart.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = strings.commonAdd,
                        color = colors.accentStart,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                    )
                }
            }
        } else {
            val (exam, daysLeft) = nearestExam
            val recommendedDaily = if (daysLeft > 0) {
                (exam.remainingHours / daysLeft.toFloat()).coerceIn(0.5f, dailyHoursLimit.coerceAtLeast(1f))
            } else {
                exam.remainingHours.coerceAtLeast(1f)
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = exam.name,
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = String.format(Locale.US, strings.examCountdownTargetFmt, recommendedDaily),
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(exam.colorHex).copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, Color(exam.colorHex).copy(alpha = 0.42f))
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (daysLeft == 0) "TODAY" else "$daysLeft",
                            color = Color(exam.colorHex),
                            fontSize = if (daysLeft == 0) 11.sp else 18.sp,
                            fontWeight = FontWeight.Black,
                            lineHeight = 20.sp
                        )
                        if (daysLeft > 0) {
                            Text(
                                text = strings.examDaysLeftLabel,
                                color = colors.textSecondary,
                                fontSize = 9.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 1. Focus Score Card
// ---------------------------------------------------------------------------

@Composable
private fun FocusScoreCard(insights: InsightsUiState) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val targetFraction = (insights.focusScore / 100f).coerceIn(0f, 1f)
    val animatedProgress = remember { Animatable(0f) }

    LaunchedEffect(targetFraction) {
        animatedProgress.animateTo(
            targetValue = targetFraction,
            animationSpec = tween(durationMillis = 720, easing = FastOutSlowInEasing)
        )
    }

    val tierColor = when (insights.focusTier) {
        "Elite" -> colors.success
        "Locked In" -> Color(0xFF38BDF8)
        "Steady" -> colors.warning
        else -> colors.accentStart
    }

    val totalHoursText = remember(insights.totalMinutesAllTime) {
        StudyFlowUiState.formatMinutesCompact(insights.totalMinutesAllTime)
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = true
    ) {
        SectionHeaderRow(
            icon = Icons.Rounded.TrendingUp,
            title = strings.insightsFocusScore,
            badgeText = insights.focusTier,
            badgeColor = tierColor
        )
        Spacer(modifier = Modifier.height(16.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            // Animated 0–100 ring read strictly inside Canvas draw lambda
            Box(
                modifier = Modifier.size(104.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 10.dp.toPx()
                    val diameter = minOf(size.width, size.height) - strokeW
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    drawArc(
                        color = colors.pillBg,
                        startAngle = 135f,
                        sweepAngle = 270f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW, cap = StrokeCap.Round)
                    )

                    val sweep = 270f * animatedProgress.value
                    if (sweep > 0.5f) {
                        drawArc(
                            brush = Brush.sweepGradient(
                                colors = listOf(colors.accentStart, tierColor, colors.accentStart)
                            ),
                            startAngle = 135f,
                            sweepAngle = sweep,
                            useCenter = false,
                            topLeft = topLeft,
                            size = arcSize,
                            style = Stroke(width = strokeW, cap = StrokeCap.Round)
                        )
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${insights.focusScore}",
                        color = colors.textPrimary,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Text(
                        text = "/ 100",
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (insights.totalMinutesAllTime == 0) {
                        "Log your first focus session to power up your score."
                    } else {
                        "Calculated from 14-day consistency, weekly goal progress & streak momentum."
                    },
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    lineHeight = 17.sp
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MiniStatPill(
                        label = strings.insightsTotal,
                        value = totalHoursText,
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatPill(
                        label = strings.commonActive,
                        value = "${insights.activeDaysAllTime}${strings.commonDayShort}",
                        modifier = Modifier.weight(1f)
                    )
                    MiniStatPill(
                        label = strings.insightsBest,
                        value = "${insights.longestStreakDays}${strings.commonDayShort}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun MiniStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 7.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 10.sp,
                maxLines = 1
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 2. Interactive Day · Week · Month · Year Focus Bar Chart (Canvas)
// ---------------------------------------------------------------------------

private enum class ChartRangeMode { DAY, WEEK, MONTH, YEAR }

private data class FocusChartBucket(
    val shortLabel: String,
    val detailLabel: String,
    val minutes: Int,
    val compareMinutes: Int = 0,
    val sessionsCount: Int = 0,
    val showAxisLabel: Boolean = true
)

private fun formatChartMinutes(totalMin: Int, minShort: String): String {
    if (totalMin <= 0) return "0$minShort"
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}$minShort"
        h > 0 -> "${h}h"
        else -> "$m$minShort"
    }
}

private fun dayKeyFromCal(cal: Calendar): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
}

@Composable
private fun WeeklyComparisonChartCard(
    sessions: List<StudySessionLog>,
    weeklyComparison: List<WeeklyDayComparison>,
    dailyMinutesByDate: Map<String, Int> = emptyMap()
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current

    var rangeMode by remember { mutableStateOf(ChartRangeMode.WEEK) }
    var periodOffset by remember { mutableIntStateOf(0) } // 0 = current period, negative = past

    val locale = remember { Locale.getDefault() }
    val dayFullFmt = remember(locale) { SimpleDateFormat("EEE, MMM d", locale) }
    val dateHeaderFmt = remember(locale) { SimpleDateFormat("MMM d, yyyy", locale) }
    val shortRangeFmt = remember(locale) { SimpleDateFormat("MMM d", locale) }
    val monthHeaderFmt = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }
    val monthShortFmt = remember(locale) { SimpleDateFormat("MMM", locale) }

    // Group sessions once for fast switching across periods
    val sessionsByDayKey = remember(sessions) { sessions.groupBy { it.dayKey } }

    val chartData = remember(rangeMode, periodOffset, sessionsByDayKey, weeklyComparison, dailyMinutesByDate, strings) {
        val now = Calendar.getInstance()
        when (rangeMode) {
            ChartRangeMode.DAY -> {
                val target = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, periodOffset) }
                val targetKey = dayKeyFromCal(target)
                val dayLogs = sessionsByDayKey[targetKey].orEmpty()
                val dateLabel = if (periodOffset == 0) {
                    "${strings.headerToday} · ${shortRangeFmt.format(target.time)}"
                } else {
                    dateHeaderFmt.format(target.time)
                }
                val blocks = (0 until 6).map { idx ->
                    val startH = idx * 4
                    val endH = startH + 4
                    val logs = dayLogs.filter { it.hourOfDay in startH until endH }
                    val min = logs.sumOf { it.durationMinutes }
                    FocusChartBucket(
                        shortLabel = String.format(Locale.US, "%02dh", startH),
                        detailLabel = String.format(Locale.US, "%02d:00–%02d:00 · %s", startH, endH, shortRangeFmt.format(target.time)),
                        minutes = min,
                        sessionsCount = logs.size,
                        showAxisLabel = true
                    )
                }
                val defaultIdx = if (periodOffset == 0) (now.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5) else blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                Triple(dateLabel, blocks, defaultIdx)
            }

            ChartRangeMode.WEEK -> {
                val start = (now.clone() as Calendar).apply {
                    firstDayOfWeek = Calendar.MONDAY
                    val dow = get(Calendar.DAY_OF_WEEK)
                    val diff = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
                    add(Calendar.DAY_OF_YEAR, diff + periodOffset * 7)
                }
                val end = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, 6) }
                val header = "${shortRangeFmt.format(start.time)} – ${shortRangeFmt.format(end.time)}"
                val dayOrder = listOf(1, 2, 3, 4, 5, 6, 0)
                val blocks = (0 until 7).map { idx ->
                    val dayCal = (start.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }
                    val key = dayKeyFromCal(dayCal)
                    val logs = sessionsByDayKey[key].orEmpty()
                    val histMin = logs.sumOf { it.durationMinutes }
                    val comp = if (periodOffset == 0) weeklyComparison.getOrNull(idx) else null
                    val min = maxOf(histMin, dailyMinutesByDate[key] ?: 0, comp?.thisWeekMinutes ?: 0)
                    val prevCal = (dayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -7) }
                    val prevKey = dayKeyFromCal(prevCal)
                    val prevMin = comp?.lastWeekMinutes ?: maxOf(
                        sessionsByDayKey[prevKey].orEmpty().sumOf { it.durationMinutes },
                        dailyMinutesByDate[prevKey] ?: 0
                    )
                    FocusChartBucket(
                        shortLabel = comp?.dayLabel ?: strings.weekdayShort(dayOrder[idx]),
                        detailLabel = dayFullFmt.format(dayCal.time),
                        minutes = min,
                        compareMinutes = prevMin,
                        sessionsCount = logs.size,
                        showAxisLabel = true
                    )
                }
                val defaultIdx = if (periodOffset == 0) {
                    val dow = now.get(Calendar.DAY_OF_WEEK)
                    if (dow == Calendar.SUNDAY) 6 else (dow - Calendar.MONDAY).coerceIn(0, 6)
                } else {
                    blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                }
                Triple(header, blocks, defaultIdx)
            }

            ChartRangeMode.MONTH -> {
                val monthCal = (now.clone() as Calendar).apply {
                    set(Calendar.DAY_OF_MONTH, 1)
                    add(Calendar.MONTH, periodOffset)
                }
                val daysInMonth = monthCal.getActualMaximum(Calendar.DAY_OF_MONTH)
                val header = monthHeaderFmt.format(monthCal.time)
                val blocks = (1..daysInMonth).map { dayNum ->
                    val dayCal = (monthCal.clone() as Calendar).apply { set(Calendar.DAY_OF_MONTH, dayNum) }
                    val key = dayKeyFromCal(dayCal)
                    val logs = sessionsByDayKey[key].orEmpty()
                    val showLabel = dayNum == 1 || dayNum == 8 || dayNum == 15 || dayNum == 22 || dayNum == daysInMonth
                    FocusChartBucket(
                        shortLabel = dayNum.toString(),
                        detailLabel = dateHeaderFmt.format(dayCal.time),
                        minutes = maxOf(logs.sumOf { it.durationMinutes }, dailyMinutesByDate[key] ?: 0),
                        sessionsCount = logs.size,
                        showAxisLabel = showLabel
                    )
                }
                val defaultIdx = if (periodOffset == 0) {
                    (now.get(Calendar.DAY_OF_MONTH) - 1).coerceIn(0, blocks.lastIndex)
                } else {
                    blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                }
                Triple(header, blocks, defaultIdx)
            }

            ChartRangeMode.YEAR -> {
                val yearVal = now.get(Calendar.YEAR) + periodOffset
                val yearPrefix = String.format(Locale.US, "%04d-", yearVal)
                val yearLogs = sessions.filter { it.dayKey.startsWith(yearPrefix) }
                val blocks = (0 until 12).map { monthIdx ->
                    val mPrefix = String.format(Locale.US, "%04d-%02d-", yearVal, monthIdx + 1)
                    val logs = yearLogs.filter { it.dayKey.startsWith(mPrefix) }
                    val monthKeys = (logs.map { it.dayKey } + dailyMinutesByDate.keys.filter { it.startsWith(mPrefix) }).toSet()
                    val totalMonthMinutes = monthKeys.sumOf { key ->
                        maxOf(
                            sessionsByDayKey[key].orEmpty().sumOf { it.durationMinutes },
                            dailyMinutesByDate[key] ?: 0
                        )
                    }
                    val mCal = Calendar.getInstance().apply {
                        set(Calendar.YEAR, yearVal)
                        set(Calendar.MONTH, monthIdx)
                        set(Calendar.DAY_OF_MONTH, 1)
                    }
                    FocusChartBucket(
                        shortLabel = monthShortFmt.format(mCal.time).take(1),
                        detailLabel = monthHeaderFmt.format(mCal.time),
                        minutes = totalMonthMinutes,
                        sessionsCount = logs.size,
                        showAxisLabel = true
                    )
                }
                val defaultIdx = if (periodOffset == 0) now.get(Calendar.MONTH).coerceIn(0, 11) else blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                Triple(yearVal.toString(), blocks, defaultIdx)
            }
        }
    }

    val (periodLabel, buckets, defaultSelectedIndex) = chartData
    var selectedBarIndex by remember(rangeMode, periodOffset) { mutableIntStateOf(defaultSelectedIndex) }
    val safeSelectedIdx = selectedBarIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    val selectedBucket = buckets.getOrElse(safeSelectedIdx) {
        FocusChartBucket("", periodLabel, 0, 0, 0)
    }

    val periodTotalMin = remember(buckets) { buckets.sumOf { it.minutes } }
    val hasAnyData = remember(buckets) { buckets.any { it.minutes > 0 || it.compareMinutes > 0 } }
    val maxMinutes = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.minutes, it.compareMinutes) }?.coerceAtLeast(30) ?: 30
    }
    val compareBarColor = Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.44f else 0.50f)

    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(rangeMode, periodOffset, buckets) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(460, easing = FastOutSlowInEasing))
    }

    val ranges = remember(strings) {
        listOf(
            ChartRangeMode.DAY to strings.chartRangeDay,
            ChartRangeMode.WEEK to strings.chartRangeWeek,
            ChartRangeMode.MONTH to strings.chartRangeMonth,
            ChartRangeMode.YEAR to strings.chartRangeYear
        )
    }
    val activeTabIdx = ranges.indexOfFirst { it.first == rangeMode }.coerceAtLeast(0)

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.BarChart,
            title = strings.insightsWeeklyCompare,
            badgeText = formatChartMinutes(periodTotalMin, strings.commonMinShort),
            badgeColor = colors.accentStart
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Smooth sliding segmented switcher: Day · Week · Month · Year
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .height(38.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(colors.pillBg)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                .padding(3.dp)
        ) {
            val tabWidth = maxWidth / ranges.size
            val indicatorOffset by animateDpAsState(
                targetValue = tabWidth * activeTabIdx,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "chartRangeIndicator"
            )
            Box(
                modifier = Modifier
                    .offset(x = indicatorOffset)
                    .width(tabWidth)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(11.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(colors.accentStart, colors.accentEnd)
                        )
                    )
            )
            Row(modifier = Modifier.fillMaxSize()) {
                ranges.forEach { (mode, label) ->
                    val isSelected = mode == rangeMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(11.dp))
                            .clickable {
                                if (rangeMode != mode) {
                                    rangeMode = mode
                                    periodOffset = 0
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Prev / Period Label / Next controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable {
                        periodOffset -= 1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                shape = CircleShape,
                color = colors.pillBg,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = periodLabel,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
                if (rangeMode == ChartRangeMode.WEEK) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        LegendDotItem(color = colors.accentStart, label = strings.insightsThisWeek)
                        LegendDotItem(color = compareBarColor, label = strings.insightsLastWeek)
                    }
                }
            }

            val canGoNext = periodOffset < 0
            Surface(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(enabled = canGoNext) {
                        periodOffset += 1
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    },
                shape = CircleShape,
                color = if (canGoNext) colors.pillBg else colors.pillBg.copy(alpha = 0.4f),
                border = BorderStroke(1.dp, colors.cardBorder.copy(alpha = if (canGoNext) 1f else 0.4f))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = if (canGoNext) colors.textPrimary else colors.textSecondary.copy(alpha = 0.35f),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Floating tooltip pill displaying exact selected date/period, time & session count
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = colors.accentStart.copy(alpha = if (colors.isDark) 0.14f else 0.08f),
            border = BorderStroke(1.dp, colors.accentStart.copy(alpha = if (colors.isDark) 0.32f else 0.22f))
        ) {
            AnimatedContent(
                targetState = selectedBucket,
                transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },
                label = "chartTooltip"
            ) { bucket ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bucket.detailLabel,
                            color = colors.textPrimary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val sub = buildString {
                            append(String.format(locale, strings.chartSessionsFmt, bucket.sessionsCount))
                            if (rangeMode == ChartRangeMode.WEEK && bucket.compareMinutes > 0) {
                                val delta = bucket.minutes - bucket.compareMinutes
                                val sign = if (delta >= 0) "+" else ""
                                append(" · $sign$delta${strings.commonMinShort}")
                            } else if (!hasAnyData) {
                                append(" · ${strings.chartTapHint}")
                            }
                        }
                        Text(
                            text = sub,
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = colors.accentStart
                    ) {
                        Text(
                            text = formatChartMinutes(bucket.minutes, strings.commonMinShort),
                            color = Color.White,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Interactive tappable Canvas bars
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(142.dp)
                .pointerInput(buckets) {
                    detectTapGestures { tapOffset ->
                        if (buckets.isNotEmpty() && size.width > 0) {
                            val idx = ((tapOffset.x / size.width.toFloat()) * buckets.size)
                                .toInt()
                                .coerceIn(0, buckets.lastIndex)
                            if (idx != selectedBarIndex) {
                                selectedBarIndex = idx
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        }
                    }
                }
        ) {
            val w = size.width
            val h = size.height
            val count = buckets.size.coerceAtLeast(1)
            val colW = w / count.toFloat()
            val baseY = h - 4f
            val usableH = h - 14f
            val progress = barAnim.value
            val isGroupedWeek = rangeMode == ChartRangeMode.WEEK

            // Subtle guide lines
            drawLine(
                color = colors.cardBorder,
                start = Offset(0f, baseY),
                end = Offset(w, baseY),
                strokeWidth = 1.dp.toPx()
            )
            drawLine(
                color = colors.cardBorder.copy(alpha = 0.5f),
                start = Offset(0f, baseY - usableH * 0.5f),
                end = Offset(w, baseY - usableH * 0.5f),
                strokeWidth = 1.dp.toPx()
            )

            buckets.forEachIndexed { idx, bucket ->
                val cx = colW * (idx + 0.5f)
                val isSelected = idx == safeSelectedIdx

                if (isSelected) {
                    drawRoundRect(
                        color = colors.accentStart.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                        topLeft = Offset(colW * idx + 1.dp.toPx(), 0f),
                        size = Size((colW - 2.dp.toPx()).coerceAtLeast(4.dp.toPx()), baseY),
                        cornerRadius = CornerRadius(8.dp.toPx(), 8.dp.toPx())
                    )
                }

                if (isGroupedWeek) {
                    val barW = (colW * 0.28f).coerceIn(6.dp.toPx(), 14.dp.toPx())
                    val gap = 3.dp.toPx()
                    val lwFrac = if (bucket.compareMinutes > 0) {
                        (bucket.compareMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                    } else 0f
                    val lwH = usableH * lwFrac * progress
                    val lwLeft = cx - gap / 2f - barW
                    if (lwH > 0f) {
                        drawRoundRect(
                            color = if (isSelected) Color(0xFF38BDF8) else compareBarColor,
                            topLeft = Offset(lwLeft, baseY - lwH),
                            size = Size(barW, lwH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    } else {
                        drawRoundRect(
                            color = colors.pillBg,
                            topLeft = Offset(lwLeft, baseY - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }

                    val twFrac = if (bucket.minutes > 0) {
                        (bucket.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                    } else 0f
                    val twH = usableH * twFrac * progress
                    val twLeft = cx + gap / 2f
                    if (twH > 0f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isSelected) {
                                    listOf(colors.accentStart, colors.accentEnd)
                                } else {
                                    listOf(colors.accentStart.copy(alpha = 0.62f), colors.accentEnd.copy(alpha = 0.48f))
                                },
                                startY = baseY - twH,
                                endY = baseY
                            ),
                            topLeft = Offset(twLeft, baseY - twH),
                            size = Size(barW, twH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    } else {
                        drawRoundRect(
                            color = colors.pillBg,
                            topLeft = Offset(twLeft, baseY - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                } else {
                    val barW = when (rangeMode) {
                        ChartRangeMode.MONTH -> (colW * 0.62f).coerceIn(3.5.dp.toPx(), 9.dp.toPx())
                        ChartRangeMode.YEAR -> (colW * 0.56f).coerceIn(7.dp.toPx(), 16.dp.toPx())
                        else -> (colW * 0.46f).coerceIn(14.dp.toPx(), 28.dp.toPx())
                    }
                    val frac = if (bucket.minutes > 0) {
                        (bucket.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.05f, 1f)
                    } else 0f
                    val barH = usableH * frac * progress
                    val left = cx - barW / 2f
                    if (barH > 0f) {
                        drawRoundRect(
                            brush = Brush.verticalGradient(
                                colors = if (isSelected) {
                                    listOf(colors.accentStart, colors.accentEnd)
                                } else {
                                    listOf(colors.accentStart.copy(alpha = 0.56f), colors.accentEnd.copy(alpha = 0.40f))
                                },
                                startY = baseY - barH,
                                endY = baseY
                            ),
                            topLeft = Offset(left, baseY - barH),
                            size = Size(barW, barH),
                            cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                        )
                    } else {
                        drawRoundRect(
                            color = if (isSelected) colors.accentStart.copy(alpha = 0.45f) else colors.pillBg,
                            topLeft = Offset(left, baseY - 3.dp.toPx()),
                            size = Size(barW, 3.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                        )
                    }
                }
            }
        }

        // X-axis labels row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 6.dp)
        ) {
            buckets.forEachIndexed { idx, bucket ->
                val isSelected = idx == safeSelectedIdx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(6.dp))
                        .clickable {
                            selectedBarIndex = idx
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                        .padding(vertical = 3.dp),
                    contentAlignment = Alignment.Center
                ) {
                    if (bucket.showAxisLabel || isSelected) {
                        Text(
                            text = bucket.shortLabel,
                            color = if (isSelected) colors.accentStart else colors.textSecondary,
                            fontSize = if (rangeMode == ChartRangeMode.MONTH) 9.5.sp else 10.5.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegendDotItem(color: Color, label: String) {
    val colors = StudyFlowTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// 3. 90-Day Activity Heatmap (15 cols x 6 rows = 90 days)
// ---------------------------------------------------------------------------

@Composable
private fun ActivityHeatmapCard(heatmapDays: List<HeatmapDayCell>) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val safeDays = remember(heatmapDays) {
        val raw = if (heatmapDays.size >= 84) {
            heatmapDays.takeLast(84)
        } else {
            val pad = List(84 - heatmapDays.size) { HeatmapDayCell("", "${it + 1}", 0, 0, false) }
            pad + heatmapDays
        }
        raw
    }
    var selectedIdx by remember { mutableIntStateOf(safeDays.lastIndex.coerceAtLeast(0)) }
    val selectedCell = safeDays.getOrElse(selectedIdx) { safeDays.last() }
    val frozenColor = Color(0xFF38BDF8)

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.GridView,
            title = strings.insightsHeatmap12Weeks,
            badgeText = if (selectedCell.isFrozen) {
                strings.insightsProtectedToday
            } else {
                "${selectedCell.minutes}${strings.commonMinShort}"
            },
            badgeColor = if (selectedCell.isFrozen) frozenColor else colors.accentStart
        )
        Spacer(modifier = Modifier.height(12.dp))

        // Crisp 12-Week (84-day) GitHub-style Study Consistency Heatmap: 12 columns x 7 rows
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            for (row in 0 until 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 12) {
                        val idx = col * 7 + row
                        val cell = safeDays[idx]
                        val isSelected = idx == selectedIdx
                        val shadeColor = when (cell.intensity) {
                            0 -> colors.pillBg
                            1 -> colors.accentStart.copy(alpha = 0.24f)
                            2 -> colors.accentStart.copy(alpha = 0.48f)
                            3 -> colors.accentStart.copy(alpha = 0.74f)
                            else -> colors.accentStart
                        }
                        val borderColor = when {
                            isSelected -> colors.textPrimary
                            cell.isFrozen -> frozenColor
                            else -> Color.Transparent
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(RoundedCornerShape(4.dp))
                                .background(shadeColor)
                                .then(
                                    if (borderColor != Color.Transparent) {
                                        Modifier.border(
                                            width = if (isSelected) 1.6.dp else 1.2.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable {
                                    selectedIdx = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = when {
                    selectedCell.isFrozen && selectedCell.minutes > 0 ->
                        "${selectedCell.displayDate} · ${selectedCell.minutes}m · Freeze applied"
                    selectedCell.isFrozen ->
                        "${selectedCell.displayDate} · Freeze applied"
                    else ->
                        "${selectedCell.displayDate} · ${StudyFlowUiState.formatMinutesCompact(selectedCell.minutes)} focused"
                },
                color = colors.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.weight(1f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(text = strings.insightsLess, color = colors.textSecondary, fontSize = 9.5.sp)
                listOf(0f, 0.24f, 0.45f, 0.72f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (alpha == 0f) colors.pillBg else colors.accentStart.copy(alpha = alpha))
                    )
                }
                Text(text = strings.insightsMore, color = colors.textSecondary, fontSize = 9.5.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 4. Time by Subject Donut Chart
// ---------------------------------------------------------------------------

@Composable
private fun SubjectDonutCard(slices: List<SubjectTimeSlice>) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val totalMinutes = remember(slices) { slices.sumOf { it.minutes } }
    val sweepAnim = remember { Animatable(0f) }

    LaunchedEffect(slices) {
        sweepAnim.snapTo(0f)
        sweepAnim.animateTo(1f, tween(680, easing = FastOutSlowInEasing))
    }

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.PieChart,
            title = strings.insightsSubjectDonut,
            badgeText = "${slices.size}"
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(
                modifier = Modifier.size(116.dp),
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val strokeW = 14.dp.toPx()
                    val diameter = minOf(size.width, size.height) - strokeW
                    val topLeft = Offset((size.width - diameter) / 2f, (size.height - diameter) / 2f)
                    val arcSize = Size(diameter, diameter)

                    // Base ring
                    drawArc(
                        color = colors.pillBg,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = strokeW)
                    )

                    if (totalMinutes > 0 && slices.isNotEmpty()) {
                        val animFrac = sweepAnim.value
                        var startAngle = -90f
                        val gapDeg = if (slices.size > 1) 2.5f else 0f
                        slices.forEach { slice ->
                            val rawSweep = (slice.minutes.toFloat() / totalMinutes.toFloat()) * 360f
                            val drawnSweep = (rawSweep - gapDeg).coerceAtLeast(1.5f) * animFrac
                            drawArc(
                                color = Color(slice.colorHex),
                                startAngle = startAngle,
                                sweepAngle = drawnSweep,
                                useCenter = false,
                                topLeft = topLeft,
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Butt)
                            )
                            startAngle += rawSweep
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = StudyFlowUiState.formatMinutesCompact(totalMinutes),
                        color = colors.textPrimary,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.insightsLogged,
                        color = colors.textSecondary,
                        fontSize = 10.sp
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                if (slices.isEmpty()) {
                    Text(
                        text = strings.insightsDonutEmpty,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                } else {
                    slices.take(5).forEach { slice ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(Color(slice.colorHex))
                                )
                                Text(
                                    text = slice.label,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Text(
                                text = "${StudyFlowUiState.formatMinutesCompact(slice.minutes)} · ${slice.percentage}%",
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    if (slices.size > 5) {
                        Text(
                            text = strings.insightsMoreSubjectsFmt.format(slices.size - 5),
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }
        }
        if (slices.isNotEmpty()) {
            Spacer(modifier = Modifier.height(14.dp))
            Column(verticalArrangement = Arrangement.spacedBy(7.dp)) {
                val maxSliceMin = slices.maxOf { it.minutes }.coerceAtLeast(1)
                slices.take(5).forEach { slice ->
                    val frac = (slice.minutes.toFloat() / maxSliceMin.toFloat()).coerceIn(0.05f, 1f)
                    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = slice.label,
                                color = colors.textPrimary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "${StudyFlowUiState.formatMinutesCompact(slice.minutes)} (${slice.percentage}%)",
                                color = colors.textSecondary,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                                .background(colors.pillBg)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(frac * sweepAnim.value)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(Color(slice.colorHex))
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5A. Peak Study Hours Card
// ---------------------------------------------------------------------------

@Composable
private fun PeakHoursCard(
    buckets: List<PeakHourBucket>,
    peakIndex: Int,
    sessions: List<StudySessionLog> = emptyList()
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var modeIndex by remember { mutableIntStateOf(0) } // 0=Daily, 1=Weekly Avg, 2=Monthly Avg
    var selectedSlot by remember { mutableIntStateOf(-1) }
    val modeLabels = remember { listOf("Daily", "Weekly Avg", "Monthly Avg") }

    val computedBuckets = remember(modeIndex, sessions, buckets) {
        val todayCal = Calendar.getInstance()
        val todayKey = dayKeyFromCal(todayCal)
        val weekKeys = (0 until 7).map { offset ->
            val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            dayKeyFromCal(c)
        }.toSet()
        val monthKeys = (0 until 30).map { offset ->
            val c = (todayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -offset) }
            dayKeyFromCal(c)
        }.toSet()

        val (filtered, divisor) = when (modeIndex) {
            0 -> sessions.filter { it.dayKey == todayKey } to 1
            1 -> sessions.filter { it.dayKey in weekKeys } to 7
            else -> sessions.filter { it.dayKey in monthKeys } to 30
        }

        var morning = 0
        var afternoon = 0
        var evening = 0
        var night = 0
        filtered.forEach { sess ->
            when (sess.hourOfDay) {
                in 5..11 -> morning += sess.durationMinutes
                in 12..16 -> afternoon += sess.durationMinutes
                in 17..20 -> evening += sess.durationMinutes
                else -> night += sess.durationMinutes
            }
        }
        val list = listOf(
            PeakHourBucket("Morning", "5–11 AM", Math.round(morning.toFloat() / divisor)),
            PeakHourBucket("Afternoon", "12–4 PM", Math.round(afternoon.toFloat() / divisor)),
            PeakHourBucket("Evening", "5–8 PM", Math.round(evening.toFloat() / divisor)),
            PeakHourBucket("Night", "9 PM–4 AM", Math.round(night.toFloat() / divisor))
        )
        val maxVal = list.maxOfOrNull { it.minutes } ?: 0
        val bestIdx = if (maxVal > 0) list.indexOfFirst { it.minutes == maxVal } else -1
        list to bestIdx
    }

    val safeBuckets = computedBuckets.first
    val activePeakIndex = computedBuckets.second
    val totalMins = remember(safeBuckets) { safeBuckets.sumOf { it.minutes } }
    val maxMin = remember(safeBuckets) { safeBuckets.maxOf { it.minutes }.coerceAtLeast(15) }
    val peakLabel = if (activePeakIndex in safeBuckets.indices) safeBuckets[activePeakIndex].label else "—"

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.Schedule,
            title = strings.insightsPeakHours,
            badgeText = peakLabel,
            badgeColor = if (activePeakIndex >= 0) colors.warning else colors.textSecondary
        )
        Spacer(modifier = Modifier.height(10.dp))

        // Daily | Weekly Avg | Monthly Avg segmented pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(colors.pillBg)
                .border(1.dp, colors.cardBorder, RoundedCornerShape(12.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            modeLabels.forEachIndexed { idx, label ->
                val selected = modeIndex == idx
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(9.dp))
                        .background(
                            if (selected) Brush.horizontalGradient(listOf(colors.accentStart, colors.accentEnd))
                            else Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                        )
                        .clickable {
                            modeIndex = idx
                            selectedSlot = -1
                        }
                        .padding(vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = label,
                        color = if (selected) Color.White else colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            safeBuckets.forEachIndexed { idx, bucket ->
                val isPeak = idx == activePeakIndex && bucket.minutes > 0
                val isSelected = selectedSlot == idx
                val frac = (bucket.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
                val sharePct = if (totalMins > 0) ((bucket.minutes * 100f) / totalMins).toInt() else 0
                val valueLabel = if (modeIndex == 0) {
                    StudyFlowUiState.formatMinutesCompact(bucket.minutes)
                } else {
                    "${StudyFlowUiState.formatMinutesCompact(bucket.minutes)}/d"
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(if (isSelected) colors.accentStart.copy(alpha = 0.08f) else Color.Transparent)
                        .clickable { selectedSlot = if (selectedSlot == idx) -1 else idx }
                        .padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = bucket.label,
                                color = if (isPeak || isSelected) colors.textPrimary else colors.textSecondary,
                                fontSize = 12.5.sp,
                                fontWeight = if (isPeak || isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                            Text(
                                text = bucket.subLabel,
                                color = colors.textSecondary.copy(alpha = 0.72f),
                                fontSize = 10.5.sp
                            )
                        }
                        Text(
                            text = if (isSelected && totalMins > 0) "$valueLabel · $sharePct%" else valueLabel,
                            color = if (isPeak) colors.warning else if (isSelected) colors.accentStart else colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.pillBg)
                    ) {
                        if (frac > 0f) {
                            Box(
                                modifier = Modifier
                                    .fillMaxHeight()
                                    .fillMaxWidth(frac.coerceAtLeast(0.04f))
                                    .clip(RoundedCornerShape(50))
                                    .background(
                                        if (isPeak) {
                                            Brush.horizontalGradient(listOf(colors.warning, colors.accentStart))
                                        } else {
                                            Brush.horizontalGradient(
                                                listOf(
                                                    colors.accentStart.copy(alpha = 0.65f),
                                                    colors.accentEnd.copy(alpha = 0.65f)
                                                )
                                            )
                                        }
                                    )
                            )
                        }
                    }
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 5B. 7-Day Tasks Completed Mini Bar Chart
// ---------------------------------------------------------------------------

@Composable
private fun WeeklyTasksCard(days: List<DailyTaskCount>) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val safeDays = remember(days) {
        if (days.size == 7) days else List(7) { DailyTaskCount("-", "", 0) }
    }
    val totalTasks = remember(safeDays) { safeDays.sumOf { it.completedCount } }
    val maxCount = remember(safeDays) { safeDays.maxOf { it.completedCount }.coerceAtLeast(3) }

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.TaskAlt,
            title = strings.insightsTasks7Day,
            badgeText = "$totalTasks ${strings.tasksCompleted.lowercase()}",
            badgeColor = if (totalTasks > 0) colors.success else colors.textSecondary
        )
        Spacer(modifier = Modifier.height(12.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(86.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            safeDays.forEach { day ->
                val frac = if (day.completedCount > 0) {
                    (day.completedCount.toFloat() / maxCount.toFloat()).coerceIn(0.14f, 1f)
                } else {
                    0f
                }
                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Bottom
                ) {
                    if (day.completedCount > 0) {
                        Text(
                            text = "${day.completedCount}",
                            color = colors.success,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.58f)
                                .fillMaxHeight(if (frac > 0f) frac else 0.08f)
                                .clip(RoundedCornerShape(6.dp))
                                .background(
                                    if (frac > 0f) colors.success else colors.pillBg
                                )
                        )
                    }
                    Spacer(modifier = Modifier.height(5.dp))
                    Text(
                        text = day.dayLabel,
                        color = colors.textSecondary,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
        }
        if (totalTasks == 0) {
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = strings.insightsTasksEmpty,
                color = colors.textSecondary,
                fontSize = 11.5.sp
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 6. Streak Status & Streak Rescue Card
// ---------------------------------------------------------------------------

@Composable
private fun StreakRescueCard(
    currentStreak: Int,
    longestStreak: Int,
    streakFreezes: Int,
    isTodayFrozen: Boolean,
    onApplyStreakFreeze: () -> Boolean,
    freezeAdWatchedToday: Boolean,
    onWatchFreezeAd: () -> Unit,
    onOpenShop: () -> Unit,
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val iceBlue = Color(0xFF38BDF8)

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.LocalFireDepartment,
            title = strings.insightsStreakRescue,
            badgeText = if (isTodayFrozen) strings.insightsProtectedToday else "$streakFreezes ${strings.insightsFreezes}",
            badgeColor = if (isTodayFrozen || streakFreezes > 0) iceBlue else colors.warning
        )
        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            StreakMetricBox(
                label = strings.insightsCurrent,
                value = "$currentStreak${strings.commonDayShort}",
                accent = colors.warning,
                modifier = Modifier.weight(1f)
            )
            StreakMetricBox(
                label = strings.insightsLongest,
                value = "$longestStreak${strings.commonDayShort}",
                accent = colors.accentStart,
                modifier = Modifier.weight(1f)
            )
            StreakMetricBox(
                label = strings.insightsFreezes,
                value = "$streakFreezes",
                accent = iceBlue,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        when {
            isTodayFrozen -> {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(50),
                    color = iceBlue.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, iceBlue.copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 11.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = iceBlue,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = strings.insightsProtectedToday,
                            color = iceBlue,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
            streakFreezes > 0 -> {
                GradientPillButton(
                    onClick = {
                        val applied = onApplyStreakFreeze()
                        if (applied) {
                            onShowToast(strings.insightsProtectedToday)
                        } else {
                            onShowToast(strings.insightsProtectedToday)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AcUnit,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = strings.insightsApplyFreezeFmt.format(streakFreezes),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!freezeAdWatchedToday) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .clickable { onWatchFreezeAd() },
                            shape = RoundedCornerShape(50),
                            color = Color(0xFF38BDF8).copy(alpha = 0.16f),
                            border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 11.dp),
                                horizontalArrangement = Arrangement.Center,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayCircle,
                                    contentDescription = null,
                                    tint = Color(0xFF38BDF8),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.adWatchFreezeBtn,
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(50))
                            .clickable { onOpenShop() },
                        shape = RoundedCornerShape(50),
                        color = colors.pillActiveBg,
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 11.dp),
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = strings.insightsGetFreezeInShop,
                                color = colors.accentStart,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StreakMetricBox(
    label: String,
    value: String,
    accent: Color,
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
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                color = accent,
                fontSize = 19.sp,
                fontWeight = FontWeight.ExtraBold
            )
            Text(
                text = label,
                color = colors.textSecondary,
                fontSize = 10.5.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

// ---------------------------------------------------------------------------
// 7. Weekly Report Card (PNG) Generator — Always Dark Midnight Aurora PNG
// ---------------------------------------------------------------------------

@Composable
private fun WeeklyReportCardSection(
    thisWeekReport: WeeklyReportData,
    lastWeekReport: WeeklyReportData,
    onReportSaved: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var showThisWeek by remember { mutableStateOf(true) }
    var isExporting by remember { mutableStateOf(false) }

    val selectedReport = if (showThisWeek) thisWeekReport else lastWeekReport

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.Share,
            title = strings.insightsReportCard,
            badgeText = "1080×1350 PNG"
        )
        Spacer(modifier = Modifier.height(12.dp))

        // This Week / Last Week Toggle Pills
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReportWeekTogglePill(
                label = strings.insightsThisWeek,
                selected = showThisWeek,
                onClick = { showThisWeek = true },
                modifier = Modifier.weight(1f)
            )
            ReportWeekTogglePill(
                label = strings.insightsLastWeek,
                selected = !showThisWeek,
                onClick = { showThisWeek = false },
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Live Dark Midnight Aurora Miniature Preview (matches exported PNG)
        DarkAuroraReportPreview(report = selectedReport)

        Spacer(modifier = Modifier.height(12.dp))

        // Share PNG & Save Image buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            GradientPillButton(
                enabled = !isExporting,
                onClick = {
                    isExporting = true
                    val posterTheme = com.mayank.studyflow.ui.insights.PosterThemeColors(
                        bgTop = colors.bgPrimary.toArgb(),
                        bgMid = colors.bgSecondary.toArgb(),
                        bgBottom = colors.bgPrimary.toArgb(),
                        cardFill = colors.cardSurfaceElevated.toArgb(),
                        cardStroke = colors.cardBorder.toArgb(),
                        inkPrimary = colors.textPrimary.toArgb(),
                        inkSecondary = colors.textSecondary.toArgb(),
                        accentStart = colors.accentStart.toArgb(),
                        accentEnd = colors.accentEnd.toArgb(),
                        isLight = colors.isLight
                    )
                    scope.launch {
                        val res = withContext(Dispatchers.Default) {
                            WeeklyReportCardGenerator.shareReportPng(context, selectedReport, posterTheme)
                        }
                        isExporting = false
                        res.onFailure {
                            onShowToast(strings.insightsReportFailed)
                        }
                    }
                },
                modifier = Modifier.weight(1f),
                horizontalPadding = 12.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Share,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = if (isExporting) "..." else "Share 9:16",
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }

            Surface(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(50))
                    .clickable(enabled = !isExporting) {
                        isExporting = true
                        val posterTheme = com.mayank.studyflow.ui.insights.PosterThemeColors(
                            bgTop = colors.bgPrimary.toArgb(),
                            bgMid = colors.bgSecondary.toArgb(),
                            bgBottom = colors.bgPrimary.toArgb(),
                            cardFill = colors.cardSurfaceElevated.toArgb(),
                            cardStroke = colors.cardBorder.toArgb(),
                            inkPrimary = colors.textPrimary.toArgb(),
                            inkSecondary = colors.textSecondary.toArgb(),
                            accentStart = colors.accentStart.toArgb(),
                            accentEnd = colors.accentEnd.toArgb(),
                            isLight = colors.isLight
                        )
                        scope.launch {
                            val res = withContext(Dispatchers.IO) {
                                WeeklyReportCardGenerator.saveReportPngToGallery(context, selectedReport, posterTheme)
                            }
                            isExporting = false
                            res.onSuccess {
                                onShowToast(strings.insightsReportSaved)
                                onReportSaved()
                            }.onFailure {
                                onShowToast(strings.insightsReportFailed)
                            }
                        }
                    },
                shape = RoundedCornerShape(50),
                color = colors.pillBg,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = colors.textPrimary,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.insightsSaveImage,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun TodayFocusCardSection(
    state: StudyFlowUiState,
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var useLightStyle by remember(state.isDarkTheme) { mutableStateOf(!state.isDarkTheme) }
    var isSharing by remember { mutableStateOf(false) }

    GlassCard(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp)) {
        SectionHeaderRow(
            icon = Icons.Rounded.Bolt,
            title = strings.dailyCardTitle,
            badgeText = "9:16 Story PNG"
        )
        Spacer(modifier = Modifier.height(10.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(50))
                .background(colors.pillBg)
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            ReportWeekTogglePill(
                label = strings.dailyCardLight,
                selected = useLightStyle,
                onClick = { useLightStyle = true },
                modifier = Modifier.weight(1f)
            )
            ReportWeekTogglePill(
                label = strings.dailyCardDark,
                selected = !useLightStyle,
                onClick = { useLightStyle = false },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(12.dp))
        GradientPillButton(
            enabled = !isSharing,
            onClick = {
                isSharing = true
                val matchesActive = useLightStyle == colors.isLight
                val posterTheme = if (matchesActive) {
                    com.mayank.studyflow.ui.insights.PosterThemeColors(
                        bgTop = colors.bgPrimary.toArgb(),
                        bgMid = colors.bgSecondary.toArgb(),
                        bgBottom = colors.bgPrimary.toArgb(),
                        cardFill = colors.cardSurfaceElevated.toArgb(),
                        cardStroke = colors.cardBorder.toArgb(),
                        inkPrimary = colors.textPrimary.toArgb(),
                        inkSecondary = colors.textSecondary.toArgb(),
                        accentStart = colors.accentStart.toArgb(),
                        accentEnd = colors.accentEnd.toArgb(),
                        isLight = colors.isLight
                    )
                } else {
                    com.mayank.studyflow.ui.insights.PosterThemeColors.defaultFor(useLightStyle)
                }
                val weekMins = state.insights.thisWeekReport.dailyMinutes
                val weekLbls = state.insights.thisWeekReport.dayLabels
                scope.launch {
                    val res = withContext(Dispatchers.Default) {
                        DailyMomentumCardGenerator.shareDailyCardPng(
                            context = context,
                            todayMinutes = state.todayMinutes,
                            dailyGoalMinutes = state.dailyGoalMinutes,
                            streakDays = state.streakDays,
                            focusScore = state.insights.focusScore,
                            level = state.insights.thisWeekReport.level,
                            rankName = state.insights.thisWeekReport.rankName,
                            isLightStyle = useLightStyle,
                            weeklyMinutes = weekMins,
                            weeklyLabels = weekLbls,
                            themeColors = posterTheme
                        )
                    }
                    isSharing = false
                    res.onFailure { onShowToast(strings.dailyCardFailed) }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(
                imageVector = Icons.Rounded.Share,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = if (isSharing) "..." else strings.dailyCardShareBtn,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun ReportWeekTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val bg by animateColorAsState(
        targetValue = if (selected) colors.accentStart else Color.Transparent,
        animationSpec = tween(180),
        label = "reportToggleBg"
    )
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(bg)
            .clickable { onClick() }
            .padding(vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) Color.White else colors.textSecondary,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
private fun DarkAuroraReportPreview(report: WeeklyReportData) {
    val strings = LocalAppStrings.current
    val maxDayMin = remember(report.dailyMinutes) {
        (report.dailyMinutes.maxOrNull() ?: 0).coerceAtLeast(30)
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF060912), Color(0xFF0D1428), Color(0xFF070B14))
                )
            )
            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    StudyFlowLogo(size = 24.dp)
                    Row {
                        Text("Study", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                        Text("Flow", color = Color(0xFFF43F5E), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color(0x26F43F5E),
                    border = BorderStroke(1.dp, Color(0x66F43F5E))
                ) {
                    Text(
                        text = "${strings.headerLevelShort} ${report.level} · ${report.lifetimeXp} XP",
                        color = Color(0xFFFBBF24),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Bottom
            ) {
                Column {
                    Text(
                        text = report.title.uppercase(Locale.US),
                        color = Color(0xFF94A3B8),
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp
                    )
                    Text(
                        text = StudyFlowUiState.formatMinutesCompact(report.totalMinutes),
                        color = Color.White,
                        fontSize = 26.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    Text(
                        text = report.dateRangeLabel.ifBlank { strings.insightsReportCard },
                        color = Color(0xFF94A3B8),
                        fontSize = 10.5.sp
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    PreviewStatChip(value = "${report.sessionsCount}", label = strings.insightsReportSessionsShort, accent = Color(0xFFF43F5E))
                    PreviewStatChip(value = "${report.activeDays}/7", label = strings.commonDays, accent = Color(0xFF34D399))
                    PreviewStatChip(value = "${report.streakDays}${strings.commonDayShort}", label = strings.insightsReportStreakShort, accent = Color(0xFFFB923C))
                }
            }

            // Miniature Mon–Sun bar strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(40.dp),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                for (i in 0 until 7) {
                    val mins = report.dailyMinutes.getOrElse(i) { 0 }
                    val frac = if (mins > 0) (mins.toFloat() / maxDayMin.toFloat()).coerceIn(0.15f, 1f) else 0f
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(0.65f)
                                    .fillMaxHeight(if (frac > 0f) frac else 0.14f)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(
                                        if (frac > 0f) Color(0xFFF43F5E) else Color(0x1EFFFFFF)
                                    )
                            )
                        }
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = report.dayLabels.getOrElse(i) { "" }.take(1),
                            color = Color(0xFF94A3B8),
                            fontSize = 9.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewStatChip(value: String, label: String, accent: Color) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = Color(0xAA131A2C),
        border = BorderStroke(1.dp, Color(0x26FFFFFF))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(text = value, color = accent, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            Text(text = label, color = Color(0xFF94A3B8), fontSize = 8.5.sp)
        }
    }
}

// ---------------------------------------------------------------------------
// 8. Recent Sessions History Row
// ---------------------------------------------------------------------------

@Composable
private fun SessionHistoryRow(session: StudySessionLog) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val formatter = remember { SimpleDateFormat("MMM d · h:mm a", Locale.getDefault()) }
    val dateText = remember(session.timestampMs) {
        if (session.timestampMs > 0L) formatter.format(Date(session.timestampMs)) else session.dayKey
    }
    val subjectColor = session.subjectColorHex?.let { Color(it) } ?: colors.accentStart
    val titleText = session.taskTitle?.takeIf { it.isNotBlank() }
        ?: session.subjectName?.takeIf { it.isNotBlank() }
        ?: strings.fsTitleFocus

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .clip(CircleShape)
                    .background(subjectColor)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = titleText,
                    color = colors.textPrimary,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!session.subjectName.isNullOrBlank()) {
                        Text(
                            text = session.subjectName,
                            color = subjectColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(text = "·", color = colors.textSecondary, fontSize = 11.sp)
                    }
                    Text(
                        text = dateText,
                        color = colors.textSecondary,
                        fontSize = 11.sp
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = StudyFlowUiState.formatMinutesCompact(session.durationMinutes),
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold
                )
                if (session.xpEarned > 0) {
                    Text(
                        text = "+${session.xpEarned} XP",
                        color = colors.warning,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

private fun formatScreenTimeDuration(minutes: Int): String {
    val safe = minutes.coerceAtLeast(0)
    val hrs = safe / 60
    val mins = safe % 60
    return if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
}

private fun usageDrawableToBitmap(drawable: Drawable?): ImageBitmap? {
    drawable ?: return null
    return try {
        val w = drawable.intrinsicWidth.coerceIn(48, 96)
        val h = drawable.intrinsicHeight.coerceIn(48, 96)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}

@Composable
private fun TodayScreenTimeCard() {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val isLight = !colors.isDark

    var hasUsageAccess by remember { mutableStateOf(PermissionsHelper.hasUsageAccess(context)) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var summary by remember { mutableStateOf(ScreenTimeSummary()) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                hasUsageAccess = PermissionsHelper.hasUsageAccess(context)
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(hasUsageAccess, refreshTick) {
        if (hasUsageAccess) {
            val loaded = withContext(Dispatchers.IO) {
                BlockerStore.getTodayScreenTimeSummary(context)
            }
            summary = loaded
        } else {
            summary = ScreenTimeSummary()
        }
    }

    val productiveColor = if (isLight) Color(0xFF059669) else Color(0xFF34D399)
    val distractingColor = if (isLight) Color(0xFFE11D48) else Color(0xFFFB7185)
    val otherColor = if (isLight) Color(0xFF94A3B8) else Color(0xFF64748B)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp)
    ) {
        if (!hasUsageAccess) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(colors.accentStart.copy(alpha = if (isLight) 0.12f else 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.screenTimeEnableTitle,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.screenTimeEnableBody,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 15.5.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            GradientPillButton(
                onClick = { PermissionsHelper.openUsageAccessSettings(context) },
                modifier = Modifier.fillMaxWidth(),
                verticalPadding = 10.dp
            ) {
                Icon(
                    imageVector = Icons.Rounded.Smartphone,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = strings.screenTimeEnableBtn,
                    color = Color.White,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        } else {
            SectionHeaderRow(
                icon = Icons.Rounded.Smartphone,
                title = strings.screenTimeTitle,
                badgeText = formatScreenTimeDuration(summary.totalMinutes)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = strings.screenTimeSubtitle,
                color = colors.textSecondary,
                fontSize = 11.5.sp
            )

            Spacer(modifier = Modifier.height(12.dp))

            if (summary.totalMinutes <= 0) {
                Text(
                    text = strings.screenTimeNoUsageYet,
                    color = colors.textSecondary,
                    fontSize = 12.sp
                )
            } else {
                val total = summary.totalMinutes.coerceAtLeast(1)
                val otherMinutes = (summary.totalMinutes - summary.productiveMinutes - summary.distractingMinutes)
                    .coerceAtLeast(0)
                val prodFrac = summary.productiveMinutes.toFloat() / total.toFloat()
                val distFrac = summary.distractingMinutes.toFloat() / total.toFloat()
                val otherFrac = otherMinutes.toFloat() / total.toFloat()

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Column {
                        Text(
                            text = strings.screenTimeTotalLabel,
                            color = colors.textSecondary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = formatScreenTimeDuration(summary.totalMinutes),
                            color = colors.textPrimary,
                            fontSize = 24.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = (-0.5).sp
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.screenTimeProductiveLabel,
                                color = colors.textSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = formatScreenTimeDuration(summary.productiveMinutes),
                                color = productiveColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = strings.screenTimeDistractingLabel,
                                color = colors.textSecondary,
                                fontSize = 10.sp
                            )
                            Text(
                                text = formatScreenTimeDuration(summary.distractingMinutes),
                                color = distractingColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(9.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (isLight) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.08f))
                ) {
                    if (prodFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(prodFrac.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(productiveColor)
                        )
                    }
                    if (distFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(distFrac.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(distractingColor)
                        )
                    }
                    if (otherFrac > 0f) {
                        Box(
                            modifier = Modifier
                                .weight(otherFrac.coerceAtLeast(0.02f))
                                .fillMaxHeight()
                                .background(otherColor.copy(alpha = if (isLight) 0.55f else 0.45f))
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    ScreenTimeLegendDot(
                        color = productiveColor,
                        label = "${strings.screenTimeProductiveLabel} ${formatScreenTimeDuration(summary.productiveMinutes)}"
                    )
                    ScreenTimeLegendDot(
                        color = distractingColor,
                        label = "${strings.screenTimeDistractingLabel} ${formatScreenTimeDuration(summary.distractingMinutes)}"
                    )
                    if (otherMinutes > 0) {
                        ScreenTimeLegendDot(
                            color = otherColor,
                            label = "${strings.screenTimeOtherLabel} ${formatScreenTimeDuration(otherMinutes)}"
                        )
                    }
                }

                if (summary.topApps.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(14.dp))
                    Text(
                        text = strings.screenTimeTopAppsTitle,
                        color = colors.textPrimary,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        summary.topApps.forEach { app ->
                            val iconBitmap = remember(app.packageName) { usageDrawableToBitmap(app.icon) }
                            val barColor = when {
                                app.isProductive -> productiveColor
                                app.isDistracting -> distractingColor
                                else -> colors.accentStart
                            }
                            val frac = (app.minutesToday.toFloat() / total.toFloat()).coerceIn(0.04f, 1f)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (iconBitmap != null) {
                                    Image(
                                        bitmap = iconBitmap,
                                        contentDescription = null,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(barColor.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Smartphone,
                                            contentDescription = null,
                                            tint = barColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = app.label,
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = formatScreenTimeDuration(app.minutesToday),
                                            color = colors.textSecondary,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(5.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(if (isLight) Color(0xFFE2E8F0) else Color.White.copy(alpha = 0.08f))
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(frac)
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(50))
                                                .background(barColor)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ScreenTimeLegendDot(color: Color, label: String) {
    val colors = StudyFlowTheme.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 10.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
