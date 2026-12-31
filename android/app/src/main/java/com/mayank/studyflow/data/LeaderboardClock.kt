package com.mayank.studyflow.data

import java.time.Instant
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.WeekFields
import java.util.Locale

/**
 * Single canonical UTC timezone helper for leaderboard day/week keys and score expiration.
 * Ensures every device worldwide expires old Today and Week scores at the exact same boundary.
 */
object LeaderboardClock {
    private val DAY_FMT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd", Locale.US)
        .withZone(ZoneOffset.UTC)

    fun dayKeyUtc(epochMs: Long): String {
        return DAY_FMT.format(Instant.ofEpochMilli(epochMs))
    }

    fun weekKeyUtc(epochMs: Long): String {
        val date = Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC).toLocalDate()
        val weekFields = WeekFields.ISO
        val weekYear = date.get(weekFields.weekBasedYear())
        val weekNum = date.get(weekFields.weekOfWeekBasedYear())
        return "%04d-W%02d".format(Locale.US, weekYear, weekNum)
    }

    /** Returns minutes if the entry belongs to [currentDayKey], else 0 (expired). */
    fun effectiveTodayMinutes(
        entryTodayMinutes: Int,
        entryDayKey: String,
        currentDayKey: String
    ): Int {
        if (entryTodayMinutes <= 0) return 0
        if (entryDayKey.isBlank() || entryDayKey != currentDayKey) return 0
        return entryTodayMinutes
    }

    /** Returns minutes if the entry belongs to [currentWeekKey], else 0 (expired). */
    fun effectiveWeekMinutes(
        entryWeekMinutes: Int,
        entryWeekKey: String,
        currentWeekKey: String
    ): Int {
        if (entryWeekMinutes <= 0) return 0
        if (entryWeekKey.isBlank() || entryWeekKey != currentWeekKey) return 0
        return entryWeekMinutes
    }

    /** Expires stale day/week scores on a fetched entry using canonical UTC keys. */
    fun expireStaleScores(
        entry: LeaderboardEntry,
        nowMs: Long = System.currentTimeMillis()
    ): LeaderboardEntry {
        val curDay = dayKeyUtc(nowMs)
        val curWeek = weekKeyUtc(nowMs)
        val derivedDay = entry.dayKey.ifBlank {
            if (entry.updatedAtMs > 0L) dayKeyUtc(entry.updatedAtMs) else ""
        }
        val derivedWeek = entry.weekKey.ifBlank {
            if (entry.updatedAtMs > 0L) weekKeyUtc(entry.updatedAtMs) else ""
        }
        return entry.copy(
            todayMinutes = effectiveTodayMinutes(entry.todayMinutes, derivedDay, curDay),
            weekMinutes = effectiveWeekMinutes(entry.weekMinutes, derivedWeek, curWeek),
            dayKey = derivedDay,
            weekKey = derivedWeek
        )
    }

    fun sortTodayRanking(
        entries: List<LeaderboardEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): List<LeaderboardEntry> {
        return entries
            .map { expireStaleScores(it, nowMs) }
            .filter { it.todayMinutes > 0 }
            .sortedWith(
                compareByDescending<LeaderboardEntry> { it.todayMinutes }
                    .thenByDescending { it.streakDays }
                    .thenBy { it.displayName.lowercase(Locale.ROOT) }
            )
    }

    fun sortWeekRanking(
        entries: List<LeaderboardEntry>,
        nowMs: Long = System.currentTimeMillis()
    ): List<LeaderboardEntry> {
        return entries
            .map { expireStaleScores(it, nowMs) }
            .filter { it.weekMinutes > 0 }
            .sortedWith(
                compareByDescending<LeaderboardEntry> { it.weekMinutes }
                    .thenByDescending { it.streakDays }
                    .thenBy { it.displayName.lowercase(Locale.ROOT) }
            )
    }
}
