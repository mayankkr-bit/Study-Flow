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
    val costXp: Int = if (isPremium) 2200 else 0
)

@Immutable
data class BuddySkinSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val costXp: Int,
    val chassisTopHex: Long,
    val chassisBottomHex: Long,
    val visorHex: Long,
    val eyeHex: Long,
    val accentHex: Long,
    val smileHex: Long,
    val auraHex: Long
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

    // Curated Luxury Surface Palettes: Editorial Light (Default: Crimson Pearl) + Velvet Dark
    // Realistic XP economy (120 XP per 2 hrs focus): Starter 0 XP | Standard 600–1,200 | Luxury 1,500–2,400
    val PALETTES: List<SurfacePaletteSpec> = listOf(
        // Crisp Editorial Light (default first)
        SurfacePaletteSpec("pearl_white_crimson", "Crimson Pearl", false, 0xFFFFFFFFL, 0xFFFFF5F7L, 0xE8FFFFFFL, 0xF5FFFFFFL, 0xFFF8FAFCL, 0),
        SurfacePaletteSpec("arctic_glass", "Arctic Glass", false, 0xFFF8FBFFL, 0xFFEAF2FDL, 0xEAFFFFFFL, 0xF5FFFFFFL, 0xFFF1F5F9L, 600),
        SurfacePaletteSpec("morning_sage", "Morning Sage", false, 0xFFF6FBF9L, 0xFFE4F4EDL, 0xEAFFFFFFL, 0xF5FFFFFFL, 0xFFECF7F2L, 850),
        // Deep Velvet Dark Luxury
        SurfacePaletteSpec("midnight_aurora", "Midnight Aurora", true, 0xFF060B16L, 0xFF0B162BL, 0xD1111C32L, 0xEA182642L, 0xFF070E1BL, 0),
        SurfacePaletteSpec("deep_ocean", "Deep Ocean", true, 0xFF04111EL, 0xFF082236L, 0xD10B253BL, 0xEA10324FL, 0xFF051523L, 750),
        SurfacePaletteSpec("cosmic_nebula", "Cosmic Nebula", true, 0xFF0A0618L, 0xFF160D30L, 0xD11C123AL, 0xEA271A4DL, 0xFF0C081BL, 950),
        SurfacePaletteSpec("kyoto_twilight", "Kyoto Twilight", true, 0xFF130B18L, 0xFF24132AL, 0xD12B1930L, 0xEA37213CL, 0xFF150D1AL, 1100),
        SurfacePaletteSpec("emerald_sanctuary", "Emerald Sanctuary", true, 0xFF04130FL, 0xFF0A241CL, 0xD10F2F25L, 0xEA153E31L, 0xFF051611L, 1200),
        SurfacePaletteSpec("royal_amethyst", "Royal Amethyst", true, 0xFF0F071AL, 0xFF1F0E34L, 0xD126143EL, 0xEA331C52L, 0xFF11081DL, 1600),
        SurfacePaletteSpec("obsidian_gold", "Obsidian Gold", true, 0xFF040406L, 0xFF0E0C09L, 0xD4161411L, 0xEC211D17L, 0xFF050507L, 2100)
    )

    // Curated Multi-Stop Gradient Accents (Default: Crimson -> Rose -> Coral)
    val ACCENTS: List<AccentSwatchSpec> = listOf(
        AccentSwatchSpec("crimson_rose_coral", "Crimson Rose", 0xFFE11D48L, 0xFFF43F5EL, 0xFFFB7185L, 0),
        AccentSwatchSpec("electric_cyan", "Electric Cyan", 0xFF0284C7L, 0xFF0EA5E9L, 0xFF38BDF8L, 0),
        AccentSwatchSpec("emerald_jade", "Emerald Jade", 0xFF059669L, 0xFF10B981L, 0xFF34D399L, 600),
        AccentSwatchSpec("royal_violet", "Royal Violet", 0xFF6D28D9L, 0xFF8B5CF6L, 0xFFC084FCL, 650),
        AccentSwatchSpec("arctic_cobalt", "Arctic Cobalt", 0xFF1D4ED8L, 0xFF3B82F6L, 0xFF60A5FAL, 700),
        AccentSwatchSpec("crimson_coral_amber", "Crimson Sunset", 0xFFE11D48L, 0xFFFB7185L, 0xFFF59E0BL, 800),
        AccentSwatchSpec("biolum_teal", "Sapphire Teal", 0xFF0D9488L, 0xFF06B6D4L, 0xFF2563EBL, 850),
        AccentSwatchSpec("solar_amber", "Solar Amber", 0xFFEA580CL, 0xFFF97316L, 0xFFE11D48L, 950),
        AccentSwatchSpec("rose_gold", "Rose Gold", 0xFFDB2777L, 0xFFF472B6L, 0xFFF59E0BL, 1050),
        AccentSwatchSpec("champagne_gold", "Champagne Gold", 0xFFB45309L, 0xFFD97706L, 0xFFFBBF24L, 1200)
    )

    // Curated Luxury Wallpapers (Soft editorial lights + deep velvet darks; zero flat/muddy skies)
    val WALLPAPERS: List<WallpaperSpec> = listOf(
        // Crisp Editorial Light (default first)
        WallpaperSpec("pearl_blush", "Crimson Pearl", WallpaperMotif.FROST_LIGHT, 0xFFFFFFFFL, 0xFFFFF5F7L, 0xFFF8FAFCL, 0xFFF43F5EL, 0xFFFB7185L, true, true, 0),
        WallpaperSpec("arctic_glass", "Arctic Glass", WallpaperMotif.FROST_LIGHT, 0xFFFFFFFFL, 0xFFF0F7FFL, 0xFFF8FAFCL, 0xFF38BDF8L, 0xFF818CF8L, true, true, 850),
        WallpaperSpec("morning_sage", "Morning Sage", WallpaperMotif.FROST_LIGHT, 0xFFFFFFFFL, 0xFFEEFBF5L, 0xFFF4FAF7L, 0xFF10B981L, 0xFF2DD4BFL, true, true, 1100),
        // Deep Velvet Dark Luxury
        WallpaperSpec("aurora_peaks", "Midnight Aurora", WallpaperMotif.AURORA_PEAKS, 0xFF050A14L, 0xFF091B2BL, 0xFF060B18L, 0xFF10B981L, 0xFF8B5CF6L, true, false, 0),
        WallpaperSpec("deep_ocean", "Deep Ocean", WallpaperMotif.OCEAN_DRIFT, 0xFF030F1CL, 0xFF082E49L, 0xFF041322L, 0xFF06B6D4L, 0xFF2563EBL, true, false, 1200),
        WallpaperSpec("cosmic_nebula", "Cosmic Nebula", WallpaperMotif.NEBULA_ORBS, 0xFF090517L, 0xFF1B0E3AL, 0xFF0A0618L, 0xFF6366F1L, 0xFFEC4899L, true, false, 1500),
        WallpaperSpec("kyoto_twilight", "Kyoto Twilight", WallpaperMotif.SUNSET_HORIZON, 0xFF110B19L, 0xFF2E1729L, 0xFF0E0913L, 0xFFF472B6L, 0xFFF59E0BL, true, false, 1850),
        WallpaperSpec("emerald_sanctuary", "Emerald Sanctuary", WallpaperMotif.AURORA_PEAKS, 0xFF03120DL, 0xFF0B3025L, 0xFF04110CL, 0xFF10B981L, 0xFF2DD4BFL, true, false, 2200),
        WallpaperSpec("royal_amethyst", "Royal Amethyst", WallpaperMotif.STARFIELD, 0xFF0C0518L, 0xFF230F42L, 0xFF090412L, 0xFFA855F7L, 0xFF6366F1L, true, false, 2500),
        WallpaperSpec("obsidian_gold", "Obsidian Gold", WallpaperMotif.MINIMAL_GLOW, 0xFF030305L, 0xFF0D0A07L, 0xFF020203L, 0xFFFBBF24L, 0xFFD97706L, true, false, 2800)
    )

    // 10 Curated Complete Looks (Default fresh-install = Crimson Pearl LIGHT mode!)
    // Starter: 0 XP | Standard: 1,200 | Premium: 1,600–2,800 | Legendary Signature: 3,500–5,000 XP
    val COMPLETE_LOOKS: List<CompleteLookPreset> = listOf(
        CompleteLookPreset("look_crimson_pearl", "Crimson Pearl", "pearl_white_crimson", "crimson_rose_coral", "pearl_blush", false, 0),
        CompleteLookPreset("look_midnight", "Midnight Aurora", "midnight_aurora", "crimson_rose_coral", "aurora_peaks", false, 0),
        CompleteLookPreset("look_arctic", "Arctic Glass", "arctic_glass", "arctic_cobalt", "arctic_glass", true, 1200),
        CompleteLookPreset("look_ocean", "Deep Ocean", "deep_ocean", "electric_cyan", "deep_ocean", true, 1600),
        CompleteLookPreset("look_sage", "Morning Sage", "morning_sage", "emerald_jade", "morning_sage", true, 2000),
        CompleteLookPreset("look_cosmic", "Cosmic Nebula", "cosmic_nebula", "royal_violet", "cosmic_nebula", true, 2400),
        CompleteLookPreset("look_kyoto", "Kyoto Twilight", "kyoto_twilight", "rose_gold", "kyoto_twilight", true, 2800),
        CompleteLookPreset("look_emerald", "Emerald Sanctuary", "emerald_sanctuary", "emerald_jade", "emerald_sanctuary", true, 3500),
        CompleteLookPreset("look_amethyst", "Royal Amethyst", "royal_amethyst", "royal_violet", "royal_amethyst", true, 4200),
        CompleteLookPreset("look_obsidian_gold", "Obsidian Gold", "obsidian_gold", "champagne_gold", "obsidian_gold", true, 5000)
    )

    // 4 Crisp Cohesive Study Buddy Palettes matching the original StudyFlow HTML mascot
    val BUDDY_SKINS: List<BuddySkinSpec> = listOf(
        BuddySkinSpec(
            id = "classic",
            name = "Classic Crimson",
            tagline = "Pearl visor with crimson glow",
            costXp = 0,
            chassisTopHex = 0xFFFFFFFFL,
            chassisBottomHex = 0xFFE2E8F0L,
            visorHex = 0xFF0F172AL,
            eyeHex = 0xFFFB7185L,
            accentHex = 0xFFE11D48L,
            smileHex = 0xFFF43F5EL,
            auraHex = 0xFFF43F5EL
        ),
        BuddySkinSpec(
            id = "aurora_cyan",
            name = "Aurora Cyan",
            tagline = "Glacier shell with electric eyes",
            costXp = 1200,
            chassisTopHex = 0xFFE0F2FEL,
            chassisBottomHex = 0xFFBAE6FDL,
            visorHex = 0xFF082F49L,
            eyeHex = 0xFF38BDF8L,
            accentHex = 0xFF0284C7L,
            smileHex = 0xFF22D3EEL,
            auraHex = 0xFF0EA5E9L
        ),
        BuddySkinSpec(
            id = "solar_gold",
            name = "Solar Gold",
            tagline = "Champagne prestige finish",
            costXp = 3500,
            chassisTopHex = 0xFFFEF3C7L,
            chassisBottomHex = 0xFFFDE68AL,
            visorHex = 0xFF292524L,
            eyeHex = 0xFFFBBF24L,
            accentHex = 0xFFD97706L,
            smileHex = 0xFFF59E0BL,
            auraHex = 0xFFFBBF24L
        ),
        BuddySkinSpec(
            id = "obsidian_neon",
            name = "Obsidian Neon",
            tagline = "OLED carbon with cyber violet",
            costXp = 4800,
            chassisTopHex = 0xFF1E293BL,
            chassisBottomHex = 0xFF090D16L,
            visorHex = 0xFF020617L,
            eyeHex = 0xFF22D3EEL,
            accentHex = 0xFF8B5CF6L,
            smileHex = 0xFFC084FCL,
            auraHex = 0xFF8B5CF6L
        )
    )

    const val STREAK_FREEZE_COST_XP = 150

    // 18 Badges Gallery
    val BADGES: List<BadgeSpec> = listOf(
        BadgeSpec("first_step", "First Step", "Log 1 focus session", 25, 0xFF10B981L),
        BadgeSpec("warm_up", "Warm Up", "Study 30m total", 35, 0xFF0EA5E9L),
        BadgeSpec("hour_club", "Hour Club", "Study 1h total", 50, 0xFF3B82F6L),
        BadgeSpec("deep_diver", "Deep Diver", "Study 5h total", 100, 0xFF6366F1L),
        BadgeSpec("marathoner", "Marathoner", "Study 15h total", 180, 0xFF8B5CF6L),
        BadgeSpec("centurion", "Centurion", "Study 50h total", 300, 0xFFA855F7L),
        BadgeSpec("streak_3", "Spark", "3-day study streak", 50, 0xFFFB923CL),
        BadgeSpec("streak_7", "Unstoppable", "7-day study streak", 100, 0xFFF59E0BL),
        BadgeSpec("streak_14", "Iron Will", "14-day study streak", 180, 0xFFE11D48L),
        BadgeSpec("streak_30", "Legend Flame", "30-day study streak", 350, 0xFFDC2626L),
        BadgeSpec("task_starter", "Organizer", "Add 1 study task", 20, 0xFF10B981L),
        BadgeSpec("task_finisher", "Closer", "Complete 3 tasks", 45, 0xFF0D9488L),
        BadgeSpec("task_master", "Task Master", "Complete 10 tasks", 120, 0xFF06B6D4L),
        BadgeSpec("planner_pro", "Planner Pro", "Add 1 exam target", 30, 0xFFEC4899L),
        BadgeSpec("subject_tag", "Focused Mind", "Create 2 subjects", 30, 0xFF8B5CF6L),
        BadgeSpec("xp_250", "XP Hunter", "Reach 250 lifetime XP", 40, 0xFFD97706L),
        BadgeSpec("xp_1000", "Scholar Rank", "Reach 1,000 lifetime XP", 120, 0xFFB45309L),
        BadgeSpec("daily_goal", "Goal Crusher", "Hit 100% daily goal", 75, 0xFF059669L)
    )

    // Special, Social & Promo Badges displayed in their own dedicated section inside Badges sheet
    val SPECIAL_BADGES: List<BadgeSpec> = listOf(
        BadgeSpec("early_pioneer", "Early Pioneer", "Joined StudyFlow 2.0", 50, 0xFFE11D48L),
        BadgeSpec("strict_master", "Strict Master", "Complete 5 Strict Mode sessions", 150, 0xFFDC2626L),
        BadgeSpec("circle_leader", "Circle Leader", "Create or join a Study Circle", 75, 0xFF0EA5E9L),
        BadgeSpec("global_top_50", "Top 50 Scholar", "Rank inside Global Top 50", 120, 0xFF8B5CF6L),
        BadgeSpec("global_top_10", "Top 10 Legend", "Rank inside Global Top 10", 250, 0xFFF59E0BL),
        BadgeSpec("vip_supporter", "VIP Supporter", "Unlocked via valid promo code", 200, 0xFFD97706L)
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
            "clean_light", "soft_sky", "pearl_rose", "warm_ivory" -> PALETTES.first { it.id == "pearl_white_crimson" }
            "mint_cloud" -> PALETTES.first { it.id == "morning_sage" }
            "obsidian_pitch" -> PALETTES.first { it.id == "obsidian_gold" }
            "forest_dusk" -> PALETTES.first { it.id == "emerald_sanctuary" }
            "nebula_slate" -> PALETTES.first { it.id == "cosmic_nebula" }
            "carbon_violet" -> PALETTES.first { it.id == "royal_amethyst" }
            "espresso_dark", "solar_dusk" -> PALETTES.first { it.id == "kyoto_twilight" }
            else -> PALETTES.first()
        }
    }

    fun accentById(id: String): AccentSwatchSpec {
        ACCENTS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "crimson_rose", "ruby_flare", "coral_sunset", "peach_glow" -> ACCENTS.first { it.id == "crimson_rose_coral" }
            "royal_indigo", "electric_violet", "lavender_mist", "hot_magenta", "amethyst_pulse" -> ACCENTS.first { it.id == "royal_violet" }
            "emerald_mint", "lime_spark" -> ACCENTS.first { it.id == "emerald_jade" }
            "amber_gold", "bronze_flame" -> ACCENTS.first { it.id == "champagne_gold" }
            "teal_pulse", "sky_azure", "ice_cobalt" -> ACCENTS.first { it.id == "electric_cyan" }
            else -> ACCENTS.first()
        }
    }

    fun wallpaperById(id: String): WallpaperSpec {
        WALLPAPERS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "pearl_rose", "ivory_silk", "soft_peach" -> WALLPAPERS.first { it.id == "pearl_blush" }
            "morning_fog", "skyline_mist" -> WALLPAPERS.first { it.id == "arctic_glass" }
            "mint_whisper" -> WALLPAPERS.first { it.id == "morning_sage" }
            "emerald_mist", "nordic_pine" -> WALLPAPERS.first { it.id == "emerald_sanctuary" }
            "cosmic_dust", "lavender_dawn", "deep_indigo", "midnight_starfield" -> WALLPAPERS.first { it.id == "cosmic_nebula" }
            "rose_quartz", "sakura_breeze", "sunset_horizon", "solar_dusk", "amber_dusk", "volcanic_ember" -> WALLPAPERS.first { it.id == "kyoto_twilight" }
            "gold_horizon", "graphite_flow", "slate_minimal", "pure_canvas" -> WALLPAPERS.first { it.id == "obsidian_gold" }
            "glacier_blue", "arctic_glow" -> WALLPAPERS.first { it.id == "deep_ocean" }
            else -> WALLPAPERS.first()
        }
    }

    fun isLookLight(look: CompleteLookPreset): Boolean =
        paletteById(look.paletteId).isLight || wallpaperById(look.wallpaperId).isLight

    fun buddySkinById(id: String): BuddySkinSpec {
        BUDDY_SKINS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "cyber_neon" -> BUDDY_SKINS.first { it.id == "aurora_cyan" }
            "golden_bot" -> BUDDY_SKINS.first { it.id == "solar_gold" }
            "cosmic_owl" -> BUDDY_SKINS.first { it.id == "obsidian_neon" }
            else -> BUDDY_SKINS.first()
        }
    }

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
            "early_pioneer" -> true
            "strict_master" -> state.personalization.strictSessionsCompleted >= 5
            "circle_leader" -> state.personalization.hasJoinedCircle || state.studyRoom != null
            "global_top_50" -> state.personalization.bestGlobalRank in 1..50
            "global_top_10" -> state.personalization.bestGlobalRank in 1..10
            "vip_supporter" -> state.personalization.proUnlocked || state.personalization.unlockedPromoBadges.contains("vip_supporter")
            else -> state.personalization.unlockedPromoBadges.contains(badgeId)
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
