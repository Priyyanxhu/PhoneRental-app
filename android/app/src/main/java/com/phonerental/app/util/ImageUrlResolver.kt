package com.phonerental.app.util

import android.os.Build
import com.phonerental.app.BuildConfig

object ImageUrlResolver {

    fun isEmulator(): Boolean {
        return Build.FINGERPRINT.startsWith("generic") ||
                Build.FINGERPRINT.startsWith("unknown") ||
                Build.FINGERPRINT.contains("emulator") ||
                Build.FINGERPRINT.contains("vbox") ||
                Build.FINGERPRINT.contains("genymotion") ||
                Build.MODEL.contains("google_sdk") ||
                Build.MODEL.contains("Emulator") ||
                Build.MODEL.contains("Android SDK built for") ||
                Build.MANUFACTURER.contains("Genymotion") ||
                Build.HARDWARE.contains("goldfish") ||
                Build.HARDWARE.contains("ranchu") ||
                Build.PRODUCT.contains("sdk") ||
                Build.PRODUCT.contains("vbox86p") ||
                Build.PRODUCT.contains("emulator") ||
                Build.PRODUCT.contains("simulator")
    }

    fun getServerBaseUrl(): String {
        val configured = BuildConfig.BASE_URL.removeSuffix("api/v1/").removeSuffix("/")
        if (configured.contains("onrender.com")) {
            return configured
        }
        if (isEmulator()) {
            return "http://10.0.2.2:4000"
        }
        if (configured.contains("10.0.2.2") || configured.contains("localhost") || configured.contains("127.0.0.1")) {
            val lan = BuildConfig.LAN_BASE_URL.removeSuffix("api/v1/").removeSuffix("/")
            return if (lan.isNotBlank() && !lan.contains("127.0.0.1") && !lan.contains("10.0.2.2")) {
                lan
            } else {
                "https://project-01-phone.onrender.com"
            }
        }
        return configured.ifBlank { "https://project-01-phone.onrender.com" }
    }

    fun resolve(pathOrUrl: String?): String {
        if (pathOrUrl.isNullOrBlank()) return ""
        if (pathOrUrl.startsWith("data:") || pathOrUrl.startsWith("content:") || pathOrUrl.startsWith("file:")) {
            return pathOrUrl
        }
        val serverBase = getServerBaseUrl().removeSuffix("/")
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            if (pathOrUrl.contains("10.0.2.2:4000") || pathOrUrl.contains("localhost:4000") || pathOrUrl.contains("127.0.0.1:4000")) {
                return if (serverBase.contains("10.0.2.2") || serverBase.contains("localhost") || serverBase.contains("127.0.0.1")) {
                    if (isEmulator()) {
                        pathOrUrl.replace("localhost:4000", "10.0.2.2:4000").replace("127.0.0.1:4000", "10.0.2.2:4000")
                    } else {
                        pathOrUrl.replace(Regex("https?://(10\\.0\\.2\\.2|localhost|127\\.0\\.0\\.1):4000"), serverBase)
                    }
                } else {
                    pathOrUrl.replace(Regex("https?://(10\\.0\\.2\\.2|localhost|127\\.0\\.0\\.1):4000"), serverBase)
                }
            }
            return pathOrUrl
        }
        val cleanPath = pathOrUrl.trimStart('/')
        return "$serverBase/$cleanPath"
    }

    fun toCardUrl(pathOrUrl: String?): String {
        val resolved = resolve(pathOrUrl)
        if (resolved.isBlank()) return ""
        return if (resolved.contains("unsplash.com")) {
            val withWidth = if (resolved.contains("w=")) resolved.replace(Regex("w=\\d+"), "w=480") else "$resolved&w=480"
            if (withWidth.contains("q=")) withWidth.replace(Regex("q=\\d+"), "q=80") else "$withWidth&q=80"
        } else {
            resolved
        }
    }

    fun toHdUrl(pathOrUrl: String?): String {
        val resolved = resolve(pathOrUrl)
        if (resolved.isBlank()) return ""
        return if (resolved.contains("unsplash.com")) {
            val withWidth = if (resolved.contains("w=")) resolved.replace(Regex("w=\\d+"), "w=1080") else "$resolved&w=1080"
            if (withWidth.contains("q=")) withWidth.replace(Regex("q=\\d+"), "q=85") else "$withWidth&q=85"
        } else {
            resolved
        }
    }
}

