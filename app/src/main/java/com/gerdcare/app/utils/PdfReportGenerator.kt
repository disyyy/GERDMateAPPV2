package com.gerdcare.app.utils

import android.content.Context
import android.os.Environment
import com.itextpdf.kernel.pdf.PdfWriter
import com.itextpdf.kernel.pdf.PdfDocument
import com.itextpdf.layout.Document
import com.itextpdf.layout.element.Paragraph
import java.io.File
import java.text.SimpleDateFormat
import java.util.*

object PdfReportGenerator {

    fun generateWeeklyReport(
        context: Context,
        summary: String,
        waterAverage: Float
    ): File {
        val folder = File(
            Environment.getExternalStoragePublicDirectory(
                Environment.DIRECTORY_DOWNLOADS
            ),
            "GerdMate"
        )

        if (!folder.exists()) folder.mkdirs()

        val fileName = "Laporan_GERD_${System.currentTimeMillis()}.pdf"
        val file = File(folder, fileName)

        val writer = PdfWriter(file)
        val pdf = PdfDocument(writer)
        val document = Document(pdf)

        document.add(Paragraph("LAPORAN MINGGUAN GERD"))
            .add(Paragraph("Tanggal: ${
                SimpleDateFormat("dd MMM yyyy", Locale("id", "ID"))
                    .format(Date())
            }"))
            .add(Paragraph("\nRingkasan Kondisi"))
            .add(Paragraph(summary))
            .add(Paragraph("\nAsupan Air Rata-rata"))
            .add(Paragraph("$waterAverage gelas / hari"))

        document.close()
        return file
    }
}
