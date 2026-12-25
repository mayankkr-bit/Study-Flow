package com.mayank.studyflow

import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.BlockerStore
import com.mayank.studyflow.data.StudyFlowStateStore
import com.mayank.studyflow.data.TimerUiState
import com.mayank.studyflow.ui.components.BuddyMood
import com.mayank.studyflow.ui.components.BuddyRobotAvatar
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import com.mayank.studyflow.ui.theme.appStringsFor
import kotlinx.coroutines.delay
import org.json.JSONObject

/**
 * Premium dark frosted-style Focus Blocker overlay shown when a user opens a blocked app
 * or hits a daily limit. Features daily distraction saves counter, live remaining timer,
 * rotating student motivation line, Back to StudyFlow pill, and optional 10s-delayed
 * 2-minute break button (strictly hidden in Strict Mode).
 */
class BlockInterventionActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val appLabel = intent?.getStringExtra(EXTRA_APP_LABEL).orEmpty().ifBlank { "This app" }
        val blockedPackage = intent?.getStringExtra(EXTRA_BLOCKED_PACKAGE).orEmpty()
        val reason = intent?.getStringExtra(EXTRA_BLOCK_REASON).orEmpty()
        val initialRemainingMinutes = intent?.getIntExtra(EXTRA_REMAINING_MINUTES, 0) ?: 0
        val initialRemainingSeconds = intent?.getIntExtra(EXTRA_SECONDS_REMAINING, initialRemainingMinutes * 60) ?: 0
        val dailyLimitMinutes = intent?.getIntExtra(EXTRA_DAILY_LIMIT_MINUTES, 0) ?: 0
        val isStrictMode = intent?.getBooleanExtra(EXTRA_IS_STRICT_MODE, false) ?: false
        val isDailyLimit = reason == REASON_DAILY_LIMIT
        val (blockedCountToday, minutesSavedToday) = BlockerStore.getTodayBlockStats(this)

        var accentId = "crimson_rose_coral"
        var langCode = "en"
        try {
            val sp = getSharedPreferences(StudyFlowStateStore.PREFS_NAME, Context.MODE_PRIVATE)
            val raw = sp.getString("state_json", null)
            if (!raw.isNullOrBlank()) {
                val root = JSONObject(raw)
                val pObj = root.optJSONObject("personalization")
                if (pObj != null) {
                    accentId = pObj.optString("accentId", accentId).ifBlank { accentId }
                    langCode = pObj.optString("languageCode", langCode).ifBlank { langCode }
                }
            }
        } catch (_: Throwable) {
        }
        val strings = appStringsFor(langCode)

        val motivationLines = listOf(
            strings.blockMotivation1,
            strings.blockMotivation2,
            strings.blockMotivation3
        )

        setContent {
            // Always render sleek dark frosted overlay for sharp visual separation from distracted apps
            StudyFlowTheme(
                isDarkTheme = true,
                paletteId = "obsidian_pro",
                accentId = accentId
            ) {
                val colors = StudyFlowTheme.colors
                val cardScale = remember { Animatable(0.92f) }
                val cardAlpha = remember { Animatable(0f) }
                var liveSecondsLeft by remember { mutableIntStateOf(initialRemainingSeconds.coerceAtLeast(0)) }
                var breakWaitSeconds by remember { mutableIntStateOf(10) }
                var breakTimerStarted by remember { mutableStateOf(false) }

                val motivationLine = remember(blockedCountToday) {
                    motivationLines[blockedCountToday % motivationLines.size]
                }

                LaunchedEffect(Unit) {
                    cardAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing))
                    cardScale.animateTo(1f, spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow))
                }

                LaunchedEffect(liveSecondsLeft) {
                    while (liveSecondsLeft > 0) {
                        delay(1_000L)
                        liveSecondsLeft = (liveSecondsLeft - 1).coerceAtLeast(0)
                    }
                }

                LaunchedEffect(breakTimerStarted) {
                    if (breakTimerStarted) {
                        while (breakWaitSeconds > 0) {
                            delay(1_000L)
                            breakWaitSeconds -= 1
                        }
                        if (blockedPackage.isNotBlank()) {
                            BlockerStore.grantTempBreak(this@BlockInterventionActivity, blockedPackage, 120_000L)
                        }
                        finish()
                    }
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    Color(0xF507080D),
                                    Color(0xFA0E111B),
                                    Color(0xF507080D)
                                )
                            )
                        )
                        .padding(WindowInsets.safeDrawing.asPaddingValues())
                        .padding(horizontal = 22.dp, vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Subtle alpha-layered dark frosted card (zero GPU blur)
                    Surface(
                        shape = RoundedCornerShape(28.dp),
                        color = Color(0xD9151924),
                        border = BorderStroke(1.2.dp, Color.White.copy(alpha = 0.14f)),
                        shadowElevation = 24.dp,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 390.dp)
                            .graphicsLayer {
                                scaleX = cardScale.value
                                scaleY = cardScale.value
                                alpha = cardAlpha.value
                            }
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 24.dp, vertical = 26.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Flow Companion orb watching guard
                            BuddyRobotAvatar(
                                skinId = "classic",
                                modifier = Modifier.size(76.dp),
                                level = 3,
                                mood = BuddyMood.FOCUSED
                            )

                            // Clear title naming what was blocked
                            Text(
                                text = String.format(strings.blockAppBlockedTitleFmt, appLabel),
                                color = Color(0xFFF8FAFC),
                                fontSize = 22.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center,
                                lineHeight = 27.sp
                            )

                            // Daily distraction saves counter badge
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart.copy(alpha = 0.16f),
                                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 13.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Shield,
                                        contentDescription = null,
                                        tint = colors.accentMid,
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = String.format(
                                            strings.blockSavesBadgeFmt,
                                            blockedCountToday.coerceAtLeast(1),
                                            minutesSavedToday.coerceAtLeast(3)
                                        ),
                                        color = Color(0xFFF8FAFC),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            // Live remaining focus timer badge (when a session is running)
                            if (!isDailyLimit && liveSecondsLeft > 0) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.06f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.10f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(7.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Timer,
                                            contentDescription = null,
                                            tint = Color(0xFF94A3B8),
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = TimerUiState.formatClockSeconds(liveSecondsLeft),
                                            color = Color.White,
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.ExtraBold
                                        )
                                        Text(
                                            text = strings.blockFocusRemainingLabel,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }
                            } else if (isDailyLimit && dailyLimitMinutes > 0) {
                                Text(
                                    text = "$dailyLimitMinutes${strings.commonMinShort} ${strings.blockerUsedTodaySuffix}",
                                    color = Color(0xFFCBD5E1),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Sharp rotating student motivation line
                            Text(
                                text = motivationLine,
                                color = Color(0xFFCBD5E1),
                                fontSize = 13.5.sp,
                                lineHeight = 19.sp,
                                textAlign = TextAlign.Center,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.padding(horizontal = 6.dp)
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            // Primary pill CTA: Back to StudyFlow
                            GradientPillButton(
                                onClick = {
                                    val openIntent = Intent(this@BlockInterventionActivity, MainActivity::class.java).apply {
                                        flags = Intent.FLAG_ACTIVITY_NEW_TASK or
                                            Intent.FLAG_ACTIVITY_SINGLE_TOP or
                                            Intent.FLAG_ACTIVITY_CLEAR_TOP
                                    }
                                    runCatching { startActivity(openIntent) }
                                    finish()
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.blockReturnBtn,
                                    color = Color.White,
                                    fontSize = 14.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            // Secondary action: Wait 10s & Take 2m Break (strictly HIDDEN in Strict Mode!)
                            if (isStrictMode) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                                    modifier = Modifier.padding(top = 4.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.blockStrictLockedHint,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            } else {
                                // 3-second calming mindful breathing circle before revealing "Take 2m Break"
                                var breathSecondsLeft by remember { mutableIntStateOf(3) }
                                val breathPhase = remember { Animatable(0f) }
                                LaunchedEffect(Unit) {
                                    breathPhase.animateTo(1f, tween(1500, easing = FastOutSlowInEasing))
                                    breathPhase.animateTo(0f, tween(1500, easing = FastOutSlowInEasing))
                                }
                                LaunchedEffect(Unit) {
                                    while (breathSecondsLeft > 0) {
                                        delay(1000L)
                                        breathSecondsLeft -= 1
                                    }
                                }
                                if (breathSecondsLeft > 0) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier.size(48.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            androidx.compose.foundation.Canvas(modifier = Modifier.fillMaxSize()) {
                                                val base = size.minDimension * 0.28f
                                                val expand = size.minDimension * 0.18f * breathPhase.value
                                                drawCircle(
                                                    color = colors.accentStart.copy(alpha = 0.25f),
                                                    radius = base + expand
                                                )
                                                drawCircle(
                                                    color = colors.accentMid.copy(alpha = 0.85f),
                                                    radius = (base + expand) * 0.72f,
                                                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = 2.5.dp.toPx())
                                                )
                                            }
                                            Text(
                                                text = "$breathSecondsLeft",
                                                color = Color.White,
                                                fontSize = 13.sp,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                        }
                                        Text(
                                            text = if (breathPhase.value >= 0.5f) strings.breatheInhale else strings.breatheExhale,
                                            color = Color(0xFFCBD5E1),
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            maxLines = 1
                                        )
                                        Text(
                                            text = strings.breatheMindfulSub,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 10.5.sp,
                                            textAlign = TextAlign.Center,
                                            maxLines = 2
                                        )
                                    }
                                } else {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.White.copy(alpha = 0.06f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(50))
                                            .clickable(enabled = !breakTimerStarted) {
                                                breakTimerStarted = true
                                            }
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(vertical = 11.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = if (breakTimerStarted) {
                                                    String.format(strings.blockBreakCountdownFmt, breakWaitSeconds)
                                                } else {
                                                    strings.breatheBreakBtn
                                                },
                                                color = Color(0xFFE2E8F0),
                                                fontSize = 12.5.sp,
                                                fontWeight = FontWeight.SemiBold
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
    }

    companion object {
        const val EXTRA_APP_LABEL = "extra_block_app_label"
        const val EXTRA_BLOCKED_PACKAGE = "extra_block_package_name"
        const val EXTRA_BLOCK_REASON = "extra_block_reason"
        const val EXTRA_REMAINING_MINUTES = "extra_block_remaining_minutes"
        const val EXTRA_SECONDS_REMAINING = "extra_block_seconds_remaining"
        const val EXTRA_DAILY_LIMIT_MINUTES = "extra_block_daily_limit_minutes"
        const val EXTRA_IS_STRICT_MODE = "extra_block_is_strict_mode"

        const val REASON_FOCUS_SESSION = "focus_session"
        const val REASON_DAILY_LIMIT = "daily_limit"
    }
}
