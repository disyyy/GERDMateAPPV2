package com.gerdcare.app.utils

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.os.Environment
import com.gerdcare.app.models.DailySummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.*

class PdfGenerator(private val context: Context) {

    /* =========================
       PUBLIC API
       ========================= */

    fun generateDailyReport(
        logs: List<DailySummary>,
        chartBitmap: Bitmap?
    ): File {
        return generatePdf(
            title = "Laporan Harian GERDMate",
            fileName = "GERDMate_Harian_${dateOnly()}.pdf",
            logs = logs,
            chartBitmap = chartBitmap
        )
    }

    fun generateWeeklyReport(
        logs: List<DailySummary>,
        chartBitmap: Bitmap?
    ): File {
        return generatePdf(
            title = "Laporan Mingguan GERDMate",
            fileName = "GERDMate_Mingguan_${dateOnly()}.pdf",
            logs = logs,
            chartBitmap = chartBitmap
        )
    }

    /* =========================
       CORE PDF
       ========================= */

    private fun generatePdf(
        title: String,
        fileName: String,
        logs: List<DailySummary>,
        chartBitmap: Bitmap?
    ): File {

        val document = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
        val page = document.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        var y = 60f

        // ===== TITLE =====
        paint.color = Color.BLACK
        paint.textSize = 24f
        paint.isFakeBoldText = true
        canvas.drawText(title, 50f, y, paint)

        // ===== DATE =====
        y += 30f
        paint.textSize = 12f
        paint.isFakeBoldText = false
        paint.color = Color.DKGRAY
        canvas.drawText("Dicetak: ${dateTime()}", 50f, y, paint)

        // ===== SUMMARY =====
        y += 40f
        paint.textSize = 16f
        paint.isFakeBoldText = true
        paint.color = Color.BLACK
        canvas.drawText("Ringkasan", 50f, y, paint)

        y += 25f
        paint.textSize = 14f
        paint.isFakeBoldText = false

        val avgWater = logs.takeIf { it.isNotEmpty() }?.map { it.waterCount }?.average() ?: 0.0
        val avgMood = logs.takeIf { it.isNotEmpty() }?.mapNotNull { it.avgSymptomSeverity }?.average() ?: 0.0

        canvas.drawText("• Rata-rata minum air: ${"%.1f".format(avgWater)} gelas/hari", 50f, y, paint)
        y += 20f
        canvas.drawText("• Rata-rata tingkat gejala: ${"%.1f".format(avgMood)} / 5", 50f, y, paint)

        // ===== CHART =====
        if (chartBitmap != null) {
            y += 40f
            paint.textSize = 16f
            paint.isFakeBoldText = true
            canvas.drawText("Grafik Tren", 50f, y, paint)

            y += 20f
            val maxWidth = 500
            val ratio = chartBitmap.height.toFloat() / chartBitmap.width
            val height = (maxWidth * ratio).toInt()

            val scaledBitmap = Bitmap.createScaledBitmap(chartBitmap, maxWidth, height, true)
            canvas.drawBitmap(scaledBitmap, 50f, y, null)
            y += height + 30f
        }

        // ===== TABLE =====
        paint.textSize = 14f
        paint.isFakeBoldText = true
        canvas.drawText("Tanggal", 50f, y, paint)
        canvas.drawText("Air", 260f, y, paint)
        canvas.drawText("Gejala", 400f, y, paint)

        y += 10f
        canvas.drawLine(50f, y, 550f, y, paint)
        y += 20f

        paint.textSize = 12f
        paint.isFakeBoldText = false

        logs.take(10).forEach {
            canvas.drawText(it.date, 50f, y, paint)
            canvas.drawText("${it.waterCount}", 260f, y, paint)
            canvas.drawText(it.avgSymptomSeverity?.let { s -> "%.1f".format(s) } ?: "-", 400f, y, paint)
            y += 26f
        }

        // ===== FOOTER =====
        paint.textSize = 10f
        paint.color = Color.GRAY
        canvas.drawText("Digenerate otomatis oleh GERDMate", 50f, 820f, paint)

        document.finishPage(page)

        /* =========================
           SAVE TO DOWNLOAD (VISIBLE)
           ========================= */

        val downloadDir = File(
            Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
            "GERDMate"
        )
        if (!downloadDir.exists()) downloadDir.mkdirs()

        val file = File(downloadDir, fileName)
        document.writeTo(FileOutputStream(file))
        document.close()

        return file
    }

    /* =========================
       DATE HELPERS
       ========================= */

    private fun dateOnly(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

    private fun dateTime(): String =
        SimpleDateFormat("dd MMM yyyy HH:mm", Locale("id", "ID")).format(Date())
}
