package com.mayank.studyflow.ui.theme

import androidx.compose.animation.animateColorAsState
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
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.material3.ripple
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.ClockFont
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
    cardSurfaceElevated = Color(0xE61A233A),
    cardBorder = Color(0x24FFFFFF),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    accentStart = Color(0xFFFF4D6D),
    accentEnd = Color(0xFFCF0632),
    pillBg = Color(0x1CFFFFFF),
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
    bgSecondary = Color(0xFFE6EEF9),
    cardSurface = Color(0xD1FFFFFF),
    cardSurfaceElevated = Color(0xE6FFFFFF),
    cardBorder = Color(0x1F0F172A),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF475569),
    accentStart = Color(0xFFFF4D6D),
    accentEnd = Color(0xFFBE123C),
    pillBg = Color(0x120F172A),
    pillActiveBg = Color(0x1FE11D48),
    danger = Color(0xFFE11D48),
    success = Color(0xFF059669),
    warning = Color(0xFFD97706),
    bannerBg = Color(0xFFE9EFF8),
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

/**
 * Maps all 6 StudyFlow clock fonts to crisp native typographic styles with tabular figures.
 */
fun ClockFont.toClockTextStyle(
    fontSize: TextUnit,
    color: Color
): TextStyle = when (this) {
    ClockFont.SANS -> TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = fontSize,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-1.2).sp,
        fontFeatureSettings = "tnum",
        color = color
    )
    ClockFont.MONO -> TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize * 0.90f,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.5).sp,
        fontFeatureSettings = "tnum",
        color = color
    )
    ClockFont.SERIF -> TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = fontSize * 0.96f,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.2.sp,
        fontFeatureSettings = "tnum",
        color = color
    )
    ClockFont.SPACE_TECH -> TextStyle(
        fontFamily = FontFamily.Monospace,
        fontSize = fontSize * 0.88f,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.4.sp,
        fontFeatureSettings = "tnum",
        color = color
    )
    ClockFont.OUTFIT -> TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = fontSize * 1.02f,
        fontWeight = FontWeight.Light,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum",
        color = color
    )
    ClockFont.CINZEL -> TextStyle(
        fontFamily = FontFamily.Serif,
        fontSize = fontSize * 0.92f,
        fontWeight = FontWeight.Bold,
        letterSpacing = 3.0.sp,
        fontFeatureSettings = "tnum",
        color = color
    )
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
    paletteId: String = "midnight_aurora",
    accentId: String = "crimson_rose",
    content: @Composable () -> Unit
) {
    val paletteSpec = remember(paletteId) { PersonalizationCatalog.paletteById(paletteId) }
    val accentSpec = remember(accentId) { PersonalizationCatalog.accentById(accentId) }
    val baseTarget = if (isDarkTheme) MidnightAuroraDarkColors else CleanLightGlassColors
    val usePalette = paletteSpec.isDark == isDarkTheme
    val target = baseTarget.copy(
        bgPrimary = if (usePalette) Color(paletteSpec.bgPrimary) else baseTarget.bgPrimary,
        bgSecondary = if (usePalette) Color(paletteSpec.bgSecondary) else baseTarget.bgSecondary,
        cardSurface = if (usePalette) Color(paletteSpec.cardSurface) else baseTarget.cardSurface,
        cardSurfaceElevated = if (usePalette) Color(paletteSpec.cardSurfaceElevated) else baseTarget.cardSurfaceElevated,
        cardBorder = if (isDarkTheme) Color(0x24FFFFFF) else Color(0x1F0F172A),
        textPrimary = if (isDarkTheme) Color(0xFFF8FAFC) else Color(0xFF0F172A),
        textSecondary = if (isDarkTheme) Color(0xFFCBD5E1) else Color(0xFF475569),
        bannerBg = if (usePalette) Color(paletteSpec.bannerBg) else baseTarget.bannerBg,
        accentStart = Color(accentSpec.startHex),
        accentEnd = Color(accentSpec.endHex),
        pillActiveBg = Color(accentSpec.startHex).copy(alpha = if (isDarkTheme) 0.20f else 0.14f),
        isDark = isDarkTheme
    )
    val animSpec = tween<Color>(durationMillis = 260, easing = FastOutSlowInEasing)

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
 * Zero-recomposition, low-GPU-cost Midnight Aurora radial glow backdrop.
 * Reads animated phase strictly inside `drawBehind {}` so only pixels update at 60–120fps.
 * Uses zero `Modifier.blur()` calls.
 */
@Composable
fun AuroraBackdrop(
    modifier: Modifier = Modifier,
    wallpaperId: String = "aurora_peaks"
) {
    val colors = StudyFlowTheme.colors
    val wallpaper = remember(wallpaperId) { PersonalizationCatalog.wallpaperById(wallpaperId) }
    val infiniteTransition = rememberInfiniteTransition(label = "aurora")
    val phaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (Math.PI * 2.0).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 20_000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "auroraPhase"
    )

    Spacer(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds()
            .drawBehind {
                val w = size.width
                val h = size.height
                if (w <= 0f || h <= 0f) return@drawBehind
                val p = phaseState.value

                val useWallpaperColors = wallpaper.isLight != colors.isDark
                val topColor = if (useWallpaperColors) Color(wallpaper.topHex) else colors.bgSecondary
                val midColor = if (useWallpaperColors) Color(wallpaper.midHex) else colors.bgPrimary
                val botColor = if (useWallpaperColors) Color(wallpaper.bottomHex) else colors.bgSecondary
                val glowA = if (useWallpaperColors) Color(wallpaper.glowAHex) else colors.auroraA
                val glowB = if (useWallpaperColors) Color(wallpaper.glowBHex) else colors.auroraB
                val glowC = colors.accentStart

                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(topColor, midColor, botColor)
                    )
                )

                val drift = if (wallpaper.isAnimated) 1f else 0.15f
                val alphaPrimary = if (colors.isDark) 0.22f else 0.15f
                val alphaSecondary = if (colors.isDark) 0.18f else 0.12f
                val alphaAccent = if (colors.isDark) 0.12f else 0.08f

                when (wallpaper.motif) {
                    WallpaperMotif.DAY_NIGHT_SKY -> {
                        val sunX = w * (0.25f + 0.50f * (0.5f + 0.5f * sin(p * 0.5f * drift)))
                        val sunY = h * (0.22f - 0.08f * cos(p * 0.5f * drift))
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowB.copy(alpha = 0.26f), Color.Transparent),
                                center = Offset(sunX, sunY),
                                radius = w * 0.55f
                            ),
                            radius = w * 0.55f,
                            center = Offset(sunX, sunY)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowA.copy(alpha = alphaPrimary), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.85f),
                                radius = w * 0.85f
                            ),
                            radius = w * 0.85f,
                            center = Offset(w * 0.5f, h * 0.85f)
                        )
                    }
                    WallpaperMotif.STARFIELD -> {
                        for (i in 0 until 32) {
                            val sx = ((i * 73 % 100) / 100f) * w
                            val sy = ((i * 41 % 85) / 100f) * h
                            val twinkle = 0.25f + 0.55f * (0.5f + 0.5f * sin(p + i * 0.8f))
                            drawCircle(
                                color = Color.White.copy(alpha = if (colors.isDark) twinkle * 0.45f else 0.15f),
                                radius = (1.2f + (i % 3) * 0.6f).dp.toPx(),
                                center = Offset(sx, sy)
                            )
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowA.copy(alpha = alphaPrimary), Color.Transparent),
                                center = Offset(w * 0.28f, h * 0.20f),
                                radius = w * 0.72f
                            ),
                            radius = w * 0.72f,
                            center = Offset(w * 0.28f, h * 0.20f)
                        )
                    }
                    WallpaperMotif.CYBER_GRID -> {
                        val step = 36.dp.toPx()
                        val gridColor = glowA.copy(alpha = if (colors.isDark) 0.08f else 0.06f)
                        var x = 0f
                        while (x < w) {
                            drawLine(gridColor, Offset(x, 0f), Offset(x, h), strokeWidth = 1f)
                            x += step
                        }
                        var y = 0f
                        while (y < h) {
                            drawLine(gridColor, Offset(0f, y), Offset(w, y), strokeWidth = 1f)
                            y += step
                        }
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowA.copy(alpha = alphaPrimary), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.24f),
                                radius = w * 0.8f
                            ),
                            radius = w * 0.8f,
                            center = Offset(w * 0.5f, h * 0.24f)
                        )
                    }
                    WallpaperMotif.SUNSET_HORIZON -> {
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowB.copy(alpha = 0.28f), glowA.copy(alpha = 0.12f), Color.Transparent),
                                center = Offset(w * 0.5f, h * 0.62f),
                                radius = w * 0.90f
                            ),
                            radius = w * 0.90f,
                            center = Offset(w * 0.5f, h * 0.62f)
                        )
                    }
                    else -> {
                        val c1 = Offset(
                            x = w * (0.20f + 0.08f * cos(p) * drift),
                            y = h * (0.14f + 0.05f * sin(p) * drift)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowA.copy(alpha = alphaPrimary), Color.Transparent),
                                center = c1,
                                radius = w * 0.85f
                            ),
                            radius = w * 0.85f,
                            center = c1
                        )

                        val c2 = Offset(
                            x = w * (0.82f + 0.07f * sin(p * 0.9f) * drift),
                            y = h * (0.36f + 0.06f * cos(p * 0.8f) * drift)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowB.copy(alpha = alphaSecondary), Color.Transparent),
                                center = c2,
                                radius = w * 0.90f
                            ),
                            radius = w * 0.90f,
                            center = c2
                        )

                        val c3 = Offset(
                            x = w * (0.50f + 0.12f * sin(p + 1.4f) * drift),
                            y = h * (0.88f + 0.04f * cos(p + 0.9f) * drift)
                        )
                        drawCircle(
                            brush = Brush.radialGradient(
                                colors = listOf(glowC.copy(alpha = alphaAccent), Color.Transparent),
                                center = c3,
                                radius = w * 0.80f
                            ),
                            radius = w * 0.80f,
                            center = c3
                        )
                    }
                }
            }
    )
}

/**
 * Liquid Glass card with diagonal translucent sheen, top-edge gloss highlight, and
 * specular rim border — zero `Modifier.blur()` so LazyColumn scrolling stays 60–120fps.
 */
@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LiquidGlassDefaults.CardCornerRadius),
    elevated: Boolean = false,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val radius = if (shape is RoundedCornerShape) {
        LiquidGlassDefaults.CardCornerRadius
    } else {
        22.dp
    }
    LiquidGlassCard(
        modifier = modifier,
        cornerRadius = radius,
        elevated = elevated,
        contentPadding = contentPadding,
        content = content
    )
}

/**
 * Liquid Glass gradient primary button with spring press-scale (0.96f),
 * top-edge specular gloss, press sheen flash, and haptic tap feedback.
 */
@Composable
fun GradientPillButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    horizontalPadding: Dp = 18.dp,
    verticalPadding: Dp = 12.dp,
    content: @Composable RowScope.() -> Unit
) {
    val colors = StudyFlowTheme.colors
    val haptic = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.96f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "btnPressScale"
    )

    val shape = RoundedCornerShape(50)
    val gradient = Brush.linearGradient(
        colors = listOf(colors.accentStart, colors.accentEnd),
        start = Offset.Zero,
        end = Offset(Float.POSITIVE_INFINITY, Float.POSITIVE_INFINITY)
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = pressScaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .background(if (enabled) gradient else Brush.horizontalGradient(listOf(colors.pillBg, colors.pillBg)))
            .drawBehind {
                if (enabled) {
                    // Subtle Liquid Glass top-edge gloss & press flash
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = if (isPressed) 0.34f else 0.22f),
                                Color.Transparent
                            ),
                            endY = size.height * 0.58f
                        )
                    )
                }
            }
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = Color.White.copy(alpha = 0.28f))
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
