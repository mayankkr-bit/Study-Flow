package com.mayank.studyflow.ui.insights

import android.content.ContentValues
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
 * Generates razor-sharp 1080×1350 Dark Midnight Aurora Weekly Report Card PNGs
 * completely offscreen using Android Canvas/Bitmap, then shares via FileProvider
 * or saves directly to the phone's Gallery (Pictures/StudyFlow) via MediaStore.
 */
object WeeklyReportCardGenerator {

    private const val CARD_WIDTH = 1080
    private const val CARD_HEIGHT = 1350

    fun renderBitmap(report: WeeklyReportData): Bitmap {
        val bitmap = Bitmap.createBitmap(CARD_WIDTH, CARD_HEIGHT, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        // 1. Dark Midnight Aurora background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f,
                0f,
                CARD_WIDTH.toFloat(),
                CARD_HEIGHT.toFloat(),
                intArrayOf(
                    Color.parseColor("#060912"),
                    Color.parseColor("#0B1020"),
                    Color.parseColor("#070B14")
                ),
                floatArrayOf(0f, 0.52f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, CARD_WIDTH.toFloat(), CARD_HEIGHT.toFloat(), bgPaint)

        // Soft aurora radial glows (no blur filter overhead)
        drawRadialGlow(canvas, 180f, 170f, 520f, Color.argb(56, 14, 165, 233))
        drawRadialGlow(canvas, 920f, 430f, 560f, Color.argb(50, 99, 102, 241))
        drawRadialGlow(canvas, 540f, 1180f, 560f, Color.argb(46, 244, 63, 94))

        // Outer glass frame border
        val frameRect = RectF(44f, 44f, CARD_WIDTH - 44f, CARD_HEIGHT - 44f)
        val frameBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.5f
            color = Color.argb(48, 255, 255, 255)
        }
        canvas.drawRoundRect(frameRect, 48f, 48f, frameBorder)

        // 2. Top Brand Row: Vector StudyFlow Logo + Title + Level Badge
        drawStudyFlowLogo(canvas, 96f, 96f, 88f)

        val studyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val studyWidth = studyPaint.measureText("Study")
        canvas.drawText("Study", 208f, 148f, studyPaint)

        val flowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F43F5E")
            textSize = 48f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Flow", 208f + studyWidth, 148f, flowPaint)

        val subtitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText("Weekly Focus Report", 208f, 182f, subtitlePaint)

        // Level & XP pill on top-right
        val xpBadgeRect = RectF(748f, 102f, 984f, 178f)
        drawGlassRect(canvas, xpBadgeRect, 38f, Color.argb(38, 244, 63, 94), Color.argb(120, 244, 63, 94))
        val xpLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 24f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("Lv ${report.level} · ${report.rankName}", xpBadgeRect.centerX(), 138f, xpLabelPaint)
        val xpSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#FBBF24")
            textSize = 20f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("${report.lifetimeXp} XP", xpBadgeRect.centerX(), 164f, xpSubPaint)

        // 3. Week Headline & Date Range
        val weekTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 56f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(report.title, 96f, 294f, weekTitlePaint)

        val datePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 28f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(report.dateRangeLabel.ifBlank { "Past 7 Days" }, 96f, 336f, datePaint)

        // 4. Hero Total Focus Time Card
        val heroRect = RectF(96f, 378f, CARD_WIDTH - 96f, 594f)
        drawGlassRect(canvas, heroRect, 36f, Color.argb(200, 19, 26, 44), Color.argb(46, 255, 255, 255))

        val heroLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 24f
            letterSpacing = 0.08f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("TOTAL FOCUS TIME", 142f, 442f, heroLabelPaint)

        val heroValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = 104f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            shader = LinearGradient(
                142f,
                460f,
                640f,
                560f,
                Color.parseColor("#FFFFFF"),
                Color.parseColor("#FDA4AF"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawText(StudyFlowUiState.formatMinutesCompact(report.totalMinutes), 142f, 548f, heroValPaint)

        // Accent pill inside hero card
        val avgPerDay = if (report.activeDays > 0) report.totalMinutes / report.activeDays else 0
        val avgRect = RectF(692f, 456f, 938f, 536f)
        drawGlassRect(canvas, avgRect, 24f, Color.argb(30, 56, 189, 248), Color.argb(90, 56, 189, 248))
        val avgValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#38BDF8")
            textSize = 26f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText(StudyFlowUiState.formatMinutesCompact(avgPerDay), avgRect.centerX(), 492f, avgValPaint)
        val avgSubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 19f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("avg / active day", avgRect.centerX(), 520f, avgSubPaint)

        // 5. Three Stat Tiles Row (Sessions / Active Days / Streak)
        val tileGap = 24f
        val tileW = (CARD_WIDTH - 192f - tileGap * 2f) / 3f
        val tileTop = 626f
        val tileBot = 776f

        val tiles = listOf(
            Triple("${report.sessionsCount}", "SESSIONS", "#F43F5E"),
            Triple("${report.activeDays}/7", "ACTIVE DAYS", "#34D399"),
            Triple("${report.streakDays}d", "STREAK", "#FB923C")
        )
        tiles.forEachIndexed { idx, (value, label, accentHex) ->
            val left = 96f + idx * (tileW + tileGap)
            val rect = RectF(left, tileTop, left + tileW, tileBot)
            drawGlassRect(canvas, rect, 28f, Color.argb(190, 19, 26, 44), Color.argb(38, 255, 255, 255))

            val valPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor(accentHex)
                textSize = 48f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(value, rect.centerX(), 704f, valPaint)

            val lblPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.parseColor("#94A3B8")
                textSize = 19f
                letterSpacing = 0.06f
                textAlign = Paint.Align.CENTER
                typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            }
            canvas.drawText(label, rect.centerX(), 746f, lblPaint)
        }

        // 6. Mon–Sun Bar Chart Card
        val chartRect = RectF(96f, 808f, CARD_WIDTH - 96f, 1188f)
        drawGlassRect(canvas, chartRect, 34f, Color.argb(195, 19, 26, 44), Color.argb(42, 255, 255, 255))

        val chartTitlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = 26f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        canvas.drawText("DAILY BREAKDOWN (MON–SUN)", 140f, 864f, chartTitlePaint)

        val maxMin = (report.dailyMinutes.maxOrNull() ?: 0).coerceAtLeast(30)
        val plotLeft = 148f
        val plotRight = CARD_WIDTH - 148f
        val plotTop = 918f
        val plotBottom = 1116f
        val plotH = plotBottom - plotTop
        val colW = (plotRight - plotLeft) / 7f

        // Subtle horizontal baseline & mid guide
        val guidePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(26, 255, 255, 255)
            strokeWidth = 2f
        }
        canvas.drawLine(plotLeft, plotBottom, plotRight, plotBottom, guidePaint)
        canvas.drawLine(plotLeft, plotTop + plotH * 0.5f, plotRight, plotTop + plotH * 0.5f, guidePaint)

        val dayLabelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#94A3B8")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val barValPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E2E8F0")
            textSize = 19f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }

        for (i in 0 until 7) {
            val mins = report.dailyMinutes.getOrElse(i) { 0 }
            val cx = plotLeft + colW * (i + 0.5f)
            val barW = colW * 0.48f
            val frac = if (mins > 0) (mins.toFloat() / maxMin.toFloat()).coerceIn(0.06f, 1f) else 0f
            val barH = plotH * frac

            // Muted background track
            val trackRect = RectF(cx - barW / 2f, plotTop, cx + barW / 2f, plotBottom)
            val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = Color.argb(22, 255, 255, 255)
            }
            canvas.drawRoundRect(trackRect, 14f, 14f, trackPaint)

            if (barH > 0f) {
                val barRect = RectF(cx - barW / 2f, plotBottom - barH, cx + barW / 2f, plotBottom)
                val barPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    shader = LinearGradient(
                        cx,
                        plotBottom - barH,
                        cx,
                        plotBottom,
                        Color.parseColor("#F43F5E"),
                        Color.parseColor("#BE123C"),
                        Shader.TileMode.CLAMP
                    )
                }
                canvas.drawRoundRect(barRect, 14f, 14f, barPaint)
                canvas.drawText(
                    if (mins >= 60) StudyFlowUiState.formatMinutesCompact(mins) else "${mins}m",
                    cx,
                    (plotBottom - barH - 12f).coerceAtLeast(plotTop - 6f),
                    barValPaint
                )
            }

            canvas.drawText(report.dayLabels.getOrElse(i) { "" }, cx, plotBottom + 42f, dayLabelPaint)
        }

        // 7. Footer Tagline
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#64748B")
            textSize = 22f
            textAlign = Paint.Align.CENTER
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        canvas.drawText(
            "Tracked natively with StudyFlow · Focus deeper, build momentum",
            CARD_WIDTH / 2f,
            1256f,
            footerPaint
        )

        return bitmap
    }

    fun shareReportPng(context: Context, report: WeeklyReportData): Result<Unit> {
        return runCatching {
            val bitmap = renderBitmap(report)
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
                    "My ${report.title} focus total on StudyFlow: ${StudyFlowUiState.formatMinutesCompact(report.totalMinutes)} (${report.sessionsCount} sessions, ${report.streakDays}d streak)."
                )
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(shareIntent, "Share Weekly Report Card").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        }
    }

    fun saveReportPngToGallery(context: Context, report: WeeklyReportData): Result<String> {
        return runCatching {
            val bitmap = renderBitmap(report)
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

    private fun drawRadialGlow(canvas: Canvas, cx: Float, cy: Float, radius: Float, color: Int) {
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(
                cx,
                cy,
                radius,
                color,
                Color.TRANSPARENT,
                Shader.TileMode.CLAMP
            )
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

        // Liquid Glass layered diagonal sheen fill
        val sheenPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.FILL
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb(32, 255, 255, 255),
                    Color.argb(10, 255, 255, 255),
                    Color.argb(28, 244, 63, 94)
                ),
                floatArrayOf(0f, 0.48f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, sheenPaint)

        // Specular diagonal rim stroke
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2.4f
            shader = LinearGradient(
                rect.left,
                rect.top,
                rect.right,
                rect.bottom,
                intArrayOf(
                    Color.argb(96, 255, 255, 255),
                    strokeColor,
                    Color.argb(46, 255, 255, 255)
                ),
                floatArrayOf(0f, 0.5f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRoundRect(rect, cornerRadius, cornerRadius, strokePaint)
    }

    private fun drawStudyFlowLogo(canvas: Canvas, left: Float, top: Float, size: Float) {
        val cx = left + size / 2f
        val cy = top + size * 0.54f
        val r = size * 0.35f
        val stroke = (size * 0.068f).coerceAtLeast(3f)
        val red = Color.parseColor("#F43F5E")
        val deepRed = Color.parseColor("#DE082C")

        // Obsidian black rounded backing matching unified logo
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#0B0B0F") }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.24f, size * 0.24f, bgPaint)
        val rimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 2f
            color = Color.argb(40, 255, 255, 255)
        }
        canvas.drawRoundRect(RectF(left, top, left + size, top + size), size * 0.24f, size * 0.24f, rimPaint)

        // Crown
        val crownPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = deepRed }
        canvas.drawRect(cx - size * 0.045f, top + size * 0.105f, cx + size * 0.045f, top + size * 0.195f, crownPaint)
        crownPaint.color = red
        canvas.drawRoundRect(
            RectF(cx - size * 0.095f, top + size * 0.065f, cx + size * 0.095f, top + size * 0.127f),
            size * 0.028f,
            size * 0.028f,
            crownPaint
        )

        // Dial face & white ring
        val facePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.parseColor("#14151B") }
        canvas.drawCircle(cx, cy, r, facePaint)
        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke
            color = Color.WHITE
        }
        canvas.drawCircle(cx, cy, r, ringPaint)

        // Red arc accent
        val arcInset = stroke * 0.9f
        val arcPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = stroke * 0.72f
            color = red
        }
        canvas.drawArc(RectF(cx - r + arcInset, cy - r + arcInset, cx + r - arcInset, cy + r - arcInset), -85f, 82f, false, arcPaint)

        // 12 ticks
        val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
        }
        for (i in 0 until 12) {
            val angle = (i * 30.0 - 90.0) * (PI / 180.0)
            val major = i % 3 == 0
            val inner = r * if (major) 0.68f else 0.72f
            val outer = r * 0.84f
            tickPaint.strokeWidth = stroke * if (major) 0.52f else 0.32f
            canvas.drawLine(
                cx + cos(angle).toFloat() * inner,
                cy + sin(angle).toFloat() * inner,
                cx + cos(angle).toFloat() * outer,
                cy + sin(angle).toFloat() * outer,
                tickPaint
            )
        }

        // Hands
        val handPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            strokeCap = Paint.Cap.ROUND
            strokeWidth = stroke * 0.60f
        }
        canvas.drawLine(cx, cy, cx - r * 0.36f, cy - r * 0.25f, handPaint)
        handPaint.strokeWidth = stroke * 0.48f
        canvas.drawLine(cx, cy, cx + r * 0.44f, cy - r * 0.44f, handPaint)
        handPaint.color = red
        handPaint.strokeWidth = stroke * 0.34f
        canvas.drawLine(cx, cy, cx - r * 0.38f, cy + r * 0.48f, handPaint)

        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE }
        canvas.drawCircle(cx, cy, stroke * 0.72f, dotPaint)
        dotPaint.color = Color.parseColor("#0E0F14")
        canvas.drawCircle(cx, cy, stroke * 0.32f, dotPaint)
    }
}
