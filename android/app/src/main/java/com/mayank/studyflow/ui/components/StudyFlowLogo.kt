package com.mayank.studyflow.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Unified StudyFlow Owl Mascot vector logo (deep royal purple rounded square,
 * lavender-and-white owl, dark purple graduation cap, and tassel gold cord/beak).
 */
@Composable
fun StudyFlowLogo(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier
) {
    Canvas(modifier = modifier.size(size)) {
        val w = this.size.width
        val h = this.size.height
        val cx = w * 0.50f

        val bgTop = Color(0xFF4C1D95)
        val bgMid = Color(0xFF311075)
        val bgBottom = Color(0xFF1F0B4F)
        val lavenderLight = Color(0xFFDCD3FF)
        val lavender = Color(0xFFC4B5FD)
        val lavenderDeep = Color(0xFF9F8CE8)
        val irisDark = Color(0xFF1E1240)
        val irisMid = Color(0xFF3D2468)
        val eyeRing = Color(0xFF5B3F9E)
        val capDark = Color(0xFF281854)
        val capTop = Color(0xFF5A498F)
        val capEdge = Color(0xFF3C2B70)
        val gold = Color(0xFFFBBF24)
        val goldDeep = Color(0xFFD97706)
        val white = Color.White

        // Deep royal purple rounded badge backing
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(bgTop, bgMid, bgBottom)
            ),
            topLeft = Offset.Zero,
            size = Size(w, h),
            cornerRadius = CornerRadius(w * 0.24f, w * 0.24f)
        )

        // Subtle violet center glow behind the owl
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(Color(0xFF8B5CF6).copy(alpha = 0.36f), Color.Transparent),
                center = Offset(cx, h * 0.56f),
                radius = w * 0.46f
            ),
            radius = w * 0.46f,
            center = Offset(cx, h * 0.56f)
        )

        // Owl head & ear tufts (lavender silhouette)
        val headPath = Path().apply {
            // Left ear tuft
            moveTo(cx - w * 0.20f, h * 0.36f)
            quadraticTo(cx - w * 0.34f, h * 0.29f, cx - w * 0.36f, h * 0.22f)
            quadraticTo(cx - w * 0.39f, h * 0.31f, cx - w * 0.33f, h * 0.41f)
            // Left cheek flare
            quadraticTo(cx - w * 0.37f, h * 0.52f, cx - w * 0.38f, h * 0.58f)
            quadraticTo(cx - w * 0.34f, h * 0.59f, cx - w * 0.32f, h * 0.65f)
            // Left lower body taper to chest tip
            quadraticTo(cx - w * 0.24f, h * 0.78f, cx - w * 0.11f, h * 0.84f)
            quadraticTo(cx - w * 0.04f, h * 0.90f, cx, h * 0.91f)
            quadraticTo(cx + w * 0.04f, h * 0.90f, cx + w * 0.11f, h * 0.84f)
            // Right lower body taper
            quadraticTo(cx + w * 0.24f, h * 0.78f, cx + w * 0.32f, h * 0.65f)
            quadraticTo(cx + w * 0.34f, h * 0.59f, cx + w * 0.38f, h * 0.58f)
            quadraticTo(cx + w * 0.37f, h * 0.52f, cx + w * 0.33f, h * 0.41f)
            // Right ear tuft
            quadraticTo(cx + w * 0.39f, h * 0.31f, cx + w * 0.36f, h * 0.22f)
            quadraticTo(cx + w * 0.34f, h * 0.29f, cx + w * 0.20f, h * 0.36f)
            // Crown arch
            quadraticTo(cx, h * 0.31f, cx - w * 0.20f, h * 0.36f)
            close()
        }
        drawPath(
            path = headPath,
            brush = Brush.verticalGradient(
                colors = listOf(lavenderLight, lavender, lavenderDeep),
                startY = h * 0.22f,
                endY = h * 0.91f
            )
        )

        // Crisp white heart-shaped facial disc
        val faceDisc = Path().apply {
            moveTo(cx, h * 0.47f)
            cubicTo(cx - w * 0.09f, h * 0.37f, cx - w * 0.31f, h * 0.39f, cx - w * 0.30f, h * 0.56f)
            quadraticTo(cx - w * 0.29f, h * 0.70f, cx - w * 0.12f, h * 0.72f)
            quadraticTo(cx, h * 0.74f, cx, h * 0.74f)
            quadraticTo(cx, h * 0.74f, cx + w * 0.12f, h * 0.72f)
            quadraticTo(cx + w * 0.29f, h * 0.70f, cx + w * 0.30f, h * 0.56f)
            cubicTo(cx + w * 0.31f, h * 0.39f, cx + w * 0.09f, h * 0.37f, cx, h * 0.47f)
            close()
        }
        drawPath(path = faceDisc, color = white)

        // White chest plumage tuft
        val chestPath = Path().apply {
            moveTo(cx - w * 0.20f, h * 0.71f)
            quadraticTo(cx - w * 0.16f, h * 0.81f, cx - w * 0.08f, h * 0.84f)
            quadraticTo(cx, h * 0.91f, cx + w * 0.08f, h * 0.84f)
            quadraticTo(cx + w * 0.16f, h * 0.81f, cx + w * 0.20f, h * 0.71f)
            quadraticTo(cx, h * 0.77f, cx - w * 0.20f, h * 0.71f)
            close()
        }
        drawPath(
            path = chestPath,
            brush = Brush.verticalGradient(
                colors = listOf(white, Color(0xFFEDE9FE)),
                startY = h * 0.71f,
                endY = h * 0.91f
            )
        )

        // Expressive dark glossy eyes with soft violet rings
        val eyeY = h * 0.55f
        val eyeOffsetX = w * 0.155f
        val eyeOuterR = w * 0.118f
        val eyeInnerR = w * 0.088f
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * eyeOffsetX
            drawCircle(
                color = eyeRing,
                radius = eyeOuterR,
                center = Offset(ex, eyeY),
                style = Stroke(width = (w * 0.022f).coerceAtLeast(1f))
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(irisMid, irisDark),
                    center = Offset(ex, eyeY + eyeInnerR * 0.18f),
                    radius = eyeInnerR
                ),
                radius = eyeInnerR,
                center = Offset(ex, eyeY)
            )
            // Primary white catchlight
            drawCircle(
                color = white,
                radius = eyeInnerR * 0.30f,
                center = Offset(ex - eyeInnerR * 0.28f, eyeY - eyeInnerR * 0.26f)
            )
            // Warm subtle lower bounce highlight
            drawCircle(
                color = Color(0xFFFDE68A).copy(alpha = 0.72f),
                radius = eyeInnerR * 0.13f,
                center = Offset(ex + eyeInnerR * 0.32f, eyeY + eyeInnerR * 0.34f)
            )
        }

        // Golden sculpted beak
        val beakPath = Path().apply {
            moveTo(cx, h * 0.555f)
            cubicTo(cx + w * 0.055f, h * 0.555f, cx + w * 0.06f, h * 0.635f, cx, h * 0.695f)
            cubicTo(cx - w * 0.06f, h * 0.635f, cx - w * 0.055f, h * 0.555f, cx, h * 0.555f)
            close()
        }
        drawPath(
            path = beakPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE047), gold, goldDeep),
                startY = h * 0.555f,
                endY = h * 0.695f
            )
        )

        // Graduation cap base skullcap band
        val capBand = Path().apply {
            moveTo(cx - w * 0.15f, h * 0.22f)
            lineTo(cx + w * 0.15f, h * 0.22f)
            lineTo(cx + w * 0.175f, h * 0.315f)
            quadraticTo(cx, h * 0.355f, cx - w * 0.175f, h * 0.315f)
            close()
        }
        drawPath(path = capBand, color = capDark)

        // Graduation cap diamond mortarboard
        val capBoard = Path().apply {
            moveTo(cx, h * 0.085f)
            lineTo(cx + w * 0.265f, h * 0.185f)
            lineTo(cx, h * 0.285f)
            lineTo(cx - w * 0.265f, h * 0.185f)
            close()
        }
        drawPath(
            path = capBoard,
            brush = Brush.linearGradient(
                colors = listOf(capTop, capEdge, capDark),
                start = Offset(cx - w * 0.22f, h * 0.10f),
                end = Offset(cx + w * 0.22f, h * 0.28f)
            )
        )
        // Subtle bevel rim on mortarboard
        drawPath(
            path = capBoard,
            color = Color(0xFFA78BFA).copy(alpha = 0.28f),
            style = Stroke(width = (w * 0.012f).coerceAtLeast(0.6f))
        )

        // Tassel gold button, cord, and hanging tassel
        drawCircle(
            color = gold,
            radius = (w * 0.024f).coerceAtLeast(1f),
            center = Offset(cx, h * 0.182f)
        )
        val cordPath = Path().apply {
            moveTo(cx, h * 0.182f)
            lineTo(cx + w * 0.19f, h * 0.205f)
            quadraticTo(cx + w * 0.21f, h * 0.21f, cx + w * 0.21f, h * 0.265f)
            lineTo(cx + w * 0.21f, h * 0.30f)
        }
        drawPath(
            path = cordPath,
            color = gold,
            style = Stroke(width = (w * 0.020f).coerceAtLeast(0.9f), cap = StrokeCap.Round)
        )
        val tasselPath = Path().apply {
            moveTo(cx + w * 0.21f, h * 0.295f)
            lineTo(cx + w * 0.238f, h * 0.365f)
            lineTo(cx + w * 0.182f, h * 0.365f)
            close()
        }
        drawPath(
            path = tasselPath,
            brush = Brush.verticalGradient(
                colors = listOf(Color(0xFFFDE047), gold, goldDeep),
                startY = h * 0.295f,
                endY = h * 0.365f
            )
        )
    }
}

/**
 * Unified StudyFlow wordmark: "Study" in crisp white (or provided studyColor) + "Flow" in Royal Violet #8B5CF6.
 */
@Composable
fun StudyFlowWordmark(
    fontSize: TextUnit = 18.sp,
    studyColor: Color = Color.White,
    flowColor: Color = Color(0xFF8B5CF6),
    modifier: Modifier = Modifier
) {
    Text(
        text = buildAnnotatedString {
            withStyle(SpanStyle(color = studyColor, fontWeight = FontWeight.ExtraBold)) {
                append("Study")
            }
            withStyle(SpanStyle(color = flowColor, fontWeight = FontWeight.ExtraBold)) {
                append("Flow")
            }
        },
        fontSize = fontSize,
        letterSpacing = (-0.5).sp,
        maxLines = 1,
        softWrap = false,
        overflow = TextOverflow.Clip,
        modifier = modifier
    )
}
