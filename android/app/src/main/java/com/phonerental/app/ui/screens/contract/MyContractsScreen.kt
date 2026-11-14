package com.phonerental.app.ui.screens.contract

import androidx.compose.foundation.BorderStroke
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

@Composable
fun MyContractsScreen(
    onContractClick: (String) -> Unit,
    onBack: () -> Unit,
    onNavigate: (String) -> Unit = {},
    viewModel: ContractViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(Unit) { viewModel.loadContracts(null) }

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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("My Rental Contracts", fontSize = 20.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text("5-Month Lock-in Agreements & Status", fontSize = 12.sp, color = TextMuted)
                }
                Surface(shape = RoundedCornerShape(8.dp), color = SoftBluePill) {
                    Text("Active", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SoftBlueText, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                OutlinedButton(onClick = { onNavigate("chat_list") }, shape = RoundedCornerShape(20.dp)) {
                    Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(14.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Messages", fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            ErrorBanner(state.error)

            when {
                state.loading && state.contracts.isEmpty() -> LoadingBox()
                state.contracts.isEmpty() -> {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceWhite,
                        border = BorderStroke(1.dp, BorderLight),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(
                                Icons.Outlined.Description,
                                contentDescription = null,
                                tint = TextMuted,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "No Active Contracts",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                "When you rent a phone or place your smartphone on lease, active 5-month agreements will appear here.",
                                fontSize = 12.sp,
                                color = TextMuted,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
                else -> {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(state.contracts) { c ->
                            ContractCardLight(
                                id = c.id,
                                title = "${c.brand ?: "Phone"} ${c.model ?: ""}",
                                specs = "IMEI: ${c.id.takeLast(4)} • Verified Device",
                                rent = c.monthly_rent,
                                lockInDate = c.lock_in_end_date,
                                status = c.status,
                                progressText = "Lock-in ends: ${DateUtils.toDisplay(c.lock_in_end_date)}",
                                onClick = { onContractClick(c.id) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ContractCardLight(
    id: String,
    title: String,
    specs: String,
    rent: Double,
    lockInDate: String,
    status: String,
    progressText: String,
    onClick: () -> Unit
) {
    Surface(
        color = SurfaceWhite,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, BorderLight),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(title, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Text(specs, fontSize = 11.sp, color = TextMuted)
                }
                StatusChip(status)
            }

            Spacer(modifier = Modifier.height(10.dp))
            HorizontalDivider(color = BorderLight, thickness = 1.dp)
            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("₹${rent.toInt()} / month", fontSize = 15.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                    Text(progressText, fontSize = 11.sp, color = TextMuted)
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("View Agreement", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandBlue)
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = BrandBlue, modifier = Modifier.size(14.dp))
                }
            }
        }
    }
}
