package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.R
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.XpConfig
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.ui.theme.LocalStudyPalette
import kotlin.math.PI
import kotlin.math.sin

@Composable
fun TopHeaderBar(
    state: StudyFlowState,
    notificationsGranted: Boolean,
    onRequestAlerts: () -> Unit,
    onOpenShop: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val lvl = state.levelInfo
    val next = state.nextLevelInfo
    val levelProgress = if (next == null) 1f else {
        ((state.totalXp - lvl.minXp).toFloat() / (next.minXp - lvl.minXp).coerceAtLeast(1)).coerceIn(0f, 1f)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colors = if (p.isDark) listOf(Color(0xF00F172A), Color(0xE80F172A))
                    else listOf(Color(0xF6FFFFFF), Color(0xEEF8FAFC))
                )
            )
            .border(BorderStroke(1.dp, p.border), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        // Row 1: Brand logo + StudyFlow + Today | Flame Streak pill | Enable Alerts pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF0B0B0F))
                        .border(1.dp, p.accent.copy(alpha = 0.65f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.ic_splash_logo),
                        contentDescription = "StudyFlow Logo",
                        modifier = Modifier.size(32.dp)
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column {
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = p.textPrimary, fontWeight = FontWeight.Bold)) {
                                append("Study")
                            }
                            withStyle(SpanStyle(color = Color(0xFFDE082C), fontWeight = FontWeight.Bold)) {
                                append("Flow")
                            }
                        },
                        fontSize = 16.sp,
                        lineHeight = 18.sp
                    )
                    Text(
                        text = buildAnnotatedString {
                            withStyle(SpanStyle(color = p.textMuted)) { append("Today: ") }
                            withStyle(SpanStyle(color = p.accent, fontWeight = FontWeight.SemiBold)) {
                                append(formatHoursMins(state.todayMinutes))
                            }
                        },
                        fontSize = 11.sp,
                        lineHeight = 13.sp
                    )
                }
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                AnimatedFlamePill(
                    streak = state.currentStreak,
                    tier = state.streakFlameTier
                )

                val alertBg = if (notificationsGranted) p.accent.copy(alpha = 0.16f) else p.cardAlt
                val alertBorder = if (notificationsGranted) p.accent.copy(alpha = 0.48f) else p.border
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(alertBg)
                        .border(BorderStroke(1.dp, alertBorder), RoundedCornerShape(50))
                        .clickable { onRequestAlerts() }
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = if (notificationsGranted) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                        contentDescription = "Alerts",
                        tint = if (notificationsGranted) p.accent else p.textMuted,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = if (notificationsGranted) "Alerts On" else "Alerts",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (notificationsGranted) p.accent else p.textPrimary,
                        maxLines = 1
                    )
                }

                Box(
                    modifier = Modifier
                        .size(30.dp)
                        .clip(CircleShape)
                        .background(p.cardAlt)
                        .border(BorderStroke(1.dp, p.border), CircleShape)
                        .clickable { onOpenSettings() },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        tint = p.textPrimary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

        // Row 2: XP Strip (Level name, PRO badge, progress bar, lifetime XP, Daily XP: X / 400, balance, Shop button)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 1.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Text(
                            text = "Lv ${lvl.level} · ${lvl.name}",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = p.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (state.isPro) {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(Brush.linearGradient(listOf(Color(0xFFF59E0B), Color(0xFFEF4444))))
                                    .padding(horizontal = 5.dp, vertical = 1.dp)
                            ) {
                                Text("PRO", fontSize = 9.sp, fontWeight = FontWeight.ExtraBold, color = Color.White)
                            }
                        }
                    }
                    Text(
                        text = "${state.totalXp} XP · Daily XP: ${state.effectiveDailyXp} / ${XpConfig.DAILY_CAP}",
                        fontSize = 10.sp,
                        color = p.textMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(50))
                        .background(p.textMuted.copy(alpha = 0.18f))
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(levelProgress.coerceAtLeast(0.03f))
                            .height(5.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Brush.horizontalGradient(listOf(p.accent, p.accent2)))
                    )
                }
            }

            // Spendable Balance + Shop Shortcut
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(p.accent.copy(alpha = 0.16f))
                    .border(BorderStroke(1.dp, p.accent.copy(alpha = 0.42f)), RoundedCornerShape(50))
                    .clickable { onOpenShop() }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.ShoppingBag,
                    contentDescription = "XP Shop",
                    tint = p.accent,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = "${state.spendableXp} XP",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = p.accent
                )
            }
        }
    }
}

/**
 * Realistic animated flame streak pill supporting Tiers 0..4 with flickering ember core.
 */
@Composable
fun AnimatedFlamePill(
    streak: Int,
    tier: Int,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val tr = rememberInfiniteTransition(label = "flame")
    val flicker by tr.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900 + (4 - tier) * 180, easing = LinearEasing), RepeatMode.Restart),
        label = "flicker"
    )

    val outerColor = when (tier) {
        0 -> Color(0xFF64748B)
        1 -> Color(0xFFF97316)
        2 -> Color(0xFFEF4444)
        3 -> Color(0xFFEC4899)
        else -> Color(0xFFA855F7)
    }
    val innerColor = when (tier) {
        0 -> Color(0xFF94A3B8)
        1 -> Color(0xFFFDE047)
        2 -> Color(0xFFFBBF24)
        3 -> Color(0xFFFDE68A)
        else -> Color(0xFF67E8F9)
    }

    Row(
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(if (tier == 0) p.cardBg else outerColor.copy(alpha = 0.16f))
            .border(BorderStroke(1.dp, if (tier == 0) p.border else outerColor.copy(alpha = 0.50f)), RoundedCornerShape(50))
            .padding(horizontal = 9.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Canvas(modifier = Modifier.size(16.dp)) {
            val w = size.width
            val h = size.height
            val sway = if (tier == 0) 0f else sin(flicker * 2f * PI.toFloat()) * w * (0.06f + tier * 0.015f)
            val lift = if (tier == 0) 0f else sin(flicker * 4f * PI.toFloat()) * h * 0.04f

            if (tier >= 2) {
                drawCircle(
                    color = outerColor.copy(alpha = 0.25f + tier * 0.05f),
                    radius = w * 0.52f,
                    center = Offset(w * 0.5f, h * 0.58f)
                )
            }
            val outer = Path().apply {
                moveTo(w * 0.5f, h * 0.92f)
                cubicTo(w * 0.10f, h * 0.85f, w * 0.12f, h * 0.42f, w * 0.50f + sway, h * 0.08f + lift)
                cubicTo(w * 0.88f, h * 0.42f, w * 0.90f, h * 0.85f, w * 0.5f, h * 0.92f)
                close()
            }
            drawPath(outer, outerColor)
            val inner = Path().apply {
                moveTo(w * 0.5f, h * 0.86f)
                cubicTo(w * 0.28f, h * 0.80f, w * 0.30f, h * 0.52f, w * 0.50f - sway * 0.4f, h * 0.34f + lift)
                cubicTo(w * 0.70f, h * 0.52f, w * 0.72f, h * 0.80f, w * 0.5f, h * 0.86f)
                close()
            }
            drawPath(inner, innerColor)
        }
        Text(
            text = "${streak}d",
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (tier == 0) p.textMuted else p.textPrimary
        )
    }
}
