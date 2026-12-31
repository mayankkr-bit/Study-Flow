package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable

enum class StudyTab(
    val key: String,
    val label: String,
    val headline: String,
    val subtitle: String
) {
    TIMER(
        key = "timer",
        label = "Timer",
        headline = "Focus Timer",
        subtitle = "Pomodoro countdown, count-up timer mode, custom subjects & ambient soundscapes."
    ),
    INSIGHTS(
        key = "insights",
        label = "Insights",
        headline = "Study Insights",
        subtitle = "Daily, weekly, monthly & yearly focus trends, streak freezes, and best study hours."
    ),
    TASKS(
        key = "tasks",
        label = "Tasks",
        headline = "Task Manager",
        subtitle = "Subject-tagged study tasks, priorities, durations, and one-tap focus loading."
    ),
    PLAN(
        key = "plan",
        label = "Plan",
        headline = "Daily Plan",
        subtitle = "Daily goals, time blocks, rest days, and Auto-Pomodoro scheduling without clutter."
    ),
    CALENDAR(
        key = "calendar",
        label = "Calendar",
        headline = "Exam Calendar",
        subtitle = "Live exam countdowns, study schedule overview, and smart daily reminders."
    ),
    BLOCKER(
        key = "blocker",
        label = "Blocker",
        headline = "Focus Blocker",
        subtitle = "App limits, Calm Friction breathing screen, and earned screen time bank."
    ),
    MORE(
        key = "more",
        label = "More",
        headline = "Settings & Extras",
        subtitle = "Study Rooms, Ambient Window themes, XP Shop, audio, sync & guide."
    )
}

enum class TimerMode(val key: String, val label: String) {
    FOCUS("focus", "Focus"),
    COUNT_UP("countup", "Timer Mode"),
    BREAK("break", "Break")
}

enum class ClockStyle(val key: String, val label: String, val shortHint: String, val costXp: Int = 0) {
    FLIP_CARD("flip", "Minimal Flip-Card", "Spring split flip tiles", 0),
    RADIAL_ARC("classic", "Minimal Ring", "Thin arc & starry night", 0),
    ANALOG_WATCH("minimal", "Minimal Analog", "Precision 60-tick dial", 0),
    SPLIT_DIGIT("split_digit", "Studio Split-Digit", "Editorial dual-card clock", 350),
    SOFT_HALO("pulse", "Soft Halo Analog", "Warm analog halo sweep", 600),
    NEO_GLASS("neon", "Neo-Glass Digital", "Frosted luminous ring", 900),
    HOURGLASS_SAND("hourglass_sand", "Sand Hourglass", "Sculpted draining sand vessel", 850),
    LIQUID_MONOLITH("liquid_monolith", "Liquid Monolith", "Capsule tank with live tide", 1150),
    SOLAR_HORIZON("solar_horizon", "Solar Horizon", "Sun arc over layered ridges", 1450);

    companion object {
        fun fromKey(raw: String?): ClockStyle {
            entries.firstOrNull { it.key == raw }?.let { return it }
            return when (raw) {
                "swiss_bold", "analog", "analog_watch" -> ANALOG_WATCH
                "sunrise", "wave" -> SOFT_HALO
                "frost_chrono", "hourglass" -> HOURGLASS_SAND
                "liquid" -> LIQUID_MONOLITH
                "orbital_horizon", "orbit" -> SOLAR_HORIZON
                else -> RADIAL_ARC
            }
        }
    }
}

enum class ClockFont(val key: String, val label: String) {
    SANS("sans", "Sans"),
    MONO("mono", "Mono"),
    SERIF("serif", "Serif"),
    SPACE_TECH("space_tech", "Space Tech"),
    OUTFIT("outfit", "Outfit"),
    CINZEL("cinzel", "Cinzel")
}

enum class AmbientSound(val key: String, val label: String, val description: String, val costXp: Int = 0) {
    OFF("off", "Off", "Silent focus", 0),
    RAIN("rain", "Rain", "Soft filtered rainfall", 0),
    WHITE_NOISE("white", "White Noise", "Balanced masking static", 0),
    LOFI_HUM("lofi", "Lo-Fi Hum", "Warm analog chord drone", 120),
    FOREST_WIND("forest", "Forest Wind", "Gentle sweeping breeze", 250),
    CAFE_BROWN("cafe", "Cafe / Brown", "Deep warm rumble", 350)
}

enum class ChimeTone(val key: String, val label: String, val costXp: Int = 0) {
    SOFT_BELL("bell", "Soft Bell", 0),
    WOOD_CHIME("wood", "Crisp Chime", 0),
    CRYSTAL_PING("crystal", "Crystal Ping", 120),
    WARM_GONG("gong", "Warm Gong", 250),
    ASCENDING_CHORD("chord", "Rising Triad", 320)
}

enum class EnergyLevel(val key: String, val label: String) {
    FRESH("fresh", "Fresh"),
    NORMAL("normal", "Normal"),
    LOW("low", "Low Energy")
}

@Immutable
data class GhostPaceSnapshot(
    val yesterdayMinutesSameTime: Int = 0,
    val sevenDayAvgMinutesSameTime: Int = 0,
    val yesterdayTotalMinutes: Int = 0,
    val sevenDayAvgTotalMinutes: Int = 0,
    val todayMinutes: Int = 0,
    val deltaVsYesterday: Int = 0,
    val deltaVs7Day: Int = 0,
    val paceFractionOfGoal: Float = 0f,
    val caption: String = ""
)

@Immutable
data class EnergyCurvePoint(
    val hourStart: Int,
    val hourLabel: String,
    val energyScore: Float,
    val sessionCount: Int,
    val avgQuality: Float
)

@Immutable
data class EnergyCurveSnapshot(
    val hasEnoughData: Boolean = false,
    val daysTracked: Int = 0,
    val points: List<EnergyCurvePoint> = emptyList(),
    val peakWindowLabel: String = "",
    val dipWindowLabel: String = "",
    val recommendation: String = ""
)

@Immutable
data class LivePresenceSnapshot(
    val focusingNowCount: Int = 0,
    val isLiveFromCloud: Boolean = false
)

@Immutable
data class EnergyInsight(
    val hasEnoughData: Boolean = false,
    val bestEnergy: EnergyLevel? = null,
    val bestWindow: String = "",
    val percentLonger: Int = 0,
    val freshAvgMin: Int = 0,
    val normalAvgMin: Int = 0,
    val lowAvgMin: Int = 0,
    val totalTaggedSessions: Int = 0
)

@Immutable
data class LeaderboardEntry(
    val uid: String,
    val username: String,
    val displayName: String,
    val examTag: String = "",
    val todayMinutes: Int = 0,
    val weekMinutes: Int = 0,
    val streakDays: Int = 0,
    val isStudying: Boolean = false,
    val updatedAtMs: Long = 0L,
    val dayKey: String = "",
    val weekKey: String = "",
    val isCompanion: Boolean = false,
    val rankTitle: String = ""
)

enum class RoomReactionType(val key: String, val label: String) {
    SPARK("spark", "Spark"),
    CLAP("clap", "Clap"),
    WAVE("wave", "Wave");

    companion object {
        fun fromKey(raw: String?): RoomReactionType =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SPARK
    }
}

enum class RoomDirectoryFilter(val label: String) {
    ALL("All"),
    EXAM_PREP("Exam Prep"),
    LATE_NIGHT("Late Night"),
    SILENT("Silent"),
    MOST_ACTIVE("Most Active")
}

@Immutable
data class RoomReactionEvent(
    val id: String = "",
    val roomCode: String = "",
    val senderUid: String = "",
    val senderLabel: String = "",
    val type: RoomReactionType = RoomReactionType.SPARK,
    val createdAtMs: Long = 0L
)

@Immutable
data class RoomCreateConfig(
    val name: String = "",
    val subjectTag: String = "Silent Focus",
    val isPublic: Boolean = true,
    val maxCapacity: Int = 250,
    val companionsEnabled: Boolean = true
)

@Immutable
data class RoomAdminUpdate(
    val name: String? = null,
    val subjectTag: String? = null,
    val maxCapacity: Int? = null,
    val isPublic: Boolean? = null,
    val companionsEnabled: Boolean? = null,
    val regenerateCode: Boolean = false
)

@Immutable
data class PublicRoomDirectoryItem(
    val roomId: String,
    val code: String,
    val name: String,
    val description: String = "",
    val subjectTag: String = "Silent Focus",
    val maxCapacity: Int = 250,
    val realMemberCount: Int = 0,
    val realFocusingCount: Int = 0,
    val companionsEnabled: Boolean = true,
    val isPinnedGlobal: Boolean = false,
    val isCustom: Boolean = false
)

@Immutable
data class StudyRoomMember(
    val uid: String,
    val username: String,
    val displayName: String,
    val weekMinutes: Int = 0,
    val todayMinutes: Int = 0,
    val streakDays: Int = 0,
    val isStudying: Boolean = false,
    val updatedAtMs: Long = 0L,
    val lastNudgedAtMs: Long = 0L,
    val isCompanion: Boolean = false,
    val companionStatusLabel: String = "",
    val timerProgressFraction: Float = 0f,
    val avatarHueIndex: Int = 0,
    val rankTitle: String = ""
)

@Immutable
data class StudyRoom(
    val code: String,
    val name: String,
    val hostUid: String,
    val members: List<StudyRoomMember> = emptyList(),
    val createdAtMs: Long = 0L,
    val isPublic: Boolean = false,
    val description: String = "",
    val roomId: String = code,
    val subjectTag: String = "Silent Focus",
    val maxCapacity: Int = if (isPublic) 250 else 20,
    val companionsEnabled: Boolean = true,
    val isPinnedGlobal: Boolean = false,
    val lastReaction: RoomReactionEvent? = null
)

@Immutable
data class CuratedFocusRoomSpec(
    val code: String,
    val name: String,
    val subtitle: String,
    val tag: String,
    val defaultCapacity: Int = 250,
    val isPinnedGlobal: Boolean = false
)

object CuratedFocusRooms {
    const val GLOBAL_HALL_CODE = "GLBL"
    val SUBJECT_TAGS: List<String> = listOf("JEE", "NEET", "Boards", "Coding", "Silent Focus")

    val GLOBAL_HALL = CuratedFocusRoomSpec(
        code = GLOBAL_HALL_CODE,
        name = "Global Focus Hall",
        subtitle = "One shared silent hall for everyone studying right now",
        tag = "Silent Focus",
        defaultCapacity = 500,
        isPinnedGlobal = true
    )

    val ALL: List<CuratedFocusRoomSpec> = listOf(
        GLOBAL_HALL,
        CuratedFocusRoomSpec("JEEG", "JEE Grind", "PCM deep problem solving", "JEE", defaultCapacity = 300),
        CuratedFocusRoomSpec("NEET", "NEET Deep Focus", "Bio, Chem & Physics sprints", "NEET", defaultCapacity = 300),
        CuratedFocusRoomSpec("OWLS", "Late Night Owls", "Calm after-hours silent study", "Silent Focus", defaultCapacity = 250),
        CuratedFocusRoomSpec("CODE", "Deep Coding Desk", "Quiet builds and algorithm sprints", "Coding", defaultCapacity = 250)
    )

    private val LEGACY_CODES = setOf("JEEGRN", "NEETDF", "OWLS01", "SILENT")

    fun specForCode(raw: String): CuratedFocusRoomSpec? {
        val clean = raw.trim().uppercase()
        return ALL.firstOrNull { it.code == clean }
    }

    fun isPublicCode(raw: String): Boolean {
        val clean = raw.trim().uppercase()
        return ALL.any { it.code == clean } || clean in LEGACY_CODES
    }
}

@Immutable
data class IncomingNudge(
    val id: String,
    val fromUsername: String,
    val fromDisplayName: String,
    val message: String,
    val createdAtMs: Long = 0L
)

@Immutable
data class StudySubject(
    val id: String,
    val name: String,
    val colorHex: Long
)

enum class TaskPriority(val key: String, val label: String, val colorHex: Long) {
    NONE("none", "None", 0xFF94A3B8L),
    LOW("low", "Low", 0xFF38BDF8L),
    MEDIUM("medium", "Medium", 0xFFFBBF24L),
    HIGH("high", "High", 0xFFFB7185L)
}

enum class TaskFilter(val label: String) {
    ALL("All"),
    ACTIVE("Active"),
    DONE("Done")
}

enum class SubjectDifficulty(val key: String, val label: String, val weight: Float, val colorHex: Long) {
    EASY("easy", "Easy", 0.8f, 0xFF34D399L),
    MEDIUM("medium", "Medium", 1.0f, 0xFF38BDF8L),
    HARD("hard", "Hard", 1.35f, 0xFFFB7185L)
}

@Immutable
data class PlannerTarget(
    val id: String,
    val name: String,
    val colorHex: Long,
    val examDateKey: String,
    val difficulty: SubjectDifficulty = SubjectDifficulty.MEDIUM,
    val totalHoursNeeded: Float = 10f,
    val hoursCompleted: Float = 0f,
    val targetNotes: String = "",
    val dailyReminderEnabled: Boolean = false
) {
    val remainingHours: Float
        get() = (totalHoursNeeded - hoursCompleted).coerceAtLeast(0f)

    val progressFraction: Float
        get() = if (totalHoursNeeded <= 0f) 0f else (hoursCompleted / totalHoursNeeded).coerceIn(0f, 1f)
}

@Immutable
data class DailyReminderState(
    val enabled: Boolean = false,
    val hour: Int = 19,
    val minute: Int = 0
) {
    val formatted24h: String
        get() = "%02d:%02d".format(hour.coerceIn(0, 23), minute.coerceIn(0, 59))
}

@Immutable
data class PersonalizationState(
    val lookId: String = "look_crimson_pearl",
    val paletteId: String = "pearl_white_crimson",
    val accentId: String = "crimson_rose_coral",
    val wallpaperId: String = "pearl_blush",
    val languageCode: String = "en",
    val hapticsEnabled: Boolean = true,
    val allLooksUnlocked: Boolean = false,
    val unlockedSkins: Set<String> = setOf("classic"),
    val unlockedLooks: Set<String> = emptySet(),
    val unlockedPalettes: Set<String> = emptySet(),
    val unlockedAccents: Set<String> = emptySet(),
    val unlockedWallpapers: Set<String> = emptySet(),
    val unlockedClockStyles: Set<String> = emptySet(),
    val unlockedSounds: Set<String> = emptySet(),
    val unlockedChimes: Set<String> = emptySet(),
    val unlockedBuddyDesigns: Set<String> = setOf("classic_bot"),
    val equippedSkinId: String = "classic",
    val buddyDesignId: String = "classic_bot",
    val claimedQuestIds: Set<String> = emptySet(),
    val claimedBadgeIds: Set<String> = emptySet(),
    val hasSeenOnboarding: Boolean = false,
    val tourCompleted: Boolean = false,
    val examWeekMinimalMode: Boolean = false,
    val username: String = "",
    val displayName: String = "",
    val gender: String = "",
    val studyTrack: String = "",
    val profileCompleted: Boolean = false,
    val examTag: String = "",
    val strictSessionsCompleted: Int = 0,
    val hasJoinedCircle: Boolean = false,
    val bestGlobalRank: Int = 0,
    val unlockedPromoBadges: Set<String> = emptySet(),
    val permissionsSetupSeen: Boolean = false,
    val floatingBuddyEnabled: Boolean = false,
    val focusBlockerEnabled: Boolean = false,
    val hasSelectedLanguage: Boolean = false,
    val pinnedTop3TaskIds: Set<String> = emptySet(),
    val nyBannerDismissed: Boolean = false,
    val guestId: String = "",
    val pinnedExamId: String? = null,
    val anchorTaskId: String? = null,
    val anchorTaskTitle: String? = null,
    val anchorTaskDayKey: String? = null,
    val anchorTaskCompleted: Boolean = false,
    val dynamicSkyTintEnabled: Boolean = false,
    val ambientParticlesEnabled: Boolean = true,
    val recoveryBalanceMinutes: Int = 0,
    val recoveryLastEvaluatedDayKey: String = "",
    val recoveryClearedWeekendKey: String = "",
    val comebackBadgeEarnedCount: Int = 0
) {
    val proUnlocked: Boolean
        get() = allLooksUnlocked
}

@Immutable
data class StudyBlock(
    val id: String,
    val targetId: String,
    val subjectName: String,
    val colorHex: Long,
    val dayKey: String,
    val dayLabel: String,
    val recommendedMinutes: Int,
    val difficulty: SubjectDifficulty,
    val daysUntilExam: Int
)

@Immutable
data class PlannerUiState(
    val dailyHoursLimit: Float = 4f,
    val restDays: Set<Int> = setOf(0), // 0=Su..6=Sa
    val targets: List<PlannerTarget> = emptyList(),
    val generatedBlocks: List<StudyBlock> = emptyList()
)

@Immutable
data class SubTaskItem(
    val id: String,
    val title: String,
    val completed: Boolean = false
)

@Immutable
data class FocusTaskOption(
    val id: String,
    val title: String,
    val subjectId: String? = null,
    val durationMinutes: Int = 25,
    val completed: Boolean = false,
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val dueDateKey: String? = null,
    val xpAwarded: Boolean = false,
    val estimatedPomodoros: Int = 1,
    val completedPomodoros: Int = 0,
    val isHalfTime: Boolean = false,
    val subTasks: List<SubTaskItem> = emptyList(),
    val notes: String = "",
    val completedDateKey: String? = null
)

@Immutable
data class SessionCompleteSummary(
    val mode: TimerMode,
    val minutesCompleted: Int,
    val xpEarned: Int,
    val newStreakDays: Int,
    val subjectName: String?,
    val taskTitle: String?,
    val counted: Boolean = true,
    val doubledXp: Boolean = false,
    val isStrictMode: Boolean = false,
    val strictBonusXp: Int = 0,
    val revisionSaved: Boolean = false,
    val energyLevel: EnergyLevel = EnergyLevel.NORMAL,
    val baseFocusXp: Int = xpEarned,
    val streakBonusPercent: Int = 0,
    val streakBonusXp: Int = 0,
    val dailyGoalBonusXp: Int = 0,
    val deepFocusBonusXp: Int = 0,
    val sessionLogId: String? = null,
    val focusQualityRating: Int = 0
)

@Immutable
data class RankInfo(
    val level: Int,
    val rankName: String,
    val currentLevelXp: Int,
    val nextLevelXp: Int
) {
    fun progressFor(lifetimeXp: Int): Float {
        val span = (nextLevelXp - currentLevelXp).coerceAtLeast(1)
        return ((lifetimeXp - currentLevelXp).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    }
}

@Immutable
data class TimerUiState(
    val mode: TimerMode = TimerMode.FOCUS,
    val focusDurationMinutes: Int = 25,
    val breakDurationMinutes: Int = 10,
    val remainingSeconds: Int = 25 * 60,
    val elapsedSeconds: Int = 0,
    val isRunning: Boolean = false,
    val isPaused: Boolean = false,
    val isFullscreen: Boolean = false,
    val clockStyle: ClockStyle = ClockStyle.RADIAL_ARC,
    val clockFont: ClockFont = ClockFont.SANS,
    val ambientSound: AmbientSound = AmbientSound.OFF,
    val ambientVolume: Float = 0.55f,
    val chimeTone: ChimeTone = ChimeTone.SOFT_BELL,
    val autoPomodoroEnabled: Boolean = false,
    val continuousModeEnabled: Boolean = false,
    val autoFullscreenOnStart: Boolean = true,
    val soundMuted: Boolean = false,
    val selectedSubjectId: String? = null, // null == "All"
    val selectedTaskId: String? = null,
    val selectedTaskTitle: String? = null,
    val strictModeEnabled: Boolean = false,
    val energyLevel: EnergyLevel = EnergyLevel.NORMAL
) {
    val activeTargetMinutes: Int
        get() = when (mode) {
            TimerMode.FOCUS -> focusDurationMinutes
            TimerMode.BREAK -> breakDurationMinutes
            TimerMode.COUNT_UP -> MAX_COUNT_UP_MINUTES
        }

    val displaySeconds: Int
        get() = when (mode) {
            TimerMode.COUNT_UP -> elapsedSeconds
            TimerMode.FOCUS, TimerMode.BREAK -> remainingSeconds
        }

    val progress: Float
        get() = when (mode) {
            TimerMode.COUNT_UP -> (elapsedSeconds.toFloat() / (MAX_COUNT_UP_MINUTES * 60f)).coerceIn(0f, 1f)
            TimerMode.FOCUS, TimerMode.BREAK -> {
                val total = (activeTargetMinutes * 60).coerceAtLeast(60)
                ((total - remainingSeconds).toFloat() / total.toFloat()).coerceIn(0f, 1f)
            }
        }

    val formattedClock: String
        get() = formatClockSeconds(displaySeconds)

    companion object {
        const val MIN_FOCUS_MINUTES = 1
        const val MAX_FOCUS_MINUTES = 180
        const val MIN_BREAK_MINUTES = 1
        const val MAX_BREAK_MINUTES = 60
        const val MAX_COUNT_UP_MINUTES = 180
        const val MIN_COUNT_UP_SAVE_MINUTES = 10

        fun formatClockSeconds(totalSeconds: Int): String {
            val safe = totalSeconds.coerceAtLeast(0)
            val hours = safe / 3600
            val minutes = (safe % 3600) / 60
            val seconds = safe % 60
            return if (hours > 0) {
                "%d:%02d:%02d".format(hours, minutes, seconds)
            } else {
                "%02d:%02d".format(minutes, seconds)
            }
        }
    }
}

@Immutable
data class StudySessionLog(
    val id: String,
    val timestampMs: Long,
    val dayKey: String,
    val hourOfDay: Int,
    val durationMinutes: Int,
    val xpEarned: Int,
    val subjectId: String?,
    val subjectName: String?,
    val subjectColorHex: Long?,
    val taskTitle: String?,
    val energyLevel: String? = null,
    val isStrictMode: Boolean = false,
    val startTimeMs: Long = 0L,
    val endTimeMs: Long = 0L,
    val slotMinutes: Map<String, Int> = emptyMap(),
    val isSplitSegment: Boolean = false,
    val completedNormally: Boolean = true,
    val focusQualityRating: Int = 0
)

@Immutable
data class WeeklyDayComparison(
    val dayLabel: String, // Mon..Sun
    val thisWeekMinutes: Int,
    val lastWeekMinutes: Int,
    val thisWeekDayKey: String,
    val lastWeekDayKey: String
)

@Immutable
data class HeatmapDayCell(
    val dayKey: String,
    val displayDate: String,
    val minutes: Int,
    val intensity: Int, // 0..4
    val isFrozen: Boolean = false
)

@Immutable
data class SubjectTimeSlice(
    val subjectId: String?,
    val label: String,
    val colorHex: Long,
    val minutes: Int,
    val percentage: Int
)

@Immutable
data class PeakHourBucket(
    val label: String,
    val subLabel: String,
    val minutes: Int
)

@Immutable
data class DailyTaskCount(
    val dayLabel: String,
    val dayKey: String,
    val completedCount: Int
)

@Immutable
data class WeeklyReportData(
    val title: String,
    val dateRangeLabel: String,
    val totalMinutes: Int,
    val sessionsCount: Int,
    val activeDays: Int,
    val streakDays: Int,
    val level: Int,
    val rankName: String,
    val lifetimeXp: Int,
    val dailyMinutes: List<Int>, // 7 entries Mon..Sun
    val dayLabels: List<String> = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
)

@Immutable
data class ConsistencyStats(
    val daysGoalMetLast30: Int = 0,
    val trackedDaysLast30: Int = 30,
    val consistencyPercent: Int = 0,
    val peakSlotLabel: String = "—",
    val peakSlotAvgMinutes: Int = 0,
    val peakSlotTotalMinutes: Int = 0
)

@Immutable
data class SessionQualityStats(
    val averageSessionMinutes: Int = 0,
    val completedSessions: Int = 0,
    val abandonedSessions: Int = 0,
    val completionRatePercent: Int = 100
)

enum class InsightsTimeRange(val key: String, val label: String) {
    DAILY("daily", "Daily"),
    WEEKLY("weekly", "Weekly"),
    MONTHLY("monthly", "Monthly"),
    YEARLY("yearly", "Yearly")
}

@Immutable
data class InsightsUiState(
    val focusScore: Int = 0,
    val focusTier: String = "Building",
    val totalMinutesAllTime: Int = 0,
    val activeDaysAllTime: Int = 0,
    val longestStreakDays: Int = 0,
    val streakFreezes: Int = 0,
    val isTodayFrozen: Boolean = false,
    val weeklyComparison: List<WeeklyDayComparison> = emptyList(),
    val heatmapDays: List<HeatmapDayCell> = emptyList(),
    val subjectSlices: List<SubjectTimeSlice> = emptyList(),
    val peakHourBuckets: List<PeakHourBucket> = emptyList(),
    val peakHourIndex: Int = -1,
    val weeklyTasksCompleted: List<DailyTaskCount> = emptyList(),
    val recentSessions: List<StudySessionLog> = emptyList(),
    val thisWeekReport: WeeklyReportData = WeeklyReportData(
        title = "This Week",
        dateRangeLabel = "",
        totalMinutes = 0,
        sessionsCount = 0,
        activeDays = 0,
        streakDays = 0,
        level = 1,
        rankName = "Beginner",
        lifetimeXp = 0,
        dailyMinutes = List(7) { 0 }
    ),
    val lastWeekReport: WeeklyReportData = WeeklyReportData(
        title = "Last Week",
        dateRangeLabel = "",
        totalMinutes = 0,
        sessionsCount = 0,
        activeDays = 0,
        streakDays = 0,
        level = 1,
        rankName = "Beginner",
        lifetimeXp = 0,
        dailyMinutes = List(7) { 0 }
    ),
    val energyInsight: EnergyInsight = EnergyInsight(),
    val dailyMinutesByDate: Map<String, Int> = emptyMap(),
    val frozenDatesSet: Set<String> = emptySet(),
    val consistencyStats: ConsistencyStats = ConsistencyStats(),
    val sessionQualityStats: SessionQualityStats = SessionQualityStats(),
    val smartActionableTip: String = "",
    val avgFocusQualityRating: Float = 0f,
    val ratedSessionsCount: Int = 0,
    val ghostPace: GhostPaceSnapshot = GhostPaceSnapshot(),
    val energyCurve: EnergyCurveSnapshot = EnergyCurveSnapshot(),
    val recoveryBalanceMinutes: Int = 0,
    val isWeekendRecoveryActive: Boolean = false
)

@Immutable
data class StudyFlowUiState(
    val activeTab: StudyTab = StudyTab.TIMER,
    val isDarkTheme: Boolean = false,
    val todayMinutes: Int = 0,
    val sessionsToday: Int = 0,
    val dailyGoalMinutes: Int = 240,
    val streakDays: Int = 0,
    val lifetimeXp: Int = 0,
    val dailyXp: Int = 0,
    val dailyXpCap: Int = 240,
    val dailyBonusXp: Int = 0,
    val dailyBonusXpCap: Int = 100,
    val spendableXp: Int = 0,
    val alertsEnabled: Boolean = false,
    val buddyCollapsed: Boolean = false,
    val buddyBubbleOpen: Boolean = false,
    val buddyVerticalOffsetDp: Float = 0f,
    val reminderCount: Int = 0,
    val subjects: List<StudySubject> = emptyList(),
    val tasks: List<FocusTaskOption> = emptyList(),
    val timer: TimerUiState = TimerUiState(),
    val lastCompletedSession: SessionCompleteSummary? = null,
    val insights: InsightsUiState = InsightsUiState(),
    val dailyGoalTitle: String = "Daily Study Goal",
    val planner: PlannerUiState = PlannerUiState(),
    val dailyReminder: DailyReminderState = DailyReminderState(),
    val sessionHistory: List<StudySessionLog> = emptyList(),
    val personalization: PersonalizationState = PersonalizationState(),
    val cloudAccount: CloudAccountState = CloudAccountState(),
    val xpAdsWatchedToday: Int = 0,
    val xpAdTimestamps: List<Long> = emptyList(),
    val freezeAdWatchedToday: Boolean = false,
    val dailyPomodoroBonusCount: Int = 0,
    val welcomeBackPrompt: Boolean = false,
    val incomingNudge: IncomingNudge? = null,
    val leaderboardEntries: List<LeaderboardEntry> = emptyList(),
    val studyRoom: StudyRoom? = null,
    val streakShieldNotice: String? = null,
    val celebrationBurstTrigger: Int = 0,
    val recoveryNotice: String? = null,
    val livePresence: LivePresenceSnapshot = LivePresenceSnapshot()
) {
    val activeXpAdTimestamps: List<Long>
        get() {
            val cutoff = System.currentTimeMillis() - XP_AD_ROLLING_WINDOW_MS
            return xpAdTimestamps.filter { it > cutoff }.sorted()
        }

    val xpAdsLeftInWindow: Int
        get() = (XP_AD_MAX_PER_WINDOW - xpAdsWatchedToday.coerceAtLeast(0)).coerceIn(0, XP_AD_MAX_PER_WINDOW)

    val xpAdsResetInHours: Int
        get() {
            val now = java.util.Calendar.getInstance()
            val nextMidnight = (now.clone() as java.util.Calendar).apply {
                add(java.util.Calendar.DAY_OF_YEAR, 1)
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            val remainingMs = (nextMidnight.timeInMillis - now.timeInMillis).coerceAtLeast(0L)
            return ((remainingMs + 3_599_999L) / 3_600_000L).toInt().coerceIn(1, 24)
        }
    val rankInfo: RankInfo
        get() = computeRank(lifetimeXp)

    val dailyGoalPercent: Int
        get() {
            val goal = dailyGoalMinutes.coerceAtLeast(15)
            return ((todayMinutes * 100f) / goal).toInt().coerceIn(0, 999)
        }

    val formattedTodayShort: String
        get() = formatMinutesCompact(todayMinutes)

    companion object {
        private val LEVEL_THRESHOLDS = listOf(
            0 to "Beginner",
            150 to "Focused",
            400 to "Scholar",
            800 to "Achiever",
            1400 to "Strategist",
            2200 to "Prodigy",
            3200 to "Master",
            4600 to "Grandmaster",
            6400 to "Legend"
        )

        val SUBJECT_PALETTE = listOf(
            0xFFF43F5EL,
            0xFF38BDF8L,
            0xFF34D399L,
            0xFFA78BFAL,
            0xFFFBBF24L,
            0xFFFB923CL,
            0xFF2DD4BFL,
            0xFFEC4899L
        )

        fun computeRank(totalXp: Int): RankInfo = XpCalculator.computeRank(totalXp)

        const val XP_AD_MAX_PER_WINDOW = XpCalculator.REWARDED_AD_MAX_PER_WINDOW
        const val XP_AD_ROLLING_WINDOW_MS = XpCalculator.REWARDED_AD_WINDOW_MS

        fun formatMinutesCompact(minutes: Int): String {
            val safe = minutes.coerceAtLeast(0)
            if (safe < 60) return "${safe}m"
            val hours = safe / 60
            val mins = safe % 60
            return if (mins == 0) "${hours}h" else "${hours}h ${mins}m"
        }

        fun formatHoursCompact(minutes: Int): String {
            val safe = minutes.coerceAtLeast(0)
            return when {
                safe % 60 == 0 -> "${safe / 60}h"
                safe % 30 == 0 -> "${safe / 60}.5h"
                else -> formatMinutesCompact(safe)
            }
        }
    }
}
