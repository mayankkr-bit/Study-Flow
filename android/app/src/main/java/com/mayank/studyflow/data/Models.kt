package com.mayank.studyflow.data

import androidx.compose.runtime.Immutable
import java.util.Calendar
import java.util.Locale

enum class AppTab(val label: String) {
    TIMER("Timer"),
    INSIGHTS("Insights"),
    TASKS("Tasks"),
    PLAN("Plan"),
    CALENDAR("Calendar"),
    MORE("More")
}

enum class MoreSubTab(val label: String) {
    REWARDS("Rewards"),
    APPEARANCE("Appearance"),
    SHOP("Shop & Pro"),
    REMINDERS("Reminders"),
    GENERAL("General")
}

enum class TimerMode(val label: String) {
    FOCUS("Focus"),
    TIMER("Timer Mode"),
    BREAK("Break")
}

enum class AppLanguage(val code: String, val nativeName: String, val flag: String) {
    EN("en", "English", "EN"),
    HI("hi", "हिन्दी", "HI"),
    ES("es", "Español", "ES"),
    FR("fr", "Français", "FR"),
    DE("de", "Deutsch", "DE"),
    PT("pt", "Português", "PT")
}

enum class AccentTheme(
    val id: String,
    val label: String,
    val primaryHex: Long,
    val secondaryHex: Long,
    val xpPrice: Int = 0
) {
    AURORA("aurora", "Aurora Teal", 0xFF14B8A6, 0xFF38BDF8, 0),
    CRIMSON("crimson", "Crimson Red", 0xFFEF4444, 0xFFF97316, 0),
    BLUEY("bluey", "Sky Blue", 0xFF38BDF8, 0xFF6366F1, 0),
    INDIGO("indigo", "Indigo Glow", 0xFF818CF8, 0xFFA78BFA, 0),
    EMERALD("emerald", "Emerald Mint", 0xFF10B981, 0xFF06B6D4, 0),
    AMBER("amber", "Amber Fire", 0xFFF59E0B, 0xFFEF4444, 0),
    ROSE("rose", "Rose Blush", 0xFFF43F5E, 0xFFEC4899, 0),
    NEON("neon", "Neon Cyber", 0xFFD946EF, 0xFF6366F1, 600),
    GOLD("gold", "Golden Hour", 0xFFF59E0B, 0xFFEAB308, 700),
    ROYAL("royal", "Royal Velvet", 0xFFA855F7, 0xFFEC4899, 800),
    CORAL("coral", "Coral Reef", 0xFFFB7185, 0xFFF59E0B, 600),
    OCEAN("ocean", "Deep Ocean", 0xFF0EA5E9, 0xFF22D3EE, 500),
    LIME("lime", "Electric Lime", 0xFF84CC16, 0xFF22C55E, 600),
    LAVENDER("lavender", "Lavender Mist", 0xFFC4B5FD, 0xFFF472B6, 700),
    MONO("mono", "Titanium Mono", 0xFFE2E8F0, 0xFF94A3B8, 500),
    SUNRISE("sunrise", "Sunrise Flame", 0xFFFB923C, 0xFFF43F5E, 700)
}

enum class SurfacePalette(
    val id: String,
    val label: String,
    val isLight: Boolean,
    val bgHex: Long,
    val cardHex: Long,
    val cardAltHex: Long,
    val borderHex: Long,
    val textPrimaryHex: Long,
    val textMutedHex: Long,
    val xpPrice: Int = 0
) {
    GLASS("glass", "Liquid Glass", false, 0xFF07111F, 0xCC0F172A, 0xB81E293B, 0x28FFFFFF, 0xFFF8FAFC, 0xFF94A3B8, 0),
    MIDNIGHT("midnight", "Midnight", false, 0xFF020617, 0xD90B1224, 0xC8131D36, 0x24FFFFFF, 0xFFF1F5F9, 0xFF94A3B8, 0),
    AMOLED("amoled", "AMOLED Black", false, 0xFF000000, 0xEB0A0A0D, 0xDF14141A, 0x22FFFFFF, 0xFFFFFFFF, 0xFFA1A1AA, 500),
    GRAPHITE("graphite", "Graphite", false, 0xFF111318, 0xD91A1E26, 0xCF242A35, 0x24FFFFFF, 0xFFF3F4F6, 0xFF9CA3AF, 500),
    MOCHA("mocha", "Mocha", false, 0xFF17110E, 0xD9241B16, 0xCF30241D, 0x26FED7AA, 0xFFFAF5F0, 0xFFC7B2A3, 600),
    FOREST("forest", "Forest Night", false, 0xFF06130F, 0xD90C221B, 0xCF123027, 0x246EE7B7, 0xFFECFDF5, 0xFF94C5B4, 600),
    PLUM("plum", "Velvet Plum", false, 0xFF140B1A, 0xD922132D, 0xCF2E1A3C, 0x26E879F9, 0xFFFAF5FF, 0xFFC4B0D6, 700),
    SKY("sky", "Day Sky", true, 0xFFF0F7FF, 0xEBFFFFFF, 0xDFF1F5F9, 0x1E0F172A, 0xFF0F172A, 0xFF475569, 0),
    PAPER("paper", "Warm Paper", true, 0xFFFAF6F0, 0xF0FFFFFF, 0xE8F3ECE2, 0x203E2F1E, 0xFF1F1A14, 0xFF6B5E50, 500),
    MINT("mint", "Mint Cream", true, 0xFFEEFBF6, 0xEDFFFFFF, 0xE6DCF5EC, 0x200F3D2E, 0xFF0D281F, 0xFF46695D, 500),
    LILAC("lilac", "Lilac Haze", true, 0xFFF6F1FF, 0xEDFFFFFF, 0xE6ECE3FA, 0x202D1B4E, 0xFF1E1433, 0xFF62557A, 600)
}

enum class ClockStyle(val id: String, val label: String, val xpPrice: Int = 0) {
    CLASSIC("classic", "Classic Ring", 0),
    NEON_GLOW("neon", "Neon Glow", 1500),
    MINIMAL("dial", "Minimal Dial", 2000),
    FLIP("flip", "Flip Clock", 2500),
    HOURGLASS("glass", "Hourglass", 3000),
    PLANET("orbit", "Planet Orbit", 4000),
    LIQUID_WAVE("liquid", "Liquid Wave", 3500),
    SUNRISE_ARC("sunarc", "Sunrise Arc", 3000),
    BREATHING_PULSE("pulse", "Breathing Pulse", 2500)
}

enum class StudyFont(val id: String, val label: String, val xpPrice: Int = 0) {
    MODERN_SANS("sans", "Modern Sans", 0),
    TECH_MONO("mono", "Tech Mono", 0),
    EDITORIAL_SERIF("serif", "Editorial Serif", 0),
    SPACE_TECH("space", "Space Tech", 800),
    OUTFIT_SOFT("outfit", "Outfit Soft", 0),
    CINZEL_ROYAL("cinzel", "Cinzel Royal", 1200)
}

enum class AmbientSound(val id: String, val label: String, val xpPrice: Int = 0) {
    OFF("off", "Off", 0),
    RAIN("rain", "Rain", 0),
    WHITE_NOISE("brown", "White Noise", 0),
    FOREST("hum", "Forest", 0),
    FIREPLACE("fire", "Fireplace", 1000),
    CAFE("cafe", "Café", 1000)
}

enum class ChimeSound(val id: String, val label: String) {
    CLASSIC_BELL("classic", "Classic Bell"),
    CRYSTAL_ZEN("zen", "Crystal Zen"),
    DIGITAL_BEEP("digital", "Digital Beep"),
    VICTORY_FANFARE("fanfare", "Victory Fanfare"),
    SOFT_MARIMBA("marimba", "Soft Marimba")
}

enum class BuddySkin(val id: String, val label: String, val xpPrice: Int) {
    NONE("none", "Classic Buddy", 0),
    HEADPHONES("headphones", "Lo-Fi Headphones", 600),
    GLASSES("glasses", "Focus Glasses", 800),
    GRADCAP("gradcap", "Scholar Cap", 1000),
    AURA("aura", "Radiant Aura", 1200)
}

enum class WallpaperId(val id: String, val label: String, val xpPrice: Int = 0) {
    AURORA_PEAKS("aurora_peaks", "Midnight Aurora", 0),
    SF_SKY("sf_sky", "Day & Night Sky", 0),
    CRIMSON("crimson", "Crimson Noir", 0),
    AURORA("aurora", "Teal Aurora", 0),
    COSMIC("cosmic", "Cosmic Drift", 0),
    INK_NAVY("ink_navy", "Ink Navy", 0),
    LEAVES("leaves", "Quiet Leaves", 400),
    NATURE("nature", "Forest Mist", 400),
    EMERALD_SILK("emerald_silk", "Emerald Silk", 500),
    GLACIER("glacier", "Glacier Blue", 500),
    OCEAN_HORIZON("ocean_horizon", "Ocean Horizon", 500),
    LAVENDER_CLOUDS("lavender_clouds", "Lavender Clouds", 600),
    MISTY_PINES("misty_pines", "Misty Pines", 600),
    NEON_HORIZON("neon_horizon", "Neon Horizon", 800),
    AURORA_VEIL("aurora_veil", "Aurora Veil", 800),
    GOLDEN_DUSK("golden_dusk", "Golden Dusk", 700),
    MIDNIGHT_DUNES("midnight_dunes", "Midnight Dunes", 700),
    SAKURA_PAGODA("sakura_pagoda", "Sakura Night", 900),
    SATURN_NEBULA("saturn_nebula", "Saturn Nebula", 900),
    ALPINE_LAKE("alpine_lake", "Alpine Lake", 700),
    DEEP_OCEAN("deep_ocean", "Deep Ocean", 500),
    ROSE_GOLD("rose_gold", "Rose Gold", 800),
    EMBER_GLOW("ember_glow", "Ember Glow", 700),
    STARFIELD("starfield", "Deep Starfield", 600),
    VIOLET_SILK("violet_silk", "Violet Silk", 700),
    OBSIDIAN("obsidian", "Obsidian Pure", 500),
    CYBER_GRID("cyber_grid", "Cyber Grid", 1000)
}

@Immutable
data class CompleteLook(
    val id: String,
    val label: String,
    val accent: AccentTheme,
    val palette: SurfacePalette,
    val wallpaper: WallpaperId,
    val font: StudyFont,
    val isLight: Boolean,
    val xpPrice: Int = 0
)

val COMPLETE_LOOKS: List<CompleteLook> = listOf(
    CompleteLook("aurora_peaks", "Midnight Aurora", AccentTheme.AURORA, SurfacePalette.GLASS, WallpaperId.AURORA_PEAKS, StudyFont.OUTFIT_SOFT, false, 0),
    CompleteLook("midnight_focus", "Midnight Focus", AccentTheme.INDIGO, SurfacePalette.MIDNIGHT, WallpaperId.INK_NAVY, StudyFont.MODERN_SANS, false, 0),
    CompleteLook("amoled_pure", "AMOLED Pure", AccentTheme.CRIMSON, SurfacePalette.AMOLED, WallpaperId.OBSIDIAN, StudyFont.TECH_MONO, false, 600),
    CompleteLook("mocha_study", "Mocha Study", AccentTheme.AMBER, SurfacePalette.MOCHA, WallpaperId.GOLDEN_DUSK, StudyFont.EDITORIAL_SERIF, false, 700),
    CompleteLook("forest_retreat", "Forest Retreat", AccentTheme.EMERALD, SurfacePalette.FOREST, WallpaperId.MISTY_PINES, StudyFont.OUTFIT_SOFT, false, 700),
    CompleteLook("ocean_deep", "Ocean Deep", AccentTheme.OCEAN, SurfacePalette.MIDNIGHT, WallpaperId.DEEP_OCEAN, StudyFont.MODERN_SANS, false, 600),
    CompleteLook("paper_light", "Paper Light", AccentTheme.AMBER, SurfacePalette.PAPER, WallpaperId.SF_SKY, StudyFont.EDITORIAL_SERIF, true, 0),
    CompleteLook("mint_fresh", "Mint Fresh", AccentTheme.EMERALD, SurfacePalette.MINT, WallpaperId.EMERALD_SILK, StudyFont.OUTFIT_SOFT, true, 500),
    CompleteLook("lilac_haze", "Lilac Haze", AccentTheme.LAVENDER, SurfacePalette.LILAC, WallpaperId.LAVENDER_CLOUDS, StudyFont.OUTFIT_SOFT, true, 600),
    CompleteLook("cyber_neon", "Cyber Neon", AccentTheme.NEON, SurfacePalette.MIDNIGHT, WallpaperId.NEON_HORIZON, StudyFont.SPACE_TECH, false, 1200),
    CompleteLook("royal_velvet", "Royal Velvet", AccentTheme.ROYAL, SurfacePalette.PLUM, WallpaperId.VIOLET_SILK, StudyFont.CINZEL_ROYAL, false, 1200),
    CompleteLook("golden_hour", "Golden Hour", AccentTheme.GOLD, SurfacePalette.MOCHA, WallpaperId.GOLDEN_DUSK, StudyFont.CINZEL_ROYAL, false, 1000),
    CompleteLook("sakura_calm", "Sakura Calm", AccentTheme.ROSE, SurfacePalette.PLUM, WallpaperId.SAKURA_PAGODA, StudyFont.EDITORIAL_SERIF, false, 1000),
    CompleteLook("orbit_space", "Orbit Space", AccentTheme.BLUEY, SurfacePalette.AMOLED, WallpaperId.SATURN_NEBULA, StudyFont.SPACE_TECH, false, 1100),
    CompleteLook("synthwave", "Synthwave", AccentTheme.NEON, SurfacePalette.PLUM, WallpaperId.NEON_HORIZON, StudyFont.TECH_MONO, false, 1000),
    CompleteLook("cyber_grid", "Cyber Grid", AccentTheme.LIME, SurfacePalette.GRAPHITE, WallpaperId.CYBER_GRID, StudyFont.SPACE_TECH, false, 1100),
    CompleteLook("ember_night", "Ember Night", AccentTheme.SUNRISE, SurfacePalette.MOCHA, WallpaperId.EMBER_GLOW, StudyFont.OUTFIT_SOFT, false, 900),
    CompleteLook("aurora_veil", "Aurora Veil", AccentTheme.AURORA, SurfacePalette.FOREST, WallpaperId.AURORA_VEIL, StudyFont.OUTFIT_SOFT, false, 900),
    CompleteLook("obsidian_gold", "Obsidian Gold", AccentTheme.GOLD, SurfacePalette.AMOLED, WallpaperId.OBSIDIAN, StudyFont.CINZEL_ROYAL, false, 1400),
    CompleteLook("rose_gold", "Rose Gold", AccentTheme.CORAL, SurfacePalette.PLUM, WallpaperId.ROSE_GOLD, StudyFont.EDITORIAL_SERIF, false, 1100)
)

enum class ExamImportance(val id: String, val label: String, val weight: Int, val colorHex: Long) {
    LOW("low", "Low", 1, 0xFF64748B),
    NORMAL("normal", "Normal", 2, 0xFF38BDF8),
    HIGH("high", "High", 3, 0xFFF59E0B),
    CRITICAL("critical", "Critical", 4, 0xFFF43F5E)
}

enum class PlanDifficulty(val id: String, val label: String, val multiplier: Float) {
    EASY("easy", "Easy", 0.85f),
    MEDIUM("medium", "Medium", 1.0f),
    HARD("hard", "Hard", 1.35f)
}

@Immutable
data class SubjectItem(
    val id: String,
    val name: String,
    val colorHex: Long
)

@Immutable
data class StudyTask(
    val id: String,
    val title: String,
    val subjectId: String? = null,
    val targetMinutes: Int = 25,
    val loggedMinutes: Int = 0,
    val completed: Boolean = false,
    val dueDateIso: String = ""
)

@Immutable
data class StudySession(
    val id: String,
    val dateIso: String,
    val minutes: Int,
    val mode: TimerMode,
    val subjectId: String? = null,
    val taskId: String? = null,
    val startedAtMs: Long = 0L
)

@Immutable
data class ExamItem(
    val id: String,
    val title: String,
    val dateIso: String,
    val timeHhMm: String = "09:00",
    val subjectId: String? = null,
    val importance: ExamImportance = ExamImportance.HIGH
)

@Immutable
data class StudyPlanSubject(
    val id: String,
    val name: String,
    val examDateIso: String,
    val difficulty: PlanDifficulty = PlanDifficulty.MEDIUM,
    val hoursNeeded: Int = 10,
    val colorHex: Long = 0xFF14B8A6
)

@Immutable
data class StudyReminder(
    val id: String,
    val title: String,
    val timeHhMm: String = "08:00",
    val enabled: Boolean = true
)

@Immutable
data class QuestDef(
    val id: String,
    val title: String,
    val desc: String,
    val target: Int,
    val xp: Int,
    val kind: String // "minutes", "sessions", "tasks", "days"
)

@Immutable
data class BadgeDef(
    val id: String,
    val title: String,
    val desc: String,
    val xp: Int,
    val iconName: String
)

@Immutable
data class XpLevel(val level: Int, val name: String, val minXp: Int)

object XpConfig {
    const val DAILY_CAP = 400
    const val PER_MINUTE = 1
    const val MIN_SESSION_MINUTES = 10
    const val FULL_SESSION_BONUS = 20
    const val DAILY_GOAL_BONUS = 40
    const val COUNTUP_DAILY_MINUTE_CAP = 120
    const val STREAK_FREEZE_COST = 300
    const val MAX_STREAK_FREEZES = 3
    const val RESCUE_BASE = 100
    const val RESCUE_PER_STREAK_DAY = 20
    const val RESCUE_MAX_PER_DAY = 800
    const val RESCUE_MIN_STREAK = 3
    const val RESCUE_MAX_MISSED_DAYS = 2
    const val RESCUE_COOLDOWN_DAYS = 7
    const val DAILY_QUEST_BONUS = 20
    const val WEEKLY_QUEST_BONUS = 60
    const val PRO_CODE_SHA256 = "0511543D27AB4DCA10E12CF92196A8EB092D308355A9E81E0B5FA3A19A31CC68"
    const val PRIVACY_POLICY_URL = "https://mayankkr-bit.github.io/Study-Flow/privacy.html"

    val STREAK_BONUSES = mapOf(3 to 10, 7 to 10, 14 to 10, 30 to 10)

    val LEVELS = listOf(
        XpLevel(1, "Beginner", 0),
        XpLevel(2, "Learner", 500),
        XpLevel(3, "Focused", 1500),
        XpLevel(4, "Scholar", 4000),
        XpLevel(5, "Master", 9000),
        XpLevel(6, "Legend", 20000)
    )

    val DAILY_QUEST_POOL = listOf(
        QuestDef("min30", "Warm Up", "Focus for 30 minutes", 30, 15, "minutes"),
        QuestDef("min60", "Deep Hour", "Focus for 60 minutes", 60, 30, "minutes"),
        QuestDef("min90", "Flow State", "Focus for 90 minutes", 90, 40, "minutes"),
        QuestDef("min120", "Two-Hour Climb", "Focus for 120 minutes", 120, 50, "minutes"),
        QuestDef("ses1", "First Step", "Complete 1 focus session", 1, 10, "sessions"),
        QuestDef("ses2", "Double Down", "Complete 2 focus sessions", 2, 30, "sessions"),
        QuestDef("ses3", "Triple Lock", "Complete 3 focus sessions", 3, 45, "sessions"),
        QuestDef("task2", "Task Finisher", "Complete 2 tasks today", 2, 20, "tasks")
    )

    val WEEKLY_QUESTS = listOf(
        QuestDef("w_hours5", "5-Hour Week", "Study 300 minutes this week", 300, 80, "minutes"),
        QuestDef("w_ses10", "Session Ten", "Finish 10 focus sessions", 10, 70, "sessions"),
        QuestDef("w_days5", "5-Day Rhythm", "Study on 5 different days", 5, 50, "days"),
        QuestDef("w_tasks10", "Checklist Clear", "Finish 10 tasks this week", 10, 40, "tasks")
    )

    val BADGES = listOf(
        BadgeDef("ses1", "First Spark", "Complete 1 session", 10, "bolt"),
        BadgeDef("ses10", "Momentum", "Complete 10 sessions", 25, "flame"),
        BadgeDef("ses50", "Dedicated", "Complete 50 sessions", 60, "star"),
        BadgeDef("ses100", "Centurion", "Complete 100 sessions", 120, "military"),
        BadgeDef("streak3", "3-Day Habit", "Reach a 3-day streak", 15, "fire"),
        BadgeDef("streak7", "Week Warrior", "Reach a 7-day streak", 40, "shield"),
        BadgeDef("streak14", "Fortnight", "Reach a 14-day streak", 80, "trophy"),
        BadgeDef("streak30", "Unstoppable", "Reach a 30-day streak", 150, "crown"),
        BadgeDef("hours10", "10 Hours", "Log 10 total study hours", 30, "clock"),
        BadgeDef("hours50", "50 Hours", "Log 50 total study hours", 80, "timer"),
        BadgeDef("hours100", "100 Hours", "Log 100 total study hours", 150, "diamond"),
        BadgeDef("hours250", "Grandmaster", "Log 250 total study hours", 250, "workspace"),
        BadgeDef("goal", "Goal Getter", "Hit your daily goal", 20, "flag"),
        BadgeDef("scholar", "Scholar Rank", "Reach Level 4 Scholar", 50, "school"),
        BadgeDef("master", "Master Rank", "Reach Level 5 Master", 100, "auto_awesome"),
        BadgeDef("quests10", "Quest Hunter", "Claim 10 daily quests", 40, "checklist"),
        BadgeDef("weekly5", "Weekly Pro", "Claim 5 weekly quests", 50, "calendar"),
        BadgeDef("perfectw", "Perfect Week", "Study all 7 days of a week", 80, "verified")
    )

    fun levelFor(xp: Int): XpLevel = LEVELS.lastOrNull { xp >= it.minXp } ?: LEVELS.first()

    fun nextLevelFor(xp: Int): XpLevel? = LEVELS.firstOrNull { xp < it.minXp }

    fun dailyQuestsForDate(dateIso: String): List<QuestDef> {
        var hash = 0
        for (ch in dateIso) hash = (hash * 31 + ch.code) and 0x7FFFFFFF
        val pool = DAILY_QUEST_POOL
        val chosen = mutableListOf<QuestDef>()
        var idx = hash % pool.size
        while (chosen.size < 3) {
            val item = pool[idx % pool.size]
            if (item !in chosen) chosen.add(item)
            idx += 3
        }
        return chosen
    }
}

@Immutable
data class StudyFlowState(
    // Clean empty defaults — ZERO hardcoded preset subjects/exams/tasks
    val subjects: List<SubjectItem> = emptyList(),
    val tasks: List<StudyTask> = emptyList(),
    val sessions: List<StudySession> = emptyList(),
    val exams: List<ExamItem> = emptyList(),
    val planSubjects: List<StudyPlanSubject> = emptyList(),
    val planDailyHours: Float = 4f,
    val planRestDays: Set<Int> = emptySet(), // 1=Sun .. 7=Sat (Calendar.DAY_OF_WEEK)
    val planCompletedBlocks: Set<String> = emptySet(), // "yyyy-MM-dd|subjectId"
    val reminders: List<StudyReminder> = emptyList(),
    val dailyGoalMinutes: Int = 180,
    val goalTitle: String = "Deep Study Goal",
    val activeSubjectId: String? = null,
    val activeTaskId: String? = null,
    val lastFocusMinutes: Int = 25,
    val lastBreakMinutes: Int = 10,
    val autoPomodoro: Boolean = false,
    val ambientSound: AmbientSound = AmbientSound.OFF,
    val ambientVolume: Float = 0.7f,
    val chimeSound: ChimeSound = ChimeSound.CLASSIC_BELL,
    val soundEnabled: Boolean = true,
    val notificationsEnabled: Boolean = true,
    val clockTiltEnabled: Boolean = true,
    val use24HourTime: Boolean = false,
    val language: AppLanguage = AppLanguage.EN,
    val languagePicked: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val isDarkMode: Boolean = true,
    val activeLookId: String = "aurora_peaks",
    val surfacePalette: SurfacePalette = SurfacePalette.GLASS,
    val accentTheme: AccentTheme = AccentTheme.AURORA,
    val clockStyle: ClockStyle = ClockStyle.CLASSIC,
    val studyFont: StudyFont = StudyFont.OUTFIT_SOFT,
    val wallpaper: WallpaperId = WallpaperId.AURORA_PEAKS,
    val buddyEnabled: Boolean = true,
    val buddySkin: BuddySkin = BuddySkin.NONE,
    val buddyPosX: Float = 0.86f,
    val buddyPosY: Float = 0.70f,
    val isPro: Boolean = false,
    val totalXp: Int = 0,
    val spentXp: Int = 0,
    val dailyXpEarned: Int = 0,
    val dailyXpDate: String = "",
    val dailyCountupMinutes: Int = 0,
    val unlockedItems: Set<String> = setOf(
        "look:aurora_peaks", "look:midnight_focus", "look:paper_light",
        "accent:aurora", "accent:crimson", "accent:bluey", "accent:indigo",
        "accent:emerald", "accent:amber", "accent:rose",
        "palette:glass", "palette:midnight", "palette:sky",
        "clock:classic", "font:sans", "font:mono", "font:serif", "font:outfit",
        "sound:off", "sound:rain", "sound:brown", "sound:hum",
        "wall:aurora_peaks", "wall:sf_sky", "wall:crimson", "wall:aurora",
        "wall:cosmic", "wall:ink_navy", "buddy:none"
    ),
    val streakFreezes: Int = 0,
    val frozenDates: Set<String> = emptySet(),
    val bestStreak: Int = 0,
    val rescueLastDate: String = "",
    val claimedDailyQuests: Set<String> = emptySet(), // "yyyy-MM-dd|questId"
    val claimedDailyBonusDates: Set<String> = emptySet(),
    val claimedWeeklyQuests: Set<String> = emptySet(), // "yyyy-Www|questId"
    val claimedWeeklyBonusWeeks: Set<String> = emptySet(),
    val unlockedBadges: Set<String> = emptySet(),
    val totalDailyQuestsClaimed: Int = 0,
    val totalWeeklyQuestsClaimed: Int = 0,
    val hourMins: List<Int> = List(24) { 0 },
    val redeemFailCount: Int = 0,
    val redeemLockoutUntilMs: Long = 0L,
    val guideShown: Boolean = false
) {
    val spendableXp: Int get() = (totalXp - spentXp).coerceAtLeast(0)
    val levelInfo: XpLevel get() = XpConfig.levelFor(totalXp)
    val nextLevelInfo: XpLevel? get() = XpConfig.nextLevelFor(totalXp)
    val level: Int get() = levelInfo.level

    fun isUnlocked(key: String): Boolean = isPro || key in unlockedItems

    val todayIso: String get() = formatIsoDate(Calendar.getInstance())

    val currentWeekKey: String get() = formatWeekKey(Calendar.getInstance())

    val todayMinutes: Int
        get() = sessions.filter { it.dateIso == todayIso && it.mode != TimerMode.BREAK }.sumOf { it.minutes }

    val todaySessionsCount: Int
        get() = sessions.count { it.dateIso == todayIso && it.mode != TimerMode.BREAK }

    val todayCompletedTasksCount: Int
        get() = tasks.count { it.completed && (it.dueDateIso.isBlank() || it.dueDateIso == todayIso) }

    val totalMinutesAllTime: Int
        get() = sessions.filter { it.mode != TimerMode.BREAK }.sumOf { it.minutes }

    val totalSessionsAllTime: Int
        get() = sessions.count { it.mode != TimerMode.BREAK }

    val dailyGoalProgress: Float
        get() = if (dailyGoalMinutes <= 0) 0f else (todayMinutes.toFloat() / dailyGoalMinutes.toFloat()).coerceIn(0f, 1f)

    val effectiveDailyXp: Int
        get() = if (dailyXpDate == todayIso) dailyXpEarned else 0

    val currentStreak: Int
        get() {
            val activeDates = sessions.filter { it.mode != TimerMode.BREAK }.map { it.dateIso }.toSet() + frozenDates
            if (activeDates.isEmpty()) return 0
            val cal = Calendar.getInstance()
            val today = formatIsoDate(cal)
            if (today !in activeDates) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                if (formatIsoDate(cal) !in activeDates) return 0
            }
            var count = 0
            while (true) {
                val iso = formatIsoDate(cal)
                if (iso in activeDates) {
                    count++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else break
            }
            return count
        }

    val streakFlameTier: Int
        get() = when {
            currentStreak <= 0 -> 0
            currentStreak < 3 -> 1
            currentStreak < 7 -> 2
            currentStreak < 14 -> 3
            else -> 4
        }

    val brokenStreakRescueInfo: StreakRescueInfo?
        get() {
            if (rescueLastDate.isNotBlank()) {
                val daysSince = daysBetweenIso(rescueLastDate, todayIso)
                if (daysSince in 0 until XpConfig.RESCUE_COOLDOWN_DAYS) return null
            }
            val activeDates = sessions.filter { it.mode != TimerMode.BREAK }.map { it.dateIso }.toSet() + frozenDates
            if (todayIso in activeDates) return null
            val cal = Calendar.getInstance()
            cal.add(Calendar.DAY_OF_YEAR, -1)
            if (formatIsoDate(cal) in activeDates) return null // yesterday active, streak alive
            var missed = 1
            while (missed <= XpConfig.RESCUE_MAX_MISSED_DAYS) {
                cal.add(Calendar.DAY_OF_YEAR, -1)
                if (formatIsoDate(cal) in activeDates) break
                missed++
            }
            if (missed > XpConfig.RESCUE_MAX_MISSED_DAYS) return null
            var priorStreak = 0
            while (true) {
                val iso = formatIsoDate(cal)
                if (iso in activeDates) {
                    priorStreak++
                    cal.add(Calendar.DAY_OF_YEAR, -1)
                } else break
            }
            if (priorStreak < XpConfig.RESCUE_MIN_STREAK) return null
            val cost = (XpConfig.RESCUE_BASE + XpConfig.RESCUE_PER_STREAK_DAY * priorStreak)
                .coerceAtMost(XpConfig.RESCUE_MAX_PER_DAY)
            return StreakRescueInfo(priorStreak = priorStreak, missedDays = missed, costXp = cost)
        }
}

@Immutable
data class StreakRescueInfo(
    val priorStreak: Int,
    val missedDays: Int,
    val costXp: Int
)

fun formatIsoDate(cal: Calendar): String {
    val y = cal.get(Calendar.YEAR)
    val m = cal.get(Calendar.MONTH) + 1
    val d = cal.get(Calendar.DAY_OF_MONTH)
    return String.format(Locale.US, "%04d-%02d-%02d", y, m, d)
}

fun formatWeekKey(cal: Calendar): String {
    val copy = (cal.clone() as Calendar).apply { firstDayOfWeek = Calendar.MONDAY }
    val y = copy.get(Calendar.YEAR)
    val w = copy.get(Calendar.WEEK_OF_YEAR)
    return String.format(Locale.US, "%04d-W%02d", y, w)
}

fun parseIsoDate(iso: String): Calendar? {
    val parts = iso.trim().split("-")
    if (parts.size != 3) return null
    val y = parts[0].toIntOrNull() ?: return null
    val m = parts[1].toIntOrNull() ?: return null
    val d = parts[2].toIntOrNull() ?: return null
    return Calendar.getInstance().apply {
        clear()
        set(Calendar.YEAR, y)
        set(Calendar.MONTH, m - 1)
        set(Calendar.DAY_OF_MONTH, d)
    }
}

fun daysBetweenIso(fromIso: String, toIso: String): Int {
    val a = parseIsoDate(fromIso) ?: return 0
    val b = parseIsoDate(toIso) ?: return 0
    val diffMs = b.timeInMillis - a.timeInMillis
    return (diffMs / 86_400_000L).toInt()
}

fun formatHoursMins(minutes: Int): String {
    val m = minutes.coerceAtLeast(0)
    val h = m / 60
    val r = m % 60
    return when {
        h > 0 && r > 0 -> "${h}h ${r}m"
        h > 0 -> "${h}h"
        else -> "${r}m"
    }
}

fun formatTimeDisplay(hhMm: String, use24Hour: Boolean): String {
    val parts = hhMm.split(":")
    val h = parts.getOrNull(0)?.toIntOrNull() ?: return hhMm
    val m = parts.getOrNull(1)?.toIntOrNull() ?: 0
    return if (use24Hour) {
        String.format(Locale.US, "%02d:%02d", h, m)
    } else {
        val amPm = if (h >= 12) "PM" else "AM"
        val h12 = when {
            h == 0 -> 12
            h > 12 -> h - 12
            else -> h
        }
        String.format(Locale.US, "%d:%02d %s", h12, m, amPm)
    }
}

val SUBJECT_COLOR_SWATCHES: List<Long> = listOf(
    0xFF14B8A6, 0xFF38BDF8, 0xFF6366F1, 0xFFA855F7,
    0xFFEC4899, 0xFFF43F5E, 0xFFEF4444, 0xFFF97316,
    0xFFF59E0B, 0xFFEAB308, 0xFF84CC16, 0xFF10B981,
    0xFF06B6D4, 0xFF0EA5E9, 0xFF94A3B8, 0xFFE2E8F0
)
