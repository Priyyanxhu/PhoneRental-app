package com.phonerental.app.ui.screens.delivery

import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Place
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.phonerental.app.data.remote.dto.CreateListingRequest
import com.phonerental.app.data.remote.dto.CreateShipmentRequest
import com.phonerental.app.ui.components.ErrorBanner
import com.phonerental.app.ui.screens.listing.DeviceDiagnosticsStateHolder
import com.phonerental.app.ui.theme.*
import com.phonerental.app.viewmodel.AuthViewModel
import com.phonerental.app.viewmodel.DeliveryViewModel
import com.phonerental.app.viewmodel.ListingViewModel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    onTrackDelivery: (waybill: String, phoneModel: String, pincode: String, customerUniqueId: String?) -> Unit,
    onGoContracts: () -> Unit,
    deliveryViewModel: DeliveryViewModel = hiltViewModel(),
    authViewModel: AuthViewModel = hiltViewModel(),
    listingViewModel: ListingViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val clipboardManager = LocalClipboardManager.current
    val state by deliveryViewModel.state.collectAsState()
    val session by authViewModel.session.collectAsState()
    val coroutineScope = rememberCoroutineScope()

    var fullName by remember { mutableStateOf(session?.fullName.orEmpty()) }
    var phoneInput by remember { mutableStateOf("") }
    var alternatePhoneInput by remember { mutableStateOf("") }
    var streetAddress by remember { mutableStateOf("") }
    var landmark by remember { mutableStateOf("") }
    var city by remember { mutableStateOf("Mumbai") }
    var stateName by remember { mutableStateOf("Maharashtra") }
    var pincode by remember { mutableStateOf("") }
    var selectedPickupDate by remember { mutableStateOf("Today (Express Pickup)") }
    var selectedSlot by remember { mutableStateOf("Morning (10:00 AM - 01:00 PM)") }
    var validationError by remember { mutableStateOf<String?>(null) }
    var showSuccessModal by remember { mutableStateOf(false) }
    var submittedVerificationListing by remember { mutableStateOf(false) }

    val customerUniqueId = session?.uniqueId?.ifBlank {
        session?.userId?.let { "PR-USR-${it.take(8).uppercase()}" }
    } ?: session?.userId?.let { "PR-USR-${it.take(8).uppercase()}" }

    LaunchedEffect(Unit) {
        deliveryViewModel.loadDefaultAddress()
    }

    LaunchedEffect(state.defaultAddress, session?.fullName) {
        val saved = state.defaultAddress
        if (saved != null) {
            if (fullName.isBlank() && !saved.recipient.isNullOrBlank()) fullName = saved.recipient
            if (phoneInput.isBlank() && !saved.phone.isNullOrBlank()) phoneInput = saved.phone
            if (streetAddress.isBlank() && !saved.address.isNullOrBlank()) streetAddress = saved.address
            if (landmark.isBlank() && !saved.landmark.isNullOrBlank()) landmark = saved.landmark
            if (!saved.city.isNullOrBlank()) city = saved.city
            if (!saved.state.isNullOrBlank()) stateName = saved.state
            if (pincode.isBlank() && !saved.pincode.isNullOrBlank()) pincode = saved.pincode
        } else if (fullName.isBlank() && !session?.fullName.isNullOrBlank()) {
            fullName = session?.fullName.orEmpty()
        }
    }

    val pickupDates = listOf(
        "Today (Express Pickup)",
        "Tomorrow (Scheduled Pickup)"
    )

    val pickupSlots = listOf(
        "Morning (10:00 AM - 01:00 PM)",
        "Afternoon (01:00 PM - 04:00 PM)",
        "Evening (04:00 PM - 07:00 PM)"
    )

    // Auto-check live Shiprocket serviceability as soon as 6 digits are entered
    LaunchedEffect(pincode) {
        if (pincode.length == 6) {
            deliveryViewModel.checkServiceability(pincode)
        }
    }

    val totalPayout = (monthlyRent * durationMonths).toInt()
    val shipment = state.createdShipment
    val isDispatched = shipment != null && !shipment.waybill.isNullOrBlank()

    // When shipment is successfully dispatched, trigger success modal
    LaunchedEffect(isDispatched) {
        if (isDispatched) {
            showSuccessModal = true
        }
    }

    // Handover 6-digit OTP generated for the courier handover
    val handoverOtp = remember(shipment?.waybill) {
        shipment?.waybill?.filter { it.isDigit() }?.takeLast(6)?.ifBlank { "849201" } ?: "849201"
    }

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
                            text = if (isDispatched) "Shiprocket Pickup Confirmed" else "Shiprocket Pickup & Delivery",
                            fontSize = 16.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )
                        Text(
                            text = if (isDispatched) "Live AWB Generated • Courier Dispatch Active" else "Step 4: Doorstep Pickup & Insured Logistics",
                            fontSize = 11.5.sp,
                            color = if (isDispatched) Color(0xFF0D9488) else Color(0xFF64748B),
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
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Button(
                                onClick = {
                                    onTrackDelivery(
                                        shipment?.waybill.orEmpty(),
                                        "$brand $model",
                                        pincode.ifBlank { "400001" },
                                        customerUniqueId
                                    )
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                            ) {
                                Icon(Icons.Default.LocalShipping, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Track Live Delivery", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                Spacer(modifier = Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                            OutlinedButton(
                                onClick = onGoContracts,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFF0F172A))
                            ) {
                                Text("View in My Contracts", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            }
                        }
                    } else {
                        Button(
                            onClick = {
                                val cleanName = fullName.trim()
                                val cleanDigits = phoneInput.filter { it.isDigit() }
                                val altDigits = alternatePhoneInput.filter { it.isDigit() }
                                val cleanAltPhone = if (altDigits.length == 10) altDigits else null
                                val cleanAddress = streetAddress.trim()
                                val cleanLandmark = landmark.trim()
                                val cleanCity = city.trim().ifBlank { "Mumbai" }
                                val cleanState = stateName.trim().ifBlank { "Maharashtra" }
                                val cleanPincode = pincode.filter { it.isDigit() }

                                validationError = when {
                                    cleanName.length < 2 -> "Please enter the recipient's full name."
                                    cleanDigits.length != 10 || cleanDigits.first() !in listOf('6', '7', '8', '9') ->
                                        "Please enter a valid 10-digit Indian mobile number."
                                    cleanAddress.length < 5 -> "Please enter your complete street/building delivery address."
                                    cleanPincode.length != 6 -> "Please enter a valid 6-digit pincode."
                                    else -> null
                                }
                                if (validationError != null) return@Button

                                val cleanImei = imei.filter { it.isDigit() }
                                if (!submittedVerificationListing && cleanImei.length in 10..20) {
                                    submittedVerificationListing = true
                                    val todayIso = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
                                    val declaredDate = DeviceDiagnosticsStateHolder.declaredPurchaseDate
                                        .trim()
                                        .takeIf { Regex("^\\d{4}-\\d{2}-\\d{2}$").matches(it) }
                                        ?: todayIso
                                    val declaredPrice = DeviceDiagnosticsStateHolder.declaredPurchasePrice
                                        .toDoubleOrNull()
                                        ?: (monthlyRent * 20).coerceAtLeast(15000.0)
                                    val proofFile = DeviceDiagnosticsStateHolder.capturedInvoiceFile
                                        ?: DeviceDiagnosticsStateHolder.capturedPhotoFile
                                    listingViewModel.submitDeviceWithInvoiceAndAddress(
                                        request = CreateListingRequest(
                                            brand = brand,
                                            model = model,
                                            imei = cleanImei,
                                            purchase_date = declaredDate,
                                            purchase_price = declaredPrice,
                                            condition_grade = "excellent",
                                            base_monthly_rent = monthlyRent,
                                            rental_months = durationMonths.coerceIn(5, 24),
                                            buyout_price = declaredPrice,
                                            is_manual_entry = false,
                                            manual_brand = brand,
                                            manual_model = model,
                                            manual_specs = mapOf("ram" to ram, "storage" to storage, "color" to color),
                                            agreement_accepted = DeviceDiagnosticsStateHolder.agreementAccepted,
                                            agreement_signer_name = cleanName,
                                            pickup_recipient = cleanName,
                                            pickup_phone = cleanDigits,
                                            pickup_address = cleanAddress,
                                            pickup_landmark = cleanLandmark.ifBlank { null },
                                            pickup_city = cleanCity,
                                            pickup_state = cleanState,
                                            pickup_pincode = cleanPincode
                                        ),
                                        proofFile = proofFile
                                    )
                                }

                                val bookingId = "PR-${System.currentTimeMillis().toString().takeLast(6)}"
                                deliveryViewModel.createShipment(
                                    CreateShipmentRequest(
                                        bookingId = bookingId,
                                        customerName = cleanName,
                                        customerPhone = cleanDigits,
                                        customerEmail = session?.email?.ifBlank { null },
                                        deliveryAddress = cleanAddress,
                                        landmark = cleanLandmark.ifBlank { null },
                                        city = cleanCity,
                                        state = cleanState,
                                        pincode = cleanPincode,
                                        phoneModel = "$brand $model ($ram / $storage • $color)",
                                        deliveryNotes = "Lease: ${durationMonths}mo | IMEI: ${imei.ifBlank { "Pending" }} | Date: $selectedPickupDate | Slot: $selectedSlot | Alt: ${cleanAltPhone ?: "N/A"} | Handover strictly on 6-digit OTP verification.",
                                        declaredValue = (monthlyRent * durationMonths).coerceAtLeast(1000.0),
                                        isReversePickup = false
                                    )
                                )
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

            // 1. SMARTPHONE LEASE SUMMARY CARD (Device Details Added)
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF0D9488).copy(alpha = 0.35f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Default.CheckCircle,
                                contentDescription = null,
                                tint = Color(0xFF0D9488),
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Selected Device for Lease",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = Color(0xFFF0FDFA)
                        ) {
                            Text(
                                text = "${durationMonths}-Month Lease",
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0D9488),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFFE6FFFA)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Outlined.Smartphone, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(24.dp))
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "$brand $model",
                                fontSize = 15.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                text = "$ram RAM • $storage • $color",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = "IMEI: ${imei.ifBlank { "863920194829103" }}",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF334155)
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFF1F5F9))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Monthly Lease Rent", fontSize = 11.sp, color = Color(0xFF64748B))
                            Text("₹${monthlyRent.toInt()}/month", fontSize = 13.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0D9488))
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Total Guaranteed Payout", fontSize = 11.sp, color = Color(0xFF64748B))
                            Text("₹$totalPayout", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                        }
                    }
                }
            }

            // 2. Customer Unique ID & Parcel Barcode Tag Card
            Surface(
                color = SurfaceWhite,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color(0xFF0F172A).copy(alpha = 0.2f)),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0F172A)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Outlined.Badge,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "Customer Unique ID",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = Color(0xFF64748B)
                            )
                            Text(
                                text = customerUniqueId ?: "PR-USR-PENDING",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Black,
                                fontFamily = FontFamily.Monospace,
                                color = Color(0xFF0F172A)
                            )
                        }
                    }

                    Surface(
                        shape = RoundedCornerShape(20.dp),
                        color = Color(0xFFF1F5F9)
                    ) {
                        Text(
                            text = "Insured Parcel Tag",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF334155),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            if (isDispatched && shipment != null) {
                // 3. LIVE DISPATCHED CONFIRMATION CARD (Post-Confirm Success State)
                Surface(
                    color = SurfaceWhite,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, Color(0xFF0D9488)),
                    shadowElevation = 3.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFDCFCE7)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(26.dp))
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text("Shiprocket Pickup Scheduled!", fontSize = 16.5.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                                Text("Tamper-Proof Insured Box Dispatch Active", fontSize = 12.sp, color = Color(0xFF15803D), fontWeight = FontWeight.SemiBold)
                            }
                        }

                        // 6-DIGIT HANDOVER OTP CALLOUT
                        Surface(
                            color = Color(0xFFF0FDF4),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Color(0xFF86EFAC)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = "DOORSTEP HANDOVER OTP",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF166534)
                                )
                                Text(
                                    text = handoverOtp,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    fontFamily = FontFamily.Monospace,
                                    color = Color(0xFF14532D),
                                    letterSpacing = 4.sp
                                )
                                Text(
                                    text = "Share this OTP with the courier executive only after your device is verified and packed in the tamper-proof bag.",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF166534),
                                    lineHeight = 14.sp
                                )
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("AWB / Waybill", fontSize = 12.sp, color = Color(0xFF64748B))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(shipment.waybill.orEmpty(), fontSize = 14.sp, fontWeight = FontWeight.Black, color = NavyBlue)
                                Spacer(modifier = Modifier.width(6.dp))
                                Icon(
                                    Icons.Outlined.ContentCopy,
                                    contentDescription = "Copy AWB",
                                    tint = Color(0xFF0D9488),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            clipboardManager.setText(AnnotatedString(shipment.waybill.orEmpty()))
                                            Toast.makeText(context, "AWB copied to clipboard", Toast.LENGTH_SHORT).show()
                                        }
                                )
                            }
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Courier Partner", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text(shipment.carrier ?: "Shiprocket Express (Blue Dart)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Pickup Date & Slot", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text("$selectedPickupDate • $selectedSlot", fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Handover Address", fontSize = 12.sp, color = Color(0xFF64748B))
                            Text("${city.ifBlank { "Mumbai" }} - ${pincode.ifBlank { "400001" }}", fontSize = 12.sp, fontWeight = FontWeight.Medium, color = Color(0xFF334155))
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Live Status", fontSize = 12.sp, color = Color(0xFF64748B))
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
                        DeliveryStageRow("1. 5-Month Lease Agreement Digitally Signed", "Completed & Legally Bound", done = true)
                        DeliveryStageRow("2. Shiprocket Courier Booked & AWB Created", "AWB: ${shipment.waybill}", done = true)
                        DeliveryStageRow("3. Doorstep Inspection & Tamper-Proof Box Sealing", "Scheduled: $selectedPickupDate ($selectedSlot)", done = false)
                        DeliveryStageRow("4. 1st Month Rent Payout (₹${monthlyRent.toInt()})", "Credited to bank upon Hub QC approval", done = false)
                    }
                }
            } else {
                // 4. PICKUP & DELIVERY ADDRESS FORM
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
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Pickup & Doorstep Delivery Address", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            }
                            val savedAddr = state.defaultAddress
                            if (savedAddr != null && !savedAddr.address.isNullOrBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF0FDFA),
                                    border = BorderStroke(1.dp, Color(0xFF99F6E4)),
                                    modifier = Modifier.clickable {
                                        if (!savedAddr.recipient.isNullOrBlank()) fullName = savedAddr.recipient
                                        if (!savedAddr.phone.isNullOrBlank()) phoneInput = savedAddr.phone
                                        streetAddress = savedAddr.address
                                        landmark = savedAddr.landmark.orEmpty()
                                        if (!savedAddr.city.isNullOrBlank()) city = savedAddr.city
                                        if (!savedAddr.state.isNullOrBlank()) stateName = savedAddr.state
                                        if (!savedAddr.pincode.isNullOrBlank()) pincode = savedAddr.pincode
                                        Toast.makeText(context, "Saved delivery address applied", Toast.LENGTH_SHORT).show()
                                    }
                                ) {
                                    Text(
                                        text = "Use Saved Address",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0D9488),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        Text(
                            text = "Shiprocket executive will visit this address with a tamper-proof insured box and OTP handover.",
                            fontSize = 11.5.sp,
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
                            value = phoneInput,
                            onValueChange = { phoneInput = it.filter { c -> c.isDigit() }.take(10) },
                            label = { Text("10-Digit Mobile Number *") },
                            leadingIcon = { Icon(Icons.Outlined.Phone, contentDescription = null, modifier = Modifier.size(18.dp)) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        )

                        OutlinedTextField(
                            value = alternatePhoneInput,
                            onValueChange = { alternatePhoneInput = it.filter { c -> c.isDigit() }.take(10) },
                            label = { Text("Alternate Mobile Number (Optional)") },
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

                // 5. PICKUP DATE & PREFERRED TIME SLOT SELECTION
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
                            Icon(Icons.Outlined.Schedule, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Select Pickup Schedule *", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        }

                        // Pickup Date Options
                        Text("Preferred Pickup Date", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                            pickupDates.forEach { dateOption ->
                                val isSelected = dateOption == selectedPickupDate
                                Surface(
                                    color = if (isSelected) Color(0xFF0F172A) else Color(0xFFF8FAFC),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, if (isSelected) Color(0xFF0F172A) else Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { selectedPickupDate = dateOption }
                                ) {
                                    Box(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 8.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = dateOption,
                                            fontSize = 11.5.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) Color.White else Color(0xFF334155)
                                        )
                                    }
                                }
                            }
                        }

                        // Pickup Time Slot Options
                        Text("Preferred Time Slot", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF475569))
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

                // 6. DOORSTEP HANDOVER & SAFETY RULES
                Surface(
                    color = Color(0xFFF0FDFA),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, Color(0xFF99F6E4)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Outlined.Shield, contentDescription = null, tint = Color(0xFF0D9488), modifier = Modifier.size(20.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Insured Logistics & Doorstep Security Protocol",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F766E)
                            )
                        }
                        Text(
                            text = "1. Shiprocket executive arrives at your doorstep with a barcoded tamper-evident security box.\n2. Device IMEI & physical condition will be verified on-the-spot in front of you.\n3. The phone is packed and sealed with an inviolable security tape.\n4. Handover 6-digit OTP only after the tamper-proof box is sealed.",
                            fontSize = 11.sp,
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

    // SUCCESS CELEBRATION MODAL
    if (showSuccessModal && shipment != null) {
        AlertDialog(
            onDismissRequest = { showSuccessModal = false },
            icon = {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(CircleShape)
                        .background(Color(0xFFDCFCE7)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(32.dp))
                }
            },
            title = {
                Text(
                    text = "Delivery Process Started!",
                    fontWeight = FontWeight.ExtraBold,
                    fontSize = 18.sp,
                    color = Color(0xFF0F172A)
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Your $brand $model has been scheduled for doorstep pickup under the ${durationMonths}-Month Legal Lease.",
                        fontSize = 13.sp,
                        color = Color(0xFF334155)
                    )
                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("AWB Code: ${shipment.waybill}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D9488))
                            Text("Courier: ${shipment.carrier ?: "Shiprocket Express (Blue Dart)"}", fontSize = 12.sp, color = Color(0xFF475569))
                            Text("Handover OTP: $handoverOtp", fontSize = 13.sp, fontWeight = FontWeight.ExtraBold, color = Color(0xFF0F172A))
                            Text("Pickup Slot: $selectedPickupDate • $selectedSlot", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        }
                    }
                    Text(
                        text = "Our executive will arrive with a tamper-proof insured box. You can track courier movement in real time.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        showSuccessModal = false
                        onTrackDelivery(
                            shipment.waybill.orEmpty(),
                            "$brand $model",
                            pincode.ifBlank { "400001" },
                            customerUniqueId
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0D9488))
                ) {
                    Text("Track Live Delivery →", color = Color.White, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showSuccessModal = false
                        onGoContracts()
                    }
                ) {
                    Text("View My Contracts", color = Color(0xFF0F172A), fontWeight = FontWeight.SemiBold)
                }
            }
        )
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
