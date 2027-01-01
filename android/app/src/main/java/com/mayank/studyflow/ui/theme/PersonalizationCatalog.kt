package com.mayank.studyflow.ui.theme

import androidx.compose.runtime.Immutable
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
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
    FROST_LIGHT,
    WINTER_FROST,
    NATURE_VALLEY,
    AMBIENT_WINDOW_RAIN,
    AMBIENT_WINDOW_SKYLINE,
    AMBIENT_WINDOW_SNOW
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
data class BuddyDesignSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val costXp: Int = 0
)

@Immutable
data class NewYearRequirementStatus(
    val xpCurrent: Int,
    val xpRequired: Int,
    val sessionsCurrent: Int,
    val sessionsRequired: Int,
    val streakCurrent: Int,
    val streakRequired: Int,
    val tasksCurrent: Int,
    val tasksRequired: Int
) {
    val xpMet: Boolean get() = xpCurrent >= xpRequired
    val sessionsMet: Boolean get() = sessionsCurrent >= sessionsRequired
    val streakMet: Boolean get() = streakCurrent >= streakRequired
    val tasksMet: Boolean get() = tasksCurrent >= tasksRequired
    val allMet: Boolean get() = xpMet && sessionsMet && streakMet && tasksMet
    val metCount: Int get() = listOf(xpMet, sessionsMet, streakMet, tasksMet).count { it }
}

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

    const val NEW_YEAR_2027_BUNDLE_ID = "ny_2027_bundle"
    const val NEW_YEAR_2027_THEME_ID = "midnight_gold_2027"
    const val NEW_YEAR_2027_LIGHT_THEME_ID = "frost_gold_light_2027"
    const val NEW_YEAR_2027_ACCENT_ID = "champagne_gold_2027"
    const val NEW_YEAR_2027_CLOCK_STYLE_KEY = "solar_horizon"
    // 2027-01-10T23:59:59+05:30
    const val NEW_YEAR_2027_DEADLINE_MS = 1799605799000L
    const val NEW_YEAR_2027_COST_XP = 1200
    const val NEW_YEAR_2027_REQUIRED_SESSIONS = 5
    const val NEW_YEAR_2027_REQUIRED_STREAK = 3
    const val NEW_YEAR_2027_REQUIRED_TASKS = 5

    const val ROYAL_OWL_LIGHT_THEME_ID = "royal_owl_light"
    const val ROYAL_OWL_DARK_THEME_ID = "royal_owl_dark"
    const val ROYAL_OWL_ACCENT_ID = "royal_violet"
    const val ROYAL_OWL_LIGHT_LOOK_ID = "look_royal_owl_light"
    const val ROYAL_OWL_DARK_LOOK_ID = "look_royal_owl_dark"
    const val SCHOLAR_OWL_DESIGN_ID = "scholar_owl"
    // Toggle to false to make Scholar Owl free/default for all users
    const val SCHOLAR_OWL_IS_PREMIUM = true
    const val SCHOLAR_OWL_COST_XP = 650

    // Flagship Surface Palettes (Royal Violet Owl = default unlocked; Crimson Editorial moved to 950 XP locked slot)
    // Rebalanced XP economy: Medium 450 XP -> Hard 800-1,500 XP
    val PALETTES: List<SurfacePaletteSpec> = listOf(
        // Light Flagship Themes
        SurfacePaletteSpec(ROYAL_OWL_LIGHT_THEME_ID, "Royal Violet Owl", false, 0xFFF8F7FFL, 0xFFEDE9FEL, 0xEEFFFFFFL, 0xF7FFFFFFL, 0xFFF5F3FFL, 0),
        SurfacePaletteSpec("warm_paper", "Warm Paper", false, 0xFFFBF7F0L, 0xFFF3ECE0L, 0xF2FFFDF9L, 0xFFFFFEFAL, 0xFFF5EFE5L, 450),
        SurfacePaletteSpec("cobalt_clean", "Cobalt Clean", false, 0xFFF4F8FFL, 0xFFE6EEFBL, 0xF0FFFFFFL, 0xFFFFFFFFL, 0xFFEDF3FCL, 800),
        SurfacePaletteSpec("pearl_white_crimson", "Crimson Editorial", false, 0xFFFFFFFFL, 0xFFFFF5F7L, 0xF0FFFFFFL, 0xFFFFFFFFL, 0xFFF8FAFCL, 950),
        // Dark Flagship Themes
        SurfacePaletteSpec(ROYAL_OWL_DARK_THEME_ID, "Royal Violet Dark", true, 0xFF0D0A1FL, 0xFF140F2DL, 0xCC161130L, 0xE61E1842L, 0xFF0A071AL, 0),
        SurfacePaletteSpec("obsidian_pro", "Obsidian Pro", true, 0xFF0A0A0CL, 0xFF141114L, 0xDF16161AL, 0xEE1F1F26L, 0xFF0C0C0FL, 0),
        SurfacePaletteSpec("crimson_editorial_dark", "Crimson Dark", true, 0xFF050A14L, 0xFF091426L, 0xCC111C30L, 0xE6182640L, 0xFF070D19L, 950),
        SurfacePaletteSpec("aurora_slate", "Aurora Slate", true, 0xFF0B1220L, 0xFF101D33L, 0xDC142238L, 0xEC1B2C47L, 0xFF0D1626L, 950),
        SurfacePaletteSpec("midnight_forest", "Midnight Forest", true, 0xFF071310L, 0xFF0E231DL, 0xDC112922L, 0xEC17362DL, 0xFF091814L, 1250),
        // Limited Edition New Year 2027: Dark (Midnight Frost) + Light (Frost Gold)
        SurfacePaletteSpec(NEW_YEAR_2027_THEME_ID, "Midnight Frost 2027", true, 0xFF060B16L, 0xFF0D1628L, 0xD9131F36L, 0xEC1A2945L, 0xFF091120L, NEW_YEAR_2027_COST_XP),
        SurfacePaletteSpec(NEW_YEAR_2027_LIGHT_THEME_ID, "Frost Gold Light 2027", false, 0xFFF4F8FFL, 0xFFE9F1FCL, 0xF2FFFFFFL, 0xFFFFFFFFL, 0xFFECF3FDL, NEW_YEAR_2027_COST_XP)
    )

    // Curated High-Contrast Multi-Stop Gradient Accents (Royal Violet unlocked default; Crimson Editorial locked 950 XP)
    val ACCENTS: List<AccentSwatchSpec> = listOf(
        AccentSwatchSpec(ROYAL_OWL_ACCENT_ID, "Royal Violet", 0xFF7C3AEDL, 0xFF8B5CF6L, 0xFFC4B5FDL, 0),
        AccentSwatchSpec("warm_terracotta", "Warm Sepia", 0xFFB45309L, 0xFFD97706L, 0xFFEA580CL, 0),
        AccentSwatchSpec("arctic_cobalt", "Cobalt Clean", 0xFF1D4ED8L, 0xFF2563EBL, 0xFF38BDF8L, 450),
        AccentSwatchSpec("biolum_teal", "Aurora Teal", 0xFF0D9488L, 0xFF06B6D4L, 0xFF6366F1L, 650),
        AccentSwatchSpec("emerald_jade", "Muted Emerald", 0xFF047857L, 0xFF10B981L, 0xFF34D399L, 800),
        AccentSwatchSpec("crimson_rose_coral", "Crimson Editorial", 0xFFE11D48L, 0xFFF43F5EL, 0xFFFB7185L, 950),
        AccentSwatchSpec(NEW_YEAR_2027_ACCENT_ID, "Frost Gold", 0xFFD97706L, 0xFFF59E0BL, 0xFFFDE68AL, 850)
    )

    // Flagship + Tiered Nature Wallpapers (pure Compose Canvas, zero PNG bloat)
    val WALLPAPERS: List<WallpaperSpec> = listOf(
        // Free starters (Royal Violet Owl)
        WallpaperSpec(ROYAL_OWL_LIGHT_THEME_ID, "Royal Violet Owl", WallpaperMotif.FROST_LIGHT, 0xFFF8F7FFL, 0xFFEDE9FEL, 0xFFF5F3FFL, 0xFF8B5CF6L, 0xFFC4B5FDL, true, true, 0),
        WallpaperSpec(ROYAL_OWL_DARK_THEME_ID, "Royal Violet Dark", WallpaperMotif.MINIMAL_GLOW, 0xFF0D0A1FL, 0xFF161130L, 0xFF2E1270L, 0xFF8B5CF6L, 0xFFC4B5FDL, true, false, 0),
        WallpaperSpec("obsidian_pro", "Obsidian Pro", WallpaperMotif.MINIMAL_GLOW, 0xFF08080AL, 0xFF110D1CL, 0xFF070709L, 0xFF8B5CF6L, 0xFFC4B5FDL, true, false, 0),
        // Locked Crimson Editorial (swapped from old default)
        WallpaperSpec("pearl_blush", "Crimson Editorial", WallpaperMotif.FROST_LIGHT, 0xFFFFFFFFL, 0xFFFFF5F7L, 0xFFF8FAFCL, 0xFFE11D48L, 0xFFFB7185L, true, true, 950),
        WallpaperSpec("crimson_editorial_dark", "Crimson Dark", WallpaperMotif.MINIMAL_GLOW, 0xFF050A14L, 0xFF091426L, 0xFF070D19L, 0xFFE11D48L, 0xFFFB7185L, true, false, 950),
        // Cheap Nature (120–200 XP)
        WallpaperSpec("meadow_mist", "Meadow Mist", WallpaperMotif.NATURE_VALLEY, 0xFFE6F4EAL, 0xFFC5E3D0L, 0xFF8FBFA3L, 0xFF34D399L, 0xFF059669L, true, true, 120),
        WallpaperSpec("pine_morning", "Pine Morning", WallpaperMotif.NATURE_VALLEY, 0xFF102420L, 0xFF193C34L, 0xFF0C1D19L, 0xFF34D399L, 0xFF0EA5E9L, true, false, 180),
        // Mid Nature (350–500 XP)
        WallpaperSpec("alpine_lake", "Alpine Lake", WallpaperMotif.NATURE_VALLEY, 0xFF0C2136L, 0xFF154360L, 0xFF0A1B2BL, 0xFF38BDF8L, 0xFF2DD4BFL, true, false, 350),
        WallpaperSpec("warm_paper", "Warm Paper", WallpaperMotif.FROST_LIGHT, 0xFFFDFBF6L, 0xFFF6EFE4L, 0xFFF1E8DAL, 0xFFD97706L, 0xFFB45309L, true, true, 450),
        WallpaperSpec("autumn_ridge", "Autumn Ridge", WallpaperMotif.NATURE_VALLEY, 0xFF231318L, 0xFF4A2525L, 0xFF180C10L, 0xFFFB923CL, 0xFFE11D48L, true, false, 480),
        // Premium Themes & Nature (800–1,200 XP)
        WallpaperSpec("cobalt_clean", "Cobalt Clean", WallpaperMotif.FROST_LIGHT, 0xFFFFFFFFL, 0xFFEEF4FFL, 0xFFE4EEFDL, 0xFF2563EBL, 0xFF38BDF8L, true, true, 800),
        WallpaperSpec("northern_fjord", "Northern Fjord", WallpaperMotif.AURORA_PEAKS, 0xFF071522L, 0xFF0E2B42L, 0xFF06101AL, 0xFF22D3EEL, 0xFF34D399L, true, false, 850),
        WallpaperSpec("aurora_slate", "Aurora Slate", WallpaperMotif.AURORA_PEAKS, 0xFF09101DL, 0xFF10243AL, 0xFF080E18L, 0xFF14B8A6L, 0xFF6366F1L, true, false, 950),
        WallpaperSpec("celestial_peak", "Celestial Peak", WallpaperMotif.STARFIELD, 0xFF09081AL, 0xFF17133BL, 0xFF060612L, 0xFFA78BFAL, 0xFF38BDF8L, true, false, 1150),
        WallpaperSpec("midnight_forest", "Midnight Forest", WallpaperMotif.AURORA_PEAKS, 0xFF06110EL, 0xFF0D2820L, 0xFF050E0BL, 0xFF10B981L, 0xFF059669L, true, false, 1250),
        WallpaperSpec(NEW_YEAR_2027_THEME_ID, "Midnight Frost 2027", WallpaperMotif.WINTER_FROST, 0xFF060B16L, 0xFF0D1628L, 0xFF050A14L, 0xFFF59E0BL, 0xFF7DD3FCL, true, false, NEW_YEAR_2027_COST_XP),
        WallpaperSpec(NEW_YEAR_2027_LIGHT_THEME_ID, "Frost Gold Light 2027", WallpaperMotif.WINTER_FROST, 0xFFF6FAFFL, 0xFFE8F1FDL, 0xFFFFF8EBL, 0xFFD97706L, 0xFF0284C7L, true, true, NEW_YEAR_2027_COST_XP),
        // Ambient Window Themes (interactive fog on pause)
        WallpaperSpec("window_rainy_glass", "Rainy Glass", WallpaperMotif.AMBIENT_WINDOW_RAIN, 0xFF0B141EL, 0xFF152536L, 0xFF080E16L, 0xFF38BDF8L, 0xFF64748BL, true, false, 0),
        WallpaperSpec("window_midnight_skyline", "Midnight Skyline", WallpaperMotif.AMBIENT_WINDOW_SKYLINE, 0xFF070A18L, 0xFF141B38L, 0xFF050710L, 0xFFFBBF24L, 0xFF6366F1L, true, false, 250),
        WallpaperSpec("window_snowy_cabin", "Snowy Cabin", WallpaperMotif.AMBIENT_WINDOW_SNOW, 0xFF0C1724L, 0xFF1D2F42L, 0xFF08101AL, 0xFFE0F2FEL, 0xFFF59E0BL, true, false, 350)
    )

    // Cohesive Complete Looks (Default fresh-install = Royal Violet Owl!)
    val COMPLETE_LOOKS: List<CompleteLookPreset> = listOf(
        CompleteLookPreset(ROYAL_OWL_LIGHT_LOOK_ID, "Royal Violet Owl", ROYAL_OWL_LIGHT_THEME_ID, ROYAL_OWL_ACCENT_ID, ROYAL_OWL_LIGHT_THEME_ID, false, 0),
        CompleteLookPreset(ROYAL_OWL_DARK_LOOK_ID, "Royal Violet Dark", ROYAL_OWL_DARK_THEME_ID, ROYAL_OWL_ACCENT_ID, ROYAL_OWL_DARK_THEME_ID, false, 0),
        CompleteLookPreset("look_obsidian_pro", "Obsidian Pro", "obsidian_pro", ROYAL_OWL_ACCENT_ID, "obsidian_pro", false, 0),
        CompleteLookPreset("look_warm_paper", "Warm Paper", "warm_paper", "warm_terracotta", "warm_paper", true, 450),
        CompleteLookPreset("look_cobalt_clean", "Cobalt Clean", "cobalt_clean", "arctic_cobalt", "cobalt_clean", true, 800),
        CompleteLookPreset("look_crimson_pearl", "Crimson Editorial", "pearl_white_crimson", "crimson_rose_coral", "pearl_blush", true, 950),
        CompleteLookPreset("look_aurora_slate", "Aurora Slate", "aurora_slate", "biolum_teal", "aurora_slate", true, 1100),
        CompleteLookPreset("look_midnight_forest", "Midnight Forest", "midnight_forest", "emerald_jade", "midnight_forest", true, 1500),
        CompleteLookPreset(NEW_YEAR_2027_BUNDLE_ID, "Midnight Frost 2027", NEW_YEAR_2027_THEME_ID, NEW_YEAR_2027_ACCENT_ID, NEW_YEAR_2027_THEME_ID, true, NEW_YEAR_2027_COST_XP)
    )

    // Independent Study Buddy Silhouettes / Designs (only Classic Bot is free; Scholar Owl is premium unlockable)
    val BUDDY_DESIGNS: List<BuddyDesignSpec> = listOf(
        BuddyDesignSpec("classic_bot", "Classic Bot", "Rounded visor companion", 0),
        BuddyDesignSpec(SCHOLAR_OWL_DESIGN_ID, "Scholar Owl", "Lavender owl & golden tassel", if (SCHOLAR_OWL_IS_PREMIUM) SCHOLAR_OWL_COST_XP else 0),
        BuddyDesignSpec("minimal_orb", "Minimal Orb", "Pure floating focus core", 250),
        BuddyDesignSpec("cat_ears", "Focus Neko", "Pointed ears & collar bell", 350),
        BuddyDesignSpec("academic_owl", "Academic Owl", "Wise tufts & scholar frame", 450),
        BuddyDesignSpec("winter_scarf", "Winter Scarf", "Cozy knit scarf & frost beanie", 500),
        BuddyDesignSpec("astronaut_helm", "Astro Buddy", "Domed helmet & space antenna", 550),
        BuddyDesignSpec("wizard_hat", "Scholar Mage", "Starry pointed hat & gold band", 650),
        BuddyDesignSpec("samurai_helm", "Ronin Bot", "Crescent crest & shogun visor", 750)
    )

    // Crisp Cohesive Study Buddy Color Skins (all standard colors unlock FREE with any unlocked design!)
    val BUDDY_SKINS: List<BuddySkinSpec> = listOf(
        BuddySkinSpec(
            id = "classic",
            name = "Royal Violet",
            tagline = "Lavender visor with violet glow",
            costXp = 0,
            chassisTopHex = 0xFFFFFFFFL,
            chassisBottomHex = 0xFFEDE9FEL,
            visorHex = 0xFF1E1240L,
            eyeHex = 0xFFC4B5FDL,
            accentHex = 0xFF8B5CF6L,
            smileHex = 0xFFFBBF24L,
            auraHex = 0xFF8B5CF6L
        ),
        BuddySkinSpec(
            id = "aurora_cyan",
            name = "Aurora Cyan",
            tagline = "Glacier shell with electric eyes",
            costXp = 0,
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
            costXp = 0,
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
            costXp = 0,
            chassisTopHex = 0xFF1E293BL,
            chassisBottomHex = 0xFF090D16L,
            visorHex = 0xFF020617L,
            eyeHex = 0xFF22D3EEL,
            accentHex = 0xFF8B5CF6L,
            smileHex = 0xFFC084FCL,
            auraHex = 0xFF8B5CF6L
        ),
        BuddySkinSpec(
            id = NEW_YEAR_2027_THEME_ID,
            name = "Midnight Frost 2027",
            tagline = "Arctic midnight & warm gold",
            costXp = NEW_YEAR_2027_COST_XP,
            chassisTopHex = 0xFF1B2B46L,
            chassisBottomHex = 0xFF0A1222L,
            visorHex = 0xFF050A14L,
            eyeHex = 0xFFFDE68AL,
            accentHex = 0xFFF59E0BL,
            smileHex = 0xFF7DD3FCL,
            auraHex = 0xFFF59E0BL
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
        BadgeSpec("comeback_weekend", "Comeback", "Clear Weekend Recovery balance", 150, 0xFF10B981L),
        BadgeSpec("vip_supporter", "VIP Supporter", "Unlocked via valid promo code", 200, 0xFFD97706L)
    )

    // 14 Global Languages
    val LANGUAGES: List<LanguageOption> = listOf(
        LanguageOption("en", "English", "English"),
        LanguageOption("hi", "हिन्दी", "Hindi"),
        LanguageOption("es", "Español", "Spanish"),
        LanguageOption("fr", "Français", "French"),
        LanguageOption("de", "Deutsch", "German"),
        LanguageOption("pt", "Português", "Portuguese"),
        LanguageOption("ja", "日本語", "Japanese"),
        LanguageOption("ko", "한국어", "Korean"),
        LanguageOption("ar", "العربية", "Arabic"),
        LanguageOption("ru", "Русский", "Russian"),
        LanguageOption("id", "Bahasa Indonesia", "Indonesian"),
        LanguageOption("tr", "Türkçe", "Turkish"),
        LanguageOption("it", "Italiano", "Italian"),
        LanguageOption("zh", "简体中文", "Chinese (Simplified)")
    )

    fun stringsFor(code: String): LocalizedStrings = when (code) {
        "hi" -> LocalizedStrings("अधिक और थीम", "रूप और थीम स्टूडियो", "दैनिक व साप्ताहिक क्वेस्ट", "बैज गैलरी", "XP शॉप", "भाषा और ऑडियो", "खाता और उपकरण")
        "es" -> LocalizedStrings("Más y Ajustes", "Estudio de Apariencia", "Misiones Diarias", "Galería de Insignias", "Tienda XP", "Idioma y Audio", "Cuenta y Utilidades")
        "fr" -> LocalizedStrings("Plus et Réglages", "Studio d'Apparence", "Quêtes Quotidiennes", "Galerie de Badges", "Boutique XP", "Langue et Audio", "Compte et Outils")
        "de" -> LocalizedStrings("Mehr & Design", "Design-Studio", "Tägliche Quests", "Abzeichen-Galerie", "XP-Shop", "Sprache & Audio", "Konto & Tools")
        "pt" -> LocalizedStrings("Mais e Ajustes", "Estúdio Visual", "Missões Diárias", "Galeria de Emblemas", "Loja XP", "Idioma e Áudio", "Conta e Utilitários")
        "ja" -> LocalizedStrings("その他・設定", "外観スタジオ", "デイリークエスト", "バッジ一覧", "XPショップ", "言語とオーディオ", "アカウント・ツール")
        "ko" -> LocalizedStrings("더보기 및 설정", "테마 스튜디오", "일일 퀘스트", "배지 갤러리", "XP 상점", "언어 및 오디오", "계정 및 도구")
        "ar" -> LocalizedStrings("المزيد والإعدادات", "استوديو المظهر", "المهام اليومية", "معرض الشارات", "متجر XP", "اللغة والصوت", "الحساب والأدوات")
        "ru" -> LocalizedStrings("Ещё и настройки", "Студия тем", "Ежедневные квесты", "Галерея значков", "Магазин XP", "Язык и аудио", "Аккаунт и утилиты")
        "id" -> LocalizedStrings("Lainnya & Ekstra", "Studio Tampilan", "Misi Harian", "Galeri Lencana", "Toko XP", "Bahasa & Audio", "Akun & Utilitas")
        "tr" -> LocalizedStrings("Diğer ve Ekstralar", "Görünüm Stüdyosu", "Günlük Görevler", "Rozet Galerisi", "XP Mağazası", "Dil ve Ses", "Hesap ve Araçlar")
        "it" -> LocalizedStrings("Altro ed Extra", "Studio Aspetto", "Missioni Giornaliere", "Galleria Badge", "Negozio XP", "Lingua e Audio", "Account e Strumenti")
        "zh" -> LocalizedStrings("更多与设置", "外观工作室", "每日与每周任务", "徽章展柜", "XP 商店", "语言与音频", "账户与工具")
        else -> LocalizedStrings("More & Extras", "Appearance Studio", "Daily & Weekly Quests", "Badges Gallery", "XP Shop", "Language & Audio", "Account & Utilities")
    }

    // Legacy ID mapping so saved preferences from older builds upgrade gracefully
    fun paletteById(id: String): SurfacePaletteSpec {
        PALETTES.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "clean_light", "soft_sky", "pearl_rose", "morning_sage" -> PALETTES.first { it.id == ROYAL_OWL_LIGHT_THEME_ID }
            "warm_ivory" -> PALETTES.first { it.id == "warm_paper" }
            "arctic_glass", "mint_cloud" -> PALETTES.first { it.id == "cobalt_clean" }
            "obsidian_pitch", "obsidian_gold", "kyoto_twilight", "espresso_dark", "solar_dusk" -> PALETTES.first { it.id == ROYAL_OWL_DARK_THEME_ID }
            "midnight_aurora", "deep_ocean", "cosmic_nebula", "nebula_slate", "carbon_violet", "royal_amethyst" -> PALETTES.first { it.id == "aurora_slate" }
            "forest_dusk", "emerald_sanctuary" -> PALETTES.first { it.id == "midnight_forest" }
            else -> PALETTES.first()
        }
    }

    fun accentById(id: String): AccentSwatchSpec {
        ACCENTS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "crimson_rose", "ruby_flare", "coral_sunset", "peach_glow", "crimson_coral_amber", "rose_gold" -> ACCENTS.first { it.id == "crimson_rose_coral" }
            "amber_gold", "bronze_flame", "champagne_gold", "solar_amber" -> ACCENTS.first { it.id == "warm_terracotta" }
            "royal_indigo", "electric_violet", "lavender_mist", "hot_magenta", "amethyst_pulse" -> ACCENTS.first { it.id == ROYAL_OWL_ACCENT_ID }
            "emerald_mint", "lime_spark" -> ACCENTS.first { it.id == "emerald_jade" }
            "teal_pulse", "sky_azure", "ice_cobalt", "electric_cyan" -> ACCENTS.first { it.id == "arctic_cobalt" }
            else -> ACCENTS.first()
        }
    }

    fun wallpaperById(id: String): WallpaperSpec {
        WALLPAPERS.firstOrNull { it.id == id }?.let { return it }
        return when (id) {
            "pearl_rose", "ivory_silk", "soft_peach", "morning_sage" -> WALLPAPERS.first { it.id == ROYAL_OWL_LIGHT_THEME_ID }
            "warm_ivory" -> WALLPAPERS.first { it.id == "warm_paper" }
            "morning_fog", "skyline_mist", "arctic_glass", "mint_whisper" -> WALLPAPERS.first { it.id == "cobalt_clean" }
            "emerald_mist", "nordic_pine", "emerald_sanctuary" -> WALLPAPERS.first { it.id == "midnight_forest" }
            "aurora_peaks", "deep_ocean", "cosmic_nebula", "cosmic_dust", "lavender_dawn", "deep_indigo", "midnight_starfield", "royal_amethyst", "glacier_blue", "arctic_glow" -> WALLPAPERS.first { it.id == "aurora_slate" }
            "rose_quartz", "sakura_breeze", "sunset_horizon", "solar_dusk", "amber_dusk", "volcanic_ember", "kyoto_twilight", "gold_horizon", "graphite_flow", "slate_minimal", "pure_canvas", "obsidian_gold" -> WALLPAPERS.first { it.id == ROYAL_OWL_DARK_THEME_ID }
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

    fun isNewYearSetUnlocked(p: PersonalizationState): Boolean =
        p.proUnlocked || p.unlockedLooks.contains(NEW_YEAR_2027_BUNDLE_ID)

    fun newYearRequirementStatus(state: StudyFlowUiState): NewYearRequirementStatus {
        val totalSessions = maxOf(state.sessionHistory.size, state.sessionsToday)
        val completedTasks = state.tasks.count { it.completed }
        return NewYearRequirementStatus(
            xpCurrent = state.spendableXp,
            xpRequired = NEW_YEAR_2027_COST_XP,
            sessionsCurrent = totalSessions,
            sessionsRequired = NEW_YEAR_2027_REQUIRED_SESSIONS,
            streakCurrent = maxOf(state.streakDays, state.insights.longestStreakDays),
            streakRequired = NEW_YEAR_2027_REQUIRED_STREAK,
            tasksCurrent = completedTasks,
            tasksRequired = NEW_YEAR_2027_REQUIRED_TASKS
        )
    }

    fun isNewYearSetAvailable(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): Boolean =
        nowMs <= NEW_YEAR_2027_DEADLINE_MS || isNewYearSetUnlocked(p)

    fun isNewYearBannerActive(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): Boolean =
        !p.nyBannerDismissed && nowMs <= NEW_YEAR_2027_DEADLINE_MS

    fun availableLooksFor(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): List<CompleteLookPreset> =
        if (isNewYearSetAvailable(p, nowMs)) COMPLETE_LOOKS
        else COMPLETE_LOOKS.filterNot { it.id == NEW_YEAR_2027_BUNDLE_ID }

    fun isNewYearThemeId(id: String): Boolean =
        id == NEW_YEAR_2027_THEME_ID || id == NEW_YEAR_2027_LIGHT_THEME_ID

    fun availablePalettesFor(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): List<SurfacePaletteSpec> =
        if (isNewYearSetAvailable(p, nowMs) || p.unlockedPalettes.contains(NEW_YEAR_2027_THEME_ID) || p.unlockedPalettes.contains(NEW_YEAR_2027_LIGHT_THEME_ID)) PALETTES
        else PALETTES.filterNot { isNewYearThemeId(it.id) }

    fun availableAccentsFor(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): List<AccentSwatchSpec> =
        if (isNewYearSetAvailable(p, nowMs) || p.unlockedAccents.contains(NEW_YEAR_2027_ACCENT_ID)) ACCENTS
        else ACCENTS.filterNot { it.id == NEW_YEAR_2027_ACCENT_ID }

    fun availableWallpapersFor(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): List<WallpaperSpec> =
        if (isNewYearSetAvailable(p, nowMs) || p.unlockedWallpapers.contains(NEW_YEAR_2027_THEME_ID) || p.unlockedWallpapers.contains(NEW_YEAR_2027_LIGHT_THEME_ID)) WALLPAPERS
        else WALLPAPERS.filterNot { isNewYearThemeId(it.id) }

    fun availableBuddySkinsFor(p: PersonalizationState, nowMs: Long = System.currentTimeMillis()): List<BuddySkinSpec> =
        if (isNewYearSetAvailable(p, nowMs) || p.unlockedSkins.contains(NEW_YEAR_2027_THEME_ID)) BUDDY_SKINS
        else BUDDY_SKINS.filterNot { it.id == NEW_YEAR_2027_THEME_ID }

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

    fun isAmbientSoundUnlocked(sound: AmbientSound, p: PersonalizationState): Boolean =
        p.proUnlocked || sound.costXp <= 0 || p.unlockedSounds.contains(sound.key)

    fun isChimeToneUnlocked(tone: ChimeTone, p: PersonalizationState): Boolean =
        p.proUnlocked || tone.costXp <= 0 || p.unlockedChimes.contains(tone.key)

    fun isBuddyDesignUnlocked(design: BuddyDesignSpec, p: PersonalizationState): Boolean =
        p.proUnlocked ||
            design.id == "classic_bot" ||
            (design.id == SCHOLAR_OWL_DESIGN_ID && !SCHOLAR_OWL_IS_PREMIUM) ||
            design.costXp <= 0 ||
            p.unlockedBuddyDesigns.contains(design.id) ||
            (design.id == "winter_scarf" && isNewYearSetUnlocked(p))

    fun isBuddySkinUnlocked(skin: BuddySkinSpec, p: PersonalizationState): Boolean =
        when (skin.id) {
            NEW_YEAR_2027_THEME_ID -> isNewYearSetUnlocked(p) || p.unlockedSkins.contains(NEW_YEAR_2027_THEME_ID)
            else -> true // All standard color options unlock for free with any unlocked design
        }

    fun isNewYearSpecialEntry(category: String, itemId: String, p: PersonalizationState): Boolean {
        val offerActive = isNewYearSetAvailable(p) && !isNewYearSetUnlocked(p)
        if (!offerActive) return false
        return when (category) {
            "look" -> itemId == NEW_YEAR_2027_BUNDLE_ID
            "palette", "wallpaper" -> isNewYearThemeId(itemId)
            "accent" -> itemId == NEW_YEAR_2027_ACCENT_ID
            "clock" -> itemId == NEW_YEAR_2027_CLOCK_STYLE_KEY
            "skin" -> itemId == NEW_YEAR_2027_THEME_ID
            "buddy_design" -> itemId == "winter_scarf"
            else -> false
        }
    }

    fun buddyDesignById(id: String): BuddyDesignSpec =
        BUDDY_DESIGNS.firstOrNull { it.id == id } ?: BUDDY_DESIGNS.first()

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
            "comeback_weekend" -> state.personalization.comebackBadgeEarnedCount > 0 || state.personalization.unlockedPromoBadges.contains("comeback_weekend")
            "vip_supporter" -> state.personalization.proUnlocked || state.personalization.unlockedPromoBadges.contains("vip_supporter")
            else -> state.personalization.unlockedPromoBadges.contains(badgeId)
        }
    }

    fun isAmbientWindowTheme(wallpaperId: String): Boolean =
        when (wallpaperById(wallpaperId).motif) {
            WallpaperMotif.AMBIENT_WINDOW_RAIN,
            WallpaperMotif.AMBIENT_WINDOW_SKYLINE,
            WallpaperMotif.AMBIENT_WINDOW_SNOW -> true
            else -> false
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
