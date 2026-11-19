package com.phonerental.app.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.phonerental.app.ui.theme.*

/**
 * 1. FLOATING OFFLINE BANNER PILL
 * Appears at the top of Browse or Detail screens when device loses connectivity
 * but continues serving offline cached phones.
 */
@Composable
fun OfflineTopBarPill(
    visible: Boolean,
    onRetryClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = Color(0xFFFEF3C7),
            border = BorderStroke(1.dp, Color(0xFFFDE68A)),
            shadowElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable { onRetryClick() }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFD97706))
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "Offline Mode: Showing cached catalog. Tap to retry.",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF92400E)
                    )
                }
                Icon(
                    Icons.Default.Refresh,
                    contentDescription = "Retry",
                    tint = Color(0xFF92400E),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

/**
 * 2. SERVER UNDER MAINTENANCE / SERVER DOWN STATE
 * Displayed when the backend responds with HTTP 500, 502, 503, or database connection timeout.
 */
@Composable
fun ServerDownState(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(28.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Surface(
            shape = CircleShape,
            color = Color(0xFFEEF2F6),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            modifier = Modifier.size(80.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Outlined.CloudOff,
                    contentDescription = null,
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(40.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(18.dp))
        Text(
            text = "Server Under Maintenance",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            color = TextDark
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = "Our servers are currently undergoing rapid maintenance or security sync. Your escrow funds and active leases remain 100% safe.",
            fontSize = 12.5.sp,
            color = TextMuted,
            textAlign = TextAlign.Center,
            lineHeight = 17.sp
        )
        Spacer(modifier = Modifier.height(20.dp))
        Button(
            onClick = onRetry,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = NavyBlue,
                contentColor = SurfaceWhite
            ),
            modifier = Modifier.height(44.dp)
        ) {
            Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("Retry Connection", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

/**
 * 3. KYC VERIFICATION STATUS CARD (3 SUB-STATES)
 * Indispensable for phone rental security:
 * - Pending Review
 * - Verified / Approved
 * - Rejected / Resubmit
 */
enum class KycState {
    PENDING,
    VERIFIED,
    REJECTED
}

@Composable
fun KycStatusCard(
    state: KycState,
    documentNo: String? = null,
    rejectionReason: String? = null,
    onUploadClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (state) {
        KycState.PENDING -> {
            Surface(
                color = Color(0xFFFFFBEB),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color(0xFFFEF3C7),
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Outlined.EmojiEvents, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("KYC Verification in Progress", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF78350F))
                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFFFEF3C7), border = BorderStroke(0.5.dp, Color(0xFFFDE68A))) {
                                Text("15–30 Mins", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Our automated OCR agent is reviewing your Aadhaar & Selfie. You'll receive a push notification as soon as verification completes.",
                            fontSize = 11.5.sp,
                            color = Color(0xFF92400E),
                            lineHeight = 16.sp
                        )
                    }
                }
            }
        }

        KycState.VERIFIED -> {
            Surface(
                color = SuccessBadgeBg,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = CircleShape,
                            color = Color(0xFFDCFCE7),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Govt. KYC Verified (Tier-1 Escrow)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                            Text(
                                if (!documentNo.isNullOrBlank()) "Doc ID: $documentNo • Ready to Rent & List Flagships" else "Aadhaar & Face OCR Verified • Unlimited Lending Limit",
                                fontSize = 11.sp,
                                color = DarkGreenText.copy(alpha = 0.85f)
                            )
                        }
                    }
                    Surface(shape = RoundedCornerShape(12.dp), color = Color(0xFFDCFCE7)) {
                        Text("Active", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                    }
                }
            }
        }

        KycState.REJECTED -> {
            Surface(
                color = Danger.copy(alpha = 0.05f),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Danger.copy(alpha = 0.3f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = CircleShape,
                            color = Danger.copy(alpha = 0.12f),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Danger, modifier = Modifier.size(20.dp))
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("KYC Verification Declined", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Danger)
                            Text(
                                rejectionReason ?: "Uploaded photo was blurry or address did not match.",
                                fontSize = 11.sp,
                                color = TextMuted
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onUploadClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth().height(36.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Icon(Icons.Default.CameraAlt, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Re-upload Clear Photo", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * 4. APP UPDATE REQUIRED DIALOG / SCREEN (PLAY STORE REQUIREMENT)
 * Essential when a breaking contract API update or security patch is published to Play Store.
 */
@Composable
fun AppUpdateRequiredDialog(
    currentVersion: String = "1.0.0",
    newVersion: String = "1.1.0",
    isForceUpdate: Boolean = true,
    onUpdateClick: () -> Unit,
    onDismiss: () -> Unit = {}
) {
    Dialog(onDismissRequest = { if (!isForceUpdate) onDismiss() }) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = SoftBluePill,
                    modifier = Modifier.size(64.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            Icons.Outlined.SystemUpdate,
                            contentDescription = null,
                            tint = BrandBlue,
                            modifier = Modifier.size(32.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Text(
                    text = "New Update Available!",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )

                Spacer(modifier = Modifier.height(6.dp))

                Text(
                    text = "A new version of PhoneRent (v$newVersion) is live on Google Play with enhanced escrow security and Shiprocket doorstep tracking.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )

                Spacer(modifier = Modifier.height(20.dp))

                Button(
                    onClick = onUpdateClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Outlined.Shop, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Update on Google Play Store", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }

                if (!isForceUpdate) {
                    Spacer(modifier = Modifier.height(8.dp))
                    TextButton(onClick = onDismiss) {
                        Text("Later", fontSize = 12.sp, color = TextMuted)
                    }
                }
            }
        }
    }
}

/**
 * 5. LOCATION PERMISSION REQUIRED STATE
 * Prompted for nearby smartphone discovery within 5 km and Shiprocket delivery address pairing.
 */
@Composable
fun LocationPermissionCard(
    onEnableLocationClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = SoftBluePill,
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Find Devices Near You", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Enable GPS for 1-day doorstep delivery & lender proximity", fontSize = 11.sp, color = TextMuted)
                }
            }
            Button(
                onClick = onEnableLocationClick,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Enable", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 6. RENTAL LOCK-IN LEASE OVERDUE & GRACE PERIOD CARD
 * Shown when month rent is due, in grace period, or defaulted.
 */
enum class LeaseTenureState {
    ON_TRACK,
    DUE_IN_GRACE,
    DEFAULTED,
    BUYOUT_READY
}

@Composable
fun LeaseStatusCard(
    state: LeaseTenureState,
    daysRemainingInGrace: Int = 3,
    buyoutPrice: Int = 37600,
    onPayNowClick: () -> Unit = {},
    onBuyoutClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    when (state) {
        LeaseTenureState.ON_TRACK -> {
            Surface(
                color = SuccessBadgeBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Shield, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        "5-Month Tenure Active • Escrow Guarded & Insurance Protected",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkGreenText
                    )
                }
            }
        }

        LeaseTenureState.DUE_IN_GRACE -> {
            Surface(
                color = Color(0xFFFFFBEB),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Warning, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Rent Due • Grace Period Active", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                            Text("$daysRemainingInGrace days remaining before ₹50/day late penalty.", fontSize = 10.5.sp, color = Color(0xFFB45309))
                        }
                    }
                    Button(
                        onClick = onPayNowClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD97706), contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Pay Rent", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LeaseTenureState.DEFAULTED -> {
            Surface(
                color = Danger.copy(alpha = 0.06f),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Danger.copy(alpha = 0.3f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Error, contentDescription = null, tint = Danger, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("Payment Overdue • IMEI Block Notice", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Danger)
                            Text("Device remote network lockout scheduled. Clear dues immediately.", fontSize = 10.5.sp, color = TextDark)
                        }
                    }
                    Button(
                        onClick = onPayNowClick,
                        colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Clear Dues", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        LeaseTenureState.BUYOUT_READY -> {
            Surface(
                color = Color(0xFFF0FDF4),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Default.Celebration, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text("5-Month Lock-in Complete! 🎉", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                            Text("Buyout device permanently for ₹$buyoutPrice with 100% rent credit.", fontSize = 10.5.sp, color = TextMuted)
                        }
                    }
                    Button(
                        onClick = onBuyoutClick,
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen, contentColor = SurfaceWhite),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text("Buyout", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

/**
 * 7. REQUEST TIMEOUT STATE CARD
 * Displayed when server response exceeds 15-30s or network drops midway.
 */
@Composable
fun TimeoutStateCard(
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFFBEB),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFFDE68A)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = CircleShape,
                color = Color(0xFFFEF3C7),
                modifier = Modifier.size(44.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = Color(0xFFD97706), modifier = Modifier.size(24.dp))
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Request Timed Out",
                fontSize = 14.5.sp,
                fontWeight = FontWeight.Bold,
                color = Color(0xFF92400E)
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "The connection took too long to respond. Your funds and lease requests are safe. Tap retry to reconnect.",
                fontSize = 11.5.sp,
                color = Color(0xFFB45309),
                textAlign = TextAlign.Center,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRetry,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                modifier = Modifier.height(36.dp),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Retry Request", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 8. CAMERA PERMISSION REQUIRED CARD
 * Prompted during 28-point diagnostic box inspection or Aadhaar OCR capture.
 */
@Composable
fun CameraPermissionCard(
    onGrantPermission: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = Danger.copy(alpha = 0.08f),
                    modifier = Modifier.size(40.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.NoPhotography, contentDescription = null, tint = Danger, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text("Camera Access Required", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Needed for live phone diagnostic box scan & Aadhaar verification", fontSize = 11.sp, color = TextMuted)
                }
            }
            Button(
                onClick = onGrantPermission,
                shape = RoundedCornerShape(8.dp),
                colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                modifier = Modifier.height(32.dp)
            ) {
                Text("Grant", fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * 9. SESSION EXPIRED / UNAUTHORIZED (401) MODAL DIALOG
 */
@Composable
fun SessionExpiredDialog(
    onLoginClick: () -> Unit
) {
    Dialog(onDismissRequest = onLoginClick) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = SurfaceWhite,
            border = BorderStroke(1.dp, BorderLight),
            shadowElevation = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Surface(
                    shape = CircleShape,
                    color = Danger.copy(alpha = 0.08f),
                    modifier = Modifier.size(60.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, contentDescription = null, tint = Danger, modifier = Modifier.size(28.dp))
                    }
                }
                Spacer(modifier = Modifier.height(14.dp))
                Text("Session Expired", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    "Your secure session has expired for security reasons. Please log in again to manage your rentals and escrow wallet.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center,
                    lineHeight = 16.sp
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onLoginClick,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = NavyBlue, contentColor = SurfaceWhite),
                    modifier = Modifier.fillMaxWidth().height(44.dp)
                ) {
                    Text("Log In Again", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/**
 * 10. REAL-TIME NETWORK CONNECTIVITY BANNER
 * Seamlessly informs user of connection transitions and handles automatic recovery.
 */
@Composable
fun NetworkConnectivityBanner(
    state: com.phonerental.app.util.NetworkConnectivityState,
    onRetry: () -> Unit = {},
    onRefresh: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    var showConnectedToast by remember { mutableStateOf(false) }

    LaunchedEffect(state) {
        if (state == com.phonerental.app.util.NetworkConnectivityState.CONNECTED) {
            showConnectedToast = true
            onRefresh()
            kotlinx.coroutines.delay(3500)
            showConnectedToast = false
        }
    }

    val visible = state != com.phonerental.app.util.NetworkConnectivityState.CONNECTED || showConnectedToast

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier
    ) {
        val (bgColor, borderColor, textColor, icon, label) = when (state) {
            com.phonerental.app.util.NetworkConnectivityState.CONNECTED -> Quintuple(
                SuccessBadgeBg, Color(0xFF86EFAC), DarkGreenText, Icons.Default.CheckCircle, "Connected: Back Online • Data Refreshed"
            )
            com.phonerental.app.util.NetworkConnectivityState.DISCONNECTED -> Quintuple(
                Danger.copy(alpha = 0.08f), Danger.copy(alpha = 0.35f), Danger, Icons.Outlined.WifiOff, "Disconnected: No internet connection"
            )
            com.phonerental.app.util.NetworkConnectivityState.CONNECTING -> Quintuple(
                SoftBluePill, Color(0xFF93C5FD), BrandBlue, Icons.Outlined.Wifi, "Connecting to network..."
            )
            com.phonerental.app.util.NetworkConnectivityState.RECONNECTING -> Quintuple(
                Color(0xFFFFFBEB), Color(0xFFFDE68A), Color(0xFF92400E), Icons.Default.Refresh, "Reconnecting to server..."
            )
            com.phonerental.app.util.NetworkConnectivityState.SLOW_INTERNET -> Quintuple(
                Color(0xFFFFFBEB), Color(0xFFFCD34D), Color(0xFFB45309), Icons.Outlined.NetworkCheck, "Slow Internet: Loading may take longer"
            )
            com.phonerental.app.util.NetworkConnectivityState.NO_INTERNET_ACCESS -> Quintuple(
                Color(0xFFFFF7ED), Color(0xFFFDBA74), Color(0xFFC2410C), Icons.Outlined.SignalWifiConnectedNoInternet4, "Wi-Fi Connected without Internet Access"
            )
            com.phonerental.app.util.NetworkConnectivityState.NETWORK_ERROR -> Quintuple(
                Danger.copy(alpha = 0.08f), Danger.copy(alpha = 0.35f), Danger, Icons.Outlined.ErrorOutline, "Network Error: Request failed. Tap to retry."
            )
        }

        Surface(
            shape = RoundedCornerShape(12.dp),
            color = bgColor,
            border = BorderStroke(1.dp, borderColor),
            shadowElevation = 3.dp,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
                .clickable {
                    if (state != com.phonerental.app.util.NetworkConnectivityState.CONNECTED) onRetry()
                }
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Icon(icon, contentDescription = null, tint = textColor, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(text = label, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = textColor)
                }

                if (state != com.phonerental.app.util.NetworkConnectivityState.CONNECTED &&
                    state != com.phonerental.app.util.NetworkConnectivityState.CONNECTING) {
                    Text(
                        text = "Retry",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = textColor,
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(textColor.copy(alpha = 0.12f))
                            .padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }
        }
    }
}

private data class Quintuple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

/**
 * 11. AUTHENTICATION LIFECYCLE STATES
 * Comprehensive state handling for User Identity, Login, OTP, and Account Security.
 */
enum class AppAuthState {
    LOGGED_IN,                     // User logged in
    LOGGED_OUT,                    // User logged out
    SESSION_EXPIRED,               // Token expired (401)
    LOGIN_LOADING,                 // Submitting credentials
    LOGIN_FAILED,                  // Invalid email/password
    OTP_SENT,                      // OTP dispatched with countdown
    OTP_VERIFICATION_PENDING,      // User entering 6-digit OTP
    OTP_VERIFICATION_FAILED,       // Wrong OTP / expired
    ACCOUNT_BLOCKED,               // Suspended / blocked account
    ACCOUNT_VERIFICATION_PENDING   // Email/Phone verification pending
}

/**
 * ACCOUNT BLOCKED / SUSPENDED STATE CARD
 */
/**
 * ACCOUNT NOT FOUND / DELETED REGISTER CARD
 * Shows when a user whose account was deleted or not registered attempts to log in.
 */
@Composable
fun AccountNotFoundRegisterCard(
    emailOrPhone: String,
    onRegisterClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFFFFBEB),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, Color(0xFFFDE68A)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFFEF3C7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.PersonAdd,
                        contentDescription = null,
                        tint = Color(0xFFD97706),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        "Account Not Found",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF92400E)
                    )
                    Text(
                        "No active account for $emailOrPhone",
                        fontSize = 11.sp,
                        color = Color(0xFFB45309)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Agar aapne apna account delete kiya tha ya pehli baar visit kar rahe hain, toh kripya naya account banayein.",
                fontSize = 12.sp,
                color = Color(0xFF78350F),
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onRegisterClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFFD97706),
                    contentColor = SurfaceWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Icon(Icons.Outlined.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Register / Create New Account →", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * ACCOUNT ALREADY EXISTS LOGIN CARD
 * Shows when a user attempts to register with an email or phone number that is already registered.
 */
@Composable
fun AccountAlreadyExistsLoginCard(
    emailOrPhone: String,
    onLoginClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFEFF6FF),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.2.dp, Color(0xFFBFDBFE)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDBEAFE)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Outlined.Person,
                        contentDescription = null,
                        tint = Color(0xFF1D4ED8),
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text(
                        "Account Already Exists",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E3A8A)
                    )
                    Text(
                        "Registered: $emailOrPhone",
                        fontSize = 11.sp,
                        color = Color(0xFF2563EB)
                    )
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Is email ya mobile number se pehle se account bana hua hai. Kripya naya account banane ke bajay login karein.",
                fontSize = 12.sp,
                color = Color(0xFF1E40AF),
                lineHeight = 16.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onLoginClick,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = Color(0xFF1D4ED8),
                    contentColor = SurfaceWhite
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(42.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Sign In to Your Account →", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun AccountBlockedCard(
    reason: String = "Escrow safety policy violation or unresolved device inspection dispute.",
    onContactSupport: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Danger.copy(alpha = 0.08f),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, Danger.copy(alpha = 0.35f)),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Danger.copy(alpha = 0.15f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Outlined.Block, contentDescription = null, tint = Danger, modifier = Modifier.size(22.dp))
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Account Blocked", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Danger)
                    Text("Access restricted by Platform Admin", fontSize = 11.sp, color = TextMuted)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Reason: $reason",
                fontSize = 11.5.sp,
                color = TextDark,
                lineHeight = 15.sp
            )
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = onContactSupport,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Danger, contentColor = SurfaceWhite),
                modifier = Modifier.fillMaxWidth().height(40.dp)
            ) {
                Icon(Icons.Outlined.SupportAgent, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Appeal / Contact Admin Support", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/**
 * ACCOUNT VERIFICATION PENDING STATE CARD
 */
@Composable
fun AccountVerificationPendingCard(
    emailOrPhone: String,
    onResendVerification: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color(0xFFEFF6FF),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                Surface(
                    shape = CircleShape,
                    color = SoftBluePill,
                    modifier = Modifier.size(38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.MarkEmailUnread, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
                Column {
                    Text("Verification Pending", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    Text("Verification link sent to $emailOrPhone", fontSize = 11.sp, color = TextMuted)
                }
            }
            TextButton(onClick = onResendVerification) {
                Text("Resend", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
            }
        }
    }
}

/**
 * OTP LIFECYCLE STATE BANNER (Sent, Pending, Failed)
 */
@Composable
fun OtpStateBanner(
    state: AppAuthState,
    phone: String,
    remainingSeconds: Int,
    errorMessage: String? = null,
    onResendOtp: () -> Unit,
    modifier: Modifier = Modifier
) {
    when (state) {
        AppAuthState.OTP_SENT, AppAuthState.OTP_VERIFICATION_PENDING -> {
            Surface(
                color = SuccessBadgeBg,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFBBF7D0)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.CheckCircle, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("OTP Dispatched to +91 $phone", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                            Text("Enter 6-digit code to log in securely", fontSize = 10.5.sp, color = DarkGreenText.copy(alpha = 0.8f))
                        }
                    }

                    if (remainingSeconds > 0) {
                        Text(
                            text = "${remainingSeconds}s",
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = DarkGreenText
                        )
                    } else {
                        Text(
                            text = "Resend OTP",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandBlue,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(SoftBluePill)
                                .clickable { onResendOtp() }
                                .padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }

        AppAuthState.OTP_VERIFICATION_FAILED -> {
            Surface(
                color = Danger.copy(alpha = 0.08f),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Danger.copy(alpha = 0.3f)),
                modifier = modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Outlined.ErrorOutline, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text("Invalid or Expired OTP", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Danger)
                            Text(errorMessage ?: "The code you entered does not match. Please try again.", fontSize = 10.5.sp, color = Danger.copy(alpha = 0.85f))
                        }
                    }
                    Text(
                        text = "Resend",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = Danger,
                        modifier = Modifier
                            .clickable { onResendOtp() }
                            .padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }
        }

        else -> {}
    }
}

