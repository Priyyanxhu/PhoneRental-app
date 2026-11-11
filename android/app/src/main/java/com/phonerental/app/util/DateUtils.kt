package com.phonerental.app.util

import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone

object DateUtils {
    private val apiFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd", Locale.US)
    }
    private val displayFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("dd MMM yyyy", Locale.US)
    }
    private val shortDateFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("d MMM yyyy", Locale.US)
    }
    private val isoMillisFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }
    private val isoSecFormat = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    fun nowIso(): String = isoMillisFormat.get()!!.format(Date())

    fun todayApi(): String = apiFormat.get()!!.format(Date())

    fun toApiDate(date: Date): String = apiFormat.get()!!.format(date)

    fun toDisplay(apiDate: String?): String {
        if (apiDate.isNullOrBlank()) return "—"
        return try {
            val parsed = apiFormat.get()!!.parse(apiDate) ?: return apiDate
            displayFormat.get()!!.format(parsed)
        } catch (_: Exception) {
            apiDate
        }
    }

    /** Formats ISO-8601 UTC timestamp to relative time cleanly on API 24+. */
    fun timeAgo(iso: String?): String {
        if (iso.isNullOrBlank()) return "just now"
        return try {
            val date = parseIso(iso) ?: return iso
            val deltaMs = (System.currentTimeMillis() - date.time).coerceAtLeast(0L)
            val mins = deltaMs / 60_000L
            val hrs = deltaMs / 3_600_000L
            val days = deltaMs / 86_400_000L
            when {
                mins < 1 -> "just now"
                mins < 60 -> "$mins mins ago"
                hrs < 24 -> "$hrs hrs ago"
                days < 7 -> "$days days ago"
                else -> shortDateFormat.get()!!.format(date)
            }
        } catch (_: Exception) {
            iso
        }
    }

    private fun parseIso(iso: String): Date? {
        return try {
            isoMillisFormat.get()!!.parse(iso)
        } catch (_: Exception) {
            try {
                isoSecFormat.get()!!.parse(iso)
            } catch (_: Exception) {
                try {
                    apiFormat.get()!!.parse(iso.take(10))
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    /** Months between two dates (used client-side for rent preview). */
    fun monthsBetween(startApi: String, endApi: String = todayApi()): Int {
        return try {
            val fmt = apiFormat.get()!!
            val start = fmt.parse(startApi) ?: return 0
            val end = fmt.parse(endApi) ?: return 0
            val diff = end.time - start.time
            (diff / (30L * 24 * 60 * 60 * 1000)).toInt()
        } catch (_: Exception) {
            0
        }
    }

    /** Mirrors backend rule: >8 months old => 30% discount. */
    fun previewMonthlyRent(purchaseDate: String, baseRent: Double): Pair<Double, Boolean> {
        val age = monthsBetween(purchaseDate)
        return if (age > 8) Pair(baseRent * 0.70, true) else Pair(baseRent, false)
    }

    fun addMonths(apiDate: String, months: Int): String {
        return try {
            val fmt = apiFormat.get()!!
            val cal = Calendar.getInstance()
            cal.time = fmt.parse(apiDate) ?: return apiDate
            cal.add(Calendar.MONTH, months)
            fmt.format(cal.time)
        } catch (_: Exception) {
            apiDate
        }
    }
}
