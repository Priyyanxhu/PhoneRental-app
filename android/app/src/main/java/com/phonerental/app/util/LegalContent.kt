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
        title = "Rental & Contract Agreement",
        urlPath = "/rental-contracts",
        sections = listOf(
            "Mandatory 5-Month Lock-in Lease Term" to "The Lender agrees to lease and lend their verified smartphone to PhoneRent for a fixed 5-month mandatory lock-in period. The phone will be safely listed on the PhoneRent platform for verified renters.",
            "Guaranteed Rent Payouts to Primary UPI ID" to "PhoneRent guarantees fixed monthly lease rent payouts directly credited to the Lender's registered UPI VPA ID ({upi}) on the 1st of every calendar month without delay.",
            "100% Physical Safety & Escrow Protection" to "PhoneRent assumes 100% financial and legal liability for the smartphone's physical safety, liquid damage, theft, and loss during the lease term. A INR 13,000 security deposit per device is held safely in escrow.",
            "Doorstep Logistics & IMEI Verification" to "Free doorstep pickup, hardware diagnostic audit, and IMEI matching will be conducted by an authorized PhoneRent logistics executive before activating monthly rent payouts.",
            "Post-Lease Options (Return, Buyout or Renewal)" to "At the end of the 5-month lending contract, the Lender can choose to: (a) receive their phone back at doorstep in original condition, (b) sell the phone via post-lease buyout, or (c) extend the contract for another term."
        )
    );

    fun fullUrl(): String = LegalUrls.hostedWebUrl(urlPath)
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

