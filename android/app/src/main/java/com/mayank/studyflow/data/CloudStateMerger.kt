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
