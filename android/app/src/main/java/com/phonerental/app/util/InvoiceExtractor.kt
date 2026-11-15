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

        val datePattern = Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b")
        val dateMatcher = datePattern.matcher(text)
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault()).format(Date())
        val date = if (dateMatcher.find()) dateMatcher.group(1) else today

        val pricePattern = Pattern.compile("(?i)(?:rs|inr|price|amt|total)[^0-9]*([0-9]{4,6})")
        val priceMatcher = pricePattern.matcher(text)
        val price = if (priceMatcher.find()) priceMatcher.group(1)?.toDoubleOrNull() else null

        onResult(
            InvoiceExtraction(
                imei = imei,
                purchaseDate = date,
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
}
