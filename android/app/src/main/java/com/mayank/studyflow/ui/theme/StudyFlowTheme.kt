package com.mayank.studyflow.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ThemePalette

@Immutable
data class StudyFlowColors(
    val accent: Color,
    val accentSecondary: Color,
    val bgTop: Color,
    val bgBottom: Color,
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
        bgTop = Color(0xFF061626),
        bgBottom = Color(0xFF070A12),
        surface = Color(0xFF111827),
        surfaceVariant = Color(0xFF1E293B),
        border = Color(0x24FFFFFF),
        textPrimary = Color(0xFFF8FAFC),
        textMuted = Color(0xFF94A3B8),
        isLight = false
    )
}

private val AppTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 48.sp,
        letterSpacing = (-1).sp
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 24.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        letterSpacing = 0.2.sp
    )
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
            bgTop = Color(0xFFF1F5F9),
            bgBottom = Color(0xFFE2E8F0),
            surface = Color(0xFFFFFFFF),
            surfaceVariant = Color(0xFFF1F5F9),
            border = Color(0x1F0F172A),
            textPrimary = Color(0xFF0F172A),
            textMuted = Color(0xFF475569),
            isLight = true
        )
    } else {
        StudyFlowColors(
            accent = palette.accent,
            accentSecondary = palette.accentSecondary,
            bgTop = palette.bgTop,
            bgBottom = palette.bgBottom,
            surface = Color(0xFF101624),
            surfaceVariant = Color(0xFF1A2234),
            border = Color(0x22FFFFFF),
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
        MaterialTheme(
            colorScheme = m3Scheme,
            typography = AppTypography,
            content = content
        )
    }
}
