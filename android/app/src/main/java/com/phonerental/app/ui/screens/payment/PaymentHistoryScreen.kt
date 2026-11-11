package com.phonerental.app.ui.screens.payment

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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.PaymentDto
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.viewmodel.PaymentViewModel

@Composable
fun PaymentHistoryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadHistory() }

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

            when {
                state.loading && state.payments.isEmpty() -> LoadingBox()
                state.payments.isEmpty() -> {
                    // Demo payments from Image 5
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        item {
                            PaymentCardLight(
                                title = "Month 1 Rent + Security Deposit",
                                subtitle = "₹2,450 rent + ₹5,000 refundable escrow deposit",
                                amount = 7450.0,
                                dueDate = "Oct 15, 2026",
                                status = "paid",
                                lateFee = 0.0,
                                docLabel = "Tax Invoice (PDF)"
                            )
                        }
                        item {
                            PaymentCardLight(
                                title = "Mandatory Inspection & Courier Fee",
                                subtitle = "Hardware diagnostic scan & insured logistics",
                                amount = 250.0,
                                dueDate = "Oct 12, 2026",
                                status = "paid",
                                lateFee = 0.0,
                                docLabel = "Receipt"
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        items(state.payments) { p ->
                            PaymentCardLight(
                                title = "Monthly Rent Installment",
                                subtitle = "Contract payment held in escrow",
                                amount = p.amount,
                                dueDate = DateUtils.toDisplay(p.due_date),
                                status = p.status,
                                lateFee = p.late_fee,
                                docLabel = "Invoice"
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
    docLabel: String
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderLight),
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
