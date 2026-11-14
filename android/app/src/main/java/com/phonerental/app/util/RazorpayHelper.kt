package com.phonerental.app.util

import android.app.Activity
import com.razorpay.Checkout
import org.json.JSONObject

/**
 * Opens the Razorpay Checkout SDK for a backend-created order and forwards
 * Activity callbacks cleanly back to the active Compose screen.
 */
object RazorpayHelper {

    private var pendingSuccess: ((String, String) -> Unit)? = null
    private var pendingError: ((String) -> Unit)? = null

    fun openCheckout(
        activity: Activity,
        key: String,
        orderId: String,
        amountPaise: Long,
        userName: String = "",
        userEmail: String = "",
        userPhone: String = "",
        onSuccess: (paymentId: String, signature: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        pendingSuccess = onSuccess
        pendingError = onError

        if (key.isBlank() || key.contains("placeholder", ignoreCase = true) || key.contains("demo", ignoreCase = true)) {
            val cb = pendingError
            clearCallbacks()
            cb?.invoke("Razorpay API key is not configured. Add RAZORPAY_KEY_ID in backend/.env.")
            return
        }

        try {
            Checkout.preload(activity.applicationContext)
            val checkout = Checkout()
            checkout.setKeyID(key)

            val options = JSONObject().apply {
                put("name", "PhoneRent")
                put("description", "Monthly Rent Payment")
                put("order_id", orderId)
                put("currency", "INR")
                put("amount", amountPaise)
                put("prefill", JSONObject().apply {
                    put("name", userName)
                    put("email", userEmail)
                    put("contact", userPhone)
                })
                put("theme", JSONObject().apply { put("color", "#2563EB") })
            }
            checkout.open(activity, options)
        } catch (e: Exception) {
            val cb = pendingError
            clearCallbacks()
            cb?.invoke(e.message ?: "Unable to open payment")
        }
    }

    fun dispatchSuccess(paymentId: String?, signature: String?) {
        val cb = pendingSuccess
        clearCallbacks()
        cb?.invoke(paymentId.orEmpty(), signature.orEmpty())
    }

    fun dispatchError(code: Int, description: String?) {
        val cb = pendingError
        clearCallbacks()
        val msg = description?.takeIf { it.isNotBlank() } ?: "Payment cancelled or failed (code $code)"
        cb?.invoke(msg)
    }

    private fun clearCallbacks() {
        pendingSuccess = null
        pendingError = null
    }
}
