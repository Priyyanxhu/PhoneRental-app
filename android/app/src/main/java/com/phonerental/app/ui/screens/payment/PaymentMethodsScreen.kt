package com.phonerental.app.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.QrCode
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.VerifyUpiResponse
import com.phonerental.app.ui.components.DetailTopBar
import com.phonerental.app.ui.components.PrimaryNavyButton
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ProfileViewModel

@Composable
fun PaymentMethodsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    LaunchedEffect(Unit) { viewModel.load() }

    val user by viewModel.user.collectAsState()

    var upiInput by remember(user) { mutableStateOf(user?.upi_id.orEmpty()) }
    var verificationResult by remember { mutableStateOf<VerifyUpiResponse?>(null) }
    var isVerifying by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }
    var saveFeedback by remember { mutableStateOf<String?>(null) }

    Scaffold(
        topBar = {
            DetailTopBar(
                title = "Payment Methods & UPI IDs",
                onBack = onBack
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Header Text
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    "Primary UPI Payout Account",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    "Monthly lease rent payouts from App Owner are credited directly to your linked primary UPI ID.",
                    fontSize = 12.sp,
                    color = TextMuted,
                    lineHeight = 16.sp
                )
            }

            // CARD 1: ACTIVE LINKED UPI ID DISPLAY
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0xFFF1F5F9)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.QrCode,
                                    contentDescription = null,
                                    tint = Color(0xFF0F172A),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    "Linked Primary UPI VPA",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = TextMuted
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    user?.upi_id?.ifBlank { "No UPI ID linked yet" } ?: "No UPI ID linked yet",
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A)
                                )
                            }
                        }

                        if (!user?.upi_id.isNullOrBlank()) {
                            Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFF1F5F9)) {
                                Text(
                                    "✓ Active NPCI",
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                    }
                }
            }

            // CARD 2: EDIT & VERIFY UPI ID FORM
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        "Update & Verify UPI ID",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Text(
                        "Enter your valid UPI VPA ID (Google Pay, PhonePe, Paytm, BHIM, HDFC, SBI, ICICI) to receive monthly rent payouts.",
                        fontSize = 11.5.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Text(
                        "UPI VPA ID",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = Color(0xFF64748B)
                    )

                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = {
                            upiInput = it.lowercase().trim()
                            verificationResult = null
                        },
                        placeholder = { Text("e.g. user@okhdfcbank, mobile@ybl") },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    // Verification Feedback Callout
                    verificationResult?.let { res ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = if (res.valid) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, if (res.valid) Color(0xFFA7F3D0) else Color(0xFFFCA5A5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (res.valid) Icons.Outlined.VerifiedUser else Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    tint = if (res.valid) Color(0xFF059669) else Color(0xFFDC2626),
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Column {
                                    Text(
                                        if (res.valid) "NPCI Valid VPA" else "Invalid UPI ID",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (res.valid) Color(0xFF047857) else Color(0xFF991B1B)
                                    )
                                    Text(
                                        if (res.valid) "Registered to: ${res.customer_name ?: user?.full_name ?: "Customer"}" else (res.error ?: "Please enter a valid UPI VPA ID"),
                                        fontSize = 11.sp,
                                        color = if (res.valid) Color(0xFF065F46) else Color(0xFFB91C1C)
                                    )
                                }
                            }
                        }
                    }

                    // Save Feedback Toast Banner
                    saveFeedback?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = SuccessBadgeBg,
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                msg,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(4.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                if (upiInput.isNotBlank()) {
                                    isVerifying = true
                                    viewModel.verifyUpi(upiInput) { res ->
                                        isVerifying = false
                                        verificationResult = res
                                    }
                                }
                            },
                            enabled = upiInput.isNotBlank() && !isVerifying,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                        ) {
                            if (isVerifying) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("Verify UPI ID", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }

                        PrimaryNavyButton(
                            text = "Save",
                            loading = isSaving,
                            modifier = Modifier.weight(1.2f),
                            onClick = {
                                if (upiInput.isNotBlank()) {
                                    isSaving = true
                                    viewModel.updatePayoutAccount(
                                        upiId = upiInput,
                                        bankName = null,
                                        bankNo = null,
                                        ifsc = null,
                                        holderName = user?.full_name,
                                        onSuccess = { msg ->
                                            isSaving = false
                                            saveFeedback = "Primary UPI ID linked & saved successfully!"
                                            viewModel.load()
                                        },
                                        onError = { err ->
                                            isSaving = false
                                            saveFeedback = err
                                        }
                                    )
                                }
                            }
                        )
                    }
                }
            }
        }
    }
}
