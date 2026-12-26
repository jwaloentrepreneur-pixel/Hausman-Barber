package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import androidx.core.content.FileProvider
import com.example.model.QueueOrder
import com.example.model.ShopSettings
import com.example.model.formatDateTimeReceipt
import com.example.model.formatMoney
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object ExportAndPrintHelper {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateReceiptPdf(context: Context, settings: ShopSettings, order: QueueOrder): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(420, 620, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        // Dark header band
        val bgPaint = Paint().apply { color = Color.parseColor("#0D0D10") }
        canvas.drawRect(0f, 0f, 420f, 118f, bgPaint)

        val goldPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            isAntiAlias = true
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(settings.shopName, 210f, 46f, goldPaint)

        val subHeaderPaint = Paint().apply {
            color = Color.parseColor("#F0ECE1")
            isAntiAlias = true
            textSize = 10f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(settings.address.ifBlank { "Official Digital Receipt" }, 210f, 68f, subHeaderPaint)
        if (settings.phone.isNotBlank()) {
            canvas.drawText(settings.phone, 210f, 84f, subHeaderPaint)
        }
        canvas.drawText("DIGITAL RECEIPT", 210f, 102f, subHeaderPaint)

        val linePaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            strokeWidth = 2f
        }
        canvas.drawLine(0f, 118f, 420f, 118f, linePaint)

        val labelPaint = Paint().apply {
            color = Color.parseColor("#5C5C66")
            isAntiAlias = true
            textSize = 11f
        }
        val valuePaint = Paint().apply {
            color = Color.parseColor("#111114")
            isAntiAlias = true
            textSize = 11.5f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.RIGHT
        }
        val divider = Paint().apply {
            color = Color.parseColor("#DDDCE2")
            strokeWidth = 1f
        }

        var y = 152f
        fun drawRow(label: String, value: String) {
            canvas.drawText(label, 28f, y, labelPaint)
            canvas.drawText(value, 392f, y, valuePaint)
            y += 24f
        }

        drawRow("Receipt Number", order.receiptNumber.ifBlank { "UNISSUED" })
        drawRow("Queue Ticket", order.queueNumber)
        drawRow("Date & Time", formatDateTimeReceipt(order.paidAt ?: order.updatedAt ?: order.createdAt))
        drawRow("Customer", order.customerName)
        if (order.customerPhone.isNotBlank()) drawRow("Phone", order.customerPhone)
        drawRow("Barber", order.assignedBarberName.ifBlank { order.preferredBarberName.ifBlank { "Staff" } })

        canvas.drawLine(28f, y - 6f, 392f, y - 6f, divider)
        y += 18f

        drawRow(order.haircutName, formatMoney(order.haircutPrice, settings.currencySymbol))
        order.addonNames.forEach { addonName ->
            canvas.drawText("+ $addonName", 36f, y, labelPaint)
            y += 18f
        }
        if (order.addonTotal > 0.0) {
            drawRow("Add-On Services", formatMoney(order.addonTotal, settings.currencySymbol))
        }

        canvas.drawLine(28f, y - 6f, 392f, y - 6f, linePaint)
        y += 24f

        val totalLabel = Paint().apply {
            color = Color.parseColor("#111114")
            isAntiAlias = true
            textSize = 15f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val totalVal = Paint(totalLabel).apply {
            color = Color.parseColor("#9E7B1E")
            textAlign = Paint.Align.RIGHT
        }
        canvas.drawText("TOTAL AMOUNT", 28f, y, totalLabel)
        canvas.drawText(formatMoney(order.totalAmount, settings.currencySymbol), 392f, y, totalVal)
        y += 30f

        drawRow("Payment Method", order.paymentMethodEnum.label)
        drawRow("Payment Status", order.paymentStatusEnum.label)
        if (order.paymentReference.isNotBlank()) {
            drawRow("Reference", order.paymentReference)
        }

        y += 26f
        val footerPaint = Paint().apply {
            color = Color.parseColor("#5C5C66")
            isAntiAlias = true
            textSize = 10.5f
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            settings.receiptFooter.ifBlank { "Thank you for choosing ${settings.shopName}!" },
            210f,
            y.coerceAtMost(580f),
            footerPaint,
        )

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "receipt_${order.queueNumber}_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateReportPdf(
        context: Context,
        settings: ShopSettings,
        title: String,
        subtitle: String,
        summaryLines: List<Pair<String, String>>,
        rows: List<List<String>>,
    ): File {
        val doc = PdfDocument()
        val pageWidth = 595
        val pageHeight = 842

        val headerBg = Paint().apply { color = Color.parseColor("#0D0D10") }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            isAntiAlias = true
            textSize = 18f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#E5E1D8")
            isAntiAlias = true
            textSize = 11f
        }
        val kPaint = Paint().apply { color = Color.parseColor("#55555E"); isAntiAlias = true; textSize = 11f }
        val vPaint = Paint().apply {
            color = Color.parseColor("#111114")
            isAntiAlias = true
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        }
        val rowPaint = Paint().apply { color = Color.parseColor("#222228"); isAntiAlias = true; textSize = 9.5f }
        val footerPaint = Paint().apply {
            color = Color.parseColor("#6E6E78")
            isAntiAlias = true
            textSize = 9f
            textAlign = Paint.Align.RIGHT
        }

        var pageNumber = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
        var canvas = page.canvas

        fun drawHeader(isFirst: Boolean) {
            val h = if (isFirst) 96f else 56f
            canvas.drawRect(0f, 0f, pageWidth.toFloat(), h, headerBg)
            canvas.drawText("${settings.shopName} — $title".take(54), 32f, if (isFirst) 42f else 34f, titlePaint)
            if (isFirst) {
                canvas.drawText(subtitle.take(80), 32f, 68f, subPaint)
            }
        }

        fun finishCurrentPage() {
            canvas.drawText("Page $pageNumber", pageWidth - 32f, pageHeight - 20f, footerPaint)
            doc.finishPage(page)
        }

        drawHeader(isFirst = true)
        var y = 128f
        summaryLines.forEach { (k, v) ->
            canvas.drawText(k, 32f, y, kPaint)
            canvas.drawText(v, 260f, y, vPaint)
            y += 20f
        }
        y += 18f

        val headerRow = rows.firstOrNull()
        rows.forEachIndexed { idx, cols ->
            if (y > pageHeight - 48f) {
                finishCurrentPage()
                pageNumber += 1
                page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create())
                canvas = page.canvas
                drawHeader(isFirst = false)
                y = 84f
                if (headerRow != null && idx > 0) {
                    rowPaint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
                    canvas.drawText(headerRow.joinToString("   |   ").take(95), 32f, y, rowPaint)
                    y += 18f
                }
            }
            rowPaint.typeface = if (idx == 0) Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD) else Typeface.SANS_SERIF
            val line = cols.joinToString("   |   ").take(95)
            canvas.drawText(line, 32f, y, rowPaint)
            y += 18f
        }

        finishCurrentPage()
        val outFile = File(exportsDir(context), "hausman_report_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }

    fun generateCsvReport(
        context: Context,
        fileNamePrefix: String,
        headers: List<String>,
        rows: List<List<String>>,
    ): File {
        val sb = StringBuilder()
        fun escape(cell: String): String = "\"${cell.replace("\"", "\"\"")}\""
        sb.append(headers.joinToString(",") { escape(it) }).append("\n")
        rows.forEach { row ->
            sb.append(row.joinToString(",") { escape(it) }).append("\n")
        }
        val outFile = File(exportsDir(context), "${fileNamePrefix}_${System.currentTimeMillis()}.csv")
        outFile.writeText(sb.toString(), Charsets.UTF_8)
        return outFile
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String): Boolean {
        return try {
            val uri: Uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_STREAM, uri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(intent, chooserTitle).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun printPdfFile(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes?,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?,
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor?,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback,
            ) {
                if (destination == null) {
                    callback.onWriteFailed("Missing output destination")
                    return
                }
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.message)
                }
            }
        }
        try {
            printManager.print(jobName, adapter, null)
        } catch (_: Exception) {
            // Print service unavailable on this device
        }
    }

    fun copyPickedImageToAppFiles(context: Context, uri: Uri, prefix: String): String? {
        return try {
            val dir = File(context.filesDir, "images")
            if (!dir.exists()) dir.mkdirs()
            val outFile = File(dir, "${prefix}_${System.currentTimeMillis()}.jpg")
            val stream = context.contentResolver.openInputStream(uri) ?: return null
            val bytes = stream.use { input ->
                FileOutputStream(outFile).use { output ->
                    input.copyTo(output)
                }
            }
            if (bytes <= 0L) {
                outFile.delete()
                null
            } else {
                outFile.absolutePath
            }
        } catch (_: Exception) {
            null
        }
    }
}
