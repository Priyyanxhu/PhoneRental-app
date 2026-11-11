package com.phonerental.app.util

import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage

/**
 * Handles push notifications for payment_due, late_fee, contract_expiry,
 * box_verification_approved and kyc_status events.
 */
class PhoneRentalMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        // TODO: POST token to /api/v1/users/devices
    }

    override fun onMessageReceived(message: RemoteMessage) {
        super.onMessageReceived(message)
        // TODO: build and show notification via NotificationManagerCompat
    }
}
