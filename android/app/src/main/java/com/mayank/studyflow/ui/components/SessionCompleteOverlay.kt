package com.mayank.studyflow.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Coffee
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SentimentSatisfied
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.EnergyLevel
import com.mayank.studyflow.data.SessionCompleteSummary
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.ui.theme.GlassCard
import com.mayank.studyflow.ui.theme.GradientPillButton
import com.mayank.studyflow.ui.theme.LocalAppStrings
import com.mayank.studyflow.ui.theme.StudyFlowTheme
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Immutable
private data class ConfettiParticle(
    val originX: Float,
    val angleRad: Float,
    val speed: Float,
    val gravity: Float,
    val rotationSpeed: Float,
    val widthDp: Float,
    val heightDp: Float,
    val color: Color,
    val delay: Float
)

/**
 * Native 60–120fps Canvas confetti celebration overlay + Session Complete modal card.
 * All animation values are read strictly inside the Canvas draw scope (zero recomposition).
 */
@Composable
fun SessionCompleteOverlay(
    summary: SessionCompleteSummary?,
    breakDurationMinutes: Int,
    onStartBreak: () -> Unit,
    onDoubleXpWithAd: () -> Unit = {},
    onScheduleRevision: (String) -> Boolean = { false },
    onSelectReflection: (String?, EnergyLevel) -> Unit = { _, _ -> },
    onRateFocusQuality: (String?, Int) -> Unit = { _, _ -> },
    onShareProgressCard: () -> Unit = {},
    onDismiss: () -> Unit
) {
    val colors = StudyFlowTheme.colors
    val strings = LocalAppStrings.current
    val confettiProgress = remember { Animatable(0f) }
    var revisionTopic by remember(summary) { mutableStateOf("") }

    val particles = remember(summary) {
        if (summary == null || !summary.counted) {
            emptyList()
        } else {
            val palette = listOf(
                Color(0xFFF43F5E),
                Color(0xFF38BDF8),
                Color(0xFF34D399),
                Color(0xFFFBBF24),
                Color(0xFFA78BFA),
                Color(0xFFFB923C),
                Color(0xFFFFFFFF)
            )
            val rng = Random(summary.hashCode() + summary.minutesCompleted * 31)
            List(72) { idx ->
                val spreadDeg = rng.nextFloat() * 140f - 70f
                val angle = (-90f + spreadDeg) * (PI.toFloat() / 180f)
                ConfettiParticle(
                    originX = 0.2f + rng.nextFloat() * 0.6f,
                    angleRad = angle,
                    speed = 0.55f + rng.nextFloat() * 0.85f,
                    gravity = 1.15f + rng.nextFloat() * 0.65f,
                    rotationSpeed = (rng.nextFloat() * 540f - 270f),
                    widthDp = 6f + rng.nextFloat() * 5f,
                    heightDp = 9f + rng.nextFloat() * 6f,
                    color = palette[idx % palette.size],
                    delay = rng.nextFloat() * 0.14f
                )
            }
        }
    }

    LaunchedEffect(summary) {
        if (summary != null && summary.counted) {
            confettiProgress.snapTo(0f)
            confettiProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 2_600, easing = LinearEasing)
            )
        }
    }

    AnimatedVisibility(
        visible = summary != null,
        enter = fadeIn(tween(200, easing = FastOutSlowInEasing)),
        exit = fadeOut(tween(180, easing = FastOutSlowInEasing)),
        modifier = Modifier.fillMaxSize()
    ) {
        val data = summary ?: return@AnimatedVisibility
        val isStudy = data.mode == TimerMode.FOCUS || data.mode == TimerMode.COUNT_UP
        val showStartBreak = isStudy && data.counted

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.68f))
                .clickable(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            // 60-120fps Confetti layer (read strictly inside Canvas draw lambda)
            if (particles.isNotEmpty()) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val tGlobal = confettiProgress.value
                    if (tGlobal <= 0f || tGlobal >= 1f) return@Canvas
                    val w = size.width
                    val h = size.height
                    particles.forEach { p ->
                        val localT = ((tGlobal - p.delay) / (1f - p.delay)).coerceIn(0f, 1f)
                        if (localT <= 0f) return@forEach
                        val alpha = (1f - localT * localT).coerceIn(0f, 1f)
                        val vx = cos(p.angleRad) * p.speed * w * 0.72f
                        val vy = sin(p.angleRad) * p.speed * h * 0.78f
                        val x = p.originX * w + vx * localT
                        val y = h * 0.45f + vy * localT + 0.5f * p.gravity * h * localT * localT
                        val pw = p.widthDp.dp.toPx()
                        val ph = p.heightDp.dp.toPx()
                        rotate(
                            degrees = p.rotationSpeed * localT,
                            pivot = Offset(x, y)
                        ) {
                            drawRect(
                                color = p.color.copy(alpha = alpha),
                                topLeft = Offset(x - pw / 2f, y - ph / 2f),
                                size = Size(pw, ph)
                            )
                        }
                    }
                }
            }

            GlassCard(
                modifier = with(this@AnimatedVisibility) {
                    Modifier.animateEnterExit(
                        enter = scaleIn(
                            initialScale = 0.9f,
                            animationSpec = tween(260, easing = FastOutSlowInEasing)
                        ),
                        exit = scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(160)
                        )
                    )
                }
                    .widthIn(max = 350.dp)
                    .padding(horizontal = 20.dp)
                    .clickable(enabled = false) {},
                shape = RoundedCornerShape(26.dp),
                elevated = true
            ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Box(
                            modifier = Modifier
                                .size(62.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(
                                        if (data.counted) {
                                            listOf(colors.accentStart, colors.accentEnd)
                                        } else {
                                            listOf(Color(0xFF475569), Color(0xFF64748B))
                                        }
                                    )
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    !data.counted -> Icons.Rounded.Timer
                                    data.mode == TimerMode.BREAK -> Icons.Rounded.Coffee
                                    else -> Icons.Rounded.EmojiEvents
                                },
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        Text(
                            text = when {
                                !data.counted -> strings.scTitleTooShort
                                data.mode == TimerMode.BREAK -> strings.scTitleBreak
                                else -> strings.scTitleComplete
                            },
                            color = colors.textPrimary,
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = when {
                                !data.counted -> strings.scBodyTooShort
                                data.mode == TimerMode.BREAK -> strings.scBodyBreak
                                else -> strings.scBodyComplete
                            },
                            color = colors.textSecondary,
                            fontSize = 13.sp,
                            lineHeight = 18.sp,
                            textAlign = TextAlign.Center
                        )

                        if (!data.subjectName.isNullOrBlank() || !data.taskTitle.isNullOrBlank()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.pillBg,
                                border = BorderStroke(1.dp, colors.cardBorder)
                            ) {
                                Text(
                                    text = listOfNotNull(data.subjectName, data.taskTitle).joinToString(" · "),
                                    color = colors.textPrimary,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(16.dp))

                        // 3 compact reward tiles
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SessionStatTile(
                                icon = Icons.Rounded.Schedule,
                                value = "${data.minutesCompleted}${strings.commonMinShort}",
                                label = strings.scFocused,
                                tint = colors.accentStart,
                                modifier = Modifier.weight(1f)
                            )
                            SessionStatTile(
                                icon = Icons.Rounded.AutoAwesome,
                                value = "+${data.xpEarned}",
                                label = "XP",
                                tint = colors.warning,
                                modifier = Modifier.weight(1f)
                            )
                            SessionStatTile(
                                icon = Icons.Rounded.LocalFireDepartment,
                                value = "${data.newStreakDays}${strings.commonDayShort}",
                                label = strings.scStreak,
                                tint = Color(0xFFFB923C),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // Clean XP Breakdown Pill (e.g., +50m Focus + 10 Streak = +60 XP)
                        if (isStudy && data.counted && data.xpEarned > 0) {
                            val parts = buildList {
                                add("+${data.baseFocusXp}m Focus")
                                if (data.streakBonusXp > 0) add("+${data.streakBonusXp} ${strings.xpStreakBonusShort}")
                                if (data.dailyGoalBonusXp > 0) add("+${data.dailyGoalBonusXp} ${strings.xpDailyGoalShort}")
                                if (data.deepFocusBonusXp > 0) add("+${data.deepFocusBonusXp} ${strings.xpDeepFocusShort}")
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.warning.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.38f))
                            ) {
                                Text(
                                    text = "${parts.joinToString(" ")} = +${data.xpEarned} XP",
                                    color = colors.textPrimary,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                                )
                            }
                        }

                        // Lightweight 2-second Post-Session Check-in (Sharp / Okay / Tired — vector icons only)
                        if (isStudy && data.counted && data.minutesCompleted >= 10) {
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                text = strings.checkinPromptTitle,
                                color = colors.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val options = listOf(
                                    Triple(EnergyLevel.FRESH, strings.checkinSharp, Icons.Rounded.Bolt),
                                    Triple(EnergyLevel.NORMAL, strings.checkinOkay, Icons.Rounded.SentimentSatisfied),
                                    Triple(EnergyLevel.LOW, strings.checkinTired, Icons.Rounded.Bedtime)
                                )
                                options.forEach { (level, label, iconVec) ->
                                    val selected = data.energyLevel == level
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = if (selected) colors.accentStart.copy(alpha = 0.16f) else colors.pillBg,
                                        border = BorderStroke(
                                            width = if (selected) 1.4.dp else 1.dp,
                                            color = if (selected) colors.accentStart else colors.cardBorder
                                        ),
                                        modifier = Modifier
                                            .weight(1f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .clickable { onSelectReflection(data.sessionLogId, level) }
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 6.dp),
                                            horizontalArrangement = Arrangement.Center,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(
                                                imageVector = iconVec,
                                                contentDescription = null,
                                                tint = if (selected) colors.accentStart else colors.textSecondary,
                                                modifier = Modifier.size(14.dp)
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = label,
                                                color = if (selected) colors.accentStart else colors.textPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        // Quick 1-tap Focus Quality Rating (1–5 stars) for every completed focus session
                        if (isStudy && data.counted) {
                            Spacer(modifier = Modifier.height(12.dp))
                            val currentRating = data.focusQualityRating.coerceIn(0, 5)
                            val ratingCaption = when (currentRating) {
                                1 -> "Distracted"
                                2 -> "Scattered"
                                3 -> "Steady"
                                4 -> "Focused"
                                5 -> "Deep Flow"
                                else -> "Tap to rate"
                            }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = colors.pillBg,
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (currentRating > 0) Color(0xFFFBBF24).copy(alpha = 0.40f) else colors.cardBorder
                                ),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Focus Quality",
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = if (currentRating > 0) "$currentRating/5 · $ratingCaption" else ratingCaption,
                                            color = if (currentRating > 0) Color(0xFFFBBF24) else colors.textSecondary,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        for (star in 1..5) {
                                            val filled = star <= currentRating
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .clip(CircleShape)
                                                    .background(
                                                        if (filled) Color(0xFFFBBF24).copy(alpha = 0.16f)
                                                        else Color.Transparent
                                                    )
                                                    .clickable { onRateFocusQuality(data.sessionLogId, star) },
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(
                                                    imageVector = if (filled) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                                    contentDescription = "Rate $star out of 5",
                                                    tint = if (filled) Color(0xFFFBBF24) else colors.textSecondary.copy(alpha = 0.7f),
                                                    modifier = Modifier.size(24.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Strict Mode +25 Bonus XP indicator
                        if (isStudy && data.counted && data.strictBonusXp > 0) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.42f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = strings.strictBonusEarnedFmt.format(data.strictBonusXp),
                                        color = colors.accentStart,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        // Spaced Revision Trigger ("Anything tricky to revise later?") for sessions >= 10m
                        if (isStudy && data.counted && data.minutesCompleted >= 10) {
                            Spacer(modifier = Modifier.height(12.dp))
                            if (data.revisionSaved) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.success.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.38f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.success,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = strings.revScheduledToast,
                                            color = colors.success,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            } else {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = colors.pillBg,
                                    border = BorderStroke(1.dp, colors.cardBorder),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = strings.revPromptTitle,
                                            color = colors.textPrimary,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedTextField(
                                                value = revisionTopic,
                                                onValueChange = { revisionTopic = it.take(60) },
                                                singleLine = true,
                                                placeholder = {
                                                    Text(
                                                        text = strings.revPromptHint,
                                                        fontSize = 11.5.sp,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                },
                                                textStyle = androidx.compose.ui.text.TextStyle(
                                                    fontSize = 12.sp,
                                                    color = colors.textPrimary
                                                ),
                                                colors = OutlinedTextFieldDefaults.colors(
                                                    focusedBorderColor = colors.accentStart,
                                                    unfocusedBorderColor = colors.cardBorder,
                                                    focusedTextColor = colors.textPrimary,
                                                    unfocusedTextColor = colors.textPrimary
                                                ),
                                                modifier = Modifier.weight(1f)
                                            )
                                            Surface(
                                                shape = RoundedCornerShape(12.dp),
                                                color = if (revisionTopic.isNotBlank()) colors.accentStart else colors.cardBorder,
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(12.dp))
                                                    .clickable(enabled = revisionTopic.isNotBlank()) {
                                                        if (onScheduleRevision(revisionTopic)) {
                                                            revisionTopic = ""
                                                        }
                                                    }
                                            ) {
                                                Text(
                                                    text = strings.revSaveBtn,
                                                    color = Color.White,
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 12.dp)
                                                )
                                            }
                                        }
                                        Text(
                                            text = strings.revScheduleSub,
                                            color = colors.textSecondary,
                                            fontSize = 10.sp
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        // Opt-in 2x Session XP Rewarded Interstitial / Rewarded CTA
                        if (isStudy && data.counted && data.xpEarned > 0) {
                            if (data.doubledXp) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = colors.success.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, colors.success.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 9.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null,
                                            tint = colors.success,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.adDoubleXpClaimed,
                                            color = colors.success,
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
                                    color = colors.warning.copy(alpha = 0.15f),
                                    border = BorderStroke(1.dp, colors.warning.copy(alpha = 0.5f)),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(50))
                                        .clickable(onClick = onDoubleXpWithAd)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 12.dp, vertical = 10.dp),
                                        horizontalArrangement = Arrangement.Center,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.PlayCircle,
                                            contentDescription = null,
                                            tint = colors.warning,
                                            modifier = Modifier.size(17.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = strings.adDoubleXpBtn,
                                            color = colors.textPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Surface(
                                            shape = RoundedCornerShape(50),
                                            color = colors.warning
                                        ) {
                                            Text(
                                                text = "+${data.xpEarned} XP",
                                                color = Color(0xFF0F172A),
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.ExtraBold,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            Spacer(modifier = Modifier.height(10.dp))
                        } else {
                            Spacer(modifier = Modifier.height(4.dp))
                        }

                        if (isStudy && data.counted) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.accentStart.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, colors.accentStart.copy(alpha = 0.40f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onShareProgressCard)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Share,
                                        contentDescription = null,
                                        tint = colors.accentStart,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = "Share Progress Card (9:16)",
                                        color = colors.accentStart,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                        }

                        if (showStartBreak) {
                            GradientPillButton(
                                onClick = onStartBreak,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Coffee,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = strings.scStartBreakFmt.format(breakDurationMinutes),
                                    color = Color.White,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = colors.pillBg,
                                border = BorderStroke(1.dp, colors.cardBorder),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(50))
                                    .clickable(onClick = onDismiss)
                            ) {
                                Text(
                                    text = strings.commonDone,
                                    color = colors.textPrimary,
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 11.dp)
                                )
                            }
                        } else {
                            GradientPillButton(
                                onClick = onDismiss,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = strings.commonDone,
                                    color = Color.White,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }
        }
}

@Composable
private fun SessionStatTile(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    value: String,
    label: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .background(colors.pillBg)
            .padding(vertical = 10.dp, horizontal = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(16.dp)
        )
        Text(
            text = value,
            color = colors.textPrimary,
            fontSize = 15.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1
        )
        Text(
            text = label,
            color = colors.textSecondary,
            fontSize = 10.5.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 1
        )
    }
}
