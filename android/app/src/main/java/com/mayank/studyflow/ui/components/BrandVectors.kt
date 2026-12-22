package com.mayank.studyflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.HourglassBottom
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.MilitaryTech
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.TaskAlt
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrendingUp
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Custom crisp gradient Flame vector icon (replaces Unicode flame emojis everywhere).
 */
@Composable
fun StreakFlameVector(
    active: Boolean,
    size: Dp = 16.dp,
    inactiveTint: Color = Color(0xFF94A3B8),
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height

        val outerPath = Path().apply {
            moveTo(w * 0.50f, h * 0.06f)
            cubicTo(w * 0.62f, h * 0.24f, w * 0.88f, h * 0.36f, w * 0.86f, h * 0.64f)
            cubicTo(w * 0.84f, h * 0.85f, w * 0.69f, h * 0.96f, w * 0.50f, h * 0.96f)
            cubicTo(w * 0.30f, h * 0.96f, w * 0.14f, h * 0.84f, w * 0.14f, h * 0.63f)
            cubicTo(w * 0.14f, h * 0.44f, w * 0.28f, h * 0.35f, w * 0.30f, h * 0.22f)
            cubicTo(w * 0.34f, h * 0.29f, w * 0.36f, h * 0.36f, w * 0.38f, h * 0.40f)
            cubicTo(w * 0.44f, h * 0.28f, w * 0.46f, h * 0.16f, w * 0.50f, h * 0.06f)
            close()
        }

        if (active) {
            drawPath(
                path = outerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFB020),
                        Color(0xFFFF6A1A),
                        Color(0xFFF43F5E)
                    )
                )
            )
            val innerPath = Path().apply {
                moveTo(w * 0.50f, h * 0.44f)
                cubicTo(w * 0.60f, h * 0.54f, w * 0.68f, h * 0.62f, w * 0.66f, h * 0.74f)
                cubicTo(w * 0.64f, h * 0.84f, w * 0.58f, h * 0.89f, w * 0.50f, h * 0.89f)
                cubicTo(w * 0.42f, h * 0.89f, w * 0.35f, h * 0.83f, w * 0.35f, h * 0.73f)
                cubicTo(w * 0.35f, h * 0.60f, w * 0.44f, h * 0.54f, w * 0.50f, h * 0.44f)
                close()
            }
            drawPath(
                path = innerPath,
                brush = Brush.verticalGradient(
                    colors = listOf(
                        Color(0xFFFFF3B0),
                        Color(0xFFFBBF24)
                    )
                )
            )
        } else {
            drawPath(path = outerPath, color = inactiveTint.copy(alpha = 0.72f))
        }
    }
}

/**
 * Distinct crisp vector icon mapping for all 18 StudyFlow Badges (zero Unicode emojis).
 */
fun badgeVectorFor(badgeId: String): ImageVector = when (badgeId) {
    "first_step" -> Icons.Rounded.Timer
    "warm_up" -> Icons.Rounded.Schedule
    "hour_club" -> Icons.Rounded.HourglassBottom
    "deep_diver" -> Icons.Rounded.TrendingUp
    "marathoner" -> Icons.Rounded.MilitaryTech
    "centurion" -> Icons.Rounded.EmojiEvents
    "streak_3" -> Icons.Rounded.LocalFireDepartment
    "streak_7" -> Icons.Rounded.Bolt
    "streak_14" -> Icons.Rounded.Shield
    "streak_30" -> Icons.Rounded.WorkspacePremium
    "task_starter" -> Icons.Rounded.TaskAlt
    "task_finisher" -> Icons.Rounded.CheckCircle
    "task_master" -> Icons.Rounded.AutoAwesome
    "planner_pro" -> Icons.Rounded.CalendarMonth
    "subject_tag" -> Icons.Rounded.MenuBook
    "xp_250" -> Icons.Rounded.Star
    "xp_1000" -> Icons.Rounded.WorkspacePremium
    "daily_goal" -> Icons.Rounded.Flag
    else -> Icons.Rounded.EmojiEvents
}

/**
 * Distinct crisp vector icon mapping for Daily & Weekly Quests (zero Unicode emojis).
 */
fun questVectorFor(questId: String): ImageVector = when {
    questId.contains("focus") -> Icons.Rounded.Timer
    questId.contains("tasks") -> Icons.Rounded.TaskAlt
    questId.contains("streak") -> Icons.Rounded.LocalFireDepartment
    questId.contains("marathon") -> Icons.Rounded.EmojiEvents
    else -> Icons.Rounded.Star
}
