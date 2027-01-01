package com.mayank.studyflow.ui.insights

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import androidx.core.content.FileProvider
import com.mayank.studyflow.data.StudyFlowUiState
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Optional theme color bundle matching the active StudyFlowTheme palette for exported PNG posters.
 */
data class PosterThemeColors(
    val bgTop: Int,
    val bgMid: Int,
    val bgBottom: Int,
    val cardFill: Int,
    val cardStroke: Int,
    val inkPrimary: Int,
    val inkSecondary: Int,
    val accentStart: Int,
    val accentEnd: Int,
    val isLight: Boolean
) {
    companion object {
        fun defaultFor(isLightStyle: Boolean): PosterThemeColors = if (isLightStyle) {
            PosterThemeColors(
                bgTop = Color.parseColor("#F8F7FF"),
                bgMid = Color.parseColor("#EDE9FE"),
                bgBottom = Color.parseColor("#F5F3FF"),
                cardFill = Color.argb(238, 255, 255, 255),
                cardStroke = Color.parseColor("#DDD6FE"),
                inkPrimary = Color.parseColor("#1E1240"),
                inkSecondary = Color.parseColor("#5B4E7A"),
                accentStart = Color.parseColor("#7C3AED"),
                accentEnd = Color.parseColor("#C4B5FD"),
                isLight = true
            )
        } else {
            PosterThemeColors(
                bgTop = Color.parseColor("#0D0A1F"),
                bgMid = Color.parseColor("#161130"),
                bgBottom = Color.parseColor("#0A071A"),
                cardFill = Color.argb(220, 22, 17, 48),
                cardStroke = Color.parseColor("#408B5CF6"),
                inkPrimary = Color.parseColor("#F8FAFC"),
                inkSecondary = Color.parseColor("#C4B5FD"),
                accentStart = Color.parseColor("#8B5CF6"),
                accentEnd = Color.parseColor("#FBBF24"),
                isLight = false
            )
        }
    }
}

/**
 * Renders a razor-sharp 1080×1920 (9:16) Instagram Story / WhatsApp Status "Daily Focus Card" PNG
 * matching the user's active StudyFlowTheme with bold total focus hours, vector streak flame,
 * rank/level badge, mini 7-day consistency bar strip, and subtle "Made with StudyFlow" badge.
 */
object DailyMomentumCardGenerator {

    private const val WIDTH = 1080
    private const val HEIGHT = 1920

    fun renderBitmap(
        todayMinutes: Int,
        dailyGoalMinutes: Int,
        streakDays: Int,
        focusScore: Int,
        level: Int,
        rankName: String,
        isLightStyle: Boolean,
        weeklyMinutes: List<Int> = emptyList(),
        weeklyLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
        themeColors: PosterThemeColors = PosterThemeColors.defaultFor(isLightStyle)
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. High-contrast vertical theme gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(),
                intArrayOf(themeColors.bgTop, themeColors.bgMid, themeColors.bgBottom),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, WIDTH.toFloat(), HEIGHT.toFloat(), bgPaint)

        // Subtle decorative geometric & radial light accents (crisp, zero blur lag)
        drawGlow(canvas, 900f, 240f, 520f, withAlpha(themeColors.accentStart, if (themeColors.isLight) 42 else 62))
        drawGlow(canvas, 170f, 1180f, 540f, withAlpha(themeColors.accentEnd, if (themeColors.isLight) 32 else 46))
        drawGlow(canvas, 820f, 1680f, 440f, withAlpha(themeColors.accentStart, if (themeColors.isLight) 26 else 40))

        // Subtle concentric orbital hairline rings behind hero section
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = withAlpha(themeColors.accentStart, if (themeColors.isLight) 22 else 30)
        }
        canvas.drawCircle(WIDTH / 2f, 700f, 360f, ringPaint)
        canvas.drawCircle(WIDTH / 2f, 700f, 460f, ringPaint)

        // Outer editorial frame border
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = themeColors.cardStroke
        }
        canvas.drawRoundRect(RectF(42f, 48f, WIDTH - 42f, HEIGHT - 48f), 56f, 56f, framePaint)

        // 2. Top Brand Header + Rank/Level Badge
        drawBrandMark(canvas, 92f, 112f, 84f, themeColors.accentStart)
        val studyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val studyW = studyPaint.measureText("Study")
        canvas.drawText("Study", 198f, 160f, studyPaint)
        val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.accentStart
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Flow", 198f + studyW, 160f, flowPaint)

        val dateStr = SimpleDateFormat("EEEE · MMM d, yyyy", Locale.US).format(Date())
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(dateStr, 198f, 194f, subPaint)

        // Rank/Level Badge pill top-right
        val lvlRect = RectF(706f, 118f, 988f, 188f)
        drawGlassPanel(
            canvas = canvas,
            rect = lvlRect,
            radius = 35f,
            fill = withAlpha(themeColors.accentStart, if (themeColors.isLight) 24 else 48),
            stroke = withAlpha(themeColors.accentStart, 130)
        )
        val lvlTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (themeColors.isLight) themeColors.accentStart else Color.WHITE
            textSize = 25f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("LV $level · ${rankName.uppercase(Locale.US)}", lvlRect.centerX(), 162f, lvlTextPaint)

        // 3. Poster Title Strip
        val headlineTagPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.accentStart
            textSize = 28f
            letterSpacing = 0.14f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("DAILY FOCUS POSTER", WIDTH / 2f, 340f, headlineTagPaint)

        // 4. Hero Focus Hours Card
        val heroRect = RectF(88f, 396f, WIDTH - 88f, 940f)
        drawGlassPanel(canvas, heroRect, 48f, themeColors.cardFill, themeColors.cardStroke)

        // Crisp top-edge 1dp gloss highlight
        val glossPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            shader = LinearGradient(
                heroRect.left + 80f, heroRect.top + 3f,
                heroRect.right - 80f, heroRect.top + 3f,
                intArrayOf(Color.TRANSPARENT, Color.argb(if (themeColors.isLight) 230 else 110, 255, 255, 255), Color.TRANSPARENT),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawLine(heroRect.left + 80f, heroRect.top + 3f, heroRect.right - 80f, heroRect.top + 3f, glossPaint)

        val todayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 28f
            letterSpacing = 0.10f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TOTAL FOCUSED TODAY", WIDTH / 2f, 488f, todayLabelPaint)

        val formattedToday = StudyFlowUiState.formatMinutesCompact(todayMinutes.coerceAtLeast(0))
        val heroValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 186f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            shader = LinearGradient(
                200f, 540f, 880f, 760f,
                intArrayOf(themeColors.inkPrimary, themeColors.accentStart),
                floatArrayOf(0.38f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(formattedToday, WIDTH / 2f, 712f, heroValuePaint)

        val safeGoal = dailyGoalMinutes.coerceAtLeast(1)
        val goalPct = ((todayMinutes * 100f) / safeGoal).toInt().coerceIn(0, 999)
        val goalCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 30f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "$goalPct% of ${StudyFlowUiState.formatMinutesCompact(safeGoal)} daily goal",
            WIDTH / 2f,
            786f,
            goalCaptionPaint
        )

        // Hero Progress Bar
        val barLeft = 166f
        val barRight = WIDTH - 166f
        val barTop = 834f
        val barBottom = 864f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (themeColors.isLight) Color.parseColor("#E2E8F0") else Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 15f, 15f, trackPaint)
        val fillFrac = (todayMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
        if (fillFrac > 0f) {
            val fillRight = (barLeft + (barRight - barLeft) * fillFrac).coerceAtLeast(barLeft + 30f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    barLeft, 0f, barRight, 0f,
                    intArrayOf(themeColors.accentStart, themeColors.accentEnd),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barBottom), 15f, 15f, fillPaint)
        }

        // 5. Two Bold Feature Tiles: Active Streak (with crisp Canvas Flame Vector!) + Focus Score
        val tileTop = 992f
        val tileBottom = 1272f
        val gap = 28f
        val tileW = (WIDTH - 176f - gap) / 2f

        // Streak tile with vector flame
        val streakRect = RectF(88f, tileTop, 88f + tileW, tileBottom)
        drawGlassPanel(canvas, streakRect, 40f, themeColors.cardFill, themeColors.cardStroke)
        drawFlameVector(
            canvas = canvas,
            cx = streakRect.centerX(),
            cy = streakRect.top + 82f,
            size = 56f,
            outerColor = Color.parseColor("#F59E0B"),
            innerColor = Color.parseColor("#FEF08A")
        )
        val statValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 72f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("${streakDays}d", streakRect.centerX(), streakRect.top + 198f, statValPaint)
        val statLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 23f
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("ACTIVE STREAK", streakRect.centerX(), streakRect.top + 242f, statLblPaint)

        // Focus Score tile
        val scoreRect = RectF(88f + tileW + gap, tileTop, WIDTH - 88f, tileBottom)
        drawGlassPanel(canvas, scoreRect, 40f, themeColors.cardFill, themeColors.cardStroke)
        val scoreBadgePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.accentStart
            textSize = 30f
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("SCORE / 100", scoreRect.centerX(), scoreRect.top + 86f, scoreBadgePaint)
        canvas.drawText("$focusScore", scoreRect.centerX(), scoreRect.top + 198f, statValPaint)
        canvas.drawText("FOCUS SCORE", scoreRect.centerX(), scoreRect.top + 242f, statLblPaint)

        // 6. Mini 7-Day Consistency Bar Strip
        val stripRect = RectF(88f, 1324f, WIDTH - 88f, 1664f)
        drawGlassPanel(canvas, stripRect, 40f, themeColors.cardFill, themeColors.cardStroke)
        val stripTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 26f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("7-DAY CONSISTENCY STRIP", 138f, 1388f, stripTitlePaint)

        val bars = if (weeklyMinutes.size == 7) weeklyMinutes else List(7) { idx ->
            if (idx == 6) todayMinutes else (todayMinutes * (0.4f + (idx % 3) * 0.25f)).toInt()
        }
        val maxBar = (bars.maxOrNull() ?: 0).coerceAtLeast(30)
        val plotLeft = 148f
        val plotRight = WIDTH - 148f
        val plotTop = 1428f
        val plotBottom = 1582f
        val plotH = plotBottom - plotTop
        val colW = (plotRight - plotLeft) / 7f

        val dayLblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        for (i in 0 until 7) {
            val mins = bars[i].coerceAtLeast(0)
            val cx = plotLeft + colW * (i + 0.5f)
            val barW = colW * 0.50f
            val bgTrack = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (themeColors.isLight) Color.parseColor("#E2E8F0") else Color.argb(34, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(cx - barW / 2f, plotTop, cx + barW / 2f, plotBottom), 14f, 14f, bgTrack)
            if (mins > 0) {
                val frac = (mins.toFloat() / maxBar.toFloat()).coerceIn(0.10f, 1f)
                val barH = plotH * frac
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx, plotBottom - barH, cx, plotBottom,
                        intArrayOf(themeColors.accentStart, themeColors.accentEnd),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(RectF(cx - barW / 2f, plotBottom - barH, cx + barW / 2f, plotBottom), 14f, 14f, barPaint)
            }
            canvas.drawText(weeklyLabels.getOrElse(i) { "" }.take(1), cx, plotBottom + 44f, dayLblPaint)
        }

        // 7. Subtle "Made with StudyFlow" Footer Badge
        val footerPill = RectF(WIDTH / 2f - 230f, 1744f, WIDTH / 2f + 230f, 1816f)
        drawGlassPanel(
            canvas = canvas,
            rect = footerPill,
            radius = 36f,
            fill = withAlpha(themeColors.inkPrimary, if (themeColors.isLight) 12 else 22),
            stroke = themeColors.cardStroke
        )
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Made with StudyFlow", footerPill.centerX(), 1790f, footerPaint)

        return bitmap
    }

    fun shareDailyCardPng(
        context: Context,
        todayMinutes: Int,
        dailyGoalMinutes: Int,
        streakDays: Int,
        focusScore: Int,
        level: Int,
        rankName: String,
        isLightStyle: Boolean,
        weeklyMinutes: List<Int> = emptyList(),
        weeklyLabels: List<String> = listOf("M", "T", "W", "T", "F", "S", "S"),
        themeColors: PosterThemeColors = PosterThemeColors.defaultFor(isLightStyle)
    ): Result<Unit> = runCatching {
        val bitmap = renderBitmap(
            todayMinutes = todayMinutes,
            dailyGoalMinutes = dailyGoalMinutes,
            streakDays = streakDays,
            focusScore = focusScore,
            level = level,
            rankName = rankName,
            isLightStyle = isLightStyle,
            weeklyMinutes = weeklyMinutes,
            weeklyLabels = weeklyLabels,
            themeColors = themeColors
        )
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "studyflow_story_${System.currentTimeMillis()}.png")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        bitmap.recycle()

        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "image/png"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "StudyFlow · Daily Focus Poster")
            putExtra(
                Intent.EXTRA_TEXT,
                "Today on StudyFlow: ${StudyFlowUiState.formatMinutesCompact(todayMinutes)} focused · ${streakDays}d streak · Lv $level $rankName.\nhttps://play.google.com/store/apps/details?id=com.mayank.studyflow"
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Progress Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    internal fun drawFlameVector(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        size: Float,
        outerColor: Int,
        innerColor: Int
    ) {
        val s = size / 2f
        val outerPath = Path().apply {
            moveTo(cx, cy - s * 1.15f)
            cubicTo(cx + s * 0.45f, cy - s * 0.5f, cx + s * 0.92f, cy - s * 0.1f, cx + s * 0.72f, cy + s * 0.62f)
            cubicTo(cx + s * 0.58f, cy + s * 1.02f, cx + s * 0.25f, cy + s * 1.18f, cx, cy + s * 1.18f)
            cubicTo(cx - s * 0.28f, cy + s * 1.18f, cx - s * 0.62f, cy + s * 1.00f, cx - s * 0.76f, cy + s * 0.58f)
            cubicTo(cx - s * 0.94f, cy - s * 0.04f, cx - s * 0.55f, cy - s * 0.42f, cx - s * 0.26f, cy - s * 0.70f)
            cubicTo(cx - s * 0.22f, cy - s * 0.42f, cx - s * 0.08f, cy - s * 0.34f, cx, cy - s * 1.15f)
            close()
        }
        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = outerColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(outerPath, outerPaint)

        val innerPath = Path().apply {
            moveTo(cx, cy - s * 0.26f)
            cubicTo(cx + s * 0.34f, cy + s * 0.10f, cx + s * 0.42f, cy + s * 0.58f, cx + s * 0.22f, cy + s * 0.88f)
            cubicTo(cx + s * 0.10f, cy + s * 1.02f, cx - s * 0.10f, cy + s * 1.02f, cx - s * 0.22f, cy + s * 0.88f)
            cubicTo(cx - s * 0.42f, cy + s * 0.58f, cx - s * 0.34f, cy + s * 0.10f, cx, cy - s * 0.26f)
            close()
        }
        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = innerColor
            style = Paint.Style.FILL
        }
        canvas.drawPath(innerPath, innerPaint)
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun drawGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, radius, color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawGlassPanel(canvas: Canvas, rect: RectF, radius: Float, fill: Int, stroke: Int) {
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = fill }
        canvas.drawRoundRect(rect, radius, radius, p)
        val s = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = stroke
        }
        canvas.drawRoundRect(rect, radius, radius, s)
    }

    private fun drawBrandMark(canvas: Canvas, left: Float, top: Float, size: Float, accent: Int) {
        val cx = left + size * 0.50f
        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, top, left + size, top + size,
                intArrayOf(Color.parseColor("#4C1D95"), Color.parseColor("#2E1270"), Color.parseColor("#1F0B4F")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.24f, size * 0.24f, bg)

        drawGlow(canvas, cx, top + size * 0.56f, size * 0.44f, withAlpha(accent, 90))

        // Owl head & ear tufts
        val headPath = Path().apply {
            moveTo(cx - size * 0.20f, top + size * 0.36f)
            quadTo(cx - size * 0.34f, top + size * 0.29f, cx - size * 0.36f, top + size * 0.22f)
            quadTo(cx - size * 0.39f, top + size * 0.31f, cx - size * 0.33f, top + size * 0.41f)
            quadTo(cx - size * 0.37f, top + size * 0.55f, cx - size * 0.32f, top + size * 0.65f)
            quadTo(cx - size * 0.22f, top + size * 0.80f, cx, top + size * 0.90f)
            quadTo(cx + size * 0.22f, top + size * 0.80f, cx + size * 0.32f, top + size * 0.65f)
            quadTo(cx + size * 0.37f, top + size * 0.55f, cx + size * 0.33f, top + size * 0.41f)
            quadTo(cx + size * 0.39f, top + size * 0.31f, cx + size * 0.36f, top + size * 0.22f)
            quadTo(cx + size * 0.34f, top + size * 0.29f, cx + size * 0.20f, top + size * 0.36f)
            quadTo(cx, top + size * 0.31f, cx - size * 0.20f, top + size * 0.36f)
            close()
        }
        val headPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                cx, top + size * 0.22f, cx, top + size * 0.90f,
                intArrayOf(Color.parseColor("#DCD3FF"), Color.parseColor("#C4B5FD"), Color.parseColor("#9F8CE8")),
                null,
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawPath(headPath, headPaint)

        // White heart facial disc
        val facePath = Path().apply {
            moveTo(cx, top + size * 0.47f)
            cubicTo(cx - size * 0.09f, top + size * 0.37f, cx - size * 0.31f, top + size * 0.39f, cx - size * 0.30f, top + size * 0.56f)
            quadTo(cx - size * 0.28f, top + size * 0.71f, cx, top + size * 0.75f)
            quadTo(cx + size * 0.28f, top + size * 0.71f, cx + size * 0.30f, top + size * 0.56f)
            cubicTo(cx + size * 0.31f, top + size * 0.39f, cx + size * 0.09f, top + size * 0.37f, cx, top + size * 0.47f)
            close()
        }
        canvas.drawPath(facePath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })

        // Eyes
        val eyeY = top + size * 0.55f
        val eyeOx = size * 0.155f
        val eyeRing = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.022f).coerceAtLeast(1.8f)
            color = Color.parseColor("#5B3F9E")
        }
        val eyeFill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E1240") }
        val glint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * eyeOx
            canvas.drawCircle(ex, eyeY, size * 0.115f, eyeRing)
            canvas.drawCircle(ex, eyeY, size * 0.088f, eyeFill)
            canvas.drawCircle(ex - size * 0.025f, eyeY - size * 0.022f, size * 0.026f, glint)
        }

        // Golden beak
        val beak = Path().apply {
            moveTo(cx, top + size * 0.555f)
            cubicTo(cx + size * 0.055f, top + size * 0.555f, cx + size * 0.055f, top + size * 0.635f, cx, top + size * 0.695f)
            cubicTo(cx - size * 0.055f, top + size * 0.635f, cx - size * 0.055f, top + size * 0.555f, cx, top + size * 0.555f)
            close()
        }
        canvas.drawPath(beak, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") })

        // Graduation cap
        val capBand = Path().apply {
            moveTo(cx - size * 0.15f, top + size * 0.22f)
            lineTo(cx + size * 0.15f, top + size * 0.22f)
            lineTo(cx + size * 0.175f, top + size * 0.315f)
            quadTo(cx, top + size * 0.355f, cx - size * 0.175f, top + size * 0.315f)
            close()
        }
        canvas.drawPath(capBand, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#281854") })

        val capBoard = Path().apply {
            moveTo(cx, top + size * 0.085f)
            lineTo(cx + size * 0.265f, top + size * 0.185f)
            lineTo(cx, top + size * 0.285f)
            lineTo(cx - size * 0.265f, top + size * 0.185f)
            close()
        }
        canvas.drawPath(capBoard, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#4C3B82") })

        val gold = Color.parseColor("#FBBF24")
        canvas.drawCircle(cx, top + size * 0.182f, size * 0.024f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
        val cord = Path().apply {
            moveTo(cx, top + size * 0.182f)
            lineTo(cx + size * 0.205f, top + size * 0.208f)
            lineTo(cx + size * 0.21f, top + size * 0.305f)
        }
        canvas.drawPath(
            cord,
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = gold
                style = Paint.Style.STROKE
                strokeWidth = (size * 0.022f).coerceAtLeast(1.8f)
                strokeCap = Paint.Cap.ROUND
            }
        )
        val tassel = Path().apply {
            moveTo(cx + size * 0.21f, top + size * 0.295f)
            lineTo(cx + size * 0.238f, top + size * 0.365f)
            lineTo(cx + size * 0.182f, top + size * 0.365f)
            close()
        }
        canvas.drawPath(tassel, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = gold })
    }
}
