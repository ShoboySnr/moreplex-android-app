package com.moreplex.moreplexplus.presentation.transactions

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.moreplex.moreplexplus.R
import com.moreplex.moreplexplus.data.remote.dto.transaction.TransactionDto
import java.io.File
import java.io.FileOutputStream


fun transactionStatusLabel(status: String): String = when (status.lowercase()) {
    "delivered", "completed", "success" -> "Successful"
    "pending", "pending_payment" -> "Pending"
    "delivered-pending" -> "Processing"
    else -> if (status.contains("fail", ignoreCase = true)) "Failed"
            else status.replaceFirstChar { it.uppercase() }
}

object TransactionReceipt {

    private const val WIDTH = 720  // 360pt * 2 for @2x
    private val GRAY = Color.parseColor("#6B7280")
    private const val PAD = 32f  // 16pt * 2

    fun shareImage(context: Context, tx: TransactionDto, title: String = "Transaction Receipt", footer: String = "Thank you for using Moreplex+") {
        val bmp = render(context, tx, title, footer)
        val file = File(sharedDir(context), "receipt_${ref(tx)}.png")
        FileOutputStream(file).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        share(context, file, "image/png")
    }

    fun sharePdf(context: Context, tx: TransactionDto, title: String = "Transaction Receipt", footer: String = "Thank you for using Moreplex+") {
        val bmp = render(context, tx, title, footer)
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(bmp.width, bmp.height, 1).create()
        val page = doc.startPage(pageInfo)
        page.canvas.drawColor(Color.WHITE)
        page.canvas.drawBitmap(bmp, 0f, 0f, null)
        doc.finishPage(page)
        val file = File(sharedDir(context), "receipt_${ref(tx)}.pdf")
        FileOutputStream(file).use { doc.writeTo(it) }
        doc.close()
        share(context, file, "application/pdf")
    }

    private fun ref(tx: TransactionDto) = (tx.requestId ?: tx.transactionId ?: tx.id?.toString() ?: "txn")

    private fun wrapText(text: String, paint: Paint, maxWidth: Float): List<String> {
        val words = text.split(" ")
        val lines = mutableListOf<String>()
        var currentLine = ""
        
        for (word in words) {
            val testLine = if (currentLine.isEmpty()) word else "$currentLine $word"
            if (paint.measureText(testLine) <= maxWidth) {
                currentLine = testLine
            } else {
                if (currentLine.isNotEmpty()) lines.add(currentLine)
                currentLine = word
            }
        }
        if (currentLine.isNotEmpty()) lines.add(currentLine)
        return lines.ifEmpty { listOf(text) }
    }

    private fun mask(s: String): String {
        val t = s.trim()
        if (t.contains("@")) {
            val name = t.substringBefore("@")
            val domain = t.substringAfter("@", "")
            return "${name.take(1)}***@$domain"
        }
        if (t.length <= 4) return "*".repeat(maxOf(t.length, 3))
        return "${t.take(3)}****${t.takeLast(2)}"
    }

    private fun rows(tx: TransactionDto): List<Pair<String, String>> {
        val list = mutableListOf<Pair<String, String>>()
        tx.serviceName?.let { list += "Service" to it }
        tx.status?.let { list += "Status" to transactionStatusLabel(it) }
        tx.paymentMethod?.let { list += "Payment Method" to it.uppercase() }
        (tx.phoneNumber ?: tx.meterNumber ?: tx.smartcardNumber)?.let { list += "Recipient" to mask(it) }
        tx.customerName?.let { list += "Customer" to mask(it) }
        tx.planName?.let { list += "Plan" to it }
        tx.token?.let { list += "Token" to it }
        (tx.transactionId ?: tx.requestId)?.let { list += "Reference" to it }
        (tx.date ?: tx.createdAt)?.let { list += "Date" to formatTxDate(it) }
        return list
    }

    private fun render(context: Context, tx: TransactionDto, title: String, footer: String): Bitmap {
        val rows = rows(tx)
        val headerH = 170
        val amountH = 110
        val rowH = 92
        val footerH = 80
        val height = headerH + amountH + rows.size * rowH + footerH

        val bmp = Bitmap.createBitmap(WIDTH, height, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.WHITE)

        // Black header with the centered app logo + "Receipt"
        c.drawRect(0f, 0f, WIDTH.toFloat(), headerH.toFloat(), Paint().apply { color = Color.BLACK })
        BitmapFactory.decodeResource(context.resources, R.drawable.moreplex_logo)?.let { logo ->
            val logoH = 80f  // 40pt * 2 to match iOS
            val logoW = logo.width * (logoH / logo.height)
            val scaled = Bitmap.createScaledBitmap(logo, logoW.toInt(), logoH.toInt(), true)
            c.drawBitmap(scaled, (WIDTH - logoW) / 2f, 24f, null)
        }
        val sub = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 26f; textAlign = Paint.Align.CENTER }  // 13pt * 2
        c.drawText(title, WIDTH / 2f, headerH - 32f, sub)

        // Faint tiled full-logo watermark repeated across the body
        BitmapFactory.decodeResource(context.resources, R.drawable.moreplexplus_logo)?.let { wm ->
            val wmW = 220f  // 110pt * 2 to match iOS
            val wmH = wm.height * (wmW / wm.width)
            val scaled = Bitmap.createScaledBitmap(wm, wmW.toInt(), wmH.toInt(), true)
            val wmPaint = Paint().apply { alpha = 13 }  // 0.05 * 255 ≈ 13
            val stepX = wmW + 56f  // 28pt * 2 spacing
            val stepY = wmH + 56f
            c.save()
            c.rotate(-30f, WIDTH / 2f, height / 2f)
            var yy = -height.toFloat()
            var rowIdx = 0
            while (yy < height * 2f) {
                var xx = -WIDTH.toFloat() + (if (rowIdx % 2 == 0) 0f else stepX / 2)
                while (xx < WIDTH * 2f) {
                    c.drawBitmap(scaled, xx, yy, wmPaint)
                    xx += stepX
                }
                yy += stepY
                rowIdx++
            }
            c.restore()
        }

        // Type text (gray, 15pt semibold) - iOS style
        val typeName = tx.formattedType ?: tx.transactionType ?: ""
        val typePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = GRAY
            textSize = 30f  // 15pt * 2
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        c.drawText(typeName, WIDTH / 2f, headerH + 40f, typePaint)
        
        // Amount (black, 30pt bold) - iOS style
        val amount = tx.amount?.let { "₦${it.toInt()}" } ?: ""
        val amountPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = Color.BLACK
            textSize = 60f  // 30pt * 2
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }
        c.drawText(amount, WIDTH / 2f, headerH + 90f, amountPaint)

        val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = GRAY; textSize = 26f }  // 13pt * 2
        val valuePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = Color.BLACK
            textSize = 26f  // 13pt * 2 to match iOS
            typeface = Typeface.DEFAULT_BOLD
        }
        val linePaint = Paint().apply { color = Color.parseColor("#EEEEEE"); strokeWidth = 1f }

        var y = (headerH + amountH).toFloat()
        val maxValueWidth = WIDTH - 2 * PAD
        for ((label, value) in rows) {
            c.drawText(label, PAD, y + 30f, labelPaint)
            
            // Wrap text to multiple lines if needed, maintaining consistent font size
            val lines = wrapText(value, valuePaint, maxValueWidth)
            var lineY = y + 68f
            for (line in lines) {
                c.drawText(line, PAD, lineY, valuePaint)
                lineY += 40f // Line height
            }
            
            val actualRowH = rowH + (lines.size - 1) * 40
            c.drawLine(PAD, y + actualRowH - 8f, WIDTH - PAD, y + actualRowH - 8f, linePaint)
            y += actualRowH
        }

        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { 
            color = GRAY
            textSize = 22f  // 11pt * 2 to match iOS
            textAlign = Paint.Align.CENTER
        }
        c.drawText(footer, WIDTH / 2f, y + 44f, footerPaint)
        return bmp
    }

    private fun sharedDir(context: Context): File = File(context.cacheDir, "shared").apply { mkdirs() }

    private fun share(context: Context, file: File, mime: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mime
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, null))
    }
}
