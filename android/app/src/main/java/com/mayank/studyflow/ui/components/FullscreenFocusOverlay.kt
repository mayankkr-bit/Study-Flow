package com.mayank.studyflow.ui.components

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
import androidx.compose.material.icons.rounded.MusicOff
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AmbientSound
import com.mayank.studyflow.data.ChimeTone
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.StudyFlowTheme

/**
 * Immersive dark fullscreen focus mode overlay with GPU radial ambient wash,
 * large 60–120fps InteractiveTimerDial, audio picker sheet, and clean pause/exit controls.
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
    onSelectAmbientSound: (AmbientSound) -> Unit,
    onAmbientVolumeChange: (Float, Boolean) -> Unit,
    onSelectChimeTone: (ChimeTone) -> Unit,
    onPreviewChime: (ChimeTone) -> Unit
) {
    val haptic = LocalHapticFeedback.current
    var audioSheetOpen by remember { mutableStateOf(false) }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(220, easing = FastOutSlowInEasing)) +
            scaleIn(initialScale = 0.96f, animationSpec = tween(240, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)) +
            scaleOut(targetScale = 0.97f, animationSpec = tween(180, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        val accent = subjectColor ?: Color(0xFFF43F5E)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xFF050811))
                .drawBehind {
                    val center = Offset(size.width * 0.5f, size.height * 0.44f)
                    val radius = size.minDimension * 0.72f
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(accent.copy(alpha = 0.14f), Color.Transparent),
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
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Top bar: Mode/subject badge + audio + exit fullscreen
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.08f),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(accent)
                            )
                            Text(
                                text = when {
                                    !timer.selectedTaskTitle.isNullOrBlank() -> timer.selectedTaskTitle
                                    !subjectName.isNullOrBlank() -> subjectName
                                    timer.mode == TimerMode.BREAK -> "Break Session"
                                    timer.mode == TimerMode.COUNT_UP -> "Timer Mode"
                                    else -> "Deep Focus"
                                },
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        // Ambient sound button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    if (timer.ambientSound != AmbientSound.OFF) {
                                        accent.copy(alpha = 0.22f)
                                    } else {
                                        Color.White.copy(alpha = 0.08f)
                                    }
                                )
                                .border(
                                    1.dp,
                                    if (timer.ambientSound != AmbientSound.OFF) {
                                        accent.copy(alpha = 0.55f)
                                    } else {
                                        Color.White.copy(alpha = 0.14f)
                                    },
                                    CircleShape
                                )
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    audioSheetOpen = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (timer.ambientSound != AmbientSound.OFF) {
                                    Icons.Rounded.GraphicEq
                                } else {
                                    Icons.Rounded.MusicOff
                                },
                                contentDescription = "Ambient sound",
                                tint = if (timer.ambientSound != AmbientSound.OFF) accent else Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }

                        // Exit fullscreen button
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onExitFullscreen()
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloseFullscreen,
                                contentDescription = "Exit fullscreen",
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }
                }

                // Center enlarged 60-120fps dial
                InteractiveTimerDial(
                    timer = timer,
                    subjectName = subjectName,
                    subjectColor = accent,
                    onDragDurationChange = { _, _ -> },
                    dialSize = 310.dp,
                    isFullscreen = true
                )

                // Bottom controls row
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    if (timer.ambientSound != AmbientSound.OFF) {
                        Text(
                            text = "Sound: ${timer.ambientSound.label}",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        GradientPillButton(
                            onClick = {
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
                                    timer.isRunning -> "Pause"
                                    timer.isPaused -> "Resume"
                                    timer.mode == TimerMode.BREAK -> "Start Break"
                                    timer.mode == TimerMode.COUNT_UP -> "Start Timer"
                                    else -> "Start Focus"
                                },
                                color = Color.White,
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        // Secondary reset or finish button
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (timer.mode == TimerMode.COUNT_UP && (timer.isRunning || timer.isPaused)) {
                                        onFinishCountUp()
                                    } else {
                                        onReset()
                                    }
                                }
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Icon(
                                    imageVector = if (timer.mode == TimerMode.COUNT_UP && (timer.isRunning || timer.isPaused)) {
                                        Icons.Rounded.Stop
                                    } else {
                                        Icons.Rounded.Refresh
                                    },
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = if (timer.mode == TimerMode.COUNT_UP && (timer.isRunning || timer.isPaused)) {
                                        "Finish"
                                    } else {
                                        "Reset"
                                    },
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(6.dp))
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
                                text = "Focus Audio & Chimes",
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
                                contentDescription = "Close audio picker",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    Text(
                        text = "Ambient Sound (100% offline)",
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
                                        text = sound.label,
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
                                text = "Ambient Volume",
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
                            text = "Completion Chime (tap to preview)",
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
                                    text = tone.label,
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
                            text = "Done",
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
