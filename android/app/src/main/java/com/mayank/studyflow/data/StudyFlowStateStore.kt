package com.mayank.studyflow.data

import android.content.Context
import android.os.SystemClock
import com.mayank.studyflow.NotificationHelper
import com.mayank.studyflow.ui.theme.CompleteLookPreset
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.UUID

/**
 * SharedPreferences persistence store using the original StudyFlow key schema (`studyflow_step6_v1`).
 * Merges only managed keys so any existing or future fields remain intact.
 * Uses monotonic `SystemClock.elapsedRealtime()` for drift-free timer ticking.
 */
class StudyFlowStateStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val reminderPrefs = appContext.getSharedPreferences(REMINDER_PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<StudyFlowUiState> = _uiState.asStateFlow()

    private var timerAnchorElapsedMs: Long = 0L
    private var timerAnchorSeconds: Int = 0
    private var lastKnownDayKey: String = currentDayKey()
    private var suppressAutoSync: Boolean = false

    /** Optional listener fired after local persistent mutations so cloud sync can auto-push. */
    var onLocalDataMutated: (() -> Unit)? = null

    private fun safeGetString(store: android.content.SharedPreferences, key: String): String? {
        return try {
            store.getString(key, null)
        } catch (_: Throwable) {
            try {
                store.edit().remove(key).apply()
            } catch (_: Throwable) {
            }
            null
        }
    }

    private fun loadInitialState(): StudyFlowUiState = try {
        loadInitialStateUnsafe()
    } catch (_: Throwable) {
        try {
            prefs.edit().remove(KEY_STATE_JSON).apply()
        } catch (_: Throwable) {
        }
        StudyFlowUiState()
    }

    private fun loadInitialStateUnsafe(): StudyFlowUiState {
        val raw = safeGetString(prefs, KEY_STATE_JSON)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Throwable) {
            try {
                prefs.edit().remove(KEY_STATE_JSON).apply()
            } catch (_: Throwable) {
            }
            JSONObject()
        }

        val todayKey = currentDayKey()
        val todayMinutes = readTodayMinutes(root, todayKey)
        val sessionsToday = readTodaySessions(root, todayKey)
        val rawDailyGoalMinutes = root.optInt("dailyGoalMinutes", 180).coerceIn(15, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val themeStr = root.optString("theme", "light").lowercase(Locale.ROOT)
        val isDark = themeStr == "dark"
        val streakDays = root.optInt("streak", root.optInt("streakDays", 0)).coerceAtLeast(0)
        val lifetimeXp = root.optInt("xp", root.optInt("lifetimeXp", 0)).coerceAtLeast(0)
        val spendableXp = root.optInt("xpBalance", root.optInt("spendableXp", lifetimeXp)).coerceAtLeast(0)
        val dailyXp = readDailyXp(root, todayKey)
        val activeTabKey = root.optString("activeTab", StudyTab.TIMER.key)
        val activeTab = StudyTab.entries.firstOrNull { it.key == activeTabKey } ?: StudyTab.TIMER
        val alertsEnabled = root.optBoolean("alertsEnabled", false)
        val buddyCollapsed = root.optBoolean("buddyCollapsed", false)
        val buddyOffsetDp = root.optDouble("buddyVerticalOffsetDp", 0.0)
            .toFloat()
            .coerceIn(MIN_BUDDY_OFFSET_DP, MAX_BUDDY_OFFSET_DP)

        val focusMinutes = root.optInt("focusMinutes", 25)
            .coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES)
        val breakMinutes = root.optInt("breakMinutes", 10)
            .coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES)
        val clockStyleKey = root.optString("clockStyle", ClockStyle.RADIAL_ARC.key)
        val clockStyle = ClockStyle.fromKey(clockStyleKey)
        val clockFontKey = root.optString("clockFont", ClockFont.SANS.key)
        val clockFont = ClockFont.entries.firstOrNull { it.key == clockFontKey } ?: ClockFont.SANS
        val ambientKey = root.optString("ambientSound", AmbientSound.OFF.key)
        val ambientSound = AmbientSound.entries.firstOrNull { it.key == ambientKey } ?: AmbientSound.OFF
        val ambientVolume = root.optDouble("ambientVolume", 0.55).toFloat().coerceIn(0f, 1f)
        val chimeKey = root.optString("chimeTone", ChimeTone.SOFT_BELL.key)
        val chimeTone = ChimeTone.entries.firstOrNull { it.key == chimeKey } ?: ChimeTone.SOFT_BELL
        val autoPomodoro = root.optBoolean("autoPomodoro", false)
        val autoFullscreenOnStart = root.optBoolean("autoFullscreenOnStart", true)
        val soundMuted = root.optBoolean("soundMuted", false)
        val selectedSubjectId = root.optString("selectedSubjectId", "").ifBlank { null }

        val subjects = readSubjects(root)
        val tasks = readTasks(root)
        val reminderCount = readReminderCount()

        val dailyGoalTitle = root.optString("dailyGoalTitle", "Daily Study Goal").ifBlank { "Daily Study Goal" }
        val plannerDailyHours = if (root.has("plannerDailyHours")) {
            root.optDouble("plannerDailyHours", rawDailyGoalMinutes / 60.0)
                .toFloat()
                .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        } else {
            (rawDailyGoalMinutes / 60f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        }
        val dailyGoalMinutes = if (root.has("plannerDailyHours")) {
            (plannerDailyHours * 60f).toInt().coerceIn(15, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        } else {
            rawDailyGoalMinutes
        }
        val dynamicDailyXpCap = XpCalculator.dailyXpCapForGoal(dailyGoalMinutes)
        val plannerRestDays = readPlannerRestDays(root)
        val plannerTargets = readPlannerTargets(root)
        val plannerBlocks = generateAdaptiveStudyBlocks(
            dailyHoursLimit = plannerDailyHours,
            restDays = plannerRestDays,
            targets = plannerTargets
        )
        val dailyReminder = DailyReminderState(
            enabled = root.optBoolean("dailyReminderEnabled", false),
            hour = root.optInt("dailyReminderHour", 19).coerceIn(0, 23),
            minute = root.optInt("dailyReminderMinute", 0).coerceIn(0, 59)
        )
        val sessionHistory = readSessionHistory(root, todayKey)
        val personalization = readPersonalization(root, isDark)
        val resolvedPalette = PersonalizationCatalog.paletteById(personalization.paletteId)
        val resolvedWallpaper = PersonalizationCatalog.wallpaperById(personalization.wallpaperId)
        val effectiveIsDark = if (resolvedWallpaper.isLight) false else resolvedPalette.isDark
        val safePaletteId = if (resolvedPalette.isDark == effectiveIsDark) {
            resolvedPalette.id
        } else if (effectiveIsDark) {
            "obsidian_pro"
        } else {
            "pearl_white_crimson"
        }
        val syncedPersonalization = personalization.copy(paletteId = safePaletteId)

        val validSelectedSubject = if (subjects.any { it.id == selectedSubjectId }) selectedSubjectId else null
        val insights = buildInsightsSnapshot(
            root = root,
            currentStreak = streakDays,
            lifetimeXp = lifetimeXp,
            dailyGoalMinutes = dailyGoalMinutes,
            subjects = subjects
        )

        val adRewardsDate = root.optString("adRewardsDate", "")
        val nowEpochMs = System.currentTimeMillis()
        val windowCutoff = nowEpochMs - StudyFlowUiState.XP_AD_ROLLING_WINDOW_MS
        val loadedAdTimestamps = mutableListOf<Long>()
        val tsArr = root.optJSONArray("xpAdTimestamps")
        if (tsArr != null) {
            for (i in 0 until tsArr.length()) {
                val ts = tsArr.optLong(i, 0L)
                if (ts > windowCutoff) loadedAdTimestamps.add(ts)
            }
        }
        val activeAdTimestamps = loadedAdTimestamps.sorted().takeLast(StudyFlowUiState.XP_AD_MAX_PER_WINDOW)
        val xpAdsWatchedToday = if (adRewardsDate == todayKey) {
            root.optInt("xpAdsWatchedToday", 0).coerceIn(0, StudyFlowUiState.XP_AD_MAX_PER_WINDOW)
        } else {
            0
        }
        val freezeAdWatchedToday = adRewardsDate == todayKey && root.optBoolean("freezeAdWatchedToday", false)
        val dailyBonusXpDate = root.optString("dailyBonusXpDate", "")
        val dailyBonusXp = if (dailyBonusXpDate == todayKey) {
            root.optInt("dailyBonusXp", 0).coerceAtLeast(0)
        } else {
            0
        }
        val pomodoroBonusDate = root.optString("dailyPomodoroBonusDate", "")
        val dailyPomodoroBonusCount = if (pomodoroBonusDate == todayKey) {
            root.optInt("dailyPomodoroBonusCount", 0).coerceIn(0, XpCalculator.POMODORO_BONUS_MAX_PER_DAY)
        } else {
            0
        }

        return StudyFlowUiState(
            activeTab = activeTab,
            isDarkTheme = effectiveIsDark,
            todayMinutes = todayMinutes,
            sessionsToday = sessionsToday,
            dailyGoalMinutes = dailyGoalMinutes,
            streakDays = streakDays,
            lifetimeXp = lifetimeXp,
            dailyXp = dailyXp,
            dailyXpCap = dynamicDailyXpCap,
            dailyBonusXp = dailyBonusXp,
            dailyBonusXpCap = 100,
            spendableXp = spendableXp,
            alertsEnabled = alertsEnabled,
            buddyCollapsed = buddyCollapsed,
            buddyBubbleOpen = false,
            buddyVerticalOffsetDp = buddyOffsetDp,
            reminderCount = reminderCount,
            subjects = subjects,
            tasks = tasks,
            timer = TimerUiState(
                mode = TimerMode.FOCUS,
                focusDurationMinutes = focusMinutes,
                breakDurationMinutes = breakMinutes,
                remainingSeconds = focusMinutes * 60,
                elapsedSeconds = 0,
                clockStyle = clockStyle,
                clockFont = clockFont,
                ambientSound = ambientSound,
                ambientVolume = ambientVolume,
                chimeTone = chimeTone,
                autoPomodoroEnabled = autoPomodoro,
            autoFullscreenOnStart = true,
            soundMuted = soundMuted,
            selectedSubjectId = validSelectedSubject
            ),
            insights = insights,
            dailyGoalTitle = dailyGoalTitle,
            planner = PlannerUiState(
                dailyHoursLimit = plannerDailyHours,
                restDays = plannerRestDays,
                targets = plannerTargets,
                generatedBlocks = plannerBlocks
            ),
            dailyReminder = dailyReminder,
            sessionHistory = sessionHistory,
            personalization = syncedPersonalization,
            xpAdsWatchedToday = xpAdsWatchedToday,
            xpAdTimestamps = activeAdTimestamps,
            freezeAdWatchedToday = freezeAdWatchedToday,
            dailyPomodoroBonusCount = dailyPomodoroBonusCount
        )
    }

    private fun readPersonalization(root: JSONObject, fallbackDark: Boolean): PersonalizationState {
        val defaultPalette = if (fallbackDark) "obsidian_pro" else "pearl_white_crimson"
        val defaultLook = if (fallbackDark) "look_obsidian_pro" else "look_crimson_pearl"
        val defaultWallpaper = if (fallbackDark) "obsidian_pro" else "pearl_blush"
        val pObj = root.optJSONObject("personalization") ?: JSONObject()
        val lookId = pObj.optString("lookId", defaultLook).ifBlank { defaultLook }
        val paletteId = pObj.optString("paletteId", defaultPalette).ifBlank { defaultPalette }
        val accentId = pObj.optString("accentId", "crimson_rose_coral").ifBlank { "crimson_rose_coral" }
        val wallpaperId = pObj.optString("wallpaperId", defaultWallpaper).ifBlank { defaultWallpaper }
        val languageCode = pObj.optString("languageCode", "en").ifBlank { "en" }
        val hapticsEnabled = pObj.optBoolean("hapticsEnabled", true)
        val allLooksUnlocked = pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
        val hasSeenOnboarding = pObj.optBoolean("hasSeenOnboarding", false)
        val tourCompleted = pObj.optBoolean("tourCompleted", false)
        val examWeekMinimalMode = pObj.optBoolean("examWeekMinimalMode", false)
        val username = pObj.optString("username", "").trim()
        val displayName = pObj.optString("displayName", "").trim()
        val gender = pObj.optString("gender", "").trim()
        val studyTrack = pObj.optString("studyTrack", "").trim()
        val profileCompleted = pObj.optBoolean("profileCompleted", username.isNotBlank())
        val examTag = pObj.optString("examTag", "").trim()
        val strictSessionsCompleted = pObj.optInt("strictSessionsCompleted", 0).coerceAtLeast(0)
        val hasJoinedCircle = pObj.optBoolean("hasJoinedCircle", false)
        val bestGlobalRank = pObj.optInt("bestGlobalRank", 0).coerceAtLeast(0)
        val unlockedPromoBadges = readStringSet(pObj, "unlockedPromoBadges")
        val permissionsSetupSeen = pObj.optBoolean("permissionsSetupSeen", false)
        val floatingBuddyEnabled = pObj.optBoolean("floatingBuddyEnabled", false)
        val focusBlockerEnabled = pObj.optBoolean("focusBlockerEnabled", false)
        val hasSelectedLanguage = pObj.optBoolean("hasSelectedLanguage", hasSeenOnboarding)
        val pinnedTop3TaskIds = readStringSet(pObj, "pinnedTop3TaskIds")
        val nyBannerDismissed = pObj.optBoolean("nyBannerDismissed", false)
        val guestId = pObj.optString("guestId", "").trim()
        val unlockedSkins = readStringSet(pObj, "unlockedSkins").toMutableSet().apply { add("classic") }
        val unlockedLooks = readStringSet(pObj, "unlockedLooks")
        val unlockedPalettes = readStringSet(pObj, "unlockedPalettes")
        val unlockedAccents = readStringSet(pObj, "unlockedAccents")
        val unlockedWallpapers = readStringSet(pObj, "unlockedWallpapers")
        val unlockedClockStyles = readStringSet(pObj, "unlockedClockStyles")
        val unlockedSounds = readStringSet(pObj, "unlockedSounds")
        val unlockedChimes = readStringSet(pObj, "unlockedChimes")
        val rawEquipped = pObj.optString("equippedSkinId", "classic").ifBlank { "classic" }
        val equippedSkinId = if (unlockedSkins.contains(rawEquipped)) rawEquipped else "classic"
        val buddyDesignId = pObj.optString("buddyDesignId", "classic_bot").ifBlank { "classic_bot" }
        val claimedQuestIds = readStringSet(pObj, "claimedQuestIds")
        val claimedBadgeIds = readStringSet(pObj, "claimedBadgeIds")
        return PersonalizationState(
            lookId = lookId,
            paletteId = paletteId,
            accentId = accentId,
            wallpaperId = wallpaperId,
            languageCode = languageCode,
            hapticsEnabled = hapticsEnabled,
            allLooksUnlocked = allLooksUnlocked,
            unlockedSkins = unlockedSkins,
            unlockedLooks = unlockedLooks,
            unlockedPalettes = unlockedPalettes,
            unlockedAccents = unlockedAccents,
            unlockedWallpapers = unlockedWallpapers,
            unlockedClockStyles = unlockedClockStyles,
            unlockedSounds = unlockedSounds,
            unlockedChimes = unlockedChimes,
            equippedSkinId = equippedSkinId,
            buddyDesignId = buddyDesignId,
            claimedQuestIds = claimedQuestIds,
            claimedBadgeIds = claimedBadgeIds,
            hasSeenOnboarding = hasSeenOnboarding,
            tourCompleted = tourCompleted,
            examWeekMinimalMode = examWeekMinimalMode,
            username = username,
            displayName = displayName,
            gender = gender,
            studyTrack = studyTrack,
            profileCompleted = profileCompleted,
            examTag = examTag,
            strictSessionsCompleted = strictSessionsCompleted,
            hasJoinedCircle = hasJoinedCircle,
            bestGlobalRank = bestGlobalRank,
            unlockedPromoBadges = unlockedPromoBadges,
            permissionsSetupSeen = permissionsSetupSeen,
            floatingBuddyEnabled = floatingBuddyEnabled,
            focusBlockerEnabled = focusBlockerEnabled,
            hasSelectedLanguage = hasSelectedLanguage,
            pinnedTop3TaskIds = pinnedTop3TaskIds,
            nyBannerDismissed = nyBannerDismissed,
            guestId = guestId
        )
    }

    private fun readStringSet(obj: JSONObject, key: String): Set<String> {
        val arr = obj.optJSONArray(key) ?: return emptySet()
        val set = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val s = arr.optString(i, "").trim()
            if (s.isNotEmpty()) set.add(s)
        }
        return set
    }

    private fun setToJsonArray(set: Set<String>): JSONArray {
        val arr = JSONArray()
        set.sorted().forEach { arr.put(it) }
        return arr
    }

    private fun readTodayMinutes(root: JSONObject, todayKey: String): Int {
        val dailyMap = root.optJSONObject("dailyMinutes")
        if (dailyMap != null && dailyMap.has(todayKey)) {
            return dailyMap.optInt(todayKey, 0).coerceAtLeast(0)
        }
        val history = root.optJSONObject("history")
        if (history != null && history.has(todayKey)) {
            val dayObj = history.optJSONObject(todayKey)
            if (dayObj != null) {
                return dayObj.optInt("minutes", dayObj.optInt("focusMinutes", 0)).coerceAtLeast(0)
            }
            return history.optInt(todayKey, 0).coerceAtLeast(0)
        }
        val legacyDate = root.optString("todayMinutesDate", "")
            .ifBlank { root.optString("lastActiveDay", "") }
            .ifBlank { root.optString("lastStudyDate", "") }
        return if (legacyDate == todayKey) {
            root.optInt("todayMinutes", 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun readTodaySessions(root: JSONObject, todayKey: String): Int {
        val sessionsMap = root.optJSONObject("dailySessions")
        if (sessionsMap != null && sessionsMap.has(todayKey)) {
            return sessionsMap.optInt(todayKey, 0).coerceAtLeast(0)
        }
        return if (root.optString("sessionsDate", "") == todayKey) {
            root.optInt("sessionsToday", 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun readDailyXp(root: JSONObject, todayKey: String): Int {
        val dailyXpObj = root.optJSONObject("dailyXpByDate")
        if (dailyXpObj != null && dailyXpObj.has(todayKey)) {
            return dailyXpObj.optInt(todayKey, 0).coerceAtLeast(0)
        }
        return if (root.optString("dailyXpDate", "") == todayKey) {
            root.optInt("dailyXp", 0).coerceAtLeast(0)
        } else {
            0
        }
    }

    private fun readSubjects(root: JSONObject): List<StudySubject> {
        val arr = root.optJSONArray("subjects") ?: return emptyList()
        val list = mutableListOf<StudySubject>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val id = obj.optString("id", "sub_$i").ifBlank { "sub_$i" }
            val colorLong = parseColorHex(obj.opt("color"), StudyFlowUiState.SUBJECT_PALETTE[i % StudyFlowUiState.SUBJECT_PALETTE.size])
            list.add(StudySubject(id = id, name = name, colorHex = colorLong))
        }
        return list
    }

    private fun readTasks(root: JSONObject): List<FocusTaskOption> {
        val arr = root.optJSONArray("tasks") ?: return emptyList()
        val list = mutableListOf<FocusTaskOption>()
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val title = obj.optString("title", obj.optString("name", "")).trim()
            if (title.isEmpty()) continue
            val id = obj.optString("id", "task_$i").ifBlank { "task_$i" }
            val subjectId = obj.optString("subjectId", "").ifBlank { null }
            val duration = obj.optInt("durationMinutes", obj.optInt("minutes", 25)).coerceIn(1, 180)
            val completed = obj.optBoolean("completed", obj.optBoolean("done", false))
            val priorityKey = obj.optString("priority", TaskPriority.MEDIUM.key)
            val priority = TaskPriority.entries.firstOrNull { it.key == priorityKey } ?: TaskPriority.MEDIUM
            val dueDateKey = obj.optString("dueDateKey", "").ifBlank { null }
            val xpAwarded = obj.optBoolean("xpAwarded", completed)
            list.add(
                FocusTaskOption(
                    id = id,
                    title = title,
                    subjectId = subjectId,
                    durationMinutes = duration,
                    completed = completed,
                    priority = priority,
                    dueDateKey = dueDateKey,
                    xpAwarded = xpAwarded
                )
            )
        }
        return list
    }

    private fun readPlannerRestDays(root: JSONObject): Set<Int> {
        val arr = root.optJSONArray("plannerRestDays") ?: return setOf(0)
        val result = mutableSetOf<Int>()
        for (i in 0 until arr.length()) {
            val d = arr.optInt(i, -1)
            if (d in 0..6) result.add(d)
        }
        return result
    }

    private fun readPlannerTargets(root: JSONObject): List<PlannerTarget> {
        val arr = root.optJSONArray("plannerTargets") ?: return emptyList()
        val list = mutableListOf<PlannerTarget>()
        val fallbackDate = relativeDayKey(14)
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            val name = obj.optString("name", "").trim()
            if (name.isEmpty()) continue
            val id = obj.optString("id", "tgt_$i").ifBlank { "tgt_$i" }
            val colorLong = parseColorHex(
                obj.opt("color"),
                StudyFlowUiState.SUBJECT_PALETTE[i % StudyFlowUiState.SUBJECT_PALETTE.size]
            )
            val examDateKey = obj.optString("examDateKey", fallbackDate).ifBlank { fallbackDate }
            val diffKey = obj.optString("difficulty", SubjectDifficulty.MEDIUM.key)
            val difficulty = SubjectDifficulty.entries.firstOrNull { it.key == diffKey } ?: SubjectDifficulty.MEDIUM
            val totalHours = obj.optDouble("totalHoursNeeded", 10.0).toFloat().coerceIn(0.5f, 500f)
            val completedHours = obj.optDouble("hoursCompleted", 0.0).toFloat().coerceIn(0f, totalHours)
            val targetNotes = obj.optString("targetNotes", "").take(160)
            val dailyReminderEnabled = obj.optBoolean("dailyReminderEnabled", false)
            list.add(
                PlannerTarget(
                    id = id,
                    name = name,
                    colorHex = colorLong,
                    examDateKey = examDateKey,
                    difficulty = difficulty,
                    totalHoursNeeded = totalHours,
                    hoursCompleted = completedHours,
                    targetNotes = targetNotes,
                    dailyReminderEnabled = dailyReminderEnabled
                )
            )
        }
        return list
    }

    private fun readSessionHistory(root: JSONObject, todayKey: String): List<StudySessionLog> {
        val list = mutableListOf<StudySessionLog>()
        val shArr = root.optJSONArray("sessionHistory") ?: return list
        for (i in 0 until shArr.length()) {
            val obj = shArr.optJSONObject(i) ?: continue
            val dur = obj.optInt("durationMinutes", 0).coerceAtLeast(0)
            if (dur <= 0) continue
            val subColorRaw = obj.opt("subjectColor")
            val subColorHex = if (subColorRaw != null && subColorRaw.toString().isNotBlank()) {
                parseColorHex(subColorRaw, StudyFlowUiState.SUBJECT_PALETTE[0])
            } else {
                null
            }
            list.add(
                StudySessionLog(
                    id = obj.optString("id", "sess_$i").ifBlank { "sess_$i" },
                    timestampMs = obj.optLong("timestampMs", 0L),
                    dayKey = obj.optString("dayKey", todayKey),
                    hourOfDay = obj.optInt("hourOfDay", 12).coerceIn(0, 23),
                    durationMinutes = dur,
                    xpEarned = obj.optInt("xpEarned", 0).coerceAtLeast(0),
                    subjectId = obj.optString("subjectId", "").ifBlank { null },
                    subjectName = obj.optString("subjectName", "").ifBlank { null },
                    subjectColorHex = subColorHex,
                    taskTitle = obj.optString("taskTitle", "").ifBlank { null },
                    energyLevel = obj.optString("energyLevel", "").ifBlank { null },
                    isStrictMode = obj.optBoolean("isStrictMode", false)
                )
            )
        }
        return list.sortedByDescending { it.timestampMs }
    }

    private fun parseColorHex(raw: Any?, fallback: Long): Long {
        return when (raw) {
            is Number -> raw.toLong()
            is String -> {
                val cleaned = raw.trim().removePrefix("#")
                try {
                    when (cleaned.length) {
                        6 -> ("FF$cleaned").toLong(16)
                        8 -> cleaned.toLong(16)
                        else -> fallback
                    }
                } catch (_: Exception) {
                    fallback
                }
            }
            else -> fallback
        }
    }

    private fun readReminderCount(): Int {
        val rawReminders = safeGetString(reminderPrefs, KEY_REMINDERS_JSON) ?: return 0
        return try {
            val arr = JSONArray(rawReminders)
            var enabled = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("enabled", true)) enabled++
            }
            enabled
        } catch (_: Throwable) {
            try {
                reminderPrefs.edit().remove(KEY_REMINDERS_JSON).apply()
            } catch (_: Throwable) {
            }
            0
        }
    }

    fun selectTab(tab: StudyTab) {
        updateStateAndPersist(
            transform = { it.copy(activeTab = tab, buddyBubbleOpen = false) },
            persist = { json, _ -> json.put("activeTab", tab.key) }
        )
        if (tab == StudyTab.INSIGHTS) {
            refreshInsights()
        }
    }

    fun toggleTheme() {
        val current = _uiState.value
        val nextDark = !current.isDarkTheme
        val p = current.personalization
        val isNyTheme = PersonalizationCatalog.isNewYearThemeId(p.paletteId) ||
            PersonalizationCatalog.isNewYearThemeId(p.wallpaperId)
        val nextPaletteId = if (isNyTheme) {
            if (nextDark) PersonalizationCatalog.NEW_YEAR_2027_THEME_ID
            else PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID
        } else {
            val currentPalette = PersonalizationCatalog.paletteById(p.paletteId)
            if (currentPalette.isDark == nextDark) {
                currentPalette.id
            } else if (nextDark) {
                "obsidian_pro"
            } else {
                "pearl_white_crimson"
            }
        }
        val nextWallpaperId = if (isNyTheme) {
            if (nextDark) PersonalizationCatalog.NEW_YEAR_2027_THEME_ID
            else PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID
        } else {
            p.wallpaperId
        }
        updateStateAndPersist(
            transform = {
                it.copy(
                    isDarkTheme = nextDark,
                    personalization = it.personalization.copy(
                        paletteId = nextPaletteId,
                        wallpaperId = nextWallpaperId
                    )
                )
            },
            persist = { json, st ->
                json.put("theme", if (nextDark) "dark" else "light")
                writePersonalization(json, st.personalization)
            }
        )
    }

    fun setAlertsEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { it.copy(alertsEnabled = enabled) },
            persist = { json, _ -> json.put("alertsEnabled", enabled) }
        )
    }

    fun syncNotificationPermission(granted: Boolean) {
        val current = _uiState.value.alertsEnabled
        if (current != granted && !granted) {
            setAlertsEnabled(false)
        }
    }

    fun toggleBuddyCollapsed() {
        val nextCollapsed = !_uiState.value.buddyCollapsed
        updateStateAndPersist(
            transform = {
                it.copy(
                    buddyCollapsed = nextCollapsed,
                    buddyBubbleOpen = if (nextCollapsed) false else it.buddyBubbleOpen
                )
            },
            persist = { json, _ -> json.put("buddyCollapsed", nextCollapsed) }
        )
    }

    fun setBuddyBubbleOpen(open: Boolean) {
        _uiState.update { state ->
            if (state.buddyCollapsed && open) state else state.copy(buddyBubbleOpen = open)
        }
    }

    fun setBuddyVerticalOffset(offsetDp: Float, persistNow: Boolean) {
        val clamped = offsetDp.coerceIn(MIN_BUDDY_OFFSET_DP, MAX_BUDDY_OFFSET_DP)
        _uiState.update { it.copy(buddyVerticalOffsetDp = clamped) }
        if (persistNow) {
            mergeJson { json -> json.put("buddyVerticalOffsetDp", clamped.toDouble()) }
        }
    }

    fun refreshReminderCount() {
        val count = readReminderCount()
        _uiState.update { it.copy(reminderCount = count) }
    }

    // --- Timer & Customization Actions ---

    fun selectTimerMode(mode: TimerMode) {
        _uiState.update { current ->
            val t = current.timer
            if (t.mode == mode) return@update current
            val nextRemaining = when (mode) {
                TimerMode.FOCUS -> t.focusDurationMinutes * 60
                TimerMode.BREAK -> t.breakDurationMinutes * 60
                TimerMode.COUNT_UP -> 0
            }
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            current.copy(
                timer = t.copy(
                    mode = mode,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false
                )
            )
        }
        clearPersistedTimerState()
    }

    fun setFocusDurationMinutes(minutes: Int, persistNow: Boolean = true) {
        val clamped = minutes.coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES)
        _uiState.update { current ->
            val t = current.timer
            val resetRemaining = if (t.mode == TimerMode.FOCUS && !t.isRunning && !t.isPaused) {
                clamped * 60
            } else {
                t.remainingSeconds
            }
            current.copy(
                timer = t.copy(
                    focusDurationMinutes = clamped,
                    remainingSeconds = resetRemaining
                )
            )
        }
        if (persistNow) {
            mergeJson { json -> json.put("focusMinutes", clamped) }
        }
    }

    fun setBreakDurationMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES)
        _uiState.update { current ->
            val t = current.timer
            val resetRemaining = if (t.mode == TimerMode.BREAK && !t.isRunning && !t.isPaused) {
                clamped * 60
            } else {
                t.remainingSeconds
            }
            current.copy(
                timer = t.copy(
                    breakDurationMinutes = clamped,
                    remainingSeconds = resetRemaining
                )
            )
        }
        mergeJson { json -> json.put("breakMinutes", clamped) }
    }

    fun setActiveDialDurationMinutes(minutes: Int, persistNow: Boolean = false) {
        val current = _uiState.value.timer
        if (current.isRunning) return
        when (current.mode) {
            TimerMode.FOCUS -> setFocusDurationMinutes(minutes, persistNow)
            TimerMode.BREAK -> {
                val clamped = minutes.coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES)
                _uiState.update { st ->
                    st.copy(
                        timer = st.timer.copy(
                            breakDurationMinutes = clamped,
                            remainingSeconds = clamped * 60
                        )
                    )
                }
                if (persistNow) mergeJson { json -> json.put("breakMinutes", clamped) }
            }
            TimerMode.COUNT_UP -> Unit
        }
    }

    fun startOrResumeTimer() {
        var startedState: TimerUiState? = null
        _uiState.update { current ->
            val t = current.timer
            if (t.isRunning) return@update current
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = if (t.mode == TimerMode.COUNT_UP) t.elapsedSeconds else t.remainingSeconds
            val nextTimer = t.copy(
                isRunning = true,
                isPaused = false,
                isFullscreen = true
            )
            startedState = nextTimer
            current.copy(timer = nextTimer)
        }
        startedState?.let { persistRunningTimerEpoch(it) }
    }

    fun pauseTimer() {
        var pausedState: TimerUiState? = null
        _uiState.update { current ->
            val t = current.timer
            if (!t.isRunning) return@update current
            if (t.strictModeEnabled && t.mode != TimerMode.BREAK) return@update current
            val nextTimer = t.copy(
                isRunning = false,
                isPaused = true
            )
            pausedState = nextTimer
            current.copy(timer = nextTimer)
        }
        pausedState?.let { persistPausedTimerState(it) }
    }

    fun resetTimer() {
        timerAnchorElapsedMs = 0L
        timerAnchorSeconds = 0
        _uiState.update { current ->
            val t = current.timer
            val nextRemaining = when (t.mode) {
                TimerMode.FOCUS -> t.focusDurationMinutes * 60
                TimerMode.BREAK -> t.breakDurationMinutes * 60
                TimerMode.COUNT_UP -> 0
            }
            current.copy(
                timer = t.copy(
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false
                )
            )
        }
        clearPersistedTimerState()
    }

    /**
     * Advances the running timer using monotonic elapsedRealtime.
     * Returns true when a session completed and triggered [StudyFlowUiState.lastCompletedSession].
     */
    fun tickTimer(): Boolean {
        val current = _uiState.value
        val t = current.timer
        if (!t.isRunning || timerAnchorElapsedMs <= 0L) return false

        val elapsedSinceAnchor = ((SystemClock.elapsedRealtime() - timerAnchorElapsedMs) / 1000L).toInt()
            .coerceAtLeast(0)

        return when (t.mode) {
            TimerMode.COUNT_UP -> {
                val maxSeconds = TimerUiState.MAX_COUNT_UP_MINUTES * 60
                val nextElapsed = (timerAnchorSeconds + elapsedSinceAnchor).coerceAtMost(maxSeconds)
                if (nextElapsed >= maxSeconds) {
                    completeCurrentSession(TimerUiState.MAX_COUNT_UP_MINUTES)
                    true
                } else {
                    if (nextElapsed != t.elapsedSeconds) {
                        _uiState.update { st -> st.copy(timer = st.timer.copy(elapsedSeconds = nextElapsed)) }
                    }
                    false
                }
            }
            TimerMode.FOCUS, TimerMode.BREAK -> {
                val nextRemaining = (timerAnchorSeconds - elapsedSinceAnchor).coerceAtLeast(0)
                if (nextRemaining == 0) {
                    completeCurrentSession(t.activeTargetMinutes)
                    true
                } else {
                    if (nextRemaining != t.remainingSeconds) {
                        _uiState.update { st -> st.copy(timer = st.timer.copy(remainingSeconds = nextRemaining)) }
                    }
                    false
                }
            }
        }
    }

    fun finishCountUpSessionEarly() {
        val t = _uiState.value.timer
        if (t.mode != TimerMode.COUNT_UP) return
        val minutes = (t.elapsedSeconds / 60)
        if (minutes >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES) {
            completeCurrentSession(minutes)
        } else {
            val subjectName = _uiState.value.subjects.firstOrNull { it.id == t.selectedSubjectId }?.name
            resetTimer()
            _uiState.update { st ->
                st.copy(
                    timer = st.timer.copy(isFullscreen = false),
                    lastCompletedSession = SessionCompleteSummary(
                        mode = TimerMode.COUNT_UP,
                        minutesCompleted = minutes,
                        xpEarned = 0,
                        newStreakDays = st.streakDays,
                        subjectName = subjectName,
                        taskTitle = t.selectedTaskTitle,
                        counted = false
                    )
                )
            }
        }
    }

    /**
     * Saves elapsed progress when the user chooses "End & Save Progress" in Fullscreen Focus
     * for either FOCUS countdown or COUNT_UP stopwatch modes.
     */
    fun endAndSaveActiveSession() {
        val t = _uiState.value.timer
        when (t.mode) {
            TimerMode.COUNT_UP -> finishCountUpSessionEarly()
            TimerMode.FOCUS -> {
                val totalSeconds = t.focusDurationMinutes * 60
                val elapsedSeconds = (totalSeconds - t.remainingSeconds).coerceAtLeast(0)
                val minutes = elapsedSeconds / 60
                if (minutes >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES) {
                    completeCurrentSession(minutes)
                } else {
                    resetTimer()
                    setFullscreen(false)
                }
            }
            TimerMode.BREAK -> {
                resetTimer()
                setFullscreen(false)
            }
        }
    }

    private fun completeCurrentSession(minutesCompleted: Int, completedNormally: Boolean = true) {
        val todayKey = currentDayKey()
        val prevState = _uiState.value
        val t = prevState.timer
        val isStudyMode = t.mode == TimerMode.FOCUS || t.mode == TimerMode.COUNT_UP
        val subjectName = prevState.subjects.firstOrNull { it.id == t.selectedSubjectId }?.name
        val strictCompleted = isStudyMode && t.strictModeEnabled && completedNormally
        val strictBonus = 0

        val rawStateObj = try {
            val raw = prefs.getString(KEY_STATE_JSON, null)
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        var newStreak = prevState.streakDays
        if (isStudyMode) {
            val lastStudyDate = rawStateObj.optString("lastStudyDate", "")
            val yesterdayKey = relativeDayKey(-1)
            newStreak = when (lastStudyDate) {
                todayKey -> prevState.streakDays.coerceAtLeast(1)
                yesterdayKey -> (prevState.streakDays + 1).coerceAtLeast(1)
                else -> 1
            }
        }

        // Centralized balanced XP engine: +10/10m focus (360/day cap), +15 Pomodoro 25m (max 6/day), +30 streak milestone
        val remainingDailyXp = (prevState.dailyXpCap - prevState.dailyXp).coerceAtLeast(0)
        val dailyGoalAlreadyAwarded = rawStateObj.optString("dailyGoalBonusDate", "") == todayKey
        val deepFocusAlreadyAwarded = rawStateObj.optString("deepFocusBonusDate", "") == todayKey
        val streakMilestoneAlreadyAwarded = rawStateObj.optString("streakMilestoneBonusDate", "") == todayKey
        val pomodoroBonusCountToday = if (rawStateObj.optString("dailyPomodoroBonusDate", "") == todayKey) {
            rawStateObj.optInt("dailyPomodoroBonusCount", 0).coerceIn(0, XpCalculator.POMODORO_BONUS_MAX_PER_DAY)
        } else {
            0
        }
        val breakdown = XpCalculator.calculateSessionXp(
            minutesCompleted = minutesCompleted,
            isStudyMode = isStudyMode,
            streakDays = newStreak,
            previousTodayMinutes = prevState.todayMinutes,
            dailyGoalMinutes = prevState.dailyGoalMinutes,
            dailyGoalAlreadyAwardedToday = dailyGoalAlreadyAwarded,
            deepFocusAlreadyAwardedToday = deepFocusAlreadyAwarded,
            remainingDailyCap = remainingDailyXp,
            pomodoroBonusCountToday = pomodoroBonusCountToday,
            streakMilestoneAlreadyAwardedToday = streakMilestoneAlreadyAwarded
        )
        val xpEarned = breakdown.totalXp
        val awardedDailyGoalNow = breakdown.dailyGoalBonusXp > 0
        val awardedDeepFocusNow = breakdown.deepFocusBonusXp > 0
        val awardedPomodoroNow = breakdown.pomodoroBonusXp > 0
        val awardedStreakMilestoneNow = breakdown.streakMilestoneBonusXp > 0
        val nextPomodoroBonusCount = if (awardedPomodoroNow) {
            (pomodoroBonusCountToday + 1).coerceAtMost(XpCalculator.POMODORO_BONUS_MAX_PER_DAY)
        } else {
            pomodoroBonusCountToday
        }

        val newTodayMinutes = if (isStudyMode) prevState.todayMinutes + minutesCompleted else prevState.todayMinutes
        val newSessionsToday = if (isStudyMode) prevState.sessionsToday + 1 else prevState.sessionsToday
        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val newDailyXp = (prevState.dailyXp + breakdown.baseFocusXp).coerceAtMost(prevState.dailyXpCap)
        val newStrictCount = if (strictCompleted) {
            prevState.personalization.strictSessionsCompleted + 1
        } else {
            prevState.personalization.strictSessionsCompleted
        }
        val sessionLogId = if (isStudyMode) "sess_${UUID.randomUUID().toString().take(8)}" else null

        val summary = SessionCompleteSummary(
            mode = t.mode,
            minutesCompleted = minutesCompleted,
            xpEarned = xpEarned,
            newStreakDays = newStreak,
            subjectName = subjectName,
            taskTitle = t.selectedTaskTitle,
            counted = true,
            isStrictMode = t.strictModeEnabled,
            strictBonusXp = strictBonus,
            revisionSaved = false,
            energyLevel = t.energyLevel,
            baseFocusXp = breakdown.baseFocusXp,
            streakBonusPercent = breakdown.streakBonusPercent,
            streakBonusXp = breakdown.streakBonusXp,
            dailyGoalBonusXp = breakdown.dailyGoalBonusXp,
            deepFocusBonusXp = breakdown.deepFocusBonusXp,
            sessionLogId = sessionLogId
        )

        timerAnchorElapsedMs = 0L
        timerAnchorSeconds = 0
        clearPersistedTimerState()

        val nextMode = if (t.autoPomodoroEnabled && t.mode == TimerMode.FOCUS) {
            TimerMode.BREAK
        } else if (t.autoPomodoroEnabled && t.mode == TimerMode.BREAK) {
            TimerMode.FOCUS
        } else {
            t.mode
        }
        val nextRemaining = when (nextMode) {
            TimerMode.FOCUS -> t.focusDurationMinutes * 60
            TimerMode.BREAK -> t.breakDurationMinutes * 60
            TimerMode.COUNT_UP -> 0
        }

        val updatedPersonalization = prevState.personalization.copy(
            strictSessionsCompleted = newStrictCount
        )

        _uiState.update { st ->
            st.copy(
                todayMinutes = newTodayMinutes,
                sessionsToday = newSessionsToday,
                streakDays = newStreak,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp,
                dailyPomodoroBonusCount = nextPomodoroBonusCount,
                lastCompletedSession = summary,
                welcomeBackPrompt = false,
                personalization = updatedPersonalization,
                timer = st.timer.copy(
                    mode = nextMode,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    isFullscreen = false
                )
            )
        }

        if (isStudyMode) {
            val subjectObj = prevState.subjects.firstOrNull { it.id == t.selectedSubjectId }
            val nowMs = System.currentTimeMillis()
            val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            val newLog = JSONObject().apply {
                put("id", sessionLogId ?: "sess_${UUID.randomUUID().toString().take(8)}")
                put("timestampMs", nowMs)
                put("dayKey", todayKey)
                put("hourOfDay", hourOfDay)
                put("durationMinutes", minutesCompleted)
                put("xpEarned", xpEarned)
                put("subjectId", subjectObj?.id.orEmpty())
                put("subjectName", subjectObj?.name.orEmpty())
                if (subjectObj != null) {
                    put("subjectColor", "#%08X".format(subjectObj.colorHex))
                }
                put("taskTitle", t.selectedTaskTitle.orEmpty())
                put("energyLevel", t.energyLevel.key)
                put("isStrictMode", t.strictModeEnabled)
            }
            mergeJson { json ->
                json.put("todayMinutes", newTodayMinutes)
                json.put("todayMinutesDate", todayKey)
                json.put("lastActiveDay", todayKey)
                val dailyMap = json.optJSONObject("dailyMinutes") ?: JSONObject()
                dailyMap.put(todayKey, newTodayMinutes)
                json.put("dailyMinutes", dailyMap)

                json.put("sessionsToday", newSessionsToday)
                json.put("sessionsDate", todayKey)
                val sessionsMap = json.optJSONObject("dailySessions") ?: JSONObject()
                sessionsMap.put(todayKey, newSessionsToday)
                json.put("dailySessions", sessionsMap)

                json.put("xp", newLifetimeXp)
                json.put("xpBalance", newSpendableXp)
                json.put("dailyXp", newDailyXp)
                json.put("dailyXpDate", todayKey)
                val dailyXpMap = json.optJSONObject("dailyXpByDate") ?: JSONObject()
                dailyXpMap.put(todayKey, newDailyXp)
                json.put("dailyXpByDate", dailyXpMap)
                if (awardedDailyGoalNow) {
                    json.put("dailyGoalBonusDate", todayKey)
                }
                if (awardedDeepFocusNow) {
                    json.put("deepFocusBonusDate", todayKey)
                }
                if (awardedStreakMilestoneNow) {
                    json.put("streakMilestoneBonusDate", todayKey)
                }
                json.put("dailyPomodoroBonusCount", nextPomodoroBonusCount)
                json.put("dailyPomodoroBonusDate", todayKey)

                json.put("streak", newStreak)
                val prevLongest = json.optInt("longestStreak", 0)
                if (newStreak > prevLongest) {
                    json.put("longestStreak", newStreak)
                }
                json.put("lastStudyDate", todayKey)

                val prevHistory = json.optJSONArray("sessionHistory") ?: JSONArray()
                val nextHistory = JSONArray()
                nextHistory.put(newLog)
                val maxKeep = (MAX_SESSION_HISTORY - 1).coerceAtMost(prevHistory.length())
                for (i in 0 until maxKeep) {
                    nextHistory.put(prevHistory.optJSONObject(i) ?: continue)
                }
                json.put("sessionHistory", nextHistory)
                writePersonalization(json, updatedPersonalization)
            }
            refreshInsights()
        }
    }

    /**
     * Updates the 2-second post-session reflection (Sharp / Okay / Tired) on the just-completed session
     * and persists it inside sessionHistory JSON (auto-synced to Firestore).
     */
    fun updateSessionReflection(sessionLogId: String?, level: EnergyLevel) {
        val current = _uiState.value
        val activeSummary = current.lastCompletedSession
        val updatedSummary = activeSummary?.copy(energyLevel = level)
        val targetId = sessionLogId ?: activeSummary?.sessionLogId
        val updatedHistory = if (!targetId.isNullOrBlank()) {
            current.sessionHistory.map { entry ->
                if (entry.id == targetId) entry.copy(energyLevel = level.key) else entry
            }
        } else {
            current.sessionHistory
        }
        _uiState.update { st ->
            st.copy(
                lastCompletedSession = updatedSummary,
                sessionHistory = updatedHistory,
                timer = st.timer.copy(energyLevel = level)
            )
        }
        if (!targetId.isNullOrBlank()) {
            mergeJson { json ->
                val arr = json.optJSONArray("sessionHistory") ?: return@mergeJson
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("id") == targetId) {
                        obj.put("energyLevel", level.key)
                        break
                    }
                }
            }
            refreshInsights()
        }
    }

    /** Exits Strict Mode early without awarding the +25 Strict bonus XP or incrementing Strict count. */
    fun exitStrictModeEarly() {
        val t = _uiState.value.timer
        val elapsedSec = when (t.mode) {
            TimerMode.COUNT_UP -> t.elapsedSeconds
            TimerMode.FOCUS -> ((t.focusDurationMinutes * 60) - t.remainingSeconds).coerceAtLeast(0)
            TimerMode.BREAK -> 0
        }
        val mins = elapsedSec / 60
        if (mins >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES && t.mode != TimerMode.BREAK) {
            completeCurrentSession(mins, completedNormally = false)
        } else {
            resetTimer()
            setFullscreen(false)
        }
    }

    /** Schedules two lightweight 10-minute Spaced Revision tasks at +3 days and +7 days. */
    fun scheduleSpacedRevision(rawTopic: String): Boolean {
        val topic = rawTopic.trim().take(60)
        if (topic.isEmpty()) return false
        val day3Key = relativeDayKey(3)
        val day7Key = relativeDayKey(7)
        val activeSubjectId = _uiState.value.timer.selectedSubjectId
        val rev3 = FocusTaskOption(
            id = "rev3_${UUID.randomUUID().toString().take(8)}",
            title = "Revision (3d): $topic",
            subjectId = activeSubjectId,
            durationMinutes = 10,
            completed = false,
            priority = TaskPriority.MEDIUM,
            dueDateKey = day3Key
        )
        val rev7 = FocusTaskOption(
            id = "rev7_${UUID.randomUUID().toString().take(8)}",
            title = "Revision (7d): $topic",
            subjectId = activeSubjectId,
            durationMinutes = 10,
            completed = false,
            priority = TaskPriority.LOW,
            dueDateKey = day7Key
        )
        _uiState.update { st ->
            val updatedTasks = listOf(rev3, rev7) + st.tasks
            persistTasks(updatedTasks)
            st.copy(
                tasks = updatedTasks,
                lastCompletedSession = st.lastCompletedSession?.copy(revisionSaved = true)
            )
        }
        refreshInsights()
        return true
    }

    fun setEnergyLevel(level: EnergyLevel) {
        _uiState.update { it.copy(timer = it.timer.copy(energyLevel = level)) }
    }

    fun setStrictModeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(timer = it.timer.copy(strictModeEnabled = enabled)) }
    }

    fun setExamWeekMinimalMode(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(examWeekMinimalMode = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setUsername(rawUsername: String) {
        val clean = rawUsername.trim().removePrefix("@").lowercase(Locale.ROOT)
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(username = clean))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setExamTag(rawTag: String) {
        val clean = rawTag.trim().uppercase(Locale.ROOT).take(24)
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(examTag = clean))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun saveCompletedProfile(
        displayName: String,
        username: String,
        gender: String,
        studyTrack: String,
        dailyGoalHours: Int
    ) {
        val cleanName = displayName.trim().take(48)
        val cleanUser = username.trim().removePrefix("@").lowercase(Locale.ROOT)
        val cleanTrack = studyTrack.trim().take(24)
        val safeHours = dailyGoalHours.coerceIn(1, XpCalculator.MAX_DAILY_GOAL_HOURS)
        val safeGoalMinutes = (safeHours * 60).coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val nextCap = XpCalculator.dailyXpCapForGoal(safeGoalMinutes)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    dailyGoalMinutes = safeGoalMinutes,
                    dailyXpCap = nextCap,
                    planner = st.planner.copy(
                        dailyHoursLimit = safeHours.toFloat(),
                        generatedBlocks = generateAdaptiveStudyBlocks(
                            dailyHoursLimit = safeHours.toFloat(),
                            restDays = st.planner.restDays,
                            targets = st.planner.targets
                        )
                    ),
                    personalization = st.personalization.copy(
                        displayName = cleanName,
                        username = cleanUser,
                        gender = gender.trim(),
                        studyTrack = cleanTrack,
                        examTag = cleanTrack.uppercase(Locale.ROOT),
                        profileCompleted = true,
                        hasSeenOnboarding = true
                    )
                )
            },
            persist = { json, st ->
                json.put("dailyGoalMinutes", safeGoalMinutes)
                json.put("plannerDailyHours", safeHours.toDouble())
                writePersonalization(json, st.personalization)
            }
        )
        refreshInsights()
    }

    fun updateProfileDetails(
        displayName: String,
        gender: String,
        studyTrack: String
    ) {
        val cleanName = displayName.trim().take(48)
        val cleanTrack = studyTrack.trim().take(24)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        displayName = cleanName,
                        gender = gender.trim(),
                        studyTrack = cleanTrack,
                        examTag = cleanTrack.uppercase(Locale.ROOT)
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun markCircleJoined(roomCode: String? = null) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(hasJoinedCircle = true))
            },
            persist = { json, st ->
                writePersonalization(json, st.personalization)
                if (!roomCode.isNullOrBlank()) {
                    json.put("savedStudyRoomCode", roomCode.trim().uppercase(Locale.ROOT))
                }
            }
        )
    }

    fun getSavedStudyRoomCode(): String = try {
        val raw = safeGetString(prefs, KEY_STATE_JSON)
        if (!raw.isNullOrBlank()) JSONObject(raw).optString("savedStudyRoomCode", "") else ""
    } catch (_: Throwable) {
        ""
    }

    fun updateBestGlobalRank(rank: Int) {
        if (rank <= 0) return
        val currentBest = _uiState.value.personalization.bestGlobalRank
        if (currentBest == 0 || rank < currentBest) {
            updateStateAndPersist(
                transform = { st ->
                    st.copy(personalization = st.personalization.copy(bestGlobalRank = rank))
                },
                persist = { json, st -> writePersonalization(json, st.personalization) }
            )
        }
    }

    fun unlockPromoBadge(badgeId: String) {
        if (badgeId.isBlank()) return
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        unlockedPromoBadges = st.personalization.unlockedPromoBadges + badgeId
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setWelcomeBackPrompt(show: Boolean) {
        _uiState.update { it.copy(welcomeBackPrompt = show) }
    }

    fun setIncomingNudge(nudge: IncomingNudge?) {
        _uiState.update { it.copy(incomingNudge = nudge) }
    }

    fun updateLeaderboardEntries(entries: List<LeaderboardEntry>) {
        _uiState.update { it.copy(leaderboardEntries = entries) }
    }

    fun updateStudyRoom(room: StudyRoom?) {
        _uiState.update { it.copy(studyRoom = room) }
        mergeJson { json ->
            if (room != null) json.put("savedStudyRoomCode", room.code)
            else json.remove("savedStudyRoomCode")
        }
    }

    fun dismissSessionComplete() {
        _uiState.update { it.copy(lastCompletedSession = null) }
    }

    fun startBreakAfterComplete() {
        var startedState: TimerUiState? = null
        _uiState.update { st ->
            val breakSec = st.timer.breakDurationMinutes * 60
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = breakSec
            val nextTimer = st.timer.copy(
                mode = TimerMode.BREAK,
                remainingSeconds = breakSec,
                elapsedSeconds = 0,
                isRunning = true,
                isPaused = false
            )
            startedState = nextTimer
            st.copy(
                lastCompletedSession = null,
                timer = nextTimer
            )
        }
        startedState?.let { persistRunningTimerEpoch(it) }
    }

    fun setFullscreen(fullscreen: Boolean) {
        _uiState.update { it.copy(timer = it.timer.copy(isFullscreen = fullscreen)) }
    }

    fun setClockStyle(style: ClockStyle) {
        _uiState.update { it.copy(timer = it.timer.copy(clockStyle = style)) }
        mergeJson { json -> json.put("clockStyle", style.key) }
    }

    fun setClockFont(font: ClockFont) {
        _uiState.update { it.copy(timer = it.timer.copy(clockFont = font)) }
        mergeJson { json -> json.put("clockFont", font.key) }
    }

    fun setAmbientSound(sound: AmbientSound) {
        _uiState.update { it.copy(timer = it.timer.copy(ambientSound = sound)) }
        mergeJson { json -> json.put("ambientSound", sound.key) }
    }

    fun setAmbientVolume(volume: Float, persistNow: Boolean = true) {
        val clamped = volume.coerceIn(0f, 1f)
        _uiState.update { it.copy(timer = it.timer.copy(ambientVolume = clamped)) }
        if (persistNow) mergeJson { json -> json.put("ambientVolume", clamped.toDouble()) }
    }

    fun setChimeTone(tone: ChimeTone) {
        _uiState.update { it.copy(timer = it.timer.copy(chimeTone = tone)) }
        mergeJson { json -> json.put("chimeTone", tone.key) }
    }

    fun setAutoPomodoroEnabled(enabled: Boolean) {
        _uiState.update { it.copy(timer = it.timer.copy(autoPomodoroEnabled = enabled)) }
        mergeJson { json -> json.put("autoPomodoro", enabled) }
    }

    fun setAutoFullscreenOnStart(enabled: Boolean) {
        _uiState.update { it.copy(timer = it.timer.copy(autoFullscreenOnStart = enabled)) }
        mergeJson { json -> json.put("autoFullscreenOnStart", enabled) }
    }

    fun toggleSoundMuted() {
        val nextMuted = !_uiState.value.timer.soundMuted
        _uiState.update { it.copy(timer = it.timer.copy(soundMuted = nextMuted)) }
        mergeJson { json -> json.put("soundMuted", nextMuted) }
    }

    fun selectSubject(subjectId: String?) {
        _uiState.update { it.copy(timer = it.timer.copy(selectedSubjectId = subjectId)) }
        mergeJson { json -> json.put("selectedSubjectId", subjectId.orEmpty()) }
    }

    fun addSubject(name: String, colorHex: Long) {
        val trimmed = name.trim().take(24)
        if (trimmed.isEmpty()) return
        val newSubject = StudySubject(
            id = "sub_${UUID.randomUUID().toString().take(8)}",
            name = trimmed,
            colorHex = colorHex
        )
        val nextSubjects = _uiState.value.subjects + newSubject
        _uiState.update { st ->
            st.copy(
                subjects = nextSubjects,
                timer = st.timer.copy(selectedSubjectId = newSubject.id)
            )
        }
        persistSubjects(nextSubjects, newSubject.id)
    }

    fun deleteSubject(subjectId: String) {
        val nextSubjects = _uiState.value.subjects.filterNot { it.id == subjectId }
        val nextSelected = if (_uiState.value.timer.selectedSubjectId == subjectId) null else _uiState.value.timer.selectedSubjectId
        _uiState.update { st ->
            st.copy(
                subjects = nextSubjects,
                timer = st.timer.copy(selectedSubjectId = nextSelected)
            )
        }
        persistSubjects(nextSubjects, nextSelected)
    }

    private fun persistSubjects(subjects: List<StudySubject>, selectedId: String?) {
        mergeJson { json ->
            val arr = JSONArray()
            subjects.forEach { s ->
                arr.put(
                    JSONObject().apply {
                        put("id", s.id)
                        put("name", s.name)
                        put("color", "#%08X".format(s.colorHex))
                    }
                )
            }
            json.put("subjects", arr)
            json.put("selectedSubjectId", selectedId.orEmpty())
        }
    }

    fun selectFocusTask(task: FocusTaskOption?) {
        _uiState.update { st ->
            val t = st.timer
            val nextFocusMin = if (task != null && !t.isRunning) {
                task.durationMinutes.coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES)
            } else {
                t.focusDurationMinutes
            }
            val nextRemaining = if (t.mode == TimerMode.FOCUS && !t.isRunning && !t.isPaused) {
                nextFocusMin * 60
            } else {
                t.remainingSeconds
            }
            st.copy(
                timer = t.copy(
                    selectedTaskId = task?.id,
                    selectedTaskTitle = task?.title,
                    selectedSubjectId = task?.subjectId ?: t.selectedSubjectId,
                    focusDurationMinutes = nextFocusMin,
                    remainingSeconds = nextRemaining
                )
            )
        }
    }

    fun addQuickTask(title: String, durationMinutes: Int, subjectId: String?) {
        val trimmed = title.trim().take(60)
        if (trimmed.isEmpty()) return
        val newTask = FocusTaskOption(
            id = "task_${UUID.randomUUID().toString().take(8)}",
            title = trimmed,
            subjectId = subjectId,
            durationMinutes = durationMinutes.coerceIn(5, 180),
            completed = false
        )
        val nextTasks = listOf(newTask) + _uiState.value.tasks
        _uiState.update { it.copy(tasks = nextTasks) }
        selectFocusTask(newTask)
        persistTasks(nextTasks)
    }

    // --- Tasks CRUD, Daily Goal & Quick Log ---

    fun updateDailyGoalTitle(title: String) {
        val cleaned = title.trim().take(40).ifBlank { "Daily Study Goal" }
        _uiState.update { it.copy(dailyGoalTitle = cleaned) }
        mergeJson { json -> json.put("dailyGoalTitle", cleaned) }
    }

    fun logQuickFocusMinutes(minutes: Int = 15) {
        val safeMin = minutes.coerceIn(1, 180)
        val todayKey = currentDayKey()
        val prevState = _uiState.value
        val xpRaw = if (safeMin >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES) safeMin else 0
        val remainingDailyXp = (prevState.dailyXpCap - prevState.dailyXp).coerceAtLeast(0)
        val xpEarned = xpRaw.coerceAtMost(remainingDailyXp)

        val newTodayMinutes = prevState.todayMinutes + safeMin
        val newSessionsToday = prevState.sessionsToday + 1
        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val newDailyXp = prevState.dailyXp + xpEarned

        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try { if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject() } catch (_: Exception) { JSONObject() }
        val lastStudyDate = root.optString("lastStudyDate", "")
        val yesterdayKey = relativeDayKey(-1)
        val newStreak = when (lastStudyDate) {
            todayKey -> prevState.streakDays.coerceAtLeast(1)
            yesterdayKey -> (prevState.streakDays + 1).coerceAtLeast(1)
            else -> 1
        }

        _uiState.update { st ->
            st.copy(
                todayMinutes = newTodayMinutes,
                sessionsToday = newSessionsToday,
                streakDays = newStreak,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp
            )
        }

        val nowMs = System.currentTimeMillis()
        val hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val newLog = JSONObject().apply {
            put("id", "quick_${UUID.randomUUID().toString().take(8)}")
            put("timestampMs", nowMs)
            put("dayKey", todayKey)
            put("hourOfDay", hourOfDay)
            put("durationMinutes", safeMin)
            put("xpEarned", xpEarned)
            put("subjectId", "")
            put("subjectName", "")
            put("taskTitle", "Quick Log")
        }

        mergeJson { json ->
            json.put("todayMinutes", newTodayMinutes)
            json.put("todayMinutesDate", todayKey)
            json.put("lastActiveDay", todayKey)
            val dailyMap = json.optJSONObject("dailyMinutes") ?: JSONObject()
            dailyMap.put(todayKey, newTodayMinutes)
            json.put("dailyMinutes", dailyMap)

            json.put("sessionsToday", newSessionsToday)
            json.put("sessionsDate", todayKey)
            val sessionsMap = json.optJSONObject("dailySessions") ?: JSONObject()
            sessionsMap.put(todayKey, newSessionsToday)
            json.put("dailySessions", sessionsMap)

            json.put("xp", newLifetimeXp)
            json.put("xpBalance", newSpendableXp)
            json.put("dailyXp", newDailyXp)
            json.put("dailyXpDate", todayKey)
            val dailyXpMap = json.optJSONObject("dailyXpByDate") ?: JSONObject()
            dailyXpMap.put(todayKey, newDailyXp)
            json.put("dailyXpByDate", dailyXpMap)

            json.put("streak", newStreak)
            val prevLongest = json.optInt("longestStreak", 0)
            if (newStreak > prevLongest) {
                json.put("longestStreak", newStreak)
            }
            json.put("lastStudyDate", todayKey)

            val prevHistory = json.optJSONArray("sessionHistory") ?: JSONArray()
            val nextHistory = JSONArray()
            nextHistory.put(newLog)
            val maxKeep = (MAX_SESSION_HISTORY - 1).coerceAtMost(prevHistory.length())
            for (i in 0 until maxKeep) {
                nextHistory.put(prevHistory.optJSONObject(i) ?: continue)
            }
            json.put("sessionHistory", nextHistory)
        }
        refreshInsights()
    }

    fun saveTask(
        existingId: String?,
        title: String,
        subjectId: String?,
        priority: TaskPriority,
        durationMinutes: Int,
        dueDateKey: String?
    ) {
        val trimmed = title.trim().take(60)
        if (trimmed.isEmpty()) return
        val safeDur = durationMinutes.coerceIn(5, 180)
        val cleanDue = dueDateKey?.trim()?.ifBlank { null }

        val currentTasks = _uiState.value.tasks
        val nextTasks = if (existingId != null && currentTasks.any { it.id == existingId }) {
            currentTasks.map { task ->
                if (task.id == existingId) {
                    task.copy(
                        title = trimmed,
                        subjectId = subjectId,
                        priority = priority,
                        durationMinutes = safeDur,
                        dueDateKey = cleanDue
                    )
                } else {
                    task
                }
            }
        } else {
            val newTask = FocusTaskOption(
                id = "task_${UUID.randomUUID().toString().take(8)}",
                title = trimmed,
                subjectId = subjectId,
                durationMinutes = safeDur,
                completed = false,
                priority = priority,
                dueDateKey = cleanDue,
                xpAwarded = false
            )
            listOf(newTask) + currentTasks
        }

        _uiState.update { it.copy(tasks = nextTasks) }
        persistTasks(nextTasks)
    }

    fun restoreTask(task: FocusTaskOption) {
        val currentTasks = _uiState.value.tasks
        if (currentTasks.any { it.id == task.id }) return
        val nextTasks = listOf(task) + currentTasks
        _uiState.update { it.copy(tasks = nextTasks) }
        persistTasks(nextTasks)
    }

    /**
     * Toggles a task completed/active, updates today's completedTasksByDate for Insights,
     * and awards XP once per task (+5 XP capped by dailyBonusXpCap and dailyXpCap). Returns XP earned.
     */
    fun toggleTaskCompleted(taskId: String): Int {
        val todayKey = currentDayKey()
        val prevState = _uiState.value
        val target = prevState.tasks.firstOrNull { it.id == taskId } ?: return 0
        val nextCompleted = !target.completed
        var xpEarned = 0

        if (nextCompleted && !target.xpAwarded) {
            val remainingBonus = (prevState.dailyBonusXpCap - prevState.dailyBonusXp).coerceAtLeast(0)
            val remainingDailyXp = (prevState.dailyXpCap - prevState.dailyXp).coerceAtLeast(0)
            xpEarned = 5.coerceAtMost(remainingBonus).coerceAtMost(remainingDailyXp)
        }

        val nextTasks = prevState.tasks.map { t ->
            if (t.id == taskId) {
                t.copy(
                    completed = nextCompleted,
                    xpAwarded = t.xpAwarded || (nextCompleted && xpEarned > 0)
                )
            } else {
                t
            }
        }

        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val newDailyXp = prevState.dailyXp + xpEarned
        val newDailyBonusXp = prevState.dailyBonusXp + xpEarned

        _uiState.update { st ->
            st.copy(
                tasks = nextTasks,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp,
                dailyBonusXp = newDailyBonusXp
            )
        }

        mergeJson { json ->
            json.put("tasks", tasksToJsonArray(nextTasks))
            if (xpEarned > 0) {
                json.put("xp", newLifetimeXp)
                json.put("xpBalance", newSpendableXp)
                json.put("dailyXp", newDailyXp)
                json.put("dailyXpDate", todayKey)
                json.put("dailyBonusXp", newDailyBonusXp)
                json.put("dailyBonusXpDate", todayKey)
                val dailyXpMap = json.optJSONObject("dailyXpByDate") ?: JSONObject()
                dailyXpMap.put(todayKey, newDailyXp)
                json.put("dailyXpByDate", dailyXpMap)
            }
            val ctMap = json.optJSONObject("completedTasksByDate") ?: JSONObject()
            val prevCount = ctMap.optInt(todayKey, 0)
            val nextCount = if (nextCompleted) prevCount + 1 else (prevCount - 1).coerceAtLeast(0)
            ctMap.put(todayKey, nextCount)
            json.put("completedTasksByDate", ctMap)
        }
        refreshInsights()
        return xpEarned
    }

    fun deleteTask(taskId: String) {
        val nextTasks = _uiState.value.tasks.filterNot { it.id == taskId }
        _uiState.update { st ->
            st.copy(
                tasks = nextTasks,
                timer = if (st.timer.selectedTaskId == taskId) {
                    st.timer.copy(selectedTaskId = null, selectedTaskTitle = null)
                } else {
                    st.timer
                }
            )
        }
        persistTasks(nextTasks)
    }

    fun startFocusForTask(task: FocusTaskOption) {
        selectFocusTask(task)
        _uiState.update { st ->
            val targetMin = task.durationMinutes.coerceIn(
                TimerUiState.MIN_FOCUS_MINUTES,
                TimerUiState.MAX_FOCUS_MINUTES
            )
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            st.copy(
                activeTab = StudyTab.TIMER,
                buddyBubbleOpen = false,
                timer = st.timer.copy(
                    mode = TimerMode.FOCUS,
                    focusDurationMinutes = targetMin,
                    remainingSeconds = targetMin * 60,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    selectedTaskId = task.id,
                    selectedTaskTitle = task.title,
                    selectedSubjectId = task.subjectId ?: st.timer.selectedSubjectId
                )
            )
        }
        mergeJson { json ->
            json.put("activeTab", StudyTab.TIMER.key)
            json.put("focusMinutes", task.durationMinutes.coerceIn(1, 180))
        }
    }

    private fun persistTasks(tasks: List<FocusTaskOption>) {
        mergeJson { json -> json.put("tasks", tasksToJsonArray(tasks)) }
    }

    private fun tasksToJsonArray(tasks: List<FocusTaskOption>): JSONArray {
        val arr = JSONArray()
        tasks.forEach { task ->
            arr.put(
                JSONObject().apply {
                    put("id", task.id)
                    put("title", task.title)
                    put("subjectId", task.subjectId.orEmpty())
                    put("durationMinutes", task.durationMinutes)
                    put("completed", task.completed)
                    put("priority", task.priority.key)
                    put("dueDateKey", task.dueDateKey.orEmpty())
                    put("xpAwarded", task.xpAwarded)
                }
            )
        }
        return arr
    }

    // --- Adaptive Study Planner ---

    fun setPlannerDailyHours(hours: Float, persistNow: Boolean = true) {
        val snapped = (Math.round(hours * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        val syncedGoalMinutes = (snapped * 60f).toInt().coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val nextDailyXpCap = XpCalculator.dailyXpCapForGoal(syncedGoalMinutes)
        _uiState.update { st ->
            val blocks = generateAdaptiveStudyBlocks(
                dailyHoursLimit = snapped,
                restDays = st.planner.restDays,
                targets = st.planner.targets
            )
            st.copy(
                dailyGoalMinutes = syncedGoalMinutes,
                dailyXpCap = nextDailyXpCap,
                planner = st.planner.copy(
                    dailyHoursLimit = snapped,
                    generatedBlocks = blocks
                )
            )
        }
        if (persistNow) {
            mergeJson { json ->
                json.put("plannerDailyHours", snapped.toDouble())
                json.put("dailyGoalMinutes", syncedGoalMinutes)
            }
            refreshInsights()
        }
    }

    fun togglePlannerRestDay(dayIndex: Int) {
        if (dayIndex !in 0..6) return
        val current = _uiState.value.planner.restDays
        val next = if (current.contains(dayIndex)) {
            current - dayIndex
        } else {
            // Keep at least 1 active study day per week
            if (current.size >= 6) current else current + dayIndex
        }
        _uiState.update { st ->
            val blocks = generateAdaptiveStudyBlocks(
                dailyHoursLimit = st.planner.dailyHoursLimit,
                restDays = next,
                targets = st.planner.targets
            )
            st.copy(
                planner = st.planner.copy(
                    restDays = next,
                    generatedBlocks = blocks
                )
            )
        }
        mergeJson { json ->
            val arr = JSONArray()
            next.sorted().forEach { arr.put(it) }
            json.put("plannerRestDays", arr)
        }
    }

    fun savePlannerTarget(
        existingId: String?,
        name: String,
        colorHex: Long,
        examDateKey: String,
        difficulty: SubjectDifficulty,
        totalHoursNeeded: Float,
        hoursCompleted: Float
    ) {
        val trimmed = name.trim().take(30)
        if (trimmed.isEmpty()) return
        val safeTotal = totalHoursNeeded.coerceIn(0.5f, 500f)
        val safeDone = hoursCompleted.coerceIn(0f, safeTotal)
        val cleanDate = examDateKey.trim().ifBlank { relativeDayKey(14) }

        val currentTargets = _uiState.value.planner.targets
        val nextTargets = if (existingId != null && currentTargets.any { it.id == existingId }) {
            currentTargets.map { tgt ->
                if (tgt.id == existingId) {
                    tgt.copy(
                        name = trimmed,
                        colorHex = colorHex,
                        examDateKey = cleanDate,
                        difficulty = difficulty,
                        totalHoursNeeded = safeTotal,
                        hoursCompleted = safeDone
                    )
                } else {
                    tgt
                }
            }
        } else {
            val newTarget = PlannerTarget(
                id = "tgt_${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                colorHex = colorHex,
                examDateKey = cleanDate,
                difficulty = difficulty,
                totalHoursNeeded = safeTotal,
                hoursCompleted = safeDone
            )
            currentTargets + newTarget
        }

        _uiState.update { st ->
            val blocks = generateAdaptiveStudyBlocks(
                dailyHoursLimit = st.planner.dailyHoursLimit,
                restDays = st.planner.restDays,
                targets = nextTargets
            )
            st.copy(
                planner = st.planner.copy(
                    targets = nextTargets,
                    generatedBlocks = blocks
                )
            )
        }
        persistPlannerTargets(nextTargets)
        syncAllReminders()
    }

    /**
     * Unified Exam CRUD synced directly with Plan tab's `planner.targets` and AlarmManager reminders.
     */
    fun saveExam(
        existingId: String?,
        name: String,
        colorHex: Long,
        examDateKey: String,
        targetNotes: String,
        dailyReminderEnabled: Boolean
    ) {
        val trimmed = name.trim().take(36)
        if (trimmed.isEmpty()) return
        val cleanDate = examDateKey.trim().ifBlank { relativeDayKey(14) }
        val cleanNotes = targetNotes.trim().take(160)

        val currentTargets = _uiState.value.planner.targets
        val nextTargets = if (existingId != null && currentTargets.any { it.id == existingId }) {
            currentTargets.map { tgt ->
                if (tgt.id == existingId) {
                    tgt.copy(
                        name = trimmed,
                        colorHex = colorHex,
                        examDateKey = cleanDate,
                        targetNotes = cleanNotes,
                        dailyReminderEnabled = dailyReminderEnabled
                    )
                } else {
                    tgt
                }
            }
        } else {
            val newTarget = PlannerTarget(
                id = "tgt_${UUID.randomUUID().toString().take(8)}",
                name = trimmed,
                colorHex = colorHex,
                examDateKey = cleanDate,
                difficulty = SubjectDifficulty.MEDIUM,
                totalHoursNeeded = 12f,
                hoursCompleted = 0f,
                targetNotes = cleanNotes,
                dailyReminderEnabled = dailyReminderEnabled
            )
            currentTargets + newTarget
        }

        _uiState.update { st ->
            val blocks = generateAdaptiveStudyBlocks(
                dailyHoursLimit = st.planner.dailyHoursLimit,
                restDays = st.planner.restDays,
                targets = nextTargets
            )
            st.copy(
                planner = st.planner.copy(
                    targets = nextTargets,
                    generatedBlocks = blocks
                )
            )
        }
        persistPlannerTargets(nextTargets)
        syncAllReminders()
    }

    fun deletePlannerTarget(targetId: String) {
        val nextTargets = _uiState.value.planner.targets.filterNot { it.id == targetId }
        _uiState.update { st ->
            val blocks = generateAdaptiveStudyBlocks(
                dailyHoursLimit = st.planner.dailyHoursLimit,
                restDays = st.planner.restDays,
                targets = nextTargets
            )
            st.copy(
                planner = st.planner.copy(
                    targets = nextTargets,
                    generatedBlocks = blocks
                )
            )
        }
        persistPlannerTargets(nextTargets)
        syncAllReminders()
    }

    fun setDailyReminder(enabled: Boolean, hour: Int, minute: Int) {
        val safeHour = hour.coerceIn(0, 23)
        val safeMin = minute.coerceIn(0, 59)
        val updated = DailyReminderState(
            enabled = enabled,
            hour = safeHour,
            minute = safeMin
        )
        _uiState.update { it.copy(dailyReminder = updated) }
        mergeJson { json ->
            json.put("dailyReminderEnabled", enabled)
            json.put("dailyReminderHour", safeHour)
            json.put("dailyReminderMinute", safeMin)
        }
        syncAllReminders()
    }

    private fun syncAllReminders() {
        val st = _uiState.value
        val arr = JSONArray()
        if (st.dailyReminder.enabled) {
            arr.put(
                JSONObject().apply {
                    put("id", "daily_study_reminder")
                    put("title", "Daily Study Session")
                    put("time", st.dailyReminder.formatted24h)
                    put("enabled", true)
                }
            )
        }
        val examTime = st.dailyReminder.formatted24h
        st.planner.targets.filter { it.dailyReminderEnabled }.forEach { tgt ->
            arr.put(
                JSONObject().apply {
                    put("id", "exam_${tgt.id}")
                    put("title", "${tgt.name} Exam Prep")
                    put("time", examTime)
                    put("enabled", true)
                }
            )
        }
        NotificationHelper.syncReminders(appContext, arr.toString())
        val activeCount = arr.length()
        _uiState.update { it.copy(reminderCount = activeCount) }
    }

    private fun persistPlannerTargets(targets: List<PlannerTarget>) {
        mergeJson { json ->
            val arr = JSONArray()
            targets.forEach { t ->
                arr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("name", t.name)
                        put("color", "#%08X".format(t.colorHex))
                        put("examDateKey", t.examDateKey)
                        put("difficulty", t.difficulty.key)
                        put("totalHoursNeeded", t.totalHoursNeeded.toDouble())
                        put("hoursCompleted", t.hoursCompleted.toDouble())
                        put("targetNotes", t.targetNotes)
                        put("dailyReminderEnabled", t.dailyReminderEnabled)
                    }
                )
            }
            json.put("plannerTargets", arr)
        }
    }

    fun startFocusForStudyBlock(block: StudyBlock) {
        val matchingSubject = _uiState.value.subjects.firstOrNull {
            it.name.equals(block.subjectName, ignoreCase = true)
        }
        val subjectId = matchingSubject?.id ?: run {
            val newSub = StudySubject(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                name = block.subjectName.take(24),
                colorHex = block.colorHex
            )
            val nextSubjects = _uiState.value.subjects + newSub
            _uiState.update { it.copy(subjects = nextSubjects) }
            persistSubjects(nextSubjects, newSub.id)
            newSub.id
        }
        val safeMin = block.recommendedMinutes.coerceIn(
            TimerUiState.MIN_FOCUS_MINUTES,
            TimerUiState.MAX_FOCUS_MINUTES
        )
        timerAnchorElapsedMs = 0L
        timerAnchorSeconds = 0
        _uiState.update { st ->
            st.copy(
                activeTab = StudyTab.TIMER,
                buddyBubbleOpen = false,
                timer = st.timer.copy(
                    mode = TimerMode.FOCUS,
                    focusDurationMinutes = safeMin,
                    remainingSeconds = safeMin * 60,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    selectedSubjectId = subjectId,
                    selectedTaskId = null,
                    selectedTaskTitle = "Study: ${block.subjectName}"
                )
            )
        }
        mergeJson { json ->
            json.put("activeTab", StudyTab.TIMER.key)
            json.put("focusMinutes", safeMin)
            json.put("selectedSubjectId", subjectId)
        }
    }

    fun convertBlockToTask(block: StudyBlock) {
        val matchingSubject = _uiState.value.subjects.firstOrNull {
            it.name.equals(block.subjectName, ignoreCase = true)
        }
        val subjectId = matchingSubject?.id ?: run {
            val newSub = StudySubject(
                id = "sub_${UUID.randomUUID().toString().take(8)}",
                name = block.subjectName.take(24),
                colorHex = block.colorHex
            )
            val nextSubjects = _uiState.value.subjects + newSub
            _uiState.update { it.copy(subjects = nextSubjects) }
            persistSubjects(nextSubjects, newSub.id)
            newSub.id
        }
        val priority = when (block.difficulty) {
            SubjectDifficulty.HARD -> TaskPriority.HIGH
            SubjectDifficulty.MEDIUM -> TaskPriority.MEDIUM
            SubjectDifficulty.EASY -> TaskPriority.LOW
        }
        saveTask(
            existingId = null,
            title = "${block.subjectName} Session",
            subjectId = subjectId,
            priority = priority,
            durationMinutes = block.recommendedMinutes,
            dueDateKey = block.dayKey
        )
    }

    /**
     * Inserts StudyFlow Intelligence's generated balanced Pomodoro/Deep-Focus blocks straight
     * into PlanScreen (replacing any earlier smart blocks for today) and syncs matching due-today
     * tasks into CalendarScreen so the user's whole day aligns offline.
     */
    fun applySmartSchedule(availableHours: Int, smartBlocks: List<StudyBlock>) {
        if (smartBlocks.isEmpty()) return
        val snappedHours = availableHours.toFloat().coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        val syncedGoalMinutes = (snappedHours * 60f).toInt().coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val nextDailyXpCap = XpCalculator.dailyXpCapForGoal(syncedGoalMinutes)
        val todayKey = currentDayKey()

        _uiState.update { st ->
            val keptBlocks = st.planner.generatedBlocks.filterNot {
                it.id.startsWith("smart_") && it.dayKey == todayKey
            }
            val mergedBlocks = smartBlocks + keptBlocks
            st.copy(
                dailyGoalMinutes = syncedGoalMinutes,
                dailyXpCap = nextDailyXpCap,
                planner = st.planner.copy(
                    dailyHoursLimit = snappedHours,
                    generatedBlocks = mergedBlocks
                )
            )
        }
        mergeJson { json ->
            json.put("plannerDailyHours", snappedHours.toDouble())
            json.put("dailyGoalMinutes", syncedGoalMinutes)
        }
        refreshInsights()

        // Add lightweight Calendar/Tasks entries for each unique block subject (avoid duplicates)
        val existingTitlesLower = _uiState.value.tasks
            .filter { !it.completed && it.dueDateKey == todayKey }
            .map { it.title.lowercase(Locale.ROOT) }
            .toMutableSet()

        smartBlocks.take(4).forEach { block ->
            val candidateTitle = "Focus: ${block.subjectName} (${block.recommendedMinutes}m)"
            val key = candidateTitle.lowercase(Locale.ROOT)
            if (existingTitlesLower.add(key)) {
                val matchingSubject = _uiState.value.subjects.firstOrNull {
                    it.name.equals(block.subjectName, ignoreCase = true)
                }
                val priority = when (block.difficulty) {
                    SubjectDifficulty.HARD -> TaskPriority.HIGH
                    SubjectDifficulty.MEDIUM -> TaskPriority.MEDIUM
                    SubjectDifficulty.EASY -> TaskPriority.LOW
                }
                saveTask(
                    existingId = null,
                    title = candidateTitle,
                    subjectId = matchingSubject?.id,
                    priority = priority,
                    durationMinutes = block.recommendedMinutes,
                    dueDateKey = block.dayKey
                )
            }
        }
    }

    private fun generateAdaptiveStudyBlocks(
        dailyHoursLimit: Float,
        restDays: Set<Int>,
        targets: List<PlannerTarget>
    ): List<StudyBlock> {
        if (targets.isEmpty()) return emptyList()
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val labelFmt = SimpleDateFormat("EEE, MMM d", Locale.US)
        val dailyBudgetMin = (dailyHoursLimit.coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat()) * 60f).toInt()

        val remainingByTarget = targets
            .filter { it.remainingHours > 0.05f }
            .associate { it.id to (it.remainingHours * 60f).toInt() }
            .toMutableMap()

        if (remainingByTarget.isEmpty()) return emptyList()

        val blocks = mutableListOf<StudyBlock>()
        for (dayOffset in 0 until 7) {
            val cal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 12)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
                add(Calendar.DAY_OF_YEAR, dayOffset)
            }
            // Calendar.SUNDAY == 1 -> map to 0=Su..6=Sa
            val restIdx = cal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY
            if (restDays.contains(restIdx)) continue

            val dayKey = dayFmt.format(cal.time)
            val dayLabel = when (dayOffset) {
                0 -> "Today · ${labelFmt.format(cal.time)}"
                1 -> "Tomorrow · ${labelFmt.format(cal.time)}"
                else -> labelFmt.format(cal.time)
            }

            // Active targets whose exam date is today or in the future and still need minutes
            val eligible = targets.mapNotNull { tgt ->
                val remMin = remainingByTarget[tgt.id] ?: 0
                if (remMin < 10) return@mapNotNull null
                val daysLeft = daysBetween(dayKey, tgt.examDateKey)
                if (daysLeft < 0) return@mapNotNull null
                val urgencyWeight = (remMin.toFloat() / (daysLeft.coerceAtLeast(1) * 60f)) * tgt.difficulty.weight
                Triple(tgt, daysLeft, urgencyWeight.coerceAtLeast(0.1f))
            }.sortedByDescending { it.third }.take(4)

            if (eligible.isEmpty()) continue
            val totalWeight = eligible.sumOf { it.third.toDouble() }.toFloat().coerceAtLeast(0.1f)
            var allocatedToday = 0

            eligible.forEach { (tgt, daysLeft, weight) ->
                val remMin = remainingByTarget[tgt.id] ?: 0
                val leftInBudget = (dailyBudgetMin - allocatedToday).coerceAtLeast(0)
                if (leftInBudget < 15 || remMin < 10) return@forEach

                val rawShare = ((weight / totalWeight) * dailyBudgetMin).toInt()
                val rounded = ((rawShare + 7) / 15) * 15
                val mins = rounded.coerceIn(20, 120).coerceAtMost(remMin).coerceAtMost(leftInBudget)
                if (mins >= 15) {
                    blocks.add(
                        StudyBlock(
                            id = "blk_${dayKey}_${tgt.id}",
                            targetId = tgt.id,
                            subjectName = tgt.name,
                            colorHex = tgt.colorHex,
                            dayKey = dayKey,
                            dayLabel = dayLabel,
                            recommendedMinutes = mins,
                            difficulty = tgt.difficulty,
                            daysUntilExam = daysLeft
                        )
                    )
                    remainingByTarget[tgt.id] = (remMin - mins).coerceAtLeast(0)
                    allocatedToday += mins
                }
            }
        }
        return blocks
    }

    private fun daysBetween(fromDayKey: String, toDayKey: String): Int {
        val fmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        return try {
            val from = fmt.parse(fromDayKey) ?: return 14
            val to = fmt.parse(toDayKey) ?: return 14
            ((to.time - from.time) / 86_400_000L).toInt()
        } catch (_: Exception) {
            14
        }
    }

    // --- Insights & Streak Rescue ---

    fun refreshInsights() {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        val st = _uiState.value
        val updated = buildInsightsSnapshot(
            root = root,
            currentStreak = st.streakDays,
            lifetimeXp = st.lifetimeXp,
            dailyGoalMinutes = st.dailyGoalMinutes,
            subjects = st.subjects
        )
        val refreshedSessions = readSessionHistory(root, currentDayKey())
        _uiState.update { it.copy(insights = updated, sessionHistory = refreshedSessions) }
    }

    /**
     * Checks local-timezone YYYY-MM-DD rollover at midnight (or when returning the next day).
     * Ensures today's bucket exists, resets daily counters/XP/limits cleanly without losing history,
     * and refreshes dashboard + insights UI state immediately.
     */
    fun ensureTodayBucket(): Boolean {
        val todayKey = currentDayKey()
        val raw = safeGetString(prefs, KEY_STATE_JSON)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Throwable) {
            JSONObject()
        }
        val storedActiveDay = root.optString("lastActiveDay", "")
        val dailyMap = root.optJSONObject("dailyMinutes")
        val needsBucket = dailyMap == null || !dailyMap.has(todayKey)
        val dayRolledOver = lastKnownDayKey != todayKey || (storedActiveDay.isNotBlank() && storedActiveDay != todayKey)

        if (!dayRolledOver && !needsBucket) {
            return false
        }

        lastKnownDayKey = todayKey
        val nextDailyMinutes = dailyMap ?: JSONObject()
        if (!nextDailyMinutes.has(todayKey)) {
            nextDailyMinutes.put(todayKey, 0)
        }
        val persistedTodayMinutes = nextDailyMinutes.optInt(todayKey, 0).coerceAtLeast(0)
        val persistedSessionsToday = readTodaySessions(root, todayKey)
        val persistedDailyXp = readDailyXp(root, todayKey)
        val bonusDate = root.optString("dailyBonusXpDate", "")
        val persistedDailyBonusXp = if (bonusDate == todayKey) {
            root.optInt("dailyBonusXp", 0).coerceAtLeast(0)
        } else {
            0
        }
        val adDate = root.optString("adRewardsDate", "")
        val persistedFreezeAdWatched = adDate == todayKey && root.optBoolean("freezeAdWatchedToday", false)
        val persistedXpAdsToday = if (adDate == todayKey) {
            root.optInt("xpAdsWatchedToday", 0).coerceIn(0, StudyFlowUiState.XP_AD_MAX_PER_WINDOW)
        } else {
            0
        }
        val pomodoroDate = root.optString("dailyPomodoroBonusDate", "")
        val persistedPomodoroCount = if (pomodoroDate == todayKey) {
            root.optInt("dailyPomodoroBonusCount", 0).coerceIn(0, XpCalculator.POMODORO_BONUS_MAX_PER_DAY)
        } else {
            0
        }

        if (dayRolledOver || needsBucket) {
            root.put("lastActiveDay", todayKey)
            root.put("dailyMinutes", nextDailyMinutes)
            if (dayRolledOver) {
                root.put("todayMinutes", persistedTodayMinutes)
                root.put("todayMinutesDate", todayKey)
                root.put("sessionsToday", persistedSessionsToday)
                root.put("sessionsDate", todayKey)
                root.put("dailyXp", persistedDailyXp)
                root.put("dailyXpDate", todayKey)
                root.put("dailyBonusXp", persistedDailyBonusXp)
                root.put("dailyBonusXpDate", todayKey)
                root.put("dailyPomodoroBonusCount", persistedPomodoroCount)
                root.put("dailyPomodoroBonusDate", todayKey)
                if (adDate != todayKey) {
                    root.put("adRewardsDate", todayKey)
                    root.put("xpAdsWatchedToday", 0)
                    root.put("xpAdTimestamps", JSONArray())
                    root.put("freezeAdWatchedToday", false)
                }
            }
            try {
                prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
            } catch (_: Throwable) {
            }
        }

        if (!dayRolledOver) {
            return false
        }

        val st = _uiState.value
        val updatedInsights = buildInsightsSnapshot(
            root = root,
            currentStreak = st.streakDays,
            lifetimeXp = st.lifetimeXp,
            dailyGoalMinutes = st.dailyGoalMinutes,
            subjects = st.subjects
        )
        val refreshedSessions = readSessionHistory(root, todayKey)
        val activeAdTimestamps = if (adDate == todayKey) st.xpAdTimestamps else emptyList()
        _uiState.update {
            it.copy(
                todayMinutes = persistedTodayMinutes,
                sessionsToday = persistedSessionsToday,
                dailyXp = persistedDailyXp,
                dailyBonusXp = persistedDailyBonusXp,
                dailyPomodoroBonusCount = persistedPomodoroCount,
                xpAdsWatchedToday = persistedXpAdsToday,
                xpAdTimestamps = activeAdTimestamps,
                freezeAdWatchedToday = persistedFreezeAdWatched,
                insights = updatedInsights,
                sessionHistory = refreshedSessions
            )
        }
        return true
    }

    /**
     * Applies one owned Streak Freeze to protect today.
     * Returns true if a freeze was applied, false if none were available or today is already frozen.
     */
    fun applyStreakFreeze(): Boolean {
        val todayKey = currentDayKey()
        var applied = false
        mergeJson { json ->
            val freezes = json.optInt("streakFreezes", 0).coerceAtLeast(0)
            val frozenArr = json.optJSONArray("frozenDates") ?: JSONArray()
            val frozenSet = mutableSetOf<String>()
            for (i in 0 until frozenArr.length()) {
                val d = frozenArr.optString(i, "")
                if (d.isNotBlank()) frozenSet.add(d)
            }
            if (freezes > 0 && !frozenSet.contains(todayKey)) {
                frozenSet.add(todayKey)
                val updatedArr = JSONArray()
                frozenSet.sorted().forEach { updatedArr.put(it) }
                json.put("streakFreezes", freezes - 1)
                json.put("frozenDates", updatedArr)
                applied = true
            }
        }
        if (applied) {
            refreshInsights()
        }
        return applied
    }

    private fun buildInsightsSnapshot(
        root: JSONObject,
        currentStreak: Int,
        lifetimeXp: Int,
        dailyGoalMinutes: Int,
        subjects: List<StudySubject>
    ): InsightsUiState {
        val todayKey = currentDayKey()
        val dailyMinutesMap = mutableMapOf<String, Int>()
        val dmObj = root.optJSONObject("dailyMinutes")
        if (dmObj != null) {
            val keys = dmObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                dailyMinutesMap[k] = dmObj.optInt(k, 0).coerceAtLeast(0)
            }
        }
        // Fallback compatibility with history map
        val histObj = root.optJSONObject("history")
        if (histObj != null) {
            val keys = histObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                if (!dailyMinutesMap.containsKey(k)) {
                    val v = histObj.optJSONObject(k)
                    val mins = v?.optInt("minutes", v.optInt("focusMinutes", 0)) ?: histObj.optInt(k, 0)
                    dailyMinutesMap[k] = mins.coerceAtLeast(0)
                }
            }
        }
        val legacyTodayDate = root.optString("todayMinutesDate", "")
            .ifBlank { root.optString("lastActiveDay", "") }
            .ifBlank { root.optString("lastStudyDate", "") }
        val legacyToday = if (legacyTodayDate == todayKey) {
            root.optInt("todayMinutes", 0).coerceAtLeast(0)
        } else {
            0
        }
        if (legacyToday > 0 && (dailyMinutesMap[todayKey] ?: 0) == 0) {
            dailyMinutesMap[todayKey] = legacyToday
        }

        val dailySessionsMap = mutableMapOf<String, Int>()
        val dsObj = root.optJSONObject("dailySessions")
        if (dsObj != null) {
            val keys = dsObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                dailySessionsMap[k] = dsObj.optInt(k, 0).coerceAtLeast(0)
            }
        }

        val frozenDates = mutableSetOf<String>()
        val fArr = root.optJSONArray("frozenDates")
        if (fArr != null) {
            for (i in 0 until fArr.length()) {
                val d = fArr.optString(i, "")
                if (d.isNotBlank()) frozenDates.add(d)
            }
        }
        val streakFreezes = root.optInt("streakFreezes", 0).coerceAtLeast(0)
        val longestStreak = root.optInt("longestStreak", currentStreak).coerceAtLeast(currentStreak)

        // Completed tasks by day key
        val tasksByDate = mutableMapOf<String, Int>()
        val ctObj = root.optJSONObject("completedTasksByDate")
        if (ctObj != null) {
            val keys = ctObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                tasksByDate[k] = ctObj.optInt(k, 0).coerceAtLeast(0)
            }
        }

        // Session history logs
        val sessionLogs = mutableListOf<StudySessionLog>()
        val shArr = root.optJSONArray("sessionHistory")
        if (shArr != null) {
            for (i in 0 until shArr.length()) {
                val obj = shArr.optJSONObject(i) ?: continue
                val dur = obj.optInt("durationMinutes", 0).coerceAtLeast(0)
                if (dur <= 0) continue
                val subColorRaw = obj.opt("subjectColor")
                val subColorHex = if (subColorRaw != null && subColorRaw.toString().isNotBlank()) {
                    parseColorHex(subColorRaw, StudyFlowUiState.SUBJECT_PALETTE[0])
                } else {
                    null
                }
                sessionLogs.add(
                    StudySessionLog(
                        id = obj.optString("id", "sess_$i").ifBlank { "sess_$i" },
                        timestampMs = obj.optLong("timestampMs", 0L),
                        dayKey = obj.optString("dayKey", todayKey),
                        hourOfDay = obj.optInt("hourOfDay", 12).coerceIn(0, 23),
                        durationMinutes = dur,
                        xpEarned = obj.optInt("xpEarned", 0).coerceAtLeast(0),
                        subjectId = obj.optString("subjectId", "").ifBlank { null },
                        subjectName = obj.optString("subjectName", "").ifBlank { null },
                        subjectColorHex = subColorHex,
                        taskTitle = obj.optString("taskTitle", "").ifBlank { null },
                        energyLevel = obj.optString("energyLevel", "").ifBlank { null },
                        isStrictMode = obj.optBoolean("isStrictMode", false)
                    )
                )
            }
        }
        val sortedSessions = sessionLogs.sortedByDescending { it.timestampMs }

        // Weekly Mon–Sun keys for This Week & Last Week
        val dayFmt = SimpleDateFormat("yyyy-MM-dd", Locale.US)
        val shortDateFmt = SimpleDateFormat("MMM d", Locale.US)
        val dayLabels = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

        val mondayCal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            set(Calendar.HOUR_OF_DAY, 12)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
            while (get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
                add(Calendar.DAY_OF_YEAR, -1)
            }
        }

        val thisWeekKeys = List(7) { idx ->
            (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx) }.time
        }
        val lastWeekKeys = List(7) { idx ->
            (mondayCal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, idx - 7) }.time
        }

        val weeklyComparison = List(7) { idx ->
            val twKey = dayFmt.format(thisWeekKeys[idx])
            val lwKey = dayFmt.format(lastWeekKeys[idx])
            WeeklyDayComparison(
                dayLabel = dayLabels[idx],
                thisWeekMinutes = dailyMinutesMap[twKey] ?: 0,
                lastWeekMinutes = dailyMinutesMap[lwKey] ?: 0,
                thisWeekDayKey = twKey,
                lastWeekDayKey = lwKey
            )
        }

        // 90-day activity heatmap (chronological oldest -> newest ending today)
        val maxRecentMin = dailyMinutesMap.values.maxOrNull()?.coerceAtLeast(1) ?: 1
        val goalRef = dailyGoalMinutes.coerceAtLeast(30)
        val scaleBase = maxOf(goalRef, maxRecentMin)
        val heatmapDays = List(90) { idx ->
            val offset = idx - 89
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val key = dayFmt.format(cal.time)
            val mins = dailyMinutesMap[key] ?: 0
            val intensity = when {
                mins <= 0 -> 0
                mins < scaleBase * 0.22f -> 1
                mins < scaleBase * 0.48f -> 2
                mins < scaleBase * 0.78f -> 3
                else -> 4
            }
            HeatmapDayCell(
                dayKey = key,
                displayDate = shortDateFmt.format(cal.time),
                minutes = mins,
                intensity = intensity,
                isFrozen = frozenDates.contains(key)
            )
        }

        // Time by subject donut slices
        val subjectLookup = subjects.associateBy { it.id }
        val subjectMinuteTotals = mutableMapOf<String?, Pair<String, Pair<Long, Int>>>()
        var totalSessionMinutes = 0
        sortedSessions.forEach { sess ->
            val currentSub = sess.subjectId?.let { subjectLookup[it] }
            val keyId = currentSub?.id ?: sess.subjectId
            val label = currentSub?.name ?: sess.subjectName ?: "General"
            val color = currentSub?.colorHex ?: sess.subjectColorHex ?: 0xFF64748BL
            val existing = subjectMinuteTotals[keyId]
            val newMins = (existing?.second?.second ?: 0) + sess.durationMinutes
            subjectMinuteTotals[keyId] = label to (color to newMins)
            totalSessionMinutes += sess.durationMinutes
        }
        val subjectSlices = if (totalSessionMinutes > 0) {
            subjectMinuteTotals.entries
                .sortedByDescending { it.value.second.second }
                .map { (id, info) ->
                    val mins = info.second.second
                    SubjectTimeSlice(
                        subjectId = id,
                        label = info.first,
                        colorHex = info.second.first,
                        minutes = mins,
                        percentage = ((mins * 100f) / totalSessionMinutes).toInt().coerceIn(0, 100)
                    )
                }
        } else {
            emptyList()
        }

        // Peak study hours: Morning (5-11 AM), Afternoon (12-4 PM), Evening (5-8 PM), Night (9 PM-4 AM)
        var morning = 0
        var afternoon = 0
        var evening = 0
        var lateNight = 0
        sortedSessions.forEach { sess ->
            when (sess.hourOfDay) {
                in 5..11 -> morning += sess.durationMinutes
                in 12..16 -> afternoon += sess.durationMinutes
                in 17..20 -> evening += sess.durationMinutes
                else -> lateNight += sess.durationMinutes
            }
        }
        val peakHourBuckets = listOf(
            PeakHourBucket("Morning", "5–11 AM", morning),
            PeakHourBucket("Afternoon", "12–4 PM", afternoon),
            PeakHourBucket("Evening", "5–8 PM", evening),
            PeakHourBucket("Night", "9 PM–4 AM", lateNight)
        )
        val peakMax = peakHourBuckets.maxOfOrNull { it.minutes } ?: 0
        val peakHourIndex = if (peakMax > 0) peakHourBuckets.indexOfFirst { it.minutes == peakMax } else -1

        // 7-day completed tasks mini bar chart (past 7 days ending today)
        val shortDayFmt = SimpleDateFormat("EEE", Locale.US)
        val weeklyTasksCompleted = List(7) { idx ->
            val offset = idx - 6
            val cal = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, offset) }
            val key = dayFmt.format(cal.time)
            DailyTaskCount(
                dayLabel = shortDayFmt.format(cal.time).take(1),
                dayKey = key,
                completedCount = tasksByDate[key] ?: 0
            )
        }

        // All-time stats & Focus Score (0..100)
        val totalMinutesAllTime = dailyMinutesMap.values.sum()
        val activeDaysAllTime = dailyMinutesMap.count { it.value > 0 }
        val activeLast14 = (0 until 14).count { offset ->
            (dailyMinutesMap[relativeDayKey(-offset)] ?: 0) > 0
        }
        val recent7Min = (0 until 7).sumOf { offset ->
            dailyMinutesMap[relativeDayKey(-offset)] ?: 0
        }
        val goalTarget7 = (dailyGoalMinutes.coerceAtLeast(15) * 7).toFloat()
        val consistencyScore = ((activeLast14 / 14f) * 40f).coerceIn(0f, 40f)
        val volumeScore = ((recent7Min / goalTarget7) * 40f).coerceIn(0f, 40f)
        val streakScore = ((currentStreak / 14f) * 20f).coerceIn(0f, 20f)
        val focusScore = (consistencyScore + volumeScore + streakScore).toInt().coerceIn(0, 100)
        val focusTier = when {
            focusScore >= 85 -> "Elite"
            focusScore >= 65 -> "Locked In"
            focusScore >= 35 -> "Steady"
            else -> "Building"
        }

        // Weekly Report Card snapshots for This Week & Last Week
        val rank = StudyFlowUiState.computeRank(lifetimeXp)
        val thisWeekMinsList = weeklyComparison.map { it.thisWeekMinutes }
        val lastWeekMinsList = weeklyComparison.map { it.lastWeekMinutes }
        val thisWeekSessions = weeklyComparison.sumOf { day ->
            dailySessionsMap[day.thisWeekDayKey] ?: sortedSessions.count { it.dayKey == day.thisWeekDayKey }
        }
        val lastWeekSessions = weeklyComparison.sumOf { day ->
            dailySessionsMap[day.lastWeekDayKey] ?: sortedSessions.count { it.dayKey == day.lastWeekDayKey }
        }

        val thisWeekReport = WeeklyReportData(
            title = "This Week",
            dateRangeLabel = "${shortDateFmt.format(thisWeekKeys.first())} – ${shortDateFmt.format(thisWeekKeys.last())}",
            totalMinutes = thisWeekMinsList.sum(),
            sessionsCount = thisWeekSessions,
            activeDays = thisWeekMinsList.count { it > 0 },
            streakDays = currentStreak,
            level = rank.level,
            rankName = rank.rankName,
            lifetimeXp = lifetimeXp,
            dailyMinutes = thisWeekMinsList
        )
        val lastWeekReport = WeeklyReportData(
            title = "Last Week",
            dateRangeLabel = "${shortDateFmt.format(lastWeekKeys.first())} – ${shortDateFmt.format(lastWeekKeys.last())}",
            totalMinutes = lastWeekMinsList.sum(),
            sessionsCount = lastWeekSessions,
            activeDays = lastWeekMinsList.count { it > 0 },
            streakDays = longestStreak,
            level = rank.level,
            rankName = rank.rankName,
            lifetimeXp = lifetimeXp,
            dailyMinutes = lastWeekMinsList
        )

        // Compute real Best Energy Insight from tagged session history
        val freshSessions = sortedSessions.filter { it.energyLevel == EnergyLevel.FRESH.key }
        val normalSessions = sortedSessions.filter { it.energyLevel == EnergyLevel.NORMAL.key }
        val lowSessions = sortedSessions.filter { it.energyLevel == EnergyLevel.LOW.key }
        val taggedAll = freshSessions + normalSessions + lowSessions
        val freshAvg = if (freshSessions.isNotEmpty()) freshSessions.sumOf { it.durationMinutes } / freshSessions.size else 0
        val normalAvg = if (normalSessions.isNotEmpty()) normalSessions.sumOf { it.durationMinutes } / normalSessions.size else 0
        val lowAvg = if (lowSessions.isNotEmpty()) lowSessions.sumOf { it.durationMinutes } / lowSessions.size else 0
        val energyInsight = if (taggedAll.size >= 2) {
            val avgs = listOfNotNull(
                if (freshAvg > 0) EnergyLevel.FRESH to freshAvg else null,
                if (normalAvg > 0) EnergyLevel.NORMAL to normalAvg else null,
                if (lowAvg > 0) EnergyLevel.LOW to lowAvg else null
            )
            val bestPair = avgs.maxByOrNull { it.second }
            val worstPair = avgs.minByOrNull { it.second }
            val pctLonger = if (bestPair != null && worstPair != null && worstPair.second > 0 && bestPair.first != worstPair.first) {
                (((bestPair.second - worstPair.second) * 100f) / worstPair.second).toInt().coerceIn(0, 300)
            } else {
                0
            }
            val bestGroup = when (bestPair?.first) {
                EnergyLevel.FRESH -> freshSessions
                EnergyLevel.NORMAL -> normalSessions
                EnergyLevel.LOW -> lowSessions
                null -> taggedAll
            }
            val windowCounts = bestGroup.groupingBy { s ->
                when (s.hourOfDay) {
                    in 5..11 -> "morning"
                    in 12..16 -> "afternoon"
                    in 17..21 -> "evening"
                    else -> "night"
                }
            }.eachCount()
            val bestWindow = windowCounts.maxByOrNull { it.value }?.key ?: "morning"
            EnergyInsight(
                hasEnoughData = true,
                bestEnergy = bestPair?.first,
                bestWindow = bestWindow,
                percentLonger = pctLonger,
                freshAvgMin = freshAvg,
                normalAvgMin = normalAvg,
                lowAvgMin = lowAvg,
                totalTaggedSessions = taggedAll.size
            )
        } else {
            EnergyInsight(
                hasEnoughData = false,
                freshAvgMin = freshAvg,
                normalAvgMin = normalAvg,
                lowAvgMin = lowAvg,
                totalTaggedSessions = taggedAll.size
            )
        }

        return InsightsUiState(
            focusScore = focusScore,
            focusTier = focusTier,
            totalMinutesAllTime = totalMinutesAllTime,
            activeDaysAllTime = activeDaysAllTime,
            longestStreakDays = longestStreak,
            streakFreezes = streakFreezes,
            isTodayFrozen = frozenDates.contains(todayKey),
            weeklyComparison = weeklyComparison,
            heatmapDays = heatmapDays,
            subjectSlices = subjectSlices,
            peakHourBuckets = peakHourBuckets,
            peakHourIndex = peakHourIndex,
            weeklyTasksCompleted = weeklyTasksCompleted,
            recentSessions = sortedSessions.take(25),
            thisWeekReport = thisWeekReport,
            lastWeekReport = lastWeekReport,
            energyInsight = energyInsight,
            dailyMinutesByDate = dailyMinutesMap.toMap()
        )
    }

    // --- Step 6: Personalization, Quests, Badges, XP Shop, Language & Reset ---

    fun applyCompleteLook(look: CompleteLookPreset) {
        val palette = PersonalizationCatalog.paletteById(look.paletteId)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    isDarkTheme = palette.isDark,
                    personalization = st.personalization.copy(
                        lookId = look.id,
                        paletteId = look.paletteId,
                        accentId = look.accentId,
                        wallpaperId = look.wallpaperId
                    )
                )
            },
            persist = { json, st ->
                json.put("theme", if (palette.isDark) "dark" else "light")
                writePersonalization(json, st.personalization)
            }
        )
    }

    fun setPalette(paletteId: String) {
        val palette = PersonalizationCatalog.paletteById(paletteId)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    isDarkTheme = palette.isDark,
                    personalization = st.personalization.copy(paletteId = palette.id)
                )
            },
            persist = { json, st ->
                json.put("theme", if (palette.isDark) "dark" else "light")
                writePersonalization(json, st.personalization)
            }
        )
    }

    fun setAccent(accentId: String) {
        val accent = PersonalizationCatalog.accentById(accentId)
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(accentId = accent.id))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setWallpaper(wallpaperId: String) {
        val wp = PersonalizationCatalog.wallpaperById(wallpaperId)
        val nextDark = !wp.isLight
        val currentPalette = PersonalizationCatalog.paletteById(_uiState.value.personalization.paletteId)
        val nextPaletteId = if (currentPalette.isDark == nextDark) {
            currentPalette.id
        } else if (nextDark) {
            "obsidian_pro"
        } else {
            "pearl_white_crimson"
        }
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    isDarkTheme = nextDark,
                    personalization = st.personalization.copy(
                        wallpaperId = wp.id,
                        paletteId = nextPaletteId
                    )
                )
            },
            persist = { json, st ->
                json.put("theme", if (nextDark) "dark" else "light")
                writePersonalization(json, st.personalization)
            }
        )
    }

    fun setLanguage(code: String) {
        val valid = PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.code ?: "en"
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(languageCode = valid))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun markLanguageSelected(code: String) {
        val valid = PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.code ?: "en"
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        languageCode = valid,
                        hasSelectedLanguage = true
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun togglePinTop3Task(taskId: String): Boolean {
        val current = _uiState.value.personalization.pinnedTop3TaskIds
        val isRemoving = current.contains(taskId)
        if (!isRemoving && current.size >= 3) return false
        val next = if (isRemoving) current - taskId else current + taskId
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(pinnedTop3TaskIds = next))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
        return true
    }

    fun setHapticsEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(hapticsEnabled = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun claimQuestXp(questId: String, xpReward: Int): Int {
        val current = _uiState.value
        if (xpReward <= 0 || current.personalization.claimedQuestIds.contains(questId)) return 0
        val todayKey = currentDayKey()
        val storedBonusDate = try {
            val raw = safeGetString(prefs, KEY_STATE_JSON)
            if (!raw.isNullOrBlank()) JSONObject(raw).optString("dailyBonusXpDate", "") else ""
        } catch (_: Throwable) { "" }
        val effectiveBonusToday = if (storedBonusDate == todayKey) current.dailyBonusXp else 0
        val remainingBonus = (current.dailyBonusXpCap - effectiveBonusToday).coerceAtLeast(0)
        val granted = xpReward.coerceAtMost(remainingBonus)
        if (granted <= 0) return 0

        val newLifetime = current.lifetimeXp + granted
        val newSpendable = current.spendableXp + granted
        val newBonus = effectiveBonusToday + granted
        val nextClaimed = current.personalization.claimedQuestIds + questId
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    lifetimeXp = newLifetime,
                    spendableXp = newSpendable,
                    dailyBonusXp = newBonus,
                    personalization = st.personalization.copy(claimedQuestIds = nextClaimed)
                )
            },
            persist = { json, st ->
                json.put("xp", newLifetime)
                json.put("xpBalance", newSpendable)
                json.put("dailyBonusXp", newBonus)
                json.put("dailyBonusXpDate", todayKey)
                writePersonalization(json, st.personalization)
            }
        )
        return granted
    }

    fun claimBadgeXp(badgeId: String, xpReward: Int): Int {
        val current = _uiState.value
        if (xpReward <= 0 || current.personalization.claimedBadgeIds.contains(badgeId)) return 0
        if (!PersonalizationCatalog.isBadgeUnlocked(badgeId, current)) return 0
        val newLifetime = current.lifetimeXp + xpReward
        val newSpendable = current.spendableXp + xpReward
        val nextClaimed = current.personalization.claimedBadgeIds + badgeId
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    lifetimeXp = newLifetime,
                    spendableXp = newSpendable,
                    personalization = st.personalization.copy(claimedBadgeIds = nextClaimed)
                )
            },
            persist = { json, st ->
                json.put("xp", newLifetime)
                json.put("xpBalance", newSpendable)
                writePersonalization(json, st.personalization)
            }
        )
        return xpReward
    }

    /**
     * Equips a skin if unlocked, otherwise purchases with spendableXp and equips it.
     * Returns a user-facing status string ("equipped", "purchased", or "insufficient_xp").
     */
    fun buyOrEquipBuddySkin(skinId: String, costXp: Int): String {
        val skin = PersonalizationCatalog.buddySkinById(skinId)
        val current = _uiState.value
        val alreadyUnlocked = current.personalization.proUnlocked ||
            current.personalization.unlockedSkins.contains(skin.id) ||
            skin.costXp <= 0
        if (!alreadyUnlocked &&
            skin.id == PersonalizationCatalog.NEW_YEAR_2027_THEME_ID &&
            !PersonalizationCatalog.isNewYearSetAvailable(current.personalization)
        ) {
            return "expired"
        }
        if (alreadyUnlocked) {
            updateStateAndPersist(
                transform = { st ->
                    st.copy(
                        personalization = st.personalization.copy(
                            unlockedSkins = st.personalization.unlockedSkins + skin.id,
                            equippedSkinId = skin.id
                        )
                    )
                },
                persist = { json, st -> writePersonalization(json, st.personalization) }
            )
            return "equipped"
        }
        if (current.spendableXp < costXp) {
            return "insufficient_xp"
        }
        val nextBalance = current.spendableXp - costXp
        val nextUnlocked = current.personalization.unlockedSkins + skin.id
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    spendableXp = nextBalance,
                    personalization = st.personalization.copy(
                        unlockedSkins = nextUnlocked,
                        equippedSkinId = skin.id
                    )
                )
            },
            persist = { json, st ->
                json.put("xpBalance", nextBalance)
                writePersonalization(json, st.personalization)
            }
        )
        return "purchased"
    }

    fun purchaseStreakFreeze(costXp: Int = PersonalizationCatalog.STREAK_FREEZE_COST_XP): Boolean {
        val current = _uiState.value
        if (current.spendableXp < costXp) return false
        val nextBalance = current.spendableXp - costXp
        _uiState.update { it.copy(spendableXp = nextBalance) }
        mergeJson { json ->
            val prevFreezes = json.optInt("streakFreezes", 0).coerceAtLeast(0)
            json.put("streakFreezes", prevFreezes + 1)
            json.put("xpBalance", nextBalance)
        }
        refreshInsights()
        return true
    }

    /**
     * Grants +XP from a completed opt-in rewarded ad (default +30 XP, max 3 ads per calendar day, resets 12:00 AM local).
     */
    fun grantRewardedAdXp(amount: Int = XpCalculator.REWARDED_AD_XP): Int {
        if (amount <= 0) return 0
        val current = _uiState.value
        val todayKey = currentDayKey()
        val nowMs = System.currentTimeMillis()

        val rawObj = try {
            val raw = safeGetString(prefs, KEY_STATE_JSON)
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Throwable) { JSONObject() }

        val storedDate = rawObj.optString("adRewardsDate", "")
        val sameDay = storedDate == todayKey
        val effectiveFreezeToday = if (sameDay) current.freezeAdWatchedToday else false
        val watchedToday = if (sameDay) {
            rawObj.optInt("xpAdsWatchedToday", current.xpAdsWatchedToday).coerceAtLeast(0)
        } else {
            0
        }
        if (watchedToday >= StudyFlowUiState.XP_AD_MAX_PER_WINDOW) return 0

        val nextCount = watchedToday + 1
        val nextTimestamps = if (sameDay) {
            (current.xpAdTimestamps + nowMs).sorted().takeLast(StudyFlowUiState.XP_AD_MAX_PER_WINDOW)
        } else {
            listOf(nowMs)
        }
        val granted = amount

        val storedBonusDate = rawObj.optString("dailyBonusXpDate", "")
        val effectiveBonusToday = if (storedBonusDate == todayKey) current.dailyBonusXp else 0
        val nextLifetime = current.lifetimeXp + granted
        val nextBalance = current.spendableXp + granted
        val nextBonus = effectiveBonusToday + granted

        val nextJsonArr = org.json.JSONArray()
        nextTimestamps.forEach { nextJsonArr.put(it) }

        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    lifetimeXp = nextLifetime,
                    spendableXp = nextBalance,
                    dailyBonusXp = nextBonus,
                    xpAdsWatchedToday = nextCount,
                    xpAdTimestamps = nextTimestamps,
                    freezeAdWatchedToday = effectiveFreezeToday
                )
            },
            persist = { json, _ ->
                json.put("xp", nextLifetime)
                json.put("xpBalance", nextBalance)
                json.put("dailyBonusXp", nextBonus)
                json.put("dailyBonusXpDate", todayKey)
                json.put("adRewardsDate", todayKey)
                json.put("xpAdsWatchedToday", nextCount)
                json.put("xpAdTimestamps", nextJsonArr)
                json.put("freezeAdWatchedToday", effectiveFreezeToday)
            }
        )
        refreshInsights()
        return granted
    }

    /**
     * Grants 1 Streak Freeze from a completed opt-in rewarded ad (max 1/day).
     */
    fun grantRewardedStreakFreeze(): Boolean {
        val current = _uiState.value
        val todayKey = currentDayKey()
        val storedDate = try {
            val raw = safeGetString(prefs, KEY_STATE_JSON)
            if (!raw.isNullOrBlank()) JSONObject(raw).optString("adRewardsDate", "") else ""
        } catch (_: Throwable) { "" }
        val sameDay = storedDate == todayKey
        val effectiveXpAdsToday = if (sameDay) current.xpAdsWatchedToday else 0
        val effectiveFreezeToday = if (sameDay) current.freezeAdWatchedToday else false
        if (effectiveFreezeToday) return false

        val nextFreezes = current.insights.streakFreezes + 1
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    xpAdsWatchedToday = effectiveXpAdsToday,
                    freezeAdWatchedToday = true,
                    insights = st.insights.copy(streakFreezes = nextFreezes)
                )
            },
            persist = { json, _ ->
                json.put("streakFreezes", nextFreezes)
                json.put("adRewardsDate", todayKey)
                json.put("xpAdsWatchedToday", effectiveXpAdsToday)
                json.put("freezeAdWatchedToday", true)
            }
        )
        refreshInsights()
        return true
    }

    /**
     * Doubles the XP earned from the active Session Complete summary (called strictly after
     * OnUserEarnedRewardListener fires). Returns bonus XP added.
     */
    fun doubleCompletedSessionXp(): Int {
        val current = _uiState.value
        val summary = current.lastCompletedSession ?: return 0
        if (!summary.counted || summary.doubledXp) return 0
        val baseXp = summary.xpEarned.coerceAtLeast(0)
        val bonus = if (baseXp > 0) baseXp else (summary.minutesCompleted.coerceAtLeast(1))
        val nextLifetime = current.lifetimeXp + bonus
        val nextBalance = current.spendableXp + bonus
        val updatedSummary = summary.copy(xpEarned = summary.xpEarned + bonus, doubledXp = true)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    lifetimeXp = nextLifetime,
                    spendableXp = nextBalance,
                    lastCompletedSession = updatedSummary
                )
            },
            persist = { json, _ ->
                json.put("xp", nextLifetime)
                json.put("xpBalance", nextBalance)
            }
        )
        refreshInsights()
        return bonus
    }

    fun unlockAllLooks() {
        updateStateAndPersist(
            transform = { st ->
                val p = st.personalization
                st.copy(
                    personalization = p.copy(
                        allLooksUnlocked = true,
                        unlockedLooks = p.unlockedLooks +
                            PersonalizationCatalog.COMPLETE_LOOKS.map { it.id } +
                            PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID,
                        unlockedPalettes = p.unlockedPalettes +
                            PersonalizationCatalog.PALETTES.map { it.id },
                        unlockedAccents = p.unlockedAccents +
                            PersonalizationCatalog.ACCENTS.map { it.id },
                        unlockedWallpapers = p.unlockedWallpapers +
                            PersonalizationCatalog.WALLPAPERS.map { it.id },
                        unlockedClockStyles = p.unlockedClockStyles +
                            ClockStyle.entries.map { it.key },
                        unlockedSounds = p.unlockedSounds +
                            AmbientSound.entries.map { it.key },
                        unlockedChimes = p.unlockedChimes +
                            ChimeTone.entries.map { it.key },
                        unlockedSkins = p.unlockedSkins +
                            PersonalizationCatalog.BUDDY_SKINS.map { it.id },
                        unlockedPromoBadges = p.unlockedPromoBadges + "vip_supporter"
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    /**
     * Unlocks an individual Look, Palette, Accent, Wallpaper, or Clock Style using spendable XP,
     * persists it, and immediately applies it.
     */
    fun setBuddyDesign(designId: String) {
        val valid = PersonalizationCatalog.buddyDesignById(designId).id
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(buddyDesignId = valid))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun unlockCustomization(category: String, itemId: String, costXp: Int): String {
        val current = _uiState.value
        val p = current.personalization
        val isNy2027Bundle = category == "look" && itemId == PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID
        val isNy2027Item = isNy2027Bundle ||
            PersonalizationCatalog.isNewYearThemeId(itemId) ||
            itemId == PersonalizationCatalog.NEW_YEAR_2027_ACCENT_ID
        val already = when (category) {
            "look" -> p.proUnlocked || p.unlockedLooks.contains(itemId)
            "palette" -> p.proUnlocked || p.unlockedPalettes.contains(itemId)
            "accent" -> p.proUnlocked || p.unlockedAccents.contains(itemId)
            "wallpaper" -> p.proUnlocked || p.unlockedWallpapers.contains(itemId)
            "clock" -> p.proUnlocked || p.unlockedClockStyles.contains(itemId)
            "sound" -> p.proUnlocked || p.unlockedSounds.contains(itemId)
            "chime" -> p.proUnlocked || p.unlockedChimes.contains(itemId)
            else -> false
        }
        if (!already && isNy2027Item && !PersonalizationCatalog.isNewYearSetAvailable(p)) {
            return "expired"
        }
        if (!already && isNy2027Bundle && !PersonalizationCatalog.newYearRequirementStatus(current).allMet) {
            return "requirements_not_met"
        }
        if (!already && current.spendableXp < costXp) {
            return "insufficient_xp"
        }
        val nextBalance = if (already) current.spendableXp else (current.spendableXp - costXp).coerceAtLeast(0)
        val nextP = when {
            isNy2027Bundle -> p.copy(
                unlockedLooks = p.unlockedLooks + PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID,
                unlockedPalettes = p.unlockedPalettes + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID + PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID,
                unlockedAccents = p.unlockedAccents + PersonalizationCatalog.NEW_YEAR_2027_ACCENT_ID,
                unlockedWallpapers = p.unlockedWallpapers + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID + PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID,
                unlockedClockStyles = p.unlockedClockStyles + PersonalizationCatalog.NEW_YEAR_2027_CLOCK_STYLE_KEY,
                unlockedSkins = p.unlockedSkins + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                equippedSkinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID
            )
            category == "look" -> p.copy(unlockedLooks = p.unlockedLooks + itemId)
            category == "palette" -> p.copy(unlockedPalettes = p.unlockedPalettes + itemId)
            category == "accent" -> p.copy(unlockedAccents = p.unlockedAccents + itemId)
            category == "wallpaper" -> p.copy(unlockedWallpapers = p.unlockedWallpapers + itemId)
            category == "clock" -> p.copy(unlockedClockStyles = p.unlockedClockStyles + itemId)
            category == "sound" -> p.copy(unlockedSounds = p.unlockedSounds + itemId)
            category == "chime" -> p.copy(unlockedChimes = p.unlockedChimes + itemId)
            else -> p
        }
        updateStateAndPersist(
            transform = { st ->
                st.copy(spendableXp = nextBalance, personalization = nextP)
            },
            persist = { json, st ->
                json.put("xpBalance", nextBalance)
                writePersonalization(json, st.personalization)
            }
        )
        when {
            isNy2027Bundle -> {
                PersonalizationCatalog.COMPLETE_LOOKS.firstOrNull { it.id == itemId }?.let { applyCompleteLook(it) }
                ClockStyle.entries.firstOrNull { it.key == PersonalizationCatalog.NEW_YEAR_2027_CLOCK_STYLE_KEY }?.let { setClockStyle(it) }
            }
            category == "look" -> PersonalizationCatalog.COMPLETE_LOOKS.firstOrNull { it.id == itemId }?.let { applyCompleteLook(it) }
            category == "palette" -> setPalette(itemId)
            category == "accent" -> setAccent(itemId)
            category == "wallpaper" -> setWallpaper(itemId)
            category == "clock" -> ClockStyle.entries.firstOrNull { it.key == itemId }?.let { setClockStyle(it) }
            category == "sound" -> AmbientSound.entries.firstOrNull { it.key == itemId }?.let { setAmbientSound(it) }
            category == "chime" -> ChimeTone.entries.firstOrNull { it.key == itemId }?.let { setChimeTone(it) }
        }
        return if (already) "already_unlocked" else "unlocked"
    }

    fun dismissNewYearBanner() {
        if (_uiState.value.personalization.nyBannerDismissed) return
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(nyBannerDismissed = true))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun equipNewYearBundle() {
        val current = _uiState.value
        val p = current.personalization
        if (!PersonalizationCatalog.isNewYearSetUnlocked(p)) return
        val baseLook = PersonalizationCatalog.COMPLETE_LOOKS.firstOrNull {
            it.id == PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID
        } ?: return
        val useLightVariant = !current.isDarkTheme
        val look = if (useLightVariant) {
            baseLook.copy(
                paletteId = PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID,
                wallpaperId = PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID
            )
        } else {
            baseLook
        }
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        unlockedPalettes = st.personalization.unlockedPalettes + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID + PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID,
                        unlockedAccents = st.personalization.unlockedAccents + PersonalizationCatalog.NEW_YEAR_2027_ACCENT_ID,
                        unlockedWallpapers = st.personalization.unlockedWallpapers + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID + PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID,
                        unlockedClockStyles = st.personalization.unlockedClockStyles + PersonalizationCatalog.NEW_YEAR_2027_CLOCK_STYLE_KEY,
                        unlockedSkins = st.personalization.unlockedSkins + PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                        equippedSkinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
        applyCompleteLook(look)
        ClockStyle.entries.firstOrNull { it.key == PersonalizationCatalog.NEW_YEAR_2027_CLOCK_STYLE_KEY }?.let { setClockStyle(it) }
    }

    fun markOnboardingSeen() {
        if (_uiState.value.personalization.hasSeenOnboarding) return
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(hasSeenOnboarding = true))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun markTourCompleted() {
        if (_uiState.value.personalization.tourCompleted) return
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(tourCompleted = true))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun markPermissionsSetupSeen() {
        if (_uiState.value.personalization.permissionsSetupSeen) return
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(permissionsSetupSeen = true))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setFloatingBuddyEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(floatingBuddyEnabled = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setFocusBlockerEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(focusBlockerEnabled = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun completeOnboardingSetup(dailyHours: Int, focusTags: List<String>) {
        val safeHours = dailyHours.coerceIn(1, XpCalculator.MAX_DAILY_GOAL_HOURS).toFloat()
        setPlannerDailyHours(safeHours, persistNow = true)
        val palette = listOf(0xFFE11D48L, 0xFF38BDF8L, 0xFF34D399L, 0xFFF59E0BL, 0xFFA855F7L)
        focusTags.forEachIndexed { idx, tag ->
            val clean = tag.trim()
            if (clean.isNotEmpty() && _uiState.value.subjects.none { it.name.equals(clean, ignoreCase = true) }) {
                addSubject(clean, palette[idx % palette.size])
            }
        }
        markOnboardingSeen()
    }

    private fun generateGuestId(): String =
        "guest_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    /**
     * Wipes all user-specific local storage synchronously and initializes a brand-new, clean Guest state
     * (0 XP, 0 study time, empty tasks/exams/subjects, default theme + 2 free basic sounds/chimes, fresh guestId).
     * Does NOT trigger cloud upload callbacks.
     */
    fun resetToFreshGuestState(keepLanguageAndOnboarding: Boolean = true): String {
        val prevLang = if (keepLanguageAndOnboarding) _uiState.value.personalization.languageCode.ifBlank { "en" } else "en"
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        val freshGuestId = generateGuestId()
        suppressAutoSync = true
        try {
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            lastKnownDayKey = currentDayKey()
            prefs.edit().clear().commit()
            if (notifPrompted) {
                prefs.edit().putBoolean("sf_notif_prompted", true).commit()
            }
            reminderPrefs.edit().clear().commit()
            runCatching { NotificationHelper.syncReminders(appContext, "[]") }

            val cleanPersonalization = PersonalizationState(
                lookId = "look_crimson_pearl",
                paletteId = "pearl_white_crimson",
                accentId = "crimson_rose_coral",
                wallpaperId = "pearl_blush",
                languageCode = prevLang,
                hapticsEnabled = true,
                allLooksUnlocked = false,
                unlockedSkins = setOf("classic"),
                unlockedLooks = emptySet(),
                unlockedPalettes = emptySet(),
                unlockedAccents = emptySet(),
                unlockedWallpapers = emptySet(),
                unlockedClockStyles = emptySet(),
                unlockedSounds = emptySet(),
                unlockedChimes = emptySet(),
                equippedSkinId = "classic",
                buddyDesignId = "classic_bot",
                hasSeenOnboarding = keepLanguageAndOnboarding,
                tourCompleted = keepLanguageAndOnboarding,
                permissionsSetupSeen = keepLanguageAndOnboarding,
                hasSelectedLanguage = keepLanguageAndOnboarding,
                guestId = freshGuestId
            )
            val cleanInsights = buildInsightsSnapshot(
                root = JSONObject(),
                currentStreak = 0,
                lifetimeXp = 0,
                dailyGoalMinutes = 180,
                subjects = emptyList()
            )
            val freshState = StudyFlowUiState(
                activeTab = StudyTab.TIMER,
                isDarkTheme = false,
                todayMinutes = 0,
                sessionsToday = 0,
                dailyGoalMinutes = 180,
                streakDays = 0,
                lifetimeXp = 0,
                dailyXp = 0,
                dailyXpCap = XpCalculator.dailyXpCapForGoal(180),
                dailyBonusXp = 0,
                dailyBonusXpCap = 100,
                spendableXp = 0,
                alertsEnabled = false,
                buddyCollapsed = false,
                buddyBubbleOpen = false,
                buddyVerticalOffsetDp = 0f,
                reminderCount = 0,
                subjects = emptyList(),
                tasks = emptyList(),
                timer = TimerUiState(
                    mode = TimerMode.FOCUS,
                    focusDurationMinutes = 25,
                    breakDurationMinutes = 10,
                    remainingSeconds = 25 * 60,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    isFullscreen = false,
                    clockStyle = ClockStyle.RADIAL_ARC,
                    clockFont = ClockFont.SANS,
                    ambientSound = AmbientSound.OFF,
                    ambientVolume = 0.55f,
                    chimeTone = ChimeTone.SOFT_BELL,
                    autoPomodoroEnabled = false,
                    autoFullscreenOnStart = true,
                    soundMuted = false,
                    selectedSubjectId = null
                ),
                insights = cleanInsights,
                dailyGoalTitle = "Daily Study Goal",
                planner = PlannerUiState(),
                dailyReminder = DailyReminderState(enabled = false),
                sessionHistory = emptyList(),
                personalization = cleanPersonalization,
                cloudAccount = CloudAccountState(
                    isConfigured = _uiState.value.cloudAccount.isConfigured,
                    isSignedIn = false,
                    isBusy = false,
                    lastSyncedAtMs = 0L,
                    syncStatus = CloudSyncStatus.IDLE,
                    statusMessage = "Signed out"
                ),
                leaderboardEntries = emptyList(),
                studyRoom = null,
                incomingNudge = null,
                lastCompletedSession = null,
                welcomeBackPrompt = false,
                xpAdsWatchedToday = 0,
                xpAdTimestamps = emptyList(),
                freezeAdWatchedToday = false,
                dailyPomodoroBonusCount = 0
            )
            _uiState.value = freshState

            val guestRoot = JSONObject().apply {
                put("theme", "light")
                put("dailyGoalMinutes", 180)
                writePersonalization(this, cleanPersonalization)
            }
            prefs.edit().putString(KEY_STATE_JSON, guestRoot.toString()).commit()
        } finally {
            suppressAutoSync = false
        }
        return freshGuestId
    }

    /**
     * Wipes any leftover local/guest/previous-account state synchronously before loading
     * a newly signed-in user's cloud document so accounts never bleed into each other.
     */
    fun resetLocalStateForAccountSwitch() {
        val prevLang = _uiState.value.personalization.languageCode.ifBlank { "en" }
        val prevCloud = _uiState.value.cloudAccount
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        suppressAutoSync = true
        try {
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            lastKnownDayKey = currentDayKey()
            prefs.edit().clear().commit()
            if (notifPrompted) {
                prefs.edit().putBoolean("sf_notif_prompted", true).commit()
            }
            reminderPrefs.edit().clear().commit()
            runCatching { NotificationHelper.syncReminders(appContext, "[]") }

            val cleanPersonalization = PersonalizationState(
                languageCode = prevLang,
                hasSeenOnboarding = true,
                tourCompleted = true,
                permissionsSetupSeen = true,
                hasSelectedLanguage = true,
                guestId = ""
            )
            val cleanInsights = buildInsightsSnapshot(
                root = JSONObject(),
                currentStreak = 0,
                lifetimeXp = 0,
                dailyGoalMinutes = 180,
                subjects = emptyList()
            )
            _uiState.value = StudyFlowUiState(
                activeTab = StudyTab.TIMER,
                insights = cleanInsights,
                personalization = cleanPersonalization,
                cloudAccount = prevCloud
            )
            val root = JSONObject().apply {
                put("theme", "light")
                put("dailyGoalMinutes", 180)
                writePersonalization(this, cleanPersonalization)
            }
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
        } finally {
            suppressAutoSync = false
        }
    }

    fun resetAllAppData() {
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        val freshGuestId = if (_uiState.value.cloudAccount.isSignedIn) "" else generateGuestId()
        suppressAutoSync = true
        try {
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            lastKnownDayKey = currentDayKey()
            prefs.edit().clear().commit()
            if (notifPrompted) {
                prefs.edit().putBoolean("sf_notif_prompted", true).commit()
            }
            reminderPrefs.edit().clear().commit()
            runCatching { NotificationHelper.syncReminders(appContext, "[]") }
            val cleanPersonalization = PersonalizationState(
                hasSeenOnboarding = true,
                tourCompleted = true,
                permissionsSetupSeen = true,
                hasSelectedLanguage = true,
                guestId = freshGuestId
            )
            _uiState.value = loadInitialState().copy(
                cloudAccount = _uiState.value.cloudAccount,
                personalization = cleanPersonalization,
                leaderboardEntries = emptyList(),
                studyRoom = null,
                incomingNudge = null,
                lastCompletedSession = null,
                welcomeBackPrompt = false
            )
            val root = JSONObject().apply {
                writePersonalization(this, cleanPersonalization)
            }
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
        } finally {
            suppressAutoSync = false
        }
        if (_uiState.value.cloudAccount.isSignedIn) {
            onLocalDataMutated?.invoke()
        }
    }

    /** Clears all local prefs and returns cleanly to the first-launch onboarding flow. */
    fun resetForDeletedAccount() {
        suppressAutoSync = true
        try {
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            lastKnownDayKey = currentDayKey()
            prefs.edit().clear().commit()
            reminderPrefs.edit().clear().commit()
            runCatching { NotificationHelper.syncReminders(appContext, "[]") }
            val cleanPersonalization = PersonalizationState(
                hasSeenOnboarding = false,
                tourCompleted = false,
                hasSelectedLanguage = false,
                guestId = generateGuestId()
            )
            _uiState.value = loadInitialState().copy(
                personalization = cleanPersonalization,
                cloudAccount = CloudAccountState(
                    isConfigured = _uiState.value.cloudAccount.isConfigured,
                    isSignedIn = false,
                    isBusy = false,
                    lastSyncedAtMs = 0L,
                    syncStatus = CloudSyncStatus.IDLE,
                    statusMessage = "Account deleted"
                ),
                leaderboardEntries = emptyList(),
                studyRoom = null,
                incomingNudge = null,
                lastCompletedSession = null,
                welcomeBackPrompt = false
            )
            val root = JSONObject().apply {
                writePersonalization(this, cleanPersonalization)
            }
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
        } finally {
            suppressAutoSync = false
        }
    }

    private fun writePersonalization(json: JSONObject, p: PersonalizationState) {
        val pObj = JSONObject().apply {
            put("lookId", p.lookId)
            put("paletteId", p.paletteId)
            put("accentId", p.accentId)
            put("wallpaperId", p.wallpaperId)
            put("languageCode", p.languageCode)
            put("hapticsEnabled", p.hapticsEnabled)
            put("allLooksUnlocked", p.allLooksUnlocked)
            put("proUnlocked", p.proUnlocked)
            put("unlockedSkins", setToJsonArray(p.unlockedSkins))
            put("unlockedLooks", setToJsonArray(p.unlockedLooks))
            put("unlockedPalettes", setToJsonArray(p.unlockedPalettes))
            put("unlockedAccents", setToJsonArray(p.unlockedAccents))
            put("unlockedWallpapers", setToJsonArray(p.unlockedWallpapers))
            put("unlockedClockStyles", setToJsonArray(p.unlockedClockStyles))
            put("unlockedSounds", setToJsonArray(p.unlockedSounds))
            put("unlockedChimes", setToJsonArray(p.unlockedChimes))
            put("equippedSkinId", p.equippedSkinId)
            put("buddyDesignId", p.buddyDesignId)
            put("claimedQuestIds", setToJsonArray(p.claimedQuestIds))
            put("claimedBadgeIds", setToJsonArray(p.claimedBadgeIds))
            put("hasSeenOnboarding", p.hasSeenOnboarding)
            put("tourCompleted", p.tourCompleted)
            put("examWeekMinimalMode", p.examWeekMinimalMode)
            put("username", p.username)
            put("displayName", p.displayName)
            put("gender", p.gender)
            put("studyTrack", p.studyTrack)
            put("profileCompleted", p.profileCompleted)
            put("examTag", p.examTag)
            put("strictSessionsCompleted", p.strictSessionsCompleted)
            put("hasJoinedCircle", p.hasJoinedCircle)
            put("bestGlobalRank", p.bestGlobalRank)
            put("unlockedPromoBadges", setToJsonArray(p.unlockedPromoBadges))
            put("permissionsSetupSeen", p.permissionsSetupSeen)
            put("floatingBuddyEnabled", p.floatingBuddyEnabled)
            put("focusBlockerEnabled", p.focusBlockerEnabled)
            put("hasSelectedLanguage", p.hasSelectedLanguage)
            put("pinnedTop3TaskIds", setToJsonArray(p.pinnedTop3TaskIds))
            put("nyBannerDismissed", p.nyBannerDismissed)
            put("guestId", p.guestId)
        }
        json.put("personalization", pObj)
    }

    fun updateCloudAccountState(account: CloudAccountState) {
        _uiState.update { it.copy(cloudAccount = account) }
    }

    fun exportRawStateJson(): String = prefs.getString(KEY_STATE_JSON, null) ?: "{}"

    /**
     * Applies remote Firestore state JSON into local SharedPreferences and refreshes all UI snapshots.
     * When [strictReplace] is true (sign-in / account switch), completely replaces local state without
     * merging prior account/guest data or pro unlocks.
     */
    fun applyRemoteCloudState(
        remoteJson: String?,
        remoteProUnlocked: Boolean,
        strictReplace: Boolean = false
    ) {
        val localPro = if (strictReplace) false else _uiState.value.personalization.proUnlocked
        val currentCloud = _uiState.value.cloudAccount
        val currentTab = if (strictReplace) StudyTab.TIMER else _uiState.value.activeTab
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        val mergedRoot = try {
            if (!remoteJson.isNullOrBlank()) JSONObject(remoteJson) else null
        } catch (_: Exception) {
            null
        }
        suppressAutoSync = true
        try {
            if (strictReplace) {
                timerAnchorElapsedMs = 0L
                timerAnchorSeconds = 0
                lastKnownDayKey = currentDayKey()
                prefs.edit().clear().commit()
                if (notifPrompted) {
                    prefs.edit().putBoolean("sf_notif_prompted", true).commit()
                }
                reminderPrefs.edit().clear().commit()
                runCatching { NotificationHelper.syncReminders(appContext, "[]") }
            }
            if (mergedRoot != null && mergedRoot.length() > 0) {
                val pObj = mergedRoot.optJSONObject("personalization") ?: JSONObject()
                val effectivePro = if (strictReplace) {
                    remoteProUnlocked || pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
                } else {
                    localPro || remoteProUnlocked || pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
                }
                pObj.put("allLooksUnlocked", effectivePro)
                pObj.put("proUnlocked", effectivePro)
                pObj.put("guestId", "")
                mergedRoot.put("personalization", pObj)
                prefs.edit().putString(KEY_STATE_JSON, mergedRoot.toString()).commit()
                _uiState.value = loadInitialState().copy(
                    activeTab = currentTab,
                    cloudAccount = currentCloud,
                    leaderboardEntries = if (strictReplace) emptyList() else _uiState.value.leaderboardEntries,
                    studyRoom = if (strictReplace) null else _uiState.value.studyRoom,
                    incomingNudge = if (strictReplace) null else _uiState.value.incomingNudge,
                    lastCompletedSession = if (strictReplace) null else _uiState.value.lastCompletedSession,
                    welcomeBackPrompt = if (strictReplace) false else _uiState.value.welcomeBackPrompt
                )
                refreshInsights()
                syncAllReminders()
            } else if (remoteProUnlocked && !localPro) {
                unlockAllLooks()
            }
        } finally {
            suppressAutoSync = false
        }
    }

    /**
     * Restores cloud profile fields (`@username`, displayName, gender, studyTrack, dailyGoalHours)
     * fetched from `users/{uid}/studyflow/profile` right after authentication succeeds.
     */
    fun applyRemoteProfileIfPresent(profile: RemoteProfilePayload?) {
        profile ?: return
        if (profile.username.isBlank() && profile.displayName.isBlank()) return
        val cur = _uiState.value.personalization
        val nextDisplay = profile.displayName.ifBlank { cur.displayName }
        val nextUser = profile.username.ifBlank { cur.username }
        val nextGender = profile.gender.ifBlank { cur.gender }
        val nextTrack = profile.studyTrack.ifBlank { cur.studyTrack }
        val hasValidGoal = profile.dailyGoalHours in 1..XpCalculator.MAX_DAILY_GOAL_HOURS
        val safeHours = profile.dailyGoalHours.coerceIn(1, XpCalculator.MAX_DAILY_GOAL_HOURS)
        val nextGoalMins = safeHours * 60
        suppressAutoSync = true
        try {
            updateStateAndPersist(
                transform = { st ->
                    val effectiveGoalMins = if (hasValidGoal) nextGoalMins else st.dailyGoalMinutes
                    st.copy(
                        dailyGoalMinutes = effectiveGoalMins,
                        dailyXpCap = XpCalculator.dailyXpCapForGoal(effectiveGoalMins),
                        planner = if (hasValidGoal) {
                            st.planner.copy(
                                dailyHoursLimit = safeHours.toFloat(),
                                generatedBlocks = generateAdaptiveStudyBlocks(
                                    dailyHoursLimit = safeHours.toFloat(),
                                    restDays = st.planner.restDays,
                                    targets = st.planner.targets
                                )
                            )
                        } else {
                            st.planner
                        },
                        personalization = st.personalization.copy(
                            displayName = nextDisplay,
                            username = nextUser,
                            gender = nextGender,
                            studyTrack = nextTrack,
                            profileCompleted = profile.profileCompleted || nextUser.isNotBlank()
                        )
                    )
                },
                persist = { json, st ->
                    if (hasValidGoal) {
                        json.put("dailyGoalMinutes", st.dailyGoalMinutes)
                        json.put("plannerDailyHours", safeHours.toDouble())
                    }
                    writePersonalization(json, st.personalization)
                }
            )
            refreshInsights()
            flushSave()
        } finally {
            suppressAutoSync = false
        }
    }

    private fun updateStateAndPersist(
        transform: (StudyFlowUiState) -> StudyFlowUiState,
        persist: (JSONObject, StudyFlowUiState) -> Unit
    ) {
        var updated = _uiState.value
        _uiState.update { current ->
            updated = transform(current)
            updated
        }
        mergeJson { json -> persist(json, updated) }
    }

    /**
     * Synchronously commits the latest state snapshot and active timer epoch markers.
     * Safe to invoke from Activity.onPause() / onStop() so data survives process kills.
     */
    fun flushSave() {
        try {
            val t = _uiState.value.timer
            if (t.isRunning) {
                persistRunningTimerEpoch(t)
            } else if (t.isPaused) {
                persistPausedTimerState(t)
            }
            val raw = safeGetString(prefs, KEY_STATE_JSON)
            if (!raw.isNullOrBlank()) {
                prefs.edit().putString(KEY_STATE_JSON, raw).commit()
            }
        } catch (_: Throwable) {
        }
    }

    fun getPersistedTimerEndEpochMs(): Long = try {
        prefs.getLong(KEY_TIMER_END_EPOCH_MS, 0L)
    } catch (_: Throwable) { 0L }

    fun getPersistedTimerStartEpochMs(): Long = try {
        prefs.getLong(KEY_TIMER_START_EPOCH_MS, 0L)
    } catch (_: Throwable) { 0L }

    private fun persistRunningTimerEpoch(t: TimerUiState) {
        val nowMs = System.currentTimeMillis()
        val totalSeconds = when (t.mode) {
            TimerMode.FOCUS -> t.focusDurationMinutes * 60
            TimerMode.BREAK -> t.breakDurationMinutes * 60
            TimerMode.COUNT_UP -> TimerUiState.MAX_COUNT_UP_MINUTES * 60
        }
        val endEpochMs = if (t.mode == TimerMode.COUNT_UP) 0L else nowMs + (t.remainingSeconds.coerceAtLeast(1) * 1_000L)
        val startEpochMs = if (t.mode == TimerMode.COUNT_UP) nowMs - (t.elapsedSeconds.coerceAtLeast(0) * 1_000L) else nowMs
        try {
            prefs.edit()
                .putBoolean(KEY_TIMER_RUNNING, true)
                .putBoolean(KEY_TIMER_PAUSED, false)
                .putLong(KEY_TIMER_END_EPOCH_MS, endEpochMs)
                .putLong(KEY_TIMER_START_EPOCH_MS, startEpochMs)
                .putInt(KEY_TIMER_TOTAL_SECONDS, totalSeconds)
                .putInt(KEY_TIMER_REMAINING_SECONDS, t.remainingSeconds.coerceAtLeast(0))
                .putInt(KEY_TIMER_ELAPSED_SECONDS, t.elapsedSeconds.coerceAtLeast(0))
                .putString(KEY_TIMER_MODE, t.mode.key)
                .putString(KEY_TIMER_TASK_ID, t.selectedTaskId.orEmpty())
                .putString(KEY_TIMER_TASK_TITLE, t.selectedTaskTitle.orEmpty())
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun persistPausedTimerState(t: TimerUiState) {
        val totalSeconds = when (t.mode) {
            TimerMode.FOCUS -> t.focusDurationMinutes * 60
            TimerMode.BREAK -> t.breakDurationMinutes * 60
            TimerMode.COUNT_UP -> TimerUiState.MAX_COUNT_UP_MINUTES * 60
        }
        try {
            prefs.edit()
                .putBoolean(KEY_TIMER_RUNNING, false)
                .putBoolean(KEY_TIMER_PAUSED, true)
                .putLong(KEY_TIMER_END_EPOCH_MS, 0L)
                .putLong(KEY_TIMER_START_EPOCH_MS, 0L)
                .putInt(KEY_TIMER_TOTAL_SECONDS, totalSeconds)
                .putInt(KEY_TIMER_REMAINING_SECONDS, t.remainingSeconds.coerceAtLeast(0))
                .putInt(KEY_TIMER_ELAPSED_SECONDS, t.elapsedSeconds.coerceAtLeast(0))
                .putString(KEY_TIMER_MODE, t.mode.key)
                .putString(KEY_TIMER_TASK_ID, t.selectedTaskId.orEmpty())
                .putString(KEY_TIMER_TASK_TITLE, t.selectedTaskTitle.orEmpty())
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun clearPersistedTimerState() {
        try {
            prefs.edit()
                .putBoolean(KEY_TIMER_RUNNING, false)
                .putBoolean(KEY_TIMER_PAUSED, false)
                .remove(KEY_TIMER_END_EPOCH_MS)
                .remove(KEY_TIMER_START_EPOCH_MS)
                .remove(KEY_TIMER_TOTAL_SECONDS)
                .remove(KEY_TIMER_REMAINING_SECONDS)
                .remove(KEY_TIMER_ELAPSED_SECONDS)
                .remove(KEY_TIMER_MODE)
                .remove(KEY_TIMER_TASK_ID)
                .remove(KEY_TIMER_TASK_TITLE)
                .commit()
        } catch (_: Throwable) {
        }
    }

    /**
     * Reconciles active/paused timer state against wall-clock epoch time after app reopen or resume.
     * Returns true if a running session completed while the app was closed/minimized and was auto-saved.
     */
    fun reconcileTimerFromClock(): Boolean {
        val wasRunning = try { prefs.getBoolean(KEY_TIMER_RUNNING, false) } catch (_: Throwable) { false }
        val wasPaused = try { prefs.getBoolean(KEY_TIMER_PAUSED, false) } catch (_: Throwable) { false }
        if (!wasRunning && !wasPaused) return false

        val modeKey = safeGetString(prefs, KEY_TIMER_MODE).orEmpty()
        val mode = TimerMode.entries.firstOrNull { it.key == modeKey } ?: TimerMode.FOCUS
        val totalSeconds = try { prefs.getInt(KEY_TIMER_TOTAL_SECONDS, 25 * 60) } catch (_: Throwable) { 25 * 60 }
        val savedTaskId = safeGetString(prefs, KEY_TIMER_TASK_ID)?.takeIf { it.isNotBlank() }
        val savedTaskTitle = safeGetString(prefs, KEY_TIMER_TASK_TITLE)?.takeIf { it.isNotBlank() }

        if (wasPaused) {
            val savedRem = try { prefs.getInt(KEY_TIMER_REMAINING_SECONDS, totalSeconds) } catch (_: Throwable) { totalSeconds }
            val savedElapsed = try { prefs.getInt(KEY_TIMER_ELAPSED_SECONDS, 0) } catch (_: Throwable) { 0 }
            _uiState.update { st ->
                if (st.timer.isRunning) return@update st
                st.copy(
                    timer = st.timer.copy(
                        mode = mode,
                        remainingSeconds = savedRem.coerceAtLeast(0),
                        elapsedSeconds = savedElapsed.coerceAtLeast(0),
                        isRunning = false,
                        isPaused = true,
                        selectedTaskId = savedTaskId ?: st.timer.selectedTaskId,
                        selectedTaskTitle = savedTaskTitle ?: st.timer.selectedTaskTitle
                    )
                )
            }
            return false
        }

        val nowMs = System.currentTimeMillis()
        if (mode == TimerMode.COUNT_UP) {
            val startEpochMs = try { prefs.getLong(KEY_TIMER_START_EPOCH_MS, 0L) } catch (_: Throwable) { 0L }
            if (startEpochMs <= 0L) return false
            val maxSec = TimerUiState.MAX_COUNT_UP_MINUTES * 60
            val elapsedSec = ((nowMs - startEpochMs) / 1000L).toInt().coerceAtLeast(0)
            if (elapsedSec >= maxSec) {
                _uiState.update { st ->
                    st.copy(
                        timer = st.timer.copy(
                            mode = TimerMode.COUNT_UP,
                            elapsedSeconds = maxSec,
                            isRunning = false,
                            isPaused = false,
                            selectedTaskId = savedTaskId ?: st.timer.selectedTaskId,
                            selectedTaskTitle = savedTaskTitle ?: st.timer.selectedTaskTitle
                        )
                    )
                }
                completeCurrentSession(TimerUiState.MAX_COUNT_UP_MINUTES, completedNormally = true)
                return true
            }
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = elapsedSec
            _uiState.update { st ->
                st.copy(
                    timer = st.timer.copy(
                        mode = TimerMode.COUNT_UP,
                        elapsedSeconds = elapsedSec,
                        isRunning = true,
                        isPaused = false,
                        isFullscreen = true,
                        selectedTaskId = savedTaskId ?: st.timer.selectedTaskId,
                        selectedTaskTitle = savedTaskTitle ?: st.timer.selectedTaskTitle
                    )
                )
            }
            return false
        } else {
            val endEpochMs = try { prefs.getLong(KEY_TIMER_END_EPOCH_MS, 0L) } catch (_: Throwable) { 0L }
            if (endEpochMs <= 0L) return false
            val remainingSec = ((endEpochMs - nowMs) / 1000L).toInt()
            val targetMins = (totalSeconds / 60).coerceAtLeast(1)
            if (remainingSec <= 0) {
                _uiState.update { st ->
                    st.copy(
                        timer = st.timer.copy(
                            mode = mode,
                            focusDurationMinutes = if (mode == TimerMode.FOCUS) targetMins.coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES) else st.timer.focusDurationMinutes,
                            breakDurationMinutes = if (mode == TimerMode.BREAK) targetMins.coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES) else st.timer.breakDurationMinutes,
                            remainingSeconds = 0,
                            isRunning = false,
                            isPaused = false,
                            selectedTaskId = savedTaskId ?: st.timer.selectedTaskId,
                            selectedTaskTitle = savedTaskTitle ?: st.timer.selectedTaskTitle
                        )
                    )
                }
                completeCurrentSession(targetMins, completedNormally = true)
                return true
            }
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = remainingSec
            _uiState.update { st ->
                st.copy(
                    timer = st.timer.copy(
                        mode = mode,
                        focusDurationMinutes = if (mode == TimerMode.FOCUS) targetMins.coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES) else st.timer.focusDurationMinutes,
                        breakDurationMinutes = if (mode == TimerMode.BREAK) targetMins.coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES) else st.timer.breakDurationMinutes,
                        remainingSeconds = remainingSec,
                        isRunning = true,
                        isPaused = false,
                        isFullscreen = true,
                        selectedTaskId = savedTaskId ?: st.timer.selectedTaskId,
                        selectedTaskTitle = savedTaskTitle ?: st.timer.selectedTaskTitle
                    )
                )
            }
            return false
        }
    }

    private fun mergeJson(mutator: (JSONObject) -> Unit) {
        val raw = safeGetString(prefs, KEY_STATE_JSON)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Throwable) {
            JSONObject()
        }
        try {
            mutator(root)
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
        } catch (_: Throwable) {
        }
        if (!suppressAutoSync) {
            onLocalDataMutated?.invoke()
        }
    }

    private fun currentDayKey(): String = formatLocalDayKey(Calendar.getInstance())

    private fun relativeDayKey(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return formatLocalDayKey(cal)
    }

    private fun formatLocalDayKey(cal: Calendar): String {
        val y = cal.get(Calendar.YEAR)
        val m = cal.get(Calendar.MONTH) + 1
        val d = cal.get(Calendar.DAY_OF_MONTH)
        return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
    }

    companion object {
        const val PREFS_NAME = "studyflow_prefs"
        const val KEY_STATE_JSON = "studyflow_step6_v1"
        private const val KEY_TIMER_RUNNING = "timer_running"
        private const val KEY_TIMER_PAUSED = "timer_paused"
        private const val KEY_TIMER_END_EPOCH_MS = "timer_end_epoch_ms"
        private const val KEY_TIMER_START_EPOCH_MS = "timer_start_epoch_ms"
        private const val KEY_TIMER_TOTAL_SECONDS = "timer_total_seconds"
        private const val KEY_TIMER_REMAINING_SECONDS = "timer_remaining_seconds"
        private const val KEY_TIMER_ELAPSED_SECONDS = "timer_elapsed_seconds"
        private const val KEY_TIMER_MODE = "timer_mode"
        private const val KEY_TIMER_TASK_ID = "timer_task_id"
        private const val KEY_TIMER_TASK_TITLE = "timer_task_title"
        private const val REMINDER_PREFS_NAME = "studyflow_reminders_prefs"
        private const val KEY_REMINDERS_JSON = "reminders_json"
        private const val MAX_SESSION_HISTORY = 200

        const val MIN_BUDDY_OFFSET_DP = -280f
        const val MAX_BUDDY_OFFSET_DP = 0f
    }
}
