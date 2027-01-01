package com.mayank.studyflow.ui.insights

import android.content.ContentValues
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
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mayank.studyflow.data.StudyFlowUiState
import com.mayank.studyflow.data.WeeklyReportData
import java.io.File
import java.io.FileOutputStream
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Generates razor-sharp 1080×1920 (9:16) Instagram Story / WhatsApp Status Weekly Report Card PNGs
 * matching the active StudyFlowTheme, completely offscreen using Android Canvas/Bitmap.
 */
object WeeklyReportCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1920

    fun renderBitmap(
        report: WeeklyReportData,
        themeColors: PosterThemeColors = PosterThemeColors.defaultFor(isLightStyle = false)
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Theme-matched gradient backdrop
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(),
                intArrayOf(themeColors.bgTop, themeColors.bgMid, themeColors.bgBottom),
                floatArrayOf(0f, 0.50f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Soft decorative radial accents & orbital hairline rings (zero blur)
        drawRadialGlow(canvas, 180f, 220f, 520f, withAlpha(themeColors.accentStart, if (themeColors.isLight) 36 else 56))
        drawRadialGlow(canvas, 920f, 760f, 560f, withAlpha(themeColors.accentEnd, if (themeColors.isLight) 28 else 44))
        drawRadialGlow(canvas, 540f, 1620f, 520f, withAlpha(themeColors.accentStart, if (themeColors.isLight) 24 else 42))

        val orbitPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = withAlpha(themeColors.accentStart, if (themeColors.isLight) 20 else 28)
        }
        canvas.drawCircle(CARD_WIDTH / 2f, 650f, 390f, orbitPaint)

        // Outer glass frame border
        val frameBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.6f
            color = themeColors.cardStroke
        }
        canvas.drawRoundRect(RectF(42f, 48f, CARD_WIDTH - 42f, CARD_HEIGHT - 48f), 54f, 54f, frameBorder)

        // 2. Top Brand Row + Rank/XP Badge
        drawStudyFlowLogo(canvas, 90f, 108f, 84f, themeColors.accentStart)
        val studyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val studyWidth = studyPaint.measureText("Study")
        canvas.drawText("Study", 196f, 156f, studyPaint)

        val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.accentStart
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Flow", 196f + studyWidth, 156f, flowPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 24f
        }
        canvas.drawText("Weekly Focus Report", 196f, 190f, subtitlePaint)

        val xpBadgeRect = RectF(700f, 108f, 990f, 188f)
        drawGlassRect(
            canvas, xpBadgeRect, 40f,
            withAlpha(themeColors.accentStart, if (themeColors.isLight) 24 else 48),
            withAlpha(themeColors.accentStart, 130)
        )
        val xpLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (themeColors.isLight) themeColors.accentStart else Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Lv ${report.level} · ${report.rankName}", xpBadgeRect.centerX(), 144f, xpLabelPaint)
        val xpSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("${report.lifetimeXp} XP", xpBadgeRect.centerX(), 172f, xpSubPaint)

        // 3. Headline
        val weekTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 62f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(report.title, 92f, 326f, weekTitlePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 28f
        }
        canvas.drawText(report.dateRangeLabel.ifBlank { "Past 7 Days" }, 92f, 370f, datePaint)

        // 4. Hero Total Focus Hours Card
        val heroRect = RectF(88f, 428f, CARD_WIDTH - 88f, 744f)
        drawGlassRect(canvas, heroRect, 44f, themeColors.cardFill, themeColors.cardStroke)

        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 26f
            letterSpacing = 0.10f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TOTAL FOCUS HOURS", 142f, 502f, heroLabelPaint)

        val heroValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 138f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            shader = LinearGradient(
                142f, 520f, 740f, 670f,
                intArrayOf(themeColors.inkPrimary, themeColors.accentStart),
                floatArrayOf(0.4f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(StudyFlowUiState.formatMinutesCompact(report.totalMinutes), 142f, 646f, heroValPaint)

        val avgPerDay = if (report.activeDays > 0) report.totalMinutes / report.activeDays else 0
        val avgRect = RectF(692f, 540f, 944f, 642f)
        drawGlassRect(
            canvas, avgRect, 28f,
            withAlpha(themeColors.accentStart, if (themeColors.isLight) 18 else 38),
            withAlpha(themeColors.accentStart, 96)
        )
        val avgValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.accentStart
            textSize = 32f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(StudyFlowUiState.formatMinutesCompact(avgPerDay), avgRect.centerX(), 586f, avgValPaint)
        val avgSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 20f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("avg / active day", avgRect.centerX(), 618f, avgSubPaint)

        // 5. Three Stat Tiles Row (Sessions / Active Days / Active Streak with Flame Vector!)
        val tileGap = 24f
        val tileW = (CARD_WIDTH - 176f - tileGap * 2f) / 3f
        val tileTop = 790f
        val tileBot = 1044f

        val tileValues = listOf(
            Triple("${report.sessionsCount}", "SESSIONS", themeColors.accentStart),
            Triple("${report.activeDays}/7", "ACTIVE DAYS", Color.parseColor("#10B981")),
            Triple("${report.streakDays}d", "STREAK", Color.parseColor("#FBBF24"))
        )
        tileValues.forEachIndexed { idx, (value, label, accentCol) ->
            val left = 88f + idx * (tileW + tileGap)
            val rect = RectF(left, tileTop, left + tileW, tileBot)
            drawGlassRect(canvas, rect, 34f, themeColors.cardFill, themeColors.cardStroke)

            if (idx == 2) {
                DailyMomentumCardGenerator.drawFlameVector(
                    canvas = canvas,
                    cx = rect.centerX(),
                    cy = rect.top + 60f,
                    size = 44f,
                    outerColor = Color.parseColor("#F59E0B"),
                    innerColor = Color.parseColor("#FEF08A")
                )
            }

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = accentCol
                textSize = 58f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(value, rect.centerX(), if (idx == 2) rect.top + 168f else rect.top + 140f, valPaint)

            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = themeColors.inkSecondary
                textSize = 20f
                letterSpacing = 0.06f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(label, rect.centerX(), rect.top + 214f, lblPaint)
        }

        // 6. Crisp Mon–Sun Consistency Bar Chart Card
        val chartRect = RectF(88f, 1094f, CARD_WIDTH - 88f, 1666f)
        drawGlassRect(canvas, chartRect, 42f, themeColors.cardFill, themeColors.cardStroke)

        val chartTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 28f
            letterSpacing = 0.06f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("DAILY CONSISTENCY (MON–SUN)", 140f, 1166f, chartTitlePaint)

        val maxMin = (report.dailyMinutes.maxOrNull() ?: 0).coerceAtLeast(30)
        val plotLeft = 148f
        val plotRight = CARD_WIDTH - 148f
        val plotTop = 1234f
        val plotBottom = 1564f
        val plotH = plotBottom - plotTop
        val colW = (plotRight - plotLeft) / 7f

        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = withAlpha(themeColors.inkSecondary, 44)
            strokeWidth = 2f
        }
        canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, guidePaint)
        canvas.drawLine(plotLeft, plotTop + plotH * 0.5f, plotRight, plotTop + plotH * 0.5f, guidePaint)

        val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkSecondary
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val barValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = themeColors.inkPrimary
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }

        for (i in 0 until 7) {
            val mins = report.dailyMinutes.getOrElse(i) { 0 }
            val cx = plotLeft + colW * (i + 0.5f)
            val barW = colW * 0.50f
            val frac = if (mins > 0) (mins.toFloat() / maxMin.toFloat()).coerceIn(0.08f, 1f) else 0f
            val barH = plotH * frac

            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = if (themeColors.isLight) Color.parseColor("#E2E8F0") else Color.argb(30, 255, 255, 255)
            }
            canvas.drawRoundRect(RectF(cx - barW / 2f, plotTop, cx + barW / 2f, plotBottom), 16f, 16f, trackPaint)

            if (barH > 0f) {
                val barRect = RectF(cx - barW / 2f, plotBottom - barH, cx + barW / 2f, plotBottom)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx, plotBottom - barH, cx, plotBottom,
                        intArrayOf(themeColors.accentStart, themeColors.accentEnd),
                        null,
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(barRect, 16f, 16f, barPaint)
                canvas.drawText(
                    if (mins >= 60) StudyFlowUiState.formatMinutesCompact(mins) else "${mins}m",
                    cx,
                    (plotBottom - barH - 14f).coerceAtLeast(plotTop - 4f),
                    barValPaint
                )
            }

            canvas.drawText(report.dayLabels.getOrElse(i) { "" }, cx, plotBottom + 48f, dayLabelPaint)
        }

        // 7. Subtle "Made with StudyFlow" Footer Badge
        val footerPill = RectF(CARD_WIDTH / 2f - 230f, 1744f, CARD_WIDTH / 2f + 230f, 1816f)
        drawGlassRect(
            canvas, footerPill, 36f,
            withAlpha(themeColors.inkPrimary, if (themeColors.isLight) 12 else 22),
            themeColors.cardStroke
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

    fun shareReportPng(
        context: Context,
        report: WeeklyReportData,
        themeColors: PosterThemeColors = PosterThemeColors.defaultFor(isLightStyle = false)
    ): Result<Unit> {
        return runCatching {
            val bitmap = renderBitmap(report, themeColors)
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val safeName = report.title.lowercase().replace(" ", "_")
            val file = File(dir, "studyflow_${safeName}_${System.currentTimeMillis()}.png")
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
                putExtra(Intent.EXTRA_SUBJECT, "StudyFlow ${report.title} Report")
                putExtra(
                    Intent.EXTRA_TEXT,
                    "My ${report.title} focus total on StudyFlow: ${StudyFlowUiState.formatMinutesCompact(report.totalMinutes)} (${report.sessionsCount} sessions, ${report.streakDays}d streak).\nhttps://play.google.com/store/apps/details?id=com.mayank.studyflow"
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Weekly Report Card").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun saveReportPngToGallery(
        context: Context,
        report: WeeklyReportData,
        themeColors: PosterThemeColors = PosterThemeColors.defaultFor(isLightStyle = false)
    ): Result<String> {
        return runCatching {
            val bitmap = renderBitmap(report, themeColors)
            val safeName = report.title.lowercase().replace(" ", "_")
            val fileName = "StudyFlow_${safeName}_${System.currentTimeMillis()}.png"

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(
                        MediaStore.Images.Media.RELATIVE_PATH,
                        "${Environment.DIRECTORY_PICTURES}/StudyFlow"
                    )
                    put(MediaStore.Images.Media.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: error("Could not create MediaStore entry")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("Could not open output stream")

                values.clear()
                values.put(MediaStore.Images.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
            } else {
                val legacyDir = File(
                    context.getExternalFilesDir(Environment.DIRECTORY_PICTURES),
                    "StudyFlow"
                ).apply { mkdirs() }
                val outFile = File(legacyDir, fileName)
                FileOutputStream(outFile).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
            }
            bitmap.recycle()
            "Saved to Pictures/StudyFlow"
        }
    }

    private fun withAlpha(color: Int, alpha: Int): Int =
        Color.argb(alpha.coerceIn(0, 255), Color.red(color), Color.green(color), Color.blue(color))

    private fun drawRadialGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(cx, cy, radius, color, Color.TRANSPARENT, Shader.TileMode.CLAMP)
        }
        canvas.drawCircle(cx, cy, radius, paint)
    }

    private fun drawGlassRect(
        canvas: Canvas,
        rect: RectF,
        cornerRadius: Float,
        fillColor: Int,
        strokeColor: Int
    ) {
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            color = fillColor
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, fillPaint)

        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            color = strokeColor
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
    }

    private fun drawStudyFlowLogo(canvas: Canvas, left: Float, top: Float, size: Float, accent: Int) {
        val cx = left + size * 0.50f
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                left, top, left + size, top + size,
                intArrayOf(Color.parseColor("#4C1D95"), Color.parseColor("#2E1270"), Color.parseColor("#1F0B4F")),
                floatArrayOf(0f, 0.55f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.24f, size * 0.24f, bgPaint)

        // Subtle aura glow
        drawRadialGlow(canvas, cx, top + size * 0.56f, size * 0.44f, withAlpha(accent, 90))

        // Lavender owl head & ear tufts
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

        // Crisp white heart facial disc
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
        val eyeRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.022f).coerceAtLeast(1.8f)
            color = Color.parseColor("#5B3F9E")
        }
        val eyeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#1E1240") }
        val glintPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        listOf(-1f, 1f).forEach { dir ->
            val ex = cx + dir * eyeOx
            canvas.drawCircle(ex, eyeY, size * 0.115f, eyeRingPaint)
            canvas.drawCircle(ex, eyeY, size * 0.088f, eyeFillPaint)
            canvas.drawCircle(ex - size * 0.025f, eyeY - size * 0.022f, size * 0.026f, glintPaint)
        }

        // Golden beak
        val beakPath = Path().apply {
            moveTo(cx, top + size * 0.555f)
            cubicTo(cx + size * 0.055f, top + size * 0.555f, cx + size * 0.055f, top + size * 0.635f, cx, top + size * 0.695f)
            cubicTo(cx - size * 0.055f, top + size * 0.635f, cx - size * 0.055f, top + size * 0.555f, cx, top + size * 0.555f)
            close()
        }
        canvas.drawPath(beakPath, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") })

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

        // Gold cord & tassel
        val goldPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            style = Paint.Style.STROKE
            strokeWidth = (size * 0.022f).coerceAtLeast(1.8f)
            strokeCap = Paint.Cap.ROUND
        }
        canvas.drawCircle(cx, top + size * 0.182f, size * 0.024f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") })
        val cord = Path().apply {
            moveTo(cx, top + size * 0.182f)
            lineTo(cx + size * 0.205f, top + size * 0.208f)
            lineTo(cx + size * 0.21f, top + size * 0.305f)
        }
        canvas.drawPath(cord, goldPaint)
        val tassel = Path().apply {
            moveTo(cx + size * 0.21f, top + size * 0.295f)
            lineTo(cx + size * 0.238f, top + size * 0.365f)
            lineTo(cx + size * 0.182f, top + size * 0.365f)
            close()
        }
        canvas.drawPath(tassel, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#FBBF24") })
    }
}
