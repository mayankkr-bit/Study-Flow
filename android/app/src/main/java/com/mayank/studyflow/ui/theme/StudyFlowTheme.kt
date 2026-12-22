package com.mayank.studyflow.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class StudyFlowColors(
    val bgPrimary: Color,
    val bgSecondary: Color,
    val cardSurface: Color,
    val cardSurfaceElevated: Color,
    val cardBorder: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentStart: Color,
    val accentEnd: Color,
    val pillBg: Color,
    val pillActiveBg: Color,
    val danger: Color,
    val success: Color,
    val warning: Color,
    val bannerBg: Color,
    val auroraA: Color,
    val auroraB: Color,
    val auroraC: Color,
    val isDark: Boolean
)

val MidnightAuroraDarkColors = StudyFlowColors(
    bgPrimary = Color(0xFF060912),
    bgSecondary = Color(0xFF0B1020),
    cardSurface = Color(0xCC131A2C),
    cardSurfaceElevated = Color(0xE01A233A),
    cardBorder = Color(0x1FFFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFF94A3B8),
    accentStart = Color(0xFFF43F5E),
    accentEnd = Color(0xFFDE082C),
    pillBg = Color(0x1AFFFFFF),
    pillActiveBg = Color(0x2BF43F5E),
    danger = Color(0xFFFB7185),
    success = Color(0xFF34D399),
    warning = Color(0xFFFBBF24),
    bannerBg = Color(0xFF090D18),
    auroraA = Color(0xFF0EA5E9),
    auroraB = Color(0xFF6366F1),
    auroraC = Color(0xFFF43F5E),
    isDark = true
)

val CleanLightGlassColors = StudyFlowColors(
    bgPrimary = Color(0xFFF3F6FC),
    bgSecondary = Color(0xFFE7EEF9),
    cardSurface = Color(0xE6FFFFFF),
    cardSurfaceElevated = Color(0xF5FFFFFF),
    cardBorder = Color(0x1C0F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accentStart = Color(0xFFF43F5E),
    accentEnd = Color(0xFFBE123C),
    pillBg = Color(0x0F0F172A),
    pillActiveBg = Color(0x1FE11D48),
    danger = Color(0xFFE11D48),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    bannerBg = Color(0xFFEBF0F8),
    auroraA = Color(0xFF38BDF8),
    auroraB = Color(0xFF818CF8),
    auroraC = Color(0xFFFB7185),
    isDark = false
)

val LocalStudyFlowColors = staticCompositionLocalOf { MidnightAuroraDarkColors }

object StudyFlowTheme {
    val colors: StudyFlowColors
        @Composable get() = LocalStudyFlowColors.current
}

private val StudyFlowTypography = Typography(
    headlineLarge = TextStyle(
        fontSize = 26.sp,
        lineHeight = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 20.sp,
        lineHeight = 26.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 15.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.1).sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        lineHeight = 20.sp,
        fontWeight = FontWeight.Normal
    ),
    bodySmall = TextStyle(
        fontSize = 12.sp,
        lineHeight = 16.sp,
        fontWeight = FontWeight.Normal
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        lineHeight = 15.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    ),
    labelSmall = TextStyle(
        fontSize = 10.sp,
        lineHeight = 12.sp,
        fontWeight = FontWeight.Medium,
        letterSpacing = 0.1.sp
    )
)

@Composable
fun StudyFlowTheme(
    isDarkTheme: Boolean,
    content: @Composable () -> Unit
) {
    val target = if (isDarkTheme) MidnightAuroraDarkColors else CleanLightGlassColors
    val animSpec = tween<Color>(durationMillis = 280, easing = FastOutSlowInEasing)

    val bgPrimary by animateColorAsState(target.bgPrimary, animSpec, label = "bgPrimary")
    val bgSecondary by animateColorAsState(target.bgSecondary, animSpec, label = "bgSecondary")
    val cardSurface by animateColorAsState(target.cardSurface, animSpec, label = "cardSurface")
    val cardSurfaceElevated by animateColorAsState(target.cardSurfaceElevated, animSpec, label = "cardElevated")
    val cardBorder by animateColorAsState(target.cardBorder, animSpec, label = "cardBorder")
    val textPrimary by animateColorAsState(target.textPrimary, animSpec, label = "textPrimary")
    val textSecondary by animateColorAsState(target.textSecondary, animSpec, label = "textSecondary")
    val pillBg by animateColorAsState(target.pillBg, animSpec, label = "pillBg")
    val pillActiveBg by animateColorAsState(target.pillActiveBg, animSpec, label = "pillActiveBg")
    val bannerBg by animateColorAsState(target.bannerBg, animSpec, label = "bannerBg")

    val colors = target.copy(
        bgPrimary = bgPrimary,
        bgSecondary = bgSecondary,
        cardSurface = cardSurface,
        cardSurfaceElevated = cardSurfaceElevated,
        cardBorder = cardBorder,
        textPrimary = textPrimary,
        textSecondary = textSecondary,
        pillBg = pillBg,
        pillActiveBg = pillActiveBg,
        bannerBg = bannerBg
    )

    val materialScheme = if (isDarkTheme) {
        darkColorScheme(
            primary = colors.accentStart,
            onPrimary = Color.White,
            secondary = colors.auroraA,
            onSecondary = Color.White,
            background = colors.bgPrimary,
            onBackground = colors.textPrimary,
            surface = colors.cardSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.cardSurfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.cardBorder,
            error = colors.danger
        )
    } else {
        lightColorScheme(
            primary = colors.accentStart,
            onPrimary = Color.White,
            secondary = colors.auroraB,
            onSecondary = Color.White,
            background = colors.bgPrimary,
            onBackground = colors.textPrimary,
            surface = colors.cardSurface,
            onSurface = colors.textPrimary,
            surfaceVariant = colors.cardSurfaceElevated,
            onSurfaceVariant = colors.textSecondary,
            outline = colors.cardBorder,
            error = colors.danger
        )
    }

    CompositionLocalProvider(LocalStudyFlowColors provides colors) {
        MaterialTheme(
            colorScheme = materialScheme,
            typography = StudyFlowTypography,
            content = content
        )
    }
}

/**
 * Low-GPU-cost flowing Midnight Aurora radial glow backdrop clipped strictly inside its container.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier
) {
    val colors = StudyFlowTheme.colors
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 18_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )

    Canvas(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
    ) {
        val w = size.width
        val h = size.height

        // Base vertical gradient
        drawRect(
            brush = Brush.verticalGradient(
                colors = listOf(colors.bgSecondary, colors.bgPrimary, colors.bgSecondary)
            )
        )

        val alphaPrimary = if (colors.isDark) 0.16f else 0.18f
        val alphaSecondary = if (colors.isDark) 0.15f else 0.14f
        val alphaAccent = if (colors.isDark) 0.11f else 0.10f

        // Smooth top-left teal/sky aurora glow
        val c1 = Offset(
            x = w * (0.20f + 0.08f * cos(phase)),
            y = h * (0.14f + 0.05f * sin(phase))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraA.copy(alpha = alphaPrimary), Color.Transparent),
                center = c1,
                radius = w * 0.85f
            ),
            radius = w * 0.85f,
            center = c1
        )

        // Smooth mid-right indigo aurora glow
        val c2 = Offset(
            x = w * (0.82f + 0.07f * sin(phase * 0.9f)),
            y = h * (0.36f + 0.06f * cos(phase * 0.8f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraB.copy(alpha = alphaSecondary), Color.Transparent),
                center = c2,
                radius = w * 0.90f
            ),
            radius = w * 0.90f,
            center = c2
        )

        // Soft bottom crimson-rose ember glow
        val c3 = Offset(
            x = w * (0.50f + 0.12f * sin(phase + 1.4f)),
            y = h * (0.88f + 0.04f * cos(phase + 0.9f))
        )
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(colors.auroraC.copy(alpha = alphaAccent), Color.Transparent),
                center = c3,
                radius = w * 0.80f
            ),
            radius = w * 0.80f,
            center = c3
        )
    }
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(20.dp),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val colors = StudyFlowTheme.colors
    Surface(
        modifier = modifier,
        shape = shape,
        color = if (elevated) colors.cardSurfaceElevated else colors.cardSurface,
        contentColor = colors.textPrimary,
        border = BorderStroke(1.dp, colors.cardBorder),
        tonalElevation = 0.dp,
        shadowElevation = if (colors.isDark) 0.dp else 4.dp
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content
        )
    }
}

@Composable
fun GradientPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 10.dp,
    content: @Composable RowScope.() -> Unit
) {
    val colors = StudyFlowTheme.colors
    val haptic = LocalHapticFeedback.current
    val shape = RoundedCornerShape(50)
    val gradient = Brush.horizontalGradient(
        colors = listOf(colors.accentStart, colors.accentEnd)
    )

    Box(
        modifier = modifier
            .clip(shape)
            .background(if (enabled) gradient else Brush.horizontalGradient(listOf(colors.pillBg, colors.pillBg)))
            .clickable(
                enabled = enabled,
                interactionSource = remember { MutableInteractionSource() },
                indication = androidx.compose.material3.ripple(color = Color.White.copy(alpha = 0.25f))
            ) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(horizontal = horizontalPadding, vertical = verticalPadding),
        contentAlignment = Alignment.Center
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
