package com.phonerental.app.ui.screens.dashboard

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.ContractDto
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.util.DateUtils
import com.phonerental.app.viewmodel.ContractViewModel
import com.phonerental.app.viewmodel.PaymentViewModel
import java.util.Calendar

private data class PayoutRow(
    val month: String,
    val amount: String,
    val status: String,
    val subtitle: String,
    val isPaid: Boolean
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LenderPayoutsScreen(
    onBack: () -> Unit,
    onContractClick: (String) -> Unit = {},
    onNavigate: (String) -> Unit = {},
    viewModel: ContractViewModel = hiltViewModel(),
    paymentViewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val paymentState by paymentViewModel.state.collectAsState()
    LaunchedEffect(Unit) {
        viewModel.loadContracts("lender")
        paymentViewModel.loadHistory()
    }

    val payoutRows = remember(paymentState.payments) {
        paymentState.payments
            .sortedByDescending { it.due_date }
            .take(6)
            .map { p ->
                val isPaid = p.status == "paid"
                PayoutRow(
                    month = DateUtils.toDisplay(p.due_date),
                    amount = "₹${p.amount.toInt()}",
                    status = if (isPaid) "PAID" else if (p.status == "late") "LATE" else "SCHEDULED",
                    subtitle = when {
                        isPaid -> "Paid on ${DateUtils.toDisplay(p.paid_at)}${p.gateway?.let { " via $it" } ?: ""}"
                        p.status == "late" -> "Payment overdue"
                        else -> "Clears on ${DateUtils.toDisplay(p.due_date)}"
                    },
                    isPaid = isPaid
                )
            }
    }

    // Live Calculation for Days Remaining in Current Monthly Cycle
    val now = remember { Calendar.getInstance() }
    val currentDay = now.get(Calendar.DAY_OF_MONTH)
    val maxDays = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysRemainingInMonth = maxDays - currentDay + 1

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Monthly Rent & Payouts", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Lender Earnings & Days Countdown", fontSize = 12.sp, color = TextMuted)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigate("notifications") }) {
                        Icon(Icons.Outlined.Notifications, contentDescription = "Notifications", tint = TextDark)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        bottomBar = {
            PhoneRentBottomNav(
                currentRoute = "dashboard",
                onNavigate = onNavigate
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
            // 1. Hero Monthly Rent & Remaining Days Metric Cards
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Card 1: Monthly Rent User Will Receive
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1.3f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MONTHLY RENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        val totalRent = if (state.contracts.isNotEmpty()) {
                            state.contracts.sumOf { it.monthly_rent }
                        } else {
                            0.0
                        }
                        Text("₹${totalRent.toInt()}", fontSize = 24.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        Text("Per month payout", fontSize = 11.sp, color = TextDark, fontWeight = FontWeight.SemiBold)
                        Text("10% Escrow/Ins. deducted", fontSize = 10.sp, color = SuccessGreen)
                    }
                }

                // Card 2: Days Remaining Countdown
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    shadowElevation = 2.dp,
                    modifier = Modifier.weight(1.1f)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Timer, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(16.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("DAYS REMAINING", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Text("$daysRemainingInMonth Days", fontSize = 22.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                        Text("Until next rent credit", fontSize = 11.sp, color = TextDark, fontWeight = FontWeight.SemiBold)
                        Text("Auto 1st of month", fontSize = 10.sp, color = TextMuted)
                    }
                }
            }

            // 2. Next Payout Schedule & Linked Account Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("NEXT PAYOUT SCHEDULED", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                            Text("Auto-Clearing in $daysRemainingInMonth Days", fontSize = 16.sp, fontWeight = FontWeight.Black, color = TextDark)
                        }
                        Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(12.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Auto Payout", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(modifier = Modifier.height(10.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.QrCode, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Linked Instant UPI VPA", fontSize = 11.sp, color = TextMuted)
                                Text(
                                    "Not linked yet",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextMuted
                                )
                            }
                        }

                        TextButton(onClick = { onNavigate("profile") }) {
                            Text("Manage Account", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        }
                    }
                }
            }

            // 3. Active Rented Devices Earnings & Countdown List
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Active Phone Rent Earnings", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("${state.contracts.size} Active Devices", fontSize = 12.sp, color = TextMuted)
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    if (state.contracts.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = TextMuted, modifier = Modifier.size(36.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No Active Payouts Yet", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Monthly lease earnings from the App Owner will be tracked here.", fontSize = 11.sp, color = TextMuted, textAlign = TextAlign.Center)
                        }
                    } else {
                        state.contracts.forEachIndexed { idx, c ->
                            if (idx > 0) {
                                Spacer(modifier = Modifier.height(12.dp))
                                HorizontalDivider(color = BorderLight)
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            LenderDevicePayoutCard(
                                contractId = c.id,
                                phoneTitle = "${c.brand ?: "Phone"} ${c.model ?: ""}",
                                monthlyRent = c.monthly_rent,
                                netPayout = c.monthly_rent * 0.90,
                                daysRemaining = daysRemainingInMonth,
                                lockInDate = c.lock_in_end_date,
                                parcelTag = "PR-PKT-${c.id.takeLast(6).uppercase()}",
                                onClick = { onContractClick(c.id) }
                            )
                        }
                    }
                }
            }

            // 4. Monthly Payout History & Ledger
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text("Monthly Rent Payout History", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(12.dp))

                    if (paymentState.loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            color = NavyBlue,
                            strokeWidth = 2.dp
                        )
                    } else if (payoutRows.isEmpty()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = TextMuted, modifier = Modifier.size(32.dp))
                            Spacer(modifier = Modifier.height(8.dp))
                            Text("No payouts yet", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text(
                                "Payout entries appear here once a lease starts.",
                                fontSize = 11.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        payoutRows.forEachIndexed { idx, row ->
                            if (idx > 0) {
                                Spacer(modifier = Modifier.height(10.dp))
                                HorizontalDivider(color = BorderLight)
                                Spacer(modifier = Modifier.height(10.dp))
                            }
                            PayoutHistoryRow(
                                month = row.month,
                                amount = row.amount,
                                status = row.status,
                                subtitle = row.subtitle,
                                isPaid = row.isPaid
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LenderDevicePayoutCard(
    contractId: String,
    phoneTitle: String,
    monthlyRent: Double,
    netPayout: Double,
    daysRemaining: Int,
    lockInDate: String,
    parcelTag: String,
    onClick: () -> Unit
) {
    val lockInElapsed = DateUtils.monthsBetween(lockInDate) <= 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(phoneTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Text("Tag: $parcelTag", fontSize = 11.sp, color = TextMuted)
            }
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = if (lockInElapsed) SuccessBadgeBg else AlertLight
            ) {
                Text(
                    if (lockInElapsed) "RECALL ELIGIBLE" else "LOCK-IN ACTIVE",
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (lockInElapsed) DarkGreenText else AlertDark,
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Payout Amount & Countdown Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(LightBg, RoundedCornerShape(12.dp))
                .padding(12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("YOUR MONTHLY RENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Text("₹${netPayout.toInt()} / month", fontSize = 17.sp, fontWeight = FontWeight.Black, color = NavyBlue)
            }

            Column(horizontalAlignment = Alignment.End) {
                Text("NEXT PAYOUT COUNTDOWN", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Timer, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("$daysRemaining Days Left", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Lock-in Ends: ${DateUtils.toDisplay(lockInDate)}", fontSize = 11.sp, color = TextMuted)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("View Details", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Spacer(modifier = Modifier.width(2.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(12.dp))
            }
        }
    }
}

@Composable
private fun PayoutHistoryRow(
    month: String,
    amount: String,
    status: String,
    subtitle: String,
    isPaid: Boolean
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(month, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.width(6.dp))
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = if (isPaid) SuccessBadgeBg else SoftBluePill
                ) {
                    Text(
                        status,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isPaid) DarkGreenText else SoftBlueText,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(subtitle, fontSize = 11.sp, color = TextMuted)
        }

        Text(amount, fontSize = 16.sp, fontWeight = FontWeight.Black, color = if (isPaid) SuccessGreen else NavyBlue)
    }
}
