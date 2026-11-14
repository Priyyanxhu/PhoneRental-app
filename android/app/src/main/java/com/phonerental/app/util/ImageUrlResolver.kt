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
        return if (isEmulator()) {
            "http://10.0.2.2:4000"
        } else if (configured.contains("10.0.2.2")) {
            BuildConfig.LAN_BASE_URL.removeSuffix("api/v1/").removeSuffix("/").ifBlank { "http://127.0.0.1:4000" }
        } else {
            configured
        }
    }

    fun resolve(pathOrUrl: String?): String {
        if (pathOrUrl.isNullOrBlank()) return ""
        if (pathOrUrl.startsWith("http://") || pathOrUrl.startsWith("https://")) {
            // Replace localhost/10.0.2.2 appropriately for emulators vs physical phones
            return if (isEmulator() && pathOrUrl.contains("localhost:4000")) {
                pathOrUrl.replace("localhost:4000", "10.0.2.2:4000")
            } else if (!isEmulator() && pathOrUrl.contains("10.0.2.2:4000")) {
                pathOrUrl.replace("10.0.2.2:4000", "127.0.0.1:4000")
            } else {
                pathOrUrl
            }
        }
        val cleanPath = pathOrUrl.trimStart('/')
        return "${getServerBaseUrl()}/$cleanPath"
    }
}

