package com.mayank.studyflow.ui.components

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.mayank.studyflow.data.StudyFlowState
import com.mayank.studyflow.data.TimerMode
import com.mayank.studyflow.data.formatHoursMins
import com.mayank.studyflow.data.formatIsoDate
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/**
 * Generates a crisp 1080x1350 Weekly Report Card PNG for "This week" or "Last week",
 * supporting native Android share sheet (FileProvider) and gallery save (MediaStore).
 */
object ReportCardExporter {

    fun generateReportBitmap(state: StudyFlowState, lastWeek: Boolean): Bitmap {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)

        val accentColor = (state.accentTheme.primaryHex or 0xFF000000).toInt()
        val accent2Color = (state.accentTheme.secondaryHex or 0xFF000000).toInt()

        // Background gradient
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(Color.parseColor("#040914"), Color.parseColor("#0B162C"), Color.parseColor("#050A18")),
                null, Shader.TileMode.CLAMP
            )
        }
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bgPaint)

        // Subtle accent corner glow
        val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = accentColor
            alpha = 45
        }
        c.drawCircle(180f, 160f, 360f, glowPaint)
        glowPaint.color = accent2Color
        glowPaint.alpha = 38
        c.drawCircle(940f, 1180f, 400f, glowPaint)

        // Build 7-day range
        val cal = Calendar.getInstance().apply {
            firstDayOfWeek = Calendar.MONDAY
            val dow = get(Calendar.DAY_OF_WEEK)
            val diff = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
            add(Calendar.DAY_OF_YEAR, diff)
            if (lastWeek) add(Calendar.DAY_OF_YEAR, -7)
        }
        val dayFmt = SimpleDateFormat("EEE", Locale.US)
        val dateFmt = SimpleDateFormat("MMM d", Locale.US)
        val startLabel = dateFmt.format(cal.time)
        val dayKeys = mutableListOf<String>()
        val dayLabels = mutableListOf<String>()
        val dayMins = mutableListOf<Int>()
        for (i in 0 until 7) {
            val iso = formatIsoDate(cal)
            dayKeys.add(iso)
            dayLabels.add(dayFmt.format(cal.time))
            dayMins.add(state.sessions.filter { it.dateIso == iso && it.mode != TimerMode.BREAK }.sumOf { it.minutes })
            cal.add(Calendar.DAY_OF_YEAR, 1)
        }
        cal.add(Calendar.DAY_OF_YEAR, -1)
        val endLabel = dateFmt.format(cal.time)

        val totalMin = dayMins.sum()
        val totalSes = state.sessions.count { it.dateIso in dayKeys && it.mode != TimerMode.BREAK }
        val activeDays = dayMins.count { it > 0 }
        val bestDayMin = dayMins.maxOrNull() ?: 0

        // Brand title
        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        textPaint.color = Color.WHITE
        textPaint.textSize = 54f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText("Study", 80f, 130f, textPaint)
        val studyW = textPaint.measureText("Study")
        textPaint.color = Color.parseColor("#DE082C")
        c.drawText("Flow", 80f + studyW, 130f, textPaint)

        textPaint.color = Color.parseColor("#94A3B8")
        textPaint.textSize = 30f
        textPaint.typeface = Typeface.DEFAULT
        c.drawText(if (lastWeek) "LAST WEEK REPORT" else "THIS WEEK REPORT", 80f, 185f, textPaint)
        c.drawText("$startLabel – $endLabel", 80f, 225f, textPaint)

        // Hero Card
        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.argb(200, 15, 23, 42)
        }
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 3f
            color = Color.argb(70, 255, 255, 255)
        }
        val heroRect = RectF(72f, 280f, w - 72f, 520f)
        c.drawRoundRect(heroRect, 40f, 40f, cardPaint)
        c.drawRoundRect(heroRect, 40f, 40f, borderPaint)

        textPaint.color = Color.parseColor("#94A3B8")
        textPaint.textSize = 28f
        c.drawText("TOTAL FOCUS TIME", 120f, 350f, textPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 104f
        textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        c.drawText(formatHoursMins(totalMin), 120f, 465f, textPaint)

        // 3 Mini KPI Tiles
        val kpis = listOf(
            "SESSIONS" to "$totalSes",
            "ACTIVE DAYS" to "$activeDays / 7",
            "STREAK" to "${state.currentStreak}d"
        )
        val tileW = (w - 144f - 48f) / 3f
        kpis.forEachIndexed { idx, (label, value) ->
            val left = 72f + idx * (tileW + 24f)
            val r = RectF(left, 560f, left + tileW, 710f)
            c.drawRoundRect(r, 30f, 30f, cardPaint)
            c.drawRoundRect(r, 30f, 30f, borderPaint)
            textPaint.color = Color.parseColor("#94A3B8")
            textPaint.textSize = 22f
            textPaint.typeface = Typeface.DEFAULT
            c.drawText(label, left + 28f, 616f, textPaint)
            textPaint.color = accentColor
            textPaint.textSize = 48f
            textPaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            c.drawText(value, left + 28f, 676f, textPaint)
        }

        // 7-Day Bar Chart Card
        val chartRect = RectF(72f, 750f, w - 72f, 1140f)
        c.drawRoundRect(chartRect, 40f, 40f, cardPaint)
        c.drawRoundRect(chartRect, 40f, 40f, borderPaint)
        textPaint.color = Color.WHITE
        textPaint.textSize = 30f
        c.drawText("Daily Focus Breakdown", 120f, 816f, textPaint)

        val maxBar = (bestDayMin.coerceAtLeast(60)).toFloat()
        val barAreaLeft = 120f
        val barAreaRight = w - 120f
        val barSlot = (barAreaRight - barAreaLeft) / 7f
        val barBaseY = 1055f
        val maxBarH = 190f
        val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
        for (i in 0 until 7) {
            val mins = dayMins[i]
            val bh = ((mins / maxBar) * maxBarH).coerceAtLeast(10f)
            val bx = barAreaLeft + i * barSlot + barSlot * 0.20f
            val bw = barSlot * 0.60f
            barPaint.shader = if (mins > 0) {
                LinearGradient(bx, barBaseY - bh, bx, barBaseY, accent2Color, accentColor, Shader.TileMode.CLAMP)
            } else null
            barPaint.color = if (mins > 0) accentColor else Color.argb(60, 148, 163, 184)
            c.drawRoundRect(RectF(bx, barBaseY - bh, bx + bw, barBaseY), 16f, 16f, barPaint)

            textPaint.color = Color.parseColor("#CBD5E1")
            textPaint.textSize = 24f
            textPaint.typeface = Typeface.DEFAULT
            val lblW = textPaint.measureText(dayLabels[i])
            c.drawText(dayLabels[i], bx + (bw - lblW) / 2f, 1100f, textPaint)
        }

        // Footer
        textPaint.color = Color.parseColor("#94A3B8")
        textPaint.textSize = 26f
        c.drawText("Lv ${state.level} ${state.levelInfo.name} · ${state.totalXp} XP · Best day ${formatHoursMins(bestDayMin)}", 80f, 1235f, textPaint)
        textPaint.color = accentColor
        textPaint.textSize = 24f
        c.drawText("Built with StudyFlow · Stay consistent", 80f, 1280f, textPaint)

        return bmp
    }

    fun shareReportPng(context: Context, state: StudyFlowState, lastWeek: Boolean): Boolean {
        return runCatching {
            val bmp = generateReportBitmap(state, lastWeek)
            val dir = File(context.cacheDir, "reports").apply { mkdirs() }
            val file = File(dir, "studyflow-report-${if (lastWeek) "last" else "this"}-week.png")
            FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = "image/png"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_TEXT, "My StudyFlow weekly study report!")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Share StudyFlow Report"))
            true
        }.getOrDefault(false)
    }

    fun saveReportPng(context: Context, state: StudyFlowState, lastWeek: Boolean): Boolean {
        return runCatching {
            val bmp = generateReportBitmap(state, lastWeek)
            val fileName = "StudyFlow_Report_${if (lastWeek) "LastWeek" else "ThisWeek"}_${System.currentTimeMillis()}.png"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Images.Media.DISPLAY_NAME, fileName)
                    put(MediaStore.Images.Media.MIME_TYPE, "image/png")
                    put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/StudyFlow")
                }
                val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
                    ?: return false
                context.contentResolver.openOutputStream(uri)?.use {
                    bmp.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
            } else {
                val dir = File(context.cacheDir, "reports").apply { mkdirs() }
                FileOutputStream(File(dir, fileName)).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
            }
            true
        }.getOrDefault(false)
    }
}
