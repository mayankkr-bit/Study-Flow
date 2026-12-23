package com.mayank.studyflow.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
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
import androidx.compose.material.icons.rounded.CloseFullscreen
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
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
    onStartOrResume: () -> Unit,
    onPause: () -> Unit,
    onReset: () -> Unit,
    onFinishCountUp: () -> Unit,
    onExitFullscreen: () -> Unit,
    onToggleSoundMuted: () -> Unit,
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onAmbientVolumeChange: (Float, Boolean) -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var audioSheetOpen by remember { mutableStateOf(false) }
    var exitConfirmOpen by remember { mutableStateOf(false) }

    val requestExit = {
        if (timer.isRunning) {
            exitConfirmOpen = true
        } else {
            exitConfirmOpen = false
            onExitFullscreen()
        }
    }

    // Intercept Android Back inside fullscreen when running so users don't lose focus accidentally
    BackHandler(enabled = visible && (exitConfirmOpen || audioSheetOpen || timer.isRunning)) {
        when {
            audioSheetOpen -> audioSheetOpen = false
            exitConfirmOpen -> exitConfirmOpen = false
            timer.isRunning -> exitConfirmOpen = true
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
        val accent = subjectColor ?: StudyFlowTheme.colors.accentStart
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

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050811))
                .drawBehind {
                    val radius = size.minDimension * 0.78f
                    if (radius <= 0f) return@drawBehind
                    val center = Offset(size.width * 0.5f, size.height * 0.44f)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.17f), Color.Transparent),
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
                        // Phase badge pill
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
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = 1.1.sp
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            // Subtle ambient soundscape picker icon
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        audioSheetOpen = true
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.GraphicEq,
                                    contentDescription = strings.moreAmbientHeading,
                                    tint = if (!timer.soundMuted && timer.ambientSound != AmbientSound.OFF) accent else Color(0xFFCBD5E1),
                                    modifier = Modifier.size(18.dp)
                                )
                            }

                            // Subtle corner Exit / Minimize icon
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.07f))
                                    .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                    .clickable {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        requestExit()
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.CloseFullscreen,
                                    contentDescription = strings.commonClose,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Active task / session title
                    Text(
                        text = activeTitle,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                // Center enlarged bold glowing 60-120fps clock
                InteractiveTimerDial(
                    timer = timer,
                    subjectName = if (!timer.selectedTaskTitle.isNullOrBlank()) subjectName else null,
                    subjectColor = accent,
                    onDragDurationChange = { _, _ -> },
                    dialSize = 316.dp,
                    isFullscreen = true
                )

                // Clean distraction-free bottom controls: Pause/Resume + Sound On/Off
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
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientPillButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (timer.isRunning) onPause() else onStartOrResume()
                            },
                            modifier = Modifier.widthIn(min = 168.dp)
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

                        // Clean Sound On / Off toggle pill
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = if (timer.soundMuted) Color.White.copy(alpha = 0.06f) else accent.copy(alpha = 0.18f),
                            border = BorderStroke(
                                1.dp,
                                if (timer.soundMuted) Color.White.copy(alpha = 0.16f) else accent.copy(alpha = 0.48f)
                            ),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleSoundMuted()
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (timer.soundMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                                    contentDescription = if (timer.soundMuted) strings.fsMuted else strings.fsSoundOn,
                                    tint = if (timer.soundMuted) Color(0xFF94A3B8) else Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (timer.soundMuted) strings.fsMuted else strings.fsSoundOn,
                                    color = if (timer.soundMuted) Color(0xFFCBD5E1) else Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
                }
            }

            // Confirm dialog when exiting fullscreen while actively running
            AnimatedVisibility(
                visible = exitConfirmOpen,
                enter = fadeIn(tween(160)),
                exit = fadeOut(tween(140)),
                modifier = Modifier.fillMaxSize()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.72f))
                        .clickable { exitConfirmOpen = false },
                    contentAlignment = Alignment.Center
                ) {
                    GlassCard(
                        modifier = Modifier
                            .widthIn(max = 328.dp)
                            .padding(horizontal = 20.dp)
                            .clickable(enabled = false) {},
                        shape = RoundedCornerShape(24.dp),
                        elevated = true
                    ) {
                        Column(
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = strings.fsExitConfirmTitle,
                                color = StudyFlowTheme.colors.textPrimary,
                                fontSize = 16.5.sp,
                                fontWeight = FontWeight.Bold,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = strings.fsExitConfirmBody,
                                color = StudyFlowTheme.colors.textSecondary,
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center
                            )
                            GradientPillButton(
                                onClick = {
                                    exitConfirmOpen = false
                                    onExitFullscreen()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.fsKeepRunning,
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color(0xFFFB7185).copy(alpha = 0.16f),
                                    border = BorderStroke(1.dp, Color(0xFFFB7185).copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable {
                                            exitConfirmOpen = false
                                            if (timer.mode == TimerMode.COUNT_UP) {
                                                onFinishCountUp()
                                            } else {
                                                onReset()
                                                onExitFullscreen()
                                            }
                                        }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.fsEndSession,
                                            color = Color(0xFFFB7185),
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = StudyFlowTheme.colors.pillBg,
                                    border = BorderStroke(1.dp, StudyFlowTheme.colors.cardBorder),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(50))
                                        .clickable { exitConfirmOpen = false }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = strings.commonCancel,
                                            color = StudyFlowTheme.colors.textPrimary,
                                            fontSize = 12.5.sp,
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
    val haptic = LocalHapticFeedback.current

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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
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
