package com.mayank.studyflow.ui.screens

import android.content.Intent
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AcUnit
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudQueue
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Logout
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material.icons.rounded.SystemUpdate
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mayank.studyflow.AdManager
import com.mayank.studyflow.BuildConfig
import com.mayank.studyflow.InAppReviewManager
import com.mayank.studyflow.NotificationHelper
import com.mayank.studyflow.PermissionsHelper
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ClockStyle
import com.mayank.studyflow.data.CloudSyncStatus
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.ui.components.BuddyRobotAvatar
import com.mayank.studyflow.ui.components.ClockStyleMiniPreview
import com.mayank.studyflow.ui.components.LimitedEditionPlate
import com.mayank.studyflow.ui.components.OfferCountdownText
import com.mayank.studyflow.ui.components.StudyFlowLogo
import com.mayank.studyflow.ui.components.StudyFlowWordmark
import com.mayank.studyflow.ui.components.badgeVectorFor
import com.mayank.studyflow.ui.components.questVectorFor
import com.mayank.studyflow.ui.theme.AccentSwatchSpec
import com.mayank.studyflow.ui.theme.BadgeSpec
import com.mayank.studyflow.ui.theme.BuddyDesignSpec
import com.mayank.studyflow.ui.theme.CompleteLookPreset
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.SurfacePaletteSpec
import com.mayank.studyflow.ui.theme.WallpaperMotif
import com.mayank.studyflow.ui.theme.WallpaperSpec
import com.mayank.studyflow.ui.theme.toClockTextStyle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.URL
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private const val INVITE_URL = "https://play.google.com/store/apps/details?id=com.mayank.studyflow"
private const val PRIVACY_POLICY_URL = "https://mayankkr-bit.github.io/Study-Flow/privacy.html"

@Immutable
private data class QuestItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val periodLabel: String,
    val isDaily: Boolean,
    val current: Int,
    val target: Int,
    val xpReward: Int
)

private sealed interface PreviewUnlockTarget {
    val category: String
    val itemId: String
    val title: String
    val subtitle: String
    val costXp: Int

    data class Look(
        val look: CompleteLookPreset,
        val palette: SurfacePaletteSpec,
        val accent: AccentSwatchSpec,
        val wallpaper: WallpaperSpec
    ) : PreviewUnlockTarget {
        override val category: String = "look"
        override val itemId: String = look.id
        override val title: String = look.name
        override val subtitle: String = "${if (palette.isDark) "Dark" else "Light"} Complete Look · Palette + Accent + Wallpaper"
        override val costXp: Int = look.costXp
    }

    data class Palette(val palette: SurfacePaletteSpec) : PreviewUnlockTarget {
        override val category: String = "palette"
        override val itemId: String = palette.id
        override val title: String = palette.name
        override val subtitle: String = "${if (palette.isDark) "Dark" else "Light"} Surface Palette"
        override val costXp: Int = palette.costXp
    }

    data class Accent(val accent: AccentSwatchSpec) : PreviewUnlockTarget {
        override val category: String = "accent"
        override val itemId: String = accent.id
        override val title: String = accent.name
        override val subtitle: String = "2-Stop Gradient Accent"
        override val costXp: Int = accent.costXp
    }

    data class Wallpaper(val wallpaper: WallpaperSpec) : PreviewUnlockTarget {
        override val category: String = "wallpaper"
        override val itemId: String = wallpaper.id
        override val title: String = wallpaper.name
        override val subtitle: String = if (wallpaper.isAnimated) "Animated Live Wallpaper" else "Scenic Native Wallpaper"
        override val costXp: Int = wallpaper.costXp
    }

    data class Clock(val style: ClockStyle) : PreviewUnlockTarget {
        override val category: String = "clock"
        override val itemId: String = style.key
        override val title: String = style.label
        override val subtitle: String = "Animated Timer Clock Style"
        override val costXp: Int = style.costXp
    }

    data class BuddyDesign(val design: BuddyDesignSpec) : PreviewUnlockTarget {
        override val category: String = "buddy_design"
        override val itemId: String = design.id
        override val title: String = design.name
        override val subtitle: String = "${design.tagline} · Includes all colors free"
        override val costXp: Int = design.costXp
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun MoreScreen(
    state: StudyFlowUiState,
    onApplyLook: (CompleteLookPreset) -> Unit,
    onSelectPalette: (String) -> Unit,
    onSelectAccent: (String) -> Unit,
    onSelectWallpaper: (String) -> Unit,
    onSelectClockStyle: (ClockStyle) -> Unit,
    onSelectClockFont: (ClockFont) -> Unit,
    onClaimQuestXp: (String, Int) -> Int,
    onClaimBadgeXp: (String, Int) -> Int,
    onBuyOrEquipSkin: (String, Int) -> String,
    onSelectBuddyDesign: (String) -> Unit = {},
    onPurchaseStreakFreeze: () -> Boolean,
    onWatchXpAd: () -> Unit,
    onSelectLanguage: (String) -> Unit,
    onToggleAlerts: () -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit,
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onPreviewAmbient3s: (AmbientSound, () -> Unit) -> Unit = { _, _ -> },
    onPreviewChime3s: (ChimeTone, () -> Unit) -> Unit = { _, _ -> },
    onStopAudioPreview: () -> Unit = {},
    onToggleHaptics: (Boolean) -> Unit,
    onUnlockCustomization: (String, String, Int) -> String,
    onUnlockAllLooks: () -> Unit,
    onGoogleSignIn: () -> Unit,
    onEmailSignIn: (String, String) -> Unit = { _, _ -> },
    onEmailSignUp: (String, String, String) -> Unit = { _, _, _ -> },
    onEmailForgotPassword: (String) -> Unit = {},
    onSignOut: () -> Unit,
    onDeleteAccount: (reauthPassword: String?) -> Unit = {},
    hasUnsyncedChanges: Boolean = false,
    requiresPasswordReauth: Boolean = false,
    onToggleExamWeekMode: (Boolean) -> Unit = {},
    onOpenUsernameEditor: () -> Unit = {},
    onUpdateProfileDetails: (String, String, String) -> Unit = { _, _, _ -> },
    onUnlockPromoBadge: (String) -> Unit = {},
    onOpenGuide: () -> Unit,
    onOpenBlocker: () -> Unit = {},
    onOpenPermissionsHub: () -> Unit = {},
    onToggleFloatingBuddy: (Boolean) -> Unit = {},
    onToggleFocusBlocker: (Boolean) -> Unit = {},
    onToggleDynamicSkyTint: (Boolean) -> Unit = {},
    onToggleAmbientParticles: (Boolean) -> Unit = {},
    onCheckForUpdates: () -> Unit,
    onResetAllData: () -> Unit,
    requestedSection: String? = null,
    onConsumeRequestedSection: () -> Unit = {},
    onOpenSpecialThemeDetail: () -> Unit = {},
    onOpenStudyRooms: () -> Unit = {},
    onShowToast: (String) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val context = LocalContext.current
    val haptics = LocalHapticsHelper.current
    val haptic = LocalHapticFeedback.current
    val p = state.personalization
    val strings = LocalAppStrings.current

    // 5 clean collapsible divisions (Appearance & Themes includes Looks, Palettes, Accents, Wallpapers, Clocks & Fonts)
    var appearanceExpanded by remember { mutableStateOf(true) }
    var soundExpanded by remember { mutableStateOf(false) }
    var activePreviewKey by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) {
        onDispose {
            activePreviewKey = null
            onStopAudioPreview()
        }
    }
    LaunchedEffect(soundExpanded) {
        if (!soundExpanded && activePreviewKey != null) {
            activePreviewKey = null
            onStopAudioPreview()
        }
    }
    var questsShopExpanded by remember { mutableStateOf(false) }
    var languageExpanded by remember { mutableStateOf(false) }
    var languagePickerOpen by remember { mutableStateOf(false) }
    var accountExpanded by remember { mutableStateOf(false) }
    LaunchedEffect(requestedSection) {
        when (requestedSection?.trim()?.lowercase()) {
            "themes", "appearance", "clocks", "clock", "buddy", "skins" -> {
                appearanceExpanded = true
                onConsumeRequestedSection()
            }
            "shop", "quests" -> {
                questsShopExpanded = true
                onConsumeRequestedSection()
            }
            "sound" -> {
                soundExpanded = true
                onConsumeRequestedSection()
            }
            "settings" -> {
                soundExpanded = true
                languageExpanded = true
                onConsumeRequestedSection()
            }
            "account" -> {
                accountExpanded = true
                onConsumeRequestedSection()
            }
            else -> Unit
        }
    }
    var deleteAccountDialogOpen by remember { mutableStateOf(false) }
    var deleteAccountPassword by remember { mutableStateOf("") }
    var signOutUnsyncedDialogOpen by remember { mutableStateOf(false) }
    var deleteAccountConfirmStep by remember { mutableStateOf(1) }
    var editProfileDialogOpen by remember { mutableStateOf(false) }
    var editNameInput by remember { mutableStateOf("") }
    var editGenderInput by remember { mutableStateOf("prefer_not_to_say") }
    var editTrackInput by remember { mutableStateOf("JEE") }
    var permStatus by remember { mutableStateOf(PermissionsHelper.snapshot(context)) }
    var overlayPromptOpen by remember { mutableStateOf(false) }
    var a11yDisclosureOpen by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                permStatus = PermissionsHelper.snapshot(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Lightweight on-demand sheets & dialogs
    var allBadgesSheetOpen by remember { mutableStateOf(false) }
    var previewTarget by remember { mutableStateOf<PreviewUnlockTarget?>(null) }
    var redeemDialogOpen by remember { mutableStateOf(false) }
    var redeemInput by remember { mutableStateOf("") }
    var redeemError by remember { mutableStateOf<String?>(null) }
    var resetDialogOpen by remember { mutableStateOf(false) }

    val dayStamp = remember { SimpleDateFormat("yyyyMMdd", Locale.US).format(Date()) }
    val weekStamp = remember {
        val cal = Calendar.getInstance()
        "${cal.get(Calendar.YEAR)}W${cal.get(Calendar.WEEK_OF_YEAR)}"
    }

    val completedTasks = remember(state.tasks) { state.tasks.count { it.completed } }
    val weekTotalMin = remember(state.insights.thisWeekReport.totalMinutes, state.todayMinutes) {
        maxOf(state.insights.thisWeekReport.totalMinutes, state.todayMinutes)
    }

    val quests = remember(
        dayStamp,
        weekStamp,
        state.todayMinutes,
        completedTasks,
        state.streakDays,
        weekTotalMin,
        strings
    ) {
        listOf(
            QuestItem(
                id = "q_daily_focus_$dayStamp",
                title = strings.moreQuestFocusTitle,
                subtitle = strings.moreQuestFocusSub,
                periodLabel = strings.morePeriodDaily,
                isDaily = true,
                current = state.todayMinutes.coerceAtMost(25),
                target = 25,
                xpReward = 20
            ),
            QuestItem(
                id = "q_daily_tasks_$dayStamp",
                title = strings.moreQuestTasksTitle,
                subtitle = strings.moreQuestTasksSub,
                periodLabel = strings.morePeriodDaily,
                isDaily = true,
                current = completedTasks.coerceAtMost(3),
                target = 3,
                xpReward = 25
            ),
            QuestItem(
                id = "q_daily_streak_$dayStamp",
                title = strings.moreQuestStreakTitle,
                subtitle = strings.moreQuestStreakSub,
                periodLabel = strings.morePeriodDaily,
                isDaily = true,
                current = state.streakDays.coerceAtMost(3),
                target = 3,
                xpReward = 30
            ),
            QuestItem(
                id = "q_weekly_marathon_$weekStamp",
                title = strings.moreQuestMarathonTitle,
                subtitle = strings.moreQuestMarathonSub,
                periodLabel = strings.morePeriodWeekly,
                isDaily = false,
                current = weekTotalMin.coerceAtMost(300),
                target = 300,
                xpReward = 60
            ),
            QuestItem(
                id = "q_weekly_tasks_$weekStamp",
                title = strings.moreQuestMasterTitle,
                subtitle = strings.moreQuestMasterSub,
                periodLabel = strings.morePeriodWeekly,
                isDaily = false,
                current = completedTasks.coerceAtMost(10),
                target = 10,
                xpReward = 75
            )
        )
    }

    val claimedToday = quests.count { p.claimedQuestIds.contains(it.id) }
    val unlockedBadgeIds = remember(
        state.insights.totalMinutesAllTime,
        state.todayMinutes,
        state.insights.longestStreakDays,
        state.streakDays,
        state.tasks,
        state.sessionsToday,
        state.sessionHistory.size,
        state.planner.targets.size,
        state.subjects.size,
        state.lifetimeXp,
        state.dailyGoalPercent
    ) {
        PersonalizationCatalog.BADGES
            .filter { PersonalizationCatalog.isBadgeUnlocked(it.id, state) }
            .map { it.id }
            .toSet()
    }

    var offerExpiredTick by remember { mutableStateOf(System.currentTimeMillis() > PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS) }
    val offerNowMs = if (offerExpiredTick) PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS + 1L else System.currentTimeMillis()

    val visibleLooks = remember(p.proUnlocked, p.unlockedLooks, offerExpiredTick) {
        PersonalizationCatalog.availableLooksFor(p, offerNowMs)
    }
    val visiblePalettes = remember(p.proUnlocked, p.unlockedLooks, p.unlockedPalettes, offerExpiredTick) {
        PersonalizationCatalog.availablePalettesFor(p, offerNowMs)
    }
    val visibleAccents = remember(p.proUnlocked, p.unlockedLooks, p.unlockedAccents, offerExpiredTick) {
        PersonalizationCatalog.availableAccentsFor(p, offerNowMs)
    }
    val visibleWallpapers = remember(p.proUnlocked, p.unlockedLooks, p.unlockedWallpapers, offerExpiredTick) {
        PersonalizationCatalog.availableWallpapersFor(p, offerNowMs)
    }
    val visibleBuddySkins = remember(p.proUnlocked, p.unlockedLooks, p.unlockedSkins, offerExpiredTick) {
        PersonalizationCatalog.availableBuddySkinsFor(p, offerNowMs)
    }
    val unlockedLookCount = remember(p.proUnlocked, p.unlockedLooks, visibleLooks) {
        visibleLooks.count { PersonalizationCatalog.isLookUnlocked(it, p) }
    }
    val unlockedClockCount = remember(p.proUnlocked, p.unlockedClockStyles) {
        ClockStyle.entries.count { PersonalizationCatalog.isClockStyleUnlocked(it, p) }
    }
    val currentLangLabel = remember(p.languageCode) {
        PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == p.languageCode }?.englishLabel ?: "English"
    }

    fun tapHaptic() {
        haptics.tick()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 128.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 0. Signature Student Identity Card (with subtle diagonal metallic shimmer sweep)
        item(key = "student_id_card") {
            val displayName = p.displayName.ifBlank { state.cloudAccount.displayName.orEmpty() }.ifBlank { "Student" }
            val handle = p.username.takeIf { it.isNotBlank() }?.let { "@$it" } ?: strings.moreStudentIdTitle
            val nearestExam = remember(state.planner.targets) {
                state.planner.targets.minByOrNull { it.examDateKey }
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(
                                colors.accentStart.copy(alpha = if (colors.isLight) 0.14f else 0.28f),
                                colors.cardSurfaceElevated,
                                colors.accentEnd.copy(alpha = if (colors.isLight) 0.12f else 0.22f)
                            )
                        )
                    )
                    .border(1.dp, colors.accentStart.copy(alpha = 0.34f), RoundedCornerShape(22.dp))
            ) {
                com.mayank.studyflow.ui.components.MetallicShimmerSweep(
                    modifier = Modifier.matchParentSize(),
                    periodMs = 5200,
                    alpha = if (colors.isLight) 0.26f else 0.16f
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 15.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.moreStudentIdTitle.uppercase(),
                                color = colors.accentStart,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                letterSpacing = 1.2.sp,
                                maxLines = 1
                            )
                            Text(
                                text = displayName,
                                color = colors.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = handle,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = colors.accentStart,
                        ) {
                            Text(
                                text = String.format(strings.moreStudentIdLevelFmt, state.rankInfo.level),
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Text(
                                text = String.format(strings.moreStudentIdStreakFmt, state.streakDays),
                                color = colors.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = colors.cardSurface.copy(alpha = 0.85f),
                            border = BorderStroke(1.dp, colors.cardBorder)
                        ) {
                            Text(
                                text = state.rankInfo.rankName,
                                color = colors.accentStart,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                        if (nearestExam != null) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.cardSurface.copy(alpha = 0.85f),
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Text(
                                    text = nearestExam.name,
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Screen Header with fixed single-line horizontal XP pill
        item(key = "more_header") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 2.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.moreTitle,
                        color = colors.textPrimary,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = strings.moreSubtitle,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.cardSurfaceElevated,
                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Star,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(14.dp)
                        )
                        Text(
                            text = "${state.spendableXp} XP",
                            color = colors.warning,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // Clean 3-card categorized hub: Study Rooms, Themes & Shop, Settings & Sync
        item(key = "more_quick_hub") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.30f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            onOpenStudyRooms()
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Groups,
                            contentDescription = "Study Rooms",
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Study Rooms",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.30f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            appearanceExpanded = true
                            questsShopExpanded = true
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Palette,
                            contentDescription = "Themes & Shop",
                            tint = colors.accentStart,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Themes & Shop",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.30f)),
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(18.dp))
                        .clickable {
                            haptics.tick()
                            soundExpanded = true
                            languageExpanded = true
                            accountExpanded = true
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Settings,
                            contentDescription = "Settings & Sync",
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Settings & Sync",
                            color = colors.textPrimary,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        // Dedicated Focus Blocker shortcut card (top of More)
        item(key = "blocker_shortcut_card") {
            GlassCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable {
                        tapHaptic()
                        onOpenBlocker()
                    },
                contentPadding = PaddingValues(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(RoundedCornerShape(13.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(Color(0xFFE11D48), Color(0xFFF43F5E))
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.blockerTitle,
                                color = colors.textPrimary,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.blockerCardSubtitle,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (permStatus.accessibility) {
                            Color(0xFF10B981).copy(alpha = 0.14f)
                        } else {
                            colors.cardSurfaceElevated
                        }
                    ) {
                        Text(
                            text = if (permStatus.accessibility) strings.permEnabledPill else strings.permOptionalPill,
                            color = if (permStatus.accessibility) Color(0xFF10B981) else colors.textSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        // DIVISION 1: APPEARANCE & THEMES (#EC4899 -> #8B5CF6) — Expanded by default
        item(key = "div_appearance") {
            CollapsibleDivisionCard(
                icon = Icons.Rounded.Palette,
                gradientStart = Color(0xFFEC4899),
                gradientEnd = Color(0xFF8B5CF6),
                title = strings.moreDivAppearanceTitle,
                subtitle = strings.moreDivAppearanceSub,
                statusText = if (p.proUnlocked) strings.moreAllPro else "$unlockedLookCount/20 · $unlockedClockCount/${ClockStyle.entries.size}",
                expanded = appearanceExpanded,
                onToggle = {
                    tapHaptic()
                    appearanceExpanded = !appearanceExpanded
                },
                elevated = true
            ) {
                // Manual Exam-Week Minimal Mode toggle
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = colors.pillBg,
                    border = BorderStroke(
                        1.dp,
                        if (p.examWeekMinimalMode) colors.accentStart.copy(alpha = 0.45f) else colors.cardBorder
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.examWeekModeTitle,
                                color = colors.textPrimary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.examWeekModeSub,
                                color = colors.textSecondary,
                                fontSize = 11.sp
                            )
                        }
                        Switch(
                            checked = p.examWeekMinimalMode,
                            onCheckedChange = {
                                tapHaptic()
                                onToggleExamWeekMode(it)
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = Color.White,
                                checkedTrackColor = colors.accentStart,
                                uncheckedThumbColor = colors.textSecondary,
                                uncheckedTrackColor = colors.cardSurface,
                                uncheckedBorderColor = colors.cardBorder
                            )
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                // Complete Looks (Redeem Code kept discreetly in Settings -> About/Support only)
                SubHeading(
                    label = String.format(strings.moreLooksCountFmt, visibleLooks.size),
                    trailing = if (p.proUnlocked) strings.moreAllUnlocked else null,
                    onTrailingClick = null
                )
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleLooks, key = { it.id }) { look ->
                        val isUnlocked = PersonalizationCatalog.isLookUnlocked(look, p)
                        val isSelected = p.lookId == look.id
                        val isSpecialNy = look.id == PersonalizationCatalog.NEW_YEAR_2027_BUNDLE_ID
                        val palette = remember(look.paletteId) { PersonalizationCatalog.paletteById(look.paletteId) }
                        val accent = remember(look.accentId) { PersonalizationCatalog.accentById(look.accentId) }
                        val wp = remember(look.wallpaperId) { PersonalizationCatalog.wallpaperById(look.wallpaperId) }

                        Surface(
                            modifier = Modifier
                                .width(if (isSpecialNy) 144.dp else 120.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    tapHaptic()
                                    if (!isUnlocked) {
                                        if (PersonalizationCatalog.isNewYearSpecialEntry("look", look.id, p)) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.Look(look, palette, accent, wp)
                                        }
                                    } else {
                                        onApplyLook(look)
                                        onShowToast(String.format(strings.moreAppliedFmt, look.name))
                                    }
                                },
                            shape = RoundedCornerShape(16.dp),
                            color = Color(palette.cardSurface),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = when {
                                    isSelected -> Color(accent.startHex)
                                    isSpecialNy && !isUnlocked -> Color(0xFFF59E0B).copy(alpha = 0.65f)
                                    else -> colors.cardBorder
                                }
                            )
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(52.dp)
                                ) {
                                    MiniWallpaperPreview(
                                        wallpaper = wp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(6.dp)
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                Brush.linearGradient(
                                                    listOf(Color(accent.startHex), Color(accent.endHex))
                                                )
                                            )
                                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                                    )
                                    if (isSpecialNy && !isUnlocked) {
                                        LimitedEditionPlate(
                                            compact = true,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(5.dp)
                                        )
                                    }
                                    if (!isUnlocked) {
                                        LockOverlayBadge(
                                            costXp = look.costXp,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    } else if (isSelected) {
                                        SelectedCheckBadge(
                                            color = Color(accent.startHex),
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(6.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 7.dp)) {
                                    Text(
                                        text = look.name,
                                        color = if (palette.isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isSpecialNy && !isUnlocked) {
                                        OfferCountdownText(
                                            deadlineMs = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
                                            prefix = "Ends ",
                                            color = Color(0xFFFDE68A),
                                            fontSize = 9.sp,
                                            onExpired = { offerExpiredTick = true }
                                        )
                                    } else {
                                        Text(
                                            text = if (!isUnlocked) "${look.costXp} XP · ${strings.moreTapPreview}" else if (palette.isDark) strings.commonDark else strings.commonLight,
                                            color = if (!isUnlocked) colors.warning else if (palette.isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                            fontSize = 9.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 11 Surface Palettes
                SubHeading(label = String.format(strings.morePalettesCountFmt, visiblePalettes.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(visiblePalettes, key = { it.id }) { palette ->
                        val isUnlocked = PersonalizationCatalog.isPaletteUnlocked(palette, p)
                        val isSelected = p.paletteId == palette.id
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    tapHaptic()
                                    if (!isUnlocked) {
                                        if (PersonalizationCatalog.isNewYearSpecialEntry("palette", palette.id, p)) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.Palette(palette)
                                        }
                                    } else {
                                        onSelectPalette(palette.id)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = Color(palette.cardSurfaceElevated),
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.accentStart else colors.cardBorder
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(20.dp)
                                        .clip(CircleShape)
                                        .background(Color(palette.bgPrimary))
                                        .border(
                                            1.5.dp,
                                            if (palette.isDark) Color.White.copy(0.35f) else Color(0xFF334155),
                                            CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (!isUnlocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.commonLocked,
                                            tint = if (palette.isDark) Color.White else Color(0xFF0F172A),
                                            modifier = Modifier.size(10.dp)
                                        )
                                    } else if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = strings.commonDone,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(11.dp)
                                        )
                                    }
                                }
                                Column {
                                    Text(
                                        text = palette.name,
                                        color = if (palette.isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    Text(
                                        text = if (!isUnlocked) "${palette.costXp} XP · ${strings.commonLocked}" else if (palette.isDark) strings.commonDark else strings.commonLight,
                                        color = if (!isUnlocked) Color(0xFFFBBF24) else if (palette.isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                        fontSize = 9.5.sp,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 16 Gradient Accents
                SubHeading(label = String.format(strings.moreAccentsCountFmt, visibleAccents.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(visibleAccents, key = { it.id }) { accent ->
                        val isUnlocked = PersonalizationCatalog.isAccentUnlocked(accent, p)
                        val isSelected = p.accentId == accent.id
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier
                                .width(56.dp)
                                .clickable {
                                    tapHaptic()
                                    if (!isUnlocked) {
                                        if (PersonalizationCatalog.isNewYearSpecialEntry("accent", accent.id, p)) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.Accent(accent)
                                        }
                                    } else {
                                        onSelectAccent(accent.id)
                                    }
                                }
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) 42.dp else 38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.linearGradient(
                                            colors = listOf(Color(accent.startHex), Color(accent.endHex)),
                                            start = Offset(0f, 0f),
                                            end = Offset(110f, 110f)
                                        )
                                    )
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.2.dp,
                                        color = if (isSelected) colors.textPrimary else Color.White.copy(alpha = 0.4f),
                                        shape = CircleShape
                                    ),
                                contentAlignment = Alignment.Center
                            ) {
                                when {
                                    !isUnlocked -> {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(Color.Black.copy(alpha = 0.36f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = strings.commonLocked,
                                                tint = Color.White,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                    }
                                    isSelected -> {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = strings.commonDone,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = accent.name.substringBefore(" "),
                                color = if (isSelected) colors.textPrimary else colors.textSecondary,
                                fontSize = 9.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!isUnlocked) {
                                Text(
                                    text = "${accent.costXp} XP",
                                    color = colors.warning,
                                    fontSize = 8.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // 27 Native Wallpapers
                SubHeading(label = String.format(strings.moreWallpapersCountFmt, visibleWallpapers.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    items(visibleWallpapers, key = { it.id }) { wp ->
                        val isUnlocked = PersonalizationCatalog.isWallpaperUnlocked(wp, p)
                        val isSelected = p.wallpaperId == wp.id
                        Surface(
                            modifier = Modifier
                                .width(90.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    tapHaptic()
                                    if (!isUnlocked) {
                                        if (PersonalizationCatalog.isNewYearSpecialEntry("wallpaper", wp.id, p)) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.Wallpaper(wp)
                                        }
                                    } else {
                                        onSelectWallpaper(wp.id)
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = colors.pillBg,
                            border = BorderStroke(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) colors.accentStart else if (PersonalizationCatalog.isNewYearThemeId(wp.id) && !isUnlocked) Color(0xFFF59E0B).copy(alpha = 0.65f) else colors.cardBorder
                            )
                        ) {
                            Column {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp)
                                ) {
                                    MiniWallpaperPreview(
                                        wallpaper = wp,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    if (PersonalizationCatalog.isNewYearThemeId(wp.id) && !isUnlocked) {
                                        LimitedEditionPlate(
                                            compact = true,
                                            modifier = Modifier
                                                .align(Alignment.TopStart)
                                                .padding(4.dp)
                                        )
                                    }
                                    if (!isUnlocked) {
                                        LockOverlayBadge(
                                            costXp = wp.costXp,
                                            modifier = Modifier.matchParentSize()
                                        )
                                    } else if (isSelected) {
                                        SelectedCheckBadge(
                                            color = colors.accentStart,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                        )
                                    }
                                    if (wp.isAnimated && isUnlocked) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .padding(4.dp)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color.Black.copy(alpha = 0.6f))
                                                .padding(horizontal = 4.dp, vertical = 1.dp)
                                        ) {
                                            Text(
                                                text = "LIVE",
                                                color = Color.White,
                                                fontSize = 7.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                Text(
                                    text = wp.name,
                                    color = colors.textPrimary,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                SettingsToggleRow(
                    icon = Icons.Rounded.AutoAwesome,
                    title = "Dynamic Sky Tint",
                    subtitle = "Shifts background tone softly for morning, afternoon, dusk & night",
                    checked = p.dynamicSkyTintEnabled,
                    onCheckedChange = { enabled ->
                        tapHaptic()
                        onToggleDynamicSkyTint(enabled)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                SettingsToggleRow(
                    icon = Icons.Rounded.Layers,
                    title = "Ambient Particles",
                    subtitle = "Light dust motes, glass rain streaks, or drifting frost snow",
                    checked = p.ambientParticlesEnabled,
                    onCheckedChange = { enabled ->
                        tapHaptic()
                        onToggleAmbientParticles(enabled)
                    }
                )

                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.cardBorder.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Timer Counter / Clock Styles & Typography merged right under Appearance & Themes
                val previewPhase: androidx.compose.runtime.State<Float>
                val previewPulse: androidx.compose.runtime.State<Float>
                if (LocalAnimationsActive.current) {
                    val previewTransition = rememberInfiniteTransition(label = "moreClockPreviews")
                    previewPhase = previewTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 4_400, easing = LinearEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "morePreviewPhase"
                    )
                    previewPulse = previewTransition.animateFloat(
                        initialValue = 0f,
                        targetValue = 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 2_400, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Reverse
                        ),
                        label = "morePreviewPulse"
                    )
                } else {
                    previewPhase = rememberUpdatedState(0f)
                    previewPulse = rememberUpdatedState(0.5f)
                }

                SubHeading(label = String.format(strings.moreClockStylesSyncedFmt, ClockStyle.entries.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(ClockStyle.entries, key = { it.key }) { style ->
                        val isUnlocked = PersonalizationCatalog.isClockStyleUnlocked(style, p)
                        val selected = state.timer.clockStyle == style
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = if (selected) colors.accentStart.copy(alpha = 0.16f) else colors.pillBg,
                            border = BorderStroke(
                                width = if (selected) 2.dp else 1.dp,
                                color = if (selected) colors.accentStart else colors.cardBorder
                            ),
                            modifier = Modifier
                                .width(98.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .clickable {
                                    tapHaptic()
                                    if (!isUnlocked) {
                                        if (PersonalizationCatalog.isNewYearSpecialEntry("clock", style.key, p)) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.Clock(style)
                                        }
                                    } else {
                                        onSelectClockStyle(style)
                                        onShowToast(strings.clockStyleLabel(style))
                                    }
                                }
                        ) {
                            Box {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 8.dp, vertical = 10.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    ClockStyleMiniPreview(
                                        style = style,
                                        modifier = Modifier.size(56.dp),
                                        phase = previewPhase.value,
                                        pulse = previewPulse.value
                                    )
                                    Text(
                                        text = strings.clockStyleLabel(style),
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        textAlign = TextAlign.Center
                                    )
                                }
                                if (!isUnlocked) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp),
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.72f),
                                        border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.25f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = strings.commonLocked,
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(9.dp)
                                            )
                                            Text(
                                                text = "${style.costXp}",
                                                color = Color.White,
                                                fontSize = 8.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                } else if (selected) {
                                    SelectedCheckBadge(
                                        color = colors.accentStart,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(5.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SubHeading(label = String.format(strings.moreClockFontsRealFmt, ClockFont.entries.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ClockFont.entries, key = { it.key }) { font ->
                        val selected = state.timer.clockFont == font
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (selected) colors.accentEnd.copy(alpha = 0.18f) else colors.pillBg,
                            border = BorderStroke(
                                width = if (selected) 1.8.dp else 1.dp,
                                color = if (selected) colors.accentEnd else colors.cardBorder
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    tapHaptic()
                                    onSelectClockFont(font)
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "25:00",
                                    style = font.toClockTextStyle(
                                        fontSize = 16.sp,
                                        color = if (selected) colors.textPrimary else colors.textSecondary
                                    )
                                )
                                Text(
                                    text = font.label,
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontSize = 10.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(colors.cardBorder.copy(alpha = 0.7f))
                )
                Spacer(modifier = Modifier.height(14.dp))

                // Study Buddy Designs (only Classic Bot free; unlock others for XP) & Free Color Variants
                SubHeading(label = "Buddy Design (Colors included free)")
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PersonalizationCatalog.BUDDY_DESIGNS, key = { it.id }) { design ->
                        val isDesignUnlocked = PersonalizationCatalog.isBuddyDesignUnlocked(design, p)
                        val isDesignSelected = p.buddyDesignId == design.id && isDesignUnlocked
                        val isSpecialWinter = design.id == "winter_scarf" &&
                            PersonalizationCatalog.isNewYearSpecialEntry("buddy_design", design.id, p)
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    tapHaptic()
                                    if (!isDesignUnlocked) {
                                        if (isSpecialWinter) {
                                            onOpenSpecialThemeDetail()
                                        } else {
                                            previewTarget = PreviewUnlockTarget.BuddyDesign(design)
                                        }
                                    } else {
                                        onSelectBuddyDesign(design.id)
                                        onShowToast(String.format(strings.moreAppliedFmt, design.name))
                                    }
                                },
                            shape = RoundedCornerShape(14.dp),
                            color = if (isDesignSelected) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                            border = BorderStroke(
                                width = if (isDesignSelected) 1.5.dp else 1.dp,
                                color = when {
                                    isDesignSelected -> colors.accentStart
                                    isSpecialWinter -> Color(0xFFF59E0B).copy(alpha = 0.65f)
                                    else -> colors.cardBorder
                                }
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(7.dp)
                            ) {
                                Box {
                                    BuddyRobotAvatar(
                                        skinId = p.equippedSkinId,
                                        designId = design.id,
                                        level = state.rankInfo.level,
                                        modifier = Modifier.size(30.dp)
                                    )
                                    if (!isDesignUnlocked) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .size(13.dp)
                                                .clip(CircleShape)
                                                .background(Color.Black.copy(alpha = 0.80f))
                                                .border(0.6.dp, Color(0xFFFBBF24), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = strings.commonLocked,
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(8.dp)
                                            )
                                        }
                                    }
                                }
                                Column {
                                    Text(
                                        text = design.name,
                                        color = if (isDesignSelected) colors.accentStart else colors.textPrimary,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    if (isSpecialWinter) {
                                        Text(
                                            text = "LIMITED SET",
                                            color = Color(0xFFF59E0B),
                                            fontSize = 8.5.sp,
                                            fontWeight = FontWeight.Black,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else if (!isDesignUnlocked) {
                                        Text(
                                            text = "${design.costXp} XP",
                                            color = colors.warning,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                SubHeading(label = "Color Variants (${visibleBuddySkins.size} · Free on unlocked designs)")
                Spacer(modifier = Modifier.height(8.dp))

                val skinRows = remember(visibleBuddySkins) { visibleBuddySkins.chunked(2) }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    skinRows.forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { skin ->
                                val unlocked = PersonalizationCatalog.isBuddySkinUnlocked(skin, p)
                                val isSpecialSkin = skin.id == PersonalizationCatalog.NEW_YEAR_2027_THEME_ID && !unlocked
                                val equipped = p.equippedSkinId == skin.id && unlocked
                                val borderColor by animateColorAsState(
                                    targetValue = when {
                                        equipped -> Color(skin.accentHex)
                                        isSpecialSkin -> Color(0xFFF59E0B).copy(alpha = 0.65f)
                                        else -> colors.cardBorder
                                    },
                                    animationSpec = tween(220),
                                    label = "skinBorder_${skin.id}"
                                )
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(16.dp))
                                        .clickable {
                                            tapHaptic()
                                            if (isSpecialSkin) {
                                                onOpenSpecialThemeDetail()
                                            } else {
                                                when (onBuyOrEquipSkin(skin.id, 0)) {
                                                    "equipped", "purchased" -> onShowToast(String.format(strings.moreAppliedFmt, skin.name))
                                                    "special_bundle" -> onOpenSpecialThemeDetail()
                                                    else -> onShowToast("Offer ended.")
                                                }
                                            }
                                        },
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pillBg,
                                    border = BorderStroke(if (equipped) 2.dp else 1.dp, borderColor)
                                ) {
                                    Box {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            BuddyRobotAvatar(
                                                skinId = skin.id,
                                                designId = p.buddyDesignId,
                                                level = state.rankInfo.level,
                                                modifier = Modifier.size(48.dp)
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = skin.name,
                                                color = colors.textPrimary,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSpecialSkin) {
                                                OfferCountdownText(
                                                    deadlineMs = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
                                                    prefix = "Ends ",
                                                    color = Color(0xFFFDE68A),
                                                    fontSize = 9.5.sp,
                                                    onExpired = { offerExpiredTick = true }
                                                )
                                            } else {
                                                Text(
                                                    text = skin.tagline,
                                                    color = colors.textSecondary,
                                                    fontSize = 10.sp,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                            Spacer(modifier = Modifier.height(7.dp))
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = when {
                                                    equipped -> Color(skin.accentHex)
                                                    unlocked -> colors.cardSurfaceElevated
                                                    else -> Color(0xFFF59E0B).copy(alpha = 0.20f)
                                                },
                                                border = if (unlocked && !equipped) BorderStroke(1.dp, colors.cardBorder) else null
                                            ) {
                                                Text(
                                                    text = when {
                                                        equipped -> strings.commonEquipped
                                                        unlocked -> strings.commonEquip
                                                        else -> "View Set"
                                                    },
                                                    color = when {
                                                        equipped -> Color.White
                                                        unlocked -> colors.textPrimary
                                                        else -> Color(0xFFF59E0B)
                                                    },
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                        if (isSpecialSkin) {
                                            LimitedEditionPlate(
                                                compact = true,
                                                modifier = Modifier
                                                    .align(Alignment.TopStart)
                                                    .padding(6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // DIVISION 3: SOUND & STUDY REMINDERS (#F59E0B -> #EF4444)
        item(key = "div_sound") {
            CollapsibleDivisionCard(
                icon = Icons.Rounded.VolumeUp,
                gradientStart = Color(0xFFF59E0B),
                gradientEnd = Color(0xFFEF4444),
                title = strings.moreDivSoundTitle,
                subtitle = strings.moreDivSoundSub,
                statusText = if (state.alertsEnabled) strings.moreAlertsOnStatus else strings.moreAlertsMutedStatus,
                expanded = soundExpanded,
                onToggle = {
                    tapHaptic()
                    soundExpanded = !soundExpanded
                }
            ) {
                SubHeading(label = strings.moreChimesHeading)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(ChimeTone.entries, key = { it.key }) { tone ->
                        val unlocked = PersonalizationCatalog.isChimeToneUnlocked(tone, p)
                        if (unlocked) {
                            SelectableChip(
                                label = strings.chimeLabel(tone),
                                selected = state.timer.chimeTone == tone,
                                leadingIcon = Icons.Rounded.MusicNote,
                                onClick = {
                                    tapHaptic()
                                    activePreviewKey = null
                                    onStopAudioPreview()
                                    onSelectChimeTone(tone)
                                    onPreviewChime(tone)
                                }
                            )
                        } else {
                            val itemKey = "chime_${tone.key}"
                            val isPreviewing = activePreviewKey == itemKey
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isPreviewing) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPreviewing) colors.accentStart.copy(alpha = 0.55f) else colors.cardBorder
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(start = 10.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                tapHaptic()
                                                when (onUnlockCustomization("chime", tone.key, tone.costXp)) {
                                                    "unlocked", "already_unlocked" -> {
                                                        activePreviewKey = null
                                                        onStopAudioPreview()
                                                        onPreviewChime(tone)
                                                        onShowToast(String.format(strings.moreUnlockedAppliedFmt, strings.chimeLabel(tone)))
                                                    }
                                                    else -> onShowToast(String.format(strings.moreNeedXpFmt, tone.costXp))
                                                }
                                            }
                                            .padding(vertical = 3.dp, horizontal = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${strings.chimeLabel(tone)} · ${tone.costXp} XP",
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isPreviewing) colors.accentStart else colors.accentStart.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                tapHaptic()
                                                if (isPreviewing) {
                                                    activePreviewKey = null
                                                    onStopAudioPreview()
                                                } else {
                                                    activePreviewKey = itemKey
                                                    onPreviewChime3s(tone) {
                                                        if (activePreviewKey == itemKey) {
                                                            activePreviewKey = null
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPreviewing) "Stop preview" else "Preview 3 seconds",
                                                tint = if (isPreviewing) Color.White else colors.accentStart,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (isPreviewing) "Stop" else "3s",
                                                color = if (isPreviewing) Color.White else colors.accentStart,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SubHeading(label = strings.moreAmbientHeading)
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(AmbientSound.entries, key = { it.key }) { sound ->
                        val unlocked = PersonalizationCatalog.isAmbientSoundUnlocked(sound, p)
                        if (unlocked) {
                            SelectableChip(
                                label = strings.ambientLabel(sound),
                                selected = state.timer.ambientSound == sound,
                                leadingIcon = Icons.Rounded.GraphicEq,
                                onClick = {
                                    tapHaptic()
                                    activePreviewKey = null
                                    onStopAudioPreview()
                                    onSelectAmbientSound(sound)
                                    onShowToast(strings.ambientLabel(sound))
                                }
                            )
                        } else {
                            val itemKey = "ambient_${sound.key}"
                            val isPreviewing = activePreviewKey == itemKey
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (isPreviewing) colors.accentStart.copy(alpha = 0.14f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (isPreviewing) colors.accentStart.copy(alpha = 0.55f) else colors.cardBorder
                                )
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.padding(start = 10.dp, end = 5.dp, top = 4.dp, bottom = 4.dp)
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                tapHaptic()
                                                when (onUnlockCustomization("sound", sound.key, sound.costXp)) {
                                                    "unlocked", "already_unlocked" -> {
                                                        activePreviewKey = null
                                                        onStopAudioPreview()
                                                        onShowToast(String.format(strings.moreUnlockedAppliedFmt, strings.ambientLabel(sound)))
                                                    }
                                                    else -> onShowToast(String.format(strings.moreNeedXpFmt, sound.costXp))
                                                }
                                            }
                                            .padding(vertical = 3.dp, horizontal = 2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = colors.textSecondary,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = "${strings.ambientLabel(sound)} · ${sound.costXp} XP",
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (isPreviewing) colors.accentStart else colors.accentStart.copy(alpha = 0.16f),
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                tapHaptic()
                                                if (isPreviewing) {
                                                    activePreviewKey = null
                                                    onStopAudioPreview()
                                                } else {
                                                    activePreviewKey = itemKey
                                                    onPreviewAmbient3s(sound) {
                                                        if (activePreviewKey == itemKey) {
                                                            activePreviewKey = null
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (isPreviewing) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                                contentDescription = if (isPreviewing) "Stop preview" else "Preview 3 seconds",
                                                tint = if (isPreviewing) Color.White else colors.accentStart,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Text(
                                                text = if (isPreviewing) "Stop" else "3s",
                                                color = if (isPreviewing) Color.White else colors.accentStart,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                SettingsToggleRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.moreNotificationsLabel,
                    subtitle = if (state.alertsEnabled) strings.moreAlertsOnSub else strings.moreAlertsOffSub,
                    checked = state.alertsEnabled,
                    onCheckedChange = {
                        tapHaptic()
                        onToggleAlerts()
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                GradientPillButton(
                    onClick = {
                        tapHaptic()
                        onPreviewChime(state.timer.chimeTone)
                        if (NotificationHelper.hasNotificationPermission(context)) {
                            NotificationHelper.showNotification(
                                context = context,
                                title = strings.moreTestAlertTitle,
                                body = strings.moreTestAlertBody,
                                tag = "test_alert"
                            )
                            onShowToast(strings.moreTestAlertSent)
                        } else {
                            onToggleAlerts()
                            onShowToast(strings.moreTestAlertNeedPerm)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = strings.moreTestAlertBtn,
                        color = Color.White,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                SettingsToggleRow(
                    icon = Icons.Rounded.Vibration,
                    title = strings.moreHapticsTitle,
                    subtitle = strings.moreHapticsSub,
                    checked = p.hapticsEnabled,
                    onCheckedChange = { enabled ->
                        onToggleHaptics(enabled)
                        if (enabled) haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingsToggleRow(
                    icon = Icons.Rounded.Layers,
                    title = strings.moreFloatingBuddyTitle,
                    subtitle = strings.moreFloatingBuddySub,
                    checked = p.floatingBuddyEnabled && permStatus.overlay,
                    onCheckedChange = { enabled ->
                        tapHaptic()
                        if (enabled && !PermissionsHelper.hasOverlay(context)) {
                            overlayPromptOpen = true
                        } else {
                            onToggleFloatingBuddy(enabled)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                SettingsToggleRow(
                    icon = Icons.Rounded.Shield,
                    title = strings.moreBlockerTitle,
                    subtitle = strings.moreBlockerSub,
                    checked = p.focusBlockerEnabled && permStatus.accessibility,
                    onCheckedChange = { enabled ->
                        tapHaptic()
                        if (enabled && !PermissionsHelper.hasAccessibility(context)) {
                            a11yDisclosureOpen = true
                        } else {
                            onToggleFocusBlocker(enabled)
                        }
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))

                UtilityRow(
                    icon = Icons.Rounded.NotificationsActive,
                    title = strings.permHubTitle,
                    subtitle = "${permStatus.enabledCount}/4 ${strings.permEnabledPill}",
                    onClick = {
                        tapHaptic()
                        onOpenPermissionsHub()
                    }
                )
            }
        }

        // DIVISION 4: QUESTS, BADGES & XP SHOP (#10B981 -> #0D9488)
        item(key = "div_quests_shop") {
            CollapsibleDivisionCard(
                icon = Icons.Rounded.EmojiEvents,
                gradientStart = Color(0xFF10B981),
                gradientEnd = Color(0xFF0D9488),
                title = strings.moreDivQuestsTitle,
                subtitle = strings.moreDivQuestsSub,
                statusText = String.format(strings.moreClaimedFmt, claimedToday, quests.size),
                expanded = questsShopExpanded,
                onToggle = {
                    tapHaptic()
                    questsShopExpanded = !questsShopExpanded
                }
            ) {
                // Quests header with fixed single-line badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.moreQuestsHeading,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.success.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.success.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = String.format(strings.moreClaimedFmt, claimedToday, quests.size),
                            color = colors.success,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    quests.forEach { quest ->
                        val isClaimed = p.claimedQuestIds.contains(quest.id)
                        val isReady = quest.current >= quest.target && !isClaimed
                        val progress by animateFloatAsState(
                            targetValue = (quest.current.toFloat() / quest.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f),
                            animationSpec = tween(420),
                            label = "questProg_${quest.id}"
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            color = colors.pillBg,
                            border = BorderStroke(
                                width = 1.dp,
                                color = when {
                                    isReady -> colors.accentStart.copy(alpha = 0.7f)
                                    isClaimed -> colors.success.copy(alpha = 0.35f)
                                    else -> colors.cardBorder
                                }
                            )
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                imageVector = questVectorFor(quest.id),
                                                contentDescription = null,
                                                tint = if (quest.isDaily) colors.accentStart else colors.warning,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Text(
                                                text = quest.periodLabel,
                                                color = if (quest.isDaily) colors.accentStart else colors.warning,
                                                fontSize = 9.5.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                            Text(
                                                text = quest.title,
                                                color = colors.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        Text(
                                            text = quest.subtitle,
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    when {
                                        isClaimed -> {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.CheckCircle,
                                                    contentDescription = strings.commonClaimed,
                                                    tint = colors.success,
                                                    modifier = Modifier.size(15.dp)
                                                )
                                                Text(
                                                    text = strings.commonDone,
                                                    color = colors.success,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        isReady -> {
                                            GradientPillButton(
                                                onClick = {
                                                    tapHaptic()
                                                    val gained = onClaimQuestXp(quest.id, quest.xpReward)
                                                    if (gained > 0) {
                                                        onShowToast("${strings.commonClaimed} +$gained XP!")
                                                    }
                                                }
                                            ) {
                                                Text(
                                                    text = String.format(strings.moreClaimBtnFmt, quest.xpReward),
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    softWrap = false
                                                )
                                            }
                                        }
                                        else -> {
                                            Text(
                                                text = "+${quest.xpReward} XP",
                                                color = colors.warning,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                softWrap = false
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(colors.cardBorder)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(progress)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    Brush.horizontalGradient(
                                                        listOf(colors.accentStart, colors.accentEnd)
                                                    )
                                                )
                                        )
                                    }
                                    Text(
                                        text = "${quest.current}/${quest.target}",
                                        color = colors.textSecondary,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Compact Horizontal Badges Carousel (~2.5 cards visible) + View All ModalBottomSheet button
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.moreBadgesHeading,
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.accentStart.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .clickable {
                                tapHaptic()
                                allBadgesSheetOpen = true
                            }
                    ) {
                        Text(
                            text = String.format(strings.moreViewAllFmt, unlockedBadgeIds.size, PersonalizationCatalog.BADGES.size),
                            color = colors.accentStart,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                val rowBadgeShimmer = if (LocalAnimationsActive.current) {
                    val sharedTransition = rememberInfiniteTransition(label = "badgesRowShimmer")
                    sharedTransition.animateFloat(
                        initialValue = -0.6f,
                        targetValue = 1.6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 3_000, delayMillis = 1_000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "badgesRowShimmerPos"
                    ).value
                } else {
                    -2f
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(PersonalizationCatalog.BADGES, key = { it.id }) { badge ->
                        val unlocked = unlockedBadgeIds.contains(badge.id)
                        val claimed = p.claimedBadgeIds.contains(badge.id)
                        BadgeTile(
                            badge = badge,
                            unlocked = unlocked,
                            claimed = claimed,
                            shimmerSweep = rowBadgeShimmer,
                            modifier = Modifier.width(114.dp),
                            onClick = {
                                tapHaptic()
                                if (unlocked && !claimed) {
                                    val gained = onClaimBadgeXp(badge.id, badge.xpReward)
                                    if (gained > 0) {
                                        onShowToast("${badge.title} +$gained XP!")
                                    }
                                } else if (unlocked) {
                                    onShowToast(String.format(strings.moreBadgeUnlockedToastFmt, badge.title))
                                } else {
                                    onShowToast(badge.criteria)
                                }
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Streak Freeze Purchase Card
                SubHeading(
                    label = strings.moreShopHeading,
                    trailing = String.format(strings.moreXpAvailableFmt, state.spendableXp),
                    onTrailingClick = null
                )
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = colors.pillBg,
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF38BDF8).copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AcUnit,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.moreStreakFreeze,
                                color = colors.textPrimary,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = String.format(strings.moreStreakFreezeSubFmt, state.insights.streakFreezes),
                                color = colors.textSecondary,
                                fontSize = 11.5.sp
                            )
                        }
                        GradientPillButton(
                            onClick = {
                                tapHaptic()
                                val ok = onPurchaseStreakFreeze()
                                if (ok) {
                                    onShowToast(strings.xpShopFreezeAdded)
                                } else {
                                    onShowToast(String.format(strings.xpShopNeedXpFmt, PersonalizationCatalog.STREAK_FREEZE_COST_XP))
                                }
                            }
                        ) {
                            Text(
                                text = "${PersonalizationCatalog.STREAK_FREEZE_COST_XP} XP",
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Opt-in Rewarded Ad XP card (rolling cap: 5 per 12h)
                val xpAdsLeft = state.xpAdsLeftInWindow
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = xpAdsLeft > 0) {
                            tapHaptic()
                            onWatchXpAd()
                        },
                    shape = RoundedCornerShape(16.dp),
                    color = colors.pillBg,
                    border = BorderStroke(
                        1.dp,
                        if (xpAdsLeft > 0) colors.warning.copy(alpha = 0.5f) else colors.cardBorder
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(colors.warning.copy(alpha = if (xpAdsLeft > 0) 0.16f else 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.PlayCircle,
                                contentDescription = null,
                                tint = if (xpAdsLeft > 0) colors.warning else colors.textSecondary,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.adWatchXpBtn,
                                color = if (xpAdsLeft > 0) colors.textPrimary else colors.textSecondary,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = if (state.xpAdsLeftInWindow > 0) {
                                    if (state.xpAdsResetInHours > 0) {
                                        String.format(strings.adWindowLeftFmt, state.xpAdsLeftInWindow, AdManager.MAX_XP_ADS_PER_WINDOW, state.xpAdsResetInHours)
                                    } else {
                                        String.format(strings.adLeftTodayFmt, state.xpAdsLeftInWindow, AdManager.MAX_XP_ADS_PER_WINDOW)
                                    }
                                } else {
                                    String.format(strings.adWindowCapReachedFmt, state.xpAdsResetInHours.coerceAtLeast(1))
                                },
                                color = if (state.xpAdsLeftInWindow > 0) colors.warning else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (xpAdsLeft > 0) colors.warning else colors.cardSurfaceElevated
                        ) {
                            Text(
                                text = "+${AdManager.REWARD_XP_AMOUNT} XP",
                                color = if (xpAdsLeft > 0) Color(0xFF0F172A) else colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
        }

        // DIVISION 5: LANGUAGE & GUIDE (#6366F1 -> #A855F7)
        item(key = "div_language") {
            CollapsibleDivisionCard(
                icon = Icons.Rounded.Language,
                gradientStart = Color(0xFF6366F1),
                gradientEnd = Color(0xFFA855F7),
                title = strings.moreDivLangTitle,
                subtitle = strings.moreDivLangSub,
                statusText = currentLangLabel,
                expanded = languageExpanded,
                onToggle = {
                    tapHaptic()
                    languageExpanded = !languageExpanded
                }
            ) {
                SubHeading(label = String.format(strings.moreLanguageFmt, PersonalizationCatalog.LANGUAGES.size))
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(PersonalizationCatalog.LANGUAGES, key = { it.code }) { lang ->
                        SelectableChip(
                            label = lang.nativeLabel,
                            selected = p.languageCode == lang.code,
                            onClick = {
                                tapHaptic()
                                onSelectLanguage(lang.code)
                                onShowToast(lang.nativeLabel)
                            }
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                UtilityRow(
                    icon = Icons.Rounded.Language,
                    title = strings.moreLanguageRowTitle,
                    subtitle = strings.moreLanguageRowSub,
                    onClick = {
                        tapHaptic()
                        languagePickerOpen = true
                    }
                )
                Spacer(modifier = Modifier.height(14.dp))
                UtilityRow(
                    icon = Icons.Rounded.Explore,
                    title = strings.moreGuideTitle,
                    subtitle = strings.moreGuideSub,
                    onClick = {
                        tapHaptic()
                        onOpenGuide()
                    }
                )
            }
        }

        // DIVISION 6: ACCOUNT, REDEEM & INFO (#38BDF8 -> #2563EB)
        item(key = "div_account") {
            val headerCloudStatus = if (state.cloudAccount.isSignedIn) {
                when (state.cloudAccount.syncStatus) {
                    com.mayank.studyflow.data.CloudSyncStatus.SYNCING -> strings.moreSyncing
                    com.mayank.studyflow.data.CloudSyncStatus.OFFLINE_QUEUED -> "Offline"
                    com.mayank.studyflow.data.CloudSyncStatus.ERROR -> "Sync paused"
                    else -> strings.moreSyncedStatus
                }
            } else {
                "v${BuildConfig.VERSION_NAME}"
            }
            CollapsibleDivisionCard(
                icon = Icons.Rounded.CloudQueue,
                gradientStart = Color(0xFF38BDF8),
                gradientEnd = Color(0xFF2563EB),
                title = strings.moreDivAccountTitle,
                subtitle = strings.moreDivAccountSub,
                statusText = headerCloudStatus,
                expanded = accountExpanded,
                onToggle = {
                    tapHaptic()
                    accountExpanded = !accountExpanded
                }
            ) {
                val cloud = state.cloudAccount
                val lastSyncLabel = remember(cloud.lastSyncedAtMs, strings.moreNotSyncedYet) {
                    if (cloud.lastSyncedAtMs <= 0L) {
                        strings.moreNotSyncedYet
                    } else {
                        SimpleDateFormat("MMM d, h:mm a", Locale.US).format(Date(cloud.lastSyncedAtMs))
                    }
                }
                val readOnlySyncText = when (cloud.syncStatus) {
                    com.mayank.studyflow.data.CloudSyncStatus.SYNCING -> "Cloud sync: ${strings.moreSyncing}"
                    com.mayank.studyflow.data.CloudSyncStatus.OFFLINE_QUEUED -> "Cloud sync: Offline — queued"
                    com.mayank.studyflow.data.CloudSyncStatus.ERROR -> "Cloud sync: Will retry automatically"
                    com.mayank.studyflow.data.CloudSyncStatus.UP_TO_DATE ->
                        if (cloud.lastSyncedAtMs > 0L) "Cloud sync: Up to date · $lastSyncLabel" else "Cloud sync: Up to date"
                    com.mayank.studyflow.data.CloudSyncStatus.IDLE ->
                        String.format(strings.moreLastSyncedFmt, lastSyncLabel)
                }
                val readOnlySyncColor = when (cloud.syncStatus) {
                    com.mayank.studyflow.data.CloudSyncStatus.SYNCING -> colors.accentStart
                    com.mayank.studyflow.data.CloudSyncStatus.OFFLINE_QUEUED -> Color(0xFFF59E0B)
                    com.mayank.studyflow.data.CloudSyncStatus.ERROR -> Color(0xFFFB7185)
                    else -> colors.success
                }
                var avatarBitmap by remember(cloud.photoUrl) { mutableStateOf<ImageBitmap?>(null) }
                LaunchedEffect(cloud.photoUrl) {
                    val urlStr = cloud.photoUrl
                    if (urlStr.isNullOrBlank()) {
                        avatarBitmap = null
                        return@LaunchedEffect
                    }
                    avatarBitmap = withContext(Dispatchers.IO) {
                        runCatching {
                            URL(urlStr).openStream().use { stream ->
                                BitmapFactory.decodeStream(stream)?.asImageBitmap()
                            }
                        }.getOrNull()
                    }
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = colors.pillBg,
                    border = BorderStroke(
                        1.dp,
                        if (cloud.isSignedIn) colors.accentStart.copy(alpha = 0.45f) else colors.cardBorder
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        if (cloud.isSignedIn) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                val initial = (cloud.displayName ?: cloud.email ?: "S")
                                    .trim()
                                    .firstOrNull()
                                    ?.uppercaseChar()
                                    ?.toString() ?: "S"
                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(colors.accentStart, colors.accentEnd),
                                                start = Offset.Zero,
                                                end = Offset(130f, 130f)
                                            )
                                        )
                                        .border(1.5.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    val bmp = avatarBitmap
                                    if (bmp != null) {
                                        Image(
                                            bitmap = bmp,
                                            contentDescription = "Profile photo",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    } else {
                                        Text(
                                            text = initial,
                                            color = Color.White,
                                            fontSize = 18.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = p.displayName.ifBlank { cloud.displayName ?: "StudyFlow Member" },
                                        color = colors.textPrimary,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (p.username.isNotBlank()) {
                                        Text(
                                            text = "@${p.username}" + if (p.studyTrack.isNotBlank()) " · ${p.studyTrack}" else "",
                                            color = colors.accentStart,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    if (!cloud.email.isNullOrBlank()) {
                                        Text(
                                            text = cloud.email,
                                            color = colors.textSecondary,
                                            fontSize = 11.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = "${strings.headerLevelShort} ${state.rankInfo.level} · ${state.rankInfo.rankName}",
                                            color = colors.accentEnd,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "·",
                                            color = colors.textSecondary,
                                            fontSize = 10.5.sp
                                        )
                                        Text(
                                            text = strings.profileEditLink,
                                            color = colors.accentStart,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable {
                                                tapHaptic()
                                                editNameInput = p.displayName.ifBlank { cloud.displayName.orEmpty() }
                                                editGenderInput = p.gender.ifBlank { "prefer_not_to_say" }
                                                editTrackInput = p.studyTrack.ifBlank { p.examTag.ifBlank { "JEE" } }
                                                editProfileDialogOpen = true
                                            }
                                        )
                                        Text(
                                            text = "·",
                                            color = colors.textSecondary,
                                            fontSize = 10.5.sp
                                        )
                                        Text(
                                            text = if (p.username.isBlank()) strings.socialClaimUsernameBtn else strings.socialEditUsernameBtn,
                                            color = colors.accentStart,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.clickable {
                                                tapHaptic()
                                                onOpenUsernameEditor()
                                            }
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(6.dp)
                                                .clip(CircleShape)
                                                .background(readOnlySyncColor)
                                        )
                                        Text(
                                            text = readOnlySyncText,
                                            color = readOnlySyncColor,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !cloud.isBusy) {
                                        tapHaptic()
                                        val unsynced = hasUnsyncedChanges ||
                                            cloud.syncStatus == CloudSyncStatus.OFFLINE_QUEUED ||
                                            cloud.syncStatus == CloudSyncStatus.ERROR
                                        if (unsynced) {
                                            signOutUnsyncedDialogOpen = true
                                        } else {
                                            onSignOut()
                                        }
                                    },
                                shape = RoundedCornerShape(50),
                                color = colors.cardSurfaceElevated,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Logout,
                                        contentDescription = strings.moreSignOut,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.moreSignOut,
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !cloud.isBusy) {
                                        tapHaptic()
                                        deleteAccountConfirmStep = 1
                                        deleteAccountDialogOpen = true
                                    },
                                shape = RoundedCornerShape(50),
                                color = Color(0xFFE11D48).copy(alpha = 0.12f),
                                border = BorderStroke(1.dp, Color(0xFFE11D48).copy(alpha = 0.38f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 9.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.DeleteForever,
                                        contentDescription = strings.moreDeleteAccount,
                                        tint = Color(0xFFFB7185),
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = strings.moreDeleteAccount,
                                        color = if (colors.isDark) Color(0xFFFDA4AF) else Color(0xFFBE123C),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        } else {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                StudyFlowLogo(size = 34.dp)
                                Column {
                                    StudyFlowWordmark(
                                        fontSize = 15.sp,
                                        studyColor = colors.textPrimary,
                                        flowColor = colors.accentStart
                                    )
                                    Text(
                                        text = strings.moreAccountTitle,
                                        color = colors.textSecondary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = if (cloud.isConfigured) {
                                    strings.moreAccountDesc
                                } else {
                                    strings.moreAccountNoConfig
                                },
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(12.dp))
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !cloud.isBusy) {
                                        tapHaptic()
                                        onGoogleSignIn()
                                    },
                                shape = RoundedCornerShape(50),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (cloud.isBusy) {
                                        CircularProgressIndicator(
                                            color = Color(0xFF4285F4),
                                            strokeWidth = 2.dp,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.moreSigningIn,
                                            color = Color(0xFF0F172A),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    } else {
                                        Text(
                                            text = "G",
                                            color = Color(0xFF4285F4),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.moreContinueGoogle,
                                            color = Color(0xFF0F172A),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(9.dp))
                            var emailAuthOpen by remember { mutableStateOf(false) }
                            LaunchedEffect(cloud.isSignedIn) {
                                if (cloud.isSignedIn) emailAuthOpen = false
                            }
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(enabled = !cloud.isBusy) {
                                        tapHaptic()
                                        emailAuthOpen = true
                                    },
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart.copy(alpha = if (colors.isDark) 0.16f else 0.08f),
                                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp, horizontal = 12.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Email,
                                        contentDescription = strings.moreContinueEmail,
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = strings.moreContinueEmail,
                                        color = colors.textPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (emailAuthOpen) {
                                EmailAuthModalSheet(
                                    isBusy = cloud.isBusy,
                                    authStatusMessage = cloud.statusMessage,
                                    onSignIn = onEmailSignIn,
                                    onSignUp = onEmailSignUp,
                                    onForgotPassword = { emailAddr ->
                                        onEmailForgotPassword(emailAddr)
                                        if (emailAddr.contains("@")) {
                                            onShowToast("Password reset link sent to $emailAddr")
                                        }
                                    },
                                    onDismiss = { emailAuthOpen = false }
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                GradientPillButton(
                    onClick = {
                        tapHaptic()
                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(
                                Intent.EXTRA_TEXT,
                                "Stay focused and ace exams with StudyFlow: $INVITE_URL"
                            )
                        }
                        val launched = runCatching {
                            context.startActivity(Intent.createChooser(shareIntent, strings.moreInviteFriend))
                        }.isSuccess
                        if (!launched) {
                            onShowToast(strings.moreShareUnavailable)
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = strings.moreInviteFriend,
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))

                UtilityRow(
                    icon = Icons.Rounded.CardGiftcard,
                    title = strings.moreRedeemCode,
                    subtitle = if (p.proUnlocked) {
                        strings.moreRedeemSubUnlocked
                    } else {
                        strings.moreRedeemSubLocked
                    },
                    onClick = {
                        tapHaptic()
                        redeemError = null
                        redeemDialogOpen = true
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                UtilityRow(
                    icon = Icons.Rounded.SystemUpdate,
                    title = strings.moreCheckUpdates,
                    subtitle = String.format(strings.moreInstalledVersionFmt, BuildConfig.VERSION_NAME),
                    onClick = {
                        tapHaptic()
                        onCheckForUpdates()
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                UtilityRow(
                    icon = Icons.Rounded.Star,
                    title = strings.rateAppTitle,
                    subtitle = strings.rateAppSubtitle,
                    onClick = {
                        tapHaptic()
                        InAppReviewManager.openPlayStoreListing(context)
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
                UtilityRow(
                    icon = Icons.Rounded.PrivacyTip,
                    title = strings.morePrivacyPolicy,
                    subtitle = "StudyFlow · ${strings.morePrivacyPolicy}",
                    onClick = {
                        tapHaptic()
                        val opened = runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                        }.isSuccess
                        if (!opened) {
                            onShowToast(strings.morePrivacyError)
                        }
                    }
                )
                Spacer(modifier = Modifier.height(12.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable {
                            tapHaptic()
                            resetDialogOpen = true
                        }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.textSecondary.copy(alpha = 0.78f),
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.moreResetData,
                            color = colors.textSecondary.copy(alpha = 0.78f),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }

    // Lightweight All 18 Badges ModalBottomSheet (mounted ONLY when tapped)
    if (allBadgesSheetOpen) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { allBadgesSheetOpen = false },
            sheetState = sheetState,
            containerColor = colors.cardSurfaceElevated,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .padding(horizontal = 18.dp)
                    .padding(bottom = 26.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EmojiEvents,
                            contentDescription = null,
                            tint = colors.warning,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.moreAllBadgesTitle,
                            color = colors.textPrimary,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.pillBg,
                        border = BorderStroke(1.dp, colors.cardBorder)
                    ) {
                        Text(
                            text = "${unlockedBadgeIds.size} / ${PersonalizationCatalog.BADGES.size}",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val sheetBadgeShimmer = if (LocalAnimationsActive.current) {
                        val sharedTransition = rememberInfiniteTransition(label = "badgesSheetShimmer")
                        sharedTransition.animateFloat(
                            initialValue = -0.6f,
                            targetValue = 1.6f,
                            animationSpec = infiniteRepeatable(
                                animation = tween(durationMillis = 3_000, delayMillis = 1_000, easing = FastOutSlowInEasing),
                                repeatMode = RepeatMode.Restart
                            ),
                            label = "badgesSheetShimmerPos"
                        ).value
                    } else {
                        -2f
                    }
                    val rows = remember { PersonalizationCatalog.BADGES.chunked(3) }
                    rows.forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowBadges.forEach { badge ->
                                val unlocked = unlockedBadgeIds.contains(badge.id)
                                val claimed = p.claimedBadgeIds.contains(badge.id)
                                BadgeTile(
                                    badge = badge,
                                    unlocked = unlocked,
                                    claimed = claimed,
                                    shimmerSweep = sheetBadgeShimmer,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        tapHaptic()
                                        if (unlocked && !claimed) {
                                            val gained = onClaimBadgeXp(badge.id, badge.xpReward)
                                            if (gained > 0) {
                                                onShowToast("${badge.title} +$gained XP!")
                                            }
                                        } else if (unlocked) {
                                            onShowToast(String.format(strings.moreBadgeUnlockedToastFmt, badge.title))
                                        } else {
                                            onShowToast(badge.criteria)
                                        }
                                    }
                                )
                            }
                            repeat(3 - rowBadges.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }

                    // Special, Social & Promo Badges section
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        text = strings.socialSpecialBadgesTitle,
                        color = colors.accentStart,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                    val specialRows = remember { PersonalizationCatalog.SPECIAL_BADGES.chunked(3) }
                    specialRows.forEach { rowBadges ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowBadges.forEach { badge ->
                                val unlocked = PersonalizationCatalog.isBadgeUnlocked(badge.id, state)
                                val claimed = p.claimedBadgeIds.contains(badge.id)
                                BadgeTile(
                                    badge = badge,
                                    unlocked = unlocked,
                                    claimed = claimed,
                                    shimmerSweep = sheetBadgeShimmer,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        tapHaptic()
                                        if (unlocked && !claimed) {
                                            val gained = onClaimBadgeXp(badge.id, badge.xpReward)
                                            if (gained > 0) {
                                                onShowToast("${badge.title} +$gained XP!")
                                            }
                                        } else if (unlocked) {
                                            onShowToast(String.format(strings.moreBadgeUnlockedToastFmt, badge.title))
                                        } else {
                                            onShowToast(badge.criteria)
                                        }
                                    }
                                )
                            }
                            repeat(3 - rowBadges.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        }
    }

    // Preview & Unlock ModalBottomSheet for ALL locked customizations
    val currentPreview = previewTarget
    if (currentPreview != null) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val canAfford = state.spendableXp >= currentPreview.costXp
        ModalBottomSheet(
            onDismissRequest = { previewTarget = null },
            sheetState = sheetState,
            containerColor = colors.cardSurfaceElevated,
            contentColor = colors.textPrimary
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = colors.accentStart,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.morePreviewUnlockTitle,
                            color = colors.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = colors.warning.copy(alpha = 0.14f),
                        border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.45f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Star,
                                contentDescription = null,
                                tint = colors.warning,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = "${state.spendableXp} XP",
                                color = colors.warning,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                // Live visual preview FIRST
                when (currentPreview) {
                    is PreviewUnlockTarget.Look -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(150.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = Color(currentPreview.palette.cardSurface),
                            border = BorderStroke(1.5.dp, Color(currentPreview.accent.startHex))
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MiniWallpaperPreview(
                                    wallpaper = currentPreview.wallpaper,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.Center)
                                        .padding(16.dp),
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color(currentPreview.palette.cardSurfaceElevated).copy(alpha = 0.92f),
                                    border = BorderStroke(1.dp, Color(currentPreview.accent.startHex).copy(alpha = 0.6f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(
                                                        listOf(
                                                            Color(currentPreview.accent.startHex),
                                                            Color(currentPreview.accent.endHex)
                                                        )
                                                    )
                                                )
                                        )
                                        Column {
                                            Text(
                                                text = "25:00",
                                                color = if (currentPreview.palette.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                                fontSize = 20.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                text = currentPreview.look.name,
                                                color = if (currentPreview.palette.isDark) Color(0xFFCBD5E1) else Color(0xFF475569),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    is PreviewUnlockTarget.Palette -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(132.dp),
                            shape = RoundedCornerShape(22.dp),
                            color = Color(currentPreview.palette.bgPrimary),
                            border = BorderStroke(1.5.dp, colors.cardBorder)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color(currentPreview.palette.cardSurfaceElevated),
                                    border = BorderStroke(
                                        1.dp,
                                        if (currentPreview.palette.isDark) Color.White.copy(0.2f) else Color(0xFFCBD5E1)
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = currentPreview.palette.name,
                                                color = if (currentPreview.palette.isDark) Color(0xFFF8FAFC) else Color(0xFF0F172A),
                                                fontSize = 15.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                            Text(
                                                text = if (currentPreview.palette.isDark) strings.commonDark else strings.commonLight,
                                                color = if (currentPreview.palette.isDark) Color(0xFF94A3B8) else Color(0xFF475569),
                                                fontSize = 11.5.sp
                                            )
                                        }
                                        Box(
                                            modifier = Modifier
                                                .size(28.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    Brush.linearGradient(listOf(colors.accentStart, colors.accentEnd))
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is PreviewUnlockTarget.Accent -> {
                        val aStart = Color(currentPreview.accent.startHex)
                        val aEnd = Color(currentPreview.accent.endHex)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.pillBg)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp))
                                .padding(vertical = 20.dp, horizontal = 18.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(74.dp)
                                    .clip(CircleShape)
                                    .background(Brush.linearGradient(listOf(aStart, aEnd)))
                                    .border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AutoAwesome,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(30.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .background(Brush.horizontalGradient(listOf(aStart, aEnd)))
                                    .padding(horizontal = 24.dp, vertical = 9.dp)
                            ) {
                                Text(
                                    text = "${strings.timerStartFocus} · 25:00",
                                    color = Color.White,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                    is PreviewUnlockTarget.Wallpaper -> {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(152.dp),
                            shape = RoundedCornerShape(22.dp),
                            border = BorderStroke(1.5.dp, colors.cardBorder)
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                MiniWallpaperPreview(
                                    wallpaper = currentPreview.wallpaper,
                                    modifier = Modifier.fillMaxSize()
                                )
                                if (currentPreview.wallpaper.isAnimated) {
                                    Box(
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(10.dp)
                                            .clip(RoundedCornerShape(50))
                                            .background(Color.Black.copy(alpha = 0.62f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = "LIVE ANIMATED",
                                            color = Color.White,
                                            fontSize = 9.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                    is PreviewUnlockTarget.Clock -> {
                        val mPhase: androidx.compose.runtime.State<Float>
                        val mPulse: androidx.compose.runtime.State<Float>
                        if (LocalAnimationsActive.current) {
                            val modalTransition = rememberInfiniteTransition(label = "unlockClockPreview")
                            mPhase = modalTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 4_000, easing = LinearEasing),
                                    repeatMode = RepeatMode.Restart
                                ),
                                label = "unlockPhase"
                            )
                            mPulse = modalTransition.animateFloat(
                                initialValue = 0f,
                                targetValue = 1f,
                                animationSpec = infiniteRepeatable(
                                    animation = tween(durationMillis = 2_200, easing = FastOutSlowInEasing),
                                    repeatMode = RepeatMode.Reverse
                                ),
                                label = "unlockPulse"
                            )
                        } else {
                            mPhase = rememberUpdatedState(0f)
                            mPulse = rememberUpdatedState(0.5f)
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.pillBg)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp))
                                .padding(vertical = 18.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ClockStyleMiniPreview(
                                style = currentPreview.style,
                                modifier = Modifier.size(126.dp),
                                phase = mPhase.value,
                                pulse = mPulse.value
                            )
                        }
                    }
                    is PreviewUnlockTarget.BuddyDesign -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(22.dp))
                                .background(colors.pillBg)
                                .border(1.dp, colors.cardBorder, RoundedCornerShape(22.dp))
                                .padding(vertical = 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BuddyRobotAvatar(
                                skinId = p.equippedSkinId,
                                designId = currentPreview.design.id,
                                isExcited = true,
                                level = state.rankInfo.level,
                                modifier = Modifier.size(96.dp)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                val previewDisplayTitle = when (currentPreview) {
                    is PreviewUnlockTarget.Clock -> strings.clockStyleLabel(currentPreview.style)
                    else -> currentPreview.title
                }
                val previewDisplaySubtitle = when (currentPreview) {
                    is PreviewUnlockTarget.Look -> if (currentPreview.palette.isDark) strings.commonDark else strings.commonLight
                    is PreviewUnlockTarget.Palette -> if (currentPreview.palette.isDark) strings.commonDark else strings.commonLight
                    is PreviewUnlockTarget.Accent -> currentPreview.accent.name
                    is PreviewUnlockTarget.Wallpaper -> if (currentPreview.wallpaper.isAnimated) "LIVE" else currentPreview.wallpaper.name
                    is PreviewUnlockTarget.Clock -> strings.moreDivClocksTitle
                    is PreviewUnlockTarget.BuddyDesign -> currentPreview.subtitle
                }
                Text(
                    text = previewDisplayTitle,
                    color = colors.textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                Text(
                    text = previewDisplaySubtitle,
                    color = colors.textSecondary,
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(16.dp))

                GradientPillButton(
                    onClick = {
                        tapHaptic()
                        when (onUnlockCustomization(currentPreview.category, currentPreview.itemId, currentPreview.costXp)) {
                            "unlocked" -> {
                                onShowToast(String.format(strings.moreUnlockedAppliedFmt, previewDisplayTitle))
                                previewTarget = null
                            }
                            "already_unlocked" -> {
                                onShowToast(String.format(strings.moreAppliedFmt, previewDisplayTitle))
                                previewTarget = null
                            }
                            else -> onShowToast(String.format(strings.moreNeedXpOrCodeFmt, currentPreview.costXp))
                        }
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Star,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = if (canAfford) String.format(strings.moreUnlockForXpFmt, currentPreview.costXp) else String.format(strings.moreNeedXpFmt, currentPreview.costXp),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }

            }
        }
    }

    // Redeem Code Dialog (SHA-256 verification preserved)
    if (redeemDialogOpen) {
        AlertDialog(
            onDismissRequest = { redeemDialogOpen = false },
            containerColor = colors.cardSurfaceElevated,
            title = {
                Text(
                    text = strings.moreRedeemDialogTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.moreRedeemDialogBody,
                        color = colors.textSecondary,
                        fontSize = 12.5.sp
                    )
                    OutlinedTextField(
                        value = redeemInput,
                        onValueChange = {
                            redeemInput = it
                            redeemError = null
                        },
                        singleLine = true,
                        placeholder = { Text(strings.moreRedeemPlaceholder) },
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        )
                    )
                    if (redeemError != null) {
                        Text(
                            text = redeemError.orEmpty(),
                            color = Color(0xFFFB7185),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (PersonalizationCatalog.verifyRedeemCode(redeemInput)) {
                            onUnlockAllLooks()
                            onUnlockPromoBadge("vip_supporter")
                            redeemDialogOpen = false
                            redeemInput = ""
                            onShowToast(strings.moreRedeemSuccess)
                        } else {
                            redeemError = strings.moreRedeemInvalid
                        }
                    }
                ) {
                    Text(strings.commonUnlock, color = colors.accentStart, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { redeemDialogOpen = false }) {
                    Text(strings.commonCancel, color = colors.textSecondary)
                }
            }
        )
    }

    // Reset App Data Confirmation Dialog
    if (resetDialogOpen) {
        AlertDialog(
            onDismissRequest = { resetDialogOpen = false },
            containerColor = colors.cardSurfaceElevated,
            title = {
                Text(
                    text = strings.moreResetDialogTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Text(
                    text = strings.moreResetDialogBody,
                    color = colors.textSecondary,
                    fontSize = 12.5.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        resetDialogOpen = false
                        onResetAllData()
                        onShowToast(strings.moreResetDone)
                    }
                ) {
                    Text(strings.commonReset, color = Color(0xFFFB7185), fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { resetDialogOpen = false }) {
                    Text(strings.commonCancel, color = colors.textSecondary)
                }
            }
        )
    }

    if (overlayPromptOpen) {
        OverlayPermissionPromptDialog(
            onOpenSettings = {
                overlayPromptOpen = false
                PermissionsHelper.openOverlaySettings(context)
            },
            onDismiss = { overlayPromptOpen = false }
        )
    }
    if (a11yDisclosureOpen) {
        AccessibilityDisclosureDialog(
            onAgreeAndOpen = {
                a11yDisclosureOpen = false
                PermissionsHelper.openAccessibilitySettings(context)
            },
            onDismiss = { a11yDisclosureOpen = false }
        )
    }

    if (languagePickerOpen) {
        val originalLang = remember { p.languageCode }
        Dialog(
            onDismissRequest = {
                onSelectLanguage(originalLang)
                languagePickerOpen = false
            },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            com.mayank.studyflow.ui.components.LanguagePickerScreen(
                selectedCode = p.languageCode,
                isFirstLaunch = false,
                onSelectPreview = { code -> onSelectLanguage(code) },
                onConfirm = { code ->
                    onSelectLanguage(code)
                    languagePickerOpen = false
                    PersonalizationCatalog.LANGUAGES.firstOrNull { it.code == code }?.let {
                        onShowToast(it.nativeLabel)
                    }
                },
                onDismiss = {
                    onSelectLanguage(originalLang)
                    languagePickerOpen = false
                }
            )
        }
    }

    if (signOutUnsyncedDialogOpen) {
        AlertDialog(
            onDismissRequest = { signOutUnsyncedDialogOpen = false },
            containerColor = colors.cardSurfaceElevated,
            title = {
                Text(
                    text = "Unsynced changes on this device",
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Text(
                    text = "Some local tasks, sessions, or settings have not finished syncing to the cloud yet. Signing out now may lose those unsynced changes. Are you sure you want to sign out?",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.confirm()
                        signOutUnsyncedDialogOpen = false
                        onSignOut()
                    }
                ) {
                    Text(
                        text = "Sign out anyway",
                        color = colors.danger,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { signOutUnsyncedDialogOpen = false }
                ) {
                    Text(
                        text = strings.commonCancel,
                        color = colors.textSecondary
                    )
                }
            }
        )
    }

    if (deleteAccountDialogOpen) {
        val isFinalStep = deleteAccountConfirmStep >= 2
        val canConfirmDelete = !isFinalStep || !requiresPasswordReauth || deleteAccountPassword.isNotEmpty()
        AlertDialog(
            onDismissRequest = {
                deleteAccountDialogOpen = false
                deleteAccountConfirmStep = 1
                deleteAccountPassword = ""
            },
            containerColor = colors.cardSurfaceElevated,
            title = {
                Text(
                    text = if (isFinalStep) "Final Confirmation" else strings.moreDeleteAccountTitle,
                    color = if (isFinalStep) colors.danger else colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = if (isFinalStep) {
                            if (requiresPasswordReauth) {
                                "Enter your account password to verify your identity. Your StudyFlow profile, cloud backups, leaderboard entry, and @username will be permanently deleted only after verification succeeds."
                            } else {
                                "You will be asked to re-authenticate with Google before any cloud data is deleted. Your StudyFlow profile, cloud backups, leaderboard entry, and @username will be permanently removed."
                            }
                        } else {
                            "${strings.moreDeleteAccountBody}\n\nStep 1 of 2: Review before confirming permanent removal."
                        },
                        color = colors.textSecondary,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                    if (isFinalStep && requiresPasswordReauth) {
                        OutlinedTextField(
                            value = deleteAccountPassword,
                            onValueChange = { deleteAccountPassword = it },
                            label = { Text("Current password") },
                            singleLine = true,
                            visualTransformation = PasswordVisualTransformation(),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedTextColor = colors.textPrimary,
                                unfocusedTextColor = colors.textPrimary,
                                focusedBorderColor = colors.danger,
                                unfocusedBorderColor = colors.cardBorder,
                                focusedLabelColor = colors.danger,
                                unfocusedLabelColor = colors.textSecondary
                            )
                        )
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = canConfirmDelete,
                    onClick = {
                        if (!isFinalStep) {
                            haptics.tick()
                            deleteAccountConfirmStep = 2
                        } else {
                            haptics.confirm()
                            val pw = deleteAccountPassword.takeIf { requiresPasswordReauth && it.isNotEmpty() }
                            deleteAccountDialogOpen = false
                            deleteAccountConfirmStep = 1
                            deleteAccountPassword = ""
                            onDeleteAccount(pw)
                        }
                    }
                ) {
                    Text(
                        text = if (isFinalStep) strings.moreDeleteAccountConfirm else "Continue",
                        color = if (canConfirmDelete) colors.danger else colors.textSecondary,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        deleteAccountDialogOpen = false
                        deleteAccountConfirmStep = 1
                        deleteAccountPassword = ""
                    }
                ) {
                    Text(
                        text = strings.commonCancel,
                        color = colors.textSecondary
                    )
                }
            }
        )
    }

    if (editProfileDialogOpen) {
        val genderOpts = listOf(
            "male" to strings.profileGenderMale,
            "female" to strings.profileGenderFemale,
            "prefer_not_to_say" to strings.profileGenderPreferNot
        )
        val trackOpts = listOf("JEE", "NEET", "Boards", "College", "Self Study")
        AlertDialog(
            onDismissRequest = { editProfileDialogOpen = false },
            containerColor = colors.cardSurfaceElevated,
            title = {
                Text(
                    text = strings.profileEditTitle,
                    color = colors.textPrimary,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = editNameInput,
                        onValueChange = { editNameInput = it.take(40) },
                        label = { Text(strings.profileDisplayNameLabel, fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = colors.accentStart,
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = strings.profileGenderLabel,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        genderOpts.forEach { (key, label) ->
                            val selected = editGenderInput == key
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = if (selected) colors.accentStart.copy(alpha = 0.18f) else colors.pillBg,
                                border = BorderStroke(1.dp, if (selected) colors.accentStart else colors.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(50))
                                    .clickable {
                                        haptics.tick()
                                        editGenderInput = key
                                    }
                            ) {
                                Text(
                                    text = label,
                                    color = if (selected) colors.accentStart else colors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                    Text(
                        text = strings.profileTrackLabel,
                        color = colors.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        trackOpts.forEach { track ->
                            val selected = editTrackInput.equals(track, ignoreCase = true)
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (selected) colors.accentStart else colors.pillBg,
                                border = BorderStroke(1.dp, if (selected) colors.accentStart else colors.cardBorder),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        haptics.tick()
                                        editTrackInput = track
                                    }
                            ) {
                                Text(
                                    text = track,
                                    color = if (selected) Color.White else colors.textPrimary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = editNameInput.trim().length >= 2,
                    onClick = {
                        haptics.confirm()
                        onUpdateProfileDetails(editNameInput.trim(), editGenderInput, editTrackInput)
                        editProfileDialogOpen = false
                        onShowToast(strings.profileSavedToast)
                    }
                ) {
                    Text(
                        text = strings.commonSave,
                        color = colors.accentStart,
                        fontWeight = FontWeight.Bold
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { editProfileDialogOpen = false }) {
                    Text(
                        text = strings.commonCancel,
                        color = colors.textSecondary
                    )
                }
            }
        )
    }
}

@Composable
private fun CollapsibleDivisionCard(
    icon: ImageVector,
    gradientStart: Color,
    gradientEnd: Color,
    title: String,
    subtitle: String,
    statusText: String,
    expanded: Boolean,
    onToggle: () -> Unit,
    elevated: Boolean = false,
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = StudyFlowTheme.colors
    val chevronRotation by animateFloatAsState(
        targetValue = if (expanded) 180f else 0f,
        animationSpec = tween(220, easing = FastOutSlowInEasing),
        label = "chevron_$title"
    )
    GlassCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        elevated = elevated
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .clickable(onClick = onToggle)
                .padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        Brush.linearGradient(
                            colors = listOf(gradientStart, gradientEnd),
                            start = Offset.Zero,
                            end = Offset(110f, 110f)
                        )
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = colors.pillBg,
                border = BorderStroke(1.dp, colors.cardBorder)
            ) {
                Text(
                    text = statusText,
                    color = colors.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false,
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                )
            }
            Icon(
                imageVector = Icons.Rounded.KeyboardArrowDown,
                contentDescription = if (expanded) "Collapse" else "Expand",
                tint = colors.textSecondary,
                modifier = Modifier
                    .size(20.dp)
                    .rotate(chevronRotation)
            )
        }
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(240, easing = FastOutSlowInEasing)) + fadeIn(tween(200)),
            exit = shrinkVertically(tween(200, easing = FastOutSlowInEasing)) + fadeOut(tween(150))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 14.dp),
                content = content
            )
        }
    }
}

@Composable
private fun LockOverlayBadge(
    costXp: Int,
    modifier: Modifier = Modifier
) {
    val strings = LocalAppStrings.current
    Box(
        modifier = modifier.background(Color.Black.copy(alpha = 0.36f))
    ) {
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(5.dp),
            shape = RoundedCornerShape(50),
            color = Color.Black.copy(alpha = 0.72f),
            border = BorderStroke(0.6.dp, Color.White.copy(alpha = 0.28f))
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = strings.commonLocked,
                    tint = Color(0xFFFBBF24),
                    modifier = Modifier.size(9.dp)
                )
                Text(
                    text = if (costXp > 0) "$costXp" else "PRO",
                    color = Color.White,
                    fontSize = 8.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }
    }
}

@Composable
private fun SelectedCheckBadge(
    color: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .size(18.dp)
            .clip(CircleShape)
            .background(color)
            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.Rounded.Check,
            contentDescription = LocalAppStrings.current.commonDone,
            tint = Color.White,
            modifier = Modifier.size(11.dp)
        )
    }
}

@Composable
private fun SubHeading(
    label: String,
    trailing: String? = null,
    onTrailingClick: (() -> Unit)? = null
) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 11.5.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (trailing != null) {
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = trailing,
                color = if (onTrailingClick != null) colors.accentStart else colors.warning,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false,
                modifier = if (onTrailingClick != null) Modifier.clickable { onTrailingClick() } else Modifier
            )
        }
    }
}

@Composable
private fun SelectableChip(
    label: String,
    selected: Boolean,
    leadingIcon: ImageVector? = null,
    fontFamily: FontFamily? = null,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .clickable { onClick() },
        shape = RoundedCornerShape(50),
        color = if (selected) colors.accentStart.copy(alpha = 0.22f) else colors.pillBg,
        border = BorderStroke(
            width = if (selected) 1.5.dp else 1.dp,
            color = if (selected) colors.accentStart else colors.cardBorder
        )
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (leadingIcon != null) {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (selected) colors.accentStart else colors.textSecondary.copy(alpha = 0.78f),
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontFamily = fontFamily,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
fun BadgeTile(
    badge: BadgeSpec,
    unlocked: Boolean,
    claimed: Boolean,
    modifier: Modifier = Modifier,
    shimmerSweep: Float = -2f,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val badgeAccent = Color(badge.accentHex)

    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(16.dp),
        color = if (unlocked) badgeAccent.copy(alpha = if (colors.isDark) 0.16f else 0.12f) else colors.pillBg,
        border = BorderStroke(
            width = if (unlocked) 1.5.dp else 1.dp,
            color = if (unlocked) badgeAccent.copy(alpha = 0.78f) else colors.cardBorder
        ),
        shadowElevation = if (unlocked && !colors.isDark) 4.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .drawWithContent {
                    drawContent()
                    if (unlocked && shimmerSweep in -0.5f..1.5f) {
                        val w = size.width
                        val h = size.height
                        val bandX = shimmerSweep * (w + h) - h * 0.5f
                        drawRect(
                            brush = Brush.linearGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    Color.White.copy(alpha = if (colors.isDark) 0.20f else 0.42f),
                                    Color.Transparent
                                ),
                                start = androidx.compose.ui.geometry.Offset(bandX - w * 0.22f, 0f),
                                end = androidx.compose.ui.geometry.Offset(bandX + w * 0.22f, h)
                            )
                        )
                    }
                }
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(if (unlocked) badgeAccent.copy(alpha = 0.26f) else colors.cardSurface),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (unlocked) badgeVectorFor(badge.id) else Icons.Rounded.Lock,
                        contentDescription = badge.title,
                        tint = if (unlocked) badgeAccent else colors.textSecondary.copy(alpha = 0.75f),
                        modifier = Modifier.size(16.dp)
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = badge.title,
                    color = if (unlocked) colors.textPrimary else colors.textSecondary,
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = when {
                        claimed -> strings.commonClaimed
                        unlocked -> String.format(strings.moreBadgeTapXpFmt, badge.xpReward)
                        else -> badge.criteria
                    },
                    color = when {
                        claimed -> colors.success
                        unlocked -> badgeAccent
                        else -> colors.textSecondary.copy(alpha = 0.8f)
                    },
                    fontSize = 8.5.sp,
                    fontWeight = if (unlocked) FontWeight.Bold else FontWeight.Normal,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    lineHeight = 10.5.sp
                )
            }
        }
    }
}

/**
 * Reusable Badges Showcase ModalBottomSheet launched straight from the Top Header Trophy button.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BadgesShowcaseModalSheet(
    state: StudyFlowUiState,
    onClaimBadgeXp: (String, Int) -> Int,
    onShowToast: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    val p = state.personalization
    val unlockedBadgeIds = remember(
        state.sessionsToday,
        state.insights.recentSessions,
        state.streakDays,
        state.insights.longestStreakDays,
        state.insights.totalMinutesAllTime,
        state.tasks,
        p.claimedBadgeIds,
        p.unlockedPromoBadges,
        p.username
    ) {
        PersonalizationCatalog.BADGES
            .filter { PersonalizationCatalog.isBadgeUnlocked(it.id, state) }
            .map { it.id }
            .toSet()
    }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurfaceElevated,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 580.dp)
                .padding(horizontal = 18.dp)
                .padding(bottom = 26.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.MilitaryTech,
                        contentDescription = null,
                        tint = colors.warning,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = strings.moreAllBadgesTitle,
                        color = colors.textPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold
                    )
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.pillActiveBg,
                    border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "${unlockedBadgeIds.size} / ${PersonalizationCatalog.BADGES.size}",
                        color = colors.accentStart,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                val modalBadgeShimmer = if (LocalAnimationsActive.current) {
                    val sharedTransition = rememberInfiniteTransition(label = "badgesModalShimmer")
                    sharedTransition.animateFloat(
                        initialValue = -0.6f,
                        targetValue = 1.6f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(durationMillis = 3_000, delayMillis = 1_000, easing = FastOutSlowInEasing),
                            repeatMode = RepeatMode.Restart
                        ),
                        label = "badgesModalShimmerPos"
                    ).value
                } else {
                    -2f
                }
                val rows = remember { PersonalizationCatalog.BADGES.chunked(3) }
                rows.forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            val unlocked = unlockedBadgeIds.contains(badge.id)
                            val claimed = p.claimedBadgeIds.contains(badge.id)
                            BadgeTile(
                                badge = badge,
                                unlocked = unlocked,
                                claimed = claimed,
                                shimmerSweep = modalBadgeShimmer,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.tap()
                                    if (unlocked && !claimed) {
                                        val gained = onClaimBadgeXp(badge.id, badge.xpReward)
                                        if (gained > 0) {
                                            onShowToast("${badge.title} +$gained XP!")
                                        }
                                    } else if (unlocked) {
                                        onShowToast(String.format(strings.moreBadgeUnlockedToastFmt, badge.title))
                                    } else {
                                        onShowToast(badge.criteria)
                                    }
                                }
                            )
                        }
                        repeat(3 - rowBadges.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = strings.socialSpecialBadgesTitle,
                    color = colors.accentStart,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.ExtraBold
                )
                val specialRows = remember { PersonalizationCatalog.SPECIAL_BADGES.chunked(3) }
                specialRows.forEach { rowBadges ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowBadges.forEach { badge ->
                            val unlocked = PersonalizationCatalog.isBadgeUnlocked(badge.id, state)
                            val claimed = p.claimedBadgeIds.contains(badge.id)
                            BadgeTile(
                                badge = badge,
                                unlocked = unlocked,
                                claimed = claimed,
                                shimmerSweep = modalBadgeShimmer,
                                modifier = Modifier.weight(1f),
                                onClick = {
                                    haptics.tap()
                                    if (unlocked && !claimed) {
                                        val gained = onClaimBadgeXp(badge.id, badge.xpReward)
                                        if (gained > 0) {
                                            onShowToast("${badge.title} +$gained XP!")
                                        }
                                    } else if (unlocked) {
                                        onShowToast(String.format(strings.moreBadgeUnlockedToastFmt, badge.title))
                                    } else {
                                        onShowToast(badge.criteria)
                                    }
                                }
                            )
                        }
                        repeat(3 - rowBadges.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentStart,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colors.textSecondary.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.accentStart
                )
            )
        }
    }
}

@Composable
private fun UtilityRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable { onClick() },
        shape = RoundedCornerShape(14.dp),
        color = colors.pillBg,
        border = BorderStroke(1.dp, colors.cardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = colors.accentStart,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = subtitle,
                    color = colors.textSecondary.copy(alpha = 0.85f),
                    fontSize = 11.sp
                )
            }
            Icon(
                imageVector = Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = colors.textSecondary.copy(alpha = 0.8f),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun MiniWallpaperPreview(
    wallpaper: WallpaperSpec,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas
        val glowA = Color(wallpaper.glowAHex)
        val glowB = Color(wallpaper.glowBHex)

        drawRect(
            brush = Brush.verticalGradient(
                listOf(Color(wallpaper.topHex), Color(wallpaper.midHex), Color(wallpaper.bottomHex))
            )
        )
        when (wallpaper.motif) {
            WallpaperMotif.AURORA_PEAKS -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowA.copy(alpha = 0.5f), Color.Transparent),
                        center = Offset(w * 0.3f, h * 0.2f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.3f, h * 0.2f)
                )
                val peaks = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.72f)
                    lineTo(w * 0.32f, h * 0.48f)
                    lineTo(w * 0.6f, h * 0.7f)
                    lineTo(w * 0.85f, h * 0.42f)
                    lineTo(w, h * 0.65f)
                    lineTo(w, h)
                    close()
                }
                drawPath(peaks, color = Color.Black.copy(alpha = 0.38f))
            }
            WallpaperMotif.FROST_LIGHT -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowA.copy(alpha = 0.48f), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.22f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.25f, h * 0.22f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowB.copy(alpha = 0.40f), Color.Transparent),
                        center = Offset(w * 0.8f, h * 0.78f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.8f, h * 0.78f)
                )
            }
            WallpaperMotif.STARFIELD -> {
                for (i in 0..9) {
                    val sx = ((i * 37) % 100) / 100f * w
                    val sy = ((i * 53) % 85) / 100f * h
                    drawCircle(color = Color.White.copy(alpha = 0.65f), radius = 1.6f, center = Offset(sx, sy))
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowA.copy(alpha = 0.36f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.55f),
                        radius = w * 0.6f
                    ),
                    radius = w * 0.6f,
                    center = Offset(w * 0.5f, h * 0.55f)
                )
            }
            WallpaperMotif.SUNSET_HORIZON -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowB.copy(alpha = 0.7f), glowA.copy(alpha = 0.25f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.72f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.5f, h * 0.72f)
                )
            }
            WallpaperMotif.OCEAN_DRIFT -> {
                val wave = Path().apply {
                    moveTo(0f, h * 0.6f)
                    cubicTo(w * 0.3f, h * 0.4f, w * 0.65f, h * 0.85f, w, h * 0.55f)
                    lineTo(w, h)
                    lineTo(0f, h)
                    close()
                }
                drawPath(wave, color = glowA.copy(alpha = 0.35f))
            }
            WallpaperMotif.WINTER_FROST -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowB.copy(alpha = if (wallpaper.isLight) 0.28f else 0.45f), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.22f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.25f, h * 0.22f)
                )
                for (i in 0..8) {
                    val sx = ((i * 41 + 9) % 94) / 100f * w
                    val sy = ((i * 59 + 11) % 88) / 100f * h
                    val dotC = if (wallpaper.isLight) {
                        if (i % 3 == 0) Color(0xFFD97706) else Color(0xFF0284C7)
                    } else {
                        if (i % 3 == 0) Color(0xFFFDE68A) else Color(0xFFE0F2FE)
                    }
                    drawCircle(color = dotC.copy(alpha = if (wallpaper.isLight) 0.56f else 0.72f), radius = 1.7f, center = Offset(sx, sy))
                }
            }
            WallpaperMotif.NATURE_VALLEY -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowA.copy(alpha = 0.50f), Color.Transparent),
                        center = Offset(w * 0.52f, h * 0.28f),
                        radius = w * 0.65f
                    ),
                    radius = w * 0.65f,
                    center = Offset(w * 0.52f, h * 0.28f)
                )
                val ridge = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.68f)
                    lineTo(w * 0.30f, h * 0.50f)
                    lineTo(w * 0.62f, h * 0.66f)
                    lineTo(w * 0.88f, h * 0.48f)
                    lineTo(w, h * 0.60f)
                    lineTo(w, h)
                    close()
                }
                drawPath(ridge, color = glowB.copy(alpha = 0.42f))
            }
            WallpaperMotif.AMBIENT_WINDOW_RAIN -> {
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(w * 0.5f, 0f),
                    end = Offset(w * 0.5f, h),
                    strokeWidth = 1.4f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.24f),
                    start = Offset(0f, h * 0.45f),
                    end = Offset(w, h * 0.45f),
                    strokeWidth = 1.4f
                )
                for (i in 0..7) {
                    val rx = ((i * 23 + 9) % 92) / 100f * w
                    val ry = ((i * 31 + 11) % 72) / 100f * h
                    drawLine(
                        color = Color(0xFFBAE6FD).copy(alpha = 0.65f),
                        start = Offset(rx, ry),
                        end = Offset(rx - 4f, ry + 11f),
                        strokeWidth = 1.2f
                    )
                }
            }
            WallpaperMotif.AMBIENT_WINDOW_SKYLINE -> {
                val heights = floatArrayOf(0.28f, 0.44f, 0.34f, 0.52f, 0.38f, 0.46f)
                val bw = w / heights.size
                heights.forEachIndexed { idx, hf ->
                    val top = h * (1f - hf)
                    drawRect(
                        color = Color(0xFF020617).copy(alpha = 0.72f),
                        topLeft = Offset(idx * bw + 1f, top),
                        size = androidx.compose.ui.geometry.Size((bw - 2f).coerceAtLeast(2f), h - top)
                    )
                    if (idx % 2 == 1) {
                        drawRect(
                            color = Color(0xFFFDE68A).copy(alpha = 0.75f),
                            topLeft = Offset(idx * bw + bw * 0.38f, top + 6f),
                            size = androidx.compose.ui.geometry.Size(3f, 4f)
                        )
                    }
                }
            }
            WallpaperMotif.AMBIENT_WINDOW_SNOW -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(Color(0xFFF59E0B).copy(alpha = 0.35f), Color.Transparent),
                        center = Offset(w * 0.5f, h * 0.92f),
                        radius = w * 0.7f
                    ),
                    radius = w * 0.7f,
                    center = Offset(w * 0.5f, h * 0.92f)
                )
                drawLine(
                    color = Color(0xFFD6B48A).copy(alpha = 0.35f),
                    start = Offset(w * 0.5f, 0f),
                    end = Offset(w * 0.5f, h),
                    strokeWidth = 1.4f
                )
                for (i in 0..8) {
                    val sx = ((i * 37 + 13) % 92) / 100f * w
                    val sy = ((i * 47 + 7) % 86) / 100f * h
                    drawCircle(color = Color.White.copy(alpha = 0.78f), radius = 1.6f, center = Offset(sx, sy))
                }
            }
            WallpaperMotif.NEBULA_ORBS, WallpaperMotif.MINIMAL_GLOW -> {
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowA.copy(alpha = 0.45f), Color.Transparent),
                        center = Offset(w * 0.25f, h * 0.3f),
                        radius = w * 0.55f
                    ),
                    radius = w * 0.55f,
                    center = Offset(w * 0.25f, h * 0.3f)
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        listOf(glowB.copy(alpha = 0.38f), Color.Transparent),
                        center = Offset(w * 0.8f, h * 0.75f),
                        radius = w * 0.5f
                    ),
                    radius = w * 0.5f,
                    center = Offset(w * 0.8f, h * 0.75f)
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun EmailAuthModalSheet(
    isBusy: Boolean,
    authStatusMessage: String?,
    onSignIn: (String, String) -> Unit,
    onSignUp: (String, String, String) -> Unit,
    onForgotPassword: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    var isCreateAccount by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val displayedError = localError ?: authStatusMessage?.takeIf {
        it.contains("fail", ignoreCase = true) ||
            it.contains("invalid", ignoreCase = true) ||
            it.contains("incorrect", ignoreCase = true) ||
            it.contains("already", ignoreCase = true) ||
            it.contains("password", ignoreCase = true) ||
            it.contains("account", ignoreCase = true) ||
            it.contains("valid", ignoreCase = true) ||
            it.contains("error", ignoreCase = true)
    }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = colors.accentStart,
        unfocusedBorderColor = colors.cardBorder,
        focusedTextColor = colors.textPrimary,
        unfocusedTextColor = colors.textPrimary,
        focusedLabelColor = colors.accentStart,
        unfocusedLabelColor = colors.textSecondary,
        cursorColor = colors.accentStart
    )

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = colors.cardSurfaceElevated,
        contentColor = colors.textPrimary
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Email,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(20.dp)
                )
                Text(
                    text = strings.moreContinueEmail,
                    color = colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }

            // Mode toggle: Sign In / Create Account
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(colors.pillBg)
                    .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                    .padding(3.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(false to strings.authSignInTab, true to strings.authCreateTab).forEach { (createMode, label) ->
                    val active = isCreateAccount == createMode
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(11.dp))
                            .background(
                                if (active) {
                                    Brush.horizontalGradient(listOf(colors.accentStart, colors.accentEnd))
                                } else {
                                    Brush.horizontalGradient(listOf(Color.Transparent, Color.Transparent))
                                }
                            )
                            .clickable {
                                haptics.tick()
                                isCreateAccount = createMode
                                localError = null
                            }
                            .padding(vertical = 9.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = label,
                            color = if (active) Color.White else colors.textSecondary,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1
                        )
                    }
                }
            }

            if (isCreateAccount) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        localError = null
                    },
                    label = { Text(strings.authNameLabel) },
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = colors.accentStart) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    colors = fieldColors,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            OutlinedTextField(
                value = email,
                onValueChange = {
                    email = it
                    localError = null
                },
                label = { Text(strings.authEmailLabel) },
                leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null, tint = colors.accentStart) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = password,
                onValueChange = {
                    password = it
                    localError = null
                },
                label = { Text(strings.authPasswordLabel) },
                leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null, tint = colors.accentStart) },
                trailingIcon = {
                    Icon(
                        imageVector = if (showPassword) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = null,
                        tint = colors.textSecondary,
                        modifier = Modifier.clickable {
                            haptics.tick()
                            showPassword = !showPassword
                        }
                    )
                },
                visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                shape = RoundedCornerShape(14.dp),
                colors = fieldColors,
                modifier = Modifier.fillMaxWidth()
            )

            if (!displayedError.isNullOrBlank()) {
                Text(
                    text = displayedError,
                    color = colors.danger,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }

            if (!isCreateAccount) {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                    Text(
                        text = strings.authForgotPassword,
                        color = colors.accentStart,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                haptics.tick()
                                val cleanEmail = email.trim()
                                if (cleanEmail.isEmpty() || !cleanEmail.contains("@")) {
                                    localError = "Enter your email address first to reset your password."
                                } else {
                                    localError = null
                                    onForgotPassword(cleanEmail)
                                }
                            }
                            .padding(horizontal = 6.dp, vertical = 4.dp)
                    )
                }
            }

            GradientPillButton(
                onClick = {
                    haptics.confirm()
                    val cleanEmail = email.trim()
                    when {
                        isCreateAccount && name.trim().isEmpty() ->
                            localError = "Please enter your name."
                        cleanEmail.isEmpty() || !cleanEmail.contains("@") ->
                            localError = "Please enter a valid email address."
                        password.length < 6 ->
                            localError = "Password must be at least 6 characters."
                        isCreateAccount -> {
                            localError = null
                            onSignUp(name.trim(), cleanEmail, password)
                        }
                        else -> {
                            localError = null
                            onSignIn(cleanEmail, password)
                        }
                    }
                },
                enabled = !isBusy,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (isBusy) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                    text = if (isCreateAccount) strings.authCreateTab else strings.authSignInTab,
                    color = Color.White,
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}
