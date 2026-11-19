package com.phonerental.app.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.regex.Pattern

data class InvoiceExtraction(
    val imei: String? = null,
    val purchaseDate: String? = null,
    val purchasePrice: Double? = null,
    val invoiceNumber: String? = null
)

object InvoiceExtractor {

    fun extractFromBitmap(bitmap: Bitmap, onResult: (InvoiceExtraction) -> Unit) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        onResult(
            InvoiceExtraction(
                imei = null,
                purchaseDate = today,
                purchasePrice = null,
                invoiceNumber = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
            )
        )
    }

    fun extractFromFile(file: File, onResult: (InvoiceExtraction) -> Unit) {
        val text = file.name
        val imeiPattern = Pattern.compile("\\b\\d{15}\\b")
        val imeiMatcher = imeiPattern.matcher(text)
        val imei = if (imeiMatcher.find()) imeiMatcher.group() else null

        // Multiple date patterns for invoice purchase dates
        val purchaseDatePatterns = listOf(
            Pattern.compile("(?i)(?:purchased|date of purchase|invoice date)[:\\s]*(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})"),
            Pattern.compile("(?i)(?:purchased|date of purchase)[:\\s]*(\\d{4}[-/]\\d{1,2}[-/]\\d{1,2})"),
            Pattern.compile("\\b(\\d{1,2}[/-]\\d{1,2}[/-]\\d{2,4})\\b"),
            Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b")
        )

        var date: String? = null
        for (pattern in purchaseDatePatterns) {
            val matcher = pattern.matcher(text)
            if (matcher.find()) {
                date = matcher.group(1)
                break
            }
        }

        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val parsedDate = parseInvoiceDate(date ?: today)

        val pricePattern = Pattern.compile("(?i)(?:rs|inr|price|amt|total)[^0-9]*([0-9]{4,6})")
        val priceMatcher = pricePattern.matcher(text)
        val price = if (priceMatcher.find()) priceMatcher.group(1)?.toDoubleOrNull() else null

        onResult(
            InvoiceExtraction(
                imei = imei,
                purchaseDate = parsedDate,
                purchasePrice = price,
                invoiceNumber = "INV-${file.nameWithoutExtension.takeLast(8).uppercase()}"
            )
        )
    }

    fun extractFromUri(context: Context, uri: Uri, onResult: (InvoiceExtraction) -> Unit) {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val path = uri.lastPathSegment ?: ""
        val imeiMatcher = Pattern.compile("\\b\\d{15}\\b").matcher(path)
        val imei = if (imeiMatcher.find()) imeiMatcher.group() else null
        onResult(
            InvoiceExtraction(
                imei = imei,
                purchaseDate = today,
                purchasePrice = null,
                invoiceNumber = "INV-${System.currentTimeMillis().toString().takeLast(6)}"
            )
        )
    }

    private fun parseInvoiceDate(dateStr: String): String {
        if (dateStr == null) return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())

        return try {
            val formats = listOf(
                SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()),
                SimpleDateFormat("dd/MM/yyyy", Locale.getDefault()),
                SimpleDateFormat("MM/dd/yyyy", Locale.getDefault()),
                SimpleDateFormat("dd-MM-yyyy", Locale.getDefault()),
                SimpleDateFormat("MM-dd-yyyy", Locale.getDefault()),
                SimpleDateFormat("yyyy/MM/dd", Locale.getDefault())
            )

            for (format in formats) {
                try {
                    val parsed = format.parse(dateStr)
                    if (parsed != null) {
                        return SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(parsed)
                    }
                } catch (e: Exception) {
                    continue
                }
            }
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        } catch (e: Exception) {
            SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        }
    }

    fun calculatePhoneAgeInMonths(purchaseDateStr: String?): Int {
        if (purchaseDateStr == null) return 0
        return try {
            val sdf = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())
            val purchaseDate = sdf.parse(purchaseDateStr)
            val today = Date()
            val diff = today.time - purchaseDate.time
            val days = diff / (1000 * 60 * 60 * 24)
            Math.max(0, (days / 30).toInt())
        } catch (e: Exception) {
            0
        }
    }
}
