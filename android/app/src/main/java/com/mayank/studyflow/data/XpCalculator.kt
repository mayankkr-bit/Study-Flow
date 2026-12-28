package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable

@Immutable
data class SessionXpBreakdown(
    val baseFocusXp: Int,
    val streakBonusPercent: Int,
    val streakBonusXp: Int,
    val dailyGoalBonusXp: Int,
    val deepFocusBonusXp: Int,
    val totalXp: Int,
    val pomodoroBonusXp: Int = 0,
    val streakMilestoneBonusXp: Int = 0
) {
    val hasBonus: Boolean
        get() = streakBonusXp > 0 || dailyGoalBonusXp > 0 || deepFocusBonusXp > 0 || pomodoroBonusXp > 0 || streakMilestoneBonusXp > 0

    fun formatCompactChip(minutesCompleted: Int): String {
        if (totalXp <= 0) return "0 XP"
        val parts = mutableListOf<String>()
        parts.add("+${baseFocusXp} Focus")
        if (pomodoroBonusXp > 0) parts.add("+$pomodoroBonusXp Pomodoro")
        if (streakBonusXp > 0) parts.add("+$streakBonusXp Streak")
        if (streakMilestoneBonusXp > 0) parts.add("+$streakMilestoneBonusXp Milestone")
        if (dailyGoalBonusXp > 0) parts.add("+$dailyGoalBonusXp Daily Goal")
        if (deepFocusBonusXp > 0) parts.add("+$deepFocusBonusXp Deep Focus")
        return if (parts.size == 1) {
            "+$totalXp XP (${minutesCompleted}m Focus)"
        } else {
            "${parts.joinToString(" ")} = +$totalXp XP"
        }
    }
}

/**
 * Centralized, balanced XP & Progression Engine for StudyFlow.
 * - Deep Focus Study: +10 XP per 10 minutes (60 XP/hr), counting toward the dynamic daily cap.
 * - Completed 25-min Pomodoro session: +15 bonus XP (up to 6/day).
 * - Daily Streak Milestone: +30 XP once per day when hitting 3d / 7d / 14d / 30d+ milestones.
 * - Tasks & Weekly Quests: +25 to +75 XP.
 * - Rewarded Video Ads: +30 XP per ad, max 3 ads per calendar day (resets 12:00 AM local).
 * - Daily Cap: Adapts to daily goal at 60 XP/hr (min 360 XP/day, up to 1200 XP/day at 20h).
 */
object XpCalculator {
    const val FOCUS_XP_PER_MINUTE = 1
    const val MIN_QUALIFYING_MINUTES = 10
    const val POMODORO_25M_MIN_MINUTES = 25
    const val POMODORO_25M_BONUS_XP = 15
    const val POMODORO_BONUS_MAX_PER_DAY = 6
    const val STREAK_MILESTONE_BONUS_XP = 30
    const val DAILY_GOAL_BONUS_XP = 30
    const val DEEP_FOCUS_BONUS_XP = 20
    const val DEEP_FOCUS_MIN_MINUTES = 50
    const val DAILY_XP_CAP = 360
    const val MAX_DAILY_GOAL_HOURS = 20
    const val MAX_DAILY_GOAL_MINUTES = MAX_DAILY_GOAL_HOURS * 60
    const val REWARDED_AD_XP = 30
    const val REWARDED_AD_MAX_PER_WINDOW = 3
    const val REWARDED_AD_WINDOW_MS = 24L * 60L * 60L * 1_000L

    /**
     * Scales the daily focus XP cap with the user's daily goal at 60 XP/hr,
     * with a 360 XP/day floor (6h) up to 1200 XP/day (20h).
     */
    fun dailyXpCapForGoal(dailyGoalMinutes: Int): Int {
        val safeMins = dailyGoalMinutes.coerceIn(60, MAX_DAILY_GOAL_MINUTES)
        val goalBasedCap = safeMins * FOCUS_XP_PER_MINUTE
        return goalBasedCap.coerceAtLeast(DAILY_XP_CAP)
    }

    // Smooth, balanced progression curve: Lv 1–5 feel crisp & quick; higher ranks reward consistency.
    private val LEVEL_THRESHOLDS: List<Pair<Int, String>> = listOf(
        0 to "Beginner",
        100 to "Focused",
        250 to "Scholar",
        450 to "Achiever",
        700 to "Strategist",
        1100 to "Tactician",
        1650 to "Prodigy",
        2350 to "Master",
        3200 to "Grandmaster",
        4300 to "Legend"
    )

    fun streakMultiplierPercent(streakDays: Int): Int = when {
        streakDays >= 30 -> 50
        streakDays >= 14 -> 30
        streakDays >= 7 -> 20
        streakDays >= 3 -> 10
        else -> 0
    }

    fun isStreakMilestoneDay(streakDays: Int): Boolean =
        streakDays == 3 || streakDays == 7 || streakDays == 14 || streakDays == 21 || (streakDays >= 30 && streakDays % 10 == 0)

    fun calculateSessionXp(
        minutesCompleted: Int,
        isStudyMode: Boolean,
        streakDays: Int,
        previousTodayMinutes: Int,
        dailyGoalMinutes: Int,
        dailyGoalAlreadyAwardedToday: Boolean,
        deepFocusAlreadyAwardedToday: Boolean,
        remainingDailyCap: Int,
        pomodoroBonusCountToday: Int = 0,
        streakMilestoneAlreadyAwardedToday: Boolean = false
    ): SessionXpBreakdown {
        if (!isStudyMode || minutesCompleted < MIN_QUALIFYING_MINUTES) {
            return SessionXpBreakdown(
                baseFocusXp = 0,
                streakBonusPercent = 0,
                streakBonusXp = 0,
                dailyGoalBonusXp = 0,
                deepFocusBonusXp = 0,
                totalXp = 0,
                pomodoroBonusXp = 0,
                streakMilestoneBonusXp = 0
            )
        }

        val safeMins = minutesCompleted.coerceAtLeast(0)
        val capLeft = remainingDailyCap.coerceAtLeast(0)
        val baseFocusXp = (safeMins * FOCUS_XP_PER_MINUTE).coerceAtMost(capLeft)
        val pct = streakMultiplierPercent(streakDays)
        val streakBonusXp = if (pct > 0 && baseFocusXp > 0) {
            ((baseFocusXp * pct) / 100f).toInt().coerceAtLeast(1)
        } else {
            0
        }

        val pomodoroBonusXp = if (safeMins >= POMODORO_25M_MIN_MINUTES && pomodoroBonusCountToday < POMODORO_BONUS_MAX_PER_DAY) {
            POMODORO_25M_BONUS_XP
        } else {
            0
        }

        val streakMilestoneBonusXp = if (!streakMilestoneAlreadyAwardedToday && isStreakMilestoneDay(streakDays)) {
            STREAK_MILESTONE_BONUS_XP
        } else {
            0
        }

        val goalTarget = dailyGoalMinutes.coerceAtLeast(15)
        val hitGoalNow = (previousTodayMinutes + safeMins) >= goalTarget
        val dailyGoalBonusXp = if (!dailyGoalAlreadyAwardedToday && hitGoalNow) {
            DAILY_GOAL_BONUS_XP
        } else {
            0
        }

        val deepFocusBonusXp = if (!deepFocusAlreadyAwardedToday && safeMins >= DEEP_FOCUS_MIN_MINUTES) {
            DEEP_FOCUS_BONUS_XP
        } else {
            0
        }

        val totalXp = baseFocusXp + streakBonusXp + pomodoroBonusXp + streakMilestoneBonusXp + dailyGoalBonusXp + deepFocusBonusXp
        return SessionXpBreakdown(
            baseFocusXp = baseFocusXp,
            streakBonusPercent = pct,
            streakBonusXp = streakBonusXp,
            dailyGoalBonusXp = dailyGoalBonusXp,
            deepFocusBonusXp = deepFocusBonusXp,
            totalXp = totalXp,
            pomodoroBonusXp = pomodoroBonusXp,
            streakMilestoneBonusXp = streakMilestoneBonusXp
        )
    }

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
            val extraStep = 1400 + ((safeXp - currentThreshold) / 1400) * 1400
            currentThreshold + extraStep
        }
        return RankInfo(
            level = idx + 1,
            rankName = LEVEL_THRESHOLDS[idx].second,
            currentLevelXp = currentThreshold,
            nextLevelXp = nextThreshold
        )
    }

    fun rewardedAdXp(): Int = REWARDED_AD_XP
}
