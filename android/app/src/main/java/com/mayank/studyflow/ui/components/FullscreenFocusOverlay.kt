package com.mayank.studyflow.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.ui.input.pointer.pointerInput
import kotlinx.coroutines.delay
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.theme.AuroraBackdrop
import com.mayank.studyflow.ui.theme.DeskMicroParticlesOverlay
import com.mayank.studyflow.ui.theme.DynamicSkyTintOverlay
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.InteractiveWindowFogOverlay
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.LocalHapticsHelper
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import com.mayank.studyflow.ui.theme.StudyFlowTheme

/**
 * Distraction-free immersive fullscreen focus mode overlay with GPU radial ambient wash,
 * bold 60–120fps InteractiveTimerDial, phase badge, Pause/Resume + Sound On/Off controls,
 * audio picker sheet, and safe exit confirmation when actively running.
 */
@Composable
fun FullscreenFocusOverlay(
    visible: Boolean,
    timer: TimerUiState,
    subjectName: String?,
    subjectColor: Color?,
    wallpaperId: String = "obsidian_pro",
    dynamicSkyTintEnabled: Boolean = false,
    ambientParticlesEnabled: Boolean = true,
    celebrationBurstTrigger: Int = 0,
    ghostPaceFraction: Float = 0f,
    buddySkinId: String = "classic",
    buddyDesignId: String = "classic_bot",
    userLevel: Int = 1,
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onFinishCountUp: () -> Unit,
    onExitStrictEarly: () -> Unit = onReset,
    onExitFullscreen: () -> Unit,
    onToggleSoundMuted: () -> Unit,
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onAmbientVolumeChange: (Float, Boolean) -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit,
    onTakeSmartBreak5m: () -> Unit = {},
    onExtendSession: (Int) -> Int = { 0 },
    onSkipBreak: () -> Unit = {}
) {
    val haptics = LocalHapticsHelper.current
    var audioSheetOpen by remember { mutableStateOf(false) }
    var endConfirmOpen by remember { mutableStateOf(false) }
    var strictExitOpen by remember { mutableStateOf(false) }
    var oledSaverEnabled by remember { mutableStateOf(false) }
    var burnInStep by remember { mutableIntStateOf(0) }
    var lastExtendTapMs by remember { mutableStateOf(0L) }
    var breakNudgeDismissed by remember(timer.focusDurationMinutes, timer.mode) { mutableStateOf(false) }
    val strictLocked = timer.strictModeEnabled && timer.isRunning && timer.mode != TimerMode.BREAK

    LaunchedEffect(visible) {
        if (!visible) {
            oledSaverEnabled = false
            burnInStep = 0
        }
    }

    LaunchedEffect(visible, oledSaverEnabled) {
        if (visible && oledSaverEnabled) {
            while (true) {
                delay(60_000L)
                burnInStep = (burnInStep + 1) % 6
            }
        } else {
            burnInStep = 0
        }
    }

    val burnInShiftDp = remember(burnInStep) {
        when (burnInStep % 6) {
            1 -> 9 to -6
            2 -> -8 to -9
            3 -> 10 to 7
            4 -> -9 to 6
            5 -> 0 to 10
            else -> 0 to 0
        }
    }

    // Intercept Android Back inside fullscreen so stray taps never accidentally stop the clock
    BackHandler(enabled = visible) {
        when {
            audioSheetOpen -> audioSheetOpen = false
            strictExitOpen -> strictExitOpen = false
            endConfirmOpen -> endConfirmOpen = false
            strictLocked -> strictExitOpen = true
            else -> endConfirmOpen = true
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.94f, animationSpec = tween(260, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(190, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.96f, animationSpec = tween(190, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        val colors = StudyFlowTheme.colors
        val accent = subjectColor ?: colors.accentStart
        val isLightFs = !oledSaverEnabled && colors.isLight
        val onFsPrimary = if (isLightFs) Color(0xFF0F172A) else Color.White
        val onFsSecondary = if (isLightFs) Color(0xFF334155) else Color(0xFFCBD5E1)
        val onFsMuted = if (isLightFs) Color(0xFF475569) else Color(0xFF94A3B8)
        val onFsQuote = if (isLightFs) Color(0xFF1E293B) else Color(0xFFE2E8F0)
        val fsGlassFill = if (isLightFs) Color.White.copy(alpha = 0.62f) else Color.White.copy(alpha = 0.08f)
        val fsGlassBorder = if (isLightFs) Color(0xFF0F172A).copy(alpha = 0.14f) else Color.White.copy(alpha = 0.16f)
        val fsDangerTint = if (isLightFs) Color(0xFFBE123C) else Color(0xFFFDA4AF)
        val fsDangerText = if (isLightFs) Color(0xFF9F1239) else Color(0xFFFFE4E6)
        val fsDangerFill = if (isLightFs) Color(0xFFE11D48).copy(alpha = 0.13f) else Color(0xFFE11D48).copy(alpha = 0.20f)
        val fsDangerBorder = if (isLightFs) Color(0xFFE11D48).copy(alpha = 0.42f) else Color(0xFFFB7185).copy(alpha = 0.55f)
        val strings = LocalAppStrings.current
        val phaseLabel = when (timer.mode) {
            TimerMode.BREAK -> strings.fsPhaseBreak
            TimerMode.COUNT_UP -> strings.fsPhaseTimer
            TimerMode.FOCUS -> strings.fsPhaseFocus
        }
        val activeTitle = timer.selectedTaskTitle?.takeIf { it.isNotBlank() }
            ?: subjectName?.takeIf { it.isNotBlank() }
            ?: when (timer.mode) {
                TimerMode.BREAK -> strings.fsTitleBreak
                TimerMode.COUNT_UP -> strings.fsTitleCountUp
                TimerMode.FOCUS -> strings.fsTitleFocus
            }
        val elapsedSeconds = when (timer.mode) {
            TimerMode.COUNT_UP -> timer.elapsedSeconds.coerceAtLeast(0)
            TimerMode.FOCUS -> ((timer.focusDurationMinutes * 60) - timer.remainingSeconds).coerceAtLeast(0)
            TimerMode.BREAK -> ((timer.breakDurationMinutes * 60) - timer.remainingSeconds).coerceAtLeast(0)
        }
        val inGraceCancel = timer.mode != TimerMode.BREAK &&
            (timer.isRunning || timer.isPaused) &&
            elapsedSeconds in 0..9
        val graceSecondsLeft = (10 - elapsedSeconds).coerceIn(1, 10)
        val isUnderTenMinutes = timer.mode != TimerMode.BREAK && elapsedSeconds < (TimerUiState.MIN_COUNT_UP_SAVE_MINUTES * 60)
        val showSmartBreakNudge = timer.isRunning &&
            timer.mode != TimerMode.BREAK &&
            elapsedSeconds >= 50 * 60 &&
            !breakNudgeDismissed
        LaunchedEffect(elapsedSeconds < 60) {
            if (elapsedSeconds < 60) breakNudgeDismissed = false
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(if (oledSaverEnabled) Color.Black else colors.bgPrimary)
        ) {
            if (!oledSaverEnabled) {
                AuroraBackdrop(
                    modifier = Modifier.fillMaxSize(),
                    wallpaperId = wallpaperId,
                    animated = false
                )
                DynamicSkyTintOverlay(
                    enabled = dynamicSkyTintEnabled,
                    modifier = Modifier.fillMaxSize()
                )
                DeskMicroParticlesOverlay(
                    enabled = ambientParticlesEnabled,
                    wallpaperId = wallpaperId,
                    modifier = Modifier.fillMaxSize()
                )
                InteractiveWindowFogOverlay(
                    enabled = PersonalizationCatalog.isAmbientWindowTheme(wallpaperId),
                    isPaused = timer.isPaused,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        if (oledSaverEnabled) return@drawBehind
                        val radius = size.minDimension * 0.78f
                        if (radius <= 0f) return@drawBehind
                        val center = Offset(size.width * 0.5f, size.height * 0.44f)
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(accent.copy(alpha = if (isLightFs) 0.11f else 0.16f), Color.Transparent),
                                center = center,
                                radius = radius
                            ),
                            radius = radius,
                            center = center
                        )
                    }
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
            // Razor-thin glowing hairline progress bar across the very top edge
            val topProgress = timer.progress.coerceIn(0f, 1f)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(if (oledSaverEnabled) 1.5.dp else 2.5.dp)
                    .align(Alignment.TopCenter)
                    .background(
                        if (isLightFs) Color(0xFF0F172A).copy(alpha = 0.09f)
                        else Color.White.copy(alpha = if (oledSaverEnabled) 0.04f else 0.08f)
                    )
            ) {
                if (topProgress > 0.002f) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(topProgress)
                            .height(if (oledSaverEnabled) 1.5.dp else 2.5.dp)
                            .background(
                                if (oledSaverEnabled) {
                                    Brush.horizontalGradient(
                                        colors = listOf(accent.copy(alpha = 0.35f), accent.copy(alpha = 0.55f))
                                    )
                                } else {
                                    Brush.horizontalGradient(
                                        colors = listOf(accent.copy(alpha = 0.65f), accent, onFsPrimary.copy(alpha = if (isLightFs) 0.35f else 0.9f))
                                    )
                                }
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 22.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar: Subtle Audio tune button on left, Exit / Minimize icon on right
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // StudyFlow logo + phase badge pill (no Minimize button anywhere)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StudyFlowLogo(size = 28.dp)
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = accent.copy(alpha = 0.18f),
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(7.dp)
                                            .clip(CircleShape)
                                            .background(accent)
                                    )
                                    Text(
                                        text = phaseLabel,
                                        color = onFsPrimary,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 1.1.sp
                                    )
                                    if (strictLocked) {
                                        Icon(
                                            imageVector = Icons.Rounded.Lock,
                                            contentDescription = strings.strictModeLabel,
                                            tint = fsDangerTint,
                                            modifier = Modifier.size(12.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Top-right quick controls: 1-tap OLED Battery Saver + ambient soundscape picker
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (oledSaverEnabled) accent.copy(alpha = 0.22f)
                                        else fsGlassFill
                                    )
                                    .border(
                                        1.dp,
                                        if (oledSaverEnabled) accent.copy(alpha = 0.55f)
                                        else fsGlassBorder,
                                        CircleShape
                                    )
                                    .clickable {
                                        haptics.tick()
                                        oledSaverEnabled = !oledSaverEnabled
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.DarkMode,
                                    contentDescription = "OLED Battery Saver",
                                    tint = if (oledSaverEnabled) accent else onFsSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(fsGlassFill)
                                    .border(1.dp, fsGlassBorder, CircleShape)
                                    .clickable {
                                        haptics.tick()
                                        audioSheetOpen = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = strings.moreAmbientHeading,
                                    tint = if (!timer.soundMuted && timer.ambientSound != AmbientSound.OFF) accent else onFsSecondary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Active task / session title
                    Text(
                        text = activeTitle,
                        color = onFsPrimary,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )

                    AnimatedVisibility(
                        visible = showSmartBreakNudge && !oledSaverEnabled,
                        enter = fadeIn(tween(240, easing = FastOutSlowInEasing)),
                        exit = fadeOut(tween(180, easing = FastOutSlowInEasing))
                    ) {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = if (isLightFs) Color.White.copy(alpha = 0.86f) else Color(0xFF0F172A).copy(alpha = 0.78f),
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.42f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(accent.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Coffee,
                                            contentDescription = null,
                                            tint = accent,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "StudyBuddy · ${elapsedSeconds / 60}m deep focus",
                                            color = onFsPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "Time for a quick 5-minute stretch & water break?",
                                            color = onFsSecondary,
                                            fontSize = 10.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = accent,
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptics.confirm()
                                                breakNudgeDismissed = true
                                                onTakeSmartBreak5m()
                                            }
                                    ) {
                                        Text(
                                            text = "Take 5m Break",
                                            color = Color.White,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 7.dp)
                                        )
                                    }
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = fsGlassFill,
                                        border = BorderStroke(1.dp, fsGlassBorder),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(50))
                                            .clickable {
                                                haptics.tick()
                                                breakNudgeDismissed = true
                                            }
                                    ) {
                                        Text(
                                            text = "Keep Going",
                                            color = onFsPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            textAlign = TextAlign.Center,
                                            maxLines = 1,
                                            modifier = Modifier.padding(vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Center clock: pure-black dimmed 1Hz OLED Saver vs bold animated InteractiveTimerDial
                if (oledSaverEnabled) {
                    Column(
                        modifier = Modifier.offset {
                            IntOffset(
                                x = burnInShiftDp.first.dp.roundToPx(),
                                y = burnInShiftDp.second.dp.roundToPx()
                            )
                        },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            text = timer.formattedClock,
                            style = TextStyle(
                                fontSize = 68.sp,
                                fontWeight = FontWeight.Light,
                                letterSpacing = 1.5.sp,
                                fontFeatureSettings = "tnum",
                                color = Color.White.copy(alpha = 0.72f)
                            ),
                            maxLines = 1,
                            softWrap = false
                        )
                        Box(
                            modifier = Modifier
                                .width(180.dp)
                                .height(2.dp)
                                .clip(RoundedCornerShape(50))
                                .background(Color.White.copy(alpha = 0.12f))
                        ) {
                            val p = timer.progress.coerceIn(0f, 1f)
                            if (p > 0.002f) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(p)
                                        .height(2.dp)
                                        .background(accent.copy(alpha = 0.58f))
                                )
                            }
                        }
                        Text(
                            text = "OLED Saver",
                            color = Color.White.copy(alpha = 0.42f),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            letterSpacing = 0.8.sp,
                            maxLines = 1
                        )
                    }
                } else {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        InteractiveTimerDial(
                            timer = timer,
                            subjectName = if (!timer.selectedTaskTitle.isNullOrBlank()) subjectName else null,
                            subjectColor = accent,
                            onDragDurationChange = { _, _ -> },
                            dialSize = 312.dp,
                            isFullscreen = true,
                            celebrationBurstTrigger = celebrationBurstTrigger,
                            ghostPaceFraction = ghostPaceFraction
                        )

                        // Calm Study Buddy + rotating motivational study quote
                        val focusQuotes = remember(strings.code) {
                            listOf(
                                strings.buddyQuote1,
                                strings.buddyQuote2,
                                strings.buddyQuote3,
                                strings.buddyQuote4
                            )
                        }
                        var quoteIdx by remember { mutableIntStateOf(0) }
                        LaunchedEffect(timer.isRunning) {
                            while (true) {
                                delay(18_000L)
                                quoteIdx = (quoteIdx + 1) % focusQuotes.size
                            }
                        }
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = fsGlassFill,
                            border = BorderStroke(1.dp, fsGlassBorder),
                            modifier = Modifier.padding(horizontal = 6.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                BuddyRobotAvatar(
                                    skinId = buddySkinId,
                                    designId = buddyDesignId,
                                    level = userLevel,
                                    mood = if (timer.isPaused) BuddyMood.SLEEPY else BuddyMood.FOCUSED,
                                    modifier = Modifier.size(34.dp)
                                )
                                AnimatedContent(
                                    targetState = focusQuotes[quoteIdx % focusQuotes.size],
                                    transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(300)) },
                                    label = "fsBuddyQuote"
                                ) { quote ->
                                    Text(
                                        text = quote,
                                        color = onFsQuote,
                                        fontSize = 11.5.sp,
                                        lineHeight = 15.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Clean distraction-free bottom controls: 1) Pause/Resume 2) Sound On/Off 3) End Session
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = when {
                            timer.soundMuted -> strings.fsAudioMuted
                            timer.ambientSound != AmbientSound.OFF -> "${strings.fsSoundscapePrefix}: ${strings.ambientLabel(timer.ambientSound)}"
                            else -> "${strings.fsChimePrefix}: ${strings.chimeLabel(timer.chimeTone)}"
                        },
                        color = onFsMuted,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    if (timer.mode == TimerMode.FOCUS && (timer.isRunning || timer.isPaused)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            listOf(5, 10).forEach { extra ->
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = fsGlassFill,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            val now = System.currentTimeMillis()
                                            if (now - lastExtendTapMs < 350L) return@clickable
                                            lastExtendTapMs = now
                                            haptics.confirm()
                                            onExtendSession(extra)
                                        }
                                ) {
                                    Text(
                                        text = "+${extra}m",
                                        color = onFsPrimary,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                                    )
                                }
                            }
                        }
                    } else if (timer.mode == TimerMode.BREAK) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = fsGlassFill,
                            border = BorderStroke(1.dp, fsGlassBorder),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.confirm()
                                    onSkipBreak()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PlayArrow,
                                    contentDescription = "Skip Break",
                                    tint = accent,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = "Skip Break",
                                    color = onFsPrimary,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    if (strictLocked) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Locked indicator pill
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = fsGlassFill,
                                border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
                                modifier = Modifier.widthIn(min = 156.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 13.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = accent,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Text(
                                        text = strings.strictLockedBadge,
                                        color = onFsPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Sound toggle stays unlocked
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (timer.soundMuted) fsGlassFill
                                        else accent.copy(alpha = 0.22f)
                                    )
                                    .border(
                                        1.dp,
                                        if (timer.soundMuted) fsGlassBorder
                                        else accent.copy(alpha = 0.52f),
                                        CircleShape
                                    )
                                    .clickable {
                                        haptics.tick()
                                        onToggleSoundMuted()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (timer.soundMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (timer.soundMuted) strings.fsMuted else strings.fsSoundOn,
                                    tint = if (timer.soundMuted) onFsMuted else if (isLightFs) accent else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // During first 10s allow instant mistake-cancel; after 10s enforce deliberate Emergency Exit
                            if (inGraceCancel) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = fsGlassFill,
                                    border = BorderStroke(1.dp, fsGlassBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tick()
                                            onReset()
                                            onExitFullscreen()
                                        }
                                ) {
                                    Text(
                                        text = String.format(strings.fsCancelGraceFmt, graceSecondsLeft),
                                        color = onFsPrimary,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                                    )
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = fsDangerFill,
                                    border = BorderStroke(1.dp, fsDangerBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.confirm()
                                            strictExitOpen = true
                                        }
                                ) {
                                    Text(
                                        text = strings.strictEmergencyExitBtn,
                                        color = fsDangerTint,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 13.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // 1) Pause / Resume (large primary gradient pill)
                            GradientPillButton(
                                onClick = {
                                    haptics.confirm()
                                    if (timer.isRunning) onPause() else onStartOrResume()
                                },
                                verticalPadding = 13.dp,
                                modifier = Modifier.widthIn(min = 156.dp)
                            ) {
                                Icon(
                                    imageVector = if (timer.isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        timer.isRunning -> strings.timerPause
                                        timer.isPaused -> strings.timerResume
                                        timer.mode == TimerMode.BREAK -> strings.timerStartBreak
                                        timer.mode == TimerMode.COUNT_UP -> strings.timerStartTimer
                                        else -> strings.timerStartFocus
                                    },
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }

                            // 2) Circular glass Sound On / Off toggle
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (timer.soundMuted) fsGlassFill
                                        else accent.copy(alpha = 0.22f)
                                    )
                                    .border(
                                        1.dp,
                                        if (timer.soundMuted) fsGlassBorder
                                        else accent.copy(alpha = 0.52f),
                                        CircleShape
                                    )
                                    .clickable {
                                        haptics.tick()
                                        onToggleSoundMuted()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = if (timer.soundMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (timer.soundMuted) strings.fsMuted else strings.fsSoundOn,
                                    tint = if (timer.soundMuted) onFsMuted else if (isLightFs) accent else Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }

                            // 3) First 10s: zero-penalty Cancel (Xs) pill; afterwards: End Session dialog
                            if (inGraceCancel) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = fsGlassFill,
                                    border = BorderStroke(1.dp, fsGlassBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tick()
                                            onReset()
                                            onExitFullscreen()
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 15.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = strings.commonCancel,
                                            tint = onFsPrimary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = String.format(strings.fsCancelGraceFmt, graceSecondsLeft),
                                            color = onFsPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = fsDangerFill,
                                    border = BorderStroke(1.dp, fsDangerBorder),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.confirm()
                                            endConfirmOpen = true
                                        }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 13.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Stop,
                                            contentDescription = strings.fsEndSession,
                                            tint = fsDangerTint,
                                            modifier = Modifier.size(18.dp)
                                        )
                                        Text(
                                            text = strings.fsEndSession,
                                            color = fsDangerText,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Confirm dialog for End Session (never stops on stray tap)
            AnimatedVisibility(
                visible = endConfirmOpen,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = if (isLightFs) 0.42f else 0.72f))
                        .clickable { endConfirmOpen = false },
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 336.dp)
                            .padding(horizontal = 20.dp)
                            .clickable(enabled = false) {},
                        shape = RoundedCornerShape(24.dp),
                        elevated = true
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = if (isUnderTenMinutes) strings.fsUnder10Title else strings.fsExitConfirmTitle,
                                color = StudyFlowTheme.colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = if (isUnderTenMinutes) strings.fsUnder10Body else strings.fsExitConfirmBody,
                                color = StudyFlowTheme.colors.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            if (isUnderTenMinutes) {
                                // Under 10 minutes: [Keep Focusing] primary + [End Without Saving] crimson
                                GradientPillButton(
                                    onClick = {
                                        haptics.tick()
                                        endConfirmOpen = false
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.fsKeepFocusing,
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFE11D48).copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.48f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.confirm()
                                            endConfirmOpen = false
                                            onReset()
                                            onExitFullscreen()
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.fsEndWithoutSaving,
                                            color = Color(0xFFFB7185),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            } else {
                                // 10 minutes or more: [End & Save Progress] primary + [Keep Focusing]
                                GradientPillButton(
                                    onClick = {
                                        haptics.confirm()
                                        endConfirmOpen = false
                                        onFinishCountUp()
                                        onExitFullscreen()
                                    },
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text(
                                        text = strings.fsEndSave,
                                        color = Color.White,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StudyFlowTheme.colors.pillBg,
                                    border = BorderStroke(1.dp, StudyFlowTheme.colors.cardBorder),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            haptics.tick()
                                            endConfirmOpen = false
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 11.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.fsKeepFocusing,
                                            color = StudyFlowTheme.colors.textPrimary,
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            StrictExitChallengeOverlay(
                visible = strictExitOpen,
                onCancel = { strictExitOpen = false },
                onConfirmedExit = {
                    strictExitOpen = false
                    onExitStrictEarly()
                }
            )

            SoundAndChimeSheet(
                visible = audioSheetOpen,
                ambientSound = timer.ambientSound,
                ambientVolume = timer.ambientVolume,
                chimeTone = timer.chimeTone,
                onSelectAmbientSound = onSelectAmbientSound,
                onAmbientVolumeChange = onAmbientVolumeChange,
                onSelectChimeTone = onSelectChimeTone,
                onPreviewChime = onPreviewChime,
                onDismiss = { audioSheetOpen = false }
            )
            }
        }
    }
}

/**
 * Deliberate anti-impulse challenge required to leave Strict Mode early:
 * user must either hold the unlock button for 8 full seconds OR type the 20+ character pledge.
 */
@Composable
private fun StrictExitChallengeOverlay(
    visible: Boolean,
    onCancel: () -> Unit,
    onConfirmedExit: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current
    var holding by remember(visible) { mutableStateOf(false) }
    var holdProgress by remember(visible) { mutableFloatStateOf(0f) }
    var pledgeInput by remember(visible) { mutableStateOf("") }
    val pledgeTarget = strings.strictPledgeSentence

    LaunchedEffect(holding, visible) {
        if (!visible) return@LaunchedEffect
        if (holding) {
            val stepMs = 40L
            val totalMs = 8_000L
            while (holding && holdProgress < 1f) {
                delay(stepMs)
                holdProgress = (holdProgress + stepMs.toFloat() / totalMs.toFloat()).coerceIn(0f, 1f)
            }
            if (holdProgress >= 1f && holding) {
                haptics.confirm()
                holding = false
                onConfirmedExit()
            }
        } else {
            holdProgress = 0f
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(150)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.80f))
                .clickable(onClick = onCancel),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 350.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFB7185),
                        modifier = Modifier.size(30.dp)
                    )
                    Text(
                        text = strings.strictExitTitle,
                        color = colors.textPrimary,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.strictExitWarning,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        lineHeight = 17.sp,
                        textAlign = TextAlign.Center
                    )

                    // Option A: Hold for 8 seconds circular progress trigger
                    Box(
                        modifier = Modifier
                            .size(86.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE11D48).copy(alpha = 0.14f))
                            .drawBehind {
                                val sw = 5.dp.toPx()
                                drawCircle(
                                    color = Color(0xFFFB7185).copy(alpha = 0.25f),
                                    style = Stroke(width = sw)
                                )
                                drawArc(
                                    color = Color(0xFFE11D48),
                                    startAngle = -90f,
                                    sweepAngle = 360f * holdProgress,
                                    useCenter = false,
                                    style = Stroke(width = sw, cap = StrokeCap.Round)
                                )
                            }
                            .pointerInput(Unit) {
                                detectTapGestures(
                                    onPress = {
                                        holding = true
                                        tryAwaitRelease()
                                        holding = false
                                    }
                                )
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (holding) "${((1f - holdProgress) * 8f).toInt() + 1}s" else strings.strictHoldBtn,
                                color = Color(0xFFFB7185),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                        }
                    }

                    Text(
                        text = strings.strictOrTypePledge,
                        color = colors.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = "\"$pledgeTarget\"",
                        color = colors.accentStart,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    OutlinedTextField(
                        value = pledgeInput,
                        onValueChange = { pledgeInput = it },
                        singleLine = true,
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color(0xFFFB7185),
                            unfocusedBorderColor = colors.cardBorder,
                            focusedTextColor = colors.textPrimary,
                            unfocusedTextColor = colors.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    val pledgeMatches = pledgeInput.trim().equals(pledgeTarget, ignoreCase = true)
                    if (pledgeMatches) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color(0xFFE11D48),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptics.confirm()
                                    onConfirmedExit()
                                }
                        ) {
                            Text(
                                text = strings.strictConfirmExitBtn,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 11.dp)
                            )
                        }
                    }

                    GradientPillButton(
                        onClick = onCancel,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.fsKeepFocusing,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

/**
 * Shared modal picker for all 6 offline synthesized ambient sounds (with volume slider)
 * and all 5 completion chime tones (with instant tap preview).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SoundAndChimeSheet(
    visible: Boolean,
    ambientSound: AmbientSound,
    ambientVolume: Float,
    chimeTone: ChimeTone,
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onAmbientVolumeChange: (Float, Boolean) -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val haptics = LocalHapticsHelper.current

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(160)),
        modifier = Modifier.fillMaxSize()
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.62f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            GlassCard(
                modifier = Modifier
                    .widthIn(max = 360.dp)
                    .padding(horizontal = 18.dp, vertical = 24.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(24.dp),
                elevated = true
            ) {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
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
                                imageVector = Icons.Rounded.MusicNote,
                                contentDescription = null,
                                tint = colors.accentStart,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = strings.timerSoundAudioTitle,
                                color = colors.textPrimary,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(colors.pillBg)
                                .clickable(onClick = onDismiss),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = strings.commonClose,
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = strings.timerAmbientOffline,
                        color = colors.textSecondary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AmbientSound.entries.forEach { sound ->
                            val selected = sound == ambientSound
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accentStart.copy(alpha = 0.20f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accentStart else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        onSelectAmbientSound(sound)
                                    }
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    if (selected) {
                                        Icon(
                                            imageVector = Icons.Rounded.Check,
                                            contentDescription = null,
                                            tint = colors.accentStart,
                                            modifier = Modifier.size(14.dp)
                                        )
                                    }
                                    Text(
                                        text = strings.ambientLabel(sound),
                                        color = if (selected) colors.textPrimary else colors.textSecondary,
                                        fontSize = 12.5.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }

                    // Volume slider
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = strings.timerAmbientVolume,
                                color = colors.textSecondary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${(ambientVolume * 100).toInt()}%",
                                color = colors.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = ambientVolume,
                            onValueChange = { onAmbientVolumeChange(it, false) },
                            onValueChangeFinished = { onAmbientVolumeChange(ambientVolume, true) },
                            colors = SliderDefaults.colors(
                                thumbColor = colors.accentStart,
                                activeTrackColor = colors.accentStart,
                                inactiveTrackColor = colors.pillBg
                            )
                        )
                    }

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.NotificationsActive,
                            contentDescription = null,
                            tint = colors.accentEnd,
                            modifier = Modifier.size(15.dp)
                        )
                        Text(
                            text = strings.timerChimeTapPreview,
                            color = colors.textSecondary,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ChimeTone.entries.forEach { tone ->
                            val selected = tone == chimeTone
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (selected) colors.accentEnd.copy(alpha = 0.22f) else colors.pillBg,
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) colors.accentEnd else colors.cardBorder
                                ),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable {
                                        haptics.tick()
                                        onSelectChimeTone(tone)
                                        onPreviewChime(tone)
                                    }
                            ) {
                                Text(
                                    text = strings.chimeLabel(tone),
                                    color = if (selected) colors.textPrimary else colors.textSecondary,
                                    fontSize = 12.5.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    GradientPillButton(
                        onClick = onDismiss,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = strings.commonDone,
                            color = Color.White,
                            fontSize = 13.5.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}
