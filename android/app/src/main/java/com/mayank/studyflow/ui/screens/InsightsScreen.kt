package com.mayank.studyflow.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.NightsStay
import androidx.compose.material.icons.rounded.PieChart
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material.icons.rounded.WbTwilight
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.graphics.Path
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
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mayank.studyflow.PermissionsHelper
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.DailyTaskCount
import com.mayank.studyflow.data.EnergyCurveSnapshot
import com.mayank.studyflow.data.GhostPaceSnapshot
import com.mayank.studyflow.data.HeatmapDayCell
import com.mayank.studyflow.data.InsightsTimeRange
import com.mayank.studyflow.data.InsightsUiState
import com.mayank.studyflow.data.ScreenTimeSummary
import com.mayank.studyflow.data.SessionTimeSplitter
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.StudySessionLog
import com.mayank.studyflow.data.StudySubject
import com.mayank.studyflow.data.SubjectTimeSlice
import com.mayank.studyflow.data.WeeklyDayComparison
import com.mayank.studyflow.data.WeeklyReportData
import com.mayank.studyflow.ui.components.FocusGoalCalendarCard
import com.mayank.studyflow.ui.components.FocusTimeHorizontalBarsCard
import com.mayank.studyflow.ui.components.PomodoroRecordsTimelineCard
import com.mayank.studyflow.ui.components.ProjectTimeDistributionDonutCard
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
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Calendar
import java.util.Date
import java.util.Locale

/**
 * Pure Kotlin + Jetpack Compose Insights screen for StudyFlow (zero WebView, zero Modifier.blur).
 * All charts read animation state strictly inside Canvas draw lambdas for smooth 60-120fps rendering.
 */
private data class PeriodMetricsSummary(
    val range: InsightsTimeRange,
    val startDate: LocalDate,
    val elapsedDays: Int,
    val goalDays: Int,
    val totalMinutes: Int,
    val periodGoalMinutes: Int,
    val avgPerDayMinutes: Int,
    val consistencyPercent: Int,
    val daysGoalMet: Int,
    val periodSessions: List<StudySessionLog>,
    val completedSessions: Int,
    val interruptedSessions: Int,
    val completionRatePercent: Int,
    val avgSessionMinutes: Int,
    val avgFocusQualityRating: Float,
    val ratedSessionsCount: Int
)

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
    onApplySmartSchedule: (Float, List<com.mayank.studyflow.data.StudyBlock>) -> Unit = { _, _ -> },
    onShowToast: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val insights = state.insights
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current

    // Single global timeframe switcher driving every summary stat & primary chart
    var selectedRange by remember { mutableStateOf(InsightsTimeRange.WEEKLY) }
    val today = remember { SessionTimeSplitter.currentLocalDate() }

    val dailyGoalMin = state.dailyGoalMinutes.coerceAtLeast(30)

    val sessionsByDayKey = remember(state.sessionHistory) {
        state.sessionHistory.groupBy { it.dayKey }
    }

    val periodSummary = remember(
        selectedRange,
        today,
        sessionsByDayKey,
        state.sessionHistory,
        insights.dailyMinutesByDate,
        insights.sessionQualityStats,
        insights.avgFocusQualityRating,
        insights.ratedSessionsCount,
        dailyGoalMin
    ) {
        val startDate = when (selectedRange) {
            InsightsTimeRange.DAILY -> today
            InsightsTimeRange.WEEKLY -> today.minusDays(((today.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7).toLong())
            InsightsTimeRange.MONTHLY -> today.withDayOfMonth(1)
            InsightsTimeRange.YEARLY -> today.withDayOfYear(1)
        }
        val goalDays = when (selectedRange) {
            InsightsTimeRange.DAILY -> 1
            InsightsTimeRange.WEEKLY -> 7
            InsightsTimeRange.MONTHLY -> today.lengthOfMonth()
            InsightsTimeRange.YEARLY -> today.lengthOfYear()
        }
        val elapsedDays = (ChronoUnit.DAYS.between(startDate, today).toInt() + 1).coerceIn(1, goalDays)

        var totalMin = 0
        var daysMet = 0
        var cursor = startDate
        while (!cursor.isAfter(today)) {
            val key = cursor.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
            val fromHistory = sessionsByDayKey[key].orEmpty().sumOf { it.durationMinutes }
            val dayMins = maxOf(fromHistory, insights.dailyMinutesByDate[key] ?: 0)
            totalMin += dayMins
            if (dayMins >= dailyGoalMin) {
                daysMet += 1
            }
            cursor = cursor.plusDays(1)
        }

        val periodGoalMin = dailyGoalMin * goalDays
        val avgPerDayMin = (totalMin.toFloat() / elapsedDays.toFloat()).toInt()
        val consistencyPct = if (selectedRange == InsightsTimeRange.DAILY) {
            ((totalMin * 100f) / dailyGoalMin.toFloat()).toInt().coerceIn(0, 100)
        } else {
            ((daysMet * 100f) / elapsedDays.toFloat()).toInt().coerceIn(0, 100)
        }

        val filteredSessions = state.sessionHistory.filter { sess ->
            val d = SessionTimeSplitter.parseLocalDateOrNull(sess.dayKey) ?: return@filter false
            !d.isBefore(startDate) && !d.isAfter(today)
        }

        val completedCount = if (filteredSessions.isNotEmpty()) {
            filteredSessions.count { it.completedNormally }
        } else if (selectedRange == InsightsTimeRange.YEARLY) {
            insights.sessionQualityStats.completedSessions
        } else {
            0
        }
        val interruptedCount = if (filteredSessions.isNotEmpty()) {
            filteredSessions.count { !it.completedNormally }
        } else if (selectedRange == InsightsTimeRange.YEARLY) {
            insights.sessionQualityStats.abandonedSessions
        } else {
            0
        }
        val totalSessCount = completedCount + interruptedCount
        val completionPct = if (totalSessCount > 0) {
            ((completedCount * 100f) / totalSessCount.toFloat()).toInt().coerceIn(0, 100)
        } else {
            insights.sessionQualityStats.completionRatePercent
        }
        val avgSessMin = if (filteredSessions.isNotEmpty()) {
            filteredSessions.sumOf { it.durationMinutes } / filteredSessions.size
        } else if (selectedRange == InsightsTimeRange.YEARLY) {
            insights.sessionQualityStats.averageSessionMinutes
        } else {
            0
        }
        val ratedInPeriod = filteredSessions.filter { !it.isSplitSegment && it.focusQualityRating in 1..5 }
        val avgRating = if (ratedInPeriod.isNotEmpty()) {
            ratedInPeriod.map { it.focusQualityRating }.average().toFloat()
        } else if (selectedRange == InsightsTimeRange.YEARLY) {
            insights.avgFocusQualityRating
        } else {
            0f
        }
        val ratedCount = if (ratedInPeriod.isNotEmpty()) {
            ratedInPeriod.size
        } else if (selectedRange == InsightsTimeRange.YEARLY) {
            insights.ratedSessionsCount
        } else {
            0
        }

        PeriodMetricsSummary(
            range = selectedRange,
            startDate = startDate,
            elapsedDays = elapsedDays,
            goalDays = goalDays,
            totalMinutes = totalMin,
            periodGoalMinutes = periodGoalMin,
            avgPerDayMinutes = avgPerDayMin,
            consistencyPercent = consistencyPct,
            daysGoalMet = daysMet,
            periodSessions = filteredSessions,
            completedSessions = completedCount,
            interruptedSessions = interruptedCount,
            completionRatePercent = completionPct,
            avgSessionMinutes = avgSessMin,
            avgFocusQualityRating = avgRating,
            ratedSessionsCount = ratedCount
        )
    }

    val tipText = remember(insights.smartActionableTip, insights.consistencyStats) {
        if (insights.smartActionableTip.isNotBlank()) {
            insights.smartActionableTip
        } else if (insights.consistencyStats.peakSlotTotalMinutes > 0) {
            val hrs = insights.consistencyStats.peakSlotAvgMinutes / 60f
            val avgStr = if (hrs >= 1f) String.format(Locale.US, "%.1fh avg", hrs) else "${insights.consistencyStats.peakSlotAvgMinutes}m avg"
            "Peak focus is at ${insights.consistencyStats.peakSlotLabel} ($avgStr). Keep it up!"
        } else {
            "Start a focused session today to unlock personalized peak-hour insights."
        }
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 168.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Clean Top Header & Global Timeframe Switcher
        item(key = "insights_header") {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 2.dp)
                ) {
                    Text(
                        text = strings.insightsTitle,
                        color = colors.textPrimary,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = strings.insightsSubtitle,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                GlobalTimeframeSwitcher(
                    selectedRange = selectedRange,
                    onSelectRange = { selectedRange = it }
                )
            }
        }

        // Section 1 — Hero Summary Card (At-a-Glance)
        item(key = "hero_summary") {
            InsightsHeroSummaryCard(
                summary = periodSummary,
                streakDays = state.streakDays,
                dailyGoalMinutes = dailyGoalMin
            )
        }

        // Section 2 — One Smart Actionable Tip (Compact Banner)
        item(key = "smart_actionable_tip") {
            SmartActionableTipBanner(tip = tipText)
        }

        // Section 3 — Main Study Bar Graph Card (Focus Trend) + Ghost Mode marker
        item(key = "focus_trend_chart") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FocusTrendChartCard(
                    selectedRange = selectedRange,
                    sessions = state.sessionHistory,
                    weeklyComparison = insights.weeklyComparison,
                    dailyMinutesByDate = insights.dailyMinutesByDate
                )
                if (insights.ghostPace.caption.isNotBlank()) {
                    GhostPaceComparisonBanner(ghostPace = insights.ghostPace)
                }
            }
        }

        // Section 3b — Smart Energy Curve (smooth native Compose Canvas wave graph)
        item(key = "smart_energy_curve") {
            SmartEnergyCurveCard(curve = insights.energyCurve)
        }

        // Section 3c — Non-guilt Focus Debt & Weekend Recovery
        if (insights.recoveryBalanceMinutes > 0 || insights.isWeekendRecoveryActive) {
            item(key = "weekend_recovery_card") {
                WeekendRecoveryCard(
                    recoveryMinutes = insights.recoveryBalanceMinutes,
                    isWeekendActive = insights.isWeekendRecoveryActive,
                    comebackCount = state.personalization.comebackBadgeEarnedCount
                )
            }
        }

        // Section 4 — Productivity by Time of Day (2x2 Grid)
        item(key = "time_of_day_productivity") {
            TimeOfDayProductivityCard(
                selectedRange = selectedRange,
                periodSessions = periodSummary.periodSessions,
                elapsedDays = periodSummary.elapsedDays
            )
        }

        // Section 5 — Focus Heatmap Calendar (Forest-style)
        item(key = "heatmap_calendar") {
            ActivityHeatmapCard(
                selectedRange = selectedRange,
                dailyMinutesByDate = insights.dailyMinutesByDate,
                frozenDates = insights.frozenDatesSet,
                dailyGoalMinutes = dailyGoalMin,
                fallbackHeatmapDays = insights.heatmapDays
            )
        }

        // Section 6 — Compact 2-Column Metric Grid (Quality & Distractions)
        item(key = "quality_metrics_grid") {
            QualityMetricsGridCard(
                selectedRange = selectedRange,
                summary = periodSummary,
                currentStreak = state.streakDays,
                longestStreak = insights.longestStreakDays
            )
        }

        // Section 7 — Subject / Tag Breakdown
        item(key = "subject_breakdown") {
            SubjectBreakdownCard(
                selectedRange = selectedRange,
                sessions = periodSummary.periodSessions,
                subjects = state.subjects,
                fallbackSlices = if (selectedRange == InsightsTimeRange.YEARLY) insights.subjectSlices else emptyList()
            )
        }

        // Section 7b — Focus To-Do Style Reports (Pure Compose Canvas)
        item(key = "focus_todo_horizontal_bars") {
            FocusTimeHorizontalBarsCard(
                sessions = periodSummary.periodSessions,
                subjects = state.subjects
            )
        }
        item(key = "focus_todo_project_donut") {
            ProjectTimeDistributionDonutCard(
                sessions = periodSummary.periodSessions,
                subjects = state.subjects
            )
        }
        item(key = "focus_todo_pomodoro_records") {
            PomodoroRecordsTimelineCard(
                sessions = state.sessionHistory,
                subjects = state.subjects
            )
        }
        item(key = "focus_todo_goal_calendar") {
            FocusGoalCalendarCard(
                sessions = state.sessionHistory,
                dailyMinutesByDate = insights.dailyMinutesByDate,
                dailyGoalMinutes = dailyGoalMin
            )
        }

        // Subtle Divider Heading for Preserved Secondary Analytics & Actions
        item(key = "tools_and_history_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 8.dp, bottom = 2.dp, start = 2.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Tools & History",
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.4.sp
                )
                HorizontalDivider(
                    modifier = Modifier.weight(1f),
                    color = colors.cardBorder.copy(alpha = 0.7f)
                )
            }
        }

        // Preserved: On-Device StudyFlow Intelligence Daily Brief & 1-Tap Smart Schedule Builder
        item(key = "studyflow_intelligence_brief") {
            StudyFlowIntelligenceCard(
                state = state,
                onBuildTodayPlan = { hrs, blocks ->
                    onApplySmartSchedule(hrs, blocks)
                    val label = com.mayank.studyflow.data.StudyFlowUiState.formatHoursCompact(Math.round(hrs * 60f))
                    onShowToast("Added ${blocks.size} smart blocks ($label) to Plan & Calendar")
                },
                onOpenPlanTab = onOpenPlan,
                initiallyExpanded = false
            )
        }

        // Preserved: Exam Countdown Header Card
        item(key = "exam_countdown_header") {
            ExamCountdownHeaderCard(
                targets = state.planner.targets,
                dailyHoursLimit = state.planner.dailyHoursLimit,
                onClick = onOpenCalendar
            )
        }

        // Preserved: Focus Score Card (0-100 ring)
        item(key = "focus_score") {
            FocusScoreCard(insights = insights)
        }

        // Preserved: Today's Screen Time Summary Card (UsageStatsManager)
        item(key = "screen_time_summary") {
            TodayScreenTimeCard()
        }

        // Preserved: Compete / Global Leaderboard & Study Circles card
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

        // Preserved: Best Energy Insight Card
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

        // Preserved: 7-Day Tasks Completed
        item(key = "weekly_tasks") {
            WeeklyTasksCard(days = insights.weeklyTasksCompleted)
        }

        // Preserved: Streak Status & Streak Rescue Card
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

        // Preserved: Weekly Report Card (PNG) Generator
        item(key = "weekly_report_png") {
            WeeklyReportCardSection(
                thisWeekReport = insights.thisWeekReport,
                lastWeekReport = insights.lastWeekReport,
                onReportSaved = onReportSaved,
                onShowToast = onShowToast
            )
        }

        // Preserved: Today's Focus Card (1080×1080 PNG quick-share)
        item(key = "daily_momentum_card") {
            TodayFocusCardSection(
                state = state,
                onShowToast = onShowToast
            )
        }

        // Preserved: Recent Sessions History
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
// Global Timeframe Switcher & Hero Summary Card
// ---------------------------------------------------------------------------

private fun timeframeShortLabel(range: InsightsTimeRange): String = when (range) {
    InsightsTimeRange.DAILY -> "Today"
    InsightsTimeRange.WEEKLY -> "Week"
    InsightsTimeRange.MONTHLY -> "Month"
    InsightsTimeRange.YEARLY -> "Year"
}

private fun formatHoursOrMinutes(totalMin: Int): String {
    if (totalMin <= 0) return "0m"
    val h = totalMin / 60
    val m = totalMin % 60
    return when {
        h > 0 && m > 0 -> "${h}h ${m}m"
        h > 0 -> "${h}h"
        else -> "${m}m"
    }
}

private fun formatAvgPerDay(totalMin: Int): String {
    if (totalMin <= 0) return "0m"
    return if (totalMin >= 60) {
        String.format(Locale.US, "%.1fh", totalMin / 60f)
    } else {
        "${totalMin}m"
    }
}

@Composable
private fun GlobalTimeframeSwitcher(
    selectedRange: InsightsTimeRange,
    onSelectRange: (InsightsTimeRange) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val haptic = LocalHapticFeedback.current
    val ranges = remember { InsightsTimeRange.entries }
    val activeIdx = ranges.indexOf(selectedRange).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .height(42.dp)
            .clip(RoundedCornerShape(50))
            .background(colors.pillBg)
            .border(1.dp, colors.cardBorder, RoundedCornerShape(50))
            .padding(3.dp)
    ) {
        val tabWidth = maxWidth / ranges.size
        val indicatorOffset by animateDpAsState(
            targetValue = tabWidth * activeIdx,
            animationSpec = spring(
                dampingRatio = Spring.DampingRatioLowBouncy,
                stiffness = Spring.StiffnessMediumLow
            ),
            label = "globalTimeframeIndicator"
        )
        Box(
            modifier = Modifier
                .offset(x = indicatorOffset)
                .width(tabWidth)
                .fillMaxHeight()
                .clip(RoundedCornerShape(50))
                .background(
                    Brush.horizontalGradient(
                        listOf(colors.accentStart, colors.accentEnd)
                    )
                )
        )
        Row(modifier = Modifier.fillMaxSize()) {
            ranges.forEach { range ->
                val isSelected = range == selectedRange
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .clickable {
                            if (selectedRange != range) {
                                onSelectRange(range)
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = timeframeShortLabel(range),
                        color = if (isSelected) Color.White else colors.textSecondary,
                        fontSize = 12.5.sp,
                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }
    }
}

@Composable
private fun InsightsHeroSummaryCard(
    summary: PeriodMetricsSummary,
    streakDays: Int,
    dailyGoalMinutes: Int
) {
    val colors = StudyFlowTheme.colors
    val emerald = if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669)

    val goalFraction = if (summary.periodGoalMinutes > 0) {
        (summary.totalMinutes.toFloat() / summary.periodGoalMinutes.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val progressAnim = remember { Animatable(0f) }
    LaunchedEffect(goalFraction, summary.range) {
        progressAnim.animateTo(
            targetValue = goalFraction,
            animationSpec = tween(durationMillis = 560, easing = FastOutSlowInEasing)
        )
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        elevated = true,
        contentPadding = PaddingValues(horizontal = 18.dp, vertical = 18.dp)
    ) {
        AnimatedContent(
            targetState = summary,
            transitionSpec = {
                (fadeIn(tween(220)) + slideInVertically(tween(220)) { it / 10 }) togetherWith
                    (fadeOut(tween(150)) + slideOutVertically(tween(150)) { -it / 12 })
            },
            label = "heroSummaryTransition"
        ) { current ->
            val currentPct = if (current.periodGoalMinutes > 0) {
                ((current.totalMinutes * 100f) / current.periodGoalMinutes.toFloat()).toInt().coerceAtLeast(0)
            } else 0
            val currentCaption = when (current.range) {
                InsightsTimeRange.DAILY -> "Total focus today"
                InsightsTimeRange.WEEKLY -> "Total focus this week"
                InsightsTimeRange.MONTHLY -> "Total focus this month"
                InsightsTimeRange.YEARLY -> "Total focus this year"
            }
            val currentGoalLabel = when (current.range) {
                InsightsTimeRange.DAILY -> "${formatHoursOrMinutes(dailyGoalMinutes)} goal"
                InsightsTimeRange.WEEKLY -> "${formatHoursOrMinutes(current.periodGoalMinutes)} weekly goal"
                InsightsTimeRange.MONTHLY -> "${formatHoursOrMinutes(current.periodGoalMinutes)} monthly goal"
                InsightsTimeRange.YEARLY -> "${formatHoursOrMinutes(current.periodGoalMinutes)} yearly goal"
            }
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = currentCaption,
                            color = colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (currentPct >= 100) emerald.copy(alpha = 0.16f) else colors.accentStart.copy(alpha = 0.14f),
                            border = BorderStroke(
                                1.dp,
                                if (currentPct >= 100) emerald.copy(alpha = 0.36f) else colors.accentStart.copy(alpha = 0.28f)
                            )
                        ) {
                            Text(
                                text = "$currentPct% of goal",
                                color = if (currentPct >= 100) emerald else colors.accentStart,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Text(
                        text = formatHoursOrMinutes(current.totalMinutes),
                        color = colors.textPrimary,
                        fontSize = 38.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = (-1.1).sp,
                        lineHeight = 42.sp
                    )
                }

                // Slim progress bar vs. daily/period target
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(50))
                    ) {
                        val h = size.height
                        drawRoundRect(
                            color = colors.pillBg,
                            size = Size(size.width, h),
                            cornerRadius = CornerRadius(h / 2f, h / 2f)
                        )
                        val fillW = (size.width * progressAnim.value).coerceIn(0f, size.width)
                        if (fillW > 0f) {
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = if (currentPct >= 100) {
                                        listOf(colors.accentStart, emerald)
                                    } else {
                                        listOf(colors.accentStart, colors.accentEnd)
                                    }
                                ),
                                size = Size(fillW, h),
                                cornerRadius = CornerRadius(h / 2f, h / 2f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${currentPct}% of $currentGoalLabel",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (current.range != InsightsTimeRange.DAILY) {
                            Text(
                                text = "${current.daysGoalMet}/${current.elapsedDays} days met",
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }
                }

                HorizontalDivider(color = colors.cardBorder.copy(alpha = 0.6f))

                // Compact 3-column stat row: Streak · Avg / Day · Consistency
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Min),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    HeroStatColumn(
                        label = "Streak",
                        value = "${streakDays}d",
                        valueColor = if (streakDays > 0) (if (colors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)) else colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .background(colors.cardBorder.copy(alpha = 0.6f))
                    )
                    HeroStatColumn(
                        label = "Avg / Day",
                        value = formatAvgPerDay(current.avgPerDayMinutes),
                        valueColor = colors.textPrimary,
                        modifier = Modifier.weight(1f)
                    )
                    Box(
                        modifier = Modifier
                            .width(1.dp)
                            .fillMaxHeight()
                            .padding(vertical = 4.dp)
                            .background(colors.cardBorder.copy(alpha = 0.6f))
                    )
                    HeroStatColumn(
                        label = "Consistency",
                        value = "${current.consistencyPercent}%",
                        valueColor = if (current.consistencyPercent >= 70) emerald else colors.accentStart,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun HeroStatColumn(
    label: String,
    value: String,
    valueColor: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Column(
        modifier = modifier.padding(horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Text(
            text = value,
            color = valueColor,
            fontSize = 18.sp,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}

// ---------------------------------------------------------------------------
// 3. Focus Trend Bar Chart Card (180dp Canvas, Synced to Global Switcher)
// ---------------------------------------------------------------------------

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
private fun FocusTrendChartCard(
    selectedRange: InsightsTimeRange,
    sessions: List<StudySessionLog>,
    weeklyComparison: List<WeeklyDayComparison>,
    dailyMinutesByDate: Map<String, Int> = emptyMap()
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current

    // Reset browsing offset whenever global timeframe changes
    var periodOffset by remember(selectedRange) { mutableIntStateOf(0) }

    val locale = remember { Locale.getDefault() }
    val dayFullFmt = remember(locale) { SimpleDateFormat("EEE, MMM d", locale) }
    val dateHeaderFmt = remember(locale) { SimpleDateFormat("MMM d, yyyy", locale) }
    val shortRangeFmt = remember(locale) { SimpleDateFormat("MMM d", locale) }
    val monthHeaderFmt = remember(locale) { SimpleDateFormat("MMMM yyyy", locale) }
    val monthShortFmt = remember(locale) { SimpleDateFormat("MMM", locale) }

    val sessionsByDayKey = remember(sessions) { sessions.groupBy { it.dayKey } }

    val chartData = remember(selectedRange, periodOffset, sessionsByDayKey, weeklyComparison, dailyMinutesByDate, strings) {
        val now = Calendar.getInstance()
        when (selectedRange) {
            InsightsTimeRange.DAILY -> {
                val target = (now.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, periodOffset) }
                val targetKey = dayKeyFromCal(target)
                val dayLogs = sessionsByDayKey[targetKey].orEmpty()
                val dateLabel = if (periodOffset == 0) {
                    "Today · ${shortRangeFmt.format(target.time)}"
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
                        detailLabel = String.format(Locale.US, "%02d–%02d", startH, endH),
                        minutes = min,
                        sessionsCount = logs.size,
                        showAxisLabel = true
                    )
                }
                val defaultIdx = if (periodOffset == 0) {
                    (now.get(Calendar.HOUR_OF_DAY) / 4).coerceIn(0, 5)
                } else {
                    blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                }
                Triple(dateLabel, blocks, defaultIdx)
            }

            InsightsTimeRange.WEEKLY -> {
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
                        detailLabel = comp?.dayLabel ?: dayFullFmt.format(dayCal.time),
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

            InsightsTimeRange.MONTHLY -> {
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
                        detailLabel = shortRangeFmt.format(dayCal.time),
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

            InsightsTimeRange.YEARLY -> {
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
                    val shortMonth = monthShortFmt.format(mCal.time)
                    FocusChartBucket(
                        shortLabel = shortMonth.take(1),
                        detailLabel = shortMonth,
                        minutes = totalMonthMinutes,
                        sessionsCount = logs.size,
                        showAxisLabel = true
                    )
                }
                val defaultIdx = if (periodOffset == 0) {
                    now.get(Calendar.MONTH).coerceIn(0, 11)
                } else {
                    blocks.indices.maxByOrNull { blocks[it].minutes } ?: 0
                }
                Triple(yearVal.toString(), blocks, defaultIdx)
            }
        }
    }

    val (periodLabel, buckets, defaultSelectedIndex) = chartData
    var selectedBarIndex by remember(selectedRange, periodOffset) { mutableIntStateOf(defaultSelectedIndex) }
    val safeSelectedIdx = selectedBarIndex.coerceIn(0, (buckets.size - 1).coerceAtLeast(0))
    val selectedBucket = buckets.getOrElse(safeSelectedIdx) {
        FocusChartBucket("", periodLabel, 0, 0, 0)
    }

    val maxMinutes = remember(buckets) {
        buckets.maxOfOrNull { maxOf(it.minutes, it.compareMinutes) }?.coerceAtLeast(30) ?: 30
    }
    val compareBarColor = Color(0xFF38BDF8).copy(alpha = if (colors.isDark) 0.42f else 0.48f)

    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(selectedRange, periodOffset, buckets) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        // Clean header: "Focus Trend" on left + exact tapped readout in top-right (zero overlapping tooltips)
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
                        imageVector = Icons.Rounded.BarChart,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(16.dp)
                    )
                }
                Text(
                    text = "Focus Trend",
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            AnimatedContent(
                targetState = selectedBucket,
                transitionSpec = { fadeIn(tween(150)) togetherWith fadeOut(tween(100)) },
                label = "focusTrendReadout"
            ) { bucket ->
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accentStart.copy(alpha = if (colors.isDark) 0.16f else 0.10f),
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.28f))
                ) {
                    Text(
                        text = "${bucket.detailLabel} · ${formatChartMinutes(bucket.minutes, strings.commonMinShort)}",
                        color = colors.accentStart,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Compact Prev / Period Label / Next controls
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Surface(
                modifier = Modifier
                    .size(30.dp)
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
                        modifier = Modifier.size(17.dp)
                    )
                }
            }

            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = periodLabel,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                if (selectedRange == InsightsTimeRange.WEEKLY) {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(top = 2.dp)
                    ) {
                        LegendDotItem(color = colors.accentStart, label = strings.insightsThisWeek)
                        LegendDotItem(color = compareBarColor, label = strings.insightsLastWeek)
                    }
                }
            }

            val canGoNext = periodOffset < 0
            Surface(
                modifier = Modifier
                    .size(30.dp)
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
                        modifier = Modifier.size(17.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Subtle Y-axis reference labels beside the generous 180dp bar chart
        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .height(180.dp)
                    .padding(bottom = 2.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = formatChartMinutes(maxMinutes, strings.commonMinShort),
                    color = colors.textSubtle,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = formatChartMinutes(maxMinutes / 2, strings.commonMinShort),
                    color = colors.textSubtle,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
                Text(
                    text = "0",
                    color = colors.textSubtle,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 34.dp)
                    .height(180.dp)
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
                val isGroupedWeek = selectedRange == InsightsTimeRange.WEEKLY

                // Faint horizontal guide lines (0%, 50%, 100%)
                val gridColor = colors.cardBorder.copy(alpha = 0.45f)
                drawLine(
                    color = colors.cardBorder.copy(alpha = 0.85f),
                    start = Offset(0f, baseY),
                    end = Offset(w, baseY),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor,
                    start = Offset(0f, baseY - usableH * 0.5f),
                    end = Offset(w, baseY - usableH * 0.5f),
                    strokeWidth = 1.dp.toPx()
                )
                drawLine(
                    color = gridColor.copy(alpha = 0.28f),
                    start = Offset(0f, baseY - usableH),
                    end = Offset(w, baseY - usableH),
                    strokeWidth = 1.dp.toPx()
                )

                buckets.forEachIndexed { idx, bucket ->
                    val cx = colW * (idx + 0.5f)
                    val isSelected = idx == safeSelectedIdx

                    if (isSelected) {
                        drawRoundRect(
                            color = colors.accentStart.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
                            topLeft = Offset(colW * idx + 1.5.dp.toPx(), 4.dp.toPx()),
                            size = Size((colW - 3.dp.toPx()).coerceAtLeast(4.dp.toPx()), baseY - 4.dp.toPx()),
                            cornerRadius = CornerRadius(9.dp.toPx(), 9.dp.toPx())
                        )
                    }

                    if (isGroupedWeek) {
                        val barW = (colW * 0.28f).coerceIn(6.dp.toPx(), 13.dp.toPx())
                        val gap = 3.dp.toPx()
                        val lwFrac = if (bucket.compareMinutes > 0) {
                            (bucket.compareMinutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.04f, 1f)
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
                            (bucket.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.04f, 1f)
                        } else 0f
                        val twH = usableH * twFrac * progress
                        val twLeft = cx + gap / 2f
                        if (twH > 0f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isSelected) {
                                        listOf(colors.accentStart, colors.accentEnd)
                                    } else {
                                        listOf(colors.accentStart.copy(alpha = 0.68f), colors.accentEnd.copy(alpha = 0.48f))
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
                        val barW = when (selectedRange) {
                            InsightsTimeRange.MONTHLY -> (colW * 0.64f).coerceIn(3.5.dp.toPx(), 8.5.dp.toPx())
                            InsightsTimeRange.YEARLY -> (colW * 0.54f).coerceIn(7.dp.toPx(), 15.dp.toPx())
                            else -> (colW * 0.44f).coerceIn(14.dp.toPx(), 26.dp.toPx())
                        }
                        val frac = if (bucket.minutes > 0) {
                            (bucket.minutes.toFloat() / maxMinutes.toFloat()).coerceIn(0.04f, 1f)
                        } else 0f
                        val barH = usableH * frac * progress
                        val left = cx - barW / 2f
                        if (barH > 0f) {
                            drawRoundRect(
                                brush = Brush.verticalGradient(
                                    colors = if (isSelected) {
                                        listOf(colors.accentStart, colors.accentEnd)
                                    } else {
                                        listOf(colors.accentStart.copy(alpha = 0.62f), colors.accentEnd.copy(alpha = 0.42f))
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
                                color = if (isSelected) colors.accentStart.copy(alpha = 0.42f) else colors.pillBg,
                                topLeft = Offset(left, baseY - 3.dp.toPx()),
                                size = Size(barW, 3.dp.toPx()),
                                cornerRadius = CornerRadius(2.dp.toPx(), 2.dp.toPx())
                            )
                        }
                    }
                }
            }
        }

        // Crisp X-axis labels row aligned with Canvas
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 34.dp, top = 6.dp)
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
                            fontSize = if (selectedRange == InsightsTimeRange.MONTHLY) 9.5.sp else 10.5.sp,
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
                .size(7.dp)
                .clip(CircleShape)
                .background(color)
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// ---------------------------------------------------------------------------
// 4. Productivity by Time of Day (2x2 Grid, Synced to Global Switcher)
// ---------------------------------------------------------------------------

private data class TimeOfDayTileData(
    val label: String,
    val windowText: String,
    val minutes: Int,
    val icon: ImageVector,
    val tint: Color
)

@Composable
private fun TimeOfDayProductivityCard(
    selectedRange: InsightsTimeRange,
    periodSessions: List<StudySessionLog>,
    elapsedDays: Int
) {
    val colors = StudyFlowTheme.colors
    val isDaily = selectedRange == InsightsTimeRange.DAILY
    val divisor = if (isDaily) 1 else elapsedDays.coerceAtLeast(1)

    val morningTint = if (colors.isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    val afternoonTint = if (colors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val eveningTint = if (colors.isDark) Color(0xFFA78BFA) else Color(0xFF7C3AED)
    val nightTint = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    val tiles = remember(periodSessions, divisor, morningTint, afternoonTint, eveningTint, nightTint) {
        var morning = 0
        var afternoon = 0
        var evening = 0
        var night = 0
        periodSessions.forEach { sess ->
            when (sess.hourOfDay) {
                in 5..11 -> morning += sess.durationMinutes
                in 12..16 -> afternoon += sess.durationMinutes
                in 17..20 -> evening += sess.durationMinutes
                else -> night += sess.durationMinutes
            }
        }
        listOf(
            TimeOfDayTileData("Morning", "5–11 AM", Math.round(morning.toFloat() / divisor), Icons.Rounded.WbTwilight, morningTint),
            TimeOfDayTileData("Afternoon", "12–4 PM", Math.round(afternoon.toFloat() / divisor), Icons.Rounded.WbSunny, afternoonTint),
            TimeOfDayTileData("Evening", "5–8 PM", Math.round(evening.toFloat() / divisor), Icons.Rounded.NightsStay, eveningTint),
            TimeOfDayTileData("Night", "9 PM–4 AM", Math.round(night.toFloat() / divisor), Icons.Rounded.Bedtime, nightTint)
        )
    }

    val maxMin = remember(tiles) { tiles.maxOfOrNull { it.minutes }?.coerceAtLeast(15) ?: 15 }
    val peakIndex = remember(tiles) {
        val top = tiles.maxOfOrNull { it.minutes } ?: 0
        if (top > 0) tiles.indexOfFirst { it.minutes == top } else -1
    }

    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(tiles, selectedRange) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        SectionHeaderRow(
            icon = Icons.Rounded.Schedule,
            title = "Time of Day",
            badgeText = if (isDaily) "Today" else "Daily Avg",
            badgeColor = colors.accentStart
        )

        Spacer(modifier = Modifier.height(14.dp))

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            listOf(tiles.subList(0, 2), tiles.subList(2, 4)).forEachIndexed { rowIdx, pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEachIndexed { colIdx, tile ->
                        val flatIdx = rowIdx * 2 + colIdx
                        val isPeak = flatIdx == peakIndex && tile.minutes > 0
                        val frac = (tile.minutes.toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
                        Surface(
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(16.dp),
                            color = if (isPeak) tile.tint.copy(alpha = if (colors.isDark) 0.14f else 0.08f) else colors.pillBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPeak) tile.tint.copy(alpha = 0.42f) else colors.cardBorder
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(26.dp)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(tile.tint.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = tile.icon,
                                                contentDescription = null,
                                                tint = tile.tint,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Column {
                                            Text(
                                                text = tile.label,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = tile.windowText,
                                                color = colors.textSecondary,
                                                fontSize = 9.5.sp,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Text(
                                    text = if (isDaily) {
                                        formatHoursOrMinutes(tile.minutes)
                                    } else {
                                        "${formatHoursOrMinutes(tile.minutes)}/d"
                                    },
                                    color = if (isPeak) tile.tint else colors.textPrimary,
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1
                                )

                                // Slim proportional bar
                                Canvas(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50))
                                ) {
                                    val h = size.height
                                    drawRoundRect(
                                        color = colors.cardBorder.copy(alpha = 0.55f),
                                        size = Size(size.width, h),
                                        cornerRadius = CornerRadius(h / 2f, h / 2f)
                                    )
                                    val fillW = (size.width * frac * barAnim.value).coerceIn(0f, size.width)
                                    if (fillW > 0f) {
                                        drawRoundRect(
                                            color = if (isPeak) tile.tint else tile.tint.copy(alpha = 0.72f),
                                            size = Size(fillW.coerceAtLeast(h), h),
                                            cornerRadius = CornerRadius(h / 2f, h / 2f)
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

// ---------------------------------------------------------------------------
// 5. Forest-Style Focus Heatmap Calendar (Synced to Global Switcher)
// ---------------------------------------------------------------------------

@Composable
private fun ActivityHeatmapCard(
    selectedRange: InsightsTimeRange,
    dailyMinutesByDate: Map<String, Int>,
    frozenDates: Set<String>,
    dailyGoalMinutes: Int,
    fallbackHeatmapDays: List<HeatmapDayCell>
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptic = LocalHapticFeedback.current
    val isLight = !colors.isDark
    val goalRef = dailyGoalMinutes.coerceAtLeast(30)
    val frozenColor = Color(0xFF38BDF8)
    val goalMetColor = if (isLight) Color(0xFF059669) else Color(0xFF34D399)

    val showYearView = selectedRange == InsightsTimeRange.YEARLY
    val today = remember { SessionTimeSplitter.currentLocalDate() }
    val todayKey = remember(today) { today.format(SessionTimeSplitter.DAY_KEY_FORMATTER) }
    var selectedDayKey by remember { mutableStateOf(todayKey) }

    val mergedMinutesMap = remember(dailyMinutesByDate, fallbackHeatmapDays) {
        if (dailyMinutesByDate.isNotEmpty()) {
            dailyMinutesByDate
        } else {
            fallbackHeatmapDays.filter { it.dayKey.isNotBlank() }.associate { it.dayKey to it.minutes }
        }
    }

    val selectedDate = remember(selectedDayKey, today) {
        SessionTimeSplitter.parseLocalDateOrNull(selectedDayKey) ?: today
    }
    val selectedMinutes = mergedMinutesMap[selectedDayKey] ?: 0
    val selectedIsFrozen = frozenDates.contains(selectedDayKey)
    val selectedGoalMet = selectedMinutes >= goalRef
    val selectedDisplayDate = remember(selectedDate) {
        val monthShort = selectedDate.month.getDisplayName(TextStyle.SHORT, Locale.US)
        "$monthShort ${selectedDate.dayOfMonth}"
    }

    val monthTitle = remember(today) {
        val m = today.month.getDisplayName(TextStyle.FULL, Locale.US)
        "$m ${today.year}"
    }
    val leadingBlanks = remember(today) {
        val firstOfMonth = today.withDayOfMonth(1)
        (firstOfMonth.dayOfWeek.value - DayOfWeek.MONDAY.value + 7) % 7
    }
    val daysInMonth = remember(today) { today.lengthOfMonth() }
    val monthCells = remember(today, mergedMinutesMap, goalRef) {
        val first = today.withDayOfMonth(1)
        List(daysInMonth) { i ->
            val d = first.plusDays(i.toLong())
            val key = d.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
            val mins = mergedMinutesMap[key] ?: 0
            val intensity = when {
                mins <= 0 -> 0
                mins >= goalRef -> 4
                mins >= goalRef * 0.65f -> 3
                mins >= goalRef * 0.35f -> 2
                else -> 1
            }
            Triple(d, key, mins to intensity)
        }
    }

    val yearWeeks = remember(today, mergedMinutesMap, goalRef) {
        val endOffset = (DayOfWeek.SUNDAY.value - today.dayOfWeek.value + 7) % 7
        val gridEnd = today.plusDays(endOffset.toLong())
        val gridStart = gridEnd.minusDays((52 * 7 - 1).toLong())
        List(52) { col ->
            List(7) { row ->
                val d = gridStart.plusDays((col * 7 + row).toLong())
                val isFuture = d.isAfter(today)
                val key = d.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
                val mins = if (isFuture) -1 else (mergedMinutesMap[key] ?: 0)
                val intensity = when {
                    isFuture || mins <= 0 -> 0
                    mins >= goalRef -> 4
                    mins >= goalRef * 0.65f -> 3
                    mins >= goalRef * 0.35f -> 2
                    else -> 1
                }
                Triple(d, key, mins to intensity)
            }
        }
    }

    val goalsMetThisMonth = remember(monthCells, goalRef) {
        monthCells.count { it.third.first >= goalRef }
    }
    val goalsMetThisYear = remember(yearWeeks, goalRef) {
        yearWeeks.sumOf { col -> col.count { it.third.first >= goalRef } }
    }

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        SectionHeaderRow(
            icon = Icons.Rounded.GridView,
            title = if (showYearView) "Focus Year Heatmap" else monthTitle,
            badgeText = if (showYearView) "$goalsMetThisYear goal days" else "$goalsMetThisMonth goal days",
            badgeColor = goalMetColor
        )

        Spacer(modifier = Modifier.height(14.dp))

        AnimatedContent(
            targetState = showYearView,
            transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },
            label = "heatmapRangeTransition"
        ) { isYear ->
            if (!isYear) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        listOf("M", "T", "W", "T", "F", "S", "S").forEach { wd ->
                            Text(
                                text = wd,
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))

                    val totalSlots = leadingBlanks + daysInMonth
                    val rows = (totalSlots + 6) / 7
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        for (r in 0 until rows) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                for (c in 0 until 7) {
                                    val slot = r * 7 + c
                                    val cellIdx = slot - leadingBlanks
                                    if (cellIdx !in monthCells.indices) {
                                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                    } else {
                                        val (date, key, info) = monthCells[cellIdx]
                                        val (mins, intensity) = info
                                        val isFuture = date.isAfter(today)
                                        val isSelected = key == selectedDayKey
                                        val isFrozen = frozenDates.contains(key)
                                        val isMet = mins >= goalRef
                                        val shade = when {
                                            isFuture -> colors.pillBg.copy(alpha = 0.35f)
                                            intensity == 0 -> colors.pillBg
                                            intensity == 1 -> goalMetColor.copy(alpha = 0.22f)
                                            intensity == 2 -> goalMetColor.copy(alpha = 0.46f)
                                            intensity == 3 -> goalMetColor.copy(alpha = 0.72f)
                                            else -> goalMetColor
                                        }
                                        val borderColor = when {
                                            isSelected -> colors.textPrimary
                                            isFrozen -> frozenColor
                                            key == todayKey -> colors.accentStart
                                            else -> Color.Transparent
                                        }
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .aspectRatio(1f)
                                                .clip(RoundedCornerShape(8.dp))
                                                .background(shade)
                                                .then(
                                                    if (borderColor != Color.Transparent) {
                                                        Modifier.border(
                                                            width = if (isSelected) 1.8.dp else 1.2.dp,
                                                            color = borderColor,
                                                            shape = RoundedCornerShape(8.dp)
                                                        )
                                                    } else Modifier
                                                )
                                                .clickable(enabled = !isFuture) {
                                                    selectedDayKey = key
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = "${date.dayOfMonth}",
                                                color = when {
                                                    isFuture -> colors.textSecondary.copy(alpha = 0.35f)
                                                    isMet || intensity >= 3 -> Color.White
                                                    else -> colors.textPrimary
                                                },
                                                fontSize = 11.sp,
                                                fontWeight = if (isMet || key == todayKey) FontWeight.Bold else FontWeight.Medium
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.5.dp),
                    reverseLayout = true
                ) {
                    items(
                        count = yearWeeks.size,
                        key = { revIdx -> yearWeeks.lastIndex - revIdx }
                    ) { revIdx ->
                        val colCells = yearWeeks[yearWeeks.lastIndex - revIdx]
                        Column(verticalArrangement = Arrangement.spacedBy(3.5.dp)) {
                            colCells.forEach { (_, key, info) ->
                                val (mins, intensity) = info
                                val isFuture = mins < 0
                                val isSelected = key == selectedDayKey
                                val isFrozen = frozenDates.contains(key)
                                val shade = when {
                                    isFuture -> Color.Transparent
                                    intensity == 0 -> colors.pillBg
                                    intensity == 1 -> goalMetColor.copy(alpha = 0.24f)
                                    intensity == 2 -> goalMetColor.copy(alpha = 0.48f)
                                    intensity == 3 -> goalMetColor.copy(alpha = 0.74f)
                                    else -> goalMetColor
                                }
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(shade)
                                        .then(
                                            when {
                                                isSelected -> Modifier.border(1.4.dp, colors.textPrimary, RoundedCornerShape(3.dp))
                                                isFrozen -> Modifier.border(1.dp, frozenColor, RoundedCornerShape(3.dp))
                                                else -> Modifier
                                            }
                                        )
                                        .clickable(enabled = !isFuture) {
                                            selectedDayKey = key
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Single compact status line + tiny Less...More legend bottom-right
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            val statusSuffix = when {
                selectedGoalMet -> "Goal Met"
                selectedIsFrozen -> "Frozen"
                selectedMinutes > 0 -> "${((selectedMinutes * 100f) / goalRef.toFloat()).toInt().coerceAtMost(99)}% goal"
                else -> "No focus"
            }
            val statusColor = when {
                selectedGoalMet -> goalMetColor
                selectedIsFrozen -> frozenColor
                else -> colors.textSecondary
            }
            Text(
                text = "$selectedDisplayDate · ${formatHoursOrMinutes(selectedMinutes)} · $statusSuffix",
                color = statusColor,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(text = strings.insightsLess, color = colors.textSecondary, fontSize = 9.5.sp)
                listOf(0f, 0.24f, 0.48f, 0.74f, 1f).forEach { alpha ->
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(if (alpha == 0f) colors.cardBorder.copy(alpha = 0.6f) else goalMetColor.copy(alpha = alpha))
                    )
                }
                Text(text = strings.insightsMore, color = colors.textSecondary, fontSize = 9.5.sp)
            }
        }
    }
}

// ---------------------------------------------------------------------------
// 7. Subject / Tag Breakdown (Horizontal Bars, Top 4 + Show All Toggle)
// ---------------------------------------------------------------------------

@Composable
private fun SubjectBreakdownCard(
    selectedRange: InsightsTimeRange,
    sessions: List<StudySessionLog>,
    subjects: List<StudySubject>,
    fallbackSlices: List<SubjectTimeSlice>
) {
    val colors = StudyFlowTheme.colors
    var expanded by remember { mutableStateOf(false) }

    val slices = remember(sessions, subjects, fallbackSlices) {
        if (sessions.isEmpty()) {
            return@remember fallbackSlices.sortedByDescending { it.minutes }
        }
        val lookup = subjects.associateBy { it.id }
        val totals = mutableMapOf<String?, Triple<String, Long, Int>>()
        var grandTotal = 0
        sessions.forEach { sess ->
            val sub = sess.subjectId?.let { lookup[it] }
            val keyId = sub?.id ?: sess.subjectId
            val label = sub?.name ?: sess.subjectName ?: "General"
            val colorHex = sub?.colorHex ?: sess.subjectColorHex ?: 0xFF64748BL
            val prev = totals[keyId]
            totals[keyId] = Triple(label, colorHex, (prev?.third ?: 0) + sess.durationMinutes)
            grandTotal += sess.durationMinutes
        }
        if (grandTotal <= 0) return@remember emptyList()
        totals.entries
            .sortedByDescending { it.value.third }
            .map { (id, triple) ->
                SubjectTimeSlice(
                    subjectId = id,
                    label = triple.first,
                    colorHex = triple.second,
                    minutes = triple.third,
                    percentage = ((triple.third * 100f) / grandTotal).toInt().coerceIn(0, 100)
                )
            }
    }

    val totalMinutes = remember(slices) { slices.sumOf { it.minutes } }
    val visibleSlices = remember(slices, expanded) {
        if (expanded || slices.size <= 4) slices else slices.take(4)
    }

    val barAnim = remember { Animatable(0f) }
    LaunchedEffect(slices, selectedRange) {
        barAnim.snapTo(0f)
        barAnim.animateTo(1f, tween(480, easing = FastOutSlowInEasing))
    }

    GlassCard(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            ),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp)
    ) {
        SectionHeaderRow(
            icon = Icons.Rounded.PieChart,
            title = "Subjects",
            badgeText = if (totalMinutes > 0) formatHoursOrMinutes(totalMinutes) else timeframeShortLabel(selectedRange),
            badgeColor = colors.accentStart
        )

        Spacer(modifier = Modifier.height(14.dp))

        if (slices.isEmpty()) {
            Text(
                text = "No subject time logged for ${timeframeShortLabel(selectedRange).lowercase(Locale.US)} yet.",
                color = colors.textSecondary,
                fontSize = 12.5.sp,
                lineHeight = 18.sp
            )
        } else {
            val maxSliceMin = slices.maxOf { it.minutes }.coerceAtLeast(1)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                visibleSlices.forEach { slice ->
                    val frac = (slice.minutes.toFloat() / maxSliceMin.toFloat()).coerceIn(0.04f, 1f)
                    val dotColor = Color(slice.colorHex)
                    Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(dotColor)
                                )
                                Text(
                                    text = slice.label,
                                    color = colors.textPrimary,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Spacer(modifier = Modifier.width(8.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = formatHoursOrMinutes(slice.minutes),
                                    color = colors.textPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${slice.percentage}%",
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(7.dp)
                                .clip(RoundedCornerShape(50))
                        ) {
                            val h = size.height
                            drawRoundRect(
                                color = colors.pillBg,
                                size = Size(size.width, h),
                                cornerRadius = CornerRadius(h / 2f, h / 2f)
                            )
                            val fillW = (size.width * frac * barAnim.value).coerceIn(0f, size.width)
                            if (fillW > 0f) {
                                drawRoundRect(
                                    color = dotColor,
                                    size = Size(fillW.coerceAtLeast(h), h),
                                    cornerRadius = CornerRadius(h / 2f, h / 2f)
                                )
                            }
                        }
                    }
                }
            }

            if (slices.size > 4) {
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .clickable { expanded = !expanded }
                        .padding(vertical = 6.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (expanded) "Show less" else "Show all (${slices.size})",
                        color = colors.accentStart,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(2.dp))
                    Icon(
                        imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = colors.accentStart,
                        modifier = Modifier.size(16.dp)
                    )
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

// ---------------------------------------------------------------------------
// Compact Tip Banner & 2-Column Quality / Distractions Metric Grid
// ---------------------------------------------------------------------------

@Composable
private fun SmartActionableTipBanner(tip: String) {
    val colors = StudyFlowTheme.colors
    val tipAccent = if (colors.isDark) Color(0xFFFBBF24) else Color(0xFFD97706)
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = tipAccent.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
        border = BorderStroke(1.dp, tipAccent.copy(alpha = 0.26f))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tipAccent.copy(alpha = 0.18f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lightbulb,
                    contentDescription = null,
                    tint = tipAccent,
                    modifier = Modifier.size(15.dp)
                )
            }
            Text(
                text = tip,
                color = colors.textPrimary,
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                lineHeight = 16.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun QualityMetricsGridCard(
    selectedRange: InsightsTimeRange,
    summary: PeriodMetricsSummary,
    currentStreak: Int,
    longestStreak: Int
) {
    val colors = StudyFlowTheme.colors
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var todayBlockStats by remember { mutableStateOf(BlockerStore.getTodayBlockStats(context)) }
    var allTimeBlockStats by remember { mutableStateOf(BlockerStore.getAllTimeBlockStats(context)) }

    DisposableEffect(lifecycleOwner) {
        val obs = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                todayBlockStats = BlockerStore.getTodayBlockStats(context)
                allTimeBlockStats = BlockerStore.getAllTimeBlockStats(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(obs)
        onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
    }

    val emerald = if (colors.isDark) Color(0xFF34D399) else Color(0xFF059669)
    val streakColor = if (colors.isDark) Color(0xFFFB923C) else Color(0xFFEA580C)
    val blue = if (colors.isDark) Color(0xFF60A5FA) else Color(0xFF2563EB)

    val activeBlockStats = if (selectedRange == InsightsTimeRange.DAILY) todayBlockStats else allTimeBlockStats
    val blockedCount = activeBlockStats.first
    val timeSavedMin = activeBlockStats.second

    val totalSess = summary.completedSessions + summary.interruptedSessions
    val completionSub = if (totalSess > 0) {
        "${summary.completedSessions} done · ${summary.interruptedSessions} stopped"
    } else {
        "No sessions yet"
    }
    val avgSessValue = if (summary.avgSessionMinutes > 0) formatHoursOrMinutes(summary.avgSessionMinutes) else "—"
    val avgSessSub = if (summary.periodSessions.isNotEmpty()) {
        "${summary.periodSessions.size} sessions"
    } else {
        timeframeShortLabel(selectedRange)
    }
    val blockerSub = if (timeSavedMin > 0) {
        "${formatHoursOrMinutes(timeSavedMin)} saved"
    } else if (selectedRange == InsightsTimeRange.DAILY) {
        "Blocked today"
    } else {
        "All-time total"
    }
    val bestStreak = longestStreak.coerceAtLeast(currentStreak)

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactMetricTile(
                icon = Icons.Rounded.CheckCircle,
                iconTint = emerald,
                label = "Completion Rate",
                value = "${summary.completionRatePercent}%",
                subtitle = completionSub,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CompactMetricTile(
                icon = Icons.Rounded.Timer,
                iconTint = blue,
                label = "Avg Session",
                value = avgSessValue,
                subtitle = avgSessSub,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Max),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            CompactMetricTile(
                icon = Icons.Rounded.Shield,
                iconTint = colors.accentStart,
                label = "Distractions Blocked",
                value = "$blockedCount",
                subtitle = blockerSub,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
            CompactMetricTile(
                icon = Icons.Rounded.LocalFireDepartment,
                iconTint = streakColor,
                label = "Best Streak",
                value = "${bestStreak}d",
                subtitle = "Current: ${currentStreak}d",
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
            )
        }
        val qualityValue = if (summary.ratedSessionsCount > 0 && summary.avgFocusQualityRating > 0f) {
            String.format(Locale.US, "%.1f / 5", summary.avgFocusQualityRating)
        } else {
            "—"
        }
        val qualitySub = if (summary.ratedSessionsCount > 0) {
            if (summary.ratedSessionsCount == 1) "Based on 1 rated session"
            else "Based on ${summary.ratedSessionsCount} rated sessions"
        } else {
            "Rate focus sessions after completion"
        }
        CompactMetricTile(
            icon = Icons.Rounded.Star,
            iconTint = Color(0xFFFBBF24),
            label = "Avg Focus Quality",
            value = qualityValue,
            subtitle = qualitySub,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun CompactMetricTile(
    icon: ImageVector,
    iconTint: Color,
    label: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(iconTint.copy(alpha = 0.14f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(15.dp)
                    )
                }
                Text(
                    text = label,
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                color = colors.textPrimary,
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.5).sp,
                maxLines = 1
            )
            Text(
                text = subtitle,
                color = colors.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GhostPaceComparisonBanner(ghostPace: GhostPaceSnapshot) {
    val colors = StudyFlowTheme.colors
    val ahead = ghostPace.deltaVsYesterday >= 0
    val accent = if (ahead) colors.success else colors.accentStart
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = accent.copy(alpha = if (colors.isDark) 0.12f else 0.08f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.TrendingUp,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(16.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Ghost Mode · Yesterday's Pace",
                    color = colors.textSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1
                )
                Text(
                    text = ghostPace.caption,
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = "${ghostPace.todayMinutes}m vs ${ghostPace.yesterdayMinutesSameTime}m",
                color = accent,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun WeekendRecoveryCard(
    recoveryMinutes: Int,
    isWeekendActive: Boolean,
    comebackCount: Int
) {
    val colors = StudyFlowTheme.colors
    val hrs = recoveryMinutes / 60
    val mins = recoveryMinutes % 60
    val balText = when {
        recoveryMinutes <= 0 -> "All caught up"
        hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
        hrs > 0 -> "${hrs}h"
        else -> "${mins}m"
    }
    val accent = if (recoveryMinutes <= 0) colors.success else Color(0xFF38BDF8)

    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(accent.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (recoveryMinutes <= 0) Icons.Rounded.CheckCircle else Icons.Rounded.Schedule,
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text(
                            text = if (isWeekendActive) "Weekend Recovery Active" else "Recovery Balance",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                        Text(
                            text = if (recoveryMinutes <= 0) {
                                "Clean slate! Comeback earned: $comebackCount"
                            } else {
                                "Zero guilt — catch up gently this weekend for Comeback (+150 XP)."
                            },
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = accent.copy(alpha = 0.16f),
                    border = BorderStroke(1.dp, accent.copy(alpha = 0.36f))
                ) {
                    Text(
                        text = balText,
                        color = accent,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }
            val pct = (1f - (recoveryMinutes.toFloat() / 600f)).coerceIn(0.05f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(colors.pillBg)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(pct)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(accent, colors.accentStart)))
                )
            }
        }
    }
}

@Composable
private fun SmartEnergyCurveCard(curve: EnergyCurveSnapshot) {
    val colors = StudyFlowTheme.colors
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        contentPadding = PaddingValues(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            .size(30.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(colors.accentStart.copy(alpha = 0.14f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Bolt,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Column {
                        Text(
                            text = "Smart Energy Curve",
                            color = colors.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (curve.hasEnoughData) {
                                "Based on ${curve.daysTracked} focus days"
                            } else {
                                "${curve.daysTracked} / 5 days tracked to unlock"
                            },
                            color = colors.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                }
            }

            if (!curve.hasEnoughData || curve.points.size < 2) {
                val unlockFrac = (curve.daysTracked.toFloat() / 5f).coerceIn(0f, 1f)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(7.dp)
                        .clip(RoundedCornerShape(50))
                        .background(colors.pillBg)
                ) {
                    if (unlockFrac > 0.01f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(unlockFrac)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(50))
                                .background(Brush.horizontalGradient(listOf(colors.accentStart, colors.accentEnd)))
                        )
                    }
                }
                Text(
                    text = "Keep logging sessions across 5 distinct days to reveal your natural Peak Focus and Dip windows.",
                    color = colors.textSecondary,
                    fontSize = 11.5.sp,
                    lineHeight = 16.sp
                )
            } else {
                // Smooth native Compose Canvas cubic-bezier wave graph
                val pts = curve.points
                val lineColor = colors.accentStart
                val dipColor = Color(0xFF94A3B8)
                val peakColor = colors.success
                val fillTop = colors.accentStart.copy(alpha = if (colors.isDark) 0.28f else 0.18f)

                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .padding(horizontal = 4.dp, vertical = 6.dp)
                ) {
                    val w = size.width
                    val h = size.height
                    if (w <= 0f || h <= 0f || pts.size < 2) return@Canvas

                    val peakIdx = pts.indices.maxByOrNull { pts[it].energyScore } ?: -1
                    val dipIdx = pts.indices.filter { it != peakIdx }.minByOrNull { pts[it].energyScore } ?: -1

                    val coords = pts.mapIndexed { idx, pt ->
                        val x = (idx.toFloat() / (pts.size - 1).toFloat()) * w
                        val y = h - (pt.energyScore.coerceIn(0f, 1f) * (h * 0.80f)) - (h * 0.10f)
                        Offset(x, y)
                    }

                    val curvePath = Path().apply {
                        moveTo(coords.first().x, coords.first().y)
                        for (i in 0 until coords.size - 1) {
                            val p0 = coords[i]
                            val p1 = coords[i + 1]
                            val cx = (p0.x + p1.x) / 2f
                            cubicTo(cx, p0.y, cx, p1.y, p1.x, p1.y)
                        }
                    }

                    val fillPath = Path().apply {
                        addPath(curvePath)
                        lineTo(w, h)
                        lineTo(0f, h)
                        close()
                    }

                    drawPath(
                        path = fillPath,
                        brush = Brush.verticalGradient(listOf(fillTop, Color.Transparent))
                    )
                    drawPath(
                        path = curvePath,
                        color = lineColor,
                        style = Stroke(width = 2.6.dp.toPx(), cap = StrokeCap.Round)
                    )

                    coords.forEachIndexed { idx, offset ->
                        val isPeak = idx == peakIdx
                        val isDip = idx == dipIdx
                        val dotColor = when {
                            isPeak -> peakColor
                            isDip -> dipColor
                            else -> lineColor
                        }
                        if (isPeak || isDip) {
                            drawCircle(
                                color = dotColor.copy(alpha = 0.28f),
                                radius = 7.dp.toPx(),
                                center = offset
                            )
                            drawCircle(
                                color = dotColor,
                                radius = 3.5.dp.toPx(),
                                center = offset
                            )
                        }
                    }
                }

                // Hour labels
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val tickIndices = listOf(0, pts.size / 3, (pts.size * 2) / 3, pts.lastIndex).distinct()
                    tickIndices.forEach { i ->
                        Text(
                            text = pts[i].hourLabel,
                            color = colors.textSubtle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                // Peak & Dip window pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.success.copy(alpha = if (colors.isDark) 0.14f else 0.10f),
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.32f)),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = "Peak Focus",
                                color = colors.success,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = curve.peakWindowLabel,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = colors.pillBg,
                        border = BorderStroke(1.dp, colors.cardBorder),
                        modifier = Modifier.weight(1f)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                            Text(
                                text = "Energy Dip",
                                color = colors.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = curve.dipWindowLabel,
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (curve.recommendation.isNotBlank()) {
                    Text(
                        text = curve.recommendation,
                        color = colors.textSecondary,
                        fontSize = 11.5.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}


