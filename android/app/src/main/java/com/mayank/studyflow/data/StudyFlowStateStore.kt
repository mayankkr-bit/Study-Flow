package com.mayank.studyflow.data

import android.content.Context
import android.os.SystemClock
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

    private fun loadInitialState(): StudyFlowUiState {
        val raw = prefs.getString(KEY_STATE_JSON, null)
        val root = try {
            if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject()
        } catch (_: Exception) {
            JSONObject()
        }

        val todayKey = currentDayKey()
        val todayMinutes = readTodayMinutes(root, todayKey)
        val sessionsToday = readTodaySessions(root, todayKey)
        val dailyGoalMinutes = root.optInt("dailyGoalMinutes", 180).coerceIn(15, 720)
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

        val focusMinutes = root.optInt("focusMinutes", 25)
            .coerceIn(TimerUiState.MIN_FOCUS_MINUTES, TimerUiState.MAX_FOCUS_MINUTES)
        val breakMinutes = root.optInt("breakMinutes", 10)
            .coerceIn(TimerUiState.MIN_BREAK_MINUTES, TimerUiState.MAX_BREAK_MINUTES)
        val clockStyleKey = root.optString("clockStyle", ClockStyle.CLASSIC_RING.key)
        val clockStyle = ClockStyle.entries.firstOrNull { it.key == clockStyleKey } ?: ClockStyle.CLASSIC_RING
        val clockFontKey = root.optString("clockFont", ClockFont.SANS.key)
        val clockFont = ClockFont.entries.firstOrNull { it.key == clockFontKey } ?: ClockFont.SANS
        val ambientKey = root.optString("ambientSound", AmbientSound.OFF.key)
        val ambientSound = AmbientSound.entries.firstOrNull { it.key == ambientKey } ?: AmbientSound.OFF
        val ambientVolume = root.optDouble("ambientVolume", 0.55).toFloat().coerceIn(0f, 1f)
        val chimeKey = root.optString("chimeTone", ChimeTone.SOFT_BELL.key)
        val chimeTone = ChimeTone.entries.firstOrNull { it.key == chimeKey } ?: ChimeTone.SOFT_BELL
        val autoPomodoro = root.optBoolean("autoPomodoro", false)
        val selectedSubjectId = root.optString("selectedSubjectId", "").ifBlank { null }

        val subjects = readSubjects(root)
        val tasks = readTasks(root)
        val reminderCount = readReminderCount()

        val validSelectedSubject = if (subjects.any { it.id == selectedSubjectId }) selectedSubjectId else null

        return StudyFlowUiState(
            activeTab = activeTab,
            isDarkTheme = isDark,
            todayMinutes = todayMinutes,
            sessionsToday = sessionsToday,
            dailyGoalMinutes = dailyGoalMinutes,
            streakDays = streakDays,
            lifetimeXp = lifetimeXp,
            dailyXp = dailyXp,
            dailyXpCap = 400,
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
                selectedSubjectId = validSelectedSubject
            )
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
            list.add(
                FocusTaskOption(
                    id = id,
                    title = title,
                    subjectId = subjectId,
                    durationMinutes = duration,
                    completed = completed
                )
            )
        }
        return list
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
        _uiState.update { current ->
            val t = current.timer
            if (t.isRunning) return@update current
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = if (t.mode == TimerMode.COUNT_UP) t.elapsedSeconds else t.remainingSeconds
            current.copy(
                timer = t.copy(
                    isRunning = true,
                    isPaused = false
                )
            )
        }
    }

    fun pauseTimer() {
        _uiState.update { current ->
            val t = current.timer
            if (!t.isRunning) return@update current
            current.copy(
                timer = t.copy(
                    isRunning = false,
                    isPaused = true
                )
            )
        }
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

    private fun completeCurrentSession(minutesCompleted: Int) {
        val todayKey = currentDayKey()
        val prevState = _uiState.value
        val t = prevState.timer
        val isStudyMode = t.mode == TimerMode.FOCUS || t.mode == TimerMode.COUNT_UP
        val subjectName = prevState.subjects.firstOrNull { it.id == t.selectedSubjectId }?.name

        val xpRaw = if (isStudyMode) (minutesCompleted * 2).coerceAtLeast(5) else 0
        val remainingDailyXp = (prevState.dailyXpCap - prevState.dailyXp).coerceAtLeast(0)
        val xpEarned = xpRaw.coerceAtMost(remainingDailyXp)

        val newTodayMinutes = if (isStudyMode) prevState.todayMinutes + minutesCompleted else prevState.todayMinutes
        val newSessionsToday = if (isStudyMode) prevState.sessionsToday + 1 else prevState.sessionsToday
        val newLifetimeXp = prevState.lifetimeXp + xpEarned
        val newSpendableXp = prevState.spendableXp + xpEarned
        val newDailyXp = prevState.dailyXp + xpEarned

        var newStreak = prevState.streakDays
        if (isStudyMode) {
            val raw = prefs.getString(KEY_STATE_JSON, null)
            val root = try { if (!raw.isNullOrBlank()) JSONObject(raw) else JSONObject() } catch (_: Exception) { JSONObject() }
            val lastStudyDate = root.optString("lastStudyDate", "")
            val yesterdayKey = relativeDayKey(-1)
            newStreak = when (lastStudyDate) {
                todayKey -> prevState.streakDays.coerceAtLeast(1)
                yesterdayKey -> (prevState.streakDays + 1).coerceAtLeast(1)
                else -> 1
            }
        }

        val summary = SessionCompleteSummary(
            mode = t.mode,
            minutesCompleted = minutesCompleted,
            xpEarned = xpEarned,
            newStreakDays = newStreak,
            subjectName = subjectName,
            taskTitle = t.selectedTaskTitle,
            counted = true
        )

        timerAnchorElapsedMs = 0L
        timerAnchorSeconds = 0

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

        _uiState.update { st ->
            st.copy(
                todayMinutes = newTodayMinutes,
                sessionsToday = newSessionsToday,
                streakDays = newStreak,
                lifetimeXp = newLifetimeXp,
                spendableXp = newSpendableXp,
                dailyXp = newDailyXp,
                lastCompletedSession = summary,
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
            mergeJson { json ->
                json.put("todayMinutes", newTodayMinutes)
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
                json.put("lastStudyDate", todayKey)
            }
        }
    }

    fun dismissSessionComplete() {
        _uiState.update { it.copy(lastCompletedSession = null) }
    }

    fun startBreakAfterComplete() {
        _uiState.update { st ->
            val breakSec = st.timer.breakDurationMinutes * 60
            timerAnchorElapsedMs = SystemClock.elapsedRealtime()
            timerAnchorSeconds = breakSec
            st.copy(
                lastCompletedSession = null,
                timer = st.timer.copy(
                    mode = TimerMode.BREAK,
                    remainingSeconds = breakSec,
                    elapsedSeconds = 0,
                    isRunning = true,
                    isPaused = false
                )
            )
        }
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
        mergeJson { json ->
            val arr = JSONArray()
            nextTasks.forEach { task ->
                arr.put(
                    JSONObject().apply {
                        put("id", task.id)
                        put("title", task.title)
                        put("subjectId", task.subjectId.orEmpty())
                        put("durationMinutes", task.durationMinutes)
                        put("completed", task.completed)
                    }
                )
            }
            json.put("tasks", arr)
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

    private fun currentDayKey(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun relativeDayKey(offsetDays: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, offsetDays)
        return SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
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
