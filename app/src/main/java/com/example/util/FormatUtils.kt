package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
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
import com.example.data.model.LaundryTransaction
import com.example.data.model.ServiceUnit
import com.example.data.model.ShopProfile
import com.google.firebase.Timestamp
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.text.DecimalFormat
import java.text.DecimalFormatSymbols
import java.text.SimpleDateFormat
import java.util.Locale
import kotlin.math.abs

object FormatUtils {
    private val idLocale = Locale("in", "ID")
    private val currencySymbols = DecimalFormatSymbols(idLocale).apply {
        groupingSeparator = '.'
        decimalSeparator = ','
    }
    private val rupiahFormatter = DecimalFormat("#,##0", currencySymbols)
    private val weightFormatter = DecimalFormat("#,##0.##", currencySymbols)

    fun formatRupiah(amount: Long): String {
        val prefix = if (amount < 0) "-Rp " else "Rp "
        return prefix + rupiahFormatter.format(abs(amount))
    }

    fun formatQuantity(qty: Double, unit: ServiceUnit): String {
        return when (unit) {
            ServiceUnit.KG -> "${weightFormatter.format(qty)} kg"
            ServiceUnit.PCS -> "${qty.toInt()} pcs"
        }
    }

    fun formatWeightInput(qty: Double): String {
        return if (qty % 1.0 == 0.0) {
            qty.toInt().toString()
        } else {
            String.format(Locale.US, "%.1f", qty).replace('.', ',')
        }
    }

    fun parseWeightInput(raw: String): Double? {
        val normalized = raw.trim().replace(',', '.')
        val value = normalized.toDoubleOrNull() ?: return null
        return value.takeIf { it > 0.0 && it <= 500.0 }
    }

    fun formatTimestamp(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "-"
        return SimpleDateFormat("dd MMM yyyy, HH:mm", idLocale).format(date)
    }

    fun formatShortTime(ts: Timestamp?): String {
        val date = ts?.toDate() ?: return "-"
        return SimpleDateFormat("HH:mm", idLocale).format(date)
    }
}

object ReceiptHelper {

    fun buildPlainTextReceipt(tx: LaundryTransaction, shop: ShopProfile?): String {
        val shopName = shop?.shopName?.ifBlank { "Kasir Laundry" } ?: "Kasir Laundry"
        val sb = StringBuilder()
        sb.appendLine("*$shopName*")
        if (!shop?.shopAddress.isNullOrBlank()) sb.appendLine(shop!!.shopAddress)
        if (!shop?.shopPhone.isNullOrBlank()) sb.appendLine("Telp/WA: ${shop!!.shopPhone}")
        sb.appendLine("--------------------------------")
        sb.appendLine("Nota      : ${tx.notaNumber}")
        sb.appendLine("Tanggal   : ${FormatUtils.formatTimestamp(tx.createdAt)}")
        sb.appendLine("Pelanggan : ${tx.customerName}${if (tx.customerMember) " (Member)" else ""}")
        if (tx.customerPhone.isNotBlank()) sb.appendLine("No. WA    : ${tx.customerPhone}")
        if (tx.customerAddress.isNotBlank()) sb.appendLine("Alamat    : ${tx.customerAddress}")
        sb.appendLine("--------------------------------")
        tx.parsedItems().forEach { item ->
            val qtyText = FormatUtils.formatQuantity(item.quantity, item.unitEnum())
            sb.appendLine("${item.serviceName} ($qtyText)")
            if (item.perfumeName.isNotBlank()) sb.appendLine("  Parfum: ${item.perfumeName}")
            if (item.note.isNotBlank()) sb.appendLine("  Catatan: ${item.note}")
            sb.appendLine("  Subtotal: ${FormatUtils.formatRupiah(item.subtotal)}")
        }
        sb.appendLine("--------------------------------")
        sb.appendLine("Subtotal   : ${FormatUtils.formatRupiah(tx.subtotal)}")
        if (tx.discountAmount > 0L) sb.appendLine("Diskon     : -${FormatUtils.formatRupiah(tx.discountAmount)}")
        if (tx.extraFee > 0L) sb.appendLine("Biaya Tamb : ${FormatUtils.formatRupiah(tx.extraFee)}")
        sb.appendLine("*Total     : ${FormatUtils.formatRupiah(tx.totalAmount)}*")
        sb.appendLine("Metode     : ${tx.paymentMethodEnum().label}")
        sb.appendLine("Dibayar    : ${FormatUtils.formatRupiah(tx.paidAmount)}")
        if (tx.changeAmount > 0L) sb.appendLine("Kembalian  : ${FormatUtils.formatRupiah(tx.changeAmount)}")
        if (tx.remainingAmount > 0L) sb.appendLine("Sisa Bayar : ${FormatUtils.formatRupiah(tx.remainingAmount)}")
        sb.appendLine("Status Bayar: ${tx.paymentStatusEnum().label}")
        sb.appendLine("Status Order: ${tx.orderStatusEnum().label}")
        if (tx.generalNote.isNotBlank()) sb.appendLine("Catatan    : ${tx.generalNote}")
        sb.appendLine("--------------------------------")
        sb.appendLine(shop?.receiptFooter?.ifBlank { "Terima kasih!" } ?: "Terima kasih!")
        return sb.toString()
    }

    fun generateReceiptPdf(context: Context, tx: LaundryTransaction, shop: ShopProfile?): File {
        val receiptsDir = File(context.cacheDir, "receipts").apply { mkdirs() }
        val safeNota = tx.notaNumber.replace(Regex("[^a-zA-Z0-9_\\-]"), "_")
        val pdfFile = File(receiptsDir, "Struk_$safeNota.pdf")

        val items = tx.parsedItems()
        val pageWidth = 360
        val estimatedHeight = 420 + (items.size * 44)
        val pageHeight = estimatedHeight.coerceAtLeast(520)

        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val titlePaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bodyPaint = Paint().apply {
            color = android.graphics.Color.DKGRAY
            textSize = 10.5f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.NORMAL)
        }
        val boldPaint = Paint().apply {
            color = android.graphics.Color.BLACK
            textSize = 11f
            typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
        }
        val linePaint = Paint().apply {
            color = android.graphics.Color.LTGRAY
            strokeWidth = 1f
        }

        var y = 32f
        val left = 20f
        val right = (pageWidth - 20).toFloat()
        val center = pageWidth / 2f

        val shopName = shop?.shopName?.ifBlank { "Kasir Laundry" } ?: "Kasir Laundry"
        canvas.drawText(shopName, center, y, titlePaint)
        y += 16f

        if (!shop?.shopAddress.isNullOrBlank()) {
            val addrPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f }
            canvas.drawText(shop!!.shopAddress.take(45), center, y, addrPaint)
            y += 13f
        }
        if (!shop?.shopPhone.isNullOrBlank()) {
            val phonePaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f }
            canvas.drawText("WA: ${shop!!.shopPhone}", center, y, phonePaint)
            y += 14f
        }

        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f

        canvas.drawText("Nota     : ${tx.notaNumber}", left, y, boldPaint)
        y += 14f
        canvas.drawText("Tanggal  : ${FormatUtils.formatTimestamp(tx.createdAt)}", left, y, bodyPaint)
        y += 14f
        canvas.drawText("Pelanggan: ${tx.customerName}", left, y, bodyPaint)
        y += 14f
        if (tx.customerPhone.isNotBlank()) {
            canvas.drawText("WhatsApp : ${tx.customerPhone}", left, y, bodyPaint)
            y += 14f
        }
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f

        items.forEach { item ->
            val qtyStr = FormatUtils.formatQuantity(item.quantity, item.unitEnum())
            val priceStr = FormatUtils.formatRupiah(item.subtotal)
            canvas.drawText(item.serviceName.take(28), left, y, boldPaint)
            y += 13f
            canvas.drawText("  $qtyStr x ${FormatUtils.formatRupiah(item.price)}", left, y, bodyPaint)
            val rightAligned = Paint(bodyPaint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(priceStr, right, y, rightAligned)
            y += 13f
            if (item.perfumeName.isNotBlank()) {
                canvas.drawText("  Parfum: ${item.perfumeName}", left, y, bodyPaint)
                y += 12f
            }
            if (item.note.isNotBlank()) {
                canvas.drawText("  Cat: ${item.note.take(34)}", left, y, bodyPaint)
                y += 12f
            }
        }

        y += 4f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 16f

        fun drawSummaryRow(label: String, value: String, paint: Paint = bodyPaint) {
            canvas.drawText(label, left, y, paint)
            val rightPaint = Paint(paint).apply { textAlign = Paint.Align.RIGHT }
            canvas.drawText(value, right, y, rightPaint)
            y += 15f
        }

        drawSummaryRow("Subtotal", FormatUtils.formatRupiah(tx.subtotal))
        if (tx.discountAmount > 0L) drawSummaryRow("Diskon", "-${FormatUtils.formatRupiah(tx.discountAmount)}")
        if (tx.extraFee > 0L) drawSummaryRow("Biaya Tambahan", FormatUtils.formatRupiah(tx.extraFee))
        drawSummaryRow("TOTAL TAGIHAN", FormatUtils.formatRupiah(tx.totalAmount), boldPaint)
        drawSummaryRow("Metode (${tx.paymentMethodEnum().label})", FormatUtils.formatRupiah(tx.paidAmount))
        if (tx.changeAmount > 0L) drawSummaryRow("Kembalian", FormatUtils.formatRupiah(tx.changeAmount))
        if (tx.remainingAmount > 0L) drawSummaryRow("Sisa Bayar (DP)", FormatUtils.formatRupiah(tx.remainingAmount), boldPaint)
        drawSummaryRow("Status Bayar", tx.paymentStatusEnum().label)

        y += 8f
        canvas.drawLine(left, y, right, y, linePaint)
        y += 18f
        val footerPaint = Paint(bodyPaint).apply { textAlign = Paint.Align.CENTER; textSize = 9.5f }
        val footer = shop?.receiptFooter?.ifBlank { "Terima kasih!" } ?: "Terima kasih!"
        canvas.drawText(footer.take(46), center, y, footerPaint)

        pdfDocument.finishPage(page)
        FileOutputStream(pdfFile).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return pdfFile
    }

    fun sharePdfReceipt(context: Context, pdfFile: File, notaNumber: String) {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            pdfFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Struk Laundry $notaNumber")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(shareIntent, "Bagikan / Simpan PDF Struk"))
    }

    fun printReceiptPdf(context: Context, pdfFile: File, notaNumber: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val jobName = "Struk_$notaNumber"
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder("Struk_$notaNumber.pdf")
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(1)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>?,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    pdfFile.inputStream().use { input ->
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
        printManager.print(jobName, adapter, null)
    }

    fun shareViaWhatsApp(context: Context, tx: LaundryTransaction, shop: ShopProfile?) {
        val message = buildPlainTextReceipt(tx, shop)
        val encoded = URLEncoder.encode(message, "UTF-8")
        val rawPhone = tx.customerPhone.replace(Regex("[^0-9+]"), "")
        val normalizedPhone = when {
            rawPhone.startsWith("0") -> "62" + rawPhone.drop(1)
            rawPhone.startsWith("+") -> rawPhone.drop(1)
            else -> rawPhone
        }

        if (normalizedPhone.length >= 9) {
            val waUrl = "https://wa.me/$normalizedPhone?text=$encoded"
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(waUrl))
            try {
                context.startActivity(intent)
                return
            } catch (_: Exception) {
                // Fall back to generic text share chooser
            }
        }

        val fallback = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, message)
        }
        context.startActivity(Intent.createChooser(fallback, "Bagikan Struk via WhatsApp"))
    }
}
