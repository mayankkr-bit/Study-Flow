package com.mayank.studyflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Pure Jetpack Compose Canvas Pomodoro tomato/dot indicator row (zero Unicode emojis).
 * Filled dots/tomatoes represent [completed] blocks; outlined dots represent remaining
 * out of [estimated]. Caps visible icons gracefully to keep rows ultra-compact.
 */
@Composable
fun PomodoroDotsRow(
    completed: Int,
    estimated: Int,
    filledColor: Color,
    emptyStrokeColor: Color,
    modifier: Modifier = Modifier,
    dotSize: Dp = 10.dp,
    maxVisibleIcons: Int = 6
) {
    val safeEst = estimated.coerceIn(1, 12)
    val safeDone = completed.coerceAtLeast(0)
    val totalToShow = maxOf(safeEst, safeDone).coerceAtMost(maxVisibleIcons)
    val showNumericOverflow = safeEst > maxVisibleIcons || safeDone > maxVisibleIcons

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(3.5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        for (i in 0 until totalToShow) {
            val isFilled = i < safeDone
            Canvas(modifier = Modifier.size(dotSize)) {
                val cx = size.width / 2f
                val cy = size.height * 0.56f
                val r = size.minDimension * 0.37f
                if (isFilled) {
                    // Subtle filled tomato body
                    drawCircle(
                        color = filledColor,
                        radius = r,
                        center = Offset(cx, cy)
                    )
                    // Minimal stem / leaf tick
                    val leaf = Path().apply {
                        moveTo(cx, cy - r * 0.85f)
                        lineTo(cx + r * 0.42f, cy - r * 1.18f)
                    }
                    drawPath(
                        path = leaf,
                        color = Color(0xFF34D399),
                        style = Stroke(width = (size.minDimension * 0.13f).coerceAtLeast(1f), cap = StrokeCap.Round)
                    )
                } else {
                    drawCircle(
                        color = emptyStrokeColor,
                        radius = r,
                        center = Offset(cx, cy),
                        style = Stroke(width = (size.minDimension * 0.13f).coerceAtLeast(1f))
                    )
                }
            }
        }
        if (showNumericOverflow) {
            Text(
                text = "$safeDone/$safeEst",
                color = filledColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
