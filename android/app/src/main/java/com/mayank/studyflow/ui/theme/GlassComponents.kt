package com.mayank.studyflow.ui.theme

import android.graphics.RenderEffect
import android.graphics.Shader
import android.os.Build
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Liquid Glass design system built for crisp 60–120fps rendering:
 * - Scrolling cards NEVER call `Modifier.blur()` — they use layered diagonal translucent
 *   sheen fills, top-edge inner gloss highlights, and 1dp–1.2dp diagonal specular rim borders.
 * - Real frosted blur (`RenderEffect.createBlurEffect` on API 31+) is reserved strictly for
 *   static floating dock backing layers and modal dim backdrops.
 */
object LiquidGlassDefaults {
    val CardCornerRadius: Dp = 24.dp
    val DockCornerRadius: Dp = 32.dp
    val PillCornerRadius: Dp = 999.dp
}

/**
 * Applies real RenderEffect frosted blur on Android 12+ (API 31+) strictly for STATIC layers
 * (modal backdrop dims or non-scrolling dock backing). Never use inside LazyColumn items.
 */
fun Modifier.staticFrostedBlur(radiusDp: Dp): Modifier = this.graphicsLayer {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && radiusDp.value > 0f) {
        try {
            val px = radiusDp.toPx()
            if (px > 0.5f) {
                renderEffect = RenderEffect.createBlurEffect(
                    px,
                    px,
                    Shader.TileMode.CLAMP
                ).asComposeRenderEffect()
            }
        } catch (_: Throwable) {
            // Skip blur cleanly on devices with buggy RenderEffect GPU drivers
        }
    }
}

/**
 * Draws a layered Liquid Glass sheen, inner top-edge gloss highlight, and diagonal specular
 * rim stroke directly in the GPU draw phase — zero recomposition and zero scrolling blur lag.
 */
@Composable
fun Modifier.liquidGlassSurface(
    cornerRadius: Dp = LiquidGlassDefaults.CardCornerRadius,
    elevated: Boolean = false,
    accentTint: Color = StudyFlowTheme.colors.accentStart,
    pressedHighlight: Boolean = false
): Modifier {
    val colors = StudyFlowTheme.colors
    val baseFill = if (elevated) colors.cardSurfaceElevated else colors.cardSurface
    val isDark = colors.isDark

    return this.drawWithCache {
        val rPx = cornerRadius.toPx().coerceAtMost(size.minDimension / 2f)
        val cr = CornerRadius(rPx, rPx)
        val strokePx = (if (elevated) 1.2.dp else 1.dp).toPx()
        val half = strokePx / 2f
        val innerSize = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f))

        // Layered diagonal translucent sheen fill
        val sheenBrush = Brush.linearGradient(
            colorStops = if (isDark) {
                arrayOf(
                    0.0f to Color.White.copy(alpha = if (pressedHighlight) 0.18f else 0.11f),
                    0.46f to Color.White.copy(alpha = if (pressedHighlight) 0.08f else 0.03f),
                    1.0f to accentTint.copy(alpha = if (elevated) 0.18f else 0.10f)
                )
            } else {
                arrayOf(
                    0.0f to Color.White.copy(alpha = if (pressedHighlight) 0.96f else 0.90f),
                    0.50f to Color.White.copy(alpha = 0.56f),
                    1.0f to accentTint.copy(alpha = if (elevated) 0.08f else 0.04f)
                )
            },
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )

        // Diagonal specular rim stroke (#FFE4E6 -> #E2E8F0 in light mode)
        val borderBrush = Brush.linearGradient(
            colorStops = if (isDark) {
                arrayOf(
                    0.0f to Color.White.copy(alpha = if (elevated) 0.38f else 0.30f),
                    0.45f to accentTint.copy(alpha = if (elevated) 0.24f else 0.10f),
                    0.65f to Color.White.copy(alpha = 0.06f),
                    1.0f to Color.White.copy(alpha = if (elevated) 0.22f else 0.16f)
                )
            } else {
                arrayOf(
                    0.0f to Color(0xFFFFE4E6),
                    0.45f to accentTint.copy(alpha = if (elevated) 0.26f else 0.14f),
                    1.0f to Color(0xFFE2E8F0)
                )
            },
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )

        // Subtle inner top-edge gloss highlight
        val insetX = rPx.coerceAtMost(size.width * 0.28f)
        val topGlossBrush = Brush.horizontalGradient(
            colorStops = arrayOf(
                0.0f to Color.Transparent,
                0.22f to Color.White.copy(alpha = if (isDark) 0.28f else 0.90f),
                0.78f to Color.White.copy(alpha = if (isDark) 0.24f else 0.85f),
                1.0f to Color.Transparent
            ),
            startX = insetX,
            endX = (size.width - insetX).coerceAtLeast(insetX + 1f)
        )

        val glossPath = Path().apply {
            val y = strokePx + 0.6.dp.toPx()
            moveTo(insetX, y)
            lineTo((size.width - insetX).coerceAtLeast(insetX), y)
        }

        val elevatedRadialBrush = if (elevated) {
            Brush.radialGradient(
                colors = listOf(
                    accentTint.copy(alpha = if (isDark) 0.16f else 0.08f),
                    Color.Transparent
                ),
                center = Offset(size.width * 0.92f, size.height * 0.08f),
                radius = (size.maxDimension * 0.65f).coerceAtLeast(1f)
            )
        } else {
            null
        }

        onDrawBehind {
            if (elevated) {
                drawRoundRect(
                    color = accentTint.copy(alpha = if (isDark) 0.14f else 0.08f),
                    topLeft = Offset(-2.dp.toPx(), 2.dp.toPx()),
                    size = Size(size.width + 4.dp.toPx(), size.height + 5.dp.toPx()),
                    cornerRadius = CornerRadius(rPx + 2.dp.toPx(), rPx + 2.dp.toPx())
                )
            }
            if (!isDark) {
                drawRoundRect(
                    color = Color(0x100F172A),
                    topLeft = Offset(0f, 3.5.dp.toPx()),
                    size = size,
                    cornerRadius = cr
                )
            }
            drawRoundRect(color = baseFill, cornerRadius = cr)
            drawRoundRect(brush = sheenBrush, cornerRadius = cr)
            if (elevatedRadialBrush != null) {
                drawRoundRect(brush = elevatedRadialBrush, cornerRadius = cr)
            }
            drawPath(
                path = glossPath,
                brush = topGlossBrush,
                style = Stroke(width = 1.dp.toPx())
            )
            drawRoundRect(
                brush = borderBrush,
                topLeft = Offset(half, half),
                size = innerSize,
                cornerRadius = CornerRadius((rPx - half).coerceAtLeast(0f), (rPx - half).coerceAtLeast(0f)),
                style = Stroke(width = strokePx)
            )
        }
    }
}

/**
 * Reusable Liquid Glass container with crisp translucent base, diagonal sheen,
 * inner top-edge gloss highlight, and specular rim border.
 */
@Composable
fun LiquidGlassCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = LiquidGlassDefaults.CardCornerRadius,
    elevated: Boolean = false,
    accentTint: Color = StudyFlowTheme.colors.accentStart,
    contentPadding: PaddingValues = PaddingValues(18.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = remember(cornerRadius) { RoundedCornerShape(cornerRadius) }
    val isDark = StudyFlowTheme.colors.isDark
    Column(
        modifier = modifier
            .then(
                if (!isDark) {
                    Modifier.shadow(
                        elevation = if (elevated) 10.dp else 6.dp,
                        shape = shape,
                        clip = false,
                        ambientColor = accentTint.copy(alpha = 0.14f),
                        spotColor = Color(0xFF0F172A).copy(alpha = 0.10f)
                    )
                } else {
                    Modifier
                }
            )
            .clip(shape)
            .liquidGlassSurface(
                cornerRadius = cornerRadius,
                elevated = elevated,
                accentTint = accentTint
            )
            .padding(contentPadding),
        content = content
    )
}

/**
 * Interactive Liquid Glass pill container with spring press-scale (0.96f),
 * brightened sheen flash, and light haptic tap feedback.
 */
@Composable
fun LiquidGlassClickableBox(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    shape: Shape = RoundedCornerShape(LiquidGlassDefaults.CardCornerRadius),
    cornerRadius: Dp = LiquidGlassDefaults.CardCornerRadius,
    elevated: Boolean = false,
    enabled: Boolean = true,
    accentTint: Color = StudyFlowTheme.colors.accentStart,
    content: @Composable BoxScope.() -> Unit
) {
    val haptics = LocalHapticsHelper.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) 0.95f else 1f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "liquidBoxScale"
    )

    Box(
        modifier = modifier
            .graphicsLayer {
                val s = scaleState.value
                scaleX = s
                scaleY = s
            }
            .clip(shape)
            .liquidGlassSurface(
                cornerRadius = cornerRadius,
                elevated = elevated,
                accentTint = accentTint,
                pressedHighlight = isPressed && enabled
            )
            .clickable(
                enabled = enabled,
                interactionSource = interactionSource,
                indication = ripple(color = accentTint.copy(alpha = 0.22f))
            ) {
                haptics.tick()
                onClick()
            },
        content = content
    )
}

/**
 * Spring press-scale (0.95f) + light haptic & click SFX modifier for chips, pills, and cards.
 */
fun Modifier.liquidPressClickable(
    enabled: Boolean = true,
    scalePressed: Float = 0.95f,
    onClick: () -> Unit
): Modifier = composed {
    val haptics = LocalHapticsHelper.current
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scaleState = animateFloatAsState(
        targetValue = if (isPressed && enabled) scalePressed else 1f,
        animationSpec = spring(
            dampingRatio = 0.68f,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "pressScale"
    )

    this
        .graphicsLayer {
            val s = scaleState.value
            scaleX = s
            scaleY = s
        }
        .clickable(
            enabled = enabled,
            interactionSource = interactionSource,
            indication = ripple(color = Color.White.copy(alpha = 0.18f))
        ) {
            haptics.tick()
            onClick()
        }
}

/**
 * Full-screen dim backdrop used behind modals & sheets. Uses real API 31+ frosted overlay tint
 * with subtle radial glass glow (no scrolling content blurred).
 */
@Composable
fun LiquidModalBackdrop(
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val colors = StudyFlowTheme.colors
    Box(
        modifier = modifier
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        Color(0xB804070E),
                        Color(0xCC060912),
                        Color(0xBF04070E)
                    )
                )
            )
            .drawBehind {
                if (size.width <= 0f || size.height <= 0f) return@drawBehind
                val r = (size.width * 0.85f).coerceAtLeast(1f)
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(colors.accentStart.copy(alpha = 0.10f), Color.Transparent),
                        center = Offset(size.width * 0.5f, size.height * 0.35f),
                        radius = r
                    ),
                    radius = r,
                    center = Offset(size.width * 0.5f, size.height * 0.35f)
                )
            }
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        content = content
    )
}
