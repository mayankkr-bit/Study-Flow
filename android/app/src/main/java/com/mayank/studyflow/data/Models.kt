package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

enum class AppTab(val label: String) {
    TIMER("Timer"),
    INSIGHTS("Insights"),
    TASKS("Tasks"),
    PLAN("Plan"),
    CALENDAR("Calendar"),
    MORE("More")
}

enum class TimerMode(val label: String, val minMinutes: Int, val maxMinutes: Int) {
    FOCUS("Focus", 1, 180),
    TIMER("Timer Mode", 10, 180),
    BREAK("Break", 1, 60)
}

enum class TaskPriority(val label: String, val colorHex: Long) {
    LOW("Low", 0xFF64748BL),
    NORMAL("Normal", 0xFF38BDF8L),
    HIGH("High", 0xFFEF4444L)
}

enum class ClockStyle(
    val id: String,
    val label: String,
    val subtitle: String,
    val xpCost: Int = 0
) {
    CLASSIC("classic", "Classic", "Sharp matte dial & thin arc", 0),
    NEON_GLOW("neon_glow", "Neon Glow", "Crisp luminous arc", 0),
    MINIMAL("minimal", "Minimal Dial", "Ultra-clean hairline ring", 0),
    FLIP("flip", "Flip Clock", "Split matte retro cards", 350),
    HOURGLASS("hourglass", "Hourglass", "Animated flowing sand", 450),
    PLANET("planet", "Planet Orbit", "Orbital progress ring", 500)
}

enum class ClockFont(val id: String, val label: String) {
    SANS("outfit", "Clean Sans"),
    MONO("jetbrains", "Mono Digits"),
    SERIF("playfair", "Editorial Serif"),
    DISPLAY("space", "Bold Geometric"),
    CURSIVE_CLASSIC("cinzel", "Classic Roman")
}

enum class AppLanguage(val code: String, val label: String) {
    EN("en", "English"),
    HI("hi", "हिन्दी"),
    ES("es", "Español"),
    FR("fr", "Français"),
    DE("de", "Deutsch"),
    PT("pt", "Português")
}

enum class AmbientSound(val id: String, val label: String, val emoji: String) {
    OFF("off", "Off", "🔇"),
    RAIN("rain", "Rain", "🌧️"),
    WHITE_NOISE("white_noise", "White Noise", "〰️"),
    FOREST("forest", "Forest", "🌲"),
    FIREPLACE("fireplace", "Fireplace", "🔥"),
    CAFE("cafe", "Café", "☕")
}

enum class ChimeSound(val id: String, val label: String, val emoji: String) {
    CLASSIC_BELL("classic_bell", "Classic Bell", "🔔"),
    CRYSTAL_ZEN("crystal_zen", "Crystal Zen", "✨"),
    DIGITAL_BEEP("digital_beep", "Digital Beep", "📟"),
    VICTORY_FANFARE("victory_fanfare", "Victory Fanfare", "🎺"),
    SOFT_MARIMBA("soft_marimba", "Soft Marimba", "🎵")
}

enum class ThemePalette(
    val id: String,
    val label: String,
    val accent: Color,
    val accentSecondary: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val auroraA: Color,
    val auroraB: Color,
    val xpCost: Int = 0
) {
    MIDNIGHT_AURORA(
        "aurora_peaks", "Aurora Peaks",
        Color(0xFF14B8A6), Color(0xFF38BDF8),
        Color(0xFF061A2C), Color(0xFF071122), Color(0xFF04070F),
        Color(0x5514B8A6), Color(0x4438BDF8), 0
    ),
    CRIMSON_CLOCK(
        "crimson", "StudyFlow Red",
        Color(0xFFDE082C), Color(0xFFFF6B4A),
        Color(0xFF200810), Color(0xFF12080D), Color(0xFF0B0B0F),
        Color(0x4DDE082C), Color(0x3AF97316), 0
    ),
    ROYAL_INDIGO(
        "indigo", "Royal Indigo",
        Color(0xFF818CF8), Color(0xFFC084FC),
        Color(0xFF18133A), Color(0xFF0E0B24), Color(0xFF060711),
        Color(0x4D818CF8), Color(0x3FC084FC), 300
    ),
    SOLAR_AMBER(
        "amber", "Solar Amber",
        Color(0xFFF59E0B), Color(0xFFFB7185),
        Color(0xFF261507), Color(0xFF150C07), Color(0xFF090707),
        Color(0x4AF59E0B), Color(0x38FB7185), 300
    ),
    EMERALD_ZEN(
        "emerald", "Emerald Zen",
        Color(0xFF10B981), Color(0xFF6EE7B7),
        Color(0xFF06251C), Color(0xFF061411), Color(0xFF040A08),
        Color(0x4F10B981), Color(0x3634D399), 400
    )
}

enum class BuddySkin(
    val id: String,
    val label: String,
    val bodyColor: Color,
    val cheekColor: Color,
    val xpCost: Int = 0
) {
    ORBIT("orbit", "Aurora Bot", Color(0xFF38BDF8), Color(0xFFF472B6), 0),
    EMBER("ember", "Crimson Spark", Color(0xFFDE082C), Color(0xFFFBBF24), 250),
    MOSS("moss", "Forest Bot", Color(0xFF10B981), Color(0xFFFDE68A), 300),
    LUNA("luna", "Midnight Luna", Color(0xFFA78BFA), Color(0xFF67E8F9), 400)
}

enum class BuddyAccessory(
    val id: String,
    val label: String,
    val emoji: String,
    val xpCost: Int
) {
    NONE("none", "None", "✨", 0),
    HEADPHONES("headphones", "Headphones", "🎧", 180),
    GLASSES("glasses", "Glasses", "👓", 220),
    GRAD_CAP("grad_cap", "Grad Cap", "🎓", 320),
    CROWN("crown", "Crown", "👑", 450)
}

@Immutable
data class Subject(
    val id: String,
    val name: String,
    val colorHex: Long
)

@Immutable
data class StudyTask(
    val id: String,
    val title: String,
    val subjectId: String?,
    val targetMinutes: Int = 25,
    val priority: TaskPriority = TaskPriority.NORMAL,
    val completed: Boolean = false,
    val completedDate: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Immutable
data class ExamItem(
    val id: String,
    val title: String,
    val subjectId: String?,
    val dateKey: String // yyyy-MM-dd
)

@Immutable
data class StudySession(
    val id: String,
    val dateKey: String, // yyyy-MM-dd
    val minutes: Int,
    val subjectId: String?,
    val taskId: String?,
    val mode: TimerMode,
    val completedAt: Long
)

@Immutable
data class AppState(
    val subjects: List<Subject> = emptyList(), // Clean start: NO preset subjects
    val tasks: List<StudyTask> = emptyList(),   // Clean start: NO preset tasks
    val exams: List<ExamItem> = emptyList(),    // Clean start: NO preset exams
    val sessions: List<StudySession> = emptyList(),
    val dailyGoalMinutes: Int = 120,
    val defaultFocusMinutes: Int = 25,
    val defaultBreakMinutes: Int = 10,
    val autoPomodoro: Boolean = false,
    val notificationsEnabled: Boolean = true,
    val language: AppLanguage = AppLanguage.EN,
    val ambientSound: AmbientSound = AmbientSound.OFF,
    val chimeSound: ChimeSound = ChimeSound.CLASSIC_BELL,
    val soundEnabled: Boolean = true,
    val clockStyle: ClockStyle = ClockStyle.CLASSIC,
    val clockFont: ClockFont = ClockFont.SANS,
    val themePalette: ThemePalette = ThemePalette.MIDNIGHT_AURORA,
    val lightMode: Boolean = false,
    val buddySkin: BuddySkin = BuddySkin.ORBIT,
    val buddyAccessory: BuddyAccessory = BuddyAccessory.NONE,
    val buddyXFraction: Float = 0.80f,
    val buddyYFraction: Float = 0.72f,
    val buddyVisible: Boolean = true,
    val selectedSubjectId: String? = null,
    val selectedTaskId: String? = null,
    val xp: Int = 0,
    val streakFreezes: Int = 1,
    val unlockedItems: Set<String> = emptySet(),
    val guideCompleted: Boolean = false
) {
    val level: Int get() = (xp / 250) + 1
    val xpInLevel: Int get() = xp % 250

    fun todayKey(): String = DateKeys.today()

    val todayMinutes: Int
        get() {
            val today = todayKey()
            return sessions.filter { it.dateKey == today && it.mode != TimerMode.BREAK }
                .sumOf { it.minutes }
        }

    val dailyGoalPercent: Int
        get() = ((todayMinutes * 100f) / dailyGoalMinutes.coerceAtLeast(1)).toInt().coerceIn(0, 999)

    val currentStreak: Int
        get() {
            val activeDays = sessions
                .filter { it.mode != TimerMode.BREAK && it.minutes >= 10 }
                .map { it.dateKey }
                .toSet()
            if (activeDays.isEmpty()) return 0
            var streak = 0
            val cal = Calendar.getInstance()
            val todayKey = DateKeys.format(cal.time)
            if (!activeDays.contains(todayKey)) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            while (activeDays.contains(DateKeys.format(cal.time))) {
                streak++
                cal.add(Calendar.DAY_OF_YEAR, -1)
            }
            return streak
        }

    fun hasUnlocked(id: String, cost: Int): Boolean =
        cost <= 0 || unlockedItems.contains(id)
}

object DateKeys {
    private val fmt = ThreadLocal.withInitial { SimpleDateFormat("yyyy-MM-dd", Locale.US) }

    fun today(): String = format(Date())

    fun format(date: Date): String = fmt.get()!!.format(date)

    fun daysAgo(days: Int): String {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -days)
        return format(cal.time)
    }

    fun daysUntil(dateKey: String): Int {
        return try {
            val target = fmt.get()!!.parse(dateKey) ?: return 0
            val nowCal = Calendar.getInstance().apply {
                set(Calendar.HOUR_OF_DAY, 0)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            val diffMs = target.time - nowCal.timeInMillis
            ((diffMs + 43_200_000L) / 86_400_000L).toInt()
        } catch (_: Exception) {
            0
        }
    }

    fun shortWeekday(dateKey: String): String {
        return try {
            val d = fmt.get()!!.parse(dateKey) ?: return ""
            SimpleDateFormat("EEE", Locale.US).format(d)
        } catch (_: Exception) {
            ""
        }
    }

    fun monthLabel(year: Int, monthZeroIndexed: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, 1)
        }
        return SimpleDateFormat("MMMM yyyy", Locale.US).format(cal.time)
    }

    fun keyFor(year: Int, monthZeroIndexed: Int, day: Int): String {
        val cal = Calendar.getInstance().apply {
            set(Calendar.YEAR, year)
            set(Calendar.MONTH, monthZeroIndexed)
            set(Calendar.DAY_OF_MONTH, day)
        }
        return format(cal.time)
    }
}

val SUBJECT_COLOR_PRESETS = listOf(
    0xFF14B8A6L,
    0xFF38BDF8L,
    0xFFDE082CL,
    0xFF818CF8L,
    0xFFF59E0BL,
    0xFF10B981L,
    0xFFEC4899L,
    0xFFA855F7L
)
