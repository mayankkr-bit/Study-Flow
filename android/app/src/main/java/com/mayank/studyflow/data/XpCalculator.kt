package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable

@Immutable
data class SessionXpBreakdown(
    val baseFocusXp: Int,
    val streakBonusPercent: Int,
    val streakBonusXp: Int,
    val dailyGoalBonusXp: Int,
    val deepFocusBonusXp: Int,
    val totalXp: Int
) {
    val hasBonus: Boolean
        get() = streakBonusXp > 0 || dailyGoalBonusXp > 0 || deepFocusBonusXp > 0

    fun formatCompactChip(minutesCompleted: Int): String {
        if (totalXp <= 0) return "0 XP"
        val parts = mutableListOf<String>()
        parts.add("+${baseFocusXp}m Focus")
        if (streakBonusXp > 0) parts.add("+$streakBonusXp Streak")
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
 * - Focus XP: strictly 1 XP per completed focused minute; sessions < 10m earn 0 XP.
 * - Streak Multiplier Bonus: 3d = +10%, 7d = +20%, 14d = +30%, 30d+ = +50%.
 * - Daily Goal Bonus: +30 XP once per day when daily goal is reached.
 * - Deep Focus Bonus: +20 XP once per day for a single session >= 50 minutes.
 * - Rewarded Ads: strictly +25 XP per ad, max 5 ads per 12-hour rolling window.
 */
object XpCalculator {
    const val FOCUS_XP_PER_MINUTE = 1
    const val MIN_QUALIFYING_MINUTES = 10
    const val DAILY_GOAL_BONUS_XP = 30
    const val DEEP_FOCUS_BONUS_XP = 20
    const val DEEP_FOCUS_MIN_MINUTES = 50
    const val REWARDED_AD_XP = 25
    const val REWARDED_AD_MAX_PER_WINDOW = 5
    const val REWARDED_AD_WINDOW_MS = 12L * 60L * 60L * 1_000L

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

    fun calculateSessionXp(
        minutesCompleted: Int,
        isStudyMode: Boolean,
        streakDays: Int,
        previousTodayMinutes: Int,
        dailyGoalMinutes: Int,
        dailyGoalAlreadyAwardedToday: Boolean,
        deepFocusAlreadyAwardedToday: Boolean,
        remainingDailyCap: Int
    ): SessionXpBreakdown {
        if (!isStudyMode || minutesCompleted < MIN_QUALIFYING_MINUTES) {
            return SessionXpBreakdown(
                baseFocusXp = 0,
                streakBonusPercent = 0,
                streakBonusXp = 0,
                dailyGoalBonusXp = 0,
                deepFocusBonusXp = 0,
                totalXp = 0
            )
        }

        val safeMins = minutesCompleted.coerceAtLeast(0)
        val baseFocusXp = (safeMins * FOCUS_XP_PER_MINUTE).coerceAtMost(remainingDailyCap.coerceAtLeast(0))
        val pct = streakMultiplierPercent(streakDays)
        val streakBonusXp = if (pct > 0 && baseFocusXp > 0) {
            ((baseFocusXp * pct) / 100f).toInt().coerceAtLeast(1)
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

        val totalXp = baseFocusXp + streakBonusXp + dailyGoalBonusXp + deepFocusBonusXp
        return SessionXpBreakdown(
            baseFocusXp = baseFocusXp,
            streakBonusPercent = pct,
            streakBonusXp = streakBonusXp,
            dailyGoalBonusXp = dailyGoalBonusXp,
            deepFocusBonusXp = deepFocusBonusXp,
            totalXp = totalXp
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
