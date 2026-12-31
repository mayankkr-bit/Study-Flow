package com.mayank.studyflow.data

import org.json.JSONArray
import org.json.JSONObject

/**
 * Pure cross-device state merger and task-completion day tracker.
 * Merges tasks and focus sessions by ID so syncing across multiple devices
 * never wipes out records created on another device.
 */
object CloudStateMerger {

    /**
     * Adjusts per-day completed task counts when toggling a task.
     * - Checking (false -> true): increments [todayKey] and returns [todayKey] as completedDateKey.
     * - Unchecking (true -> false): decrements [previousCompletedDateKey] (falling back to [todayKey]
     *   only for legacy tasks saved before completedDateKey existed) and returns null.
     */
    fun adjustCompletedTasksByDate(
        countsByDate: MutableMap<String, Int>,
        nextCompleted: Boolean,
        previousCompletedDateKey: String?,
        todayKey: String
    ): String? {
        return if (nextCompleted) {
            countsByDate[todayKey] = (countsByDate[todayKey] ?: 0) + 1
            todayKey
        } else {
            val targetDay = previousCompletedDateKey?.takeIf { it.isNotBlank() } ?: todayKey
            val prev = countsByDate[targetDay] ?: 0
            countsByDate[targetDay] = (prev - 1).coerceAtLeast(0)
            null
        }
    }

    /**
     * Merges a list of JSON object records by their unique string ID field.
     * Preserves every distinct ID from both [localArr] and [remoteArr].
     * When the same ID exists on both sides, [pickWinner] chooses which record to keep.
     */
    fun mergeJsonObjectsById(
        localArr: JSONArray?,
        remoteArr: JSONArray?,
        idKey: String = "id",
        pickWinner: (local: JSONObject, remote: JSONObject) -> JSONObject = { local, remote ->
            val localTs = local.optLong("updatedAtMs", 0L)
            val remoteTs = remote.optLong("updatedAtMs", 0L)
            when {
                remoteTs > localTs -> remote
                localTs > remoteTs -> local
                else -> local
            }
        }
    ): JSONArray {
        val merged = linkedMapOf<String, JSONObject>()
        val noIdItems = mutableListOf<JSONObject>()

        fun ingest(arr: JSONArray?, isRemote: Boolean) {
            if (arr == null) return
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                val copy = JSONObject(obj.toString())
                val id = copy.optString(idKey, "").trim()
                if (id.isEmpty()) {
                    noIdItems.add(copy)
                    continue
                }
                val existing = merged[id]
                if (existing == null) {
                    merged[id] = copy
                } else {
                    merged[id] = if (isRemote) {
                        pickWinner(existing, copy)
                    } else {
                        pickWinner(copy, existing)
                    }
                }
            }
        }

        ingest(localArr, isRemote = false)
        ingest(remoteArr, isRemote = true)

        val result = JSONArray()
        merged.values.forEach { result.put(it) }
        noIdItems.forEach { result.put(it) }
        return result
    }

    /**
     * Merges two StudyFlow state JSON snapshots safely across devices without losing
     * tasks, sessions, subjects, planner targets, or daily study totals from either side.
     * Base metadata starts from [remoteRoot], then merges local records in.
     */
    fun mergeDeviceStates(localRoot: JSONObject, remoteRoot: JSONObject): JSONObject {
        val merged = JSONObject(remoteRoot.toString())

        // 1. Tasks merged by ID (prefer newer updatedAtMs, else keep richer/completed record)
        val mergedTasks = mergeJsonObjectsById(
            localArr = localRoot.optJSONArray("tasks"),
            remoteArr = remoteRoot.optJSONArray("tasks"),
            idKey = "id",
            pickWinner = { local, remote ->
                val lTs = local.optLong("updatedAtMs", 0L)
                val rTs = remote.optLong("updatedAtMs", 0L)
                when {
                    lTs > rTs -> local
                    rTs > lTs -> remote
                    local.optInt("completedPomodoros", 0) > remote.optInt("completedPomodoros", 0) -> local
                    remote.optInt("completedPomodoros", 0) > local.optInt("completedPomodoros", 0) -> remote
                    local.optBoolean("completed", false) && !remote.optBoolean("completed", false) -> local
                    remote.optBoolean("completed", false) && !local.optBoolean("completed", false) -> remote
                    local.optString("notes", "").length > remote.optString("notes", "").length -> local
                    else -> remote
                }
            }
        )
        merged.put("tasks", mergedTasks)

        // 2. Sessions merged by ID (union across devices, sorted newest first)
        val mergedSessionsRaw = mergeJsonObjectsById(
            localArr = localRoot.optJSONArray("sessionHistory"),
            remoteArr = remoteRoot.optJSONArray("sessionHistory"),
            idKey = "id",
            pickWinner = { local, remote ->
                val lDur = local.optInt("durationMinutes", local.optInt("minutes", 0))
                val rDur = remote.optInt("durationMinutes", remote.optInt("minutes", 0))
                if (lDur >= rDur) local else remote
            }
        )
        val sessionList = mutableListOf<JSONObject>()
        for (i in 0 until mergedSessionsRaw.length()) {
            mergedSessionsRaw.optJSONObject(i)?.let { sessionList.add(it) }
        }
        sessionList.sortByDescending {
            it.optLong(
                "timestampMs",
                it.optLong(
                    "endTimeMs",
                    it.optLong("endedAtMs", it.optLong("timestamp", it.optLong("endEpochMs", 0L)))
                )
            )
        }
        val mergedSessions = JSONArray()
        sessionList.take(1000).forEach { mergedSessions.put(it) }
        merged.put("sessionHistory", mergedSessions)

        // 3. Subjects & Planner Targets merged by ID
        merged.put(
            "subjects",
            mergeJsonObjectsById(
                localArr = localRoot.optJSONArray("subjects"),
                remoteArr = remoteRoot.optJSONArray("subjects"),
                idKey = "id"
            )
        )
        merged.put(
            "plannerTargets",
            mergeJsonObjectsById(
                localArr = localRoot.optJSONArray("plannerTargets"),
                remoteArr = remoteRoot.optJSONArray("plannerTargets"),
                idKey = "id",
                pickWinner = { local, remote ->
                    val lHrs = local.optDouble("hoursCompleted", 0.0)
                    val rHrs = remote.optDouble("hoursCompleted", 0.0)
                    if (lHrs >= rHrs) local else remote
                }
            )
        )

        // 4. Per-day numeric maps merged via maxOf so progress from neither device is lost
        listOf("dailyMinutes", "dailySessions", "dailyXpByDate", "completedTasksByDate", "subjectMinutes").forEach { key ->
            val lObj = localRoot.optJSONObject(key)
            val rObj = remoteRoot.optJSONObject(key)
            if (lObj != null || rObj != null) {
                merged.put(key, mergeIntMapMax(lObj, rObj))
            }
        }

        // 5. Frozen streak dates merged via set union
        val frozenSet = linkedSetOf<String>()
        listOf(localRoot.optJSONArray("frozenDates"), remoteRoot.optJSONArray("frozenDates")).forEach { arr ->
            if (arr != null) {
                for (i in 0 until arr.length()) {
                    val d = arr.optString(i, "").trim()
                    if (d.isNotEmpty()) frozenSet.add(d)
                }
            }
        }
        val frozenArr = JSONArray()
        frozenSet.sorted().forEach { frozenArr.put(it) }
        merged.put("frozenDates", frozenArr)

        // 6. Monotonic XP & longest streak
        val maxXp = maxOf(
            localRoot.optInt("xp", localRoot.optInt("lifetimeXp", 0)),
            remoteRoot.optInt("xp", remoteRoot.optInt("lifetimeXp", 0))
        )
        if (maxXp > 0) {
            merged.put("xp", maxXp)
            merged.put("lifetimeXp", maxXp)
        }
        val maxBalance = maxOf(
            localRoot.optInt("xpBalance", localRoot.optInt("spendableXp", 0)),
            remoteRoot.optInt("xpBalance", remoteRoot.optInt("spendableXp", 0))
        )
        if (maxBalance > 0) {
            merged.put("xpBalance", maxBalance)
            merged.put("spendableXp", maxBalance)
        }
        val maxLongestStreak = maxOf(
            localRoot.optInt("longestStreak", 0),
            remoteRoot.optInt("longestStreak", 0)
        )
        if (maxLongestStreak > 0) {
            merged.put("longestStreak", maxLongestStreak)
        }

        // 7. Preserve planner rest days and settings (prefer newer stateUpdatedAtMs, else keep local when remote lacks the key)
        val localUpdatedMs = localRoot.optLong("stateUpdatedAtMs", 0L)
        val remoteUpdatedMs = remoteRoot.optLong("stateUpdatedAtMs", 0L)
        val localSettingsNewer = localUpdatedMs > remoteUpdatedMs
        val settingKeys = listOf(
            "focusMinutes",
            "breakMinutes",
            "clockStyle",
            "clockFont",
            "ambientSound",
            "ambientVolume",
            "chimeTone",
            "autoPomodoro",
            "continuousMode",
            "autoFullscreenOnStart",
            "soundMuted",
            "strictModeEnabled",
            "alertsEnabled",
            "buddyCollapsed",
            "buddyVerticalOffsetDp",
            "selectedSubjectId",
            "dailyGoalTitle",
            "dailyReminderEnabled",
            "dailyReminderHour",
            "dailyReminderMinute",
            "plannerRestDays"
        )
        settingKeys.forEach { key ->
            if (localRoot.has(key) && (!merged.has(key) || localSettingsNewer)) {
                merged.put(key, localRoot.get(key))
            }
        }
        val localTargetTs = localRoot.optLong("dailyTargetUpdatedAtMs", 0L)
        val remoteTargetTs = remoteRoot.optLong("dailyTargetUpdatedAtMs", 0L)
        if ((localRoot.has("plannerDailyHours") || localRoot.has("dailyGoalMinutes")) &&
            (!merged.has("plannerDailyHours") && !merged.has("dailyGoalMinutes") || localTargetTs > remoteTargetTs)
        ) {
            if (localRoot.has("plannerDailyHours")) merged.put("plannerDailyHours", localRoot.get("plannerDailyHours"))
            if (localRoot.has("dailyGoalMinutes")) merged.put("dailyGoalMinutes", localRoot.get("dailyGoalMinutes"))
            if (localTargetTs > 0L) merged.put("dailyTargetUpdatedAtMs", localTargetTs)
        }

        // Merge personalization objects cleanly without dropping newer local preferences or owned unlocks
        val localP = localRoot.optJSONObject("personalization")
        val remoteP = remoteRoot.optJSONObject("personalization")
        if (localP != null || remoteP != null) {
            val outP = if (remoteP != null) JSONObject(remoteP.toString()) else JSONObject()
            if (localP != null) {
                val pKeys = listOf(
                    "hapticsEnabled",
                    "equippedSkinId",
                    "buddyDesignId",
                    "examWeekMinimalMode",
                    "floatingBuddyEnabled",
                    "focusBlockerEnabled",
                    "dynamicSkyTintEnabled",
                    "ambientParticlesEnabled",
                    "pinnedExamId",
                    "anchorTaskId",
                    "anchorTaskTitle",
                    "anchorTaskDayKey",
                    "anchorTaskCompleted",
                    "nyBannerDismissed",
                    "displayName",
                    "username",
                    "gender",
                    "studyTrack",
                    "examTag"
                )
                pKeys.forEach { key ->
                    if (!localP.has(key)) return@forEach
                    val localVal = localP.opt(key)
                    val remoteMissingOrBlank = !outP.has(key) ||
                        (outP.opt(key) is String && outP.optString(key, "").isBlank())
                    if (remoteMissingOrBlank || (localSettingsNewer && !(localVal is String && localVal.isBlank()))) {
                        outP.put(key, localVal)
                    }
                }
                val unionSetKeys = listOf(
                    "unlockedLooks",
                    "unlockedPalettes",
                    "unlockedAccents",
                    "unlockedWallpapers",
                    "unlockedClockStyles",
                    "unlockedSounds",
                    "unlockedChimes",
                    "unlockedSkins",
                    "unlockedBuddyDesigns",
                    "unlockedPromoBadges",
                    "claimedQuestIds",
                    "claimedBadgeIds",
                    "pinnedTop3TaskIds"
                )
                unionSetKeys.forEach { key ->
                    val mergedSet = linkedSetOf<String>()
                    listOf(outP.optJSONArray(key), localP.optJSONArray(key)).forEach { arr ->
                        if (arr != null) {
                            for (i in 0 until arr.length()) {
                                val s = arr.optString(i, "").trim()
                                if (s.isNotEmpty()) mergedSet.add(s)
                            }
                        }
                    }
                    if (mergedSet.isNotEmpty()) {
                        val outArr = JSONArray()
                        mergedSet.forEach { outArr.put(it) }
                        outP.put(key, outArr)
                    }
                }
            }
            merged.put("personalization", outP)
        }

        // Preserve newer streak/ad metadata so daily caps and recovery balance stay consistent
        if (localRoot.optInt("streak", 0) > merged.optInt("streak", 0)) {
            merged.put("streak", localRoot.optInt("streak", 0))
        }
        if (localRoot.optInt("streakFreezes", 0) > merged.optInt("streakFreezes", 0)) {
            merged.put("streakFreezes", localRoot.optInt("streakFreezes", 0))
        }
        val latestUpdatedMs = maxOf(localUpdatedMs, remoteUpdatedMs)
        if (latestUpdatedMs > 0L) {
            merged.put("stateUpdatedAtMs", latestUpdatedMs)
        }

        return merged
    }

    private fun mergeIntMapMax(a: JSONObject?, b: JSONObject?): JSONObject {
        val out = JSONObject()
        val keys = linkedSetOf<String>()
        a?.keys()?.forEach { keys.add(it) }
        b?.keys()?.forEach { keys.add(it) }
        keys.forEach { k ->
            val av = a?.optInt(k, 0)?.coerceAtLeast(0) ?: 0
            val bv = b?.optInt(k, 0)?.coerceAtLeast(0) ?: 0
            out.put(k, maxOf(av, bv))
        }
        return out
    }
}
