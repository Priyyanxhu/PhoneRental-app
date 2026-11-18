package com.phonerental.app.ui.screens.delivery

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Phone
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material.icons.outlined.Smartphone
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
import com.phonerental.app.data.remote.dto.CreateShipmentRequest
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.viewmodel.DeliveryViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeliverySetupScreen(
    brand: String,
    model: String,
    ram: String,
    storage: String,
    color: String,
    imei: String,
    durationMonths: Int,
    monthlyRent: Double,
    onBack: () -> Unit,
    onTrackDelivery: (waybill: String, phoneModel: String, pincode: String) -> Unit,
    onGoContracts: () -> Unit,
    deliveryViewModel: DeliveryViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel()
) {
    val state by deliveryViewModel.state.collectAsState()
    val session by authViewModel.session.collectAsState()

    var fullName by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf("") }
    var streetAddress by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Mumbai") }
    var stateName by remember { mutableStateOf("Maharashtra") }
    var pincode by remember { mutableStateOf("") }
    var selectedSlot by remember { mutableStateOf("Morning (10 AM - 1 PM)") }
    var validationError by remember { mutableStateOf<String?>(null) }

    val pickupSlots = listOf(
        "Morning (10 AM - 1 PM)",
        "Afternoon (1 PM - 4 PM)",
        "Evening (4 PM - 7 PM)"
    )

    // Pre-fill name from active user session
    LaunchedEffect(session?.fullName) {
        if (fullName.isBlank() && !session?.fullName.isNullOrBlank()) {
            fullName = session?.fullName.orEmpty()
        }
    }

    // Auto-check live Shiprocket serviceability as soon as 6 digits are entered
    LaunchedEffect(pincode) {
        if (pincode.length == 6) {
            deliveryViewModel.checkServiceability(pincode)
        }
    }

    val totalPayout = (monthlyRent * durationMonths).toInt()
    val shipment = state.createdShipment
    val isDispatched = shipment != null && !shipment.waybill.isNullOrBlank()

    Scaffold(
        topBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 12.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack, modifier = Modifier.size(36.dp)) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = Color(0xFF0F172A),
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = if (isDispatched) "Delivery Process Started" else "Shiprocket Pickup & Delivery",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = if (isDispatched) "Live Shiprocket AWB Generated" else "Step 4: Doorstep Pickup & Insured Logistics",
                            fontSize = 11.5.sp,
                            color = Color(0xFF0D9488),
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        },
        bottomBar = {
            Surface(
                color = SurfaceWhite,
                modifier = Modifier.fillMaxWidth(),
                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                shadowElevation = 8.dp
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp)
                ) {
                    if (isDispatched) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    onTrackDelivery(
                                        shipment?.waybill.orEmpty(),
                                        "$brand $model",
                                        pincode
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                            ) {
                                Text("Track Live Delivery", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = onGoContracts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF0F172A))
                            ) {
                                Text("Go to My Contracts", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                val cleanPhone = phone.filter { it.isDigit() }
                                when {
                                    fullName.trim().length < 2 -> validationError = "Please enter your full name."
                                    cleanPhone.length != 10 -> validationError = "Please enter a valid 10-digit mobile number."
                                    streetAddress.trim().length < 6 -> validationError = "Please enter your complete pickup/delivery address."
                                    city.trim().isBlank() -> validationError = "Please enter your city."
                                    stateName.trim().isBlank() -> validationError = "Please enter your state."
                                    pincode.length != 6 -> validationError = "Please enter a valid 6-digit Indian PIN code."
                                    else -> {
                                        validationError = null
                                        val bookingId = "PR-${System.currentTimeMillis().toString().takeLast(6)}"
                                        deliveryViewModel.createShipment(
                                            CreateShipmentRequest(
                                                bookingId = bookingId,
                                                customerName = fullName.trim(),
                                                customerPhone = cleanPhone,
                                                customerEmail = session?.email?.ifBlank { null },
                                                deliveryAddress = streetAddress.trim(),
                                                landmark = landmark.trim().ifBlank { null },
                                                city = city.trim(),
                                                state = stateName.trim(),
                                                pincode = pincode,
                                                phoneModel = "$brand $model ($ram / $storage • $color)",
                                                deliveryNotes = "Lease: ${durationMonths}mo | IMEI: $imei | Slot: $selectedSlot | Handover strictly on OTP verification.",
                                                declaredValue = (monthlyRent * durationMonths).coerceAtLeast(1000.0),
                                                isReversePickup = false
                                            )
                                        )
                                    }
                                }
                            },
                            enabled = !state.creating,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                        ) {
                            if (state.creating) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(20.dp),
                                    color = Color.White,
                                    strokeWidth = 2.dp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text("Booking Shiprocket Courier...", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            } else {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Confirm Pickup & Start Delivery →", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                            }
                        }
                    }
                }
            }
        },
        containerColor = Color(0xFFF8FAFC)
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Confirmed Lease Summary Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF0D9488).copy(alpha = 0.35f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF0D9488),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "${durationMonths}-Month Legal Lease Confirmed",
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F766E)
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE6FFFA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(22.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$model • $storage",
                                fontSize = 14.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "$ram RAM • $color • IMEI: $imei",
                                fontSize = 11.5.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "₹${monthlyRent.toInt()}/mo • Total Payout: ₹$totalPayout",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0D9488)
                            )
                        }
                    }
                }
            }

            if (isDispatched && shipment != null) {
                // LIVE DISPATCHED CONFIRMATION CARD
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, Color(0xFF0D9488)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDCFCE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(22.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Shiprocket Pickup Scheduled!", fontSize = 16.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                                Text("Tamper-Proof Insured Box Dispatch Active", fontSize = 12.sp, color = Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("AWB / Waybill", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text(shipment.waybill.orEmpty(), fontSize = 13.5.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Courier Partner", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text(shipment.carrier ?: "Shiprocket Express", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pickup Slot", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text(selectedSlot, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Status", fontSize = 12.sp, color = Color(0xFF64748B))
                            Surface(color = Color(0xFFE6FFFA), shape = RoundedCornerShape(8.dp)) {
                                Text(
                                    text = shipment.status ?: "PICKUP_SCHEDULED",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F766E),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        Text("Delivery Process Timeline", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        DeliveryStageRow("1. Lease Agreement Signed & Verified", "Completed", done = true)
                        DeliveryStageRow("2. Shiprocket Courier Booked & AWB Issued", "AWB: ${shipment.waybill}", done = true)
                        DeliveryStageRow("3. Doorstep Tamper-Proof Box Pickup & Inspection", "Scheduled ($selectedSlot)", done = false)
                        DeliveryStageRow("4. 1st Month Rent Payout (₹${monthlyRent.toInt()})", "Credited upon Hub QC Approval", done = false)
                    }
                }
            } else {
                // 2. Pickup & Delivery Address Form
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Pickup & Doorstep Delivery Address", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }
                        Text(
                            text = "Shiprocket executive will visit this address with a tamper-proof insured box and OTP handover.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )

                        OutlinedTextField(
                            value = fullName,
                            onValueChange = { fullName = it },
                            label = { Text("Full Name *") },
                            leadingIcon = { Icon(Icons.Outlined.Person, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it.filter { c -> c.isDigit() }.take(10) },
                            label = { Text("10-Digit Mobile Number *") },
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = streetAddress,
                            onValueChange = { streetAddress = it },
                            label = { Text("House / Flat No., Building, Street, Area *") },
                            shape = RoundedCornerShape(12.dp),
                            minLines = 2,
                            maxLines = 3,
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = landmark,
                            onValueChange = { landmark = it },
                            label = { Text("Nearby Landmark (Optional)") },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            OutlinedTextField(
                                value = city,
                                onValueChange = { city = it },
                                label = { Text("City *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = stateName,
                                onValueChange = { stateName = it },
                                label = { Text("State *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        // 6-digit PIN Code with live Shiprocket Serviceability check
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            OutlinedTextField(
                                value = pincode,
                                onValueChange = { pincode = it.filter { c -> c.isDigit() }.take(6) },
                                label = { Text("6-Digit PIN Code *") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = { if (pincode.length == 6) deliveryViewModel.checkServiceability(pincode) },
                                enabled = pincode.length == 6 && !state.checking,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0F172A)),
                                modifier = Modifier.height(54.dp)
                            ) {
                                if (state.checking) {
                                    CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                } else {
                                    Text("Check", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        // Live Shiprocket Serviceability Result Banner
                        state.serviceability?.let { svc ->
                            val ok = svc.isServiceable == true
                            Surface(
                                color = if (ok) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, if (ok) Color(0xFF10B981) else Danger),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        text = if (ok) "✓ Shiprocket Serviceable (${svc.pincode})" else "✕ PIN Code Not Serviceable",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (ok) Color(0xFF065F46) else Danger
                                    )
                                    if (ok) {
                                        Text(
                                            text = "Partner: ${svc.courierPartner ?: "Shiprocket Express"} • Est. ${svc.estimatedDays ?: 2} Days • 100% Insured",
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF047857)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Preferred Pickup Slot (Black border on selected option)
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select Pickup Time Slot *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }

                        pickupSlots.forEach { slot ->
                            val isSelected = slot == selectedSlot
                            Surface(
                                color = if (isSelected) Color(0xFFF8FAFC) else SurfaceWhite,
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(
                                    width = if (isSelected) 2.dp else 1.dp,
                                    color = if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedSlot = slot }
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clip(CircleShape)
                                            .border(
                                                width = if (isSelected) 5.dp else 1.5.dp,
                                                color = if (isSelected) Color(0xFF0F172A) else Color(0xFFCBD5E1),
                                                shape = CircleShape
                                            )
                                            .background(Color.White)
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = slot,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = Color(0xFF0F172A)
                                    )
                                }
                            }
                        }
                    }
                }

                // 4. Insured Logistics Guarantee Note
                Surface(
                    color = Color(0xFFF0FDFA),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF99F6E4)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Powered by Shiprocket Express. Your phone is sealed in a tamper-proof box at your doorstep with 100% transit insurance.",
                            fontSize = 11.5.sp,
                            color = Color(0xFF115E59),
                            lineHeight = 16.sp
                        )
                    }
                }

                val errText = validationError ?: state.createError
                if (!errText.isNullOrBlank()) {
                    Surface(
                        color = Danger.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Danger.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = errText,
                            fontSize = 12.sp,
                            color = Danger,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))
        }
    }
}

@Composable
private fun DeliveryStageRow(title: String, subtitle: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (done) Color(0xFF0D9488) else Color(0xFFE2E8F0)),
            contentAlignment = Alignment.Center
        ) {
            if (done) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
            }
        }
        Spacer(modifier = Modifier.width(10.dp))
        Column {
            Text(
                text = title,
                fontSize = 12.5.sp,
                fontWeight = if (done) FontWeight.Bold else FontWeight.Medium,
                color = if (done) Color(0xFF0F172A) else Color(0xFF64748B)
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = if (done) Color(0xFF0D9488) else Color(0xFF94A3B8)
            )
        }
    }
}

