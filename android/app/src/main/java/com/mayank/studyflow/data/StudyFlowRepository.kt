package com.mayank.studyflow.data

import android.content.Context
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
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
import java.util.UUID

private val Context.studyFlowDataStore by preferencesDataStore(name = "studyflow_state_v2")

class StudyFlowRepository(context: Context) {
    private val appContext = context.applicationContext
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val stateKey = stringPreferencesKey("app_state_json")

    private val _state = MutableStateFlow(AppState())
    val state: StateFlow<AppState> = _state.asStateFlow()

    init {
        scope.launch {
            val prefs = appContext.studyFlowDataStore.data.first()
            val raw = prefs[stateKey]
            if (!raw.isNullOrBlank()) {
                _state.value = decodeState(raw)
            }
        }
    }

    fun update(transform: (AppState) -> AppState) {
        val next = transform(_state.value)
        _state.value = next
        persist(next)
    }

    fun recordSession(
        minutes: Int,
        mode: TimerMode,
        taskId: String?,
        subjectId: String?
    ) {
        if (minutes <= 0) return
        val session = StudySession(
            id = UUID.randomUUID().toString(),
            dateKey = DateKeys.today(),
            minutes = minutes,
            subjectId = subjectId,
            taskId = taskId,
            mode = mode,
            completedAt = System.currentTimeMillis()
        )
        val xpEarned = if (mode == TimerMode.BREAK) 0 else minutes * 2 + 15
        update { cur ->
            cur.copy(
                sessions = cur.sessions + session,
                xp = cur.xp + xpEarned
            )
        }
    }

    fun addSubject(name: String, colorHex: Long) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val subject = Subject(UUID.randomUUID().toString(), trimmed, colorHex)
        update { it.copy(subjects = it.subjects + subject) }
    }

    fun renameSubject(subjectId: String, newName: String, newColorHex: Long) {
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return
        update { cur ->
            cur.copy(
                subjects = cur.subjects.map {
                    if (it.id == subjectId) it.copy(name = trimmed, colorHex = newColorHex) else it
                }
            )
        }
    }

    fun deleteSubject(subjectId: String) {
        update { cur ->
            cur.copy(
                subjects = cur.subjects.filterNot { it.id == subjectId },
                selectedSubjectId = if (cur.selectedSubjectId == subjectId) null else cur.selectedSubjectId,
                tasks = cur.tasks.map { if (it.subjectId == subjectId) it.copy(subjectId = null) else it },
                exams = cur.exams.map { if (it.subjectId == subjectId) it.copy(subjectId = null) else it }
            )
        }
    }

    fun addTask(title: String, subjectId: String?, targetMinutes: Int, priority: TaskPriority = TaskPriority.NORMAL) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        val task = StudyTask(
            id = UUID.randomUUID().toString(),
            title = trimmed,
            subjectId = subjectId,
            targetMinutes = targetMinutes.coerceIn(1, 180),
            priority = priority
        )
        update { it.copy(tasks = listOf(task) + it.tasks) }
    }

    fun editTask(taskId: String, title: String, subjectId: String?, targetMinutes: Int, priority: TaskPriority) {
        val trimmed = title.trim()
        if (trimmed.isEmpty()) return
        update { cur ->
            cur.copy(
                tasks = cur.tasks.map {
                    if (it.id == taskId) {
                        it.copy(
                            title = trimmed,
                            subjectId = subjectId,
                            targetMinutes = targetMinutes.coerceIn(1, 180),
                            priority = priority
                        )
                    } else it
                }
            )
        }
    }

    fun toggleTask(taskId: String) {
        update { cur ->
            var xpDelta = 0
            val updated = cur.tasks.map { t ->
                if (t.id == taskId) {
                    val nowDone = !t.completed
                    xpDelta = if (nowDone) 20 else 0
                    t.copy(
                        completed = nowDone,
                        completedDate = if (nowDone) DateKeys.today() else null
                    )
                } else t
            }
            cur.copy(tasks = updated, xp = cur.xp + xpDelta)
        }
    }

    fun deleteTask(taskId: String) {
        update { cur ->
            cur.copy(
                tasks = cur.tasks.filterNot { it.id == taskId },
                selectedTaskId = if (cur.selectedTaskId == taskId) null else cur.selectedTaskId
            )
        }
    }

    fun addExam(title: String, subjectId: String?, dateKey: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || dateKey.isBlank()) return
        val exam = ExamItem(UUID.randomUUID().toString(), trimmed, subjectId, dateKey)
        update { it.copy(exams = (it.exams + exam).sortedBy { e -> e.dateKey }) }
    }

    fun editExam(examId: String, title: String, subjectId: String?, dateKey: String) {
        val trimmed = title.trim()
        if (trimmed.isEmpty() || dateKey.isBlank()) return
        update { cur ->
            cur.copy(
                exams = cur.exams.map {
                    if (it.id == examId) it.copy(title = trimmed, subjectId = subjectId, dateKey = dateKey) else it
                }.sortedBy { e -> e.dateKey }
            )
        }
    }

    fun deleteExam(examId: String) {
        update { it.copy(exams = it.exams.filterNot { e -> e.id == examId }) }
    }

    fun unlockWithXp(itemKey: String, cost: Int): Boolean {
        val cur = _state.value
        if (cur.unlockedItems.contains(itemKey)) return true
        if (cur.xp < cost) return false
        update {
            it.copy(
                xp = it.xp - cost,
                unlockedItems = it.unlockedItems + itemKey
            )
        }
        return true
    }

    fun buyStreakFreeze(cost: Int = 200): Boolean {
        val cur = _state.value
        if (cur.xp < cost) return false
        update { it.copy(xp = it.xp - cost, streakFreezes = it.streakFreezes + 1) }
        return true
    }

    fun exportJson(): String = encodeState(_state.value)

    fun importJson(raw: String): Boolean {
        return try {
            val test = JSONObject(raw)
            if (!test.has("dailyGoalMinutes") && !test.has("subjects") && !test.has("tasks")) return false
            val decoded = decodeState(raw)
            _state.value = decoded
            persist(decoded)
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun persist(state: AppState) {
        scope.launch {
            try {
                val json = encodeState(state)
                appContext.studyFlowDataStore.edit { prefs ->
                    prefs[stateKey] = json
                }
            } catch (_: Exception) {
            }
        }
    }

    private fun encodeState(s: AppState): String {
        val root = JSONObject()
        root.put("dailyGoalMinutes", s.dailyGoalMinutes)
        root.put("defaultFocusMinutes", s.defaultFocusMinutes)
        root.put("defaultBreakMinutes", s.defaultBreakMinutes)
        root.put("autoPomodoro", s.autoPomodoro)
        root.put("notificationsEnabled", s.notificationsEnabled)
        root.put("language", s.language.code)
        root.put("ambientSound", s.ambientSound.id)
        root.put("chimeSound", s.chimeSound.id)
        root.put("soundEnabled", s.soundEnabled)
        root.put("clockStyle", s.clockStyle.id)
        root.put("clockFont", s.clockFont.id)
        root.put("themePalette", s.themePalette.id)
        root.put("lightMode", s.lightMode)
        root.put("buddySkin", s.buddySkin.id)
        root.put("buddyAccessory", s.buddyAccessory.id)
        root.put("buddyX", s.buddyXFraction.toDouble())
        root.put("buddyY", s.buddyYFraction.toDouble())
        root.put("buddyVisible", s.buddyVisible)
        root.put("selectedSubjectId", s.selectedSubjectId ?: JSONObject.NULL)
        root.put("selectedTaskId", s.selectedTaskId ?: JSONObject.NULL)
        root.put("xp", s.xp)
        root.put("streakFreezes", s.streakFreezes)
        root.put("guideCompleted", s.guideCompleted)

        root.put("unlocked", JSONArray().apply { s.unlockedItems.forEach { put(it) } })
        root.put("subjects", JSONArray().apply {
            s.subjects.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("name", it.name)
                    put("colorHex", it.colorHex)
                })
            }
        })
        root.put("tasks", JSONArray().apply {
            s.tasks.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("title", it.title)
                    put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("targetMinutes", it.targetMinutes)
                    put("priority", it.priority.name)
                    put("completed", it.completed)
                    put("completedDate", it.completedDate ?: JSONObject.NULL)
                    put("createdAt", it.createdAt)
                })
            }
        })
        root.put("exams", JSONArray().apply {
            s.exams.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("title", it.title)
                    put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("dateKey", it.dateKey)
                })
            }
        })
        root.put("sessions", JSONArray().apply {
            s.sessions.forEach {
                put(JSONObject().apply {
                    put("id", it.id)
                    put("dateKey", it.dateKey)
                    put("minutes", it.minutes)
                    put("subjectId", it.subjectId ?: JSONObject.NULL)
                    put("taskId", it.taskId ?: JSONObject.NULL)
                    put("mode", it.mode.name)
                    put("completedAt", it.completedAt)
                })
            }
        })
        return root.toString()
    }

    private fun decodeState(raw: String): AppState {
        return try {
            val r = JSONObject(raw)
            val subjects = buildList {
                val arr = r.optJSONArray("subjects") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(Subject(o.getString("id"), o.getString("name"), o.getLong("colorHex")))
                }
            }
            val tasks = buildList {
                val arr = r.optJSONArray("tasks") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val pri = TaskPriority.entries.firstOrNull { it.name == o.optString("priority") } ?: TaskPriority.NORMAL
                    add(
                        StudyTask(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            subjectId = o.optString("subjectId").takeIf { it.isNotBlank() && it != "null" },
                            targetMinutes = o.optInt("targetMinutes", 25),
                            priority = pri,
                            completed = o.optBoolean("completed", false),
                            completedDate = o.optString("completedDate").takeIf { it.isNotBlank() && it != "null" },
                            createdAt = o.optLong("createdAt", System.currentTimeMillis())
                        )
                    )
                }
            }
            val exams = buildList {
                val arr = r.optJSONArray("exams") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    add(
                        ExamItem(
                            id = o.getString("id"),
                            title = o.getString("title"),
                            subjectId = o.optString("subjectId").takeIf { it.isNotBlank() && it != "null" },
                            dateKey = o.getString("dateKey")
                        )
                    )
                }
            }
            val sessions = buildList {
                val arr = r.optJSONArray("sessions") ?: return@buildList
                for (i in 0 until arr.length()) {
                    val o = arr.getJSONObject(i)
                    val mode = TimerMode.entries.firstOrNull { it.name == o.optString("mode") } ?: TimerMode.FOCUS
                    add(
                        StudySession(
                            id = o.getString("id"),
                            dateKey = o.getString("dateKey"),
                            minutes = o.optInt("minutes", 0),
                            subjectId = o.optString("subjectId").takeIf { it.isNotBlank() && it != "null" },
                            taskId = o.optString("taskId").takeIf { it.isNotBlank() && it != "null" },
                            mode = mode,
                            completedAt = o.optLong("completedAt", 0L)
                        )
                    )
                }
            }
            val unlocked = buildSet {
                val arr = r.optJSONArray("unlocked") ?: return@buildSet
                for (i in 0 until arr.length()) add(arr.getString(i))
            }

            AppState(
                subjects = subjects,
                tasks = tasks,
                exams = exams,
                sessions = sessions,
                dailyGoalMinutes = r.optInt("dailyGoalMinutes", 120),
                defaultFocusMinutes = r.optInt("defaultFocusMinutes", 25),
                defaultBreakMinutes = r.optInt("defaultBreakMinutes", 10),
                autoPomodoro = r.optBoolean("autoPomodoro", false),
                notificationsEnabled = r.optBoolean("notificationsEnabled", true),
                language = AppLanguage.entries.firstOrNull { it.code == r.optString("language") } ?: AppLanguage.EN,
                ambientSound = AmbientSound.entries.firstOrNull { it.id == r.optString("ambientSound") } ?: AmbientSound.OFF,
                chimeSound = ChimeSound.entries.firstOrNull { it.id == r.optString("chimeSound") } ?: ChimeSound.CLASSIC_BELL,
                soundEnabled = r.optBoolean("soundEnabled", true),
                clockStyle = ClockStyle.entries.firstOrNull { it.id == r.optString("clockStyle") } ?: ClockStyle.CLASSIC,
                clockFont = ClockFont.entries.firstOrNull { it.id == r.optString("clockFont") } ?: ClockFont.SANS,
                themePalette = ThemePalette.entries.firstOrNull { it.id == r.optString("themePalette") } ?: ThemePalette.MIDNIGHT_AURORA,
                lightMode = r.optBoolean("lightMode", false),
                buddySkin = BuddySkin.entries.firstOrNull { it.id == r.optString("buddySkin") } ?: BuddySkin.ORBIT,
                buddyAccessory = BuddyAccessory.entries.firstOrNull { it.id == r.optString("buddyAccessory") } ?: BuddyAccessory.NONE,
                buddyXFraction = r.optDouble("buddyX", 0.80).toFloat().coerceIn(0.05f, 0.90f),
                buddyYFraction = r.optDouble("buddyY", 0.72).toFloat().coerceIn(0.08f, 0.84f),
                buddyVisible = r.optBoolean("buddyVisible", true),
                selectedSubjectId = r.optString("selectedSubjectId").takeIf { it.isNotBlank() && it != "null" },
                selectedTaskId = r.optString("selectedTaskId").takeIf { it.isNotBlank() && it != "null" },
                xp = r.optInt("xp", 0),
                streakFreezes = r.optInt("streakFreezes", 1),
                unlockedItems = unlocked,
                guideCompleted = r.optBoolean("guideCompleted", false)
            )
        } catch (_: Exception) {
            AppState()
        }
    }
}
