package com.phonerental.app.ui.screens.payment

import android.app.Activity
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.PaymentDto
import com.phonerental.app.data.remote.dto.isRentPayable
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.util.RazorpayHelper
import com.phonerental.app.viewmodel.PaymentViewModel

@Composable
fun PaymentHistoryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var feedback by remember { mutableStateOf<String?>(null) }
    var payError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) { viewModel.loadHistory() }

    val startPayment: (PaymentDto) -> Unit = { payment ->
        payError = null
        feedback = null
        viewModel.initiate(
            contractId = payment.contract_id,
            amount = payment.amount + payment.late_fee,
            transactionId = payment.id
        ) { orderId, key, amountPaise ->
            val activity = context as? Activity
            if (activity == null) {
                payError = "Unable to open checkout from current context."
            } else {
                RazorpayHelper.openCheckout(
                    activity = activity,
                    key = key,
                    orderId = orderId,
                    amountPaise = amountPaise,
                    onSuccess = { paymentId, signature ->
                        if (signature.isBlank()) {
                            payError = "Payment completed at Razorpay, but the signature was missing. It will be confirmed automatically."
                            viewModel.loadHistory()
                        } else {
                            viewModel.verify(orderId, paymentId, signature) { result ->
                                if (result.success) {
                                    feedback = "Rent payment successful."
                                    viewModel.loadHistory()
                                } else {
                                    payError = result.error ?: "Payment verification failed."
                                }
                            }
                        }
                    },
                    onError = { message -> payError = message }
                )
            }
        }
    }

    Scaffold(
        topBar = {
            PhoneRentTopBar(
                location = "Mumbai, IN",
                onNotificationClick = { onNavigate("notifications") },
                onProfileClick = { onNavigate("profile") }
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "payments",
                onNavigate = { route ->
                    when (route) {
                        "browse" -> onBack()
                        else -> onNavigate(route)
                    }
                }
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Payment Center", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Escrow Ledger & Invoices", fontSize = 12.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                    Text("Razorpay / UPI", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ErrorBanner(payError ?: state.error) {
                payError = null
                viewModel.clearError()
            }
            InfoBanner(feedback, color = SuccessGreen)
            if (payError != null || state.error != null || feedback != null) {
                Spacer(modifier = Modifier.height(8.dp))
            }

            when {
                state.loading && state.payments.isEmpty() -> LoadingBox()
                state.payments.isEmpty() -> {
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.Receipt, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(10.dp))
                            Text("No payments yet", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(
                                "Monthly rent installments will appear here once a rental contract is active.",
                                fontSize = 12.sp,
                                color = TextMuted
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.payments, key = { it.id }) { payment ->
                            PaymentCardLight(
                                title = if (payment.isRentPayable()) "Monthly Rent Installment" else "Monthly Rent Paid",
                                subtitle = buildString {
                                    append("Contract ${payment.contract_id.take(8).uppercase()}")
                                    if (payment.late_fee > 0) append(" • Late fee ₹${payment.late_fee.toInt()}")
                                },
                                amount = payment.amount + payment.late_fee,
                                dueDate = if (payment.paid_at != null) {
                                    "Paid ${DateUtils.toDisplay(payment.paid_at)}"
                                } else {
                                    "Due ${DateUtils.toDisplay(payment.due_date)}"
                                },
                                status = payment.status,
                                lateFee = payment.late_fee,
                                docLabel = if (payment.isRentPayable()) "Pay now" else "Receipt",
                                isPayable = payment.isRentPayable(),
                                paying = state.loading || state.verifying,
                                onPay = { startPayment(payment) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PaymentCardLight(
    title: String,
    subtitle: String,
    amount: Double,
    dueDate: String,
    status: String,
    lateFee: Double,
    docLabel: String,
    isPayable: Boolean,
    paying: Boolean,
    onPay: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isPayable) AlertLight else BorderLight),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(subtitle, fontSize = 11.sp, color = TextMuted)
                }
                Text("₹${amount.toInt()}", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    StatusChip(status)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(dueDate, fontSize = 11.sp, color = TextMuted)
                }

                if (isPayable) {
                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = BrandBlue,
                        modifier = Modifier.clickable(enabled = !paying, onClick = onPay)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            if (paying) {
                                CircularProgressIndicator(
                                    color = SurfaceWhite,
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(12.dp)
                                )
                            } else {
                                Icon(Icons.Outlined.Payment, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(docLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SurfaceWhite)
                            }
                        }
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.clickable { }
                    ) {
                        Text(docLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                        Spacer(modifier = Modifier.width(2.dp))
                        Icon(Icons.Outlined.FileDownload, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }
    }
}
