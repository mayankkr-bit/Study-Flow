package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable

enum class StudyTab(
    val key: String,
    val label: String,
    val headline: String,
    val subtitle: String
) {
    TIMER(
        key = "timer",
        label = "Timer",
        headline = "Focus Timer",
        subtitle = "Pomodoro countdown, count-up timer mode, custom subjects & ambient soundscapes."
    ),
    INSIGHTS(
        key = "insights",
        label = "Insights",
        headline = "Study Insights",
        subtitle = "Daily, weekly, monthly & yearly focus trends, streak freezes, and best study hours."
    ),
    TASKS(
        key = "tasks",
        label = "Tasks",
        headline = "Task Manager",
        subtitle = "Subject-tagged study tasks, priorities, durations, and one-tap focus loading."
    ),
    PLAN(
        key = "plan",
        label = "Plan",
        headline = "Daily Plan",
        subtitle = "Daily goals, time blocks, rest days, and Auto-Pomodoro scheduling without clutter."
    ),
    CALENDAR(
        key = "calendar",
        label = "Calendar",
        headline = "Exam Calendar",
        subtitle = "Live exam countdowns, study schedule overview, and smart daily reminders."
    ),
    MORE(
        key = "more",
        label = "More",
        headline = "Settings & Extras",
        subtitle = "Theme presets, clock styles, XP Shop, Study Buddy skins, audio, backup & guide."
    )
}

@Immutable
data class RankInfo(
    val level: Int,
    val rankName: String,
    val currentLevelXp: Int,
    val nextLevelXp: Int
) {
    fun progressFor(lifetimeXp: Int): Float {
        val span = (nextLevelXp - currentLevelXp).coerceAtLeast(1)
        return ((lifetimeXp - currentLevelXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

@Immutable
data class StudyFlowUiState(
    val activeTab: StudyTab = StudyTab.TIMER,
    val isDarkTheme: Boolean = true,
    val todayMinutes: Int = 0,
    val streakDays: Int = 0,
    val lifetimeXp: Int = 0,
    val dailyXp: Int = 0,
    val dailyXpCap: Int = 400,
    val spendableXp: Int = 0,
    val alertsEnabled: Boolean = false,
    val buddyCollapsed: Boolean = false,
    val buddyBubbleOpen: Boolean = false,
    val buddyVerticalOffsetDp: Float = 0f,
    val reminderCount: Int = 0
) {
    val rankInfo: RankInfo
        get() = computeRank(lifetimeXp)

    val formattedTodayShort: String
        get() = formatMinutesCompact(todayMinutes)

    companion object {
        private val LEVEL_THRESHOLDS = listOf(
            0 to "Beginner",
            150 to "Focused",
            400 to "Scholar",
            800 to "Achiever",
            1400 to "Strategist",
            2200 to "Prodigy",
            3200 to "Master",
            4600 to "Grandmaster",
            6400 to "Legend"
        )

        fun computeRank(totalXp: Int): RankInfo {
            val safeXp = totalXp.coerceAtLeast(0)
            var idx = 0
            for (i in LEVEL_THRESHOLDS.indices) {
                if (safeXp >= LEVEL_THRESHOLDS[i].first) {
                    idx = i
                } else {
                    break
                }
            }
            val currentThreshold = LEVEL_THRESHOLDS[idx].first
            val nextThreshold = if (idx < LEVEL_THRESHOLDS.lastIndex) {
                LEVEL_THRESHOLDS[idx + 1].first
            } else {
                currentThreshold + 2000
            }
            return RankInfo(
                level = idx + 1,
                rankName = LEVEL_THRESHOLDS[idx].second,
                currentLevelXp = currentThreshold,
                nextLevelXp = nextThreshold
            )
        }

        fun formatMinutesCompact(minutes: Int): String {
            val safe = minutes.coerceAtLeast(0)
            if (safe < 60) return "${safe}m"
            val hours = safe / 60
            val mins = safe % 60
            return if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
        }
    }
}
