package com.phonerental.app.ui.screens.delivery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.phonerental.app.ui.theme.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliveryTrackingScreen(
    waybillNumber: String = "SRK893472195",
    phoneModel: String = "Galaxy S25 Ultra",
    deliveryPincode: String = "400050",
    onBack: () -> Unit = {}
) {
    val context = LocalContext.current
    var checkPincodeText by remember { mutableStateOf(deliveryPincode) }
    var serviceabilityResult by remember { mutableStateOf("Serviceable: Shiprocket 24h Express Available") }
    var isChecking by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text("Doorstep Delivery Tracking", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = TextDark)
                        Text("Shiprocket Logistics Partner", fontSize = 12.sp, color = TextMuted)
                    }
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
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Current Live Status Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("AWB / Waybill Number", fontSize = 11.sp, color = TextMuted)
                            Text(waybillNumber, fontSize = 16.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = SoftBluePill
                        ) {
                            Text(
                                "IN TRANSIT",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = SoftBlueText,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))
                    HorizontalDivider(color = BorderLight)
                    Spacer(modifier = Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFE0F2FE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Expected Delivery", fontSize = 12.sp, color = TextMuted)
                            Text("Tomorrow by 2:00 PM", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Device: $phoneModel", fontSize = 12.sp, color = TextMuted)
                        }
                    }

                    Spacer(modifier = Modifier.height(12.dp))

                    // Handover OTP Pill
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Security, contentDescription = null, tint = Color(0xFFB45309), modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Handover Delivery OTP:", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFFB45309))
                            }
                            Text("849201", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFFB45309))
                        }
                    }
                }
            }

            // 2. Courier Rider Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(SuccessBadgeBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Person, contentDescription = null, tint = DarkGreenText, modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text("Vikram Singh", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                            Text("Shiprocket Certified Courier • Vaccinated", fontSize = 11.sp, color = TextMuted)
                        }
                    }
                    Button(
                        onClick = {
                            try {
                                val dialIntent = Intent(Intent.ACTION_DIAL, "tel:+919876543210".toUri()).apply {
                                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                }
                                context.startActivity(dialIntent)
                            } catch (_: Exception) {}
                        },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = NavyBlue),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.Call, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Call Rider", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // 3. Tracking Stepper Timeline
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Shipment Journey", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    Spacer(modifier = Modifier.height(14.dp))

                    val steps = listOf(
                        Triple("Order Confirmed & Box Verified", "Today, 09:15 AM • 32-point hardware scan passed", true),
                        Triple("Package Dispatched from PhoneRent Vault", "Today, 11:30 AM • Sealed in tamper-evident pouch", true),
                        Triple("Scanned at Shiprocket Sort Hub (BKC Mumbai)", "Today, 02:45 PM • Outbound sorting completed", true),
                        Triple("In Transit to Destination Delivery Hub", "In Progress • Expected arrival 06:00 AM", true),
                        Triple("Out for Doorstep Handover (OTP Required)", "Scheduled Tomorrow, 09:00 AM", false),
                        Triple("Delivered & Active Rental Contract", "Scheduled Tomorrow, 02:00 PM", false)
                    )

                    steps.forEachIndexed { index, (title, subtitle, isCompleted) ->
                        Row(modifier = Modifier.fillMaxWidth()) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(18.dp)
                                        .clip(CircleShape)
                                        .background(if (isCompleted) SuccessGreen else BorderLight),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isCompleted) {
                                        Icon(Icons.Default.Check, contentDescription = null, tint = SurfaceWhite, modifier = Modifier.size(11.dp))
                                    }
                                }
                                if (index < steps.size - 1) {
                                    Box(
                                        modifier = Modifier
                                            .width(2.dp)
                                            .height(34.dp)
                                            .background(if (isCompleted) SuccessGreen else BorderLight)
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.padding(bottom = if (index < steps.size - 1) 16.dp else 0.dp)) {
                                Text(
                                    title,
                                    fontSize = 13.sp,
                                    fontWeight = if (isCompleted) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isCompleted) TextDark else TextMuted
                                )
                                Text(subtitle, fontSize = 11.sp, color = TextMuted)
                            }
                        }
                    }
                }
            }

            // 4. Pincode Serviceability & Reverse Pickup Checker
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderLight),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PinDrop, contentDescription = null, tint = NavyBlue, modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Check Delivery / Reverse Pickup PIN", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = TextDark)
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(
                        "Shiprocket serves 29,000+ PIN codes across India with zero-deposit reverse pickup for rental phone returns.",
                        fontSize = 11.sp,
                        color = TextMuted
                    )
                    Spacer(modifier = Modifier.height(12.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = checkPincodeText,
                            onValueChange = { input ->
                                val digits = input.filter { it.isDigit() }
                                if (digits.length <= 6) checkPincodeText = digits
                            },
                            placeholder = { Text("Enter 6-digit PIN") },
                            modifier = Modifier.weight(1f),
                            singleLine = true,
                            shape = RoundedCornerShape(10.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Button(
                            onClick = {
                                isChecking = true
                                serviceabilityResult = if (checkPincodeText.length == 6 && !checkPincodeText.startsWith("0")) {
                                    "✅ Express Doorstep Delivery & Reverse Pickup Available at $checkPincodeText"
                                } else {
                                    "❌ Please enter a valid 6-digit PIN code"
                                }
                                isChecking = false
                            },
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = NavyBlue)
                        ) {
                            Text("Verify", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    val isPositive = serviceabilityResult.startsWith("✅") || serviceabilityResult.startsWith("Serviceable")
                    Text(serviceabilityResult, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = if (isPositive) DarkGreenText else Danger)
                }
            }
        }
    }
}

