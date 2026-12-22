package com.mayank.studyflow.ui.theme

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mayank.studyflow.data.AccentTheme
import com.mayank.studyflow.data.StudyFont
import com.mayank.studyflow.data.SurfacePalette
import com.mayank.studyflow.data.WallpaperId
import java.util.Calendar
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Immutable
data class StudyFlowPalette(
    val accent: Color,
    val accent2: Color,
    val bgBase: Color,
    val cardBg: Color,
    val cardAlt: Color,
    val dockBg: Color,
    val textPrimary: Color,
    val textMuted: Color,
    val border: Color,
    val isDark: Boolean,
    val fontFamily: FontFamily
)

val LocalStudyPalette = compositionLocalOf {
    StudyFlowPalette(
        accent = Color(0xFF14B8A6),
        accent2 = Color(0xFF38BDF8),
        bgBase = Color(0xFF07111F),
        cardBg = Color(0xCC0F172A),
        cardAlt = Color(0xB81E293B),
        dockBg = Color(0xEB080E1E),
        textPrimary = Color(0xFFF8FAFC),
        textMuted = Color(0xFF94A3B8),
        border = Color(0x28FFFFFF),
        isDark = true,
        fontFamily = FontFamily.SansSerif
    )
}

fun fontFamilyFor(font: StudyFont): FontFamily = when (font) {
    StudyFont.MODERN_SANS -> FontFamily.SansSerif
    StudyFont.TECH_MONO -> FontFamily.Monospace
    StudyFont.EDITORIAL_SERIF -> FontFamily.Serif
    StudyFont.SPACE_TECH -> FontFamily.Monospace
    StudyFont.OUTFIT_SOFT -> FontFamily.SansSerif
    StudyFont.CINZEL_ROYAL -> FontFamily.Serif
}

@Composable
fun StudyFlowTheme(
    accentTheme: AccentTheme,
    surfacePalette: SurfacePalette,
    isDark: Boolean,
    studyFont: StudyFont,
    content: @Composable () -> Unit
) {
    val accent = Color(accentTheme.primaryHex)
    val accent2 = Color(accentTheme.secondaryHex)
    val family = fontFamilyFor(studyFont)

    val effPalette = if (isDark && surfacePalette.isLight) SurfacePalette.GLASS
    else if (!isDark && !surfacePalette.isLight) SurfacePalette.SKY
    else surfacePalette

    val palette = StudyFlowPalette(
        accent = accent,
        accent2 = accent2,
        bgBase = Color(effPalette.bgHex),
        cardBg = Color(effPalette.cardHex),
        cardAlt = Color(effPalette.cardAltHex),
        dockBg = if (isDark) Color(effPalette.bgHex).copy(alpha = 0.92f) else Color(0xF5FFFFFF),
        textPrimary = Color(effPalette.textPrimaryHex),
        textMuted = Color(effPalette.textMutedHex),
        border = Color(effPalette.borderHex),
        isDark = isDark,
        fontFamily = family
    )

    val colorScheme = if (isDark) {
        darkColorScheme(
            primary = accent,
            secondary = accent2,
            background = palette.bgBase,
            surface = palette.cardBg,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    } else {
        lightColorScheme(
            primary = accent,
            secondary = accent2,
            background = palette.bgBase,
            surface = palette.cardBg,
            onPrimary = Color.White,
            onBackground = palette.textPrimary,
            onSurface = palette.textPrimary
        )
    }

    val base = Typography()
    val typography = Typography(
        displayLarge = base.displayLarge.copy(fontFamily = family),
        displayMedium = base.displayMedium.copy(fontFamily = family),
        headlineLarge = base.headlineLarge.copy(fontFamily = family),
        headlineMedium = base.headlineMedium.copy(fontFamily = family),
        titleLarge = base.titleLarge.copy(fontFamily = family, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = family),
        bodyMedium = base.bodyMedium.copy(fontFamily = family),
        bodySmall = base.bodySmall.copy(fontFamily = family),
        labelLarge = base.labelLarge.copy(fontFamily = family, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = family),
        labelSmall = TextStyle(fontFamily = family, fontSize = 11.sp, fontWeight = FontWeight.Medium)
    )

    CompositionLocalProvider(
        LocalStudyPalette provides palette,
        LocalContentColor provides palette.textPrimary
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = typography,
            content = content
        )
    }
}

/**
 * Renders all 27 procedural wallpapers natively at 60-120fps with zero broken external URLs.
 * Includes the animated Day & Night Sky (`sf_sky`) synced to the user's real clock.
 */
@Composable
fun StudyFlowBackdrop(
    wallpaper: WallpaperId,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val anim = rememberInfiniteTransition(label = "bgAnim")
    val drift by anim.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(18_000, easing = LinearEasing), RepeatMode.Restart),
        label = "drift"
    )

    Box(modifier = modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height

            if (wallpaper == WallpaperId.SF_SKY) {
                val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY) +
                    Calendar.getInstance().get(Calendar.MINUTE) / 60f
                val isNight = hour < 6f || hour >= 19.5f
                val isSunset = (hour in 17f..19.5f) || (hour in 5.5f..7.5f)
                val skyColors = when {
                    isNight -> listOf(Color(0xFF040814), Color(0xFF0D1B3A), Color(0xFF15294F))
                    isSunset -> listOf(Color(0xFF1E295A), Color(0xFF9E4B72), Color(0xFFED8959))
                    else -> listOf(Color(0xFF2D7DD2), Color(0xFF67B7DC), Color(0xFFDCEFFD))
                }
                drawRect(Brush.verticalGradient(skyColors))
                // Stars at night
                if (isNight) {
                    for (i in 0 until 45) {
                        val sx = ((i * 197 + 41) % 100) / 100f * w
                        val sy = ((i * 131 + 17) % 62) / 100f * h
                        val tw = 0.45f + 0.55f * sin(drift * 2f * PI.toFloat() + i * 0.8f)
                        drawCircle(Color.White.copy(alpha = 0.35f + 0.55f * tw), radius = (1.2f + (i % 3) * 0.8f), center = Offset(sx, sy))
                    }
                    // Crescent moon
                    drawCircle(Color(0xFFF8FAFC).copy(alpha = 0.92f), radius = w * 0.085f, center = Offset(w * 0.78f, h * 0.16f))
                    drawCircle(skyColors[1], radius = w * 0.072f, center = Offset(w * 0.81f, h * 0.145f))
                } else {
                    // Sun glow
                    val sunX = w * (0.22f + 0.56f * ((hour - 6f) / 13f).coerceIn(0f, 1f))
                    val sunY = h * (0.26f - 0.12f * sin(((hour - 6f) / 13f).coerceIn(0f, 1f) * PI.toFloat()))
                    drawCircle(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFFFFF5B8).copy(alpha = 0.9f), Color(0xFFFFCA62).copy(alpha = 0.3f), Color.Transparent),
                            center = Offset(sunX, sunY),
                            radius = w * 0.32f
                        ),
                        center = Offset(sunX, sunY),
                        radius = w * 0.32f
                    )
                }
                // Drifting soft clouds
                for (c in 0..3) {
                    val cx = ((c * 0.34f + drift * (0.22f + c * 0.04f)) % 1.4f - 0.2f) * w
                    val cy = h * (0.20f + c * 0.075f)
                    val col = if (isNight) Color.White.copy(alpha = 0.05f) else Color.White.copy(alpha = 0.26f)
                    drawCircle(col, radius = w * 0.13f, center = Offset(cx, cy))
                    drawCircle(col, radius = w * 0.09f, center = Offset(cx + w * 0.09f, cy + h * 0.01f))
                }
                // Horizon hills
                val hill = Path().apply {
                    moveTo(0f, h)
                    lineTo(0f, h * 0.82f)
                    cubicTo(w * 0.30f, h * 0.72f, w * 0.65f, h * 0.90f, w, h * 0.78f)
                    lineTo(w, h)
                    close()
                }
                drawPath(hill, if (isNight) Color(0xFF040A16).copy(alpha = 0.85f) else Color(0xFF1F4E5F).copy(alpha = 0.22f))
                return@Canvas
            }

            // Palette definitions for the other 26 curated wallpapers
            val (top, mid, bot, glowA, glowB) = wallpaperStops(wallpaper, isDark, p.accent, p.accent2)
            drawRect(
                Brush.linearGradient(
                    colors = listOf(top, mid, bot),
                    start = Offset.Zero,
                    end = Offset(w, h)
                )
            )
            // Soft atmospheric color pools
            val ox = sin(drift * 2f * PI.toFloat()) * w * 0.05f
            val oy = cos(drift * 2f * PI.toFloat()) * h * 0.03f
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(glowA.copy(alpha = if (isDark) 0.28f else 0.20f), Color.Transparent),
                    center = Offset(w * 0.22f + ox, h * 0.18f + oy),
                    radius = w * 0.72f
                ),
                center = Offset(w * 0.22f + ox, h * 0.18f + oy),
                radius = w * 0.72f
            )
            drawCircle(
                Brush.radialGradient(
                    colors = listOf(glowB.copy(alpha = if (isDark) 0.22f else 0.16f), Color.Transparent),
                    center = Offset(w * 0.84f - ox, h * 0.74f - oy),
                    radius = w * 0.76f
                ),
                center = Offset(w * 0.84f - ox, h * 0.74f - oy),
                radius = w * 0.76f
            )

            // Signature vector motifs for selected wallpapers
            when (wallpaper) {
                WallpaperId.AURORA_PEAKS, WallpaperId.ALPINE_LAKE, WallpaperId.MIDNIGHT_DUNES, WallpaperId.MISTY_PINES -> {
                    val ridge = Path().apply {
                        moveTo(0f, h)
                        lineTo(0f, h * 0.76f)
                        lineTo(w * 0.24f, h * 0.65f)
                        lineTo(w * 0.50f, h * 0.77f)
                        lineTo(w * 0.76f, h * 0.62f)
                        lineTo(w, h * 0.74f)
                        lineTo(w, h)
                        close()
                    }
                    drawPath(ridge, Color.Black.copy(alpha = if (isDark) 0.34f else 0.10f))
                }
                WallpaperId.STARFIELD, WallpaperId.COSMIC, WallpaperId.SATURN_NEBULA -> {
                    for (i in 0 until 52) {
                        val sx = ((i * 173 + 29) % 100) / 100f * w
                        val sy = ((i * 227 + 13) % 90) / 100f * h
                        val a = 0.25f + 0.5f * sin(drift * 2f * PI.toFloat() + i * 0.9f)
                        drawCircle(Color.White.copy(alpha = a), radius = (1f + (i % 3) * 0.7f), center = Offset(sx, sy))
                    }
                    if (wallpaper == WallpaperId.SATURN_NEBULA) {
                        val c = Offset(w * 0.72f, h * 0.22f)
                        drawCircle(Color(0xFF93C5FD).copy(alpha = 0.22f), w * 0.10f, c)
                        drawOval(
                            Color(0xFFFDE68A).copy(alpha = 0.20f),
                            topLeft = Offset(c.x - w * 0.19f, c.y - w * 0.03f),
                            size = androidx.compose.ui.geometry.Size(w * 0.38f, w * 0.06f),
                            style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.5f)
                        )
                    }
                }
                WallpaperId.CYBER_GRID, WallpaperId.NEON_HORIZON -> {
                    val step = w / 9f
                    val gc = glowA.copy(alpha = 0.10f)
                    var x = 0f
                    while (x <= w) {
                        drawLine(gc, Offset(x, h * 0.58f), Offset(w * 0.5f + (x - w * 0.5f) * 2.2f, h), strokeWidth = 1.4f, cap = StrokeCap.Round)
                        x += step
                    }
                    for (r in 0..5) {
                        val ry = h * (0.62f + r * r * 0.015f)
                        drawLine(gc, Offset(0f, ry), Offset(w, ry), strokeWidth = 1.2f)
                    }
                }
                else -> {}
            }
        }
    }
}

private data class WallStops(val top: Color, val mid: Color, val bot: Color, val glowA: Color, val glowB: Color)

private fun wallpaperStops(w: WallpaperId, isDark: Boolean, a: Color, b: Color): WallStops = when (w) {
    WallpaperId.AURORA_PEAKS -> if (isDark) WallStops(Color(0xFF040914), Color(0xFF071B2E), Color(0xFF0C1226), Color(0xFF14B8A6), Color(0xFF6366F1)) else WallStops(Color(0xFFEAF7FA), Color(0xFFF1F5FF), Color(0xFFE4F0FB), Color(0xFF14B8A6), Color(0xFF38BDF8))
    WallpaperId.CRIMSON -> WallStops(Color(0xFF090507), Color(0xFF1B0A0E), Color(0xFF0B0B10), Color(0xFFEF4444), Color(0xFFF97316))
    WallpaperId.AURORA -> WallStops(Color(0xFF031018), Color(0xFF06252B), Color(0xFF081428), Color(0xFF14B8A6), Color(0xFF38BDF8))
    WallpaperId.COSMIC -> WallStops(Color(0xFF050411), Color(0xFF100B2B), Color(0xFF040717), Color(0xFF818CF8), Color(0xFFEC4899))
    WallpaperId.INK_NAVY -> WallStops(Color(0xFF020617), Color(0xFF0B1733), Color(0xFF050B1C), Color(0xFF38BDF8), Color(0xFF6366F1))
    WallpaperId.LEAVES -> WallStops(Color(0xFF06150E), Color(0xFF0D2B1D), Color(0xFF061310), Color(0xFF10B981), Color(0xFF84CC16))
    WallpaperId.NATURE -> WallStops(Color(0xFF071815), Color(0xFF13332C), Color(0xFF071412), Color(0xFF34D399), Color(0xFF14B8A6))
    WallpaperId.EMERALD_SILK -> WallStops(Color(0xFF041410), Color(0xFF0B2F27), Color(0xFF061B1A), Color(0xFF10B981), Color(0xFF06B6D4))
    WallpaperId.GLACIER -> WallStops(Color(0xFF061321), Color(0xFF0F2D49), Color(0xFF08182A), Color(0xFF38BDF8), Color(0xFF93C5FD))
    WallpaperId.OCEAN_HORIZON -> WallStops(Color(0xFF031221), Color(0xFF09314A), Color(0xFF061B33), Color(0xFF0EA5E9), Color(0xFF22D3EE))
    WallpaperId.LAVENDER_CLOUDS -> if (isDark) WallStops(Color(0xFF130B24), Color(0xFF261742), Color(0xFF100A1F), Color(0xFFC4B5FD), Color(0xFFF472B6)) else WallStops(Color(0xFFF5F0FF), Color(0xFFECE2FF), Color(0xFFFDF2F8), Color(0xFFC4B5FD), Color(0xFFF472B6))
    WallpaperId.MISTY_PINES -> WallStops(Color(0xFF061213), Color(0xFF102A28), Color(0xFF081414), Color(0xFF2DD4BF), Color(0xFF10B981))
    WallpaperId.NEON_HORIZON -> WallStops(Color(0xFF0B051D), Color(0xFF240B3D), Color(0xFF0C1230), Color(0xFFD946EF), Color(0xFF38BDF8))
    WallpaperId.AURORA_VEIL -> WallStops(Color(0xFF050F1A), Color(0xFF0D2B2F), Color(0xFF111834), Color(0xFF2DD4BF), Color(0xFFA78BFA))
    WallpaperId.GOLDEN_DUSK -> WallStops(Color(0xFF190F0B), Color(0xFF3B2014), Color(0xFF150E12), Color(0xFFF59E0B), Color(0xFFFB7185))
    WallpaperId.MIDNIGHT_DUNES -> WallStops(Color(0xFF0D0E1B), Color(0xFF221B2E), Color(0xFF110F1D), Color(0xFFF59E0B), Color(0xFF818CF8))
    WallpaperId.SAKURA_PAGODA -> WallStops(Color(0xFF160916), Color(0xFF351329), Color(0xFF140B1A), Color(0xFFF472B6), Color(0xFFFB7185))
    WallpaperId.SATURN_NEBULA -> WallStops(Color(0xFF050614), Color(0xFF15193B), Color(0xFF070A1D), Color(0xFF60A5FA), Color(0xFFA78BFA))
    WallpaperId.ALPINE_LAKE -> WallStops(Color(0xFF05111E), Color(0xFF0F2D41), Color(0xFF071923), Color(0xFF38BDF8), Color(0xFF14B8A6))
    WallpaperId.DEEP_OCEAN -> WallStops(Color(0xFF020B17), Color(0xFF06213B), Color(0xFF031326), Color(0xFF0EA5E9), Color(0xFF14B8A6))
    WallpaperId.ROSE_GOLD -> WallStops(Color(0xFF170D14), Color(0xFF331B26), Color(0xFF181116), Color(0xFFFB7185), Color(0xFFF59E0B))
    WallpaperId.EMBER_GLOW -> WallStops(Color(0xFF140907), Color(0xFF32130C), Color(0xFF110709), Color(0xFFFB923C), Color(0xFFEF4444))
    WallpaperId.STARFIELD -> WallStops(Color(0xFF02030A), Color(0xFF070B1E), Color(0xFF02040B), Color(0xFF818CF8), Color(0xFF38BDF8))
    WallpaperId.VIOLET_SILK -> WallStops(Color(0xFF10071F), Color(0xFF281247), Color(0xFF0D0819), Color(0xFFA855F7), Color(0xFFEC4899))
    WallpaperId.OBSIDIAN -> WallStops(Color(0xFF000000), Color(0xFF0B0B10), Color(0xFF020204), a, b)
    WallpaperId.CYBER_GRID -> WallStops(Color(0xFF060C0E), Color(0xFF0B1C22), Color(0xFF070E14), Color(0xFF84CC16), Color(0xFF06B6D4))
    WallpaperId.SF_SKY -> WallStops(Color(0xFF0B1633), Color(0xFF1A2D58), Color(0xFF0B1224), a, b)
}

@Composable
fun GlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    borderColor: Color? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val p = LocalStudyPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val glassBg = Brush.linearGradient(
        colors = if (p.isDark) {
            listOf(
                p.cardBg.copy(alpha = 0.88f),
                p.cardBg.copy(alpha = 0.78f)
            )
        } else {
            listOf(
                Color.White.copy(alpha = 0.94f),
                p.cardBg.copy(alpha = 0.88f)
            )
        },
        start = Offset.Zero,
        end = Offset(520f, 640f)
    )
    val topSheen = Brush.linearGradient(
        colors = listOf(
            Color.White.copy(alpha = if (p.isDark) 0.11f else 0.50f),
            Color.White.copy(alpha = if (p.isDark) 0.02f else 0.06f),
            Color.Transparent
        ),
        start = Offset.Zero,
        end = Offset(320f, 220f)
    )
    Column(
        modifier = modifier
            .clip(shape)
            .background(glassBg)
            .background(topSheen)
            .border(BorderStroke(1.dp, borderColor ?: p.border), shape)
            .padding(contentPadding),
        content = content
    )
}

/**
 * Lightweight 60fps portrait thumbnail for all 27 wallpapers in Theme Studio.
 */
@Composable
fun WallpaperPreviewThumb(
    wallpaper: WallpaperId,
    isDark: Boolean,
    modifier: Modifier = Modifier
) {
    val p = LocalStudyPalette.current
    val stops = wallpaperStops(wallpaper, isDark, p.accent, p.accent2)
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (wallpaper == WallpaperId.SF_SKY) {
            drawRect(Brush.verticalGradient(listOf(Color(0xFF0A1633), Color(0xFF284D8C), Color(0xFFED8959))))
            drawCircle(Color(0xFFFFF3B0).copy(alpha = 0.9f), radius = w * 0.18f, center = Offset(w * 0.68f, h * 0.28f))
            val hill = Path().apply {
                moveTo(0f, h)
                lineTo(0f, h * 0.78f)
                cubicTo(w * 0.35f, h * 0.64f, w * 0.65f, h * 0.86f, w, h * 0.74f)
                lineTo(w, h)
                close()
            }
            drawPath(hill, Color(0xFF060E20).copy(alpha = 0.82f))
        } else {
            drawRect(Brush.linearGradient(listOf(stops.top, stops.mid, stops.bot), Offset.Zero, Offset(w, h)))
            drawCircle(
                Brush.radialGradient(listOf(stops.glowA.copy(alpha = 0.55f), Color.Transparent), Offset(w * 0.25f, h * 0.22f), w * 0.8f),
                center = Offset(w * 0.25f, h * 0.22f),
                radius = w * 0.8f
            )
            drawCircle(
                Brush.radialGradient(listOf(stops.glowB.copy(alpha = 0.48f), Color.Transparent), Offset(w * 0.82f, h * 0.78f), w * 0.85f),
                center = Offset(w * 0.82f, h * 0.78f),
                radius = w * 0.85f
            )
            when (wallpaper) {
                WallpaperId.AURORA_PEAKS, WallpaperId.ALPINE_LAKE, WallpaperId.MIDNIGHT_DUNES, WallpaperId.MISTY_PINES -> {
                    val ridge = Path().apply {
                        moveTo(0f, h); lineTo(0f, h * 0.76f); lineTo(w * 0.30f, h * 0.60f)
                        lineTo(w * 0.58f, h * 0.78f); lineTo(w * 0.82f, h * 0.58f); lineTo(w, h * 0.72f); lineTo(w, h); close()
                    }
                    drawPath(ridge, Color.Black.copy(alpha = 0.38f))
                }
                WallpaperId.STARFIELD, WallpaperId.COSMIC, WallpaperId.SATURN_NEBULA -> {
                    for (i in 0 until 14) {
                        val sx = ((i * 53 + 11) % 90 + 5) / 100f * w
                        val sy = ((i * 37 + 7) % 80 + 5) / 100f * h
                        drawCircle(Color.White.copy(alpha = 0.65f), radius = 1.6f, center = Offset(sx, sy))
                    }
                }
                WallpaperId.CYBER_GRID, WallpaperId.NEON_HORIZON -> {
                    for (r in 0..3) {
                        val ry = h * (0.64f + r * 0.10f)
                        drawLine(stops.glowA.copy(alpha = 0.35f), Offset(0f, ry), Offset(w, ry), strokeWidth = 1.2f)
                    }
                }
                else -> {}
            }
        }
    }
}

/**
 * Sleek rounded pill button with corner-spread accent gradient and optional animated sheen.
 */
@Composable
fun CornerSpreadPill(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    showSheen: Boolean = false,
    cornerRadius: Dp = 50.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 22.dp, vertical = 14.dp),
    content: @Composable RowScope.() -> Unit
) {
    val p = LocalStudyPalette.current
    val shape = RoundedCornerShape(cornerRadius)
    val baseBg = Brush.linearGradient(
        colors = listOf(
            p.accent.copy(alpha = if (enabled) 1f else 0.45f),
            p.accent2.copy(alpha = if (enabled) 0.92f else 0.35f)
        ),
        start = Offset.Zero,
        end = Offset(420f, 180f)
    )

    val sheenProgress = if (showSheen && enabled) {
        val tr = rememberInfiniteTransition(label = "pillSheen")
        tr.animateFloat(
            initialValue = -0.5f,
            targetValue = 1.6f,
            animationSpec = infiniteRepeatable(tween(2600, easing = LinearEasing), RepeatMode.Restart),
            label = "sheenX"
        ).value
    } else -2f

    Box(
        modifier = modifier
            .clip(shape)
            .background(baseBg)
            .border(BorderStroke(1.dp, Color.White.copy(alpha = if (enabled) 0.25f else 0.08f)), shape)
            .clickable(enabled = enabled, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (showSheen && enabled) {
            Canvas(modifier = Modifier.matchParentSize()) {
                val sx = size.width * sheenProgress
                val band = size.width * 0.28f
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.26f), Color.Transparent),
                        start = Offset(sx - band, 0f),
                        end = Offset(sx + band, size.height)
                    )
                )
            }
        }
        Row(
            modifier = Modifier.padding(contentPadding),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content
        )
    }
}
