package com.phonerental.app.ui.screens.contract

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
import java.util.Calendar

@Composable
fun MyContractsScreen(
    onContractClick: (String) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ContractViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadContracts("lender") }

    // Calculation for Days Remaining until next 1st of Month payout credit
    val now = remember { Calendar.getInstance() }
    val currentDay = now.get(Calendar.DAY_OF_MONTH)
    val maxDays = now.getActualMaximum(Calendar.DAY_OF_MONTH)
    val daysRemainingInMonth = maxDays - currentDay + 1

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
                currentRoute = "my_contracts",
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
                    Text("Leased Phones & Rent Earnings", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Track rent received, months elapsed, and next payout date", fontSize = 11.5.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SuccessBadgeBg) {
                    Text("5-Month Lease", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 1. TOP SUMMARY METRIC CARDS (Total Rent Received & Active Leased Phones)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Total Rent Received Card
                val totalRentReceived = remember(state.contracts) {
                    state.contracts.sumOf { c ->
                        val monthsElapsed = DateUtils.monthsBetween(c.start_date).coerceAtLeast(1)
                        c.monthly_rent * monthsElapsed
                    }
                }

                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1.3f)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(SuccessBadgeBg),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("TOTAL RENT RECEIVED", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("₹${totalRentReceived.toInt()}", fontSize = 22.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                        Text("Transferred to bank account", fontSize = 10.5.sp, color = TextDark, fontWeight = FontWeight.SemiBold)
                    }
                }

                // Active Leased Phones Card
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
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(SoftBluePill),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = SoftBlueText, modifier = Modifier.size(15.dp))
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("LEASED PHONES", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("${state.contracts.size} Active", fontSize = 20.sp, fontWeight = FontWeight.Black, color = BrandBlue)
                        Text("Guaranteed 5-Mo Lease", fontSize = 10.5.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ErrorBanner(state.error)

            when {
                state.loading && state.contracts.isEmpty() -> LoadingBox()
                state.contracts.isEmpty() -> {
                    // Empty State View when no phones are given on lease yet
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
                                    Icons.Outlined.AccountBalanceWallet,
                                    contentDescription = null,
                                    tint = BrandBlue,
                                    modifier = Modifier.size(28.dp)
                                )
                            }
                            Spacer(modifier = Modifier.height(12.dp))
                            Text(
                                "No Phones Leased Yet",
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "Give your idle smartphone on a 5-month lease to start receiving guaranteed monthly rent payouts from the App Owner.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center,
                                lineHeight = 16.sp
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            PrimaryNavyButton(
                                text = "List Your Phone on Lease",
                                onClick = { onNavigate("create_listing") },
                                modifier = Modifier.fillMaxWidth(0.8f)
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        items(state.contracts) { c ->
                            LeasedPhoneTrackerCard(
                                contract = c,
                                daysRemaining = daysRemainingInMonth,
                                onClick = { onContractClick(c.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

// Custom Leased Phone Tracker Card showing: Months Elapsed, Total Rent Received, and Next Payout Date
@Composable
private fun LeasedPhoneTrackerCard(
    contract: ContractDto,
    daysRemaining: Int,
    onClick: () -> Unit
) {
    val elapsedMonths = remember(contract) {
        DateUtils.monthsBetween(contract.start_date).coerceAtLeast(1)
    }
    val totalMonths = 5
    val remainingMonths = (totalMonths - elapsedMonths).coerceAtLeast(0)
    val rentEarnedSoFar = (contract.monthly_rent * elapsedMonths).toInt()
    val remainingRentBalance = (contract.monthly_rent * remainingMonths).toInt()
    val progressFraction = (elapsedMonths / totalMonths.toFloat()).coerceIn(0.2f, 1.0f)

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
            // Top Row: Phone Name & Status Badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(SoftBluePill),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${contract.brand ?: "Smartphone"} ${contract.model ?: ""}",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = "IMEI: ${contract.id.takeLast(4)} • Lease ID: ${contract.id.take(8)}",
                            fontSize = 11.sp,
                            color = TextMuted
                        )
                    }
                }
                Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                    Text(
                        text = "Active Lease",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkGreenText,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(12.dp))

            // 1. Months Elapsed & 5-Month Lease Progress Bar (Kitne Months Ho Gaye)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Month $elapsedMonths of 5 Completed",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Text(
                    text = "$remainingMonths Months Remaining",
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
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

            // 2. Rent Received vs Remaining Balance (Kitna Rent Mil Chuka Hai)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Rent Received Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = SuccessBadgeBg,
                    border = BorderStroke(1.dp, SuccessGreen.copy(alpha = 0.3f)),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("RENT RECEIVED SO FAR", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("₹$rentEarnedSoFar", fontSize = 16.sp, fontWeight = FontWeight.Black, color = DarkGreenText)
                        Text("$elapsedMonths months credited", fontSize = 9.5.sp, color = TextDark)
                    }
                }

                // Monthly Rent Rate Card
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = LightBg,
                    border = BorderStroke(1.dp, BorderLight),
                    modifier = Modifier.weight(1f)
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text("MONTHLY LEASE RENT", fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = TextMuted)
                        Spacer(modifier = Modifier.height(2.dp))
                        Text("₹${contract.monthly_rent.toInt()} / mo", fontSize = 16.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        Text("₹$remainingRentBalance remaining", fontSize = 9.5.sp, color = TextMuted)
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // 3. Next Payout Schedule & Days Countdown
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = SoftBluePill,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Timer, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Next Rent Credit: 1st of Month ($daysRemaining Days)", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                    Text("Bank Transferred", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Action Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("View Full Contract & Payout History", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                Spacer(modifier = Modifier.width(4.dp))
                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
            }
        }
    }
}
