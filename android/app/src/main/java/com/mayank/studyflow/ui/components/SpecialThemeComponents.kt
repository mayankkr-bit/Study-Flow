package com.mayank.studyflow.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.ui.theme.LocalAnimationsActive
import com.mayank.studyflow.ui.theme.PersonalizationCatalog
import kotlinx.coroutines.delay

/**
 * Formats remaining milliseconds as a clean compact countdown ("Xd Yh Zm" or "Xh Ym Zs").
 */
fun formatOfferCountdown(remainingMs: Long, prefix: String = "Ends in "): String {
    if (remainingMs <= 0L) return "Offer ended"
    val totalSec = remainingMs / 1000L
    val days = totalSec / 86_400L
    val hours = (totalSec % 86_400L) / 3_600L
    val mins = (totalSec % 3_600L) / 60L
    val secs = totalSec % 60L
    return when {
        days > 0L -> "${prefix}${days}d ${hours}h ${mins}m"
        hours > 0L -> "${prefix}${hours}h ${mins}m ${secs}s"
        else -> "${prefix}${mins}m ${secs}s"
    }
}

/**
 * Self-contained live ticking countdown text.
 * Runs its own coroutine timer strictly inside this leaf composable so parent cards never recompose.
 */
@Composable
fun OfferCountdownText(
    deadlineMs: Long = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
    prefix: String = "Ends in ",
    color: Color = Color(0xFFFDE68A),
    fontSize: TextUnit = 10.sp,
    fontWeight: FontWeight = FontWeight.Bold,
    modifier: Modifier = Modifier,
    onExpired: (() -> Unit)? = null
) {
    var nowMs by remember(deadlineMs) { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(deadlineMs) {
        while (true) {
            val current = System.currentTimeMillis()
            nowMs = current
            val remaining = deadlineMs - current
            if (remaining <= 0L) {
                onExpired?.invoke()
                break
            }
            // Tick every 1s under 24h for crisp urgency, or every 30s when >24h to preserve battery
            delay(if (remaining < 86_400_000L) 1_000L else 30_000L)
        }
    }
    val remaining = (deadlineMs - nowMs).coerceAtLeast(0L)
    Text(
        text = formatOfferCountdown(remaining, prefix = prefix),
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Ellipsis,
        modifier = modifier
    )
}

/**
 * Sleek shining "LIMITED" plate with an animated diagonal metallic shimmer sweep.
 * The InfiniteTransition only runs while this plate is on-screen and animations are enabled.
 */
@Composable
fun LimitedEditionPlate(
    modifier: Modifier = Modifier,
    label: String = "LIMITED",
    compact: Boolean = false
) {
    val animationsActive = LocalAnimationsActive.current
    val shimmerProgress = if (animationsActive) {
        val transition = rememberInfiniteTransition(label = "limitedPlateShimmer")
        transition.animateFloat(
            initialValue = -1.2f,
            targetValue = 2.2f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2_400, delayMillis = 900, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Restart
            ),
            label = "limitedSweep"
        )
    } else {
        remember { mutableStateOf(0.5f) }
    }

    val shape = RoundedCornerShape(if (compact) 6.dp else 8.dp)
    val baseBrush = Brush.linearGradient(
        colors = listOf(Color(0xFFB45309), Color(0xFFF59E0B), Color(0xFFFDE68A), Color(0xFFD97706))
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseBrush)
            .border(
                width = 0.7.dp,
                color = Color(0xFFFFFBEB).copy(alpha = 0.72f),
                shape = shape
            )
            .drawWithContent {
                drawContent()
                val p = shimmerProgress.value
                val w = size.width
                val h = size.height
                val band = w * 0.48f
                val startX = p * (w + band) - band
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(
                            Color.Transparent,
                            Color.White.copy(alpha = 0.62f),
                            Color.Transparent
                        ),
                        start = Offset(startX, 0f),
                        end = Offset(startX + band, h)
                    )
                )
            }
            .padding(
                horizontal = if (compact) 5.dp else 8.dp,
                vertical = if (compact) 2.dp else 3.dp
            ),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color(0xFF1E1402),
            fontSize = if (compact) 7.5.sp else 9.sp,
            fontWeight = FontWeight.Black,
            letterSpacing = if (compact) 0.5.sp else 0.9.sp,
            maxLines = 1,
            softWrap = false
        )
    }
}

/**
 * Single Source of Truth showcase & unlock modal for the limited-edition Midnight Frost 2027 set.
 * Opened from every entry point: promo banner, Shop card, Themes, Wallpapers, Accents, Clock Styles,
 * and StudyBuddy Design/Skin pickers.
 *
 * Intentionally contains NO Redeem Code / VIP code input (kept discreetly in Settings -> About/Support).
 */
@Composable
fun SpecialThemeDetailDialog(
    state: StudyFlowUiState,
    notice: String?,
    onDismiss: () -> Unit,
    onUnlock: () -> Unit,
    onEquip: () -> Unit
) {
    val bundleUnlocked = PersonalizationCatalog.isNewYearSetUnlocked(state.personalization)
    val bundleAvailable = PersonalizationCatalog.isNewYearSetAvailable(state.personalization)
    val reqStatus = remember(
        state.spendableXp,
        state.sessionHistory.size,
        state.sessionsToday,
        state.streakDays,
        state.insights.longestStreakDays,
        state.tasks
    ) {
        PersonalizationCatalog.newYearRequirementStatus(state)
    }

    var entered by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { entered = true }
    val scale by animateFloatAsState(
        targetValue = if (entered) 1f else 0.93f,
        animationSpec = spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
        label = "specialModalScale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (entered) 1f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "specialModalAlpha"
    )

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    this.alpha = alpha
                }
        ) {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = Color(0xFF0A1222),
                border = BorderStroke(1.2.dp, Color(0xFF7DD3FC).copy(alpha = 0.52f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 18.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Header bar with shining LIMITED plate + close button
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            LimitedEditionPlate(label = "LIMITED")
                            Text(
                                text = "NEW YEAR 2027",
                                color = Color(0xFF7DD3FC),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF17233B))
                                .clickable { onDismiss() },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close",
                                tint = Color(0xFFCBD5E1),
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }

                    // Hero showcase banner
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(20.dp))
                            .background(
                                Brush.linearGradient(
                                    colors = listOf(Color(0xFF0F1D36), Color(0xFF162B4D), Color(0xFF0A1529))
                                )
                            )
                            .border(1.dp, Color(0xFFF59E0B).copy(alpha = 0.35f), RoundedCornerShape(20.dp))
                            .padding(vertical = 14.dp, horizontal = 14.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            BuddyRobotAvatar(
                                skinId = PersonalizationCatalog.NEW_YEAR_2027_THEME_ID,
                                designId = "winter_scarf",
                                isExcited = true,
                                level = state.rankInfo.level,
                                modifier = Modifier.size(72.dp)
                            )
                            Text(
                                text = "Midnight Frost 2027",
                                color = Color(0xFFF8FAFC),
                                fontSize = 19.sp,
                                fontWeight = FontWeight.ExtraBold,
                                textAlign = TextAlign.Center
                            )
                            if (bundleUnlocked) {
                                Text(
                                    text = "Permanently unlocked in your collection",
                                    color = Color(0xFF34D399),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    textAlign = TextAlign.Center
                                )
                            } else {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Schedule,
                                        contentDescription = null,
                                        tint = Color(0xFFFDE68A),
                                        modifier = Modifier.size(13.dp)
                                    )
                                    OfferCountdownText(
                                        deadlineMs = PersonalizationCatalog.NEW_YEAR_2027_DEADLINE_MS,
                                        prefix = "Ends in ",
                                        color = Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = "Available until 10 Jan 2027, 11:59 PM IST",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.8.sp
                                )
                            }
                        }
                    }

                    // Included Bundle Items grid
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "INCLUDED IN THIS SET",
                            color = Color(0xFF94A3B8),
                            fontSize = 9.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BundleItemTile(
                                icon = Icons.Rounded.Palette,
                                title = "Dark & Light Theme",
                                subtitle = "Midnight & Frost Gold",
                                tint = Color(0xFF7DD3FC),
                                modifier = Modifier.weight(1f)
                            )
                            BundleItemTile(
                                icon = Icons.Rounded.Timer,
                                title = "Solar Horizon",
                                subtitle = "Exclusive Clock Style",
                                tint = Color(0xFFFDE68A),
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BundleItemTile(
                                icon = Icons.Rounded.SmartToy,
                                title = "Winter Scarf Buddy",
                                subtitle = "Design + Frost Skin",
                                tint = Color(0xFF34D399),
                                modifier = Modifier.weight(1f)
                            )
                            BundleItemTile(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Snowfall Backdrop",
                                subtitle = "Live Winter Effects",
                                tint = Color(0xFFC084FC),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Requirements checklist (hidden once unlocked!)
                    if (!bundleUnlocked) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0xFF131F36))
                                .border(1.dp, Color(0xFF233554), RoundedCornerShape(16.dp))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "UNLOCK REQUIREMENTS",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.7.sp
                                )
                                Text(
                                    text = "${reqStatus.metCount}/4 done",
                                    color = if (reqStatus.allMet) Color(0xFF34D399) else Color(0xFFFDE68A),
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            val checklist = listOf(
                                Triple("1,200 Spendable XP", "${reqStatus.xpCurrent}/${reqStatus.xpRequired}", reqStatus.xpMet),
                                Triple("5 Focus Sessions", "${reqStatus.sessionsCurrent}/${reqStatus.sessionsRequired}", reqStatus.sessionsMet),
                                Triple("3-Day Study Streak", "${reqStatus.streakCurrent}/${reqStatus.streakRequired}", reqStatus.streakMet),
                                Triple("5 Completed Tasks", "${reqStatus.tasksCurrent}/${reqStatus.tasksRequired}", reqStatus.tasksMet)
                            )
                            checklist.forEach { (label, progress, met) ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (met) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                                            contentDescription = null,
                                            tint = if (met) Color(0xFF34D399) else Color(0xFF64748B),
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = label,
                                            color = if (met) Color(0xFFF8FAFC) else Color(0xFFCBD5E1),
                                            fontSize = 11.5.sp,
                                            fontWeight = if (met) FontWeight.SemiBold else FontWeight.Normal
                                        )
                                    }
                                    Text(
                                        text = progress,
                                        color = if (met) Color(0xFF34D399) else Color(0xFFFDE68A),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (!notice.isNullOrBlank()) {
                        Text(
                            text = notice,
                            color = Color(0xFFFB7185),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            textAlign = TextAlign.Center
                        )
                    }

                    // Primary CTA: Equip immediately if owned, otherwise Unlock when all 4 requirements met
                    val canClaim = bundleUnlocked || (bundleAvailable && reqStatus.allMet)
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = when {
                            bundleUnlocked -> Color(0xFF34D399)
                            canClaim -> Color(0xFFF59E0B)
                            else -> Color(0xFF243451)
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(15.dp))
                            .clickable {
                                if (bundleUnlocked) {
                                    onEquip()
                                } else {
                                    onUnlock()
                                }
                            }
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 13.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = when {
                                    bundleUnlocked -> "Equip Full Set"
                                    !bundleAvailable -> "Offer Ended"
                                    reqStatus.allMet -> "Unlock Set (${PersonalizationCatalog.NEW_YEAR_2027_COST_XP} XP)"
                                    else -> "Complete Goals (${reqStatus.metCount}/4)"
                                },
                                color = if (canClaim) Color(0xFF060B16) else Color(0xFFCBD5E1),
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.ExtraBold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BundleItemTile(
    icon: ImageVector,
    title: String,
    subtitle: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(13.dp),
        color = Color(0xFF131F36),
        border = BorderStroke(0.9.dp, Color(0xFF233554)),
        modifier = modifier
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(15.dp)
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    color = Color(0xFFF1F5F9),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    color = Color(0xFF94A3B8),
                    fontSize = 9.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
