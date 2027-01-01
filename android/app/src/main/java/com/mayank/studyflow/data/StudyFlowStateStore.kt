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
    private val flagsPrefs = appContext.getSharedPreferences(APP_FLAGS_PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<StudyFlowUiState> = _uiState.asStateFlow()

    private val _dailyGoalMinutes = MutableStateFlow(_uiState.value.dailyGoalMinutes)
    val dailyGoalMinutes: StateFlow<Int> = _dailyGoalMinutes.asStateFlow()

    private var timerAnchorElapsedMs: Long = 0L
    private var timerAnchorSeconds: Int = 0
    private var lastKnownDayKey: String = currentDayKey()
    private var suppressAutoSync: Boolean = false

    /** Optional listener fired after local persistent mutations so cloud sync can auto-push. */
    var onLocalDataMutated: (() -> Unit)? = null

    /** Optional listener fired whenever the user explicitly updates their daily study target. */
    var onDailyTargetChanged: ((Float, Long) -> Unit)? = null

    /** Optional listener fired whenever Streak Shield count changes so Firestore users/{uid} stays synced. */
    var onStreakShieldsChanged: ((Int, Long) -> Unit)? = null
    var onRecoveryBalanceChanged: ((Int, Int, Long) -> Unit)? = null

    /** Optional listener fired immediately after permanent purchases/unlocks so Firestore users/{uid} merges them right away. */
    var onEntitlementsChanged: (() -> Unit)? = null

    fun hasSavedDailyTarget(): Boolean = try {
        prefs.getBoolean(KEY_HAS_SAVED_DAILY_TARGET, false) ||
            prefs.contains(KEY_DAILY_GOAL_MINUTES) ||
            prefs.contains(KEY_DAILY_TARGET_HOURS) ||
            flagsPrefs.getBoolean(KEY_HAS_SAVED_DAILY_TARGET, false) ||
            flagsPrefs.contains(KEY_DAILY_GOAL_MINUTES) ||
            flagsPrefs.contains(KEY_DAILY_TARGET_HOURS)
    } catch (_: Throwable) {
        false
    }

    fun getDailyTargetUpdatedAtMs(): Long = try {
        maxOf(
            prefs.getLong(KEY_DAILY_TARGET_UPDATED_AT_MS, 0L),
            flagsPrefs.getLong(KEY_DAILY_TARGET_UPDATED_AT_MS, 0L)
        )
    } catch (_: Throwable) {
        0L
    }

    private fun readSavedDailyTargetHours(root: JSONObject): Pair<Float, Boolean> {
        // 1. Authoritative dedicated SharedPreferences Int key (written synchronously with commit() to both prefs & flagsPrefs)
        val prefsMins = runCatching { if (prefs.contains(KEY_DAILY_GOAL_MINUTES)) prefs.getInt(KEY_DAILY_GOAL_MINUTES, -1) else -1 }.getOrDefault(-1)
        val flagsMins = runCatching { if (flagsPrefs.contains(KEY_DAILY_GOAL_MINUTES)) flagsPrefs.getInt(KEY_DAILY_GOAL_MINUTES, -1) else -1 }.getOrDefault(-1)
        val prefsUpdatedAt = runCatching { prefs.getLong(KEY_DAILY_TARGET_UPDATED_AT_MS, 0L) }.getOrDefault(0L)
        val flagsUpdatedAt = runCatching { flagsPrefs.getLong(KEY_DAILY_TARGET_UPDATED_AT_MS, 0L) }.getOrDefault(0L)
        val bestMins = when {
            prefsMins in 60..XpCalculator.MAX_DAILY_GOAL_MINUTES && flagsMins in 60..XpCalculator.MAX_DAILY_GOAL_MINUTES ->
                if (flagsUpdatedAt > prefsUpdatedAt) flagsMins else prefsMins
            prefsMins in 60..XpCalculator.MAX_DAILY_GOAL_MINUTES -> prefsMins
            flagsMins in 60..XpCalculator.MAX_DAILY_GOAL_MINUTES -> flagsMins
            else -> -1
        }
        if (bestMins in 60..XpCalculator.MAX_DAILY_GOAL_MINUTES) {
            val snapped = (Math.round((bestMins / 60f) * 2f) / 2f)
                .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            return snapped to true
        }
        // 2. Seamless upgrade from legacy Float key
        val prefsFloat = runCatching { if (prefs.contains(KEY_DAILY_TARGET_HOURS)) prefs.getFloat(KEY_DAILY_TARGET_HOURS, -1f) else -1f }.getOrDefault(-1f)
        val flagsFloat = runCatching { if (flagsPrefs.contains(KEY_DAILY_TARGET_HOURS)) flagsPrefs.getFloat(KEY_DAILY_TARGET_HOURS, -1f) else -1f }.getOrDefault(-1f)
        val savedFloat = when {
            prefsFloat in 1f..XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat() -> prefsFloat
            flagsFloat in 1f..XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat() -> flagsFloat
            else -> -1f
        }
        if (savedFloat in 1f..XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat()) {
            val snapped = (Math.round(savedFloat * 2f) / 2f)
                .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            persistDailyTargetPrefsOnly(snapped, getDailyTargetUpdatedAtMs())
            return snapped to true
        }
        // 3. Fallback to persisted JSON snapshot (never invent a fake "now" timestamp so real cloud values win)
        val jsonTs = root.optLong("dailyTargetUpdatedAtMs", 0L).coerceAtLeast(0L)
        if (root.has("plannerDailyHours")) {
            val fromJson = root.optDouble("plannerDailyHours", DEFAULT_DAILY_TARGET_HOURS.toDouble())
                .toFloat()
                .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            val snapped = (Math.round(fromJson * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            persistDailyTargetPrefsOnly(snapped, jsonTs)
            return snapped to true
        }
        if (root.has("dailyGoalMinutes")) {
            val fromMins = (root.optInt("dailyGoalMinutes", DEFAULT_DAILY_GOAL_MINUTES) / 60f)
                .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            val snapped = (Math.round(fromMins * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
            persistDailyTargetPrefsOnly(snapped, jsonTs)
            return snapped to true
        }
        // 4. First-ever launch only: default to 4 hours
        return DEFAULT_DAILY_TARGET_HOURS to false
    }

    private fun persistDailyTargetPrefsOnly(hours: Float, updatedAtMs: Long) {
        val snapped = (Math.round(hours * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        val goalMins = Math.round(snapped * 60f).coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val safeTs = updatedAtMs.coerceAtLeast(0L)
        try {
            prefs.edit()
                .putInt(KEY_DAILY_GOAL_MINUTES, goalMins)
                .putFloat(KEY_DAILY_TARGET_HOURS, snapped)
                .putLong(KEY_DAILY_TARGET_UPDATED_AT_MS, safeTs)
                .putBoolean(KEY_HAS_SAVED_DAILY_TARGET, true)
                .commit()
        } catch (_: Throwable) {
        }
        try {
            flagsPrefs.edit()
                .putInt(KEY_DAILY_GOAL_MINUTES, goalMins)
                .putFloat(KEY_DAILY_TARGET_HOURS, snapped)
                .putLong(KEY_DAILY_TARGET_UPDATED_AT_MS, safeTs)
                .putBoolean(KEY_HAS_SAVED_DAILY_TARGET, true)
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun clearDailyTargetFlags() {
        try {
            flagsPrefs.edit()
                .remove(KEY_DAILY_GOAL_MINUTES)
                .remove(KEY_DAILY_TARGET_HOURS)
                .remove(KEY_DAILY_TARGET_UPDATED_AT_MS)
                .remove(KEY_HAS_SAVED_DAILY_TARGET)
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun safeGetString(store: android.content.SharedPreferences, key: String): String? {
        return try {
            store.getString(key, null)
        } catch (_: ClassCastException) {
            try {
                store.edit().remove(key).commit()
            } catch (_: Throwable) {
            }
            null
        } catch (t: Throwable) {
            android.util.Log.e("StudyFlowStateStore", "safeGetString failed for $key", t)
            null
        }
    }

    private fun hasCompletedLanguageSelectionFlag(): Boolean = try {
        flagsPrefs.getBoolean(KEY_HAS_COMPLETED_LANGUAGE_SELECTION, false)
    } catch (_: Throwable) {
        false
    }

    private fun getSavedLanguageCodeFlag(): String? = try {
        flagsPrefs.getString(KEY_SELECTED_LANGUAGE_CODE, null)
            ?.trim()
            ?.takeIf { code -> PersonalizationCatalog.LANGUAGES.any { it.code == code } }
    } catch (_: Throwable) {
        null
    }

    private fun persistLanguageSelectionFlag(code: String, completed: Boolean) {
        val valid = PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.code ?: "en"
        try {
            val editor = flagsPrefs.edit().putString(KEY_SELECTED_LANGUAGE_CODE, valid)
            if (completed) {
                editor.putBoolean(KEY_HAS_COMPLETED_LANGUAGE_SELECTION, true)
            }
            editor.commit()
        } catch (_: Throwable) {
        }
    }

    private fun hasSavedThemeFlag(): Boolean = try {
        flagsPrefs.getBoolean(KEY_HAS_SAVED_THEME, false)
    } catch (_: Throwable) {
        false
    }

    private fun getSavedThemeUpdatedAtMs(): Long = try {
        flagsPrefs.getLong(KEY_THEME_UPDATED_AT_MS, 0L)
    } catch (_: Throwable) {
        0L
    }

    private fun persistThemeFlags(
        isDark: Boolean,
        lookId: String,
        paletteId: String,
        accentId: String,
        wallpaperId: String,
        updatedAtMs: Long
    ) {
        try {
            flagsPrefs.edit()
                .putBoolean(KEY_HAS_SAVED_THEME, true)
                .putBoolean(KEY_THEME_IS_DARK, isDark)
                .putString(KEY_THEME_LOOK_ID, lookId)
                .putString(KEY_THEME_PALETTE_ID, paletteId)
                .putString(KEY_THEME_ACCENT_ID, accentId)
                .putString(KEY_THEME_WALLPAPER_ID, wallpaperId)
                .putLong(KEY_THEME_UPDATED_AT_MS, updatedAtMs)
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun clearThemeFlags() {
        try {
            flagsPrefs.edit()
                .remove(KEY_HAS_SAVED_THEME)
                .remove(KEY_THEME_IS_DARK)
                .remove(KEY_THEME_LOOK_ID)
                .remove(KEY_THEME_PALETTE_ID)
                .remove(KEY_THEME_ACCENT_ID)
                .remove(KEY_THEME_WALLPAPER_ID)
                .remove(KEY_THEME_UPDATED_AT_MS)
                .commit()
        } catch (_: Throwable) {
        }
    }

    private fun loadInitialState(): StudyFlowUiState = try {
        loadInitialStateUnsafe()
    } catch (t: Throwable) {
        android.util.Log.e("StudyFlowStateStore", "loadInitialState failed; using safe fallback", t)
        val fallbackHasLang = hasCompletedLanguageSelectionFlag()
        val fallbackLang = getSavedLanguageCodeFlag() ?: "en"
        val (fallbackHours, _) = readSavedDailyTargetHours(JSONObject())
        val fallbackGoalMins = Math.round(fallbackHours * 60f)
            .coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val fallbackDark = if (hasSavedThemeFlag()) {
            runCatching { flagsPrefs.getBoolean(KEY_THEME_IS_DARK, false) }.getOrDefault(false)
        } else {
            false
        }
        val fallbackPalette = if (hasSavedThemeFlag()) {
            runCatching { flagsPrefs.getString(KEY_THEME_PALETTE_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
        } else null
        val fallbackWallpaper = if (hasSavedThemeFlag()) {
            runCatching { flagsPrefs.getString(KEY_THEME_WALLPAPER_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
        } else null
        val fallbackAccent = if (hasSavedThemeFlag()) {
            runCatching { flagsPrefs.getString(KEY_THEME_ACCENT_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
        } else null
        val fallbackLook = if (hasSavedThemeFlag()) {
            runCatching { flagsPrefs.getString(KEY_THEME_LOOK_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
        } else null
        StudyFlowUiState(
            isDarkTheme = fallbackDark,
            dailyGoalMinutes = fallbackGoalMins,
            dailyXpCap = XpCalculator.dailyXpCapForGoal(fallbackGoalMins),
            planner = PlannerUiState(dailyHoursLimit = fallbackHours),
            personalization = PersonalizationState(
                lookId = fallbackLook ?: if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_LOOK_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_LOOK_ID,
                paletteId = fallbackPalette ?: if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID,
                accentId = fallbackAccent ?: PersonalizationCatalog.ROYAL_OWL_ACCENT_ID,
                wallpaperId = fallbackWallpaper ?: if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID,
                languageCode = fallbackLang,
                hasSelectedLanguage = fallbackHasLang
            )
        )
    }

    private fun loadInitialStateUnsafe(): StudyFlowUiState {
        val raw = safeGetString(prefs, KEY_STATE_JSON)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Throwable) {
            JSONObject()
        }

        val todayKey = currentDayKey()
        val todayMinutes = readTodayMinutes(root, todayKey)
        val sessionsToday = readTodaySessions(root, todayKey)
        val (plannerDailyHours, _) = readSavedDailyTargetHours(root)
        val dailyGoalMinutes = (plannerDailyHours * 60f).toInt()
            .coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val flagHasTheme = hasSavedThemeFlag()
        val flagThemeUpdatedAt = getSavedThemeUpdatedAtMs()
        val rootThemeUpdatedAt = root.optLong("themeUpdatedAtMs", 0L)
        val rawPersObj = root.optJSONObject("personalization")
        val rawPaletteIdInRoot = rawPersObj?.optString("paletteId", "").orEmpty()
        val rawWallpaperIdInRoot = rawPersObj?.optString("wallpaperId", "").orEmpty()
        val hasExplicitTheme = root.has("theme") && root.optString("theme", "").isNotBlank()
        val isDarkFromRoot = when {
            hasExplicitTheme -> root.optString("theme", "light").lowercase(Locale.ROOT) == "dark"
            rawPaletteIdInRoot.isNotBlank() -> PersonalizationCatalog.paletteById(rawPaletteIdInRoot).isDark
            rawWallpaperIdInRoot.isNotBlank() -> !PersonalizationCatalog.wallpaperById(rawWallpaperIdInRoot).isLight
            else -> false
        }
        val useFlagTheme = flagHasTheme && flagThemeUpdatedAt >= rootThemeUpdatedAt
        val isDark = if (useFlagTheme) {
            runCatching { flagsPrefs.getBoolean(KEY_THEME_IS_DARK, isDarkFromRoot) }.getOrDefault(isDarkFromRoot)
        } else {
            isDarkFromRoot
        }
        val rawStreakDays = root.optInt("streak", root.optInt("streakDays", 0)).coerceAtLeast(0)
        val (streakDays, streakShieldNotice) = maybeAutoConsumeStreakShield(root, todayKey, rawStreakDays)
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
        val continuousMode = root.optBoolean("continuousMode", false)
        val autoFullscreenOnStart = root.optBoolean("autoFullscreenOnStart", true)
        val soundMuted = root.optBoolean("soundMuted", false)
        val strictModeEnabled = root.optBoolean("strictModeEnabled", false)
        val selectedSubjectId = root.optString("selectedSubjectId", "").ifBlank { null }

        val subjects = readSubjects(root)
        val tasks = readTasks(root)
        val reminderCount = readReminderCount()

        val dailyGoalTitle = root.optString("dailyGoalTitle", "Daily Study Goal").ifBlank { "Daily Study Goal" }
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
        val baseLookId = if (useFlagTheme) {
            runCatching { flagsPrefs.getString(KEY_THEME_LOOK_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: personalization.lookId
        } else {
            personalization.lookId
        }
        val basePaletteId = if (useFlagTheme) {
            runCatching { flagsPrefs.getString(KEY_THEME_PALETTE_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: personalization.paletteId
        } else {
            personalization.paletteId
        }
        val baseAccentId = if (useFlagTheme) {
            runCatching { flagsPrefs.getString(KEY_THEME_ACCENT_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: personalization.accentId
        } else {
            personalization.accentId
        }
        val baseWallpaperId = if (useFlagTheme) {
            runCatching { flagsPrefs.getString(KEY_THEME_WALLPAPER_ID, null) }.getOrNull()?.takeIf { it.isNotBlank() }
                ?: personalization.wallpaperId
        } else {
            personalization.wallpaperId
        }
        val resolvedPalette = PersonalizationCatalog.paletteById(basePaletteId)
        val resolvedWallpaper = PersonalizationCatalog.wallpaperById(baseWallpaperId)
        val effectiveIsDark = isDark
        val safePaletteId = if (resolvedPalette.isDark == effectiveIsDark) {
            resolvedPalette.id
        } else if (effectiveIsDark) {
            PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID
        } else {
            PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        }
        val safeWallpaperId = if (resolvedWallpaper.isLight == effectiveIsDark) {
            if (effectiveIsDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        } else {
            resolvedWallpaper.id
        }
        val syncedPersonalization = personalization.copy(
            lookId = baseLookId,
            paletteId = safePaletteId,
            accentId = baseAccentId,
            wallpaperId = safeWallpaperId
        )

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
            streakShieldNotice = streakShieldNotice,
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
                continuousModeEnabled = continuousMode,
                autoFullscreenOnStart = autoFullscreenOnStart,
                soundMuted = soundMuted,
                strictModeEnabled = strictModeEnabled,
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
        val defaultPalette = if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        val defaultLook = if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_LOOK_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_LOOK_ID
        val defaultWallpaper = if (fallbackDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        val pObj = root.optJSONObject("personalization") ?: JSONObject()
        val rawLookId = pObj.optString("lookId", defaultLook).ifBlank { defaultLook }
        val rawPaletteId = pObj.optString("paletteId", defaultPalette).ifBlank { defaultPalette }
        val rawAccentId = pObj.optString("accentId", PersonalizationCatalog.ROYAL_OWL_ACCENT_ID).ifBlank { PersonalizationCatalog.ROYAL_OWL_ACCENT_ID }
        val rawWallpaperId = pObj.optString("wallpaperId", defaultWallpaper).ifBlank { defaultWallpaper }
        val flagLangCode = getSavedLanguageCodeFlag()
        val rawLangCode = pObj.optString("languageCode", "").trim()
        val languageCode = when {
            rawLangCode.isNotBlank() && PersonalizationCatalog.LANGUAGES.any { it.code == rawLangCode } -> rawLangCode
            !flagLangCode.isNullOrBlank() -> flagLangCode
            else -> "en"
        }
        val hapticsEnabled = pObj.optBoolean("hapticsEnabled", true)
        val allLooksUnlocked = pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
        val hasSeenOnboarding = pObj.optBoolean("hasSeenOnboarding", false)
        val examWeekMinimalMode = pObj.optBoolean("examWeekMinimalMode", false)
        val username = pObj.optString("username", "").trim()
        val tourCompleted = runCatching { flagsPrefs.getBoolean(KEY_TOUR_COMPLETED, false) }.getOrDefault(false) ||
            pObj.optBoolean("tourCompleted", false) ||
            (hasSeenOnboarding && (username.isNotBlank() || root.optInt("xp", 0) > 0))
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
        val flagHasSelectedLang = hasCompletedLanguageSelectionFlag()
        val jsonHasSelectedLang = pObj.optBoolean("hasSelectedLanguage", hasSeenOnboarding)
        val hasSelectedLanguage = flagHasSelectedLang || jsonHasSelectedLang || hasSeenOnboarding || username.isNotBlank()
        if (!flagHasSelectedLang && hasSelectedLanguage) {
            persistLanguageSelectionFlag(languageCode, completed = true)
        } else if (flagLangCode.isNullOrBlank() && rawLangCode.isNotBlank() && hasSelectedLanguage) {
            persistLanguageSelectionFlag(languageCode, completed = true)
        }
        val pinnedTop3TaskIds = readStringSet(pObj, "pinnedTop3TaskIds")
        val nyBannerDismissed = pObj.optBoolean("nyBannerDismissed", false)
        val guestId = pObj.optString("guestId", "").trim()
        val pinnedExamId = pObj.optString("pinnedExamId", "").trim().ifBlank { null }
        val todayKeyForAnchor = currentDayKey()
        val rawAnchorDayKey = pObj.optString("anchorTaskDayKey", "").trim().ifBlank { null }
        val anchorActiveToday = rawAnchorDayKey == todayKeyForAnchor
        val anchorTaskId = if (anchorActiveToday) pObj.optString("anchorTaskId", "").trim().ifBlank { null } else null
        val anchorTaskTitle = if (anchorActiveToday) pObj.optString("anchorTaskTitle", "").trim().ifBlank { null } else null
        val anchorTaskDayKey = if (anchorActiveToday) rawAnchorDayKey else null
        val anchorTaskCompleted = if (anchorActiveToday) pObj.optBoolean("anchorTaskCompleted", false) else false
        val dynamicSkyTintEnabled = pObj.optBoolean("dynamicSkyTintEnabled", false)
        val ambientParticlesEnabled = pObj.optBoolean("ambientParticlesEnabled", true)
        val recoveryBalanceMinutes = pObj.optInt("recoveryBalanceMinutes", 0).coerceIn(0, 600)
        val recoveryLastEvaluatedDayKey = pObj.optString("recoveryLastEvaluatedDayKey", "").trim()
        val recoveryClearedWeekendKey = pObj.optString("recoveryClearedWeekendKey", "").trim()
        val comebackBadgeEarnedCount = pObj.optInt("comebackBadgeEarnedCount", 0).coerceAtLeast(0)
        val unlockedSkins = readStringSet(pObj, "unlockedSkins").toMutableSet().apply { add("classic") }
        val unlockedLooks = readStringSet(pObj, "unlockedLooks")
        val unlockedPalettes = readStringSet(pObj, "unlockedPalettes")
        val unlockedAccents = readStringSet(pObj, "unlockedAccents")
        val unlockedWallpapers = readStringSet(pObj, "unlockedWallpapers")
        val unlockedClockStyles = readStringSet(pObj, "unlockedClockStyles")
        val unlockedSounds = readStringSet(pObj, "unlockedSounds")
        val unlockedChimes = readStringSet(pObj, "unlockedChimes")
        val unlockedBuddyDesigns = readStringSet(pObj, "unlockedBuddyDesigns").toMutableSet().apply { add("classic_bot") }
        val rawEquipped = pObj.optString("equippedSkinId", "classic").ifBlank { "classic" }
        val equippedSkinId = if (rawEquipped == PersonalizationCatalog.NEW_YEAR_2027_THEME_ID &&
            !unlockedSkins.contains(rawEquipped) && !allLooksUnlocked
        ) "classic" else rawEquipped
        val rawBuddyDesign = pObj.optString("buddyDesignId", "classic_bot").ifBlank { "classic_bot" }
        val buddyDesignId = if (allLooksUnlocked || unlockedBuddyDesigns.contains(rawBuddyDesign)) rawBuddyDesign else "classic_bot"
        val claimedQuestIds = readStringSet(pObj, "claimedQuestIds")
        val claimedBadgeIds = readStringSet(pObj, "claimedBadgeIds")
        // Seamlessly migrate existing users on the old un-purchased Crimson default to the new Royal Violet Owl theme
        val lookId = if (rawLookId == "look_crimson_pearl" && !allLooksUnlocked && !unlockedLooks.contains("look_crimson_pearl")) {
            defaultLook
        } else rawLookId
        val paletteId = if (rawPaletteId == "pearl_white_crimson" && !allLooksUnlocked && !unlockedPalettes.contains("pearl_white_crimson")) {
            defaultPalette
        } else rawPaletteId
        val accentId = if (rawAccentId == "crimson_rose_coral" && !allLooksUnlocked && !unlockedAccents.contains("crimson_rose_coral")) {
            PersonalizationCatalog.ROYAL_OWL_ACCENT_ID
        } else rawAccentId
        val wallpaperId = if (rawWallpaperId == "pearl_blush" && !allLooksUnlocked && !unlockedWallpapers.contains("pearl_blush")) {
            defaultWallpaper
        } else rawWallpaperId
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
            unlockedBuddyDesigns = unlockedBuddyDesigns,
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
            guestId = guestId,
            pinnedExamId = pinnedExamId,
            anchorTaskId = anchorTaskId,
            anchorTaskTitle = anchorTaskTitle,
            anchorTaskDayKey = anchorTaskDayKey,
            anchorTaskCompleted = anchorTaskCompleted,
            dynamicSkyTintEnabled = dynamicSkyTintEnabled,
            ambientParticlesEnabled = ambientParticlesEnabled,
            recoveryBalanceMinutes = recoveryBalanceMinutes,
            recoveryLastEvaluatedDayKey = recoveryLastEvaluatedDayKey,
            recoveryClearedWeekendKey = recoveryClearedWeekendKey,
            comebackBadgeEarnedCount = comebackBadgeEarnedCount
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
            val estimatedPomodoros = obj.optInt("estimatedPomodoros", 1).coerceIn(1, 12)
            val completedPomodoros = obj.optInt("completedPomodoros", 0).coerceIn(0, 999)
            val isHalfTime = obj.optBoolean("isHalfTime", false)
            val notes = obj.optString("notes", "").take(2000)
            val completedDateKey = obj.optString("completedDateKey", "").ifBlank { null }
            val subTasksArr = obj.optJSONArray("subTasks")
            val subTasks = mutableListOf<SubTaskItem>()
            if (subTasksArr != null) {
                for (j in 0 until subTasksArr.length()) {
                    val sObj = subTasksArr.optJSONObject(j) ?: continue
                    val sTitle = sObj.optString("title", "").trim()
                    if (sTitle.isEmpty()) continue
                    val sId = sObj.optString("id", "sub_${i}_$j").ifBlank { "sub_${i}_$j" }
                    subTasks.add(
                        SubTaskItem(
                            id = sId,
                            title = sTitle,
                            completed = sObj.optBoolean("completed", false)
                        )
                    )
                }
            }
            list.add(
                FocusTaskOption(
                    id = id,
                    title = title,
                    subjectId = subjectId,
                    durationMinutes = duration,
                    completed = completed,
                    priority = priority,
                    dueDateKey = dueDateKey,
                    xpAwarded = xpAwarded,
                    estimatedPomodoros = estimatedPomodoros,
                    completedPomodoros = completedPomodoros,
                    isHalfTime = isHalfTime,
                    subTasks = subTasks,
                    notes = notes,
                    completedDateKey = completedDateKey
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
            val slotMap = mutableMapOf<String, Int>()
            val slotObj = obj.optJSONObject("slotMinutes")
            if (slotObj != null) {
                val keys = slotObj.keys()
                while (keys.hasNext()) {
                    val k = keys.next()
                    val v = slotObj.optInt(k, 0)
                    if (v > 0) slotMap[k] = v
                }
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
                    isStrictMode = obj.optBoolean("isStrictMode", false),
                    startTimeMs = obj.optLong("startTimeMs", 0L),
                    endTimeMs = obj.optLong("endTimeMs", 0L),
                    slotMinutes = slotMap,
                    isSplitSegment = obj.optBoolean("isSplitSegment", false),
                    completedNormally = obj.optBoolean("completedNormally", true),
                    focusQualityRating = obj.optInt("focusQualityRating", 0).coerceIn(0, 5)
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
                PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID
            } else {
                PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
            }
        }
        val nextWallpaperId = if (isNyTheme) {
            if (nextDark) PersonalizationCatalog.NEW_YEAR_2027_THEME_ID
            else PersonalizationCatalog.NEW_YEAR_2027_LIGHT_THEME_ID
        } else {
            val currentWallpaper = PersonalizationCatalog.wallpaperById(p.wallpaperId)
            when {
                nextDark && currentWallpaper.isLight -> PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID
                !nextDark && !currentWallpaper.isLight -> PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
                else -> p.wallpaperId
            }
        }
        val themeNowMs = System.currentTimeMillis()
        persistThemeFlags(
            isDark = nextDark,
            lookId = p.lookId,
            paletteId = nextPaletteId,
            accentId = p.accentId,
            wallpaperId = nextWallpaperId,
            updatedAtMs = themeNowMs
        )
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
                json.put("themeUpdatedAtMs", themeNowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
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

    fun resetTimer(trackIfAbandoned: Boolean = true) {
        val currentTimer = _uiState.value.timer
        val isStudy = currentTimer.mode == TimerMode.FOCUS || currentTimer.mode == TimerMode.COUNT_UP
        val elapsedSec = when (currentTimer.mode) {
            TimerMode.COUNT_UP -> currentTimer.elapsedSeconds
            TimerMode.FOCUS -> ((currentTimer.focusDurationMinutes * 60) - currentTimer.remainingSeconds).coerceAtLeast(0)
            TimerMode.BREAK -> 0
        }
        val shouldRecordAbandoned = trackIfAbandoned && isStudy && (currentTimer.isRunning || currentTimer.isPaused) && elapsedSec >= 60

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
        if (shouldRecordAbandoned) {
            val todayKey = currentDayKey()
            mergeJson { json ->
                val abandonedMap = json.optJSONObject("abandonedSessionsByDate") ?: JSONObject()
                abandonedMap.put(todayKey, abandonedMap.optInt(todayKey, 0) + 1)
                json.put("abandonedSessionsByDate", abandonedMap)
                json.put("abandonedSessionsTotal", json.optInt("abandonedSessionsTotal", 0) + 1)
            }
            refreshInsights()
        }
    }

    /**
     * Smoothly extends an active or paused Focus/countdown session by [extraMinutes] (e.g. +5 or +10)
     * without resetting, pausing, or losing elapsed progress. Persists the updated end timestamp
     * and total duration immediately so extended time survives backgrounding or reopening.
     */
    fun extendActiveSession(extraMinutes: Int): Int {
        val safeExtra = extraMinutes.coerceIn(1, 60)
        var addedMinutes = 0
        var updatedTimer: TimerUiState? = null
        _uiState.update { current ->
            val t = current.timer
            if (t.mode != TimerMode.FOCUS || (!t.isRunning && !t.isPaused)) return@update current
            val nextTargetMinutes = (t.focusDurationMinutes + safeExtra)
                .coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES)
            val deltaMinutes = nextTargetMinutes - t.focusDurationMinutes
            if (deltaMinutes <= 0) return@update current
            val deltaSeconds = deltaMinutes * 60
            val nextRemaining = (t.remainingSeconds + deltaSeconds)
                .coerceAtMost(TimerUiState.MAX_FOCUS_MINUTES * 60)
            addedMinutes = deltaMinutes
            if (t.isRunning && timerAnchorElapsedMs > 0L) {
                timerAnchorSeconds += deltaSeconds
            }
            val nextTimer = t.copy(
                focusDurationMinutes = nextTargetMinutes,
                remainingSeconds = nextRemaining
            )
            updatedTimer = nextTimer
            current.copy(timer = nextTimer)
        }
        val persisted = updatedTimer
        if (persisted != null && addedMinutes > 0) {
            if (persisted.isRunning) {
                persistRunningTimerEpoch(persisted)
            } else if (persisted.isPaused) {
                persistPausedTimerState(persisted)
            }
        }
        return addedMinutes
    }

    /**
     * Ends a running or ready Short/Long Break immediately and transitions back to Focus mode.
     * If Continuous Mode is enabled, auto-starts the next Focus block seamlessly.
     */
    fun skipBreak() {
        val currentTimer = _uiState.value.timer
        if (currentTimer.mode != TimerMode.BREAK) return
        val shouldAutoStart = currentTimer.continuousModeEnabled
        var startedState: TimerUiState? = null
        _uiState.update { current ->
            val t = current.timer
            val nextRemaining = t.focusDurationMinutes * 60
            val nextTimer = if (shouldAutoStart) {
                timerAnchorElapsedMs = SystemClock.elapsedRealtime()
                timerAnchorSeconds = nextRemaining
                t.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = true,
                    isPaused = false
                )
            } else {
                timerAnchorElapsedMs = 0L
                timerAnchorSeconds = 0
                t.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false
                )
            }
            if (shouldAutoStart) startedState = nextTimer
            current.copy(timer = nextTimer)
        }
        if (startedState != null) {
            persistRunningTimerEpoch(startedState!!)
        } else {
            clearPersistedTimerState()
        }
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
            resetTimer(trackIfAbandoned = true)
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
                    completeCurrentSession(minutes, completedNormally = false)
                } else {
                    resetTimer(trackIfAbandoned = true)
                    setFullscreen(false)
                }
            }
            TimerMode.BREAK -> {
                resetTimer(trackIfAbandoned = false)
                setFullscreen(false)
            }
        }
    }

    private fun computeStreakFromDailyMap(
        dailyMinutesMap: Map<String, Int>,
        frozenDates: Set<String>,
        todayKey: String
    ): Pair<Int, Int> {
        val todayDate = SessionTimeSplitter.parseLocalDateOrNull(todayKey)
            ?: SessionTimeSplitter.currentLocalDate()
        fun isDayActive(date: java.time.LocalDate): Boolean {
            val key = date.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
            return (dailyMinutesMap[key] ?: 0) > 0 || frozenDates.contains(key)
        }
        // Current streak ending today (or yesterday if today isn't logged yet)
        var current = 0
        var cursor = if (isDayActive(todayDate)) todayDate else todayDate.minusDays(1)
        var guard = 0
        while (guard < 4000 && isDayActive(cursor)) {
            current++
            cursor = cursor.minusDays(1)
            guard++
        }
        // Longest streak across all recorded dates
        val activeDates = buildSet {
            dailyMinutesMap.forEach { (k, v) -> if (v > 0) SessionTimeSplitter.parseLocalDateOrNull(k)?.let(::add) }
            frozenDates.forEach { k -> SessionTimeSplitter.parseLocalDateOrNull(k)?.let(::add) }
        }.sorted()
        var longest = current
        var run = 0
        var prevDate: java.time.LocalDate? = null
        activeDates.forEach { d ->
            run = if (prevDate != null && prevDate!!.plusDays(1) == d) run + 1 else 1
            if (run > longest) longest = run
            prevDate = d
        }
        return current to longest
    }

    private val timerCompletionLock = Any()

    private fun completeCurrentSession(
        minutesCompleted: Int,
        completedNormally: Boolean = true,
        sessionEndTimeMillis: Long = System.currentTimeMillis()
    ) {
        val prevState: StudyFlowUiState
        val t: TimerUiState
        synchronized(timerCompletionLock) {
            prevState = _uiState.value
            t = prevState.timer
            val activeToken = safeGetString(prefs, KEY_ACTIVE_SESSION_TOKEN)?.takeIf { it.isNotBlank() }
            val lastLoggedToken = safeGetString(prefs, KEY_LAST_LOGGED_SESSION_TOKEN)?.takeIf { it.isNotBlank() }
            val fallbackToken = "${t.mode.key}_${minutesCompleted}_${sessionEndTimeMillis / 60_000L}"
            val tokenToClaim = activeToken ?: fallbackToken
            if (tokenToClaim == lastLoggedToken) {
                clearPersistedTimerState()
                return
            }
            try {
                prefs.edit().putString(KEY_LAST_LOGGED_SESSION_TOKEN, tokenToClaim).commit()
            } catch (_: Throwable) {
            }
        }
        val todayKey = currentDayKey()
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

        // Split session accurately across local midnight boundaries (e.g. 11:00 PM - 2:00 AM -> 1h Day 1, 2h Day 2)
        val segments = if (isStudyMode && minutesCompleted > 0) {
            SessionTimeSplitter.splitDurationEndingAt(minutesCompleted, sessionEndTimeMillis)
                .filter { it.durationMinutes > 0 }
        } else {
            emptyList()
        }
        val todaySplitMinutes = segments.filter { it.dayKey == todayKey }.sumOf { it.durationMinutes }

        // Pre-compute existing dailyMinutes map so streak recalculates accurately from split per-day buckets
        val existingDailyMinutes = mutableMapOf<String, Int>()
        rawStateObj.optJSONObject("dailyMinutes")?.let { dm ->
            val keys = dm.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                existingDailyMinutes[k] = dm.optInt(k, 0).coerceAtLeast(0)
            }
        }
        if ((existingDailyMinutes[todayKey] ?: 0) < prevState.todayMinutes) {
            existingDailyMinutes[todayKey] = prevState.todayMinutes
        }
        val projectedDailyMinutes = existingDailyMinutes.toMutableMap()
        segments.forEach { seg ->
            projectedDailyMinutes[seg.dayKey] = (projectedDailyMinutes[seg.dayKey] ?: 0) + seg.durationMinutes
        }
        val existingFrozenDates = mutableSetOf<String>()
        rawStateObj.optJSONArray("frozenDates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.optString(i, "")
                if (d.isNotBlank()) existingFrozenDates.add(d)
            }
        }

        val (recalcStreak, recalcLongest) = if (isStudyMode && segments.isNotEmpty()) {
            computeStreakFromDailyMap(projectedDailyMinutes, existingFrozenDates, todayKey)
        } else {
            prevState.streakDays to rawStateObj.optInt("longestStreak", prevState.streakDays)
        }
        val newStreak = if (isStudyMode) recalcStreak.coerceAtLeast(1) else prevState.streakDays

        // Centralized balanced XP engine: +10/10m focus (goal-scaled daily cap), +15 Pomodoro 25m (max 6/day), +30 streak milestone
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

        // Only credit today's quota with the portion that actually occurred on today's local date!
        val todayMinutesAdded = if (segments.isNotEmpty()) todaySplitMinutes else if (isStudyMode) minutesCompleted else 0
        val newTodayMinutes = if (isStudyMode) prevState.todayMinutes + todayMinutesAdded else prevState.todayMinutes
        val newSessionsToday = if (isStudyMode && todayMinutesAdded > 0) prevState.sessionsToday + 1 else prevState.sessionsToday
        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val todayFocusXpShare = if (isStudyMode && minutesCompleted > 0 && segments.isNotEmpty()) {
            ((breakdown.baseFocusXp * todayMinutesAdded.toFloat()) / minutesCompleted.toFloat()).toInt()
        } else {
            breakdown.baseFocusXp
        }
        val newDailyXp = (prevState.dailyXp + todayFocusXpShare).coerceAtMost(prevState.dailyXpCap)
        val newStrictCount = if (strictCompleted) {
            prevState.personalization.strictSessionsCompleted + 1
        } else {
            prevState.personalization.strictSessionsCompleted
        }
        val baseSessionId = if (isStudyMode) "sess_${UUID.randomUUID().toString().take(8)}" else null
        val primarySegmentLogId = if (segments.size > 1) "${baseSessionId}_${segments.last().dayKey}" else baseSessionId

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
            sessionLogId = primarySegmentLogId
        )

        timerAnchorElapsedMs = 0L
        timerAnchorSeconds = 0
        clearPersistedTimerState()

        // Auto-increment completedPomodoros on the active task when a Focus block finishes
        val completedTaskId = if (t.mode == TimerMode.FOCUS && completedNormally) t.selectedTaskId else null
        val updatedTasks = if (!completedTaskId.isNullOrBlank() && prevState.tasks.any { it.id == completedTaskId }) {
            prevState.tasks.map { task ->
                if (task.id == completedTaskId) {
                    task.copy(completedPomodoros = (task.completedPomodoros + 1).coerceAtMost(999))
                } else {
                    task
                }
            }
        } else {
            prevState.tasks
        }
        val didIncrementTaskPomodoro = updatedTasks !== prevState.tasks

        val shouldContinuousRestart = t.continuousModeEnabled && t.mode == TimerMode.FOCUS && completedNormally
        val nextMode = when {
            shouldContinuousRestart -> TimerMode.FOCUS
            t.autoPomodoroEnabled && t.mode == TimerMode.FOCUS -> TimerMode.BREAK
            t.autoPomodoroEnabled && t.mode == TimerMode.BREAK -> TimerMode.FOCUS
            else -> t.mode
        }
        val nextRemaining = when (nextMode) {
            TimerMode.FOCUS -> t.focusDurationMinutes * 60
            TimerMode.BREAK -> t.breakDurationMinutes * 60
            TimerMode.COUNT_UP -> 0
        }

        val updatedPersonalization = prevState.personalization.copy(
            strictSessionsCompleted = newStrictCount
        )
        val hitDailyGoalNow = isStudyMode &&
            prevState.todayMinutes < prevState.dailyGoalMinutes &&
            newTodayMinutes >= prevState.dailyGoalMinutes
        val shouldCelebrateBurst = (isStudyMode && completedNormally) || hitDailyGoalNow
        val nextBurstTrigger = if (shouldCelebrateBurst) {
            prevState.celebrationBurstTrigger + 1
        } else {
            prevState.celebrationBurstTrigger
        }

        var autoRestartedTimer: TimerUiState? = null
        _uiState.update { st ->
            val nextTimerState = if (shouldContinuousRestart) {
                timerAnchorElapsedMs = SystemClock.elapsedRealtime()
                timerAnchorSeconds = nextRemaining
                st.timer.copy(
                    mode = TimerMode.FOCUS,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = true,
                    isPaused = false,
                    isFullscreen = t.isFullscreen
                ).also { autoRestartedTimer = it }
            } else {
                st.timer.copy(
                    mode = nextMode,
                    remainingSeconds = nextRemaining,
                    elapsedSeconds = 0,
                    isRunning = false,
                    isPaused = false,
                    isFullscreen = false
                )
            }
            st.copy(
                todayMinutes = newTodayMinutes,
                sessionsToday = newSessionsToday,
                streakDays = newStreak,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp,
                dailyPomodoroBonusCount = nextPomodoroBonusCount,
                tasks = updatedTasks,
                lastCompletedSession = summary,
                welcomeBackPrompt = false,
                personalization = updatedPersonalization,
                celebrationBurstTrigger = nextBurstTrigger,
                timer = nextTimerState
            )
        }
        autoRestartedTimer?.let { persistRunningTimerEpoch(it) }

        if (isStudyMode) {
            val subjectObj = prevState.subjects.firstOrNull { it.id == t.selectedSubjectId }
            val fallbackId = baseSessionId ?: "sess_${UUID.randomUUID().toString().take(8)}"
            val effectiveSegments = if (segments.isNotEmpty()) {
                segments
            } else {
                listOf(
                    SplitSessionSegment(
                        dayKey = todayKey,
                        date = SessionTimeSplitter.currentLocalDate(),
                        startTimeMillis = (sessionEndTimeMillis - minutesCompleted * 60_000L).coerceAtLeast(0L),
                        endTimeMillis = sessionEndTimeMillis,
                        durationMillis = minutesCompleted * 60_000L,
                        durationMinutes = minutesCompleted,
                        hourOfDay = Calendar.getInstance().get(Calendar.HOUR_OF_DAY),
                        slotBreakdown = mapOf(StudyTimeSlot.forHour(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) to minutesCompleted)
                    )
                )
            }
            val totalSegMins = effectiveSegments.sumOf { it.durationMinutes }.coerceAtLeast(1)
            val newLogEntries = effectiveSegments.mapIndexed { idx, seg ->
                val segXp = if (idx == effectiveSegments.lastIndex) {
                    val priorXp = effectiveSegments.take(idx).sumOf { ((xpEarned * it.durationMinutes.toFloat()) / totalSegMins).toInt() }
                    (xpEarned - priorXp).coerceAtLeast(0)
                } else {
                    ((xpEarned * seg.durationMinutes.toFloat()) / totalSegMins).toInt().coerceAtLeast(0)
                }
                val segId = if (effectiveSegments.size > 1) "${fallbackId}_${seg.dayKey}" else fallbackId
                JSONObject().apply {
                    put("id", segId)
                    put("timestampMs", seg.endTimeMillis)
                    put("startTimeMs", seg.startTimeMillis)
                    put("endTimeMs", seg.endTimeMillis)
                    put("dayKey", seg.dayKey)
                    put("hourOfDay", seg.hourOfDay)
                    put("durationMinutes", seg.durationMinutes)
                    put("xpEarned", segXp)
                    put("subjectId", subjectObj?.id.orEmpty())
                    put("subjectName", subjectObj?.name.orEmpty())
                    if (subjectObj != null) {
                        put("subjectColor", "#%08X".format(subjectObj.colorHex))
                    }
                    put("taskTitle", t.selectedTaskTitle.orEmpty())
                    put("energyLevel", t.energyLevel.key)
                    put("isStrictMode", t.strictModeEnabled)
                    put("isSplitSegment", effectiveSegments.size > 1 && idx < effectiveSegments.lastIndex)
                    put("completedNormally", completedNormally)
                    put("focusQualityRating", 0)
                    val slotJson = JSONObject()
                    seg.slotBreakdown.forEach { (slot, mins) ->
                        if (mins > 0) slotJson.put(slot.key, mins)
                    }
                    put("slotMinutes", slotJson)
                }
            }

            mergeJson { json ->
                val dailyMap = json.optJSONObject("dailyMinutes") ?: JSONObject()
                val sessionsMap = json.optJSONObject("dailySessions") ?: JSONObject()
                val dailyXpMap = json.optJSONObject("dailyXpByDate") ?: JSONObject()

                effectiveSegments.forEachIndexed { idx, seg ->
                    val nextDayMins = dailyMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + seg.durationMinutes
                    dailyMap.put(seg.dayKey, nextDayMins)
                    sessionsMap.put(seg.dayKey, sessionsMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + 1)
                    val segFocusXp = ((breakdown.baseFocusXp * seg.durationMinutes.toFloat()) / totalSegMins).toInt()
                    val nextDayXp = (dailyXpMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + segFocusXp)
                        .coerceAtMost(prevState.dailyXpCap)
                    dailyXpMap.put(seg.dayKey, nextDayXp)
                }
                json.put("dailyMinutes", dailyMap)
                json.put("dailySessions", sessionsMap)
                json.put("dailyXpByDate", dailyXpMap)

                val syncedTodayMins = dailyMap.optInt(todayKey, 0).coerceAtLeast(0)
                val syncedTodaySessions = sessionsMap.optInt(todayKey, 0).coerceAtLeast(0)
                json.put("todayMinutes", syncedTodayMins)
                json.put("todayMinutesDate", todayKey)
                json.put("lastActiveDay", todayKey)

                json.put("sessionsToday", syncedTodaySessions)
                json.put("sessionsDate", todayKey)

                json.put("xp", newLifetimeXp)
                json.put("xpBalance", newSpendableXp)
                json.put("dailyXp", newDailyXp)
                json.put("dailyXpDate", todayKey)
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
                val bestLongest = maxOf(prevLongest, maxOf(newStreak, recalcLongest))
                json.put("longestStreak", bestLongest)
                json.put("lastStudyDate", effectiveSegments.maxOfOrNull { it.dayKey } ?: todayKey)

                val prevHistory = json.optJSONArray("sessionHistory") ?: JSONArray()
                val nextHistory = JSONArray()
                // Insert newest segment first
                newLogEntries.asReversed().forEach { nextHistory.put(it) }
                val remainingCap = (MAX_SESSION_HISTORY - newLogEntries.size).coerceAtLeast(0)
                val maxKeep = remainingCap.coerceAtMost(prevHistory.length())
                for (i in 0 until maxKeep) {
                    nextHistory.put(prevHistory.optJSONObject(i) ?: continue)
                }
                json.put("sessionHistory", nextHistory)
                if (didIncrementTaskPomodoro) {
                    json.put("tasks", tasksToJsonArray(updatedTasks))
                }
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

    /**
     * Saves the quick 1-tap Focus Quality Rating (1–5) on a completed session (keyed with YYYY-MM-DD)
     * and refreshes Insights averages immediately.
     */
    fun updateSessionFocusRating(sessionLogId: String?, rating: Int) {
        val safeRating = rating.coerceIn(1, 5)
        val current = _uiState.value
        val activeSummary = current.lastCompletedSession
        val updatedSummary = activeSummary?.copy(focusQualityRating = safeRating)
        val targetId = sessionLogId ?: activeSummary?.sessionLogId
        val updatedHistory = if (!targetId.isNullOrBlank()) {
            current.sessionHistory.map { entry ->
                if (entry.id == targetId) entry.copy(focusQualityRating = safeRating) else entry
            }
        } else {
            current.sessionHistory
        }
        _uiState.update { st ->
            st.copy(
                lastCompletedSession = updatedSummary,
                sessionHistory = updatedHistory
            )
        }
        if (!targetId.isNullOrBlank()) {
            mergeJson { json ->
                val arr = json.optJSONArray("sessionHistory") ?: return@mergeJson
                for (i in 0 until arr.length()) {
                    val obj = arr.optJSONObject(i) ?: continue
                    if (obj.optString("id") == targetId) {
                        obj.put("focusQualityRating", safeRating)
                        break
                    }
                }
            }
            refreshInsights()
        }
    }

    /**
     * Smart Anti-Burnout break trigger: saves elapsed focus progress (if >= 10m) cleanly
     * without losing XP/time, then starts a gentle 5-minute stretch/water break.
     */
    fun startSmartBreak5m() {
        val t = _uiState.value.timer
        val elapsedSec = when (t.mode) {
            TimerMode.COUNT_UP -> t.elapsedSeconds
            TimerMode.FOCUS -> ((t.focusDurationMinutes * 60) - t.remainingSeconds).coerceAtLeast(0)
            TimerMode.BREAK -> 0
        }
        val mins = elapsedSec / 60
        if (mins >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES && t.mode != TimerMode.BREAK) {
            completeCurrentSession(mins, completedNormally = true)
        }
        _uiState.update { st ->
            st.copy(
                lastCompletedSession = null,
                timer = st.timer.copy(
                    mode = TimerMode.BREAK,
                    breakDurationMinutes = 5,
                    remainingSeconds = 5 * 60,
                    elapsedSeconds = 0,
                    isRunning = true,
                    isPaused = false,
                    isFullscreen = false
                )
            )
        }
        timerAnchorElapsedMs = android.os.SystemClock.elapsedRealtime()
        timerAnchorSeconds = 5 * 60
        persistRunningTimerEpoch(_uiState.value.timer)
        flushSave()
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
        updateStateAndPersist(
            transform = { it.copy(timer = it.timer.copy(strictModeEnabled = enabled)) },
            persist = { json, _ -> json.put("strictModeEnabled", enabled) }
        )
    }

    fun setExamWeekMinimalMode(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(examWeekMinimalMode = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setPinnedExamId(examId: String?) {
        val clean = examId?.trim()?.ifBlank { null }
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(pinnedExamId = clean))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setAnchorTask(taskId: String?, title: String?, completed: Boolean = false) {
        val cleanTitle = title?.trim()?.take(80)?.ifBlank { null }
        val cleanId = if (cleanTitle != null) taskId?.trim()?.ifBlank { null } else null
        val todayKey = if (cleanTitle != null) currentDayKey() else null
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        anchorTaskId = cleanId,
                        anchorTaskTitle = cleanTitle,
                        anchorTaskDayKey = todayKey,
                        anchorTaskCompleted = if (cleanTitle != null) completed else false
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun toggleAnchorTaskCompleted() {
        val p = _uiState.value.personalization
        if (p.anchorTaskTitle.isNullOrBlank()) return
        val linkedId = p.anchorTaskId
        if (!linkedId.isNullOrBlank() && _uiState.value.tasks.any { it.id == linkedId }) {
            toggleTaskCompleted(linkedId)
            return
        }
        val nextDone = !p.anchorTaskCompleted
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(anchorTaskCompleted = nextDone))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setDynamicSkyTintEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(dynamicSkyTintEnabled = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun setAmbientParticlesEnabled(enabled: Boolean) {
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(ambientParticlesEnabled = enabled))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun dismissStreakShieldNotice() {
        _uiState.update { it.copy(streakShieldNotice = null) }
    }

    fun dismissRecoveryNotice() {
        _uiState.update { it.copy(recoveryNotice = null) }
    }

    fun setLivePresence(snapshot: LivePresenceSnapshot) {
        _uiState.update { it.copy(livePresence = snapshot) }
    }

    /** Awards +10 XP earned from choosing "Close App" on Calm Friction overlay. */
    fun grantCalmFrictionXp(xpAmount: Int): Int {
        if (xpAmount <= 0) return 0
        val safeXp = xpAmount.coerceIn(1, 200)
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    lifetimeXp = st.lifetimeXp + safeXp,
                    spendableXp = st.spendableXp + safeXp
                )
            },
            persist = { json, st ->
                json.put("lifetimeXp", st.lifetimeXp)
                json.put("spendableXp", st.spendableXp)
            }
        )
        return safeXp
    }

    /**
     * Gentle non-guilt weekday Focus Debt evaluation + weekend comeback chip-away.
     * Capped at 600m (10h) so recovery stays achievable.
     */
    fun evaluateDailyRecoveryAndComeback() {
        val today = java.time.LocalDate.now()
        val todayKey = today.toString()
        val yesterday = today.minusDays(1)
        val yesterdayKey = yesterday.toString()
        val cur = _uiState.value
        val p = cur.personalization
        val goalMins = cur.dailyGoalMinutes.coerceAtLeast(60)
        val isWeekend = today.dayOfWeek == java.time.DayOfWeek.SATURDAY || today.dayOfWeek == java.time.DayOfWeek.SUNDAY
        var nextBalance = p.recoveryBalanceMinutes.coerceIn(0, 600)
        var nextLastEval = p.recoveryLastEvaluatedDayKey
        var nextClearedKey = p.recoveryClearedWeekendKey
        var nextComebackCount = p.comebackBadgeEarnedCount
        var bonusXp = 0
        var notice: String? = null
        var changed = false

        if (nextLastEval != todayKey) {
            val yDow = yesterday.dayOfWeek
            val yesterdayWasWeekday = yDow != java.time.DayOfWeek.SATURDAY && yDow != java.time.DayOfWeek.SUNDAY
            if (yesterdayWasWeekday && nextLastEval.isNotBlank()) {
                val yMins = cur.insights.dailyMinutesByDate[yesterdayKey] ?: 0
                val shortfall = (goalMins - yMins).coerceAtLeast(0)
                if (shortfall > 0) {
                    nextBalance = (nextBalance + shortfall).coerceAtMost(600)
                }
            }
            nextLastEval = todayKey
            changed = true
        }

        if (isWeekend && nextBalance > 0 && cur.todayMinutes > 0) {
            val weekKey = "${today.year}-W${today.get(java.time.temporal.WeekFields.ISO.weekOfWeekBasedYear())}"
            val reduced = (nextBalance - cur.todayMinutes).coerceAtLeast(0)
            if (reduced != nextBalance) {
                nextBalance = reduced
                changed = true
            }
            if (nextBalance == 0 && nextClearedKey != weekKey) {
                nextClearedKey = weekKey
                nextComebackCount += 1
                bonusXp = 150
                notice = "Comeback badge earned! Weekend recovery cleared (+150 XP)."
                changed = true
            }
        }

        if (changed) {
            updateStateAndPersist(
                transform = { st ->
                    val nextP = st.personalization.copy(
                        recoveryBalanceMinutes = nextBalance,
                        recoveryLastEvaluatedDayKey = nextLastEval,
                        recoveryClearedWeekendKey = nextClearedKey,
                        comebackBadgeEarnedCount = nextComebackCount,
                        unlockedPromoBadges = if (bonusXp > 0) {
                            st.personalization.unlockedPromoBadges + "comeback_weekend"
                        } else {
                            st.personalization.unlockedPromoBadges
                        }
                    )
                    st.copy(
                        lifetimeXp = st.lifetimeXp + bonusXp,
                        spendableXp = st.spendableXp + bonusXp,
                        personalization = nextP,
                        insights = st.insights.copy(
                            recoveryBalanceMinutes = nextBalance,
                            isWeekendRecoveryActive = isWeekend
                        ),
                        recoveryNotice = notice ?: st.recoveryNotice
                    )
                },
                persist = { json, st ->
                    json.put("lifetimeXp", st.lifetimeXp)
                    json.put("spendableXp", st.spendableXp)
                    writePersonalization(json, st.personalization)
                }
            )
            onRecoveryBalanceChanged?.invoke(nextBalance, nextComebackCount, System.currentTimeMillis())
        }
    }

    /** Reloads tasks from SharedPreferences after outside-app Floating StudyBuddy edits. */
    fun reloadTasksFromPrefs() {
        val raw = safeGetString(prefs, KEY_STATE_JSON) ?: return
        val root = try { JSONObject(raw) } catch (_: Throwable) { return }
        val reloaded = readTasks(root)
        val anchorId = _uiState.value.personalization.anchorTaskId
        val linkedAnchor = if (!anchorId.isNullOrBlank()) reloaded.firstOrNull { it.id == anchorId } else null
        _uiState.update { st ->
            st.copy(
                tasks = reloaded,
                personalization = if (linkedAnchor != null) {
                    st.personalization.copy(anchorTaskCompleted = linkedAnchor.completed)
                } else {
                    st.personalization
                }
            )
        }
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
        val nowMs = System.currentTimeMillis()
        _dailyGoalMinutes.value = safeGoalMinutes
        persistDailyTargetPrefsOnly(safeHours.toFloat(), nowMs)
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
                json.put("dailyTargetUpdatedAtMs", nowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
        if (!suppressAutoSync) {
            onDailyTargetChanged?.invoke(safeHours.toFloat(), nowMs)
        }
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
        val alreadyUnlocked = _uiState.value.personalization.unlockedPromoBadges.contains(badgeId)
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
        if (!alreadyUnlocked) {
            onEntitlementsChanged?.invoke()
        }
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
        val prevId = _uiState.value.studyRoom?.roomId?.ifBlank { _uiState.value.studyRoom?.code.orEmpty() }
        val nextId = room?.roomId?.ifBlank { room.code }
        _uiState.update { it.copy(studyRoom = room) }
        if (prevId != nextId) {
            mergeJson { json ->
                if (!nextId.isNullOrBlank()) json.put("savedStudyRoomCode", nextId.trim().uppercase(Locale.ROOT))
                else json.remove("savedStudyRoomCode")
            }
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

    fun setContinuousModeEnabled(enabled: Boolean) {
        _uiState.update { it.copy(timer = it.timer.copy(continuousModeEnabled = enabled)) }
        mergeJson { json -> json.put("continuousMode", enabled) }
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
        val nowMs = System.currentTimeMillis()
        val prevState = _uiState.value
        val segments = SessionTimeSplitter.splitDurationEndingAt(safeMin, nowMs)
            .filter { it.durationMinutes > 0 }
        val effectiveSegments = if (segments.isNotEmpty()) {
            segments
        } else {
            val h = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
            listOf(
                SplitSessionSegment(
                    dayKey = todayKey,
                    date = SessionTimeSplitter.currentLocalDate(),
                    startTimeMillis = (nowMs - safeMin * 60_000L).coerceAtLeast(0L),
                    endTimeMillis = nowMs,
                    durationMillis = safeMin * 60_000L,
                    durationMinutes = safeMin,
                    hourOfDay = h,
                    slotBreakdown = mapOf(StudyTimeSlot.forHour(h) to safeMin)
                )
            )
        }
        val todayAddedMins = effectiveSegments.filter { it.dayKey == todayKey }.sumOf { it.durationMinutes }
        val xpRaw = if (safeMin >= TimerUiState.MIN_COUNT_UP_SAVE_MINUTES) safeMin else 0
        val remainingDailyXp = (prevState.dailyXpCap - prevState.dailyXp).coerceAtLeast(0)
        val xpEarned = xpRaw.coerceAtMost(remainingDailyXp)
        val todayXpShare = if (safeMin > 0) ((xpEarned * todayAddedMins.toFloat()) / safeMin.toFloat()).toInt() else 0

        val newTodayMinutes = prevState.todayMinutes + todayAddedMins
        val newSessionsToday = if (todayAddedMins > 0) prevState.sessionsToday + 1 else prevState.sessionsToday
        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val newDailyXp = (prevState.dailyXp + todayXpShare).coerceAtMost(prevState.dailyXpCap)

        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try { if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject() } catch (_: Exception) { JSONObject() }
        val projectedMap = mutableMapOf<String, Int>()
        root.optJSONObject("dailyMinutes")?.let { dm ->
            val keys = dm.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                projectedMap[k] = dm.optInt(k, 0).coerceAtLeast(0)
            }
        }
        effectiveSegments.forEach { seg ->
            projectedMap[seg.dayKey] = (projectedMap[seg.dayKey] ?: 0) + seg.durationMinutes
        }
        val frozenSet = mutableSetOf<String>()
        root.optJSONArray("frozenDates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.optString(i, "")
                if (d.isNotBlank()) frozenSet.add(d)
            }
        }
        val (recalcStreak, recalcLongest) = computeStreakFromDailyMap(projectedMap, frozenSet, todayKey)
        val newStreak = recalcStreak.coerceAtLeast(1)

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

        val baseId = "quick_${UUID.randomUUID().toString().take(8)}"
        val totalSegMins = effectiveSegments.sumOf { it.durationMinutes }.coerceAtLeast(1)
        val newLogs = effectiveSegments.mapIndexed { idx, seg ->
            val segXp = if (idx == effectiveSegments.lastIndex) {
                val prior = effectiveSegments.take(idx).sumOf { ((xpEarned * it.durationMinutes.toFloat()) / totalSegMins).toInt() }
                (xpEarned - prior).coerceAtLeast(0)
            } else {
                ((xpEarned * seg.durationMinutes.toFloat()) / totalSegMins).toInt().coerceAtLeast(0)
            }
            JSONObject().apply {
                put("id", if (effectiveSegments.size > 1) "${baseId}_${seg.dayKey}" else baseId)
                put("timestampMs", seg.endTimeMillis)
                put("startTimeMs", seg.startTimeMillis)
                put("endTimeMs", seg.endTimeMillis)
                put("dayKey", seg.dayKey)
                put("hourOfDay", seg.hourOfDay)
                put("durationMinutes", seg.durationMinutes)
                put("xpEarned", segXp)
                put("subjectId", "")
                put("subjectName", "")
                put("taskTitle", "Quick Log")
                put("isSplitSegment", effectiveSegments.size > 1 && idx < effectiveSegments.lastIndex)
                put("completedNormally", true)
                val slotJson = JSONObject()
                seg.slotBreakdown.forEach { (slot, mins) ->
                    if (mins > 0) slotJson.put(slot.key, mins)
                }
                put("slotMinutes", slotJson)
            }
        }

        mergeJson { json ->
            val dailyMap = json.optJSONObject("dailyMinutes") ?: JSONObject()
            val sessionsMap = json.optJSONObject("dailySessions") ?: JSONObject()
            val dailyXpMap = json.optJSONObject("dailyXpByDate") ?: JSONObject()
            effectiveSegments.forEach { seg ->
                dailyMap.put(seg.dayKey, dailyMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + seg.durationMinutes)
                sessionsMap.put(seg.dayKey, sessionsMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + 1)
                val segXp = ((xpEarned * seg.durationMinutes.toFloat()) / totalSegMins).toInt().coerceAtLeast(0)
                dailyXpMap.put(seg.dayKey, (dailyXpMap.optInt(seg.dayKey, 0).coerceAtLeast(0) + segXp).coerceAtMost(prevState.dailyXpCap))
            }
            json.put("dailyMinutes", dailyMap)
            json.put("dailySessions", sessionsMap)
            json.put("dailyXpByDate", dailyXpMap)

            json.put("todayMinutes", dailyMap.optInt(todayKey, 0).coerceAtLeast(0))
            json.put("todayMinutesDate", todayKey)
            json.put("lastActiveDay", todayKey)

            json.put("sessionsToday", sessionsMap.optInt(todayKey, 0).coerceAtLeast(0))
            json.put("sessionsDate", todayKey)

            json.put("xp", newLifetimeXp)
            json.put("xpBalance", newSpendableXp)
            json.put("dailyXp", newDailyXp)
            json.put("dailyXpDate", todayKey)

            json.put("streak", newStreak)
            val prevLongest = json.optInt("longestStreak", 0)
            json.put("longestStreak", maxOf(prevLongest, maxOf(newStreak, recalcLongest)))
            json.put("lastStudyDate", effectiveSegments.maxOfOrNull { it.dayKey } ?: todayKey)

            val prevHistory = json.optJSONArray("sessionHistory") ?: JSONArray()
            val nextHistory = JSONArray()
            newLogs.asReversed().forEach { nextHistory.put(it) }
            val maxKeep = (MAX_SESSION_HISTORY - newLogs.size).coerceAtLeast(0).coerceAtMost(prevHistory.length())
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

    fun saveTaskFull(
        existingId: String?,
        title: String,
        subjectId: String?,
        priority: TaskPriority,
        durationMinutes: Int,
        dueDateKey: String?,
        estimatedPomodoros: Int,
        isHalfTime: Boolean,
        subTasks: List<SubTaskItem>,
        notes: String
    ) {
        val trimmed = title.trim().take(60)
        if (trimmed.isEmpty()) return
        val safeDur = durationMinutes.coerceIn(5, 180)
        val cleanDue = dueDateKey?.trim()?.ifBlank { null }
        val safeEst = estimatedPomodoros.coerceIn(1, 12)
        val safeNotes = notes.take(2000)
        val safeSubTasks = subTasks
            .mapNotNull { st ->
                val t = st.title.trim().take(120)
                if (t.isEmpty()) null else st.copy(title = t)
            }

        val currentTasks = _uiState.value.tasks
        val nextTasks = if (existingId != null && currentTasks.any { it.id == existingId }) {
            currentTasks.map { task ->
                if (task.id == existingId) {
                    task.copy(
                        title = trimmed,
                        subjectId = subjectId,
                        priority = priority,
                        durationMinutes = safeDur,
                        dueDateKey = cleanDue,
                        estimatedPomodoros = safeEst,
                        isHalfTime = isHalfTime,
                        subTasks = safeSubTasks,
                        notes = safeNotes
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
                xpAwarded = false,
                estimatedPomodoros = safeEst,
                completedPomodoros = 0,
                isHalfTime = isHalfTime,
                subTasks = safeSubTasks,
                notes = safeNotes
            )
            listOf(newTask) + currentTasks
        }

        _uiState.update { st ->
            st.copy(
                tasks = nextTasks,
                timer = if (existingId != null && st.timer.selectedTaskId == existingId) {
                    st.timer.copy(selectedTaskTitle = trimmed)
                } else {
                    st.timer
                }
            )
        }
        persistTasks(nextTasks)
    }

    fun toggleSubTaskCompleted(taskId: String, subTaskId: String) {
        val nextTasks = _uiState.value.tasks.map { task ->
            if (task.id == taskId) {
                task.copy(
                    subTasks = task.subTasks.map { sub ->
                        if (sub.id == subTaskId) sub.copy(completed = !sub.completed) else sub
                    }
                )
            } else {
                task
            }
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

        val nextCompletedDateKey = if (nextCompleted) todayKey else null
        val previousCompletedDateKey = target.completedDateKey

        val nextTasks = prevState.tasks.map { t ->
            if (t.id == taskId) {
                t.copy(
                    completed = nextCompleted,
                    xpAwarded = t.xpAwarded || (nextCompleted && xpEarned > 0),
                    completedDateKey = nextCompletedDateKey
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
            val syncAnchor = st.personalization.anchorTaskId == taskId
            st.copy(
                tasks = nextTasks,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp,
                dailyBonusXp = newDailyBonusXp,
                personalization = if (syncAnchor) {
                    st.personalization.copy(anchorTaskCompleted = nextCompleted)
                } else {
                    st.personalization
                }
            )
        }

        mergeJson { json ->
            json.put("tasks", tasksToJsonArray(nextTasks))
            if (_uiState.value.personalization.anchorTaskId == taskId) {
                writePersonalization(json, _uiState.value.personalization)
            }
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
            val counts = mutableMapOf<String, Int>()
            ctMap.keys().forEach { k -> counts[k] = ctMap.optInt(k, 0).coerceAtLeast(0) }
            CloudStateMerger.adjustCompletedTasksByDate(
                countsByDate = counts,
                nextCompleted = nextCompleted,
                previousCompletedDateKey = previousCompletedDateKey,
                todayKey = todayKey
            )
            val nextCtObj = JSONObject()
            counts.forEach { (k, v) -> nextCtObj.put(k, v.coerceAtLeast(0)) }
            json.put("completedTasksByDate", nextCtObj)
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
                    put("estimatedPomodoros", task.estimatedPomodoros.coerceIn(1, 12))
                    put("completedPomodoros", task.completedPomodoros.coerceIn(0, 999))
                    put("isHalfTime", task.isHalfTime)
                    put("notes", task.notes.take(2000))
                    put("completedDateKey", task.completedDateKey.orEmpty())
                    val subArr = JSONArray()
                    task.subTasks.forEach { sub ->
                        subArr.put(
                            JSONObject().apply {
                                put("id", sub.id)
                                put("title", sub.title)
                                put("completed", sub.completed)
                            }
                        )
                    }
                    put("subTasks", subArr)
                }
            )
        }
        return arr
    }

    // --- Adaptive Study Planner ---

    fun setPlannerDailyHours(hours: Float, persistNow: Boolean = true) {
        val snapped = (Math.round(hours * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        val syncedGoalMinutes = Math.round(snapped * 60f).coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val nextDailyXpCap = XpCalculator.dailyXpCapForGoal(syncedGoalMinutes)
        _dailyGoalMinutes.value = syncedGoalMinutes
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
            val nowMs = System.currentTimeMillis()
            persistDailyTargetPrefsOnly(snapped, nowMs)
            mergeJson { json ->
                json.put("plannerDailyHours", snapped.toDouble())
                json.put("dailyGoalMinutes", syncedGoalMinutes)
                json.put("dailyTargetUpdatedAtMs", nowMs)
            }
            flushSave()
            if (!suppressAutoSync) {
                onDailyTargetChanged?.invoke(snapped, nowMs)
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
        dailyReminderEnabled: Boolean,
        totalHoursNeeded: Float = 12f
    ) {
        val trimmed = name.trim().take(36)
        if (trimmed.isEmpty()) return
        val cleanDate = examDateKey.trim().ifBlank { relativeDayKey(14) }
        val cleanNotes = targetNotes.trim().take(160)
        val cleanHours = totalHoursNeeded.coerceIn(1f, 500f)

        val currentTargets = _uiState.value.planner.targets
        val nextTargets = if (existingId != null && currentTargets.any { it.id == existingId }) {
            currentTargets.map { tgt ->
                if (tgt.id == existingId) {
                    tgt.copy(
                        name = trimmed,
                        colorHex = colorHex,
                        examDateKey = cleanDate,
                        totalHoursNeeded = cleanHours,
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
                totalHoursNeeded = cleanHours,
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
        applySmartSchedule(availableHours.toFloat(), smartBlocks)
    }

    fun applySmartSchedule(availableHours: Float, smartBlocks: List<StudyBlock>) {
        if (smartBlocks.isEmpty()) return
        val snappedHours = (Math.round(availableHours * 2f) / 2f)
            .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
        val syncedGoalMinutes = Math.round(snappedHours * 60f)
            .coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val nextDailyXpCap = XpCalculator.dailyXpCapForGoal(syncedGoalMinutes)
        val todayKey = currentDayKey()

        _dailyGoalMinutes.value = syncedGoalMinutes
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
        val nowMs = System.currentTimeMillis()
        persistDailyTargetPrefsOnly(snappedHours, nowMs)
        mergeJson { json ->
            json.put("plannerDailyHours", snappedHours.toDouble())
            json.put("dailyGoalMinutes", syncedGoalMinutes)
            json.put("dailyTargetUpdatedAtMs", nowMs)
        }
        flushSave()
        if (!suppressAutoSync) {
            onDailyTargetChanged?.invoke(snappedHours, nowMs)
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
                prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
            } catch (_: Throwable) {
            }
        }

        if (!dayRolledOver) {
            return false
        }

        val st = _uiState.value
        val (safeStreak, shieldNotice) = maybeAutoConsumeStreakShield(root, todayKey, st.streakDays)
        val anchorExpired = st.personalization.anchorTaskDayKey != null &&
            st.personalization.anchorTaskDayKey != todayKey
        val nextPersonalization = if (anchorExpired) {
            st.personalization.copy(
                anchorTaskId = null,
                anchorTaskTitle = null,
                anchorTaskDayKey = null,
                anchorTaskCompleted = false
            )
        } else {
            st.personalization
        }
        if (anchorExpired) {
            writePersonalization(root, nextPersonalization)
            try {
                prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
            } catch (_: Throwable) {
            }
        }
        val updatedInsights = buildInsightsSnapshot(
            root = root,
            currentStreak = safeStreak,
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
                streakDays = safeStreak,
                dailyXp = persistedDailyXp,
                dailyBonusXp = persistedDailyBonusXp,
                dailyPomodoroBonusCount = persistedPomodoroCount,
                xpAdsWatchedToday = persistedXpAdsToday,
                xpAdTimestamps = activeAdTimestamps,
                freezeAdWatchedToday = persistedFreezeAdWatched,
                insights = updatedInsights,
                sessionHistory = refreshedSessions,
                personalization = nextPersonalization,
                streakShieldNotice = shieldNotice ?: it.streakShieldNotice
            )
        }
        return true
    }

    /**
     * Automatically consumes 1 owned Streak Shield if yesterday had 0 minutes studied
     * and the user had an active streak prior to yesterday (Duolingo-style protection).
     */
    private fun maybeAutoConsumeStreakShield(
        root: JSONObject,
        todayKey: String,
        fallbackStreak: Int
    ): Pair<Int, String?> {
        val todayDate = SessionTimeSplitter.parseLocalDateOrNull(todayKey) ?: return fallbackStreak to null
        val yesterdayKey = todayDate.minusDays(1).format(SessionTimeSplitter.DAY_KEY_FORMATTER)
        val dailyObj = root.optJSONObject("dailyMinutes") ?: return fallbackStreak to null
        val dailyMap = mutableMapOf<String, Int>()
        val keys = dailyObj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            dailyMap[k] = dailyObj.optInt(k, 0).coerceAtLeast(0)
        }
        val frozenSet = mutableSetOf<String>()
        root.optJSONArray("frozenDates")?.let { arr ->
            for (i in 0 until arr.length()) {
                val d = arr.optString(i, "")
                if (d.isNotBlank()) frozenSet.add(d)
            }
        }
        val yesterdayMinutes = dailyMap[yesterdayKey] ?: 0
        val alreadyFrozenYesterday = frozenSet.contains(yesterdayKey)
        val currentShields = root.optInt("streakFreezes", 0).coerceIn(0, MAX_STREAK_SHIELDS)
        if (yesterdayMinutes == 0 && !alreadyFrozenYesterday && currentShields > 0) {
            // Check whether user had an active streak ending 2 days ago
            val twoDaysAgo = todayDate.minusDays(2)
            var priorRun = 0
            var cursor = twoDaysAgo
            var guard = 0
            while (guard < 4000) {
                val ck = cursor.format(SessionTimeSplitter.DAY_KEY_FORMATTER)
                if ((dailyMap[ck] ?: 0) > 0 || frozenSet.contains(ck)) {
                    priorRun++
                    cursor = cursor.minusDays(1)
                    guard++
                } else {
                    break
                }
            }
            if (priorRun > 0) {
                frozenSet.add(yesterdayKey)
                val updatedArr = JSONArray()
                frozenSet.sorted().forEach { updatedArr.put(it) }
                val nextShields = (currentShields - 1).coerceAtLeast(0)
                root.put("streakFreezes", nextShields)
                root.put("frozenDates", updatedArr)
                val (recalcStreak, _) = computeStreakFromDailyMap(dailyMap, frozenSet, todayKey)
                val savedStreak = recalcStreak.coerceAtLeast(priorRun)
                root.put("streak", savedStreak)
                root.put("streakDays", savedStreak)
                try {
                    prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
                } catch (_: Throwable) {
                }
                onStreakShieldsChanged?.invoke(nextShields, System.currentTimeMillis())
                val dayWord = if (savedStreak == 1) "day" else "days"
                return savedStreak to "Streak Shield used! Your $savedStreak-$dayWord streak is safe."
            }
        }
        val (recalcNow, _) = computeStreakFromDailyMap(dailyMap, frozenSet, todayKey)
        return maxOf(recalcNow, if (yesterdayMinutes > 0 || alreadyFrozenYesterday) fallbackStreak else 0) to null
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
        val streakFreezes = root.optInt("streakFreezes", 0).coerceIn(0, MAX_STREAK_SHIELDS)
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
                val slotMap = mutableMapOf<String, Int>()
                val slotObj = obj.optJSONObject("slotMinutes")
                if (slotObj != null) {
                    val keys = slotObj.keys()
                    while (keys.hasNext()) {
                        val k = keys.next()
                        val v = slotObj.optInt(k, 0)
                        if (v > 0) slotMap[k] = v
                    }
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
                        isStrictMode = obj.optBoolean("isStrictMode", false),
                        startTimeMs = obj.optLong("startTimeMs", 0L),
                        endTimeMs = obj.optLong("endTimeMs", 0L),
                        slotMinutes = slotMap,
                        isSplitSegment = obj.optBoolean("isSplitSegment", false),
                        completedNormally = obj.optBoolean("completedNormally", true),
                        focusQualityRating = obj.optInt("focusQualityRating", 0).coerceIn(0, 5)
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

        // Peak study hours using exact split slotMinutes (falls back cleanly for legacy entries)
        var morning = 0
        var afternoon = 0
        var evening = 0
        var lateNight = 0
        val slotDays = mutableMapOf<StudyTimeSlot, MutableSet<String>>()
        StudyTimeSlot.entries.forEach { slotDays[it] = mutableSetOf() }
        sortedSessions.forEach { sess ->
            if (sess.slotMinutes.isNotEmpty()) {
                sess.slotMinutes.forEach { (slotKey, mins) ->
                    val slot = StudyTimeSlot.fromKey(slotKey) ?: StudyTimeSlot.NIGHT
                    when (slot) {
                        StudyTimeSlot.MORNING -> morning += mins
                        StudyTimeSlot.AFTERNOON -> afternoon += mins
                        StudyTimeSlot.EVENING -> evening += mins
                        StudyTimeSlot.NIGHT -> lateNight += mins
                    }
                    if (mins > 0) slotDays[slot]?.add(sess.dayKey)
                }
            } else if (sess.startTimeMs > 0L && sess.endTimeMs > sess.startTimeMs) {
                val splitSlots = SessionTimeSplitter.splitDaySliceByTimeSlots(
                    startTimeMillis = sess.startTimeMs,
                    endTimeMillis = sess.endTimeMs,
                    targetMinutes = sess.durationMinutes
                )
                splitSlots.forEach { (slot, mins) ->
                    when (slot) {
                        StudyTimeSlot.MORNING -> morning += mins
                        StudyTimeSlot.AFTERNOON -> afternoon += mins
                        StudyTimeSlot.EVENING -> evening += mins
                        StudyTimeSlot.NIGHT -> lateNight += mins
                    }
                    if (mins > 0) slotDays[slot]?.add(sess.dayKey)
                }
            } else {
                val slot = StudyTimeSlot.forHour(sess.hourOfDay)
                when (slot) {
                    StudyTimeSlot.MORNING -> morning += sess.durationMinutes
                    StudyTimeSlot.AFTERNOON -> afternoon += sess.durationMinutes
                    StudyTimeSlot.EVENING -> evening += sess.durationMinutes
                    StudyTimeSlot.NIGHT -> lateNight += sess.durationMinutes
                }
                if (sess.durationMinutes > 0) slotDays[slot]?.add(sess.dayKey)
            }
        }
        val peakHourBuckets = listOf(
            PeakHourBucket(StudyTimeSlot.MORNING.label, StudyTimeSlot.MORNING.subLabel, morning),
            PeakHourBucket(StudyTimeSlot.AFTERNOON.label, StudyTimeSlot.AFTERNOON.subLabel, afternoon),
            PeakHourBucket(StudyTimeSlot.EVENING.label, StudyTimeSlot.EVENING.subLabel, evening),
            PeakHourBucket(StudyTimeSlot.NIGHT.label, StudyTimeSlot.NIGHT.subLabel, lateNight)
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

        // Focus Consistency % (last 30 days) & Peak Focus Window average
        val daysGoalMetLast30 = (0 until 30).count { offset ->
            val key = relativeDayKey(-offset)
            (dailyMinutesMap[key] ?: 0) >= goalRef
        }
        val earliestActiveDate = dailyMinutesMap.entries
            .filter { it.value > 0 }
            .mapNotNull { SessionTimeSplitter.parseLocalDateOrNull(it.key) }
            .minOrNull()
        val trackedDaysLast30 = if (earliestActiveDate != null) {
            val todayLd = SessionTimeSplitter.currentLocalDate()
            val span = (java.time.temporal.ChronoUnit.DAYS.between(earliestActiveDate, todayLd).toInt() + 1)
            span.coerceIn(1, 30)
        } else {
            30
        }
        val consistencyPercent = if (dailyMinutesMap.values.any { it > 0 }) {
            ((daysGoalMetLast30 * 100f) / trackedDaysLast30.coerceAtLeast(1)).toInt().coerceIn(0, 100)
        } else {
            0
        }
        val peakSlotEnum = if (peakHourIndex in StudyTimeSlot.entries.indices) {
            StudyTimeSlot.entries[peakHourIndex]
        } else {
            null
        }
        val peakSlotTotal = if (peakHourIndex in peakHourBuckets.indices) peakHourBuckets[peakHourIndex].minutes else 0
        val peakSlotActiveDays = peakSlotEnum?.let { slotDays[it]?.size?.coerceAtLeast(1) } ?: 1
        val peakSlotAvgMinutes = if (peakSlotTotal > 0) (peakSlotTotal / peakSlotActiveDays).coerceAtLeast(1) else 0
        val consistencyStats = ConsistencyStats(
            daysGoalMetLast30 = daysGoalMetLast30,
            trackedDaysLast30 = trackedDaysLast30,
            consistencyPercent = consistencyPercent,
            peakSlotLabel = peakSlotEnum?.label ?: "—",
            peakSlotAvgMinutes = peakSlotAvgMinutes,
            peakSlotTotalMinutes = peakSlotTotal
        )

        // Session Quality & Focus Completion Rate (Regain-style)
        val logicalCompletedSessions = sortedSessions.filter { !it.isSplitSegment }
        val completedCount = logicalCompletedSessions.count { it.completedNormally }
        val earlyStoppedCount = logicalCompletedSessions.count { !it.completedNormally }
        val abandonedCount = root.optInt("abandonedSessionsTotal", 0).coerceAtLeast(0) + earlyStoppedCount
        val totalAttempts = completedCount + abandonedCount
        val completionRatePercent = if (totalAttempts > 0) {
            ((completedCount * 100f) / totalAttempts).toInt().coerceIn(0, 100)
        } else {
            100
        }
        val avgSessionMinutes = if (logicalCompletedSessions.isNotEmpty()) {
            (sortedSessions.sumOf { it.durationMinutes } / logicalCompletedSessions.size).coerceAtLeast(1)
        } else {
            0
        }
        val sessionQualityStats = SessionQualityStats(
            averageSessionMinutes = avgSessionMinutes,
            completedSessions = completedCount,
            abandonedSessions = abandonedCount,
            completionRatePercent = completionRatePercent
        )

        // Dynamic Smart Actionable Tip (short, zero emojis, derived from real split data)
        val smartActionableTip = buildSmartActionableTip(
            sortedSessions = sortedSessions,
            peakSlotEnum = peakSlotEnum,
            consistencyPercent = consistencyPercent,
            dailyGoalMinutes = goalRef,
            todayMinutes = dailyMinutesMap[todayKey] ?: 0,
            currentStreak = currentStreak
        )

        val ratedLogs = sortedSessions.filter { !it.isSplitSegment && it.focusQualityRating in 1..5 }
        val avgFocusQualityRating = if (ratedLogs.isNotEmpty()) {
            ratedLogs.map { it.focusQualityRating }.average().toFloat()
        } else 0f

        val ghostPace = buildGhostPaceSnapshot(
            sortedSessions = sortedSessions,
            dailyGoalMinutes = goalRef,
            todayMinutes = dailyMinutesMap[todayKey] ?: 0
        )
        val energyCurve = buildSmartEnergyCurve(sortedSessions)
        val recoveryBalance = root.optJSONObject("personalization")
            ?.optInt("recoveryBalanceMinutes", 0)
            ?.coerceIn(0, 600) ?: 0
        val todayDow = java.time.LocalDate.now().dayOfWeek
        val isWeekendNow = todayDow == java.time.DayOfWeek.SATURDAY || todayDow == java.time.DayOfWeek.SUNDAY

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
            dailyMinutesByDate = dailyMinutesMap.toMap(),
            frozenDatesSet = frozenDates.toSet(),
            consistencyStats = consistencyStats,
            sessionQualityStats = sessionQualityStats,
            smartActionableTip = smartActionableTip,
            avgFocusQualityRating = avgFocusQualityRating,
            ratedSessionsCount = ratedLogs.size,
            ghostPace = ghostPace,
            energyCurve = energyCurve,
            recoveryBalanceMinutes = recoveryBalance,
            isWeekendRecoveryActive = isWeekendNow
        )
    }

    private fun buildGhostPaceSnapshot(
        sortedSessions: List<StudySessionLog>,
        dailyGoalMinutes: Int,
        todayMinutes: Int
    ): GhostPaceSnapshot {
        val nowCal = Calendar.getInstance()
        val nowMinOfDay = nowCal.get(Calendar.HOUR_OF_DAY) * 60 + nowCal.get(Calendar.MINUTE)
        val todayDate = java.time.LocalDate.now()
        val yesterdayKey = todayDate.minusDays(1).toString()
        val prev7Keys = (1L..7L).map { todayDate.minusDays(it).toString() }.toSet()

        var yesterdayByNow = 0
        var yesterdayTotal = 0
        val dayByNowTotals = mutableMapOf<String, Int>()
        val dayTotals = mutableMapOf<String, Int>()

        val cal = Calendar.getInstance()
        for (s in sortedSessions) {
            if (s.durationMinutes <= 0) continue
            val key = s.dayKey
            if (key !in prev7Keys) continue
            dayTotals[key] = (dayTotals[key] ?: 0) + s.durationMinutes
            if (key == yesterdayKey) yesterdayTotal += s.durationMinutes
            cal.timeInMillis = if (s.endTimeMs > 0L) s.endTimeMs else s.timestampMs
            val endMinOfDay = cal.get(Calendar.HOUR_OF_DAY) * 60 + cal.get(Calendar.MINUTE)
            if (endMinOfDay <= nowMinOfDay) {
                dayByNowTotals[key] = (dayByNowTotals[key] ?: 0) + s.durationMinutes
                if (key == yesterdayKey) yesterdayByNow += s.durationMinutes
            }
        }
        val activePrevDays = dayTotals.size.coerceAtLeast(1)
        val avg7ByNow = if (dayByNowTotals.isNotEmpty()) {
            dayByNowTotals.values.sum() / activePrevDays
        } else 0
        val avg7Total = if (dayTotals.isNotEmpty()) {
            dayTotals.values.sum() / activePrevDays
        } else 0

        val deltaYesterday = todayMinutes - yesterdayByNow
        val delta7 = todayMinutes - avg7ByNow
        val refPace = if (yesterdayByNow > 0) yesterdayByNow else avg7ByNow
        val safeGoal = dailyGoalMinutes.coerceAtLeast(60)
        val paceFraction = (refPace.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)

        val caption = when {
            yesterdayByNow > 0 && deltaYesterday > 0 -> "${deltaYesterday}m ahead of yesterday"
            yesterdayByNow > 0 && deltaYesterday < 0 -> "${-deltaYesterday}m behind yesterday"
            yesterdayByNow > 0 && todayMinutes > 0 -> "Matching yesterday's pace"
            avg7ByNow > 0 && delta7 > 0 -> "${delta7}m ahead of 7-day pace"
            avg7ByNow > 0 && delta7 < 0 -> "${-delta7}m behind your 7-day pace"
            else -> ""
        }

        return GhostPaceSnapshot(
            yesterdayMinutesSameTime = yesterdayByNow,
            sevenDayAvgMinutesSameTime = avg7ByNow,
            yesterdayTotalMinutes = yesterdayTotal,
            sevenDayAvgTotalMinutes = avg7Total,
            todayMinutes = todayMinutes,
            deltaVsYesterday = deltaYesterday,
            deltaVs7Day = delta7,
            paceFractionOfGoal = paceFraction,
            caption = caption
        )
    }

    private fun buildSmartEnergyCurve(
        sortedSessions: List<StudySessionLog>
    ): EnergyCurveSnapshot {
        val cutoff = java.time.LocalDate.now().minusDays(30).toString()
        val recent = sortedSessions.filter { it.dayKey >= cutoff && it.durationMinutes > 0 }
        val distinctDays = recent.map { it.dayKey }.distinct().size
        if (distinctDays < 5) {
            return EnergyCurveSnapshot(
                hasEnoughData = false,
                daysTracked = distinctDays,
                recommendation = "Log ${5 - distinctDays} more day${if (5 - distinctDays == 1) "" else "s"} to unlock your personal Energy Curve."
            )
        }

        // Group into 6 readable 3-hour windows spanning 6 AM -> 12 AM (covering student rhythms)
        val windows = listOf(
            6 to "6A",
            9 to "9A",
            12 to "12P",
            15 to "3P",
            18 to "6P",
            21 to "9P"
        )
        val windowMinutes = IntArray(windows.size)
        val windowSessions = IntArray(windows.size)
        val windowQualitySum = FloatArray(windows.size)
        val windowQualityCount = IntArray(windows.size)

        val cal = Calendar.getInstance()
        for (s in recent) {
            cal.timeInMillis = if (s.endTimeMs > 0L) s.endTimeMs else s.timestampMs
            val h = cal.get(Calendar.HOUR_OF_DAY)
            val idx = when {
                h < 9 -> 0
                h < 12 -> 1
                h < 15 -> 2
                h < 18 -> 3
                h < 21 -> 4
                else -> 5
            }
            windowMinutes[idx] += s.durationMinutes
            windowSessions[idx] += 1
            if (s.focusQualityRating in 1..5) {
                windowQualitySum[idx] += s.focusQualityRating.toFloat()
                windowQualityCount[idx] += 1
            }
        }

        val maxMin = windowMinutes.maxOrNull()?.coerceAtLeast(1) ?: 1
        val points = windows.mapIndexed { idx, (startH, label) ->
            val volScore = (windowMinutes[idx].toFloat() / maxMin.toFloat()).coerceIn(0f, 1f)
            val avgQ = if (windowQualityCount[idx] > 0) {
                windowQualitySum[idx] / windowQualityCount[idx]
            } else {
                3f
            }
            val qualScore = ((avgQ - 1f) / 4f).coerceIn(0f, 1f)
            val combined = if (windowSessions[idx] == 0) 0.14f else (volScore * 0.55f + qualScore * 0.45f).coerceIn(0.18f, 1f)
            EnergyCurvePoint(
                hourStart = startH,
                hourLabel = label,
                energyScore = combined,
                sessionCount = windowSessions[idx],
                avgQuality = if (windowQualityCount[idx] > 0) avgQ else 0f
            )
        }

        val peakPoint = points.maxByOrNull { it.energyScore } ?: points.first()
        val dipPoint = points.filter { it.hourStart in 9..20 }.minByOrNull { it.energyScore } ?: points.last()

        fun fmtWindow(startH: Int): String {
            fun fmtHour(h: Int): String {
                val safe = ((h % 24) + 24) % 24
                val ap = if (safe < 12) "AM" else "PM"
                val h12 = if (safe % 12 == 0) 12 else safe % 12
                return "$h12:00 $ap"
            }
            return "${fmtHour(startH)} – ${fmtHour(startH + 3)}"
        }

        val peakLabel = fmtWindow(peakPoint.hourStart)
        val dipLabel = fmtWindow(dipPoint.hourStart)
        val rec = "$dipLabel is your dip window — switch to light revision or flashcards instead of heavy new chapters."

        return EnergyCurveSnapshot(
            hasEnoughData = true,
            daysTracked = distinctDays,
            points = points,
            peakWindowLabel = peakLabel,
            dipWindowLabel = dipLabel,
            recommendation = rec
        )
    }

    private fun buildSmartActionableTip(
        sortedSessions: List<StudySessionLog>,
        peakSlotEnum: StudyTimeSlot?,
        consistencyPercent: Int,
        dailyGoalMinutes: Int,
        todayMinutes: Int,
        currentStreak: Int
    ): String {
        if (sortedSessions.isEmpty()) {
            return "Start a 25m focus session today to unlock peak hour tips and your Forest-style heatmap."
        }
        // Compare average session length across time-of-day slots
        val bySlot = sortedSessions
            .filter { !it.isSplitSegment && it.durationMinutes >= 5 }
            .groupBy { sess ->
                val topSlotKey = sess.slotMinutes.maxByOrNull { it.value }?.key
                StudyTimeSlot.fromKey(topSlotKey) ?: StudyTimeSlot.forHour(sess.hourOfDay)
            }
        if (bySlot.size >= 2) {
            val avgs = bySlot.mapValues { (_, list) -> list.sumOf { it.durationMinutes } / list.size }
            val overallAvg = (sortedSessions.filter { !it.isSplitSegment }.sumOf { it.durationMinutes } /
                sortedSessions.count { !it.isSplitSegment }.coerceAtLeast(1)).coerceAtLeast(1)
            val best = avgs.maxByOrNull { it.value }
            if (best != null && best.value > overallAvg) {
                val pct = (((best.value - overallAvg) * 100f) / overallAvg).toInt().coerceIn(5, 200)
                val nudge = when (best.key) {
                    StudyTimeSlot.MORNING -> "try starting your first Pomodoro before 9 AM."
                    StudyTimeSlot.AFTERNOON -> "protect a quiet afternoon block around 2 PM."
                    StudyTimeSlot.EVENING -> "lock in your core revision window around 6 PM."
                    StudyTimeSlot.NIGHT -> "batch your deep focus sessions after 9 PM."
                }
                return "You focus $pct% longer in ${best.key.label} sessions — $nudge"
            }
        }
        val remainingToday = (dailyGoalMinutes - todayMinutes).coerceAtLeast(0)
        return when {
            remainingToday == 0 && todayMinutes > 0 ->
                "Daily target met! A bonus 20m review locks in your ${currentStreak.coerceAtLeast(1)}-day streak."
            consistencyPercent >= 75 ->
                "Strong $consistencyPercent% consistency over the last 30 days — keep ${peakSlotEnum?.label ?: "your routine"} protected."
            remainingToday in 1..60 ->
                "Only ${StudyFlowUiState.formatMinutesCompact(remainingToday)} left to hit today's target — one focus sprint closes the gap."
            peakSlotEnum != null ->
                "Most of your deep work happens in ${peakSlotEnum.label} (${peakSlotEnum.subLabel}) — schedule hard subjects there."
            else ->
                "Keep sessions consistent at ${StudyFlowUiState.formatMinutesCompact(dailyGoalMinutes)}/day to raise your Focus Score."
        }
    }

    // --- Step 6: Personalization, Quests, Badges, XP Shop, Language & Reset ---

    fun applyCompleteLook(look: CompleteLookPreset) {
        val palette = PersonalizationCatalog.paletteById(look.paletteId)
        val themeNowMs = System.currentTimeMillis()
        val resolvedWallpaper = PersonalizationCatalog.wallpaperById(look.wallpaperId)
        val safeWallpaperId = if (resolvedWallpaper.isLight == palette.isDark) {
            if (palette.isDark) PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        } else {
            resolvedWallpaper.id
        }
        persistThemeFlags(
            isDark = palette.isDark,
            lookId = look.id,
            paletteId = palette.id,
            accentId = look.accentId,
            wallpaperId = safeWallpaperId,
            updatedAtMs = themeNowMs
        )
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    isDarkTheme = palette.isDark,
                    personalization = st.personalization.copy(
                        lookId = look.id,
                        paletteId = palette.id,
                        accentId = look.accentId,
                        wallpaperId = safeWallpaperId
                    )
                )
            },
            persist = { json, st ->
                json.put("theme", if (palette.isDark) "dark" else "light")
                json.put("themeUpdatedAtMs", themeNowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
    }

    fun setPalette(paletteId: String) {
        val palette = PersonalizationCatalog.paletteById(paletteId)
        val currentP = _uiState.value.personalization
        val currentWallpaper = PersonalizationCatalog.wallpaperById(currentP.wallpaperId)
        val nextWallpaperId = when {
            palette.isDark && currentWallpaper.isLight -> PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID
            !palette.isDark && !currentWallpaper.isLight -> PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
            else -> currentP.wallpaperId
        }
        val themeNowMs = System.currentTimeMillis()
        persistThemeFlags(
            isDark = palette.isDark,
            lookId = currentP.lookId,
            paletteId = palette.id,
            accentId = currentP.accentId,
            wallpaperId = nextWallpaperId,
            updatedAtMs = themeNowMs
        )
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    isDarkTheme = palette.isDark,
                    personalization = st.personalization.copy(
                        paletteId = palette.id,
                        wallpaperId = nextWallpaperId
                    )
                )
            },
            persist = { json, st ->
                json.put("theme", if (palette.isDark) "dark" else "light")
                json.put("themeUpdatedAtMs", themeNowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
    }

    fun setAccent(accentId: String) {
        val accent = PersonalizationCatalog.accentById(accentId)
        val current = _uiState.value
        val currentP = current.personalization
        val themeNowMs = System.currentTimeMillis()
        persistThemeFlags(
            isDark = current.isDarkTheme,
            lookId = currentP.lookId,
            paletteId = currentP.paletteId,
            accentId = accent.id,
            wallpaperId = currentP.wallpaperId,
            updatedAtMs = themeNowMs
        )
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(accentId = accent.id))
            },
            persist = { json, st ->
                json.put("theme", if (st.isDarkTheme) "dark" else "light")
                json.put("themeUpdatedAtMs", themeNowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
    }

    fun setWallpaper(wallpaperId: String) {
        val wp = PersonalizationCatalog.wallpaperById(wallpaperId)
        val nextDark = !wp.isLight
        val currentP = _uiState.value.personalization
        val currentPalette = PersonalizationCatalog.paletteById(currentP.paletteId)
        val nextPaletteId = if (currentPalette.isDark == nextDark) {
            currentPalette.id
        } else if (nextDark) {
            PersonalizationCatalog.ROYAL_OWL_DARK_THEME_ID
        } else {
            PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID
        }
        val themeNowMs = System.currentTimeMillis()
        persistThemeFlags(
            isDark = nextDark,
            lookId = currentP.lookId,
            paletteId = nextPaletteId,
            accentId = currentP.accentId,
            wallpaperId = wp.id,
            updatedAtMs = themeNowMs
        )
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
                json.put("themeUpdatedAtMs", themeNowMs)
                writePersonalization(json, st.personalization)
            }
        )
        flushSave()
    }

    fun setLanguage(code: String) {
        val valid = PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.code ?: "en"
        persistLanguageSelectionFlag(valid, completed = hasCompletedLanguageSelectionFlag())
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(languageCode = valid))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
    }

    fun markLanguageSelected(code: String) {
        val valid = PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.code ?: "en"
        persistLanguageSelectionFlag(valid, completed = true)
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
        val alreadyUnlocked = PersonalizationCatalog.isBuddySkinUnlocked(skin, current.personalization)
        if (!alreadyUnlocked && skin.id == PersonalizationCatalog.NEW_YEAR_2027_THEME_ID) {
            return if (!PersonalizationCatalog.isNewYearSetAvailable(current.personalization)) {
                "expired"
            } else {
                "special_bundle"
            }
        }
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
        if (!alreadyUnlocked) {
            onEntitlementsChanged?.invoke()
        }
        return "equipped"
    }

    fun purchaseStreakFreeze(costXp: Int = PersonalizationCatalog.STREAK_FREEZE_COST_XP): Boolean {
        val current = _uiState.value
        if (current.insights.streakFreezes >= MAX_STREAK_SHIELDS) return false
        if (current.spendableXp < costXp) return false
        val nextBalance = current.spendableXp - costXp
        var nextFreezes = (current.insights.streakFreezes + 1).coerceAtMost(MAX_STREAK_SHIELDS)
        _uiState.update {
            it.copy(
                spendableXp = nextBalance,
                insights = it.insights.copy(streakFreezes = nextFreezes)
            )
        }
        mergeJson { json ->
            val prevFreezes = json.optInt("streakFreezes", 0).coerceIn(0, MAX_STREAK_SHIELDS)
            nextFreezes = (prevFreezes + 1).coerceAtMost(MAX_STREAK_SHIELDS)
            json.put("streakFreezes", nextFreezes)
            json.put("xpBalance", nextBalance)
        }
        onStreakShieldsChanged?.invoke(nextFreezes, System.currentTimeMillis())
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
        if (current.insights.streakFreezes >= MAX_STREAK_SHIELDS) return false

        val nextFreezes = (current.insights.streakFreezes + 1).coerceAtMost(MAX_STREAK_SHIELDS)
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
        onStreakShieldsChanged?.invoke(nextFreezes, System.currentTimeMillis())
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
                        unlockedBuddyDesigns = p.unlockedBuddyDesigns +
                            PersonalizationCatalog.BUDDY_DESIGNS.map { it.id },
                        unlockedPromoBadges = p.unlockedPromoBadges + "vip_supporter"
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
        onEntitlementsChanged?.invoke()
    }

    /**
     * Equips a Buddy design if unlocked; never silently unlocks locked designs.
     */
    fun setBuddyDesign(designId: String): Boolean {
        val design = PersonalizationCatalog.buddyDesignById(designId)
        val current = _uiState.value
        if (!PersonalizationCatalog.isBuddyDesignUnlocked(design, current.personalization)) {
            return false
        }
        updateStateAndPersist(
            transform = { st ->
                st.copy(personalization = st.personalization.copy(buddyDesignId = design.id))
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
        return true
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
            "buddy_design" -> PersonalizationCatalog.isBuddyDesignUnlocked(PersonalizationCatalog.buddyDesignById(itemId), p)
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
                unlockedBuddyDesigns = p.unlockedBuddyDesigns + "winter_scarf",
                equippedSkinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                buddyDesignId = "winter_scarf"
            )
            category == "look" -> p.copy(unlockedLooks = p.unlockedLooks + itemId)
            category == "palette" -> p.copy(unlockedPalettes = p.unlockedPalettes + itemId)
            category == "accent" -> p.copy(unlockedAccents = p.unlockedAccents + itemId)
            category == "wallpaper" -> p.copy(unlockedWallpapers = p.unlockedWallpapers + itemId)
            category == "clock" -> p.copy(unlockedClockStyles = p.unlockedClockStyles + itemId)
            category == "sound" -> p.copy(unlockedSounds = p.unlockedSounds + itemId)
            category == "chime" -> p.copy(unlockedChimes = p.unlockedChimes + itemId)
            category == "buddy_design" -> p.copy(
                unlockedBuddyDesigns = p.unlockedBuddyDesigns + itemId,
                buddyDesignId = itemId
            )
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
            category == "buddy_design" -> Unit
        }
        if (!already) {
            onEntitlementsChanged?.invoke()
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
                        unlockedBuddyDesigns = st.personalization.unlockedBuddyDesigns + "winter_scarf",
                        equippedSkinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                        buddyDesignId = "winter_scarf"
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
        runCatching {
            flagsPrefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).commit()
        }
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

    /**
     * Marks an explicit user choice to use StudyFlow offline as a Guest (triggered ONLY when
     * the user taps "Continue as Guest"). Never calls Firebase anonymous sign-in.
     */
    fun startExplicitGuestSession(dailyHours: Int, focusTags: List<String>) {
        val currentGuestId = _uiState.value.personalization.guestId
        val nextGuestId = currentGuestId.ifBlank { generateGuestId() }
        updateStateAndPersist(
            transform = { st ->
                st.copy(
                    personalization = st.personalization.copy(
                        guestId = nextGuestId,
                        hasSeenOnboarding = true
                    )
                )
            },
            persist = { json, st -> writePersonalization(json, st.personalization) }
        )
        completeOnboardingSetup(dailyHours, focusTags)
    }

    /**
     * Clears local session and account cache on Sign Out while keeping the saved language choice.
     * Leaves guestId blank and hasSeenOnboarding = false so reopening while signed out cleanly
     * displays Google Sign-In, Email Sign-In, and Continue as Guest options.
     */
    fun resetForSignOut(keepLanguage: Boolean = true) {
        val prevLang = if (keepLanguage) {
            getSavedLanguageCodeFlag() ?: _uiState.value.personalization.languageCode.ifBlank { "en" }
        } else {
            "en"
        }
        if (keepLanguage) {
            persistLanguageSelectionFlag(prevLang, completed = true)
        }
        resetToFreshGuestState(
            keepLanguageAndOnboarding = keepLanguage,
            assignGuestId = false,
            markOnboardingSeenOnReset = false
        )
    }

    private fun generateGuestId(): String =
        "guest_${UUID.randomUUID().toString().replace("-", "").take(16)}"

    /**
     * Wipes all user-specific local storage synchronously and initializes a brand-new, clean Guest state
     * (0 XP, 0 study time, empty tasks/exams/subjects, default theme + 2 free basic sounds/chimes, fresh guestId).
     * Does NOT trigger cloud upload callbacks.
     */
    fun resetToFreshGuestState(
        keepLanguageAndOnboarding: Boolean = true,
        assignGuestId: Boolean = true,
        markOnboardingSeenOnReset: Boolean = keepLanguageAndOnboarding
    ): String {
        val prevLang = if (keepLanguageAndOnboarding) {
            getSavedLanguageCodeFlag() ?: _uiState.value.personalization.languageCode.ifBlank { "en" }
        } else {
            "en"
        }
        val keepLangFlag = keepLanguageAndOnboarding || hasCompletedLanguageSelectionFlag()
        if (keepLanguageAndOnboarding) {
            persistLanguageSelectionFlag(prevLang, completed = true)
        }
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        val freshGuestId = if (assignGuestId) generateGuestId() else ""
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
                lookId = PersonalizationCatalog.ROYAL_OWL_LIGHT_LOOK_ID,
                paletteId = PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID,
                accentId = PersonalizationCatalog.ROYAL_OWL_ACCENT_ID,
                wallpaperId = PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID,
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
                unlockedBuddyDesigns = setOf("classic_bot"),
                equippedSkinId = "classic",
                buddyDesignId = "classic_bot",
                hasSeenOnboarding = markOnboardingSeenOnReset,
                tourCompleted = markOnboardingSeenOnReset,
                permissionsSetupSeen = markOnboardingSeenOnReset,
                hasSelectedLanguage = keepLangFlag,
                guestId = freshGuestId
            )
            val cleanInsights = buildInsightsSnapshot(
                root = JSONObject(),
                currentStreak = 0,
                lifetimeXp = 0,
                dailyGoalMinutes = DEFAULT_DAILY_GOAL_MINUTES,
                subjects = emptyList()
            )
            val freshState = StudyFlowUiState(
                activeTab = StudyTab.TIMER,
                isDarkTheme = false,
                todayMinutes = 0,
                sessionsToday = 0,
                dailyGoalMinutes = DEFAULT_DAILY_GOAL_MINUTES,
                streakDays = 0,
                lifetimeXp = 0,
                dailyXp = 0,
                dailyXpCap = XpCalculator.dailyXpCapForGoal(DEFAULT_DAILY_GOAL_MINUTES),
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
            _dailyGoalMinutes.value = DEFAULT_DAILY_GOAL_MINUTES
            _uiState.value = freshState

            val guestRoot = JSONObject().apply {
                put("theme", "light")
                put("dailyGoalMinutes", DEFAULT_DAILY_GOAL_MINUTES)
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
        val prevLang = getSavedLanguageCodeFlag() ?: _uiState.value.personalization.languageCode.ifBlank { "en" }
        persistLanguageSelectionFlag(prevLang, completed = true)
        val prevCloud = _uiState.value.cloudAccount
        val notifPrompted = try { prefs.getBoolean("sf_notif_prompted", false) } catch (_: Throwable) { false }
        suppressAutoSync = true
        try {
            timerAnchorElapsedMs = 0L
            timerAnchorSeconds = 0
            lastKnownDayKey = currentDayKey()
            prefs.edit().clear().commit()
            clearThemeFlags()
            clearDailyTargetFlags()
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
                dailyGoalMinutes = DEFAULT_DAILY_GOAL_MINUTES,
                subjects = emptyList()
            )
            _dailyGoalMinutes.value = DEFAULT_DAILY_GOAL_MINUTES
            _uiState.value = StudyFlowUiState(
                activeTab = StudyTab.TIMER,
                insights = cleanInsights,
                personalization = cleanPersonalization,
                cloudAccount = prevCloud
            )
            val root = JSONObject().apply {
                put("theme", "light")
                put("dailyGoalMinutes", DEFAULT_DAILY_GOAL_MINUTES)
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
            clearThemeFlags()
            clearDailyTargetFlags()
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
            _dailyGoalMinutes.value = _uiState.value.dailyGoalMinutes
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
            try {
                flagsPrefs.edit().clear().commit()
            } catch (_: Throwable) {
            }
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
            _dailyGoalMinutes.value = _uiState.value.dailyGoalMinutes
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
            put("unlockedBuddyDesigns", setToJsonArray(p.unlockedBuddyDesigns))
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
            put("pinnedExamId", p.pinnedExamId.orEmpty())
            put("anchorTaskId", p.anchorTaskId.orEmpty())
            put("anchorTaskTitle", p.anchorTaskTitle.orEmpty())
            put("anchorTaskDayKey", p.anchorTaskDayKey.orEmpty())
            put("anchorTaskCompleted", p.anchorTaskCompleted)
            put("dynamicSkyTintEnabled", p.dynamicSkyTintEnabled)
            put("ambientParticlesEnabled", p.ambientParticlesEnabled)
            put("recoveryBalanceMinutes", p.recoveryBalanceMinutes)
            put("recoveryLastEvaluatedDayKey", p.recoveryLastEvaluatedDayKey)
            put("recoveryClearedWeekendKey", p.recoveryClearedWeekendKey)
            put("comebackBadgeEarnedCount", p.comebackBadgeEarnedCount)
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
        val parsedRemote = try {
            if (!remoteJson.isNullOrBlank()) JSONObject(remoteJson) else null
        } catch (_: Exception) {
            null
        }
        val localExisting = if (!strictReplace) {
            try {
                val raw = safeGetString(prefs, KEY_STATE_JSON)
                if (!raw.isNullOrBlank()) JSONObject(raw) else null
            } catch (_: Exception) {
                null
            }
        } else {
            null
        }
        val mergedRoot = when {
            parsedRemote == null || parsedRemote.length() == 0 -> null
            localExisting != null && localExisting.length() > 0 -> CloudStateMerger.mergeDeviceStates(localExisting, parsedRemote)
            else -> parsedRemote
        }
        suppressAutoSync = true
        try {
            if (strictReplace && mergedRoot != null && mergedRoot.length() > 0) {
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
                val localP = _uiState.value.personalization
                val effectivePro = if (strictReplace) {
                    remoteProUnlocked || pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
                } else {
                    localPro || remoteProUnlocked || pObj.optBoolean("proUnlocked", pObj.optBoolean("allLooksUnlocked", false))
                }
                pObj.put("allLooksUnlocked", effectivePro || (!strictReplace && localP.allLooksUnlocked))
                pObj.put("proUnlocked", effectivePro)
                if (!strictReplace) {
                    // Permanent purchases/unlocks are strictly monotonic: a stale cloud JSON must never revoke owned items.
                    pObj.put("unlockedLooks", setToJsonArray(readStringSet(pObj, "unlockedLooks") + localP.unlockedLooks))
                    pObj.put("unlockedPalettes", setToJsonArray(readStringSet(pObj, "unlockedPalettes") + localP.unlockedPalettes))
                    pObj.put("unlockedAccents", setToJsonArray(readStringSet(pObj, "unlockedAccents") + localP.unlockedAccents))
                    pObj.put("unlockedWallpapers", setToJsonArray(readStringSet(pObj, "unlockedWallpapers") + localP.unlockedWallpapers))
                    pObj.put("unlockedClockStyles", setToJsonArray(readStringSet(pObj, "unlockedClockStyles") + localP.unlockedClockStyles))
                    pObj.put("unlockedSounds", setToJsonArray(readStringSet(pObj, "unlockedSounds") + localP.unlockedSounds))
                    pObj.put("unlockedChimes", setToJsonArray(readStringSet(pObj, "unlockedChimes") + localP.unlockedChimes))
                    pObj.put("unlockedSkins", setToJsonArray(readStringSet(pObj, "unlockedSkins") + localP.unlockedSkins))
                    pObj.put("unlockedBuddyDesigns", setToJsonArray(readStringSet(pObj, "unlockedBuddyDesigns") + localP.unlockedBuddyDesigns))
                    pObj.put("unlockedPromoBadges", setToJsonArray(readStringSet(pObj, "unlockedPromoBadges") + localP.unlockedPromoBadges))
                }
                val remoteHadOnboarding = pObj.optBoolean("hasSeenOnboarding", false)
                pObj.put("guestId", "")
                pObj.put("hasSeenOnboarding", true)
                pObj.put("hasSelectedLanguage", true)
                // Never let a remote sync reset a completed tour, and mark tour done when restoring a returning cloud account.
                val preservedTourCompleted = pObj.optBoolean("tourCompleted", false) ||
                    localP.tourCompleted ||
                    runCatching { flagsPrefs.getBoolean(KEY_TOUR_COMPLETED, false) }.getOrDefault(false)
                val isReturningAccount = mergedRoot.optInt("xp", 0) > 0 ||
                    pObj.optString("username", "").isNotBlank() ||
                    remoteHadOnboarding ||
                    pObj.optBoolean("profileCompleted", false) ||
                    (mergedRoot.optJSONArray("sessionHistory")?.length() ?: 0) > 0 ||
                    (mergedRoot.optJSONArray("tasks")?.length() ?: 0) > 0
                val resolvedTourCompleted = preservedTourCompleted || isReturningAccount
                pObj.put("tourCompleted", resolvedTourCompleted)
                if (resolvedTourCompleted) {
                    runCatching { flagsPrefs.edit().putBoolean(KEY_TOUR_COMPLETED, true).commit() }
                }
                val savedLang = getSavedLanguageCodeFlag()
                if (!savedLang.isNullOrBlank() && pObj.optString("languageCode", "").isBlank()) {
                    pObj.put("languageCode", savedLang)
                }
                mergedRoot.put("personalization", pObj)

                // Guard against stale remote state JSON resetting a newer local daily study target
                val localHadTarget = !strictReplace && hasSavedDailyTarget()
                val localTargetHours = _uiState.value.planner.dailyHoursLimit.coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
                val localTargetUpdatedAt = if (strictReplace) 0L else getDailyTargetUpdatedAtMs()
                val remoteTargetUpdatedAt = mergedRoot.optLong("dailyTargetUpdatedAtMs", 0L)
                val remoteHasTarget = mergedRoot.has("plannerDailyHours") || mergedRoot.has("dailyGoalMinutes")
                if (localHadTarget && (!remoteHasTarget || localTargetUpdatedAt >= remoteTargetUpdatedAt)) {
                    val syncedMins = Math.round(localTargetHours * 60f).coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
                    mergedRoot.put("plannerDailyHours", localTargetHours.toDouble())
                    mergedRoot.put("dailyGoalMinutes", syncedMins)
                    mergedRoot.put("dailyTargetUpdatedAtMs", localTargetUpdatedAt)
                    persistDailyTargetPrefsOnly(localTargetHours, localTargetUpdatedAt)
                } else if (remoteHasTarget) {
                    val rawHours = if (mergedRoot.has("plannerDailyHours")) {
                        mergedRoot.optDouble("plannerDailyHours", DEFAULT_DAILY_TARGET_HOURS.toDouble())
                            .toFloat()
                    } else {
                        mergedRoot.optInt("dailyGoalMinutes", DEFAULT_DAILY_GOAL_MINUTES) / 60f
                    }
                    val rHours = (Math.round(rawHours * 2f) / 2f)
                        .coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat())
                    val rMins = Math.round(rHours * 60f).coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
                    mergedRoot.put("plannerDailyHours", rHours.toDouble())
                    mergedRoot.put("dailyGoalMinutes", rMins)
                    persistDailyTargetPrefsOnly(rHours, remoteTargetUpdatedAt.coerceAtLeast(1L))
                }

                // Guard against stale remote state JSON reverting a newer local theme/palette/accent/wallpaper.
                val localHadTheme = !strictReplace && hasSavedThemeFlag()
                val localThemeUpdatedAt = if (strictReplace) 0L else getSavedThemeUpdatedAtMs()
                val remoteThemeUpdatedAt = mergedRoot.optLong("themeUpdatedAtMs", 0L)
                val remoteHasTheme = mergedRoot.has("theme") ||
                    pObj.optString("paletteId", "").isNotBlank() ||
                    pObj.optString("wallpaperId", "").isNotBlank()
                if (localHadTheme && (!remoteHasTheme || localThemeUpdatedAt >= remoteThemeUpdatedAt)) {
                    val curSt = _uiState.value
                    val curP = curSt.personalization
                    mergedRoot.put("theme", if (curSt.isDarkTheme) "dark" else "light")
                    mergedRoot.put("themeUpdatedAtMs", localThemeUpdatedAt)
                    pObj.put("lookId", curP.lookId)
                    pObj.put("paletteId", curP.paletteId)
                    pObj.put("accentId", curP.accentId)
                    pObj.put("wallpaperId", curP.wallpaperId)
                    mergedRoot.put("personalization", pObj)
                } else if (remoteHasTheme) {
                    val rPaletteId = pObj.optString("paletteId", PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID).ifBlank { PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID }
                    val rAccentId = pObj.optString("accentId", PersonalizationCatalog.ROYAL_OWL_ACCENT_ID).ifBlank { PersonalizationCatalog.ROYAL_OWL_ACCENT_ID }
                    val rWallpaperId = pObj.optString("wallpaperId", PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID).ifBlank { PersonalizationCatalog.ROYAL_OWL_LIGHT_THEME_ID }
                    val rIsDark = if (mergedRoot.has("theme") && mergedRoot.optString("theme", "").isNotBlank()) {
                        mergedRoot.optString("theme", "light").lowercase(Locale.ROOT) == "dark"
                    } else {
                        PersonalizationCatalog.paletteById(rPaletteId).isDark
                    }
                    val rLookId = pObj.optString("lookId", if (rIsDark) PersonalizationCatalog.ROYAL_OWL_DARK_LOOK_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_LOOK_ID)
                        .ifBlank { if (rIsDark) PersonalizationCatalog.ROYAL_OWL_DARK_LOOK_ID else PersonalizationCatalog.ROYAL_OWL_LIGHT_LOOK_ID }
                    mergedRoot.put("theme", if (rIsDark) "dark" else "light")
                    persistThemeFlags(
                        isDark = rIsDark,
                        lookId = rLookId,
                        paletteId = rPaletteId,
                        accentId = rAccentId,
                        wallpaperId = rWallpaperId,
                        updatedAtMs = remoteThemeUpdatedAt.coerceAtLeast(1L)
                    )
                }

                prefs.edit().putString(KEY_STATE_JSON, mergedRoot.toString()).commit()
                val restored = loadInitialState().copy(
                    activeTab = currentTab,
                    cloudAccount = currentCloud,
                    leaderboardEntries = if (strictReplace) emptyList() else _uiState.value.leaderboardEntries,
                    studyRoom = if (strictReplace) null else _uiState.value.studyRoom,
                    incomingNudge = if (strictReplace) null else _uiState.value.incomingNudge,
                    lastCompletedSession = if (strictReplace) null else _uiState.value.lastCompletedSession,
                    welcomeBackPrompt = if (strictReplace) false else _uiState.value.welcomeBackPrompt
                )
                _dailyGoalMinutes.value = restored.dailyGoalMinutes
                _uiState.value = restored
                syncAllReminders()
            } else if (remoteProUnlocked && !localPro) {
                unlockAllLooks()
            }
        } finally {
            suppressAutoSync = false
        }
    }

    /**
     * Restores cloud profile fields (`@username`, displayName, gender, studyTrack, dailyTarget)
     * plus all permanent purchases/unlocks and milestones fetched from `users/{uid}` and
     * `users/{uid}/studyflow/profile` right after authentication succeeds.
     * NEVER overwrites a newer local daily target or revokes any owned item!
     */
    fun applyRemoteProfileIfPresent(profile: RemoteProfilePayload?) {
        profile ?: return
        val beforeState = _uiState.value
        val cur = beforeState.personalization
        val nextDisplay = profile.displayName.ifBlank { cur.displayName }
        val nextUser = profile.username.ifBlank { cur.username }
        val nextGender = profile.gender.ifBlank { cur.gender }
        val nextTrack = profile.studyTrack.ifBlank { cur.studyTrack }

        val remoteTargetHours = profile.dailyTargetHours
            ?: profile.dailyGoalMinutes?.let { (it / 60f) }
            ?: profile.dailyGoalHours?.toFloat()
        val remoteHasValidGoal = remoteTargetHours != null && remoteTargetHours in 1f..XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat()
        val localHasSavedTarget = hasSavedDailyTarget()
        val localTargetUpdatedAt = getDailyTargetUpdatedAtMs()
        val shouldApplyRemoteGoal = remoteHasValidGoal && (
            !localHasSavedTarget ||
                (profile.dailyTargetUpdatedAtMs > 0L && profile.dailyTargetUpdatedAtMs > localTargetUpdatedAt)
            )
        val safeRemoteHours = (remoteTargetHours ?: DEFAULT_DAILY_TARGET_HOURS)
            .let { (Math.round(it * 2f) / 2f).coerceIn(1f, XpCalculator.MAX_DAILY_GOAL_HOURS.toFloat()) }
        val nextGoalMins = (safeRemoteHours * 60f).toInt().coerceIn(60, XpCalculator.MAX_DAILY_GOAL_MINUTES)
        val appliedTimestamp = if (profile.dailyTargetUpdatedAtMs > 0L) profile.dailyTargetUpdatedAtMs else System.currentTimeMillis()

        val mergedPro = cur.proUnlocked || profile.proUnlocked
        val mergedAllLooks = cur.allLooksUnlocked || profile.proUnlocked
        val mergedLooks = cur.unlockedLooks + profile.unlockedLooks
        val mergedPalettes = cur.unlockedPalettes + profile.unlockedPalettes
        val mergedAccents = cur.unlockedAccents + profile.unlockedAccents
        val mergedWallpapers = cur.unlockedWallpapers + profile.unlockedWallpapers
        val mergedClocks = cur.unlockedClockStyles + profile.unlockedClockStyles
        val mergedSounds = cur.unlockedSounds + profile.unlockedSounds
        val mergedChimes = cur.unlockedChimes + profile.unlockedChimes
        val mergedSkins = cur.unlockedSkins + profile.unlockedSkins
        val mergedBuddyDesigns = cur.unlockedBuddyDesigns + profile.unlockedBuddyDesigns
        val mergedPromoBadges = cur.unlockedPromoBadges + profile.unlockedPromoBadges

        val nextLifetimeXp = maxOf(beforeState.lifetimeXp, profile.xp.coerceAtLeast(0))
        val shouldRestoreCoins = (beforeState.lifetimeXp == 0 && beforeState.spendableXp == 0 && profile.coins > 0) ||
            (profile.xp > beforeState.lifetimeXp)
        val nextSpendableXp = if (shouldRestoreCoins) {
            maxOf(beforeState.spendableXp, profile.coins.coerceAtLeast(0))
        } else {
            beforeState.spendableXp
        }
        val nextStreak = maxOf(beforeState.streakDays, profile.streak.coerceAtLeast(0))
        val nextBestStreak = maxOf(beforeState.insights.longestStreakDays, profile.bestStreak.coerceAtLeast(0), nextStreak)
        val nextShields = profile.streakShields?.let {
            maxOf(beforeState.insights.streakFreezes, it).coerceIn(0, MAX_STREAK_SHIELDS)
        } ?: beforeState.insights.streakFreezes
        val nextRecoveryMins = maxOf(cur.recoveryBalanceMinutes, profile.recoveryBalanceMinutes.coerceAtLeast(0)).coerceIn(0, 600)
        val nextComebackCount = maxOf(cur.comebackBadgeEarnedCount, profile.comebackBadgeEarnedCount.coerceAtLeast(0))

        val remoteHasThemeInProfile = !profile.theme.isNullOrBlank() ||
            !profile.paletteId.isNullOrBlank() ||
            !profile.wallpaperId.isNullOrBlank()
        val localHasSavedTheme = hasSavedThemeFlag()
        val localThemeUpdatedAt = getSavedThemeUpdatedAtMs()
        val shouldApplyRemoteTheme = remoteHasThemeInProfile && (
            !localHasSavedTheme ||
                (profile.themeUpdatedAtMs > 0L && profile.themeUpdatedAtMs > localThemeUpdatedAt)
            )
        val rPaletteId = profile.paletteId?.takeIf { it.isNotBlank() } ?: cur.paletteId
        val rAccentId = profile.accentId?.takeIf { it.isNotBlank() } ?: cur.accentId
        val rWallpaperId = profile.wallpaperId?.takeIf { it.isNotBlank() } ?: cur.wallpaperId
        val rIsDark = when {
            profile.theme?.lowercase(Locale.ROOT) == "dark" -> true
            profile.theme?.lowercase(Locale.ROOT) == "light" -> false
            !profile.paletteId.isNullOrBlank() -> PersonalizationCatalog.paletteById(rPaletteId).isDark
            else -> beforeState.isDarkTheme
        }
        val rLookId = profile.lookId?.takeIf { it.isNotBlank() } ?: cur.lookId
        val appliedThemeTs = if (profile.themeUpdatedAtMs > 0L) profile.themeUpdatedAtMs else System.currentTimeMillis()

        val milestonesOrGoalChanged = shouldApplyRemoteGoal ||
            shouldApplyRemoteTheme ||
            nextLifetimeXp != beforeState.lifetimeXp ||
            nextSpendableXp != beforeState.spendableXp ||
            nextStreak != beforeState.streakDays ||
            nextBestStreak != beforeState.insights.longestStreakDays ||
            nextShields != beforeState.insights.streakFreezes ||
            nextRecoveryMins != cur.recoveryBalanceMinutes ||
            nextComebackCount != cur.comebackBadgeEarnedCount

        suppressAutoSync = true
        try {
            if (shouldApplyRemoteGoal) {
                persistDailyTargetPrefsOnly(safeRemoteHours, appliedTimestamp)
            }
            if (shouldApplyRemoteTheme) {
                persistThemeFlags(
                    isDark = rIsDark,
                    lookId = rLookId,
                    paletteId = rPaletteId,
                    accentId = rAccentId,
                    wallpaperId = rWallpaperId,
                    updatedAtMs = appliedThemeTs
                )
            }
            updateStateAndPersist(
                transform = { st ->
                    val effectiveGoalMins = if (shouldApplyRemoteGoal) nextGoalMins else st.dailyGoalMinutes
                    val stP = st.personalization
                    st.copy(
                        isDarkTheme = if (shouldApplyRemoteTheme) rIsDark else st.isDarkTheme,
                        lifetimeXp = maxOf(st.lifetimeXp, nextLifetimeXp),
                        spendableXp = if (shouldRestoreCoins) maxOf(st.spendableXp, nextSpendableXp) else st.spendableXp,
                        streakDays = maxOf(st.streakDays, nextStreak),
                        dailyGoalMinutes = effectiveGoalMins,
                        dailyXpCap = XpCalculator.dailyXpCapForGoal(effectiveGoalMins),
                        insights = st.insights.copy(
                            longestStreakDays = maxOf(st.insights.longestStreakDays, nextBestStreak),
                            streakFreezes = maxOf(st.insights.streakFreezes, nextShields).coerceIn(0, MAX_STREAK_SHIELDS)
                        ),
                        planner = if (shouldApplyRemoteGoal) {
                            st.planner.copy(
                                dailyHoursLimit = safeRemoteHours,
                                generatedBlocks = generateAdaptiveStudyBlocks(
                                    dailyHoursLimit = safeRemoteHours,
                                    restDays = st.planner.restDays,
                                    targets = st.planner.targets
                                )
                            )
                        } else {
                            st.planner
                        },
                        personalization = stP.copy(
                            lookId = if (shouldApplyRemoteTheme) rLookId else stP.lookId,
                            paletteId = if (shouldApplyRemoteTheme) rPaletteId else stP.paletteId,
                            accentId = if (shouldApplyRemoteTheme) rAccentId else stP.accentId,
                            wallpaperId = if (shouldApplyRemoteTheme) rWallpaperId else stP.wallpaperId,
                            displayName = nextDisplay,
                            username = nextUser,
                            gender = nextGender,
                            studyTrack = nextTrack,
                            profileCompleted = stP.profileCompleted || profile.profileCompleted || nextUser.isNotBlank(),
                            allLooksUnlocked = stP.allLooksUnlocked || mergedPro || mergedAllLooks,
                            unlockedLooks = stP.unlockedLooks + mergedLooks,
                            unlockedPalettes = stP.unlockedPalettes + mergedPalettes,
                            unlockedAccents = stP.unlockedAccents + mergedAccents,
                            unlockedWallpapers = stP.unlockedWallpapers + mergedWallpapers,
                            unlockedClockStyles = stP.unlockedClockStyles + mergedClocks,
                            unlockedSounds = stP.unlockedSounds + mergedSounds,
                            unlockedChimes = stP.unlockedChimes + mergedChimes,
                            unlockedSkins = stP.unlockedSkins + mergedSkins,
                            unlockedBuddyDesigns = stP.unlockedBuddyDesigns + mergedBuddyDesigns,
                            unlockedPromoBadges = stP.unlockedPromoBadges + mergedPromoBadges,
                            recoveryBalanceMinutes = maxOf(stP.recoveryBalanceMinutes, nextRecoveryMins).coerceIn(0, 600),
                            comebackBadgeEarnedCount = maxOf(stP.comebackBadgeEarnedCount, nextComebackCount)
                        )
                    )
                },
                persist = { json, st ->
                    if (shouldApplyRemoteGoal) {
                        json.put("dailyGoalMinutes", st.dailyGoalMinutes)
                        json.put("plannerDailyHours", safeRemoteHours.toDouble())
                        json.put("dailyTargetUpdatedAtMs", appliedTimestamp)
                    }
                    if (shouldApplyRemoteTheme) {
                        json.put("theme", if (st.isDarkTheme) "dark" else "light")
                        json.put("themeUpdatedAtMs", appliedThemeTs)
                    }
                    json.put("xp", maxOf(json.optInt("xp", 0), st.lifetimeXp))
                    json.put("xpBalance", if (shouldRestoreCoins) maxOf(json.optInt("xpBalance", 0), st.spendableXp) else st.spendableXp)
                    json.put("streak", maxOf(json.optInt("streak", 0), st.streakDays))
                    val mergedLongest = maxOf(json.optInt("longestStreak", 0), json.optInt("bestStreak", 0), st.insights.longestStreakDays)
                    json.put("longestStreak", mergedLongest)
                    json.put("bestStreak", mergedLongest)
                    json.put("streakFreezes", maxOf(json.optInt("streakFreezes", 0), st.insights.streakFreezes).coerceIn(0, MAX_STREAK_SHIELDS))
                    writePersonalization(json, st.personalization)
                }
            )
            _dailyGoalMinutes.value = _uiState.value.dailyGoalMinutes
            if (milestonesOrGoalChanged) {
                refreshInsights()
            }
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
            val snap = _uiState.value
            com.mayank.studyflow.widgets.StudyFlowWidgetUpdater.saveSnapshot(
                context = appContext,
                dateKey = currentDayKey(),
                todayMinutes = snap.todayMinutes,
                dailyGoalMinutes = snap.dailyGoalMinutes,
                streakDays = snap.streakDays
            )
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
        val sessionToken = safeGetString(prefs, KEY_ACTIVE_SESSION_TOKEN)
            ?.takeIf { it.isNotBlank() }
            ?: "sess_tok_${UUID.randomUUID()}"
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
                .putString(KEY_ACTIVE_SESSION_TOKEN, sessionToken)
                .commit()
        } catch (_: Throwable) {
        }
        if (t.mode != TimerMode.COUNT_UP && endEpochMs > nowMs + 500L) {
            val isBreak = t.mode == TimerMode.BREAK
            val title = if (isBreak) "Break is over" else "Focus session complete!"
            val body = if (isBreak) {
                "Ready for your next focus sprint?"
            } else {
                t.selectedTaskTitle?.takeIf { it.isNotBlank() }?.let { "Finished: $it. Open StudyFlow to log your session." }
                    ?: "Great work! Open StudyFlow to save your session."
            }
            runCatching { NotificationHelper.scheduleTimerEndAlarm(appContext, endEpochMs, isBreak, title, body) }
        } else {
            runCatching { NotificationHelper.cancelTimerEndAlarm(appContext) }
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
        runCatching { NotificationHelper.cancelTimerEndAlarm(appContext) }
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
                .remove(KEY_ACTIVE_SESSION_TOKEN)
                .commit()
        } catch (_: Throwable) {
        }
        runCatching { NotificationHelper.cancelTimerEndAlarm(appContext) }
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
            val targetMins = (totalSeconds / 60).coerceAtLeast(1)
            _uiState.update { st ->
                if (st.timer.isRunning) return@update st
                st.copy(
                    timer = st.timer.copy(
                        mode = mode,
                        focusDurationMinutes = if (mode == TimerMode.FOCUS) targetMins.coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES) else st.timer.focusDurationMinutes,
                        breakDurationMinutes = if (mode == TimerMode.BREAK) targetMins.coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES) else st.timer.breakDurationMinutes,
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
                val realEndMs = (startEpochMs + maxSec * 1_000L).coerceAtMost(nowMs)
                completeCurrentSession(
                    minutesCompleted = TimerUiState.MAX_COUNT_UP_MINUTES,
                    completedNormally = true,
                    sessionEndTimeMillis = realEndMs
                )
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
                completeCurrentSession(
                    minutesCompleted = targetMins,
                    completedNormally = true,
                    sessionEndTimeMillis = endEpochMs.coerceAtMost(nowMs)
                )
                return true
            }
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = remainingSec
            val isBreak = mode == TimerMode.BREAK
            runCatching {
                NotificationHelper.scheduleTimerEndAlarm(
                    appContext,
                    endEpochMs,
                    isBreak,
                    if (isBreak) "Break is over" else "Focus session complete!",
                    if (isBreak) "Ready for your next focus sprint?" else "Great work! Open StudyFlow to save your session."
                )
            }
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
        } catch (t: Throwable) {
            android.util.Log.e("StudyFlowStateStore", "mergeJson failed to parse existing state JSON; aborting overwrite", t)
            return
        }
        try {
            mutator(root)
            if (!suppressAutoSync) {
                root.put("stateUpdatedAtMs", System.currentTimeMillis())
            }
            prefs.edit().putString(KEY_STATE_JSON, root.toString()).commit()
        } catch (t: Throwable) {
            android.util.Log.e("StudyFlowStateStore", "mergeJson failed to commit state JSON", t)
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
        const val DEFAULT_DAILY_TARGET_HOURS = 4f
        const val DEFAULT_DAILY_GOAL_MINUTES = 240
        private const val KEY_DAILY_GOAL_MINUTES = "daily_goal_minutes"
        private const val KEY_DAILY_TARGET_HOURS = "daily_target_hours_v1"
        private const val KEY_DAILY_TARGET_UPDATED_AT_MS = "daily_target_updated_at_ms_v1"
        private const val KEY_HAS_SAVED_DAILY_TARGET = "has_saved_daily_target_v1"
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
        private const val KEY_ACTIVE_SESSION_TOKEN = "timer_active_session_token"
        private const val KEY_LAST_LOGGED_SESSION_TOKEN = "timer_last_logged_session_token"
        private const val REMINDER_PREFS_NAME = "studyflow_reminders_prefs"
        private const val KEY_REMINDERS_JSON = "reminders_json"
        private const val APP_FLAGS_PREFS_NAME = "studyflow_app_flags_prefs"
        private const val KEY_HAS_COMPLETED_LANGUAGE_SELECTION = "sf_has_completed_language_selection"
        private const val KEY_SELECTED_LANGUAGE_CODE = "sf_selected_language_code"
        private const val KEY_TOUR_COMPLETED = "sf_tour_completed"
        private const val KEY_HAS_SAVED_THEME = "sf_has_saved_theme"
        private const val KEY_THEME_IS_DARK = "sf_theme_is_dark"
        private const val KEY_THEME_LOOK_ID = "sf_theme_look_id"
        private const val KEY_THEME_PALETTE_ID = "sf_theme_palette_id"
        private const val KEY_THEME_ACCENT_ID = "sf_theme_accent_id"
        private const val KEY_THEME_WALLPAPER_ID = "sf_theme_wallpaper_id"
        private const val KEY_THEME_UPDATED_AT_MS = "sf_theme_updated_at_ms"
        private const val MAX_SESSION_HISTORY = 200

        const val MIN_BUDDY_OFFSET_DP = -280f
        const val MAX_BUDDY_OFFSET_DP = 0f
        const val MAX_STREAK_SHIELDS = 2
    }
}
