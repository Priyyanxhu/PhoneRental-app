package com.phonerental.app.util

import android.content.Context
import android.content.Intent

object ShareUtils {
    const val DEFAULT_SHARE_MESSAGE =
        "Download PhoneRent App - Rent or host smartphones with verified escrow protection!\nGet it on Google Play: https://play.google.com/store/apps/details?id=com.phonerental.app"

    fun shareApp(context: Context, message: String = DEFAULT_SHARE_MESSAGE) {
        try {
            val sendIntent = Intent().apply {
                action = Intent.ACTION_SEND
                putExtra(Intent.EXTRA_TEXT, message)
                type = "text/plain"
            }
            val shareIntent = Intent.createChooser(sendIntent, "Share PhoneRent App").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(shareIntent)
        } catch (_: Exception) {
            // Gracefully ignore if no share sheet handler exists on this device
        }
    }
}
