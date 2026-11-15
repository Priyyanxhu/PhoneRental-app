package com.phonerental.app.ui.screens.contract

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
                    Text("My Rental & Lease Cart", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("In-progress applications & pending doorstep deliveries", fontSize = 11.5.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                    Text("Cart Hub", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandBlue, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ErrorBanner(state.error)

            LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                // 1. IN-PROGRESS / DRAFT APPLICATION CARD (Aadha Jawab Diya Hai)
                item {
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, Color(0xFFF97316).copy(alpha = 0.4f)),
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
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFFFFEDD5)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.EditNote, contentDescription = null, tint = Color(0xFFC2410C), modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("Galaxy S25+ • 256 GB", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                        Text("Lease Application • In-Progress", fontSize = 11.sp, color = TextMuted)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(20.dp), color = Color(0xFFFFEDD5)) {
                                    Text("Step 2 of 3", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC2410C), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Text("Aapne is device ke kucchh MCQ questions ke jawab de diye hain. Click below to continue from Step 2.", fontSize = 11.5.sp, color = Color(0xFF475569))

                            Spacer(modifier = Modifier.height(10.dp))
                            LinearProgressIndicator(
                                progress = { 0.66f },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp)),
                                color = Color(0xFFF97316),
                                trackColor = BorderLight
                            )

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onNavigate("listing_detail/demo-s25plus") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEA580C)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Continue Application from Step 2", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 2. PENDING DOORSTEP DELIVERY / PICKUP CARD (Jawab de diye par Delivery pending hai)
                item {
                    Surface(
                        color = SurfaceWhite,
                        shape = RoundedCornerShape(18.dp),
                        border = BorderStroke(1.5.dp, SuccessGreen.copy(alpha = 0.5f)),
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
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(SuccessBadgeBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(20.dp))
                                    }
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column {
                                        Text("iPhone 16 Pro Max • 256 GB", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                        Text("All 14 MCQ Checks Passed • Invoice Verified", fontSize = 11.sp, color = DarkGreenText, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                Surface(shape = RoundedCornerShape(20.dp), color = SuccessBadgeBg) {
                                    Text("🚚 Pickup Pending", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                                }
                            }

                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = LightBg,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text("Agent Assigned • Scheduled Pickup within 24 Hours", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                                    Spacer(modifier = Modifier.height(2.dp))
                                    Text("Guaranteed ₹2,350/mo lease rent will be credited directly to your bank account upon physical handoff.", fontSize = 11.sp, color = Color(0xFF64748B))
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))
                            Button(
                                onClick = { onContractClick("contract-demo-1") },
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Track Live Pickup & Agent Status", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }
                }

                // 3. ACTIVE LEASED PHONES & EARNINGS LEDGER
                if (state.contracts.isNotEmpty()) {
                    item {
                        Text("Active Leased Phones (${state.contracts.size})", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark, modifier = Modifier.padding(top = 4.dp))
                    }
                    items(state.contracts) { c ->
                        ActiveLeaseCard(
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

// Active Leased Phone Card showing Rent Credits & 5-Month Tenure Progress
@Composable
private fun ActiveLeaseCard(
    contract: ContractDto,
    daysRemaining: Int,
    onClick: () -> Unit
) {
    val elapsedMonths = remember(contract) {
        DateUtils.monthsBetween(contract.start_date).coerceAtLeast(1)
    }
    val totalMonths = 5
    val rentEarnedSoFar = (contract.monthly_rent * elapsedMonths).toInt()
    val progressFraction = (elapsedMonths / totalMonths.toFloat()).coerceIn(0.2f, 1.0f)

    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("${contract.brand ?: "Smartphone"} ${contract.model ?: ""}", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("Month $elapsedMonths of 5 • Rent: ₹${contract.monthly_rent.toInt()}/mo", fontSize = 11.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(16.dp), color = SuccessBadgeBg) {
                    Text("Active Lease", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = DarkGreenText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            LinearProgressIndicator(
                progress = { progressFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(5.dp)
                    .clip(RoundedCornerShape(3.dp)),
                color = BrandBlue,
                trackColor = BorderLight
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Received: ₹$rentEarnedSoFar", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = DarkGreenText)
                Text("Next Credit: 1st ($daysRemaining days)", fontSize = 11.sp, color = TextMuted)
            }
        }
    }
}
