package com.mayank.studyflow.ui.insights

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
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
 * Renders a razor-sharp 1080×1080 square "Today's Focus Card" PNG for StudyFlow
 * in either luxury Red & White Light style or Deep Midnight Dark style,
 * ready to share straight to Instagram Stories, WhatsApp, or any ShareSheet target.
 */
object DailyMomentumCardGenerator {

    private const val SIZE = 1080

    fun renderBitmap(
        todayMinutes: Int,
        dailyGoalMinutes: Int,
        streakDays: Int,
        focusScore: Int,
        level: Int,
        rankName: String,
        isLightStyle: Boolean
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Background gradient
        val bgColors = if (isLightStyle) {
            intArrayOf(
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#FFF1F2"),
                Color.parseColor("#F8FAFC")
            )
        } else {
            intArrayOf(
                Color.parseColor("#060912"),
                Color.parseColor("#111321"),
                Color.parseColor("#07090F")
            )
        }
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, SIZE.toFloat(), SIZE.toFloat(),
                bgColors,
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, SIZE.toFloat(), SIZE.toFloat(), bgPaint)

        // Soft ambient glows
        if (isLightStyle) {
            drawGlow(canvas, 920f, 140f, 440f, Color.argb(46, 244, 63, 94))
            drawGlow(canvas, 160f, 940f, 460f, Color.argb(36, 251, 113, 133))
        } else {
            drawGlow(canvas, 180f, 180f, 460f, Color.argb(56, 225, 29, 72))
            drawGlow(canvas, 900f, 880f, 480f, Color.argb(48, 99, 102, 241))
        }

        val inkPrimary = if (isLightStyle) Color.parseColor("#0F172A") else Color.WHITE
        val inkSecondary = if (isLightStyle) Color.parseColor("#475569") else Color.parseColor("#94A3B8")
        val crimson = Color.parseColor("#E11D48")
        val rose = Color.parseColor("#F43F5E")
        val cardFill = if (isLightStyle) Color.argb(232, 255, 255, 255) else Color.argb(34, 255, 255, 255)
        val cardStroke = if (isLightStyle) Color.parseColor("#FECDD3") else Color.argb(52, 255, 255, 255)

        // Outer glass frame
        val framePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = cardStroke
        }
        canvas.drawRoundRect(RectF(42f, 42f, SIZE - 42f, SIZE - 42f), 52f, 52f, framePaint)

        // 2. Top Brand Row
        drawBrandMark(canvas, 86f, 84f, 76f)
        val studyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val studyW = studyPaint.measureText("Study")
        canvas.drawText("Study", 182f, 130f, studyPaint)
        val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = rose
            textSize = 44f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Flow", 182f + studyW, 130f, flowPaint)

        val dateStr = SimpleDateFormat("EEE, MMM d", Locale.US).format(Date())
        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(dateStr, 182f, 162f, subPaint)

        // Level pill top-right
        val lvlRect = RectF(738f, 92f, 994f, 158f)
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightStyle) Color.parseColor("#FFE4E6") else Color.argb(46, 244, 63, 94)
        }
        canvas.drawRoundRect(lvlRect, 33f, 33f, pillPaint)
        val lvlBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(120, 225, 29, 72)
        }
        canvas.drawRoundRect(lvlRect, 33f, 33f, lvlBorder)
        val lvlTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightStyle) crimson else Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Lv $level · $rankName", lvlRect.centerX(), 134f, lvlTextPaint)

        // 3. Hero Card: Today's Hours & Progress Bar
        val heroRect = RectF(86f, 224f, SIZE - 86f, 616f)
        drawGlassPanel(canvas, heroRect, 42f, cardFill, cardStroke)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = crimson
            textSize = 26f
            letterSpacing = 0.08f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TODAY'S FOCUS", SIZE / 2f, 304f, labelPaint)

        val formattedToday = StudyFlowUiState.formatMinutesCompact(todayMinutes.coerceAtLeast(0))
        val heroValuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 132f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(formattedToday, SIZE / 2f, 466f, heroValuePaint)

        val safeGoal = dailyGoalMinutes.coerceAtLeast(1)
        val goalPct = ((todayMinutes * 100f) / safeGoal).toInt().coerceIn(0, 999)
        val goalCaptionPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "$goalPct% of ${StudyFlowUiState.formatMinutesCompact(safeGoal)} daily goal",
            SIZE / 2f,
            522f,
            goalCaptionPaint
        )

        // Progress bar inside hero card
        val barLeft = 160f
        val barRight = SIZE - 160f
        val barTop = 552f
        val barBottom = 574f
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (isLightStyle) Color.parseColor("#E2E8F0") else Color.argb(46, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(barLeft, barTop, barRight, barBottom), 12f, 12f, trackPaint)
        val fillFrac = (todayMinutes.toFloat() / safeGoal.toFloat()).coerceIn(0f, 1f)
        if (fillFrac > 0f) {
            val fillRight = (barLeft + (barRight - barLeft) * fillFrac).coerceAtLeast(barLeft + 24f)
            val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(
                    barLeft, 0f, barRight, 0f,
                    intArrayOf(crimson, Color.parseColor("#FB7185")),
                    null,
                    Shader.TileMode.CLAMP
                )
            }
            canvas.drawRoundRect(RectF(barLeft, barTop, fillRight, barBottom), 12f, 12f, fillPaint)
        }

        // 4. Three Crisp Stat Tiles (Streak / Focus Score / Level)
        val tileTop = 656f
        val tileBottom = 886f
        val gap = 24f
        val totalW = SIZE - 172f
        val tileW = (totalW - gap * 2f) / 3f

        drawStatTile(
            canvas = canvas,
            rect = RectF(86f, tileTop, 86f + tileW, tileBottom),
            title = "STREAK",
            value = "${streakDays}d",
            sub = "Active run",
            accent = Color.parseColor("#F59E0B"),
            fill = cardFill,
            stroke = cardStroke,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )
        drawStatTile(
            canvas = canvas,
            rect = RectF(86f + tileW + gap, tileTop, 86f + tileW * 2f + gap, tileBottom),
            title = "FOCUS SCORE",
            value = "$focusScore",
            sub = "Out of 100",
            accent = rose,
            fill = cardFill,
            stroke = cardStroke,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )
        drawStatTile(
            canvas = canvas,
            rect = RectF(86f + (tileW + gap) * 2f, tileTop, SIZE - 86f, tileBottom),
            title = "LEVEL",
            value = "Lv $level",
            sub = rankName,
            accent = if (isLightStyle) Color.parseColor("#0EA5E9") else Color.parseColor("#38BDF8"),
            fill = cardFill,
            stroke = cardStroke,
            inkPrimary = inkPrimary,
            inkSecondary = inkSecondary
        )

        // 5. Footer branding
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Focus deeper. Build daily momentum.", SIZE / 2f, 962f, footerPaint)
        val tinyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(170, Color.red(inkSecondary), Color.green(inkSecondary), Color.blue(inkSecondary))
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("StudyFlow · Daily Momentum Card", SIZE / 2f, 998f, tinyPaint)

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
        isLightStyle: Boolean
    ): Result<Unit> = runCatching {
        val bitmap = renderBitmap(
            todayMinutes = todayMinutes,
            dailyGoalMinutes = dailyGoalMinutes,
            streakDays = streakDays,
            focusScore = focusScore,
            level = level,
            rankName = rankName,
            isLightStyle = isLightStyle
        )
        val dir = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(dir, "studyflow_today_${System.currentTimeMillis()}.png")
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
            putExtra(Intent.EXTRA_SUBJECT, "StudyFlow · Today's Focus")
            putExtra(
                Intent.EXTRA_TEXT,
                "Today on StudyFlow: ${StudyFlowUiState.formatMinutesCompact(todayMinutes)} focused · ${streakDays}d streak · Focus Score $focusScore."
            )
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        val chooser = Intent.createChooser(shareIntent, "Share Today's Focus Card").apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(chooser)
    }

    private fun drawStatTile(
        canvas: Canvas,
        rect: RectF,
        title: String,
        value: String,
        sub: String,
        accent: Int,
        fill: Int,
        stroke: Int,
        inkPrimary: Int,
        inkSecondary: Int
    ) {
        drawGlassPanel(canvas, rect, 32f, fill, stroke)
        val titleP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accent
            textSize = 20f
            letterSpacing = 0.06f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(title, rect.centerX(), rect.top + 60f, titleP)

        val valP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkPrimary
            textSize = 62f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(value, rect.centerX(), rect.top + 144f, valP)

        val subP = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = inkSecondary
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(sub, rect.centerX(), rect.top + 190f, subP)
    }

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

    private fun drawBrandMark(canvas: Canvas, left: Float, top: Float, size: Float) {
        val cx = left + size / 2f
        val cy = top + size * 0.54f
        val r = size * 0.35f
        val stroke = (size * 0.068f).coerceAtLeast(3f)
        val red = Color.parseColor("#F43F5E")

        val bg = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0B0F") }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.24f, size * 0.24f, bg)

        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.WHITE
        }
        canvas.drawCircle(cx, cy, r, ring)

        val arc = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke * 0.72f
            color = red
        }
        val inset = stroke * 0.9f
        canvas.drawArc(RectF(cx - r + inset, cy - r + inset, cx + r - inset, cy + r - inset), -85f, 82f, false, arc)

        val tick = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke * 0.42f
        }
        for (i in 0 until 4) {
            val angle = (i * 90.0 - 90.0) * (PI / 180.0)
            canvas.drawLine(
                cx + cos(angle).toFloat() * r * 0.66f,
                cy + sin(angle).toFloat() * r * 0.66f,
                cx + cos(angle).toFloat() * r * 0.84f,
                cy + sin(angle).toFloat() * r * 0.84f,
                tick
            )
        }

        val hand = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke * 0.56f
        }
        canvas.drawLine(cx, cy, cx + r * 0.42f, cy - r * 0.42f, hand)
        hand.color = red
        hand.strokeWidth = stroke * 0.36f
        canvas.drawLine(cx, cy, cx - r * 0.34f, cy + r * 0.44f, hand)
    }
}
