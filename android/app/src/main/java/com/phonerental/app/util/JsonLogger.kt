package com.phonerental.app.util

import android.util.Log
import com.squareup.moshi.JsonAdapter
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/**
 * Structured JSON logger for consistent log formatting.
 * Outputs logs as JSON with standardized fields for log aggregation systems.
 */
object JsonLogger {

    private val moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val timestampFormatter = object : ThreadLocal<SimpleDateFormat>() {
        override fun initialValue() = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss.SSS'Z'", Locale.US).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
    }

    private val scope = CoroutineScope(Dispatchers.IO)

    enum class Level(val priority: Int, val tag: String) {
        DEBUG(Log.DEBUG, "DEBUG"),
        INFO(Log.INFO, "INFO"),
        WARN(Log.WARN, "WARN"),
        ERROR(Log.ERROR, "ERROR")
    }

    data class LogEntry(
        val timestamp: String,
        val level: String,
        val tag: String,
        val message: String,
        val context: Map<String, Any>? = null,
        val throwable: String? = null
    )

    private val logEntryAdapter: JsonAdapter<LogEntry> = moshi.adapter(LogEntry::class.java)

    private fun log(level: Level, tag: String, message: String, context: Map<String, Any>? = null, throwable: Throwable? = null) {
        val stackTrace = throwable?.let {
            try {
                Log.getStackTraceString(it)
            } catch (_: Throwable) {
                it.stackTraceToString()
            }
        }
        val entry = LogEntry(
            timestamp = timestampFormatter.get()!!.format(Date()),
            level = level.tag,
            tag = tag,
            message = message,
            context = context,
            throwable = stackTrace
        )

        val json = logEntryAdapter.toJson(entry) ?: "{}"

        // Log to Android logcat with JSON format (safe under JVM unit tests)
        try {
            Log.println(level.priority, tag, json)
        } catch (_: Throwable) {
            // Fallback handled by stdout below
        }

        // Also log to standard output for log collectors
        scope.launch {
            println(json)
        }
    }

    fun d(tag: String, message: String, context: Map<String, Any>? = null) {
        log(Level.DEBUG, tag, message, context)
    }

    fun i(tag: String, message: String, context: Map<String, Any>? = null) {
        log(Level.INFO, tag, message, context)
    }

    fun w(tag: String, message: String, context: Map<String, Any>? = null, throwable: Throwable? = null) {
        log(Level.WARN, tag, message, context, throwable)
    }

    fun e(tag: String, message: String, context: Map<String, Any>? = null, throwable: Throwable? = null) {
        log(Level.ERROR, tag, message, context, throwable)
    }

    // Convenience methods with key-value pairs
    fun d(tag: String, message: String, vararg pairs: Pair<String, Any>) {
        log(Level.DEBUG, tag, message, pairs.toMap())
    }

    fun i(tag: String, message: String, vararg pairs: Pair<String, Any>) {
        log(Level.INFO, tag, message, pairs.toMap())
    }

    fun w(tag: String, message: String, vararg pairs: Pair<String, Any>) {
        log(Level.WARN, tag, message, pairs.toMap())
    }

    fun w(tag: String, message: String, throwable: Throwable, vararg pairs: Pair<String, Any>) {
        log(Level.WARN, tag, message, pairs.toMap(), throwable)
    }

    fun e(tag: String, message: String, vararg pairs: Pair<String, Any>) {
        log(Level.ERROR, tag, message, pairs.toMap())
    }

    // Must put throwable as second param to disambiguate from vararg-only version
    fun e(tag: String, throwable: Throwable, message: String, vararg pairs: Pair<String, Any>) {
        log(Level.ERROR, tag, message, pairs.toMap(), throwable)
    }

    // Version with throwable as third param
    fun e(tag: String, message: String, throwable: Throwable, vararg pairs: Pair<String, Any>) {
        log(Level.ERROR, tag, message, pairs.toMap(), throwable)
    }
}