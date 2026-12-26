package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.example.model.ShopSettings
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileOutputStream

object QrCodeHelper {

    private fun exportsDir(context: Context): File {
        val dir = File(context.cacheDir, "exports")
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun generateQrBitmap(content: String, sizePx: Int = 640): Bitmap? {
        if (content.isBlank()) return null
        return try {
            val hints = mapOf(
                EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.H,
                EncodeHintType.MARGIN to 2,
                EncodeHintType.CHARACTER_SET to "UTF-8",
            )
            val matrix = QRCodeWriter().encode(content, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
            val pixels = IntArray(sizePx * sizePx)
            val dark = Color.parseColor("#0A0A0C")
            val light = Color.WHITE
            for (y in 0 until sizePx) {
                val offset = y * sizePx
                for (x in 0 until sizePx) {
                    pixels[offset + x] = if (matrix.get(x, y)) dark else light
                }
            }
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
                setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
            }
        } catch (_: Exception) {
            null
        }
    }

    fun exportQrPng(context: Context, bitmap: Bitmap, fileNamePrefix: String): File {
        val safePrefix = fileNamePrefix.replace(Regex("[^a-zA-Z0-9_-]"), "_").take(40).ifBlank { "hausman_qr" }
        val outFile = File(exportsDir(context), "${safePrefix}_${System.currentTimeMillis()}.png")
        FileOutputStream(outFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
        }
        return outFile
    }

    fun generateQrPosterPdf(
        context: Context,
        settings: ShopSettings,
        qrBitmap: Bitmap,
        title: String,
        subtitle: String,
        orderBadgeText: String = "",
        footerUrl: String,
    ): File {
        val pageWidth = 595
        val pageHeight = 842
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas = page.canvas

        // Obsidian black background
        canvas.drawColor(Color.parseColor("#0A0A0C"))

        // Outer gold border frame
        val borderPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            style = Paint.Style.STROKE
            strokeWidth = 3f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(28f, 28f, pageWidth - 28f, pageHeight - 28f), 18f, 18f, borderPaint)

        val innerBorder = Paint().apply {
            color = Color.parseColor("#5F4B15")
            style = Paint.Style.STROKE
            strokeWidth = 1f
            isAntiAlias = true
        }
        canvas.drawRoundRect(RectF(38f, 38f, pageWidth - 38f, pageHeight - 38f), 14f, 14f, innerBorder)

        val centerX = pageWidth / 2f

        // Brand title
        val brandPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 34f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
            letterSpacing = 0.08f
        }
        canvas.drawText(settings.shopName.uppercase(), centerX, 114f, brandPaint)

        val subBrandPaint = Paint().apply {
            color = Color.parseColor("#B8B2A6")
            textSize = 13f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(
            settings.address.ifBlank { "Premium Grooming Lounge" },
            centerX,
            142f,
            subBrandPaint,
        )

        // Divider rule
        val rulePaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            strokeWidth = 2f
        }
        canvas.drawLine(140f, 166f, pageWidth - 140f, 166f, rulePaint)

        // CTA Headline
        val ctaPaint = Paint().apply {
            color = Color.parseColor("#F7F4EE")
            textSize = 23f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("SCAN TO RATE YOUR EXPERIENCE", centerX, 222f, ctaPaint)

        val titlePaint = Paint().apply {
            color = Color.parseColor("#E3C766")
            textSize = 15f
            isAntiAlias = true
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(title, centerX, 256f, titlePaint)

        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#C6C0B4")
            textSize = 12f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(subtitle.take(72), centerX, 280f, subtitlePaint)

        // White QR plate
        val qrPlateSize = 310f
        val plateLeft = centerX - qrPlateSize / 2f
        val plateTop = 314f
        val platePaint = Paint().apply {
            color = Color.WHITE
            isAntiAlias = true
        }
        canvas.drawRoundRect(
            RectF(plateLeft, plateTop, plateLeft + qrPlateSize, plateTop + qrPlateSize),
            20f,
            20f,
            platePaint,
        )
        canvas.drawRoundRect(
            RectF(plateLeft - 6f, plateTop - 6f, plateLeft + qrPlateSize + 6f, plateTop + qrPlateSize + 6f),
            24f,
            24f,
            borderPaint,
        )

        val qrDest = RectF(plateLeft + 18f, plateTop + 18f, plateLeft + qrPlateSize - 18f, plateTop + qrPlateSize - 18f)
        canvas.drawBitmap(qrBitmap, null, qrDest, null)

        var y = plateTop + qrPlateSize + 44f
        if (orderBadgeText.isNotBlank()) {
            val badgePaint = Paint().apply {
                color = Color.parseColor("#D4AF37")
                textSize = 16f
                isAntiAlias = true
                typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            canvas.drawText(orderBadgeText, centerX, y, badgePaint)
            y += 28f
        }

        // Gold star row
        val starPaint = Paint().apply {
            color = Color.parseColor("#D4AF37")
            textSize = 26f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("★   ★   ★   ★   ★", centerX, y + 6f, starPaint)
        y += 42f

        val footerPaint = Paint().apply {
            color = Color.parseColor("#B8B2A6")
            textSize = 12f
            isAntiAlias = true
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText("Thank you for choosing ${settings.shopName}!", centerX, y, footerPaint)
        y += 20f
        canvas.drawText("Open your phone camera and point it at the QR code above.", centerX, y, footerPaint)

        val urlPaint = Paint().apply {
            color = Color.parseColor("#757168")
            textSize = 9f
            isAntiAlias = true
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.CENTER
        }
        canvas.drawText(footerUrl.take(76), centerX, pageHeight - 64f, urlPaint)

        doc.finishPage(page)
        val outFile = File(exportsDir(context), "hausman_qr_poster_${System.currentTimeMillis()}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        return outFile
    }
}
