package com.phonerental.app.ui.screens.delivery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryManagementScreen(
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableStateOf(0) }
    
    val tabs = listOf("My Address", "Active Deliveries", "Past Deliveries")

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text("Delivery Management", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = TextDark)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = SurfaceWhite)
            )
        },
        containerColor = LightBg
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Tab Selection
            ScrollableTabRow(
                selectedTabIndex = selectedTab,
                containerColor = SurfaceWhite,
                contentColor = NavyBlue,
                modifier = Modifier
                    .fillMaxWidth()
                    .background(SurfaceWhite)
            ) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        text = {
                            Text(
                                title,
                                fontSize = 12.sp,
                                fontWeight = if (selectedTab == index) FontWeight.Bold else FontWeight.Normal
                            )
                        },
                       selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        modifier = Modifier.defaultMinSize(minWidth = 120.dp)
                    )
                }
            }

            // Tab Content
            when (selectedTab) {
                0 -> AddressManagementTab()
                1 -> ActiveDeliveriesTab()
                2 -> PastDeliveriesTab()
            }
        }
    }
}

@Composable
private fun AddressManagementTab() {
    var showEditDialog by remember { mutableStateOf(false) }
    var editMode by remember { mutableStateOf(false) }
    
    var fullName by remember { mutableStateOf("Anup Karmakar") }
    var phone by remember { mutableStateOf("9820123456") }
    var address by remember { mutableStateOf("Flat 402, Sunshine Heights\nMain Street, Andheri West\nMumbai 400001") }
    var pincode by remember { mutableStateOf("400001") }
    var landmark by remember { mutableStateOf("Near Central Park Metro Station") }
    
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Doorstep Delivery Address", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    TextButton(onClick = { editMode = true }) {
                        Text("Edit", color = NavyBlue)
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = TextMuted, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(fullName, fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                        Text(phone, fontSize = 12.sp, color = TextMuted)
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(address, fontSize = 12.sp, color = TextMuted, lineHeight = 16.sp)
                if (landmark.isNotBlank()) {
                    Text("Landmark: $landmark", fontSize = 11.sp, color = Color(0xFF64748B))
                }
                Text("Pincode: $pincode • Mumbai, Maharashtra", fontSize = 11.sp, color = Color(0xFF64748B))
            }
        }

        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("UPI ID for Rent Payouts", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.PhoneAndroid, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("9820123450@paytm", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = SuccessGreen)
                }
                Text("Updated: 2 days ago", fontSize = 11.sp, color = Color(0xFF64748B))
            }
        }

        OutlinedButton(
            onClick = { /* Show add new delivery address */ },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Add New Delivery Address")
        }
    }
}

@Composable
private fun ActiveDeliveriesTab() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            color = SurfaceWhite,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BorderLight),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Ongoing Lease #PR-2026-LE5874", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Spacer(modifier = Modifier.height(8.dp))
                Text("Samsung Galaxy S23 Ultra • IMEI: 8643920174829104", fontSize = 13.sp, color = TextMuted)
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.Schedule, contentDescription = null, tint = SuccessGreen, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Active since: 15 Oct 2026", fontSize = 12.sp, color = TextMuted)
                }
                Spacer(modifier = Modifier.height(12.dp))
                Text("📋 Next Step:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                Text("  • Final return scheduled: 14-15 Mar 2027", fontSize = 11.sp, color = Color(0xFF64748B))
                Text("  • Handover: Doorstep courier visit with OTP verification", fontSize = 11.sp, color = Color(0xFF64748B))
            }
        }

        Surface(
            color = Color(0xFFF0FDFA),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, Color(0xFF99F6E4)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("Delivery Address", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F766E))
                Text("Flat 402, Sunshine Heights\nMain Street, Andheri West\nMumbai 400001", fontSize = 11.sp, color = Color(0xFF166534), lineHeight = 14.sp)
            }
        }

        OutlinedButton(
            onClick = { /* Cancel lease before end date */ },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Danger)
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = Danger, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(8.dp))
            Text("Cancel Order", fontSize = 13.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PastDeliveriesTab() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            "No past deliveries yet",
            fontSize = 14.sp,
            color = TextMuted,
            modifier = Modifier.fillMaxWidth(),
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}