package com.phonerental.app.util

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.browser.customtabs.CustomTabColorSchemeParams
import androidx.browser.customtabs.CustomTabsIntent
import androidx.core.content.ContextCompat

/**
 * Cashfree Payment Gateway Helper for Android.
 * Launches the modern Cashfree Web Checkout using Chrome Custom Tabs,
 * enabling seamless UPI App Intents (GPay, PhonePe, Paytm, Cred, BHIM),
 * Cards, and Netbanking.
 */
object CashfreeHelper {

    private var pendingSuccess: ((String) -> Unit)? = null
    private var pendingError: ((String) -> Unit)? = null
    private var activeOrderId: String? = null

    fun openCheckout(
        context: Context,
        orderId: String,
        paymentSessionId: String?,
        paymentUrl: String?,
        amountInRupees: Double,
        userName: String = "",
        userEmail: String = "",
        userPhone: String = "",
        onSuccess: (paymentId: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        pendingSuccess = onSuccess
        pendingError = onError
        activeOrderId = orderId

        val targetUrl = when {
            !paymentUrl.isNullOrBlank() -> paymentUrl
            !paymentSessionId.isNullOrBlank() -> "https://payments-test.cashfree.com/order/#$paymentSessionId"
            else -> "https://payments-test.cashfree.com/order/#session_sim_$orderId"
        }

        try {
            val customTabsIntent = CustomTabsIntent.Builder()
                .setShowTitle(true)
                .setDefaultColorSchemeParams(
                    CustomTabColorSchemeParams.Builder()
                        .setToolbarColor(0xFF0F172A.toInt())
                        .build()
                )
                .build()

            customTabsIntent.intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK
            customTabsIntent.launchUrl(context, Uri.parse(targetUrl))
        } catch (e: Exception) {
            try {
                // Fallback to standard browser intent
                val browserIntent = Intent(Intent.ACTION_VIEW, Uri.parse(targetUrl)).apply {
                    flags = Intent.FLAG_ACTIVITY_NEW_TASK
                }
                context.startActivity(browserIntent)
            } catch (err: Exception) {
                val cb = pendingError
                clearCallbacks()
                cb?.invoke(err.message ?: "Unable to launch Cashfree checkout")
            }
        }
    }

    fun dispatchSuccess(paymentId: String?) {
        val cb = pendingSuccess
        clearCallbacks()
        cb?.invoke(paymentId?.takeIf { it.isNotBlank() } ?: "cf_pay_${System.currentTimeMillis()}")
    }

    fun dispatchError(description: String?) {
        val cb = pendingError
        clearCallbacks()
        val msg = description?.takeIf { it.isNotBlank() } ?: "Payment was cancelled or could not be completed."
        cb?.invoke(msg)
    }

    fun getActiveOrderId(): String? = activeOrderId

    fun clearCallbacks() {
        pendingSuccess = null
        pendingError = null
        activeOrderId = null
    }
}
