package com.mayank.studyflow.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.mayank.studyflow.analytics.StudyFlowAnalytics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.security.MessageDigest
import java.util.Calendar
import java.util.Locale
import java.util.UUID

private val Context.studyFlowDataStore: DataStore<Preferences> by preferencesDataStore(name = "studyflow_store_v3")

class StudyFlowRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateKey = stringPreferencesKey("studyflow_json_state")

    private val _state = MutableStateFlow(StudyFlowState())
    val state: StateFlow<StudyFlowState> = _state.asStateFlow()

    init {
        scope.launch {
            val prefs = context.studyFlowDataStore.data.first()
            val raw = prefs[stateKey]
            if (!raw.isNullOrBlank()) {
                runCatching { decodeState(JSONObject(raw)) }
                    .onSuccess { _state.value = it }
            }
        }
    }

    private fun update(transform: (StudyFlowState) -> StudyFlowState) {
        val next = checkBadges(transform(_state.value))
        _state.value = next
        scope.launch {
            runCatching {
                context.studyFlowDataStore.edit { prefs ->
                    prefs[stateKey] = encodeState(next).toString()
                }
            }
        }
    }

    private fun checkBadges(s: StudyFlowState): StudyFlowState {
        val earned = s.unlockedBadges.toMutableSet()
        var bonusXp = 0
        val totalSes = s.totalSessionsAllTime
        val totalHrs = s.totalMinutesAllTime / 60
        val best = maxOf(s.bestStreak, s.currentStreak)
        val lvl = s.level

        // Check perfect week (7 consecutive days ending today or any 7-day window in sessions)
        val activeDates = s.sessions.filter { it.mode != TimerMode.BREAK }.map { it.dateIso }.toSet()
        var perfectWeek = false
        val cal = Calendar.getInstance()
        var run = 0
        for (i in 0..30) {
            if (formatIsoDate(cal) in activeDates) {
                run++
                if (run >= 7) { perfectWeek = true; break }
            } else run = 0
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }

        val checks = mapOf(
            "ses1" to (totalSes >= 1),
            "ses10" to (totalSes >= 10),
            "ses50" to (totalSes >= 50),
            "ses100" to (totalSes >= 100),
            "streak3" to (best >= 3),
            "streak7" to (best >= 7),
            "streak14" to (best >= 14),
            "streak30" to (best >= 30),
            "hours10" to (totalHrs >= 10),
            "hours50" to (totalHrs >= 50),
            "hours100" to (totalHrs >= 100),
            "hours250" to (totalHrs >= 250),
            "goal" to (s.todayMinutes >= s.dailyGoalMinutes && s.dailyGoalMinutes > 0),
            "scholar" to (lvl >= 4),
            "master" to (lvl >= 5),
            "quests10" to (s.totalDailyQuestsClaimed >= 10),
            "weekly5" to (s.totalWeeklyQuestsClaimed >= 5),
            "perfectw" to perfectWeek
        )
        for (badge in XpConfig.BADGES) {
            if (checks[badge.id] == true && badge.id !in earned) {
                earned.add(badge.id)
                bonusXp += badge.xp
            }
        }
        return if (bonusXp > 0 || earned.size != s.unlockedBadges.size || best != s.bestStreak) {
            s.copy(unlockedBadges = earned, totalXp = s.totalXp + bonusXp, bestStreak = best)
        } else s
    }

    private fun awardXp(s: StudyFlowState, rawXp: Int, respectDailyCap: Boolean = true): StudyFlowState {
        if (rawXp <= 0) return s
        val today = s.todayIso
        val currentDaily = if (s.dailyXpDate == today) s.dailyXpEarned else 0
        val granted = if (respectDailyCap) {
            rawXp.coerceAtMost((XpConfig.DAILY_CAP - currentDaily).coerceAtLeast(0))
        } else rawXp
        return s.copy(
            totalXp = s.totalXp + granted,
            dailyXpEarned = currentDaily + (if (respectDailyCap) granted else 0),
            dailyXpDate = today
        )
    }

    // ---- Onboarding & Language ----
    fun selectLanguage(lang: AppLanguage, markPicked: Boolean = true) = update {
        it.copy(language = lang, languagePicked = markPicked || it.languagePicked)
    }

    fun completeOnboarding(goalMinutes: Int, examTitle: String?, examDateIso: String?, examImportance: ExamImportance) = update { s ->
        val exams = if (!examTitle.isNullOrBlank() && !examDateIso.isNullOrBlank()) {
            s.exams + ExamItem(
                id = UUID.randomUUID().toString(),
                title = examTitle.trim(),
                dateIso = examDateIso.trim(),
                importance = examImportance
            )
        } else s.exams
        s.copy(
            dailyGoalMinutes = goalMinutes.coerceIn(15, 720),
            exams = exams,
            onboardingCompleted = true,
            guideShown = true
        )
    }

    fun markGuideShown() = update { it.copy(guideShown = true, onboardingCompleted = true) }

    // ---- Subjects ----
    fun addSubject(name: String, colorHex: Long) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        val newItem = SubjectItem(UUID.randomUUID().toString(), clean, colorHex)
        update { it.copy(subjects = it.subjects + newItem, activeSubjectId = newItem.id) }
    }

    fun updateSubject(id: String, name: String, colorHex: Long) {
        val clean = name.trim()
        if (clean.isEmpty()) return
        update { s -> s.copy(subjects = s.subjects.map { if (it.id == id) it.copy(name = clean, colorHex = colorHex) else it }) }
    }

    fun deleteSubject(id: String) = update { s ->
        s.copy(
            subjects = s.subjects.filterNot { it.id == id },
            activeSubjectId = if (s.activeSubjectId == id) null else s.activeSubjectId
        )
    }

    fun selectSubject(id: String?) = update { it.copy(activeSubjectId = id) }

    // ---- Tasks & Daily Goal ----
    fun addTask(title: String, targetMinutes: Int, subjectId: String?, dueDateIso: String = "") {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val task = StudyTask(
            id = UUID.randomUUID().toString(),
            title = clean,
            subjectId = subjectId,
            targetMinutes = targetMinutes.coerceIn(5, 360),
            dueDateIso = dueDateIso.ifBlank { _state.value.todayIso }
        )
        update { it.copy(tasks = listOf(task) + it.tasks) }
    }

    fun addTaskAndSelect(title: String, targetMinutes: Int, subjectId: String?) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val task = StudyTask(
            id = UUID.randomUUID().toString(),
            title = clean,
            subjectId = subjectId,
            targetMinutes = targetMinutes.coerceIn(5, 360),
            dueDateIso = _state.value.todayIso
        )
        update { it.copy(tasks = listOf(task) + it.tasks, activeTaskId = task.id, activeSubjectId = subjectId ?: it.activeSubjectId) }
    }

    fun editTask(id: String, title: String, targetMinutes: Int, subjectId: String?, dueDateIso: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        update { s ->
            s.copy(tasks = s.tasks.map {
                if (it.id == id) it.copy(title = clean, targetMinutes = targetMinutes.coerceIn(5, 360), subjectId = subjectId, dueDateIso = dueDateIso)
                else it
            })
        }
    }

    fun toggleTaskCompleted(id: String) = update { s ->
        var xpGain = 0
        val updated = s.tasks.map { t ->
            if (t.id == id) {
                val nowDone = !t.completed
                if (nowDone) xpGain = 10
                t.copy(completed = nowDone)
            } else t
        }
        awardXp(s.copy(tasks = updated), xpGain)
    }

    fun deleteTask(id: String) = update { s ->
        s.copy(
            tasks = s.tasks.filterNot { it.id == id },
            activeTaskId = if (s.activeTaskId == id) null else s.activeTaskId
        )
    }

    fun selectTask(id: String?) = update { s ->
        val found = s.tasks.firstOrNull { it.id == id }
        s.copy(activeTaskId = id, activeSubjectId = found?.subjectId ?: s.activeSubjectId)
    }

    fun setDailyGoal(minutes: Int, title: String? = null) = update { s ->
        s.copy(
            dailyGoalMinutes = minutes.coerceIn(15, 720),
            goalTitle = title?.trim()?.takeIf { it.isNotEmpty() } ?: s.goalTitle
        )
    }

    fun logQuickMinutes(minutes: Int) {
        recordSession(minutes = minutes, mode = TimerMode.FOCUS, taskId = _state.value.activeTaskId, subjectId = _state.value.activeSubjectId, startedAtMs = System.currentTimeMillis())
    }

    // ---- Sessions & Peak Focus Hours ----
    fun recordSession(minutes: Int, mode: TimerMode, taskId: String?, subjectId: String?, startedAtMs: Long = System.currentTimeMillis()) {
        val cleanMin = minutes.coerceAtLeast(1)
        val cal = Calendar.getInstance().apply {
            if (startedAtMs > 0L) timeInMillis = startedAtMs
        }
        val hour = cal.get(Calendar.HOUR_OF_DAY).coerceIn(0, 23)
        val dateIso = formatIsoDate(Calendar.getInstance())
        val session = StudySession(
            id = UUID.randomUUID().toString(),
            dateIso = dateIso,
            minutes = cleanMin,
            mode = mode,
            subjectId = subjectId,
            taskId = taskId,
            startedAtMs = if (startedAtMs > 0L) startedAtMs else System.currentTimeMillis()
        )
        StudyFlowAnalytics.logSessionCompleted(mode.name, cleanMin)
        update { s ->
            val prevToday = s.todayMinutes
            val prevCountup = if (s.dailyXpDate == dateIso) s.dailyCountupMinutes else 0
            val nextHours = s.hourMins.toMutableList().apply {
                while (size < 24) add(0)
                if (mode != TimerMode.BREAK) this[hour] = this[hour] + cleanMin
            }
            var xpRaw = 0
            var nextCountup = prevCountup
            if (mode != TimerMode.BREAK && cleanMin >= XpConfig.MIN_SESSION_MINUTES) {
                val eligibleMins = if (mode == TimerMode.TIMER) {
                    val left = (XpConfig.COUNTUP_DAILY_MINUTE_CAP - prevCountup).coerceAtLeast(0)
                    val used = cleanMin.coerceAtMost(left)
                    nextCountup += used
                    used
                } else cleanMin
                xpRaw += eligibleMins * XpConfig.PER_MINUTE + XpConfig.FULL_SESSION_BONUS
                if (prevToday < s.dailyGoalMinutes && prevToday + cleanMin >= s.dailyGoalMinutes) {
                    xpRaw += XpConfig.DAILY_GOAL_BONUS
                }
            }
            val updatedTasks = if (taskId != null && mode != TimerMode.BREAK) {
                s.tasks.map { if (it.id == taskId) it.copy(loggedMinutes = it.loggedMinutes + cleanMin) else it }
            } else s.tasks
            val withSession = s.copy(
                sessions = listOf(session) + s.sessions,
                tasks = updatedTasks,
                hourMins = nextHours,
                dailyCountupMinutes = nextCountup
            )
            val nextStreak = withSession.currentStreak
            val streakBonus = XpConfig.STREAK_BONUSES[nextStreak] ?: 0
            val withXp = awardXp(withSession, xpRaw + (if (s.currentStreak != nextStreak) streakBonus else 0))
            withXp.copy(bestStreak = maxOf(withXp.bestStreak, nextStreak))
        }
    }

    // ---- Exams ----
    fun addExam(title: String, dateIso: String, timeHhMm: String, subjectId: String?, importance: ExamImportance) {
        val clean = title.trim()
        if (clean.isEmpty() || dateIso.isBlank()) return
        val exam = ExamItem(
            id = UUID.randomUUID().toString(),
            title = clean,
            dateIso = dateIso.trim(),
            timeHhMm = timeHhMm.ifBlank { "09:00" },
            subjectId = subjectId,
            importance = importance
        )
        update { it.copy(exams = (it.exams + exam).sortedBy { e -> e.dateIso }) }
    }

    fun deleteExam(id: String) = update { it.copy(exams = it.exams.filterNot { e -> e.id == id }) }

    // ---- Adaptive Study Planner ----
    fun setPlanConfig(dailyHours: Float, restDays: Set<Int>) = update {
        it.copy(planDailyHours = dailyHours.coerceIn(1f, 12f), planRestDays = restDays)
    }

    fun addPlanSubject(name: String, examDateIso: String, difficulty: PlanDifficulty, hoursNeeded: Int, colorHex: Long) {
        val clean = name.trim()
        if (clean.isEmpty() || examDateIso.isBlank()) return
        val entry = StudyPlanSubject(
            id = UUID.randomUUID().toString(),
            name = clean,
            examDateIso = examDateIso.trim(),
            difficulty = difficulty,
            hoursNeeded = hoursNeeded.coerceIn(1, 200),
            colorHex = colorHex
        )
        update { it.copy(planSubjects = it.planSubjects + entry) }
    }

    fun removePlanSubject(id: String) = update {
        it.copy(planSubjects = it.planSubjects.filterNot { p -> p.id == id })
    }

    fun togglePlanBlockDone(dateIso: String, subjectId: String) = update { s ->
        val key = "$dateIso|$subjectId"
        val next = if (key in s.planCompletedBlocks) s.planCompletedBlocks - key else s.planCompletedBlocks + key
        s.copy(planCompletedBlocks = next)
    }

    fun clearPlan() = update { it.copy(planSubjects = emptyList(), planCompletedBlocks = emptySet()) }

    // ---- Reminders ----
    fun addReminder(title: String, timeHhMm: String) {
        val clean = title.trim()
        if (clean.isEmpty()) return
        val rem = StudyReminder(UUID.randomUUID().toString(), clean, timeHhMm.ifBlank { "08:00" }, true)
        update { it.copy(reminders = it.reminders + rem) }
    }

    fun toggleReminder(id: String) = update { s ->
        s.copy(reminders = s.reminders.map { if (it.id == id) it.copy(enabled = !it.enabled) else it })
    }

    fun deleteReminder(id: String) = update { s ->
        s.copy(reminders = s.reminders.filterNot { it.id == id })
    }

    // ---- Timer & Audio Preferences ----
    fun setLastFocusMinutes(m: Int) = update { it.copy(lastFocusMinutes = m.coerceIn(1, 180)) }
    fun setLastBreakMinutes(m: Int) = update { it.copy(lastBreakMinutes = m.coerceIn(1, 60)) }
    fun setAutoPomodoro(enabled: Boolean) = update { it.copy(autoPomodoro = enabled) }
    fun setAmbientSound(sound: AmbientSound) = update { it.copy(ambientSound = sound) }
    fun setAmbientVolume(volume: Float) = update { it.copy(ambientVolume = volume.coerceIn(0f, 1f)) }
    fun setChimeSound(chime: ChimeSound) = update { it.copy(chimeSound = chime) }
    fun setSoundEnabled(enabled: Boolean) = update { it.copy(soundEnabled = enabled) }
    fun setNotificationsEnabled(enabled: Boolean) = update { it.copy(notificationsEnabled = enabled) }
    fun setClockTiltEnabled(enabled: Boolean) = update { it.copy(clockTiltEnabled = enabled) }
    fun setUse24HourTime(enabled: Boolean) = update { it.copy(use24HourTime = enabled) }
    fun setBuddyEnabled(enabled: Boolean) = update { it.copy(buddyEnabled = enabled) }
    fun saveBuddyPosition(normX: Float, normY: Float) = update {
        it.copy(buddyPosX = normX.coerceIn(0.08f, 0.92f), buddyPosY = normY.coerceIn(0.16f, 0.84f))
    }

    // ---- Appearance / Theme Studio ----
    fun setDarkMode(dark: Boolean) = update { s ->
        val nextPalette = when {
            dark && s.surfacePalette.isLight -> SurfacePalette.GLASS
            !dark && !s.surfacePalette.isLight -> SurfacePalette.SKY
            else -> s.surfacePalette
        }
        s.copy(isDarkMode = dark, surfacePalette = nextPalette)
    }

    fun applyCompleteLook(look: CompleteLook) = update { s ->
        s.copy(
            activeLookId = look.id,
            accentTheme = look.accent,
            surfacePalette = look.palette,
            wallpaper = look.wallpaper,
            studyFont = look.font,
            isDarkMode = !look.isLight
        )
    }

    fun setSurfacePalette(p: SurfacePalette) = update { it.copy(surfacePalette = p, isDarkMode = !p.isLight) }
    fun setAccentTheme(t: AccentTheme) = update { it.copy(accentTheme = t) }
    fun setClockStyle(c: ClockStyle) = update { it.copy(clockStyle = c) }
    fun setStudyFont(f: StudyFont) = update { it.copy(studyFont = f) }
    fun setWallpaper(w: WallpaperId) = update { it.copy(wallpaper = w) }
    fun setBuddySkin(sk: BuddySkin) = update { it.copy(buddySkin = sk) }

    // ---- XP Shop, Quests, Freezes, Rescue & PRO Redeem ----
    fun unlockShopItem(key: String, cost: Int): Boolean {
        val s = _state.value
        if (s.isUnlocked(key)) return true
        if (s.spendableXp < cost) return false
        update { it.copy(spentXp = it.spentXp + cost, unlockedItems = it.unlockedItems + key) }
        return true
    }

    fun grantAdRewardXp(amount: Int = 50) = update { awardXp(it, amount, respectDailyCap = false) }

    fun buyStreakFreeze(): Boolean {
        val s = _state.value
        if (s.streakFreezes >= XpConfig.MAX_STREAK_FREEZES) return false
        if (s.spendableXp < XpConfig.STREAK_FREEZE_COST) return false
        update { it.copy(spentXp = it.spentXp + XpConfig.STREAK_FREEZE_COST, streakFreezes = it.streakFreezes + 1) }
        return true
    }

    fun useStreakFreezeToday(): Boolean {
        val s = _state.value
        if (s.streakFreezes <= 0) return false
        val today = s.todayIso
        if (today in s.frozenDates) return false
        update { it.copy(streakFreezes = it.streakFreezes - 1, frozenDates = it.frozenDates + today) }
        return true
    }

    fun rescueBrokenStreak(): Boolean {
        val s = _state.value
        val info = s.brokenStreakRescueInfo ?: return false
        if (s.spendableXp < info.costXp) return false
        val filled = mutableSetOf<String>()
        val cal = Calendar.getInstance()
        for (i in 1..info.missedDays) {
            cal.add(Calendar.DAY_OF_YEAR, -1)
            filled.add(formatIsoDate(cal))
        }
        update {
            it.copy(
                spentXp = it.spentXp + info.costXp,
                frozenDates = it.frozenDates + filled,
                rescueLastDate = it.todayIso
            )
        }
        return true
    }

    fun claimDailyQuest(quest: QuestDef): Boolean {
        val s = _state.value
        val key = "${s.todayIso}|${quest.id}"
        if (key in s.claimedDailyQuests) return false
        update { cur ->
            val nextClaimed = cur.claimedDailyQuests + key
            val todaysQuests = XpConfig.dailyQuestsForDate(cur.todayIso)
            val allClaimed = todaysQuests.all { "${cur.todayIso}|${it.id}" in nextClaimed }
            val giveBonus = allClaimed && cur.todayIso !in cur.claimedDailyBonusDates
            val nextBonusDates = if (giveBonus) cur.claimedDailyBonusDates + cur.todayIso else cur.claimedDailyBonusDates
            awardXp(
                cur.copy(
                    claimedDailyQuests = nextClaimed,
                    claimedDailyBonusDates = nextBonusDates,
                    totalDailyQuestsClaimed = cur.totalDailyQuestsClaimed + 1
                ),
                quest.xp + (if (giveBonus) XpConfig.DAILY_QUEST_BONUS else 0),
                respectDailyCap = false
            )
        }
        return true
    }

    fun claimWeeklyQuest(quest: QuestDef): Boolean {
        val s = _state.value
        val week = s.currentWeekKey
        val key = "$week|${quest.id}"
        if (key in s.claimedWeeklyQuests) return false
        update { cur ->
            val nextClaimed = cur.claimedWeeklyQuests + key
            val allClaimed = XpConfig.WEEKLY_QUESTS.all { "$week|${it.id}" in nextClaimed }
            val giveBonus = allClaimed && week !in cur.claimedWeeklyBonusWeeks
            val nextBonusWeeks = if (giveBonus) cur.claimedWeeklyBonusWeeks + week else cur.claimedWeeklyBonusWeeks
            awardXp(
                cur.copy(
                    claimedWeeklyQuests = nextClaimed,
                    claimedWeeklyBonusWeeks = nextBonusWeeks,
                    totalWeeklyQuestsClaimed = cur.totalWeeklyQuestsClaimed + 1
                ),
                quest.xp + (if (giveBonus) XpConfig.WEEKLY_QUEST_BONUS else 0),
                respectDailyCap = false
            )
        }
        return true
    }

    sealed class RedeemResult {
        data object Success : RedeemResult()
        data object AlreadyPro : RedeemResult()
        data class Locked(val secondsLeft: Int) : RedeemResult()
        data class Invalid(val remainingTries: Int) : RedeemResult()
    }

    fun redeemCode(raw: String): RedeemResult {
        val s = _state.value
        val now = System.currentTimeMillis()
        if (s.isPro) return RedeemResult.AlreadyPro
        if (s.redeemLockoutUntilMs > now) {
            val left = ((s.redeemLockoutUntilMs - now + 999) / 1000).toInt()
            return RedeemResult.Locked(left)
        }
        val normalized = raw.trim().uppercase(Locale.US).replace("\\s+".toRegex(), "")
        val hash = sha256Hex(normalized)
        return if (hash.equals(XpConfig.PRO_CODE_SHA256, ignoreCase = true)) {
            update { it.copy(isPro = true, redeemFailCount = 0, redeemLockoutUntilMs = 0L) }
            RedeemResult.Success
        } else {
            val fails = s.redeemFailCount + 1
            if (fails >= 3) {
                update { it.copy(redeemFailCount = 0, redeemLockoutUntilMs = now + 30_000L) }
                RedeemResult.Locked(30)
            } else {
                update { it.copy(redeemFailCount = fails) }
                RedeemResult.Invalid(3 - fails)
            }
        }
    }

    private fun sha256Hex(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        val sb = StringBuilder(bytes.size * 2)
        for (b in bytes) sb.append(String.format(Locale.US, "%02X", b))
        return sb.toString()
    }

    // ---- Backup Export / Import / Reset ----
    fun exportJson(): String = encodeState(_state.value).toString(2)

    fun importJson(raw: String): Boolean {
        return runCatching {
            val decoded = decodeState(JSONObject(raw))
            update { decoded }
            true
        }.getOrDefault(false)
    }

    fun resetAllData() {
        val fresh = StudyFlowState()
        _state.value = fresh
        scope.launch {
            runCatching {
                context.studyFlowDataStore.edit { prefs -> prefs.remove(stateKey) }
            }
        }
    }

    // ---- JSON Encoding / Decoding ----
    private fun encodeState(s: StudyFlowState): JSONObject = JSONObject().apply {
        put("dailyGoalMinutes", s.dailyGoalMinutes)
        put("goalTitle", s.goalTitle)
        put("activeSubjectId", s.activeSubjectId ?: JSONObject.NULL)
        put("activeTaskId", s.activeTaskId ?: JSONObject.NULL)
        put("lastFocusMinutes", s.lastFocusMinutes)
        put("lastBreakMinutes", s.lastBreakMinutes)
        put("autoPomodoro", s.autoPomodoro)
        put("ambientSound", s.ambientSound.id)
        put("ambientVolume", s.ambientVolume.toDouble())
        put("chimeSound", s.chimeSound.id)
        put("soundEnabled", s.soundEnabled)
        put("notificationsEnabled", s.notificationsEnabled)
        put("clockTiltEnabled", s.clockTiltEnabled)
        put("use24HourTime", s.use24HourTime)
        put("language", s.language.code)
        put("languagePicked", s.languagePicked)
        put("onboardingCompleted", s.onboardingCompleted)
        put("isDarkMode", s.isDarkMode)
        put("activeLookId", s.activeLookId)
        put("surfacePalette", s.surfacePalette.id)
        put("accentTheme", s.accentTheme.id)
        put("clockStyle", s.clockStyle.id)
        put("studyFont", s.studyFont.id)
        put("wallpaper", s.wallpaper.id)
        put("buddyEnabled", s.buddyEnabled)
        put("buddySkin", s.buddySkin.id)
        put("buddyPosX", s.buddyPosX.toDouble())
        put("buddyPosY", s.buddyPosY.toDouble())
        put("isPro", s.isPro)
        put("totalXp", s.totalXp)
        put("spentXp", s.spentXp)
        put("dailyXpEarned", s.dailyXpEarned)
        put("dailyXpDate", s.dailyXpDate)
        put("dailyCountupMinutes", s.dailyCountupMinutes)
        put("streakFreezes", s.streakFreezes)
        put("bestStreak", s.bestStreak)
        put("rescueLastDate", s.rescueLastDate)
        put("totalDailyQuestsClaimed", s.totalDailyQuestsClaimed)
        put("totalWeeklyQuestsClaimed", s.totalWeeklyQuestsClaimed)
        put("planDailyHours", s.planDailyHours.toDouble())
        put("guideShown", s.guideShown)
        put("redeemFailCount", s.redeemFailCount)
        put("redeemLockoutUntilMs", s.redeemLockoutUntilMs)

        put("unlockedItems", JSONArray(s.unlockedItems.toList()))
        put("frozenDates", JSONArray(s.frozenDates.toList()))
        put("planRestDays", JSONArray(s.planRestDays.toList()))
        put("planCompletedBlocks", JSONArray(s.planCompletedBlocks.toList()))
        put("claimedDailyQuests", JSONArray(s.claimedDailyQuests.toList()))
        put("claimedDailyBonusDates", JSONArray(s.claimedDailyBonusDates.toList()))
        put("claimedWeeklyQuests", JSONArray(s.claimedWeeklyQuests.toList()))
        put("claimedWeeklyBonusWeeks", JSONArray(s.claimedWeeklyBonusWeeks.toList()))
        put("unlockedBadges", JSONArray(s.unlockedBadges.toList()))
        put("hourMins", JSONArray(s.hourMins))

        put("subjects", JSONArray().apply {
            s.subjects.forEach { put(JSONObject().apply { put("id", it.id); put("name", it.name); put("colorHex", it.colorHex) }) }
        })
        put("tasks", JSONArray().apply {
            s.tasks.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("title", it.title); put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("targetMinutes", it.targetMinutes); put("loggedMinutes", it.loggedMinutes)
                    put("completed", it.completed); put("dueDateIso", it.dueDateIso)
                })
            }
        })
        put("sessions", JSONArray().apply {
            s.sessions.take(1500).forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("dateIso", it.dateIso); put("minutes", it.minutes)
                    put("mode", it.mode.name); put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("taskId", it.taskId ?: JSONObject.NULL); put("startedAtMs", it.startedAtMs)
                })
            }
        })
        put("exams", JSONArray().apply {
            s.exams.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("title", it.title); put("dateIso", it.dateIso)
                    put("timeHhMm", it.timeHhMm); put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("importance", it.importance.id)
                })
            }
        })
        put("planSubjects", JSONArray().apply {
            s.planSubjects.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("name", it.name); put("examDateIso", it.examDateIso)
                    put("difficulty", it.difficulty.id); put("hoursNeeded", it.hoursNeeded); put("colorHex", it.colorHex)
                })
            }
        })
        put("reminders", JSONArray().apply {
            s.reminders.forEach {
                put(JSONObject().apply {
                    put("id", it.id); put("title", it.title); put("timeHhMm", it.timeHhMm); put("enabled", it.enabled)
                })
            }
        })
    }

    private fun JSONObject.strSet(key: String): Set<String> {
        val arr = optJSONArray(key) ?: return emptySet()
        return buildSet { for (i in 0 until arr.length()) add(arr.optString(i)) }
    }

    private fun JSONObject.intSet(key: String): Set<Int> {
        val arr = optJSONArray(key) ?: return emptySet()
        return buildSet { for (i in 0 until arr.length()) add(arr.optInt(i)) }
    }

    private fun JSONObject.optNullableStr(key: String): String? =
        if (!has(key) || isNull(key)) null else optString(key).takeIf { it.isNotBlank() }

    private fun decodeState(j: JSONObject): StudyFlowState {
        val def = StudyFlowState()
        val subjects = buildList {
            val arr = j.optJSONArray("subjects") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(SubjectItem(o.optString("id"), o.optString("name"), o.optLong("colorHex", 0xFF14B8A6)))
            }
        }
        val tasks = buildList {
            val arr = j.optJSONArray("tasks") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(StudyTask(
                    o.optString("id"), o.optString("title"), o.optNullableStr("subjectId"),
                    o.optInt("targetMinutes", 25), o.optInt("loggedMinutes", 0),
                    o.optBoolean("completed", false), o.optString("dueDateIso", "")
                ))
            }
        }
        val sessions = buildList {
            val arr = j.optJSONArray("sessions") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val mode = TimerMode.entries.firstOrNull { it.name == o.optString("mode") } ?: TimerMode.FOCUS
                add(StudySession(
                    o.optString("id"), o.optString("dateIso"), o.optInt("minutes", 25),
                    mode, o.optNullableStr("subjectId"), o.optNullableStr("taskId"), o.optLong("startedAtMs", 0L)
                ))
            }
        }
        val exams = buildList {
            val arr = j.optJSONArray("exams") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val imp = ExamImportance.entries.firstOrNull { it.id == o.optString("importance") } ?: ExamImportance.HIGH
                add(ExamItem(o.optString("id"), o.optString("title"), o.optString("dateIso"), o.optString("timeHhMm", "09:00"), o.optNullableStr("subjectId"), imp))
            }
        }
        val planSubjects = buildList {
            val arr = j.optJSONArray("planSubjects") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val diff = PlanDifficulty.entries.firstOrNull { it.id == o.optString("difficulty") } ?: PlanDifficulty.MEDIUM
                add(StudyPlanSubject(o.optString("id"), o.optString("name"), o.optString("examDateIso"), diff, o.optInt("hoursNeeded", 10), o.optLong("colorHex", 0xFF14B8A6)))
            }
        }
        val reminders = buildList {
            val arr = j.optJSONArray("reminders") ?: JSONArray()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                add(StudyReminder(o.optString("id"), o.optString("title"), o.optString("timeHhMm", "08:00"), o.optBoolean("enabled", true)))
            }
        }
        val hourArr = j.optJSONArray("hourMins")
        val hourMins = List(24) { idx -> if (hourArr != null && idx < hourArr.length()) hourArr.optInt(idx, 0) else 0 }
        val loadedUnlocked = j.strSet("unlockedItems")
        return StudyFlowState(
            subjects = subjects,
            tasks = tasks,
            sessions = sessions,
            exams = exams,
            planSubjects = planSubjects,
            planDailyHours = j.optDouble("planDailyHours", 4.0).toFloat(),
            planRestDays = j.intSet("planRestDays"),
            planCompletedBlocks = j.strSet("planCompletedBlocks"),
            reminders = reminders,
            dailyGoalMinutes = j.optInt("dailyGoalMinutes", 180),
            goalTitle = j.optString("goalTitle", "Deep Study Goal"),
            activeSubjectId = j.optNullableStr("activeSubjectId"),
            activeTaskId = j.optNullableStr("activeTaskId"),
            lastFocusMinutes = j.optInt("lastFocusMinutes", 25),
            lastBreakMinutes = j.optInt("lastBreakMinutes", 10),
            autoPomodoro = j.optBoolean("autoPomodoro", false),
            ambientSound = AmbientSound.entries.firstOrNull { it.id == j.optString("ambientSound") } ?: AmbientSound.OFF,
            ambientVolume = j.optDouble("ambientVolume", 0.7).toFloat().coerceIn(0f, 1f),
            chimeSound = ChimeSound.entries.firstOrNull { it.id == j.optString("chimeSound") } ?: ChimeSound.CLASSIC_BELL,
            soundEnabled = j.optBoolean("soundEnabled", true),
            notificationsEnabled = j.optBoolean("notificationsEnabled", true),
            clockTiltEnabled = j.optBoolean("clockTiltEnabled", true),
            use24HourTime = j.optBoolean("use24HourTime", false),
            language = AppLanguage.entries.firstOrNull { it.code == j.optString("language") } ?: AppLanguage.EN,
            languagePicked = j.optBoolean("languagePicked", false),
            onboardingCompleted = j.optBoolean("onboardingCompleted", false),
            isDarkMode = j.optBoolean("isDarkMode", true),
            activeLookId = j.optString("activeLookId", "aurora_peaks"),
            surfacePalette = SurfacePalette.entries.firstOrNull { it.id == j.optString("surfacePalette") } ?: SurfacePalette.GLASS,
            accentTheme = AccentTheme.entries.firstOrNull { it.id == j.optString("accentTheme") } ?: AccentTheme.AURORA,
            clockStyle = ClockStyle.entries.firstOrNull { it.id == j.optString("clockStyle") } ?: ClockStyle.CLASSIC,
            studyFont = StudyFont.entries.firstOrNull { it.id == j.optString("studyFont") } ?: StudyFont.OUTFIT_SOFT,
            wallpaper = WallpaperId.entries.firstOrNull { it.id == j.optString("wallpaper") } ?: WallpaperId.AURORA_PEAKS,
            buddyEnabled = j.optBoolean("buddyEnabled", true),
            buddySkin = BuddySkin.entries.firstOrNull { it.id == j.optString("buddySkin") } ?: BuddySkin.NONE,
            buddyPosX = j.optDouble("buddyPosX", 0.86).toFloat(),
            buddyPosY = j.optDouble("buddyPosY", 0.70).toFloat(),
            isPro = j.optBoolean("isPro", false),
            totalXp = j.optInt("totalXp", 0),
            spentXp = j.optInt("spentXp", 0),
            dailyXpEarned = j.optInt("dailyXpEarned", 0),
            dailyXpDate = j.optString("dailyXpDate", ""),
            dailyCountupMinutes = j.optInt("dailyCountupMinutes", 0),
            unlockedItems = if (loadedUnlocked.isEmpty()) def.unlockedItems else def.unlockedItems + loadedUnlocked,
            streakFreezes = j.optInt("streakFreezes", 0),
            frozenDates = j.strSet("frozenDates"),
            bestStreak = j.optInt("bestStreak", 0),
            rescueLastDate = j.optString("rescueLastDate", ""),
            claimedDailyQuests = j.strSet("claimedDailyQuests"),
            claimedDailyBonusDates = j.strSet("claimedDailyBonusDates"),
            claimedWeeklyQuests = j.strSet("claimedWeeklyQuests"),
            claimedWeeklyBonusWeeks = j.strSet("claimedWeeklyBonusWeeks"),
            unlockedBadges = j.strSet("unlockedBadges"),
            totalDailyQuestsClaimed = j.optInt("totalDailyQuestsClaimed", 0),
            totalWeeklyQuestsClaimed = j.optInt("totalWeeklyQuestsClaimed", 0),
            hourMins = hourMins,
            redeemFailCount = j.optInt("redeemFailCount", 0),
            redeemLockoutUntilMs = j.optLong("redeemLockoutUntilMs", 0L),
            guideShown = j.optBoolean("guideShown", false)
        )
    }
}
