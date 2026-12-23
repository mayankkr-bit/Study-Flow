package com.mayank.studyflow.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.PersonalizationState
import com.mayank.studyflow.data.StudyFlowUiState
import java.security.MessageDigest
import java.util.Locale

@Immutable
data class SurfacePaletteSpec(
    val id: String,
    val name: String,
    val isDark: Boolean,
    val bgPrimary: Long,
    val bgSecondary: Long,
    val cardSurface: Long,
    val cardSurfaceElevated: Long,
    val bannerBg: Long,
    val costXp: Int = 0
) {
    val isLight: Boolean
        get() = !isDark
}

@Immutable
data class AccentSwatchSpec(
    val id: String,
    val name: String,
    val startHex: Long,
    val endHex: Long,
    val costXp: Int = 0
)

enum class WallpaperMotif {
    AURORA_PEAKS,
    DAY_NIGHT_SKY,
    STARFIELD,
    SUNSET_HORIZON,
    OCEAN_DRIFT,
    MINIMAL_GLOW,
    CYBER_GRID,
    NEBULA_ORBS
}

@Immutable
data class WallpaperSpec(
    val id: String,
    val name: String,
    val motif: WallpaperMotif,
    val topHex: Long,
    val midHex: Long,
    val bottomHex: Long,
    val glowAHex: Long,
    val glowBHex: Long,
    val isAnimated: Boolean = false,
    val isLight: Boolean = false,
    val costXp: Int = 0
)

@Immutable
data class CompleteLookPreset(
    val id: String,
    val name: String,
    val paletteId: String,
    val accentId: String,
    val wallpaperId: String,
    val isPremium: Boolean = false,
    val costXp: Int = if (isPremium) 220 else 0
)

@Immutable
data class BuddySkinSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val costXp: Int,
    val chassisTopHex: Long,
    val chassisBottomHex: Long,
    val eyeHex: Long,
    val accentHex: Long,
    val smileHex: Long
)

@Immutable
data class BadgeSpec(
    val id: String,
    val title: String,
    val criteria: String,
    val xpReward: Int,
    val accentHex: Long
)

@Immutable
data class LanguageOption(
    val code: String,
    val nativeLabel: String,
    val englishLabel: String
)

@Immutable
data class LocalizedStrings(
    val moreTitle: String,
    val appearanceHeading: String,
    val questsHeading: String,
    val badgesHeading: String,
    val shopHeading: String,
    val settingsHeading: String,
    val accountHeading: String
)

object PersonalizationCatalog {

    // 11 Surface Palettes (Dark & Light — 5 free, 6 unlockable with XP or Redeem Code)
    val PALETTES: List<SurfacePaletteSpec> = listOf(
        SurfacePaletteSpec("midnight_aurora", "Midnight Aurora", true, 0xFF060912L, 0xFF0B1020L, 0xCC131A2CL, 0xE61A233AL, 0xFF090D18L, 0),
        SurfacePaletteSpec("obsidian_pitch", "Obsidian Pitch", true, 0xFF040406L, 0xFF0A0A0FL, 0xCC121218L, 0xE6191922L, 0xFF050508L, 0),
        SurfacePaletteSpec("deep_ocean", "Deep Ocean", true, 0xFF04111AL, 0xFF071B29L, 0xCC0C2638L, 0xE612334AL, 0xFF05131DL, 0),
        SurfacePaletteSpec("forest_dusk", "Forest Dusk", true, 0xFF06130EL, 0xFF0B1F17L, 0xCC112A20L, 0xE618382BL, 0xFF071510L, 120),
        SurfacePaletteSpec("nebula_slate", "Nebula Slate", true, 0xFF0D0B18L, 0xFF151228L, 0xCC1E1A36L, 0xE6282346L, 0xFF0F0C1CL, 120),
        SurfacePaletteSpec("carbon_violet", "Carbon Violet", true, 0xFF100A16L, 0xFF1A1024L, 0xCC241731L, 0xE62F1F40L, 0xFF120B18L, 120),
        SurfacePaletteSpec("espresso_dark", "Espresso Dark", true, 0xFF120D0BL, 0xFF1C1410L, 0xCC261B16L, 0xE633241DL, 0xFF140E0CL, 120),
        SurfacePaletteSpec("clean_light", "Clean Light", false, 0xFFF3F6FCL, 0xFFE6EEF9L, 0xD1FFFFFFL, 0xE6FFFFFFL, 0xFFE9EFF8L, 0),
        SurfacePaletteSpec("warm_ivory", "Warm Ivory", false, 0xFFFAF6F0L, 0xFFF0E8DBL, 0xD4FFFDF9L, 0xE8FFFFFFL, 0xFFEEE5D8L, 120),
        SurfacePaletteSpec("soft_sky", "Soft Sky", false, 0xFFEEF6FCL, 0xFFD9EBF9L, 0xD1F7FBFFL, 0xE6FFFFFFL, 0xFFE0EDF9L, 0),
        SurfacePaletteSpec("mint_cloud", "Mint Cloud", false, 0xFFEDF8F4L, 0xFFD8EEE6L, 0xD1F7FCF9L, 0xE6FFFFFFL, 0xFFDFEFE9L, 120)
    )

    // 16 Vibrant 2-Stop Gradient Accent Colors (6 free, 10 unlockable)
    val ACCENTS: List<AccentSwatchSpec> = listOf(
        AccentSwatchSpec("crimson_rose", "Crimson Rose", 0xFFFF4D6DL, 0xFFCF0632L, 0),
        AccentSwatchSpec("electric_cyan", "Electric Cyan", 0xFF22D3EEL, 0xFF2563EBL, 0),
        AccentSwatchSpec("royal_indigo", "Royal Indigo", 0xFF818CF8L, 0xFF4338CAL, 0),
        AccentSwatchSpec("emerald_mint", "Emerald Mint", 0xFF34D399L, 0xFF0D9488L, 0),
        AccentSwatchSpec("amber_gold", "Amber Gold", 0xFFFCD34DL, 0xFFEA580CL, 0),
        AccentSwatchSpec("coral_sunset", "Coral Sunset", 0xFFFB7185L, 0xFFF97316L, 80),
        AccentSwatchSpec("electric_violet", "Violet", 0xFFA78BFAL, 0xFF6D28D9L, 80),
        AccentSwatchSpec("hot_magenta", "Magenta", 0xFFF472B6L, 0xFF9333EAL, 80),
        AccentSwatchSpec("teal_pulse", "Teal Pulse", 0xFF2DD4BFL, 0xFF0284C7L, 80),
        AccentSwatchSpec("sky_azure", "Sky Azure", 0xFF38BDF8L, 0xFF4F46E5L, 0),
        AccentSwatchSpec("lime_spark", "Lime Spark", 0xFFA3E635L, 0xFF059669L, 80),
        AccentSwatchSpec("peach_glow", "Peach Glow", 0xFFFDBA74L, 0xFFF43F5EL, 80),
        AccentSwatchSpec("ruby_flare", "Ruby Flare", 0xFFFB7185L, 0xFFB91C1CL, 80),
        AccentSwatchSpec("lavender_mist", "Lavender", 0xFFC4B5FDL, 0xFFEC4899L, 80),
        AccentSwatchSpec("bronze_flame", "Bronze", 0xFFF59E0BL, 0xFF9A3412L, 80),
        AccentSwatchSpec("ice_cobalt", "Ice Cobalt", 0xFF67E8F9L, 0xFF1D4ED8L, 80)
    )

    // 27 Native Wallpapers (explicit isLight flag + 8 free, 19 unlockable)
    val WALLPAPERS: List<WallpaperSpec> = listOf(
        WallpaperSpec("aurora_peaks", "Aurora Peaks", WallpaperMotif.AURORA_PEAKS, 0xFF060912L, 0xFF0C152BL, 0xFF070B14L, 0xFF0EA5E9L, 0xFF6366F1L, true, false, 0),
        WallpaperSpec("day_night_sky", "Day & Night Sky", WallpaperMotif.DAY_NIGHT_SKY, 0xFF0A1632L, 0xFF1D2C54L, 0xFF0B1020L, 0xFF38BDF8L, 0xFFFBBF24L, true, false, 0),
        WallpaperSpec("midnight_starfield", "Midnight Starfield", WallpaperMotif.STARFIELD, 0xFF03050BL, 0xFF080D1CL, 0xFF04060EL, 0xFF818CF8L, 0xFF38BDF8L, true, false, 0),
        WallpaperSpec("sunset_horizon", "Sunset Horizon", WallpaperMotif.SUNSET_HORIZON, 0xFF1F0C24L, 0xFF5A1D3BL, 0xFF120816L, 0xFFFB7185L, 0xFFF59E0BL, true, false, 0),
        WallpaperSpec("ocean_drift", "Ocean Drift", WallpaperMotif.OCEAN_DRIFT, 0xFF041421L, 0xFF0A2E44L, 0xFF04121EL, 0xFF06B6D4L, 0xFF2DD4BFL, true, false, 0),
        WallpaperSpec("cyber_grid", "Cyber Grid", WallpaperMotif.CYBER_GRID, 0xFF050711L, 0xFF0C1024L, 0xFF05070FL, 0xFFEC4899L, 0xFF38BDF8L, false, false, 100),
        WallpaperSpec("emerald_mist", "Emerald Mist", WallpaperMotif.AURORA_PEAKS, 0xFF04140EL, 0xFF0A2B1FL, 0xFF05110CL, 0xFF10B981L, 0xFF34D399L, true, false, 100),
        WallpaperSpec("cosmic_dust", "Cosmic Dust", WallpaperMotif.NEBULA_ORBS, 0xFF0C0717L, 0xFF1C1036L, 0xFF080512L, 0xFFA855F7L, 0xFFF43F5EL, false, false, 100),
        WallpaperSpec("lavender_dawn", "Lavender Dawn", WallpaperMotif.SUNSET_HORIZON, 0xFF1B1633L, 0xFF33285CL, 0xFF120E24L, 0xFFA78BFAL, 0xFFF9A8D4L, false, false, 100),
        WallpaperSpec("rose_quartz", "Rose Quartz", WallpaperMotif.NEBULA_ORBS, 0xFF1A0A14L, 0xFF331124L, 0xFF12060EL, 0xFFF43F5EL, 0xFFFB7185L, false, false, 100),
        WallpaperSpec("amber_dusk", "Amber Dusk", WallpaperMotif.SUNSET_HORIZON, 0xFF1A1008L, 0xFF3B2210L, 0xFF120A05L, 0xFFF59E0BL, 0xFFEA580CL, false, false, 100),
        WallpaperSpec("slate_minimal", "Slate Minimal", WallpaperMotif.MINIMAL_GLOW, 0xFF0B0F17L, 0xFF111827L, 0xFF0A0E16L, 0xFF64748BL, 0xFF334155L, false, false, 100),
        WallpaperSpec("glacier_blue", "Glacier Blue", WallpaperMotif.OCEAN_DRIFT, 0xFF081826L, 0xFF11324FL, 0xFF061320L, 0xFF38BDF8L, 0xFF93C5FDL, false, false, 100),
        WallpaperSpec("sakura_breeze", "Sakura Breeze", WallpaperMotif.NEBULA_ORBS, 0xFF1E1019L, 0xFF3B1E30L, 0xFF140B12L, 0xFFEC4899L, 0xFFFBCFE8L, false, false, 100),
        WallpaperSpec("nordic_pine", "Nordic Pine", WallpaperMotif.AURORA_PEAKS, 0xFF071310L, 0xFF102A22L, 0xFF06100DL, 0xFF2DD4BFL, 0xFF10B981L, false, false, 100),
        WallpaperSpec("volcanic_ember", "Volcanic Ember", WallpaperMotif.SUNSET_HORIZON, 0xFF160808L, 0xFF361010L, 0xFF100505L, 0xFFEF4444L, 0xFFF97316L, false, false, 100),
        WallpaperSpec("deep_indigo", "Deep Indigo", WallpaperMotif.STARFIELD, 0xFF06071AL, 0xFF12143BL, 0xFF050614L, 0xFF6366F1L, 0xFF818CF8L, false, false, 100),
        WallpaperSpec("gold_horizon", "Gold Horizon", WallpaperMotif.DAY_NIGHT_SKY, 0xFF120F07L, 0xFF2E230DL, 0xFF0D0A05L, 0xFFFBBF24L, 0xFFD97706L, false, false, 100),
        WallpaperSpec("neon_rain", "Neon Rain", WallpaperMotif.CYBER_GRID, 0xFF040B14L, 0xFF0A1D33L, 0xFF03080FL, 0xFF06B6D4L, 0xFF8B5CF6L, true, false, 120),
        WallpaperSpec("arctic_glow", "Arctic Glow", WallpaperMotif.AURORA_PEAKS, 0xFF05111AL, 0xFF0C273AL, 0xFF040E16L, 0xFF22D3EEL, 0xFFA5F3FCL, false, false, 100),
        WallpaperSpec("graphite_flow", "Graphite Flow", WallpaperMotif.MINIMAL_GLOW, 0xFF0A0A0CL, 0xFF17171CL, 0xFF08080AL, 0xFF52525BL, 0xFF27272AL, false, false, 100),
        WallpaperSpec("ivory_silk", "Ivory Silk", WallpaperMotif.MINIMAL_GLOW, 0xFFFAF6F0L, 0xFFF1E9DCL, 0xFFF7F2EAL, 0xFFF59E0BL, 0xFFFB923CL, false, true, 0),
        WallpaperSpec("morning_fog", "Morning Fog", WallpaperMotif.MINIMAL_GLOW, 0xFFF2F6FBL, 0xFFE2EBF6L, 0xFFEEF3F9L, 0xFF38BDF8L, 0xFF818CF8L, false, true, 0),
        WallpaperSpec("mint_whisper", "Mint Whisper", WallpaperMotif.OCEAN_DRIFT, 0xFFECF8F3L, 0xFFD6EFE5L, 0xFFE7F5EFL, 0xFF10B981L, 0xFF2DD4BFL, false, true, 100),
        WallpaperSpec("soft_peach", "Soft Peach", WallpaperMotif.SUNSET_HORIZON, 0xFFFFF4EEL, 0xFFFCE2D4L, 0xFFFFF0E8L, 0xFFFB923CL, 0xFFFB7185L, false, true, 100),
        WallpaperSpec("skyline_mist", "Skyline Mist", WallpaperMotif.DAY_NIGHT_SKY, 0xFFEDF5FCL, 0xFFD7E9F8L, 0xFFE7F2FBL, 0xFF60A5FAL, 0xFF38BDF8L, false, true, 100),
        WallpaperSpec("pure_canvas", "Pure Canvas", WallpaperMotif.MINIMAL_GLOW, 0xFF060912L, 0xFF080C18L, 0xFF060912L, 0xFF0F172AL, 0xFF0F172AL, false, false, 0)
    )

    // 20 Complete Looks (one-tap palette + accent + wallpaper)
    val COMPLETE_LOOKS: List<CompleteLookPreset> = listOf(
        CompleteLookPreset("look_midnight", "Midnight Aurora", "midnight_aurora", "crimson_rose", "aurora_peaks", false),
        CompleteLookPreset("look_sky_day", "Day & Night", "midnight_aurora", "sky_azure", "day_night_sky", false),
        CompleteLookPreset("look_clean_light", "Clean Light", "clean_light", "crimson_rose", "morning_fog", false),
        CompleteLookPreset("look_ocean", "Deep Ocean", "deep_ocean", "electric_cyan", "ocean_drift", false),
        CompleteLookPreset("look_starlight", "Starfield Pro", "obsidian_pitch", "royal_indigo", "midnight_starfield", true),
        CompleteLookPreset("look_sunset", "Sunset Pulse", "carbon_violet", "coral_sunset", "sunset_horizon", true),
        CompleteLookPreset("look_emerald", "Emerald Zen", "forest_dusk", "emerald_mint", "emerald_mist", true),
        CompleteLookPreset("look_cyber", "Cyber Neon", "obsidian_pitch", "hot_magenta", "cyber_grid", true),
        CompleteLookPreset("look_cosmos", "Cosmic Velvet", "nebula_slate", "electric_violet", "cosmic_dust", true),
        CompleteLookPreset("look_lavender", "Lavender Dream", "nebula_slate", "lavender_mist", "lavender_dawn", true),
        CompleteLookPreset("look_rose", "Rose Quartz", "carbon_violet", "crimson_rose", "rose_quartz", true),
        CompleteLookPreset("look_amber", "Amber Study", "espresso_dark", "amber_gold", "amber_dusk", true),
        CompleteLookPreset("look_glacier", "Arctic Focus", "deep_ocean", "ice_cobalt", "glacier_blue", true),
        CompleteLookPreset("look_sakura", "Sakura Night", "carbon_violet", "hot_magenta", "sakura_breeze", true),
        CompleteLookPreset("look_nordic", "Nordic Pine", "forest_dusk", "teal_pulse", "nordic_pine", true),
        CompleteLookPreset("look_ember", "Ruby Ember", "obsidian_pitch", "ruby_flare", "volcanic_ember", true),
        CompleteLookPreset("look_gold", "Golden Hour", "espresso_dark", "bronze_flame", "gold_horizon", true),
        CompleteLookPreset("look_ivory", "Warm Ivory", "warm_ivory", "peach_glow", "ivory_silk", true),
        CompleteLookPreset("look_mint_day", "Mint Breeze", "mint_cloud", "emerald_mint", "mint_whisper", true),
        CompleteLookPreset("look_sky_day2", "Skyline Clear", "soft_sky", "sky_azure", "skyline_mist", true)
    )

    // 4 Study Buddy Skins (XP Shop)
    val BUDDY_SKINS: List<BuddySkinSpec> = listOf(
        BuddySkinSpec("classic", "Classic Slate", "Default StudyFlow bot", 0, 0xFF1E293BL, 0xFF0F172AL, 0xFF38BDF8L, 0xFFF43F5EL, 0xFFF43F5EL),
        BuddySkinSpec("cyber_neon", "Cyber Neon", "Electric cyan visor", 150, 0xFF0C1430L, 0xFF050817L, 0xFF22D3EEL, 0xFFEC4899L, 0xFF22D3EEL),
        BuddySkinSpec("golden_bot", "Golden Scholar", "Warm prestige finish", 250, 0xFF3B280CL, 0xFF1F1405L, 0xFFFDE68AL, 0xFFF59E0BL, 0xFFFBBF24L),
        BuddySkinSpec("cosmic_owl", "Cosmic Nebula", "Ultraviolet starlight", 350, 0xFF261248L, 0xFF120726L, 0xFFC084FCL, 0xFF34D399L, 0xFFA78BFAL)
    )

    const val STREAK_FREEZE_COST_XP = 100

    // 18 Badges Gallery
    val BADGES: List<BadgeSpec> = listOf(
        BadgeSpec("first_step", "First Step", "Log 1 focus session", 25, 0xFF34D399L),
        BadgeSpec("warm_up", "Warm Up", "Study 30m total", 30, 0xFF38BDF8L),
        BadgeSpec("hour_club", "Hour Club", "Study 1h total", 40, 0xFF60A5FAL),
        BadgeSpec("deep_diver", "Deep Diver", "Study 5h total", 75, 0xFF6366F1L),
        BadgeSpec("marathoner", "Marathoner", "Study 15h total", 120, 0xFF8B5CF6L),
        BadgeSpec("centurion", "Centurion", "Study 50h total", 200, 0xFFA855F7L),
        BadgeSpec("streak_3", "Spark", "3-day study streak", 40, 0xFFFB923CL),
        BadgeSpec("streak_7", "Unstoppable", "7-day study streak", 80, 0xFFF59E0BL),
        BadgeSpec("streak_14", "Iron Will", "14-day study streak", 140, 0xFFF43F5EL),
        BadgeSpec("streak_30", "Legend Flame", "30-day study streak", 250, 0xFFEF4444L),
        BadgeSpec("task_starter", "Organizer", "Add 1 study task", 20, 0xFF10B981L),
        BadgeSpec("task_finisher", "Closer", "Complete 3 tasks", 50, 0xFF2DD4BFL),
        BadgeSpec("task_master", "Task Master", "Complete 10 tasks", 100, 0xFF06B6D4L),
        BadgeSpec("planner_pro", "Planner Pro", "Add 1 exam target", 30, 0xFFEC4899L),
        BadgeSpec("subject_tag", "Focused Mind", "Create 2 subjects", 30, 0xFFA78BFAL),
        BadgeSpec("xp_250", "XP Hunter", "Reach 250 lifetime XP", 40, 0xFFFBBF24L),
        BadgeSpec("xp_1000", "Scholar Rank", "Reach 1,000 lifetime XP", 100, 0xFFD97706L),
        BadgeSpec("daily_goal", "Goal Crusher", "Hit 100% daily goal", 60, 0xFF34D399L)
    )

    // 6 Languages
    val LANGUAGES: List<LanguageOption> = listOf(
        LanguageOption("en", "English", "English"),
        LanguageOption("hi", "हिन्दी", "Hindi"),
        LanguageOption("es", "Español", "Spanish"),
        LanguageOption("fr", "Français", "French"),
        LanguageOption("de", "Deutsch", "German"),
        LanguageOption("pt", "Português", "Portuguese")
    )

    fun stringsFor(code: String): LocalizedStrings = when (code) {
        "hi" -> LocalizedStrings("अधिक और थीम", "रूप और थीम स्टूडियो", "दैनिक व साप्ताहिक क्वेस्ट", "बैज गैलरी", "XP शॉप", "भाषा और ऑडियो", "खाता और उपकरण")
        "es" -> LocalizedStrings("Más y Ajustes", "Estudio de Apariencia", "Misiones Diarias", "Galería de Insignias", "Tienda XP", "Idioma y Audio", "Cuenta y Utilidades")
        "fr" -> LocalizedStrings("Plus et Réglages", "Studio d'Apparence", "Quêtes Quotidiennes", "Galerie de Badges", "Boutique XP", "Langue et Audio", "Compte et Outils")
        "de" -> LocalizedStrings("Mehr & Design", "Design-Studio", "Tägliche Quests", "Abzeichen-Galerie", "XP-Shop", "Sprache & Audio", "Konto & Tools")
        "pt" -> LocalizedStrings("Mais e Ajustes", "Estúdio Visual", "Missões Diárias", "Galeria de Emblemas", "Loja XP", "Idioma e Áudio", "Conta e Utilitários")
        else -> LocalizedStrings("More & Extras", "Appearance Studio", "Daily & Weekly Quests", "Badges Gallery", "XP Shop", "Language & Audio", "Account & Utilities")
    }

    fun paletteById(id: String): SurfacePaletteSpec =
        PALETTES.firstOrNull { it.id == id } ?: PALETTES.first()

    fun accentById(id: String): AccentSwatchSpec =
        ACCENTS.firstOrNull { it.id == id } ?: ACCENTS.first()

    fun wallpaperById(id: String): WallpaperSpec =
        WALLPAPERS.firstOrNull { it.id == id } ?: WALLPAPERS.first()

    fun isLookLight(look: CompleteLookPreset): Boolean =
        paletteById(look.paletteId).isLight || wallpaperById(look.wallpaperId).isLight

    fun buddySkinById(id: String): BuddySkinSpec =
        BUDDY_SKINS.firstOrNull { it.id == id } ?: BUDDY_SKINS.first()

    fun isLookUnlocked(look: CompleteLookPreset, p: PersonalizationState): Boolean =
        p.proUnlocked || !look.isPremium || look.costXp <= 0 || p.unlockedLooks.contains(look.id)

    fun isPaletteUnlocked(palette: SurfacePaletteSpec, p: PersonalizationState): Boolean =
        p.proUnlocked || palette.costXp <= 0 || p.unlockedPalettes.contains(palette.id)

    fun isAccentUnlocked(accent: AccentSwatchSpec, p: PersonalizationState): Boolean =
        p.proUnlocked || accent.costXp <= 0 || p.unlockedAccents.contains(accent.id)

    fun isWallpaperUnlocked(wp: WallpaperSpec, p: PersonalizationState): Boolean =
        p.proUnlocked || wp.costXp <= 0 || p.unlockedWallpapers.contains(wp.id)

    fun isClockStyleUnlocked(style: ClockStyle, p: PersonalizationState): Boolean =
        p.proUnlocked || style.costXp <= 0 || p.unlockedClockStyles.contains(style.key)

    fun isBadgeUnlocked(badgeId: String, state: StudyFlowUiState): Boolean {
        val totalMin = maxOf(state.insights.totalMinutesAllTime, state.todayMinutes)
        val bestStreak = maxOf(state.insights.longestStreakDays, state.streakDays)
        val completedTasks = state.tasks.count { it.completed }
        val totalSessions = maxOf(state.sessionsToday, state.sessionHistory.size)
        return when (badgeId) {
            "first_step" -> totalSessions >= 1 || totalMin >= 1
            "warm_up" -> totalMin >= 30
            "hour_club" -> totalMin >= 60
            "deep_diver" -> totalMin >= 300
            "marathoner" -> totalMin >= 900
            "centurion" -> totalMin >= 3000
            "streak_3" -> bestStreak >= 3
            "streak_7" -> bestStreak >= 7
            "streak_14" -> bestStreak >= 14
            "streak_30" -> bestStreak >= 30
            "task_starter" -> state.tasks.isNotEmpty()
            "task_finisher" -> completedTasks >= 3
            "task_master" -> completedTasks >= 10
            "planner_pro" -> state.planner.targets.isNotEmpty()
            "subject_tag" -> state.subjects.size >= 2
            "xp_250" -> state.lifetimeXp >= 250
            "xp_1000" -> state.lifetimeXp >= 1000
            "daily_goal" -> state.dailyGoalPercent >= 100
            else -> false
        }
    }

    // SHA-256 digests of valid unlock codes (no plaintext secret strings in source)
    private val VALID_CODE_SHA256_HEX = setOf(
        "e403f23a36a36e14dd2a4b192f50e1ef84d370e4284c6d572c57b74d9063f6ec",
        "ab1a8ea407f65fd9ed302c68cb1b82d2bc25dc73ad24b7fc9783f30406053e02"
    )

    fun verifyRedeemCode(rawCode: String): Boolean {
        val normalized = rawCode.trim().uppercase(Locale.ROOT)
        if (normalized.isEmpty()) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return VALID_CODE_SHA256_HEX.contains(hex)
    }
}
