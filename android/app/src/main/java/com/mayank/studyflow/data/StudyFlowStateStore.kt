package com.mayank.studyflow.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * SharedPreferences persistence store using the original StudyFlow key schema.
 * Merges only managed keys into [KEY_STATE_JSON] so any existing or future fields
 * stored under `studyflow_step6_v1` remain intact.
 */
class StudyFlowStateStore(context: Context) {

    private val appContext = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val reminderPrefs = appContext.getSharedPreferences(REMINDER_PREFS_NAME, Context.MODE_PRIVATE)

    private val _uiState = MutableStateFlow(loadInitialState())
    val uiState: StateFlow<StudyFlowUiState> = _uiState.asStateFlow()

    private fun loadInitialState(): StudyFlowUiState {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        val todayKey = currentDayKey()
        val todayMinutes = readTodayMinutes(root, todayKey)
        val themeStr = root.optString("theme", "dark").lowercase(Locale.ROOT)
        val isDark = themeStr != "light"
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

        val reminderCount = readReminderCount()

        return StudyFlowUiState(
            activeTab = activeTab,
            isDarkTheme = isDark,
            todayMinutes = todayMinutes,
            streakDays = streakDays,
            lifetimeXp = lifetimeXp,
            dailyXp = dailyXp,
            dailyXpCap = 400,
            spendableXp = spendableXp,
            alertsEnabled = alertsEnabled,
            buddyCollapsed = buddyCollapsed,
            buddyBubbleOpen = false,
            buddyVerticalOffsetDp = buddyOffsetDp,
            reminderCount = reminderCount
        )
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
        return root.optInt("todayMinutes", 0).coerceAtLeast(0)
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

    private fun readReminderCount(): Int {
        val rawReminders = reminderPrefs.getString(KEY_REMINDERS_JSON, null) ?: return 0
        return try {
            val arr = JSONArray(rawReminders)
            var enabled = 0
            for (i in 0 until arr.length()) {
                val obj = arr.optJSONObject(i) ?: continue
                if (obj.optBoolean("enabled", true)) enabled++
            }
            enabled
        } catch (_: Exception) {
            0
        }
    }

    fun selectTab(tab: StudyTab) {
        updateStateAndPersist(
            transform = { it.copy(activeTab = tab, buddyBubbleOpen = false) },
            persist = { json, _ -> json.put("activeTab", tab.key) }
        )
    }

    fun toggleTheme() {
        val nextDark = !_uiState.value.isDarkTheme
        updateStateAndPersist(
            transform = { it.copy(isDarkTheme = nextDark) },
            persist = { json, _ -> json.put("theme", if (nextDark) "dark" else "light") }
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

    private fun mergeJson(mutator: (JSONObject) -> Unit) {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }
        mutator(root)
        prefs.edit().putString(KEY_STATE_JSON, root.toString()).apply()
    }

    private fun currentDayKey(): String {
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
    }

    companion object {
        const val PREFS_NAME = "studyflow_prefs"
        const val KEY_STATE_JSON = "studyflow_step6_v1"
        private const val REMINDER_PREFS_NAME = "studyflow_reminders_prefs"
        private const val KEY_REMINDERS_JSON = "reminders_json"

        const val MIN_BUDDY_OFFSET_DP = -280f
        const val MAX_BUDDY_OFFSET_DP = 0f
    }
}
