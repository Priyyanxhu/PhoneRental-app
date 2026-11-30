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
            "Information Collected" to "We collect your name, email, phone number, device IMEI and box verification photos, rental contract records, and Cashfree payment status references.",
            "How Data Is Used" to "Data is used strictly to authenticate accounts, verify listed devices, execute escrow rental contracts, and send transactional alerts.",
            "Security & Storage" to "All release network traffic uses HTTPS, passwords are stored with salted bcrypt hashes, and Android backup extraction is disabled.",
            "Account Deletion" to "You can permanently delete your account inside Profile -> Delete Account Permanently or online via the Account Deletion Portal. Accounts with active contracts or held escrow must settle before deletion."
        )
    ),
    TERMS(
        title = "Terms of Service",
        urlPath = "/terms",
        sections = listOf(
            "Eligibility" to "Users must be 18 or older and submit accurate account and hardware information before renting or hosting smartphones.",
            "Box & IMEI Verification" to "Listed phones must belong to the host and match their declared IMEI, serial number, and condition grade.",
            "Escrow & Payments" to "Deposits and rental charges are tracked in escrow and settled upon verified handoff, return, or approved buyout milestones.",
            "Disputes & Closure" to "Any condition or payment issue may be raised through Escrow Support prior to escrow release."
        )
    ),
    CONTRACT(
        title = "5-Month Phone Lending Contract",
        urlPath = "/rental-contracts",
        sections = listOf(
            "Voluntary Consent & Mandatory 5-Month Lock-in Lending Term" to "I, {name} (Unique ID: {unique_id}), hereby declare that I am the lawful owner of the submitted smartphone and am voluntarily, of my own free will and without any pressure or coercion, giving my verified smartphone on rent to PhoneRent for a mandatory 5-month lock-in period.",
            "Guaranteed Monthly Rent Payouts to Primary UPI ID" to "PhoneRent agrees to pay fixed monthly rent directly to {name}'s registered UPI VPA ID ({upi}) for each completed monthly cycle during the active term.",
            "Doorstep Logistics & IMEI Verification" to "Free doorstep pickup, original box IMEI verification, and hardware diagnostic audit will be conducted before activating monthly rent payouts.",
            "Physical Custody & Care Responsibility" to "During the verified custody period, PhoneRent assumes responsibility for safe handling of the device. Faulty or mismatched submissions are returned via COD courier.",
            "Post-Commitment Return to Original Address" to "Once the 5-month commitment period ends, the smartphone is returned in working condition (normal wear excepted) to the same registered doorstep address from which it was picked up."
        )
    );

    fun fullUrl(): String = LegalUrls.hostedWebUrl(urlPath)
}

fun resolveLegalPlaceholders(
    text: String,
    userName: String,
    uniqueId: String,
    upiId: String,
    phone: String = ""
): String {
    return text
        .replace("{name}", userName, ignoreCase = true)
        .replace("{user_name}", userName, ignoreCase = true)
        .replace("{unique_id}", uniqueId, ignoreCase = true)
        .replace("{user_code}", uniqueId, ignoreCase = true)
        .replace("{upi}", upiId, ignoreCase = true)
        .replace("{phone}", phone.ifBlank { "Registered Mobile" }, ignoreCase = true)
}

fun legalSectionsFromMarkdown(content: String?): List<Pair<String, String>> {
    if (content.isNullOrBlank()) return emptyList()
    val sections = mutableListOf<Pair<String, String>>()
    var heading: String? = null
    val body = StringBuilder()

    fun flush() {
        val current = heading ?: return
        val text = body.toString().trim()
        if (text.isNotEmpty()) sections += current to text
        body.clear()
    }

    content.lines().forEach { raw ->
        val line = raw.trim()
        when {
            line.startsWith("### ") || line.startsWith("## ") -> {
                flush()
                heading = line.replace(Regex("^#{2,3}\\s*"), "").trim()
            }
            line.startsWith("# ") -> Unit
            line.isNotEmpty() -> body.appendLine(line.replace("**", ""))
        }
    }
    flush()
    return sections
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

