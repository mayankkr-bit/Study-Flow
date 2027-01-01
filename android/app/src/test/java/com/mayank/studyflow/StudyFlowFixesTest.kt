package com.mayank.studyflow

import com.mayank.studyflow.data.AmbientCompanionsEngine
import com.mayank.studyflow.data.CloudStateMerger
import com.mayank.studyflow.data.LeaderboardClock
import com.mayank.studyflow.data.LeaderboardEntry
import com.mayank.studyflow.data.StudyRoom
import com.mayank.studyflow.data.StudyRoomMember
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant

class StudyFlowFixesTest {

    @Test
    fun leaderboardClock_usesCanonicalUtcDayAndWeekKeys() {
        // 2025-01-05T23:59:59Z (Sunday, ISO week 2025-W01)
        val sunEndMs = Instant.parse("2025-01-05T23:59:59Z").toEpochMilli()
        // 2025-01-06T00:00:01Z (Monday, ISO week 2025-W02)
        val monStartMs = Instant.parse("2025-01-06T00:00:01Z").toEpochMilli()

        assertEquals("2025-01-05", LeaderboardClock.dayKeyUtc(sunEndMs))
        assertEquals("2025-01-06", LeaderboardClock.dayKeyUtc(monStartMs))
        assertEquals("2025-W01", LeaderboardClock.weekKeyUtc(sunEndMs))
        assertEquals("2025-W02", LeaderboardClock.weekKeyUtc(monStartMs))
    }

    @Test
    fun leaderboardClock_expiresOldScoresAndRanksTodayAndWeekSeparately() {
        val nowMs = Instant.parse("2025-01-08T12:00:00Z").toEpochMilli()
        val curDay = LeaderboardClock.dayKeyUtc(nowMs)
        val curWeek = LeaderboardClock.weekKeyUtc(nowMs)

        val stale = LeaderboardEntry(
            uid = "u_stale",
            displayName = "Stale",
            todayMinutes = 300,
            weekMinutes = 900,
            streakDays = 10,
            dayKey = "2025-01-07",
            weekKey = "2025-W01",
            updatedAtMs = Instant.parse("2025-01-05T10:00:00Z").toEpochMilli()
        )
        val weekLeader = LeaderboardEntry(
            uid = "u_week",
            displayName = "WeekLeader",
            todayMinutes = 120,
            weekMinutes = 600,
            streakDays = 4,
            dayKey = "2025-01-07", // yesterday -> expired today, valid this week
            weekKey = curWeek,
            updatedAtMs = nowMs - 86_400_000L
        )
        val todayLeader = LeaderboardEntry(
            uid = "u_today",
            displayName = "TodayLeader",
            todayMinutes = 180,
            weekMinutes = 200,
            streakDays = 2,
            dayKey = curDay,
            weekKey = curWeek,
            updatedAtMs = nowMs
        )

        val expired = LeaderboardClock.expireStaleScores(stale, nowMs)
        assertEquals(0, expired.todayMinutes)
        assertEquals(0, expired.weekMinutes)

        val todayRanking = LeaderboardClock.sortTodayRanking(listOf(stale, weekLeader, todayLeader), nowMs)
        assertEquals(listOf("u_today"), todayRanking.map { it.uid })

        val weekRanking = LeaderboardClock.sortWeekRanking(listOf(stale, weekLeader, todayLeader), nowMs)
        assertEquals(listOf("u_week", "u_today"), weekRanking.map { it.uid })
    }

    @Test
    fun cloudStateMerger_adjustCompletedTasksByDate_unticksOriginalDay() {
        val counts = mutableMapOf("2025-01-07" to 3, "2025-01-08" to 1)

        // Complete a task today
        val recordedDay = CloudStateMerger.adjustCompletedTasksByDate(
            countsByDate = counts,
            nextCompleted = true,
            previousCompletedDateKey = null,
            todayKey = "2025-01-08"
        )
        assertEquals("2025-01-08", recordedDay)
        assertEquals(2, counts["2025-01-08"])

        // Untick a task that was completed yesterday — yesterday decreases, today stays untouched
        val clearedDay = CloudStateMerger.adjustCompletedTasksByDate(
            countsByDate = counts,
            nextCompleted = false,
            previousCompletedDateKey = "2025-01-07",
            todayKey = "2025-01-08"
        )
        assertNull(clearedDay)
        assertEquals(2, counts["2025-01-07"])
        assertEquals(2, counts["2025-01-08"])

        // Legacy task with no completedDateKey falls back safely to today and never goes negative
        counts["2025-01-08"] = 0
        CloudStateMerger.adjustCompletedTasksByDate(
            countsByDate = counts,
            nextCompleted = false,
            previousCompletedDateKey = null,
            todayKey = "2025-01-08"
        )
        assertEquals(0, counts["2025-01-08"])
    }

    @Test
    fun cloudStateMerger_mergesTasksSessionsAndMapsAcrossDevicesById() {
        val local = JSONObject().apply {
            put("xp", 500)
            put("longestStreak", 9)
            put("tasks", JSONArray().put(
                JSONObject().put("id", "t_local").put("title", "Phone task").put("completed", false)
            ).put(
                JSONObject().put("id", "t_shared").put("title", "Shared task").put("completed", true).put("updatedAtMs", 200L)
            ))
            put("sessionHistory", JSONArray().put(
                JSONObject().put("id", "s_local").put("durationMinutes", 25).put("timestampMs", 2000L)
            ))
            put("dailyMinutes", JSONObject().put("2025-01-08", 60).put("2025-01-07", 30))
            put("frozenDates", JSONArray().put("2025-01-02"))
        }

        val remote = JSONObject().apply {
            put("xp", 800)
            put("longestStreak", 5)
            put("tasks", JSONArray().put(
                JSONObject().put("id", "t_remote").put("title", "Tablet task").put("completed", false)
            ).put(
                JSONObject().put("id", "t_shared").put("title", "Shared task").put("completed", false).put("updatedAtMs", 100L)
            ))
            put("sessionHistory", JSONArray().put(
                JSONObject().put("id", "s_remote").put("durationMinutes", 50).put("timestampMs", 3000L)
            ))
            put("dailyMinutes", JSONObject().put("2025-01-08", 45).put("2025-01-06", 90))
            put("frozenDates", JSONArray().put("2025-01-01"))
        }

        val merged = CloudStateMerger.mergeDeviceStates(local, remote)

        // All 3 distinct tasks preserved; newer t_shared kept
        val tasks = merged.getJSONArray("tasks")
        assertEquals(3, tasks.length())
        val shared = (0 until tasks.length()).map { tasks.getJSONObject(it) }.first { it.getString("id") == "t_shared" }
        assertTrue(shared.getBoolean("completed"))

        // Both sessions preserved and sorted newest first by timestampMs
        val sessions = merged.getJSONArray("sessionHistory")
        assertEquals(2, sessions.length())
        assertEquals("s_remote", sessions.getJSONObject(0).getString("id"))
        assertEquals("s_local", sessions.getJSONObject(1).getString("id"))

        // Per-day maps take maxOf
        val dm = merged.getJSONObject("dailyMinutes")
        assertEquals(60, dm.getInt("2025-01-08"))
        assertEquals(30, dm.getInt("2025-01-07"))
        assertEquals(90, dm.getInt("2025-01-06"))

        // Monotonic XP, longestStreak, and frozenDates union
        assertEquals(800, merged.getInt("xp"))
        assertEquals(9, merged.getInt("longestStreak"))
        assertEquals(2, merged.getJSONArray("frozenDates").length())
    }

    @Test
    fun ambientCompanions_rankTitlesAndSeparateCountsWork() {
        val room = StudyRoom(
            code = "GLOB",
            roomId = "GLOB",
            name = "Global Hall",
            hostUid = "studyflow_public",
            subjectTag = "Global",
            maxCapacity = 250,
            companionsEnabled = true,
            isPinnedGlobal = true,
            isPublic = true,
            members = listOf(
                StudyRoomMember(uid = "real_1", username = "maya", displayName = "Maya", todayMinutes = 90, isStudying = true, isCompanion = false),
                StudyRoomMember(uid = "real_2", username = "dev", displayName = "Dev", todayMinutes = 40, isStudying = false, isCompanion = false)
            )
        )
        val merged = AmbientCompanionsEngine.mergeMembersWithCompanions(
            room.members,
            room,
            Instant.parse("2025-01-08T18:00:00Z").toEpochMilli()
        )
        val counts = AmbientCompanionsEngine.splitCounts(merged)
        assertEquals(2, counts.realTotal)
        assertEquals(1, counts.realFocusing)
        assertTrue(counts.companionTotal > 0)

        val companions = merged.filter { it.isCompanion }
        assertTrue(companions.all { it.rankTitle.isNotBlank() })
        assertFalse(companions.any { it.uid.startsWith("real_") })

        // Verify rank title scales with hours
        val starter = AmbientCompanionsEngine.rankTitleForMinutes(30, "seed")
        val elite = AmbientCompanionsEngine.rankTitleForMinutes(600, "seed")
        assertTrue(starter.isNotBlank() && elite.isNotBlank())
        assertTrue(starter != elite)

        // Verify all companion usernames obey the exact same regex as real users
        val usernameRegex = Regex("^[a-z0-9_]{3,18}$")
        assertTrue(companions.all { usernameRegex.matches(it.username) })

        // Verify daily study time resets to 0 right at 12:00 AM local midnight (no warmup floor)
        val ist = java.time.ZoneId.of("Asia/Kolkata")
        val midnightIst = Instant.parse("2025-01-08T18:30:00Z").toEpochMilli() // 2025-01-09 00:00 IST
        val justAfterMidnight = AmbientCompanionsEngine.companionsForRoom(
            roomId = "GLOB",
            utcNowMs = midnightIst,
            isGlobalHall = true,
            enabled = true,
            zoneId = ist
        )
        assertTrue(justAfterMidnight.all { it.todayMinutes == 0 })
        assertTrue(justAfterMidnight.all { usernameRegex.matches(it.username) })

        val middayIst = Instant.parse("2025-01-09T06:30:00Z").toEpochMilli() // 2025-01-09 12:00 IST
        val middayCompanions = AmbientCompanionsEngine.companionsForRoom(
            roomId = "GLOB",
            utcNowMs = middayIst,
            isGlobalHall = true,
            enabled = true,
            zoneId = ist
        )
        assertTrue(middayCompanions.all { it.todayMinutes > 0 })
    }

    @Test
    fun cloudStateMerger_preservesNewerLocalSettingsAndPersonalization() {
        val local = JSONObject().apply {
            put("stateUpdatedAtMs", 5000L)
            put("focusMinutes", 50)
            put("breakMinutes", 15)
            put("autoPomodoro", true)
            put("dailyReminderEnabled", true)
            put("dailyReminderHour", 20)
            put("plannerDailyHours", 6.5)
            put("dailyGoalMinutes", 390)
            put("dailyTargetUpdatedAtMs", 5000L)
            put("dailyMinutes", JSONObject().put("2025-01-07", 180))
            put("personalization", JSONObject().apply {
                put("hapticsEnabled", false)
                put("equippedSkinId", "ninja")
                put("unlockedLooks", JSONArray().put("look_obsidian_pro"))
            })
        }
        val remote = JSONObject().apply {
            put("stateUpdatedAtMs", 2000L)
            put("focusMinutes", 25)
            put("breakMinutes", 10)
            put("autoPomodoro", false)
            put("plannerDailyHours", 4.0)
            put("dailyGoalMinutes", 240)
            put("dailyTargetUpdatedAtMs", 2000L)
            put("dailyMinutes", JSONObject().put("2025-01-07", 30))
            put("personalization", JSONObject().apply {
                put("hapticsEnabled", true)
                put("equippedSkinId", "classic")
                put("unlockedLooks", JSONArray().put("look_crimson_pearl"))
            })
        }

        val merged = CloudStateMerger.mergeDeviceStates(local, remote)
        assertEquals(50, merged.getInt("focusMinutes"))
        assertEquals(15, merged.getInt("breakMinutes"))
        assertTrue(merged.getBoolean("autoPomodoro"))
        assertTrue(merged.getBoolean("dailyReminderEnabled"))
        assertEquals(20, merged.getInt("dailyReminderHour"))
        assertEquals(390, merged.getInt("dailyGoalMinutes"))
        assertEquals(180, merged.getJSONObject("dailyMinutes").getInt("2025-01-07"))

        val mergedP = merged.getJSONObject("personalization")
        assertFalse(mergedP.getBoolean("hapticsEnabled"))
        assertEquals("ninja", mergedP.getString("equippedSkinId"))
        assertEquals(2, mergedP.getJSONArray("unlockedLooks").length())
        assertEquals(5000L, merged.getLong("stateUpdatedAtMs"))
    }
}
