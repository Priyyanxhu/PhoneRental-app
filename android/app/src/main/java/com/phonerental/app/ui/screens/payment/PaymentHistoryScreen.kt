package com.phonerental.app.ui.screens.payment

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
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
import com.phonerental.app.ui.components.*
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.PaymentViewModel
import java.util.Calendar

data class LeasedDeviceDetailModel(
    val id: String,
    val brand: String,
    val model: String,
    val specs: String,
    val imei: String,
    val monthlyRent: Double,
    val startDate: String,
    val lockInEndDate: String,
    val elapsedMonths: Int,
    val totalMonths: Int = 5,
    val isCurrentMonthPaid: Boolean = true,
    val currentMonthPaidDate: String = "1st Nov 2026",
    val utrNumber: String = "NPCI892109823",
    val bankAccount: String = "user@okhdfcbank"
)

@Composable
fun PaymentHistoryScreen(
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: PaymentViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadHistory() }

    val now = remember { Calendar.getInstance() }
    val currentDay = now.get(Calendar.DAY_OF_MONTH)
    val maxDays = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysRemainingInMonth = maxDays - currentDay + 1

    // Sample/Real Leased Devices List
    val leasedDevices = remember {
        listOf(
            LeasedDeviceDetailModel(
                id = "PR-88219",
                brand = "Google",
                model = "Pixel 8 Pro",
                specs = "Obsidian • 128 GB • Physical SIM + eSIM",
                imei = "4092",
                monthlyRent = 2350.0,
                startDate = "2026-09-15",
                lockInEndDate = "2027-02-15",
                elapsedMonths = 2,
                totalMonths = 5,
                isCurrentMonthPaid = true,
                currentMonthPaidDate = "1st Nov 2026"
            ),
            LeasedDeviceDetailModel(
                id = "PR-77341",
                brand = "Samsung",
                model = "Galaxy S25+",
                specs = "Navy Blue • 256 GB • 12 GB RAM",
                imei = "9182",
                monthlyRent = 1950.0,
                startDate = "2026-10-01",
                lockInEndDate = "2027-03-01",
                elapsedMonths = 1,
                totalMonths = 5,
                isCurrentMonthPaid = true,
                currentMonthPaidDate = "1st Nov 2026"
            )
        )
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
            // Header Title & Subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Leased Devices", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Track 5-month tenure, monthly rent, and payment status", fontSize = 11.5.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                    Text("${leasedDevices.size} Active", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // TOP SUMMARY LEDGER CARDS (Total Monthly Income & Remaining Rent Balance)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                val monthlyTotalIncome = leasedDevices.sumOf { it.monthlyRent }
                val totalReceived = leasedDevices.sumOf { it.monthlyRent * it.elapsedMonths }
                val totalRemainingBalance = leasedDevices.sumOf { it.monthlyRent * (it.totalMonths - it.elapsedMonths) }

                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1.2f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("MONTHLY INCOME", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("₹${monthlyTotalIncome.toInt()} / mo", fontSize = 19.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                        Text("₹${totalReceived.toInt()} total received", fontSize = 10.5.sp, color = TextDark, fontWeight = FontWeight.SemiBold)
                    }
                }

                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(24.dp)
                                    .clip(CircleShape)
                                    .background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.HourglassTop, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("REMAINING RENT", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("₹${totalRemainingBalance.toInt()}", fontSize = 19.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                        Text("5-Mo balance left", fontSize = 10.5.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ErrorBanner(state.error)

            if (leasedDevices.isEmpty()) {
                // Empty State View
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = SurfaceWhite,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .clip(CircleShape)
                                .background(SoftBluePill),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Smartphone,
                                contentDescription = null,
                                tint = BrandBlue,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "No Active Leased Devices",
                            fontSize = 17.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "When you give your smartphone on a 5-month lease, your device details, monthly payouts, and remaining tenure will appear here.",
                            fontSize = 12.sp,
                            color = TextMuted,
                            textAlign = TextAlign.Center,
                            lineHeight = 16.sp
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        PrimaryNavyButton(
                            text = "List Phone on Lease",
                            onClick = { onNavigate("create_listing") },
                            modifier = Modifier.fillMaxWidth(0.8f)
                        )
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    items(leasedDevices, key = { it.id }) { device ->
                        LeasedDeviceDetailCard(
                            device = device,
                            daysRemaining = daysRemainingInMonth,
                            onClick = { onNavigate("contract_detail/${device.id}") }
                        )
                    }
                }
            }
        }
    }
}

// Custom Leased Device Card displaying: Specs, Tenure Elapsed, Monthly Rent, Current Month Payment Status, and Remaining Balance
@Composable
private fun LeasedDeviceDetailCard(
    device: LeasedDeviceDetailModel,
    daysRemaining: Int,
    onClick: () -> Unit
) {
    val remainingMonths = device.totalMonths - device.elapsedMonths
    val earnedRent = (device.monthlyRent * device.elapsedMonths).toInt()
    val remainingBalance = (device.monthlyRent * remainingMonths).toInt()
    val progressFraction = (device.elapsedMonths / device.totalMonths.toFloat()).coerceIn(0.2f, 1.0f)

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, BorderLight),
        shadowElevation = 2.dp,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            // Top Row: Device Name & Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(22.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text("${device.brand} ${device.model}", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text(device.specs, fontSize = 11.sp, color = TextMuted)
                        Text("IMEI: **** ${device.imei} • Contract #${device.id}", fontSize = 10.5.sp, fontWeight = FontWeight.SemiBold, color = BrandBlue)
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                    Text("5-Mo Lease Active", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // 1. LEASE TENURE & TIME REMAINING (Kitne Time Ke Liye Diya & Kitna Time Baki Hai)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Tenure: Month ${device.elapsedMonths} of ${device.totalMonths} Completed",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "$remainingMonths Months (${remainingMonths * 30} Days) Remaining",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandBlue
                )
            }
            Spacer(modifier = Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(7.dp)
                    .clip(RoundedCornerShape(4.dp)),
                color = BrandBlue,
                trackColor = BorderLight
            )

            Spacer(modifier = Modifier.height(12.dp))

            // 2. CURRENT MONTH RENT PAYMENT STATUS (Kya Is Month Rent Mil Gaya)
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (device.isCurrentMonthPaid) SuccessBadgeBg else Color(0xFFFFF7ED),
                border = BorderStroke(1.dp, if (device.isCurrentMonthPaid) SuccessGreen.copy(alpha = 0.4f) else Color(0xFFF97316).copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            if (device.isCurrentMonthPaid) Icons.Outlined.CheckCircle else Icons.Outlined.HourglassEmpty,
                            contentDescription = null,
                            tint = if (device.isCurrentMonthPaid) DarkGreenText else Color(0xFFC2410C),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = if (device.isCurrentMonthPaid) "THIS MONTH RENT: PAID & CREDITED" else "THIS MONTH RENT: PENDING",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (device.isCurrentMonthPaid) DarkGreenText else Color(0xFFC2410C)
                            )
                            Text(
                                text = if (device.isCurrentMonthPaid) "Credited on ${device.currentMonthPaidDate} • UTR #${device.utrNumber}" else "Next Credit: 1st of Month ($daysRemaining Days)",
                                fontSize = 11.sp,
                                color = TextDark,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Text(
                        text = "₹${device.monthlyRent.toInt()}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = if (device.isCurrentMonthPaid) DarkGreenText else Color(0xFFC2410C)
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. MONTHLY RENT, RECEIVED SO FAR & REMAINING BALANCE (Kitna Bakaya Hai)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Monthly Rent Rate
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("MONTHLY RENT", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("₹${device.monthlyRent.toInt()} / mo", fontSize = 14.5.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        Text("Guaranteed Rent", fontSize = 9.5.sp, color = TextMuted)
                    }
                }

                // Total Received So Far
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SuccessBadgeBg,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("TOTAL RECEIVED", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("₹$earnedRent", fontSize = 14.5.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                        Text("${device.elapsedMonths} months credited", fontSize = 9.5.sp, color = TextDark)
                    }
                }

                // Remaining Balance (Kitna Bakaya Hai)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = SoftBluePill,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(8.dp)) {
                        Text("REMAINING BAL.", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("₹$remainingBalance", fontSize = 14.5.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                        Text("$remainingMonths months left", fontSize = 9.5.sp, color = TextDark)
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Transferred to ${device.bankAccount}", fontSize = 10.5.sp, color = TextMuted)
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("View Agreement & Receipts", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
