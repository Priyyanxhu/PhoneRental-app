package com.phonerental.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import com.phonerental.app.MainActivity
import com.phonerental.app.R

/**
 * Enterprise FCM Push Messaging Service for PhoneRent:
 * Handles 6 Push Notification Categories:
 * 1. Payments & Payouts (Rent due, payout credited, late fees)
 * 2. Quality Audit & Approvals (Box audit pass/fail)
 * 3. Logistics & Shipping (Shiprocket dispatch, handover OTP, reverse pickup)
 * 4. Lock-in & Tenure (5-Month Lock-in complete, recall ready, expiry alerts)
 * 5. Security & KYC (Identity verified, 2FA login alerts, disputes)
 * 6. Chat & Social (Direct messages, referral rewards)
 */
class PhoneRentalMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.d(TAG, "FCM registration token updated: $token")
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)

        val title = message.notification?.title
            ?: message.data["title"]
            ?: getString(R.string.app_name)
        val body = message.notification?.body
            ?: message.data["body"]
            ?: return

        val type = message.data["type"] ?: "system"
        val channelId = getChannelIdForType(type)
        ensureNotificationChannels()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val launchIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("notification_type", type)
            putExtra("notification_title", title)
            putExtra("notification_body", body)
        }
        val pendingIntent = PendingIntent.getActivity(
            this,
            System.currentTimeMillis().toInt(),
            launchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(if (type == "payment" || type == "logistics" || type == "payout") NotificationCompat.PRIORITY_HIGH else NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        NotificationManagerCompat.from(this).notify(System.currentTimeMillis().toInt(), notification)
    }

    private fun getChannelIdForType(type: String): String = when (type) {
        "payment", "payout" -> CHANNEL_PAYMENTS
        "logistics" -> CHANNEL_LOGISTICS
        "rental", "listing" -> CHANNEL_RENTALS
        "security", "dispute" -> CHANNEL_SECURITY
        "chat", "referral" -> CHANNEL_SOCIAL
        else -> CHANNEL_DEFAULT
    }

    private fun ensureNotificationChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NOTIFICATION_SERVICE) as? NotificationManager ?: return

        createChannel(manager, CHANNEL_PAYMENTS, "Rent Payments & Payouts", NotificationManager.IMPORTANCE_HIGH, "Alerts for rent due dates, paid receipts, and lender payouts.")
        createChannel(manager, CHANNEL_LOGISTICS, "Shiprocket Courier & Logistics", NotificationManager.IMPORTANCE_HIGH, "Live dispatch updates, handover OTPs, and reverse return pickups.")
        createChannel(manager, CHANNEL_RENTALS, "Rentals & 5-Month Lock-In", NotificationManager.IMPORTANCE_DEFAULT, "Phone quality inspection approvals, 5-month lock-in completion, and device recall alerts.")
        createChannel(manager, CHANNEL_SECURITY, "Security & KYC Verification", NotificationManager.IMPORTANCE_HIGH, "KYC identity approval status, 2FA sign-in alerts, and dispute resolution tickets.")
        createChannel(manager, CHANNEL_SOCIAL, "Chat Messages & Referral Rewards", NotificationManager.IMPORTANCE_DEFAULT, "Direct chat messages between renters and lenders, and referral bonus credits.")
        createChannel(manager, CHANNEL_DEFAULT, "General System Notifications", NotificationManager.IMPORTANCE_DEFAULT, "General PhoneRent platform updates.")
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun createChannel(manager: NotificationManager, id: String, name: String, importance: Int, description: String) {
        if (manager.getNotificationChannel(id) != null) return
        val channel = NotificationChannel(id, name, importance).apply {
            this.description = description
        }
        manager.createNotificationChannel(channel)
    }

    companion object {
        private const val TAG = "PhoneRentFCM"
        private const val CHANNEL_DEFAULT = "phonerent_default_channel"
        private const val CHANNEL_PAYMENTS = "phonerent_payments_channel"
        private const val CHANNEL_LOGISTICS = "phonerent_logistics_channel"
        private const val CHANNEL_RENTALS = "phonerent_rentals_channel"
        private const val CHANNEL_SECURITY = "phonerent_security_channel"
        private const val CHANNEL_SOCIAL = "phonerent_social_channel"
    }
}
