package com.mayank.studyflow.ui.theme

import androidx.compose.runtime.Immutable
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
    val midHex: Long,
    val endHex: Long,
    val costXp: Int = 0
)

enum class WallpaperMotif {
    AURORA_PEAKS,
    NEBULA_ORBS,
    SUNSET_HORIZON,
    MINIMAL_GLOW,
    OCEAN_DRIFT,
    STARFIELD,
    FROST_LIGHT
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
    val isAnimated: Boolean = true,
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
    val costXp: Int = if (isPremium) 200 else 0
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

    // Curated Luxury Surface Palettes: 8 Dark Luxury + 3 Crisp Light (100% readable #0F172A ink)
    val PALETTES: List<SurfacePaletteSpec> = listOf(
        // Dark Luxury
        SurfacePaletteSpec("midnight_aurora", "Midnight Aurora", true, 0xFF050A14L, 0xFF091426L, 0xCC111C30L, 0xE6182640L, 0xFF070D19L, 0),
        SurfacePaletteSpec("cosmic_nebula", "Cosmic Nebula", true, 0xFF090616L, 0xFF140B2CL, 0xCC1C1238L, 0xE626194BL, 0xFF0B0719L, 0),
        SurfacePaletteSpec("kyoto_twilight", "Kyoto Twilight", true, 0xFF120B17L, 0xFF211226L, 0xCC28182CL, 0xE6342038L, 0xFF130C18L, 0),
        SurfacePaletteSpec("obsidian_gold", "Obsidian Gold", true, 0xFF030305L, 0xFF0A0908L, 0xCC141210L, 0xE61D1A15L, 0xFF040406L, 120),
        SurfacePaletteSpec("deep_ocean", "Deep Ocean", true, 0xFF03101CL, 0xFF061E30L, 0xCC0B273DL, 0xE610344FL, 0xFF041320L, 0),
        SurfacePaletteSpec("emerald_sanctuary", "Emerald Sanctuary", true, 0xFF04120EL, 0xFF09231BL, 0xCC0E2E24L, 0xE6143D30L, 0xFF051510L, 120),
        SurfacePaletteSpec("royal_amethyst", "Royal Amethyst", true, 0xFF0E0618L, 0xFF1D0D31L, 0xCC24133AL, 0xE6311B4DL, 0xFF10071BL, 120),
        SurfacePaletteSpec("solar_dusk", "Solar Dusk", true, 0xFF140A12L, 0xFF28131CL, 0xCC2D1720L, 0xE63A1E28L, 0xFF160C13L, 120),
        // Crisp Light (dark ink #0F172A + frosted white cards)
        SurfacePaletteSpec("arctic_glass", "Arctic Glass", false, 0xFFF1F6FDL, 0xFFE1ECFAL, 0xDAFFFFFFL, 0xEEFFFFFFL, 0xFFE7F0FBL, 0),
        SurfacePaletteSpec("pearl_rose", "Pearl Rose", false, 0xFFFDF5F6L, 0xFFF8E6EAL, 0xDCFFFDFEL, 0xF0FFFFFFL, 0xFFF8EAEDL, 0),
        SurfacePaletteSpec("morning_sage", "Morning Sage", false, 0xFFF1F8F5L, 0xFFDCEEE7L, 0xDCFCFFFDL, 0xF0FFFFFFL, 0xFFE2F1EBL, 120)
    )

    // Curated Multi-Stop Gradient Accents (Default: Crimson -> Coral -> Amber)
    val ACCENTS: List<AccentSwatchSpec> = listOf(
        AccentSwatchSpec("crimson_coral_amber", "Crimson Sunset", 0xFFE11D48L, 0xFFFB7185L, 0xFFF59E0BL, 0),
        AccentSwatchSpec("electric_cyan", "Electric Cyan", 0xFF22D3EEL, 0xFF38BDF8L, 0xFF2563EBL, 0),
        AccentSwatchSpec("emerald_jade", "Emerald Jade", 0xFF34D399L, 0xFF10B981L, 0xFF0D9488L, 0),
        AccentSwatchSpec("champagne_gold", "Champagne Gold", 0xFFFDE68AL, 0xFFFBBF24L, 0xFFD97706L, 80),
        AccentSwatchSpec("royal_violet", "Royal Violet", 0xFFC084FCL, 0xFF8B5CF6L, 0xFF4F46E5L, 0),
        AccentSwatchSpec("rose_gold", "Rose Gold", 0xFFFDA4AFL, 0xFFF472B6L, 0xFFD97706L, 80),
        AccentSwatchSpec("biolum_teal", "Sapphire Teal", 0xFF2DD4BFL, 0xFF06B6D4L, 0xFF1D4ED8L, 80),
        AccentSwatchSpec("solar_amber", "Solar Amber", 0xFFFB923CL, 0xFFF97316L, 0xFFE11D48L, 80),
        AccentSwatchSpec("amethyst_pulse", "Amethyst Pulse", 0xFFE879F9L, 0xFFA855F7L, 0xFF6366F1L, 80),
        AccentSwatchSpec("arctic_cobalt", "Arctic Cobalt", 0xFF67E8F9L, 0xFF3B82F6L, 0xFF4338CAL, 0)
    )

    // Curated Luxury Wallpapers (zero flat solids, zero muddy/washed-out skies)
    val WALLPAPERS: List<WallpaperSpec> = listOf(
        // 8 Dark Luxury
        WallpaperSpec("aurora_peaks", "Midnight Aurora", WallpaperMotif.AURORA_PEAKS, 0xFF050A14L, 0xFF091B29L, 0xFF060B18L, 0xFF10B981L, 0xFF8B5CF6L, true, false, 0),
        WallpaperSpec("cosmic_nebula", "Cosmic Nebula", WallpaperMotif.NEBULA_ORBS, 0xFF090517L, 0xFF1B0E3AL, 0xFF0A0618L, 0xFF6366F1L, 0xFFEC4899L, true, false, 0),
        WallpaperSpec("kyoto_twilight", "Kyoto Twilight", WallpaperMotif.SUNSET_HORIZON, 0xFF110B19L, 0xFF2E1729L, 0xFF0E0913L, 0xFFF472B6L, 0xFFF59E0BL, true, false, 0),
        WallpaperSpec("obsidian_gold", "Obsidian Gold", WallpaperMotif.MINIMAL_GLOW, 0xFF020203L, 0xFF0A0806L, 0xFF020203L, 0xFFFBBF24L, 0xFFD97706L, true, false, 100),
        WallpaperSpec("deep_ocean", "Deep Ocean", WallpaperMotif.OCEAN_DRIFT, 0xFF030F1CL, 0xFF082D47L, 0xFF041322L, 0xFF06B6D4L, 0xFF2563EBL, true, false, 0),
        WallpaperSpec("emerald_sanctuary", "Emerald Sanctuary", WallpaperMotif.AURORA_PEAKS, 0xFF03120DL, 0xFF0B3025L, 0xFF04110CL, 0xFF10B981L, 0xFF2DD4BFL, true, false, 100),
        WallpaperSpec("royal_amethyst", "Royal Amethyst", WallpaperMotif.STARFIELD, 0xFF0C0518L, 0xFF230F42L, 0xFF090412L, 0xFFA855F7L, 0xFF6366F1L, true, false, 100),
        WallpaperSpec("solar_dusk", "Solar Dusk", WallpaperMotif.SUNSET_HORIZON, 0xFF140B14L, 0xFF3E1822L, 0xFF10070DL, 0xFFF97316L, 0xFFE11D48L, true, false, 100),
        // 3 Crisp Light
        WallpaperSpec("arctic_glass", "Arctic Glass", WallpaperMotif.FROST_LIGHT, 0xFFF4F8FFL, 0xFFE0ECFDL, 0xFFEEF4FDL, 0xFF38BDF8L, 0xFF818CF8L, true, true, 0),
        WallpaperSpec("pearl_rose", "Pearl Rose", WallpaperMotif.FROST_LIGHT, 0xFFFFF8F9L, 0xFFFBE7ECL, 0xFFFDF2F4L, 0xFFFB7185L, 0xFFFDBA74L, true, true, 0),
        WallpaperSpec("morning_sage", "Morning Sage", WallpaperMotif.FROST_LIGHT, 0xFFF3FAF7L, 0xFFD9EFE6L, 0xFFECF6F2L, 0xFF10B981L, 0xFF2DD4BFL, true, true, 100)
    )

    // 11 Curated Complete Looks (fresh-install default = Midnight Aurora)
    val COMPLETE_LOOKS: List<CompleteLookPreset> = listOf(
        CompleteLookPreset("look_midnight", "Midnight Aurora", "midnight_aurora", "crimson_coral_amber", "aurora_peaks", false),
        CompleteLookPreset("look_cosmic", "Cosmic Nebula", "cosmic_nebula", "amethyst_pulse", "cosmic_nebula", false),
        CompleteLookPreset("look_kyoto", "Kyoto Twilight", "kyoto_twilight", "rose_gold", "kyoto_twilight", false),
        CompleteLookPreset("look_ocean", "Deep Ocean", "deep_ocean", "electric_cyan", "deep_ocean", false),
        CompleteLookPreset("look_arctic", "Arctic Glass", "arctic_glass", "arctic_cobalt", "arctic_glass", false),
        CompleteLookPreset("look_pearl", "Pearl Rose", "pearl_rose", "crimson_coral_amber", "pearl_rose", false),
        CompleteLookPreset("look_obsidian_gold", "Obsidian Gold", "obsidian_gold", "champagne_gold", "obsidian_gold", true),
        CompleteLookPreset("look_emerald", "Emerald Sanctuary", "emerald_sanctuary", "emerald_jade", "emerald_sanctuary", true),
        CompleteLookPreset("look_amethyst", "Royal Amethyst", "royal_amethyst", "royal_violet", "royal_amethyst", true),
        CompleteLookPreset("look_solar", "Solar Dusk", "solar_dusk", "solar_amber", "solar_dusk", true),
        CompleteLookPreset("look_sage", "Morning Sage", "morning_sage", "emerald_jade", "morning_sage", true)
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

    // Legacy ID mapping so saved preferences from older builds upgrade gracefully
    fun paletteById(id: String): SurfacePaletteSpec {
        PALETTES.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "clean_light", "soft_sky" -> PALETTES.first { it.id == "arctic_glass" }
            "warm_ivory" -> PALETTES.first { it.id == "pearl_rose" }
            "mint_cloud" -> PALETTES.first { it.id == "morning_sage" }
            "obsidian_pitch" -> PALETTES.first { it.id == "obsidian_gold" }
            "forest_dusk" -> PALETTES.first { it.id == "emerald_sanctuary" }
            "nebula_slate" -> PALETTES.first { it.id == "cosmic_nebula" }
            "carbon_violet" -> PALETTES.first { it.id == "royal_amethyst" }
            "espresso_dark" -> PALETTES.first { it.id == "solar_dusk" }
            else -> PALETTES.first()
        }
    }

    fun accentById(id: String): AccentSwatchSpec {
        ACCENTS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "crimson_rose", "ruby_flare", "coral_sunset", "peach_glow" -> ACCENTS.first()
            "royal_indigo", "electric_violet", "lavender_mist", "hot_magenta" -> ACCENTS.first { it.id == "royal_violet" }
            "emerald_mint", "lime_spark" -> ACCENTS.first { it.id == "emerald_jade" }
            "amber_gold", "bronze_flame" -> ACCENTS.first { it.id == "champagne_gold" }
            "teal_pulse", "sky_azure", "ice_cobalt" -> ACCENTS.first { it.id == "electric_cyan" }
            else -> ACCENTS.first()
        }
    }

    fun wallpaperById(id: String): WallpaperSpec {
        WALLPAPERS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "morning_fog", "skyline_mist" -> WALLPAPERS.first { it.id == "arctic_glass" }
            "ivory_silk", "soft_peach" -> WALLPAPERS.first { it.id == "pearl_rose" }
            "mint_whisper" -> WALLPAPERS.first { it.id == "morning_sage" }
            "emerald_mist", "nordic_pine" -> WALLPAPERS.first { it.id == "emerald_sanctuary" }
            "cosmic_dust", "lavender_dawn", "deep_indigo", "midnight_starfield" -> WALLPAPERS.first { it.id == "cosmic_nebula" }
            "rose_quartz", "sakura_breeze", "sunset_horizon" -> WALLPAPERS.first { it.id == "kyoto_twilight" }
            "amber_dusk", "volcanic_ember" -> WALLPAPERS.first { it.id == "solar_dusk" }
            "gold_horizon", "graphite_flow", "slate_minimal", "pure_canvas" -> WALLPAPERS.first { it.id == "obsidian_gold" }
            "glacier_blue", "arctic_glow" -> WALLPAPERS.first { it.id == "deep_ocean" }
            else -> WALLPAPERS.first()
        }
    }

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

    // SHA-256 digest of valid unlock code (no plaintext secret strings in source)
    private val VALID_CODE_SHA256_HEX = setOf(
        "8e3ca56bd414a7896ca9726a1c559c540630ca69e2a7c4358c3c728c8b961eda"
    )

    fun verifyRedeemCode(rawCode: String): Boolean {
        val normalized = rawCode.trim().uppercase(Locale.ROOT)
        if (normalized.isEmpty()) return false
        val digest = MessageDigest.getInstance("SHA-256").digest(normalized.toByteArray(Charsets.UTF_8))
        val hex = digest.joinToString("") { "%02x".format(it) }
        return VALID_CODE_SHA256_HEX.contains(hex)
    }
}
