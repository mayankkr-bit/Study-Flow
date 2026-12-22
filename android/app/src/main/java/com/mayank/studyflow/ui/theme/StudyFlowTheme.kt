package com.mayank.studyflow.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockFont
import com.mayank.studyflow.data.ThemePalette
import kotlin.math.sin

@Immutable
data class StudyFlowColors(
    val accent: Color,
    val accentSecondary: Color,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val auroraA: Color,
    val auroraB: Color,
    val surface: Color,
    val surfaceVariant: Color,
    val border: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val isLight: Boolean
)

val LocalStudyFlowColors = staticCompositionLocalOf {
    StudyFlowColors(
        accent = Color(0xFF14B8A6),
        accentSecondary = Color(0xFF38BDF8),
        bgTop = Color(0xFF061A2C),
        bgMid = Color(0xFF071122),
        bgBottom = Color(0xFF04070F),
        auroraA = Color(0x5514B8A6),
        auroraB = Color(0x4438BDF8),
        surface = Color(0xD80F172A),
        surfaceVariant = Color(0xCC1A2438),
        border = Color(0x28FFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textMuted = Color(0xFF94A3B8),
        isLight = false
    )
}

fun ClockFont.toFontFamily(): FontFamily = when (this) {
    ClockFont.SANS -> FontFamily.SansSerif
    ClockFont.MONO -> FontFamily.Monospace
    ClockFont.SERIF -> FontFamily.Serif
    ClockFont.DISPLAY -> FontFamily.SansSerif
    ClockFont.CURSIVE_CLASSIC -> FontFamily.Serif
}

private val AppTypography = Typography(
    displayLarge = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 48.sp, letterSpacing = (-1).sp),
    headlineMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold, fontSize = 24.sp),
    titleMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
    bodyMedium = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Normal, fontSize = 14.sp),
    labelSmall = TextStyle(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Medium, fontSize = 11.sp, letterSpacing = 0.2.sp)
)

@Composable
fun StudyFlowTheme(
    palette: ThemePalette,
    lightMode: Boolean,
    content: @Composable () -> Unit
) {
    val custom = if (lightMode) {
        StudyFlowColors(
            accent = palette.accent,
            accentSecondary = palette.accentSecondary,
            bgTop = Color(0xFFE0F2FE),
            bgMid = Color(0xFFF1F5F9),
            bgBottom = Color(0xFFE2E8F0),
            auroraA = palette.accent.copy(alpha = 0.22f),
            auroraB = palette.accentSecondary.copy(alpha = 0.20f),
            surface = Color(0xEEFFFFFF),
            surfaceVariant = Color(0xDDF1F5F9),
            border = Color(0x220F172A),
            textPrimary = Color(0xFF0F172A),
            textMuted = Color(0xFF475569),
            isLight = true
        )
    } else {
        StudyFlowColors(
            accent = palette.accent,
            accentSecondary = palette.accentSecondary,
            bgTop = palette.bgTop,
            bgMid = palette.bgMid,
            bgBottom = palette.bgBottom,
            auroraA = palette.auroraA,
            auroraB = palette.auroraB,
            surface = Color(0xD60E1526),
            surfaceVariant = Color(0xC8182236),
            border = Color(0x26FFFFFF),
            textPrimary = Color(0xFFF8FAFC),
            textMuted = Color(0xFF94A3B8),
            isLight = false
        )
    }

    val m3Scheme = if (lightMode) {
        lightColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = custom.bgBottom,
            surface = custom.surface,
            onPrimary = Color.White,
            onBackground = custom.textPrimary,
            onSurface = custom.textPrimary
        )
    } else {
        darkColorScheme(
            primary = palette.accent,
            secondary = palette.accentSecondary,
            background = custom.bgBottom,
            surface = custom.surface,
            onPrimary = Color.White,
            onBackground = custom.textPrimary,
            onSurface = custom.textPrimary
        )
    }

    CompositionLocalProvider(LocalStudyFlowColors provides custom) {
        MaterialTheme(colorScheme = m3Scheme, typography = AppTypography, content = content)
    }
}

/**
 * Rich flowing Midnight Aurora (Aurora Peaks) background with layered mountain silhouettes
 * and smooth GPU radial aurora ribbons — zero blur overhead, 60-120fps on all devices.
 */
@Composable
fun AuroraPeaksBackground(modifier: Modifier = Modifier) {
    val colors = LocalStudyFlowColors.current
    val anim = rememberInfiniteTransition(label = "aurora")
    val drift by anim.animateFloat(
        initialValue = 0f,
        targetValue = 6.28318f,
        animationSpec = infiniteRepeatable(tween(18000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )

    Canvas(modifier = modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height

        drawRect(
            brush = Brush.verticalGradient(
                listOf(colors.bgTop, colors.bgMid, colors.bgBottom)
            )
        )

        // Flowing upper aurora glow A
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraA, Color.Transparent),
                center = Offset(w * (0.20f + 0.08f * sin(drift)), h * 0.16f),
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = Offset(w * (0.20f + 0.08f * sin(drift)), h * 0.16f)
        )

        // Flowing upper aurora glow B
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraB, Color.Transparent),
                center = Offset(w * (0.82f - 0.07f * sin(drift * 0.8f)), h * 0.28f),
                radius = w * 0.78f
            ),
            radius = w * 0.78f,
            center = Offset(w * (0.82f - 0.07f * sin(drift * 0.8f)), h * 0.28f)
        )

        // Distant Aurora Peaks silhouette (far range)
        val peakFar = Path().apply {
            moveTo(0f, h * 0.72f)
            lineTo(w * 0.16f, h * 0.62f)
            lineTo(w * 0.34f, h * 0.68f)
            lineTo(w * 0.56f, h * 0.58f)
            lineTo(w * 0.78f, h * 0.66f)
            lineTo(w, h * 0.60f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = peakFar,
            color = if (colors.isLight) Color(0x180F172A) else Color(0x300D223B)
        )

        // Foreground Aurora Peaks silhouette (near range)
        val peakNear = Path().apply {
            moveTo(0f, h * 0.80f)
            lineTo(w * 0.24f, h * 0.70f)
            lineTo(w * 0.44f, h * 0.77f)
            lineTo(w * 0.68f, h * 0.69f)
            lineTo(w * 0.88f, h * 0.76f)
            lineTo(w, h * 0.73f)
            lineTo(w, h)
            lineTo(0f, h)
            close()
        }
        drawPath(
            path = peakNear,
            color = if (colors.isLight) Color(0x220F172A) else Color(0x55060B16)
        )
    }
}

/**
 * YouTube-style corner-spread radial gradient pill button (matches original #sf-polish-css).
 */
@Composable
fun CornerSpreadPill(
    isPrimary: Boolean = false,
    isSelected: Boolean = false,
    cornerRadius: Dp = 999.dp,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    contentAlignment: Alignment = Alignment.Center,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = LocalStudyFlowColors.current
    val shape = RoundedCornerShape(cornerRadius)

    val brush = when {
        isPrimary -> Brush.linearGradient(
            colors = listOf(
                colors.accent,
                colors.accentSecondary.copy(alpha = 0.92f),
                if (colors.isLight) Color(0xFF0F172A).copy(alpha = 0.88f) else Color(0xFF0F172A).copy(alpha = 0.86f)
            ),
            start = Offset(0f, 0f),
            end = Offset(520f, 220f)
        )
        isSelected -> Brush.linearGradient(
            colors = listOf(
                colors.accent.copy(alpha = if (colors.isLight) 0.42f else 0.78f),
                colors.accentSecondary.copy(alpha = if (colors.isLight) 0.24f else 0.36f),
                if (colors.isLight) Color(0xFFF1F5F9) else Color(0xE8131A29)
            ),
            start = Offset(0f, 0f),
            end = Offset(340f, 160f)
        )
        else -> Brush.linearGradient(
            colors = listOf(
                colors.accent.copy(alpha = if (colors.isLight) 0.16f else 0.24f),
                if (colors.isLight) Color(0xF5F8FAFC) else Color(0xE61A202F),
                if (colors.isLight) Color(0xFFE2E8F0) else Color(0xF5111520)
            ),
            start = Offset(0f, 0f),
            end = Offset(300f, 160f)
        )
    }

    val borderColor = when {
        isPrimary -> Color.White.copy(alpha = 0.34f)
        isSelected -> colors.accent
        else -> colors.border
    }

    Box(
        modifier = modifier
            .clip(shape)
            .background(brush)
            .border(1.dp, borderColor, shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = contentAlignment,
        content = content
    )
}
