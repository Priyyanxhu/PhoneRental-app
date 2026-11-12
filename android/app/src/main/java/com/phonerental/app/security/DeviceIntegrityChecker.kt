package com.phonerental.app.security

import android.content.Context
import android.content.pm.ApplicationInfo
import android.os.Build
import android.os.Debug
import com.phonerental.app.BuildConfig
import java.io.File

data class IntegrityReport(
    val isRooted: Boolean,
    val isTampered: Boolean,
    val reasons: List<String>
) {
    val hasIssues: Boolean get() = isRooted || isTampered
}

/**
 * Lightweight runtime root, debugger, and hook-framework integrity checks.
 * Tamper blocking is enforced strictly in non-debug builds so developer
 * debugging continues smoothly.
 */
object DeviceIntegrityChecker {

    private val ROOT_PATHS = listOf(
        "/system/bin/su",
        "/system/xbin/su",
        "/sbin/su",
        "/su/bin/su",
        "/data/local/su",
        "/data/local/bin/su",
        "/data/local/xbin/su",
        "/system/app/Superuser.apk",
        "/sbin/.magisk"
    )

    fun evaluate(context: Context): IntegrityReport {
        val reasons = mutableListOf<String>()
        var rooted = false
        var tampered = false

        val tags = Build.TAGS
        if (tags != null && tags.contains("test-keys")) {
            rooted = true
            reasons.add("Device reports test-keys build")
        }

        if (ROOT_PATHS.any { runCatching { File(it).exists() }.getOrDefault(false) }) {
            rooted = true
            reasons.add("Root/Magisk binary detected on device")
        }

        if (!BuildConfig.DEBUG) {
            if (Debug.isDebuggerConnected() || Debug.waitingForDebugger()) {
                tampered = true
                reasons.add("Active debugger attached to release build")
            }
            val debuggableFlag = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
            if (debuggableFlag) {
                tampered = true
                reasons.add("Application manifest marked debuggable in release")
            }
            if (hasInjectionArtifacts()) {
                tampered = true
                reasons.add("Runtime instrumentation framework detected")
            }
        }

        return IntegrityReport(isRooted = rooted, isTampered = tampered, reasons = reasons)
    }

    private fun hasInjectionArtifacts(): Boolean = runCatching {
        val maps = File("/proc/self/maps")
        if (!maps.exists() || !maps.canRead()) return@runCatching false
        maps.useLines { lines ->
            lines.any { line ->
                val lower = line.lowercase()
                lower.contains("frida") || lower.contains("xposed") || lower.contains("substrate")
            }
        }
    }.getOrDefault(false)
}

