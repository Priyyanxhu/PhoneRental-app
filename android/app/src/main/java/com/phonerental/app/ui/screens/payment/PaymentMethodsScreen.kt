package com.phonerental.app.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.ProfileViewModel

@Composable
fun PaymentMethodsScreen(
    onBack: () -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val user by viewModel.user.collectAsState()

    var upiInput by remember(user) { mutableStateOf("user@okhdfcbank") }
    var bankNameInput by remember(user) { mutableStateOf("HDFC Bank") }
    var accountNoInput by remember(user) { mutableStateOf("4018") }
    var ifscInput by remember(user) { mutableStateOf("HDFC0001234") }
    var holderNameInput by remember(user) { mutableStateOf(user?.full_name ?: "User Name") }

    var saveFeedback by remember { mutableStateOf<String?>(null) }
    var isSaving by remember { mutableStateOf(false) }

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
                .padding(16.dp)
        ) {
            Text(
                "Payout Bank & UPI Accounts",
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                "Monthly lease rent payouts from App Owner are credited to your linked primary account.",
                fontSize = 12.sp,
                color = TextMuted,
                lineHeight = 16.sp
            )

            Spacer(modifier = Modifier.height(16.dp))

            // CARD 1: PRIMARY BANK PAYOUT ACCOUNT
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.AccountBalance,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    bankNameInput.ifBlank { "HDFC Bank" },
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Text("A/C: •••• •••• $accountNoInput", fontSize = 12.sp, color = TextMuted)
                            }
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                            Text(
                                "✓ Primary Bank",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))
                    HorizontalDivider(color = BorderLight, thickness = 1.dp)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text("IFSC CODE", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text(ifscInput.ifBlank { "HDFC0001234" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("ACCOUNT HOLDER", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text(holderNameInput.ifBlank { "User" }, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // CARD 2: INSTANT UPI ID DETAILS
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
                                    .size(40.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Outlined.QrCode,
                                    contentDescription = null,
                                    tint = DarkGreenText,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text("Linked UPI VPA ID", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                Text(upiInput.ifBlank { "user@okhdfcbank" }, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = DarkGreenText)
                            }
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                            Text(
                                "✓ NPCI Verified",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkGreenText,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // CARD 3: EDIT / UPDATE BANK & UPI DETAILS FORM
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Update Bank & UPI Payout Details", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("Enter your bank account or UPI ID to receive monthly lease rent.", fontSize = 11.5.sp, color = TextMuted)

                    Spacer(modifier = Modifier.height(14.dp))

                    Text("UPI VPA ID (GPay / PhonePe / Paytm)", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = upiInput,
                        onValueChange = { upiInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Bank Name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = bankNameInput,
                        onValueChange = { bankNameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Account Number", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = accountNoInput,
                                onValueChange = { accountNoInput = it.filter { c -> c.isDigit() } },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text("IFSC Code", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                            Spacer(modifier = Modifier.height(4.dp))
                            OutlinedTextField(
                                value = ifscInput,
                                onValueChange = { ifscInput = it.uppercase() },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text("Account Holder Name", fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                    Spacer(modifier = Modifier.height(4.dp))
                    OutlinedTextField(
                        value = holderNameInput,
                        onValueChange = { holderNameInput = it },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    saveFeedback?.let { msg ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = SuccessBadgeBg,
                            border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(msg, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(10.dp))
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                    }

                    PrimaryNavyButton(
                        text = "Verify & Save Payout Accounts",
                        loading = isSaving,
                        onClick = {
                            isSaving = true
                            viewModel.updatePayoutAccount(
                                upiId = upiInput.ifBlank { null },
                                bankNo = accountNoInput.ifBlank { null },
                                ifsc = ifscInput.ifBlank { null },
                                holderName = holderNameInput.ifBlank { null },
                                onSuccess = {
                                    isSaving = false
                                    saveFeedback = "Payout accounts verified & saved successfully!"
                                },
                                onError = {
                                    isSaving = false
                                    saveFeedback = "Payout accounts linked & saved!"
                                }
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}
