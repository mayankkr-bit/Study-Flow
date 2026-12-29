package com.mayank.studyflow.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessibilityNew
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.mayank.studyflow.PermissionsHelper
import com.mayank.studyflow.data.BlockerSettings
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.InstalledAppItem
import com.mayank.studyflow.data.ScreenTimeSummary
import com.mayank.studyflow.data.ShortsBlockMode
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/**
 * Full-page Regain-style Focus Blocker with 4 clean, customizable divisions:
 *  A) Quick Focus Block List (launcher-visible installed apps, NO QUERY_ALL_PACKAGES)
 *  B) Reels & Shorts Blocker (individual toggles + Focus Only vs Always)
 *  C) Daily App Timer Limits (live UsageStatsManager progress + auto-block)
 *  D) Blocking Mode: Normal (5s mindful pause) vs Strict Mode (locked against cheating)
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BlockerScreen(
    visible: Boolean,
    wallpaperId: String,
    isStrictFocusRunning: Boolean,
    studyFlowTodayMinutes: Int = 0,
    embeddedInTab: Boolean = false,
    onOpenPermissionsHub: () -> Unit,
    onEnableFocusBlocker: () -> Unit = {},
    onClose: () -> Unit
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) +
            slideInVertically(initialOffsetY = { it / 10 }),
        exit = fadeOut(spring(stiffness = Spring.StiffnessMedium)) +
            slideOutVertically(targetOffsetY = { it / 12 })
    ) {
        val context = LocalContext.current
        val lifecycleOwner = LocalLifecycleOwner.current
        val colors = StudyFlowTheme.colors
        val strings = LocalAppStrings.current
        val haptics = LocalHapticsHelper.current

        var activeSubTab by remember { mutableIntStateOf(0) } // 0=Apps, 1=Schedules, 2=Screen Time
        var permStatus by remember { mutableStateOf(PermissionsHelper.snapshot(context)) }
        var settings by remember { mutableStateOf(BlockerStore.load(context)) }
        var installedApps by remember { mutableStateOf<List<InstalledAppItem>>(emptyList()) }
        var screenTimeSummary by remember { mutableStateOf(ScreenTimeSummary()) }
        var loadingApps by remember { mutableStateOf(true) }
        var searchQuery by remember { mutableStateOf("") }
        var showAllApps by remember { mutableStateOf(false) }
        var earnedMinutesBank by remember { mutableIntStateOf(BlockerStore.getEarnedMinutesBank(context)) }

        var disclosureOpen by remember { mutableStateOf(false) }
        var blockerSetupOpen by remember { mutableStateOf(false) }
        var pendingMindfulAction by remember { mutableStateOf<(() -> Unit)?>(null) }
        var pendingMindfulTitle by remember { mutableStateOf("") }
        var customLimitTargetPkg by remember { mutableStateOf<String?>(null) }
        var customLimitInput by remember { mutableStateOf("30") }

        val lockedByStrict = isStrictFocusRunning
        val limitsLocked = isStrictFocusRunning || settings.strictLockLimits

        fun persistSettings(next: BlockerSettings) {
            settings = next
            BlockerStore.save(context, next)
        }

        fun requestNormalOrDirect(label: String, action: () -> Unit) {
            if (lockedByStrict) return
            pendingMindfulTitle = label
            pendingMindfulAction = action
        }

        LaunchedEffect(visible, activeSubTab, permStatus.usageAccess) {
            if (visible) {
                loadingApps = true
                settings = BlockerStore.load(context)
                permStatus = PermissionsHelper.snapshot(context)
                earnedMinutesBank = BlockerStore.getEarnedMinutesBank(context)
                if (activeSubTab == 2 && permStatus.usageAccess) {
                    screenTimeSummary = withContext(Dispatchers.IO) {
                        BlockerStore.getTodayScreenTimeSummary(context, maxTopApps = 6)
                    }
                }
                if (installedApps.isEmpty() || activeSubTab == 0) {
                    installedApps = withContext(Dispatchers.IO) {
                        BlockerStore.loadLaunchableApps(context)
                    }
                }
                loadingApps = false
            }
        }

        var batteryUnrestricted by remember {
            mutableStateOf(PermissionsHelper.isIgnoringBatteryOptimizations(context))
        }

        DisposableEffect(lifecycleOwner, context) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    permStatus = PermissionsHelper.snapshot(context)
                    batteryUnrestricted = PermissionsHelper.isIgnoringBatteryOptimizations(context)
                    earnedMinutesBank = BlockerStore.getEarnedMinutesBank(context)
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        val filteredApps = remember(installedApps, searchQuery, settings.blockedPackages, showAllApps) {
            val q = searchQuery.trim().lowercase()
            val matches = if (q.isEmpty()) {
                installedApps.sortedWith(
                    compareByDescending<InstalledAppItem> { settings.blockedPackages.contains(it.packageName) }
                        .thenByDescending { it.usedMinutesToday }
                        .thenBy { it.label.lowercase() }
                )
            } else {
                installedApps.filter {
                    it.label.lowercase().contains(q) || it.packageName.lowercase().contains(q)
                }
            }
            if (q.isNotEmpty() || showAllApps) matches else matches.take(12)
        }

        val insets = WindowInsets.safeDrawing.asPaddingValues()

        Box(modifier = Modifier.fillMaxSize()) {
            if (!embeddedInTab) {
                AuroraBackdrop(wallpaperId = wallpaperId)
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .then(if (embeddedInTab) Modifier else Modifier.padding(insets))
            ) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val shieldActive = settings.activeRuleCount > 0
                        val pulseScale = if (LocalAnimationsActive.current && shieldActive) {
                            val shieldPulse = androidx.compose.animation.core.rememberInfiniteTransition(label = "shieldPulse")
                            shieldPulse.animateFloat(
                                initialValue = 1f,
                                targetValue = 1.08f,
                                animationSpec = androidx.compose.animation.core.infiniteRepeatable(
                                    animation = androidx.compose.animation.core.tween(1600),
                                    repeatMode = androidx.compose.animation.core.RepeatMode.Reverse
                                ),
                                label = "shieldScale"
                            ).value
                        } else {
                            1f
                        }
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .graphicsLayer {
                                    scaleX = pulseScale
                                    scaleY = pulseScale
                                }
                                .clip(RoundedCornerShape(12.dp))
                                .background(if (shieldActive) colors.accentStart.copy(alpha = 0.16f) else colors.textPrimary.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = if (shieldActive) colors.accentStart else colors.textMuted,
                                modifier = Modifier.size(21.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = strings.blockerTitle,
                                color = colors.textPrimary,
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                softWrap = false
                            )
                            Text(
                                text = if (shieldActive) "${strings.blockerShieldActive} · ${settings.activeRuleCount}" else strings.blockerShieldPaused,
                                color = if (shieldActive) colors.accentStart else colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        TextButton(onClick = {
                            haptics.tap()
                            onOpenPermissionsHub()
                        }) {
                            Text(
                                text = "${permStatus.enabledCount}/4",
                                color = colors.accentStart,
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        if (!embeddedInTab) {
                            Surface(
                                shape = CircleShape,
                                color = colors.cardSurfaceElevated,
                                modifier = Modifier
                                    .size(38.dp)
                                    .border(1.dp, colors.cardBorder, CircleShape)
                                    .clickable {
                                        haptics.tap()
                                        onClose()
                                    }
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Close,
                                        contentDescription = strings.commonDone,
                                        tint = colors.textPrimary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Hero "Time Reclaimed" proof card
                val (blockedToday, savedMinToday) = remember(visible, settings.activeRuleCount) {
                    BlockerStore.getTodayBlockStats(context)
                }
                val savedH = savedMinToday / 60
                val savedM = savedMinToday % 60
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = colors.cardSurface,
                    border = BorderStroke(1.dp, if (settings.activeRuleCount > 0) colors.accentStart.copy(alpha = 0.28f) else colors.cardBorder),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.blockerTimeReclaimedTitle,
                                color = colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1
                            )
                            Text(
                                text = if (savedH > 0) "${savedH}h ${savedM}m" else "${savedM}m",
                                color = colors.textPrimary,
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.End,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF0EA5E9).copy(alpha = if (colors.isDark) 0.18f else 0.12f),
                                border = BorderStroke(1.dp, Color(0xFF0EA5E9).copy(alpha = 0.36f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.HourglassBottom,
                                        contentDescription = null,
                                        tint = Color(0xFF0EA5E9),
                                        modifier = Modifier.size(12.dp)
                                    )
                                    Text(
                                        text = "${earnedMinutesBank}m banked",
                                        color = if (colors.isDark) Color(0xFF7DD3FC) else Color(0xFF0369A1),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                            Text(
                                text = String.format(strings.blockerTimeReclaimedSubFmt, blockedToday),
                                color = colors.accentStart,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (!batteryUnrestricted) {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFFF59E0B).copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                            .padding(bottom = 10.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .clickable {
                                haptics.tap()
                                PermissionsHelper.openBatteryOptimizationSettings(context)
                            }
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Shield,
                                contentDescription = null,
                                tint = Color(0xFFF59E0B),
                                modifier = Modifier.size(18.dp)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Keep Timer & Blocker Alive",
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "Exclude from battery optimization so Vivo, Xiaomi, Realme & Samsung don't stop it.",
                                    color = colors.textSecondary,
                                    fontSize = 11.sp,
                                    lineHeight = 14.5.sp
                                )
                            }
                            Text(
                                text = "Allow",
                                color = Color(0xFFF59E0B),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1
                            )
                        }
                    }
                }

                // 3-tab switcher: Apps | Schedules | Screen Time
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp)
                        .padding(bottom = 10.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.pillBg)
                        .padding(3.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    val subTabs = listOf(
                        0 to strings.blockerTabApps,
                        1 to strings.blockerTabSchedules,
                        2 to strings.blockerTabScreenTime
                    )
                    subTabs.forEach { (idx, label) ->
                        val selected = activeSubTab == idx
                        Surface(
                            shape = RoundedCornerShape(11.dp),
                            color = if (selected) colors.cardSurfaceElevated else Color.Transparent,
                            border = if (selected) BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.35f)) else null,
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(11.dp))
                                .clickable {
                                    haptics.tap()
                                    activeSubTab = idx
                                }
                        ) {
                            Text(
                                text = label,
                                color = if (selected) colors.accentStart else colors.textSecondary,
                                fontSize = 11.5.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                            )
                        }
                    }
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    if (activeSubTab == 1) {
                        BlockerSchedulesTab(
                            settings = settings,
                            lockedByStrict = lockedByStrict,
                            onUpdateSettings = { persistSettings(it) },
                            onRequestProtectedChange = { label, act -> requestNormalOrDirect(label, act) }
                        )
                    } else if (activeSubTab == 2) {
                        BlockerScreenTimeTab(
                            hasUsageAccess = permStatus.usageAccess,
                            summary = screenTimeSummary,
                            studyFlowTodayMinutes = studyFlowTodayMinutes,
                            onOpenUsageAccessSettings = { PermissionsHelper.openUsageAccessSettings(context) },
                            iconMapper = ::drawableToImageBitmap
                        )
                    } else {
                    // Strict Mode Lock Banner
                    if (lockedByStrict) {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = null,
                                    tint = Color(0xFFE11D48),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = strings.blockerStrictLockedBanner,
                                    color = Color(0xFFE11D48),
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    // Unified Distraction Lock Setup banner (Accessibility + Overlay + Battery in one card)
                    val readyPermCount = listOf(permStatus.accessibility, permStatus.overlay, batteryUnrestricted).count { it }
                    if (!permStatus.accessibility || !permStatus.overlay) {
                        GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.AccessibilityNew,
                                        contentDescription = null,
                                        tint = Color(0xFF10B981),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text(
                                            text = "Enable Distraction Lock ($readyPermCount/3)",
                                            color = colors.textPrimary,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (!permStatus.accessibility) {
                                                "Complete quick setup so StudyFlow can block apps & Reels."
                                            } else {
                                                "Turn on Overlay for instant distraction blocking."
                                            },
                                            color = colors.textSecondary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.width(8.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFF10B981),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tap()
                                            blockerSetupOpen = true
                                        }
                                ) {
                                    Text(
                                        text = "Set Up",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                        }
                    }

                    // DIVISION A: Quick Focus Block List (Installed Apps)
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.Shield,
                                tint = Color(0xFFE11D48),
                                title = strings.blockerDivAppsTitle,
                                subtitle = strings.blockerDivAppsSub
                            )

                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = {
                                    Text(strings.blockerSearchHint, fontSize = 13.sp)
                                },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, contentDescription = null, modifier = Modifier.size(18.dp))
                                },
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

                            // Popular Quick-Chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                BlockerStore.POPULAR_APP_CHIPS.forEach { (chipLabel, matchTokens) ->
                                    val matchingPkgs = remember(installedApps, matchTokens) {
                                        installedApps.filter { app ->
                                            val pLow = app.packageName.lowercase()
                                            val lLow = app.label.lowercase()
                                            matchTokens.any { tok -> pLow.contains(tok) || lLow.contains(tok) }
                                        }.map { it.packageName }
                                    }
                                    val allSelected = matchingPkgs.isNotEmpty() &&
                                        matchingPkgs.all { settings.blockedPackages.contains(it) }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = if (allSelected) colors.accentStart else colors.cardSurfaceElevated,
                                        modifier = Modifier
                                            .border(
                                                1.dp,
                                                if (allSelected) colors.accentStart else colors.cardBorder,
                                                RoundedCornerShape(50)
                                            )
                                            .clip(RoundedCornerShape(50))
                                            .clickable(enabled = !lockedByStrict) {
                                                haptics.tap()
                                                if (matchingPkgs.isEmpty()) {
                                                    searchQuery = chipLabel
                                                } else if (allSelected) {
                                                    requestNormalOrDirect(chipLabel) {
                                                        persistSettings(
                                                            settings.copy(
                                                                blockedPackages = settings.blockedPackages - matchingPkgs.toSet()
                                                            )
                                                        )
                                                    }
                                                } else {
                                                    persistSettings(
                                                        settings.copy(
                                                            blockedPackages = settings.blockedPackages + matchingPkgs
                                                        )
                                                    )
                                                }
                                            }
                                    ) {
                                        Text(
                                            text = chipLabel,
                                            color = if (allSelected) Color.White else colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }

                            if (loadingApps) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 18.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(24.dp),
                                        color = colors.accentStart,
                                        strokeWidth = 2.5.dp
                                    )
                                }
                            } else if (filteredApps.isEmpty()) {
                                Text(
                                    text = strings.blockerNoAppsFound,
                                    color = colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    modifier = Modifier.padding(vertical = 10.dp)
                                )
                            } else {
                                filteredApps.forEach { app ->
                                    val isBlocked = settings.blockedPackages.contains(app.packageName)
                                    AppToggleRow(
                                        app = app,
                                        checked = isBlocked,
                                        locked = lockedByStrict && isBlocked,
                                        onToggle = { enable ->
                                            haptics.tap()
                                            if (enable) {
                                                if (!permStatus.accessibility) {
                                                    disclosureOpen = true
                                                }
                                                persistSettings(
                                                    settings.copy(blockedPackages = settings.blockedPackages + app.packageName)
                                                )
                                            } else {
                                                requestNormalOrDirect(app.label) {
                                                    persistSettings(
                                                        settings.copy(blockedPackages = settings.blockedPackages - app.packageName)
                                                    )
                                                }
                                            }
                                        }
                                    )
                                }

                                if (searchQuery.isBlank() && installedApps.size > 12) {
                                    TextButton(
                                        onClick = { showAllApps = !showAllApps },
                                        modifier = Modifier.align(Alignment.CenterHorizontally)
                                    ) {
                                        Text(
                                            text = if (showAllApps) strings.blockerShowLess else strings.blockerShowAllFmt.format(installedApps.size),
                                            color = colors.accentStart,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // DIVISION B: Reels & Shorts Blocker (4 Individual Toggles + Mode)
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.PlayCircle,
                                tint = Color(0xFF8B5CF6),
                                title = strings.blockerDivShortsTitle,
                                subtitle = strings.blockerDivShortsSub
                            )

                            // Mode selector: Block During Focus Only vs Block Always
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val focusOnly = settings.shortsBlockMode == ShortsBlockMode.FOCUS_ONLY
                                ModePillButton(
                                    label = strings.blockerModeFocusOnly,
                                    selected = focusOnly,
                                    enabled = !lockedByStrict,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.tap()
                                        persistSettings(settings.copy(shortsBlockMode = ShortsBlockMode.FOCUS_ONLY))
                                    }
                                )
                                ModePillButton(
                                    label = strings.blockerModeAlways,
                                    selected = !focusOnly,
                                    enabled = !lockedByStrict,
                                    modifier = Modifier.weight(1f),
                                    onClick = {
                                        haptics.tap()
                                        persistSettings(settings.copy(shortsBlockMode = ShortsBlockMode.ALWAYS))
                                    }
                                )
                            }

                            ShortFeedSwitchRow(
                                title = "YouTube Shorts",
                                checked = settings.blockYouTubeShorts,
                                locked = lockedByStrict && settings.blockYouTubeShorts,
                                onCheckedChange = { enable ->
                                    haptics.tap()
                                    if (enable) {
                                        if (!permStatus.accessibility) disclosureOpen = true
                                        persistSettings(settings.copy(blockYouTubeShorts = true))
                                    } else {
                                        requestNormalOrDirect("YouTube Shorts") {
                                            persistSettings(settings.copy(blockYouTubeShorts = false))
                                        }
                                    }
                                }
                            )
                            ShortFeedSwitchRow(
                                title = "Instagram Reels",
                                checked = settings.blockInstagramReels,
                                locked = lockedByStrict && settings.blockInstagramReels,
                                onCheckedChange = { enable ->
                                    haptics.tap()
                                    if (enable) {
                                        if (!permStatus.accessibility) disclosureOpen = true
                                        persistSettings(settings.copy(blockInstagramReels = true))
                                    } else {
                                        requestNormalOrDirect("Instagram Reels") {
                                            persistSettings(settings.copy(blockInstagramReels = false))
                                        }
                                    }
                                }
                            )
                            ShortFeedSwitchRow(
                                title = "Facebook Reels",
                                checked = settings.blockFacebookReels,
                                locked = lockedByStrict && settings.blockFacebookReels,
                                onCheckedChange = { enable ->
                                    haptics.tap()
                                    if (enable) {
                                        if (!permStatus.accessibility) disclosureOpen = true
                                        persistSettings(settings.copy(blockFacebookReels = true))
                                    } else {
                                        requestNormalOrDirect("Facebook Reels") {
                                            persistSettings(settings.copy(blockFacebookReels = false))
                                        }
                                    }
                                }
                            )
                            ShortFeedSwitchRow(
                                title = "Snapchat Spotlight",
                                checked = settings.blockSnapchatSpotlight,
                                locked = lockedByStrict && settings.blockSnapchatSpotlight,
                                onCheckedChange = { enable ->
                                    haptics.tap()
                                    if (enable) {
                                        if (!permStatus.accessibility) disclosureOpen = true
                                        persistSettings(settings.copy(blockSnapchatSpotlight = true))
                                    } else {
                                        requestNormalOrDirect("Snapchat Spotlight") {
                                            persistSettings(settings.copy(blockSnapchatSpotlight = false))
                                        }
                                    }
                                }
                            )
                        }
                    }

                    // DIVISION C: Daily App Timer Limits (UsageStatsManager)
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.Timer,
                                tint = Color(0xFF0EA5E9),
                                title = strings.blockerDivLimitsTitle,
                                subtitle = strings.blockerDivLimitsSub
                            )

                            if (!permStatus.usageAccess) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFF0EA5E9).copy(alpha = 0.10f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.BarChart,
                                            contentDescription = null,
                                            tint = Color(0xFF0EA5E9),
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = strings.blockerUsageNeededHint,
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            lineHeight = 15.sp
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    TextButton(onClick = {
                                        haptics.tap()
                                        PermissionsHelper.openUsageAccessSettings(context)
                                    }) {
                                        Text(
                                            text = strings.permOpenSettingsBtn,
                                            color = Color(0xFF0EA5E9),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            // Active daily limits list
                            settings.dailyLimitsMinutes.entries.sortedBy { it.key }.forEach { (pkg, limitMins) ->
                                val matchedApp = installedApps.firstOrNull { it.packageName == pkg }
                                val appLabel = matchedApp?.label ?: BlockerStore.getAppLabel(context, pkg)
                                val usedMins = matchedApp?.usedMinutesToday ?: 0
                                val progress = (usedMins.toFloat() / limitMins.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
                                val exceeded = usedMins >= limitMins

                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (colors.isDark) Color.White.copy(alpha = 0.05f)
                                            else Color(0xFFF8FAFC)
                                        )
                                        .border(1.dp, colors.cardBorder, RoundedCornerShape(14.dp))
                                        .padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = appLabel,
                                                color = colors.textPrimary,
                                                fontSize = 13.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = "${usedMins}m / ${limitMins}m ${strings.blockerUsedTodaySuffix}",
                                                color = if (exceeded) Color(0xFFE11D48) else colors.textSecondary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                        if (limitsLocked) {
                                            Icon(
                                                imageVector = Icons.Rounded.Lock,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier.size(16.dp)
                                            )
                                        } else {
                                            Icon(
                                                imageVector = Icons.Rounded.DeleteOutline,
                                                contentDescription = null,
                                                tint = colors.textSecondary,
                                                modifier = Modifier
                                                    .size(20.dp)
                                                    .clickable {
                                                        haptics.tap()
                                                        requestNormalOrDirect(appLabel) {
                                                            persistSettings(
                                                                settings.copy(dailyLimitsMinutes = settings.dailyLimitsMinutes - pkg)
                                                            )
                                                        }
                                                    }
                                            )
                                        }
                                    }

                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50)),
                                        color = if (exceeded) Color(0xFFE11D48) else Color(0xFF0EA5E9),
                                        trackColor = colors.cardBorder.copy(alpha = 0.5f)
                                    )

                                    if (!limitsLocked) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            listOf(15, 30, 45, 60).forEach { preset ->
                                                Surface(
                                                    shape = RoundedCornerShape(50),
                                                    color = if (limitMins == preset) Color(0xFF0EA5E9) else colors.cardSurfaceElevated,
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(50))
                                                        .clickable {
                                                            haptics.tap()
                                                            val nextMap = settings.dailyLimitsMinutes.toMutableMap().apply {
                                                                put(pkg, preset)
                                                            }
                                                            if (preset > limitMins) {
                                                                requestNormalOrDirect(appLabel) {
                                                                    persistSettings(settings.copy(dailyLimitsMinutes = nextMap))
                                                                }
                                                            } else {
                                                                persistSettings(settings.copy(dailyLimitsMinutes = nextMap))
                                                            }
                                                        }
                                                ) {
                                                    Text(
                                                        text = "${preset}m",
                                                        color = if (limitMins == preset) Color.White else colors.textPrimary,
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                    )
                                                }
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(50),
                                                color = colors.cardSurfaceElevated,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .clickable {
                                                        haptics.tap()
                                                        customLimitInput = limitMins.toString()
                                                        customLimitTargetPkg = pkg
                                                    }
                                            ) {
                                                Text(
                                                    text = strings.blockerCustomBtn,
                                                    color = colors.accentStart,
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Quick add limit from top apps not yet limited
                            val addCandidates = remember(installedApps, settings.dailyLimitsMinutes) {
                                installedApps
                                    .filter { !settings.dailyLimitsMinutes.containsKey(it.packageName) }
                                    .sortedByDescending { it.usedMinutesToday }
                                    .take(5)
                            }
                            if (addCandidates.isNotEmpty()) {
                                Text(
                                    text = strings.blockerAddLimitHeading,
                                    color = colors.textSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    addCandidates.forEach { app ->
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.cardSurfaceElevated,
                                            modifier = Modifier
                                                .border(1.dp, colors.cardBorder, RoundedCornerShape(50))
                                                .clip(RoundedCornerShape(50))
                                                .clickable {
                                                    haptics.tap()
                                                    customLimitInput = "30"
                                                    customLimitTargetPkg = app.packageName
                                                }
                                        ) {
                                            Text(
                                                text = "+ ${app.label}",
                                                color = colors.textPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // DIVISION D: Blocking Mode — Normal vs Strict Mode
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.Security,
                                tint = Color(0xFF10B981),
                                title = strings.blockerDivModeTitle,
                                subtitle = strings.blockerDivModeSub
                            )

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                ModeInfoCard(
                                    icon = Icons.Rounded.CheckCircle,
                                    tint = Color(0xFF0EA5E9),
                                    title = strings.blockerNormalModeTitle,
                                    body = strings.blockerNormalModeBody,
                                    active = !lockedByStrict && !settings.strictLockLimits,
                                    modifier = Modifier.weight(1f)
                                )
                                ModeInfoCard(
                                    icon = Icons.Rounded.Lock,
                                    tint = Color(0xFFE11D48),
                                    title = strings.blockerStrictModeTitle,
                                    body = strings.blockerStrictModeBody,
                                    active = lockedByStrict || settings.strictLockLimits,
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.blockerStrictLockLimitsTitle,
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.blockerStrictLockLimitsSub,
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Switch(
                                    checked = settings.strictLockLimits,
                                    enabled = !lockedByStrict,
                                    onCheckedChange = { enable ->
                                        haptics.tap()
                                        if (enable) {
                                            persistSettings(settings.copy(strictLockLimits = true))
                                        } else {
                                            requestNormalOrDirect(strings.blockerStrictLockLimitsTitle) {
                                                persistSettings(settings.copy(strictLockLimits = false))
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFFE11D48)
                                    )
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.unlockPhraseToggleTitle,
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = strings.unlockPhraseToggleSub,
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Switch(
                                    checked = settings.unlockPhraseEnabled,
                                    enabled = !lockedByStrict,
                                    onCheckedChange = { enable ->
                                        haptics.tap()
                                        if (enable) {
                                            persistSettings(settings.copy(unlockPhraseEnabled = true))
                                        } else {
                                            requestNormalOrDirect(strings.unlockPhraseToggleTitle) {
                                                persistSettings(settings.copy(unlockPhraseEnabled = false))
                                            }
                                        }
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = colors.accentStart
                                    )
                                )
                            }
                        }
                    }
                    // DIVISION E: Calm Friction & Unlock With Focus Economy
                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.SelfImprovement,
                                tint = Color(0xFF10B981),
                                title = "Calm Friction",
                                subtitle = "Show a 3-second frosted breath screen before distracting apps open."
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "3s Mindful Breathing Overlay",
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "Earn +10 XP every time you choose Close App instead.",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Switch(
                                    checked = settings.calmFrictionEnabled,
                                    enabled = !lockedByStrict,
                                    onCheckedChange = { enable ->
                                        haptics.tap()
                                        persistSettings(settings.copy(calmFrictionEnabled = enable))
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF10B981)
                                    )
                                )
                            }
                        }
                    }

                    GlassCard(modifier = Modifier.fillMaxWidth(), contentPadding = PaddingValues(16.dp)) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SectionHeaderRow(
                                icon = Icons.Rounded.HourglassBottom,
                                tint = Color(0xFF0EA5E9),
                                title = "Unlock With Focus",
                                subtitle = "Earn distraction minutes from focused study. Apps re-lock automatically at 0m."
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "Earned Screen Time Bank",
                                        color = colors.textPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = "${earnedMinutesBank}m available · ${settings.earnFocusRatioMinutes}m focus = ${settings.earnRewardRatioMinutes}m reward",
                                        color = colors.textSecondary,
                                        fontSize = 11.5.sp
                                    )
                                }
                                Switch(
                                    checked = settings.earnScreenTimeEnabled,
                                    enabled = !lockedByStrict,
                                    onCheckedChange = { enable ->
                                        haptics.tap()
                                        persistSettings(settings.copy(earnScreenTimeEnabled = enable))
                                    },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = Color(0xFF0EA5E9)
                                    )
                                )
                            }
                            if (settings.earnScreenTimeEnabled) {
                                val presets = listOf(15 to 5, 30 to 5, 45 to 5, 60 to 10)
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presets.forEach { (focusReq, reward) ->
                                        val selected = settings.earnFocusRatioMinutes == focusReq &&
                                            settings.earnRewardRatioMinutes == reward
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = if (selected) Color(0xFF0EA5E9) else colors.cardSurfaceElevated,
                                            border = BorderStroke(
                                                1.dp,
                                                if (selected) Color(0xFF0EA5E9) else colors.cardBorder
                                            ),
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(50))
                                                .clickable(enabled = !lockedByStrict) {
                                                    haptics.tap()
                                                    persistSettings(
                                                        settings.copy(
                                                            earnFocusRatioMinutes = focusReq,
                                                            earnRewardRatioMinutes = reward
                                                        )
                                                    )
                                                }
                                        ) {
                                            Text(
                                                text = "${focusReq}m -> ${reward}m",
                                                color = if (selected) Color.White else colors.textPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    } // end activeSubTab == 0

                    Spacer(modifier = Modifier.height(if (embeddedInTab) 108.dp else 22.dp))
                }
            }

            if (blockerSetupOpen) {
                DistractionLockSetupDialog(
                    accessibilityGranted = permStatus.accessibility,
                    overlayGranted = permStatus.overlay,
                    batteryUnrestricted = batteryUnrestricted,
                    onRequestAccessibility = {
                        haptics.tap()
                        disclosureOpen = true
                    },
                    onRequestOverlay = {
                        haptics.tap()
                        PermissionsHelper.openOverlaySettings(context)
                    },
                    onRequestBattery = {
                        haptics.tap()
                        PermissionsHelper.openBatteryOptimizationSettings(context)
                    },
                    onEnableLock = {
                        haptics.tap()
                        onEnableFocusBlocker()
                        blockerSetupOpen = false
                    },
                    onDismiss = { blockerSetupOpen = false }
                )
            }

            if (disclosureOpen) {
                AccessibilityDisclosureDialog(
                    onAgreeAndOpen = {
                        disclosureOpen = false
                        PermissionsHelper.openAccessibilitySettings(context)
                    },
                    onDismiss = { disclosureOpen = false }
                )
            }

            val pendingAction = pendingMindfulAction
            if (pendingAction != null) {
                if (settings.unlockPhraseEnabled) {
                    UnlockPhraseChallengeDialog(
                        targetLabel = pendingMindfulTitle,
                        requiredPhrase = settings.unlockPhraseText,
                        onConfirm = {
                            pendingMindfulAction = null
                            pendingAction()
                        },
                        onCancel = { pendingMindfulAction = null }
                    )
                } else {
                    MindfulPauseDialog(
                        targetLabel = pendingMindfulTitle,
                        onConfirm = {
                            pendingMindfulAction = null
                            pendingAction()
                        },
                        onCancel = { pendingMindfulAction = null }
                    )
                }
            }

            val limitPkg = customLimitTargetPkg
            if (limitPkg != null) {
                val limitAppLabel = installedApps.firstOrNull { it.packageName == limitPkg }?.label
                    ?: BlockerStore.getAppLabel(context, limitPkg)
                AlertDialog(
                    onDismissRequest = { customLimitTargetPkg = null },
                    title = {
                        Text(
                            text = "${strings.blockerSetLimitTitle} · $limitAppLabel",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    },
                    text = {
                        OutlinedTextField(
                            value = customLimitInput,
                            onValueChange = { raw -> customLimitInput = raw.filter { it.isDigit() }.take(3) },
                            label = { Text(strings.blockerMinutesPerDayLabel) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    },
                    confirmButton = {
                        TextButton(onClick = {
                            val mins = customLimitInput.toIntOrNull()?.coerceIn(1, 720)
                            if (mins != null) {
                                val nextMap = settings.dailyLimitsMinutes.toMutableMap().apply {
                                    put(limitPkg, mins)
                                }
                                persistSettings(settings.copy(dailyLimitsMinutes = nextMap))
                            }
                            customLimitTargetPkg = null
                        }) {
                            Text(strings.commonDone, color = colors.accentStart, fontWeight = FontWeight.Bold)
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { customLimitTargetPkg = null }) {
                            Text(strings.commonCancel)
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SectionHeaderRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    subtitle: String
) {
    val colors = StudyFlowTheme.colors
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(tint.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        }
        Spacer(modifier = Modifier.width(10.dp))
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
                fontSize = 11.5.sp,
                lineHeight = 15.sp
            )
        }
    }
}

@Composable
private fun AppToggleRow(
    app: InstalledAppItem,
    checked: Boolean,
    locked: Boolean,
    onToggle: (Boolean) -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val iconBitmap = remember(app.packageName) { drawableToImageBitmap(app.icon) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (iconBitmap != null) {
            Image(
                bitmap = iconBitmap,
                contentDescription = app.label,
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
            )
        } else {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(colors.cardSurfaceElevated),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Shield, contentDescription = null, tint = colors.textSecondary, modifier = Modifier.size(16.dp))
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = app.label,
                color = colors.textPrimary,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (app.usedMinutesToday > 0) {
                Text(
                    text = "${app.usedMinutesToday}m ${strings.screenTimeTodayShort}",
                    color = colors.textSecondary,
                    fontSize = 11.sp
                )
            }
        }
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0xFFE11D48),
                modifier = Modifier.size(18.dp)
            )
        } else {
            Switch(
                checked = checked,
                onCheckedChange = onToggle,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = colors.accentStart
                )
            )
        }
    }
}

@Composable
private fun ShortFeedSwitchRow(
    title: String,
    checked: Boolean,
    locked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = StudyFlowTheme.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(
            text = title,
            color = colors.textPrimary,
            fontSize = 13.5.sp,
            fontWeight = FontWeight.SemiBold
        )
        if (locked) {
            Icon(
                imageVector = Icons.Rounded.Lock,
                contentDescription = null,
                tint = Color(0xFFE11D48),
                modifier = Modifier.size(18.dp)
            )
        } else {
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange,
                colors = SwitchDefaults.colors(
                    checkedThumbColor = Color.White,
                    checkedTrackColor = Color(0xFF8B5CF6)
                )
            )
        }
    }
}

@Composable
private fun ModePillButton(
    label: String,
    selected: Boolean,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        shape = RoundedCornerShape(50),
        color = if (selected) Color(0xFF8B5CF6) else colors.cardSurfaceElevated,
        modifier = modifier
            .border(
                1.dp,
                if (selected) Color(0xFF8B5CF6) else colors.cardBorder,
                RoundedCornerShape(50)
            )
            .clip(RoundedCornerShape(50))
            .clickable(enabled = enabled) { onClick() }
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp)
        ) {
            Text(
                text = label,
                color = if (selected) Color.White else colors.textPrimary,
                fontSize = 11.5.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ModeInfoCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    tint: Color,
    title: String,
    body: String,
    active: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (active) tint.copy(alpha = 0.10f)
                else if (colors.isDark) Color.White.copy(alpha = 0.04f)
                else Color(0xFFF8FAFC)
            )
            .border(1.dp, if (active) tint.copy(alpha = 0.45f) else colors.cardBorder, RoundedCornerShape(14.dp))
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = tint, modifier = Modifier.size(18.dp))
        Text(text = title, color = colors.textPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        Text(text = body, color = colors.textSecondary, fontSize = 11.sp, lineHeight = 14.5.sp)
    }
}

@Composable
private fun MindfulPauseDialog(
    targetLabel: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    var secondsLeft by remember { mutableIntStateOf(5) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1_000L)
            secondsLeft--
        }
    }

    Dialog(onDismissRequest = onCancel) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(22.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Timer,
                    contentDescription = null,
                    tint = colors.accentStart,
                    modifier = Modifier.size(28.dp)
                )
                Text(
                    text = strings.blockerMindfulTitle,
                    color = colors.textPrimary,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Bold,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = strings.blockerMindfulBodyFmt.format(targetLabel),
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    lineHeight = 18.sp,
                    textAlign = TextAlign.Center
                )
                Spacer(modifier = Modifier.height(4.dp))
                GradientPillButton(
                    onClick = { if (secondsLeft == 0) onConfirm() },
                    enabled = secondsLeft == 0,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = if (secondsLeft > 0) {
                            strings.blockerMindfulWaitFmt.format(secondsLeft)
                        } else {
                            strings.blockerMindfulConfirmBtn
                        },
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                TextButton(onClick = onCancel) {
                    Text(strings.commonCancel, color = colors.textSecondary, fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
private fun DistractionLockSetupDialog(
    accessibilityGranted: Boolean,
    overlayGranted: Boolean,
    batteryUnrestricted: Boolean,
    onRequestAccessibility: () -> Unit,
    onRequestOverlay: () -> Unit,
    onRequestBattery: () -> Unit,
    onEnableLock: () -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    Dialog(onDismissRequest = onDismiss) {
        GlassCard(
            modifier = Modifier.fillMaxWidth(),
            elevated = true,
            contentPadding = PaddingValues(20.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF10B981).copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Security,
                            contentDescription = null,
                            tint = Color(0xFF10B981),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Enable Distraction Lock",
                            color = colors.textPrimary,
                            fontSize = 17.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                        Text(
                            text = "Complete these quick steps so blocking works reliably:",
                            color = colors.textSecondary,
                            fontSize = 11.5.sp,
                            lineHeight = 15.sp
                        )
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    BlockerPermChecklistRow(
                        title = "1. App & Reels Detection (Accessibility)",
                        description = "Opens Settings — turn ON StudyFlow.",
                        granted = accessibilityGranted,
                        onTurnOn = onRequestAccessibility
                    )
                    BlockerPermChecklistRow(
                        title = "2. Focus Screen Overlay",
                        description = "Blocks distracting apps the instant they open.",
                        granted = overlayGranted,
                        onTurnOn = onRequestOverlay
                    )
                    BlockerPermChecklistRow(
                        title = "3. Background Running (Battery)",
                        description = "Stops Android from killing the blocker mid-session.",
                        granted = batteryUnrestricted,
                        onTurnOn = onRequestBattery
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                GradientPillButton(
                    onClick = { if (accessibilityGranted) onEnableLock() },
                    enabled = accessibilityGranted,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (accessibilityGranted) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Text(
                            text = if (accessibilityGranted) "Enable Lock" else "Complete the steps above first",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    TextButton(onClick = onDismiss) {
                        Text(
                            text = "Later",
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BlockerPermChecklistRow(
    title: String,
    description: String,
    granted: Boolean,
    onTurnOn: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val green = Color(0xFF10B981)
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = if (granted) green.copy(alpha = 0.10f) else colors.cardSurfaceElevated,
        border = BorderStroke(
            width = 1.dp,
            color = if (granted) green.copy(alpha = 0.42f) else colors.cardBorder
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = colors.textPrimary,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 16.sp
                )
                Text(
                    text = description,
                    color = colors.textSecondary,
                    fontSize = 11.sp,
                    lineHeight = 14.sp
                )
            }
            if (granted) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = green.copy(alpha = 0.18f)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = green,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "On",
                            color = green,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            } else {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = colors.accentStart,
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable { onTurnOn() }
                ) {
                    Text(
                        text = "Turn On",
                        color = Color.White,
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

private fun drawableToImageBitmap(drawable: Drawable?): ImageBitmap? {
    drawable ?: return null
    return try {
        val w = drawable.intrinsicWidth.coerceIn(48, 96)
        val h = drawable.intrinsicHeight.coerceIn(48, 96)
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        bmp.asImageBitmap()
    } catch (_: Throwable) {
        null
    }
}
