package com.phonerental.app.util

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.phonerental.app.BuildConfig

enum class LegalDocument(
    val title: String,
    val urlPath: String,
    val sections: List<Pair<String, String>>
) {
    PRIVACY(
        title = "Privacy Policy",
        urlPath = "/privacy",
        sections = listOf(
            "Information Collected" to "We collect your name, email, phone number, KYC ID/selfie uploads, device IMEI and box verification photos, rental contract records, and Razorpay payment status references.",
            "How Data Is Used" to "Data is used strictly to verify user identity, authenticate devices, execute escrow rental contracts, and send transactional alerts.",
            "Security & Storage" to "All release network traffic uses HTTPS, passwords are stored with salted bcrypt hashes, and Android backup extraction is disabled.",
            "Account Deletion" to "You can permanently delete your account inside Profile -> Delete Account Permanently or online via the Account Deletion Portal. Accounts with active contracts or held escrow must settle before deletion."
        )
    ),
    TERMS(
        title = "Terms of Service",
        urlPath = "/terms",
        sections = listOf(
            "Eligibility & KYC" to "Users must complete valid KYC verification and submit truthful hardware and identity information before renting or hosting smartphones.",
            "Box & IMEI Verification" to "Listed phones must belong to the host and match their declared IMEI, serial number, and condition grade.",
            "Escrow & Payments" to "Deposits and rental charges are tracked in escrow and settled upon verified handoff, return, or approved buyout milestones.",
            "Disputes & Closure" to "Any condition or payment issue may be raised through Escrow Support prior to escrow release."
        )
    );

    fun fullUrl(): String = LegalUrls.hostedWebUrl(urlPath)
}

object LegalUrls {
    fun hostedWebUrl(path: String): String {
        val origin = BuildConfig.BASE_URL
            .trimEnd('/')
            .removeSuffix("/api/v1")
        val cleanPath = if (path.startsWith('/')) path else "/$path"
        return "$origin$cleanPath"
    }

    fun openExternalUrl(context: Context, url: String) {
        try {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
            // No browser installed or invalid URI
        }
    }
}

