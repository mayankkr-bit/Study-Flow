package com.mayank.studyflow.data

import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

enum class ShortsBlockMode(val key: String) {
    ALWAYS("always"),
    FOCUS_ONLY("focus_only");

    companion object {
        fun fromKey(raw: String?): ShortsBlockMode =
            entries.firstOrNull { it.key == raw } ?: FOCUS_ONLY
    }
}

data class AutoBlockSchedule(
    val id: String,
    val label: String,
    val startMinutes: Int, // 0..1439
    val endMinutes: Int,   // 0..1439 (may be < startMinutes for overnight e.g. 23:00..06:00)
    val daysOfWeek: Set<Int> = setOf(
        Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
        Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
    ),
    val enabled: Boolean = true
)

data class BlockerSettings(
    val blockedPackages: Set<String> = emptySet(),
    val blockYouTubeShorts: Boolean = false,
    val blockInstagramReels: Boolean = false,
    val blockFacebookReels: Boolean = false,
    val blockSnapchatSpotlight: Boolean = false,
    val shortsBlockMode: ShortsBlockMode = ShortsBlockMode.FOCUS_ONLY,
    val dailyLimitsMinutes: Map<String, Int> = emptyMap(),
    val strictLockLimits: Boolean = false,
    val schedules: List<AutoBlockSchedule> = emptyList(),
    val unlockPhraseEnabled: Boolean = false,
    val unlockPhraseText: String = BlockerStore.DEFAULT_UNLOCK_PHRASE
) {
    val anyShortsEnabled: Boolean
        get() = blockYouTubeShorts || blockInstagramReels || blockFacebookReels || blockSnapchatSpotlight

    val activeRuleCount: Int
        get() = blockedPackages.size + dailyLimitsMinutes.size + schedules.count { it.enabled } + (if (anyShortsEnabled) 1 else 0)
}

data class InstalledAppItem(
    val packageName: String,
    val label: String,
    val icon: Drawable? = null,
    val usedMinutesToday: Int = 0
)

data class AppUsageRow(
    val packageName: String,
    val label: String,
    val minutesToday: Int,
    val icon: Drawable? = null,
    val isProductive: Boolean = false,
    val isDistracting: Boolean = false
)

data class ScreenTimeSummary(
    val totalMinutes: Int = 0,
    val productiveMinutes: Int = 0,
    val distractingMinutes: Int = 0,
    val topApps: List<AppUsageRow> = emptyList()
)

/**
 * SharedPreferences-backed store for Focus Blocker settings, daily app limits,
 * Play-Store-safe launcher app queries (NO QUERY_ALL_PACKAGES), and UsageStatsManager queries.
 * Committed synchronously so StudyFlowBlockerService sees every change immediately.
 */
object BlockerStore {
    private const val PREFS_NAME = "studyflow_blocker_prefs"
    private const val KEY_BLOCKED_PACKAGES = "blocked_packages"
    private const val KEY_YT_SHORTS = "block_yt_shorts"
    private const val KEY_IG_REELS = "block_ig_reels"
    private const val KEY_FB_REELS = "block_fb_reels"
    private const val KEY_SNAP_SPOTLIGHT = "block_snap_spotlight"
    private const val KEY_SHORTS_MODE = "shorts_block_mode"
    private const val KEY_DAILY_LIMITS_JSON = "daily_limits_json"
    private const val KEY_STRICT_LOCK_LIMITS = "strict_lock_limits"
    private const val KEY_STRICT_FOCUS_ACTIVE = "strict_focus_active"
    private const val KEY_BLOCK_COUNT_DATE = "block_count_date"
    private const val KEY_BLOCK_COUNT_TODAY = "block_count_today"
    private const val KEY_TEMP_BREAKS_JSON = "temp_breaks_json"
    private const val KEY_SCHEDULES_JSON = "auto_block_schedules_json"
    private const val KEY_UNLOCK_PHRASE_ENABLED = "unlock_phrase_enabled"
    private const val KEY_UNLOCK_PHRASE_TEXT = "unlock_phrase_text"

    const val DEFAULT_UNLOCK_PHRASE = "I choose short-term scrolling over my goal."

    val SCHEDULE_PRESETS: List<AutoBlockSchedule> = listOf(
        AutoBlockSchedule(
            id = "preset_morning_study",
            label = "Morning Study",
            startMinutes = 6 * 60,
            endMinutes = 9 * 60,
            daysOfWeek = setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY
            ),
            enabled = true
        ),
        AutoBlockSchedule(
            id = "preset_sleep_guard",
            label = "Sleep Guard",
            startMinutes = 23 * 60,
            endMinutes = 6 * 60,
            daysOfWeek = setOf(
                Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
            ),
            enabled = true
        )
    )

    val POPULAR_APP_CHIPS: List<Pair<String, List<String>>> = listOf(
        "Instagram" to listOf("com.instagram.android"),
        "YouTube" to listOf("com.google.android.youtube"),
        "Facebook" to listOf("com.facebook.katana", "com.facebook.lite"),
        "Snapchat" to listOf("com.snapchat.android"),
        "Reddit" to listOf("com.reddit.frontpage"),
        "X" to listOf("com.twitter.android"),
        "Games" to listOf("game", "supercell", "mojang", "garena", "pubg", "roblox")
    )

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(context: Context): BlockerSettings {
        val p = prefs(context)
        val blockedSet = try {
            val raw = p.getString(KEY_BLOCKED_PACKAGES, "[]").orEmpty()
            val arr = JSONArray(raw)
            buildSet {
                for (i in 0 until arr.length()) {
                    val pkg = arr.optString(i, "").trim()
                    if (pkg.isNotEmpty()) add(pkg)
                }
            }
        } catch (_: Throwable) {
            emptySet()
        }

        val limitsMap = try {
            val raw = p.getString(KEY_DAILY_LIMITS_JSON, "{}").orEmpty()
            val obj = JSONObject(raw)
            buildMap {
                val keys = obj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = obj.optInt(k, 0)
                    if (k.isNotBlank() && v > 0) put(k, v.coerceIn(1, 720))
                }
            }
        } catch (_: Throwable) {
            emptyMap()
        }

        val schedulesList = try {
            val raw = p.getString(KEY_SCHEDULES_JSON, "[]").orEmpty()
            val arr = JSONArray(raw)
            buildList {
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    val id = obj.optString("id", "").trim()
                    val label = obj.optString("label", "").trim().ifBlank { "Schedule" }
                    if (id.isEmpty()) continue
                    val startMin = obj.optInt("startMinutes", 6 * 60).coerceIn(0, 1439)
                    val endMin = obj.optInt("endMinutes", 9 * 60).coerceIn(0, 1439)
                    val daysArr = obj.optJSONArray("daysOfWeek")
                    val days = buildSet {
                        if (daysArr != null) {
                            for (j in 0 until daysArr.length()) {
                                val d = daysArr.optInt(j, -1)
                                if (d in Calendar.SUNDAY..Calendar.SATURDAY) add(d)
                            }
                        }
                    }.ifEmpty {
                        setOf(
                            Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                            Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY
                        )
                    }
                    add(
                        AutoBlockSchedule(
                            id = id,
                            label = label,
                            startMinutes = startMin,
                            endMinutes = endMin,
                            daysOfWeek = days,
                            enabled = obj.optBoolean("enabled", true)
                        )
                    )
                }
            }
        } catch (_: Throwable) {
            emptyList()
        }

        val unlockPhrase = p.getString(KEY_UNLOCK_PHRASE_TEXT, DEFAULT_UNLOCK_PHRASE)
            ?.trim()
            ?.takeIf { it.isNotBlank() }
            ?: DEFAULT_UNLOCK_PHRASE

        return BlockerSettings(
            blockedPackages = blockedSet,
            blockYouTubeShorts = p.getBoolean(KEY_YT_SHORTS, false),
            blockInstagramReels = p.getBoolean(KEY_IG_REELS, false),
            blockFacebookReels = p.getBoolean(KEY_FB_REELS, false),
            blockSnapchatSpotlight = p.getBoolean(KEY_SNAP_SPOTLIGHT, false),
            shortsBlockMode = ShortsBlockMode.fromKey(p.getString(KEY_SHORTS_MODE, ShortsBlockMode.FOCUS_ONLY.key)),
            dailyLimitsMinutes = limitsMap,
            strictLockLimits = p.getBoolean(KEY_STRICT_LOCK_LIMITS, false),
            schedules = schedulesList,
            unlockPhraseEnabled = p.getBoolean(KEY_UNLOCK_PHRASE_ENABLED, false),
            unlockPhraseText = unlockPhrase
        )
    }

    fun save(context: Context, settings: BlockerSettings) {
        val blockedArr = JSONArray()
        settings.blockedPackages.sorted().forEach { blockedArr.put(it) }
        val limitsObj = JSONObject()
        settings.dailyLimitsMinutes.forEach { (pkg, mins) ->
            if (pkg.isNotBlank() && mins > 0) limitsObj.put(pkg, mins.coerceIn(1, 720))
        }
        val schedulesArr = JSONArray()
        settings.schedules.forEach { s ->
            val obj = JSONObject().apply {
                put("id", s.id)
                put("label", s.label.take(36))
                put("startMinutes", s.startMinutes.coerceIn(0, 1439))
                put("endMinutes", s.endMinutes.coerceIn(0, 1439))
                put("enabled", s.enabled)
                val dArr = JSONArray()
                s.daysOfWeek.sorted().forEach { dArr.put(it) }
                put("daysOfWeek", dArr)
            }
            schedulesArr.put(obj)
        }
        try {
            prefs(context).edit()
                .putString(KEY_BLOCKED_PACKAGES, blockedArr.toString())
                .putBoolean(KEY_YT_SHORTS, settings.blockYouTubeShorts)
                .putBoolean(KEY_IG_REELS, settings.blockInstagramReels)
                .putBoolean(KEY_FB_REELS, settings.blockFacebookReels)
                .putBoolean(KEY_SNAP_SPOTLIGHT, settings.blockSnapchatSpotlight)
                .putString(KEY_SHORTS_MODE, settings.shortsBlockMode.key)
                .putString(KEY_DAILY_LIMITS_JSON, limitsObj.toString())
                .putBoolean(KEY_STRICT_LOCK_LIMITS, settings.strictLockLimits)
                .putString(KEY_SCHEDULES_JSON, schedulesArr.toString())
                .putBoolean(KEY_UNLOCK_PHRASE_ENABLED, settings.unlockPhraseEnabled)
                .putString(KEY_UNLOCK_PHRASE_TEXT, settings.unlockPhraseText.trim().ifBlank { DEFAULT_UNLOCK_PHRASE })
                .commit()
        } catch (_: Throwable) {
        }
    }

    /**
     * Checks whether any enabled recurring Auto-Block Schedule matches the current local time.
     * Supports both same-day windows (06:00–09:00) and overnight windows (23:00–06:00).
     */
    fun getActiveScheduleNow(settings: BlockerSettings, nowCal: Calendar = Calendar.getInstance()): AutoBlockSchedule? {
        if (settings.schedules.isEmpty()) return null
        val curMin = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val todayDow = nowCal.get(Calendar.DAY_OF_WEEK)
        val yesterdayDow = if (todayDow == Calendar.SUNDAY) Calendar.SATURDAY else todayDow - 1
        return settings.schedules.firstOrNull { s ->
            if (!s.enabled || s.startMinutes == s.endMinutes || s.daysOfWeek.isEmpty()) return@firstOrNull false
            if (s.startMinutes < s.endMinutes) {
                todayDow in s.daysOfWeek && curMin in s.startMinutes until s.endMinutes
            } else {
                // Overnight: active either from start..23:59 on start day, or 00:00..end on following day
                (todayDow in s.daysOfWeek && curMin >= s.startMinutes) ||
                    (yesterdayDow in s.daysOfWeek && curMin < s.endMinutes)
            }
        }
    }

    fun isAnyScheduleActiveNow(settings: BlockerSettings): Boolean =
        getActiveScheduleNow(settings) != null

    fun formatScheduleTime(minutesFromMidnight: Int): String {
        val safe = ((minutesFromMidnight % 1440) + 1440) % 1440
        val h24 = safe / 60
        val m = safe % 60
        val amPm = if (h24 < 12) "AM" else "PM"
        val h12 = when {
            h24 == 0 -> 12
            h24 > 12 -> h24 - 12
            else -> h24
        }
        return "%d:%02d %s".format(h12, m, amPm)
    }

    fun formatDaysShort(days: Set<Int>): String {
        if (days.size == 7) return "Every day"
        val weekdays = setOf(Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY, Calendar.THURSDAY, Calendar.FRIDAY)
        val monSat = weekdays + Calendar.SATURDAY
        if (days == monSat) return "Mon–Sat"
        if (days == weekdays) return "Mon–Fri"
        val ordered = listOf(
            Calendar.MONDAY to "Mon",
            Calendar.TUESDAY to "Tue",
            Calendar.WEDNESDAY to "Wed",
            Calendar.THURSDAY to "Thu",
            Calendar.FRIDAY to "Fri",
            Calendar.SATURDAY to "Sat",
            Calendar.SUNDAY to "Sun"
        )
        return ordered.filter { it.first in days }.joinToString(", ") { it.second }
    }

    fun setStrictFocusActive(context: Context, active: Boolean) {
        try {
            prefs(context).edit().putBoolean(KEY_STRICT_FOCUS_ACTIVE, active).commit()
        } catch (_: Throwable) {
        }
    }

    fun isStrictFocusActive(context: Context): Boolean {
        return try {
            val (running, _) = getFocusTimerStatus(context)
            running && prefs(context).getBoolean(KEY_STRICT_FOCUS_ACTIVE, false)
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Reads active Focus/Count-Up timer state directly from StudyFlow's persisted timer prefs.
     * Returns Pair(isActiveFocusSession, remainingMinutes).
     */
    fun getFocusTimerStatus(context: Context): Pair<Boolean, Int> {
        return try {
            val sp = context.applicationContext.getSharedPreferences(
                StudyFlowStateStore.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val isRunning = sp.getBoolean("timer_running", false)
            val mode = sp.getString("timer_mode", "focus").orEmpty()
            if (!isRunning || mode.equals("break", ignoreCase = true)) {
                return false to 0
            }
            val endEpochMs = sp.getLong("timer_end_epoch_ms", 0L)
            if (mode.equals("count_up", ignoreCase = true)) {
                return true to 0
            }
            val now = System.currentTimeMillis()
            if (endEpochMs > now) {
                val remMin = ((endEpochMs - now + 59_999L) / 60_000L).toInt().coerceAtLeast(1)
                true to remMin
            } else {
                false to 0
            }
        } catch (_: Throwable) {
            false to 0
        }
    }

    /**
     * Reads active Focus timer state with exact seconds remaining for live overlay countdowns.
     */
    fun getFocusTimerRemainingSeconds(context: Context): Pair<Boolean, Int> {
        return try {
            val sp = context.applicationContext.getSharedPreferences(
                StudyFlowStateStore.PREFS_NAME,
                Context.MODE_PRIVATE
            )
            val isRunning = sp.getBoolean("timer_running", false)
            val mode = sp.getString("timer_mode", "focus").orEmpty()
            if (!isRunning || mode.equals("break", ignoreCase = true)) {
                return false to 0
            }
            if (mode.equals("count_up", ignoreCase = true)) {
                return true to 0
            }
            val endEpochMs = sp.getLong("timer_end_epoch_ms", 0L)
            val now = System.currentTimeMillis()
            if (endEpochMs > now) {
                true to ((endEpochMs - now) / 1000L).toInt().coerceAtLeast(1)
            } else {
                false to 0
            }
        } catch (_: Throwable) {
            false to 0
        }
    }

    private fun todayDateKey(): String {
        val cal = Calendar.getInstance()
        return "%04d-%02d-%02d".format(
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }

    /** Increments today's blocked distractions count and returns the updated count. */
    fun recordBlockEvent(context: Context): Int {
        return try {
            val p = prefs(context)
            val today = todayDateKey()
            val storedDate = p.getString(KEY_BLOCK_COUNT_DATE, "").orEmpty()
            val prev = if (storedDate == today) p.getInt(KEY_BLOCK_COUNT_TODAY, 0) else 0
            val next = (prev + 1).coerceAtLeast(1)
            p.edit()
                .putString(KEY_BLOCK_COUNT_DATE, today)
                .putInt(KEY_BLOCK_COUNT_TODAY, next)
                .commit()
            next
        } catch (_: Throwable) {
            1
        }
    }

    /** Returns Pair(blockedCountToday, estimatedMinutesSavedToday). */
    fun getTodayBlockStats(context: Context): Pair<Int, Int> {
        return try {
            val p = prefs(context)
            val today = todayDateKey()
            val count = if (p.getString(KEY_BLOCK_COUNT_DATE, "") == today) {
                p.getInt(KEY_BLOCK_COUNT_TODAY, 0).coerceAtLeast(0)
            } else {
                0
            }
            count to (count * 3)
        } catch (_: Throwable) {
            0 to 0
        }
    }

    /** Grants a temporary break window (default 2 min) for a package in Normal Mode only. */
    fun grantTempBreak(context: Context, packageName: String, durationMs: Long = 120_000L) {
        if (packageName.isBlank()) return
        try {
            val p = prefs(context)
            val now = System.currentTimeMillis()
            val obj = try { JSONObject(p.getString(KEY_TEMP_BREAKS_JSON, "{}").orEmpty()) } catch (_: Throwable) { JSONObject() }
            obj.put(packageName, now + durationMs)
            p.edit().putString(KEY_TEMP_BREAKS_JSON, obj.toString()).commit()
        } catch (_: Throwable) {
        }
    }

    fun isTempBreakActive(context: Context, packageName: String): Boolean {
        if (packageName.isBlank()) return false
        return try {
            val raw = prefs(context).getString(KEY_TEMP_BREAKS_JSON, "{}").orEmpty()
            val obj = JSONObject(raw)
            val until = obj.optLong(packageName, 0L)
            until > System.currentTimeMillis()
        } catch (_: Throwable) {
            false
        }
    }

    /**
     * Queries only launcher-visible installed apps via Intent.ACTION_MAIN + CATEGORY_LAUNCHER.
     * Zero QUERY_ALL_PACKAGES permission required!
     */
    fun loadLaunchableApps(context: Context): List<InstalledAppItem> {
        return try {
            val pm = context.packageManager
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.queryIntentActivities(intent, PackageManager.ResolveInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.queryIntentActivities(intent, 0)
            }
            val usageMap = getTodayUsageMinutesMap(context)
            val selfPkg = context.packageName
            val seen = mutableSetOf<String>()
            val items = mutableListOf<InstalledAppItem>()
            for (ri in resolved) {
                val pkg = ri.activityInfo?.packageName ?: continue
                if (pkg == selfPkg || !seen.add(pkg)) continue
                val label = runCatching { ri.loadLabel(pm)?.toString().orEmpty() }.getOrDefault("")
                    .ifBlank { pkg.substringAfterLast('.') }
                val icon = runCatching { ri.loadIcon(pm) }.getOrNull()
                items.add(
                    InstalledAppItem(
                        packageName = pkg,
                        label = label,
                        icon = icon,
                        usedMinutesToday = usageMap[pkg] ?: 0
                    )
                )
            }
            items.sortedBy { it.label.lowercase() }
        } catch (_: Throwable) {
            emptyList()
        }
    }

    /**
     * Queries today's foreground usage duration (minutes) per package using UsageStatsManager.
     * Returns empty map safely when Usage Access permission is not granted.
     */
    fun getTodayUsageMinutesMap(context: Context): Map<String, Int> {
        return try {
            val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return emptyMap()
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val startMs = cal.timeInMillis
            val nowMs = System.currentTimeMillis()
            val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, startMs, nowMs)
                ?: return emptyMap()
            val totals = mutableMapOf<String, Long>()
            for (entry in stats) {
                val pkg = entry.packageName ?: continue
                val fgMs = entry.totalTimeInForeground
                if (fgMs > 0L) {
                    totals[pkg] = (totals[pkg] ?: 0L) + fgMs
                }
            }
            totals.mapValues { (_, ms) -> (ms / 60_000L).toInt().coerceAtLeast(0) }
        } catch (_: Throwable) {
            emptyMap()
        }
    }

    fun getTodayUsageMinutesFor(context: Context, packageName: String): Int {
        return getTodayUsageMinutesMap(context)[packageName] ?: 0
    }

    private val KNOWN_DISTRACTING_PACKAGES = setOf(
        "com.instagram.android",
        "com.google.android.youtube",
        "com.facebook.katana",
        "com.facebook.lite",
        "com.snapchat.android",
        "com.reddit.frontpage",
        "com.twitter.android",
        "com.zhiliaoapp.musically",
        "com.ss.android.ugc.trill",
        "com.netflix.mediaclient",
        "tv.twitch.android.app",
        "com.pinterest"
    )

    private fun isIgnoredSystemUsagePackage(pkg: String, selfPkg: String): Boolean {
        if (pkg == selfPkg) return false
        return pkg == "android" ||
            pkg == "com.android.systemui" ||
            pkg == "com.android.settings" ||
            pkg == "com.google.android.packageinstaller" ||
            pkg == "com.android.packageinstaller" ||
            pkg == "com.google.android.permissioncontroller" ||
            pkg == "com.android.permissioncontroller" ||
            pkg.contains("launcher", ignoreCase = true) ||
            pkg.contains("inputmethod", ignoreCase = true)
    }

    /**
     * Builds a clean Screen Time summary for Today using UsageStatsManager.
     * Filters out system launchers/systemui so totals reflect real user-facing apps.
     */
    fun getTodayScreenTimeSummary(context: Context, maxTopApps: Int = 3): ScreenTimeSummary {
        return try {
            val usageMap = getTodayUsageMinutesMap(context)
            if (usageMap.isEmpty()) return ScreenTimeSummary()

            val selfPkg = context.packageName
            val settings = load(context)
            val distractingSet = settings.blockedPackages + settings.dailyLimitsMinutes.keys + KNOWN_DISTRACTING_PACKAGES

            val filtered = usageMap.entries
                .filter { (pkg, mins) -> mins > 0 && !isIgnoredSystemUsagePackage(pkg, selfPkg) }

            if (filtered.isEmpty()) return ScreenTimeSummary()

            val totalMinutes = filtered.sumOf { it.value }
            val productiveMinutes = filtered
                .filter { (pkg, _) -> pkg == selfPkg }
                .sumOf { it.value }
            val distractingMinutes = filtered
                .filter { (pkg, _) -> pkg != selfPkg && distractingSet.contains(pkg) }
                .sumOf { it.value }

            val pm = context.packageManager
            val topApps = filtered
                .sortedByDescending { it.value }
                .take(maxTopApps.coerceIn(1, 12))
                .map { (pkg, mins) ->
                    val label = if (pkg == selfPkg) "StudyFlow" else getAppLabel(context, pkg)
                    val icon = runCatching { pm.getApplicationIcon(pkg) }.getOrNull()
                    AppUsageRow(
                        packageName = pkg,
                        label = label,
                        minutesToday = mins,
                        icon = icon,
                        isProductive = pkg == selfPkg,
                        isDistracting = pkg != selfPkg && distractingSet.contains(pkg)
                    )
                }

            ScreenTimeSummary(
                totalMinutes = totalMinutes,
                productiveMinutes = productiveMinutes,
                distractingMinutes = distractingMinutes,
                topApps = topApps
            )
        } catch (_: Throwable) {
            ScreenTimeSummary()
        }
    }

    fun getAppLabel(context: Context, packageName: String): String {
        return try {
            val pm = context.packageManager
            val appInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))
            } else {
                @Suppress("DEPRECATION")
                pm.getApplicationInfo(packageName, 0)
            }
            pm.getApplicationLabel(appInfo)?.toString().orEmpty().ifBlank { packageName }
        } catch (_: Throwable) {
            packageName.substringAfterLast('.')
        }
    }
}
